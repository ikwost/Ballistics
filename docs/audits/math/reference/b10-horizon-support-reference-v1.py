"""Standalone frozen DOP853/Brent horizon reference, CREATE_NEW artifacts only."""
from pathlib import Path
import json,math,hashlib,sys,platform,traceback
import numpy as np
import scipy
from scipy.integrate import solve_ivp
from scipy.optimize import brentq
H=Path(__file__).resolve().parent; PRE='b10-horizon-support-'
P=json.loads((H/(PRE+'protocol-v1.json')).read_bytes())
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest().upper()
def save(n,o):
    with (H/(PRE+n)).open('x',encoding='utf-8',newline='\n') as f:json.dump(o,f,indent=2,allow_nan=False);f.write('\n')
assert sha(H/P['table']['file'])==P['table']['sha256']
for n,h in P['provenance_pins'].items():assert sha(H/n)==h
T=np.loadtxt(H/P['table']['file']);assert np.all(np.diff(T[:,0])>0)
trials=[]
def solve(c,representation,level):
    inp=c[representation]; settings=P[level]; logs=[]
    trials.append({'id':c['id'],'representation':representation,'level':level,'calls':logs})
    def drag(state):
        speed=math.hypot(state[2],state[3]);cd=float(np.interp(speed/P['constants']['sound'],T[:,0],T[:,1]))
        return math.pi*P['constants']['rho']*cd*speed/(8*P['bc_unit_kg_m2']*inp['bc'])
    def rhs(t,s):
        k=drag(s);return [s[2],s[3],-k*s[2],-P['constants']['g']-k*s[3]]
    def station(distance,terminal=False):
        def event(t,s):return s[0]-distance
        event.direction=1;event.terminal=terminal;return event
    def integrate(angle,window,events):
        return solve_ivp(rhs,window,[0,-inp['sight_m'],inp['v']*math.cos(angle),inp['v']*math.sin(angle)],events=events,**settings)
    def record(s):
        return {'success':bool(s.success),'status':int(s.status),'message':s.message,'event_counts':[len(x) for x in s.t_events],'events_t':[x.tolist() for x in s.t_events],'events_states':[x.tolist() for x in s.y_events],'last_time':float(s.t[-1]),'last_state':s.y[:,-1].tolist(),'nfev':int(s.nfev),'njev':int(s.njev),'nlu':int(s.nlu),'raw_t':s.t.tolist(),'raw_states':s.y.tolist()}
    def residual(angle):
        s=integrate(angle,P['zero_window_s'],[station(inp['zero_m'],True)])
        r=record(s);r['angle_rad']=angle;logs.append(r)
        if not s.success or s.status!=1 or len(s.t_events[0])!=1 or not np.all(np.isfinite(s.y)):
            raise RuntimeError('forward zero root trial unavailable')
        r['residual_m']=float(s.y_events[0][0][1]);return r['residual_m']
    angle,root=brentq(residual,*P['brent']['bracket_rad'],xtol=P['brent']['xtol'],rtol=P['brent']['rtol'],full_output=True)
    zero_residual=residual(angle)
    if not root.converged or abs(zero_residual)>P['root_limits']['absolute_residual_each_m']:raise RuntimeError('zero root convergence/residual unavailable')
    stations=inp['stations_m'];s=integrate(angle,P['horizon_window_s'],[station(d,d==300.) for d in stations])
    r=record(s);r.update({'id':c['id'],'representation':representation,'level':level,'inputs':inp,'angle_rad':angle,'zero_residual_m':zero_residual,'root_converged':bool(root.converged),'root_iterations':root.iterations,'root_function_calls':root.function_calls,'stations_m':stations,'reached_stations_m':[d for d,t in zip(stations,s.t_events) if len(t)==1]})
    if not s.success or not np.all(np.isfinite(s.y)) or any(len(t)>1 for t in s.t_events):raise RuntimeError('horizon integration unavailable '+str(r['message']))
    reached300=len(s.t_events[-1])==1
    if not ((s.status==0 and not reached300 and s.t[-1]==12.) or (s.status==1 and reached300)):raise RuntimeError('unexpected terminal status')
    ks=[drag(a) for a in s.y.T]
    r['checks']={'finite_raw_states':bool(np.all(np.isfinite(s.y))),'strictly_increasing_raw_x':bool(np.all(np.diff(s.y[0])>0)),'positive_vx':bool(np.all(s.y[2]>0)),'nonnegative_finite_drag':all(math.isfinite(k) and k>=0 for k in ks),'min_vx_m_s':float(np.min(s.y[2])),'min_drag_k_s_inverse':min(ks),'max_drag_k_s_inverse':max(ks)}
    r['classification']='REACHED_300_WITHIN_HORIZON' if reached300 else 'HORIZON_12_WITHOUT_300'
    return r
