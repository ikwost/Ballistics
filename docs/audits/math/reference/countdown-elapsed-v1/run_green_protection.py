"""Run the four fixed named countdown selections; capture.py records actual native outcomes."""
import json
from pathlib import Path
import subprocess
import sys

leaf = Path(__file__).resolve().parent
outcomes = []
for label, selector in [
    ('green-attempt1', 'vm'),
    ('header-protection-attempt1', 'header'),
    ('existing-vm-protection-attempt1', 'existing-vm'),
    ('graph-protection-attempt1', 'graph'),
]:
    result = subprocess.run([sys.executable, '-B', str(leaf / 'capture.py'), 'run', label, selector], capture_output=True)
    for channel in ['stdout', 'stderr']:
        with (leaf / (label + '-helper.' + channel + '.txt')).open('xb') as stream:
            stream.write(getattr(result, channel))
    record = leaf / (label + '-execution.json')
    native = json.loads(record.read_text(encoding='utf-8')) if record.exists() else None
    outcomes.append({'label': label, 'helper_exit': result.returncode, 'native': None if native is None else {key: native[key] for key in ['runner_exit', 'outcome', 'preservation_pass', 'source_pins_unchanged']}})
    print(json.dumps(outcomes[-1]), flush=True)
    if result.returncode or native is None or native['outcome'] != 'PASS':
        break
with (leaf / 'green-protection-pair-execution.json').open('x', encoding='utf-8', newline='\n') as stream:
    json.dump(outcomes, stream, indent=2)
    stream.write('\n')
sys.exit(0 if len(outcomes) == 4 and all(row['native'] and row['native']['outcome'] == 'PASS' for row in outcomes) else 1)
