from pathlib import Path
import hashlib,json,subprocess
r=Path('docs/audits/math/reference');sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def new(n,b):
    with (r/n).open('xb') as f:f.write(b if isinstance(b,bytes) else (json.dumps(b,indent=2)+'\n').encode())
source=json.loads((r/'w17-final-source-review-packet.json').read_bytes())
for p in source['pinned_files']:assert sha(Path(p['path']).read_bytes())==p['sha256']
history=json.loads((r/'w17-protected-history.json').read_bytes())['pinned_files']
for p in history:assert sha(Path(p['path']).read_bytes())==p['sha256']
proof=json.loads((r/'w17-documentation-append-proof.json').read_bytes())['proofs']
for p in proof:
    current=Path(p['path']).read_bytes();old=(r/('w17-before-'+Path(p['path']).name+'.snapshot')).read_bytes()
    assert current[:len(old)]==old and sha(current)==p['new_sha256'] and sha(old)==p['old_sha256']
    assert not current.startswith(b'\xef\xbb\xbf')
    append=current[len(old):].decode();assert 'LEFT_HAND' in append
    if p['path']!='docs/features/sniper-mode.md':assert '93BB9322' in append
assert json.loads((r/'w17-doc-verify-exit.json').read_bytes())['native_exit']==0
owned=[p['path'] for p in proof]+[p['path'] for p in json.loads((r/'w17-baseline-pins.json').read_bytes())[:2]]
check=subprocess.run(['git','diff','--check','--',*owned],capture_output=True);new('w17-doc-diff-check.txt',check.stdout+check.stderr);assert check.returncode==0
def outside(data):return b'diff --git '.join(c for c in data.split(b'diff --git ') if not any(p.encode() in c.split(b'\n',1)[0] for p in owned))
now=subprocess.run(['git','diff','--binary'],capture_output=True,check=True).stdout
assert outside(now)==outside((r/'w17-baseline-diff.snapshot').read_bytes())
new('w17-documentation-results.json',{'verify_docs_exit':0,'docs':282,'references':1474,'explicit_resources':205,'referenced_test_files':18,'modules':22,'roles':7,'okf_concepts':33,'okf_failures':0,'old_prefixes_exact':6,'source_pins_exact':len(source['pinned_files']),'protected_history_exact':len(history),'unrelated_tracked_binary_diff_exact':True,'qualification':'No resources/helpers changed; strings/tool regression gates NOT_RUN (not applicable). Empirical accuracy, performance/allocations, physical devices and DI creation remain NOT_RUN.'})
refs=sorted({*r.glob('w17-doc-*'),*r.glob('w17-documentation-*'),r/'w17-append-documentation.py',r/'w17-freeze-documentation.py',r/'w17-final-source-review-packet.json',r/'w17-final-source-results.json'})
pins=[{'path':p.as_posix(),'sha256':sha(p.read_bytes())} for p in refs if p.is_file()]+[{'path':p['path'],'sha256':sha(Path(p['path']).read_bytes())} for p in proof]
new('w17-documentation-review-packet.json',{'pinned_files':pins,'source_review_sha256':sha((r/'w17-final-source-review-packet.json').read_bytes()),'qualification':'Six append-only docs, source/test pins and protected history exact after verify_docs PASS.'})
print(sha((r/'w17-documentation-review-packet.json').read_bytes()),len(pins))
