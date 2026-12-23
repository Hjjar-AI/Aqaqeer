"""Selected offline checks on an ephemeral GitHub-hosted emulator only."""

import argparse
import hashlib
import json
import os
from pathlib import Path
import re
import shlex
import subprocess
import time
import uuid

from android_config import build_tools
from emulator_compat import legacy_process_ids, legacy_single_owner


ROOT = Path(__file__).resolve().parents[2]
OUTPUT = ROOT / 'ci-output/emulator'
SERIAL = 'emulator-5554'
PACKAGE = 'com.aqaqeer.app.demo.debug'
READER_NETWORK_CASE = 'ReaderWorkManagerInstrumentedTest#dueReaderWorkerWaitsForNetworkThenCommitsAndSchedulesNextCheck'
READER_RETRY_CASE = 'ReaderWorkManagerInstrumentedTest#verifiedWorkerCheckClearsVisibleForegroundErrorForSamePharmacy'
READER_LIFECYCLE_CASES = {
    'ReaderWorkManagerInstrumentedTest#interruptedReaderAttemptSurvivesProcessDeathWithoutImmediateDuplicate': 'kill',
    'ReaderWorkManagerInstrumentedTest#pendingReaderWorkResumesAfterEmulatorReboot': 'reboot',
}
ANIMATED_SPLASH_CASE = 'LaunchSplashUiTest#readyDestinationTakesOverDuringSplashWithNormalAnimationScale'
SPLASH_CASES = {ANIMATED_SPLASH_CASE, 'LaunchSplashUiTest#readyDestinationTakesOverDuringSplashWithCurrentAnimationSetting'}
ANIMATION_SETTINGS = ('window_animation_scale', 'transition_animation_scale', 'animator_duration_scale')
CATALOG_UX_VISUAL_CASE = 'CatalogUxUiTest#capturesRemovedCatalogAtLargeArabicTextInSelectedTheme'
CATALOG_UX_SWIPE_SCALES = {
    'CatalogUxUiTest#sectionSwipesSlideInBothDirectionsWithAnimationsEnabled': '1.0',
    'CatalogUxUiTest#sectionSwipesSwitchWithoutOffsetWithAnimationsDisabled': '0.0',
}
KEYBOARD_CASES = {
    'HomeBarPlacementUiTest#keyboardHidesBottomSectionsAndDismissalRestoresSelectionAndQuery',
    'HomeBarPlacementUiTest#switchingTopSectionsWithKeyboardOpenPreservesQueryAndCursorAtLargeRtlText',
}
DEMO_CASES = (
    ('demo-HomeUiTest-searchIsReachableDoesNotAutofocusAndClearRestoresBrowsing', 'HomeUiTest#searchIsReachableDoesNotAutofocusAndClearRestoresBrowsing', False),
    ('demo-HomeUiTest-adminFilterSheetOffersOnlyThreeStatesAndAppliesOrWithinStatuses', 'HomeUiTest#adminFilterSheetOffersOnlyThreeStatesAndAppliesOrWithinStatuses', False),
    ('demo-HomeUiTest-savedSortLayoutAndNamesSurviveRecreationAndNewPreferenceReader', 'HomeUiTest#savedSortLayoutAndNamesSurviveRecreationAndNewPreferenceReader', False),
    ('demo-ReadOnlyUiTest-settingsAboutAndEmailAreReachableWithoutSendingMail', 'ReadOnlyUiTest#settingsAboutAndEmailAreReachableWithoutSendingMail', False),
    ('demo-ReadOnlyUiTest-themeAndAboutRouteSurviveActivityRecreation', 'ReadOnlyUiTest#themeAndAboutRouteSurviveActivityRecreation', False),
    ('demo-DemoParityInstrumentedTest-demoBackupRestoreDoesNotAuthorizeOrMutateInstalledCatalog', 'DemoParityInstrumentedTest#demoBackupRestoreDoesNotAuthorizeOrMutateInstalledCatalog', False),
    ('demo-pdf-reports', 'DemoParityInstrumentedTest#demoPdfExportsAllPresetsThroughRealProviderWithRenderableA5Pages', False),
    ('demo-excel-reports', 'DemoParityInstrumentedTest#demoExcelExportsEveryCapturedMedicationAndSummaryThroughRealProvider', False),
    ('demo-stale-csv-results', 'DemoParityInstrumentedTest#leavingDemoInvalidatesCsvResultsForTheNextWorkspace', False),
    ('other-section-settings', 'BottomPlacementSettingsUiTest#otherSectionHintsSwitchPersistsAcrossRecreationAndCanBeDisabled', False),
    ('read-only-details', 'ReadOnlyUiTest#medicationDetailsRemainReadOnlyAndNavigateBack', True),
    ('light-large-arabic', 'CiPresentationUiTest#arabicLargeTextThemeAndRecreationRemainUsable', True),
    ('dark-large-arabic', 'CiPresentationUiTest#arabicLargeTextThemeAndRecreationRemainUsable', True),
    ('amoled-large-arabic', 'CiPresentationUiTest#arabicLargeTextThemeAndRecreationRemainUsable', True),
    ('light-catalog-ux', CATALOG_UX_VISUAL_CASE, True),
    ('dark-catalog-ux', CATALOG_UX_VISUAL_CASE, True),
    ('amoled-catalog-ux', CATALOG_UX_VISUAL_CASE, True),
    ('public-vectors', 'EnvelopeInstrumentedTest#androidProviderReadsAllPublicVectorsIncludingExactUnicodePassphrase', False),
    ('authentication-rejection', 'EnvelopeInstrumentedTest#androidAuthenticationFailureLeavesNoStagingFileOrPayload', False),
    ('bottom-layout-settings', 'BottomPlacementSettingsUiTest#independentSwitchesPersistAcrossActivityRecreationAndNewPreferenceReader', True),
    ('demo-LaunchSplashUiTest-readyDestinationTakesOverDuringSplashWithCurrentAnimationSetting', 'LaunchSplashUiTest#readyDestinationTakesOverDuringSplashWithCurrentAnimationSetting', False),
    ('demo-LaunchSplashUiTest-readyDestinationTakesOverDuringSplashWithNormalAnimationScale', 'LaunchSplashUiTest#readyDestinationTakesOverDuringSplashWithNormalAnimationScale', False),
    ('demo-grouping-settings', 'BottomPlacementSettingsUiTest#dosageFormGroupingPersistsAcrossRecreationAndCanBeDisabled', False),
    ('demo-reader-guide', 'BottomPlacementSettingsUiTest#readerGuideOpensFromDrawerSurvivesRecreationAndBackReturnsHome', False),
)

