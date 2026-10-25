from pathlib import Path
import hashlib,json,subprocess
R=Path.cwd(); D=R/'docs/audits/math/reference/source-scan-numeric-hygiene-v1'
def digest(b): return hashlib.sha256(b).hexdigest()
def put(name,b):
 p=D/name
 with p.open('xb') as f:f.write(b)
def git(*args):return subprocess.run(['git','--no-optional-locks',*args],cwd=R,check=True,stdout=subprocess.PIPE,stderr=subprocess.PIPE).stdout
status=git('status','--porcelain=v1','-z','--untracked-files=all'); put('status.snapshot',status)
for name,args in [('head.snapshot',('rev-parse','HEAD')),('stage.snapshot',('ls-files','--stage','-z')),('baseline.diff',('diff','--binary')),('baseline-cached.diff',('diff','--cached','--binary'))]: put(name,git(*args))
index=Path(git('rev-parse','--git-path','index').decode().strip());index=index if index.is_absolute() else R/index;put('index.snapshot',index.read_bytes())
shared=git('rev-parse','--shared-index-path').decode().strip()
if shared:put('shared-index.snapshot',(R/shared).read_bytes())
paths=sorted(set(git('ls-files','--cached','-z').split(b'\0')+git('ls-files','--others','--exclude-standard','-z').split(b'\0'))-{b''})
pins={}
for raw in paths:
 p=raw.decode('utf8');f=R/p
 if p.startswith('docs/audits/math/reference/source-scan-numeric-hygiene-v1/'):continue
 pins[p]={'sha256':digest(f.read_bytes()),'bytes':f.stat().st_size} if f.is_file() else {'absent':True}
put('baseline.json',(json.dumps({'files':pins,'shared_index':shared},indent=2,sort_keys=True)+'\n').encode())
archive=['docs/audits/math/build_source_scan.py','scripts/agent/test_math_source_scan.py','docs/audits/math/report.md','docs/audits/math/evidence.md','docs/agent-workflows.md','docs/audits/math/source-scan.md','docs/audits/math/source-scan-routing.json','docs/audits/math/inventory.md','docs/audits/math/source-scan-current.md','docs/audits/math/source-scan-current.manifest.json','docs/audits/math/reference/build_source_scan-3550f351.py.snapshot','docs/audits/math/reference/resource-source-record-v1/review-packet.json','docs/audits/math/scan-hardening-v1-execution.json']
for i,p in enumerate(archive):put(f'before-{i:02d}-{Path(p).name}.snapshot',(R/p).read_bytes())
print(json.dumps({'baseline_files':len(pins),'archives':len(archive),'head':git('rev-parse','HEAD').decode().strip()}))