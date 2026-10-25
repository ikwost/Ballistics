"""Restore original cancellation policy oracle; archive exact prepared3 delta without native execution."""
import ast
import hashlib
import json
import subprocess
import zipfile
from pathlib import Path

ROOT = Path.cwd()
LEAF = Path(__file__).resolve().parent
REL = LEAF.relative_to(ROOT).as_posix() + '/'
FIXTURE = 'core/data/src/test/java/com/eli/ballisticspec/data/repository/ProfileSaveCancellationPolicyTest.kt'

def pin(path):
    data = path.read_bytes()
    return dict(path=path.relative_to(ROOT).as_posix(), bytes=len(data), sha256=hashlib.sha256(data).hexdigest().upper())

def save(name, value):
    with (LEAF / name).open('x', encoding='utf-8', newline='\n') as out:
        json.dump(value, out, indent=2)
        out.write('\n')

def git(*args):
    return subprocess.run(['git', *args], cwd=ROOT, check=True, capture_output=True).stdout

def inventory():
    names = sorted(set(git('ls-files', '-c', '-o', '--exclude-standard', '-z').decode().split('\0')))
    return {n: pin(ROOT / n) for n in names if n and not n.startswith(REL) and (ROOT / n).is_file()}

before = inventory()
prior = {r['path']: r for r in json.loads((LEAF / 'room-cancellation-green-attempt2-after-inventory.json').read_text(encoding='utf-8'))}
assert before == prior, 'External inventory changed since attempt2; review required'
preserved_leaf = [pin(p) for p in sorted(LEAF.iterdir()) if p.is_file()]
save('oracle-retry-before-inventory.json', list(before.values()))
baseline = json.loads((LEAF / 'baseline.json').read_text(encoding='utf-8'))

def check_git():
    assert git('rev-parse', 'HEAD') == (LEAF / 'baseline-head.txt').read_bytes()
    assert git('diff', '--cached', '--binary', '--no-ext-diff') == (LEAF / 'baseline-staged.patch').read_bytes()
    assert pin(ROOT / '.git/index') == baseline['state']['index']
    assert [pin(p) for p in sorted((ROOT / '.git').glob('sharedindex.*'))] == baseline['state']['shared_indexes']

check_git()
path = ROOT / FIXTURE
raw = path.read_bytes()
old = b'assertSame(cancelled, actual)'
new = b'assertEquals(cancelled.message, actual.message)'
assert raw.count(old) == 1
path.write_bytes(raw.replace(old, new))
after = inventory()
assert set(after) == set(before)
assert [n for n in before if before[n] != after[n]] == [FIXTURE]
assert all(pin(ROOT / row['path']) == row for row in preserved_leaf)
check_git()
save('oracle-retry-after-inventory.json', list(after.values()))
pins = json.loads((LEAF / 'implementation-source-pins-prepared2.json').read_text(encoding='utf-8'))
new_pins = [after[row['path']] for row in pins]
save('implementation-source-pins-prepared3.json', new_pins)
with zipfile.ZipFile(LEAF / 'implementation-owned-sources-prepared3.zip', 'x', zipfile.ZIP_DEFLATED) as archive:
    for row in new_pins:
        archive.write(ROOT / row['path'], row['path'])
record = dict(classification='INVALID_ORACLE',
    reason='Added reference-identity assertion exceeded original policy; attempt2 XML shows CancellationException with the expected message at the catch assertion.',
    failed_execution=pin(LEAF / 'room-cancellation-green-attempt2-execution.json'),
    failed_xml=pin(LEAF / 'room-cancellation-green-attempt2-native.xml'),
    before=before[FIXTURE], after=after[FIXTURE],
    exact_replacement=dict(old=old.decode(), new=new.decode()),
    policy='CancellationException must propagate with expected message; DAO save called exactly once with matching active non-session profile.',
    only_external_file_changed=FIXTURE, old_leaf_files_unchanged=preserved_leaf,
    head_index_shared_staged_unchanged=True,
    selectors_unchanged=pin(LEAF / 'native-selectors.json'),
    retained_first_stage_pass_classes=9, retained_first_stage_pass_cases=36,
    native='NOT_RUN; parent owns native execution',
    attempt_cap='Third Room native attempt; stop this hypothesis if non-PASS. No fourth automatic retry.',
    plans='Existing named plans retained; selector routing unchanged')
save('fixture-retry-prepared3.json', record)
capture = (LEAF / 'capture_prepared2.py').read_text(encoding='utf-8').replace('implementation-source-pins-prepared2.json', 'implementation-source-pins-prepared3.json').replace('fixture-retry-prepared2.json', 'fixture-retry-prepared3.json')
launcher = (LEAF / 'run_first_stage_retry.py').read_text(encoding='utf-8').replace('capture_prepared2.py', 'capture_prepared3.py').replace('fixture-retry-prepared2.json', 'fixture-retry-prepared3.json').replace('implementation-source-pins-prepared2.json', 'implementation-source-pins-prepared3.json').replace('room-cancellation-green-attempt2', 'room-cancellation-green-attempt3')
for name, content in [('capture_prepared3.py', capture), ('run_first_stage_retry3.py', launcher)]:
    ast.parse(content)
    with (LEAF / name).open('x', encoding='utf-8', newline='') as out:
        out.write(content)
ast.parse(Path(__file__).read_text(encoding='utf-8'))
save('retry-launcher-prepared3.json', dict(python_syntax='PASS', native='NOT_RUN',
    records=[pin(LEAF / n) for n in ['capture_prepared3.py', 'run_first_stage_retry3.py', 'implementation-source-pins-prepared3.json', 'implementation-owned-sources-prepared3.zip', 'fixture-retry-prepared3.json']],
    command='& ./.venv-docs/Scripts/python.exe -B docs/audits/math/reference/partial-save-green-v1/run_first_stage_retry3.py'))
assert all(pin(ROOT / row['path']) == row for row in preserved_leaf)
check_git()
print('Prepared3: original cancellation message oracle restored; fixture-only delta; historical evidence preserved; syntax PASS; native NOT_RUN.')