STANDARD_CASES = (
    ('standard-CsvReportsInstrumentedTest-interruptedProviderReadLeavesCatalogUntouchedAndRetryCreatesEachRowOnce', 'CsvReportsInstrumentedTest#interruptedProviderReadLeavesCatalogUntouchedAndRetryCreatesEachRowOnce', False),
    ('standard-csv-corrected-retry', 'CsvReportsInstrumentedTest#correctedRetryDocumentImportsOnlyThePreviouslyFailedRow', False),
    ('Release-HomeGridRegressionUiTest-twoColumnsStartAt320DpIncludingPagePaddingAndGap', 'HomeGridRegressionUiTest#twoColumnsStartAt320DpIncludingPagePaddingAndGap', False),
    ('Release-HomeGridRegressionUiTest-largerFontsRaiseTheTwoColumnBoundary', 'HomeGridRegressionUiTest#largerFontsRaiseTheTwoColumnBoundary', False),
    ('Release-HomeGridRegressionUiTest-smallerFontsDoNotReduceTheMinimumCardWidth', 'HomeGridRegressionUiTest#smallerFontsDoNotReduceTheMinimumCardWidth', False),
    ('Release-HomeGridRegressionUiTest-preferenceDisablesColumnsAndRestoresAdaptiveLayoutWithoutLosingItemState', 'HomeGridRegressionUiTest#preferenceDisablesColumnsAndRestoresAdaptiveLayoutWithoutLosingItemState', False),
    ('Release-HomeGridRegressionUiTest-fullSpanNoticeKeepsItsWidthWhenAdaptiveGridAddsAThirdColumn', 'HomeGridRegressionUiTest#fullSpanNoticeKeepsItsWidthWhenAdaptiveGridAddsAThirdColumn', False),
    ('Release-HomeGridRegressionUiTest-stableMedicationKeysPreserveRememberedStateAfterReordering', 'HomeGridRegressionUiTest#stableMedicationKeysPreserveRememberedStateAfterReordering', False),
    ('Release-MedicationBadgeRegressionUiTest-readOnlyBadgeHasWrittenMeaningWithoutButtonOrClickSemantics', 'MedicationBadgeRegressionUiTest#readOnlyBadgeHasWrittenMeaningWithoutButtonOrClickSemantics', False),
    ('Release-MedicationBadgeRegressionUiTest-editableBadgeHasMinimumTouchTargetAndInvokesExactlyOneAction', 'MedicationBadgeRegressionUiTest#editableBadgeHasMinimumTouchTargetAndInvokesExactlyOneAction', False),
    ('Release-MedicationBadgeRegressionUiTest-savingAndDisabledBadgeRemoveEditActionAndRetainGeometry', 'MedicationBadgeRegressionUiTest#savingAndDisabledBadgeRemoveEditActionAndRetainGeometry', False),
    ('Release-MedicationBadgeRegressionUiTest-expiryBadgeIsReadOnlyAndUpdatesAtTheMedicationBoundary', 'MedicationBadgeRegressionUiTest#expiryBadgeIsReadOnlyAndUpdatesAtTheMedicationBoundary', False),
    ('Release-MedicationBadgeRegressionUiTest-narrowRtlCardsKeepDoseAndBothBadgesReachableInBothLayoutsAndThemes', 'MedicationBadgeRegressionUiTest#narrowRtlCardsKeepDoseAndBothBadgesReachableInBothLayoutsAndThemes', False),
    ('Reports-ReportExportsInstrumented-manySectionColumnsAndLongHeadingsKeepFullScopeInSummary', 'ReportExportsInstrumentedTest#manySectionColumnsAndLongHeadingsKeepFullScopeInSummary', False),
    ('Reports-ReportExportsInstrumented-publishedAndLocalSourcesNeverFallbackAndRejectForeignSelections', 'ReportExportsInstrumentedTest#publishedAndLocalSourcesNeverFallbackAndRejectForeignSelections', False),
    ('Reports-ReportExportsInstrumented-filteredSnapshotDrivesBothFormatsWithoutChangingCatalogOrPendingWork', 'ReportExportsInstrumentedTest#filteredSnapshotDrivesBothFormatsWithoutChangingCatalogOrPendingWork', False),
    ('standard-report-preview-after-publish', 'ReportExportsInstrumentedTest#exportFromAnOpenPreviewKeepsItsPublishedDataAfterTheNextPublish', False),
    ('Reports-ReportExportsInstrumented-workbookHasSummaryFilterableRowsRtlFrozenHeadersAndPrintSettings', 'ReportExportsInstrumentedTest#workbookHasSummaryFilterableRowsRtlFrozenHeadersAndPrintSettings', False),
    ('Reports-ReportExportsInstrumented-workbookPreservesCustomOrderWithOverallAndSectionStatusesTogether', 'ReportExportsInstrumentedTest#workbookPreservesCustomOrderWithOverallAndSectionStatusesTogether', False),
    ('Reports-ReportExportsInstrumented-expirySortChangesDirectionAndKeepsUndatedLastAndScientificTiesStable', 'ReportExportsInstrumentedTest#expirySortChangesDirectionAndKeepsUndatedLastAndScientificTiesStable', False),
    ('Reports-ReportExportsInstrumented-workbookContainsOnlySelectedFieldsAndPreservesFormulaLikeText', 'ReportExportsInstrumentedTest#workbookContainsOnlySelectedFieldsAndPreservesFormulaLikeText', False),
    ('Reports-ReportExportsInstrumented-longNotesPreserveEveryCharacterAcrossIdentifiedContinuationRows', 'ReportExportsInstrumentedTest#longNotesPreserveEveryCharacterAcrossIdentifiedContinuationRows', False),
    ('Reports-ReportExportsInstrumented-longScientificIdentityUsesExplicitMedicationReferencesWithoutTruncation', 'ReportExportsInstrumentedTest#longScientificIdentityUsesExplicitMedicationReferencesWithoutTruncation', False),
    ('Reports-ReportExportsInstrumented-sectionColumnsRetainDistinctStatusesColorsAndUniqueHeaders', 'ReportExportsInstrumentedTest#sectionColumnsRetainDistinctStatusesColorsAndUniqueHeaders', False),
    ('Reports-ReportExportsInstrumented-categoryGroupingPreservesOrdinaryRowsAndAlternatingStyles', 'ReportExportsInstrumentedTest#categoryGroupingPreservesOrdinaryRowsAndAlternatingStyles', False),
    ('Reports-ReportExportsInstrumented-emptyWorkbookHasAValidFilterTableAndZeroCount', 'ReportExportsInstrumentedTest#emptyWorkbookHasAValidFilterTableAndZeroCount', False),
    ('Reports-ReportExportsInstrumented-writerLeavesDestinationOpenAndPropagatesWriteFailures', 'ReportExportsInstrumentedTest#writerLeavesDestinationOpenAndPropagatesWriteFailures', False),
    ('Reports-ReportExportsInstrumented-cancelledWriterStopsBeforeSuccessAndNeverClosesProvider', 'ReportExportsInstrumentedTest#cancelledWriterStopsBeforeSuccessAndNeverClosesProvider', False),
    ('Reports-ReportExportsInstrumented-pdfPaperOrientationAndDensityOptionsRemainRenderable', 'ReportExportsInstrumentedTest#pdfPaperOrientationAndDensityOptionsRemainRenderable', False),
    ('Reports-ReportExportsInstrumented-compactPdfUsesNoMorePagesThanComfortableForTheSameRecords', 'ReportExportsInstrumentedTest#compactPdfUsesNoMorePagesThanComfortableForTheSameRecords', False),
    ('Reports-ReportExportsInstrumented-pdfOverPageCapLeavesTheUserSelectedDestinationUntouched', 'ReportExportsInstrumentedTest#pdfOverPageCapLeavesTheUserSelectedDestinationUntouched', False),
    ('Reports-ReportExportsInstrumented-cancelledPdfRenderingPropagatesBeforeAnyDestinationIsOpened', 'ReportExportsInstrumentedTest#cancelledPdfRenderingPropagatesBeforeAnyDestinationIsOpened', False),
    ('Reports-ReportPreferencesInstrumented-everyPresentationOptionAndHintTogglePersistForANewReader', 'ReportPreferencesInstrumentedTest#everyPresentationOptionAndHintTogglePersistForANewReader', False),
    ('Reports-ReportPreferencesInstrumented-invalidScientificFieldSelectionRejectsWithoutOverwritingSavedDefaults', 'ReportPreferencesInstrumentedTest#invalidScientificFieldSelectionRejectsWithoutOverwritingSavedDefaults', False),
    ('Reports-ReportControlsUi-requiredScientificIdentityAndOptionalNotesRemainUsableAtLargeArabicText', 'ReportControlsUiTest#requiredScientificIdentityAndOptionalNotesRemainUsableAtLargeArabicText', False),
    ('Reports-ReportControlsUi-layoutChoicesChangeOnlyPresentationAndBusyStateDisablesEdits', 'ReportControlsUiTest#layoutChoicesChangeOnlyPresentationAndBusyStateDisablesEdits', False),
    ('Reports-ReportControlsUi-combinedAvailabilityAndFieldReorderingRespectRequiredFieldsAndBusyState', 'ReportControlsUiTest#combinedAvailabilityAndFieldReorderingRespectRequiredFieldsAndBusyState', False),
    ('Reports-ReportControlsUi-medicationPickerSearchSelectAllAndClearRetainExplicitSelectionMeaning', 'ReportControlsUiTest#medicationPickerSearchSelectAllAndClearRetainExplicitSelectionMeaning', False),
    ('Reports-HomeFixtureUi-narrowRtlRowsAllowLongCategoriesAndSectionChangeRemovesOutTip', 'HomeFixtureUiTest#narrowRtlRowsAllowLongCategoriesAndSectionChangeRemovesOutTip', False),
    ('Reports-HomeFixtureUi-hintsDefaultOffAndToggleAsPlainTextInBothCardLayouts', 'HomeFixtureUiTest#hintsDefaultOffAndToggleAsPlainTextInBothCardLayouts', False),
    ('Reports-HomeFixtureUi-expiryRecomputesAtPharmacyMidnightWithoutChangingAvailability', 'HomeFixtureUiTest#expiryRecomputesAtPharmacyMidnightWithoutChangingAvailability', False),
    ('Reports-HomeFixtureUi-futureCompatibilityNoticeKeepsCachedMedicationAndBrowsingAvailable', 'HomeFixtureUiTest#futureCompatibilityNoticeKeepsCachedMedicationAndBrowsingAvailable', False),
    ('CsvReports-contentProviderImportCommitsValidRowsAndRetainsFailedRowResults', 'CsvReportsInstrumentedTest#contentProviderImportCommitsValidRowsAndRetainsFailedRowResults', False),
    ('CsvReports-staleUpdateRollsBackAndTaxonomyRequiresExplicitConsent', 'CsvReportsInstrumentedTest#staleUpdateRollsBackAndTaxonomyRequiresExplicitConsent', False),
    ('CsvReports-cancellationAfterChunkCallbackRetainsAllCommittedRows', 'CsvReportsInstrumentedTest#cancellationAfterChunkCallbackRetainsAllCommittedRows', False),
    ('CsvReports-reportsDefaultToPublishedAndOutIncludesMissingAvailability', 'CsvReportsInstrumentedTest#reportsDefaultToPublishedAndOutIncludesMissingAvailability', False),
    ('CsvReports-draftsRequireOptInAndExpiryPresetExcludesExpired', 'CsvReportsInstrumentedTest#draftsRequireOptInAndExpiryPresetExcludesExpired', False),
    ('CsvReports-arabicPdfRendersMultiplePagesAndHasNoBlankContinuationPages', 'CsvReportsInstrumentedTest#arabicPdfRendersMultiplePagesAndHasNoBlankContinuationPages', False),
    ('CsvReports-authorizationLossBlocksExternalOutputAndImportBeforeFileAccess', 'CsvReportsInstrumentedTest#authorizationLossBlocksExternalOutputAndImportBeforeFileAccess', False),
    ('CsvReports-fiftyOneRowsReportCommittedChunksInOrder', 'CsvReportsInstrumentedTest#fiftyOneRowsReportCommittedChunksInOrder', False),
    ('CsvReports-cancellationAfterFirstFiftyRowsDoesNotStartSecondChunk', 'CsvReportsInstrumentedTest#cancellationAfterFirstFiftyRowsDoesNotStartSecondChunk', False),
    ('CsvReports-failedStorageWriteRollsBackWholeChunkAndReportsNoSuccesses', 'CsvReportsInstrumentedTest#failedStorageWriteRollsBackWholeChunkAndReportsNoSuccesses', False),
    ('CsvReports-semicolonSectionAliasImportPersistsExplicitAndDefaultStatuses', 'CsvReportsInstrumentedTest#semicolonSectionAliasImportPersistsExplicitAndDefaultStatuses', False),
    ('CsvReports-duplicateChoiceUpdatesExactlyOneExistingMedication', 'CsvReportsInstrumentedTest#duplicateChoiceUpdatesExactlyOneExistingMedication', False),
    ('CsvReports-staleAvailabilityFailsImportWithoutChangingMedicationFields', 'CsvReportsInstrumentedTest#staleAvailabilityFailsImportWithoutChangingMedicationFields', False),
    ('CsvReports-allSectionShortagesIncludeMissingAvailabilityButExcludeInactiveOnly', 'CsvReportsInstrumentedTest#allSectionShortagesIncludeMissingAvailabilityButExcludeInactiveOnly', False),
    ('CsvReports-emptyA5ReportStillProducesRenderablePage', 'CsvReportsInstrumentedTest#emptyA5ReportStillProducesRenderablePage', False),
    ('BulkMedicationRegression-statusAndFormCommitTogetherAndUndoRestoresBoth', 'BulkMedicationRegressionInstrumentedTest#statusAndFormCommitTogetherAndUndoRestoresBoth', False),
    ('BulkMedicationRegression-unchangedRequestedValuesCreateNoReceiptHistoryOrPending', 'BulkMedicationRegressionInstrumentedTest#unchangedRequestedValuesCreateNoReceiptHistoryOrPending', False),
    ('BulkMedicationRegression-staleSelectedFieldRollsBackEveryMedication', 'BulkMedicationRegressionInstrumentedTest#staleSelectedFieldRollsBackEveryMedication', False),
    ('BulkMedicationRegression-changedUncheckedFieldDoesNotRejectOrOverwriteStatusEdit', 'BulkMedicationRegressionInstrumentedTest#changedUncheckedFieldDoesNotRejectOrOverwriteStatusEdit', False),
    ('BulkMedicationRegression-deletedSelectedTargetCannotResurrectDuringBulkEdit', 'BulkMedicationRegressionInstrumentedTest#deletedSelectedTargetCannotResurrectDuringBulkEdit', False),
    ('BulkMedicationRegression-undoRejectsStaleSelectedFieldAtomically', 'BulkMedicationRegressionInstrumentedTest#undoRejectsStaleSelectedFieldAtomically', False),
    ('BulkMedicationRegression-undoPreservesConcurrentUncheckedFields', 'BulkMedicationRegressionInstrumentedTest#undoPreservesConcurrentUncheckedFields', False),
    ('BulkMedicationRegression-undoRestoresMissingPairAsAbsenceWithOutFallback', 'BulkMedicationRegressionInstrumentedTest#undoRestoresMissingPairAsAbsenceWithOutFallback', False),
    ('BulkMedicationRegression-wrongPharmacyRejectsBeforeAnyMutation', 'BulkMedicationRegressionInstrumentedTest#wrongPharmacyRejectsBeforeAnyMutation', False),
    ('BulkMedicationRegression-expectedKeysMustExactlyMatchSelectedIds', 'BulkMedicationRegressionInstrumentedTest#expectedKeysMustExactlyMatchSelectedIds', False),
    ('BulkMedicationRegression-staleRequiredExistingEditorDoesNotRecreateDeletedMedication', 'BulkMedicationRegressionInstrumentedTest#staleRequiredExistingEditorDoesNotRecreateDeletedMedication', False),
    ('BulkMedicationRegression-samePinInDifferentDigitScriptRejectsWithoutPendingWork', 'BulkMedicationRegressionInstrumentedTest#samePinInDifferentDigitScriptRejectsWithoutPendingWork', False),
    ('BulkMedicationRegression-fourDigitPinChangeCreatesBoundOperationAndWipesInputs', 'BulkMedicationRegressionInstrumentedTest#fourDigitPinChangeCreatesBoundOperationAndWipesInputs', False),
    ('BulkMedicationRegression-historyTypeFilterSeparatesAvailabilityFromMedication', 'BulkMedicationRegressionInstrumentedTest#historyTypeFilterSeparatesAvailabilityFromMedication', False),
    ('BulkMedicationRegression-taxonomyReassignmentPreservesUntouchedAvailabilityAndMedication', 'BulkMedicationRegressionInstrumentedTest#taxonomyReassignmentPreservesUntouchedAvailabilityAndMedication', False),
    ('Review-SnapshotRefresh-branchesWrongParentsAndRegressionAreRetainedWithoutReplacingTheBase', 'SnapshotRefreshInstrumentedTest#branchesWrongParentsAndRegressionAreRetainedWithoutReplacingTheBase', False),
    ('Review-SnapshotRefresh-cleanReaderCatchesUpAcrossGapAndContinuesWithNextPublication', 'SnapshotRefreshInstrumentedTest#cleanReaderCatchesUpAcrossGapAndContinuesWithNextPublication', False),
    ('Review-SnapshotRefresh-gapWithReusedPublicationIdNeverFastForwards', 'SnapshotRefreshInstrumentedTest#gapWithReusedPublicationIdNeverFastForwards', False),
    ('Review-SnapshotRefresh-gapWithPendingEditsRetainsTheOriginalBaseAndLocalWork', 'SnapshotRefreshInstrumentedTest#gapWithPendingEditsRetainsTheOriginalBaseAndLocalWork', False),
    ('Review-SnapshotRefresh-attemptCreatedDuringDownloadBlocksGapCatchUpTransactionally', 'SnapshotRefreshInstrumentedTest#attemptCreatedDuringDownloadBlocksGapCatchUpTransactionally', False),
    ('Review-SnapshotRefresh-divergentVisibleCatalogWithoutPendingWorkCannotUseGapCatchUp', 'SnapshotRefreshInstrumentedTest#divergentVisibleCatalogWithoutPendingWorkCannotUseGapCatchUp', False),
    ('Review-AdminHistory-missingDeletionTargetsReturnSpecificErrorsWithoutCreatingAnyWork', 'AdminHistoryInstrumentedTest#missingDeletionTargetsReturnSpecificErrorsWithoutCreatingAnyWork', False),
    ('Review-PinRecovery-missingPinWithNoPendingEditsRequiresReviewThenPublishesAndPinsNextRevision', 'PinRecoveryInstrumentedTest#missingPinWithNoPendingEditsRequiresReviewThenPublishesAndPinsNextRevision', False),
    ('Review-PinRecovery-unrelatedPinRecoveryPublishesReviewedPendingEditsAndAcknowledgesOnlyAfterReadback', 'PinRecoveryInstrumentedTest#unrelatedPinRecoveryPublishesReviewedPendingEditsAndAcknowledgesOnlyAfterReadback', False),
    ('Review-PinRecovery-changedPinInvalidatesEarlierRecoveryConfirmationWithoutUploading', 'PinRecoveryInstrumentedTest#changedPinInvalidatesEarlierRecoveryConfirmationWithoutUploading', False),
    ('Review-PinRecovery-pinChangedDuringUploadBlocksMutationAndRetainsDurableAttempt', 'PinRecoveryInstrumentedTest#pinChangedDuringUploadBlocksMutationAndRetainsDurableAttempt', False),
    ('Review-PinRecovery-networkCredentialsAndDamagedPayloadNeverEnableForcedRecovery', 'PinRecoveryInstrumentedTest#networkCredentialsAndDamagedPayloadNeverEnableForcedRecovery', False),
    ('Review-PinRecovery-lostPinResponseIsAcknowledgedAfterRecreationWithoutAnotherUpload', 'PinRecoveryInstrumentedTest#lostPinResponseIsAcknowledgedAfterRecreationWithoutAnotherUpload', False),
    ('Review-PinRecovery-hiddenWriteStartedAttemptNeedsSeparateReconciliationBeforeReplacement', 'PinRecoveryInstrumentedTest#hiddenWriteStartedAttemptNeedsSeparateReconciliationBeforeReplacement', False),
    ('Review-PinRecovery-validLiveSnapshotRefusesForcedRepublication', 'PinRecoveryInstrumentedTest#validLiveSnapshotRefusesForcedRepublication', False),
    ('Review-PinRecovery-multipleStoredAttemptsBlockBeforeNetworkAndPreserveBothCandidates', 'PinRecoveryInstrumentedTest#multipleStoredAttemptsBlockBeforeNetworkAndPreserveBothCandidates', False),
    ('Review-HomeBarPlacement-bothBarsDefaultToBottomWithSectionsBottommost', 'HomeBarPlacementUiTest#bothBarsDefaultToBottomWithSectionsBottommost', False),
    ('Review-HomeBarPlacement-sectionsCanBeBottomWhileSearchStaysAtTop', 'HomeBarPlacementUiTest#sectionsCanBeBottomWhileSearchStaysAtTop', False),
    ('Review-HomeBarPlacement-searchCanBeBottomWhileSectionsStayAtTop', 'HomeBarPlacementUiTest#searchCanBeBottomWhileSectionsStayAtTop', False),
    ('Review-HomeBarPlacement-bothBarsCanReturnToTheirOriginalTopOrder', 'HomeBarPlacementUiTest#bothBarsCanReturnToTheirOriginalTopOrder', False),
    ('Review-HomeBarPlacement-changingPlacementPreservesQueryFiltersAndSelectedSection', 'HomeBarPlacementUiTest#changingPlacementPreservesQueryFiltersAndSelectedSection', False),
    ('Review-HomeBarPlacement-keyboardHidesBottomSectionsAndDismissalRestoresSelectionAndQuery', 'HomeBarPlacementUiTest#keyboardHidesBottomSectionsAndDismissalRestoresSelectionAndQuery', False),
    ('Review-HomeBarPlacement-compactBottomSectionsRemainReachableAfterScrollingTheCatalog', 'HomeBarPlacementUiTest#compactBottomSectionsRemainReachableAfterScrollingTheCatalog', False),
    ('Review-HomeBarPlacement-compactTopSectionsStayPinnedWhileTheGridScrolls', 'HomeBarPlacementUiTest#compactTopSectionsStayPinnedWhileTheGridScrolls', False),
    ('Review-ViewModel-bottomPlacementPreferencesPersistIndependentlyWithoutCatalogOrPendingChanges', 'ViewModelInstrumentedTest#bottomPlacementPreferencesPersistIndependentlyWithoutCatalogOrPendingChanges', False),
    ('Review-ViewModel-taxonomyDeleteConfirmationDoesNotCarryAcrossRowsTypesOrNew', 'ViewModelInstrumentedTest#taxonomyDeleteConfirmationDoesNotCarryAcrossRowsTypesOrNew', False),
    ('Review-ViewModel-blankSectionsDefaultActiveAfterTypeChangeNewAndSuccessfulSave', 'ViewModelInstrumentedTest#blankSectionsDefaultActiveAfterTypeChangeNewAndSuccessfulSave', False),
    ('Review-ViewModel-sectionTypedNameClearsOnSelectionAndSuccessfulDeleteResetsForm', 'ViewModelInstrumentedTest#sectionTypedNameClearsOnSelectionAndSuccessfulDeleteResetsForm', False),
    ('Initial-Home-largeText', 'HomeBarPlacementUiTest#largeTextKeepsAllFourBarPlacementsPinnedAndSearchVisible', False),
    ('Initial-Fetch-commit-failure-nochange', 'SnapshotRefreshInstrumentedTest#committedFetchMarksRemovedAvailabilityAndFailureOrNoChangeRetainsMarkers', False),
    ('Initial-Fetch-markers-between-browse-sessions', 'SnapshotRefreshInstrumentedTest#fetchBetweenBrowseSessionsKeepsMarkersForTheNextTwoSessions', False),
    ('Initial-Markers-accumulatedMarkersSurviveNextSessionAndRetireBeforeThird', 'FetchedChangesInstrumentedTest#accumulatedMarkersSurviveNextSessionAndRetireBeforeThird', False),
    ('Initial-Markers-changingAgainRenewsOnlyThatMedicationLifetime', 'FetchedChangesInstrumentedTest#changingAgainRenewsOnlyThatMedicationLifetime', False),
    ('Initial-Markers-repeatedActivityStartAndNoChangeDoNotAdvanceOrClearSession', 'FetchedChangesInstrumentedTest#repeatedActivityStartAndNoChangeDoNotAdvanceOrClearSession', False),
    ('Initial-Markers-pharmacyMarkersRemainIndependentAndReopenFromPersistedState', 'FetchedChangesInstrumentedTest#pharmacyMarkersRemainIndependentAndReopenFromPersistedState', False),
    ('Initial-Markers-removedNamesFollowTheSameTwoSessionLifetimeAsMarkers', 'FetchedChangesInstrumentedTest#removedNamesFollowTheSameTwoSessionLifetimeAsMarkers', False),
    ('Initial-Markers-removedNamesWithDelimitersAndSpacesSurviveReopen', 'FetchedChangesInstrumentedTest#removedNamesWithDelimitersAndSpacesSurviveReopen', False),
    ('Initial-Markers-removedNamesStayPerPharmacy', 'FetchedChangesInstrumentedTest#removedNamesStayPerPharmacy', False),
    ('Initial-Markers-medicationThatReturnsIsNoLongerListedAsRemoved', 'FetchedChangesInstrumentedTest#medicationThatReturnsIsNoLongerListedAsRemoved', False),
    ('Initial-Markers-changed-then-removed', 'FetchedChangesInstrumentedTest#deletingAPreviouslyChangedMedicationMovesItToRemovalsOnly', False),
    ('Initial-Markers-reopen-overlap', 'FetchedChangesInstrumentedTest#reopeningPreviouslySavedMarkersKeepsOnlyTheRemovalForTheSameMedication', False),
    ('Initial-Markers-installationsWithoutRemovedKeyStartEmpty', 'FetchedChangesInstrumentedTest#installationsWithoutRemovedKeyStartEmpty', False),
    ('products-manual', 'CsvReportsInstrumentedTest#manualVariantsSaveWithoutConfirmationButExactProductsStillRequireReview', False),
    ('products-csv', 'CsvReportsInstrumentedTest#csvProductVariantsCommitAsIndependentRecordsWithoutDuplicateChoices', False),
    ('products-stale-commit', 'CsvReportsInstrumentedTest#newlyIntroducedExactVariantIsRejectedAtCommitWithoutPartialMutation', False),
)


