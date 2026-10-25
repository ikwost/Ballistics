"""Check bounded edits and retained RED assertions without executing tests."""
from pathlib import Path
import hashlib
import json
import zipfile

root = Path.cwd()
leaf = Path(__file__).resolve().parent
def sha(data):
    return hashlib.sha256(data).hexdigest().upper()
def save(name, value):
    with (leaf / name).open('x', encoding='utf-8', newline='\n') as stream:
        json.dump(value, stream, indent=2)
        stream.write('\n')

baseline = json.loads((leaf / 'baseline.json').read_text(encoding='utf-8'))
expected_changed = {
    'feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/SniperViewModel.kt',
    'feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/di/SniperFeatureModule.kt',
    'feature/sniper/impl/src/test/java/com/eli/ballisticspec/feature/sniper/ui/SniperViewModelTest.kt',
    'app/src/test/java/com/eli/ballisticspec/di/AppModuleRuntimeGraphTest.kt',
    'feature/sniper/impl/src/test/java/com/eli/ballisticspec/feature/sniper/ui/SniperStageCountdownCharacterizationTest.kt',
}
changed = []
for row in baseline['inherited_regular_files']:
    path = root / row['path']
    if not path.exists() or sha(path.read_bytes()) != row['sha256']:
        changed.append(row['path'])
assert set(changed) == expected_changed, changed
test_path = 'feature/sniper/impl/src/test/java/com/eli/ballisticspec/feature/sniper/ui/SniperStageCountdownElapsedTest.kt'
with zipfile.ZipFile(leaf / 'red-attempt1-sources.zip') as archive:
    red_test = archive.read(test_path).decode('utf-8')
current = (root / test_path).read_text(encoding='utf-8')
old_prefix = current[:current.index('\n    @Test fun repeatedQuarterSecondRuns')] + '}\n'
assert old_prefix == red_test, 'Original eleven RED methods must remain exact'
old_test = 'feature/sniper/impl/src/test/java/com/eli/ballisticspec/feature/sniper/ui/SniperStageCountdownCharacterizationTest.kt'
historical = root / 'docs/audits/math/reference/countdown-characterization-v1/historical-tests.zip'
with zipfile.ZipFile(historical) as archive:
    old_bytes = archive.read(old_test)
old_pin = next(row for row in baseline['inherited_regular_files'] if row['path'] == old_test)
assert sha(old_bytes) == old_pin['sha256']
header = root / 'app/src/test/java/com/eli/ballisticspec/ui/sniper/SniperStageCountdownHeaderCharacterizationTest.kt'
assert sha(header.read_bytes()) == 'C54B3B6D9012EA7A1BACFFF6274C8DE27928516719DF4237F2D1768993B7AE4B'
save('prepared-review.json', dict(changed_inherited=changed, inherited_count=len(baseline['inherited_regular_files']),
    all_other_inherited_bytes_unchanged=True, eleven_red_methods_byte_exact=True,
    red_test_sha256=sha(red_test.encode('utf-8')), header_unchanged=True,
    deleted_test_archive=dict(path=historical.relative_to(root).as_posix(), entry=old_test,
                             bytes=len(old_bytes), sha256=sha(old_bytes)),
    native_green='NOT_RUN; parent launch required',
    doc_handoff='Update current W24 contract after GREEN; historical baseline packet remains unchanged.'))
print('PASS: bounded inherited changes, exact original RED tests, header, archived deleted test')
