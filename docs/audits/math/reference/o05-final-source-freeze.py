"""Freeze approved picker repair and actual named-gate evidence."""
from pathlib import Path
import hashlib
import json
import difflib
import subprocess
import xml.etree.ElementTree as ET
root = Path.cwd()
ref = root / 'docs/audits/math/reference'
picker = root / 'core/ui/src/main/java/com/eli/ballisticspec/core/ui/components/picker'
def sha(p): return hashlib.sha256(p.read_bytes()).hexdigest().upper()
def new_json(name, obj):
    with (ref / name).open('xb') as stream:
        stream.write((json.dumps(obj, ensure_ascii=True, indent=2) + '\n').encode('utf-8'))
wheel = picker / 'BallisticWheelPicker.kt'
helper = picker / 'WheelPickerIndexMath.kt'
before = (ref / 'o05-repair-before-BallisticWheelPicker.kt.snapshot').read_bytes()
current = wheel.read_bytes()
reverse = current
for new, old in [
    (b'import androidx.compose.runtime.rememberUpdatedState\n', b''),
    (b' * 3D wheel with bounded repeated virtual cycles; very large option lists use one cycle.', b' * Authentic iOS-style 3D Wheel Drum Carousel with endless circular looping.'),
    (b'    // Complete virtual cycles bounded by the framework\'s Int item count.', b'    // Endless circular scroll bounds'),
    (b'    val latestOnSelectedIndexChanged by rememberUpdatedState(onSelectedIndexChanged)\n', b''),
    (b'                    latestOnSelectedIndexChanged(newIndex)', b'                    onSelectedIndexChanged(newIndex)'),
]:
    assert reverse.count(new) == 1, new
    reverse = reverse.replace(new, old, 1)
assert reverse == before, 'Wheel outside authorized callback/comment hunks must be byte-exact'
assert sha(picker / 'BallisticPickerBottomSheet.kt') == '258FAF4F1032C90C120333EAF9F1A5B327E17F9952DD7E9CC4AC4E0370EFDD68'
for name in ['BallisticWheelPicker.kt', 'WheelPickerIndexMath.kt']:
    path = picker / name
    with (ref / ('o05-final-' + name + '.snapshot')).open('xb') as stream: stream.write(path.read_bytes())
    old = (ref / ('o05-repair-before-' + name + '.snapshot')).read_text(encoding='utf-8')
    delta = ''.join(difflib.unified_diff(old.splitlines(True), path.read_text(encoding='utf-8').splitlines(True), fromfile='before-repair/' + name, tofile=str(path.relative_to(root))))
    with (ref / ('o05-final-' + name + '.diff')).open('xb') as stream: stream.write(delta.encode('utf-8'))
protected = []
for filename in ['o05-corrected-controls-review-packet.json', 'w08-ui-final-review-packet.json', 'w08-documentation-corrected-review-packet.json']:
    path = ref / filename
    packet = json.loads(path.read_text(encoding='utf-8'))
    for pin in packet['pinned_files']: assert sha(root / pin['path']) == pin['sha256'], pin['path']
    protected.append({'packet': filename, 'sha256': sha(path), 'pins_checked': len(packet['pinned_files']), 'mismatches': 0})
core_test = root / 'core/ui/src/test/java/com/eli/ballisticspec/core/ui/components/picker/BallisticWheelIndexBoundaryTest.kt'
assert core_test.read_bytes() == (ref / 'o05-stage2-predeclared-BallisticWheelIndexBoundaryTest.kt.snapshot').read_bytes()
native_test = root / 'app/src/test/java/com/eli/ballisticspec/ui/picker/BallisticWheelPickerBoundaryTest.kt'
assert native_test.read_bytes() == (ref / 'o05-native-controls3-actual-pretest.kt.snapshot').read_bytes()
outputs = []
for name in ['o05-index-postrepair.xml', 'o05-native-postrepair.xml']:
    tree = ET.parse(ref / name).getroot()
    assert tree.get('tests') == '12' and tree.get('failures') == '0' and tree.get('errors') == '0' and tree.get('skipped') == '0'
    outputs.append({'path': name, 'attributes': tree.attrib})
