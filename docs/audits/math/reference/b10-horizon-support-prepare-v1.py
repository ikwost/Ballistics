"""Cold baseline and protocol freeze; no production writes or old generator imports."""
from pathlib import Path
import hashlib,json,subprocess,struct
R=Path.cwd(); H=R/'docs/audits/math/reference'; P='b10-horizon-support-'
def sha(p): return hashlib.sha256(p.read_bytes()).hexdigest().upper()
def put(p,b):
    with p.open('xb') as f: f.write(b)
def save(n,o): put(H/(P+n),(json.dumps(o,indent=2)+'\n').encode('utf-8'))
old=json.loads((H/'b10-apex-recovery-baseline-pins-v1.json').read_bytes())
assert len(old['production'])==750
assert all(sha(R/p)==s for p,s in old['production'].items())
docs=list(old['docs'])
history={str(p.relative_to(R)).replace('\\','/'):sha(p) for p in H.iterdir() if p.is_file() and not p.name.startswith(P)}
tests={str(p.relative_to(R)).replace('\\','/'):sha(p) for p in R.rglob('*.kt') if ('/src/test/' in p.as_posix() or '/src/androidTest/' in p.as_posix()) and '/build/' not in p.as_posix()}
put(H/(P+'baseline-status-v1.snapshot'),subprocess.check_output(['git','status','--short']))
put(H/(P+'baseline-raw-v1.diff'),subprocess.check_output(['git','diff','--binary']))
for p in docs: put(H/(P+'prefix-'+Path(p).stem+'-v1.snapshot'),(R/p).read_bytes())
save('baseline-pins-v1.json',{'production':old['production'],'tests':tests,'history':history,'docs':{p:sha(R/p) for p in docs}})
def f(v): return struct.unpack('<f',struct.pack('<f',v))[0]
cohorts=[]
for ident,v,z in [('fast_low_bc',2000.,45.5),('slow_low_bc',50.,1.2)]:
    nominal={'v':v,'bc':.01,'sight_inches':.1,'sight_m':.1*.0254,'zero_m':z,'stations_m':sorted([25.,50.,100.,200.,300.,z])}
    represented={'v':f(v),'bc':f(.01),'sight_inches':f(.1),'sight_m':f(f(f(.1)+f(0))*f(2.54))/f(100),'zero_m':f(z),'stations_m':sorted([25.,50.,100.,200.,300.,f(z)])}
    represented['sight_m']=f(represented['sight_m'])
    cohorts.append({'id':ident,'nominal':nominal,'represented_app_inputs':represented,'application_metadata':{'unitSystem':'METRIC','riserHeightInches':0.,'customDistances':[],'ammoPreset':'AmmoTrajectoryPreset.default()','bulletWeightGrains':'default preset defaultGrain.toFloat(); energy metadata does not enter independent force'}})
apex=json.loads((H/'b10-apex-protocol-v1.json').read_bytes())
protocol={'version':1,'frozen_before_outputs':True,'model':'Independent four-state x forward/y up DOP853; level LOS, no wind/Omega; nominal and represented inputs independently solved; not a Float table simulator',
 'table':apex['table'],'constants':apex['constants'],'bc_unit_kg_m2':.45359237/.0254**2,'rhs':'xprime=vx; yprime=vy; vxprime=-k*vx; vyprime=-g-k*vy; k=pi*rho*Cd(speed/c)*speed/(8*BCunit*BC)',
 'brent':apex['brent'],'normal':apex['normal'],'strict':apex['strict'],'zero_window_s':[0,30],'horizon_window_s':[0,12],'cohorts':cohorts,
 'root_limits':{'angle_difference_rad':1e-10,'absolute_residual_each_m':1e-10,'residual_difference_m':1e-10},
 'convergence_limits':{'x_m':1e-6,'y_m':1e-6,'vx_m_s':1e-6,'vy_m_s':1e-6,'speed_m_s':1e-6,'time_s':1e-8},
 'event_contract':'Every actual station has direction +1 x event; 300m terminal; success status0 exactly12 when300 absent, status1 when300 reached. Missing station events are classification, not solver failure. Preserve raw arrays, all events, root trials and diagnostics.',
 'classification_policy':{'wide_gap_margin_m':1.,'close_time_margin_s':1e-6,'bounded_nonreachability':'Both modes finite/positive-vx/nonnegative-finite-drag, converged and x(12)<299m => BOUNDED_NOMINAL_MODEL_HORIZON_NONREACHABILITY, with separate represented-input corroboration. Not permanent physical nonreachability or a Float causal proof.', 'otherwise':'Any status/set disagreement, close12s/300m boundary, failed root/integration/convergence => UNRESOLVED; 300m reached before12 => UNVERIFIED_NUMERICAL_SUPPORT_LEAD; fresh HIGH plan before production change'},
 'table_source_contract':'maxDist300m; denseStep2.5m; loop x<=303.5m and t<12 with last-step overshoot. 303.5 is extended apex window, not a requested station.',
 'provenance_pins':apex['provenance_pins'],'primary_sources':json.loads((H/'b15_zero_atmosphere_review_manifest.json').read_bytes()).get('sources',{}),
 'qualification':'Precision limits apply only to independent reference convergence, never universal app/field accuracy. No output tuning, app state capture, apex conclusion or production patch.'}
save('protocol-v1.json',protocol)
# New invocation-only harness with distinct immutable output names.
source=(H/'b10-apex-recovery-reference-v1.init.gradle').read_bytes().decode('utf-8')
put(H/(P+'boundary-v1.init.gradle'),source.replace('b10-apex-recovery-reference-v1',P+'boundary-v1').encode('utf-8'))
print('BASELINE FROZEN',len(old['production']),len(tests),len(history),'protocol',sha(H/(P+'protocol-v1.json')))
