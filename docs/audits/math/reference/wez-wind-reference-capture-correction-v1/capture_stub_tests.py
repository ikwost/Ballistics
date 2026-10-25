"""Freeze and run only the stdlib capture regression, with complete streams."""
import argparse
from datetime import datetime,timezone
import hashlib
import json
from pathlib import Path
import subprocess

HERE=Path(__file__).resolve().parent
ROOT=HERE.parents[4]

def pin(path):
    raw=path.read_bytes();return {'bytes':len(raw),'sha256':hashlib.sha256(raw).hexdigest().upper()}

def new(name,value):
    raw=value if isinstance(value,bytes) else (json.dumps(value,indent=2)+'\n').encode()
    with (HERE/name).open('xb') as f:f.write(raw)

def main():
    p=argparse.ArgumentParser();p.add_argument('--run',action='store_true');a=p.parse_args()
    if not a.run:p.print_help();return
    pins=[{'path':name,**pin(HERE/name)} for name in ('reference_aggregation.py','independent_reference_fixed.py','test_reference_aggregation.py','protocol.md','protocol.json','source-register.json')]
    new('preexecution-pins.json',{'frozen_utc':datetime.now(timezone.utc).isoformat(),'pins':pins,'fixed_generator_numerical_execution':'NOT_RUN'})
    command=[str(ROOT/'.venv-math/Scripts/python.exe'),'-B',str(HERE/'test_reference_aggregation.py')]
    started=datetime.now(timezone.utc).isoformat();result=subprocess.run(command,cwd=ROOT,stdout=subprocess.PIPE,stderr=subprocess.PIPE,check=False)
    new('stub-tests-stdout.txt',result.stdout);new('stub-tests-stderr.txt',result.stderr)
    unchanged=all(pin(HERE/r['path'])['sha256']==r['sha256'] for r in pins)
    outcome={'command_argv':command,'cwd':str(ROOT),'started_utc':started,'ended_utc':datetime.now(timezone.utc).isoformat(),
        'native_exit_code':result.returncode,'preexecution_pins_unchanged':unchanged,
        'stdout_pin':pin(HERE/'stub-tests-stdout.txt'),'stderr_pin':pin(HERE/'stub-tests-stderr.txt'),
        'scope':'Stdlib aggregation unit tests only; no scientific generator import/execution, SciPy/ODE/native/app/device process'}
    new('stub-tests-execution.json',outcome)
    print(json.dumps(outcome));print(result.stdout.decode('utf-8'));print(result.stderr.decode('utf-8'))
    raise SystemExit(result.returncode if unchanged else 2)

if __name__=='__main__':main()
