# Remaining work

The public `0.0.13` APK has passed package inspection. The remaining acceptance checks use synthetic pharmacy data. [Requirements](requirements.md) define acceptance. [Validation](validation.md) records outcomes by revision.

<a id="v1--deferred-backuprestore-validation-gate--p1"></a>

## V1 — Backup/restore verification gate / P1

1. Complete focused backup/restore acceptance on the signed candidate. Verify the typed-name, pending-work and History warnings, plus applicable export/provider boundaries still open after the hosted checks. Reuse scoped passes for new and legacy archives, same- and different-pharmacy History, Demo backup and recovery. [Hosted results](validation.md#private-release-preparation)
2. Close the remaining offline restore → review → separate publication cases. Cover backed-up, pending and live PIN differences, repeated reauthorization, uncertain attempts and replacement lineage. Verify reminder role/day/resume/leave boundaries and fresh maintenance backup receipts. [Backup acceptance and earlier evidence](validation.md#backuprestore-requirement-to-evidence-audit--2026-11-22)

<a id="repositoryrelease-follow-up--2026-11-14"></a>
<a id="android-6-preview--p1"></a>
<a id="rel1--first-public-apk--p1"></a>

## REL1 — Signed APK acceptance / P1

1. On a separately authorized owned emulator, verify the published minified `0.0.13` APK using its checksum. Check startup and launcher/splash on API 23 and a newer emulator. The December 1 recolored artwork and November 30 Deep Blue default accent require a separately authorized new build and launcher/splash, in-app and PDF rendering checks, plus Light/Dark/AMOLED color and saved-accent checks; they are absent from the published `0.0.13` APK. Cover backup/restore, offline `.aqz` import, Arabic PDF shaping and pagination, XLSX content, and focused Arabic UI.
2. Rehearse an in-place update from `0.0.12` to `0.0.13` after checking both APK receipts and signer continuity. Compare installation identity, catalog, pending work, History and protected state. [Update procedure](release.md#installed-update-rehearsal)

<a id="next-hosted-selections-for-this-change"></a>

## Recent regression batch — hosted checks complete

Both JVM suites and the targeted API 35 keyboard case passed on `1e8f27f`. The 18 focused Android passes were recorded across `6fd7901` and `2275e7e`. Remaining UI1/UI2 acceptance stays in the delivery backlog. Local builds, tests and lint, physical devices, live integration and release publication require separate authorization. [Run results](validation.md#november-30-hosted-regression-batch)

## Hosted test selections

| Workflow | Inputs for the History/backup batch |
| --- | --- |
| 03 | `scope=all`, `coverage=false` |
| 07 | `demo_checks=true`, `standard_functional=true`, `android6_checks=true`, `android6_exchange_only=true`, `android7_boundary=false`. Set `demo_retry_methods=DemoParityInstrumentedTest#demoBackupRestoreDoesNotAuthorizeOrMutateInstalledCatalog` and use the [exact Standard retry_methods](test-coverage.md#history-and-backup-policy). |
| 16 | `resources=true`. Blank `scenarios` and `resource_methods` cover the recovery matrix and both resource checks. For an exact retry use the [recovery workflow reference](build.md#hosted-recovery-boundaries). |

The completed follow-up used 03 with `scope=jvm` and `coverage=false`, 07 with just the Demo retry selector and both Android compatibility profiles disabled, and 16 with `scenarios=export:export_during_write`, `resources=true` and `resource_methods=controlledHeapPressureRejectsBeforeReplacementAndRecoversAfterRelease`. [Retry evidence](validation.md#private-release-preparation)

<a id="whats-new-removed-medications-pending-hosted-run"></a>

**Hosted checkpoint — "What’s new" and catalog UX.** The following runs were dispatched on December 18, 2026 (Asia/Damascus), from `Final` at `30f653c714e83307a8a1010923eaaab6ef166afc`. All four have finished.

| Workflow | Dispatch time | Run and status |
| --- | --- | --- |
| 01 Repository integrity | 01:12:45 | [50170285622](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/50170285622) passed |
| 03 Tests and compilation | 01:12:48 | [50170293131](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/50170293131) failed in instrumentation compilation |
| 07 Emulator with visual evidence | 01:13:10 | [50170360546](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/50170360546) blocked by instrumentation packaging |
| 04 Android quality | 01:13:13 | [50170368831](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/50170368831) passed |

Workflow 03 used `scope=all`, `coverage=false`. Workflows 01 and 04 had no inputs. Workflow 07 used the [catalog UX selectors](test-coverage.md#december-18-catalog-ux-hosted-selection). [Hosted results](validation.md#december-18-catalog-ux-hosted-results)

The toolbar test correction is on `Final` at `cdb47e1067493fc1634630a43c1539d1e37219dd`. Both reruns passed. Workflow 03 [run 50264216910](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/50264216910) was dispatched at 12:14:20 Asia/Damascus with the same inputs. Workflow 07 [run 50264224818](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/50264224818) was dispatched at 12:14:23 with the same input values and passed all 29 selected invocations. [Hosted results](validation.md#december-18-catalog-ux-hosted-results)

**Pending — catalog UX acceptance.** Check the medication header with long names and strengths at large text on a phone and in the two-pane layout. Check shared detail badges, focus and status cues, and Arabic, Latin and bilingual card text in the production screen. Listen to the Arabic removal, refresh and publish announcements and verify focus order with TalkBack.

**Hosted checkpoint — whole-app and catalog regression batch.** Dispatched on December 18, 2026 (Asia/Damascus), from `Final` at `29b5dc240dad18a09118b2679d97cf78b0205f00`.

| Workflow | Dispatch time | Run and last observed status |
| --- | --- | --- |
| 01 Repository integrity | 14:10:04 | [50282935453](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/50282935453) passed |
| 03 Tests and compilation | 14:10:06 | [50282940833](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/50282940833) passed |
| 04 Android quality | 14:10:08 | [50282946112](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/50282946112) passed |
| 05 Security analysis | 14:10:10 | [50282951715](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/50282951715) passed |
| 07 Emulator with visual evidence | 14:10:12 | [50282957418](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/50282957418) completed with one UI assertion failure |

Workflow 03 used `scope=all` and `coverage=false`. Workflow 07 used the combined [catalog](test-coverage.md#catalog-ux-acceptance-automation) and [whole-app](test-coverage.md#whole-app-hosted-selection) selectors for 32 invocations, with the compatibility profiles disabled. Workflows 01, 04 and 05 had no inputs. [Per-job and per-case evidence](validation.md#whole-app-hosted-regression-results)

The scoped workflow 07 retry passed on `Final` at `99946765c79e0dfd312e7ecd7731fab25f247797`. It was dispatched at 21:46:31 Asia/Damascus on December 18 with `standard_functional=true`, `demo_checks=false`, `android6_checks=false`, `android6_exchange_only=false`, `android7_boundary=false`, blank Demo and API 24 retry fields, and `retry_methods=CatalogUxUiTest#firstRefreshRequiresConnectionAndOfflineSearchUsesSavedCatalog`. Signed APK, print and TalkBack acceptance remain on their respective gates. [Run 50364109220](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/50364109220)

<a id="ordered-packages"></a>
<a id="remaining-verification"></a>
<a id="sharing-review-follow-up--p1"></a>
<a id="ui-review-follow-up--p1"></a>

## Ordered delivery backlog

| ID | After | Done when |
| --- | --- | --- |
| UI1 / P1 | Affected compilation | Review the 10% larger dosage emblems and name alignment through bulk selection, Home placement, narrow/wide RTL and large text, focus/IME, the centered logo/pharmacy-name row and compact refresh badge with Publish present, checking direct 12-hour time below 24 hours and clock-only at/above 24 hours (including narrow/large text and draft/demo/never-refreshed states), drawer routes, distinct heading/destination icons and the filled navigation/action family (including funnel Filters and RTL Leave/Back), splash and role-specific admin tools. Verify the in-search-bar clear-filters funnel-with-X in top/bottom placements, with query/section preservation and narrow/large-text reader/admin controls, centered section titles without search-icon spacing, publication review controls above the change list, and manual/CSV distinction by brand or either commercial name, including exact-duplicate and stale-save guards. Cover backup/import/export warnings and credential screens. Verify the Reader Guide route/scrolling, RTL/large-text headings, drawer and Welcome shortcuts, Back/recreation, Demo and protected-storage recovery access, plus Welcome restore placement inside the admin section and the simplified About header. Compare Arabic and Latin typography before changing fonts. [Acceptance](requirements.md#9-medication-behavior-and-presentation) |
| UI2 / P1 | UI1 | Verify scoped browse/selection freshness through recomputation, grouping, refresh and lifecycle transitions. Compile and verify the new dosage-form grouping choice, headings/collapse, alphabetical and search-relevance ordering, custom forms, enabled/category defaults, former letter-mode fallback to category, and preservation of saved enabled/disabled choices. Verify the Demo seed, role/reset behavior and isolation from Standard. |
| F1 / P2 | UI1 | Close CSV retry/provider/resource cases. Review saved PDF/XLSX and the report flow across sources, filters, fields, order, RTL text, A5 presets and pagination. |
| S1 / P2 | V1 for restore cases | Close sharing and recovery permutations for conflicts, uncertain writes, reconnect, authorization, retention and protected storage. [Sync acceptance](requirements.md#8-sync-and-publishing) |
| CI1 / P2 | Relevant authorized run | Confirm cache reuse, hosted resource settings, versioning and portability. Review redacted security/cleanup results and record the CodeQL disposition against the [platform TLS rationale](architecture.md#telegram-reads-and-refresh). |

<a id="baseline-profile-proposal--prioritized-separate-future-project"></a>
<a id="performance-tooling--planned"></a>

## Optional startup optimization — PERF / P3

After V1, design an opt-in Baseline Profile generator for Standard and Demo. Use deterministic local startup, Home/search, section switching and detail journeys. Keep generation outside routine CI/signing and version reservation. With separate authorization, generate on an owned emulator, verify packaging and retain provenance and regeneration instructions. Timing and Macrobenchmark comparison are outside scope. [Generator rules](../baselineprofile/AGENTS.md)

<a id="baseline-and-current-stop"></a>

## Deferred scope

Physical devices, live Telegram, API 37 follow-up, local lint and wider provider/OS failure campaigns remain deferred. Human print and spoken TalkBack acceptance stay separate from automated evidence. Diagnostics, screenshot protection, Arabic message refactoring, Android developer registration, dependency checksum enforcement and additional repository automation stay deferred. [Prior deferral register](https://github.com/Hjjar-AI/Aqaqeer/blob/6fe914bda26a57398158dd0ead7e3093fa7a4ac3/docs/plan.md#deferred-work-and-delivery-boundaries)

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
