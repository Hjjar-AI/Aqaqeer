"""Launch a throwaway-signed release only on this workflow's owned ephemeral emulator."""
import hashlib
import json
import os
from pathlib import Path
import re
import subprocess
import sys
import tempfile
import time

from android_config import build_tools
from emulator_compat import legacy_process_ids, legacy_single_owner

PACKAGE = 'com.aqaqeer.app'
SERIAL = 'emulator-5554'
AVD = 'aqaqeer-release-smoke'
OUTPUT = Path('ci-output/release-smoke')
PHASE = 'initialization'


def run(arguments, binary=False):
    result = subprocess.run(arguments, capture_output=True, text=not binary, timeout=60)
    if result.returncode:
        raise ValueError('Smoke command failed; no startup pass claimed')
    return result.stdout


def adb(*arguments, binary=False):
    return run(['adb', '-s', SERIAL, *arguments], binary=binary)


def emulator_identity():
    if (os.environ.get('GITHUB_ACTIONS') != 'true' or os.environ.get('RUNNER_ENVIRONMENT') != 'github-hosted'
            or adb('shell', 'getprop', 'ro.kernel.qemu').strip() != '1'
            or adb('emu', 'avd', 'name').splitlines()[:1] != [AVD]):
        raise ValueError('Owned GitHub-hosted emulator required; physical/local devices forbidden')
    api = int(adb('shell', 'getprop', 'ro.build.version.sdk').strip())
    if api not in (23, 35) or str(api) != os.environ.get('CI_SMOKE_API', '35'):
        raise ValueError('Unexpected API level for release smoke')
    owner = (legacy_single_owner(adb('shell', 'pm', 'list', 'users')) if api == 23
             else adb('shell', 'am', 'get-current-user').strip() == '0')
    if not owner:
        raise ValueError('Expected only the owner user on the release smoke AVD')
    return api


def package_paths():
    # Android's pm returns 1, without output, for an absent package. Device/transport
    # errors remain errors; they must never be mistaken for successful cleanup.
    result = subprocess.run(['adb', '-s', SERIAL, 'shell', 'pm', 'path', PACKAGE],
                            capture_output=True, text=True, timeout=60)
    if result.returncode == 1 and not result.stdout.strip() and not result.stderr.strip():
        return []
    if result.returncode or result.stderr.strip():
        raise ValueError('Package lookup failed; absence is unconfirmed')
    paths = result.stdout.strip().splitlines()
    if any(not path.startswith('package:/data/app/') for path in paths):
        raise ValueError('Unexpected package path response')
    return paths


def progress(value):
    global PHASE
    PHASE = value
    OUTPUT.mkdir(parents=True, exist_ok=True)
    (OUTPUT / 'progress.json').write_text(json.dumps({'phase': value, 'serial': SERIAL, 'avd': AVD,
        'run': os.environ.get('GITHUB_RUN_ID'), 'sourceCommit': os.environ.get('GITHUB_SHA')}, indent=2) + '\n')


def installed_identity(api):
    paths = package_paths()
    if len(paths) != 1 or not paths[0].startswith('package:/data/app/'):
        raise ValueError('Unexpected installed APK path/set')
    if api == 23:
        dump = adb('shell', 'dumpsys', 'package', PACKAGE)
        package_name = re.escape(PACKAGE)
        if not re.search(rf'^\s*Package \[{package_name}\] ', dump, re.MULTILINE):
            raise ValueError('Package dump did not identify the installed package')
        uids = set(re.findall(r'^\s*userId=([0-9]+)[ \t]*$', dump, re.MULTILINE))
    else:
        listed = adb('shell', 'cmd', 'package', 'list', 'packages', '-U', PACKAGE).strip()
        uids = set(re.findall(r'^package:com\.aqaqeer\.app uid:([0-9]+)$', listed, re.MULTILINE))
    if len(uids) != 1 or int(next(iter(uids))) < 10000:
        raise ValueError('Unexpected package UID identity')
    return dict(path=paths[0], uid=next(iter(uids)), sha256=hashlib.sha256(adb('exec-out', 'cat', paths[0][8:], binary=True)).hexdigest())


