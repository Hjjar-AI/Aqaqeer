# Remaining work

Public `0.0.13` APK passed package inspection; remaining checks use synthetic pharmacy data. [Requirements](requirements.md) define acceptance; [Validation](validation.md) records outcomes by revision.

<a id="v1--deferred-backuprestore-validation-gate--p1"></a>

## V1 — Backup/restore verification gate / P1

1. Complete focused backup/restore acceptance on the signed candidate: typed-name, pending-work and History warnings; export/provider boundaries still open after hosted checks. Reuse scoped passes for new/legacy archives, same-/different-pharmacy History, Demo backup and recovery. [Hosted results](validation.md#private-release-preparation)
2. Close remaining offline restore → review → separate publication cases: backed-up/pending/live PIN differences, repeated reauthorization, uncertain attempts, replacement lineage; reminder role/day/resume/leave boundaries; fresh maintenance backup receipts. [Backup acceptance and earlier evidence](validation.md#backuprestore-requirement-to-evidence-audit--2026-11-22)

<a id="repositoryrelease-follow-up--2026-11-14"></a>
<a id="android-6-preview--p1"></a>
<a id="rel1--first-public-apk--p1"></a>

## REL1 — Signed APK acceptance / P1

1. On a separately authorized owned emulator, verify the published minified `0.0.13` APK by checksum: startup and launcher/splash on API 23 and a newer emulator. December 1 recolored artwork and November 30 Deep Blue default accent need a separately authorized new build plus launcher/splash, in-app/PDF rendering, and Light/Dark/AMOLED/saved-accent checks (absent from published `0.0.13`). Cover backup/restore, offline `.aqz` import, Arabic PDF shaping/pagination, XLSX content, focused Arabic UI.
2. Rehearse in-place update `0.0.12` → `0.0.13` after checking both APK receipts and signer continuity; compare installation identity, catalog, pending work, History, protected state. [Update procedure](release.md#installed-update-rehearsal)

<a id="next-hosted-selections-for-this-change"></a>

## Recent regression batch — hosted checks complete

Both JVM suites and the targeted API 35 keyboard case passed on `1e8f27f`; the 18 focused Android passes are recorded across `6fd7901` and `2275e7e`. UI1/UI2 acceptance stays in the backlog below. Local builds/tests/lint, physical devices, live integration and release publication require separate authorization. [Run results](validation.md#november-30-hosted-regression-batch)

## Hosted test selections

| Workflow | Inputs for the History/backup batch |
| --- | --- |
| 03 | `scope=all`, `coverage=false` |
| 07 | `demo_checks=true`, `standard_functional=true`, `android6_checks=true`, `android6_exchange_only=true`, `android7_boundary=false`. Set `demo_retry_methods=DemoParityInstrumentedTest#demoBackupRestoreDoesNotAuthorizeOrMutateInstalledCatalog`; use the [exact Standard retry_methods](test-coverage.md#history-and-backup-policy). |
| 16 | `resources=true`. Blank `scenarios`/`resource_methods` cover the recovery matrix and both resource checks. Exact retry: [recovery workflow reference](build.md#hosted-recovery-boundaries). |

Completed follow-up: 03 `scope=jvm`, `coverage=false`; 07 Demo retry selector only, Android compatibility profiles disabled; 16 `scenarios=export:export_during_write`, `resources=true`, `resource_methods=controlledHeapPressureRejectsBeforeReplacementAndRecoversAfterRelease`. [Retry evidence](validation.md#private-release-preparation)

<a id="whats-new-removed-medications-pending-hosted-run"></a>

**Hosted checkpoint — "What's new" and catalog UX (2026-12-18, all runs finished).** From `Final` `30f653c…`: 01/04 passed (runs 50170285622, 50170368831); 03 failed in instrumentation compilation (50170293131, `scope=all`); 07 blocked by packaging (50170360546). Correction on `Final` `cdb47e1…`; reruns passed: 03 run 50264216910 (same inputs), 07 run 50264224818 ([catalog UX selectors](test-coverage.md#december-18-catalog-ux-hosted-selection)) passed all 29 invocations. [Hosted results](validation.md#december-18-catalog-ux-hosted-results)

**Pending — catalog UX acceptance.** Medication header with long names/strengths at large text (phone + two-pane); shared detail badges, focus and status cues; Arabic/Latin/bilingual card text in production screen; TalkBack Arabic removal/refresh/publish announcements and focus order.

**Hosted checkpoint — whole-app/catalog regression (2026-12-18, finished).** From `Final` `29b5dc2…`: 01, 03 (`scope=all`), 04, 05 passed (50282935453, 50282940833, 50282946112, 50282951715); 07 completed with one UI assertion failure (50282957418; combined [catalog](test-coverage.md#catalog-ux-acceptance-automation) + [whole-app](test-coverage.md#whole-app-hosted-selection) selectors, 32 invocations). Scoped retry passed on `Final` `9994676…` (run 50364109220; `retry_methods=CatalogUxUiTest#firstRefreshRequiresConnectionAndOfflineSearchUsesSavedCatalog`). Signed APK, print and TalkBack acceptance remain on their gates. [Evidence](validation.md#whole-app-hosted-regression-results)

<a id="ordered-packages"></a>
<a id="remaining-verification"></a>
<a id="sharing-review-follow-up--p1"></a>
<a id="ui-review-follow-up--p1"></a>

## Ordered delivery backlog

| ID | After | Done when |
| --- | --- | --- |
| UI1 / P1 | Affected compilation | Dosage emblems 10% larger + name alignment verified through bulk selection, Home placement, narrow/wide RTL, large text, focus/IME; centered logo/pharmacy-name row + compact refresh badge with Publish present; direct 12-hour time <24h, clock-only ≥24h (narrow/large text, draft/demo/never-refreshed); drawer routes; distinct heading/destination icons; filled navigation/action family incl. funnel Filters, RTL Leave/Back; splash; role-specific admin tools. In-search-bar clear-filters funnel-with-X (top/bottom, query/section preserved, reader/admin at narrow/large text); centered section titles without search-icon spacing; publication review controls above change list; manual/CSV duplicate detection by brand or either commercial name incl. exact-duplicate/stale-save guards; backup/import/export warnings; credential screens. Reader Guide route/scrolling, RTL/large-text headings, drawer + Welcome shortcuts, Back/recreation, Demo + protected-storage recovery access; Welcome restore inside admin section; simplified About header. Compare Arabic/Latin typography before changing fonts. [Acceptance](requirements.md#9-medication-behavior-and-presentation) |
| UI2 / P1 | UI1 | Scoped browse/selection freshness through recomputation, grouping, refresh, lifecycle. Dosage-form grouping choice, headings/collapse, alphabetical + search-relevance ordering, custom forms, enabled/category defaults, letter-mode fallback to category, saved enabled/disabled preserved. Demo seed, role/reset behavior, isolation from Standard. |
| F1 / P2 | UI1 | CSV retry/provider/resource cases closed. Saved PDF/XLSX + report flow reviewed across sources, filters, fields, order, RTL text, A5 presets, pagination. |
| S1 / P2 | V1 for restore cases | Sharing/recovery permutations closed: conflicts, uncertain writes, reconnect, authorization, retention, protected storage. [Sync acceptance](requirements.md#8-sync-and-publishing) |
| CI1 / P2 | Relevant authorized run | Cache reuse, hosted resource settings, versioning, portability confirmed. Redacted security/cleanup results reviewed; CodeQL disposition recorded against the [platform TLS rationale](architecture.md#telegram-reads-and-refresh). Hosted log annotations published (Gradle/JVM/lint/emulator excerpts + full artifacts); 02 executed on the refactor-branch HEAD, 06 branch-preview exception and 07 non-default opt-in proven on the branch; normal 06/07-on-`Final` and 08/12/16 pending landing on `Final`. See [validation](validation.md#hosted-verification-of-the-refactor-branch-4fbc201). |

<a id="baseline-profile-proposal--prioritized-separate-future-project"></a>
<a id="performance-tooling--planned"></a>

## Optional startup optimization — PERF / P3

After V1, design an opt-in Baseline Profile generator (Standard + Demo): deterministic startup, Home/search, section-switching and detail journeys. Keep generation outside routine CI/signing/version reservation. With separate authorization, generate on an owned emulator, verify packaging, retain provenance + regeneration instructions. Timing/Macrobenchmark comparison out of scope. [Generator rules](../baselineprofile/AGENTS.md)

<a id="baseline-and-current-stop"></a>

## Deferred scope

Physical devices, live Telegram, API 37 follow-up, local lint, wider provider/OS failure campaigns. Human print and spoken TalkBack acceptance stay separate from automated evidence. Diagnostics, screenshot protection, Arabic message refactoring, Android developer registration, dependency checksum enforcement, additional repository automation. [Prior deferral register](https://github.com/Hjjar-AI/Aqaqeer/blob/6fe914bda26a57398158dd0ead7e3093fa7a4ac3/docs/plan.md#deferred-work-and-delivery-boundaries)

<a id="2-ui1--p1--home-controls-presentation-and-admin-tools"></a>
<a id="3-ui2--p1--browse-state-and-demo-isolation"></a>
<a id="4-f1--p2--import-and-report-exports"></a>
<a id="5-s1--p2--sharing-and-recovery-guards"></a>
<a id="6-rel1--p1--release-and-installed-update-continuity"></a>
<a id="7-ci1--p2--hosted-tooling-and-portability"></a>
<a id="android-ui-cleanup--source-implemented--2026-11-17"></a>
<a id="deferred-search-and-grouping-preferences--p2"></a>
<a id="deferred-work-and-delivery-boundaries"></a>
<a id="demo-and-separate-flavor-builds--p1"></a>
<a id="implemented-baseline"></a>
<a id="initial-attribution-free-baseline--2026-11-16"></a>
<a id="pdf-redesign--a5-source-implemented"></a>
<a id="remaining-work-plan"></a>
<a id="responsive-ui-follow-up--source-implemented--2026-11-17"></a>
<a id="review-fixes-and-home-placement--source-implemented--2026-11-15"></a>
<a id="review-fixes-home-placement"></a>
<a id="search-and-grouping-verification--p2"></a>
<a id="start-here"></a>
<a id="string-resource-organization--source-implemented--2026-11-17"></a>
<a id="user-correction-follow-up--2026-11-12"></a>
<a id="validated-ui-refactoring--source-implemented--2026-11-22"></a>
