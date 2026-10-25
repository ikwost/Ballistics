"""File-backed documentation gates only; no native/application test entry."""
from pathlib import Path
import json
import os
import shutil
import subprocess
import sys
import tempfile
import time

HERE=Path(__file__).resolve().parent
ROOT=HERE.parents[4]
GATES={'focused':'test_document_source_contexts.ps1','links':'test_document_targets.ps1',
       'helpers':'test_agent_tools.ps1','docs':'verify_docs.ps1'}
gate,attempt=sys.argv[1:]
assert gate in GATES and attempt in ('1','2','3')
prefix=HERE/(gate+'-attempt'+attempt)
staging=Path(tempfile.mkdtemp(prefix='ballisticspec_doc_capture_'))
active=staging/(gate+'-attempt'+attempt)
args=[str(Path(os.environ['SystemRoot'])/'System32/WindowsPowerShell/v1.0/powershell.exe'),'-NoProfile','-ExecutionPolicy','Bypass','-Command',
      "[Console]::OutputEncoding=[Text.UTF8Encoding]::new($false); & ./scripts/agent/"+GATES[gate]]
start=time.time()
with Path(str(active)+'-stdout.txt').open('xb') as out,Path(str(active)+'-stderr.txt').open('xb') as err:
    try:
        result=subprocess.run(args,cwd=ROOT,stdout=out,stderr=err,check=False)
    except OSError as e:
        with Path(str(prefix)+'-launch-failure.json').open('x',encoding='utf-8',newline='\n') as f:
            json.dump({'status':'NOT_EXECUTED','command':args,'error':str(e)},f,indent=2);f.write('\n')
        raise
record={'command':args,'cwd':str(ROOT),'exit':result.returncode,'elapsed_seconds':time.time()-start,
        'scope':'documentation/helper only; no application/native numerical execution',
        'capture_staging':str(staging),'archival':'completed stdout/stderr copied only after process exit'}
for suffix in ('-stdout.txt','-stderr.txt'):
    with Path(str(active)+suffix).open('rb') as source,Path(str(prefix)+suffix).open('xb') as dest:
        shutil.copyfileobj(source,dest)
with Path(str(prefix)+'-exit.json').open('x',encoding='utf-8',newline='\n') as f:json.dump(record,f,indent=2);f.write('\n')
print(json.dumps(record))
