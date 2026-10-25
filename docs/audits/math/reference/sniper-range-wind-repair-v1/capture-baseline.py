from pathlib import Path
import subprocess, hashlib, json, datetime
root = Path.cwd()
packet = root / 'docs/audits/math/reference/sniper-range-wind-repair-v1'
def git(*args):
    return subprocess.run(['git', *args], check=True, capture_output=True).stdout
def pin(p):
    b=p.read_bytes(); return {'sha256':hashlib.sha256(b).hexdigest(), 'bytes':len(b)}
for name,args in [('baseline-status.snapshot',['status','--porcelain=v1','-uall']),('baseline.diff',['diff','--binary']),('baseline-staged.diff',['diff','--cached','--binary']),('baseline-head.snapshot',['rev-parse','HEAD']),('baseline-index.snapshot',['ls-files','--stage'])]:
    (packet/name).write_bytes(git(*args))
paths=set(git('ls-files','-z').decode().split('\0')+git('ls-files','--others','--exclude-standard','-z').decode().split('\0'))
pins={p:pin(root/p) for p in sorted(paths) if p and (root/p).is_file() and not p.startswith('docs/audits/math/reference/sniper-range-wind-repair-v1/')}
(packet/'baseline-pins.json').write_text(json.dumps({'utc':datetime.datetime.now(datetime.timezone.utc).isoformat(),'files':pins},indent=2)+'\n',encoding='utf-8')
print('BASELINE', len(pins), 'raw files; full diff archived')
