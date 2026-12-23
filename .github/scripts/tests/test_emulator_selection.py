"""Offline selector contracts; no SDK, emulator, network, Gradle or real package mutation."""
import importlib.util
import json
import os
from pathlib import Path
import subprocess
from subprocess import CompletedProcess
import sys
import tempfile
import unittest
from unittest.mock import patch

ROOT = Path(__file__).resolve().parents[3]
sys.path.insert(0, str(ROOT / '.github/scripts'))
spec = importlib.util.spec_from_file_location('emulator_selection', ROOT / '.github/scripts/run-emulator-checks.py')
runner = importlib.util.module_from_spec(spec)
spec.loader.exec_module(runner)


class EmulatorSelectionTest(unittest.TestCase):
    def test_exchange_scope_keeps_default_cases_and_selects_one_method_per_retry_leg(self):
        self.assertEqual(13, len(runner.compatibility_cases('demo', 23, 'none', False)))
        export = runner.compatibility_cases('standard', 23, 'export', False)
        self.assertEqual(14, len(export))
        self.assertEqual(runner.EXCHANGE_CASE, export[-1])
        self.assertEqual((runner.NORMALIZATION_CASE, runner.EXCHANGE_CASE),
                         runner.compatibility_cases('standard', 35, 'peer', False))
        self.assertEqual((runner.EXCHANGE_CASE,), runner.compatibility_cases('standard', 23, 'return', False))
        for api, phase in ((23, 'export'), (35, 'peer'), (23, 'return')):
            with self.subTest(api=api, phase=phase):
                self.assertEqual((runner.EXCHANGE_CASE,), runner.compatibility_cases('standard', api, phase, True))

    def test_api24_boundary_selects_platform_network_boot_count_and_legacy_ui_and_crypto(self):
        methods = {case[1] for case in runner.compatibility_cases('standard', 24, 'none', False)}
        self.assertEqual({
            'ViewModelInstrumentedTest#android7ViewModelUsesDefaultNetworkCallback',
            'Android6CompatibilityInstrumentedTest#android7PinDelayUsesPlatformBootCount',
            'EnvelopeInstrumentedTest#androidProviderReadsAllPublicVectorsIncludingExactUnicodePassphrase',
            'LaunchSplashUiTest#readyDestinationTakesOverDuringSplashWithCurrentAnimationSetting',
            'Android6PresentationUiTest#arabicCalendarPreservesTypedEarlyDatesAndRoundTripsLeapDay',
            'Android6PresentationUiTest#timezoneSearchAcceptsArabicCityAndTechnicalId',
            'TelegramCertificateTrustInstrumentedTest#missingTrustAnchorUsesSpecificMessageAndOtherFailuresStayGeneric',
        }, methods)

    def test_exchange_rejects_a_byte_mismatch_before_placing_the_restore_input(self):
        with tempfile.TemporaryDirectory() as directory, \
             patch.object(runner, 'verify_android6_installations') as ownership, \
             patch.object(runner, 'adb') as adb, patch.dict(os.environ, {'RUNNER_TEMP': directory}):
            source = Path(directory) / 'aqaqeer-android6-exchange' / 'from-api23.aqbak'
            source.parent.mkdir()
            source.write_bytes(b'synthetic\x00bytes')
            adb.side_effect = [CompletedProcess([], 0, stdout, b'') for stdout in
                               (b'ready', b'created', b'', b'copied', b'synthetic\x00byte!', b'removed', b'removed')]
            installations = {runner.PACKAGE: {'userId': '10001'}}
            with self.assertRaisesRegex(RuntimeError, 'fixture byte verification failed'):
                runner.exchange_backup('peer', 35, installations, after=False)
            self.assertEqual(2, ownership.call_count)
            self.assertEqual(7, adb.call_count)
            self.assertFalse(any('printf placed' in str(call) for call in adb.call_args_list))
            self.assertTrue(all('printf removed' in str(call) for call in adb.call_args_list[-2:]))

    def test_default_selection_preserves_all_four_disjoint_standard_batches(self):
        combined = []
        for name, cases in runner.STANDARD_BATCHES.items():
            self.assertEqual(cases, runner.select_cases(name))
            self.assertTrue(cases)
            combined.extend(case[1] for case in cases)
        self.assertEqual(299, len(combined))
        self.assertEqual(len(combined), len(set(combined)))

    def test_standard_batches_filter_skips_unselected_suites(self):
        self.assertTrue(runner.batch_selected('ui', 'all'))
        self.assertTrue(runner.batch_selected('ui', ''))
        self.assertTrue(runner.batch_selected('ui', 'ui'))
        self.assertFalse(runner.batch_selected('standard', 'ui'))
        for suite, expected in (('standard', 'false'), ('ui', 'true')):
            with tempfile.NamedTemporaryFile('w', delete=False) as output:
                path = output.name
            env = {**os.environ, 'CI_STANDARD_BATCHES': 'ui', 'GITHUB_OUTPUT': path}
            subprocess.run([sys.executable, '.github/scripts/run-emulator-checks.py', '--suite', suite,
                            '--selection-only'], cwd=ROOT, env=env, check=True, capture_output=True, text=True)
            self.assertIn(f'has_checks={expected}', Path(path).read_text())

    def test_recent_product_and_ui_updates_are_explicitly_selectable(self):
        required = {
            'RecentUiUpdatesTest#clearingFiltersPreservesHomeSectionAndGrouping',
            'CsvReportsInstrumentedTest#manualVariantsSaveWithoutConfirmationButExactProductsStillRequireReview',
            'CsvReportsInstrumentedTest#csvProductVariantsCommitAsIndependentRecordsWithoutDuplicateChoices',
            'CsvReportsInstrumentedTest#newlyIntroducedExactVariantIsRejectedAtCommitWithoutPartialMutation',
            'RecentUiUpdatesTest#clearFiltersLivesInsideSearchAndPreservesQueryInBothFieldVariants',
            'RecentUiUpdatesTest#pharmacyTitleTimeAndPublishStayCenteredAndDoNotOverlapAtLargeRtlText',
            'RecentUiUpdatesTest#sectionTitlesStayCenteredWhenSearchMatchesChange',
            'RecentUiUpdatesTest#readerGuideIsARegularScrollablePageWithAllTwentyHeadings',
            'RecentUiUpdatesTest#welcomeKeepsRestoreInAdminAreaAndGuideAtTheBottom',
            'RecentUiUpdatesTest#aboutKeepsVersionAndContactWithoutRepeatingTheWordmarkTitleOrLegend',
            'RecentUiUpdatesTest#dosageGroupingCollapsesWithoutHidingOtherFormsOrLosingSearch',
            'ViewModelInstrumentedTest#publicationActionsPrecedeChangesAndRetainPauseAndBusyGuards',
            'CatalogUxUiTest#removedPreviewShowsAllAndDismissalResetsForChangedNames',
            'CatalogUxUiTest#whatsNewEmptyActionKeepsSearchAndOtherFilters',
            'CatalogUxUiTest#pullShowsAppliedUnchangedAndFailureWithSavedData',
            'CatalogUxUiTest#firstRefreshRequiresConnectionAndOfflineSearchUsesSavedCatalog',
            'CatalogUxUiTest#publicationButtonExposesFourStatesWithPendingCount',
            'CatalogUxUiTest#quickSaveOutlinesOnlyCommittedCardWithoutMovingIt',
            'CatalogUxUiTest#sectionSwipesSlideInBothDirectionsWithAnimationsEnabled',
            'CatalogUxUiTest#sectionSwipesSwitchWithoutOffsetWithAnimationsDisabled',
            'ViewModelInstrumentedTest#sameScientificNameDetailRespectsReaderStockAndBackNavigation',
            'ViewModelInstrumentedTest#editAvailabilityHintWrapsAboveImmediateChoicesAtLargeArabicText',
            'SnapshotRefreshInstrumentedTest#refreshCommitsFourRemovedNamesAndKeepsThemAcrossUnchangedAndFailedReads',
            'CatalogUxUiTest#fullRemovalDialogClosesWhenARefreshLeavesOnlyThreeNames',
            'CatalogUxUiTest#sectionSwipesRespectDrawerEdgeShortDragsAndSectionBoundaries',
            'ViewModelInstrumentedTest#completedPullDoesNotLeakAcrossHomeVisitsAndButtonRefreshUsesSnackbar',
            'ViewModelInstrumentedTest#immediateStockSaveKeepsStrengthDraftUntilFooterSave',
            'FetchedChangesInstrumentedTest#deletingAPreviouslyChangedMedicationMovesItToRemovalsOnly',
            'FetchedChangesInstrumentedTest#reopeningPreviouslySavedMarkersKeepsOnlyTheRemovalForTheSameMedication',
        }
        selected = [case[1] for batch in runner.STANDARD_BATCHES.values() for case in batch]
        self.assertTrue(required.issubset(selected))
        for method in required:
            matches = [case[1] for batch in runner.STANDARD_BATCHES for case in runner.select_cases(batch, method)]
            self.assertEqual([method], matches)
        demo = {case[1] for case in runner.DEMO_CASES}
        self.assertTrue({
            'BottomPlacementSettingsUiTest#dosageFormGroupingPersistsAcrossRecreationAndCanBeDisabled',
            'BottomPlacementSettingsUiTest#readerGuideOpensFromDrawerSurvivesRecreationAndBackReturnsHome',
        }.issubset(demo))

    def test_exact_retry_keeps_only_requested_methods_in_their_original_batch(self):
        first = runner.STORAGE_CASES[0][1]
        second = runner.UI_CASES[-1][1]
        requested = first + ',' + second
        self.assertEqual([first], [case[1] for case in runner.select_cases('storage', requested)])
        self.assertEqual([second], [case[1] for case in runner.select_cases('ui', requested)])
        self.assertFalse(runner.select_cases('standard', requested))

    def test_whole_app_follow_up_selects_only_requested_cases_per_batch_and_flavor(self):
        expected = {
            'standard': [
                'CsvReportsInstrumentedTest#correctedRetryDocumentImportsOnlyThePreviouslyFailedRow',
                'ReportExportsInstrumentedTest#exportFromAnOpenPreviewKeepsItsPublishedDataAfterTheNextPublish',
            ],
            'storage': ['BackupRestoreInstrumentedTest#snoozeWithoutAnExportPersistsOnReopenAndReschedulesTheReminder'],
            'sharing': [
                'ConnectionVerificationInstrumentedTest#restagingAConnectionFileInvalidatesCommandsForTheDiscardedFile',
                'PharmacySharingInstrumentedTest#lostMediaReplacementResponseAcknowledgesOnlyPublishedEditsAfterReopen',
            ],
            'ui': [
                'AdminHistoryInstrumentedTest#historyDateIncludesTheWholePharmacyDayWhenClocksGoBack',
                'AdminHistoryInstrumentedTest#leavingSharedPharmacyClearsItsWorkAndSectionButPreservesInstallation',
            ],
        }
        requested = ','.join(method for methods in expected.values() for method in methods)
        for batch, methods in expected.items():
            with self.subTest(batch=batch):
                self.assertEqual(methods, [case[1] for case in runner.select_cases(batch, requested)])
        demo = 'DemoParityInstrumentedTest#leavingDemoInvalidatesCsvResultsForTheNextWorkspace'
        self.assertEqual([demo], [case[1] for case in runner.select_cases('demo', demo)])
        with self.assertRaises(ValueError):
            runner.select_cases('demo', requested)
        with self.assertRaises(ValueError):
            runner.select_cases('standard', demo)

    def test_unknown_malformed_duplicate_and_shell_like_values_are_rejected(self):
        valid = runner.STORAGE_CASES[0][1]
        for methods in ('Missing#method', valid + ',' + valid, valid + ',', ',' + valid,
                        ' ' + valid, valid + '\n', valid + ';echo unsafe', '*', valid + ', Missing#method'):
            with self.subTest(methods=methods), self.assertRaises(ValueError):
                runner.select_cases('storage', methods)

    def test_live_and_dedicated_recovery_campaigns_are_absent_from_ordinary_batches(self):
        selected = [case[1] for cases in runner.STANDARD_BATCHES.values() for case in cases]
        self.assertFalse(any('realTelegram' in method or '#phase' in method or
                             method.startswith('AcceptanceResource') for method in selected))

    def test_reader_lifecycle_scenarios_select_only_the_standard_sharing_batch(self):
        for method in runner.READER_LIFECYCLE_CASES:
            with self.subTest(method=method):
                self.assertEqual([method], [case[1] for case in runner.select_cases('sharing', method)])
                self.assertFalse(runner.select_cases('ui', method))
                with self.assertRaises(ValueError):
                    runner.select_cases('demo', method)

    def test_demo_selection_retains_repeated_theme_invocations(self):
        cases = runner.select_cases('demo')
        self.assertEqual(24, len(cases))
        self.assertEqual(20, len({case[1] for case in cases}))
        self.assertEqual(3, sum(case[1].startswith('CiPresentationUiTest#') for case in cases))
        self.assertEqual(
            ['light-catalog-ux', 'dark-catalog-ux', 'amoled-catalog-ux'],
            [case[0] for case in runner.select_cases('demo', runner.CATALOG_UX_VISUAL_CASE)],
        )

    def test_demo_retry_selects_exact_methods_and_preserves_theme_variants(self):
        search = 'HomeUiTest#searchIsReachableDoesNotAutofocusAndClearRestoresBrowsing'
        self.assertEqual([search], [case[1] for case in runner.select_cases('demo', search)])
        theme = 'CiPresentationUiTest#arabicLargeTextThemeAndRecreationRemainUsable'
        self.assertEqual(3, len(runner.select_cases('demo', theme)))
        with self.assertRaises(ValueError):
            runner.select_cases('demo', runner.STORAGE_CASES[0][1])
        with self.assertRaises(ValueError):
            runner.select_cases('storage', search)

    def test_demo_retry_environment_reaches_selection_before_device_access(self):
        method = runner.DEMO_CASES[0][1]
        with patch.dict(os.environ, {'CI_DEMO_RETRY_METHODS': method}), \
             patch.object(sys, 'argv', ['runner']), \
             patch.object(runner, 'select_cases', return_value=()) as select, \
             tempfile.TemporaryDirectory() as directory, patch.object(runner, 'OUTPUT', Path(directory)), \
             patch.object(runner, 'adb') as adb:
            runner.main()
            select.assert_called_once_with('demo', method)
            adb.assert_not_called()

    def test_selection_only_reports_empty_and_matching_batches_without_device_or_gradle(self):
        method = runner.STORAGE_CASES[0][1]
        with tempfile.TemporaryDirectory() as directory, patch.object(runner, 'OUTPUT', Path(directory)), \
             patch.object(runner, 'adb') as adb, patch.object(runner.subprocess, 'run') as command:
            output = Path(directory) / 'github-output'
            for suite, expected in (('storage', 'true'), ('ui', 'false')):
                with patch.dict(os.environ, {'CI_RETRY_METHODS': method, 'GITHUB_OUTPUT': str(output)}), \
                     patch.object(sys, 'argv', ['runner', '--suite', suite, '--selection-only']):
                    runner.main()
                self.assertEqual('has_checks=' + expected, output.read_text().splitlines()[-1])
            adb.assert_not_called(); command.assert_not_called()

    def test_nonmatching_retry_batch_records_zero_selected_without_adb_calls(self):
        method = runner.STORAGE_CASES[0][1]
        with tempfile.TemporaryDirectory() as directory, patch.object(runner, 'OUTPUT', Path(directory)), \
             patch.dict(os.environ, {'CI_RETRY_METHODS': method}), \
             patch.object(sys, 'argv', ['runner', '--suite', 'ui']), patch.object(runner, 'adb') as adb:
            runner.main()
            result = json.loads((Path(directory) / 'results.json').read_text())
            self.assertEqual(0, result['selected'])
            self.assertEqual([], result['cases'])
            adb.assert_not_called()

    def test_empty_default_batch_fails_before_device_access(self):
        for flags, selection in ((['--suite', 'storage'], 'select_cases'),
                                 (['--suite', 'standard', '--api23'], 'compatibility_cases')):
            for selection_only in ([], ['--selection-only']):
                with self.subTest(flags=flags, selection_only=selection_only), \
                     tempfile.TemporaryDirectory() as directory, patch.object(runner, 'OUTPUT', Path(directory)), \
                     patch.dict(os.environ, {}, clear=True), \
                     patch.object(sys, 'argv', ['runner', *flags, *selection_only]), \
                     patch.object(runner, selection, return_value=()), patch.object(runner, 'adb') as adb, \
                     self.assertRaises(SystemExit) as error:
                    runner.main()
                self.assertEqual(2, error.exception.code)
                adb.assert_not_called()


if __name__ == '__main__':
    unittest.main()