STORAGE_CASES = (
    ('storage-MaintenanceInstrumentedTest-completedBackupReceiptCannotAuthorizeAnotherMaintenanceOperation', 'MaintenanceInstrumentedTest#completedBackupReceiptCannotAuthorizeAnotherMaintenanceOperation', False),
    ('storage-BackupRestoreInstrumentedTest-restoreReviewAndRepublicationRequireEachCurrentLivePin', 'BackupRestoreInstrumentedTest#restoreReviewAndRepublicationRequireEachCurrentLivePin', False),
    ('storage-BackupRestoreInstrumentedTest-restoreAcknowledgesAnAcceptedUncertainPinPublicationWithoutReplayingIt', 'BackupRestoreInstrumentedTest#restoreAcknowledgesAnAcceptedUncertainPinPublicationWithoutReplayingIt', False),
    ('storage-BackupRestoreInstrumentedTest-restoreArchivesAnUnacceptedAttemptAndDropsItsPendingPinBeforeSeparatePublication', 'BackupRestoreInstrumentedTest#restoreArchivesAnUnacceptedAttemptAndDropsItsPendingPinBeforeSeparatePublication', False),
    ('storage-BackupRestoreInstrumentedTest-draftRoundTripRetainsPendingAndCatalogButExcludesHistoryIdentityAndAuthorization', 'BackupRestoreInstrumentedTest#draftRoundTripRetainsPendingAndCatalogButExcludesHistoryIdentityAndAuthorization', False),
    ('storage-BackupRestoreInstrumentedTest-wrongPassphraseCorruptionAndMissingConfirmationPreserveExistingData', 'BackupRestoreInstrumentedTest#wrongPassphraseCorruptionAndMissingConfirmationPreserveExistingData', False),
    ('storage-BackupRestoreInstrumentedTest-successfulCloseAdvancesReminderButFailedExportDoesNot', 'BackupRestoreInstrumentedTest#successfulCloseAdvancesReminderButFailedExportDoesNot', False),
    ('storage-backup-reminder-after-snooze', 'BackupRestoreInstrumentedTest#snoozeWithoutAnExportPersistsOnReopenAndReschedulesTheReminder', False),
    ('storage-BackupRestoreInstrumentedTest-readersCannotExportOrReplaceConfiguredCatalog', 'BackupRestoreInstrumentedTest#readersCannotExportOrReplaceConfiguredCatalog', False),
    ('storage-BackupRestoreInstrumentedTest-cancellationAndMismatchedPassphrasesEraseInputsAndDoNotAdvanceSuccess', 'BackupRestoreInstrumentedTest#cancellationAndMismatchedPassphrasesEraseInputsAndDoNotAdvanceSuccess', False),
    ('storage-BackupRestoreInstrumentedTest-sharedRestoreRetainsCredentialsButPausesAutomaticPublicationAndRevokesAdmin', 'BackupRestoreInstrumentedTest#sharedRestoreRetainsCredentialsButPausesAutomaticPublicationAndRevokesAdmin', False),
    ('storage-BackupRestoreInstrumentedTest-androidStreamingEnvelopeAuthenticatesUnicodeAndRejectsInsufficientWorkspace', 'BackupRestoreInstrumentedTest#androidStreamingEnvelopeAuthenticatesUnicodeAndRejectsInsufficientWorkspace', False),
    ('storage-BackupRestoreInstrumentedTest-legacyHistoryIsIgnoredAndRestoreKeepsOnlySamePharmacyLocalHistory', 'BackupRestoreInstrumentedTest#legacyHistoryIsIgnoredAndRestoreKeepsOnlySamePharmacyLocalHistory', False),
    ('storage-BackupReleaseRegressionInstrumentedTest-destinationCloseFailureRetainsDataAndDoesNotRecordSuccessfulBackup', 'BackupReleaseRegressionInstrumentedTest#destinationCloseFailureRetainsDataAndDoesNotRecordSuccessfulBackup', False),
    ('storage-BackupReleaseRegressionInstrumentedTest-editDuringDestinationOpenDoesNotMixCapturedCatalogOrPendingWork', 'BackupReleaseRegressionInstrumentedTest#editDuringDestinationOpenDoesNotMixCapturedCatalogOrPendingWork', False),
    ('storage-BackupReleaseRegressionInstrumentedTest-nullDestinationAndWriteFailureLeaveTheEntireExistingStateUntouched', 'BackupReleaseRegressionInstrumentedTest#nullDestinationAndWriteFailureLeaveTheEntireExistingStateUntouched', False),
    ('storage-BackupReleaseRegressionInstrumentedTest-cancellationDuringDestinationWriteClosesOutputWithoutAdvancingSuccess', 'BackupReleaseRegressionInstrumentedTest#cancellationDuringDestinationWriteClosesOutputWithoutAdvancingSuccess', False),
    ('storage-BackupReleaseRegressionInstrumentedTest-samePharmacyRestorePreservesTargetIdentityAndLocalReminderCheckpoints', 'BackupReleaseRegressionInstrumentedTest#samePharmacyRestorePreservesTargetIdentityAndLocalReminderCheckpoints', False),
    ('storage-BackupReleaseRegressionInstrumentedTest-differentPharmacyReplacementPreservesTargetIdentityAndResetsLocalReminders', 'BackupReleaseRegressionInstrumentedTest#differentPharmacyReplacementPreservesTargetIdentityAndResetsLocalReminders', False),
    ('storage-BackupReleaseRegressionInstrumentedTest-olderBackupCannotEraseAProtectedSamePharmacyUpdateRequirement', 'BackupReleaseRegressionInstrumentedTest#olderBackupCannotEraseAProtectedSamePharmacyUpdateRequirement', False),
    ('storage-BackupReleaseRegressionInstrumentedTest-higherRequiredAppVersionBlocksEditsAndPublicationButKeepsBackupExport', 'BackupReleaseRegressionInstrumentedTest#higherRequiredAppVersionBlocksEditsAndPublicationButKeepsBackupExport', False),
    ('storage-BackupReleaseRegressionInstrumentedTest-unsupportedRequiredSchemaBlocksEditsAndPublicationButKeepsBackupExport', 'BackupReleaseRegressionInstrumentedTest#unsupportedRequiredSchemaBlocksEditsAndPublicationButKeepsBackupExport', False),
    ('storage-BackupReleaseRegressionInstrumentedTest-repeatedExportsUseFreshEncryptionAndBothAuthenticateWithExactUnicodePassphrase', 'BackupReleaseRegressionInstrumentedTest#repeatedExportsUseFreshEncryptionAndBothAuthenticateWithExactUnicodePassphrase', False),
    ('storage-MaintenanceInstrumentedTest-preparingJournalWithoutBaselineRebuildsItOnRecreationWithoutRemoteWrites', 'MaintenanceInstrumentedTest#preparingJournalWithoutBaselineRebuildsItOnRecreationWithoutRemoteWrites', False),
    ('storage-MaintenanceInstrumentedTest-postActivationVerificationFailureRetainsJournalAndCanRetryWithoutUploading', 'MaintenanceInstrumentedTest#postActivationVerificationFailureRetainsJournalAndCanRetryWithoutUploading', False),
    ('storage-MaintenanceInstrumentedTest-committedCompletionCheckpointFinishesLogicalCleanupAfterRecreation', 'MaintenanceInstrumentedTest#committedCompletionCheckpointFinishesLogicalCleanupAfterRecreation', False),
    ('storage-MaintenanceInstrumentedTest-beginPausesEditsAndRecreationRetainsBaselineThenCancellationCleansOwnedState', 'MaintenanceInstrumentedTest#beginPausesEditsAndRecreationRetainsBaselineThenCancellationCleansOwnedState', False),
    ('storage-MaintenanceInstrumentedTest-pendingWorkAndReaderRoleBlockRotationBeforeAnyRemoteWrite', 'MaintenanceInstrumentedTest#pendingWorkAndReaderRoleBlockRotationBeforeAnyRemoteWrite', False),
    ('storage-MaintenanceInstrumentedTest-sourcePreparationRequiresFreshSuccessfulBackupBeforeTokenGuide', 'MaintenanceInstrumentedTest#sourcePreparationRequiresFreshSuccessfulBackupBeforeTokenGuide', False),
    ('storage-MaintenanceInstrumentedTest-unsuccessfulBackupCannotCreateReceiptAndErasesPassphraseInputs', 'MaintenanceInstrumentedTest#unsuccessfulBackupCannotCreateReceiptAndErasesPassphraseInputs', False),
    ('storage-MaintenanceInstrumentedTest-candidateCannotActivateWithoutCommittedRoomCheckpoint', 'MaintenanceInstrumentedTest#candidateCannotActivateWithoutCommittedRoomCheckpoint', False),
    ('storage-MaintenanceInstrumentedTest-missingStagingFailsClosedRatherThanReplacingLiveCatalog', 'MaintenanceInstrumentedTest#missingStagingFailsClosedRatherThanReplacingLiveCatalog', False),
    ('storage-MaintenanceInstrumentedTest-rotationPublishesFreshKeyThenCompletesAfterVerifiedReadback', 'MaintenanceInstrumentedTest#rotationPublishesFreshKeyThenCompletesAfterVerifiedReadback', False),
    ('storage-MaintenanceInstrumentedTest-lostRotationWriteResponseResumesByReadbackWithoutDuplicateUpload', 'MaintenanceInstrumentedTest#lostRotationWriteResponseResumesByReadbackWithoutDuplicateUpload', False),
    ('storage-MaintenanceInstrumentedTest-readerCanReplaceSamePharmacyConnectionWithoutBeingPromoted', 'MaintenanceInstrumentedTest#readerCanReplaceSamePharmacyConnectionWithoutBeingPromoted', False),
    ('storage-MaintenanceInstrumentedTest-missingMigrationSourceRequiresExplicitRetainedReviewAndNeverWritesAutomatically', 'MaintenanceInstrumentedTest#missingMigrationSourceRequiresExplicitRetainedReviewAndNeverWritesAutomatically', False),
    ('storage-DatabaseLeaseRegressionInstrumentedTest-resetWaitsForEveryLeaseAndBlocksNewAcquisitionWithoutLosingData', 'DatabaseLeaseRegressionInstrumentedTest#resetWaitsForEveryLeaseAndBlocksNewAcquisitionWithoutLosingData', False),
    ('storage-DatabaseLeaseRegressionInstrumentedTest-cancelledResetReleasesTheGateAndLeavesTheBorrowedDatabaseUsable', 'DatabaseLeaseRegressionInstrumentedTest#cancelledResetReleasesTheGateAndLeavesTheBorrowedDatabaseUsable', False),
    ('storage-StorageInstrumentedTest-encryptedRoomDatabaseReopensWithTheSameKeystoreWrappedKey', 'StorageInstrumentedTest#encryptedRoomDatabaseReopensWithTheSameKeystoreWrappedKey', False),
    ('storage-StorageInstrumentedTest-secureStoreUsesFreshNoncesAndNeedsNoUserAuthentication', 'StorageInstrumentedTest#secureStoreUsesFreshNoncesAndNeedsNoUserAuthentication', False),
    ('storage-StorageInstrumentedTest-aWrongDatabaseKeyCannotDeleteExistingData', 'StorageInstrumentedTest#aWrongDatabaseKeyCannotDeleteExistingData', False),
    ('storage-StorageInstrumentedTest-missingKeystoreKeyDoesNotOverwriteWrappedDataOrGenerateAnotherKey', 'StorageInstrumentedTest#missingKeystoreKeyDoesNotOverwriteWrappedDataOrGenerateAnotherKey', False),
    ('storage-MigrationInstrumentedTest-initialSchemaReopensPreservingDataAndRestoreDefaults', 'MigrationInstrumentedTest#initialSchemaReopensPreservingDataAndRestoreDefaults', False),
    ('storage-MigrationInstrumentedTest-unsupportedVersionTwoIsRejectedWithoutDeletingData', 'MigrationInstrumentedTest#unsupportedVersionTwoIsRejectedWithoutDeletingData', False),
    ('storage-MigrationInstrumentedTest-unsupportedVersionThreeIsRejectedWithoutDeletingData', 'MigrationInstrumentedTest#unsupportedVersionThreeIsRejectedWithoutDeletingData', False),
)

