"""Capture exact task command, UTC bounds, native exit and both streams."""
from pathlib import Path
import datetime, json, subprocess, sys
here=Path(__file__).resolve().parent
name=sys.argv[1]; command=sys.argv[2:]
start=datetime.datetime.now(datetime.timezone.utc).isoformat()
result=subprocess.run(command,cwd=here.parents[4],stdout=subprocess.PIPE,stderr=subprocess.PIPE)
end=datetime.datetime.now(datetime.timezone.utc).isoformat()
for label,data in [('stdout',result.stdout),('stderr',result.stderr)]:
    (here/(name+'.'+label+'.log')).write_bytes(data.decode('utf-8',errors='strict').encode('utf-8'))
receipt={'command':command,'startedUtc':start,'endedUtc':end,'exitCode':result.returncode,'stdout':name+'.stdout.log','stderr':name+'.stderr.log'}
(here/(name+'.json')).write_bytes((json.dumps(receipt,indent=2)+'\n').encode('utf-8'))
print(json.dumps(receipt))
for stream in (result.stdout,result.stderr):
    print('\n'.join(stream.decode('utf-8').splitlines()[-8:]))
