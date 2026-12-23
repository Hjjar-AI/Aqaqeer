# Operations

## Reviewed pin replacement

During draft setup, verify the group and explicitly confirm removing the reviewed unrelated pin before saving. Action calls Telegram `unpinChatMessage` with that specific message ID only (never all pins; messages remain). A newly revealed older pin needs new verification + confirmation. Existing/damaged bot-owned documents cannot be bypassed.

Shared pharmacy: use publication review's explicit pin recovery — after retained-state review + durable write checkpoint, remove reviewed unrelated pin, check remaining pins, then pin + verify replacement. If interrupted, old pin may already be removed: retain attempt/pending work, review actual group before retrying. Cancelling cannot undo external unpinning. Admins still coordinate publication.

## Current capabilities

App actions: [Arabic guide](user-guide-ar.md). Executed evidence: [validation](validation.md).

## Telegram setup and publishing

One dedicated private group + bot, one bot-owned encrypted pinned document. Setup validates bot/group identity, permissions, webhook ownership; challenge-based `getUpdates` only during setup (+ validated manual group-ID fallback). Never silently remove another integration. Bootstrap uploads, rechecks pin, pins, authenticates read-back before marking pharmacy shared. Existing pin blocks bootstrap. Missing pin after prior publication → explicit retained-state recovery. Issue connection files only after a confirmed real snapshot. Wire/caption rules: [readers](crypto/READERS.md).

Reserve group pins for Aqaqeer; restrict member/human-admin pin permission where possible; tell owner not to pin other messages. Unrelated pin interrupts refresh but preserves cached data.

Missing/unrelated pin: authorized admin opens Review → Publish and pin a new snapshot (available with no pending edits). Inspect retained publication identity/time, review local catalog/pending, acknowledge unseen-remote-edits warning before confirming. Unresolved write-started attempt needs separate reconciliation choice; candidate retained in history before replacement. Changed pin/catalog → renewed confirmation. Network/permission/authentication/damaged-snapshot failures must be resolved, never bypassed; valid live snapshot → ordinary refresh/publication. Completion requires authenticated read-back; timeout ≠ success.

Coordinate one publisher at a time. Telegram has no guaranteed distributed lock/conditional atomic write; foreground reconnect retry is best-effort. No publication announcements; local history isn't a remote audit. Shared bot token/snapshot key don't cryptographically enforce reader rights.

## Backup/restore

1. **Export.** Admin hub; exact separate passphrase ≥8 characters, confirmed twice; keep separately. Encrypted limit 64 MiB (67,108,864 bytes). Success = full write + closed destination. Seven-day reminder counts from first local authorization or latest success; dismissal snoozes 7 days; failed/cancelled exports leave it unchanged. Local timestamps excluded from backups, cleared on leave.
2. **Restore locally.** Onboarding or Admin hub; confirm replacement, type current pharmacy name when prompted. App validates before replacing. History stays on recording device; same-pharmacy restore preserves it; confirmed different-pharmacy replacement clears outgoing History; legacy archived History ignored. New phones get new installation identity.
3. **Authorize + confirm group.** Backed-up PIN for local work. Shared pharmacy: verify retained group, optionally replace token for same bot (different bot/group → credential maintenance). Missing/unreadable live snapshot leaves shared publication paused.
4. **Reconcile before publishing.** Check uncertain attempts vs live state before retry; live PIN differs → authorize with current PIN. Reconciliation/confirmed replacement retain live verifier (incl. backup with pending PIN change). Publish separately after review; replacement advances from live revision + parent.