SHARING_CASES = (
    ('sharing-ReaderWorkManagerInstrumentedTest-dueReaderWorkerWaitsForNetworkThenCommitsAndSchedulesNextCheck', 'ReaderWorkManagerInstrumentedTest#dueReaderWorkerWaitsForNetworkThenCommitsAndSchedulesNextCheck', False),
    ('sharing-ReaderWorkManagerInstrumentedTest-verifiedWorkerCheckClearsVisibleForegroundErrorForSamePharmacy', 'ReaderWorkManagerInstrumentedTest#verifiedWorkerCheckClearsVisibleForegroundErrorForSamePharmacy', False),
    ('sharing-ReaderActivationInstrumentedTest-activationRechecksLiveDataAndCommitsReaderBaselineWithoutImportedHistory', 'ReaderActivationInstrumentedTest#activationRechecksLiveDataAndCommitsReaderBaselineWithoutImportedHistory', False),
    ('sharing-ReaderActivationInstrumentedTest-existingObserverSeesAtomicActivationThroughSeparateDatabaseHandle', 'ReaderActivationInstrumentedTest#existingObserverSeesAtomicActivationThroughSeparateDatabaseHandle', False),
    ('sharing-ReaderActivationInstrumentedTest-futureSchemaObservationPersistsRestrictionWithoutApplyingCatalog', 'ReaderActivationInstrumentedTest#futureSchemaObservationPersistsRestrictionWithoutApplyingCatalog', False),
    ('sharing-ReaderActivationInstrumentedTest-retainedRequirementsRejectOlderLiveContentBeforeNetworkAndSurviveRestart', 'ReaderActivationInstrumentedTest#retainedRequirementsRejectOlderLiveContentBeforeNetworkAndSurviveRestart', False),
    ('sharing-ReaderActivationInstrumentedTest-networkIdentityCaptionAndMediaFailuresLeaveSeedAndPendingIntact', 'ReaderActivationInstrumentedTest#networkIdentityCaptionAndMediaFailuresLeaveSeedAndPendingIntact', False),
    ('sharing-ReaderActivationInstrumentedTest-staleStageAndDemoActivationCannotStartNetwork', 'ReaderActivationInstrumentedTest#staleStageAndDemoActivationCannotStartNetwork', False),
    ('sharing-ReaderActivationInstrumentedTest-configuredActivationIsRejectedWithoutNetworkOrCatalogReplacement', 'ReaderActivationInstrumentedTest#configuredActivationIsRejectedWithoutNetworkOrCatalogReplacement', False),
    ('sharing-ReaderActivationInstrumentedTest-cancellationDuringNetworkPreservesPendingWithoutActiveCredentials', 'ReaderActivationInstrumentedTest#cancellationDuringNetworkPreservesPendingWithoutActiveCredentials', False),
    ('sharing-ReaderActivationInstrumentedTest-activeCredentialWriteFailureLeavesSeedAndRetrySucceeds', 'ReaderActivationInstrumentedTest#activeCredentialWriteFailureLeavesSeedAndRetrySucceeds', False),
    ('sharing-ReaderActivationInstrumentedTest-failureAfterActiveWriteRollsBackCatalogAndCanBeRetried', 'ReaderActivationInstrumentedTest#failureAfterActiveWriteRollsBackCatalogAndCanBeRetried', False),
    ('sharing-ReaderActivationInstrumentedTest-pendingCleanupFailureKeepsCommittedCatalogAndReopensWithoutNetwork', 'ReaderActivationInstrumentedTest#pendingCleanupFailureKeepsCommittedCatalogAndReopensWithoutNetwork', False),
    ('sharing-ReaderActivationInstrumentedTest-cancellationAtActiveWriteCompletesCommitAndCleanupWithoutAdminPromotion', 'ReaderActivationInstrumentedTest#cancellationAtActiveWriteCompletesCommitAndCleanupWithoutAdminPromotion', False),
    ('sharing-ReaderActivationInstrumentedTest-startupFinishesInterruptedPostCommitCleanupLocally', 'ReaderActivationInstrumentedTest#startupFinishesInterruptedPostCommitCleanupLocally', False),
    ('sharing-ReaderActivationInstrumentedTest-discardingPreCommitJournalClearsCredentialsButRetainsKnownRequirements', 'ReaderActivationInstrumentedTest#discardingPreCommitJournalClearsCredentialsButRetainsKnownRequirements', False),
    ('sharing-ReaderActivationInstrumentedTest-reopenedCachedCatalogRetainsFutureRequirementAndNeverUsesNetwork', 'ReaderActivationInstrumentedTest#reopenedCachedCatalogRetainsFutureRequirementAndNeverUsesNetwork', False),
    ('sharing-ReaderActivationInstrumentedTest-corruptedActiveCredentialsFailClosedWithoutDeletingCatalog', 'ReaderActivationInstrumentedTest#corruptedActiveCredentialsFailClosedWithoutDeletingCatalog', False),
    ('sharing-ReaderActivationInstrumentedTest-corruptedRequirementsRejectActivationBeforeNetwork', 'ReaderActivationInstrumentedTest#corruptedRequirementsRejectActivationBeforeNetwork', False),
    ('sharing-ReaderActivationInstrumentedTest-initialActivationRefusesEveryKindOfExistingLocalWorkWithoutDeletingIt', 'ReaderActivationInstrumentedTest#initialActivationRefusesEveryKindOfExistingLocalWorkWithoutDeletingIt', False),
    ('sharing-ReaderActivationInstrumentedTest-cancellationAfterRequirementObservationStopsBeforeCatalogCommit', 'ReaderActivationInstrumentedTest#cancellationAfterRequirementObservationStopsBeforeCatalogCommit', False),
    ('sharing-ReaderActivationInstrumentedTest-databaseFailureAfterSeedReplacementRollsBackAllCatalogAndIdentityChanges', 'ReaderActivationInstrumentedTest#databaseFailureAfterSeedReplacementRollsBackAllCatalogAndIdentityChanges', False),
    ('sharing-ConnectionVerificationInstrumentedTest-startupImportSummaryMakesNoNetworkCallAndConfiguredOrDemoCommandsAreRejected', 'ConnectionVerificationInstrumentedTest#startupImportSummaryMakesNoNetworkCallAndConfiguredOrDemoCommandsAreRejected', False),
    ('sharing-ConnectionVerificationInstrumentedTest-supportedVerificationReturnsMetadataWithoutActivatingPharmacy', 'ConnectionVerificationInstrumentedTest#supportedVerificationReturnsMetadataWithoutActivatingPharmacy', False),
    ('sharing-ConnectionVerificationInstrumentedTest-actualContentUriImportRejectsWrongPasswordThenStagesWithoutNetwork', 'ConnectionVerificationInstrumentedTest#actualContentUriImportRejectsWrongPasswordThenStagesWithoutNetwork', False),
    ('sharing-discard-and-restage-connection', 'ConnectionVerificationInstrumentedTest#restagingAConnectionFileInvalidatesCommandsForTheDiscardedFile', False),
    ('sharing-ConnectionVerificationInstrumentedTest-actualProviderIgnoresFalseSizeAndRejectsInvalidAndOversizedInputWithoutSaving', 'ConnectionVerificationInstrumentedTest#actualProviderIgnoresFalseSizeAndRejectsInvalidAndOversizedInputWithoutSaving', False),
    ('sharing-ConnectionVerificationInstrumentedTest-futureRequirementsSurviveProtectedReopenDiscardReimportAndOlderLiveSnapshot', 'ConnectionVerificationInstrumentedTest#futureRequirementsSurviveProtectedReopenDiscardReimportAndOlderLiveSnapshot', False),
    ('sharing-ConnectionVerificationInstrumentedTest-networkWrongPharmacyCaptionAndMediaRaceDoNotPersistRequirementsOrLosePendingState', 'ConnectionVerificationInstrumentedTest#networkWrongPharmacyCaptionAndMediaRaceDoNotPersistRequirementsOrLosePendingState', False),
    ('sharing-ConnectionVerificationInstrumentedTest-stalePendingIdCannotStartNetworkVerification', 'ConnectionVerificationInstrumentedTest#stalePendingIdCannotStartNetworkVerification', False),
    ('sharing-ConnectionVerificationInstrumentedTest-cancellationBeforeObservationPreservesPendingAndClosesCredentialScope', 'ConnectionVerificationInstrumentedTest#cancellationBeforeObservationPreservesPendingAndClosesCredentialScope', False),
    ('sharing-ConnectionVerificationInstrumentedTest-cancellationAtSecurityWriteRetainsAuthenticatedUpdateRequirements', 'ConnectionVerificationInstrumentedTest#cancellationAtSecurityWriteRetainsAuthenticatedUpdateRequirements', False),
    ('sharing-ConnectionVerificationInstrumentedTest-corruptProtectedRequirementBlocksFreshObservationWithoutReplacingEitherRecord', 'ConnectionVerificationInstrumentedTest#corruptProtectedRequirementBlocksFreshObservationWithoutReplacingEitherRecord', False),
    ('sharing-PharmacySharingInstrumentedTest-createEditPublishExportJoinUpdatePublishAndRefreshAcrossTwoInstallations', 'PharmacySharingInstrumentedTest#createEditPublishExportJoinUpdatePublishAndRefreshAcrossTwoInstallations', False),
    ('sharing-PharmacySharingInstrumentedTest-lostPinResponseReconcilesWithoutDuplicatePublication', 'PharmacySharingInstrumentedTest#lostPinResponseReconcilesWithoutDuplicatePublication', False),
    ('sharing-reconcile-media-replacement', 'PharmacySharingInstrumentedTest#lostMediaReplacementResponseAcknowledgesOnlyPublishedEditsAfterReopen', False),
    ('sharing-PharmacySharingInstrumentedTest-editsDuringUploadRemainPendingForNextPublication', 'PharmacySharingInstrumentedTest#editsDuringUploadRemainPendingForNextPublication', False),
    ('sharing-PharmacySharingInstrumentedTest-authorizationLostDuringUploadRetainsAttemptAndRetryWritesOnce', 'PharmacySharingInstrumentedTest#authorizationLostDuringUploadRetainsAttemptAndRetryWritesOnce', False),
    ('sharing-PharmacySharingInstrumentedTest-appearingPinBlocksBootstrapAndRetainsWork', 'PharmacySharingInstrumentedTest#appearingPinBlocksBootstrapAndRetainsWork', False),
    ('sharing-PharmacySharingInstrumentedTest-authorizationRestrictionAndDraftPersistAcrossRepositoryRecreation', 'PharmacySharingInstrumentedTest#authorizationRestrictionAndDraftPersistAcrossRepositoryRecreation', False),
    ('sharing-PharmacySharingInstrumentedTest-repeatedEditsReturningToBaseLeaveHistoryWithoutNetPendingChanges', 'PharmacySharingInstrumentedTest#repeatedEditsReturningToBaseLeaveHistoryWithoutNetPendingChanges', False),
    ('sharing-PharmacySharingInstrumentedTest-creatingEditingAndDeletingAnUnpublishedMedicationRemovesNetWorkOnly', 'PharmacySharingInstrumentedTest#creatingEditingAndDeletingAnUnpublishedMedicationRemovesNetWorkOnly', False),
    ('sharing-PharmacySharingInstrumentedTest-editDuringConflictResolvedUploadCanBeReviewedAfterVerifiedRemoteWrite', 'PharmacySharingInstrumentedTest#editDuringConflictResolvedUploadCanBeReviewedAfterVerifiedRemoteWrite', False),
    ('sharing-PharmacySharingInstrumentedTest-pendingOrderUsesInsertionRatherThanDeviceTimeOrUuid', 'PharmacySharingInstrumentedTest#pendingOrderUsesInsertionRatherThanDeviceTimeOrUuid', False),
    ('sharing-PinRecoveryInstrumentedTest-unpinFailureRetainsAttemptAndNeverPinsReplacement', 'PinRecoveryInstrumentedTest#unpinFailureRetainsAttemptAndNeverPinsReplacement', False),
    ('sharing-PinRecoveryInstrumentedTest-revealingOlderPinStopsBeforeReplacementAndRetainsReviewedAttempt', 'PinRecoveryInstrumentedTest#revealingOlderPinStopsBeforeReplacementAndRetainsReviewedAttempt', False),
    ('sharing-PinRecoveryInstrumentedTest-lostUnpinResponseRequiresFreshReviewWithoutRepeatingOldUnpin', 'PinRecoveryInstrumentedTest#lostUnpinResponseRequiresFreshReviewWithoutRepeatingOldUnpin', False),
    ('sharing-PinRecoveryInstrumentedTest-draftSetupUnpinsOnlyReviewedMessageWithoutSavingOrPublishing', 'PinRecoveryInstrumentedTest#draftSetupUnpinsOnlyReviewedMessageWithoutSavingOrPublishing', False),
    ('sharing-PinRecoveryInstrumentedTest-changedSetupPinAndBotOwnedDocumentRejectWithoutUnpinning', 'PinRecoveryInstrumentedTest#changedSetupPinAndBotOwnedDocumentRejectWithoutUnpinning', False),
    ('sharing-SnapshotRefreshInstrumentedTest-demoAndUnconfiguredRefreshRejectBeforeNetwork', 'SnapshotRefreshInstrumentedTest#demoAndUnconfiguredRefreshRejectBeforeNetwork', False),
    ('sharing-SnapshotRefreshInstrumentedTest-unchangedRefreshUsesValidatedCacheUpdatesOnlyLocalTimeAndPreservesHistory', 'SnapshotRefreshInstrumentedTest#unchangedRefreshUsesValidatedCacheUpdatesOnlyLocalTimeAndPreservesHistory', False),
    ('sharing-SnapshotRefreshInstrumentedTest-descendantAppliesAllFieldsAndRecordsOnlyObservedChangesOnce', 'SnapshotRefreshInstrumentedTest#descendantAppliesAllFieldsAndRecordsOnlyObservedChangesOnce', False),
    ('sharing-SnapshotRefreshInstrumentedTest-sameMessageMediaChangeCannotReuseSamePublicationWithDifferentContents', 'SnapshotRefreshInstrumentedTest#sameMessageMediaChangeCannotReuseSamePublicationWithDifferentContents', False),
    ('sharing-SnapshotRefreshInstrumentedTest-failedNetworkAuthenticationAndReadbackLeaveCatalogHistoryAndRefreshTimeUntouched', 'SnapshotRefreshInstrumentedTest#failedNetworkAuthenticationAndReadbackLeaveCatalogHistoryAndRefreshTimeUntouched', False),
    ('sharing-SnapshotRefreshInstrumentedTest-unsupportedObservationRetainsUsableCacheAndPersistsRestrictionsAcrossRestart', 'SnapshotRefreshInstrumentedTest#unsupportedObservationRetainsUsableCacheAndPersistsRestrictionsAcrossRestart', False),
    ('sharing-SnapshotRefreshInstrumentedTest-pendingAndUncertainAttemptsArePreservedAndChangedRemoteCandidateIsRetained', 'SnapshotRefreshInstrumentedTest#pendingAndUncertainAttemptsArePreservedAndChangedRemoteCandidateIsRetained', False),
    ('sharing-SnapshotRefreshInstrumentedTest-sqlFailureAfterHistoryInsertionRollsBackCatalogHistoryAndTimestamps', 'SnapshotRefreshInstrumentedTest#sqlFailureAfterHistoryInsertionRollsBackCatalogHistoryAndTimestamps', False),
    ('sharing-SnapshotRefreshInstrumentedTest-overlappingRefreshRequestsShareNetworkAndOneCancelledWaiterCannotAbortTheOther', 'SnapshotRefreshInstrumentedTest#overlappingRefreshRequestsShareNetworkAndOneCancelledWaiterCannotAbortTheOther', False),
    ('sharing-SnapshotRefreshInstrumentedTest-localStateChangedDuringNetworkCannotBeSilentlyOverwritten', 'SnapshotRefreshInstrumentedTest#localStateChangedDuringNetworkCannotBeSilentlyOverwritten', False),
    ('sharing-SnapshotRefreshInstrumentedTest-changedPinVerifierRevokesAuthorizationButPreservesDeviceIdentity', 'SnapshotRefreshInstrumentedTest#changedPinVerifierRevokesAuthorizationButPreservesDeviceIdentity', False),
    ('sharing-SnapshotRefreshInstrumentedTest-remoteDeletionReplacesAvailabilityAndTombstonesWhileKeepingPriorLocalHistory', 'SnapshotRefreshInstrumentedTest#remoteDeletionReplacesAvailabilityAndTombstonesWhileKeepingPriorLocalHistory', False),
    ('sharing-catalog-ux-removed-names', 'SnapshotRefreshInstrumentedTest#refreshCommitsFourRemovedNamesAndKeepsThemAcrossUnchangedAndFailedReads', False),
    ('sharing-ReaderWorkManager-reboot', 'ReaderWorkManagerInstrumentedTest#pendingReaderWorkResumesAfterEmulatorReboot', False),
    ('sharing-ReaderWorkManager-process-death', 'ReaderWorkManagerInstrumentedTest#interruptedReaderAttemptSurvivesProcessDeathWithoutImmediateDuplicate', False),
)

