from pathlib import Path
import hashlib,json,subprocess
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference'
sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(name,data):
    with (ref/name).open('xb') as f:f.write(data)
proof=json.loads((ref/'t17-documentation-corrected-append-proof.json').read_bytes())
docs={r['path']:r for r in proof['records']}
for path,r in docs.items():
    current=(root/path).read_bytes();before=(ref/r['before']).read_bytes()
    assert current.startswith(before) and sha(current)==r['after_sha'] and sha(before)==r['before_sha']
    current.decode('utf-8',errors='strict');assert not current.startswith(b'\xef\xbb\xbf')
protected=[]
for name in ['t17-final-source-review-packet.json','u04-final-source-review-packet.json','u04-documentation-review-packet.json','w08-ui-final-review-packet.json']:
    data=(ref/name).read_bytes();p=json.loads(data);exceptions=[]
    for pin in p['pinned_files']:
        current=sha((root/pin['path']).read_bytes())
        if current==pin['sha256']:continue
        assert pin['path'] in docs and pin['sha256']==docs[pin['path']]['before_sha']
        exceptions.append(dict(path=pin['path'],reason='T17 append-only documentation; exact prior byte prefix'))
    protected.append(dict(packet=name,sha256=sha(data),pins_checked=len(p['pinned_files']),approved_exceptions=exceptions,unapproved_mismatches=0))
gate=json.loads((ref/'t17-doc-corrected-verify-exit.json').read_bytes());assert gate['native_exit']==0
diff=subprocess.run(['git','diff','--check'],cwd=root,capture_output=True)
create('t17-doc-corrected-diff-output.txt',diff.stdout+diff.stderr)
create('t17-doc-corrected-diff-exit.json',(json.dumps(dict(native_exit=diff.returncode))+'\n').encode('utf-8'));assert diff.returncode==0
names=['t17-documentation-corrected-append-proof.json','t17-doc-corrected-verify-output.txt','t17-doc-corrected-verify-exit.json','t17-doc-corrected-diff-output.txt','t17-doc-corrected-diff-exit.json','t17-append-documentation.py','t17-correct-documentation-paths.py','t17-freeze-documentation.py','t17-doc-verify-output.txt','t17-doc-verify-exit.json','t17-documentation-append-proof.json','t17-doc-stage1-inventory.md.snapshot']
for r in docs.values():names.extend([r['before'],r['diff']])
pins=[dict(path='docs/audits/math/reference/'+n,sha256=sha((ref/n).read_bytes())) for n in sorted(set(names))]
pins.extend(dict(path=p,sha256=r['after_sha']) for p,r in docs.items())
packet=dict(status='T17/T04 bounded physical-icon documentation frozen; final HIGH review pending',source_high_pass='5C9A1F350529A6BE5DC74085BE964D876DF6425D7D3186301E35FC0C2C8C8F17',current_cases=102,append_only_documents=6,source_tests_resources='Read-only and protected; no new test execution in docs phase',first_gate='FAIL retained; own snapshot extensions and abbreviated inventory path corrected, no validator change',snapshot_history='Original snapshot bytes preserved under .md.snapshot names; original proof remains historical with old names; corrected proof maps rename exactly',verify_docs='PASS: 177 docs, 1336 references, 33 OKF concepts, 0 failures; complete all-stream UTF8 no BOM log',diff_check_exit=0,protected=protected,pinned_files=pins)
create('t17-documentation-review-packet.json',(json.dumps(packet,indent=2)+'\n').encode('utf-8'))
print(sha((ref/'t17-documentation-review-packet.json').read_bytes()),len(pins))
