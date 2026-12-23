# Product requirements

Product/acceptance contract. [Plan](plan.md) = remaining work; [validation](validation.md) = executed checks.

[Access/onboarding](#3-access-model-and-device-lifecycle) · [Data/publishing](#8-sync-and-publishing) · [Medication/UI](#9-medication-behavior-and-presentation) · [History/reports](#10-history-import-exports-updates) · [Backup/restore](#11-backup-and-restore) · [Credential maintenance](#12-credential-maintenance)

## 1. Working agreement

Follow [repository working rules](../AGENTS.md); explain decisions for a beginner; preserve settled requirements; ask when an answer materially changes scope, security, destructive actions or architecture. Work stays in this repo; report observed results, limitations, run instructions. Compatible stable dependencies; verify official guidance; pin versions; explain meaningful deviations.

**Confirmed publishing model:** admins coordinate so only one publishes at a time. Telegram-only v1, best-effort, no guaranteed distributed lock/atomic conditional write. Reconnection may auto-resume queued publishing; overlap must be coordinated by admins. Never claim guaranteed concurrent writes.

## 2. Product and scope

Android app, one pharmacy per phone, <100 medications, ~60 trusted users. Availability by section. V1 Arabic-only full RTL; English medication names/other specified English fields supported with correct bidi. No language selector/English interface in v1. Information only — no patients, prescribing, quantities, billing, inventory transactions.

Distribution: ordinary APK file sharing (messaging/file transfer). No hosted download link/release service. Manual installs; updates retain package + signing identity. Telegram private group + one bot hold the shared encrypted snapshot. Offline viewing + local admin editing. No server/LAN in v1.

1–5 sections, initially one starter section; independent per-section medication statuses.

## 3. Access model and device lifecycle

Reader = default after importing a connection file: browse, search, filter, refresh, same-pharmacy credential replacement (§12) — connection-only, never grants admin. Admin: catalog/availability editing, history, imports/exports, backup/restore, connection issuance, credential maintenance (subject to §10 unsupported-version restrictions).

Readers: no PIN/app lock. One-time promotion uses pharmacy-wide numeric PIN ≥4 digits, salted PBKDF2-HMAC-SHA256 verifier, 200,000 iterations; verifier in shared metadata, PIN never stored. Reader must sync verifier first. Failed promotion + current-PIN change share a protected local increasing time-based delay (independent of wall-clock; survives restarts; conservatively restarts after reboot; reset on success). Slows casual attempts only, not offline guessing.

Admin authorization is device-local, persists across restarts/backgrounding; admin phone opens directly (no repeated PIN/biometric/device-credential). No routine Reader switch or Lock admin action. Ends on leave/restore; changed shared verifier requires reauthorization (§12) except the initiating phone after its own verified PIN change. Setup creator starts admin. Local random device ID for authorization/recovery only. No editor names/attribution collected.

Trusted-user model: all devices share bot credentials + snapshot key. Reader/admin enforced in UI + domain commands, not Telegram — technically-accessed readers can extract credentials, inspect verifiers, forge writes. Never claim cryptographically enforced reader rights/confidential shared metadata; if required, stop and redesign credential separation.

Leave pharmacy clears app-owned data, pending edits, keys, credentials, cached imports, pharmacy-scoped selected-section preference (cannot erase externally shared originals). Warn on pending edits on any device; admin types pharmacy name; reader leaves after confirmation. Telegram/external exports remain.

## 4. Onboarding

Choices: create pharmacy, join with `.aqz`, restore `.aqbak`.

Create: name, timezone (default Asia/Damascus), admin PIN confirmed twice, one section, protected system entities, form seeds. Validate before accepting. Once accepted: progress replaces PIN inputs while their UI values clear (no required/mismatch errors from clearing); invalid input stays correctable. Failure: keep actionable error, fresh PIN entry, no immediate invalid-marking of empty fields, no resubmission while busy. Offline local setup allowed. “Local draft — not shared” until Telegram setup + first publish finish.

Telegram setup: BotFather token guidance; validate `getMe`; dedicated private group; bot admin with message/document + pin permissions. Reserve pins for Aqaqeer; advise restricting human pinning. Discover group via `getUpdates` **setup-only**, fresh user-sent command + random challenge; show group name, request confirmation; only one setup device polls. Check webhook, explain conflicts, never silently remove integration. Validated manual group-ID fallback. Positively unrelated pin found → explicit confirm to unpin that exact reviewed message + recheck before saving; never clear all pins or bypass bot-owned-doc/auth/damaged-snapshot failures. Unpin leaves message; not undone by cancelling; another older pin needs fresh review.

Offer “Publish empty pharmacy now?” (default Later). Checklist: add medication, optional categories, finish Telegram setup, publish. Connection issuance requires one successful published snapshot.

Join: SAF or Android file-open intent; file password; validate/decrypt into temp candidate; verify first snapshot. Never replace configured pharmacy via import (same-pharmacy replacement = §12 maintenance). Offline join may save pending connection; no medication data until first valid sync.

Restore: §11. Recovery depends on retained devices/backups/Telegram credentials; one lost phone ≠ necessarily total loss. Forgotten backup passphrases unrecoverable.

## 5. Local storage and persistent admin authorization

Room + SQLCipher; random DB key wrapped by Android Keystore AES-GCM. SecureStore abstraction (Keystore-protected encrypted storage) for credentials. DataStore = non-secret preferences only. Secrets/DB/key blobs excluded from platform automatic backup.

§3 authorization (no lock/timeout/repeated unlock; current PIN for PIN changes; no restored admin authorization). Catalog DB Keystore wrapper available without user authentication. Device-local admin authorization enforced in domain commands + UI. Keystore invalidation → recovery flow, never silent wipe. Screenshots allowed. Secrets out of APKs/logs/crash reports/clipboard diagnostics/error URLs (§11 backup exclusions).

### Initial compatibility baseline

Fresh Room schema + revised connection/snapshot/backup contracts = version 1. No development-version conversion/migration. Reject incompatible storage/files without wiping/silently accepting. No editor attribution anywhere (pending ops, publication metadata, staging). Keep timestamps, operation IDs, publication lineage, installation-bound PIN authorization. Timestamp ties: `(authoredAt, operationId)`; never resolve business conflicts by them.

## 6. File formats

`.aqz` (connection) + `.aqbak` (backup): versioned encrypted JSON envelopes `v, kdf, iter, salt, nonce, ct, tag`.

v1: PBKDF2-HMAC-SHA256, 200,000 iterations; random 16-byte salt; AES-256-GCM; random 12-byte nonce; separate 16-byte tag; standard Base64; AES key 32 bytes. AAD = UTF-8 `aqz:v1`/`aqbak:v1` + raw salt + raw nonce. Snapshot encryption uses shared random 32-byte snapshot key directly; envelope `v, nonce, ct, tag` (integer `v=1`, standard Base64, fresh random 12-byte nonce, separate 16-byte tag; no salt/KDF). Snapshot AAD = UTF-8 `aqsnapshot:v1` + raw nonce.

Encrypted payload includes stable `compatibility` (`schemaVersion`, `minVersionCode`, `keyVersion`); authenticate before trusting. Reject duplicate JSON keys, malformed/missing fields. Before M3: document example envelopes + fixed crypto test vectors for all three domains incl. cross-domain rejection.

Validate version, fixed v1 KDF settings, lengths, payload structure; never accept unbounded iterations. Complete input/output envelopes (incl. Base64 overhead) capped: **10 MiB** connections/snapshots, **64 MiB (67,108,864 bytes)** backups — enforced on actual bytes even with unknown stream lengths. Legacy v1 archives with History use the backup cap + [bounded safeguards](crypto/FORMATS.md); never report export success its own reader would reject. Wrong password/corruption share “Incorrect password or damaged file”; unsupported format distinguished pre-decryption.

`.aqz` payload: schemaVersion, pharmacyId (UUID), pharmacyName, botToken, groupId (64-bit), snapshotKey (32 bytes), keyVersion, createdAt. No role, admin PIN, backup passphrase, device identity, unlocked state. New password at issuance (≥4 numeric digits; Arabic digits accepted, normalized to ASCII; short numeric = limited offline resistance — explain). Plaintext passwords never retained.

Backup passphrase: free text ≥8 chars, no trim/normalization, never stored. Payload includes schema + export timestamp.

Changing file password re-encrypts new files only; existing devices/credentials stay usable. Real lockout = Telegram token revocation + new snapshot key (§12).

## 7. Data model and invariants

Stable UUIDs for shared entities. Timestamps = UTC instants; business dates = Gregorian LocalDate; pharmacy timezone defines “today” (incl. exports). Local display prefs never change shared dates.

Shared records:

- Pharmacy: pharmacyId, name, timezone, schemaVersion, adminPinVerifier (salt/iterations/hash), min supported app version, keyVersion.
- Category/Form: id, nameAr, nameEn?, orderIndex, isSystem.
- Section: id, nameAr, nameEn?, orderIndex, isActive.
- Medication: id, nameAr?, nameEn?, genericAr?, genericEn? (≥1 scientific name required), brand?, formId, categoryId, strength, note?, expiryDate?, expirySoonThresholdDays (default 60), createdAt, updatedAt.
- Availability: unique (medicationId, sectionId), status AVAILABLE/LOW/OUT, updatedAt.
- Tombstone: entityType, entityId, deletedAt, operationId (retained whole v1; sync records, not visible items).

Local-only:

- HistoryEntry: id, operationId?, entityType, entityId, entityName, field, oldValue, newValue, editedAt, observedAt?, publishedRevision?. Remote observations carry separate observation time; history tracks changes, never people.
- DeviceIdentity: installation UUID, displayName, adminMode, createdAt, lastSeenAt.
- ConnectionSecrets: botToken, groupId, snapshotKey, keyVersion.
- SnapshotState: confirmed snapshot/base, authenticated publishedAt?, revision, publishId, pinnedMessageId, documentFileId, documentFileUniqueId, lastSuccessfulSyncAt, retained authenticated compatibility requirements restricting this installation.
- PendingOperation: UUID, transactionId, target entity/field, base value, intended value, author/time, basePublishId.
- PublishAttempt: stable publishId, retained base payload, candidate payload, included operation IDs, transport progress (uploaded file/message IDs).

Confirmed state separate from pending edits. Admin visible = confirmed + pending (labeled unpublished). Readers: confirmed only. Admins don't routinely switch roles. Refresh never erases pending.

System Uncategorized + form Other: fixed IDs, localized names, cannot rename/delete. Categories initially only Uncategorized (no other starters seeded). Seed 15 forms: Tablet, Capsule, Syrup, Suspension, Injection, Drops, Cream, Ointment, Suppository, Inhaler, Patch, Sachet, Spray, Gel, Other.

Specified names trimmed + required. Scientific names lead everywhere (browsing, editing, history, conflicts, reports), then strength/form, then optional commercial names. Never fabricate missing name/translation. Blank optional names = null; strength required text.

Taxonomy/section names unique under name normalization within type (search-only standalone-ء expansion doesn't affect uniqueness). Manual + CSV duplicate identity: overlapping normalized scientific/commercial names + same form ID + strength key (digits normalized, whitespace/case ignored, units never converted) + matching normalized brand/commercial-AR/commercial-EN (blank = absent). Any optional-field difference distinguishes products without confirmation (e.g. `500mg` = `500 mg` = `٥٠٠ mg`; different strength/form distinct). Exact duplicates: warn + explicit continuation; never merge IDs silently. New saves normalize strength digits + collapse whitespace; no bulk rewrite of existing catalogs.

Fresh contract: Room v1, snapshot/backup payload schema 1, no price/currency anywhere (models, storage, wire, CSV headers/clearing, reports, validation). Prior development upgrades removed; no upgrade/import guarantee for earlier installs/files. Never delete DBs/keys, enable destructive fallback, or change app version/counters for this reset.

Deletion requires existing target (else clear error, no work/tombstones). Taxonomy forms clear checkbox + typed name on row/type change, New, successful save/delete; blank section forms default active, existing load saved value. Category/form delete atomically reassigns linked medications to fallback + per-medication changes + one deletion summary + tombstone. Medication delete removes visible medication + availability; preserves history + tombstone. Section delete cascades availability, requires typed name, cannot remove final section. Deactivation preserves availability; all sections may be inactive (explicit closed-sections state).

Creation atomically initializes AVAILABLE pairs in every existing section (+history/pending). Editing preserves availability; missing/later-section pairs display OUT. Only AVAILABLE/LOW/OUT supported everywhere (former 4th state removed; no conversion). New Add/Edit drafts + blank/omitted-form CSV creates use seeded Tablets by ID, fallback Other; existing forms/restored drafts/explicit CSV choices retain values.

## 8. Sync and publishing

### Transport contract

Dedicated private group; one stable bot-owned pinned document. Pin reserved for Aqaqeer; unrelated/missing = invalid. Caption = discovery hint (app marker, revision, publishId, time); authenticated payload authoritative; caption/payload disagreement = error, never blind acceptance.

Telegram ops: getMe, getChat, getFile, sendDocument, editMessageMedia, pinChatMessage, targeted unpinChatMessage; setup-only getUpdates/getWebhookInfo. Permissions verified at setup. Never getUpdates as publish lock/history feed. No human publication notices/change summaries in v1. Candidate uploads create transport messages (may remain for manual cleanup).

Snapshot: stable v1 compatibility header + revision, publishId, parentPublishId, basedOnRevision, publishedAt, pharmacy metadata, entities, tombstones. History device-local, excluded entirely. No credentials, unlocked state, plaintext passwords.

UUIDs identify publications, don't order them. Parent identity detects competing publications. Never resolve divergent branches by device clock/UUID order.

### Read

Configured Reader: background + foreground share one saved deadline. After each successful check (incl. unchanged), fresh random 12–14 h delay. Opening app runs overdue check; earlier openings use saved catalog. One scheduled job; concurrent requests coalesced. Android/network may delay background work.

Reader manual refresh available 20 min after most recent actual Reader check started (success or failure). Offline taps/joining running check don't move deadline. Show remaining wait. Manual may use available network without Android validation; automatic requires validated connectivity. Pause while leaving/restoring/in maintenance.

Temporary failure → one automatic retry after randomized 5–7 min (even in manual cooldown); a retry contacting Telegram restarts cooldown. All Reader paths honor `retry_after` (+jitter on automatic rate-limit retry). Retry failure → normal schedule. Missing pin checked on normal schedule. Pause automatic checks for revoked credentials/denied access/required update; keep saved catalog. Eligibility + active connection rechecked before applying.

Admin foreground refresh: current 5-min successful-sync age check + busy/offline/publishing guards; manual bypasses age check. Demo refresh simulated/manual. Read never publishes.

Cache validated bot identity in memory by token digest; retain both pin checks; respect read `retry_after` (no automatic write replay). Fetch pinned message; compare document file identity + caption marker vs last validated snapshot (stable message ID alone never proves unchanged). Download on identity/marker change; always during publication verification/recovery. Authenticate → validate pharmacy/schema/references → apply confirmed state atomically; preserve history, rebase pending. Record locally observed remote field changes (no unseen intermediates, no other device's history). Failed download/decrypt/validation leaves previous usable state intact.

Show last-successful-refresh and publication times separately. Successful unchanged refresh updates refresh time. Offline/saved indicator when validated connectivity absent; amber warning ≥24 h stale. Missing refresh = never refreshed; future timestamp not stale. Publication time never substitutes. Failures keep explicit errors. No cache → empty offline/error screen, never fictitious empty pharmacy.

Post-pull: brief inline result distinguishing updated vs already-current; accessibility-announced, recommended timeout, scoped to originating pharmacy/visit. Configured shared pharmacy awaiting first successful refresh with no catalog: one refresh action + offline connection explanation (valid empty catalog = ordinary empty state). Offline notice: readers can still search saved data.

Missing/unrelated pin → “Snapshot unavailable — contact admin”; admins get explicit republish/recovery (even with no pending edits): show retained publication identity/time + unseen-remote-changes warning; explicit confirmation of reviewed retained catalog required before publish+pin. Reconcile unresolved attempts; retain durable upload/write progress; recheck observed pin immediately before mutation; authenticate read-back before acknowledgment; changed pin → renewed review. Auth/damaged/network/permission failures never silently enable it; valid live snapshot → ordinary refresh/publication. Never auto-replace missing Telegram data with stale local state.

Compatible authenticated forward revision gap may auto-apply only when visible catalog = confirmed base, no pending edits/attempts (rechecked in app transaction); strict lineage when local work exists. Direct next revision still needs matching parent; reused publication identities rejected. Unexplained lower revisions / same-revision-different-publication → admin recovery, preserving both sides. Different pharmacyId always rejected.

Authenticated snapshot requiring higher minVersionCode/unsupported schema → §10 persistent viewing/recovery-only state (retain last usable confirmed data + pending; don't apply payload). Unauthenticated/damaged/wrong-pharmacy never activates restriction.

### Merge before publish

Every normal explicit/automatic publish fetches current valid remote snapshot first (first publication + staged rotation: explicit paths below). Compare saved base, local ops, remote:

- Remote = base → apply local change.
- Local = remote → mark satisfied (no duplicate history).
- Different fields/entities → combine automatically.
- Same field changed differently → ask base/mine/theirs; never last-timestamp-wins.
- Remote deletion vs local edit → discard or explicit restoration after review; never silent resurrect. Remove local+remote tombstones for restored entities in final merge (local audit preserved); no broader incoming rejection rule.
- Local deletion vs remote edit → pause, show changes since base; explicit confirm deletion or keep updated remote. Never silent deletion win. Applies to medications, sections, categories, forms incl. cascade/reassignment-linked + newly linked remote records. Unrelated remote changes need no deletion review. Confirmation bound to affected remote records (scope change → renewed review); confirming recomputes dependents vs reviewed live state as one transaction; keeping cancels pending deletion + derived ops without erasing history. Recheck before publication if remote changed again.
- Validate references, unique names, section limits, dependents after merge. Delete/reassignment = one transaction.

Repeated unpublished edits to one field: merge final value vs original confirmed base; every actual edit stays in history; returning to base removes net pending change (not history). Preserve transaction dependencies; don't collapse across in-flight boundary. Derived `updatedAt` never independently conflicts; derive from accepted changes by documented deterministic rule, never to choose conflicting business values.

Choices per medication/entity with field details; cancel preserves edits; changed remote → repeat comparison.

### Publish and retry

Manual Publish when compatibility permits. Online-saved edits wait for admin tap (saving alone doesn't publish). Saved edits auto-attempt when connectivity returns while app active + admin-authorized. Normal foreground refresh without connectivity recovery doesn't publish online-saved edits. Refresh+merge first. Pause for conflicts, missing authorization, unsupported app/schema, restore review, credential maintenance; never choose conflicting values silently.

OS-stopped/backgrounded app: deferred reconnect publication resumes next foreground (no background promise). Indicate queued changes may share automatically after reconnection. Serialize per device; multiple retained attempts → clear recovery error (never removed); capture fixed operation-ID set (edits during upload stay pending for next trigger).

Home top-bar pending control + publication review (§9) expose existing explicit Publish; reflect publishing/blocked/retry/uncertain states without changing triggers. Don't clear included changes or announce success until verified read-back/reconciliation acknowledges; outside edits remain pending.

First publication (bootstrap): validate Telegram setup; verify no existing Aqaqeer snapshot/unrelated pin; revision=1, parentPublishId=null, basedOnRevision=0; upload → recheck pin → pin → verify. New pin pauses for review. Existing snapshot → normal merge/explicit recovery; never treat post-publication missing snapshot as fresh.

1. Refresh, merge, resolve conflicts, validate.
2. Persist candidate + stable publishId; parent=current publishId; revision=current+1.
3. Upload encrypted candidate as document; retain file ID + message ID.
4. Re-read pin; parent changed → stop/rebase, never knowingly overwrite.
5. Stable message: `editMessageMedia` to candidate file ID + new caption. First publication/recovery: pin uploaded document (explicit confirmation where needed). Explicit unrelated-pin recovery: unpin only reviewed message by ID after final identity check + durable WRITE_STARTED checkpoint; recheck remaining pins before pinning replacement. Interruption may leave old message unpinned; attempt + work retained for renewed review.
6. Read back; verify expected publishId + authenticated payload. Only then acknowledge included ops + history revisions.
7. No separate announcement; unused uploads may remain.

Timeout/termination: retain PublishAttempt; inspect remote identity before retry. Candidate already current → acknowledge. Exact candidate no longer current → compare retained candidate/base + intended changes vs live state for satisfied ops (never shared history/permanent remote log). Otherwise rebase pending ops; ask when ambiguous; never blind-replay overwrite. Respect `retry_after`; bounded exponential backoff (transient); stop auto-attempts on invalid credentials/permissions. No infinite spinner.

**Limit:** another device can write between last check and media edit, or after read-back — zero lost updates under overlapping publishes not guaranteed. Keep candidate uploads + retained local state for recovery; never market as distributed lock. Guaranteed concurrent writes need a different coordinator.

<a id="initial-ui-baseline--2026-11-16"></a>

## 9. Medication behavior and presentation

§7 field contract; preserve non-price fields, history, pending bases, publication identity, crypto protections.

### Expiry and availability cues

Expiry optional; threshold nonnegative integer, default 60. Past-expiry edit → non-blocking warning. Before today: Expired magenta outlined badge. Today..today+threshold inclusive: Expires soon, purple outlined badge («صلاحية قصيرة» in Arabic badges/reports). No date: no badge. Expiry colors distinct from availability (light+dark). Expired retain recorded availability (never inferred). “Expiring soon” exports exclude expired, saying so.

Other-section hints: installation-local, disabled by default. Settings enables compact supporting-text hint (compact+expanded cards) listing full names of other active sections with AVAILABLE. Any-section admin view; readers keep OUT condition in displayed section. LOW/OUT elsewhere never qualify. No dismissal/icon/separate surface; wrap, never truncate. Location hint only (not therapeutic recommendation); no session state; no effect on cross-section search/notices. Excluded from backups.

### Search matching

250 ms debounce; match AR/EN names, generics, brand, strength; Western/Arabic/Persian digit normalization. Search-only normalization: remove diacritics/tatweel; fold hamza-alef, ؤ/و, ئ/ي, alif-maqsura/yaa, taa-marbuta/haa; ignore standalone ء; lowercase English; normalize spaces. Always active (no switches); never broadens taxonomy uniqueness/duplicate detection (§7). Empty-reduced query restores browsing immediately, no highlights. Stored spelling preserved.

New normalized query → results start; same query preserves scroll on refresh. Tokens: all must match. Rank: scientific name (both languages shared priority) > commercial AR > commercial EN > brand/strength; within field exact > prefix > substring; stable ties by scientific ordering below.

Highlight via normalized→original offset mapping (diacritics/bidi preserved; missing optional names never match). Examples: مسؤول/مسول, رئيس/رييس, دواء/دوا, أَسْبِرِين/اسبرين, دوـاء/دوا, على/علي, حبة/حبه; باراسيتامول/باراسيتامون distinct. Ranges cover matched letters + attached marks incl. ignored hamza inside/after match.

### Home controls and filters

Always-visible search field (selected top/bottom) for readers+admins; no icon-only search mode. Arabic hint + explicit clear. Bottom field compact 48 dp (normal text), grows for larger text; 48 dp filter control with accessible target. No autofocus/keyboard on open by default; tap starts input. Clearing restores browsing sort (§ sorting).

One current section tab. Section-tab bar: thin rounded outline (top+bottom placements), sliding primary indicator under current tab, tonal fill animated separately, bold label full width reserved, 12 dp card corners. 48 dp Filters button in search field's logical trailing slot (left in Arabic), count badge when active; Filters last at logical end; 48 dp clear-filters funnel-with-X immediately before it only while filters active (“Clear filters” label+tooltip), resetting status/category/extra filters (not search/section/grouping; no reset row under search). What’s new before final filter pair when reader control present.

Clear action moves to leading slot when query nonempty (else search icon). Editable admins: Add immediately outside field at logical end (former external filter position; no floating overlay). Filters opens one sheet: distinct labeled status / category / Additional filters (expiry, unpublished for admins, fetched changes) groups, 24 dp between groups, smaller internal gaps; wrapping choices apply immediately; summary/reset follows all groups (reset clears status/category/extra, not search).

No separate quick-filter bar (either role). Admins via sheet: Available only (AVAILABLE+LOW; replaces statuses, retap clears status restriction preserving independent filters), individual statuses, categories, expiring soon, Unpublished, fetched changes. Readers: “What’s new” control in trailing search row (before final Filters/clear) when changed IDs/removals exist or filter selected; <480 dp×max(1,font scale) row width → 48 dp changes-icon toggle (tooltip/label/selected state), badged with pharmacy-wide count of retained changed IDs + displayed removal names (cap `99+`, full count in label); wider → text chip. Presentation switch preserves query/cursor/composition/focus. Long-press = bulk entry (no Select/«تحديد» button). Selected-empty What’s new stays available with dedicated empty state + turn-off-filter action; distinguish “no retained changes” from “none to show in current view”.

Normal readers browse only AVAILABLE/LOW in current section (incl. search + cross-section hints; OUT hidden; no stock chip/status choices; reset can't remove rule). Admin sign-in restores saved admin statuses; sign-out reapplies reader visibility. Demo Reader same visibility/status rules; simulated Admin gets normal admin controls. Demo seed revision 1: only AVAILABLE/LOW/OUT, complete pairs. Dimensions AND-combine; statuses/categories OR within dimension. Expiry = SOON rule (excludes expired). Standard/demo admins: sheet offers AVAILABLE/LOW/OUT. Selected section persisted per pharmacy (fallback first active).

No result counts in Home search/filtered results. Clear-filters funnel-X inside search when filters active. Independent local Settings switches: sections at bottom + search/filters at bottom (both default enabled, readers+admins). Bottom bars outside medication scroll; search/filters above sections when both enabled.

Pharmacy-name toolbar anchored top on keyboard open/close (resize content, no window pan). Hide bottom sections while keyboard open; bottom search/filters above keyboard; restore on dismissal. Preserve query/filters/section/counts/RTL swipes/modal+busy guards across placement changes. Admin Add alongside search in chosen placement (incl. above keyboard). Keep search/Add stable across sections; preserve modal/busy/compatibility/bulk guards.

Settings never in snapshots/backups. Top placement: section tabs directly below toolbar (no extra top padding), above top search. Toolbar ≥48 dp compact, grows with title font; tab labels near top, ≥48 dp targets; top tabs pinned one scrollable row even <480 dp height or >1.4× text scale; search fixed at chosen position. Short windows: notices compact to single-line entry opening all details/actions in scrollable dialog.

Exact/relative refresh + publication info from toolbar title/time badge (§8 offline/24 h rules). Detail: availability across all sections. Read-only badges natural height; editable controls reserve 48 dp (incl. temporarily disabled). Bulk headers: count above wrapping actions (constrained/large text). Step/setup-checklist statuses expose localized completed/current/pending independent of decorative symbols.

### Navigation and publication controls

Post-splash: Home for onboarded pharmacy (subject to recovery/update routing), else onboarding. Compact toolbar: hamburger logical start (right in Arabic), selected emblem + pharmacy name one centered row. Compact last-refresh badge at logical end of title area, before separate Publish. Non-future refresh <24 h: only `hh:mm AM/PM` (Western digits, pharmacy time, no tap). ≥24 h: clock icon only (relative age + exact times in tooltip/details). Publish slot preserved; name ellipsizes. Draft/demo/never-refreshed explicit in badge text/tooltip/a11y label.

Title/badge tap → detailed times dialog (exact pharmacy-time timestamps). Home bar ≥48 dp, grows with title. No duplicate data-times shortcut in drawer. Long-press → bulk; contextual bar bottom, 16 dp side margins.

RTL modal drawer from right, min(window−72 dp, 320 dp), replacing overflow nav. Compact emblem/name header, direct Home, initially-expanded Categories, initially-collapsed tools/Application. Settings pinned footer. Rows ≥48 dp (grow with text), no intra-group gaps, 4 dp between groups, 12 dp horizontal padding. Group headings: thin 12 dp rounded borders, tinted vector icons (category grid, catalog folder, application window) like Home shortcut. No text arrows; expanded = subtle neutral fill + a11y expanded state. Groups visually separated, contents indented; admin-only hidden for readers; readers can open hub (own connection maintenance/promotion/leave). Non-secret expansion preserved across recreation (same pharmacy/role).

Drawer categories: alphabetical normalized Arabic, All categories first, system Uncategorized last; original name + stable ID tie-break; stored order unchanged. Category button replaces category selection (one) + closes drawer. All clears only category filtering. Preserve search/status filters/section. Multi-category stays in sheet, represented accurately in drawer, replaced by next quick choice.

Tools group → canonical admin hub (taxonomy, history, imports/reports, publication review, connection issuance/setup, backup, credential maintenance). Role/compatibility/busy guards preserved; readers retain promotion. Filled 24 dp symbols: application window (Application heading), open book (Reader Guide), info (About), clock (toolbar badge). Filters = funnel. Import≠edit, authorization≠setup, leaving≠warnings, fetched≠history; reuse symbol per action consistently. Application: Reader Guide immediately above About; Settings fixed footer.

No drawer refresh (pull-to-refresh + retry kept). Close drawer before navigation/category application; recheck context after close; no overlap with filter/editor/data-time modals. Ordinary back/detail + onboarding/recovery/destructive confirmations kept.

No bottom navigation. Sections via tabs or horizontal swipes over medications (multiple active sections). Arabic RTL: swipe right → next tab; left → previous; no wrap. Swipes disabled during bulk/availability op/modal. Post-swipe: incoming grid slides in physical swipe direction after results ready (180 ms, system animation scale respected). Tab taps switch immediately.

Eligible real admin: Home FAB at logical bottom-end (replaces app-bar Add). Hidden during bulk/modals; busy clicks guarded; grid bottom padding reserves space. Detail edit actions retained.

Publication review (top publish control): Publish/Verify action section above pending summary + change list, after operation status/blocking notices. Conflict choices, eligibility, recovery guards preserved.

Admin Home top publish control = primary pending-work summary (no duplicate banner/drawer badge). Symbols + a11y states distinguish ordinary pending / blocked / uncertain / publishing. One expandable notice strip prioritizes: blocked publication/recovery > refresh errors > publication progress/unresolved attempts > backup reminders > local drafts > demo info; all original actions available when expanded. Count = retained unacknowledged net pending ops after coalescing (not history entries); status stays while attempt in-flight/unresolved even at zero ops. Review opens queue; Publish per §8 (all authorization/compatibility/connection/conflict/restore/maintenance guards). Pending info hidden after resolution. Readers: no admin pending/actions. Admin cards mark meds with net medication/availability ops, following live pending (reversion/acknowledgement). Section switches retain query/filters.

### Fetched-change markers

Track business-data + availability changes only after successful committed refreshes. Metadata-only/unchanged/failure don't clear. Installation-local changed IDs accumulate; repeat change refreshes lifetime. Lifetime: fetch session + one subsequent (finished task/fresh process = new session; rotation/brief backgrounding ≠). Excluded from shared/files/backups.

Refresh-deleted meds: same local state retains readable identity (scientific name, strength, form — as history) per pharmacy, same lifetime. What’s new selected → «أدوية أُزيلت من القائمة» above reader results: tonal card, removal icon, help distinguishing «غير متوفر», ≤3 struck-through names (more: scrollable «عرض الكل» dialog). Card hidden during nonempty search; empty-results card suppressed when removals visible. Dismissal scoped pharmacy + session; changed names → eligible again. Removal replaces same-med change marker; reappearing med = changed. Names recorded only post-commit vs previously confirmed catalog; outside Room schema/snapshots/files/backups.

### Sorting, grouping and cards

Local sort preference: scientific alphabetical (default), commercial AR, commercial EN, or current-section availability OUT→LOW→AVAILABLE (scientific order within). Scientific: normalized genericAr → genericEn → alternate scientific (empty if absent) → strength → createdAt → ID. Commercial: fallback to another available name. DataStore-local; never syncs; explicit saved sort never replaced. Search relevance overrides; clearing restores.

Grouping default enabled/category mode; no headers when off. Explicit saved choice preserved; absent = enabled/category. Former scientific-letter mode → category (enabled/disabled choice unchanged). Toggle + category/dosage-form mode independent of sort/filters. Dosage-form: med's form ID + catalog Arabic form name (incl. custom). Enabled: headings span all columns. No search: groups alphabetical, browsing order inside. Search: groups by best relevance (ties alphabetical), relevance order inside; heading ties: original text → stable key. Grouping preserves query/filters/section/selection; filter reset leaves grouping intact.

Locally saved across recreation/restart (mode default category); readers+admins; never shared/backed up. No section-tab count badges. Nonempty search: active-section tabs containing AVAILABLE/LOW matches get secondary fill + a11y match description; titles centered, no icons/reserved space (incl. same-med-visible / no status filter; standard+demo). Respect categories/extra filters/status intersection; clear with query. Markers describe availability, not counts. No additional-results count/hint or other-section chips under search bar. Search results: current section first (explicit empty-current-section message if only others match), then matching active sections in catalog order under own names with AVAILABLE/LOW cards. No “Available in other sections” title. Med may appear once per matching section (actual status). Keep query/category/extra filters + status intersection; omit empty others; clear groups when search clears. Other-section cards: details (readers) / existing-med editor (editable admins); no quick edit/bulk/long-press; hidden during bulk. Bulk targets current-section only.

Group headers collapse independently, initially expanded, no counts.

One lazy grid (compact+expanded). Local Settings: adaptive columns default on (min 140 dp × max(1,font scale)); off = one column. Explicit grouping/card-style choices remain saved.

≥840 dp width: browsing + detail share window; below: detail own destination. Shared-window selection preserves list scroll/collapsed groups/controls. Toolbar/drawer/Add stay with browsing; title/back/edit/history in detail pane. Detail centered, 640 dp max. Stable ID keys, shared scroll, full-width letter headings/notices/empty states. Compact: 8 dp padding, scientific names (2 lines/language), dosage-form illustration (no repeated formulation text), status/expiry/pending cues, ellipsis, no fixed heights.

Commercial names hidden compact. First scientific name = title. Dose once, own fully-wrapping line under title, hyphen-prefixed; 2-line limit never truncates dose. Expanded: complete name-and-dose title hyphen-separated (e.g. Paracetamol - 500 mg); alternate scientific line no repeated dose. English explicitly LTR; normalization-aware highlight offsets.

«غير منشور» tag = unpublished edits. Leading illustration 26.4 dp (previous 24 dp ×1.1), slot shared with centered bulk checkbox (name alignment stable). Modest surface shading, recognizable silhouettes, no ground shadow. No repeated form text on cards; icon keeps a11y form label; custom forms neutral illustration. Full form names in details/editors.

Trade-name labels/values share wrapping line; category-grouped cards omit repeated category line. Expanded/detail/editor/report text complete. Availability + expiry badges share vertically-centered wrapping row (both modes): availability text without status symbols, 10 dp×4 dp compact padding, 4 dp gaps. Detail: 12 dp×6 dp, roomier text.

Badges app-wide: written a11y label (never color alone); per-family composable/style + fixed semantic light/dark palette; text wraps untruncated; only actionable badges get button semantics + 48 dp targets. Subtle transitions respect system animation. Unpublished/fetched markers small text near name. Medication badges first scope; other families unchanged until addressed.

Full text readable; wrap whole badges over shrinking; never overflow/shrink text. Availability = filled pills; expiry = outlined rounded rectangles (calendar beside label in cards+details). Never force families into shared configurable composable.

Editable badges: fixed pencil slot → same-size spinner while saving that pair (status text retained, interaction disabled). Temporarily disabled: full colors/pencil/geometry retained. A11y disabled/saving state; edit suppressed while unavailable. Clickable = same pill visual, ≥48 dp target. Reader/admin status rows same height. Lighter outlineVariant borders keep edges/selection emphasis.

OUT cards: faint diagonal stripes (4% opacity) behind fully opaque names/controls/labels. Leading edge immediate, by current-section stock: blue AVAILABLE, gold LOW, vermilion OUT.

Name-display preference (local AR/EN/both) defaults both, per-group fallback to available language, missing optional groups omitted. No generated placeholders/translations. Detail: all names, Gregorian expiry, grouped section availability + update times, no attribution; expiry config in editing only. Presentation never changes stored spelling/search coverage/interface language/sort.

### Medication details

Card tap: Edit (editable admins) / details (readers). Long-press current-section admin cards = bulk. Detail: name/dose top bar → section/status chips linked to full availability rows → remaining identity/expiry/note. Relative time; expand exact; no editor names. Single edits: anchored immediate-save choices. Bulk: inline status chips + unchanged, adaptive form/category pickers + existing preview/confirmation.

Shortcuts/full rows: shared filled badges. «نفس الاسم العلمي» when another entry matches complete normalized scientific name (same language field), differing strength/form (strength compared by §7 duplicate rules). Each once: strength, form, named active-section badges. Readers: AVAILABLE/LOW + entries with ≥1 such status. Admins also OUT. Rows → corresponding details; Back → original. Reference info only.

### Immediate status editing

Eligible admin taps badge → anchored choice menu bound to captured med/section/status (underlying screen retains identity). Different AVAILABLE/LOW/OUT saves that pair immediately (no Save). Captured current status: no-op, menu stays. Post-commit: brief card highlight in captured section once projection shows saved status (scroll kept; save feedback + Undo preserved). Saving: progress; further choices/dismissal blocked (sync ViewModel busy guard incl. same-frame callbacks). Close only on success + existing snackbar. Failure: original status + actionable error; never optimistic-committed. Open/recompose/restore never saves; idle Close dismisses without write. Captured IDs/expectations survive recreation; section/pharmacy/authorization changes invalidate; domain commands recheck existence/context/expected values before mutation. Bulk still needs full preview+confirmation. Text fields keep explicit save; availability saving doesn't change publish/reconnect rules.

### Bulk editing and stale-target guards

Entry: visible «تحديد» beside filters OR eligible admin long-press (selects that stable ID). Taps: details outside bulk, toggle inside. Readers/blocked/busy/modal contexts can't enter. Toolbar: count, additive select-all-visible, clear, exit, Edit selected. Selection bound to one active section (changing clears); search/filter changes neither add nor remove IDs. Back/Cancel exits only with no modal above (closing another modal must not discard selection).

Edit selected: viewport-bounded scrollable sheet (availability/form/category), each independently default «دون تغيير». ≥1 requested field + valid explicit choices required. Availability in captured section; form/category medication-wide.

Viewport-bounded lazy preview for every selected med (incl. hidden/no-op): scientific identity/strength/form, section, each requested before/after; explicit confirmation mandatory. Membership changes: retained IDs keep original bases, new IDs captured, preview reset, choices preserved. Saved selections = IDs + original status/form/category expectations (not full records).

Display reconstructed from catalog; never silently recapture expectations or drop deleted targets. Non-secret IDs/bases/labels/requested fields/values/preview survive recreation; context/authorization revalidated (live values never recaptured as expectations). Setup + ordinary drafts survive too; secrets never in saved state.

One local transaction; per-med history/pending only for actual changes. Recheck pharmacy/admin/compatibility/maintenance, active section, all targets, requested taxonomy inside transaction. Compare originals only for requested fields: stale/deleted requested targets rejected pre-mutation; concurrent unchecked-field edits preserved. Unrequested fields unchanged. Publication/conflicts per §8; long-press/selection/preview never write.

### Dates, digits and accessibility

Gregorian only (calculations/input/exports). Local Settings toggle: secondary Hijri dates in details/history, off default. Enabled: labeled Hijri alongside Gregorian (never replacing); business dates direct, history instants via pharmacy timezone. One documented deterministic convention across Android versions, identified in help (local moon-sighting may differ). No Hijri input; never for expiry/sorting/filtering/exports. Western digits (123) for all displayed digits incl. counts/days. Bidi-isolate English runs in Arabic. Offline/error, expired, out-of-stock distinguishable without color alone. Refresh display per §8.

### Appearance preferences

Light: white cards, near-white backgrounds, very light accent tint (copper/deep blue/green/rose); subtle neutral elevations; no extra tonal tint; readable foregrounds + semantic status colors. SYSTEM = same light in device light mode. Splash follows palette.

Settings «أسود» AMOLED alongside system/light/dark: always dark foreground/status/accent variants; pure #000000 content backgrounds/cards; interactive/elevated containers #0E0E0E–#141414 (nested tips/sheets/dialogs distinguishable); no tonal tint; readable foregrounds/outlines; semantic badges/selection kept. Stored modes + default system unchanged.

Material 3; Deep Blue (#0B2545 Light) default primary (independent of logo palette). Four Arabic choices (نحاسي، أزرق، أخضر، وردي). Accent saved locally, independent of mode; immediate + restart-persistent. Unset → Deep Blue (BLUE). Unrecognized/former Gold/Violet → Copper; former Crimson → Rose. Each: matching light/dark primary+secondary selection colors, foregrounds, containers, inverse-primary, tints.

Deep Blue controls (lighter blue Dark/AMOLED; warm Rose distinct from magenta expiry; Green distinct from Rose by hue+lightness). Stock/expiry labels/icons carry meaning (never hue alone). Artwork/semantic status own palettes. Accents never synced/backed up. Bundled Noto Sans Arabic (controls/body) + Noto Naskh Arabic (med headings) + Latin sans-serif preserved.

Availability C2 palette stepped lightness: blue/gold/vermilion; coordinated card edges. Expiry purple SOON / magenta EXPIRED outlines. Fixed light/dark variants independent of accent. Warnings own amber. Status edge + tonal fill cards; major groups 24 dp. Blocking text ≥14 sp.

Transitions respect system animation scaling. No skeleton cards: simple progress + existing loading label; Home preserves completed result during recomputation, else waits for actual rows. Empty states keep reset/add + faint emblem.

Snackbars: close action; Long (Undo/View) / Short (information) durations; a11y timeouts retained. Home notice dismissals scoped pharmacy + notice identity/content for current session (navigation/rotation retain; new session/changed content may reshow). Dismissal hides presentation only — role/update/publication/restore/maintenance restrictions still enforced. Backup reminder 7-day snooze unchanged.

### Shared components and previews

Focused reusable composables where they fit; distinct components when responsibilities differ (never force unrelated elements into generic API to cut count). Screens/ViewModels keep workflow state/validation/authorization/callbacks. Routine UI = settled design within Material 3 spacing/sizing/patterns; adapt narrow/large-text while keeping visible controls + readable content.

Launcher transparent non-adaptive; selected bitmap wordmark; pale cool-grey outline. Visual defaults recorded in implementation docs; reopening approved nav/search/filters/cards/quick editor/publication banner/Splash/About not required. Empty wide-screen detail: existing vector capsule; branded empty states keep selected logo. Source previews: RTL/themes/large text. No gesture hints/alphabet rail/role chip.

### Branding and startup

Suggested.jpeg wordmark shape + approved Dec 1 recoloring (launcher, splash, in-app, PDF headers). Main lettering + three bond strokes in each hexagonal counter: soft navy #1B365D. Muted blue #486A99 + silver-grey #BFC7D2: left/right halves of two horizontal upper capsules + vertically-split round tablet below. White outline/hex centers → pale cool grey #E3E8EF. Subtle shading preserved; reference proportions/connections/outline thickness/capsule shapes/tablet split/framing preserved. Artwork-only (interface colors + splash motion unchanged). Black background + color legend removed; genuine transparency (complete logo + exterior gaps). Side-cropped wordmark default on square transparent master; no horizontal padding/distortion. Normal+round home icons zero app-added inset. No backing shape/monochrome/adaptive layers. Splash framing separate. Dec 1 palette supersedes Nov 30 shape colors; that superseded prior borderless matte design.

Home: pharmacy name + small emblem. Onboarding: same emblem, joining prioritized over creating. Initial screen: create + backup restore/recovery grouped in “I am the admin”; Reader Guide shortcut bottom. Detail titles: scientific name. [Branding](branding.md) for detail.

V1 branded splash + About (logo+version header; no repeated app-name title/decorative hexagon). Android starting window: عقاقير logo on solid theme background. App splash: same artwork/framing, saved theme + system-bar contrast (pure black AMOLED); pre-preference: Deep Blue background per system light/dark.

While catalog starts: single branded splash. Pulse 1×→1.65×→back every 1,440 ms. Once Home/onboarding/recovery showable: stop pulse, 100 ms fade if app splash drawn. System animations off: still logo, direct switch. No separate loader/minimum time/Telegram wait. Startup failures → recovery screen. About: existing Arabic UI + §10 credit/contact.

### Settings and admin-form presentation

| Concern | Required behavior |
| --- | --- |
| Groups | Collapsible Appearance / List display / Dates and bar placement; only Appearance expanded initially |
| Layout preview | Visual compact/expanded choices + labeled bordered direct preview immediately below (same block) |
| Option alignment | Full-width radio rows (theme/accent/sort/grouping mode/name display); each setting own heading; 24 dp between independent blocks; smaller gaps within related controls/preview/explanations |
| Spacing | 24 dp between major admin groups; smaller within; no redundant dividers between bordered groups |
| Field convention | Supporting-text explanations; only optional fields marked; one required-field convention |
| PIN warnings | Weak-PIN warnings below inputs |
| Calendar actions | Inside date fields |
| Timezone choices | Search Arabic city labels + technical IDs, current offsets |
| Expiry threshold | In expandable options |
| Action hierarchy | Sensitive warnings before actions; destructive entry red text/outlined; final confirmations filled red |

### Forms and navigation

Add/Edit order: Arabic scientific, English scientific, strength, adaptive form/category (stacked narrow/large-text), expiry below, then commercial names/notes; threshold in expandable options. Optional collapsed; Save persistently visible; name-first display independent of input order. Existing meds: per-section availability choices at top of Edit (before scientific/dose/fields).

Active sections: AVAILABLE/LOW/OUT directly (no details/picker navigation); inactive read-only. Availability saves immediately via guarded commands, independent of unsaved text drafts (footer Save saves fields below). New-med forms: initial per-section choices after scientific/dose group (default Available; can set LOW/OUT before Save).

Draft choices persist with new med + initial rows in one guarded transaction (+history/pending). Inactive read-only; reset → defaults. Disappeared/inactivated section or unsupported status selected → reject before creation. Detail/card quick menus remain. Text drafts survive navigation/recreation (no secrets). Unmatched search may prefill one scientific input with original query (never translation).

Detail top bar = scientific name + dose. Successful saves: View feedback + highlight visible Home row (filters unchanged). Memory-only Undo for availability/mixed bulk: rechecks pharmacy/role/section/targets/applied values, then new ordinary atomic edit/history/pending (no history erase, no remote rollback). Stale undo fails visibly. Route-scoped messages; busy/failure feedback visible.

Back → actual caller (saveable Home-rooted stack; incl. Settings → Backup, medication → edit/history). Route/expansion 180 ms (system scaling respected). Large lists searchable+lazy. History filters = sheet (existing Gregorian controls); page/filter changes reset scroll. Dialogs/sheets viewport-adaptive. ≥48 dp targets, card outlines, clipped indications, readable counts/times, explicit settings/data affordances. Arabic copy in resources.

Empty states: two open capsule shells, 30% opacity; flat blue-grey artwork matched to Light/Dark/AMOLED; shrink decoration on short screens. Compact workflow steps on short screens (all names accessible). Search: autocorrect/capitalization off; picker search/selection stable identities + dialog-height adaptive. Predictive back: subtle feedback + cancellation/busy/modal guards; 180 ms route fade kept. Haptics only on bulk-selection entry.

## 10. History, import, exports, updates

History local per device, admin-visible, never synced/snapshot/connection-file. New phones: complete catalog, no past history. Record local edits + subsequently observed remote changes (remote labeled observation + publication times where available; never invent intermediate times/flips). Local edits preserve every flip. Entry UUID + local operation association where available; pending revision null until acknowledged.

Retained locally v1. Backups leave History on recording device. Same-pharmacy restore preserves it; different-pharmacy replacement removes outgoing History.

Grouped by pharmacy-local day; before → after; expandable technical details; dot highlights active filters. Shortcuts: Today / 7 days / Since Sunday / Custom. No editor filtering. Screens: global/per-medication; date/admin/medication/entity-type filters; deleted entities keep readable names, no edit link.

CSV import: canonical UTF-8 template. Columns: `genericAr,genericEn,nameAr,nameEn,brand,formAr,strength,categoryAr,note,expiryDate,expirySoonThresholdDays`. Optional `section:<section UUID>` availability columns (template explains IDs). Normalized AR/EN section-name aliases accepted; multiple columns → one section rejected. Aliases bound at preview (renames can't retarget commit; deletion → new preview). Omitted/blank availability: AVAILABLE every existing section on create; unchanged on update.

Unknown sections = errors. Unknown form/category names may be created after preview confirmation. Blank category → Uncategorized on create. Blank form → seeded Tablets (fallback Other). Blank/omitted on update preserves references. All-blank/whitespace records ignored (incl. delimiter-only) with original record numbering; skipped counted toward input limits; headers/malformed nonblank strictly validated.

Header parsing: comma/semicolon/tab; quoted multiline; ISO dates. Status: case-insensitive EN enums or AR labels. Ambiguous delimiters fail clearly; field errors name column + bounded value. Preview: valid/invalid rows, warnings, proposed taxonomy, normalized duplicate matches (name/strength/form/brand/commercial). Single-match update / bulk unambiguous update / bulk skip duplicates offered; ambiguous needs target choice. Actions prepare previews only (no auto-write).

Duplicates: Skip / Create another / Update selected ID (updates show changed fields). Updates: blank cells/omitted columns preserve values (incl. taxonomy/availability). Clearing optional = explicit per-field “Clear this value” in preview; required fields unclearable. Create: required cells present+nonblank; blank optional → documented defaults/null. Strength + ≥1 generic required on create; commercial names optional. Explicit clearing may remove either scientific name only if other remains; both commercial may clear. Header order arbitrary; older ordering accepted. No mutation pre-confirmation. Validate/stage ≤50-row chunks pre-write. Invalid/stale rows fail individually; valid rows + dependent history/pending commit atomically per chunk. Storage failure rolls back chunk; success shown only post-commit; cancellation between chunks. Completed chunks + failed reasons preserved; never auto-replay uncertain writes. Re-import never silently duplicates/overwrites.

Report: original columns + rowNumber/outcome/warning/error. Failures → retryable error CSV (successful-row warnings ≠ errors). Exports UTF-8 BOM + safe quoting. Spreadsheet exports neutralize formula-like text; import templates/backups preserve raw data (document distinction).

Admin reports: PDF + formatted Excel `.xlsx`; report CSV removed (import/template/result/retry tools separate). Default: all existing meds in selected source incl. OUT/missing-availability, excl. deleted. Published default; local incl. unpublished requires explicit selection (no silent fallback). Selectors use chosen source (not other overlay). Prepared report = immutable authorized snapshot; option changes invalidate preview; later edits need new capture. Standard/demo same selection/presentation logic (existing guards).

Guided accordion (source/scope/options/preview); only current section open; actions advance/return per readiness+authorization; both save actions inside Preview. Other stepped workflows: current step highlighted, remaining steps discloseable with status.

Report criteria: search, category/form filters, inclusive Gregorian expiry bounds, undated/expired/soon/not-expired, section selection, optional individual meds. Empty category/form/status = all; explicit empty med selection = empty report. Section scope defaults all active (closed explicitly selectable/labeled). Availability output/filtering/sorting needs ≥1 selected section. Shortcuts (all-meds, shortage-in-any-section, expiring-soon) populate visible criteria; latter excludes expired (pharmacy date + per-med threshold); reports never mutate availability.

Default info: scientific names, strength, form, overall availability. Scientific always included (AR/EN/both choice, available-name fallback, no fabricated translations). Optional: commercial names, category, brand, notes, expiry, threshold. Overall: AVAILABLE if any selected section AVAILABLE, else LOW if any LOW, else OUT (missing = OUT). Choose overall / individual / both. Filtering distinguishes overall vs any-section vs every-section (shortage ≠ overall OUT silently). Sort: scientific/commercial/expiry/combined availability, either direction. Undated last within group (expiry sort). Optional category grouping keeps category order. Never expose credentials/PIN verifiers/internal history.

Remembered locally (excl. backups/shared): selected fields+order, name language, sort+direction, grouping, availability output, orientation, margins, density defaults. Pharmacy filters/med selections = session state (navigation/rotation survive; pharmacy/access changes reset; local-source consent never default). Pre-export: pharmacy, timezone, generation/publication times, count, fields/sections, actual criteria. First-five preview expandable; export = complete captured result.

PDF: A5, portrait default; compact density; standard margins. Portrait/landscape; narrow/standard/wide margins; compact/comfortable density. All type sizes +1 pt vs prior layout. Metadata grouped: report details / medication scope+filters / fields+presentation. Core = content-sized RTL columns, 2 pt compact / 4 pt comfortable padding, no 32 pt row minimum. Optional details below med across table width. Custom order within core columns and within optional details. Long text continues (med reference + repeated availability labels); full pharmacy/category/section names despite shortened headers; repeated metadata/headings; page numbers; emblem; thin logo-navy rule; 1,000-page fail-not-truncate cap. Arabic via Android text layout/Canvas + bundled fonts; shaping/bidi/wrapping/page-break acceptance needs device verification.

PDF+Excel status fills: light blue available, gold low, vermilion out; labels black, grayscale-readable.

Excel: Summary (source/timestamps/scope/criteria) + Medications (selected columns, filtering, frozen headings, RTL view, readable widths/heights, wrapping, alternating rows, availability colors). Category grouping orders rows; category values only when selected. Ordinary meds individual rows; over-limit text continues in identified rows (no truncation). Text cells only (no formulas/macros); real OOXML. Selected field order = worksheet order. A5 print: chosen orientation/margins, fit-to-width, no PDF pagination. Completion requires destination close; cancellation/provider errors may leave partial external file. No universal spreadsheet/print acceptance inferred.

About: icon, app name, installed version, short Arabic purpose description, manual-update instructions, developer credit, contact link. Exact developer: محمد علي حجار. Contact: hjjarmhmmdali@gmail.com (bidi-isolated), `mailto:hjjarmhmmdali@gmail.com` on activation (external composer; never auto-sends). No mail app → visible address + explanatory message. Informational only (not support/messaging). Accessible via Settings (readers+admins, existing viewing/recovery rules).

Updates: ordinary shared APKs, manual install. No download URL/feed/version lookup/“Update available” check. About: request newer APK from admin. Package + signing preserved. Snapshot metadata may carry minVersionCode/schema; unsupported app keeps last usable local data + “Ask your admin for a newer APK.” Never auto-install or block all access over missing link.

Post-authentication of incompatible snapshot: cached viewing + recovery only until requirements satisfied. Preserve pending edits/bases/history/uncertain attempts. Block: new catalog/availability/shared-metadata edits, data-changing imports, PIN changes, all manual/automatic publication (incl. republish, restored-content, rotation, migration) — domain commands + UI, even authorized admins.

Still available (usual role checks): cached browsing/search/filter, authorized encrypted backup export, refresh, help/APK instructions, non-editing/non-publishing recovery. No usable cache → update/recovery screen (never accept incompatible data). Requirements persist across restart/connectivity loss; offline/older-backup import must not clear (same pharmacy). Satisfying compatibility restores eligibility (does not itself publish).

Compatibility enforcement from M3; M8 completes manual-update presentation + release docs.

## 11. Backup and restore

Admin export via SAF: `aqaqeer-backup-YYYY-MM-DD-HHMM.aqbak`, separate passphrase confirmed twice. Includes: retained pharmacy data + tombstones, confirmed base, pending ops, unresolved PublishAttempts (candidate/base, publication identity, included op IDs, transport progress), connection credentials/key version, admin verifier. One consistent local snapshot; in-progress network requests not retained as runnable work. Restore reconciles uncertain attempts vs live snapshot before acknowledging/replaying. Excludes: device identity, Keystore wrappers, adminMode. History/pending contain no editor IDs/names. Backups never import installation identity; new phone generates new one.

§6 64 MiB cap for export+restore. New exports: required v1 History array empty. Legacy v1 archives with History fully validated, rows ignored on apply. Bounded-memory + protected private staging documented/implemented; full authentication/validation pre-apply. >10 MiB within backup cap must stay exportable/restorable. Over backup cap: explicit failure (no silent omission, no data change, no success record, no maintenance prerequisite). Blocked-by-§10 admins can still export retained compatible data + pending; export/restore never bypasses same-pharmacy compatibility.

Reminder: dismissible, after 7 days without successful encrypted export on this phone (no prior export: 7 days from first admin authorization for this pharmacy). Baseline/last-success/dismissal persisted locally (never synced/imported). Success only after complete write + stream close; failure/cancel doesn't reset. Dismissal snoozes 7 days. Readers never see; non-blocking; no auto-backup/passphrase retention/notification permission. Cleared on leave.

Only new initial payload supported; unsupported schemas rejected safely (no dev migration). Validate/decrypt/references before changing data. Admin-hub restore admin-only; onboarding restore has no existing role. Existing-pharmacy replacement: typed pharmacy name + pending-edits warning + History-loss warning (different pharmacy). Transactional + recoverable staging; never wipe-then-discover-invalid.

Restore initially local + paused. Offer keep bot / replacement token (validate online, confirm group). Same-bot token ≠ different bot/group (guided §12 migration, not silent continuation). Offline restore = unverified connection state.

Pre-publication to existing group: fetch live snapshot, verify pharmacy, compare. Reconcile pending OR explicitly confirm replacement from backup. Both preserve current live PIN verifier exactly (backed-up metadata/restored pending PIN ops never replace it); later PIN changes only via §12 current-PIN flow. Replacement = live revision+1, parent=live publishId (never rewind). Credential replacement per §12.

Restoring never restores admin authorization; PIN matching restored verifier required while unreconciled. Publishing to existing live pharmacy: authorization checked vs current live verifier (backed-up verifier insufficient). Different live verifier → restored authorization ends; current PIN required. Recheck before publication; change again → reauthorize. Ordinary restore cannot roll back live PIN.

## 12. Credential maintenance

### Maintenance presentation

All task accordions closed initially; one open at a time. Technical identities collapsed; sensitive tasks labeled. Step indicators derive from actual setup/import/restore/maintenance states.

### Connection issuance and rotation

Issuance: admin-only, after first confirmed publication. Numeric file password ≥4 digits; offer secure generation (16 random digits + explicit copy); inline validation; guidance vs dates/repetition/sequences; file/password separate channels. Android 6–9: warn beside Copy (other apps can read clipboard). Existing numeric passwords stay usable; reissue neither strengthens nor revokes earlier copies.

Reissue/password change: doesn't revoke old files/devices; reimport only for recipients needing new file.

Same-pharmacy replacement: readers+admins may stage imported `.aqz` to replace own connection; pharmacyId must match. Reader permission narrow (no issuance, rotation, migration, edits, publication; never promotes). UI + domain enforced. Preserve confirmed data, history, pending ops + bases, PublishAttempts. Publication paused while staged.

Candidate validated by fetching + authenticating live snapshot with candidate credentials (pharmacy + compatibility verified pre-activation). Offline/failed: active connection + local data intact; replacement pending/cancellable. Post-validation: recoverable-staging activation, apply live confirmed state, reconcile uncertain attempts, rebase retained edits (normal three-way merge/conflicts). Never replay old transport steps with obsolete credentials.

Admin must explicitly review+confirm before retained edits publish; reconnection/activation doesn't authorize publication. Reader completes replacement + views validated confirmed snapshot; pending edits stay protected (unreviewable/unpublishable until admin). Changed live verifier ends admin authorization (normal PIN rules); reauthorization required. Never discard unpublished edits over credential change. Different pharmacyId → leave/join or restore; never this action.

Rotation (token + snapshot key): explicit; requires no pending edits/unresolved attempts + fresh in-flow encrypted backup (below). Explain cached data/old backups unrecallable. Pre-revocation: fetch+retain latest authenticated snapshot + publication identity; pause publication. BotFather revocation guidance → replacement token input/validate → same bot/pharmacy/group verified → replacement token + old key fetches/authenticates live snapshot.

Reconcile vs retained state before generating new key/keyVersion. Publish live revision+1, parent=live publishId, encrypt with staged new key, verify read-back with new key. Both keys + phase persisted in protected resumable state until verification. Maintenance path (not normal single-key refresh). Unexpected remote key/publication change → pause for recovery. Only post-verification: replace active local connection + issue new `.aqz`. Progress persisted without discarding old data on failure.

Other devices need new file; old backups can't auto-resume with obsolete credentials. New bot/group → guided migration (new pin).

Coordination: prominent instruction — appoint one maintenance admin, pause other-device publication until rotation/relocation completes. Source changes invalidate backup checkpoint; no distributed lock implied.

Maintenance backup prerequisite (rotation + migration): pause publishing → fetch/authenticate latest source snapshot, apply/reconcile → resolve pending edits/attempts → (migration, source unavailable: explicit retained-snapshot recovery review first) → SAF export, destination stream closed successfully, before proceeding. Backup-size limit applies; oversized/truncated never satisfies. Earlier backup never satisfies (any age). Export precedes revocation/new-key/destination publication. Cancel/failure pauses without advancing. Checkpoint retained with exact source publication identity + protected state; resume only if reconciliation confirms source unchanged. Changed source → fresh export. Passphrase never stored; reminder ≠ prerequisite proof.

Guided transport migration (v1): admin wizard to different bot/group. Requires no pending edits/unresolved attempts + fresh in-flow backup. Preserves pharmacy UUID, catalog, availability, tombstones, history, installation identity. Ordinary publication paused; original connection + confirmed snapshot retained in protected resumable state.

Old transport available: fetch+authenticate latest before preparing destination. Unavailable: explicit recovery confirmation (retained identity/time + unseen-changes-unrecoverable warning; never imply current).

Destination: token/bot/group/permissions validated via setup flow; identities shown for confirmation; empty destination + no pin required (existing Aqaqeer snapshot/unrelated pin → explicit recovery pause, never wizard overwrite). New snapshot key + keyVersion increment.

Publish retained/reviewed contents at destination: durable attempt + bootstrap upload/recheck/pin; revision=source+1, parentPublishId=source publishId, basedOnRevision=source revision (explicit exception to revision=1 bootstrap). Read-back verified before activating staged connection/issuing `.aqz`. Interrupted/uncertain: inspect destination identity before retry; never blind-create publication.

Publication paused until completion confirmed. Cancel pre-destination-publication → original connection. Possible destination publication → reconcile before cancel/restart; never silently resume old transport. Other devices need replacement files + must stop old transport. Migration doesn't erase old snapshots/revoke old credentials/stop old devices (document manual retirement/revocation; warn obsolete-copy publishing). Recipients preserve local work via same-pharmacy replacement.

Admin PIN change: current PIN → new PIN ≥4 digits confirmed; new = current rejected pre-work. Warn simple patterns (don't block valid numerics). Publish verifier as normal shared metadata change. Post-verified-publication: initiating phone stays authorized (no re-entry). Exception only when verified live verifier matches this installation's exact authorized change; association persisted (lost-response recovery same). Different verifier observed (refresh/conflict/recovery) → reauthorization. Other devices sync first; observing change exits admin; new PIN required. Offline devices not instantly lockable. No undocumented bypass.

## 13. Screens and implementation

Splash; wizard; one-time PIN authorization; Home; detail; admin availability editor/pending queue; CRUD/CSV preview; section/category/form management; local history; exports; backup/restore; users/files/rotation; Settings; About; update/recovery. Home primary post-launch/onboarding; Settings/admin tools via grouped drawer (§9). Menu visibility + command authorization both enforce mode + compatibility. Settings: appearance, list display, dates/bar placement, About access.

Admin hub consolidates refresh/recovery, same-pharmacy replacement (readers+admins), PIN change, leave, maintenance. PIN change + admin-only actions keep authorization. No app-lock/Lock admin controls.

### Admin hub and review affordances

Tools grouped: catalog, activity, sharing, data protection, device actions. Readers: authorization + connection tools. Applicable maintenance/update/restore notice + next action shown; disabled connection-export explains why. Leave visually distinct, shown once. Existing-state setup checklist: progress while collapsed; hideable when complete.

Publication-review counts filter visible review only (not publication scope). Conflicts adapt columns ↔ stacked labeled values. Copy actions: eligible non-secret IDs + feedback. Standalone comprehensive Arabic Reader Guide = standard scrolling page (a11y headings/paragraphs), not expandable About legend. Covers: first join, reader scope, sections, names/strength/forms, availability, search/filtering, grouping/ordering, details/expiry, refresh/offline freshness, fetched markers, display/a11y prefs, navigation, same-pharmacy replacement, updates, privacy, troubleshooting. Reader-relevant statuses only; admin problems directed to responsible admin; no admin operating instructions. Available offline pre-configuration + during protected-storage recovery; Standard + Demo. About keeps version/attribution/contact/manual-update.

Kotlin, Compose/Material 3, MVVM immutable UiState, Repository, Room/SQLCipher, Hilt, DataStore, WorkManager, OkHttp, kotlinx.serialization, Android PDF/text layout. Min SDK 23 (Standard + Demo); Android 6 preview after focused offline emulator + signed APK checks. Current supported stable compile/target + compatible deps at implementation. Package `com.aqaqeer.app`. Permissions: INTERNET, ACCESS_NETWORK_STATE, RECEIVE_BOOT_COMPLETED, WAKE_LOCK. SAF only. Reader background refresh: deferrable jobs (no foreground service/notification).

## 14. Milestones and acceptance

Acceptance scope (user decision, 2026-11-13): actual BotFather token-revocation/second-destination migration campaigns (extra disposable Telegram resources), additional device/emulator/provider coverage, human visual/print review, spoken TalkBack acceptance are **not** required delivery gates. Preserve as unverified coverage limits without requesting resources. Automated CI + functional/security/a11y requirements remain; decision executes nothing, resumes nothing. Release signing/update continuity still needs production identity.

Every milestone builds, satisfies behavior checks, reports actual validation. Fakes until real integration scheduled; no private credentials in tests/source. Demo debug-only, never mixes with real pharmacy. Local/hosted debug builds select standard/demo/both; flavors independently buildable. Demo opens directly into local psychiatry sample pharmacy (Reader); Settings simulated-Admin choice; temporary local edits; explicit launcher name; verified substance/strength/form identities; fictional availability/expiry.

Demo Admin: standard admin hub, CSV import/template/results/retry, report preview/Excel/PDF against isolated sample workspace. Reports default simulated published catalog (explicit draft inclusion). CSV: same planner/duplicate+stale guards/50-row chunks; commits update demo workspace/history/pending only. Exports = real user-selected files with sample data.

Larger sample catalog w/ illustrative side-effect-management categories (no clinical instructions); identities/categories in [demo data](demo-data.md). Shared UI/domain: Reader hides OUT, no status choices/editing; simulated Admin: med/status/bulk/Undo/taxonomy edits, pending review, History on process-local samples. Mode switches retain edits; confirmed reset restores seed/clears pending+History; new process = Reader + fresh samples.

Neither role nor edits persist to DB identity/catalog; installed demo rows untouched. In-memory simulated connection/publication; online/offline controls; setup; issuance/replacement; sample PIN initially 1234; simulated rotation. Readers see last simulated publication; admins their pending. Publish acknowledges sample work; refresh records simulated read; offline edits may publish on simulated reconnection. No real Telegram. Demo connection files: deliberately invalid production payload schema + fake-token marker; demo import accepts only its own marker/pharmacy/key version.

Demo backups: existing encrypted envelope around explicitly tagged demo-only catalog/base payload, empty History; standard↔demo mutually incompatible. Restore validates pre-replacement, preserves in-memory History, ignores older-demo History, removes simulated admin authorization, pauses publication for review; pending rederived from restored base+catalog. Doesn't demonstrate live-PIN reconciliation/real conflict. Simulated PIN/connection not restored. Leave resets samples → Reader (ordinary confirmation). Reset/restore invalidate captured report/CSV workspaces.

Deliberate differences: fresh process → samples + Reader; Settings quick role switch kept. Demo opens into samples (no real onboarding). Real migration, distributed conflicts, uncertain Telegram outcomes, durable recovery/maintenance journals, production PIN throttling not simulated. Standard unconfigured until create/join/restore; authorization/storage/transport policies unchanged.

| Milestone | Scope / acceptance |
| --- | --- |
| M1 | Secure/DB/model/seeds/demo foundation; supplied branding/splash/About, read-only Home/detail, grouped RTL shell. Invariants, routing w/o network/minimum delay, exact About credit/email/mailto + missing-handler fallback (§9–10), themes/navigation/launch where device available |
| M2 | Search/filter/sort/grouping/card/name prefs, availability/expiry/tips, refresh/publication/offline-age display (§8–9). Boundaries, missing-language fallback, persistence, relevance→browsing reset, visible non-autofocused search, narrow/large-RTL multi-select OR/AND |
| M3 | File/snapshot crypto/import, fake/real read adapter, atomic pending-preserving refresh, authenticated persistent compatibility (§6/8/10). Backup caps/resource safeguards documented pre-reader work. Password/corruption/schema/pharmacy/size failures incl. unreliable stream lengths |
| M4 | Offline/online onboarding, bootstrap prerequisites, persistent one-time PIN, keys, leave (§3–5/8). Startup routes (onboarding/Home/recovery/update) w/o Telegram wait; Keystore/restart/API authorization; create/first-publish share M6 path |
| M5 | Guarded CRUD/taxonomy fallback/tombstones/history/pending; single-pair immediate-save + bulk-preview (§7/9). Captured med/section, inert unchanged/idle cancel, no section-change retargeting, delete/reassignment/last-section/atomicity, role menus, net-pending counts |
| M6 | Bootstrap/media replacement, merge/durable attempts/lost-response/read-back/recovery (§8). Blocked/uncertain banner, exact acknowledged-op removal, edits during upload, fake transport faults, compatibility guards on every publish path, dedicated-group integration |
| M7 | Local history/Hijri, CSV/reporting, staged backup/restore/reminders, credential maintenance (§9–12). Duplicates/row rollback; legacy History >10 MiB within backup cap, omitted new exports, preserved same-pharmacy restore; over-cap data/success preservation; Unicode/resource/provider/interruption; source-bound fresh receipts; live-PIN reconciliation/replacement; reminder success/failure/dismissal; pharmacy-time dates |
| M8 | Manual APK compatibility/update flow, release resources/signing, docs/checklist (§10/13). Preserved data/pending/recovery/help while unsupported; restored eligibility w/o auto-publication post-update. Keys private; unsigned output honestly identified |

Required behavior tests: nonconflicting offline edits survive refresh; conflicts need choice; delete-vs-edit never silent-resurrect (local deletion vs remote edits: explicit review incl. linked records); retry never duplicates acknowledged ops; first pin/media replacement works; invalid files never overwrite current data; reader domain commands reject writes; device-local admin authorization never exports; blank CSV update cells preserve values; CSV import/results + Excel/PDF preserve Arabic/number meaning; restore never auto-overwrites live data.

Restore reconciliation/replacement retain live PIN verifier even when backup/pending ops carry different verifier; old PIN alone can't authorize publication; further live change → reauthorization. Visual PDF + Keystore/lifecycle need device/emulator validation (not JVM only).

Also: refresh detects same-message media replacement; repeated edits merge w/o history loss; bootstrap w/o existing snapshot; rotation resumes post-interruption; same-pharmacy replacement preserves pending + reconciles uncertain attempts w/o auto-publication; failed replacement leaves active connection intact; readers replace only own same-pharmacy connection (no admin commands); guided migration preserves identity + resumes safely post-interrupted destination publication; backup/restore reconciles unacknowledged publish.

Compatibility: authenticated higher minVersionCode/unsupported schema preserves usable data+pending while rejecting new edits + every publication path in domain commands; restart/reconnection/older-backup can't bypass; invalid auth/different pharmacy never activates. Backup export + help remain; compatible update restores eligibility without publishing pending work.

Deliver source + root README + organized `docs/`: requirements, architecture, build, plan, validation, branding, operations, Arabic user guide. Technical docs English. Document: best-effort concurrency, credential sharing, device-local history (+empty on new installs), password reissue vs revocation, signing continuity, APK sharing, recovery steps. Operations + Arabic guide must explain: separate backup size limit, all retained history preserved, restore over live pharmacy preserves live PIN + needs that PIN pre-publication, cached viewing/retained pending/backup+help access/blocked editing+publication when newer APK required.

Derived-timestamp rule: [architecture](architecture.md). Hijri convention documented before M7 (Arabic guide). Real Telegram integration needs dedicated group; Keystore/lifecycle/PDF need devices; distribution needs signing credentials (continuing identity). Fakes + recorded unperformed checks when prerequisites unavailable.
