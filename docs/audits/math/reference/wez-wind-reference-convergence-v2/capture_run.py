"""Explicit unique capture of the independent Python process only."""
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

def main():
    p=argparse.ArgumentParser();p.add_argument('--mode',choices=['generate','verify']);a=p.parse_args()
    if not a.mode:p.print_help();return
    paths=[HERE/(a.mode+suffix) for suffix in ('-stdout.txt','-stderr.txt','-execution.json')]
    assert not any(path.exists() for path in paths),'Refuse overwrite capture'
    command=[str(ROOT/'.venv-math/Scripts/python.exe'),'-B',str(HERE/'independent_reference.py'),'--'+a.mode]
    started=datetime.now(timezone.utc).isoformat()
    result=subprocess.run(command,cwd=ROOT,stdout=subprocess.PIPE,stderr=subprocess.PIPE,check=False)
    for path,raw in zip(paths[:2],(result.stdout,result.stderr),strict=True):
        with path.open('xb') as f:f.write(raw)
    execution={'command_argv':command,'cwd':str(ROOT),'started_utc':started,'ended_utc':datetime.now(timezone.utc).isoformat(),
        'native_exit_code':result.returncode,'script_pin':pin(HERE/'independent_reference.py'),'protocol_pin':pin(HERE/'protocol.json'),
        'source_register_pin':pin(HERE/'source-register.json'),'stdout_pin':pin(paths[0]),'stderr_pin':pin(paths[1]),
        'capture_scope':'Complete independent Python OS stdout/stderr; no Gradle/application/native/device process'}
    with paths[2].open('x',encoding='utf-8',newline='\n') as f:json.dump(execution,f,indent=2);f.write('\n')
    print(json.dumps(execution));print(result.stdout.decode('utf-8'));print(result.stderr.decode('utf-8'))
    raise SystemExit(result.returncode)

if __name__=='__main__':main()
