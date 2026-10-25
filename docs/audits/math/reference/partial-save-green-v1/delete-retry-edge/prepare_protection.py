"""Prepare exactly the existing 22 named protection classes against current source pins."""
import ast
import json
import zipfile
from pathlib import Path

ROOT = Path.cwd()
LEAF = Path(__file__).resolve().parent
PARENT = LEAF.parent
base = (LEAF / 'capture_prepared2.py').read_text(encoding='utf-8')
ns = {'__file__': str(LEAF / 'capture_prepared2.py')}
exec(compile(base.split("mode = sys.argv[1]")[0], str(LEAF / 'capture_prepared2.py'), 'exec'), ns)
save, pin = ns['save'], ns['pin']
preserved = [pin(p) for p in sorted(PARENT.rglob('*')) if p.is_file()]
batch = json.loads((LEAF / 'edge-green-batch-execution.json').read_text(encoding='utf-8'))
assert batch['outcome'] == 'PASS' and batch['cases'] == 12 and len(batch['results']) == 4
for row in batch['results']:
    assert row['accepted'] and row['runner_exit'] == 0 and row['fresh_xml']
    execution = json.loads((LEAF / (row['attempt'] + '-execution.json')).read_text(encoding='utf-8'))
    assert execution['outcome'] == 'PASS' and execution['source_pins_unchanged'] and execution['preservation_pass']
    for source_pin in execution['post_source_pins']:
        assert pin(ROOT / source_pin['path']) == source_pin, source_pin['path']
old_owned = json.loads((LEAF / 'implementation-owned-source-pins-prepared2.json').read_text(encoding='utf-8'))
owned = [pin(ROOT / row['path']) for row in old_owned]
assert owned == old_owned and len(owned) == 33
with (PARENT / 'implementation-source-pins-prepared4.json').open('x', encoding='utf-8', newline='\n') as out:
    json.dump(owned, out, indent=2)
    out.write('\n')
with zipfile.ZipFile(PARENT / 'implementation-owned-sources-prepared4.zip', 'x', zipfile.ZIP_DEFLATED) as archive:
    for row in owned:
        archive.write(ROOT / row['path'], row['path'])
all_selectors = json.loads((PARENT / 'native-selectors.json').read_text(encoding='utf-8'))
selectors = {key: value for key, value in all_selectors.items() if value['stage'] == 'protection'}
assert len(selectors) == 22
assert all('*' not in value['class'] and '?' not in value['class'] for value in selectors.values())
save('protection-native-selectors.json', selectors)
text = base.replace("'green-native-selectors.json'", "'protection-native-selectors.json'")
text = text.replace("    selected.add(LEAF / 'implementation-source-pins-prepared2.json')", "    selected.add(LEAF.parent / 'implementation-source-pins-prepared4.json')\n    selected.update(ROOT / row['path'] for row in json.loads((LEAF.parent / 'implementation-source-pins-prepared4.json').read_text(encoding='utf-8')))\n    selected.add(LEAF / 'protection-prepared4.json')")
text = text.replace("green-", "protection-")
with (LEAF / 'capture_prepared4.py').open('x', encoding='utf-8', newline='\n') as out:
    out.write(text)
