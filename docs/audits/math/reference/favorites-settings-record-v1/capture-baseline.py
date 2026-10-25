"""Task-owned recording utility; no application changes."""
from pathlib import Path
import hashlib,json,subprocess
ROOT=Path.cwd()
DIR=Path('docs/audits/math/reference/favorites-settings-record-v1')
def sha(b): return hashlib.sha256(b).hexdigest()
def put(name,b):
    p=DIR/name
    with p.open('xb') as f: f.write(b)
def git(*args): return subprocess.check_output(['git',*args])
def dump(v): return (json.dumps(v,indent=2,sort_keys=True,ensure_ascii=False)+'\n').encode('utf-8')
files=git('ls-files','--cached','--others','--exclude-standard','-z').decode().split('\0')
hashes={p:sha(Path(p).read_bytes()) for p in files if p and not p.startswith(DIR.as_posix()+'/') and Path(p).is_file()}
for name,args in [('status.snapshot',('status','--porcelain=v1','-uall')),('diff.diff',('diff','--binary')),('staged.diff',('diff','--cached','--binary')),('head.snapshot',('rev-parse','HEAD')),('stage.snapshot',('ls-files','--stage'))]: put(name,git(*args))
index=Path(git('rev-parse','--git-path','index').decode().strip())
put('index.snapshot',index.read_bytes())
paths=['docs/audits/math/source-scan-routing.json','docs/audits/math/inventory.md','docs/audits/math/report.md','docs/audits/math/evidence.md','docs/features/favorites-profiles.md','docs/audit-remediation.md','docs/audits/math/source-scan-current.md','docs/audits/math/source-scan-current.manifest.json']
archives=[]
for i,p in enumerate(paths):
    b=Path(p).read_bytes(); name=f'before-{i:02d}-{Path(p).name}.snapshot'; put(name,b)
    archives.append(dict(path=p,archive=(DIR/name).as_posix(),bytes=len(b),sha256=sha(b)))
manifest=json.loads(Path(paths[-1]).read_bytes())
print('manifest keys',list(manifest))
put('baseline.json',dump(dict(files=hashes,archives=archives,head=git('rev-parse','HEAD').decode().strip(),index_sha256=sha(index.read_bytes()),stage_sha256=sha(git('ls-files','--stage')),tracked_and_untracked_count=len(hashes))))
print('baseline preserved',len(hashes),'files',len(archives),'raw archives')
