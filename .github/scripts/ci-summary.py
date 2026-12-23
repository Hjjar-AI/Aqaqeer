"""Write public CI metadata without collecting environment or private state."""

import argparse
import hashlib
import os
from pathlib import Path

import sys as _build_path_sys
_build_path_sys.path.insert(0, str(Path(__file__).resolve().parents[2] / 'gradle'))
from build_paths import app_build
import json
import subprocess
import xml.etree.ElementTree as ET

_MAX_FAILURE_DETAILS = 30


def _workflow_data(value):
    return value.replace('%', '%25').replace('\r', '%0D').replace('\n', '%0A')


def _workflow_property(value):
    return _workflow_data(value).replace(':', '%3A').replace(',', '%2C')


def _one_line(value, limit=300):
    return ' '.join((value or '').split())[:limit]


def _failure_details(root):
    details = []
    for testcase in root.findall('testcase'):
        for child in testcase:
            if child.tag not in ('failure', 'error'):
                continue
            classname = testcase.get('classname') or root.get('name') or 'unknown suite'
            name = testcase.get('name') or 'unknown test'
            message = child.get('message') or ''
            if not message and child.text:
                message = next((line for line in child.text.splitlines() if line.strip()), '')
            detail = _one_line(f'{classname}#{name}: {message}').rstrip(': ')
            details.append(detail)
            break
    return details


def _relative_path(raw_path):
    value = str(raw_path or '')
    workspace = Path.cwd().as_posix()
    if value.startswith(workspace + '/'):
        return value[len(workspace) + 1:]
    for marker in ('/app/src/', '/app/build/', '/app/schemas/'):
        index = value.find(marker)
        if index >= 0:
            return value[index + 1:]
    return Path(value).name


def _lint_details(root):
    details = []
    for issue in root.findall('issue'):
        if (issue.get('severity') or '').lower() != 'error':
            continue
        location = issue.find('location')
        file = _relative_path(location.get('file') if location is not None else '')
        line = location.get('line') if location is not None else ''
        where = f'{file}:{line}' if line else file
        details.append(_one_line(f"{where} [{issue.get('id', 'unknown')}] {issue.get('message', '')}"))
    return details


def _instrumentation_excerpt(base_dir, case_name):
    """First failure line plus its JUnit message continuation (Reason/tree), bounded."""
    if base_dir is None or not case_name:
        return []
    log_path = Path(base_dir) / f'{case_name}-instrumentation.log'
    try:
        lines = log_path.read_text(encoding='utf-8', errors='replace').splitlines()
    except OSError:
        return []
    error_kinds = ('java.lang.AssertionError', 'org.junit.ComparisonFailure', 'AssertionError', 'ComparisonFailure')
    start_index = None
    for index, raw in enumerate(lines):
        if raw.strip().startswith(error_kinds):
            start_index = index
            break
    if start_index is None:
        for index, raw in enumerate(lines):
            if any(kind in raw for kind in ('AssertionError', 'ComparisonFailure')):
                start_index = index
                break
    if start_index is None:
        return []
    picked = [lines[start_index].strip().removeprefix('INSTRUMENTATION_STATUS: stack=')]
    for raw in lines[start_index + 1:start_index + 16]:
        stripped = raw.strip().removeprefix('INSTRUMENTATION_STATUS: stack=')
        if stripped.startswith('at ') or stripped.startswith('INSTRUMENTATION_STATUS_CODE'):
            break
        if stripped and not stripped.startswith('INSTRUMENTATION_'):
            picked.append(stripped)
        if len(picked) >= 4:
            break
    return [_one_line(f'log {case_name}: {line}') for line in picked]


def _emulator_details(payload, base_dir=None):
    details = []
    for case in payload.get('cases') or []:
        if not isinstance(case, dict):
            continue
        status = str(case.get('status') or 'unknown')
        if status == 'passed':
            continue
        name = case.get('case') or case.get('method') or 'unknown case'
        method = case.get('method') or ''
        label = f'{name} ({method}): {status}' if method and method != name else f'{name}: {status}'
        details.append(_one_line(label))
        details.extend(_instrumentation_excerpt(base_dir, case.get('case')))
    for method in payload.get('notExecuted') or []:
        details.append(_one_line(f'not executed: {method}'))
    for error in payload.get('captureErrors') or []:
        details.append(_one_line(f'capture: {error}'))
    return details


