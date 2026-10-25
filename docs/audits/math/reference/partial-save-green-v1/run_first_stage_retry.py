"""Parent-invoked fixed four-case continuation; stop at first non-PASS."""
import hashlib
import json
import subprocess
import sys
from pathlib import Path

ROOT = Path.cwd()
LEAF = Path(__file__).resolve().parent
FIXED = [('room-cancellation', 'room-cancellation-green-attempt2'),
         ('form-ownership', 'form-ownership-green-attempt1'),
         ('delete-pending', 'delete-pending-green-attempt1')]
selectors = json.loads((LEAF / 'native-selectors.json').read_text(encoding='utf-8'))
prepared = json.loads((LEAF / 'fixture-retry-prepared2.json').read_text(encoding='utf-8'))
assert hashlib.sha256((LEAF / 'native-selectors.json').read_bytes()).hexdigest().upper() == prepared['selectors_unchanged']['sha256']
for row in json.loads((LEAF / 'implementation-source-pins-prepared2.json').read_text(encoding='utf-8')):
    data = (ROOT / row['path']).read_bytes()
    assert len(data) == row['bytes'] and hashlib.sha256(data).hexdigest().upper() == row['sha256'], row['path']
retained = [k for k, v in selectors.items() if v['stage'] == 'first' and k not in dict(FIXED)]
assert len(retained) == 9
assert sum(selectors[k]['expected_tests'] for k in retained) == 36
for key in retained:
    assert json.loads((LEAF / (key + '-green-attempt1-execution.json')).read_text(encoding='utf-8'))['outcome'] == 'PASS', key
for key, attempt in FIXED:
    assert key in selectors and selectors[key]['stage'] == 'first'
    assert not any(LEAF.glob(attempt + '-*')), 'Fresh labels required'
for key, attempt in FIXED:
    process = subprocess.run([sys.executable, '-B', str(LEAF / 'capture_prepared2.py'), 'run', attempt, key], capture_output=True)
    for channel in ['stdout', 'stderr']:
        with (LEAF / (attempt + '-orchestrator.' + channel + '.txt')).open('xb') as out:
            out.write(getattr(process, channel))
    path = LEAF / (attempt + '-execution.json')
    result = json.loads(path.read_text(encoding='utf-8')) if path.is_file() else {}
    print(json.dumps(dict(key=key, capture_exit=process.returncode, runner_exit=result.get('runner_exit'),
        outcome=result.get('outcome'), suite=(result.get('xml') or {}).get('suite'))), flush=True)
    if process.returncode or result.get('outcome') != 'PASS':
        sys.exit(1)
print('First stage: 40 cases PASS (36 retained plus 4 continuation). Protection remains separate.', flush=True)
