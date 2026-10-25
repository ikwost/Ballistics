"""Explicit UTF-8 CREATE_NEW final archives and combined packet; no live writes."""
from pathlib import Path
import json,difflib,hashlib,subprocess
R=Path.cwd();H=R/'docs/audits/math/reference'
def read(p):return p.read_text(encoding='utf-8')
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest().upper()
def put(p,b):
    with p.open('xb') as f:f.write(b)
def save(n,x):put(H/n,(json.dumps(x,indent=2)+'\n').encode('utf-8'))
save('b10-apex-recovery-final-archive-diagnostics-v2.json',{
 'attempt1':'v1 final-archives helper failed decoding UTF-8 prior report using Windows cp1252 default; UnicodeDecodeError byte0x81 position5304. Only immutable final-report-v1.snapshot created; no source/doc mutation',
 'preliminary_packet':'v1 packet D9403A8CBE29A197C98B2983AEF0FF654246E372B6D73A429EDE80460AD97B13 created prematurely after archive helper failure; preservation PASS but final archive/outcome summary incomplete; v2 supersedes final handoff',
 'correction':'Fresh CREATE_NEW v2 archives with explicit UTF-8 reads; no overwrite, deletion, restoration or oracle change',
 'hypothesis_attempts':2})
base=json.loads(read(H/'b10-apex-recovery-baseline-pins-v1.json'))
for group in ['production','history']:
    assert all(sha(R/p)==s for p,s in base[group].items()),group
delta=[];archives={}
for p in base['docs']:
    path=R/p;prior=H/('b10-apex-recovery-prefix-'+path.stem+'-v1.snapshot')
    assert path.read_bytes().startswith(prior.read_bytes())
    final=H/('b10-apex-recovery-final-'+path.stem+'-v2.snapshot')
    put(final,path.read_bytes());archives[p]={'archive':final.relative_to(R).as_posix(),'sha256':sha(final),'prefix_preserved':True}
    delta.extend(difflib.unified_diff(read(prior).splitlines(True),read(path).splitlines(True),fromfile=p+' (fresh prephase)',tofile=p+' (recovery append)'))
put(H/'b10-apex-recovery-doc-append-v2.diff',''.join(delta).encode('utf-8'))
put(H/'b10-apex-recovery-final-status-v2.snapshot',subprocess.check_output(['git','status','--short']))
test='core/domain/src/test/java/com/eli/ballisticspec/domain/util/BallisticTrajectoryApexOriginReachabilityTest.kt'
ref='core/domain/src/test/java/com/eli/ballisticspec/domain/util/BallisticTrajectoryNearZeroReferenceTest.kt'
freeze=json.loads(read(H/'b10-apex-recovery-execution-freeze-v1.json'))
assert sha(R/test)==freeze['candidate'];assert sha(R/ref)==freeze['reference_test']
put(H/'b10-apex-recovery-final-corrected-test-v2.snapshot',(R/test).read_bytes())
gates={g:json.loads(read(H/('b10-apex-recovery-'+g+'-gate-exit-v2.json'))) for g in ['docs','okf']}
assert all(x['native_exit']==0 for x in gates.values())
results=json.loads(read(H/'b10-apex-recovery-execution-results-v1.json'))
pres=json.loads(read(H/'b10-apex-recovery-preservation-v1.json'))
assert pres['production']['status']==pres['history']['status']=='PASS'
assert all(pres['docs_prefix'].values()) and pres['prior_packet_pin_resolution']['all_match']
raw=(H/'b10-apex-recovery-baseline-raw-v1.diff').read_bytes();parts=raw.split(b'diff --git ')
filtered=b''.join(b'diff --git '+x for x in parts[1:] if not any(x.startswith(('a/'+p+' ').encode()) for p in base['docs']))
now=subprocess.check_output(['git','diff','--binary','--','.']+[':!'+p for p in base['docs']],stderr=subprocess.DEVNULL)
assert filtered==now
out={'documentation_gates':gates,'named_tests':results['outcomes'],'selected_tests':20,
 'selected_compiler_count':sum(len(x['selected_compilers']) for x in results['outcomes'].values()),
 'actual_doFirst_compiler_count':sum(len(x['compiler_doFirst_records']) for x in results['outcomes'].values()),
 'final_doc_archives':archives,'candidate_exact_sha256':sha(R/test),'unchanged_reference_test_sha256':sha(R/ref),
 'resources_and_helpers':'UNCHANGED; string parity/helper regression extras not applicable',
 'gates_scope':'Documentation structure/link/index/profile only; not numerical or device/DI certification',
 'guarded_two_cohorts':'Exact final table-horizon guard, valid independent zero roots;300m/12s support not established, no physical-impossibility claim',
 'remaining':'Fresh HIGH combined review; all-input transfer, DI, device, field, runtime/allocation and final reconciliation NOT_RUN'}
save('b10-apex-recovery-final-outcomes-v2.json',out)
pins={p.relative_to(R).as_posix():sha(p) for p in H.glob('b10-apex-recovery-*') if p.is_file()}
pins.update({p:sha(R/p) for p in base['docs']});pins[test]=sha(R/test);pins[ref]=sha(R/ref)
refs=['b10-apex-normal-raw-v1.json','b10-apex-strict-raw-v1.json','b10-apex-root-trials-v1.json','b10-apex-reference-environment-v1.json','b10-apex-reference-outcome-v1.json','b10-apex-protocol-v1.json','b10-apex-review-packet-v1.json']
pins.update({(H/p).relative_to(R).as_posix():sha(H/p) for p in refs})
save('b10-apex-recovery-review-packet-v2.json',{
 'status':'COMPLETE_EVIDENCE_AWAITS_FRESH_HIGH','writer_lease':'RELEASED at final handoff',
 'supersedes':'v1 preliminary packet finalarchives incomplete due decoding failure; all historical artifacts retained',
 'disposition':'UNVERIFIED_SOURCE_LEAD; finite successful cohort NO_REPRODUCTION, no production patch',
 'coverage':'FIRST_CORRECTED_COVERAGE16 plus unchanged4 reference =20 PASS, two executed native exits0',
 'gates':gates,'compiler_execution':{'selected':6,'actual_doFirst_incremental_false':6},
 'all_input_bound':'NOT_RUN; no rigorous Double/RK4->Float theta->semi-implicit transfer for every accepted successful input',
 'dedicated_reference_stdout':'NOT_RUN; missing capture acknowledged, retained tool/native0 and raw JSON',
 'original_fixture':'11/2 fixture failures/9 PASS archived; no retcon',
 'production_changes':False,'pins':pins,'preservation':pres,'final_archives':archives,
 'guard_classification':'five metric successes;two guards after bore returned/final all-target check; independent zero-only roots valid; conservative whole-table unavailable vs separate B05/B10 support lead UNVERIFIED',
 'approval_provenance':'Parent-transcribed exact fixture HIGH PASS; no reviewer-written artifact fabricated',
 'remaining':'Fresh HIGH combined review; device/field/runtime/allocation/DI/current-source reconciliation NOT_RUN;A04/A06 separate'})
print('FINAL PACKET',sha(H/'b10-apex-recovery-review-packet-v2.json'),'750 production/5999 history/41 original pins/six prefixes/unrelated diff PASS;20PASS;docs0/OKF0')
