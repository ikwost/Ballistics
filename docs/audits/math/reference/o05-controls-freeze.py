"""Freeze corrected observable Modal controls; retain all prior failing stages."""
from pathlib import Path
import hashlib
import difflib
import json
import subprocess
import xml.etree.ElementTree as ET
root = Path.cwd()
ref = root / 'docs/audits/math/reference'
test = root / 'app/src/test/java/com/eli/ballisticspec/ui/picker/BallisticWheelPickerBoundaryTest.kt'
def sha(p): return hashlib.sha256(p.read_bytes()).hexdigest().upper()
def new_json(name, obj):
    with (ref / name).open('xb') as stream:
        stream.write((json.dumps(obj, ensure_ascii=True, indent=2) + '\n').encode('utf-8'))

protected = []
for filename in ['o05-stage1-extraction-review-packet.json', 'o05-stage2-baseline-review-packet.json', 'w08-ui-final-review-packet.json', 'w08-documentation-corrected-review-packet.json']:
    path = ref / filename
    packet = json.loads(path.read_text(encoding='utf-8'))
    exceptions = []
    for pin in packet['pinned_files']:
        if sha(root / pin['path']) == pin['sha256']: continue
        assert filename == 'o05-stage2-baseline-review-packet.json' and pin['path'] == str(test.relative_to(root)).replace('\\', '/')
        archive = ref / 'o05-modal-controls-before-diagnostic.kt.snapshot'
        assert sha(archive) == pin['sha256']
        exceptions.append({'path': pin['path'], 'reason': 'Authorized test-only Modal selectors/public dialog routing; exact old bytes archived', 'archive': str(archive.relative_to(root)).replace('\\', '/')})
    protected.append({'packet': filename, 'sha256': sha(path), 'pins_checked': len(packet['pinned_files']), 'authorized_exceptions': exceptions})

actual = ET.parse(ref / 'o05-native-controls3-actual.xml').getroot()
assert actual.get('tests') == '12' and actual.get('failures') == '3' and actual.get('errors') == '0', actual.attrib
failed = [t.get('name') for t in actual.findall('testcase') if t.find('failure') is not None]
assert set(failed) == {'infiniteMaximumListRendersInitialSeven', 'finiteMaximumListUsesValidModuloForActualItemLookup', 'replacingSameSizeCallbackUsesComposedListenerAfterRealScroll'}
before = (ref / 'o05-modal-controls-before-diagnostic.kt.snapshot').read_text(encoding='utf-8')
delta = ''.join(difflib.unified_diff(before.splitlines(True), test.read_text(encoding='utf-8').splitlines(True), fromfile='before-native-control-diagnostics', tofile=str(test.relative_to(root))))
with (ref / 'o05-corrected-controls-owned.diff').open('xb') as stream: stream.write(delta.encode('utf-8'))
gate = subprocess.run(['git', 'diff', '--check'], capture_output=True)
assert gate.returncode == 0
with (ref / 'o05-corrected-controls-diff-check.txt').open('xb') as stream: stream.write(b'git diff --check PASS exit 0\n')
assessment = {
    'status': 'O05 corrected baseline frozen; high adequacy review PENDING; production remains old extracted behavior.',
    'actual_native': {'attributes': actual.attrib, 'genuine_RED_methods': failed, 'already_passing_controls': 9},
    'core': 'Unchanged retained 12 / 5 genuine RED, 0 errors; no redundant rerun.',
    'history': ['Native compile1 NOT_EXECUTED: subList interface conflict, corrected test-only.',
                'Initial actual native12/7: three production RED, four fixture/control limitations, five controls PASS.',
                'Observation-only diagnostic1/1 PASS: actual ModalBottomSheetDialogWrapper -> ComponentDialog public dispatcher owner; merged/unmerged scrim Close sheet OnClick, no Dismiss action.',
                'Control attempt2 actual12/5: three production RED, wheel/explanation touch-center scrim misses; dialog dispatcher and custom control PASS.',
                'Third preparation launch rejected for absent init script: NOT_EXECUTED; accidentally copied prior XML is explicitly stale, never fresh gate evidence.',
                'Actual third runtime12/3: unchanged genuine production failures; all nine controls PASS using observed scrim public accessibility action and public dialog dispatcher.'],
    'first_failure_qualification': 'Stale callback fails at B received assertion; later A-empty assertion not separately executed on RED. No weakened assertions, changed expected Float bits/order, or production repair.',
    'controls': 'Scrim public SemanticsActions.OnClick coverage is accessibility action coverage, not injected-touch hit geometry/device back. Custom first duplicate same entry is explicitly displayed. No private callback or Dialog.dismiss invocation.',
    'hypotheses': 'Modal selectors/control runtime attempts 1,2,3 now adequate; missing-init launch was not runtime hypothesis. No fourth attempt.',
    'primary': ['https://developer.android.com/reference/androidx/activity/OnBackPressedDispatcherOwner', 'https://robolectric.org/javadoc/4.17/org/robolectric/shadows/ShadowDialog.html'],
    'remaining': 'Injected device scrim/back/hardware behavior NOT_RUN because desktop accessibility action and public dispatcher do not reproduce physical input; no emulator permitted. Reorder/count/geometry/reset policies remain OPEN.',
    'protected': protected, 'diff_check': 'PASS 0', 'harness': 'Actual doFirst false records, selected-only not execution; app Koin safety bypass DI correctness NOT_RUN.'
}
new_json('o05-corrected-controls-assessment.json', assessment)
prefixes = ('o05-modal-', 'o05-native-controls', 'o05-controls3-', 'o05-corrected-controls-', 'o05-controls-freeze')
files = [p for p in ref.iterdir() if p.is_file() and p.name.startswith(prefixes)]
files += [test, root / 'app/src/test/java/com/eli/ballisticspec/ui/picker/BallisticPickerModalDiagnosticTest.kt']
packet = {'status': assessment['status'], 'assessment': 'o05-corrected-controls-assessment.json', 'protected': protected,
          'pinned_files': [{'path': str(p.relative_to(root)).replace('\\', '/'), 'sha256': sha(p)} for p in sorted(files)]}
new_json('o05-corrected-controls-review-packet.json', packet)
print(json.dumps({'packet': 'docs/audits/math/reference/o05-corrected-controls-review-packet.json', 'sha256': sha(ref / 'o05-corrected-controls-review-packet.json'), 'pins': len(packet['pinned_files'])}, indent=2))
