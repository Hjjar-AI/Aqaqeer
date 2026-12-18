# Verification scope

[Validation](validation.md) owns executed evidence; [plan](plan.md) owns remaining checks. A source inventory or selected class/method is not proof of execution or measured branch coverage.

<a id="december-18-whats-new-removed-medications"></a>

## December 18 "What’s new" removed medications

Added **four JVM methods** (`RemovedMedicationNamesTest`: deleted medication reported with its readable identity; kept/edited and added medications not reported; only the deleted one reported when others remain) and **five Android methods** in `FetchedChangesInstrumentedTest` (two-session lifetime; `|`, `+`, `%`, spaces and Arabic text surviving reopen; per-pharmacy separation; a returning medication leaving the removed list; an installation without the new `removed` key starting empty). The five Android methods are registered in the Standard selector, whose total moves from 265 to 270; the selector test, CI policy literal and workflow 07 input description were updated together. Counts are declarations, not executed scenarios. Direct UI acceptance of «أدوية أُزيلت من القائمة» remains open, and the other derived totals below (for example the regular API 29/35 case counts) were not recomputed.

For hosted verification, use the [workflow procedures](build.md#hosted-emulator-screenshots-and-recordings):

1. Workflow **03**, `scope=all`, `coverage=false`, compiles both flavors and runs the JVM suites and offline Python checks, including the selector count.
2. Workflow **07**, `demo_checks=false`, `standard_functional=true`, `android6_checks=false`, `android7_boundary=false`, `android6_exchange_only=false` with this exact `retry_methods`, selects the five new methods on API 35:

```text
FetchedChangesInstrumentedTest#removedNamesFollowTheSameTwoSessionLifetimeAsMarkers,FetchedChangesInstrumentedTest#removedNamesWithDelimitersAndSpacesSurviveReopen,FetchedChangesInstrumentedTest#removedNamesStayPerPharmacy,FetchedChangesInstrumentedTest#medicationThatReturnsIsNoLongerListedAsRemoved,FetchedChangesInstrumentedTest#installationsWithoutRemovedKeyStartEmpty
```

This is the removal-only selector for a focused retry.

<a id="december-18-catalog-ux-hosted-selection"></a>

### December 18 catalog UX hosted selection

Workflow 07 run [50170360546](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/50170360546) used `demo_checks=true`, `standard_functional=true`, `android6_checks=false`, `android6_exchange_only=false`, `android7_boundary=false`, and blank `android7_retry_methods`. The selection includes 17 Standard methods on API 35 (seven Standard, two sharing, eight UI) and four Demo methods on each of APIs 29 and 35 (six invocations per API, including the three theme variants). It reruns relevant Home, detail, guide, availability, theme, publication and refresh checks alongside the five new removal methods. [Run checkpoint](plan.md#whats-new-removed-medications-pending-hosted-run)

`retry_methods`

```text
FetchedChangesInstrumentedTest#removedNamesFollowTheSameTwoSessionLifetimeAsMarkers,FetchedChangesInstrumentedTest#removedNamesWithDelimitersAndSpacesSurviveReopen,FetchedChangesInstrumentedTest#removedNamesStayPerPharmacy,FetchedChangesInstrumentedTest#medicationThatReturnsIsNoLongerListedAsRemoved,FetchedChangesInstrumentedTest#installationsWithoutRemovedKeyStartEmpty,FetchedChangesInstrumentedTest#accumulatedMarkersSurviveNextSessionAndRetireBeforeThird,SnapshotRefreshInstrumentedTest#remoteDeletionReplacesAvailabilityAndTombstonesWhileKeepingPriorLocalHistory,SnapshotRefreshInstrumentedTest#unchangedRefreshUsesValidatedCacheUpdatesOnlyLocalTimeAndPreservesHistory,HomeBarPlacementUiTest#switchingTopSectionsWithKeyboardOpenPreservesQueryAndCursorAtLargeRtlText,HomeBarPlacementUiTest#sectionSwitchKeepsAdminAddAndSearchBoundsStableInBothPlacements,RecentUiUpdatesTest#clearFiltersLivesInsideSearchAndPreservesQueryInBothFieldVariants,RecentUiUpdatesTest#pharmacyTitleTimeAndPublishStayCenteredAndDoNotOverlapAtLargeRtlText,RecentUiUpdatesTest#readerGuideIsARegularScrollablePageWithAllTwentyHeadings,SectionThemeUiTest#retainedAccentKeysAndSectionIndicatorUseTheNewPalette,PresentationUiTest#quickAvailabilityCancelIsInertAndSaveUsesChosenStatus,MedicationBadgeRegressionUiTest#readOnlyBadgeHasWrittenMeaningWithoutButtonOrClickSemantics,ViewModelInstrumentedTest#publicationActionsPrecedeChangesAndRetainPauseAndBusyGuards
```

`demo_retry_methods`

```text
HomeUiTest#searchIsReachableDoesNotAutofocusAndClearRestoresBrowsing,ReadOnlyUiTest#medicationDetailsRemainReadOnlyAndNavigateBack,CiPresentationUiTest#arabicLargeTextThemeAndRecreationRemainUsable,BottomPlacementSettingsUiTest#readerGuideOpensFromDrawerSurvivesRecreationAndBackReturnsHome
```

### Catalog UX acceptance automation

The focused batch adds 17 Standard methods and one Demo visual method. The earlier hosted catalog run proved compilation and passed its selected storage, reader and admin regression cases. Its evidence is scoped to the checks and revision listed in [validation](validation.md#december-18-catalog-ux-hosted-results). The new acceptance cases below are source-authored and await a hosted run.

| Area | Coverage already available | Ordinary edges covered in this batch |
| --- | --- | --- |
| Removal retention and badge | Two-session lifetime, reinstatement, per-pharmacy isolation and preference reopen | Edit a medication in one update and remove it in the next. Count it once, recover an overlapping stored marker on reopen and show the full accessible count when the badge reaches `99+`. |
| Removed list and filters | What’s new filtering and removal history | Four names become three while the dialog is open, including a medication that comes back. Verify the dialog closes, the preview stays, and the badge still includes the returned medication. Check dismissal, changed-list reappearance and preservation of unrelated search and filters. |
| Refresh and offline | Authenticated apply, unchanged reads, network failure preserving saved data and Reader scheduling | Repeat a pull during a read and leave Home and return before it completes. Confirm the old visit’s result stays hidden and the refresh button keeps its snackbar. Distinguish a synced empty catalog from a catalog awaiting its first refresh. |
| Section navigation | Tab placement, keyboard, search and section selection | Exercise the first and last section, short drags, the drawer edge, temporarily blocked swipes and a delayed target projection. Check slide direction and disabled motion. |
| Similar scientific names | Reader detail navigation, written stock badges and name normalization for duplicate detection | Compare strengths with ordinary spacing, digit and casing differences. Cover a different form at the same strength, a shared commercial name with a different scientific name, stock in a second active section and stock only in a closed section. |
| Admin edit and publish | Availability commands, Undo and publication guards | Keep a strength draft while an immediate stock change commits. Verify footer Save preserves that stock. Check the exact card outline and the publish action with a zero pending count during publishing and an uncertain attempt. |

Demo captures the removal card and dialog in Light, Dark and AMOLED at large Arabic text sizes. A person reviews layout and visual contrast in the retained captures and listens to the Arabic announcements and checks focus order with TalkBack.

Run workflow **03** with `scope=all` and `coverage=false`. For workflow **07**, use `demo_checks=true`, `standard_functional=true`, `android6_checks=false`, `android6_exchange_only=false`, `android7_boundary=false` and blank `android7_retry_methods`. Enter the selectors below. They select 17 Standard invocations on API 35 and three Demo invocations per API on APIs 29 and 35, for 23 invocations.

`retry_methods`

```text
CatalogUxUiTest#removedPreviewShowsAllAndDismissalResetsForChangedNames,CatalogUxUiTest#whatsNewEmptyActionKeepsSearchAndOtherFilters,CatalogUxUiTest#pullShowsAppliedUnchangedAndFailureWithSavedData,CatalogUxUiTest#firstRefreshRequiresConnectionAndOfflineSearchUsesSavedCatalog,CatalogUxUiTest#publicationButtonExposesFourStatesWithPendingCount,CatalogUxUiTest#quickSaveOutlinesOnlyCommittedCardWithoutMovingIt,CatalogUxUiTest#sectionSwipesSlideInBothDirectionsWithAnimationsEnabled,CatalogUxUiTest#sectionSwipesSwitchWithoutOffsetWithAnimationsDisabled,ViewModelInstrumentedTest#sameScientificNameDetailRespectsReaderStockAndBackNavigation,ViewModelInstrumentedTest#editAvailabilityHintWrapsAboveImmediateChoicesAtLargeArabicText,SnapshotRefreshInstrumentedTest#refreshCommitsFourRemovedNamesAndKeepsThemAcrossUnchangedAndFailedReads,FetchedChangesInstrumentedTest#deletingAPreviouslyChangedMedicationMovesItToRemovalsOnly,FetchedChangesInstrumentedTest#reopeningPreviouslySavedMarkersKeepsOnlyTheRemovalForTheSameMedication,CatalogUxUiTest#fullRemovalDialogClosesWhenARefreshLeavesOnlyThreeNames,CatalogUxUiTest#sectionSwipesRespectDrawerEdgeShortDragsAndSectionBoundaries,ViewModelInstrumentedTest#completedPullDoesNotLeakAcrossHomeVisitsAndButtonRefreshUsesSnackbar,ViewModelInstrumentedTest#immediateStockSaveKeepsStrengthDraftUntilFooterSave
```

`demo_retry_methods`

```text
CatalogUxUiTest#capturesRemovedCatalogAtLargeArabicTextInSelectedTheme
```

## Whole-app test review

The review follows the app's normal entry points and compares the current behavior with existing assertions. The new methods focus on ordinary actions that cross a save, reopen, or workspace boundary. The release and human checks retain their own acceptance gates. [Requirements](requirements.md) · [Hosted and device evidence](validation.md)

| Area | Coverage in the existing suites | Ordinary edge added or remaining acceptance |
| --- | --- | --- |
| Launch, setup and Reader join | Offline creation and recreation, encrypted document import, wrong passwords, explicit verify/activate, retained compatibility and atomic Reader activation | **Added** Verify, discard and reselect the same file. Stale activation and discard commands preserve the replacement and make no network reads. The signed build's offline file picker remains a release check. |
| Home, search, details and refresh | Arabic/Latin normalization, filters and section projections, reader stock visibility, prefetch and scheduling, refresh failures and saved catalogs | **Catalog batch** Cover first sync, removals, repeated pulls, swipe boundaries, immediate status feedback and same-name detail navigation. [Catalog cases](#catalog-ux-acceptance-automation) |
| Settings, guide, About and Arabic UI | Settings persistence, guide and About navigation, theme and text-size variants, Arabic/Gregorian and optional Hijri presentation, focus and control semantics | **Human check** Confirm actual TalkBack announcements, focus, contrast and large-text readability in Light, Dark and AMOLED. [UI acceptance](plan.md#ordered-delivery-backlog) |
| Admin medication, taxonomy and bulk edits | Duplicate decisions, stock defaults, stale previews, transactional writes, Undo and reassignment with protected defaults and last section | **Catalog batch** Keep an unsaved strength change through an immediate stock save, then save the form. Existing bulk tests exercise partial stock transitions, stale selections and unrelated edits. |
| History and leave | History pagination, deleted labels, verifier redaction, Reader denial and leave confirmation affordances | **Added** Check both repeated local times and both midnight boundaries on a 25-hour date. Reject an incorrect pharmacy name, then verify confirmed leave clears credentials, History, pending edits and that pharmacy's section preference while keeping installation identity. |
| Sharing, publishing and recovery | Offline two-installation publish/refresh, lost first pin response, authorization changes, conflicting edits, retained PIN recovery and maintenance receipts | **Added** Lose the response after an existing pinned document is replaced. Reopening publication acknowledges the applied revision exactly once and preserves later edits. Live Telegram acceptance requires its own setup and authorization. |
| Backup, restore and reminders | Encrypted round trips, exact passphrases, output failures, interrupted restore, identity, authorization and PIN reconciliation | **Added** Snooze without exporting, reopen, and check the new due date and Reader guard. Signed-candidate acceptance and the remaining restore/review combinations stay on the backup plan. [Backup gate](plan.md#v1--deferred-backuprestore-validation-gate--p1) |
| CSV exchange | Parsing, duplicate actions, row and chunk outcomes, rollback and export via a document provider | **Added** Correct the failed row in the exported retry file and reimport it. Confirm the already accepted record and its History survive, and the retry import treats diagnostic columns as metadata. |
| PDF and Excel reports | Published/local source isolation, filters and retained options, workbook structure, Arabic PDF pagination and output failures | **Added** Publish new data after capturing a preview. Export the old preview through both provider paths, verify workbook values from the original publication and check that the PDF opens at A5. Printed Arabic and workbook acceptance remain separately tracked. |
| Demo and app isolation | Reset, backup isolation and report output through a document provider | **Added** Leave Demo, reauthorize in the next workspace, and confirm old CSV result and retry exports are rejected before the existing destination is changed. The repository enforces the workspace ID. |
| Protected storage, compatibility and distribution | Public envelope fixtures, authenticated reads, storage/key failure handling, legacy API smoke cases and recovery phases | **Release checks** Verify startup, import and in-place update with the signed candidate and retained signer/installation identity. Keep controlled recovery evidence tied to its device and artifact. [Signed APK gate](plan.md#rel1--first-public-apk--p1) |

### Whole-app hosted selection

After the changes reach the default branch, run **03** with `scope=all` and `coverage=false`. In **07**, set `demo_checks=true`, `standard_functional=true`, `android6_checks=false`, `android6_exchange_only=false`, and `android7_boundary=false`. Leave `android7_retry_methods` blank. The selectors below run seven Standard methods on API 35 and one Demo method on each of APIs 29 and 35. To include the catalog tests in the same dispatch, append the catalog selectors to the matching inputs, separated by a comma. The combined selection runs 24 Standard methods and four Demo invocations per API, for 32 invocations.

`retry_methods`

```text
CsvReportsInstrumentedTest#correctedRetryDocumentImportsOnlyThePreviouslyFailedRow,ReportExportsInstrumentedTest#exportFromAnOpenPreviewKeepsItsPublishedDataAfterTheNextPublish,BackupRestoreInstrumentedTest#snoozeWithoutAnExportPersistsOnReopenAndReschedulesTheReminder,ConnectionVerificationInstrumentedTest#restagingAConnectionFileInvalidatesCommandsForTheDiscardedFile,PharmacySharingInstrumentedTest#lostMediaReplacementResponseAcknowledgesOnlyPublishedEditsAfterReopen,AdminHistoryInstrumentedTest#historyDateIncludesTheWholePharmacyDayWhenClocksGoBack,AdminHistoryInstrumentedTest#leavingSharedPharmacyClearsItsWorkAndSectionButPreservesInstallation
```

`demo_retry_methods`

```text
DemoParityInstrumentedTest#leavingDemoInvalidatesCsvResultsForTheNextWorkspace
```

<a id="november-30-ui-and-product-regression-batch--authored-unexecuted"></a>

## November 30 UI and product regression batch

Added **20 JVM methods, 14 Android methods and one Python selector-contract method**. Updated four existing test methods for enabled grouping, the current blue palette and exact-product CSV fixtures. Counts are declarations, not executed scenarios or passes.

- JVM: category defaults, dosage-form/custom-form grouping, alphabetical/relevance ordering, regrouping and taxonomy refresh; optional brand/commercial identity and exact-duplicate normalization; CSV preview/revision behavior; legacy preference decoding; reader-guide route/title; exact 24-hour, midnight/noon, AM/PM, timezone, locale and daylight-saving boundaries.
- Android: filter reset placement and query/cursor/section/grouping preservation; toolbar alignment and Publish spacing through Light/Dark/AMOLED and large RTL text; centered section tabs; all 20 guide headings, Welcome actions and About simplification; real persisted grouping and guide navigation across activity recreation; guarded manual/CSV saves and stale exact-product rejection; publication action ordering and pause/busy guards.
- Production changes are limited to the user-approved internal refresh-label and HomePreferences-decoder seams. UI content/behavior and storage keys remain unchanged. The decoder tests use in-memory preference values because the production DataStore delegate is shared; they do not reset installed settings. Android settings tests restore their original choices.

The first hosted attempt stopped before either JVM suite or any Android case could run. Subsequent runs passed all 18 targeted Android invocations. Both JVM suites, all 39 offline Python checks and the separate API 35 keyboard case passed on `1e8f27f`. [Hosted results](validation.md#november-30-hosted-regression-batch)

For later hosted verification, use the [workflow procedures](build.md#hosted-emulator-screenshots-and-recordings):

1. Workflow **03**, `scope=all`, `coverage=false`, compiles both flavors and runs JVM/Python checks.
2. Workflow **07**, `demo_checks=true`, `standard_functional=true`, `android6_checks=false`, `android7_boundary=false`, `android6_exchange_only=false`, with the exact retry inputs below. This selects 14 Standard methods on API 35 and two Demo methods on each of APIs 29/35. It does not dispatch a run or authorize local builds/devices.

`retry_methods`:

```text
CsvReportsInstrumentedTest#manualVariantsSaveWithoutConfirmationButExactProductsStillRequireReview,CsvReportsInstrumentedTest#csvProductVariantsCommitAsIndependentRecordsWithoutDuplicateChoices,CsvReportsInstrumentedTest#newlyIntroducedExactVariantIsRejectedAtCommitWithoutPartialMutation,RecentUiUpdatesTest#clearingFiltersPreservesHomeSectionAndGrouping,RecentUiUpdatesTest#clearFiltersLivesInsideSearchAndPreservesQueryInBothFieldVariants,RecentUiUpdatesTest#pharmacyTitleTimeAndPublishStayCenteredAndDoNotOverlapAtLargeRtlText,RecentUiUpdatesTest#sectionTitlesStayCenteredWhenSearchMatchesChange,RecentUiUpdatesTest#readerGuideIsARegularScrollablePageWithAllTwentyHeadings,RecentUiUpdatesTest#welcomeKeepsRestoreInAdminAreaAndGuideAtTheBottom,RecentUiUpdatesTest#aboutKeepsVersionAndContactWithoutRepeatingTheWordmarkTitleOrLegend,RecentUiUpdatesTest#dosageGroupingCollapsesWithoutHidingOtherFormsOrLosingSearch,ViewModelInstrumentedTest#publicationActionsPrecedeChangesAndRetainPauseAndBusyGuards,SectionThemeUiTest#retainedAccentKeysAndSectionIndicatorUseTheNewPalette,CsvReportsInstrumentedTest#duplicateChoiceUpdatesExactlyOneExistingMedication
```

`demo_retry_methods`:

```text
BottomPlacementSettingsUiTest#dosageFormGroupingPersistsAcrossRecreationAndCanBeDisabled,BottomPlacementSettingsUiTest#readerGuideOpensFromDrawerSurvivesRecreationAndBackReturnsHome
```

The current Standard allowlist has 294 methods. Full Demo has 24 invocations of 20 methods per API, including two methods each exercised in three themes.

## Evidence by revision and environment

[Build](build.md#hosted-emulator-screenshots-and-recordings) owns workflow inputs. [Validation](validation.md) records execution and [maps backup evidence](validation.md#backuprestore-requirement-to-evidence-audit--2026-11-22) to acceptance boundaries.

## Android 6 preview

The JVM comparison uses independent wire keys, including an exact Unicode passphrase, against both PBKDF2 implementations. The Android provider already reads the public vectors and rejects a wrong password. The shared fixture key derivation follows the application's API floor. The splash assertions retain their raster comparisons using an API 23 device screenshot cropped to the measured node bounds.

Workflow 07 `android6_checks=true` (default) selects 13 Demo cases on API 23 (11 methods) and 17 Standard cases (15 methods) across the initial API 23, API 35 exchange, and final API 23 exchange legs. The 30 selections span 24 distinct methods. The PIN case runs an arm, fresh-process and reboot phase, for 32 instrumentation invocations when the selection completes. The regular API 29/35 profiles select 342 cases across 312 methods when both are enabled.

With `android6_checks=true` and `android6_exchange_only=true`, the Android 6 selection is three invocations of the Standard backup and PIN exchange method. The first API 23 invocation regenerates the prerequisite sample. The API 35 peer and fresh API 23 return verify both restore directions. Offline checks in workflow 03 cover the exchange selector and verify that a byte mismatch stops the transfer before the sample reaches the restore path. The JVM PIN check injects an unavailable boot identity and observes the saved failure count and one delay reset per process. [Workflow inputs](build.md#hosted-emulator-screenshots-and-recordings)

The focused profiles check native splash, theme and Arabic text, search and duplicates, timezone city/ID, leap-day and early-date handling, keyboard, PDF/XLSX in both flavors, Keystore/SQLCipher reopen, wrong passwords and same-API backup. Standard covers an active but unvalidated default network before reconnect, the generated-password copy action and warning, and Arabic messaging for synthetic TLS failures. The Standard exchange transfers synthetic archives containing PIN verifiers in both directions, with byte hashes, correct/wrong PIN checks and restored medication identity. The PIN boundary records process absence, changed boot ID and unchanged failure count. Physical device, low-memory, visual acceptance and live Telegram evidence remain separate. [Exact hosted inputs](build.md#hosted-emulator-screenshots-and-recordings)

Workflow 07 `android7_boundary=true` selects the Standard cases on API 24 in place of the Android 6 profiles. The seven default cases cover default-network callbacks, platform PIN boot count, the public encrypted wire vectors, legacy splash, Gregorian date entry and picker, Arabic timezone search, and certificate-trust error mapping. Set `android7_retry_methods=ViewModelInstrumentedTest#android7ViewModelUsesDefaultNetworkCallback` to retry just the network case. The regular API 29/35 profiles retain their own inputs. [API 24 workflow inputs](build.md#hosted-emulator-screenshots-and-recordings)

## History and backup policy

For the affected Standard API 35 batch, use the following exact `retry_methods` with the inputs in the [plan](plan.md#next-hosted-selections-for-this-change).

```text
BackupRestoreInstrumentedTest#draftRoundTripRetainsPendingAndCatalogButExcludesHistoryIdentityAndAuthorization,BackupRestoreInstrumentedTest#legacyHistoryIsIgnoredAndRestoreKeepsOnlySamePharmacyLocalHistory,BackupRestoreInstrumentedTest#restoreReviewAndRepublicationRequireEachCurrentLivePin,BackupRestoreInstrumentedTest#restoreAcknowledgesAnAcceptedUncertainPinPublicationWithoutReplayingIt,BackupRestoreInstrumentedTest#restoreArchivesAnUnacceptedAttemptAndDropsItsPendingPinBeforeSeparatePublication,BackupReleaseRegressionInstrumentedTest#editDuringDestinationOpenDoesNotMixCapturedCatalogOrPendingWork,BackupReleaseRegressionInstrumentedTest#samePharmacyRestorePreservesTargetIdentityAndLocalReminderCheckpoints,BackupReleaseRegressionInstrumentedTest#differentPharmacyReplacementPreservesTargetIdentityAndResetsLocalReminders,BackupReleaseRegressionInstrumentedTest#higherRequiredAppVersionBlocksEditsAndPublicationButKeepsBackupExport,BackupReleaseRegressionInstrumentedTest#unsupportedRequiredSchemaBlocksEditsAndPublicationButKeepsBackupExport,ViewModelInstrumentedTest#restorePickerRequiresExactPharmacyAndAcknowledgmentAtLargeRtlText
```

## Pre-production risk regressions — 2026-11-27

Five added Standard Android methods cover both outcomes of an uncertain publication in a restored archive, separately exercise a higher minimum app version and unsupported schema with successful backup export and restore, and verify an over-limit PDF fails before touching an existing document. The restore fixtures exercise encrypted backups and offline authenticated read-back, compare exact pending and history changes, and assert upload and write counts before review and after separate publication. The PDF fixture measures forced-line spacing to establish the 1,000-page precondition and checks the real document provider's previous bytes.

After an authorized workflow **03 - Checks - Tests and compilation** run with `scope=all` and `coverage=false`, select **07 - Verify - Emulator with visual evidence** on the default branch containing the tests. Set `android6_checks=false` for this targeted retry, then set `demo_checks=false`, `standard_functional=true` and this exact `retry_methods` value. This selects four storage methods and one Standard report method on API 35. The earlier Home and branding retry remains separately selectable below.

```text
BackupRestoreInstrumentedTest#restoreAcknowledgesAnAcceptedUncertainPinPublicationWithoutReplayingIt,BackupRestoreInstrumentedTest#restoreArchivesAnUnacceptedAttemptAndDropsItsPendingPinBeforeSeparatePublication,BackupReleaseRegressionInstrumentedTest#higherRequiredAppVersionBlocksEditsAndPublicationButKeepsBackupExport,BackupReleaseRegressionInstrumentedTest#unsupportedRequiredSchemaBlocksEditsAndPublicationButKeepsBackupExport,ReportExportsInstrumentedTest#pdfOverPageCapLeavesTheUserSelectedDestinationUntouched
```

An eligible release artifact pair and an owned emulator are required for the separate [installed-update rehearsal](release.md#installed-update-rehearsal).

## Repository, Home and branding regressions — 2026-11-27

One JVM method checks that rebinding the search index after a stock-only edit updates Reader results, section markers, and stock sort order. Three offline Python methods cover Git ignoring backups, redacted rejection after force-add, and the full versus source-only public fixture contract. Four existing Android methods now check query and cursor restoration through activity recreation, the default and saved accent mappings with rendered tabs and artwork, the PDF and Excel stock palettes, and both generated logo drawables. The existing Android selectors and counts are unchanged.

For compilation, the JVM suites, and the offline helpers, run **03 - Checks - Tests and compilation** with `scope=all` and `coverage=false`. For the targeted Android batch, use **07 - Verify - Emulator with visual evidence** on the default branch containing the changes. Set `android6_checks=false`, `demo_checks=true` and `standard_functional=true`. The two Demo methods run on both API 29 and 35, and the three Standard methods run on API 35.

`demo_retry_methods`

```text
HomeUiTest#searchIsReachableDoesNotAutofocusAndClearRestoresBrowsing,LaunchSplashUiTest#readyDestinationTakesOverDuringSplashWithCurrentAnimationSetting
```

`retry_methods`

```text
SectionThemeUiTest#retainedAccentKeysAndSectionIndicatorUseTheNewPalette,ReportExportsInstrumentedTest#sectionColumnsRetainDistinctStatusesColorsAndUniqueHeaders,LaunchSplashUiTest#readyDestinationTakesOverDuringSplashWithCurrentAnimationSetting
```

The illustration palette retry passed on Standard API 35 at `f08bebb`. Workflow **07 - Verify - Emulator with visual evidence** ran with `demo_checks=false`, `standard_functional=true`, blank `demo_retry_methods`, and `retry_methods=SectionThemeUiTest#retainedAccentKeysAndSectionIndicatorUseTheNewPalette`. [Hosted evidence](validation.md#repository-home-and-branding-follow-up--2026-11-27)

## Focused Android follow-up — 2026-11-27

The API 35 Standard follow-up adds 11 methods for partial CSV provider failure, active IME at 2× RTL text, stale selection, restore/live PIN, cross-operation maintenance receipt rejection and real report picker/PDF/XLSX output. Demo and Standard splash checks retain separate cold/warm recordings at disabled and normal animation scales.

Reader lifecycle fixtures use real WorkManager and offline transport. The runner verifies network/power prerequisites, records the attempt, killed PID and boot IDs, and allows the five-to-seven-minute retry interval. Workflow 08 with `expected_certificate_sha256` blank checks the release manifest, runtime notices and startup. [Results by environment](validation.md#focused-android-follow-up--2026-11-27)

## Reader refresh scheduling — 2026-11-25

- **12 JVM coordinator cases.** With in-memory preferences and fake scheduling/transport, cover deadlines, reboot of the coordinator, offline/unvalidated network, retry, persisted 429, coalescing, missing pin/revoked credentials, lost eligibility and required updates. A cached 429 leaves last request time alone. A successful check supersedes a pending retry.
- **3 JVM transport and 2 presentation cases.** Rejected admission and cached cooldown send zero requests. Only a newer verified check clears a foreground error, which remains pharmacy scoped.
- **3 Python manifest cases and 1 Android case.** Check packaged permission policy. Commit a verified snapshot between browse sessions and verify markers persist across the next two sessions. [Executed evidence](validation.md#focused-android-follow-up--2026-11-27)

## Report accordion, advanced export and fixed A5 — 2026-11-25

Two new JVM methods cover custom field ordering with both availability levels and the three opening summary groups. Existing JVM cases now cover serialization of the new choices and stale capture when the user changes a current presentation option. Five new Android methods cover forward and backward accordion navigation through Preview, shared step header disclosure, reorder and reset with busy controls, ordered workbook headers and status values, and ascending and descending expiry order with undated items last. Updated Android assertions cover A5 PDF dimensions and opening margins, A5 XLSX print settings, preservation of advanced preferences, the blue theme name, and the distinction between the Telegram progress heading and its disabled action.

The scoped workflow 07 runs used these selectors for the report batch and the Arabic PDF continuation case.

```text
ReportExportsInstrumentedTest#workbookHasSummaryFilterableRowsRtlFrozenHeadersAndPrintSettings,ReportExportsInstrumentedTest#workbookPreservesCustomOrderWithOverallAndSectionStatusesTogether,ReportExportsInstrumentedTest#expirySortChangesDirectionAndKeepsUndatedLastAndScientificTiesStable,ReportExportsInstrumentedTest#pdfPaperOrientationAndDensityOptionsRemainRenderable,ReportPreferencesInstrumentedTest#everyPresentationOptionAndHintTogglePersistForANewReader,ReportPreferencesInstrumentedTest#invalidScientificFieldSelectionRejectsWithoutOverwritingSavedDefaults,ReportControlsUiTest#layoutChoicesChangeOnlyPresentationAndBusyStateDisablesEdits,ReportControlsUiTest#combinedAvailabilityAndFieldReorderingRespectRequiredFieldsAndBusyState,ReportControlsUiTest#sharedStepHeaderDisclosesProgressWithoutChangingTheCurrentStep,ViewModelInstrumentedTest#reportAccordionRevealsOnlyTheCurrentStepActions,ViewModelInstrumentedTest#adminChecklistOpensSetupGuideAndBackReturnsToTools,SectionThemeUiTest#retainedAccentKeysAndSectionIndicatorUseTheNewPalette,CsvReportsInstrumentedTest#arabicPdfRendersMultiplePagesAndHasNoBlankContinuationPages
```

The PDF checks cover page dimensions, visible opening content and margin placement. Exact font-size appearance, Arabic shaping and printed pagination still need visual review.

## Focused risk regressions — 2026-11-25

One JVM method covers authorization lost after the picker result queues a report writer. Four standard Android methods cover a concurrent edit after backup capture, authorization revoked during upload followed by explicit retry, restore-picker result and cancellation at large RTL text, and splash handoff. The picker test controls the system contract result through the activity result registry. The splash method exercises the static handoff with hosted animations disabled and checks the pulse with animations enabled at normal speed. Native launch appearance remains a separate check.

For these new Android methods, use workflow 07 with `demo_checks=false`, `standard_functional=true` and this exact `retry_methods` value on the default branch containing the changes.

```text
BackupReleaseRegressionInstrumentedTest#editDuringDestinationOpenDoesNotMixCapturedCatalogOrPendingWork,PharmacySharingInstrumentedTest#authorizationLostDuringUploadRetainsAttemptAndRetryWritesOnce,ViewModelInstrumentedTest#restorePickerRequiresExactPharmacyAndAcknowledgmentAtLargeRtlText,LaunchSplashUiTest#readyDestinationTakesOverDuringSplashWithCurrentAnimationSetting
```

## Admin tools, accents and section switching — 2026-11-25

Four standard Android methods cover Reader, shared, maintenance, update and restore actions in the admin hub, the checklist’s setup destination and Back, accent key compatibility and the rendered fill and underline, and Add/search bounds on the first selected frame and after idle in both bar placements. The palette assertions cover Copper and Cobalt values and Green/Rose luminance separation. Visual motion, keyboard interaction during section switching and human color-vision acceptance remain separate checks.

Use workflow 07 on the default branch containing the changes with `demo_checks=false`, `standard_functional=true` and this exact `retry_methods` value.

```text
HomeBarPlacementUiTest#sectionSwitchKeepsAdminAddAndSearchBoundsStableInBothPlacements,SectionThemeUiTest#retainedAccentKeysAndSectionIndicatorUseTheNewPalette,ViewModelInstrumentedTest#adminHubKeepsOneLeaveActionAndShowsOnlyToolsPermittedByState,ViewModelInstrumentedTest#adminChecklistOpensSetupGuideAndBackReturnsToTools
```

## Hosted completion batch — 2026-11-24

Added one JVM merge case and 12 Android backup/restore, maintenance and database lease/reset cases. Follow-up BackupScreen coverage addressed Reader access, Unicode and busy export. The historical workflow 07 selection was 223 Standard methods and 16 Demo invocations per API. Workflow 16 counts semantic scenarios separately from phase invocations. [Executed evidence](validation.md#hosted-completion-batch--2026-11-24)

## Production-readiness test extension — 2026-11-24

At `25c7ee2`, added **35 JVM methods** for Home projection, refresh ownership, snapshot-read safety and merge handling, and **11 Android methods** for adaptive grid thresholds, card/badge states and overflow at larger text. These are authoring counts. The [dated checkpoint](validation.md#hosted-completion-batch--2026-11-24) records execution separately.

## Report and hint test batch — 2026-11-23

At `ddf0350`, added **39 JVM and 23 Android methods** covering report selection/snapshot guards, PDF and workbook output, writer/provider failures, Home hints and preferences. The report writer also gained a cleanup fix to preserve the original exception. [Original failures and retries](validation.md#user-run-report-workflows--2026-11-23)

## Earlier domain/demo authored batch — 2026-11-23

Added **47 JVM and seven Android methods** for the three-state availability contract, Demo isolation and exchange, real report output and PIN replacement/recovery. Standard HTTP coverage and Demo pre-connection refusal remain flavor-specific.

<a id="recoveryresource-extension"></a>

<a id="current-executed-jvm-coverage--2026-11-23"></a>
<a id="warning-fix-follow-up--hosted-results"></a>

## Earlier hosted coverage and retries — 2026-11-23

JVM coverage, flavor skips and Android compilation at `b49eb35`, and the subsequent warning, Home fixture and CSV retry results, are recorded by revision in [validation](validation.md#current-hosted-result-and-warning-review--2026-11-23). JVM coverage does not establish Android execution.

## Recovery evidence

See the [backup/restore audit](validation.md#backuprestore-requirement-to-evidence-audit--2026-11-22) for open boundaries and the [hosted checkpoint](validation.md#hosted-completion-batch--2026-11-24) for later maintenance and resource results. SIGKILL, controlled heap pressure, OS low-memory termination and power loss are distinct.

## Resume protocol

Complete the authorized fixture batch before running it. Bind device work to the authorized serial and verify package/signer/install/run ownership before mutation or delayed cleanup. Retry exact incomplete or invalidated methods. Retain source/artifact/device provenance and original failure evidence. [Repository rules](../AGENTS.md) · [Commands](build.md) · [Credentials and integration effects](operations.md#verification-tools)

## Limits

Keep authored methods, selected invocations, observed passes, skips and coverage distinct. Use per-case evidence for Android results and distinguish user reports from independent verification. [Open gates and deferred execution](plan.md#baseline-and-current-stop)
