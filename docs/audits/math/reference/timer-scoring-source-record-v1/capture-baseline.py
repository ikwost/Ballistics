"""Task-owned immutable baseline capture; no application mutation."""
from pathlib import Path
import hashlib,json,subprocess
D=Path('docs/audits/math/reference/timer-scoring-source-record-v1')
def sha(b):return hashlib.sha256(b).hexdigest()
def git(*a):return subprocess.check_output(['git',*a])
def put(n,b):
    with (D/n).open('xb') as f:f.write(b)
def dump(v):return (json.dumps(v,indent=2,sort_keys=True,ensure_ascii=False)+'\n').encode('utf-8')
files=git('ls-files','--cached','--others','--exclude-standard','-z').decode().split('\0')
hashes={p:sha(Path(p).read_bytes()) for p in files if p and not p.startswith(D.as_posix()+'/') and Path(p).is_file()}
for n,a in [('status.snapshot',('status','--porcelain=v1','-uall')),('diff.diff',('diff','--binary')),('staged.diff',('diff','--cached','--binary')),('head.snapshot',('rev-parse','HEAD')),('stage.snapshot',('ls-files','--stage'))]:put(n,git(*a))
index=Path(git('rev-parse','--git-path','index').decode().strip());put('index.snapshot',index.read_bytes())
paths=['docs/audits/math/source-scan-routing.json','docs/audits/math/inventory.md','docs/audits/math/report.md','docs/audits/math/evidence.md','docs/features/shot-timer.md','docs/features/hit-factor.md','docs/audit-remediation.md','docs/audits/math/source-scan-current.md','docs/audits/math/source-scan-current.manifest.json']
archives=[]
for i,p in enumerate(paths):
    b=Path(p).read_bytes();n=f'before-{i:02d}-{Path(p).name}.snapshot';put(n,b);archives.append(dict(path=p,archive=(D/n).as_posix(),sha256=sha(b),bytes=len(b)))
put('baseline.json',dump(dict(files=hashes,archives=archives,head=git('rev-parse','HEAD').decode().strip(),index_sha256=sha(index.read_bytes()),stage_sha256=sha(git('ls-files','--stage')),shared_index=git('rev-parse','--shared-index-path').decode().strip(),tracked_and_untracked_count=len(hashes))))
print('Baseline',len(hashes),'raw pins;',len(archives),'document/routing/output archives')

