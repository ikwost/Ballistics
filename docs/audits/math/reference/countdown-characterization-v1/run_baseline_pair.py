"""Run the two fixed countdown baseline classes through the normal named runner."""
import json
from pathlib import Path
import subprocess
import sys

leaf = Path(__file__).resolve().parent
assert not (leaf / 'baseline-pair-execution.json').exists()
rows = []
for attempt, key in [('vm-attempt1', 'vm'), ('header-attempt1', 'header')]:
    assert not any(leaf.glob(attempt + '-*'))
    result = subprocess.run([sys.executable, '-B', str(leaf / 'capture.py'), 'run', attempt, key],
                            cwd=Path.cwd(), capture_output=True)
    (leaf / (attempt + '-helper.stdout.txt')).write_bytes(result.stdout)
    (leaf / (attempt + '-helper.stderr.txt')).write_bytes(result.stderr)
    path = leaf / (attempt + '-execution.json')
    native = json.loads(path.read_text()) if path.exists() else None
    row = dict(attempt=attempt, helper_exit=result.returncode,
               native_exit=native['runner_exit'] if native else None,
               outcome=native['outcome'] if native else 'NOT_RUN',
               suite=native['xml']['suite'] if native and native['xml'] else None)
    rows.append(row)
    print(json.dumps(row), flush=True)
    if result.returncode != 0:
        break
passed = len(rows) == 2 and all(row['outcome'] == 'PASS' for row in rows)
with (leaf / 'baseline-pair-execution.json').open('x', encoding='utf-8', newline='\n') as stream:
    json.dump(dict(outcome='PASS' if passed else 'NOT_PASS', results=rows), stream, indent=2)
    stream.write('\n')
raise SystemExit(0 if passed else 1)
