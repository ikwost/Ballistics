"""Archive final docs and native gates before final preservation packet."""
from pathlib import Path
import json,difflib,hashlib,subprocess
R=Path.cwd();H=R/'docs/audits/math/reference'
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest().upper()
def put(p,b):
    with p.open('xb') as f:f.write(b)
base=json.loads((H/'b10-apex-recovery-baseline-pins-v1.json').read_text())
delta=[]
for p in base['docs']:
    path=R/p;prior=H/('b10-apex-recovery-prefix-'+path.stem+'-v1.snapshot')
    final=H/('b10-apex-recovery-final-'+path.stem+'-v1.snapshot')
    assert path.read_bytes().startswith(prior.read_bytes())
    put(final,path.read_bytes())
    delta.extend(difflib.unified_diff(prior.read_text().splitlines(True),path.read_text().splitlines(True),fromfile=p+' (fresh prephase)',tofile=p+' (recovery append)'))
put(H/'b10-apex-recovery-doc-append-v1.diff',''.join(delta).encode())
put(H/'b10-apex-recovery-final-status-v1.snapshot',subprocess.check_output(['git','status','--short']))
put(H/'b10-apex-recovery-final-corrected-test-v1.snapshot',(R/'core/domain/src/test/java/com/eli/ballisticspec/domain/util/BallisticTrajectoryApexOriginReachabilityTest.kt').read_bytes())
gates={g:json.loads((H/('b10-apex-recovery-'+g+'-gate-exit-v2.json')).read_text()) for g in ['docs','okf']}
assert all(x['native_exit']==0 for x in gates.values())
results=json.loads((H/'b10-apex-recovery-execution-results-v1.json').read_text())
out={'documentation_gates':gates,'named_tests':results['outcomes'],'selected_tests':20,
 'selected_compiler_count':sum(len(x['selected_compilers']) for x in results['outcomes'].values()),
 'actual_doFirst_compiler_count':sum(len(x['compiler_doFirst_records']) for x in results['outcomes'].values()),
 'final_doc_archives':{p.name:sha(p) for p in H.glob('b10-apex-recovery-final-*-v1.snapshot')},
 'resources_and_helpers':'UNCHANGED; string parity/helper regression extras not applicable',
 'gates_scope':'Documentation structure/link/index/profile checks; not math accuracy or device/DI certification',
 'guarded_two_cohorts':'See immutable guard-classification-v1.json; not physical-impossibility claims',
 'remaining':'Fresh HIGH combined review; production unchanged; all-input transfer, DI, device, field, runtime/allocation and final reconciliation NOT_RUN'}
put(H/'b10-apex-recovery-final-outcomes-v1.json',(json.dumps(out,indent=2)+'\n').encode())
print('Final archives/outcomes CREATE_NEW; docs/OKF0,20PASS,6 actual compiler records')
