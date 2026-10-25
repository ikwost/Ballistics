"""Freeze review packet after preparation and documentation gate; no source writes."""
import hashlib,json,subprocess
from pathlib import Path
HERE=Path(__file__).resolve().parent
ROOT=HERE.parents[3]
def sha(path): return hashlib.sha256(path.read_bytes()).hexdigest().upper()
def save(name,obj):
    with (HERE/name).open('x',encoding='utf-8',newline='\n') as out: json.dump(obj,out,indent=2); out.write('\n')
inventory=json.loads((HERE/'b10-nearzero-baseline-inventory-v1.json').read_text())
allowed={'core/domain/src/main/java/com/eli/ballisticspec/domain/util/BallisticTrajectoryMath.kt','docs/audits/math/reference/index.md'}
changed=[]; missing=[]
for rel,old in inventory.items():
    path=ROOT/rel
    if not path.is_file(): missing.append(rel)
    elif sha(path)!=old: changed.append(rel)
assert not missing and set(changed)<=allowed, (changed,missing)
protected=json.loads((HERE/'b10-nearzero-protected-pins-v1.json').read_text())
for rel,old in protected.items():
    if rel not in allowed: assert sha(ROOT/rel)==old,rel
save('b10-nearzero-preservation-v1.json',{'baseline_count':len(inventory),'changed_existing':changed,'missing_existing':missing,'all_other_historical_and_domain_pins_unchanged':True,'source_spans':'b10-nearzero-untouched-segments-v1.json'})
for name,args in [('b10-nearzero-final-status-v1.txt',['status','--porcelain=v1','--untracked-files=all']),('b10-nearzero-final-v1.diff',['diff','--binary','HEAD'])]:
    run=subprocess.run(['git',*args],cwd=ROOT,capture_output=True); assert run.returncode==0
    with (HERE/name).open('xb') as out: out.write(run.stdout)
normal=json.loads((HERE/'b10-nearzero-normal-raw-v1.json').read_text())
strict=json.loads((HERE/'b10-nearzero-strict-raw-v1.json').read_text())
save('b10-nearzero-frozen-expectations-v1.json',{'oracle':'Independent STRICT output, frozen before app behavioral tests','cases':[{'far_zero_m':case['far_zero_m'],'angle_rad':case['angle_rad'],'near_t_s':case['events']['near']['times_s'][0],'near_x_m':case['events']['near']['states'][0][0],'near_vy_m_s':case['events']['near']['states'][0][3],'apex_t_s':case['events']['apex']['times_s'][0],'apex_x_m':case['events']['apex']['states'][0][0],'apex_y_m':case['events']['apex']['states'][0][1],'zero_residual_m':case['zero_residual_m']} for case in strict],'bounds':'b10-nearzero-protocol-v1.json'})
pins={p.relative_to(ROOT).as_posix():sha(p) for p in HERE.glob('b10-nearzero-*') if p.is_file() and p.name!='b10-nearzero-review-packet-v1.json'}
for rel in list(protected)+['docs/audits/math/reference/index.md','docs/audits/math/reference/b15_zero_atmosphere_review_manifest.json','docs/audits/math/reference/b20-predeclared-reference-policy.json']:
    pins[rel]=sha(ROOT/rel)
docs=json.loads((HERE/'b10-nearzero-final-docs-exit-v1.json').read_text())['exit_code']
save('b10-nearzero-review-packet-v1.json',{'phase':'Preparation + mechanical extraction only; writer released with final','reference':'PASS','reference_exit_code':0,'prepare_exit_code':0,'mechanical_exit_code':0,'direct_scoped_diff_exit_code':1,'docs_exit_code':docs,'initial_docs_exit_code':1,'initial_docs_note':'Run after own protocol creation, before index membership; only own missing index entry. Not a pre-edit docs baseline.','tests':'NOT_RUN: behavioral RED and native compatibility belong to next phase','required_next_step':'Fresh HIGH actual-diff/source/reference review BEFORE numerical patch','numerical_patch':'NOT_STARTED','limitations':['Two fixture model conformance and convergence, not field accuracy or universal accuracy','Endpoint behavior deliberately retained in primitive seam; previousX intentionally unused','No performance/allocation/device/DI evidence'], 'pins':pins})
print(json.dumps({'packet_sha256':sha(HERE/'b10-nearzero-review-packet-v1.json'),'pins':len(pins),'changed_existing':changed,'docs_exit_code':docs}))