UI_CASES = (
    ('ui-catalog-ux-removed-preview', 'CatalogUxUiTest#removedPreviewShowsAllAndDismissalResetsForChangedNames', False),
    ('ui-catalog-ux-whats-new-empty', 'CatalogUxUiTest#whatsNewEmptyActionKeepsSearchAndOtherFilters', False),
    ('ui-catalog-ux-removal-boundary', 'CatalogUxUiTest#fullRemovalDialogClosesWhenARefreshLeavesOnlyThreeNames', False),
    ('ui-catalog-ux-pull-results', 'CatalogUxUiTest#pullShowsAppliedUnchangedAndFailureWithSavedData', False),
    ('ui-catalog-ux-pull-visit', 'ViewModelInstrumentedTest#completedPullDoesNotLeakAcrossHomeVisitsAndButtonRefreshUsesSnackbar', False),
    ('ui-catalog-ux-first-refresh-offline', 'CatalogUxUiTest#firstRefreshRequiresConnectionAndOfflineSearchUsesSavedCatalog', False),
    ('ui-catalog-ux-publish-states', 'CatalogUxUiTest#publicationButtonExposesFourStatesWithPendingCount', False),
    ('ui-catalog-ux-save-outline', 'CatalogUxUiTest#quickSaveOutlinesOnlyCommittedCardWithoutMovingIt', False),
    ('ui-catalog-ux-swipe-motion', 'CatalogUxUiTest#sectionSwipesSlideInBothDirectionsWithAnimationsEnabled', False),
    ('ui-catalog-ux-swipe-no-motion', 'CatalogUxUiTest#sectionSwipesSwitchWithoutOffsetWithAnimationsDisabled', False),
    ('ui-catalog-ux-swipe-bounds', 'CatalogUxUiTest#sectionSwipesRespectDrawerEdgeShortDragsAndSectionBoundaries', False),
    ('ui-catalog-ux-related-medications', 'ViewModelInstrumentedTest#sameScientificNameDetailRespectsReaderStockAndBackNavigation', False),
    ('ui-catalog-ux-edit-hint', 'ViewModelInstrumentedTest#editAvailabilityHintWrapsAboveImmediateChoicesAtLargeArabicText', False),
    ('ui-catalog-ux-edit-draft', 'ViewModelInstrumentedTest#immediateStockSaveKeepsStrengthDraftUntilFooterSave', False),
    ('ui-recent-clearingFiltersPreservesHomeSectionAndGrouping', 'RecentUiUpdatesTest#clearingFiltersPreservesHomeSectionAndGrouping', False),
    ('ui-HomeBarPlacementUiTest-switchingTopSectionsWithKeyboardOpenPreservesQueryAndCursorAtLargeRtlText', 'HomeBarPlacementUiTest#switchingTopSectionsWithKeyboardOpenPreservesQueryAndCursorAtLargeRtlText', False),
    ('ui-HomeBarPlacementUiTest-groupedCrossSectionSearchReturnsToCurrentResultsAndCannotSelectStaleRows', 'HomeBarPlacementUiTest#groupedCrossSectionSearchReturnsToCurrentResultsAndCannotSelectStaleRows', False),
    ('ui-ViewModelInstrumentedTest-reportPickerRejectsLateResultAndBothFormatsExportTheCurrentSelection', 'ViewModelInstrumentedTest#reportPickerRejectsLateResultAndBothFormatsExportTheCurrentSelection', False),
    ('ui-ReportControlsUiTest-sharedStepHeaderDisclosesProgressWithoutChangingTheCurrentStep', 'ReportControlsUiTest#sharedStepHeaderDisclosesProgressWithoutChangingTheCurrentStep', False),
    ('ui-ViewModelInstrumentedTest-reportAccordionRevealsOnlyTheCurrentStepActions', 'ViewModelInstrumentedTest#reportAccordionRevealsOnlyTheCurrentStepActions', False),
    ('ui-HomeBarPlacementUiTest-sectionSwitchKeepsAdminAddAndSearchBoundsStableInBothPlacements', 'HomeBarPlacementUiTest#sectionSwitchKeepsAdminAddAndSearchBoundsStableInBothPlacements', False),
    ('ui-SectionThemeUiTest-retainedAccentKeysAndSectionIndicatorUseTheNewPalette', 'SectionThemeUiTest#retainedAccentKeysAndSectionIndicatorUseTheNewPalette', False),
    ('ui-ViewModelInstrumentedTest-adminHubKeepsOneLeaveActionAndShowsOnlyToolsPermittedByState', 'ViewModelInstrumentedTest#adminHubKeepsOneLeaveActionAndShowsOnlyToolsPermittedByState', False),
    ('ui-ViewModelInstrumentedTest-adminChecklistOpensSetupGuideAndBackReturnsToTools', 'ViewModelInstrumentedTest#adminChecklistOpensSetupGuideAndBackReturnsToTools', False),
    ('ui-backup-backupReaderHasNoExportOrReplacementControls', 'ViewModelInstrumentedTest#backupReaderHasNoExportOrReplacementControls', False),
    ('ui-backup-backupPassphraseUsesUnicodeCodePointsAndScreenDisposalClearsSecrets', 'ViewModelInstrumentedTest#backupPassphraseUsesUnicodeCodePointsAndScreenDisposalClearsSecrets', False),
    ('ui-backup-backupExportRemainsDisabledWhileAnotherAdminCommandOwnsTheBusyGate', 'ViewModelInstrumentedTest#backupExportRemainsDisabledWhileAnotherAdminCommandOwnsTheBusyGate', False),
    ('ui-backup-ViewModelInstrumentedTest-restorePickerRequiresExactPharmacyAndAcknowledgmentAtLargeRtlText', 'ViewModelInstrumentedTest#restorePickerRequiresExactPharmacyAndAcknowledgmentAtLargeRtlText', False),
    ('ui-ViewModelInstrumentedTest-searchDebouncesAndNavigationFiltersPersistInSavedState', 'ViewModelInstrumentedTest#searchDebouncesAndNavigationFiltersPersistInSavedState', False),
    ('ui-ViewModelInstrumentedTest-busyCommandRejectsDuplicateAndImmediatelyErasesTransferredSecrets', 'ViewModelInstrumentedTest#busyCommandRejectsDuplicateAndImmediatelyErasesTransferredSecrets', False),
    ('ui-ViewModelInstrumentedTest-failingOrCancelledSecretCommandsEraseInputsAndReleaseBusyState', 'ViewModelInstrumentedTest#failingOrCancelledSecretCommandsEraseInputsAndReleaseBusyState', False),
    ('ui-ViewModelInstrumentedTest-presentationPreferenceEmitsAndPersistsWithoutChangingCatalog', 'ViewModelInstrumentedTest#presentationPreferenceEmitsAndPersistsWithoutChangingCatalog', False),
    ('ui-UiEnhancementTest-fieldErrorsWaitForInteractionAndDisappearAfterCorrection', 'UiEnhancementTest#fieldErrorsWaitForInteractionAndDisappearAfterCorrection', False),
    ('ui-UiEnhancementTest-bulkCardIsOneCheckboxAndDoesNotNavigate', 'UiEnhancementTest#bulkCardIsOneCheckboxAndDoesNotNavigate', False),
    ('ui-UiEnhancementTest-selectionStaysPinnedAndPreviewIncludesHiddenSelection', 'UiEnhancementTest#selectionStaysPinnedAndPreviewIncludesHiddenSelection', False),
    ('ui-UiEnhancementTest-sectionChangeClearsSelectionAndRestrictedReaderHasNoBulkAction', 'UiEnhancementTest#sectionChangeClearsSelectionAndRestrictedReaderHasNoBulkAction', False),
    ('ui-UiEnhancementTest-filterSummaryCountsSelectionsAndResetClearsBothGroups', 'UiEnhancementTest#filterSummaryCountsSelectionsAndResetClearsBothGroups', False),
    ('ui-UiEnhancementTest-longContentAndActionsRemainReachableAcrossThemeFontAndViewportMatrix', 'UiEnhancementTest#longContentAndActionsRemainReachableAcrossThemeFontAndViewportMatrix', False),
    ('ui-UiEnhancementTest-longDialogPreviewScrollsWhileSaveAndCancelStayReachable', 'UiEnhancementTest#longDialogPreviewScrollsWhileSaveAndCancelStayReachable', False),
    ('ui-UiEnhancementTest-busySelectionBarPreventsPreviewAndCancellation', 'UiEnhancementTest#busySelectionBarPreventsPreviewAndCancellation', False),
    ('ui-PresentationUiTest-hijriIsOptionalAndGregorianInputDateIsUnchanged', 'PresentationUiTest#hijriIsOptionalAndGregorianInputDateIsUnchanged', False),
    ('ui-PresentationUiTest-quickAvailabilityCancelIsInertAndSaveUsesChosenStatus', 'PresentationUiTest#quickAvailabilityCancelIsInertAndSaveUsesChosenStatus', False),
    ('ui-PresentationUiTest-bulkSelectionRequiresPreviewAndBusyDisablesSaveAndCancel', 'PresentationUiTest#bulkSelectionRequiresPreviewAndBusyDisablesSaveAndCancel', False),
    ('ui-PresentationUiTest-historyRedactionAndDeletedNamesAreVisibleWithoutSensitiveValues', 'PresentationUiTest#historyRedactionAndDeletedNamesAreVisibleWithoutSensitiveValues', False),
    ('ui-ConnectionImportUiTest-explicitVerificationButtonTargetsPendingIdAndBusyStateDisablesDuplicateRequests', 'ConnectionImportUiTest#explicitVerificationButtonTargetsPendingIdAndBusyStateDisablesDuplicateRequests', False),
    ('ui-ConnectionImportUiTest-savedUpdateRequirementIsVisibleWithoutStartingVerificationAndDiscardNeedsConfirmation', 'ConnectionImportUiTest#savedUpdateRequirementIsVisibleWithoutStartingVerificationAndDiscardNeedsConfirmation', False),
    ('ui-ConnectionImportUiTest-activationIsExplicitTargetsTheStagedIdAndBusyStatePreventsDuplicateActivation', 'ConnectionImportUiTest#activationIsExplicitTargetsTheStagedIdAndBusyStatePreventsDuplicateActivation', False),
    ('ui-ConnectionImportUiTest-retainedFutureRequirementsDisableActivationButKeepVerificationAvailable', 'ConnectionImportUiTest#retainedFutureRequirementsDisableActivationButKeepVerificationAvailable', False),
    ('ui-AdminHistoryInstrumentedTest-staleBulkPreviewAndMissingTargetsRollBackEveryRow', 'AdminHistoryInstrumentedTest#staleBulkPreviewAndMissingTargetsRollBackEveryRow', False),
    ('ui-AdminHistoryInstrumentedTest-unchangedMissingOutSaveCreatesNoHistoryOrPendingWork', 'AdminHistoryInstrumentedTest#unchangedMissingOutSaveCreatesNoHistoryOrPendingWork', False),
    ('ui-AdminHistoryInstrumentedTest-categoryDeletionReassignsAndSystemEntitiesAndLastSectionAreProtected', 'AdminHistoryInstrumentedTest#categoryDeletionReassignsAndSystemEntitiesAndLastSectionAreProtected', False),
    ('ui-AdminHistoryInstrumentedTest-historyCombinesTimezoneAndMedicationFiltersAndRedactsVerifiers', 'AdminHistoryInstrumentedTest#historyCombinesTimezoneAndMedicationFiltersAndRedactsVerifiers', False),
    ('ui-history-when-clocks-go-back', 'AdminHistoryInstrumentedTest#historyDateIncludesTheWholePharmacyDayWhenClocksGoBack', False),
    ('ui-leave-shared-pharmacy', 'AdminHistoryInstrumentedTest#leavingSharedPharmacyClearsItsWorkAndSectionButPreservesInstallation', False),
    ('ui-AdminHistoryInstrumentedTest-historyPagesAreStableRetainDeletedNamesAndRejectReaderAccess', 'AdminHistoryInstrumentedTest#historyPagesAreStableRetainDeletedNamesAndRejectReaderAccess', False),
    ('ui-AdminHistoryInstrumentedTest-pinChangeBindsOwnOperationAndErasesAllCallerSecrets', 'AdminHistoryInstrumentedTest#pinChangeBindsOwnOperationAndErasesAllCallerSecrets', False),
    ('ui-AdminHistoryInstrumentedTest-wrongPinAndMismatchedConfirmationLeaveCatalogAndHistoryUnchanged', 'AdminHistoryInstrumentedTest#wrongPinAndMismatchedConfirmationLeaveCatalogAndHistoryUnchanged', False),
    ('ui-HiltGraphInstrumentedTest-fullGraphUsesReplacementStorageClockAndTransportBindings', 'HiltGraphInstrumentedTest#fullGraphUsesReplacementStorageClockAndTransportBindings', False),
    ('ui-LaunchSplashUiTest-readyDestinationTakesOverDuringSplashWithCurrentAnimationSetting', 'LaunchSplashUiTest#readyDestinationTakesOverDuringSplashWithCurrentAnimationSetting', False),
    ('ui-LaunchSplashUiTest-readyDestinationTakesOverDuringSplashWithNormalAnimationScale', 'LaunchSplashUiTest#readyDestinationTakesOverDuringSplashWithNormalAnimationScale', False),
    ('ui-recent-clearFiltersLivesInsideSearchAndPreservesQueryInBothFieldVariants', 'RecentUiUpdatesTest#clearFiltersLivesInsideSearchAndPreservesQueryInBothFieldVariants', False),
    ('ui-recent-pharmacyTitleTimeAndPublishStayCenteredAndDoNotOverlapAtLargeRtlText', 'RecentUiUpdatesTest#pharmacyTitleTimeAndPublishStayCenteredAndDoNotOverlapAtLargeRtlText', False),
    ('ui-recent-sectionTitlesStayCenteredWhenSearchMatchesChange', 'RecentUiUpdatesTest#sectionTitlesStayCenteredWhenSearchMatchesChange', False),
    ('ui-recent-readerGuideIsARegularScrollablePageWithAllTwentyHeadings', 'RecentUiUpdatesTest#readerGuideIsARegularScrollablePageWithAllTwentyHeadings', False),
    ('ui-recent-welcomeKeepsRestoreInAdminAreaAndGuideAtTheBottom', 'RecentUiUpdatesTest#welcomeKeepsRestoreInAdminAreaAndGuideAtTheBottom', False),
    ('ui-recent-aboutKeepsVersionAndContactWithoutRepeatingTheWordmarkTitleOrLegend', 'RecentUiUpdatesTest#aboutKeepsVersionAndContactWithoutRepeatingTheWordmarkTitleOrLegend', False),
    ('ui-recent-dosageGroupingCollapsesWithoutHidingOtherFormsOrLosingSearch', 'RecentUiUpdatesTest#dosageGroupingCollapsesWithoutHidingOtherFormsOrLosingSearch', False),
    ('ui-publication-order-guards', 'ViewModelInstrumentedTest#publicationActionsPrecedeChangesAndRetainPauseAndBusyGuards', False),
    ('ui-segmented-tabs-selected', 'SegmentedTabsUiTest#selectedTabIsExposedAsSelected', False),
    ('ui-segmented-tabs-click', 'SegmentedTabsUiTest#clickingUnselectedTabReportsAndMovesSelection', False),
    ('ui-segmented-tabs-disabled', 'SegmentedTabsUiTest#disabledTabsExposeNoClickAction', False),
    ('ui-segmented-tabs-scrollable', 'SegmentedTabsUiTest#selectedTabStaysSelectedInScrollableRow', False),
    ('ui-viewmodel-cooldown-plurals', 'ViewModelInstrumentedTest#readerCooldownPluralUsesArabicQuantityForms', False),
)

