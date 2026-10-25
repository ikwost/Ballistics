"""Run only the twenty reviewed named protection classes after the GREEN pair."""
import json
from pathlib import Path
import subprocess
import sys

leaf = Path(__file__).resolve().parent
assert json.loads((leaf / 'green-pair-execution.json').read_text())['outcome'] == 'PASS'
assert not (leaf / 'protection-execution.json').exists()
whitelist = json.loads((leaf / 'native-whitelist.json').read_text())
selectors = [name for name, row in whitelist.items() if row['phase'] == 'AFTER_PAIR_PASS_ONLY']
assert len(selectors) == 20
rows = []
for index, selector in enumerate(selectors, 1):
    attempt = f'protection-{index:02d}-attempt1'
    assert not any(leaf.glob(attempt + '-*'))
    result = subprocess.run([sys.executable, '-B', str(leaf / 'capture.py'), 'run', attempt, selector],
                            cwd=Path.cwd(), capture_output=True)
    (leaf / (attempt + '-helper.stdout.txt')).write_bytes(result.stdout)
    (leaf / (attempt + '-helper.stderr.txt')).write_bytes(result.stderr)
    path = leaf / (attempt + '-execution.json')
    native = json.loads(path.read_text()) if path.exists() else None
    row = dict(selector=selector, attempt=attempt, helper_exit=result.returncode,
               native_exit=native['runner_exit'] if native else None,
               outcome=native['outcome'] if native else 'NOT_RUN',
               suite=native['xml']['suite'] if native and native['xml'] else None)
    rows.append(row)
    print(json.dumps(row), flush=True)
    if result.returncode != 0 or not native or native['outcome'] != 'PASS':
        break
passed = len(rows) == len(selectors) and all(row['outcome'] == 'PASS' for row in rows)
with (leaf / 'protection-execution.json').open('x', encoding='utf-8', newline='\n') as stream:
    json.dump(dict(outcome='PASS' if passed else 'NOT_PASS', expected_classes=len(selectors),
                   completed_classes=len(rows), results=rows), stream, indent=2)
    stream.write('\n')
raise SystemExit(0 if passed else 1)
