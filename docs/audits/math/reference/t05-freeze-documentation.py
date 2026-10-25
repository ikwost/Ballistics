from pathlib import Path
import hashlib,json,subprocess
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference'
sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(name,data):
    with (ref/name).open('xb') as f:f.write(data)
proof=json.loads((ref/'t05-documentation-append-proof.json').read_bytes());docs={p['path']:p for p in proof['records']}
for path,p in docs.items():
    current=(root/path).read_bytes();old=(ref/p['before']).read_bytes()
    assert current.startswith(old) and sha(current)==p['after_sha'] and sha(old)==p['before_sha']
protected=[]
for name in ['t05-final-source-review-packet.json','t17-final-source-review-packet.json','t17-documentation-review-packet.json']:
    data=(ref/name).read_bytes();packet=json.loads(data);exceptions=[]
    for p in packet['pinned_files']:
        current=sha((root/p['path']).read_bytes())
        if current==p['sha256']:continue
        assert p['path'] in docs and p['sha256']==docs[p['path']]['before_sha']
        exceptions.append(dict(path=p['path'],reason='Parent-authorized T05 append; exact previous document prefix retained'))
    protected.append(dict(packet=name,sha256=sha(data),pins_checked=len(packet['pinned_files']),approved_exceptions=exceptions,mismatches=0))
assert json.loads((ref/'t05-doc-verify-exit.json').read_bytes())['native_exit']==0
diff=subprocess.run(['git','diff','--check'],cwd=root,capture_output=True)
create('t05-doc-diff-output.txt',diff.stdout+diff.stderr)
create('t05-doc-diff-exit.json',(json.dumps(dict(native_exit=diff.returncode))+'\n').encode('utf-8'));assert diff.returncode==0
names=['t05-documentation-append-proof.json','t05-append-documentation.py','t05-freeze-documentation.py','t05-doc-verify-output.txt','t05-doc-verify-exit.json','t05-doc-diff-output.txt','t05-doc-diff-exit.json']
for p in docs.values():names.extend([p['before'],p['diff']])
pins=[dict(path='docs/audits/math/reference/'+n,sha256=sha((ref/n).read_bytes())) for n in sorted(set(names))]
pins.extend(dict(path=path,sha256=p['after_sha']) for path,p in docs.items())
packet=dict(status='T05 bounded documentation frozen; final HIGH review pending',source_high='E2A1B5460AB2C74965014B4B347E299D109AEB358FE7A8BD765000820FDD0F7F',current_cases=102,append_only_documents=6,verification='Full all-stream UTF8 no BOM PASS:185 docs/1352 references/33 OKF concepts/0 failures; nativeexit0; diff0',source_tests_resources='Frozen read-only during documentation',protected=protected,pinned_files=pins)
create('t05-documentation-review-packet.json',(json.dumps(packet,indent=2)+'\n').encode('utf-8'))
print(sha((ref/'t05-documentation-review-packet.json').read_bytes()),len(pins))