launcher = '''"""Fixed 22-class protection continuation; stop at first non-PASS; parent owns native dispatch."""
import hashlib
import json
import subprocess
import sys
from pathlib import Path
ROOT = Path.cwd()
LEAF = Path(__file__).resolve().parent
FIXED = FIXED_PLACEHOLDER
prepared = json.loads((LEAF / 'protection-prepared4.json').read_text(encoding='utf-8'))
def verify(row):
    raw = (ROOT / row['path']).read_bytes()
    assert len(raw) == row['bytes'] and hashlib.sha256(raw).hexdigest().upper() == row['sha256'], row['path']
for row in prepared['source_pins']:
    verify(row)
for name in ['owned_pins', 'owned_archive', 'selectors', 'root_selectors', 'green_batch']:
    verify(prepared[name])
for row in json.loads((ROOT / prepared['owned_pins']['path']).read_text(encoding='utf-8')):
    verify(row)
selectors = json.loads((LEAF / 'protection-native-selectors.json').read_text(encoding='utf-8'))
assert list(selectors) == FIXED and len(FIXED) == 22
for key in FIXED:
    assert selectors[key]['stage'] == 'protection' and '*' not in selectors[key]['class'] and '?' not in selectors[key]['class']
    assert not any(LEAF.glob(key + '-green-attempt1-*')), 'Fresh labels required: ' + key
results = []
for key in FIXED:
    attempt = key + '-green-attempt1'
    proc = subprocess.run([sys.executable, '-B', str(LEAF / 'capture_prepared4.py'), 'run', attempt, key], cwd=ROOT, capture_output=True)
    for channel in ['stdout', 'stderr']:
        with (LEAF / (attempt + '-orchestrator.' + channel + '.txt')).open('xb') as out:
            out.write(getattr(proc, channel))
    path = LEAF / (attempt + '-execution.json')
    execution = json.loads(path.read_text(encoding='utf-8')) if path.is_file() else {}
    xml = execution.get('xml') or {}
    suite = xml.get('suite') or {}
    passed = (proc.returncode == 0 and execution.get('runner_exit') == 0 and execution.get('outcome') == 'PASS'
        and xml.get('fresh') is True and int(suite.get('tests', 0)) > 0
        and all(suite.get(k) == '0' for k in ['failures', 'errors', 'skipped'])
        and execution.get('source_pins_unchanged') is True and execution.get('preservation_pass') is True)
    row = dict(key=key, attempt=attempt, capture_exit=proc.returncode, runner_exit=execution.get('runner_exit'),
        outcome=execution.get('outcome'), fresh_xml=xml.get('fresh'), suite=suite,
        source_pins_unchanged=execution.get('source_pins_unchanged'), preservation_pass=execution.get('preservation_pass'), accepted=passed)
    results.append(row)
    print(json.dumps(row), flush=True)
    if not passed:
        with (LEAF / 'protection-batch-execution.json').open('x', encoding='utf-8', newline='\\n') as out:
            json.dump(dict(outcome='NOT_PASS', stopped_at=key, results=results), out, indent=2)
            out.write('\\n')
        sys.exit(1)
with (LEAF / 'protection-batch-execution.json').open('x', encoding='utf-8', newline='\\n') as out:
    json.dump(dict(outcome='PASS', classes=len(results), cases=sum(int(row['suite']['tests']) for row in results), results=results), out, indent=2)
    out.write('\\n')
print('Protection: 22 named classes PASS; case count recorded from fresh XML.', flush=True)
'''.replace('FIXED_PLACEHOLDER', repr(list(selectors)))
for name, content in [('capture_prepared4.py', text), ('run_protection.py', launcher)]:
    ast.parse(content)
    if name == 'run_protection.py':
        with (LEAF / name).open('x', encoding='utf-8', newline='\n') as out:
            out.write(content)
ns4 = {'__file__': str(LEAF / 'capture_prepared4.py')}
exec(compile(text.split("mode = sys.argv[1]")[0], str(LEAF / 'capture_prepared4.py'), 'exec'), ns4)
source_pins = [pin(p) for p in ns4['sources']()]
save('protection-prepared4.json', dict(source_pins=source_pins,
    owned_pins=pin(PARENT / 'implementation-source-pins-prepared4.json'),
    owned_archive=pin(PARENT / 'implementation-owned-sources-prepared4.zip'),
    selectors=pin(LEAF / 'protection-native-selectors.json'), root_selectors=pin(PARENT / 'native-selectors.json'),
    green_batch=pin(LEAF / 'edge-green-batch-execution.json'),
    historical_artifacts_unchanged=preserved, native='NOT_RUN; parent dispatches',
    scope='22 existing named protection classes. Earlier focused results retain their own historical source identities; no all-45-current-build claim.'))
assert all(pin(ROOT / row['path']) == row for row in preserved)
print('Prepared protection: 22 fixed selectors;', len(owned), 'current owned pins;', len(source_pins), 'capture inputs; existing artifacts unchanged')
