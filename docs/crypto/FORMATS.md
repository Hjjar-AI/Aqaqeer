# Encrypted file formats (v1)

## Envelope and encoding

All files strict UTF-8 JSON objects. Writers UTF-8 no BOM, unescaped Unicode where convenient; member order/whitespace need not match examples. Authentication covers exact decrypted plaintext bytes (not reserialized JSON). No canonicalization.

| Domain | Exact envelope fields | Key source | AAD bytes (concatenated, no separators) |
| --- | --- | --- | --- |
| Connection `.aqz` | `v`, `kdf`, `iter`, `salt`, `nonce`, `ct`, `tag` | PBKDF2-HMAC-SHA256 | UTF-8 `aqz:v1` + raw salt + raw nonce |
| Backup `.aqbak` | `v`, `kdf`, `iter`, `salt`, `nonce`, `ct`, `tag` | PBKDF2-HMAC-SHA256 | UTF-8 `aqbak:v1` + raw salt + raw nonce |
| Telegram snapshot | `v`, `nonce`, `ct`, `tag` | Shared snapshot key directly | UTF-8 `aqsnapshot:v1` + raw nonce |

`v`=integer 1. Password envelopes: `kdf="PBKDF2-HMAC-SHA256"`, `iter=200000`, 16-byte salt, 32-byte derived key. Snapshot keys exactly 32 bytes, no further KDF. All domains AES-256-GCM, 12-byte nonce, 16-byte/128-bit tag. `ct` excludes tag (split/join JCA combined at final 16 bytes). AAD before ciphertext. Conventions: [JCA API](https://docs.oracle.com/javase/8/docs/technotes/guides/security/crypto/CryptoSpec.html), [AESGCM API](https://cryptography.io/en/46.0.3/hazmat/primitives/aead/).

Binary: standard RFC 4648 Base64, canonical padding, no whitespace/URL-safe. Empty/missing/wrong decoded lengths invalid. Domain from operation (not extension/envelope hint). V1 requires exact field set; snapshot cannot supply password/KDF fields.

Connection passwords: Arabic/Western numeric → ASCII pre-PBKDF2 (order preserved); ≥4 digits issuance+reading; existing valid numeric credentials readable; secure 16-digit generation offered. Short numerics = limited offline resistance. Avoid dates/repeats/sequences; file+password separate channels. Backup passphrases: exact UTF-8 bytes (no trim/normalize/case-fold/digit substitution; ≥8 chars). Snapshot: no password. Public Unicode backup fixture pins Arabic + `é` + leading/trailing spaces.

Production salts/nonces: SecureRandom per encryption; fixtures test-only (never reuse production). Wrong password/auth failure: same “Incorrect password or damaged file”. Unsupported versions/KDF rejected pre-derivation; untrusted iterations never executed. Structural errors = invalid file (no provider details/secrets).

## Exact limits and resource safeguards

| File | Complete encrypted-envelope limit |
| --- | ---: |
| Connection | 10 MiB = 10,485,760 bytes |
| Telegram snapshot | 10 MiB = 10,485,760 bytes |
| Backup | **64 MiB = 67,108,864 bytes** |

Larger backup cap fits retained bases/pending/legacy History archives. Export/restore/reminders/maintenance checkpoints use it. Includes UTF-8 JSON, Base64 expansion, fields, whitespace, auth data. At cap = accept; +1 byte = reject. No guarantee arbitrary malformed data valid or low-memory device processes every under-cap file.

- Count actual stream bytes; provider lengths = hints. Stop at cap+1 even if unknown/misreported. Bound decoded bytes by envelope-derived budget pre-allocation. Never load unbounded stream into String/ByteArray/JSON tree.
- Incremental JSON parse, max nesting 64. Reject duplicate decoded member names (every level, incl. escape aliases), malformed UTF-8/Base64, invalid number types, missing required fields. Count bytes before parsing/PBKDF2. No decompression in formats.
- One file crypto op at a time, off-main, cancellable, all streams closed. Avoid holding envelope + decoded ct + plaintext String + model tree concurrently. Encrypted temp input spoolable only into private backup-excluded storage; deleted after success/failure/cancellation + on abandoned-op recovery. Never stage plaintext passwords/credentials/decrypted backup as unencrypted files.
- Account for provider GCM buffering, ct/pt buffers, parsed records, existing catalog in headroom checks. Bounded buffers + conservative preflight; resource error pre-large-allocation on insufficient headroom. Never rely on catching OutOfMemoryError. Representative low-memory measurements required before claiming large-backup support.
- Decrypted bytes untrusted until final GCM tag verifies. Then validate identity/compatibility/required fields/references/invariants pre-storage-change. Never change active pharmacy/connection/compatibility from unauthenticated input. Authenticated unsupported versions → viewing/recovery-only contract (not destructive import).
- Count final serialized output incl. Base64. Stage/validate pre-success-marking; partial/cancelled/over-cap SAF write = failure (no reminder/checkpoint advance). Limit applies to complete archive incl. legacy History. Resource/size failures preserve data + retained work.

Readers, connection/snapshot writers, staged backup export/restore implemented. Historical device round trips + heap-pressure checks: [validation](../validation.md#focused-backupresourcepdf-evidence--2026-11-12). Current-source/broader-platform verification incomplete; physical/live campaigns stopped per [plan](../plan.md) — verification limits, not deferred implementation. Safeguards/measurements ≠ universal low-memory/large-backup support. Examples below = crypto fixtures, not importable pharmacy data.

## Examples and fixed vectors

[v1-vectors.json](v1-vectors.json): three complete envelopes + exact plaintext UTF-8, public passwords/keys, salts, nonces, AAD hex, ciphertext, tags. Connection fixture includes Arabic; snapshot plaintext includes stable compatibility object. **Crypto-layer fixtures only** — not valid connections/snapshots/backups. No real token/credential/secret; docs/tools outside APK source sets.

Verification (Python `cryptography` dev-only; Java verifier standard JDK crypto):

```sh
python3 tools/verify_crypto_vectors.py --write-java-input /tmp/aqaqeer-public-crypto-vectors.tsv
java tools/VerifyCryptoVectors.java /tmp/aqaqeer-public-crypto-vectors.tsv
```

Results/limits: [validation](../validation.md). Contracts: [readers](READERS.md).

## Backup payload schema 1

Authenticated JSON: `header` + `tables`. Header: `schemaVersion: 1`, local-draft/shared lifecycle, optional active/setup connection payloads, retained compatibility requirements. New initial payload (no earlier dev layouts). Unsupported versions/layouts rejected without application; no dev migrations retained.

`tables` = exactly frozen ordered columns for pharmacy, categories, forms, sections, medications, availability, tombstones, history, snapshot state, pending operations, publication attempts (`backupTables` in `BackupArchive.kt`). Rows = positional cell arrays. Null = JSON null; non-null = array of canonical Base64 segments ≤8,192 UTF-8 bytes. Integers = SQLite decimal text. Member names ≤8,192 chars. Concatenated cell bytes strictly UTF-8 validated pre-application (boundaries may split codepoints). Preserves embedded NUL + large JSON/history. Row order = pending replay order. Local-control/device tables + Keystore records excluded.

Outer v1 envelope/KDF/AAD/limits unchanged. Cell + envelope Base64 both count toward complete-file limit. New archives `"history":[]`, v1 table shape kept. Reader validates legacy History in protected staging, skips on live apply. Same-pharmacy restore preserves local History; confirmed different-pharmacy removes outgoing. Private staging = independently authenticated encrypted chunks + SQLCipher (never plaintext cache). Import GCM buffering budgeted — under-cap file can still fail safely on memory/storage shortage.

Medication row excludes priceMinor/currency. Snapshot-state row: nullable authenticated publishedAt (exact ISO Instant) immediately after slot; restore checks vs confirmed payload (null = unpublished draft). All column changes defined together in backupTables. Room numbering independent of envelope/payload IDs; Room fresh v1, dev DBs/files not upgrade targets. Algorithms/AAD/limits/key handling unchanged.

Attribution-free initial schema: medication/availability timestamps without `updatedBy`; history omits editor ID/name; pending omits author ID/name; snapshot/connection omit publisher/creator. Backup allowlists + nested strict readers use these v1 shapes. Installation-local fetched/session/checklist state excluded. No old-file rewriting/migration.
