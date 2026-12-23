# Verification scope

[Validation](validation.md) owns executed evidence; [plan](plan.md) owns remaining checks. A source inventory or selected class/method is not proof of execution or measured branch coverage.

<a id="december-18-whats-new-removed-medications"></a>

## December 18 "What’s new" removed medications

**Four JVM methods** (`RemovedMedicationNamesTest`: deleted medication reported with readable identity; kept/edited/added not reported; only deleted one reported when others remain) and **five Android methods** (`FetchedChangesInstrumentedTest`: two-session lifetime; `|`, `+`, `%`, spaces, Arabic text survive reopen; per-pharmacy separation; returning medication leaves removed list; installation without `removed` key starts empty). Android five registered in Standard selector (265 → 270; selector test, CI policy literal, workflow 07 description updated together). Counts are declarations, not executed scenarios. Direct UI acceptance of «أدوية أُزيلت من القائمة» remains open; other derived totals below were not recomputed.

Focused retry ([workflow procedures](build.md#hosted-emulator-screenshots-and-recordings)): **03** `scope=all`, `coverage=false`. **07** `demo_checks=false`, `standard_functional=true`, `android6_checks=false`, `android7_boundary=false`, `android6_exchange_only=false`, exact `retry_methods` (five new methods, API 35):

```text
FetchedChangesInstrumentedTest#removedNamesFollowTheSameTwoSessionLifetimeAsMarkers,FetchedChangesInstrumentedTest#removedNamesWithDelimitersAndSpacesSurviveReopen,FetchedChangesInstrumentedTest#removedNamesStayPerPharmacy,FetchedChangesInstrumentedTest#medicationThatReturnsIsNoLongerListedAsRemoved,FetchedChangesInstrumentedTest#installationsWithoutRemovedKeyStartEmpty
```

<a id="december-18-catalog-ux-hosted-selection"></a>

### December 18 catalog UX hosted selection

Workflow 07 run [50170360546](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/50170360546): `demo_checks=true`, `standard_functional=true`, `android6_checks=false`, `android6_exchange_only=false`, `android7_boundary=false`, blank `android7_retry_methods`. Selection: 17 Standard methods API 35 (7 standard, 2 sharing, 8 UI) + 4 Demo methods per API 29/35 (6 invocations/API incl. 3 theme variants), incl. the five removal methods. [Run checkpoint](plan.md#whats-new-removed-medications-pending-hosted-run)

`retry_methods`

```text
FetchedChangesInstrumentedTest#removedNamesFollowTheSameTwoSessionLifetimeAsMarkers,FetchedChangesInstrumentedTest#removedNamesWithDelimitersAndSpacesSurviveReopen,FetchedChangesInstrumentedTest#removedNamesStayPerPharmacy,FetchedChangesInstrumentedTest#medicationThatReturnsIsNoLongerListedAsRemoved,FetchedChangesInstrumentedTest#installationsWithoutRemovedKeyStartEmpty,FetchedChangesInstrumentedTest#accumulatedMarkersSurviveNextSessionAndRetireBeforeThird,SnapshotRefreshInstrumentedTest#remoteDeletionReplacesAvailabilityAndTombstonesWhileKeepingPriorLocalHistory,SnapshotRefreshInstrumentedTest#unchangedRefreshUsesValidatedCacheUpdatesOnlyLocalTimeAndPreservesHistory,HomeBarPlacementUiTest#switchingTopSectionsWithKeyboardOpenPreservesQueryAndCursorAtLargeRtlText,HomeBarPlacementUiTest#sectionSwitchKeepsAdminAddAndSearchBoundsStableInBothPlacements,RecentUiUpdatesTest#clearFiltersLivesInsideSearchAndPreservesQueryInBothFieldVariants,RecentUiUpdatesTest#pharmacyTitleTimeAndPublishStayCenteredAndDoNotOverlapAtLargeRtlText,RecentUiUpdatesTest#readerGuideIsARegularScrollablePageWithAllTwentyHeadings,SectionThemeUiTest#retainedAccentKeysAndSectionIndicatorUseTheNewPalette,PresentationUiTest#quickAvailabilityCancelIsInertAndSaveUsesChosenStatus,MedicationBadgeRegressionUiTest#readOnlyBadgeHasWrittenMeaningWithoutButtonOrClickSemantics,ViewModelInstrumentedTest#publicationActionsPrecedeChangesAndRetainPauseAndBusyGuards
```

`demo_retry_methods`

```text
HomeUiTest#searchIsReachableDoesNotAutofocusAndClearRestoresBrowsing,ReadOnlyUiTest#medicationDetailsRemainReadOnlyAndNavigateBack,CiPresentationUiTest#arabicLargeTextThemeAndRecreationRemainUsable,BottomPlacementSettingsUiTest#readerGuideOpensFromDrawerSurvivesRecreationAndBackReturnsHome
```

### Catalog UX acceptance automation

Batch adds 17 Standard + 1 Demo visual method. Combined hosted run passed 22/23 catalog invocations; offline-search case passed on focused retry after fixture correction. [Hosted results](validation.md#whole-app-hosted-regression-results)

| Area | Already covered | Edges in this batch |
| --- | --- | --- |
| Removal retention/badge | Two-session lifetime, reinstatement, per-pharmacy isolation, reopen | Edit then remove in next update (count once); overlapping stored marker on reopen; full accessible count at `99+` badge |
| Removed list/filters | What's new filtering, removal history | 4 names → 3 while dialog open (incl. returning medication): dialog closes, preview stays, badge includes returned; dismissal, changed-list reappearance, unrelated search/filters preserved |
| Refresh/offline | Authenticated apply, unchanged reads, failure preserves data, Reader scheduling | Repeat pull during read; leave/return Home mid-refresh (old visit result hidden, button keeps snackbar); synced-empty vs awaiting-first-refresh catalog |
| Section navigation | Tab placement, keyboard, search, section selection | First/last section, short drags, drawer edge, blocked swipes, delayed projection; slide direction, disabled motion |
| Similar names | Reader detail navigation, written stock badges, duplicate normalization | Strength spacing/digit/case differences; different form same strength; shared commercial/different scientific; stock in second active vs closed section |
| Admin edit/publish | Availability commands, Undo, publication guards | Strength draft kept while immediate stock commits; footer Save preserves stock; exact card outline; publish action at zero pending during publishing and uncertain attempt |

Demo captures removal card/dialog in Light, Dark, AMOLED at large Arabic text; a person reviews layout/contrast in retained captures and listens to Arabic announcements + TalkBack focus order.

Run **03** `scope=all`, `coverage=false`. **07**: `demo_checks=true`, `standard_functional=true`, `android6_checks=false`, `android6_exchange_only=false`, `android7_boundary=false`, blank `android7_retry_methods`. Selectors below: 17 Standard API 35 + 3 Demo/API on 29/35 = 23 invocations.

`retry_methods`

```text
CatalogUxUiTest#removedPreviewShowsAllAndDismissalResetsForChangedNames,CatalogUxUiTest#whatsNewEmptyActionKeepsSearchAndOtherFilters,CatalogUxUiTest#pullShowsAppliedUnchangedAndFailureWithSavedData,CatalogUxUiTest#firstRefreshRequiresConnectionAndOfflineSearchUsesSavedCatalog,CatalogUxUiTest#publicationButtonExposesFourStatesWithPendingCount,CatalogUxUiTest#quickSaveOutlinesOnlyCommittedCardWithoutMovingIt,CatalogUxUiTest#sectionSwipesSlideInBothDirectionsWithAnimationsEnabled,CatalogUxUiTest#sectionSwipesSwitchWithoutOffsetWithAnimationsDisabled,ViewModelInstrumentedTest#sameScientificNameDetailRespectsReaderStockAndBackNavigation,ViewModelInstrumentedTest#editAvailabilityHintWrapsAboveImmediateChoicesAtLargeArabicText,SnapshotRefreshInstrumentedTest#refreshCommitsFourRemovedNamesAndKeepsThemAcrossUnchangedAndFailedReads,FetchedChangesInstrumentedTest#deletingAPreviouslyChangedMedicationMovesItToRemovalsOnly,FetchedChangesInstrumentedTest#reopeningPreviouslySavedMarkersKeepsOnlyTheRemovalForTheSameMedication,CatalogUxUiTest#fullRemovalDialogClosesWhenARefreshLeavesOnlyThreeNames,CatalogUxUiTest#sectionSwipesRespectDrawerEdgeShortDragsAndSectionBoundaries,ViewModelInstrumentedTest#completedPullDoesNotLeakAcrossHomeVisitsAndButtonRefreshUsesSnackbar,ViewModelInstrumentedTest#immediateStockSaveKeepsStrengthDraftUntilFooterSave
```

`demo_retry_methods`

```text
CatalogUxUiTest#capturesRemovedCatalogAtLargeArabicTextInSelectedTheme
```

## Whole-app test review

Follows normal entry points; new methods target ordinary actions crossing save/reopen/workspace boundaries. Release/human checks keep their own gates. [Requirements](requirements.md) · [Evidence](validation.md)

| Area | Existing coverage | Added / remaining |
| --- | --- | --- |
| Launch, setup, Reader join | Offline creation/recreation, encrypted import, wrong passwords, verify/activate, compatibility retention, atomic Reader activation | **Added:** verify/discard/reselect same file; stale activation/discard preserve replacement, no network reads. Signed-build offline picker = release check |
| Home, search, details, refresh | Arabic/Latin normalization, filters/projections, Reader stock visibility, prefetch/scheduling, refresh failures | **Catalog batch:** first sync, removals, repeated pulls, swipe boundaries, immediate status feedback, same-name detail. [Catalog cases](#catalog-ux-acceptance-automation) |
| Settings, guide, About, Arabic UI | Persistence, navigation, theme/text-size variants, Arabic/Gregorian/Hijri, semantics | **Human:** TalkBack announcements/focus, contrast, large-text readability Light/Dark/AMOLED. [UI acceptance](plan.md#ordered-delivery-backlog) |
| Admin medication/taxonomy/bulk | Duplicate decisions, stock defaults, stale previews, transactional writes, Undo, reassignment | **Catalog batch:** unsaved strength change through immediate stock save, then form save. Bulk tests cover partial transitions, stale selections |
| History and leave | Pagination, deleted labels, verifier redaction, Reader denial, leave confirmation | **Added:** both repeated local times + both midnights on 25-hour date; wrong pharmacy name rejected; confirmed leave clears credentials/History/pending/section pref, keeps installation identity |
| Sharing, publishing, recovery | Two-installation offline publish/refresh, lost first pin response, conflicts, retained PIN recovery, maintenance receipts | **Added:** response lost after pinned document replaced — reopening publication acknowledges applied revision exactly once, later edits preserved. Live Telegram needs own setup/authorization |
| Backup, restore, reminders | Encrypted round trips, passphrases, output failures, interrupted restore, identity/PIN reconciliation | **Added:** snooze without export → reopen → new due date + Reader guard. Signed-candidate + restore/review combos on [backup gate](plan.md#v1--deferred-backuprestore-validation-gate--p1) |
| CSV exchange | Parsing, duplicates, row/chunk outcomes, rollback, provider export | **Added:** correct failed row in exported retry file, reimport; accepted record + History survive; retry treats diagnostic columns as metadata |
| PDF/Excel reports | Source isolation, filters/options, workbook structure, Arabic pagination, output failures | **Added:** publish after preview capture; export old preview via both provider paths; workbook values from original publication; PDF opens at A5. Print/workbook acceptance tracked separately |
| Demo isolation | Reset, backup isolation, provider report output | **Added:** leave Demo, reauthorize next workspace — old CSV result/retry exports rejected before destination changes (workspace ID enforced) |
| Protected storage/compatibility/distribution | Public fixtures, authenticated reads, storage/key failures, legacy API smoke, recovery phases | **Release:** startup/import/in-place update with signed candidate + retained signer/installation. [Signed APK gate](plan.md#rel1--first-public-apk--p1) |

### Whole-app hosted selection

On default branch: **03** `scope=all`, `coverage=false`. **07**: `demo_checks=true`, `standard_functional=true`, `android6_checks=false`, `android6_exchange_only=false`, `android7_boundary=false`, blank `android7_retry_methods`. Below: 7 Standard API 35 + 1 Demo/API 29/35. Append catalog selectors (comma-separated) for combined 24 Standard + 4 Demo/API = 32 invocations.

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

Added **20 JVM + 14 Android + 1 Python selector-contract** methods; updated 4 existing methods (enabled grouping, blue palette, exact-product CSV fixtures). Counts are declarations, not executions/passes.

- JVM: category defaults; dosage-form/custom-form grouping, alphabetical/relevance ordering, regrouping, taxonomy refresh; brand/commercial identity + exact-duplicate normalization; CSV preview/revision; legacy preference decoding; reader-guide route/title; exact 24h/midnight/noon/AM-PM/timezone/locale/DST boundaries.
- Android: filter-reset placement + query/cursor/section/grouping preservation; toolbar alignment + Publish spacing (Light/Dark/AMOLED, large RTL); centered section tabs; 20 guide headings, Welcome actions, About simplification; persisted grouping/guide navigation across recreation; guarded manual/CSV saves, stale exact-product rejection; publication ordering + pause/busy guards.
- Production changes limited to approved internal refresh-label and `HomePreferences`-decoder seams; UI/storage keys unchanged. Decoder tests use in-memory prefs (shared DataStore delegate not reset); Android settings tests restore original choices.

First hosted attempt stopped before suites/cases ran; subsequent runs passed all 18 targeted Android invocations; both JVM suites, 39 offline Python checks and API 35 keyboard case passed on `1e8f27f`. [Hosted results](validation.md#november-30-hosted-regression-batch)

Later verification ([procedures](build.md#hosted-emulator-screenshots-and-recordings)): **03** `scope=all`, `coverage=false`. **07** `demo_checks=true`, `standard_functional=true`, `android6_checks=false`, `android7_boundary=false`, `android6_exchange_only=false`, exact inputs below (14 Standard API 35 + 2 Demo/API 29/35). Does not dispatch or authorize local builds/devices.

`retry_methods`:

```text
CsvReportsInstrumentedTest#manualVariantsSaveWithoutConfirmationButExactProductsStillRequireReview,CsvReportsInstrumentedTest#csvProductVariantsCommitAsIndependentRecordsWithoutDuplicateChoices,CsvReportsInstrumentedTest#newlyIntroducedExactVariantIsRejectedAtCommitWithoutPartialMutation,RecentUiUpdatesTest#clearingFiltersPreservesHomeSectionAndGrouping,RecentUiUpdatesTest#clearFiltersLivesInsideSearchAndPreservesQueryInBothFieldVariants,RecentUiUpdatesTest#pharmacyTitleTimeAndPublishStayCenteredAndDoNotOverlapAtLargeRtlText,RecentUiUpdatesTest#sectionTitlesStayCenteredWhenSearchMatchesChange,RecentUiUpdatesTest#readerGuideIsARegularScrollablePageWithAllTwentyHeadings,RecentUiUpdatesTest#welcomeKeepsRestoreInAdminAreaAndGuideAtTheBottom,RecentUiUpdatesTest#aboutKeepsVersionAndContactWithoutRepeatingTheWordmarkTitleOrLegend,RecentUiUpdatesTest#dosageGroupingCollapsesWithoutHidingOtherFormsOrLosingSearch,ViewModelInstrumentedTest#publicationActionsPrecedeChangesAndRetainPauseAndBusyGuards,SectionThemeUiTest#retainedAccentKeysAndSectionIndicatorUseTheNewPalette,CsvReportsInstrumentedTest#duplicateChoiceUpdatesExactlyOneExistingMedication
```

`demo_retry_methods`:

```text
BottomPlacementSettingsUiTest#dosageFormGroupingPersistsAcrossRecreationAndCanBeDisabled,BottomPlacementSettingsUiTest#readerGuideOpensFromDrawerSurvivesRecreationAndBackReturnsHome
```

Current Standard allowlist: 297 methods. Full Demo: 24 invocations of 20 methods per API (2 methods × 3 themes).

## Evidence by revision and environment

[Build](build.md#hosted-emulator-screenshots-and-recordings) owns workflow inputs. [Validation](validation.md) records execution and [maps backup evidence](validation.md#backuprestore-requirement-to-evidence-audit--2026-11-22) to acceptance boundaries.

## Android 6 preview

JVM comparison: independent wire keys (incl. exact Unicode passphrase) vs both PBKDF2 implementations; Android provider reads public vectors, rejects wrong password; shared fixture KDF follows app API floor; splash assertions keep raster comparisons (API 23 screenshot cropped to measured node bounds).

Workflow 07 `android6_checks=true` (default): 13 Demo cases API 23 (11 methods) + 17 Standard cases (15 methods) across initial API 23, API 35 exchange, final API 23 exchange legs; 30 selections / 24 distinct methods; PIN case (arm → fresh-process → reboot) = 32 invocations when complete. Regular API 29/35 profiles: 342 cases / 312 methods (both enabled).

`android6_exchange_only=true`: 3 invocations of Standard backup+PIN exchange method. First API 23 regenerates prerequisite sample; API 35 peer + fresh API 23 return verify both restore directions. Workflow 03 offline checks cover exchange selector; byte mismatch stops transfer before sample reaches restore; JVM PIN check injects unavailable boot identity, observes saved failure count + one delay reset/process. [Inputs](build.md#hosted-emulator-screenshots-and-recordings)

Focused profiles: native splash/theme/Arabic text; search/duplicates; timezone city/ID; leap-day/early-date; keyboard; PDF/XLSX both flavors; Keystore/SQLCipher reopen; wrong passwords; same-API backup. Standard: active-but-unvalidated default network before reconnect; generated-password copy + warning; Arabic TLS-failure messaging. Exchange: synthetic PIN-verifier archives both directions with byte hashes, correct/wrong PIN, restored identity. PIN boundary: process absence, changed boot ID, unchanged failure count. Physical device, low-memory, visual acceptance, live Telegram remain separate. [Exact inputs](build.md#hosted-emulator-screenshots-and-recordings)

Workflow 07 `android7_boundary=true` (API 24, replaces Android 6 profiles): 7 default Standard cases — default-network callbacks, platform PIN boot count, public encrypted wire vectors, legacy splash, Gregorian date entry/picker, Arabic timezone search, certificate-trust error mapping. Retry network case only: `android7_retry_methods=ViewModelInstrumentedTest#android7ViewModelUsesDefaultNetworkCallback`. [API 24 inputs](build.md#hosted-emulator-screenshots-and-recordings)

## History and backup policy

Affected Standard API 35 batch — exact `retry_methods` with [plan](plan.md#next-hosted-selections-for-this-change) inputs:

```text
BackupRestoreInstrumentedTest#draftRoundTripRetainsPendingAndCatalogButExcludesHistoryIdentityAndAuthorization,BackupRestoreInstrumentedTest#legacyHistoryIsIgnoredAndRestoreKeepsOnlySamePharmacyLocalHistory,BackupRestoreInstrumentedTest#restoreReviewAndRepublicationRequireEachCurrentLivePin,BackupRestoreInstrumentedTest#restoreAcknowledgesAnAcceptedUncertainPinPublicationWithoutReplayingIt,BackupRestoreInstrumentedTest#restoreArchivesAnUnacceptedAttemptAndDropsItsPendingPinBeforeSeparatePublication,BackupReleaseRegressionInstrumentedTest#editDuringDestinationOpenDoesNotMixCapturedCatalogOrPendingWork,BackupReleaseRegressionInstrumentedTest#samePharmacyRestorePreservesTargetIdentityAndLocalReminderCheckpoints,BackupReleaseRegressionInstrumentedTest#differentPharmacyReplacementPreservesTargetIdentityAndResetsLocalReminders,BackupReleaseRegressionInstrumentedTest#higherRequiredAppVersionBlocksEditsAndPublicationButKeepsBackupExport,BackupReleaseRegressionInstrumentedTest#unsupportedRequiredSchemaBlocksEditsAndPublicationButKeepsBackupExport,ViewModelInstrumentedTest#restorePickerRequiresExactPharmacyAndAcknowledgmentAtLargeRtlText
```

## Pre-production risk regressions — 2026-11-27

Five added Standard Android methods: both uncertain-publication outcomes in restored archive; higher minimum app version and unsupported schema separately (backup export+restore still succeed); over-limit PDF fails before touching existing document. Fixtures: encrypted backups + offline authenticated read-back, exact pending/History diffs, upload/write counts before review and after separate publication; PDF page-cap precondition (1,000 pages) via forced-line spacing, real provider's previous bytes checked.

Run **03** `scope=all`, `coverage=false`, then **07** on default branch with `android6_checks=false`, `demo_checks=false`, `standard_functional=true` (4 storage + 1 report method, API 35). Earlier Home/branding retry separately selectable below.

```text
BackupRestoreInstrumentedTest#restoreAcknowledgesAnAcceptedUncertainPinPublicationWithoutReplayingIt,BackupRestoreInstrumentedTest#restoreArchivesAnUnacceptedAttemptAndDropsItsPendingPinBeforeSeparatePublication,BackupReleaseRegressionInstrumentedTest#higherRequiredAppVersionBlocksEditsAndPublicationButKeepsBackupExport,BackupReleaseRegressionInstrumentedTest#unsupportedRequiredSchemaBlocksEditsAndPublicationButKeepsBackupExport,ReportExportsInstrumentedTest#pdfOverPageCapLeavesTheUserSelectedDestinationUntouched
```

Separate [installed-update rehearsal](release.md#installed-update-rehearsal) needs eligible release artifact pair + owned emulator.

## Repository, Home and branding regressions — 2026-11-27

One JVM method: search-index rebind after stock-only edit updates Reader results, section markers, stock sort. Three offline Python methods: git-ignore backups, redacted rejection after force-add, full vs source-only public fixture contract. Four existing Android methods now check: query/cursor restoration through recreation; default+saved accent mappings with rendered tabs/artwork; PDF+Excel stock palettes; both generated logo drawables. Selectors/counts unchanged.

**03** `scope=all`, `coverage=false`. **07**: `android6_checks=false`, `demo_checks=true`, `standard_functional=true` (Demo methods APIs 29+35; Standard API 35).

`demo_retry_methods`

```text
HomeUiTest#searchIsReachableDoesNotAutofocusAndClearRestoresBrowsing,LaunchSplashUiTest#readyDestinationTakesOverDuringSplashWithCurrentAnimationSetting
```

`retry_methods`

```text
SectionThemeUiTest#retainedAccentKeysAndSectionIndicatorUseTheNewPalette,ReportExportsInstrumentedTest#sectionColumnsRetainDistinctStatusesColorsAndUniqueHeaders,LaunchSplashUiTest#readyDestinationTakesOverDuringSplashWithCurrentAnimationSetting
```

Illustration palette retry passed Standard API 35 at `f08bebb` (`demo_checks=false`, `standard_functional=true`, blank `demo_retry_methods`). [Hosted evidence](validation.md#repository-home-and-branding-follow-up--2026-11-27)

## Focused Android follow-up — 2026-11-27

API 35 Standard +11 methods: partial CSV provider failure; active IME at 2× RTL text; stale selection; restore/live PIN; cross-operation maintenance receipt rejection; real report picker/PDF/XLSX output. Demo+Standard splash: separate cold/warm recordings at disabled/normal animation scales.

Reader lifecycle: real WorkManager + offline transport; runner verifies network/power prerequisites, records attempt/killed PID/boot IDs, allows 5–7 min retry interval. Workflow 08 with blank `expected_certificate_sha256` checks release manifest, runtime notices, startup. [Results](validation.md#focused-android-follow-up--2026-11-27)

## Reader refresh scheduling — 2026-11-25

- **12 JVM coordinator cases** (in-memory prefs, fake scheduling/transport): deadlines, coordinator reboot, offline/unvalidated network, retry, persisted 429, coalescing, missing pin/revoked credentials, lost eligibility, required updates. Cached 429 leaves last-request time alone; successful check supersedes pending retry.
- **3 JVM transport + 2 presentation**: rejected admission/cached cooldown send zero requests; only newer verified check clears foreground error (pharmacy-scoped).
- **3 Python manifest + 1 Android**: packaged permission policy; verified snapshot committed between browse sessions; markers persist next two sessions. [Evidence](validation.md#focused-android-follow-up--2026-11-27)

## Report accordion, advanced export and fixed A5 — 2026-11-25

2 new JVM methods: custom field ordering with both availability levels; three opening summary groups. Existing JVM: serialization of new choices; stale capture on presentation-option change. 5 new Android methods: accordion forward/backward through Preview, shared step-header disclosure, reorder/reset with busy controls, ordered workbook headers/status values, expiry sort both directions (undated last). Updated assertions: A5 PDF dimensions/opening margins, A5 XLSX print settings, advanced-preference preservation, blue theme name, Telegram progress heading vs disabled action distinction.

Scoped workflow 07 selectors (report batch + Arabic PDF continuation):

```text
ReportExportsInstrumentedTest#workbookHasSummaryFilterableRowsRtlFrozenHeadersAndPrintSettings,ReportExportsInstrumentedTest#workbookPreservesCustomOrderWithOverallAndSectionStatusesTogether,ReportExportsInstrumentedTest#expirySortChangesDirectionAndKeepsUndatedLastAndScientificTiesStable,ReportExportsInstrumentedTest#pdfPaperOrientationAndDensityOptionsRemainRenderable,ReportPreferencesInstrumentedTest#everyPresentationOptionAndHintTogglePersistForANewReader,ReportPreferencesInstrumentedTest#invalidScientificFieldSelectionRejectsWithoutOverwritingSavedDefaults,ReportControlsUiTest#layoutChoicesChangeOnlyPresentationAndBusyStateDisablesEdits,ReportControlsUiTest#combinedAvailabilityAndFieldReorderingRespectRequiredFieldsAndBusyState,ReportControlsUiTest#sharedStepHeaderDisclosesProgressWithoutChangingTheCurrentStep,ViewModelInstrumentedTest#reportAccordionRevealsOnlyTheCurrentStepActions,ViewModelInstrumentedTest#adminChecklistOpensSetupGuideAndBackReturnsToTools,SectionThemeUiTest#retainedAccentKeysAndSectionIndicatorUseTheNewPalette,CsvReportsInstrumentedTest#arabicPdfRendersMultiplePagesAndHasNoBlankContinuationPages
```

PDF checks cover dimensions, opening content, margin placement. Exact font-size appearance, Arabic shaping, printed pagination need visual review.

## Focused risk regressions — 2026-11-25

1 JVM method: authorization lost after picker queues report writer. 4 Standard Android: concurrent edit after backup capture; authorization revoked during upload + explicit retry; restore-picker result/cancellation at large RTL text (system contract controlled via activity result registry); splash handoff (static handoff with hosted animations disabled; pulse checked at normal speed, animations enabled). Native launch appearance separate.

Workflow 07 `demo_checks=false`, `standard_functional=true`, exact `retry_methods` on default branch:

```text
BackupReleaseRegressionInstrumentedTest#editDuringDestinationOpenDoesNotMixCapturedCatalogOrPendingWork,PharmacySharingInstrumentedTest#authorizationLostDuringUploadRetainsAttemptAndRetryWritesOnce,ViewModelInstrumentedTest#restorePickerRequiresExactPharmacyAndAcknowledgmentAtLargeRtlText,LaunchSplashUiTest#readyDestinationTakesOverDuringSplashWithCurrentAnimationSetting
```

## Admin tools, accents and section switching — 2026-11-25

4 Standard Android methods: admin hub actions by role/state (Reader/shared/maintenance/update/restore), checklist setup destination + Back; accent key compatibility, rendered fill/underline (Copper/Cobalt values, Green/Rose luminance); Add/search bounds first frame + after idle, both bar placements. Visual motion, keyboard during section switching, human color-vision acceptance separate.

Workflow 07 `demo_checks=false`, `standard_functional=true`, exact `retry_methods`:

```text
HomeBarPlacementUiTest#sectionSwitchKeepsAdminAddAndSearchBoundsStableInBothPlacements,SectionThemeUiTest#retainedAccentKeysAndSectionIndicatorUseTheNewPalette,ViewModelInstrumentedTest#adminHubKeepsOneLeaveActionAndShowsOnlyToolsPermittedByState,ViewModelInstrumentedTest#adminChecklistOpensSetupGuideAndBackReturnsToTools
```

## Hosted completion batch — 2026-11-24

Added 1 JVM merge case + 12 Android backup/restore, maintenance, database lease/reset cases. BackupScreen follow-up: Reader access, Unicode, busy export. Historical workflow 07 selection: 223 Standard methods + 16 Demo invocations/API. Workflow 16 counts semantic scenarios separately from phase invocations. [Executed evidence](validation.md#hosted-completion-batch--2026-11-24)

## Production-readiness test extension — 2026-11-24

At `25c7ee2`: **35 JVM methods** (Home projection, refresh ownership, snapshot-read safety, merge) + **11 Android methods** (adaptive grid thresholds, card/badge states, overflow at larger text). Authoring counts; [dated checkpoint](validation.md#hosted-completion-batch--2026-11-24) records execution separately.

## Report and hint test batch — 2026-11-23

At `ddf0350`: **39 JVM + 23 Android methods** (report selection/snapshot guards, PDF/workbook output, writer/provider failures, Home hints/preferences). Report writer gained cleanup fix preserving original exception. [Original failures and retries](validation.md#user-run-report-workflows--2026-11-23)

## Earlier domain/demo authored batch — 2026-11-23

Added **47 JVM + 7 Android methods**: three-state availability contract, Demo isolation/exchange, real report output, PIN replacement/recovery. Standard HTTP coverage and Demo pre-connection refusal remain flavor-specific.

<a id="recoveryresource-extension"></a>

<a id="current-executed-jvm-coverage--2026-11-23"></a>
<a id="warning-fix-follow-up--hosted-results"></a>

## Earlier hosted coverage and retries — 2026-11-23

JVM coverage, flavor skips, Android compilation at `b49eb35`, and subsequent warning/Home fixture/CSV retry results recorded by revision in [validation](validation.md#current-hosted-result-and-warning-review--2026-11-23). JVM coverage does not establish Android execution.

## Recovery evidence

[Backup/restore audit](validation.md#backuprestore-requirement-to-evidence-audit--2026-11-22) for open boundaries; [hosted checkpoint](validation.md#hosted-completion-batch--2026-11-24) for later maintenance/resource results. SIGKILL, controlled heap pressure, OS low-memory termination and power loss are distinct.

## Resume protocol

Complete the authorized fixture batch before running it. Bind device work to the authorized serial; verify package/signer/install/run ownership before mutation or delayed cleanup. Retry exact incomplete/invalidated methods. Retain source/artifact/device provenance and original failure evidence. [Repository rules](../AGENTS.md) · [Commands](build.md) · [Credentials/effects](operations.md#verification-tools)

## Limits

Keep authored methods, selected invocations, observed passes, skips and coverage distinct. Use per-case evidence for Android results; distinguish user reports from independent verification. [Open gates/deferred execution](plan.md#baseline-and-current-stop)
