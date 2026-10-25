import hashlib, json, pathlib, subprocess
root = pathlib.Path.cwd()
out = pathlib.Path(__file__).parent
def put(name, raw):
    with (out / name).open('xb') as f: f.write(raw)
def git(*args): return subprocess.check_output(['git', *args])
for name, args in [('baseline-status.snapshot', ('status','--porcelain=v1','-z')), ('baseline.diff', ('diff','--binary')), ('baseline-staged.diff', ('diff','--cached','--binary')), ('baseline-head.snapshot', ('rev-parse','HEAD'))]: put(name, git(*args))
paths = set(git('ls-files','-z').decode().split('\0')) | set(git('ls-files','--others','--exclude-standard','-z').decode().split('\0'))
rows=[]
for p in sorted(paths):
    source=root/p
    if not p or not source.is_file() or out in source.parents: continue
    raw=source.read_bytes(); rows.append(dict(path=p, sha256=hashlib.sha256(raw).hexdigest(), bytes=len(raw)))
put('baseline.json', (json.dumps(dict(scope='Fresh sole-writer baseline after historical metadata recovery, before bounded readiness/liveness remediation',files=rows),indent=2)+'\n').encode())
prefix='feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/'
for name in ['AddEditProfileViewModel.kt','ProfileFormOperationOwnership.kt','components/BallisticAmmunitionBallisticsSection.kt']:
    put(pathlib.Path(name).name+'.before.snapshot',(root/prefix/name).read_bytes())
print(json.dumps(dict(baseline_files=len(rows),production=[r for r in rows if r['path'] in [prefix+n for n in ['AddEditProfileViewModel.kt','ProfileFormOperationOwnership.kt','components/BallisticAmmunitionBallisticsSection.kt']]]),indent=2))
