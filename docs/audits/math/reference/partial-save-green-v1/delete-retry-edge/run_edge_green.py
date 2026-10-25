"""Fixed four-selector GREEN continuation; parent native dispatch, stop at first non-PASS."""
import hashlib
import json
import subprocess
import sys
from pathlib import Path

ROOT = Path.cwd()
LEAF = Path(__file__).resolve().parent
FIXED = [
    ('edge', 'edge-green-attempt1', 5),
    ('selection', 'selection-green-attempt2', 4),
    ('delete', 'delete-green-attempt2', 2),
    ('delete-pending', 'delete-pending-green-attempt2', 1),
]


def verify(row):
    raw = (ROOT / row['path']).read_bytes()
    assert len(raw) == row['bytes'] and hashlib.sha256(raw).hexdigest().upper() == row['sha256'], row['path']


prepared = json.loads((LEAF / 'prepared2.json').read_text(encoding='utf-8'))
for row in prepared['source_pins']:
    verify(row)
verify(prepared['owned_sources'])
verify(prepared['owned_archive'])
verify(prepared['retained_red'])
for row in json.loads((LEAF / 'implementation-owned-source-pins-prepared2.json').read_text(encoding='utf-8')):
    verify(row)
selectors = json.loads((LEAF / 'green-native-selectors.json').read_text(encoding='utf-8'))
for key, attempt, count in FIXED:
    assert selectors[key]['expected_tests'] == count
    assert not any(LEAF.glob(attempt + '-*')), 'Fresh labels required: ' + attempt

results = []
for key, attempt, count in FIXED:
    # Capture helper output in memory. The nested capture keeps runner streams in TEMP,
    # then writes closed snapshots to this evidence leaf.
    proc = subprocess.run([sys.executable, '-B', str(LEAF / 'capture_prepared2.py'), 'run', attempt, key],
                          cwd=ROOT, capture_output=True)
    for channel in ['stdout', 'stderr']:
        with (LEAF / (attempt + '-orchestrator.' + channel + '.txt')).open('xb') as out:
            out.write(getattr(proc, channel))
    path = LEAF / (attempt + '-execution.json')
    result = json.loads(path.read_text(encoding='utf-8')) if path.is_file() else {}
    xml = result.get('xml') or {}
    suite = xml.get('suite') or {}
    passed = (proc.returncode == 0 and result.get('runner_exit') == 0 and result.get('outcome') == 'PASS'
              and xml.get('fresh') is True and suite.get('tests') == str(count)
              and all(suite.get(k) == '0' for k in ['failures', 'errors', 'skipped'])
              and result.get('source_pins_unchanged') is True and result.get('preservation_pass') is True)
    row = dict(key=key, attempt=attempt, capture_exit=proc.returncode, runner_exit=result.get('runner_exit'),
               outcome=result.get('outcome'), fresh_xml=xml.get('fresh'), suite=suite,
               source_pins_unchanged=result.get('source_pins_unchanged'),
               preservation_pass=result.get('preservation_pass'), accepted=passed)
    results.append(row)
    print(json.dumps(row), flush=True)
    if not passed:
        with (LEAF / 'edge-green-batch-execution.json').open('x', encoding='utf-8', newline='\n') as out:
            json.dump(dict(outcome='NOT_PASS', stopped_at=key, results=results), out, indent=2)
            out.write('\n')
        sys.exit(1)
with (LEAF / 'edge-green-batch-execution.json').open('x', encoding='utf-8', newline='\n') as out:
    json.dump(dict(outcome='PASS', cases=12, results=results), out, indent=2)
    out.write('\n')
print('Current edge/impacted selection/delete/pending: 12 cases PASS. Protection remains separate.', flush=True)
