# Reader and wire contracts

## Envelope reader

`EnvelopeReader` = bounded in-memory codec (snapshot/connection reads + crypto fixtures). Production backup export/restore uses chunked `V1BackupEnvelope` ([architecture](../architecture.md#encrypted-backup-and-restore)). Accepts explicit connection/backup domain (CharArray password) or snapshot (32-byte key). Input staged into own subdir under caller-provided private backup-excluded root (Android: `Context.noBackupFilesDir`; device checks: random test subdir). No decrypted data to disk.

Actual bytes counted (≠ `available()`/metadata); stop at cap+1 (10 MiB connection/snapshot, 64 MiB backup). Staging completes pre-parse/PBKDF2/decryption. Process-wide mutex serializes ops incl. cleanup. Cancellation closes even queued input. Stages removed on success/failure/cancellation; abandoned owned names removed next op or `cleanupAbandoned()`. Unrelated files retained. Startup/import requests abandoned cleanup.

Memory preflight: reserve 16× staged length + 64 KiB vs 75% available heap after 16 MiB reserve (JCA copies, decoded arrays, UTF-16 keys, duplicate sets; no universal large-backup claim). May reject under-cap file for resources. Streams JSON/Base64 (no full encoded String/tree retained); JCA call + authenticated payload bounded arrays. In-memory limits ≠ chunked backup codec; measurements/limits: [validation](../validation.md).

`StrictJson`: one root object, no payload tree. Rejects duplicate decoded keys (every object), malformed UTF-8, control chars, invalid Unicode escapes/surrogates, trailing data/commas, malformed numbers, nesting >64. Number tokens >1024 chars → resource-limit failure. Base64 decoder: canonical alphabet/padding/unused bits validated incrementally. Envelope field set/lengths/integer version/iteration/fixed KDF checked pre-derivation.

PBKDF2-HMAC-SHA256 exactly 200,000/256-bit. Connection passwords: Arabic/Persian numeric → ASCII; issuance+reading ≥4 digits (existing valid kept); secure 16-digit generation offered. Backup passphrases exact Unicode/whitespace (8 code points default count). Unpaired surrogates rejected. Caller arrays unchanged; owned password/key/decrypted buffers cleared where codec controls. Provider-internal copies not claimed erased.

API 23–25: same 256-bit block via platform HMAC-SHA256 over validated UTF-8 password. API 26+: `PBKDF2WithHmacSHA256`. Also serves PIN verifier (own iteration constant).

AES-GCM: [v1 domains/AAD](FORMATS.md); authentication completes pre-payload-validation/return. Wrong password/key/changed data → same `AUTHENTICATION` category. Other codes: unsupported settings, invalid structure/credentials, size, resource, IO, unavailable crypto. Provider/IO messages never forwarded. Cancellation rethrown. Result lost in cancellation/dispatch-back/input-close failure → closed, owned plaintext cleared ([withContext contract](https://kotlinlang.org/api/kotlinx.coroutines/kotlinx-coroutines-core/kotlinx.coroutines/with-context.html)). Ordering: [Android Cipher API](https://developer.android.com/reference/javax/crypto/Cipher).

`AuthenticatedJson` closeable; bytes via scoped UTF-8 Reader. Means authentication + JSON syntax succeeded — **not** pharmacy/schema/compatibility/invariants. Caller validates pre-apply. Import/snapshot clients validate pre-apply. Writers + staged backup implemented; evidence/limits: [validation](../validation.md).

## Payload reader

`PayloadReader` consumes+closes `AuthenticatedJson` (success/failure/cancellation). Results carry authenticated domain (backup/connection ≠ snapshot). Envelope crypto + staging cleanup + decoding share one mutex. Off-main decode; cancellation checks during stream reads/header scans + pre-return. Strict syntax/duplicate validation + [kotlinx.serialization stream decoding](https://kotlinlang.org/api/kotlinx.serialization/kotlinx-serialization-json/kotlinx.serialization.json/decode-from-stream.html); no second complete plaintext String/tree.

Extra preflight: reserve 32× authenticated length + 64 KiB vs 75% heap after 16 MiB reserve (rejection safeguard, not low-memory guarantee). Model lists + invariant sets in memory. Backups deliberately unsupported here.

## Connection contract

V1 payload exactly: `schemaVersion`, `pharmacyId`, `pharmacyName`, `botToken`, `groupId`, `snapshotKey`, `keyVersion`, `createdAt`. No wire defaults. `schemaVersion`=1; `keyVersion` positive int; `groupId` negative signed 64-bit (Telegram group); `createdAt` Instant string. `snapshotKey` canonical padded standard Base64 = exactly 32 bytes. Pharmacy ID canonical lowercase UUID; name/token trimmed nonblank. Token checks structural only (Telegram validates at verify/activate).

Optional expected pharmacy ID (same-pharmacy replacement). Replacement/join authorization = repository responsibility. Candidates never include role/PIN/device authorization. `ConnectionCandidate`: no generated data-class `toString`; owned key wiped on close/dispatch-back cancellation. `copySecrets()` = caller-owned copy (caller clears). Immutable token/Base64 strings + serializer copies not claimed erased.

## Snapshot contract

Supported v1 root exactly: `compatibility`, `revision`, `publishId`, `parentPublishId`, `basedOnRevision`, `publishedAt`, `pharmacy`, `categories`, `forms`, `sections`, `medications`, `availability`, `tombstones`. Arrays required even empty. Records reuse serializable models (optional/defaulted fields); pharmacy schema/min-app/key metadata explicitly supplied. No attribution fields. No local history/pending/attempts/credentials/device authorization as root fields.

Stable observation scan requires revision/publishId/publishedAt (supported + unsupported schemas) w/o materializing future entities. `RequiresUpdate` carries these (caption checks). Compatibility = exactly 3 positive ints: `schemaVersion`, `minVersionCode`, `keyVersion`. First scan reads it + `pharmacy.pharmacyId`, skipping future entities unserialized. Pharmacy/key-version mismatch rejected pre-compatibility-observation. Unsupported schema / higher min-app → `RequiresUpdate` (no catalog candidate). Unsupported never applied; repositories persist requirements + enforce restrictions.

Supported: second bounded scan checks explicit int pharmacy/publication metadata pre-typed-decoding. Pharmacy compatibility metadata must match stable header. Publications: positive revision, `basedOnRevision = revision − 1`, UUID publishId, distinct UUID parent (revision >1); revision 1 null parent. Migration source+1 lineage fits. Read client checks caption; refresh applies lineage policy ([architecture](../architecture.md)).

Catalog validation reuses `CatalogRules`: sections, protected fallbacks, normalized taxonomy names, unique IDs/pairs, references, ≥1 trimmed scientific name (genericAr/genericEn), optional commercial (nameAr/nameEn), required strength, expiry threshold, timezone, fixed PIN iterations. Boundary: canonical entity UUIDs, canonical 16-byte PIN salt/32-byte verifier hash, unique tombstone composites + nonblank trimmed entity types. Domain commands interpret tombstone types + implement conflict/rebase.

Domain/serialization errors → stable codes. Cancellation propagates. Repositories own persistence/authorization; reader returns candidates only.

## Telegram caption and stable header

Caption = exactly 4 LF lines, no trailing newline:

```text
aqaqeer:v1
revision=1
publishId=00000000-0000-4000-8000-000000000123
publishedAt=2026-11-09T12:00:00Z
```

Metadata only. Revision positive canonical decimal Long; publishId canonical lowercase UUID; publishedAt canonical Instant.toString(). Extra lines/whitespace, alternate numeric spellings, malformed fields rejected. Caption equality with authenticated revision/ID/instant mandatory; never authority alone. Writers use SnapshotCaption.encode.

Encrypted v1 stable header requires revision/publishId/publishedAt + compatibility + pharmacy.pharmacyId (even unsupported entity schema). PayloadReader reads w/o materializing future entities. RequiresUpdate carries publication identity (caption mismatch cannot activate compatibility observation). Supported metadata also checked vs typed decoding. Public crypto fixtures remain incomplete domain payloads.

## Telegram resource and transport limits

API metadata: actual bytes ≤256 KiB+1; strict UTF-8/JSON/duplicate keys; bounded tree. Preflight 64× byte count + 64 KiB vs 75% heap after 16 MiB reserve. Unknown API fields allowed; required consumed fields strict types. Download bytes vs 10 MiB cap; EnvelopeReader independently enforces. Provider/file sizes untrusted.

Official HTTPS host only constructed. Token syntax constrained pre-URL; getFile paths reject traversal/escaped segments/query/host substitutions/unrecognized chars. Redirects + HTTP caching disabled; non-identity encodings rejected; platform TLS retained. Error bodies/token URLs/provider messages never forwarded/logged. Stable categories (credentials/access/rate-limit/network/format/resource/changed-document); no auto-retries/publication endpoints on read adapter. Setup/write adapters separate.

Read + setup/write adapters classify HTTPS handshake with confirmed missing trust anchor as certificate trust failure (localized message: outdated device trust store possible cause). Reader refresh/publishing omit short auto-retry for it. Platform cert/hostname validation still govern. [Android TLS guidance](https://developer.android.com/privacy-and-security/security-ssl#unknown-ca)

Timeouts: connect/read 15 s; cooperative 60 s per-request elapsed check between IO steps (not hard interrupt for blocking IO). Download streams capture caller's cancellation context (not completed dispatch child). Streams disconnect on close/failure; closed if cancellation discards opened stream on dispatch-back.

Cancellation cooperative between chunks/provider calls; blocking streams/JCA may delay. Persistence: [architecture](../architecture.md). Checks: [validation](../validation.md).

## Initial medication contract

Initial snapshots: ≥1 scientific name required, optional commercial names permitted, no price/currency fields. Earlier dev payloads not compatibility targets. CatalogRules validates complete references pre-application; UI fallback labels never replace validation. Connection/encryption unchanged.

Attribution-free definitions = initial v1 baseline. Earlier dev payloads with attribution incompatible, rejected by strict readers; no compatibility reader/conversion. Operational installation IDs, operation IDs, publication lineage remain distinct from editor attribution.