STANDARD_BATCHES = {'standard': STANDARD_CASES, 'storage': STORAGE_CASES,
                    'sharing': SHARING_CASES, 'ui': UI_CASES}

NORMALIZATION_CASE = ('android6-normalization', 'Android6CompatibilityInstrumentedTest#arabicAndLatinSearchAndDuplicateKeysMatchExpectedSpellings', False)
PIN_BOUNDARY_CASE = ('android6-pin-boundary', 'Android6CompatibilityInstrumentedTest#pinDelayAcrossProcessAndReboot', False)
EXCHANGE_CASE = ('android6-backup-exchange', 'Android6CompatibilityInstrumentedTest#exchangeFreshBackupAndPin', False)
ANDROID6_NETWORK_CASE = ('android6-validated-default-network', 'ViewModelInstrumentedTest#android6ViewModelFollowsValidatedDefaultNetwork', False)
UNVALIDATED_RECONNECT_CASE = ('android6-unvalidated-reconnect', 'ViewModelInstrumentedTest#android6ReconnectWaitsForValidationOnAnActiveDefaultNetwork', False)
ANDROID7_NETWORK_CASE = ('android7-default-network', 'ViewModelInstrumentedTest#android7ViewModelUsesDefaultNetworkCallback', False)
CERTIFICATE_TRUST_CASE = ('telegram-certificate-trust', 'TelegramCertificateTrustInstrumentedTest#missingTrustAnchorUsesSpecificMessageAndOtherFailuresStayGeneric', False)
LEGACY_CLIPBOARD_CASE = ('legacy-password-clipboard', 'ViewModelInstrumentedTest#generatedConnectionPasswordCopiesAndWarnsOnLegacyAndroid', False)
CALENDAR_CASE = ('android6-calendar', 'Android6PresentationUiTest#arabicCalendarPreservesTypedEarlyDatesAndRoundTripsLeapDay', False)
TIMEZONE_CASE = ('android6-timezone', 'Android6PresentationUiTest#timezoneSearchAcceptsArabicCityAndTechnicalId', False)
ANDROID7_CASES = (
    ANDROID7_NETWORK_CASE,
    ('android7-boot-count', 'Android6CompatibilityInstrumentedTest#android7PinDelayUsesPlatformBootCount', False),
    next(case for case in DEMO_CASES if case[0] == 'public-vectors'),
    ('android7-splash', 'LaunchSplashUiTest#readyDestinationTakesOverDuringSplashWithCurrentAnimationSetting', False),
    CALENDAR_CASE, TIMEZONE_CASE, CERTIFICATE_TRUST_CASE,
)
ANDROID6_CASE_NAMES = {
    'demo': (
        'demo-HomeUiTest-searchIsReachableDoesNotAutofocusAndClearRestoresBrowsing',
        'demo-pdf-reports', 'demo-excel-reports',
        'light-large-arabic', 'dark-large-arabic', 'amoled-large-arabic',
        'public-vectors', 'authentication-rejection',
        'demo-LaunchSplashUiTest-readyDestinationTakesOverDuringSplashWithCurrentAnimationSetting',
        'demo-LaunchSplashUiTest-readyDestinationTakesOverDuringSplashWithNormalAnimationScale',
    ),
    'standard': (
        'Reports-ReportExportsInstrumented-filteredSnapshotDrivesBothFormatsWithoutChangingCatalogOrPendingWork',
        'storage-StorageInstrumentedTest-encryptedRoomDatabaseReopensWithTheSameKeystoreWrappedKey',
        'storage-StorageInstrumentedTest-secureStoreUsesFreshNoncesAndNeedsNoUserAuthentication',
        'storage-BackupRestoreInstrumentedTest-draftRoundTripRetainsPendingAndCatalogButExcludesHistoryIdentityAndAuthorization',
        'storage-BackupRestoreInstrumentedTest-wrongPassphraseCorruptionAndMissingConfirmationPreserveExistingData',
        'storage-BackupReleaseRegressionInstrumentedTest-repeatedExportsUseFreshEncryptionAndBothAuthenticateWithExactUnicodePassphrase',
        'ui-HomeBarPlacementUiTest-switchingTopSectionsWithKeyboardOpenPreservesQueryAndCursorAtLargeRtlText',
        'ui-LaunchSplashUiTest-readyDestinationTakesOverDuringSplashWithCurrentAnimationSetting',
    ),
}


def android6_cases(suite):
    source = DEMO_CASES if suite == 'demo' else (*STANDARD_CASES, *STORAGE_CASES, *UI_CASES)
    by_name = {case[0]: case for case in source}
    if len(by_name) != len(source):
        raise ValueError('Ambiguous name in the Android 6 offline allowlist')
    cases = tuple(by_name[name] for name in ANDROID6_CASE_NAMES[suite])
    if suite == 'demo':
        return (*cases, NORMALIZATION_CASE, CALENDAR_CASE, TIMEZONE_CASE)
    return (*cases, ANDROID6_NETWORK_CASE, UNVALIDATED_RECONNECT_CASE,
            PIN_BOUNDARY_CASE, LEGACY_CLIPBOARD_CASE, CERTIFICATE_TRUST_CASE)


def compatibility_cases(suite, api, phase, exchange_only):
    if phase == 'return' or exchange_only:
        return (EXCHANGE_CASE,)
    if phase == 'peer':
        return (NORMALIZATION_CASE, EXCHANGE_CASE)
    if api == 24:
        return ANDROID7_CASES
    cases = android6_cases(suite)
    return (*cases, EXCHANGE_CASE) if phase == 'export' else cases


def select_cases(suite, methods=''):
    """Exact allowlist only; optional retry selects failed/unexecuted methods across batches."""
    all_cases = DEMO_CASES if suite == 'demo' else tuple(case for batch in STANDARD_BATCHES.values() for case in batch)
    cases = DEMO_CASES if suite == 'demo' else STANDARD_BATCHES[suite]
    return filter_retry_cases(cases, all_cases, methods)


def batch_selected(suite, batches):
    """CI_STANDARD_BATCHES unset/all selects every standard batch; otherwise only the named suite."""
    return batches in ('', 'all') or batches == suite


def filter_retry_cases(cases, all_cases, methods):
    if not methods:
        return cases
    requested = methods.split(',')
    if any(not method or method != method.strip() for method in requested) or len(set(requested)) != len(requested):
        raise ValueError('Use unique exact Class#method selectors separated by commas without spaces')
    if not set(requested) <= {case[1] for case in all_cases}:
        raise ValueError('Retry selector is not in the offline allowlist for this flavor')
    return tuple(case for case in cases if case[1] in requested)


def adb(*args, timeout=30, check=True):
    return subprocess.run(['adb', '-s', SERIAL, *args], capture_output=True, timeout=timeout, check=check)


def process_ids(name, api):
    if api == 23:
        return legacy_process_ids(adb('shell', 'ps').stdout.decode(), name)
    return adb('shell', 'pidof', name, check=False).stdout.decode().split()


def verify_compat_avd(api):
    avd = adb('emu', 'avd', 'name').stdout.decode().splitlines()[:1]
    expected = 'aqaqeer-android7' if api == 24 else 'aqaqeer-android6'
    if (avd != [expected]
            or adb('shell', 'getprop', 'ro.kernel.qemu').stdout.strip() != b'1'
            or adb('shell', 'getprop', 'ro.build.version.sdk').stdout.strip() != str(api).encode()):
        raise RuntimeError(f'Expected the named, owned API {api} AVD and owner user')
    owner = (legacy_single_owner(adb('shell', 'pm', 'list', 'users').stdout.decode()) if api == 23
             else adb('shell', 'am', 'get-current-user').stdout.strip() == b'0')
    if not owner:
        raise RuntimeError('Expected owner user on the compatibility AVD')


def verify_android6_installations(api, installations):
    verify_compat_avd(api)
    for package, owned in installations.items():
        identity, _ = installation_identity(package, observation='android6-phase')
        if identity != owned:
            raise RuntimeError('Android 6 phase no longer owns its installation')


def reboot_owned_android6(installations):
    verify_android6_installations(23, installations)
    old_boot = adb('shell', 'cat', '/proc/sys/kernel/random/boot_id').stdout.strip()
    if not re.fullmatch(rb'[a-f0-9-]{36}', old_boot):
        raise RuntimeError('Could not establish boot identity before rebooting the owned Android 6 AVD')
    adb('reboot')
    adb('wait-for-device', timeout=90)
    deadline = time.monotonic() + 90
    while time.monotonic() < deadline:
        ready = adb('shell', 'getprop', 'sys.boot_completed', check=False).stdout.strip()
        new_boot = adb('shell', 'cat', '/proc/sys/kernel/random/boot_id', check=False).stdout.strip()
        if ready == b'1' and new_boot != old_boot and re.fullmatch(rb'[a-f0-9-]{36}', new_boot):
            verify_android6_installations(23, installations)
            return {'bootIdBefore': old_boot.decode(), 'bootIdAfter': new_boot.decode()}
        time.sleep(1)
    raise RuntimeError('Owned Android 6 AVD did not complete a new boot')


def set_android6_font_scale(scale, installations):
    verify_android6_installations(23, installations)
    adb('shell', 'settings', 'put', 'system', 'font_scale', scale)
    stored = adb('shell', 'settings', 'get', 'system', 'font_scale').stdout.strip()
    if stored != scale.encode():
        raise RuntimeError(f'Could not persist font scale {scale} on the owned Android 6 AVD')
    # Android 6 loads the persisted font scale into its activity configuration at boot.
    boot = reboot_owned_android6(installations)
    adb('shell', 'input', 'keyevent', '82')
    config = adb('shell', 'dumpsys', 'activity', 'processes').stdout
    active = re.findall(rb'^[ \t]*mConfiguration: \{([0-9]+\.[0-9]+) ', config, re.M)
    if active != [stored]:
        (OUTPUT / f'android6-font-scale-{scale}-configuration.log').write_bytes(config)
        raise RuntimeError(f'Font scale {scale} is not active in the Android 6 activity configuration')
    return {**boot, 'stored': stored.decode(), 'active': active[0].decode()}


def pin_delay_boundary(command, installations):
    owner = uuid.uuid4().hex
    results = []
    receipt = {}
    for phase in ('arm', 'restart', 'reboot'):
        if phase == 'reboot':
            receipt.update(reboot_owned_android6(installations))
        else:
            verify_android6_installations(23, installations)
        if phase == 'restart':
            adb('shell', 'am', 'force-stop', PACKAGE)
            if process_ids(PACKAGE, 23):
                raise RuntimeError('PIN restart prerequisite failed: the app process is still running')
            receipt['processAbsentBeforeRestart'] = True
        phase_command = [*command[:-1], '-e', 'android6PinPhase', phase, '-e', 'android6PinOwner', owner, command[-1]]
        result = adb(*phase_command, timeout=120, check=False)
        passed = instrumentation_passed(result, PIN_BOUNDARY_CASE[1])
        (OUTPUT / f'android6-pin-{phase}.log').write_bytes(result.stdout + result.stderr)
        results.append({'phase': phase, 'passed': passed})
        (OUTPUT / 'android6-pin-boundary.json').write_text(json.dumps({**receipt, 'phases': results}, indent=2) + '\n')
        if not passed:
            return result
    return result


def transfer_exchange_backup(source, sample, api, installations):
    nonce = uuid.uuid4().hex
    guest_directory = f'/data/local/tmp/aqaqeer-exchange-{nonce}'
    pushed = f'{guest_directory}/sample.aqbak'
    staged = f'files/.aqaqeer-exchange-{nonce}.aqbak'
    incoming = 'files/android6-exchange-in.aqbak'
    prepare = adb('exec-out', 'run-as', PACKAGE, 'sh', '-c',
                  f'mkdir -p files && [ ! -e {incoming} ] && [ ! -e {staged} ] && printf ready')
    if prepare.stdout != b'ready':
        raise RuntimeError('Expected a fresh Android 6 fixture destination')
    create = adb('shell', f'umask 077 && mkdir {guest_directory} && printf created')
    if create.stdout.strip() != b'created':
        raise RuntimeError('Could not create the owned Android 6 fixture transfer directory')

    try:
        adb('push', str(source), pushed)
        # The guest shell reads the pushed file and run-as writes through the guest pipe.
        # Waiting for the marker confirms the destination was closed before reading it back.
        write = shlex.quote(f'umask 077 && cat > {staged} && printf copied')
        copied = adb('shell', f'cat {pushed} | run-as {PACKAGE} sh -c {write}')
        if copied.stdout.strip() != b'copied':
            raise RuntimeError('Could not copy the Android 6 fixture into app storage')
        received = adb('exec-out', 'run-as', PACKAGE, 'cat', staged).stdout
        if received != sample:
            raise RuntimeError(f'Android 6 fixture byte verification failed ({len(sample)} expected, {len(received)} read)')
        placed = adb('exec-out', 'run-as', PACKAGE, 'sh', '-c',
                     f'[ ! -e {incoming} ] && mv {staged} {incoming} && printf placed')
        if placed.stdout != b'placed':
            raise RuntimeError('Could not place the verified Android 6 fixture for restore')
    finally:
        verify_android6_installations(api, installations)
        guest_cleanup = adb('shell', f'rm -f {pushed} && rmdir {guest_directory} && '
                            f'[ ! -e {guest_directory} ] && printf removed', check=False)
        app_cleanup = adb('exec-out', 'run-as', PACKAGE, 'sh', '-c',
                          f'rm -f {staged} && [ ! -e {staged} ] && printf removed', check=False)
        if (guest_cleanup.returncode != 0 or guest_cleanup.stdout.strip() != b'removed'
                or app_cleanup.returncode != 0 or app_cleanup.stdout != b'removed'):
            raise RuntimeError('Android 6 fixture transfer cleanup was incomplete')


def exchange_backup(phase, api, installations, *, after):
    """Transfer only synthetic test backups between fresh AVDs in one runner job."""
    outgoing = phase in ('export', 'peer') if after else False
    incoming = phase in ('peer', 'return') if not after else False
    if not (outgoing or incoming):
        return None
    verify_android6_installations(api, installations)
    directory = Path(os.environ['RUNNER_TEMP']) / 'aqaqeer-android6-exchange'
    directory.mkdir(mode=0o700, exist_ok=True)
    if outgoing:
        remote = 'files/android6-exchange-out.aqbak'
        sample = adb('exec-out', 'run-as', PACKAGE, 'cat', remote).stdout
        if not 0 < len(sample) <= 1_048_576:
            raise RuntimeError('Missing or oversized Android 6 export fixture')
        with (directory / f'from-api{api}.aqbak').open('xb') as target:
            target.write(sample)
        adb('shell', 'run-as', PACKAGE, 'rm', remote)
    else:
        source = directory / f'from-api{35 if api == 23 else 23}.aqbak'
        sample = source.read_bytes()
        if not 0 < len(sample) <= 1_048_576:
            raise RuntimeError('Missing or oversized Android 6 import fixture')
        transfer_exchange_backup(source, sample, api, installations)
    return hashlib.sha256(sample).hexdigest()


