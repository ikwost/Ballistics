"""Five fixed named selectors, sequential captures; no production edits or cleanup.

The historical packet leaf name predates expansion to selection/retry/overflow.
This launcher exits zero for complete captures, not for passing native tests.
Each execution JSON retains the actual runner exit and fresh XML outcomes.
"""
from pathlib import Path
import json
import subprocess
import sys

leaf=Path(__file__).resolve().parent
records=[]
for key in ['selection','save','delete','overflow','settings-overflow']:
    attempt=key+'-red-attempt1'
    proc=subprocess.run([sys.executable,'-B',str(leaf/'expanded_capture.py'),'run',attempt,key],check=False)
    if proc.returncode:
        raise SystemExit(proc.returncode)
    evidence=json.loads((leaf/(attempt+'-execution.json')).read_text(encoding='utf-8'))
    records.append(dict(selector=key,runner_exit=evidence['runner_exit'],xml=evidence['xml'],
        preservation_pass=evidence['preservation_pass'],source_pins_unchanged=evidence['source_pins_unchanged']))
with (leaf/'remaining-red-batch.json').open('x',encoding='utf-8',newline='\n') as out:
    json.dump(dict(scope='Five named native captures; wrapper completion is not a test PASS',records=records),out,indent=2)
    out.write('\n')
