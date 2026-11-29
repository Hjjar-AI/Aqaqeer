"""Offline recovery selection contracts; importing the campaign never executes it."""
import importlib.util
import json
from pathlib import Path
import unittest
import os
import sys
import tempfile
from unittest.mock import patch, Mock

ROOT = Path(__file__).resolve().parents[3]
spec = importlib.util.spec_from_file_location('prepare_recovery', ROOT / '.github/scripts/prepare-recovery.py')
selection = importlib.util.module_from_spec(spec)
spec.loader.exec_module(selection)


class RecoverySelectionTest(unittest.TestCase):
    def test_default_includes_restore_export_and_remaining_maintenance_boundaries(self):
        names = selection.selected_scenarios('')
        self.assertEqual(len(names), len(set(names)))
        for name in ('empty:none', 'configured:repeat_activation', 'export:export_after_close',
                     'maintenance:maintenance_preparing', 'maintenance:maintenance_after_active',
                     'maintenance:maintenance_during_cleanup'):
            self.assertIn(name, names)

    def test_exact_failed_scenario_retry_does_not_select_other_cases(self):
        name = 'maintenance:maintenance_during_cleanup'
        self.assertEqual([name], selection.selected_scenarios(name))

    def test_unknown_duplicate_whitespace_and_shell_text_are_rejected(self):
        for value in ('unknown', 'empty:none,empty:none', ' empty:none', 'empty:none,', 'empty:none;echo'):
            with self.assertRaises(ValueError):
                selection.selected_scenarios(value)


    def test_resource_only_retry_omits_recovery_scenarios_and_retains_exact_method(self):
        self.assertEqual([], selection.selected_scenarios('none'))
        method = 'measuredLegacyHistoryRestoresBelowBackupCap'
        self.assertEqual([method], selection.selected_resources(method))
        self.assertEqual(list(selection.campaign.RESOURCE_METHODS), selection.selected_resources(''))
        for value in ('unknown', method + ',' + method, ' ' + method, method + ',', method + ';echo'):
            with self.subTest(value=value), self.assertRaises(ValueError):
                selection.selected_resources(value)

    def test_resource_only_preparation_and_execution_keep_exact_retry_without_device_effects(self):
        method = 'measuredLegacyHistoryRestoresBelowBackupCap'
        environment = {'GITHUB_ACTIONS': 'true', 'RUNNER_ENVIRONMENT': 'github-hosted',
                       'CI_RECOVERY_SCENARIOS': 'none', 'CI_RECOVERY_RESOURCES': 'true',
                       'CI_RECOVERY_RESOURCE_METHODS': method}
        with tempfile.TemporaryDirectory() as directory, patch.object(selection, 'ROOT', Path(directory)), \
             patch.dict(os.environ, environment), patch.object(sys, 'argv', ['prepare-recovery']):
            selection.main()
            (Path(directory) / 'ci-output/recovery/avd-heap.json').write_text(json.dumps(
                {'avdId': 'aqaqeer-recovery', 'configuredVmHeapSizeMiB': 384}))
            with patch.object(sys, 'argv', ['prepare-recovery', '--run']), \
                 patch.object(selection.subprocess, 'run', return_value=Mock(returncode=0)) as run, \
                 self.assertRaises(SystemExit) as result:
                selection.main()
            self.assertEqual(0, result.exception.code)
            command = run.call_args.args[0]
            self.assertIn('--resources-only', command)
            self.assertNotIn('--only', command)
            self.assertEqual(method, command[command.index('--resource-method') + 1])
            self.assertIn('--hosted-emulator', command)
            with patch.dict(os.environ, {'CI_RECOVERY_RESOURCES': 'false'}), self.assertRaises(ValueError):
                selection.main()

    def test_runtime_heap_setup_refuses_foreign_avd_before_mutation_and_records_restart(self):
        calls = []; values = {'heap': '192m', 'pid': '100'}
        def adb(*args, **kwargs):
            calls.append(args)
            output = ''
            if args == ('shell', 'getprop', 'ro.kernel.qemu'): output = '1'
            elif args == ('emu', 'avd', 'name'): output = values.get('avd', 'aqaqeer-recovery')
            elif args == ('shell', 'am', 'get-current-user'): output = '0'
            elif args == ('shell', 'id', '-u'): output = '0'
            elif args == ('shell', 'getprop', 'dalvik.vm.heapgrowthlimit'): output = values['heap']
            elif args == ('shell', 'pidof', 'zygote64'): output = values['pid']
            elif args == ('shell', 'setprop', 'dalvik.vm.heapgrowthlimit', '384m'): values['heap'] = '384m'
            elif args == ('shell', 'setprop', 'ctl.restart', 'zygote'): values['pid'] = '200'
            elif args == ('shell', 'pm', 'path', 'android'): output = 'package:/system/framework/framework-res.apk'
            return Mock(stdout=output, returncode=0)
        with patch.dict(os.environ, {'GITHUB_ACTIONS': 'true', 'RUNNER_ENVIRONMENT': 'github-hosted'}):
            values['avd'] = 'foreign'
            with self.assertRaises(RuntimeError):
                selection.campaign.configure_hosted_resource_heap(adb, 'emulator-5554')
            self.assertNotIn(('root',), calls)
            self.assertFalse(any('setprop' in call for call in calls))
            values['avd'] = 'aqaqeer-recovery'
            receipt = selection.campaign.configure_hosted_resource_heap(adb, 'emulator-5554')
            self.assertEqual('192m', receipt['growthLimitBefore'])
            self.assertEqual('384m', receipt['growthLimitAfter'])
            self.assertNotEqual(receipt['zygotePidBefore'], receipt['zygotePidAfter'])

    def test_owned_avd_configuration_sets_real_vm_heap_key_and_preserves_other_settings(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory); avd = root / 'aqaqeer-recovery.avd'; avd.mkdir()
            config = avd / 'config.ini'
            registration = root / 'aqaqeer-recovery.ini'
            registration.write_text(f'path={avd.resolve()}\n')
            config.write_text('AvdId=aqaqeer-recovery\nvm.heapSize=192\nhw.heapSize=384M\nhw.ramSize=1536\n')
            receipt = selection.configure_avd(root)
            self.assertEqual(384, receipt['configuredVmHeapSizeMiB'])
            self.assertEqual('AvdId=aqaqeer-recovery\nhw.ramSize=1536\nvm.heapSize=384\n', config.read_text())
            config.write_text('vm.heapSize = 192\nhw.ramSize=1536\n')
            selection.configure_avd(root)
            self.assertEqual('hw.ramSize=1536\nvm.heapSize=384\n', config.read_text())
            registration.write_text('path=/unexpected/other.avd\n')
            with self.assertRaises(ValueError):
                selection.configure_avd(root)
            registration.write_text(f'path={avd.resolve()}\n')
            config.write_text('AvdId=other\nvm.heapSize=192\n')
            with self.assertRaises(ValueError):
                selection.configure_avd(root)
            self.assertEqual('AvdId=other\nvm.heapSize=192\n', config.read_text())
            config.unlink(); actual = root / 'unowned.ini'; actual.write_text('AvdId=aqaqeer-recovery\n')
            config.symlink_to(actual)
            with self.assertRaises(ValueError):
                selection.configure_avd(root)
            self.assertEqual('AvdId=aqaqeer-recovery\n', actual.read_text())