def _emit_details(title, details, footer):
    excerpt = '\n'.join([
        f'{title} ({len(details)} reported; first {min(len(details), _MAX_FAILURE_DETAILS)}):',
        *details[:_MAX_FAILURE_DETAILS],
        footer,
    ])
    print(f"::error title={_workflow_property(title)}::{_workflow_data(excerpt)}", flush=True)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('kind', choices=('build', 'lint', 'workflows', 'codeql', 'verification', 'crypto', 'emulator', 'dependencies', 'release'))
    args = parser.parse_args()
    directory = Path('ci-output') / args.kind
    directory.mkdir(parents=True, exist_ok=True)
    lines = [f'## {args.kind.title()} results', '']
    # Use fixed metadata keys only. Never dump contexts, tokens or environments.
    for label, key in (
        ('Source commit', 'GITHUB_SHA'),
        ('Run ID', 'GITHUB_RUN_ID'),
        ('Attempt', 'GITHUB_RUN_ATTEMPT'),
        ('Job', 'GITHUB_JOB'),
        ('Job result before summary', 'CI_JOB_STATUS'),
        ('Main command outcome', 'CI_COMMAND_OUTCOME'),
        ('Runner OS', 'RUNNER_OS'),
        ('Runner architecture', 'RUNNER_ARCH'),
        ('Hosted image version', 'ImageVersion'),
    ):
        lines.append(f'- {label}: `{os.environ.get(key) or "unavailable / not executed"}`')
    if args.kind != 'workflows':
        try:
            version = subprocess.run(
                ['java', '-version'], capture_output=True, text=True, timeout=10,
            )
            first_line = (version.stderr or version.stdout).splitlines()
            if first_line:
                lines.append(f'- Java runtime: `{first_line[0]}`')
        except (OSError, subprocess.TimeoutExpired):
            lines.append('- Java runtime: unavailable')
    lines.extend(['', 'Artifacts upload automatically and expire after one day, subject to GitHub storage quota.',
                  'If an upload is quota-blocked, inspect step logs and summaries.',
                  'Standard public runners only; no-payment-method quota blocking is managed by GitHub.'])
    invalid_unit_results = False
    failure_details = []
    lint_details = []
    emulator_details = []
    if args.kind == 'verification':
        lines.extend([
            '', f'Check: `{os.environ.get("CI_CHECK_NAME", "unavailable")}`',
            f'Tasks: `{os.environ.get("CI_GRADLE_TASKS", "unavailable")}`',
            '', 'No device tests are executed. Compilation alone is not runtime acceptance.',
        ])
        if os.environ.get('CI_CHECK_KIND') == 'unit':
            reports = sorted((app_build(Path('.')) / 'test-results').glob('test*UnitTest/TEST-*.xml'))
            totals = dict(tests=0, failures=0, errors=0, skipped=0)
            failure_details = []
            lines.extend(['', '### JVM test results', ''])
            for path in reports:
                try:
                    suite = ET.parse(path).getroot()
                    counts = {key: int(suite.get(key, '0')) for key in totals}
                    if any(value < 0 for value in counts.values()) or counts['skipped'] > counts['tests']:
                        raise ValueError('Invalid report counts')
                    for key, count in counts.items():
                        totals[key] += count
                    lines.append(f'- `{path.name}`: ' + ', '.join(f'{k}: {v}' for k, v in counts.items()))
                    failure_details.extend(_failure_details(suite))
                except (ET.ParseError, OSError, ValueError):
                    invalid_unit_results = True
                    lines.append(f'- `{path.name}`: unreadable/incomplete report; inspect logs.')
            lines.extend(['', 'Totals: ' + ', '.join(f'{k}: {v}' for k, v in totals.items()),
                          '', 'Counts describe reported test cases, not measured code coverage.'])
            executed = totals['tests'] - totals['skipped']
            lines.append(f'Executed (not skipped): {executed}')
            invalid_unit_results |= (not reports or executed <= 0 or totals['failures'] > 0
                                     or totals['errors'] > 0)
            invalid_unit_results |= any(count < 0 for count in totals.values())
            if failure_details:
                lines.extend(['', '### Failed JVM tests', ''])
                for detail in failure_details[:_MAX_FAILURE_DETAILS]:
                    lines.append(f'- `{detail}`')
                if len(failure_details) > _MAX_FAILURE_DETAILS:
                    lines.append(f'- … and {len(failure_details) - _MAX_FAILURE_DETAILS} more (see XML reports in the artifact).')
            if invalid_unit_results:
                lines.append('Unit verification failed or lacks complete XML evidence of executed tests.')
    if args.kind == 'build':
        flavor = os.environ.get('CI_BUILD_FLAVOR')
        if flavor not in ('standard', 'demo'):
            raise ValueError('Build summary requires an explicit standard/demo flavor')
        lines.extend(['', f'Selected flavor: `{flavor}`'])
        files = sorted(((app_build(Path('.')) / 'outputs/apk') / flavor / 'debug').glob('*.apk'))
        checksums = []
        lines.extend(['', '### APK SHA-256 checksums', ''])
        for path in files:
            with path.open('rb') as stream:
                digest = hashlib.file_digest(stream, 'sha256').hexdigest()
            checksums.append(f'{digest}  {path.as_posix()}')
            lines.append(f'- `{path.as_posix()}`: `{digest}`')
        if checksums:
            (directory / 'SHA256SUMS.txt').write_text('\n'.join(checksums) + '\n')
        else:
            lines.append('No debug APKs were produced in this job.')
    if args.kind == 'lint':
        reports = sorted((app_build(Path('.')) / 'reports').glob('lint-results-*.xml'))
        lines.extend(['', '### Android lint findings', ''])
        for path in reports:
            try:
                root = ET.parse(path).getroot()
                counts = {}
                for issue in root.findall('issue'):
                    severity = issue.get('severity', 'Unknown')
                    counts[severity] = counts.get(severity, 0) + 1
                count_text = ', '.join(f'{key}: {counts[key]}' for key in sorted(counts))
                lines.append(f'- `{path.name}`: {count_text or "0 findings"}')
                lint_details.extend(_lint_details(root))
            except (ET.ParseError, OSError):
                lines.append(f'- `{path.name}`: unreadable/incomplete report; inspect logs.')
        if not reports:
            lines.append('No XML reports were produced; lint was not verified by this summary.')
        if lint_details:
            lines.extend(['', '### Android lint errors', ''])
            for detail in lint_details[:_MAX_FAILURE_DETAILS]:
                lines.append(f'- `{detail}`')
            if len(lint_details) > _MAX_FAILURE_DETAILS:
                lines.append(f'- … and {len(lint_details) - _MAX_FAILURE_DETAILS} more (see XML reports in the artifact).')
        lines.extend(['', 'Finding counts are reported issues, not measured code coverage.'])
    if args.kind == 'emulator':
        result_files = [directory / 'results.json', *sorted(directory.glob('exchange-*/results.json'))]
        lines.extend(['', '### Emulator outcomes', ''])
        seen_results = False
        for path in result_files:
            if not path.exists():
                continue
            seen_results = True
            try:
                payload = json.loads(path.read_text(encoding='utf-8'))
                details = _emulator_details(payload, path.parent) if isinstance(payload, dict) else []
                emulator_details.extend(details)
                completed = payload.get('completedInvocations', '?') if isinstance(payload, dict) else '?'
                lines.append(f'- `{path.as_posix()}`: {completed} completed, {len(details)} failure/capture entries')
            except (OSError, ValueError):
                lines.append(f'- `{path.as_posix()}`: unreadable/incomplete results; inspect logs.')
        if not seen_results:
            lines.append('No results.json was produced; emulator outcomes were not verified by this summary.')
        if emulator_details:
            lines.extend(['', '#### Failed emulator cases', ''])
            for detail in emulator_details[:_MAX_FAILURE_DETAILS]:
                lines.append(f'- `{detail}`')
            if len(emulator_details) > _MAX_FAILURE_DETAILS:
                lines.append(f'- … and {len(emulator_details) - _MAX_FAILURE_DETAILS} more (see results.json in the artifact).')
    text = '\n'.join(lines) + '\n'
    (directory / 'summary.md').write_text(text)
    if summary_path := os.environ.get('GITHUB_STEP_SUMMARY'):
        with Path(summary_path).open('a') as stream:
            stream.write(text)
    if args.kind == 'verification' and failure_details:
        _emit_details('JVM test failures', failure_details,
                      'Full XML reports remain in the job diagnostics artifact.')
    if args.kind == 'lint' and lint_details:
        _emit_details('Android lint errors', lint_details,
                      'Full lint XML reports remain in the job diagnostics artifact.')
    if args.kind == 'emulator' and emulator_details:
        _emit_details('Emulator failures', emulator_details,
                      'Full per-case logs, screenshots and results remain in the job diagnostics artifact.')
    if invalid_unit_results:
        raise SystemExit(1)


if __name__ == '__main__':
    main()
