"""Create a fresh capture view binding prepared2 source pins; preserve prior harness."""
import ast
import hashlib
import json
from pathlib import Path

ROOT = Path.cwd()
LEAF = Path(__file__).resolve().parent
source = (LEAF / 'capture.py').read_text(encoding='utf-8')
old = "selected.add(LEAF / 'implementation-source-pins.json')"
assert source.count(old) == 1
source = source.replace(old, "selected.add(LEAF / 'implementation-source-pins-prepared2.json')\n    selected.add(LEAF / 'fixture-retry-prepared2.json')")
ast.parse(source)
with (LEAF / 'capture_prepared2.py').open('x', encoding='utf-8', newline='') as out:
    out.write(source)
for name in ['prepare_fixture_retry.py', 'run_first_stage_retry.py', 'prepare_retry_capture.py']:
    ast.parse((LEAF / name).read_text(encoding='utf-8'))
records = []
for name in ['capture.py', 'capture_prepared2.py', 'run_first_stage_retry.py', 'implementation-source-pins-prepared2.json',
             'implementation-owned-sources-prepared2.zip', 'fixture-retry-prepared2.json', 'native-selectors.json']:
    data = (LEAF / name).read_bytes()
    records.append(dict(path=(LEAF / name).relative_to(ROOT).as_posix(), bytes=len(data), sha256=hashlib.sha256(data).hexdigest().upper()))
with (LEAF / 'retry-launcher-prepared2.json').open('x', encoding='utf-8', newline='\n') as out:
    json.dump(dict(records=records, python_syntax='PASS', native='NOT_RUN',
        command='& ./.venv-docs/Scripts/python.exe -B docs/audits/math/reference/partial-save-green-v1/run_first_stage_retry.py',
        capture_delta='Only bound implementation source-pins input changed to prepared2; fixture classification added to source archive.'), out, indent=2)
    out.write('\n')
print('Retry launcher prepared; Python syntax PASS. Native NOT_RUN.')
