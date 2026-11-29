# Operations

## Reviewed pin replacement

During draft setup, verify the group and explicitly confirm removing the reviewed unrelated pin before saving the connection. The action calls Telegram `unpinChatMessage` with that specific message ID, never all pins; messages remain in the group. A newly revealed older pin needs a new verification and confirmation. Existing or damaged bot-owned documents cannot be bypassed.

For a shared pharmacy, use publication review’s explicit pin recovery. After retained-state review and the durable write checkpoint, recovery removes the reviewed unrelated pin, checks for remaining pins, then pins and verifies the replacement. If interrupted, the old pin may already be removed; retain the attempt/pending work and review the actual group before retrying. Cancelling cannot undo external unpinning. Admins must still coordinate publication.

## Current capabilities

Creation, persistent admin authorization, catalog/availability editing, Telegram setup/publication, connection sharing, cached viewing/refresh, encrypted backup/restore and credential maintenance are implemented. Current results and limits belong in [validation](validation.md), remaining checks in [plan](plan.md). Demo requires no credentials; real credentials belong only in protected ignored storage.

## Telegram setup and publishing

Use one dedicated private group and bot, with one bot-owned encrypted pinned document. Setup must validate bot/group identity, permissions and webhook ownership; use challenge-based getUpdates only during setup, with validated manual group-ID fallback. Never silently remove another integration. Bootstrap uploads, rechecks the pin, pins and authenticates read-back before marking the pharmacy shared. An existing pin blocks bootstrap. Missing pins after prior publication require explicit retained-state recovery. Issue connection files only after a confirmed real snapshot. Wire/caption rules are in [readers](crypto/READERS.md).

Reserve group pins for Aqaqeer; restrict member/human-admin pin permission where possible and tell the group owner not to pin other messages. An unrelated pin interrupts refresh but preserves cached data.

For missing/unrelated pins, an authorized admin opens Review → Publish and pin a new snapshot. This action is available with no pending edits. Inspect the retained publication identity/time, review the local catalog/pending changes and acknowledge the warning about unseen remote edits before using the action again to confirm. An unresolved write-started attempt requires a separate reconciliation choice; its candidate is retained in history before replacement. A changed pin or retained catalog requires renewed confirmation. Network, permissions, authentication or damaged snapshot failures must be resolved rather than bypassed. If a valid live snapshot exists, use ordinary refresh/publication. Completion requires authenticated read-back; a timeout is not success.

Admins coordinate one publisher at a time. Telegram offers no guaranteed distributed lock or conditional atomic write; foreground reconnect retry is best effort. Do not post publication announcements or treat local history as a remote audit. Shared bot token/snapshot key do not cryptographically enforce reader rights.

## Backup/restore

