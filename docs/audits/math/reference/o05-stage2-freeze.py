"""Capture actual unchanged-picker baseline, including fixture limitations."""
from pathlib import Path
import hashlib
import json
import subprocess
import xml.etree.ElementTree as ET

root = Path.cwd()
ref = root / 'docs/audits/math/reference'
def sha(path): return hashlib.sha256(path.read_bytes()).hexdigest().upper()
def new_json(name, obj):
    with (ref / name).open('xb') as stream:
        stream.write((json.dumps(obj, ensure_ascii=True, indent=2) + '\n').encode('utf-8'))

protected = []
for filename in ['o05-stage1-extraction-review-packet.json', 'w08-ui-final-review-packet.json', 'w08-documentation-corrected-review-packet.json']:
    path = ref / filename
    obj = json.loads(path.read_text(encoding='utf-8'))
    for pin in obj['pinned_files']:
        assert sha(root / pin['path']) == pin['sha256'], pin['path']
    protected.append({'packet': filename, 'sha256': sha(path), 'pins_checked': len(obj['pinned_files']), 'mismatches': 0})

xml = []
for filename in ['o05-index-prerepair.xml', 'o05-native-prerepair2.xml']:
    tree = ET.parse(ref / filename).getroot()
    cases = [{'name': t.get('name'), 'status': 'PASS' if t.find('failure') is None else 'FAIL',
              'first_failure': None if t.find('failure') is None else t.find('failure').get('message')}
             for t in tree.findall('testcase')]
    xml.append({'path': filename, 'attributes': tree.attrib, 'cases': cases})
compiler = []
for path in sorted(ref.iterdir()):
    if path.name.startswith(('o05-index-red-executed', 'o05-native-red-executed', 'o05-native-red2-executed')) and path.suffix == '.json':
        obj = json.loads(path.read_text(encoding='utf-8'))
        assert obj['incremental'] is False
        compiler.append({'path': path.name, 'task': obj['task'], 'incremental': False})
gate = subprocess.run(['git', 'diff', '--check'], capture_output=True)
assert gate.returncode == 0
with (ref / 'o05-stage2-diff-check.txt').open('xb') as stream:
    stream.write(b'git diff --check: PASS exit 0; Git line-ending notices do not change files.\n')
assessment = {
    'status': 'O05 actual baseline frozen; high preparation review PENDING; no production repair.',
    'predeclared': 'o05-stage2-predeclared-plan.json and exact source snapshots precede outputs.',
    'core': '12 tests / 5 assertion failures / 0 errors / 7 passing controls. Count/start overflow and MAX modulo genuine RED.',
    'native': '12 tests / 7 failures / 0 errors. Three genuine production RED; four fixture/control limitations, five first-coverage PASS.',
    'native_genuine_RED': ['infiniteMaximumListRendersInitialSeven: negative LazyColumn count',
                           'finiteMaximumListUsesValidModuloForActualItemLookup: negative actual option index',
                           'replacingSameSizeCallbackUsesComposedListenerAfterRealScroll: B composed, distinct actual scroll still captured by A'],
    'native_fixture_control_limits': ['Wheel/explanation Dismiss action matcher under isDialog finds no node; not a production dismissal defect.',
                                     'Custom option label has two actual infinite-wheel copies; single-node test ambiguous.',
                                     'Actual activity onBackPressedDispatcher produced no modal dismissal in this SDK34 desktop harness; no fabricated private callback.'],
    'compile_history': 'First native attempt NOT_EXECUTED/no XML: AbstractList plus ImmutableList required explicit subList override. Archived original fixture; corrected only immutable bounded sub-list view, unchanged expectations. Second native invocation executed.',
    'production': 'Stage1 Wheel/helper/Sheet byte-identical. No Long/modulo/callback fixes, UI/schema/resources/build changes.',
    'harness': 'Early invocation-only kotlin.incremental=false; actual doFirst records checked. Selected-only is not execution. App Koin compileSafety true->false bypass means DI correctness NOT_RUN. No emulator/manual cache changes.',
    'next': 'Await high/root fixture adequacy or narrow test-control diagnostics before repair. No production modification authorized by this packet.',
    'xml': xml, 'actual_compiler_records': compiler, 'protected': protected, 'diff_check': 'PASS 0'
}
new_json('o05-stage2-baseline-assessment.json', assessment)
files = [p for p in ref.iterdir() if p.is_file() and p.name.startswith(('o05-stage2-', 'o05-index-', 'o05-native-'))]
files += [root / 'core/ui/src/test/java/com/eli/ballisticspec/core/ui/components/picker/BallisticWheelIndexBoundaryTest.kt',
          root / 'app/src/test/java/com/eli/ballisticspec/ui/picker/BallisticWheelPickerBoundaryTest.kt']
packet = {'status': assessment['status'], 'assessment': 'o05-stage2-baseline-assessment.json', 'protected': protected,
          'pinned_files': [{'path': str(p.relative_to(root)).replace('\\', '/'), 'sha256': sha(p)} for p in sorted(files)]}
new_json('o05-stage2-baseline-review-packet.json', packet)
print(json.dumps({'packet': 'docs/audits/math/reference/o05-stage2-baseline-review-packet.json',
                  'sha256': sha(ref / 'o05-stage2-baseline-review-packet.json'), 'pins': len(packet['pinned_files']),
                  'actual_compiler_records': len(compiler)}, indent=2))