compiler = []
for p in ref.iterdir():
    if p.is_file() and p.name.startswith(('o05-index-green-executed', 'o05-native-green-executed')) and p.suffix == '.json':
        data = json.loads(p.read_text(encoding='utf-8')); assert data['incremental'] is False
        compiler.append({'path': p.name, 'task': data['task'], 'incremental': False})
gate = subprocess.run(['git', 'diff', '--check'], capture_output=True)
assert gate.returncode == 0
with (ref / 'o05-final-diff-check.txt').open('xb') as stream: stream.write(b'git diff --check PASS exit 0\n')
proof = {
    'status': 'O05 bounded repair frozen; high source/test review PENDING; no documentation closure yet.',
    'source': {'wheel': sha(wheel), 'helper': sha(helper), 'sheet': sha(picker / 'BallisticPickerBottomSheet.kt')},
    'scope': 'Only active count/start/both realIndex routes and latest selection callback. Sheet, empty return, clamp, listState/effect keys, mount suppression, haptic, viewport/animation/item tap behavior unchanged.',
    'proof': 'For valid n>1 infinite, C=min(10000, floor(MAX/n)) is in [1,10000]. Long count=n*C is in [n,MAX]. With 0<=safe<n, start=floor(C/2)*n+safe is nonnegative and <count (floor(C/2)<=C-1). All casts are proved representable. C=1 retains safe index in one bounded cycle. Finite/singleton branches unchanged. Framework virtual indices are nonnegative, so virtual%n is in [0,n) without addition overflow.',
    'no_extra_policy': 'No n=0 helper guards/caps or negative-virtual-index policy invented; actual Wheel returns on empty. Reorder/count-change/reset and malformed viewport policies remain OPEN.',
    'tests': 'Original core12 byte-identical; corrected native12 byte-identical. Core12/5->12/12; native corrected12/3->12/12. Native9 controls passed before repair, including four first-PASS corrected controls; no fabricated production RED.',
    'history': 'Source-preserving stage1 passed equivalence. Initial native compile-only subList failure, initial12/7, control12/5, observation1/1 and launch-only missing-init stale XML remain immutable qualified history. Stale-B RED stopped at B receipt assertion; final GREEN also executes A-empty assertion.',
    'cost': 'Arithmetic/latest callback O(1); viewport nearest selection O(visible rows), existing Sheet entries O(n). Timing/allocation NOT_RUN; cosmetic historical jitter-free claim is not benchmark evidence.',
    'limits': 'Very large lists use bounded one cycle, no universal endless claim. Public scrim accessibility action/public actual dialog dispatcher verified desktop; physical touch/back/device/optics NOT_RUN with no emulator. DI safety validation NOT_RUN under conditional Koin bypass.',
    'xml': outputs, 'compiler_actual_doFirst_false': compiler,
    'protected': protected, 'wheel_owned_hunks_reverse_byte_exact': True,
    'public_signatures_schema_resources_build': 'unchanged', 'diff_check': 'PASS 0'
}
new_json('o05-final-source-proof.json', proof)
prefixes = ('o05-final-', 'o05-repair-before-', 'o05-index-green', 'o05-index-postrepair', 'o05-native-green', 'o05-native-postrepair')
files = [p for p in ref.iterdir() if p.is_file() and p.name.startswith(prefixes)]
files += [wheel, helper, picker / 'BallisticPickerBottomSheet.kt', core_test, native_test]
packet = {'status': proof['status'], 'proof': 'o05-final-source-proof.json', 'protected': protected,
          'pinned_files': [{'path': str(p.relative_to(root)).replace('\\', '/'), 'sha256': sha(p)} for p in sorted(files)]}
new_json('o05-final-source-review-packet.json', packet)
print(json.dumps({'packet': 'docs/audits/math/reference/o05-final-source-review-packet.json', 'sha256': sha(ref / 'o05-final-source-review-packet.json'), 'pins': len(packet['pinned_files']), 'compiler_records': len(compiler), 'xml': outputs}, indent=2))
