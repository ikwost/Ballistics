"""Source-route classification; no calculations, generators or tests executed."""
from pathlib import Path
import json,hashlib,os
R=Path.cwd();H=R/'docs/audits/math/reference'
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest().upper()
def save(n,x):
    with (H/n).open('xb') as f:f.write((json.dumps(x,indent=2)+'\n').encode())
save('b10-apex-recovery-high-handoff-v1.json',{
 'provenance':'Parent-transcribed collaboration handoff; no standalone reviewer-written artifact exists',
 'reviewer':'/root/apex_fixture_review, GPT6.1 Sol HIGH, read-only',
 'exact_verdict':'Source-derived fixture review: PASS for the exact candidate only. No production repair is authorized.',
 'candidate_sha256':'54A27655D0A1B61432080962D9CA0C2F144B0F1ECB594BC347BC7C465ED8D299',
 'original_sha256':'C9DADDE3CE1754900B36F1514BBF9681E42A3E008FC890B535E82CD14402A984',
 'packet_sha256':'66278084940B8DD30C82C8C574FDE05B61B70575A500298FC1789D90F7FECB93',
 'math_sha256':'9A917C1993D4E00792775358BFF004AF42530224CAA36DF129019D3956AEFA13',
 'review_scope':'41 packet pins;750 production;5999 history;six prefixes/unrelated dirty diff; explicit METRIC/source guard controls/16 methods; unchanged numerical oracles/tolerances',
 'authorized_sequence':'freeze -> named16 -> unchanged old4 -> six append-only docs/gates -> fresh HIGH combined review'})
cases=[]
for mode in ['normal','strict']:
    raw=json.loads((H/('b10-apex-'+mode+'-raw-v1.json')).read_text())
    for x in raw:
        if x['id'] not in ['fast_low_bc','slow_low_bc']:continue
        boundary=next(c for c in x['candidates'] if c['kind']=='boundary')
        cases.append({'id':x['id'],'mode':mode,'root_converged':x['root_converged'],
          'angle_rad':x['angle_rad'],'residual_m':x['residual'],'forward_zero_boundary':boundary,
          'maximum':x['maximum'],'source_raw_sha256':sha(H/('b10-apex-'+mode+'-raw-v1.json'))})
save('b10-apex-recovery-guard-classification-v1.json',{
 'application_exception_class':'java.lang.IllegalStateException',
 'application_message':'Trajectory did not reach every requested distance within 12 seconds',
 'application_route':'BallisticTrajectoryMath.calculateTrajectory: bore solver returned; table integration then final targetDistIdx==targetSpecs.size check failed, before publishing result/apex',
 'requested_metric_distances':{'fast_low_bc':[25,45.5,50,100,200,300],'slow_low_bc':[1.2,25,50,100,200,300]},
 'independent_cases':cases,
 'distinction':'Independent zero roots exist at45.5m/1.2m; those integrations stop at zero and do not prove reaching every default table distance through300m inside12s',
 'classification':'CONFIRMED_TABLE_HORIZON_GUARD, no returned apex; independent physical zero is not impossible',
 'support_policy':'Whether conservative whole-table unavailability is appropriate, or reveals separate B05/B10 support/zeroing deficiency, is UNVERIFIED pending fresh HIGH classification; not apex numerical RED',
 'production_changes':False,'extended_reference_or_application_terminal_state':'NOT_RUN; no extra calculations or oracle tuning'})
base=json.loads((H/'b10-apex-recovery-baseline-pins-v1.json').read_text())
text='''

Guard classification supplement: both guarded metric cohorts raise java.lang.IllegalStateException with exact message "Trajectory did not reach every requested distance within 12 seconds", after bore solving returns and the table's final all-target check fails, before any apex/result publication. They request default25/50/100/200/300 m plus their zero45.5/1.2 m. Frozen independent STRICT roots nevertheless converge: fast_low_bc angle .00028360751898060384 rad, zero time .05821851012051341 s, residual5.046920319813283e-13 m; slow_low_bc angle .004501751892081055 rad, zero time .024240169539343197 s, residual4.446922973085077e-19 m. The [guard classification](@REF@b10-apex-recovery-guard-classification-v1.json) retains both NORMAL/STRICT data. Those references stop at zero and do not test the300 m whole-table request or12-second limit. This confirms table-horizon unavailability, not physical impossibility of zero. The appropriateness of that conservative rejection versus a separate B05/B10 support/zeroing lead remains UNVERIFIED for fresh HIGH classification, distinct from apex RED; no production fix is authorized. The exact fixture approval is a [parent-transcribed handoff](@REF@b10-apex-recovery-high-handoff-v1.json), explicitly not a fabricated reviewer-authored artifact.
'''
for p in base['docs']:
    path=R/p;relative=Path(os.path.relpath(H,path.parent)).as_posix()+'/'
    with path.open('ab') as f:f.write(text.replace('@REF@',relative).encode())
source=(H/'b10-apex-recovery-gate-v1.ps1').read_text().replace("+'-gate-v1.snapshot'","+'-gate-v2.snapshot'").replace("+'-gate-exit-v1.json'","+'-gate-exit-v2.json'")
with (H/'b10-apex-recovery-gate-v2.ps1').open('xb') as f:f.write(source.encode())
print('Guard classification/handoff and six chronological supplements recorded')
