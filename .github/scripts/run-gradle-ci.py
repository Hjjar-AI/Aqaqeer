"""Run an existing CI Gradle command with bounded retries for known resolution failures.

No task selection, cache replacement, version reservation or workflow dispatch occurs here.
Keep every attempt in the diagnostics directory; compiler/test failures stop immediately.
On a final failure, republish a bounded compiler/failure excerpt as GitHub
annotations so it remains readable through the Checks API even when the raw
job log or diagnostics artifact cannot be downloaded.
"""

import argparse
from pathlib import Path
import re
import subprocess
import sys
import time
import threading


ROOT = Path(__file__).resolve().parents[2]

_MAX_ANNOTATION_LINES = 120
_MAX_INDIVIDUAL_ANNOTATIONS = 9
_MAX_ANNOTATION_LINE_LENGTH = 300
_ANSI_ESCAPE = re.compile(r'\x1b\[[0-9;]*m')
_KOTLIN_ERROR = re.compile(
    r'^e:\s+(?:file://)?(?P<path>\S+?\.kt):(?P<line>\d+)(?::(?P<column>\d+))?'
    r'\s+(?P<message>.*)$'
)
_JAVA_ERROR = re.compile(
    r'^(?P<path>\S+?\.(?:java|kt)):(?P<line>\d+)(?::(?P<column>\d+))?'
    r':\s*(?:error:\s*)?(?P<message>.*)$'
)
_GENERIC_FAILURE = re.compile(
    r'^(?:FAILURE:|Execution failed for task\b|\* What went wrong:'
    r'|e:\s+|.*>\s+Task\s+:\S+\s+FAILED$'
    r'|.*>\s+(?:Compilation error|Kotlin compiler error)\b'
    r'|.*>\s+There were failing tests\b'
    r'|\S+(?:\.\S+)*\s+>\s+\S+.*\bFAILED\b'
    r'|Lint found \d+ errors?\b.*'
    r'|\d+\s+tests?\s+completed,.*\bfailed\b.*)',
    re.I,
)
_SECRET_PATTERNS = (
    re.compile(r'(?i)\b(authorization\s*:\s*(?:bearer|token)\s+)\S+'),
    re.compile(r'\b(?:ghp|github_pat)_[A-Za-z0-9_]+'),
    re.compile(r'(?i)\b(password|passwd|secret|token|api[_-]?key)\s*=\s*[^\s,;]+'),
)


def _workflow_data(value):
    return value.replace('%', '%25').replace('\r', '%0D').replace('\n', '%0A')


def _workflow_property(value):
    return _workflow_data(value).replace(':', '%3A').replace(',', '%2C')


def _redact(text):
    for pattern in _SECRET_PATTERNS:
        text = pattern.sub(lambda match: f'{match.group(1)}<redacted>' if match.groups() else '<redacted>', text)
    return text


def _annotation_path(raw_path):
    path = Path(raw_path)
    if not path.is_absolute():
        return path.as_posix().removeprefix('./')
    try:
        return path.relative_to(ROOT).as_posix()
    except ValueError:
        parts = path.parts
        aqaqeer_indexes = [index for index, part in enumerate(parts) if part == 'Aqaqeer']
        if aqaqeer_indexes:
            return Path(*parts[aqaqeer_indexes[-1] + 1:]).as_posix()
        return path.name


def _failure_matches(output):
    matches = []
    seen = set()
    matched_count = 0
    for raw_line in output.splitlines():
        line = _ANSI_ESCAPE.sub('', raw_line).strip()
        if not line:
            continue
        match = _KOTLIN_ERROR.match(line) or _JAVA_ERROR.match(line)
        if match:
            data = match.groupdict()
            relative_path = _annotation_path(data['path'])
            location = relative_path
            properties = [f"file={_workflow_property(relative_path)}"]
            if data.get('line'):
                location += f":{data['line']}"
                properties.append(f"line={data['line']}")
            if data.get('column'):
                location += f":{data['column']}"
                properties.append(f"col={data['column']}")
            message = ' '.join((data.get('message') or '').split())[:500]
            display = f"{location} {message}".strip()
            kind = 'compiler'
        elif _GENERIC_FAILURE.match(line):
            properties = []
            message = ' '.join(line.split())[:500]
            display = message
            kind = 'generic'
        else:
            continue
        matched_count += 1
        display = _redact(display)[:_MAX_ANNOTATION_LINE_LENGTH]
        if display in seen:
            continue
        seen.add(display)
        if len(matches) < _MAX_ANNOTATION_LINES:
            matches.append((kind, properties, _redact(message), display))
    return matches, matched_count


def emit_failure_annotations(output, source_name):
    """Publish bounded final-failure excerpts through workflow-command annotations."""
    matches, matched_count = _failure_matches(output)
    individual = [match for match in matches if match[0] == 'compiler'][:_MAX_INDIVIDUAL_ANNOTATIONS]
    if not individual:
        individual = matches[:_MAX_INDIVIDUAL_ANNOTATIONS]
    for _, properties, message, _ in individual:
        suffix = f" {','.join(properties)}" if properties else ''
        print(f'::error{suffix}::{_workflow_data(message)}', flush=True)
    if matches:
        heading = (
            f'Gradle failure excerpt from {source_name} '
            f'(first {len(matches)} of {matched_count} matched lines):'
        )
        excerpt = '\n'.join([heading, *(match[3] for match in matches),
                             'Full log remains in the job diagnostics artifact.'])
    else:
        excerpt = (
            f'Gradle failed in {source_name}, but no compiler/failure lines were matched. '
            'Inspect the full log in the job diagnostics artifact.'
        )
    print(
        f"::error title={_workflow_property('Gradle failure excerpt')}"
        f"::{_workflow_data(excerpt)}",
        flush=True,
    )