Platform automatic backup/device transfer are excluded. The admin hub and onboarding provide explicit backup/restore. `.aqbak` uses an exact, unretained free-text passphrase of at least eight characters, confirmed twice on export. Complete encrypted-envelope cap is **64 MiB (67,108,864 bytes)**; connection/snapshot cap is **10 MiB**. New backups leave History on the phone that recorded it. Size/resource/cancellation/close failures preserve existing data and do not record success. See [formats](crypto/FORMATS.md) for resource constraints and [requirements](requirements.md#11-backup-and-restore) for full workflow/reminder rules.

Capture catalog and tombstones, confirmed base, pending edits, uncertain attempt candidate/base/operation IDs/progress, credentials/key version and verifier consistently. Exclude active device identity, Keystore wrappers and adminMode; retain changes and timestamps without editor attribution. New phones generate a new installation identity and start with empty History. Restore validates older v1 archives and ignores their History rows. Restoring onto the same pharmacy preserves local History. Confirmed replacement with another pharmacy clears the outgoing History.

Validate/decrypt/stage the supported initial payload before transactional replacement; never wipe first. Restore remains local and publication-paused. Reconcile uncertain attempts against live state before acknowledgment/replay. Existing live pharmacy reconciliation or confirmed replacement must preserve the **current live PIN verifier**, including against restored pending PIN changes, and require current-live-PIN authorization before publishing. Observing a changed live verifier revokes restored authorization. Replacement publishes live revision+1 with parent=live publishId; it never rewinds or automatically overwrites the group.

A seven-day in-app reminder counts from first local admin authorization or the latest successful export. Dismissal snoozes seven days; cancelled/failed exports never advance it. Its timestamps are local, excluded from backups and cleared on leave.

After restore, authorize using the backed-up PIN for local work. Confirm the retained group, optionally replacing the token for the same bot. If the live PIN differs, authorize again with that current PIN. Reconciliation never uploads: review the resulting pending changes and publish separately. A different bot/group or unreadable/missing live snapshot cannot silently resume shared publication.

Manual refresh can try an available network even without Android validation; the saved-data indicator and automatic foreground/reconnect triggers still use validated connectivity. Clean devices can catch up across missed revisions; local work, rollbacks and publication branches retain strict review. Multiple stored publication attempts block publishing without deleting them.

## Credential maintenance

Functional and partial interruption evidence exists; remaining acceptance is recorded in [validation](validation.md). Use the admin hub → connection/credential maintenance. Appoint one maintenance admin and pause publication on every other phone until rotation/relocation finishes. Source changes invalidate the fresh-backup receipt; reconcile and export a new backup inside the flow. Maintenance pauses ordinary edits, refresh/reconnect and publication while retaining cached viewing, authorized backup/history and help. Resume the phase shown after interruption. Do not clear app data, replace keys or delete retained staging to bypass recovery. Confirmed Leave explicitly removes this device's maintenance credentials/staging along with local work; it does not undo Telegram actions. Restoring a backup never resumes the exporting device's maintenance journal or authorization.

For same-pharmacy replacement, readers/admins select the new `.aqz`, enter its password, verify the live pharmacy and confirm activation. Different pharmacy UUIDs are rejected. Verification failure/offline use preserves the active connection; cancellation before activation removes only the candidate. Activation downloads again and preserves history, original pending bases and uncertain attempts. Readers receive validated confirmed data without admin rights. An authorized admin explicitly reviews retained intentions/conflicts and authenticates uncertain attempts rather than replaying obsolete transport steps. If the live PIN changed, authorize with that PIN. Finishing review never schedules publication.

For PIN changes, enter the current PIN, new PIN and confirmation, then save/review/publish the normal metadata change. Only this phone's exact authorized change, verified against its retained publication attempt, preserves its authorization, including lost responses. Other live verifier changes revoke authorization. Offline devices are not locked immediately, and no PIN recovery bypass exists.

For rotation/migration, first resolve local pending edits and attempts, start maintenance and authenticate/reconcile the source. Save a **new successful encrypted backup inside this operation** and retain its passphrase separately. The destination must close successfully within the existing complete-envelope **64 MiB** cap; failure, cancellation, earlier backups and reminders do not qualify. Source changes invalidate the receipt and require reconciliation plus another export before proceeding. A backup made outside this wizard does not advance it.

For token/key rotation, retain the source before following the manual BotFather revocation guidance. Enter a replacement token for the same actual bot and group. The app authenticates live data with the old key, then stages a new key/version and publishes at live revision+1 with its parent. Only new-key authenticated read-back enables local activation/completion and later `.aqz` issuance. A failed response leaves resumable protected progress; re-open maintenance and inspect the live result. If the old token was revoked, Cancel cannot restore it: review a verified replacement-token/old-key connection or finish rotation. Unexpected keys/publications require recovery review.

For migration, review source identity and confirm the permission-checked destination bot/private group, which must have no pin. If the source is unavailable, explicitly review retained publication identity/time and the warning about unseen remote edits before backup. Destination publication preserves pharmacy UUID and source revision+1/parent lineage. Before any possible destination publication, cancellation retains the original connection. After a possible pin/media write, reconcile the destination before retry/cancellation; an existing destination publication must be reviewed rather than overwritten. Explicit rollback review requires a currently usable authenticated connection. Never assume a timeout means no remote change occurred.

After verified activation, confirm completion, issue/distribute replacement `.aqz` files and passwords separately, and have recipients use same-pharmacy replacement to retain local work. Reissuing a file/password alone revokes nothing. Rotation cannot recall cached data or old backups. Migration does not erase old snapshots, revoke old bot credentials or stop old devices: coordinate manual source retirement/revocation, otherwise devices may continue publishing a separate obsolete copy. Telegram concurrency remains best effort; coordinate one publisher.

### When someone leaves the pharmacy team

1. Confirm who had this pharmacy’s connection or admin PIN. Remove their Telegram group membership if they had it. Assign one maintenance admin and pause other publishers.
2. Follow the token/key rotation procedure above, including the fresh maintenance backup. If the person knew the admin PIN, change it through the current-PIN flow and publish and verify that change.
3. Issue new connection files for remaining staff, send files and passwords separately, and have staff use same-pharmacy connection replacement. Confirm refresh on the remaining phones.
4. Account for cached catalogs, old backups and copies the former staff member may still hold. Rotation prevents use of the old credentials for future snapshots. It cannot erase copies already held.

## Verification tools

`local/verification/runs` keeps the latest delivery at the top level and older campaigns under `history/`. The evidence manifest (local-only: `../local/verification/manifest.json`) indexes their current paths. Historical result/log files retain their original bytes and execution paths; resolve an old recorded path before opening it:

```sh
python3 local/verification/resolve_evidence.py 'runs/OLD-RUN/results.json'
```

The lookup accepts original absolute paths, project-relative `local/verification/...` paths and manifest-relative paths. For compressed evidence it returns the `.gz` file. The manifest records both the archive hash and the original content hash. For a retired file, consult the manifest’s retirement receipts. Keep the current preview, original failure/interruption evidence and reference mappings during future cleanup.

The single private configuration is `local/verification/credentials/telegram-test-config.local.json`, Git-ignored and mode `0600`. Never log it, token-bearing URLs or credential hashes. Do not copy it into source/assets/APKs. Manifest (local-only: `../local/verification/manifest.json`) inventories retained public artifacts without exposing credentials.

Preflight (local-only: `../local/verification/tools/preflight.py`) resolves credentials relative to its file and performs read-only Telegram identity/group/membership/webhook checks. Integration runner (local-only: `../local/verification/tools/run-real.py`) requires freshly built/installed isolated verification application and test APKs, ADB at `/opt/android-shared/Sdk/platform-tools/adb`, and the authorized dedicated group. It injects a protected temporary configuration, runs the real integration case, and removes only test-recorded Telegram messages/pin and injected phone files. It performs device actions and remote mutations: execute only when those checks are explicitly requested. New output goes to ignored `local/verification/runs/<UTC timestamp>/`, preserving baseline evidence. Documentation cleanup alone does not authorize either script.

## Fresh initial database and file baseline

Production uses Room version 1 and initial shared/file schema version 1, without price/currency or historical development-format upgrades. Earlier development databases/files are unsupported; never wipe an installed database or replace keys to bypass a mismatch. Current export/build instructions belong in [build](build.md), implementation ownership in [architecture](architecture.md), and verification status in [validation](validation.md).

### Portable verification prerequisites

The campaign runners accept `--sdk-root`, `--adb`, `--gradle-user-home` and `--verification-init`. SDK discovery otherwise uses `ANDROID_HOME`/`ANDROID_SDK_ROOT`; adb can use the SDK or PATH. Explicit cache paths must already exist and be accessible. Missing SDK/tools/init scripts fail before campaign work; they never trigger downloads or replacement caches. The private campaign init script remains a separately retained prerequisite and supplies verification-only package isolation; the ordinary app Gradle variants do not supply those IDs. Existing phone apps/data, target-serial binding and ownership/cleanup rules remain mandatory. No campaign is resumed by these portability changes.
