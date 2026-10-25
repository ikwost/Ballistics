from pathlib import Path
import hashlib,json,subprocess,re
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference'
sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(name,data):
    with (ref/name).open('xb') as f:f.write(data)
proof=json.loads((ref/'t02-documentation-append-proof.json').read_bytes());docs={p['path']:p for p in proof['records']}
for path,p in docs.items():
    current=(root/path).read_bytes();old=(ref/p['before']).read_bytes()
    assert current.startswith(old) and sha(current)==p['after_sha'] and sha(old)==p['before_sha']
protected=[]
for name in ['t02-final-source-review-packet.json','t13-final-source-review-packet.json','t13-documentation-final-review-packet.json','t05-final-source-review-packet.json','t17-final-source-review-packet.json']:
    data=(ref/name).read_bytes();packet=json.loads(data);exceptions=[]
    for p in packet['pinned_files']:
        current=sha((root/p['path']).read_bytes())
        if current==p['sha256']:continue
        assert p['path'] in docs and p['sha256']==docs[p['path']]['before_sha']
        exceptions.append(dict(path=p['path'],reason='Authorized T02 append, exact previous byte prefix retained'))
    protected.append(dict(packet=name,sha256=sha(data),pins_checked=len(packet['pinned_files']),approved_exceptions=exceptions,mismatches=0))
assert json.loads((ref/'t02-doc-verify-exit.json').read_bytes())['native_exit']==0
log=(ref/'t02-doc-verify-output.txt').read_text(encoding='utf-8');counts=re.search(r'Docs: (\d+); references: (\d+)',log);okf=re.search(r'OKF project: (\d+) concepts, (\d+) failures',log);assert counts and okf
diff=subprocess.run(['git','diff','--check'],cwd=root,capture_output=True)
create('t02-doc-diff-output.txt',diff.stdout+diff.stderr);create('t02-doc-diff-exit.json',(json.dumps(dict(native_exit=diff.returncode))+'\n').encode());assert diff.returncode==0
names=['t02-documentation-append-proof.json','t02-append-documentation.py','t02-freeze-documentation.py','t02-doc-verify-output.txt','t02-doc-verify-exit.json','t02-doc-diff-output.txt','t02-doc-diff-exit.json']
for p in docs.values():names.extend([p['before'],p['diff']])
pins=[dict(path='docs/audits/math/reference/'+n,sha256=sha((ref/n).read_bytes())) for n in sorted(set(names))]
pins.extend(dict(path=path,sha256=p['after_sha']) for path,p in docs.items())
packet=dict(status='T02 bounded documentation frozen; HIGH review pending',source_high='EAE693C8C045AE25F689A5F6E8009B44DBD0D2E886DBDB9FDD369270218AFC5E',current_cases=102,append_only_documents=6,verification=dict(full_all_stream_utf8_no_bom=True,documents=int(counts[1]),references=int(counts[2]),okf_concepts=int(okf[1]),okf_failures=int(okf[2]),native_exit=0,diff_exit=0),source_tests_resources='Read-only during documentation',protected=protected,pinned_files=pins)
create('t02-documentation-review-packet.json',(json.dumps(packet,indent=2)+'\n').encode())
print(sha((ref/'t02-documentation-review-packet.json').read_bytes()),len(pins),packet['verification'])
