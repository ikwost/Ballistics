"""Freeze the bounded completed packet after actual gates and read-only review."""
import datetime
import hashlib
import json
import pathlib
import subprocess
import zipfile

root = pathlib.Path.cwd()
leaf = pathlib.Path(__file__).resolve().parent
assert not (leaf / 'manifest.json').exists(), 'Never replace a frozen manifest'


def pin(path):
    data = path.read_bytes()
    return dict(path=path.relative_to(root).as_posix(), bytes=len(data),
                sha256=hashlib.sha256(data).hexdigest().upper())


def save(name, value):
    (leaf / name).write_text(json.dumps(value, indent=2) + '\n', encoding='utf-8')


gate = json.loads((leaf / 'docs-gate-final.json').read_text(encoding='utf-8'))
review = json.loads((leaf / 'final-review.json').read_text(encoding='utf-8'))
assert gate['native_exit'] == 0 and gate['outcome'] == 'PASS'
assert review['decision'] == 'PASS'
baseline = json.loads((leaf / 'baseline.json').read_text(encoding='utf-8'))
changed = [x['path'] for x in baseline['records'] if not (root / x['path']).is_file() or pin(root / x['path']) != x]
assert changed == ['docs/audits/math/reference/index.md'], changed
assert subprocess.run(['git', 'rev-parse', 'HEAD'], capture_output=True, check=True).stdout == (leaf / 'baseline-head.txt').read_bytes()
assert subprocess.run(['git', 'diff', '--cached', '--binary', '--no-ext-diff'], capture_output=True, check=True).stdout == (leaf / 'baseline-index.diff').read_bytes()
handoff = json.loads((leaf / 'restart-handoff.json').read_text(encoding='utf-8'))
handoff.update(status='COMPLETE_BOUNDED_SNIPER_SOFTWARE_COVERAGE',
    immediate_next='DI runtime graph per next-di-plan.json plus next-di-plan-correction.json. This completed packet must remain frozen.',
    independent_review='Final exact14 source/archive/runtime PASS; incline6 separately PASS; final documentation/preservation read-only review PASS.',
    checkpoint_gates='Docs and embedded OKF/index checks PASS0; inherited11613 unchanged plus1 generated reference index; HEAD/stage unchanged; exactly2new testfiles outside packet.',
    preservation='Final preservation.json; production, old tests, resources, build, schemas and earlier frozen packets unchanged.',
    ownership='No active writer; next bounded DI phase must create a new baseline/leaf.')
save('restart-handoff.json', handoff)
for name, args in [('final-status-all.txt', ['status', '--porcelain=v1', '-uall']),
                   ('final-worktree.diff', ['diff', '--binary', '--no-ext-diff'])]:
    result = subprocess.run(['git', *args], cwd=root, capture_output=True, check=True)
    (leaf / name).write_bytes(result.stdout)
    (leaf / (name + '.stderr')).write_bytes(result.stderr)
tests = [root / 'app/src/test/java/com/eli/ballisticspec/ui/sniper/SniperRangeCardModalCoverageTest.kt',
         root / 'app/src/test/java/com/eli/ballisticspec/ui/sniper/SniperRangeCardInclinePresentationTest.kt']
with zipfile.ZipFile(leaf / 'final-test-sources.zip', 'x', compression=zipfile.ZIP_DEFLATED) as archive:
    for path in tests:
        archive.write(path, path.relative_to(root).as_posix())
paths = sorted(x for x in leaf.iterdir() if x.is_file()) + tests + [root / 'docs/audits/math/reference/index.md']
save('manifest.json', dict(frozen_utc=datetime.datetime.now(datetime.timezone.utc).isoformat(),
    status='COMPLETE_BOUNDED_SNIPER_SOFTWARE_COVERAGE', unique_cases=20,
    records=[pin(x) for x in paths], scientific_accuracy='NOT_ASSESSED', physical='DEFERRED',
    next_task='DI runtime graph; use separate new baseline/packet', source_scan='STALE; publication last'))
digest = pin(leaf / 'manifest.json')['sha256']
(leaf / 'manifest.sha256').write_text(digest + '  manifest.json\n', encoding='utf-8')
print(json.dumps(dict(records=len(paths), manifest_sha256=digest, unique_passing_cases=20)))
