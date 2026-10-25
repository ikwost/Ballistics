from pathlib import Path
import hashlib,json,subprocess,difflib
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference'
sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(name,data):
    with (ref/name).open('xb') as f:f.write(data)
proof=json.loads((ref/'t13-documentation-append-proof.json').read_bytes())
# Preserve initial own pre-freeze prose/diff/proof, then refresh only exact actual append metadata.
create('t13-documentation-initial-append-proof.json', (ref/'t13-documentation-append-proof.json').read_bytes())
docs={p['path']:p for p in proof['records']}
for path,p in docs.items():
    current=(root/path).read_bytes();old=(ref/p['before']).read_bytes()
    assert current.startswith(old) and sha(old)==p['before_sha']
    if sha(current)!=p['after_sha']:
        assert path=='docs/audits/math/inventory.md'
        initial=current.replace(b':decodeTargetImageSafely` (legacy SDK',b':decodeTargetCanvasImageBitmap` (legacy SDK')
        # apply_patch can remove final LF; recover only the owned append's final LF if needed.
        if sha(initial)!=p['after_sha']:
            assert sha(initial+b'\n')==p['after_sha'];current+=b'\n';(root/path).write_bytes(current)
        create('t13-doc-inventory-initial.diff',(ref/p['diff']).read_bytes())
        p['after_sha']=sha(current)
        (ref/p['diff']).write_bytes(''.join(difflib.unified_diff(old.decode('utf-8').splitlines(True),current.decode('utf-8').splitlines(True),fromfile=path+' before',tofile=path+' appended')).encode('utf-8'))
proof['pre_freeze_correction']='Inventory symbol corrected to actual decodeTargetImageSafely; previous diff/proof retained'
(ref/'t13-documentation-append-proof.json').write_bytes((json.dumps(proof,indent=2)+'\n').encode('utf-8'))
protected=[]
for name in ['t13-final-source-review-packet.json','t05-final-source-review-packet.json','t05-documentation-review-packet.json','t17-final-source-review-packet.json']:
    data=(ref/name).read_bytes();packet=json.loads(data);exceptions=[]
    for p in packet['pinned_files']:
        current=sha((root/p['path']).read_bytes())
        if current==p['sha256']:continue
        assert p['path'] in docs and p['sha256']==docs[p['path']]['before_sha']
        exceptions.append(dict(path=p['path'],reason='Authorized T13 append, exact previous byte prefix'))
    protected.append(dict(packet=name,sha256=sha(data),pins_checked=len(packet['pinned_files']),approved_exceptions=exceptions,mismatches=0))
assert json.loads((ref/'t13-doc-verify-exit.json').read_bytes())['native_exit']==0
diff=subprocess.run(['git','diff','--check'],cwd=root,capture_output=True)
create('t13-doc-diff-output.txt',diff.stdout+diff.stderr)
create('t13-doc-diff-exit.json',(json.dumps(dict(native_exit=diff.returncode))+'\n').encode('utf-8'));assert diff.returncode==0
names=['t13-documentation-append-proof.json','t13-documentation-initial-append-proof.json','t13-doc-inventory-initial.diff','t13-append-documentation.py','t13-freeze-documentation.py','t13-doc-verify-output.txt','t13-doc-verify-exit.json','t13-doc-diff-output.txt','t13-doc-diff-exit.json']
for p in docs.values():names.extend([p['before'],p['diff']])
pins=[dict(path='docs/audits/math/reference/'+n,sha256=sha((ref/n).read_bytes())) for n in sorted(set(names))]
pins.extend(dict(path=path,sha256=p['after_sha']) for path,p in docs.items())
packet=dict(status='T13 bounded documentation frozen; HIGH review pending',source_high='B544FBF45311EDF9618353B6BEEA0E72737A0597A8A004FD76461403A0BD8470',current_cases=102,append_only_documents=6,verification='Full all-stream UTF8 no BOM PASS:197 docs/1376 references/33 OKF concepts/0 failures; nativeexit0; diff0',source_tests_resources='Read-only during documentation',protected=protected,pinned_files=pins)
create('t13-documentation-review-packet.json',(json.dumps(packet,indent=2)+'\n').encode('utf-8'))
print(sha((ref/'t13-documentation-review-packet.json').read_bytes()),len(pins))
