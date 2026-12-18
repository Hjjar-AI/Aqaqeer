# Product requirements

This is the product and acceptance contract. See [plan](plan.md) for remaining work and [validation](validation.md) for executed checks.

[Access and onboarding](#3-access-model-and-device-lifecycle) · [Data and publishing](#8-sync-and-publishing) · [Medication and UI behavior](#9-medication-behavior-and-presentation) · [History and reports](#10-history-import-exports-updates) · [Backup and restore](#11-backup-and-restore) · [Credential maintenance](#12-credential-maintenance)

## 1. Working agreement

Follow the [repository working rules](../AGENTS.md). Explain decisions clearly for a beginner, preserve settled requirements, and raise questions when an answer materially changes scope, security, destructive actions or architecture. Keep work in this repository and report observed results, limitations and run instructions.

Choose compatible stable dependencies, verify official guidance, pin versions and explain meaningful deviations.

**Confirmed publishing model:** admins coordinate so only one publishes at a time. Keep Telegram-only v1. Publishing is best effort, with no guaranteed distributed lock or atomic conditional write. Reconnection may automatically resume queued publishing; if another admin is publishing, admins must coordinate to avoid overlap. Do not claim guaranteed concurrent writes.

## 2. Product and scope

Android app for one pharmacy per phone, fewer than 100 medications and approximately 60 trusted users. Shows medication availability by section. V1 has an Arabic-only interface with full RTL; English medication names and other specified English data fields remain supported with correct bidi handling. No interface language selector or English interface is included in v1. Information only; no patients, prescribing, quantities, billing, or inventory transactions.

Distribution is ordinary APK file sharing through messaging, file transfer, or similar channels. No hosted download link or online release service is required. Users manually install shared updates; updates must retain the package name and signing identity. Telegram private group and one bot hold the shared encrypted snapshot. Offline viewing and local admin editing work. No server or LAN transport in v1.

Use 1–5 sections, initially one starter section. Preserve independent medication statuses for each section.

## 3. Access model and device lifecycle

Reader is the default after importing a connection file. Reader can browse, search, filter, refresh, and explicitly import replacement connection credentials for the same pharmacy as described in section 12. This connection-only action never grants admin authorization. Admin mode enables catalog/availability editing, history, imports/exports, backup/restore, connection issuance, and credential maintenance, subject to the unsupported-version restrictions in section 10.

Readers have no PIN or app lock. One-time promotion of a reader phone to admin uses a pharmacy-wide numeric PIN of at least four digits and a salted PBKDF2-HMAC-SHA256 verifier, 200,000 iterations. Store the verifier in shared pharmacy metadata; never store the PIN. Reader must first sync the verifier. Failed promotion and current-PIN change attempts share a protected local increasing delay based on elapsed time, independent of wall-clock adjustments. Preserve it across process restarts; after reboot conservatively restart the outstanding delay. Reset delay after successful verification. This slows casual attempts, not offline guessing.

Admin authorization is device-local and persists across ordinary restarts and backgrounding. An admin phone opens directly with browsing and editing available, without repeated PIN, biometric, or device-credential prompts. There is no routine switch to Reader mode or Lock admin mode action. Authorization ends on leaving or restore; observing a changed shared admin PIN verifier also requires reauthorization as described in section 12, except for the initiating phone after its own PIN change is verified as published. Setup creator starts as admin. A local random device ID identifies this installation for authorization/recovery only. Do not collect editor names or record editor/publisher attribution.

This is a trusted-user model: all connected devices have the same bot credentials and snapshot key. Reader/admin restrictions are enforced in UI and domain commands, not by Telegram. Readers with technical access can extract credentials, inspect shared metadata/verifiers, and forge writes. Do not claim cryptographically enforced reader permissions or confidential shared metadata. If either is required, stop and redesign credential separation.

Leave pharmacy clears app-owned pharmacy data, pending edits, keys, credentials, cached import copies, and its pharmacy-scoped selected-section preference. It cannot erase the user's original externally shared files. Warn about pending edits on any device; require typed pharmacy name for an admin. Reader may leave after confirmation. Explain that Telegram data and externally exported files remain.

## 4. Onboarding

Entry choices: create pharmacy, join with `.aqz`, restore `.aqbak`.

Create: pharmacy name, timezone (default Asia/Damascus), admin PIN confirmed twice, one section, protected system entities and form seeds. Validate before accepting submission. Once accepted, show creation progress in place of PIN inputs while transferring/clearing their UI values; do not show required/mismatch errors caused by that clearing. Invalid input remains available for correction. On operation failure keep the actionable error and request fresh PIN entry without immediately marking empty fields invalid; prevent repeated submissions while busy. Allow local admin setup offline. Show “Local draft — not shared” until Telegram setup and first publish finish.

Telegram setup: guide BotFather token creation; validate `getMe`; create a dedicated private group; add bot as administrator with message/document and pin permissions. Setup and operating guidance reserve pins for Aqaqeer and advise restricting human pinning where possible. Discover group via `getUpdates` only during setup, using a fresh user-sent setup command with a random challenge. Show the group name and request confirmation. Only one setup device polls. Check for a webhook and explain conflicts; never silently remove an existing integration. Include a validated manual group-ID fallback if discovery fails. If setup finds a positively unrelated pinned message, offer an explicit confirmation to unpin that exact reviewed message and recheck the group before saving setup. Never clear all pins or use this action to bypass a bot-owned document, authentication failure or damaged snapshot. Unpinning leaves the message in Telegram and is not undone by cancelling setup; another older pin requires a fresh review.

Offer “Publish empty pharmacy now?” default Later. Checklist: add medication, optionally categories, finish Telegram setup, publish. Connection issuance requires one successful published snapshot.

Join: import through SAF or Android file-open intent, enter file password, validate/decrypt into a temporary candidate, then verify first snapshot. Never replace an already configured pharmacy through import. Same-pharmacy credential replacement is an explicit maintenance action. Offline join can save a pending connection, but cannot show medication data until first valid sync.

Restore follows section 11. Explain recovery depends on retained devices/backups and Telegram credentials; losing one phone alone is not necessarily total loss. Forgotten backup passphrases cannot be recovered by the app.

## 5. Local storage and persistent admin authorization

Room + SQLCipher holds pharmacy data; random database key is wrapped with Android Keystore AES-GCM. Keep credentials behind a SecureStore abstraction using Keystore-protected encrypted storage. DataStore stores non-secret preferences only. Exclude secrets, database, and key blobs from platform automatic backup; use explicit encrypted backups.

Persistent authorization follows section 3: no routine lock/session timeout or repeated unlock, current PIN required for PIN changes, and no restored admin authorization.

Keep the catalog database Keystore wrapper available without user authentication. Persist device-local admin authorization in protected app storage and enforce it in domain commands as well as UI. Keystore invalidation shows a recovery flow, never a silent wipe.

Screenshots are allowed. Keep secrets out of APKs, logs, crash reports, clipboard diagnostics and error URLs; section 11 specifies backup exclusions.

### Initial compatibility baseline

The fresh Room schema and revised connection/snapshot/backup contracts are initial version 1. No development-version conversion or migration is supported. Reject incompatible existing storage/files without wiping or silently accepting them. No editor attribution is collected, stored or exported, including pending operations, publication metadata and protected staging. Keep timestamps, operation IDs, publication lineage and installation-bound PIN authorization. Derived timestamp ties use `(authoredAt, operationId)` and never resolve business conflicts.

## 6. File formats

Connection `.aqz` and backup `.aqbak` use versioned encrypted JSON envelopes:

`v, kdf, iter, salt, nonce, ct, tag`.

v1: PBKDF2-HMAC-SHA256, 200,000 iterations; random 16-byte salt; AES-256-GCM; random 12-byte nonce; separate 16-byte authentication tag; standard Base64 for binary values. AES key is 32 bytes. AAD is UTF-8 `aqz:v1` or `aqbak:v1` followed by raw salt then raw nonce. Snapshot encryption uses the shared random 32-byte snapshot key directly. Its exact envelope is `v, nonce, ct, tag`, with integer `v=1`, standard Base64 binary fields, a fresh random 12-byte nonce, and a separate 16-byte tag; it has no salt or KDF fields. Snapshot AAD is UTF-8 `aqsnapshot:v1` followed by the raw nonce.

Its encrypted JSON payload includes a stable `compatibility` object containing `schemaVersion`, `minVersionCode`, and `keyVersion`; authenticate before trusting these fields. Reject duplicate JSON keys and malformed or missing required fields. Before M3 implementation, document example envelopes and fixed crypto test vectors for all three domains, including cross-domain rejection.

Validate version, fixed v1 KDF settings, lengths and payload structure; never accept unbounded attacker-provided iterations. Complete encrypted input/output envelopes, including Base64 overhead, are capped at 10 MiB for connections/snapshots and **64 MiB (67,108,864 bytes)** for backups. Enforce actual bytes even with unknown/inaccurate stream lengths; reject oversized input/output with a clear error. Legacy v1 archives containing History use that same separate cap and the [bounded-resource safeguards](crypto/FORMATS.md); never report an export successful if its v1 reader cannot accept it. Wrong password/authenticated corruption share “Incorrect password or damaged file”; unsupported format is distinguished before decryption.

`.aqz` payload: schemaVersion, pharmacyId (UUID), pharmacyName, botToken, groupId (64-bit), snapshotKey (32 bytes), keyVersion, createdAt. No role, admin PIN, backup passphrase, device identity, or unlocked state. Ask for a new file password at issuance; do not retain plaintext passwords. Minimum four numeric digits; accept Arabic digits and normalize to ASCII. Explain that short numeric passwords have limited resistance to offline guessing.

Backup passphrase: free text, at least eight characters; do not trim or silently normalize it. Never store it. Include payload schema and export timestamp.

Changing the file password re-encrypts newly issued files only; existing devices and old credentials remain usable. Actual lockout requires Telegram token revocation plus a new snapshot key. See section 12.

## 7. Data model and invariants

All shared entities have stable UUIDs. Timestamps are UTC instants; business dates are Gregorian LocalDate. Pharmacy timezone defines “today,” including exports. Local display preferences never change shared dates.

Shared records:

- Pharmacy: pharmacyId, name, timezone, schemaVersion, adminPinVerifier (salt/iterations/hash), minimum supported app version, keyVersion.
- Category/Form: id, nameAr, nameEn?, orderIndex, isSystem.
- Section: id, nameAr, nameEn?, orderIndex, isActive.
- Medication: id, nameAr?, nameEn?, genericAr?, genericEn? (at least one scientific name required), brand?, formId, categoryId, strength, note?, expiryDate?, expirySoonThresholdDays (default 60), createdAt, updatedAt.
- Availability: unique (medicationId, sectionId), status AVAILABLE/LOW/OUT, updatedAt.
- Tombstone: entityType, entityId, deletedAt, operationId. Retain for v1 at this scale; these are synchronization records, not visible catalog items.

Local-only records:

- HistoryEntry: id, operationId?, entityType, entityId, entityName, field, oldValue, newValue, editedAt, observedAt?, publishedRevision?. Remote observations use a separate observation time; history records changes without tracking people.

- DeviceIdentity: installation UUID, displayName, adminMode, createdAt, lastSeenAt.
- ConnectionSecrets: botToken, groupId, snapshotKey, keyVersion.
- SnapshotState: confirmed snapshot/base, authenticated publishedAt?, revision, publishId, pinnedMessageId, documentFileId, documentFileUniqueId, lastSuccessfulSyncAt, and separately retained authenticated compatibility requirements that currently restrict this installation.
- PendingOperation: UUID, transactionId, target entity/field, base value, intended value, author/time, basePublishId.
- PublishAttempt: stable publishId, retained base payload, candidate payload, included operation IDs, transport progress including uploaded file/message IDs.

Maintain confirmed shared state separately from pending edits. Visible admin data is confirmed state plus pending edits, clearly labeled when unpublished. Reader devices display confirmed state only. Admin devices do not routinely switch roles. Remote refresh must not erase pending changes.

System category Uncategorized and form Other have fixed IDs, localized names, and cannot be renamed/deleted. Categories initially contain only Uncategorized. Do not offer or seed any other starter categories; admins create their own. Seed 15 forms: Tablet, Capsule, Syrup, Suspension, Injection, Drops, Cream, Ointment, Suppository, Inhaler, Patch, Sachet, Spray, Gel, Other.

Names are trimmed and required when specified. Medication nameAr/nameEn are optional commercial names; genericAr/genericEn are scientific names, with at least one nonblank scientific name required. Blank optional names are null; strength remains required text. The scientific identity leads throughout browsing, editing, history, conflict review and reports, followed by strength/form and optional commercial names. Apply this invariant consistently to commands, CSV import, snapshots and backups; never fabricate a missing name or translation.

Taxonomy/section names must be unique under the existing name normalization within their type; the expanded search-only rule for standalone ء does not change uniqueness. Manual editing and CSV share duplicate identity: overlapping normalized scientific/commercial names, the same form ID, and a strength key that normalizes digits, ignores whitespace and case, and never converts units. The normalized brand, Arabic commercial name and English commercial name must also match, treating blank and absent as the same. A difference in any of these optional fields distinguishes products sharing scientific name, strength and form, without duplicate confirmation. Thus `500mg`, `500 mg`, and `٥٠٠ mg` match, while different strengths/forms remain distinct. Warn and require explicit continuation for exact duplicates; never merge IDs silently.

New saves normalize strength digits and collapse whitespace without rewriting existing catalogs in bulk.

The fresh initial contract is Room version 1 and snapshot/backup payload schema 1, without price/currency in models, storage, wire, CSV headers/clearing, reports or validation. Prior development upgrade code/exports are removed; earlier installations/files have no upgrade/import guarantee. Never delete installed databases/keys, enable destructive fallback or change app version/counters as part of this reset. Generated-export/delivery evidence belongs in validation.

Deletion commands require the target to exist and otherwise return a clear error without creating work or tombstones. Taxonomy forms clear the deletion checkbox and typed name on row/type changes, New and successful save/delete; blank section forms default to active and existing selections load their saved value. Deleting category/form atomically reassigns linked medications to its fallback, records per-medication changes plus one deletion summary, and writes a tombstone. Medication delete removes visible medication and availability, preserves history and tombstone. Section delete cascades availability, requires typed name, and cannot remove the final section. Deactivation preserves availability; all sections may be inactive with an explicit closed-sections state.

Creation atomically initializes explicit AVAILABLE pairs in every existing section with history/pending work. Editing existing medications preserves availability; missing or later-added-section pairs display OUT. AVAILABLE/LOW/OUT are the only supported states in storage, CSV, snapshots, backups and all editors. The former fourth state is removed from this undeployed initial format; no conversion or migration is provided. New Add/Edit drafts and blank/omitted-form CSV creates use seeded Tablets by ID, falling back to Other if absent; existing forms, restored drafts and explicit CSV choices retain their values.

## 8. Sync and publishing

### Transport contract

Dedicated private group, one stable bot-owned pinned document message. Reserve its pin for Aqaqeer; unrelated/missing pins are detected as invalid. Caption is a discovery hint containing app marker, revision, publishId, and time. Authenticated payload is authoritative; caption/payload disagreement is an error, never a reason to accept data blindly.

Telegram operations: getMe, getChat, getFile, sendDocument, editMessageMedia, pinChatMessage, targeted unpinChatMessage; setup-only getUpdates/getWebhookInfo. Verify permissions during setup. Do not use getUpdates as a publish lock or replicated history feed. Do not post human publication notices or change summaries in v1. Candidate document uploads still create transport messages; these are not announcements and may remain for manual cleanup.

Snapshot: stable v1 compatibility header plus revision, publishId, parentPublishId, basedOnRevision, publishedAt, pharmacy metadata, entities and tombstones. History is device-local and excluded entirely from shared snapshots. No connection credentials, device unlocked state, or plaintext passwords in snapshot.

UUIDs identify publications; they do not establish causal ordering. Parent identity detects competing publications. Do not resolve a divergent branch by trusting device clock or UUID order.

### Read

On a configured Reader device, background work and foreground entry share one saved deadline. After each successful check, including an unchanged snapshot, pick a fresh random delay of 12–14 hours. Opening the app can run an overdue check. Earlier openings use the saved catalog. Keep one scheduled job and coalesce concurrent requests. Android and network availability may delay background execution.

Reader manual refresh is available 20 minutes after the most recent actual Reader check started, even if it succeeded or failed. Offline taps and callers joining a running check leave the deadline alone. Show the remaining wait for a blocked manual check. Manual checks may use an available network even without Android validation; automatic checks require validated connectivity. Pause while leaving, restoring or in maintenance.

After a temporary failure, allow one automatic retry after a randomized 5–7 minutes, even during the manual cooldown. A retry that contacts Telegram restarts the manual cooldown. Every Reader path honors Telegram's `retry_after`, with additional jitter on the automatic rate-limit retry. If the retry fails, return to the normal schedule. A missing pin is checked on the normal schedule. Pause automatic checks for revoked credentials, denied access or a required app update and keep the saved catalog available. Eligibility and the active connection are rechecked before applying results.

Admin foreground refresh retains its current five-minute successful-sync age check and busy/offline/publishing guards. Admin manual refresh bypasses its age check. Demo refresh remains simulated and manual. Read refresh never publishes.

Cache validated bot identity in process memory by token digest, retain both pin checks, and respect Telegram read retry_after without automatic write replay. Fetch pinned message and compare its document file identity and caption publication marker with the last validated snapshot; a stable pinned message ID alone never proves the document is unchanged. Download when the document identity or publication marker changes, and always download during publication verification or recovery. Authenticate, validate pharmacy/schema/references, then apply confirmed state atomically. Preserve device-local history and rebase pending edits.

Record locally observed remote field changes when refreshing, without reconstructing unseen intermediate changes or importing another device’s history. A failed download/decrypt/validation leaves the previous usable state intact.

Always show last successful refresh time and publication time separately. A successful refresh of an unchanged valid snapshot updates last successful refresh time. Show an offline/saved-data indicator when validated connectivity is absent, and an amber warning when the last successful refresh is at least 24 hours old. A missing refresh says never refreshed; a future timestamp is not stale. Publication time remains distinct and never substitutes for refresh time. Refresh failures retain explicit errors. If no cache exists, show an empty offline/error screen rather than a fictitious empty pharmacy.

After a successful pull, show a brief inline result distinguishing updated data from data that is already current. Announce it to accessibility and honor the recommended timeout. Scope it to the originating pharmacy and visit. Other manual refresh actions retain their success feedback. A configured shared pharmacy awaiting its first successful refresh with no saved catalog shows one refresh action and explains the connection requirement offline. A valid empty catalog uses the ordinary empty state. The offline notice tells readers they can still search saved data when it is available.

Missing/unrelated pin shows “Snapshot unavailable — contact admin”; admins get an explicit republish/recovery action, available even with no pending edits. For missing or positively identified unrelated pins, show retained publication identity/time and a warning that unseen remote changes may be lost; require explicit confirmation of the reviewed retained catalog before publishing and pinning a new snapshot. Reconcile unresolved attempts, retain durable upload/write progress, recheck the observed pin immediately before mutation and authenticate read-back before acknowledgment. A changed pin requires renewed review.

Authentication, damaged payload, network and permission failures never silently enable this action; a valid live pharmacy snapshot uses ordinary refresh/publication. Never automatically replace missing Telegram data with stale local state.

A compatible authenticated forward revision gap may apply automatically only when the visible catalog equals its confirmed base and there are no pending edits or publish attempts, rechecked in the application transaction. Preserve strict lineage handling when local work exists. A direct next revision still requires the matching parent, and reused publication identities remain rejected. Reject unexplained lower revisions and same-revision/different-publication branches into an admin recovery path; preserve both local and incoming candidate data. A snapshot with a different pharmacyId is always rejected.

An authenticated snapshot for this pharmacy that requires a higher minVersionCode or unsupported schema activates the persistent viewing/recovery-only state in section 10; retain the last usable confirmed data and pending edits without applying the incompatible payload. Unauthenticated, damaged, or wrong-pharmacy data must not activate that restriction.

### Merge before publish

Every normal explicit or automatic publish fetches the current valid remote snapshot first. First publication and staged credential rotation use the explicit paths below. Compare the saved base, local operations, and current remote values:

- Remote equals base: apply local change.
- Local equals remote: mark the operation satisfied without duplicate history.
- Changes affect different fields/entities: combine automatically.
- Both change the same field differently: ask with base/mine/theirs; never use last-device-timestamp wins.
- Remote deletion versus local edit: offer discard or explicit restoration after review; never silently resurrect. Remove local and remote tombstones for restored entities present in the final merge, preserving local audit history; do not add a broader incoming snapshot/backup rejection rule.
- Local deletion versus remote edit: pause and show changes since the saved base; offer explicit confirmation of deletion or keeping the updated remote entity. Never let deletion silently win. Apply this rule to medications, sections, categories, and forms, including changes to linked records affected by cascade or reassignment and newly linked remote records. Unrelated remote changes do not require deletion review. Bind deletion confirmation to the affected remote records and require renewed review if that scope changes. Confirming deletion recomputes its dependent changes against the reviewed live state and validates them as one transaction; keeping the entity cancels the pending deletion and its derived cascade/reassignment operations without erasing local history. Recheck if remote state changes again before publication.
- Validate references, unique names, section limits, and dependent changes after merging. Treat delete/reassignment as one transaction.

For repeated unpublished edits to the same field, merge the final intended value against the original confirmed base, preserving every actual edit in local history. Returning to the base value removes the net pending field change without deleting history. Preserve transaction dependencies; do not collapse edits across an in-flight publish boundary. Derived `updatedAt` timestamps do not independently cause merge conflicts; derive them from the accepted changes using a documented deterministic rule, never using them to choose a conflicting business value.

Present unresolved choices per medication/entity with field details. Cancel preserves edits. If remote changes again before publishing, repeat comparison.

### Publish and retry

Manual Publish is available when compatibility permits it. Edits saved while already online wait for the admin to tap Publish; saving alone does not trigger publication. Saved edits queue locally and automatically attempt publication when connectivity returns while the app is active and the device has admin authorization. A normal foreground refresh without a connectivity recovery does not publish online-saved edits. Refresh and merge first. Pause for unresolved conflicts, missing authorization, unsupported app/schema requirements, restore review, or credential maintenance; never choose a conflicting value silently.

If the OS has stopped/backgrounded the app, resume a deferred reconnect-triggered publication on the next foreground opportunity rather than promising immediate background publication. Clearly indicate that queued changes may be shared automatically after reconnection. Serialize publishes within a device, reject multiple retained attempts with a clear recovery error without removing them, and capture a fixed set of operation IDs; edits made during an upload remain pending for the next publish trigger.

The Home top-bar pending control and publication review specified in section 9 expose the existing explicit Publish action. It reflects publishing, blocked/conflict, retry, and uncertain-outcome states without changing the publication triggers above. Do not clear included changes or announce success in the UI until verified read-back or normal attempt reconciliation acknowledges them; edits outside that acknowledged attempt remain pending.

First publication is an explicit bootstrap path: validate Telegram setup, verify there is no existing Aqaqeer snapshot or unrelated pin to overwrite, use revision=1, parentPublishId=null, and basedOnRevision=0, then upload, recheck the pin, pin, and verify. A newly appearing pin pauses bootstrap for review. An existing snapshot enters normal merge or explicit recovery; never treat a missing snapshot after prior publication as a fresh pharmacy.

1. Refresh, merge, resolve conflicts, and validate.
2. Persist a candidate and stable publishId, parent=current publishId, revision=current revision+1.
3. Upload encrypted candidate as a document; retain its file ID and message ID.
4. Re-read the pin. If parent changed, stop/rebase rather than overwrite knowingly.
5. Existing stable message: `editMessageMedia` to the candidate file ID with its new caption. First publication/recovery: pin the uploaded document after explicit confirmation where needed. For explicit recovery from a positively unrelated pin, unpin only that reviewed message by ID after the final identity check and durable WRITE_STARTED checkpoint; recheck for remaining pins before pinning the replacement. Interruption can leave the old message unpinned, with the attempt and work retained for renewed review.
6. Read back and verify the expected publishId and authenticated payload. Only then acknowledge included operations and history revisions locally.
7. Do not post a separate publication announcement. Unused upload messages may remain for manual cleanup.

On timeout/termination, retain PublishAttempt and inspect remote identity before retrying. If the candidate is already current, acknowledge it. If the exact candidate is no longer current, compare retained candidate/base data and intended changes with live state to determine which operations are already satisfied; do not rely on shared history or a permanent remote operation log. Otherwise rebase the original pending operations and ask when outcome is ambiguous; never blindly replay an overwrite. Respect Telegram retry_after, use bounded exponential backoff for transient failures, and stop automatic attempts on invalid credentials/permissions. No infinite foreground spinner.

**Limit:** another device can write between the last check and media edit, or after read-back. This protocol cannot guarantee zero lost updates under overlapping publishes. Keep candidate uploads and retained local state for recovery; do not market it as a distributed lock. Guaranteed concurrent writes require a different coordinator.

<a id="initial-ui-baseline--2026-11-16"></a>

## 9. Medication behavior and presentation

Use the initial field contract in section 7; preserve non-price fields, history, pending bases, publication identity and cryptographic protections.

### Expiry and availability cues

Expiry optional; threshold is a nonnegative integer, default 60. Editing a past expiry shows a non-blocking warning. Before today: Expired magenta outlined badge. Today through today+threshold inclusive: Expires soon with a purple outlined badge, labeled «صلاحية قصيرة» in Arabic badges/reports. No date: no badge. Expiry badge colors remain distinct from availability in light and dark themes. Expired medications retain their recorded availability; do not infer a status change. Exports labeled “expiring soon” exclude expired items and say so.

Other-section availability hints are installation-local and disabled by default. Settings can enable a compact supporting-text hint in compact and expanded cards, listing full names of other active sections whose status is AVAILABLE. Admins can see it from any section; readers retain the OUT condition in the displayed section. LOW/OUT elsewhere never qualify. Do not show a dismissal button, information icon or separate hint surface; wrap long names/large text rather than truncate them. This is a location hint, not a therapeutic recommendation. It has no session-dismissal state and does not change cross-section search or other notices. The preference is excluded from shared data and backups.

### Search matching

Search: 250 ms debounce, match AR/EN names, generics, brand and strength, with Western/Arabic/Persian digit normalization. Normalize search only: remove Arabic diacritics/tatweel, fold hamza-alef variants, ؤ/و, ئ/ي, alif-maqsura/yaa and taa-marbuta/haa, and ignore standalone ء; lowercase English and normalize spaces. This matching is always active without search switches.

Search-only expansion must not broaden taxonomy uniqueness or duplicate detection. Queries reduced to empty text restore ordinary browsing immediately and produce no highlights. Preserve stored spelling.

When a different normalized query takes effect, show the start of the updated results. Keeping the same query preserves the scroll position during ordinary result refreshes.

Split query into tokens; all tokens must match searchable fields. Rank by best matching field scientific name (both languages share priority), commercial AR name, commercial EN name, then brand/strength; within field exact before prefix before substring. Stable ties use scientific-name ordering below.

Highlight scientific-name matches by mapping normalized offsets back to the original text, preserving diacritics and bidi runs. Missing optional names do not match search tokens. Matching examples: مسؤول/مسول, رئيس/رييس, دواء/دوا, أَسْبِرِين/اسبرين, دوـاء/دوا, على/علي and حبة/حبه; different base letters such as باراسيتامول/باراسيتامون remain distinct.

Highlight ranges cover the original matched letters and their attached marks, including ignored hamza within or immediately after the match.

### Home controls and filters

Home has an always-visible search field in its selected top or bottom position for readers and admins. Keep it visible while browsing; entering search does not require first opening an icon-only search mode. Use an Arabic hint and an explicit clear action. Keep the bottom search field compact (48 dp at normal text size), growing for larger text rather than clipping; use a 48 dp filter control with an accessible touch target. As a routine interaction default, opening Home does not autofocus the field or open the keyboard; tapping the field starts text input. Clearing the query follows the existing browsing-sort restoration rule.

Home uses one current section tab. Enclose the section-tab bar in a thin rounded outline in both top and bottom placements, with a sliding primary-color indicator beneath the current tab. Animate the current tab’s tonal fill separately from the indicator. Keep the bold label readable and reserve its full width across selection changes. Use card-like 12 dp corners. A 48 dp Filters button occupies the search field’s logical trailing slot (left in Arabic) for every role, with a count badge when filters are active. Keep Filters last at the logical end; place a 48 dp clear-filters funnel-with-X icon immediately before it only while filters are active, with an accessible “Clear filters” label and tooltip. The clear action resets status/category/extra filters without changing search, section or grouping, and there is no reset row below the search field. Place What’s new before that final filter-control pair when the reader control is present.

Move the clear action to the field’s leading slot when the query is nonempty; otherwise show the search icon there. For editable admins, place Add immediately outside the field at logical end, replacing the former external filter-button position; do not use a floating overlay. Filters opens one sheet with distinct labeled status, category and Additional filters groups (expiry, unpublished for admins, fetched changes), using 24 dp between groups and smaller internal gaps; wrapping choices apply immediately.

The summary/reset follows all filter groups; choices apply immediately and reset clears status/category and extra filters without changing search.

Home has no separate quick-filter bar for either role. Admins use the filter-button sheet for Available only (AVAILABLE + LOW), individual statuses, categories, expiring soon, Unpublished and fetched changes. Available only replaces current statuses with AVAILABLE/LOW; tapping it again clears that status restriction while preserving independent filters. Readers have a “What’s new” control inside the trailing search-field row, before the final Filters/clear controls, when changed IDs or removed medications exist or its filter remains selected.

Below a search-row width of 480 dp × max(1, font scale), use a 48 dp changes-icon toggle with a What’s new tooltip, accessible label and selected state. Badge the icon with the pharmacy-wide count of retained changed medication IDs and displayed removal names when positive. Cap the displayed count at `99+` and expose the full count in the accessible label. Wider rows retain the text chip. Switching presentation preserves query, cursor, composition and focus. Keep long-press as the bulk selection entry without a separate Select/«تحديد» button. A selected-empty What’s new filter stays available and shows a dedicated empty state with an action to turn off just that filter. Distinguish no retained changes from no changes to show in the current view.

Normal readers automatically browse only AVAILABLE/LOW in the current section, including search and cross-section hints; OUT medications are hidden. Readers have no stock chip or status choices in the sheet, and resetting filters cannot remove this visibility rule. Admin sign-in restores saved admin statuses; signing out reapplies reader visibility. Demo Reader follows the same visibility/status-control rules; simulated Admin gets the normal admin catalog/status controls. Initial demo dataset revision 1 seeds only AVAILABLE/LOW/OUT, with complete medication/section pairs. Independent dimensions combine with AND; selected statuses/categories combine with OR within each dimension. Expiry uses the existing SOON rule and excludes expired items.

For standard and simulated demo admins, the sheet offers AVAILABLE/LOW/OUT. Persist the selected section per pharmacy, falling back to the first active section if it disappears.

Omit result counts from Home search and filtered results. Show the clear-filters funnel-with-X inside search when filters are active. Provide independent locally saved Settings switches for sections at bottom and search/filters at bottom, both enabled when unset for readers and admins. Bottom bars stay outside the medication scroll, with search/filters above sections whenever both are enabled.

Keep the pharmacy-name toolbar anchored at the top when the keyboard opens/closes; resize the content area rather than pan the whole window. Hide bottom sections while the keyboard is open, keep bottom search/filters above the keyboard and restore sections on keyboard dismissal. Preserve query, filters, selected section, counts, RTL swipes and modal/busy guards across placement changes. Keep the admin Add button alongside the search field in its chosen top/bottom placement, including above the keyboard when bottom search is visible. Keep search and Add stable across section changes and preserve modal, busy, compatibility and bulk-selection guards.

These settings never enter shared snapshots or explicit backups. When positioned at the top, at normal heights keep section tabs directly below the toolbar without additional top padding and above any top-positioned search. Use a compact Home toolbar of at least 48 dp, increasing with title font size; position tab labels near their top while retaining at least 48 dp touch targets; keep top tabs pinned as one horizontally scrollable row even below 480 dp available height or above 1.4× text scale, keeping search fixed at its chosen position. In short windows, compact notices to a single-line entry that opens all warning details and actions in a scrollable dialog instead of expanding pinned content.

Exact/relative refresh and publication information is available from the toolbar title or time badge, with the offline/24-hour warning rules above. Detail shows availability across all sections. Read-only status badges use their natural height; editable status controls retain a 48 dp minimum target reservation, including while temporarily disabled. Bulk-selection headers place the count above wrapping actions on constrained widths or large text. Step and setup-checklist statuses expose localized completed/current/pending meanings independently of decorative symbols.

### Navigation and publication controls

After the splash, open Home for an onboarded pharmacy, subject to existing recovery/update routing; otherwise retain onboarding. Use a compact toolbar with the hamburger at logical start (right in Arabic), then the selected emblem and pharmacy name aligned on one centered row. Put a compact last-successful-refresh badge at the logical end of the title area, before the separate Publish action. For a non-future refresh less than 24 hours old, show only `hh:mm AM/PM` directly, using Western digits and pharmacy time, without requiring a tap. At 24 hours or older show only the clock icon; keep the relative age and exact timestamps in the tooltip/details. Preserve Publish’s separate slot and let the pharmacy name ellipsize as needed. Keep draft, demo and never-refreshed states explicit in badge text or its tooltip/accessibility label.

Tapping the title or time badge opens the existing detailed refresh/publication times dialog, retaining exact timestamps in pharmacy time. The Home bar is at least 48 dp and grows with title text. Remove the duplicate data-times shortcut from the side menu. Long-press enters bulk selection; the contextual bar appears at the bottom with 16 dp side margins.

Home uses an RTL modal side drawer opening from the right at min(window width − 72 dp, 320 dp), replacing its overflow navigation. Use a compact emblem/name header, a direct Home action, then initially expanded Categories and initially collapsed tools/Application groups. Settings stays pinned in a fixed footer. Keep drawer navigation compact: 48 dp minimum rows that grow with text, no extra gaps between entries within a group, 4 dp between groups and 12 dp horizontal item padding.

Give drawer group headings thin 12 dp rounded borders and the same tinted vector-icon style as the Home shortcut (category grid, catalog folder and application window). Use no text arrow glyphs; expanded groups use a subtle neutral fill and expose their expanded state to accessibility. Separate groups visually and indent their contents; admin-only destinations stay hidden for readers; readers can open the hub for their own connection maintenance, promotion and leave actions. Preserve non-secret group expansion across recreation within the same pharmacy/role context.

Drawer categories sort alphabetically by normalized Arabic name, with All categories first and the system Uncategorized category last; original name and stable ID break ties without changing stored order. Category buttons replace category selection with one category and close the drawer; All categories clears only category filtering.

Preserve search, status filters and current section. Advanced multi-category selection remains available in the filter sheet, is represented accurately in the drawer, and is replaced by the next quick-category choice.

The tools group opens the canonical admin hub; taxonomy, local history, imports/reports, publication review, connection issuance/setup, backup and credential maintenance live there. Preserve each destination’s role, compatibility and busy guards; readers retain promotion. Use distinct filled 24 dp navigation symbols: an application window for the Application heading, an open book for Reader Guide, an info symbol for About, and a clock for the toolbar refresh-time badge. Filters uses a funnel. Distinguish other actions by meaning: import from edit, authorization from setup, leaving from warnings, and fetched changes from history. Reuse a symbol for the same action consistently. Application provides a Reader Guide shortcut immediately above About; Settings is the fixed footer.

Remove the drawer refresh action; keep the existing pull-to-refresh and retry behavior. Close the drawer before navigation/category application, recheck pharmacy context after closing, and prevent overlap with filter/editor/data-time modals. Keep ordinary back/detail actions and existing onboarding/recovery/destructive confirmations.

Do not add bottom navigation. Sections can be selected by the Home tabs or horizontal swipes over medications when multiple active sections exist. Swiping right advances to the next tab in Arabic RTL; swiping left returns to the previous tab, without wrapping.

Section swipes are disabled during bulk selection or an availability operation/modal. After a successful swipe, slide the incoming grid in the physical swipe direction once the target results are ready. Use the existing 180 ms duration and respect the system animation scale. Tab taps keep their immediate grid switch.

An eligible real admin adds medication through a Home FAB at logical bottom-end, replacing Home's app-bar Add action. Hide it during bulk selection and modals, guard busy clicks and reserve sufficient grid bottom padding so it cannot cover the last medication. Retain existing edit actions on detail screens.

The publication review page opened by the top publish control places the Publish/Verify action section above the pending-change summary and change list, after operation status and blocking notices. Preserve conflict choices, publication eligibility and recovery guards.

Admin Home uses its top publish control as the primary pending-work summary, with no duplicate summary banner or drawer badge. Distinguish ordinary pending work, blocked publication, uncertain attempts and publishing with different symbols and accessible state descriptions. One expandable notice strip prioritizes blocked publication/recovery, refresh errors, publication progress/unresolved attempts, backup reminders, local drafts and demo information; all original actions remain available when expanded. Count retained unacknowledged net pending operations after coalescing, not local-history entries. Keep the status visible during an in-flight or unresolved publish attempt even with zero operations.

Review opens the pending queue; Publish follows section 8 and retains all authorization, compatibility, connection, conflict, restore and maintenance guards. Hide pending information after work/attempts resolve. Readers see no admin pending work/actions. Admin cards mark medications with net medication or availability operations; markers follow live pending state, including reversion and acknowledgement.

Switching sections retains the applied query and filters.

### Fetched-change markers

Fetched-change markers/filter track medication business-data and availability-status changes only after successful committed refreshes. Metadata-only or unchanged fetches and failures do not clear markers. Installation-local state accumulates changed medication IDs; a repeated change refreshes that medication's lifetime. Keep each marker for the fetch session and one subsequent session; retire it before the third. Count a finished task or fresh process as a new session, never rotation or brief backgrounding. Exclude this state from shared files and explicit backups.

A medication deleted by a committed refresh has no card to mark, so the same installation-local state also retains its readable identity (scientific name, strength and form, as in history) for the same two-session lifetime, per pharmacy. While What’s new is selected, show «أدوية أُزيلت من القائمة» above the reader’s results. Use a tonal card with a removal icon, help that explains the distinct «غير متوفر» stock state, and up to three struck-through names. Longer lists open in a scrollable «عرض الكل» dialog. Hide the pharmacy-wide card during a nonempty search and suppress the empty-results card when removals are visible. Dismissal is scoped to the pharmacy and task/process session. A change to the displayed names makes the card eligible again. A removal replaces any retained change marker for the same medication. A medication that reappears is treated as changed. Removal names are recorded only after the refresh commits, use the previously confirmed catalog as the comparison base, and stay outside the Room schema, shared snapshots, files and explicit backups.

### Sorting, grouping and cards

Home provides a locally saved sort preference: scientific name alphabetically (default), commercial Arabic name, commercial English name, or current-section availability in the order OUT, LOW, AVAILABLE with scientific-name ordering within groups. Scientific ordering uses normalized genericAr, falling back to genericEn, then normalized alternate scientific name (empty when absent), strength, createdAt and ID. Commercial sorting falls back to another available name when absent.

Save preferences in installation-local DataStore, never synchronize them or replace an explicit saved sort. Search relevance temporarily overrides browsing sort; clearing search restores it. Home grouping is enabled by default in category mode, with no group headers when switched off. Preserve an explicitly saved enabled/disabled choice and supported mode; absent preferences use enabled/category. Former scientific-letter mode resolves to category without changing the saved enabled/disabled choice.

Settings offers a grouping toggle and category/dosage-form mode, remembered independently of sort and status/category filters. Dosage-form grouping uses each medication’s form ID and the catalog’s Arabic form name for its heading, including custom forms. When enabled, headings span all grid columns. Without search, groups are alphabetical and retain the chosen browsing order within each group.

During search, groups are ordered by their best relevance score, ties alphabetically, with relevance order retained inside each group. Alphabetical ties use original heading text then stable group key. Grouping preserves query, filters, section and admin selection; filter reset clears status/category and extra filters, leaving grouping preferences intact.

Save enabled/mode installation-locally across recreation and restart, defaulting the remembered mode to category. These preferences apply to readers/admins and never enter shared pharmacy data, snapshots or explicit backups. Section tabs have no count badges. During a nonempty search, mark active-section tabs containing query matches in AVAILABLE/LOW with a distinct secondary fill and accessible search-match description; keep section titles centered without icons or reserved icon space, including when the same medication is visible in the current section or no status filter is selected (standard and demo). Respect categories, extra filters and any selected status intersection; clear markers with the query.

These markers describe availability, not additional medication counts. Do not show the additional-results count/hint or other-section shortcut chips beneath the search bar. Search results start with the currently active section name and its results, including an explicit empty-current-section message when only other sections match. Follow with matching active sections in catalog order, each under its own section name with AVAILABLE/LOW medication cards. Do not add an overarching “Available in other sections” title. A medication may appear once per matching section with that section’s actual status.

Keep query/category/extra filters and applicable status intersection, omit empty other sections, and clear these groups when search clears. Other-section cards open medication details for readers and the existing-medication editor for editable admins, have no quick edit/bulk/long-press selection, and are hidden during bulk selection; bulk targets remain current-section-only.

Group headers collapse independently, initially expanded, with no counts.

Home uses one lazy grid in both compact and expanded display modes. A separate installation-local Settings option enables adaptive columns by default: minimum width 140 dp × max(1, font scale); disabling it displays one column. Existing explicit grouping and card-style choices remain saved.

At available widths of at least 840 dp, browsing and medication detail share the window; below that, detail has its own destination. Selecting another medication in the shared window preserves list scroll, collapsed groups and browsing controls. Keep the pharmacy toolbar, drawer and eligible Add button with browsing, and place medication title/back/edit/history controls in the detail pane. Center detail content with a 640 dp maximum width. Stable medication-ID keys, shared scroll state and full-width letter headings/notices/empty states remain. Compact cards use 8 dp padding, scientific names (two lines per displayed language), a dosage-form illustration without repeated formulation text, status and expiry/pending cues, with ellipsis and no fixed heights.

Commercial names are hidden in compact mode. The first displayed scientific name is the title. Compact cards show the dose once on its own fully wrapping line directly beneath that name, prefixed by a hyphen; the two-line name limit must never truncate the dose.

Expanded cards retain the complete name-and-dose title separated by a hyphen (for example, Paracetamol - 500 mg). The alternate scientific-name line has no repeated dose. English remains explicitly LTR, with normalization-aware highlight offsets.

A small «غير منشور» tag marks unpublished edits. The leading dosage-form illustration is 26.4 dp (10% larger than its previous 24 dp) and shares its slot with the centered bulk-selection checkbox, keeping the name aligned when bulk selection starts. Dosage-form illustrations use modest surface shading and recognizable form silhouettes without a ground shadow. Cards omit the repeated dosage-form text; the icon retains its accessible form label, and custom forms retain a neutral illustration. Full written form names remain in medication details and editors.

Trade-name labels/values share a wrapping line; category-grouped cards omit the repeated category line. Expanded/detail/editor/report text remains complete. Availability and expiry badges share a vertically centered wrapping row in both card modes, using availability text without status symbols, 10 dp horizontal/4 dp vertical compact padding and 4 dp inter-badge gaps. Detail badges use 12 dp horizontal/6 dp vertical padding and roomier text.

Badge rules apply across the app: meaning has a written accessible label, never color alone; each family owns its composable/style and fixed semantic light/dark palette; text can wrap without truncation, and only actionable badges expose button semantics and minimum 48 dp targets. Use subtle color transitions that respect system animation settings. Unpublished/fetched markers remain small text near the medication name. Medication badges are the first implementation scope; other badge families retain their current presentation until separately addressed.

Keep full text readable and wrap whole badges when their widths still exceed available space; do not force overflow or shrink text. Preserve status cues and 48 dp interactive targets. Each badge family owns a separate composable and visual styling. Availability uses filled pills; expiry uses outlined rounded rectangles with a calendar beside the label in cards and details. Do not force these families into a shared configurable visual composable.

Editable availability badges show a pencil in a fixed-size slot; while saving that pair, replace the pencil with a same-size spinner, retain the current status text and disable interaction. Temporarily disabled badges retain their full colors, pencil slot and geometry. Expose disabled/saving state to accessibility and suppress the edit action while unavailable. Clickable badges keep the same visual pill as read-only badges, within a minimum 48 dp touch target. Reader/admin status rows reserve the same height. Lighter outlineVariant borders retain status edges and selection emphasis.

Unavailable (OUT) cards have faint diagonal background stripes at 4% opacity behind fully opaque names, controls and status labels. The leading edge changes immediately to reflect current-section stock, with blue for AVAILABLE, gold for LOW and vermilion for OUT.

The local Arabic/English/both name-display preference defaults to both and applies to each name group; fall back within a group to an available language and omit missing optional groups. No placeholder or translation is generated. Detail exposes all names, Gregorian expiry and grouped section availability with recorded update times, without attribution; expiry configuration stays in editing. Presentation never changes stored spelling, search coverage, interface language or independent sort preference.

### Medication details

A normal medication-card tap opens Edit for editable admins and details for readers; long-press on current-section admin cards remains bulk selection. Medication detail starts with name/dose in the top bar, then section/status chips linked to full availability rows, then remaining identity/expiry/note information. Relative time is visible; expand for exact timestamps, without editor names. Single edits use anchored immediate-save choices; bulk uses inline status chips plus unchanged, adaptive form/category pickers and existing preview/confirmation guards.

Section shortcuts and full rows use the shared filled availability badges. Show «نفس الاسم العلمي» when another catalog entry matches a complete normalized scientific name in the same language field and differs in strength or dosage form. Compare strength using the catalog’s existing duplicate-detection rules for digits, whitespace and letter case. List each entry once with strength, form and named active-section badges. Readers see only AVAILABLE/LOW statuses and entries with at least one of those statuses. Admins also see OUT. Rows open the corresponding details and Back returns to the original medication. The section provides reference information about catalog entries and stock.

### Immediate status editing

Home single-item availability editing: an eligible admin taps the status badge to open an anchored choice menu bound to the captured medication/section/status; the underlying screen retains medication identity. Tapping a different AVAILABLE/LOW/OUT choice saves that one pair locally immediately, without Save. Selecting the captured current status does nothing and leaves the menu open.

After a Home quick edit commits a changed status, briefly highlight the matching medication card in the captured section once the visible projection shows the saved status. Keep the current scroll position and preserve the save feedback and Undo.

Show progress; block further choices and dismissal during saving using the synchronous ViewModel busy guard, including same-frame event callbacks. Close only after successful commit and show the existing success snackbar. On failure keep the original displayed status and actionable error; never show an optimistic committed state.

Opening, recomposition or restoring an editor never saves. Idle Close dismisses without another write. Preserve captured IDs/expectations across recreation; section/pharmacy/authorization changes invalidate the editor, and domain commands recheck target existence, context and expected values before mutation.

Bulk changes still require full preview and confirmation. Medication text fields retain their explicit save; availability saving does not change publication/reconnect rules.

### Bulk editing and stale-target guards

Bulk editing starts through the visible «تحديد» action beside filters or an eligible admin's accessible long press on an editable card, selecting that stable medication ID; ordinary taps open details outside bulk mode and toggle selection within it. Readers and blocked/busy/modal contexts cannot enter. The contextual toolbar exposes count, additive select-all-visible, clear, exit and Edit selected. Selection is bound to one active section: changing it clears selection, while search/filter changes neither add nor remove IDs. Back/Cancel exits only when no modal is above it; closing another modal must not discard selection.

Edit selected opens a viewport-bounded scrollable sheet for availability/form/category, independently defaulting to «دون تغيير». Require at least one requested field and valid explicit choices. Availability uses AVAILABLE/LOW/OUT in the captured section; form/category are medication-wide.

Use a viewport-bounded lazy preview for every selected medication, including hidden/no-op rows, its scientific identity/strength/form, section and each requested before/after value; explicit confirmation remains mandatory. Membership changes retain original bases for retained IDs, capture only new IDs and reset preview while preserving choices. Saved selections contain IDs and original status/form/category expectations, not complete medication records.

Reconstruct display data from the catalog; never silently recapture expectations or remove deleted targets from the displayed selection. Non-secret IDs, bases/identity labels, requested fields/values and preview state survive recreation; revalidate context/authorization rather than recapturing live values as original expectations. Report setup and ordinary medication drafts also survive; secrets never enter saved state.

Commit the confirmed batch in one local transaction, recording per-medication history/pending operations only for actual changes. Recheck pharmacy/admin/compatibility/maintenance, active section, all target IDs and requested taxonomy inside that transaction. Compare original values only for requested fields: reject stale requested values/deleted medications or targets before any mutation, while preserving concurrent unchecked-field edits. Unrequested fields stay unchanged. Bulk publication/conflicts follow section 8; long press/selection/preview alone never writes data.

### Dates, digits and accessibility

Gregorian calculations, input, and exports only. Include a local Settings toggle for secondary Hijri dates in medication details and history, off by default. When enabled, show a labeled Hijri date alongside the Gregorian date, never replacing it. Convert business dates directly and history instants using the pharmacy timezone. Use one documented, deterministic calendar convention consistently across supported Android versions; identify the convention in help and explain that local moon-sighting dates may differ. Do not add Hijri input or use Hijri dates for expiry calculations, sorting, filtering, or exports.

All displayed digits, including counts/days, use Western 123. Bidi-isolate English runs inside Arabic. Offline/error, expired, and out-of-stock states must be distinguishable without relying solely on color. Display refresh time with the offline/24-hour warning rules in section 8.

Use Western digits throughout and Arabic Hijri month names; preserve the civil convention, optional Hijri policy, current fonts and accents.

Light mode uses white card surfaces and near-white app backgrounds with a very light tint from the selected local accent: copper, deep blue, green or rose. Keep neutral surface elevations subtle and disable extra tonal tint so the base stays close to white; preserve readable foregrounds and semantic status colors. SYSTEM applies the same light presentation when the device is in light mode. Splash backgrounds follow the same palette.

### Appearance preferences

Settings includes a separate installation-local «أسود» AMOLED mode alongside system/light/dark. AMOLED always uses dark foreground/status/accent variants and pure #000000 content backgrounds and card surfaces. Interactive and elevated container roles use subtle near-black levels (#0E0E0E–#141414) so nested tips, sheets and dialogs remain distinguishable; suppress additional tonal surface tint. Retain readable foregrounds/outlines and semantic colored badges/selection controls. Existing stored modes and default system behavior remain.

Use Material 3 with Deep Blue (#0B2545 in Light) as the default primary accent, independently of the logo artwork palette. Settings offers four Arabic color choices (نحاسي، أزرق، أخضر، وردي).

Save the selected primary accent installation-locally, independently of system/light/dark/AMOLED mode; apply it immediately and restore across restart. An unset accent resolves to Deep Blue (the existing BLUE preference). Unrecognized names and former Gold and Violet names resolve to Copper. Former Crimson resolves to Rose. Each choice supplies matching light/dark primary and secondary selection colors, foregrounds, containers, inverse-primary and tint colors.

Use the existing Deep Blue interface palette for controls, with a lighter blue variant in Dark/AMOLED for contrast, and warm Rose to distinguish it from magenta expiry. Keep stock and expiry labels/icons so meaning does not depend on distinguishing nearby hues. Keep Green distinguishable from Rose by hue and lightness. Branding artwork and semantic status colors use their own palettes. Accent preferences are not synchronized or included in shared pharmacy/explicit backup contracts. Preserve the bundled Noto Sans Arabic for controls/body text and Noto Naskh Arabic for medication headings and Latin sans-serif fonts.

Availability uses the selected C2 palette with stepped lightness: blue AVAILABLE, gold LOW and vermilion OUT. Card edges use coordinated colors. Expiry uses separate purple SOON and magenta EXPIRED outlines; all meaning colors have fixed light/dark variants independent of the selected app accent. General warnings retain their own amber palette. Medication cards use a status-colored edge and tonal fill; major groups use 24 dp spacing. Action-blocking text is at least 14 sp.

Small status/list transitions respect system animation scaling. Do not show skeleton placeholder cards. Initial catalog loading uses a simple progress indicator with the existing loading label; Home preserves its completed result during recomputation and otherwise waits for actual rows without placeholder cards. Empty states retain reset/add actions and a faint emblem.

Bottom snackbars expose a close action and explicit finite Material durations: Long for Undo/View and Short for information, retaining accessibility timeout handling. Home notices also expose close controls, scoped by pharmacy and individual notice identity/content for the current task/process session; navigation and rotation retain dismissals, while new sessions and changed/resolved-then-returned content may show them again. Dismissal hides presentation only; role, update, publication, restore and maintenance restrictions remain enforced. The backup reminder's existing seven-day snooze action is unchanged.

### Shared components and previews

Use focused reusable composables where they fit; create distinct components when responsibilities differ rather than forcing unrelated elements into a generic API to reduce component count. Screens/ViewModels retain workflow state, validation, authorization and callbacks. Routine UI details are implementation choices within this settled design: use standard Material 3 spacing, component sizing, and interaction patterns; adapt layout for narrow screens and system text scaling while retaining the chosen visible controls and readable medication content.

Keep the launcher transparent and non-adaptive, using the selected bitmap wordmark and pale cool-grey outline. Record meaningful visual defaults and adjustments in implementation documentation; they do not require reopening the approved navigation, search, filters, cards, quick editor, publication banner, Splash, or About requirements.

Use the existing vector capsule in the empty wide-screen detail pane, preserving the selected logo artwork in existing branded empty states. Representative source previews cover RTL, themes and large text. No gesture hints, alphabet rail or role chip.

### Branding and startup

Use the user-selected Suggested.jpeg wordmark shape with the approved December 1 recoloring across the launcher, splash, in-app branding and PDF headers. Main lettering and the three bond strokes inside each hexagonal counter target soft navy #1B365D. Use muted blue #486A99 and silver-grey #BFC7D2 for the left/right halves of the two horizontal upper capsules and the vertically split round tablet below. Replace the white outline and white-filled hexagonal centers with pale cool grey #E3E8EF. Preserve subtle shading around these base colors, the reference's proportions, all letter connections, outline thickness, capsule shapes, tablet split and original framing. This artwork-only change leaves interface colors and splash motion unchanged. Remove the black presentation background and color-code legend; retain genuine transparency around the complete logo and in exterior gaps. Use the side-cropped wordmark by default on a square transparent master, with no horizontal padding and no distortion. The normal and round home icons have zero app-added inset. No backing shape, monochrome or adaptive layers. Keep the splash's own framing separate. The December 1 palette supersedes the original colors of the November 30 shape selection; that selection supersedes the prior borderless matte design.

Home shows the pharmacy name with the selected small emblem; onboarding includes the same emblem and prioritizes joining over creating. The initial screen groups create and backup restore/recovery actions inside “I am the admin” and places a Reader Guide shortcut at the bottom. Medication-detail titles use the scientific name. See [branding](branding.md).

V1 includes a branded launch splash and an About screen whose header shows the logo and version, without a repeated app-name title or separate decorative hexagon. Android’s starting window shows the selected عقاقير logo on a solid theme background. The app uses the same artwork and framing and follows the saved theme and system-bar contrast, including pure black in AMOLED. Before local preferences are available, use the Deep Blue palette background for the system’s light or dark mode.

While the local catalog starts, keep a single branded splash on screen. Pulse the logo from 1× to 1.65× and back every 1,440 ms. As soon as Home, onboarding or recovery can be shown, stop the pulse and fade into the destination over 100 ms if the app splash has drawn. With system animations disabled, keep the logo still and switch directly. Launch adds no separate loader, minimum display time, or wait for Telegram refresh.

Required startup failures lead to their recovery screen. About uses the existing Arabic interface and the app-information/developer-credit/contact requirements in section 10.

### Settings and admin-form presentation

| Concern | Required behavior |
| --- | --- |
| Groups | Settings has collapsible Appearance / List display / Dates and bar placement groups, initially only Appearance expanded. |
| Layout preview | Use visual compact/expanded choices with a labeled, bordered direct preview immediately below in the same setting block. |
| Option alignment | Settings uses consistently aligned full-width radio rows for theme, accent, sort, grouping mode and name display; keep each setting under its own heading and separate independent setting blocks by 24 dp. Keep related controls/preview and grouping/Hijri explanations together with smaller gaps. |
| Spacing | Use 24 dp between major admin groups, smaller within-group gaps, and no redundant dividers between bordered groups. |
| Field convention | Form explanations use supporting text; optional fields alone are marked, with one required-field convention. |
| PIN warnings | Weak-PIN warnings appear below inputs. |
| Calendar actions | Calendar actions sit inside date fields. |
| Timezone choices | Timezone search covers Arabic city labels and technical IDs, with current offsets. |
| Expiry threshold | Expiry threshold belongs to expandable options. |
| Action hierarchy | Sensitive-task warnings precede actions; destructive entry actions are red text/outlined, final confirmations filled red. |

### Forms and navigation

Add/Edit orders Arabic scientific name, English scientific name, then strength, followed by adaptive form/category controls (stacked for narrow/large-text layouts) and expiry below, before commercial names/notes; threshold is inside expandable options. Keep optional fields collapsed and Save persistently visible; name-first display formatting is independent of input order. For existing medications, show per-section availability choices at the top of Edit, before scientific name/dose and other fields.

Active sections expose AVAILABLE/LOW/OUT directly, without navigating to details or opening a picker; inactive sections stay read-only. Availability changes save immediately through existing guarded commands, independently of unsaved text drafts; explain that the footer Save action saves the medication fields below. New-medication forms show initial per-section availability choices after the scientific name/dose group. Available is the existing default for unspecified sections; active sections can instead be set to Limited (LOW) or Unavailable (OUT) before Save.

These choices are drafts, persisted together with the new medication and its initial rows in one guarded edit transaction, including history/pending work. Inactive sections remain read-only; reset returns the draft choices to the default. Reject a selected section that disappeared/became inactive or an unsupported status before creating the medication. Existing detail/card quick status menus remain available. Ordinary text drafts survive navigation/recreation without secrets. Unmatched search can prefill one scientific-name input with the original query, never a translation.

Detail exposes scientific name and dose in the top bar; successful saves provide View feedback and highlight a visible Home row without changing filters.

Availability and mixed bulk saves offer memory-only Undo. Undo rechecks pharmacy, role, active section, target existence and the applied values of every requested field, then makes a new ordinary atomic edit/history/pending change; it does not erase history or roll back remote publication. Stale undo fails visibly. Messages are scoped to their originating route; busy rejection and failures have visible feedback.

Back returns to the actual caller using a saveable Home-rooted stack, including Settings → Backup and medication → edit/history. Route/expansion transitions use 180 ms animations respecting system scaling. Large choice lists are searchable and lazy. History filters use a sheet with existing Gregorian date controls; page/filter changes reset scroll. Shared dialogs/sheets adapt to viewport height. Keep at least 48 dp interactive targets, card outlines, clipped indications, readable count/time formatting, and explicit settings/data-information affordances. Arabic UI copy belongs in resources.

Empty states use two open capsule shells at 30% opacity. Match the flat blue-grey dosage artwork to the app’s Light, Dark or AMOLED mode and shrink empty-state decoration on short screens. Compact workflow steps on short screens while keeping all step names accessible. Search disables autocorrect and automatic capitalization; picker search/selection retains stable item identities and adapts to the dialog’s available height. Predictive back provides subtle feedback with cancellation and busy/modal guards; keep the 180 ms route fade. Use explicit haptic feedback only when entering bulk selection.


## 10. History, import, exports, updates

History is stored locally on each device only, visible through admin UI, and never synchronized or included in the Telegram snapshot or connection file. New phones receive the complete current catalog/availability and start with no past history. Record local field edits and subsequently observed remote changes; label remote observations with observation and publication times where available. Do not invent exact intermediate edit times or unseen flips. Local edits preserve every actual flip. Each local entry has a UUID and local operation association where available; pending revision is null until acknowledged.

Keep retained local History for v1. Explicit backups leave History on its recording device. Same-pharmacy restore preserves that device’s History. Confirmed replacement with a different pharmacy removes the outgoing pharmacy’s History.

History groups by pharmacy-local day, renders before → after, expands edit actions with technical details, and highlights active filters with a dot. Date shortcuts are Today / 7 days / Since Sunday / Custom. Do not offer editor filtering.

History screens: global/per-medication, date/admin/medication/entity-type filters; deleted entities retain readable names and no edit link.

CSV import: distribute a canonical UTF-8 template. Columns: `genericAr,genericEn,nameAr,nameEn,brand,formAr,strength,categoryAr,note,expiryDate,expirySoonThresholdDays`. Optional availability columns `section:<section UUID>` contain status enums; template labels explain the IDs. Accept unambiguous normalized Arabic/English section names as aliases and reject multiple columns resolving to one section. Bind aliases to section IDs during preview; later renames cannot retarget a commit, and deletion requires a new preview. Omitted or blank availability is AVAILABLE in every existing section on medication create and unchanged on explicit update.

Unknown sections are errors. Unknown form/category names may be created after preview confirmation; blank category uses Uncategorized on create; blank form defaults to the existing seeded Tablets form, falling back to Other if Tablets was removed; blank or omitted values preserve existing references on update. Ignore data records whose cells are all blank/whitespace, including delimiter-only records, while retaining original CSV record numbering and counting skipped records toward existing input limits. Headers and malformed nonblank records remain strictly validated.

Header-based parsing supports comma, semicolon or tab, quoted multiline cells and ISO dates. Status input accepts case-insensitive English enums or Arabic labels for AVAILABLE/LOW/OUT. Ambiguous delimiters fail clearly; field errors identify the column and bounded input value. Preview valid/invalid rows, warnings, proposed taxonomy additions, and normalized name/strength/form and brand/commercial-name duplicate matches. Offer an explicit single-match update action, bulk update of unambiguous matches, and bulk skip of duplicates; ambiguous matches still require a target choice. These actions prepare previews and do not write automatically.

Duplicates require Skip, Create another, or Update selected existing ID. Updates show changed fields. On updates, blank cells and omitted columns preserve existing values, including taxonomy references and availability. Clearing an optional value requires an explicit per-field “Clear this value” choice in preview; required fields cannot be cleared. On create, required cells must be present and nonblank; blank optional cells use documented defaults or null. Medication strength and at least one of genericAr/genericEn are required on create; nameAr/nameEn are optional.

Explicit clearing may remove either scientific name only if the result retains the other scientific name. Both commercial names may be explicitly cleared. Header order is arbitrary; older column ordering remains accepted. No mutation before confirmation. Validate/stage chunks of up to 50 rows before writing. Row-level invalid/stale rows fail individually; valid rows and their dependent history/pending changes commit atomically per chunk. Storage failure rolls back the chunk, success results appear only after commit, and cancellation stops between chunks.

Preserve completed chunks and failed-row reasons; never automatically replay uncertain writes. Importing again never silently duplicates or overwrites.

Result report: original columns plus rowNumber, outcome, warning, error. Failed rows form a retryable error CSV. Warnings on successful rows are not errors. Exports use UTF-8 BOM and safe CSV quoting. Spreadsheet exports neutralize formula-like free text; canonical import templates/backups preserve raw data. Explain this distinction in docs.

Admin report outputs are PDF and a genuine formatted Excel `.xlsx` workbook; report CSV is removed, while CSV import/template/result/retry tools remain separate. Default to all existing medications in the selected source, including OUT and missing-availability records, excluding deleted records. Published data is the default; current local data including unpublished edits requires explicit selection, without silent fallback. Selectors use that chosen source, not a different local overlay. A prepared report is an immutable authorized snapshot; changing options invalidates its preview, while later catalog edits require a new capture. Standard and demo use the same selection/presentation logic with their existing authorization/workspace guards.

Present source, medication scope, options and preview as a guided accordion. Only the current section is open. Its actions advance or return to the appropriate section, following the existing readiness and authorization checks. Put both save actions inside Preview. In other stepped workflows, highlight the current step and offer disclosure of the remaining steps with their status.

Reports offer search, category/form filters, inclusive Gregorian expiry date bounds, undated/expired/soon/not-expired conditions, section selection and optional individual-medication selection. Empty category/form/status filters mean all; explicit empty medication selection produces an empty report. Section scope defaults to all active sections, with closed sections explicitly selectable/labeled. Availability output/filtering/sorting requires at least one selected section. All-medication, shortage-in-any-section and expiring-soon shortcuts populate visible criteria. The latter excludes expired items using the pharmacy date and each medication's threshold; reports never mutate availability.

Default information is scientific names, strength, dosage form and overall availability. Scientific identity is always included, with Arabic/English/both language choice and available-name fallback without fabricated translations. Optional fields are commercial names, category, brand, notes, expiry and warning threshold. Overall availability is AVAILABLE if any selected section is AVAILABLE, otherwise LOW if any is LOW, otherwise OUT; missing pairs are OUT. Choose overall availability, individual sections, or both together. Availability filtering explicitly distinguishes overall status, any selected section and every selected section; shortage in any section is not silently reinterpreted as overall OUT. Sort by scientific or commercial name, expiry or combined availability in either direction. Undated medications remain last within their group when sorting by expiry. Optional category grouping keeps its category order. Never expose credentials, PIN verifiers or internal history in reports.

Remember selected fields and their order, name language, sort and its direction, grouping, availability output, orientation, side margins and density defaults on this installation, excluded from backups/shared data. Pharmacy-specific filters and medication selections remain session state through navigation/rotation and reset on pharmacy/access changes; local-source consent is not retained as a default. Show pharmacy, timezone, generation/publication times, count, selected fields/sections and actual criteria before export. The first-five preview can expand; exporting always uses the complete captured result.

PDF uses A5 paper and defaults to portrait, compact density and standard side margins. Choose portrait or landscape, narrow/standard/wide side margins and compact/comfortable density. Increase all PDF type sizes by 1 point from the prior layout. Group the opening metadata under report details, medication scope and filters, and fields and presentation. Core information uses content-sized RTL table columns with 2-point compact or 4-point comfortable padding and no fixed 32-point row minimum. Selected optional details follow below the medication across the table width. Custom field order applies within the core columns and within the optional details. Preserve complete selected text, including long fields, in continuation rows/pages with medication references and repeated availability labels. Keep full pharmacy/category/section names despite shortened repeated headers, repeated metadata/table headings, page numbers, the current emblem, the thin logo-navy rule, and the 1,000-page fail-not-truncate cap. Render Arabic with Android text layout/Canvas and bundled fonts; actual shaping/bidi/wrapping/page-break acceptance requires device verification.

PDF and Excel use light blue, gold and vermilion fills for Available, Low and Out cells. Keep each status label in black and readable in grayscale.

Excel uses a Summary sheet for source/timestamps/scope/criteria and a Medications sheet with selected columns, filtering, frozen headings, RTL view, readable widths/heights, wrapping, alternating rows and availability colors. Category grouping determines row ordering; category values appear only when selected. Ordinary medications occupy individual rows; text exceeding cell/display limits continues in identified rows without truncation. Use explicit text cells without formulas/macros and a real OOXML workbook, not renamed CSV or backup JSON. Apply the selected field order to worksheet columns. Print on A5 with the selected orientation and side margins and fit the sheet to the page width without reproducing PDF pagination. Completion requires destination close; cancellation/provider errors may leave an external partial file. No universal spreadsheet/print acceptance is inferred from source or structural checks.

About shows the app icon, app name, installed version, a short Arabic description of the app's existing availability-information purpose, manual-update instructions, a developer credit, and a contact link. Use the exact confirmed developer display name محمد علي حجار and show hjjarmhmmdali@gmail.com as the email contact, with bidi isolation for the address. The contact action opens `mailto:hjjarmhmmdali@gmail.com` in an external email composer on user activation; it does not send email automatically. If no email app can handle it, retain the visible address and show a clear explanatory message. This is an informational contact link, not an in-app support/messaging service. About remains accessible through Settings to readers and admins under the existing viewing/recovery rules.

App updates are distributed as ordinary shared APK files and installed manually. There is no mandatory download URL, hosted release feed, online latest-version lookup, or “Update available” check. About tells users to request a newer APK from their admin. Preserve signing identity and package name across updates. Shared snapshot metadata may carry minVersionCode/schema compatibility requirements; an unsupported app retains its last usable local data and shows “Ask your admin for a newer APK.” Never automatically install APKs or block all access because a download link is missing.

After authenticating an incompatible snapshot for the configured pharmacy, allow cached viewing and recovery only until this installation satisfies the compatibility requirements. Preserve existing pending edits, their bases, local history, and uncertain publish attempts. Block new catalog/availability/shared-metadata edits, data-changing imports, PIN changes, and all manual or automatic publication, including republish, restored-content publication, rotation, and migration. Enforce this restriction in domain commands and UI even on an already authorized admin device.

Cached browsing/search/filter, authorized encrypted backup export, refresh, help/APK instructions, and recovery actions that do not edit or publish pharmacy contents remain available under their usual role checks. With no usable cache, show the update/recovery screen rather than accepting incompatible data. Persist the authenticated requirements across restart and connectivity loss; offline use or importing an older backup must not clear them for the same pharmacy. Satisfying compatibility restores ordinary command eligibility under the existing role and publication rules; it does not itself publish retained edits.

Implement the compatibility checks and command restrictions from M3 onward; M8 completes the manual-update presentation and release documentation.

## 11. Backup and restore

Admin export through SAF as `aqaqeer-backup-YYYY-MM-DD-HHMM.aqbak`, separate passphrase confirmed twice. Include retained pharmacy data and tombstones, confirmed base, pending operations, unresolved PublishAttempt records (candidate/base data, publication identity, included operation IDs, and transport progress), connection credentials/key version, and admin verifier. Capture these consistently in one local snapshot; do not retain an in-progress network request as runnable work. On restore, reconcile uncertain attempts with the live snapshot before acknowledging or replaying operations. Exclude active device identity, Keystore wrappers, and adminMode. History and pending operations contain no editor IDs or names. Never import an operational installation identity from backup. Import on a new phone generates a new device identity.

Use the larger `.aqbak` limit from section 6 for both export and restore. Keep the required v1 History array empty in new exports. Fully validate legacy v1 archives with History and ignore those rows when applying the restore. Document and implement bounded-memory processing and protected private staging appropriate to that limit; fully authenticate and validate a candidate before applying it. A backup above 10 MiB but within the documented backup limit must remain exportable and restorable. If even the backup-specific limit is exceeded, fail explicitly without silently omitting data, changing current data, recording backup success, or satisfying a maintenance prerequisite. An authorized admin must still be able to export retained compatible local data and pending edits while section 10 blocks editing/publication; exporting or restoring a backup does not bypass known same-pharmacy compatibility requirements.

Show admins a dismissible in-app backup reminder after seven days without a successful encrypted backup export on this phone. For a phone with no successful export, count seven days from its first admin authorization for this pharmacy. Persist the reminder baseline, last successful export time, and dismissal time locally; do not sync them or import them from backup. Record success only after the complete backup has been written and the destination stream closed successfully; cancellation or failure does not reset the timer. Dismissal snoozes the reminder for seven days. Readers never see it. It does not block work, create backups automatically, retain passphrases, or request notification permission. Clear its pharmacy-specific state when leaving.

Only the new initial payload is supported; reject unsupported schemas safely without development-format migration. Validate/decrypt/check references before changing current data. Restore from the admin hub is admin-only; onboarding restore has no existing role. Existing pharmacy replacement requires the typed pharmacy name and a warning about pending edits and the loss of local History if the backup belongs to a different pharmacy. Apply transactionally with recoverable staging; do not wipe first and then discover the backup is invalid.

Restore is initially local and paused for publish. Offer keep bot or enter replacement token, validate online, and confirm group identity. Replacing token for the same bot is different from selecting a different bot/group. A fresh bot/group uses the guided transport migration in section 12, not silent continuation. Offline restore shows unverified connection state.

Before publishing restored content to an existing group, fetch live snapshot, verify pharmacy identity, and compare. Reconcile pending operations or explicitly confirm replacing live contents from backup. Both reconciliation and content replacement must preserve the current live admin PIN verifier exactly; neither backed-up metadata nor restored pending PIN-change operations may replace it. Any later PIN change must use the explicit current-PIN-authorized flow in section 12. Replacement publishes as live revision+1 with parent=live publishId, never rewinds revision. Replacing credentials also follows section 12.

Restoring never restores admin authorization; require the PIN corresponding to the restored verifier before enabling local admin commands while the restore has not yet been reconciled with live data. Before publishing restored content to an existing live pharmacy, authorization must be checked against the current live verifier; authorization using a different backed-up verifier is insufficient. Observing a different live verifier ends the restored local authorization and requires the current pharmacy PIN. Recheck the live verifier before publication and require reauthorization if it changes again. An ordinary data restore cannot roll back the live PIN.

## 12. Credential maintenance

### Maintenance presentation

Maintenance starts with all task accordions closed and allows one open at a time. Technical identities start collapsed; sensitive tasks are labeled. Named step indicators derive from actual setup/import/restore/maintenance states.

### Connection issuance and rotation

Issue connection file: admin-only, after first confirmed publication; require a numeric file password of at least four digits, offer secure generation of 16 random digits with an explicit copy action, validate inline and show guidance to avoid dates, repetition and sequences (file and password via separate channels). On Android 6–9, warn beside Copy that other apps can read the clipboard. Existing valid numeric passwords remain usable; reissuing does not strengthen or revoke earlier copies.

Reissue/change file password: does not revoke old files or imported devices. Reimport is required only for recipients who need the new file, not every functioning device.

Same-pharmacy credential replacement: readers and admins may stage an imported `.aqz` as an explicit action to replace this device's own connection; require its pharmacyId to match the configured pharmacy. This narrowly scoped reader permission does not allow connection-file issuance, token/key rotation, transport migration, catalog edits, or publication, and never promotes a reader to admin. Enforce that distinction in both UI and domain commands. Preserve confirmed data, local history, pending operations, their original bases, and unresolved PublishAttempt records. Pause publication while replacement is staged.

Validate the candidate connection by fetching and authenticating the live snapshot with the candidate credentials; verify pharmacy identity and compatibility before activating it. Offline or failed validation leaves the active connection and usable local data intact, with the replacement pending or cancellable. After validation, activate the replacement through recoverable local staging, apply the live confirmed state, reconcile uncertain publish attempts, and rebase retained edits using the normal three-way merge and conflict rules. Do not replay old transport steps with obsolete credentials.

Require an authorized admin to explicitly review and confirm before these retained edits may publish; neither reconnection nor credential activation itself authorizes publication. A reader may complete connection replacement and view the validated confirmed snapshot; retained pending edits remain protected locally and cannot be reviewed for publication or published until admin authorization is obtained. A changed live admin verifier ends local admin authorization under the normal PIN-change rules, and reauthorization is required for admin review/publication. Never discard unpublished edits merely because credentials changed.

A different pharmacyId requires the separate leave/join or restore flow and cannot use this maintenance action.

Rotate bot token + snapshot key: explicit maintenance operation, require no pending edits or unresolved publish attempts and a fresh encrypted backup exported successfully within this maintenance flow as specified below. Explain cached data/old backups cannot be recalled. Before revocation, fetch and retain the latest authenticated snapshot and its publication identity and pause normal publication. Guide owner to revoke token in BotFather, input/validate replacement token, verify same bot/pharmacy/group, then use the replacement token with the old snapshot key to fetch and authenticate the live snapshot.

Reconcile with the retained state before generating a new key/keyVersion. Publish as live revision+1 with parent=live publishId, encrypt the candidate with the staged new key, and verify read-back with that new key. Persist both keys and phase information in protected resumable maintenance state until verification succeeds. This is a maintenance path, not the normal single-key refresh path. If the remote key or publication changes unexpectedly, pause for recovery. Only after verified publication, replace the active local connection and issue new `.aqz`. Persist resumable progress without discarding old local data if a step fails.

Other devices need a new file; old backups cannot automatically resume publishing with obsolete credentials. A new bot/group uses the guided transport migration below and requires a new pin.

Maintenance coordination: show a prominent instruction to appoint one maintenance admin and pause publication from other devices until rotation/relocation completes. Source changes continue to invalidate the backup checkpoint; no distributed lock is implied.

Maintenance backup prerequisite: both token/key rotation and guided transport migration require a new encrypted backup export within the current flow. First pause ordinary publishing, fetch and authenticate the latest available source snapshot, and apply/reconcile it; resolve pending edits and uncertain attempts before continuing. For migration with an unavailable source, first complete the explicit retained-snapshot recovery review described below. Then capture and successfully export the resulting local state through SAF, closing the destination stream successfully before proceeding.

Use the larger backup-specific size limit, during maintenance. An oversized or truncated export never satisfies this checkpoint. An earlier backup does not satisfy this requirement regardless of age. Export must precede token revocation, new-key generation, or destination publication. Cancellation/failure pauses maintenance without advancing those steps. Retain the completed-backup checkpoint with the exact source publication identity and protected maintenance state; interruption can resume from it only if reconciliation confirms the source state has not changed.

A changed source snapshot invalidates the checkpoint and requires a fresh export. Do not store the backup passphrase or treat the weekly reminder as proof of this prerequisite.

Guided transport migration (v1): provide an admin wizard for moving this pharmacy to a different bot and/or group. Require no pending edits or unresolved publish attempts and a fresh encrypted backup exported successfully within this maintenance flow under the maintenance backup prerequisite above; preserve the pharmacy UUID, catalog, availability, tombstones, local history, and this installation's identity. Pause ordinary publication and retain the original active connection and confirmed snapshot in protected resumable migration state.

When the old transport is available, fetch and authenticate its latest snapshot before preparing the destination. If unavailable, require explicit recovery confirmation showing the retained snapshot's publication identity/time and warning that unseen remote changes cannot be recovered; never imply the retained state is current.

Validate the destination token, bot/group identity, and permissions using the setup flow. Show source and destination identities for confirmation. Require an empty destination with no existing pin; an existing Aqaqeer snapshot or unrelated pin pauses migration for explicit recovery rather than being overwritten by the wizard. Generate a new snapshot key and increment keyVersion.

Publish the retained/reviewed pharmacy contents at the destination using a durable attempt and the bootstrap upload/recheck/pin procedure, preserving publication lineage with revision=source revision+1, parentPublishId=source publishId, and basedOnRevision=source revision. This is an explicit migration exception to the revision=1 bootstrap rule. Verify the destination snapshot by read-back before activating the staged connection or issuing new `.aqz` files. Recover interrupted or uncertain attempts by inspecting destination identity before retrying; never blindly create another publication.

Keep ordinary publishing paused until migration completion is confirmed. Cancellation before any destination publication restores the original connection. Once destination publication may have occurred, reconcile it before allowing cancellation or restarting; never silently switch back to publishing on the old transport. Explain that other devices need replacement connection files and should stop using the old transport. Migration does not erase old snapshots, revoke old bot credentials, or remotely stop old devices; document manual source retirement/revocation and warn that old devices may otherwise continue sharing a separate obsolete copy. Preserve local work on recipients through the same-pharmacy credential replacement flow.

Admin PIN change: admin enters current PIN then confirms a new PIN of at least four digits; reject a new PIN matching the current PIN before creating pending work. Warn about simple patterns without blocking valid numeric credentials; publish new verifier as a normal shared metadata change. After verified publication, the initiating phone remains authorized without entering the new PIN again. Apply this exception only when the verified live verifier matches the exact PIN change initiated and authorized on this installation; persist that association so lost-response recovery has the same behavior.

A different verifier observed during refresh, conflict resolution, or recovery requires reauthorization. Other devices require sync before accepting the new verifier and exit admin mode when they observe its change; they must enter the new PIN to regain admin authorization. Offline devices cannot be remotely locked immediately. No undocumented PIN recovery bypass.

## 13. Screens and implementation

Launch splash; wizard; one-time admin PIN authorization; Home; medication detail; admin availability editor/pending queue; medication CRUD/CSV preview; section/category/form management; local history; exports; backup/restore; users/files/rotation; Settings; About; update/recovery screens. Home is the primary destination after launch/onboarding; Settings and admin tools are reached through its grouped drawer as specified in section 9. Menu visibility and command authorization both enforce local mode and compatibility restrictions. Settings includes appearance, list display, dates/bar placement, and access to About.

The admin hub consolidates refresh/recovery, same-pharmacy replacement connection import for readers and admins, admin PIN change, leave and maintenance tools. Admin PIN change and other admin-only actions retain their authorization checks. Do not include app-lock or Lock admin mode controls.

### Admin hub and review affordances

Group admin tools by catalog, activity, sharing, data protection and device actions. Readers see authorization and connection tools. Show the applicable maintenance, update or restore notice with its next action, and explain why connection export is unavailable when it is shown disabled. Keep the local leave action visually distinct and show it once. The existing-state setup checklist shows progress when collapsed and can be hidden when complete.

Publication-review counts filter the visible review only, not publication scope. Conflict comparisons adapt between columns and stacked labeled values. Copy actions target eligible non-secret IDs with feedback. Provide a standalone, comprehensive Arabic Reader Guide as a standard scrolling page with accessible headings and paragraphs, rather than an expandable legend inside About. Cover first join, reader scope, sections, names/strength/forms, availability, search/filtering, category/dosage-form grouping and ordering, details/expiry, refresh/offline freshness, fetched markers, display/accessibility preferences, navigation, same-pharmacy connection replacement, updates, privacy and troubleshooting. Include only reader-relevant status explanations and direct administrative problems to the responsible admin; do not include admin operating instructions. The guide is available offline before configuration and during protected-storage recovery, and in Standard and Demo. About retains version, attribution, contact and manual-update information.

Kotlin, Compose/Material 3, MVVM with immutable UiState, Repository, Room/SQLCipher, Hilt, DataStore, WorkManager, OkHttp, kotlinx.serialization, Android PDF/text layout. Minimum SDK 23 for Standard and Demo, with Android 6 initially offered as a preview after focused offline emulator and signed APK checks. Choose current supported stable compile/target SDK and compatible dependencies at implementation time. Package `com.aqaqeer.app`. Permissions INTERNET, ACCESS_NETWORK_STATE, RECEIVE_BOOT_COMPLETED and WAKE_LOCK for network and work scheduling. SAF only. Reader background refresh uses deferrable Android jobs without a foreground service or notification.

## 14. Milestones and acceptance

Acceptance scope (user decision, 2026-11-13): actual BotFather token-revocation/second-destination migration campaigns requiring extra disposable Telegram resources, additional device/emulator/provider coverage, human visual/print review and spoken TalkBack acceptance are not required delivery gates. Preserve these as unverified coverage limits, without requesting those resources. Existing automated CI checks and functional/security/accessibility requirements remain; this scope decision neither executes checks nor resumes stopped activities. Release signing/update continuity still requires the production signing identity.

Every milestone must build, satisfy its behavior checks, and report actual validation. Use fakes until real integration is scheduled; do not require private credentials in tests or source. Demo data is debug-only and must never mix with a real pharmacy. Local and hosted debug builds allow standard, demo or both to be selected; the two flavors remain independently buildable. Demo opens directly into a local psychiatry sample pharmacy in Reader mode, with a Settings choice for simulated Admin and temporary local edits with an explicit launcher name, verified substance/strength/form identities and fictional availability/expiry.

Demo Admin uses the standard admin hub, CSV import/template/results/retry and report preview/Excel/PDF export screens against the isolated sample workspace. Reports default to the simulated published catalog, with explicit draft inclusion. CSV uses the same row planner, duplicate/stale-target guards and 50-row chunk semantics; commits update only the demo workspace, history and pending work. Exported files are real user-selected files containing sample data.

Include a larger sample catalog with illustrative side-effect-management categories, without clinical treatment instructions; the maintained identities/categories belong in [demo data](demo-data.md). Demo modes use the shared UI and domain validation: Reader hides OUT and has no status choices/editing; simulated Admin supports medication/status/bulk/Undo/taxonomy edits, pending review and History on process-local samples. Switching modes retains temporary edits; a confirmed reset restores the seed/clears pending and History, while a new process resets to Reader with fresh samples.

Neither role nor sample edits are persisted to database identity/catalog; existing installed demo rows remain untouched. The demo has an in-memory simulated connection/publication, online/offline controls, setup, connection-file issuance/replacement, a sample PIN initially 1234 and simulated credential rotation. Readers see the last simulated publication; admins see their pending edits. Publish acknowledges the sample work and refresh records a simulated read; offline edits may publish on simulated reconnection. No real Telegram requests are allowed. Demo connection files deliberately use an invalid production payload schema and a fake-token marker; demo import accepts only its own marker/pharmacy/key version.

Demo backups use the existing encrypted envelope around an explicitly tagged demo-only catalog/base payload with an empty History array; standard backups and demo backups are mutually incompatible. Restore validates before replacing the sample workspace, preserves the current in-memory History, ignores History from older demo files, removes simulated admin authorization and pauses publication for explicit review; pending work is rederived from the restored base and catalog. It does not demonstrate live-PIN reconciliation or a real remote conflict. Simulated PIN/connection state is not restored. Leave resets samples and returns to Reader after the ordinary confirmation. Reset/restore invalidate captured report/CSV workspaces.

Deliberate differences: a fresh process returns to samples and Reader mode; Settings retains its quick role switch. Demo opens directly into samples instead of real create/join onboarding. Real transport migration, distributed conflicts, uncertain Telegram outcomes, durable recovery/maintenance journals and production PIN throttling are not simulated. Standard remains unconfigured until the user creates, joins or restores a pharmacy; its authorization/storage/transport policies remain unchanged.

| Milestone | Scope and acceptance |
| --- | --- |
| M1 | Secure/DB/model/seeds/demo foundation; supplied branding/splash/About, read-only Home/detail and grouped RTL shell. Verify invariants, routing without network/minimum delay, exact About credit/email/mailto and missing-handler fallback (§9–10), themes/navigation and launch where a device is available. |
| M2 | Search/filter/sort/grouping/card/name preferences, availability/expiry/tips and refresh/publication/offline-age display (§8–9). Verify boundary cases, missing-language fallback, persistence, relevance-to-browsing reset, visible non-autofocused search and usable narrow/large-RTL multi-select filters with OR/AND semantics. |
| M3 | File/snapshot crypto/import, fake/real read adapter, atomic pending-preserving refresh and authenticated persistent compatibility enforcement (§6/8/10). Before reader work, document backup caps/resource safeguards. Check password/corruption/schema/pharmacy/size failures, including unreliable stream lengths. |
| M4 | Offline/online onboarding, bootstrap prerequisites, persistent one-time PIN authorization, keys and leave (§3–5/8). Check startup routes to local onboarding/Home/recovery/update without waiting for Telegram, Keystore/restart/API authorization; creation/real first publication share the M6 path. |
| M5 | Guarded admin CRUD/taxonomy fallback/tombstones/history/pending and current single-pair immediate-save/bulk-preview flows (§7/9). Check captured medication/section, inert unchanged/idle cancellation, no retargeting on section changes, delete/reassignment/last-section/atomicity, role menus and net-pending banner counts. |
| M6 | Bootstrap/media replacement, merge/durable attempts/lost-response/read-back/recovery (§8). Check blocked/uncertain banner state, exact acknowledged-operation removal, edits during upload, fake transport faults, compatibility guards on every publication path and dedicated-group integration. |
| M7 | Local history/Hijri, CSV/reporting, staged backup/restore/reminders and credential maintenance (§9–12). Check duplicates/row rollback, legacy archives with History >10 MiB within the backup cap, omission from new exports and preservation on same-pharmacy restore, over-cap data/success preservation, Unicode/resource/provider/interruption failures, source-bound fresh backup receipts, live-PIN reconciliation/replacement, reminder success/failure/dismissal and pharmacy-time date consistency. |
| M8 | Manual APK compatibility/update flow, release resources/signing, docs/checklist (§10/13). Check preserved data/pending/recovery/help while unsupported and restored eligibility without automatic publication after update. Keep signing keys private; identify unsigned output honestly. |

Required tests target behavior: nonconflicting offline edits survive refresh; conflicting fields require choice; delete-versus-edit cannot resurrect silently, and local deletion versus remote edits requires explicit review including affected linked records; retry cannot duplicate acknowledged operations; first pin/media replacement work; invalid files never overwrite current data; reader domain commands reject writes; device-local admin authorization never exports; blank CSV update cells preserve values; CSV import/result files and Excel/PDF reports preserve intended Arabic/number meaning; restore never auto-overwrites live data.

Restore reconciliation and confirmed replacement must retain the live PIN verifier even when backup metadata or restored pending operations contain a different verifier; the old PIN alone cannot authorize publication, and a further live-verifier change requires reauthorization. Visual PDF and Android Keystore/lifecycle checks need device/emulator validation, not only JVM tests.

Also verify refresh detects media replacement on the same message, repeated edits merge correctly without losing local history, bootstrap works without an existing snapshot, key rotation resumes after interruption, same-pharmacy credential replacement preserves pending edits and reconciles uncertain attempts without automatic publication, failed replacement leaves the active connection intact, readers can replace only their own same-pharmacy connection without gaining admin command access, guided transport migration preserves pharmacy identity and resumes safely after interrupted destination publication, and backup/restore reconciles an unacknowledged publish.

Compatibility checks must verify that authenticated higher minVersionCode and unsupported-schema observations preserve usable data and pending work while rejecting new edits and every publication path in domain commands; restart, reconnection, and older-backup restore cannot bypass the restriction. Invalid authentication or a different pharmacy must not activate it. Authorized backup export and help remain available; a compatible update restores ordinary eligibility without itself publishing pending work.

Deliver source, a root README, and organized documentation under `docs/`: requirements, architecture, build, plan, validation, branding, operations and Arabic user guide. Technical documentation is English. Document best-effort concurrency, credential sharing, device-local history and empty history on new installs, password reissue versus revocation, signing continuity, normal APK sharing, and ordinary recovery steps. The operations document and Arabic user guide must explain the separate backup size limit, preservation of all retained history, and that restoring over an existing live pharmacy preserves its live PIN and requires authorization with that PIN before publication. Document cached viewing, retained pending work, backup/help access, and blocked editing/publication when a newer compatible APK is required.

The deterministic derived-timestamp rule is documented in architecture. Document the deterministic Hijri calendar convention before M7. Real Telegram integration needs a dedicated group; Keystore/lifecycle/PDF checks need devices; release distribution needs signing credentials with continuing identity. Use fakes and record unperformed checks when those prerequisites are unavailable.
