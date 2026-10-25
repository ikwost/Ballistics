"""Capture the final docs gate and preserve the bounded workspace delta."""
import datetime
import hashlib
import json
import pathlib
import subprocess
import sys

root = pathlib.Path.cwd()
leaf = pathlib.Path(__file__).resolve().parent
capture = sys.argv[1] if len(sys.argv) > 1 else 'docs-gate'
assert capture in ['docs-gate', 'docs-gate-final'], 'Only bounded checkpoint captures'
assert not (leaf / (capture + '.json')).exists(), 'Use a new capture for any repeat'


def pin(path):
    data = path.read_bytes()
    return dict(path=path.relative_to(root).as_posix(), bytes=len(data),
                sha256=hashlib.sha256(data).hexdigest().upper())


def save(name, value):
    (leaf / name).write_text(json.dumps(value, indent=2) + '\n', encoding='utf-8')


command = [r'C:\Windows\System32\WindowsPowerShell\v1.0\powershell.exe', '-NoProfile',
           '-ExecutionPolicy', 'Bypass', '-File', str(root / 'scripts/agent/verify_docs.ps1')]
started = datetime.datetime.now(datetime.timezone.utc).isoformat()
result = subprocess.run(command, cwd=root, capture_output=True)
(leaf / (capture + '.stdout.txt')).write_bytes(result.stdout)
(leaf / (capture + '.stderr.txt')).write_bytes(result.stderr)
save(capture + '.json', dict(command=command, started_utc=started,
    finished_utc=datetime.datetime.now(datetime.timezone.utc).isoformat(), native_exit=result.returncode,
    outcome='PASS' if result.returncode == 0 else 'FAIL',
    stdout=pin(leaf / (capture + '.stdout.txt')), stderr=pin(leaf / (capture + '.stderr.txt')),
    helper_regression='NOT_RUN; scripts/agent unchanged since prior 577 PASS',
    strings='NOT_RUN; resources unchanged', device='NOT_RUN; deferred'))
baseline = json.loads((leaf / 'baseline.json').read_text(encoding='utf-8'))
changed, missing = [], []
for row in baseline['records']:
    path = root / row['path']
    if not path.is_file():
        missing.append(row['path'])
    elif pin(path) != row:
        changed.append(dict(before=row, after=pin(path)))
head = subprocess.run(['git', 'rev-parse', 'HEAD'], cwd=root, capture_output=True, check=True).stdout
stage = subprocess.run(['git', 'diff', '--cached', '--binary', '--no-ext-diff'], cwd=root, capture_output=True, check=True).stdout
assert not missing and [x['before']['path'] for x in changed] == ['docs/audits/math/reference/index.md']
assert head == (leaf / 'baseline-head.txt').read_bytes()
assert stage == (leaf / 'baseline-index.diff').read_bytes()
known = {x['path'] for x in baseline['records']}
own = leaf.relative_to(root).as_posix() + '/'
files = subprocess.run(['git', 'ls-files', '-co', '--exclude-standard', '-z'], cwd=root,
                       capture_output=True, check=True).stdout
added = sorted(set(x.decode('utf-8') for x in files.split(b'\0') if x) - known)
outside = [x for x in added if not x.startswith(own)]
expected = ['app/src/test/java/com/eli/ballisticspec/ui/sniper/SniperRangeCardInclinePresentationTest.kt',
            'app/src/test/java/com/eli/ballisticspec/ui/sniper/SniperRangeCardModalCoverageTest.kt']
assert outside == expected, outside
save('preservation.json', dict(inherited_records=len(baseline['records']),
    unchanged=len(baseline['records']) - len(changed), changed=changed, missing=missing,
    new_outside_packet=[pin(root / x) for x in outside], head_unchanged=True,
    staged_diff_unchanged=True, source_scan='STALE; final publication remains last'))
print(json.dumps(dict(docs_native_exit=result.returncode, preservation='PASS',
                      inherited_unchanged=len(baseline['records']) - 1, expected_changed=1, new_tests=2)))
print(result.stdout.decode('utf-8', errors='replace'))
print(result.stderr.decode('utf-8', errors='replace'))
raise SystemExit(result.returncode)
