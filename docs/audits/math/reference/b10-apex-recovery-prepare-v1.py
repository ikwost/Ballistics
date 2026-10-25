"""Immutable recovery preparation and exact approved test hunks only."""
from pathlib import Path
import hashlib, json, subprocess, difflib
R=Path.cwd(); H=R/'docs/audits/math/reference'
def sha(p): return hashlib.sha256(p.read_bytes()).hexdigest().upper()
def put(p,b):
    with p.open('xb') as f: f.write(b)
def save(n,o): put(H/n,(json.dumps(o,indent=2)+'\n').encode())
old=json.loads((H/'b10-apex-baseline-pins-v1.json').read_text())
test=R/'core/domain/src/test/java/com/eli/ballisticspec/domain/util/BallisticTrajectoryApexOriginReachabilityTest.kt'
candidate=H/'b10-apex-proposed-test-v2.snapshot'
assert sha(test)=='C9DADDE3CE1754900B36F1514BBF9681E42A3E008FC890B535E82CD14402A984'
assert sha(candidate)=='54A27655D0A1B61432080962D9CA0C2F144B0F1ECB594BC347BC7C465ED8D299'
assert sha(H/'b10-apex-review-packet-v1.json')=='66278084940B8DD30C82C8C574FDE05B61B70575A500298FC1789D90F7FECB93'
for group in ['production','history','docs']:
    assert all(sha(R/p)==s for p,s in old[group].items()), group
packet=json.loads((H/'b10-apex-review-packet-v1.json').read_text())
assert all(sha((R/p) if '/' in p else H/p)==s for p,s in packet['pins'].items())
put(H/'b10-apex-recovery-baseline-status-v1.snapshot',subprocess.check_output(['git','status','--short']))
put(H/'b10-apex-recovery-baseline-raw-v1.diff',subprocess.check_output(['git','diff','--binary']))
put(H/'b10-apex-recovery-original-test-v1.snapshot',test.read_bytes())
for p in old['docs']: put(H/('b10-apex-recovery-prefix-'+Path(p).stem+'-v1.snapshot'),(R/p).read_bytes())
save('b10-apex-recovery-baseline-pins-v1.json',old)
a=test.read_bytes(); b=candidate.read_bytes()
delta=''.join(difflib.unified_diff(a.decode().splitlines(True),b.decode().splitlines(True),fromfile=str(test.relative_to(R)),tofile='approved-candidate'))
put(H/'b10-apex-recovery-approved-correction-v1.diff',delta.encode())
save('b10-apex-recovery-correction-manifest-v1.json',{
 'review':'Fresh HIGH apex_fixture_review PASS, exact candidate ONLY; source-derived correction, parent handoff',
 'original':sha(test),'candidate':sha(candidate),'packet':sha(H/'b10-apex-review-packet-v1.json'),
 'applied_before_outputs':False,'numerical_oracle_or_tolerance_changed':False,'production_changes':False,
 'original_execution':'11 tests / 2 fixture-control failures / 9 PASS retained, not metric proof or numerical RED',
 'classification':'FIRST_CORRECTED_COVERAGE; explicit METRIC; independent controls; low clamp compares fixed exception class/message/bracket literal; .001m passes table minimum then bore guard',
 'delta':sha(H/'b10-apex-recovery-approved-correction-v1.diff')})
save('b10-apex-recovery-execution-freeze-v1.json',{'candidate':sha(candidate),'original':sha(test),
 'production':old['production'],'history':old['history'],'doc_prefixes':old['docs'],
 'reference_test':sha(R/'core/domain/src/test/java/com/eli/ballisticspec/domain/util/BallisticTrajectoryNearZeroReferenceTest.kt'),
 'reference_oracles_unchanged':True,'before_any_new_application_output':True,
 'source_lead':'UNVERIFIED_SOURCE_LEAD; no demonstrated wrong apex, no universal transfer proof',
 'harness':'Invocation-only nonincremental + conditional existing Koin bypass; DI correctness NOT_RUN'})
# Apply only differing spans derived from the exact approved candidate, preserving all equal bytes.
ops=difflib.SequenceMatcher(None,a.splitlines(True),b.splitlines(True),autojunk=False).get_opcodes()
lines=a.splitlines(True); target=b.splitlines(True)
for tag,i,j,k,l in reversed(ops):
    if tag!='equal': lines[i:j]=target[k:l]
assert b''.join(lines)==b
with test.open('wb') as f: f.write(b''.join(lines))
assert sha(test)==sha(candidate)
for label in ['apex-v1','reference-v1']:
    source=(H/'b10-apex-reachability-access-v1.init.gradle').read_text()
    put(H/('b10-apex-recovery-'+label+'.init.gradle'),source.replace('b10-apex-reachability-access-v1','b10-apex-recovery-'+label).encode())
runner=(H/'b10-apex-run-v1.ps1').read_text().replace("$prefix='b10-apex-'","$prefix='b10-apex-recovery-'")
put(H/'b10-apex-recovery-run-v1.ps1',runner.encode())
print('FROZEN and exact approved fixture applied',sha(test),len(old['production']),len(old['history']))
