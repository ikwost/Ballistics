"""Explicit run/capture wrapper: complete child byte streams, no app execution."""
import argparse
from datetime import datetime, timezone
import hashlib
import json
from pathlib import Path
import subprocess

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[4]

def main():
    p = argparse.ArgumentParser()
    p.add_argument('--mode', choices=['generate', 'verify'])
    p.add_argument('--label')
    a = p.parse_args()
    if not a.mode:
        p.print_help()
        return
    assert a.label and a.label.replace('-', '').isalnum()
    leaves = [HERE/(a.label+suffix) for suffix in ('-stdout.txt', '-stderr.txt', '-execution.json')]
    assert not any(x.exists() for x in leaves), 'Refuse overwrite capture'
    command = [str(ROOT/'.venv-math/Scripts/python.exe'), '-B', str(HERE/'independent_reference.py'), '--'+a.mode]
    started = datetime.now(timezone.utc).isoformat()
    completed = subprocess.run(command,cwd=ROOT,stdout=subprocess.PIPE,stderr=subprocess.PIPE,check=False)
    for path, raw in zip(leaves[:2],[completed.stdout,completed.stderr]):
        with path.open('xb') as f:
            f.write(raw)
    outcome = {'command_argv': command, 'cwd': str(ROOT), 'started_utc': started,
               'ended_utc': datetime.now(timezone.utc).isoformat(), 'native_exit_code': completed.returncode,
               'script_sha256': hashlib.sha256((HERE/'independent_reference.py').read_bytes()).hexdigest().upper(),
               'stdout': leaves[0].name, 'stderr': leaves[1].name,
               'capture_scope': 'Complete independent Python child stdout/stderr bytes; no Gradle, app or device execution'}
    with leaves[2].open('x',encoding='utf-8',newline='\n') as f:
        json.dump(outcome,f,indent=2)
        f.write('\n')
    print(json.dumps(outcome))
    print(completed.stdout.decode('utf-8'))
    print(completed.stderr.decode('utf-8'))
    raise SystemExit(completed.returncode)

if __name__ == '__main__':
    main()