save('reference-environment-v1.json',{'python':sys.version,'executable':sys.executable,'platform':platform.platform(),'numpy':np.__version__,'scipy':scipy.__version__,'generator_sha256':sha(Path(__file__)),'protocol_sha256':sha(H/(PRE+'protocol-v1.json')),'freeze_sha256':sha(H/(PRE+'execution-freeze-v1.json'))})
outputs={};violations=[];comparisons=[]
for level in ['normal','strict']:
    cases=[]
    for c in P['cohorts']:
        for rep in ['nominal','represented_app_inputs']:
            try:cases.append(solve(c,rep,level))
            except Exception:cases.append({'id':c['id'],'representation':rep,'level':level,'classification':'UNAVAILABLE','exception':traceback.format_exc()})
    outputs[level]=cases;save(level+'-raw-v1.json',cases)
for n,s in zip(outputs['normal'],outputs['strict']):
    ident=n['id']+'/'+n['representation'];v=[];diffs=[]
    if n['classification']=='UNAVAILABLE' or s['classification']=='UNAVAILABLE':v.append('reference unavailable')
    else:
        angle=abs(n['angle_rad']-s['angle_rad']);residual=abs(n['zero_residual_m']-s['zero_residual_m'])
        if angle>P['root_limits']['angle_difference_rad'] or residual>P['root_limits']['residual_difference_m']:v.append('root convergence mismatch')
        if n['classification']!=s['classification'] or n['status']!=s['status'] or n['reached_stations_m']!=s['reached_stations_m']:v.append('classification/status/reached-set disagreement')
        def compare(label,nt,ns,st,ss):
            d={'label':label,'time_s':abs(nt-st),'x_m':abs(ns[0]-ss[0]),'y_m':abs(ns[1]-ss[1]),'vx_m_s':abs(ns[2]-ss[2]),'vy_m_s':abs(ns[3]-ss[3]),'speed_m_s':abs(math.hypot(ns[2],ns[3])-math.hypot(ss[2],ss[3]))};diffs.append(d)
            for k,limit in P['convergence_limits'].items():
                if not math.isfinite(d[k]) or d[k]>limit:v.append(label+' '+k+' convergence violation')
        compare('terminal',n['last_time'],n['last_state'],s['last_time'],s['last_state'])
        for d,nt,ns,st,ss in zip(n['stations_m'],n['events_t'],n['events_states'],s['events_t'],s['events_states']):
            if len(nt)==len(st)==1:compare('station '+str(d),nt[0],ns[0],st[0],ss[0])
        if not all(n['checks'][k] and s['checks'][k] for k in ['finite_raw_states','strictly_increasing_raw_x','positive_vx','nonnegative_finite_drag']):v.append('finite/forward/drag check failed')
        if abs(300.-s['last_state'][0])<=P['classification_policy']['wide_gap_margin_m'] or (s['status']==1 and abs(12.-s['last_time'])<=P['classification_policy']['close_time_margin_s']):v.append('close horizon boundary unresolved')
    violations.extend({'id':ident,'reason':x} for x in v)
    disposition='UNRESOLVED' if v else ('BOUNDED_NOMINAL_MODEL_HORIZON_NONREACHABILITY' if n['representation']=='nominal' and s['classification']=='HORIZON_12_WITHOUT_300' else ('REPRESENTED_INPUT_MODEL_HORIZON_NONREACHABILITY' if s['classification']=='HORIZON_12_WITHOUT_300' else 'UNVERIFIED_NUMERICAL_SUPPORT_LEAD'))
    comparisons.append({'id':ident,'classification':disposition,'strict_terminal_time_s':s.get('last_time'),'strict_terminal_state':s.get('last_state'),'strict_reached_stations_m':s.get('reached_stations_m'),'strict_zero_residual_m':s.get('zero_residual_m'),'angle_difference_rad':None if v and 'angle' not in locals() else angle,'differences':diffs,'violations':v})
save('root-trials-v1.json',trials)
out={'status':'FAIL_UNRESOLVED' if violations else 'PASS_BOUNDED_REFERENCE_CONVERGENCE','comparisons':comparisons,'violations':violations,'qualification':'Two fixture scientific horizon classification only; no permanent physical limit, Float terminal-state/cause, apex or universal accuracy claim','exit_code':1 if violations else 0}
save('reference-outcome-v1.json',out);print(json.dumps(out,indent=2));sys.exit(out['exit_code'])
