"""Parent-invoked native stage only; stops at the first non-PASS capture for review."""
import json
import subprocess
import sys
from pathlib import Path

LEAF = Path(__file__).resolve().parent
selectors = json.loads((LEAF / 'native-selectors.json').read_text(encoding='utf-8'))
for key, config in selectors.items():
    if config['stage'] != 'first':
        continue
    attempt = key + '-green-attempt1'
    process = subprocess.run([sys.executable, '-B', str(LEAF / 'capture.py'), 'run', attempt, key], capture_output=True)
    with (LEAF / (attempt + '-orchestrator.stdout.txt')).open('xb') as out:
        out.write(process.stdout)
    with (LEAF / (attempt + '-orchestrator.stderr.txt')).open('xb') as out:
        out.write(process.stderr)
    execution_path = LEAF / (attempt + '-execution.json')
    result = json.loads(execution_path.read_text(encoding='utf-8')) if execution_path.is_file() else {}
    suite = (result.get('xml') or {}).get('suite')
    print(json.dumps(dict(key=key, capture_exit=process.returncode, runner_exit=result.get('runner_exit'),
        outcome=result.get('outcome'), suite=suite)), flush=True)
    if process.returncode or result.get('outcome') != 'PASS':
        sys.exit(1)
print('First stage complete; protection remains separately authorized after review.', flush=True)