def instrumentation_passed(result, method):
    transcript = result.stdout + result.stderr
    expected_class, expected_method = method.split('#')
    return (result.returncode == 0 and bool(re.search(rb'OK \(1 tests?\)', transcript))
            and b'INSTRUMENTATION_CODE: -1' in transcript
            and not re.search(rb'INSTRUMENTATION_STATUS_CODE: -(?:3|4)\b', transcript)
            and ('INSTRUMENTATION_STATUS: class=com.aqaqeer.app.' + expected_class).encode() in transcript
            and ('INSTRUMENTATION_STATUS: test=' + expected_method).encode() in transcript)


def reader_lifecycle(command, name, method, owned):
    phase = READER_LIFECYCLE_CASES[method]
    namespace = 'suite_' + uuid.uuid4().hex
    relative = f'no_backup/{namespace}/reader-lifecycle.txt'
    phase_log = OUTPUT / f'{name}-prepare.log'
    evidence_file = OUTPUT / f'{name}-lifecycle.json'
    receipt = {'mode': phase, 'profile': namespace, 'verifiedBoundary': False}
    evidence_file.write_text(json.dumps(receipt, indent=2) + '\n')

    def phase_command(value):
        return [*command[:-1], '-e', 'readerLifecyclePhase', value, '-e', 'readerLifecycleProfile', namespace, command[-1]]

    def checkpoint():
        result = adb('shell', 'run-as', PACKAGE, 'cat', relative, check=False)
        match = re.fullmatch(rb'([1-9][0-9]*) ([0-9a-f-]{36}) ([0-9]+)\s*', result.stdout)
        return match.groups() if result.returncode == 0 and match else None

    def verify_installation():
        if (adb('shell', 'getprop', 'ro.kernel.qemu').stdout.strip() != b'1'
                or adb('shell', 'am', 'get-current-user').stdout.strip() != b'0'):
            raise RuntimeError('Reader boundary requires the owned emulator and user 0.')
        identity, _ = installation_identity(PACKAGE, observation=f'{name}-boundary')
        if identity != owned:
            raise RuntimeError('Reader boundary no longer owns its installation.')

    if phase == 'kill':
        with phase_log.open('wb') as log:
            prepare = subprocess.Popen(['adb', '-s', SERIAL, *phase_command(phase)], stdout=log, stderr=subprocess.STDOUT)
            try:
                cutoff = time.monotonic() + 50
                ready = checkpoint()
                while ready is None and prepare.poll() is None and time.monotonic() < cutoff:
                    time.sleep(0.25)
                    ready = checkpoint()
                if ready is None or prepare.poll() is not None:
                    raise RuntimeError('Reader process-death fixture did not reach the admitted transport read.')
                pid, work_id, _ = (part.decode() for part in ready)
                verify_installation()
                running = adb('shell', 'pidof', PACKAGE).stdout.decode().split()
                uid = adb('shell', 'run-as', PACKAGE, 'id', '-u').stdout.decode().strip()
                if running != [pid] or uid != owned['userId']:
                    raise RuntimeError('Reader attempt does not belong to the expected PID and app UID.')
                adb('shell', 'run-as', PACKAGE, 'kill', '-9', pid)
                prepare_return = prepare.wait(timeout=20)
                running = adb('shell', 'pidof', PACKAGE, check=False).stdout.decode().split()
                if pid in running:
                    raise RuntimeError('The admitted Reader process is still running after SIGKILL.')
                receipt.update(pid=int(pid), uid=int(uid), workId=work_id, prepareExitCode=prepare_return)
            finally:
                if prepare.poll() is None:
                    prepare.kill()
                    prepare.wait(timeout=5)
    else:
        prepared = adb(*phase_command(phase), timeout=60, check=False)
        phase_log.write_bytes(prepared.stdout + prepared.stderr)
        ready = checkpoint()
        if not instrumentation_passed(prepared, method) or ready is None:
            raise RuntimeError('Reader reboot fixture did not persist an unfinished WorkManager request.')
        pid, work_id, not_before = (part.decode() for part in ready)
        verify_installation()
        boot_id = adb('shell', 'cat', '/proc/sys/kernel/random/boot_id').stdout.decode().strip()
        if not re.fullmatch(r'[a-f0-9-]{36}', boot_id):
            raise RuntimeError('Could not establish the owned AVD boot identity.')
        adb('reboot')
        adb('wait-for-device', timeout=90)
        cutoff = time.monotonic() + 90
        while True:
            complete = adb('shell', 'getprop', 'sys.boot_completed', check=False).stdout.strip() == b'1'
            new_boot_id = adb('shell', 'cat', '/proc/sys/kernel/random/boot_id', check=False).stdout.decode().strip()
            if complete and re.fullmatch(r'[a-f0-9-]{36}', new_boot_id) and new_boot_id != boot_id:
                break
            if time.monotonic() >= cutoff:
                raise RuntimeError('The owned AVD did not return with a new, completed boot.')
            time.sleep(1)
        verify_installation()
        receipt.update(pid=int(pid), workId=work_id, notBeforeMillis=int(not_before), bootIdBefore=boot_id, bootIdAfter=new_boot_id)

    receipt['verifiedBoundary'] = True
    evidence_file.write_text(json.dumps(receipt, indent=2) + '\n')
    return adb(*phase_command('verify'), timeout=215 if phase == 'reboot' else 75, check=False)


def capture_native_startups(name, api):
    adb('shell', 'am', 'force-stop', PACKAGE)
    if process_ids(PACKAGE, api):
        raise RuntimeError('The cold launch requires an absent app process.')
    component = f'{PACKAGE}/com.aqaqeer.app.MainActivity'
    cold_pid = None
    for mode in ('cold', 'warm'):
        remote = f'/sdcard/aqaqeer-launch-{uuid.uuid4().hex}.mp4'
        with (OUTPUT / f'{name}-{mode}-recorder.log').open('wb') as log:
            recorder = subprocess.Popen(['adb', '-s', SERIAL, 'shell', 'screenrecord', '--size', '360x640',
                                         '--bit-rate', '1000000', '--time-limit', '12', remote],
                                        stdout=log, stderr=subprocess.STDOUT)
            try:
                cutoff = time.monotonic() + 4
                while adb('shell', 'test', '-f', remote, check=False).returncode != 0:
                    if recorder.poll() is not None or time.monotonic() >= cutoff:
                        raise RuntimeError('Native startup recorder did not start.')
                    time.sleep(0.2)
                # FLAG_ACTIVITY_NEW_TASK | FLAG_ACTIVITY_CLEAR_TASK works across the selected SDKs.
                result = adb('shell', 'am', 'start', '-W', '-f', '0x10008000',
                             '-a', 'android.intent.action.MAIN', '-c', 'android.intent.category.LAUNCHER',
                             '-n', component, check=False)
                (OUTPUT / f'{name}-{mode}-launch.txt').write_bytes(result.stdout + result.stderr)
                if result.returncode != 0 or b'Status: ok' not in result.stdout:
                    raise RuntimeError(f'Native {mode} launch did not report success.')
                pids = process_ids(PACKAGE, api)
                if len(pids) != 1 or not pids[0].isdigit():
                    raise RuntimeError(f'Native {mode} launch has an ambiguous application process.')
                if mode == 'cold':
                    cold_pid = pids[0]
                elif pids[0] != cold_pid:
                    raise RuntimeError('The warm activity launch did not retain the cold launch PID.')
                if recorder.wait(timeout=20) != 0:
                    raise RuntimeError(f'Native {mode} launch recorder failed.')
                video = OUTPUT / f'{name}-{mode}.mp4'
                adb('pull', remote, str(video))
                with video.open('rb') as stream:
                    if stream.read(8)[4:] != b'ftyp':
                        raise RuntimeError(f'Native {mode} launch recording is invalid.')
                (OUTPUT / f'{name}-{mode}-pid.txt').write_text(pids[0] + '\n')
            finally:
                try:
                    # The guest recorder has a bounded limit even if capture or launch fails.
                    recorder.wait(timeout=15)
                except subprocess.TimeoutExpired:
                    recorder.kill()
                    recorder.wait(timeout=5)
                adb('shell', 'rm', '-f', remote, check=False)


def installation_identity(package, observation='current'):
    details = adb('shell', 'dumpsys', 'package', package).stdout.decode(errors='replace')
    # Keep the raw response even when parsing fails; never relax ownership to proceed.
    (OUTPUT / f'{package}-{observation}-package-dump.txt').write_text(details)
    # Android 15 renamed the package's userId field to appId. Fresh AVDs use user 0.
    identifiers = set(re.findall(r'^\s*(?:userId|appId)=([0-9]+)[ \t]*\r?$', details, re.M))
    if len(identifiers) != 1 or int(next(iter(identifiers))) < 10000:
        raise RuntimeError(f'Missing or ambiguous application UID ownership evidence for {package}')
    identity = {'userId': next(iter(identifiers))}
    for field in ('codePath', 'firstInstallTime', 'lastUpdateTime'):
        values = {value.strip() for value in re.findall(r'^\s*' + field + r'=([^\r\n]+)', details, re.M)}
        if len(values) != 1 or not next(iter(values)):
            raise RuntimeError(f'Missing or ambiguous {field} ownership evidence for {package}')
        identity[field] = next(iter(values))
    if not identity['codePath'].startswith('/data/app/'):
        raise RuntimeError(f'Unexpected installed code path for {package}')
    return identity, details


def require_absent(package):
    probe = adb('shell', 'pm', 'path', package, check=False)
    if probe.returncode not in (0, 1) or probe.stdout.strip() or probe.stderr.strip():
        raise RuntimeError(f'Package must be absent on the fresh AVD: {package}')


def install_api24_apk(path, package):
    transcript = OUTPUT / f'{package}-install.log'
    try:
        result = adb('install', '--no-streaming', '-t', str(path), timeout=120)
    except (subprocess.CalledProcessError, subprocess.TimeoutExpired) as error:
        transcript.write_bytes((error.stdout or b'') + (error.stderr or b''))
        # A timeout leaves the install outcome uncertain. Observe the guest before teardown.
        with (OUTPUT / f'{package}-install-diagnostics.log').open('wb') as diagnostics:
            for command in (
                ('shell', 'getprop', 'sys.boot_completed'),
                ('shell', 'service', 'check', 'package'),
                ('shell', 'pm', 'path', package),
                ('logcat', '-d', '-t', '1000', 'PackageManager:V', 'PackageInstaller:V',
                 'PackageInstallerSession:V', 'installd:V', 'AndroidRuntime:E', '*:S'),
            ):
                diagnostics.write(('adb ' + shlex.join(command) + '\n').encode())
                try:
                    probe = adb(*command, timeout=10, check=False)
                    diagnostics.write(probe.stdout + probe.stderr + f'\nExit {probe.returncode}\n'.encode())
                except (OSError, subprocess.SubprocessError) as probe_error:
                    diagnostics.write((str(probe_error) + '\n').encode())
        raise
    transcript.write_bytes(result.stdout + result.stderr)


def save_results(suite, cases, results, capture_errors):
    finished = {item['case'] for item in results}
    payload = {'suite': suite, 'selected': len(cases), 'completedInvocations': len(results),
               'notExecuted': [method for name, method, _ in cases if name not in finished],
               'cases': results, 'captureErrors': capture_errors}
    temporary = OUTPUT / 'results.json.tmp'
    temporary.write_text(json.dumps(payload, indent=2) + '\n')
    temporary.replace(OUTPUT / 'results.json')