def dependency_rate_limit(output):
    if not re.search(r'Received status code 429 from server:', output):
        return False
    # --continue may expose more than one failure. Every failure must be a
    # dependency-resolution failure; never retry an assertion/compiler failure.
    failures = re.split(r'Execution failed for task [^\n]+\n', output)[1:]
    if not failures:
        return False
    if any(not re.search(r'^> Could not resolve (?:all (?:files|artifacts)|[^\n]+)', block.lstrip(), re.M)
           or 'Received status code 429 from server:' not in block for block in failures):
        return False
    if re.search(r'(^e: |Kotlin compiler error|There were failing tests|\d+ tests completed)', output, re.M):
        return False
    return True


def compose_plugin_resolution_failure(output):
    # A cold runner failed before tasks when resolving this marker, while the
    # same pin resolved in the other jobs. The diagnostic has no HTTP status.
    if len(re.findall(r'^FAILURE:', output, re.M)) != 1 or re.search(r'^> Task |^e: ', output, re.M):
        return False
    causes = re.findall(r'^\* What went wrong:\n(.*?)\n\n\* Try:', output, re.M | re.S)
    if len(causes) != 1:
        return False
    return re.fullmatch(
        r"Plugin \[id: 'org\.jetbrains\.kotlin\.plugin\.compose', version: '(\d+\.\d+\.\d+)', apply: false\]"
        r" was not found in any of the following sources:\n\n"
        r"- Gradle Core Plugins [^\n]+\n"
        r"- Included Builds [^\n]+\n"
        r"- Plugin Repositories \(could not resolve plugin artifact "
        r"'org\.jetbrains\.kotlin\.plugin\.compose:org\.jetbrains\.kotlin\.plugin\.compose\.gradle\.plugin:\1'\)\n"
        r"  Searched in the following repositories:(?:\n    [^\n]+)+",
        causes[0],
    ) is not None


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--log', required=True)
    parser.add_argument('--command', action='store_true', help='Retry the supplied command; used after wrapper version reservation')
    parser.add_argument('--timeout', type=int, help='Total seconds allowed, including retry waits')
    parser.add_argument('gradle_args', nargs=argparse.REMAINDER)
    args = parser.parse_args()
    tasks = args.gradle_args
    if tasks[:1] == ['--']:
        tasks = tasks[1:]
    if not tasks:
        parser.error('Supply the original Gradle arguments after --')
    log = (ROOT / args.log).resolve()
    if not log.is_relative_to(ROOT / 'ci-output') or Path.cwd().resolve() != ROOT:
        parser.error('Run from the repository root with a log under ci-output/')
    log.parent.mkdir(parents=True, exist_ok=True)
    if args.timeout is not None and args.timeout <= 0:
        parser.error('--timeout must be positive')
    command = tasks if args.command else [str(ROOT / 'gradlew'), *tasks]
    deadline = time.monotonic() + args.timeout if args.timeout else None
    with log.open('w', encoding='utf-8') as combined:
        for attempt in range(1, 4):
            attempt_log = log.with_name(f'{log.stem}.attempt-{attempt}{log.suffix}')
            with attempt_log.open('w', encoding='utf-8') as transcript:
                with subprocess.Popen(command, stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
                                      text=True, encoding='utf-8', errors='replace') as process:
                    timer = threading.Timer(max(0, deadline - time.monotonic()), process.kill) if deadline else None
                    if timer:
                        timer.start()
                    try:
                        for line in process.stdout:
                            sys.stdout.write(line)
                            sys.stdout.flush()
                            combined.write(line)
                            transcript.write(line)
                        status = process.wait()
                    finally:
                        if timer:
                            timer.cancel()
            combined.flush()
            if status == 0:
                return 0
            output = attempt_log.read_text(encoding='utf-8', errors='replace')
            retry_reason = None
            delay = 0
            if status > 0 and attempt < 3:
                if dependency_rate_limit(output):
                    retry_reason = 'dependency HTTP 429'
                    delay = 120 * attempt
                elif attempt == 1 and compose_plugin_resolution_failure(output):
                    retry_reason = 'Kotlin Compose plugin resolution failed before tasks'
                    delay = 30
            if retry_reason is None or (deadline and time.monotonic() + delay >= deadline):
                emit_failure_annotations(output, attempt_log.name)
                return status if status > 0 else 128 - status
            reason = retry_reason
            message = f'CI: {reason}; retry {attempt + 1}/3 after {delay}s.\n'
            print(message, end='', flush=True)
            combined.write(message)
            combined.flush()
            time.sleep(delay)
    return 1


if __name__ == '__main__':
    sys.exit(main())
