from pathlib import Path
import hashlib,json
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference';sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(n,b):
    with(ref/n).open('xb') as f:f.write(b)
proof=json.loads((ref/'w12-documentation-append-proof.json').read_bytes())
for t in proof['files']:
    old=(ref/('w12-doc-before-'+Path(t['path']).name+'.snapshot')).read_bytes();current=(root/t['path']).read_bytes()
    assert current[:t['before_bytes']]==old and sha(old)==t['before_sha256'] and sha(current)==t['after_sha256']
    assert current[t['before_bytes']:].decode('utf-8') and not current.startswith(b'\xef\xbb\xbf')
source=json.loads((ref/'w12-final-source-review-packet.json').read_bytes())
for pin in source['pinned_files']:assert sha((root/pin['path']).read_bytes())==pin['sha256'],pin['path']
history=json.loads((ref/'w12-protected-history.json').read_bytes())['pinned_files']
for pin in history:assert sha((root/pin['path']).read_bytes())==pin['sha256'],pin['path']
for name in ['w12-doc-verify-exit.json','w12-doc-diff-check-exit.json']:assert json.loads((ref/name).read_bytes())['native_exit']==0
create('w12-documentation-verified-results.json',(json.dumps(dict(files=proof['files'],source_high='E2CF1C779B2DD37609F3F5542A38D354FF9B2F4FA97E839AC5E84522E75EF3A7',preserved_source_pins=len(source['pinned_files']),protected_history=len(history),verify_docs=dict(native_exit=0,docs=259,references=1447,explicit_resources=205,referenced_test_files=18,concepts=33,failures=0),scoped_diff_exit=0,qualification='Sixexactprefixappends;source/testsunchangedafterHIGH;no further tests;nativebypassDI/timeallocation/device/imperiallargepaintNOT_RUN,deviceTODOaftersoftware;resource/localizationfilesandagenthelperAPIsnotchanged,parity/helperregressionsNOT_RUNnotrequired;widergroupsandfinalsource reconciliationopen.'),indent=2)+'\n').encode())
names=['w12-append-documentation.py','w12-freeze-documentation.py','w12-documentation-append-proof.json','w12-documentation-verified-results.json','w12-doc-verify-output.txt','w12-doc-verify-exit.json','w12-doc-diff-check.txt','w12-doc-diff-check-exit.json','w12-final-source-review-packet.json']
names += [p.name for p in sorted(ref.glob('w12-doc-before-*.snapshot'))]+[p.name for p in sorted(ref.glob('w12-doc-*.diff'))]
pins=[dict(path='docs/audits/math/reference/'+n,sha256=sha((ref/n).read_bytes()))for n in names]+[dict(path=t['path'],sha256=sha((root/t['path']).read_bytes()))for t in proof['files']]
create('w12-documentation-review-packet.json',(json.dumps(dict(status='W12W18documentationHIGHpending',pinned_files=pins,exact_prefix_proofs=proof['files'],source_high='E2CF1C779B2DD37609F3F5542A38D354FF9B2F4FA97E839AC5E84522E75EF3A7',source_pins_preserved=len(source['pinned_files']),protected_history=len(history),gates=dict(verify_docs=0,scoped_diff_check=0),reported_docs=259,reported_references=1447,reported_concepts=33,reported_failures=0),indent=2)+'\n').encode());print(sha((ref/'w12-documentation-review-packet.json').read_bytes()),len(pins))