def app_process(api):
    if api == 23:
        return ' '.join(legacy_process_ids(adb('shell', 'ps'), PACKAGE))
    return adb('shell', 'pidof', PACKAGE).strip()


def app_logs(api, pid):
    if api > 23:
        return adb('logcat', '-d', '--pid=' + pid, '-v', 'threadtime')
    # Marshmallow logcat lacks --pid. Match the process column in threadtime format.
    process = re.compile(rf'^\d\d-\d\d \d\d:\d\d:\d\d\.\d+\s+{pid}\s+\d+\s')
    return '\n'.join(line for line in adb('logcat', '-d', '-v', 'threadtime').splitlines() if process.match(line)) + '\n'


def main():
    global PHASE
    OUTPUT.mkdir(parents=True, exist_ok=True)
    progress('verify owned emulator')
    api = emulator_identity()
    progress('verify package absence before installation')
    if package_paths():
        raise ValueError('Existing installation must be preserved')
    progress('select inspected universal APK')
    candidates = list(Path('smoke-apks').glob('*universal*.apk'))
    if len(candidates) != 1:
        raise ValueError('Expected one universal release APK')
    source = candidates[0]
    tools = build_tools()
    receipt = dict(serial=SERIAL, avd=AVD, api=api, package=PACKAGE, sourceCommit=os.environ['GITHUB_SHA'],
                   run=os.environ['GITHUB_RUN_ID'], attempt=os.environ['GITHUB_RUN_ATTEMPT'], startup='unexecuted', cleanup='unexecuted')
    installed = None
    with tempfile.TemporaryDirectory(dir=os.environ['RUNNER_TEMP'], prefix='release-smoke-') as temporary:
        key = Path(temporary) / 'smoke.keystore'
        signed = Path(temporary) / 'smoke.apk'
        environment = dict(os.environ, AQAQEER_SMOKE_PASSWORD='throwaway-ephemeral-only')
        progress('generate throwaway key')
        generated = subprocess.run(['keytool', '-genkeypair', '-keystore', str(key), '-alias', 'smoke',
                                    '-storepass:env', 'AQAQEER_SMOKE_PASSWORD', '-keypass:env', 'AQAQEER_SMOKE_PASSWORD',
                                    '-keyalg', 'RSA', '-keysize', '2048', '-validity', '2', '-dname', 'CN=Aqaqeer CI smoke'],
                                   env=environment, capture_output=True, timeout=60)
        if generated.returncode:
            raise ValueError('Throwaway key generation failed')
        progress('sign throwaway startup APK')
        result = subprocess.run([str(tools / 'apksigner'), 'sign', '--ks', str(key), '--ks-key-alias', 'smoke',
                                 '--ks-pass', 'env:AQAQEER_SMOKE_PASSWORD', '--key-pass', 'env:AQAQEER_SMOKE_PASSWORD',
                                 '--v4-signing-enabled', 'false', '--out', str(signed), str(source)],
                                env=environment, capture_output=True, timeout=60)
        if result.returncode:
            raise ValueError('Throwaway signing failed')
        signer = run([str(tools / 'apksigner'), 'verify', '--print-certs', str(signed)])
        if api == 23:
            verified = run([str(tools / 'apksigner'), 'verify', '--verbose', '--min-sdk-version', '23',
                            '--max-sdk-version', '23', str(signed)])
            if 'Verified using v1 scheme (JAR signing): true' not in verified:
                raise ValueError('Android 6 startup artifact requires v1 signing')
            receipt['v1VerifiedAtApi23'] = True
        receipt['certificateSha256'] = re.findall(r'certificate SHA-256 digest: ([a-fA-F0-9]+)', signer)
        receipt['artifactSha256'] = hashlib.sha256(signed.read_bytes()).hexdigest()
        badging = run([str(tools / 'aapt'), 'dump', 'badging', str(signed)])
        activity = re.search(r"launchable-activity: name='([^']+)'", badging)
        if not badging.startswith(f"package: name='{PACKAGE}' ") or 'application-debuggable' in badging or not activity:
            raise ValueError('Expected launchable production release')
        version = re.search(r"versionCode='([0-9]+)' versionName='([^']+)'", badging)
        if not version or len(receipt['certificateSha256']) != 1:
            raise ValueError('Missing artifact version/certificate identity')
        receipt.update(versionCode=int(version[1]), versionName=version[2])
        observed_pid = None
        # Persist the artifact/signer/run identity before installing anything.
        (OUTPUT / 'ownership.json').write_text(json.dumps(receipt, indent=2) + '\n')
        try:
            receipt['cleanup'] = 'installation attempted; ownership verification pending'
            progress('install owned APK')
            adb('install', str(signed))
            installed = installed_identity(api)
            if installed['sha256'] != receipt['artifactSha256']:
                raise ValueError('Installed bytes differ from owned artifact')
            receipt['installation'] = installed
            (OUTPUT / 'ownership.json').write_text(json.dumps(receipt, indent=2) + '\n')
            progress('launch owned APK')
            launch = adb('shell', 'am', 'start', '-W', '-n', PACKAGE + '/' + activity[1])
            (OUTPUT / 'launch.txt').write_text(launch)
            if 'Status: ok' not in launch or 'Error' in launch:
                raise ValueError('Launch did not succeed')
            pid = app_process(api)
            if not re.fullmatch(r'[0-9]+', pid):
                raise ValueError('No single application process')
            observed_pid = pid
            progress('observe thirty-second startup survival')
            for _ in range(30):
                time.sleep(1)
                if app_process(api) != pid:
                    raise ValueError('Application exited/restarted during startup observation')
            logs = app_logs(api, pid)
            (OUTPUT / 'startup.log').write_text(logs)
            (OUTPUT / 'startup.png').write_bytes(adb('exec-out', 'screencap', '-p', binary=True))
            if 'FATAL EXCEPTION' in logs:
                raise ValueError('Startup crash observed')
            receipt['startup'] = 'passed: launch and 30-second process survival only'
        except Exception:
            receipt['startup'] = 'failed/incomplete'
            receipt['startupFailurePhase'] = PHASE
            raise
        finally:
            # Capture failure evidence too, without clearing the shared log buffer.
            try:
                current = observed_pid or app_process(api)
                if re.fullmatch(r'[0-9]+', current):
                    (OUTPUT / 'startup.log').write_text(app_logs(api, current))
                if not (OUTPUT / 'startup.png').exists():
                    (OUTPUT / 'startup.png').write_bytes(adb('exec-out', 'screencap', '-p', binary=True))
            except Exception:
                receipt['failureCapture'] = 'unavailable'
            if installed is not None:
                try:
                    progress('verify installation ownership before cleanup')
                    emulator_identity()
                    if installed_identity(api) != installed or installed['sha256'] != receipt['artifactSha256']:
                        receipt['cleanup'] = 'refused: installation ownership differs'
                    else:
                        progress('uninstall owned APK and confirm absence')
                        adb('uninstall', PACKAGE)
                        receipt['cleanup'] = 'confirmed absent' if not package_paths() else 'failed: still installed'
                except Exception:
                    receipt['cleanup'] = 'failed/incomplete: preserve installation identity evidence'
            (OUTPUT / 'results.json').write_text(json.dumps(receipt, indent=2) + '\n')
            if 'startupFailurePhase' in receipt:
                # Keep the cleanup progress receipt and report the original failure.
                PHASE = receipt['startupFailurePhase']
            elif installed is not None and receipt['cleanup'] != 'confirmed absent':
                raise ValueError('Owned installation cleanup incomplete')
        progress('completed startup and cleanup')


if __name__ == '__main__':
    try:
        main()
    except Exception as error:
        reason = str(error) if isinstance(error, ValueError) else 'Tool/environment failure; no startup pass claimed'
        try:
            OUTPUT.mkdir(parents=True, exist_ok=True)
            (OUTPUT / 'failure.json').write_text(json.dumps({'phase': PHASE, 'errorType': type(error).__name__,
                'reason': reason}, indent=2) + '\n')
        except OSError:
            pass
        sys.exit(f'Release startup/cleanup failed during {PHASE}: {reason}')