def main():
    global OUTPUT, PACKAGE
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--suite', choices=('demo', 'standard', 'storage', 'sharing', 'ui'), default='demo')
    api_profiles = parser.add_mutually_exclusive_group()
    api_profiles.add_argument('--api23', action='store_true', help='Select the focused offline Android 6 profile')
    api_profiles.add_argument('--api24', action='store_true', help='Select the offline Android 7 boundary checks')
    parser.add_argument('--android6-exchange', choices=('none', 'export', 'peer', 'return'), default='none')
    parser.add_argument('--selection-only', action='store_true', help='Validate selectors and emit has_checks without Android tooling')
    args = parser.parse_args()
    if args.api23 and args.suite not in ANDROID6_CASE_NAMES:
        parser.error('--api23 requires the demo or standard suite')
    if args.api24 and args.suite != 'standard':
        parser.error('--api24 requires the standard suite')
    phase = args.android6_exchange
    if phase != 'none' and (args.suite != 'standard' or args.api24 or args.api23 != (phase == 'export')):
        parser.error('Backup exchange requires Standard, with the Android 6 profile for its first phase only')
    exchange_only = os.environ.get('CI_ANDROID6_EXCHANGE_ONLY', 'false')
    if exchange_only not in ('true', 'false') or (exchange_only == 'true' and phase == 'none'):
        parser.error('CI_ANDROID6_EXCHANGE_ONLY must be false or true with a Standard backup exchange phase')
    batches = os.environ.get('CI_STANDARD_BATCHES', 'all')
    if batches not in ('all', 'standard', 'storage', 'sharing', 'ui'):
        parser.error('CI_STANDARD_BATCHES must be all or one of standard/storage/sharing/ui')
    if phase in ('peer', 'return'):
        OUTPUT /= f'exchange-{phase}'
    retry_methods = ''
    if args.api23 or args.api24 or phase != 'none':
        cases = compatibility_cases(args.suite, 24 if args.api24 else 23, phase, exchange_only == 'true')
        if args.api24:
            retry_methods = os.environ.get('CI_ANDROID7_RETRY_METHODS', '')
            cases = filter_retry_cases(cases, cases, retry_methods)
    else:
        retry_methods = os.environ.get('CI_DEMO_RETRY_METHODS' if args.suite == 'demo' else 'CI_RETRY_METHODS', '')
        cases = select_cases(args.suite, retry_methods)
        if args.suite in STANDARD_BATCHES and not batch_selected(args.suite, batches):
            cases = ()
    if not cases and not retry_methods and batch_selected(args.suite, batches):
        message = f'Expected at least one check for the {args.suite} batch without a retry selector'
        OUTPUT.mkdir(parents=True, exist_ok=True)
        save_results(args.suite, cases, [], [])
        (OUTPUT / 'results.md').write_text(f'Selection failed: {message}.\n')
        parser.error(message)
    if args.selection_only:
        with Path(os.environ['GITHUB_OUTPUT']).open('a') as output:
            output.write('has_checks=' + ('true' if cases else 'false') + '\n')
        if not cases:
            OUTPUT.mkdir(parents=True, exist_ok=True)
            save_results(args.suite, cases, [], [])
        print(f'Selected {len(cases)} checks for {args.suite}; no Android tooling used.')
        return
    flavor = 'demo' if args.suite == 'demo' else 'standard'
    PACKAGE = 'com.aqaqeer.app.demo.debug' if flavor == 'demo' else 'com.aqaqeer.app.debug'
    if not cases:
        OUTPUT.mkdir(parents=True, exist_ok=True)
        save_results(args.suite, cases, [], [])
        print('No retry methods selected for this batch; no device mutation performed.')
        return
    if os.environ.get('GITHUB_ACTIONS') != 'true' or os.environ.get('RUNNER_ENVIRONMENT') != 'github-hosted':
        raise SystemExit('This helper only runs on ephemeral GitHub-hosted runners.')
    if adb('shell', 'getprop', 'ro.kernel.qemu').stdout.strip() != b'1':
        raise SystemExit('Expected the owned emulator; refusing another device.')
    api = int(adb('shell', 'getprop', 'ro.build.version.sdk').stdout.strip())
    if args.api23 or args.api24 or phase != 'none':
        verify_compat_avd(35 if phase == 'peer' else 24 if args.api24 else 23)
    elif api == 23:
        raise SystemExit('Android 6 requires the focused offline profile.')
    elif adb('shell', 'am', 'get-current-user').stdout.strip() != b'0':
        raise SystemExit('Expected user 0 on the owned fresh AVD.')
    OUTPUT.mkdir(parents=True, exist_ok=True)
    results = []
    installations = {}
    capture_errors = []
    provenance = {'serial': SERIAL, 'package': PACKAGE, 'commit': os.environ.get('GITHUB_SHA'),
                  'suite': args.suite, 'runId': os.environ.get('GITHUB_RUN_ID'),
                  'attempt': os.environ.get('GITHUB_RUN_ATTEMPT'), 'job': os.environ.get('GITHUB_JOB'),
                  'selectedMethods': [method for _, method, _ in cases],
                  'api': str(api),
                  'user': 0, 'phase': 'APK inspection', 'apks': {}}
    save_results(args.suite, cases, results, capture_errors)
    try:
        if not cases:
            provenance['phase'] = 'no methods selected in this retry batch'
            return
        for label, pattern in (
            ('application', f'app/build/outputs/apk/{flavor}/debug/*.apk'),
            ('instrumentation', f'app/build/outputs/apk/androidTest/{flavor}/debug/*.apk'),
        ):
            provenance['phase'] = label + ': APK inspection'
            paths = list(ROOT.glob(pattern))
            if len(paths) != 1:
                raise RuntimeError(f'Expected exactly one fresh {label} APK.')
            path = paths[0]
            provenance['apks'][label] = {'path': str(path.relative_to(ROOT)),
                                       'sha256': hashlib.sha256(path.read_bytes()).hexdigest()}
            # A new AVD must not have either package installed. No replacement/uninstall.
            package = PACKAGE if label == 'application' else PACKAGE + '.test'
            tools = build_tools()
            badging = subprocess.run([str(tools / 'aapt'), 'dump', 'badging', str(path)],
                                     capture_output=True, text=True, timeout=30, check=True).stdout
            if not badging.startswith(f"package: name='{package}' "):
                raise RuntimeError(f'Unexpected APK package for {label}')
            signer = subprocess.run([str(tools / 'apksigner'), 'verify', '--print-certs', str(path)],
                                    capture_output=True, text=True, timeout=30, check=True).stdout
            provenance['apks'][label]['signer'] = signer
            require_absent(package)
            provenance[label + 'BeforeInstall'] = 'absent on fresh owned AVD'
            (OUTPUT / 'provenance.json').write_text(json.dumps(provenance, indent=2) + '\n')
            provenance['phase'] = label + ': installation'
            (OUTPUT / 'provenance.json').write_text(json.dumps(provenance, indent=2) + '\n')
            if args.api24:
                install_api24_apk(path, package)
            else:
                adb('install', '-t', str(path), timeout=90)
            provenance['phase'] = label + ': ownership evidence'
            identity, details = installation_identity(package, observation='installed')
            installations[package] = identity
            provenance[label + 'Identity'] = identity
            provenance[label + 'Installation'] = details
            (OUTPUT / 'provenance.json').write_text(json.dumps(provenance, indent=2) + '\n')
        android6_large_text = False
        for name, method, record in cases:
            provenance['phase'] = 'instrumentation: ' + method
            recorder = None
            recorder_log = None
            animation_scales = {}
            remote = f'/sdcard/aqaqeer-ci-{name}.mp4'
            try:
                large_text = method.startswith('CiPresentationUiTest#') or method == CATALOG_UX_VISUAL_CASE
                scale = '1.3' if large_text else '1.0'
                if api == 23 and flavor == 'demo':
                    if large_text != android6_large_text:
                        configuration = set_android6_font_scale(scale, installations)
                        provenance.setdefault('android6FontScaleChanges', []).append(configuration)
                        (OUTPUT / 'provenance.json').write_text(json.dumps(provenance, indent=2) + '\n')
                        android6_large_text = large_text
                else:
                    adb('shell', 'settings', 'put', 'system', 'font_scale', scale)
                if method in KEYBOARD_CASES:
                    # This helper already verified its fresh, owned emulator and user above.
                    adb('shell', 'settings', 'put', 'secure', 'show_ime_with_hard_keyboard', '1')
                    if adb('shell', 'settings', 'get', 'secure', 'show_ime_with_hard_keyboard').stdout.strip() != b'1':
                        raise RuntimeError('Soft-keyboard prerequisite could not be enabled on the owned AVD.')
                    provenance['showImeWithHardKeyboard'] = '1 (read back)'
                    (OUTPUT / 'provenance.json').write_text(json.dumps(provenance, indent=2) + '\n')
                animation_scale = '1.0' if method == ANIMATED_SPLASH_CASE else CATALOG_UX_SWIPE_SCALES.get(method)
                if animation_scale is not None:
                    for setting in ANIMATION_SETTINGS:
                        previous = adb('shell', 'settings', 'get', 'global', setting).stdout.decode().strip()
                        if not re.fullmatch(r'null|\d+(?:\.\d+)?', previous):
                            raise RuntimeError(f'Could not read owned AVD setting {setting}.')
                        animation_scales[setting] = previous
                        adb('shell', 'settings', 'put', 'global', setting, animation_scale)
                        if adb('shell', 'settings', 'get', 'global', setting).stdout.strip() != animation_scale.encode():
                            raise RuntimeError(f'Could not set {setting} to {animation_scale} on the owned AVD.')
                    provenance.setdefault('animationSettings', {})[name] = animation_scale
                if method in SPLASH_CASES:
                    current, _ = installation_identity(PACKAGE, observation=f'{name}-launch')
                    if current != installations[PACKAGE]:
                        raise RuntimeError('Native startup fixture no longer owns the application installation.')
                    try:
                        capture_native_startups(name, api)
                    except (OSError, RuntimeError, subprocess.SubprocessError) as error:
                        capture_errors.append(f'{name}: native startup capture incomplete: {error}')
                if record:
                    recorder_log = (OUTPUT / f'{name}-recorder.log').open('wb')
                    recorder = subprocess.Popen(
                        ['adb', '-s', SERIAL, 'shell', 'screenrecord', '--size', '360x640',
                         '--bit-rate', '1000000', '--time-limit', '45', remote],
                        stdout=recorder_log, stderr=subprocess.STDOUT,
                    )
                command = ['shell', 'am', 'instrument', '-w', '-r', '-e', 'class',
                           'com.aqaqeer.app.' + method, '-e', 'ciEvidence', 'true']
                if large_text:
                    command += ['-e', 'ciTheme', name.split('-')[0].upper()]
                if method == READER_NETWORK_CASE:
                    command += ['-e', 'ownedReaderNetworkFixture', 'true']
                if method in (ANDROID6_NETWORK_CASE[1], UNVALIDATED_RECONNECT_CASE[1], ANDROID7_NETWORK_CASE[1]):
                    command += ['-e', 'ownedAndroid6NetworkFixture', 'true']
                if method == LEGACY_CLIPBOARD_CASE[1]:
                    command += ['-e', 'ownedClipboardFixture', 'true']
                if method == EXCHANGE_CASE[1]:
                    command += ['-e', 'android6ExchangePhase', phase]
                    provenance['importedSampleSha256'] = exchange_backup(phase, api, installations, after=False)
                command += [PACKAGE + '.test/com.aqaqeer.app.SuiteRunner']
                try:
                    if method in READER_LIFECYCLE_CASES:
                        run = reader_lifecycle(command, name, method, installations[PACKAGE])
                    elif method == PIN_BOUNDARY_CASE[1]:
                        run = pin_delay_boundary(command, installations)
                    else:
                        timeout = 525 if method == READER_RETRY_CASE else (120 if flavor == 'demo' else 180)
                        run = adb(*command, timeout=timeout, check=False)
                    transcript = run.stdout + run.stderr
                    passed = instrumentation_passed(run, method)
                    status = 'passed' if passed else 'failed / incomplete instrumentation'
                except subprocess.TimeoutExpired as error:
                    transcript = (error.stdout or b'') + (error.stderr or b'')
                    status = 'timed out'
                    passed = False
                (OUTPUT / f'{name}-instrumentation.log').write_bytes(transcript)
                if passed and method == EXCHANGE_CASE[1]:
                    provenance['exportedSampleSha256'] = exchange_backup(phase, api, installations, after=True)
                results.append({'case': name, 'method': method, 'status': status,
                                'instrumentationExitCode': run.returncode if status != 'timed out' else None})
                save_results(args.suite, cases, results, capture_errors)
                if not passed:
                    try:
                        screenshot = adb('exec-out', 'screencap', '-p').stdout
                        if not screenshot.startswith(b'\x89PNG\r\n\x1a\n'):
                            raise RuntimeError('Invalid screenshot')
                        (OUTPUT / f'{name}-failure.png').write_bytes(screenshot)
                    except (OSError, RuntimeError, subprocess.SubprocessError):
                        capture_errors.append(name + ': failure screenshot unavailable')
                    try:
                        logcat = adb('logcat', '-d', '-t', '2000', timeout=20, check=False)
                        (OUTPUT / f'{name}-logcat.txt').write_bytes(logcat.stdout + logcat.stderr)
                    except (OSError, subprocess.SubprocessError):
                        capture_errors.append(name + ': logcat unavailable')
            finally:
                if recorder is not None:
                    try:
                        # Stop only the recorder whose command line contains our unique path.
                        pids = process_ids('screenrecord', api)
                        for pid in pids:
                            if pid.isdigit():
                                cmdline = adb('shell', 'cat', f'/proc/{pid}/cmdline', check=False).stdout
                                if remote.encode() in cmdline and b'screenrecord' in cmdline:
                                    adb('shell', 'kill', '-INT', pid, check=False)
                        recorder.wait(timeout=10)
                        adb('pull', remote, str(OUTPUT / f'{name}.mp4'))
                        if (OUTPUT / f'{name}.mp4').stat().st_size == 0:
                            raise RuntimeError('Empty recording')
                    except (OSError, RuntimeError, subprocess.SubprocessError):
                        capture_errors.append(name + ': recording unavailable/incomplete')
                    finally:
                        if recorder.poll() is None:
                            recorder.terminate()
                            try:
                                recorder.wait(timeout=5)
                            except subprocess.TimeoutExpired:
                                recorder.kill()
                                recorder.wait(timeout=5)
                        recorder_log.close()
                        adb('shell', 'rm', '-f', remote, check=False)
                # A timed-out instrumentation must not overlap the next case.
                current, _ = installation_identity(PACKAGE)
                if current != installations[PACKAGE]:
                    raise RuntimeError('Installation ownership changed; refusing delayed force-stop.')
                adb('shell', 'am', 'force-stop', PACKAGE)
                for setting, previous in animation_scales.items():
                    if previous == 'null':
                        adb('shell', 'settings', 'delete', 'global', setting)
                    else:
                        adb('shell', 'settings', 'put', 'global', setting, previous)
                if method == READER_NETWORK_CASE:
                    adb('shell', 'cmd', 'power', 'set-mode', '0')
                    adb('shell', 'dumpsys', 'battery', 'reset')
                    airplane = adb('shell', 'settings', 'get', 'global', 'airplane_mode_on').stdout.strip()
                    if airplane == b'1':
                        adb('shell', 'cmd', 'connectivity', 'airplane-mode', 'disable')
                    if adb('shell', 'settings', 'get', 'global', 'airplane_mode_on').stdout.strip() not in {b'0', b'null'}:
                        raise RuntimeError('Could not restore connectivity mode on the owned AVD.')
        provenance['phase'] = 'all selected invocations completed'
    except Exception as error:
        provenance['failure'] = {'type': type(error).__name__, 'message': str(error)}
        raise
    finally:
        # Assertion-time captures are made inside the live Compose activity. Keep the
        # host screenshot as a fallback for setup crashes/timeouts that bypass JUnit.
        try:
            remote_screenshots = f'/sdcard/Android/data/{PACKAGE}/files/ci-visuals'
            # API 23 ADB does not propagate the remote shell exit status.
            probe = adb('shell', f'if [ -d "{remote_screenshots}" ]; then printf present; else printf absent; fi',
                        check=False)
            status = probe.stdout.strip()
            if probe.returncode != 0 or status not in {b'present', b'absent'}:
                capture_errors.append('Screenshot directory could not be checked')
                (OUTPUT / 'ui-screenshot-probe.log').write_bytes(probe.stdout + probe.stderr)
            elif status == b'present':
                pulled = adb('pull', remote_screenshots, str(OUTPUT / 'ui-screenshots'), check=False)
                if pulled.returncode != 0:
                    capture_errors.append('Assertion/success screenshots could not be pulled')
                    (OUTPUT / 'ui-screenshot-pull.log').write_bytes(pulled.stdout + pulled.stderr)
            for theme in ('light', 'dark', 'amoled'):
                case = next((item for item in results if item['case'] == theme + '-large-arabic'), None)
                if case and case['status'] == 'passed':
                    for screen in ('home', 'detail'):
                        png = OUTPUT / 'ui-screenshots' / f'{theme}-large-arabic-{screen}.png'
                        if not png.is_file() or not png.read_bytes().startswith(b'\x89PNG\r\n\x1a\n'):
                            capture_errors.append(f'{theme}: {screen} screenshot missing/invalid')
                case = next((item for item in results if item['case'] == theme + '-catalog-ux'), None)
                if case and case['status'] == 'passed':
                    for screen in ('removed', 'show-all'):
                        png = OUTPUT / 'ui-screenshots' / f'catalog-ux-{theme}-{screen}.png'
                        if not png.is_file() or not png.read_bytes().startswith(b'\x89PNG\r\n\x1a\n'):
                            capture_errors.append(f'catalog UX {theme}: {screen} screenshot missing/invalid')
            adb('shell', 'settings', 'put', 'system', 'font_scale', '1.0', check=False)
        except (OSError, subprocess.SubprocessError):
            capture_errors.append('Final screenshot collection/font-scale cleanup incomplete')
        (OUTPUT / 'provenance.json').write_text(json.dumps(provenance, indent=2) + '\n')
        save_results(args.suite, cases, results, capture_errors)
        lines = [f'### {args.suite.title()} emulator results', '',
                 'Last phase: ' + provenance['phase'],
                 *(['Runner/setup failure: ' + provenance['failure']['message']] if 'failure' in provenance else []),
                 *[f'- {r["case"]}: {r["status"]}' for r in results],
                 *[f'- Capture limitation: {message}' for message in capture_errors], '',
                 ('Download the compatibility artifacts within one day.' if args.api23 or args.api24 or phase != 'none' else
                  f'Download {"emulator-standard-functional" if flavor == "standard" else "emulator-evidence"} artifacts within one day; GitHub storage quota can block uploads.'),
                 ('Standard cases retain instrumentation logs and failure PNG/logcat fallbacks. Splash cases also retain cold and warm launch clips.' if flavor == 'standard' else 'Clips cover at most the first 45 seconds of each UI case. ui-screenshots holds live-activity captures; host failure PNGs are post-instrumentation fallbacks.')]
        (OUTPUT / 'results.md').write_text('\n'.join(lines) + '\n')
    if len(results) != len(cases) or any(r['status'] != 'passed' for r in results) or capture_errors:
        raise SystemExit(1)


if __name__ == '__main__':
    main()