Platform automatic backup/device transfer excluded. Archive contents/exclusions/staging: [backup contract](requirements.md#11-backup-and-restore), [file formats](crypto/FORMATS.md). Manual refresh may try available unvalidated network; automatic triggers require validated connectivity. Clean devices catch up across missed revisions. Local work, rollback, publication branches, multiple attempts: [sync guards](requirements.md#8-sync-and-publishing).

## Credential maintenance

Interruption evidence exists; remaining acceptance in [validation](validation.md). Admin hub → connection/credential maintenance. Appoint one maintenance admin; pause publication on every other phone until rotation/relocation finishes. Source changes invalidate fresh-backup receipt (reconcile + new export inside flow). Maintenance pauses ordinary edits, refresh/reconnect, publication; retains cached viewing, authorized backup/history, help. Resume the phase shown after interruption. Never clear app data, replace keys, or delete retained staging to bypass recovery. Confirmed Leave removes this device's maintenance credentials/staging + local work (does not undo Telegram actions). Restoring a backup never resumes the exporting device's maintenance journal/authorization.

Same-pharmacy replacement: select new `.aqz`, enter password, verify live pharmacy, confirm activation; different pharmacy UUIDs rejected. Verification failure/offline preserves active connection; pre-activation cancellation removes only candidate. Activation re-downloads; preserves history, original pending bases, uncertain attempts. Readers get validated confirmed data without admin rights. Admin explicitly reviews retained intentions/conflicts and authenticates uncertain attempts (never replay obsolete transport steps). Live PIN changed → authorize with that PIN. Finishing review never schedules publication.

PIN changes: current PIN + new PIN + confirmation → save/review/publish as normal metadata change. Only this phone's exact authorized change, verified vs its retained publication attempt, preserves authorization (incl. lost responses); other live verifier changes revoke it. Offline devices not locked immediately; no PIN recovery bypass.

Rotation/migration: resolve local pending edits/attempts first; start maintenance; authenticate/reconcile source. Save **new successful encrypted backup inside this operation** (passphrase retained separately). Destination must close within existing 64 MiB complete-envelope cap; failure/cancellation/earlier backups/reminders don't qualify; source changes invalidate receipt (reconcile + re-export). Outside-wizard backups don't advance it.

Token/key rotation: retain source before following manual BotFather revocation guidance. Replacement token must be for same actual bot/group. App authenticates live data with old key → stages new key/version → publishes at live revision+1 with parent. Only new-key authenticated read-back enables local activation/completion and later `.aqz` issuance. Failed response leaves resumable protected progress — reopen maintenance, inspect live result. Old token revoked: Cancel cannot restore it (review verified replacement-token/old-key connection or finish rotation). Unexpected keys/publications → recovery review.

Migration: review source identity; confirm permission-checked destination bot/private group with **no pin**. Source unavailable → explicitly review retained publication identity/time + unseen-remote-edits warning before backup. Destination preserves pharmacy UUID + source revision+1/parent lineage. Cancellation before any possible destination publication retains original connection; after possible pin/media write, reconcile destination before retry/cancel (existing destination publication reviewed, never overwritten). Rollback review requires currently usable authenticated connection. Timeout never proves no remote change.

After verified activation: confirm completion, issue/distribute replacement `.aqz` files + passwords **separately**; recipients use same-pharmacy replacement (retains local work). Reissuing file/password alone revokes nothing. Rotation can't recall cached data/old backups. Migration doesn't erase old snapshots, revoke old bot credentials, or stop old devices — coordinate manual source retirement/revocation or devices may keep publishing an obsolete copy. Telegram concurrency best-effort; one publisher.

### When someone leaves the pharmacy team

1. Confirm who held this pharmacy's connection/admin PIN. Remove their Telegram group membership if held. Assign one maintenance admin; pause other publishers.
2. Run token/key rotation above incl. fresh maintenance backup. Knew the admin PIN → also change it via current-PIN flow, publish + verify.
3. Issue new connection files for remaining staff; files/passwords separately; staff use same-pharmacy replacement. Confirm refresh on remaining phones.
4. Account for cached catalogs, old backups, copies the former member may hold. Rotation blocks old credentials for future snapshots; it cannot erase copies already held.

## Verification tools

Local index: `local/verification/README.md`. Current hosted evidence: `runs/current/`. Retained files/receipts: `local/verification/manifest.json`. Resolve an old recorded path before opening:

```sh
python3 local/verification/resolve_evidence.py 'runs/OLD-RUN/results.json'
```

Lookup accepts original absolute paths, project-relative `local/verification/...`, manifest-relative paths; compressed evidence returns archive path. `--extract` with original path for indexed ZIP/tar.xz members; `gzip -dc` for resolved `.gz`. Manifest records archive hash + original content hash; retired files → manifest retirement receipts. Keep current preview, original failure/interruption evidence, reference mappings through future cleanup.

Single private config: `local/verification/credentials/telegram-test-config.local.json` (Git-ignored, mode `0600`). Never log it, token URLs, or credential hashes; never copy into source/assets/APKs. Manifest (`local/verification/manifest.json`, local-only) inventories public artifacts without credentials.

Preflight (`local/verification/tools/preflight.py`, local-only) resolves credentials relative to itself; read-only Telegram identity/group/membership/webhook checks. Integration runner (`local/verification/tools/run-real.py`, local-only) requires freshly built/installed isolated verification + test APKs, ADB at `/opt/android-shared/Sdk/platform-tools/adb`, authorized dedicated group. Injects protected temp config, runs real case, removes only test-recorded Telegram messages/pin + injected phone files. Performs device actions + remote mutations — only when explicitly requested. New output → ignored `local/verification/runs/<UTC timestamp>/`, baseline evidence preserved. Documentation cleanup alone authorizes neither script.

## Fresh initial database and file baseline

Production: Room v1 + initial shared/file schema v1, no price/currency, no historical development-format upgrades. Earlier development databases/files unsupported; never wipe an installed database or replace keys to bypass mismatch. Build/export: [build](build.md). Ownership: [architecture](architecture.md). Status: [validation](validation.md).

### Portable verification prerequisites

Runners accept `--sdk-root`, `--adb`, `--gradle-user-home`, `--verification-init`. SDK discovery otherwise `ANDROID_HOME`/`ANDROID_SDK_ROOT`; adb via SDK or PATH. Explicit cache paths must exist + be accessible. Missing SDK/tools/init fails before campaign work — never triggers downloads/replacement caches. Private campaign init remains separately retained prerequisite (verification-only package isolation; ordinary Gradle variants don't supply those IDs). Phone apps/data, serial binding, ownership/cleanup rules mandatory. No campaign resumed by portability changes.
