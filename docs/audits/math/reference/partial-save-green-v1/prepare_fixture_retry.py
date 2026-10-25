"""Bounded test-fixture correction; preserve failed evidence and prepare a fixed native retry."""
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
prior = {r['path']: r for r in json.loads((LEAF / 'room-cancellation-green-attempt1-after-inventory.json').read_text(encoding='utf-8'))}
assert before == prior, 'External inventory changed since failed attempt; review required'
preserved_leaf = [pin(p) for p in sorted(LEAF.iterdir()) if p.is_file()]
save('fixture-retry-before-inventory.json', list(before.values()))
baseline = json.loads((LEAF / 'baseline.json').read_text(encoding='utf-8'))
assert git('rev-parse', 'HEAD') == (LEAF / 'baseline-head.txt').read_bytes()
assert git('diff', '--cached', '--binary', '--no-ext-diff') == (LEAF / 'baseline-staged.patch').read_bytes()
assert pin(ROOT / '.git/index') == baseline['state']['index']
assert [pin(p) for p in sorted((ROOT / '.git').glob('sharedindex.*'))] == baseline['state']['shared_indexes']
path = ROOT / FIXTURE
raw = path.read_bytes()
text = raw.decode('utf-8')
newline = '\r\n' if '\r\n' in text else '\n'
text = text.replace('import io.mockk.coEvery' + newline, 'import io.mockk.coEvery' + newline + 'import io.mockk.coVerify' + newline + 'import io.mockk.every' + newline)
text = text.replace('import kotlinx.coroutines.CancellationException' + newline, 'import kotlinx.coroutines.CancellationException' + newline + 'import kotlinx.coroutines.flow.flowOf' + newline)
text = text.replace('        val dao = mockk<TargetDao>()' + newline, '        val dao = mockk<TargetDao>()' + newline + '        every { dao.getActiveProfileStream() } returns flowOf(null)' + newline)
text = text.replace('assertEquals(cancelled.message, actual.message)', 'assertSame(cancelled, actual)')
text = text.replace('        catch (actual: CancellationException) { assertSame(cancelled, actual) }' + newline,
    '        catch (actual: CancellationException) { assertSame(cancelled, actual) }' + newline + '        coVerify(exactly = 1) { dao.replaceActiveProfile(match { it.id == profile.id && it.isActive && !it.isSession }) }' + newline)
assert text != raw.decode('utf-8')
path.write_bytes(text.encode('utf-8'))
after = inventory()
assert set(after) == set(before)
assert [n for n in before if before[n] != after[n]] == [FIXTURE]
assert all(pin(ROOT / row['path']) == row for row in preserved_leaf)
assert git('rev-parse', 'HEAD') == (LEAF / 'baseline-head.txt').read_bytes()
assert git('diff', '--cached', '--binary', '--no-ext-diff') == (LEAF / 'baseline-staged.patch').read_bytes()
assert pin(ROOT / '.git/index') == baseline['state']['index']
assert [pin(p) for p in sorted((ROOT / '.git').glob('sharedindex.*'))] == baseline['state']['shared_indexes']
save('fixture-retry-after-inventory.json', list(after.values()))
pins = json.loads((LEAF / 'implementation-source-pins.json').read_text(encoding='utf-8'))
assert sum(row['path'] == FIXTURE for row in pins) == 1
new_pins = [after[row['path']] for row in pins]
save('implementation-source-pins-prepared2.json', new_pins)
with zipfile.ZipFile(LEAF / 'implementation-owned-sources-prepared2.zip', 'x', zipfile.ZIP_DEFLATED) as archive:
    for row in new_pins:
        archive.write(ROOT / row['path'], row['path'])
selectors = json.loads((LEAF / 'native-selectors.json').read_text(encoding='utf-8'))
keys = ['room-cancellation', 'form-ownership', 'delete-pending']
assert [selectors[k]['expected_tests'] for k in keys] == [1, 2, 1]
save('fixture-retry-prepared2.json', dict(classification='INVALID_FIXTURE',
    reason='Fresh attempt1 XML reports MockK no answer for getActiveProfileStream in repository constructor, before save.',
    failed_execution=pin(LEAF / 'room-cancellation-green-attempt1-execution.json'),
    failed_xml=pin(LEAF / 'room-cancellation-green-attempt1-native.xml'),
    before=before[FIXTURE], after=after[FIXTURE],
    changes=['Explicit strict-mock active-profile initialization flow', 'Assert original cancellation identity', 'Verify exact save DAO invocation once'],
    only_external_file_changed=FIXTURE, old_leaf_files_unchanged=preserved_leaf,
    head_index_shared_staged_unchanged=True, selectors_unchanged=pin(LEAF / 'native-selectors.json'),
    planned_remaining=[dict(key=k, selector=selectors[k]) for k in keys],
    retained_first_stage_pass_classes=9, retained_first_stage_pass_cases=36,
    native='NOT_RUN; parent owns native execution', plans='Existing 34 named plans retained; selector routing unchanged'))
print('Prepared2: fixture-only delta, inherited and historical evidence preserved. Native NOT_RUN.')
