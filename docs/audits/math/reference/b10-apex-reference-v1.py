"""Independent four-state G1 reference, frozen inputs, CREATE_NEW evidence."""
from pathlib import Path
import json,math,hashlib,sys,traceback,platform
import numpy as np
import scipy
from scipy.integrate import solve_ivp
from scipy.optimize import brentq
H=Path(__file__).resolve().parent
P=json.loads((H/'b10-apex-protocol-v1.json').read_text())
def save(n,o):
    with (H/n).open('x',encoding='utf-8',newline='\n') as f:json.dump(o,f,indent=2);f.write('\n')
assert hashlib.sha256((H/P['table']['file']).read_bytes()).hexdigest().upper()==P['table']['sha256']
T=np.loadtxt(H/P['table']['file']);assert np.all(np.diff(T[:,0])>0)
trials=[]
def solve(c,settings):
    logs=[];trials.append({'cohort':c['id'],'settings':settings,'calls':logs})
    def rhs(t,s):
        x,y,vx,vy=s;v=math.hypot(vx,vy)
        cd=float(np.interp(v/P['constants']['sound'],T[:,0],T[:,1]))
        k=math.pi*P['constants']['rho']*cd*v/(8*(.45359237/.0254**2)*c['bc'])
        return [vx,vy,-k*vx,-P['constants']['g']-k*vy]
    def integrate(a):
        def apex(t,s):return s[3]
        apex.direction=-1
        def end(t,s):return s[0]-c['zero_m']
        end.direction=1;end.terminal=True
        return solve_ivp(rhs,P['time_span'],[0,-c['sight_inches']*.0254,c['v']*math.cos(a),c['v']*math.sin(a)],events=[apex,end],**settings)
    def residual(a):
        s=integrate(a);r={'angle':a,'success':s.success,'status':s.status,'message':s.message,'event_counts':[len(x) for x in s.t_events],'last_time':float(s.t[-1]),'last_state':s.y[:,-1].tolist(),'nfev':s.nfev};logs.append(r)
        if not s.success or len(s.t_events[1])!=1:raise RuntimeError('terminal unavailable '+str(r))
        return float(s.y[1,-1])
    a,root=brentq(residual,*P['brent']['bracket_rad'],xtol=P['brent']['xtol'],rtol=P['brent']['rtol'],full_output=True)
    s=integrate(a)
    candidates=[{'kind':'origin','t':0.,'x':0.,'y':-c['sight_inches']*.0254},{'kind':'boundary','t':float(s.t[-1]),'x':float(s.y[0,-1]),'y':float(s.y[1,-1])}]
    candidates += [{'kind':'interior','t':float(t),'x':float(state[0]),'y':float(state[1])} for t,state in zip(s.t_events[0],s.y_events[0]) if 0<t<s.t[-1]]
    best=sorted(candidates,key=lambda q:(-q['y'],q['x']))[0]
    return {'id':c['id'],'status':'AVAILABLE','angle_rad':a,'residual':float(s.y[1,-1]),'root_converged':root.converged,'candidates':candidates,'maximum':best,'events_t':[x.tolist() for x in s.t_events],'events_states':[x.tolist() for x in s.y_events],'raw_t':s.t.tolist(),'raw_states':s.y.tolist(),'nfev':s.nfev}
save('b10-apex-reference-environment-v1.json',{'python':sys.version,'executable':sys.executable,'platform':platform.platform(),'numpy':np.__version__,'scipy':scipy.__version__,'generator_sha256':hashlib.sha256(Path(__file__).read_bytes()).hexdigest().upper(),'protocol_sha256':hashlib.sha256((H/'b10-apex-protocol-v1.json').read_bytes()).hexdigest().upper()})
outputs={};violations=[];comparisons=[]
for level in ['normal','strict']:
    cases=[]
    for c in P['cohorts']:
        try:cases.append(solve(c,P[level]))
        except Exception:cases.append({'id':c['id'],'status':'UNAVAILABLE','exception':traceback.format_exc()})
    outputs[level]=cases;save('b10-apex-'+level+'-raw-v1.json',cases)
for n,s in zip(outputs['normal'],outputs['strict']):
    if n['status']!='AVAILABLE' or s['status']!='AVAILABLE':
        comparisons.append({'id':n['id'],'status':'UNAVAILABLE','normal':n['status'],'strict':s['status']});continue
    d={'angle_rad':abs(n['angle_rad']-s['angle_rad']),'normal_zero_residual_m':abs(n['residual']),'strict_zero_residual_m':abs(s['residual']),'zero_residual_difference_m':abs(n['residual']-s['residual'])}
    for field,key in [('x','apex_x_m'),('y','apex_y_m'),('t','apex_t_s')]:d[key]=abs(n['maximum'][field]-s['maximum'][field])
    if n['maximum']['kind']!=s['maximum']['kind']:violations.append({'id':n['id'],'classification_mismatch':True})
    for k,v in d.items():
        if not math.isfinite(v) or v>P['absolute_convergence_limits'][k]:violations.append({'id':n['id'],'key':k,'actual':v,'limit':P['absolute_convergence_limits'][k]})
    comparisons.append({'id':n['id'],'status':'CONVERGENCE_FAIL' if any(v['id']==n['id'] for v in violations) else 'CONVERGED','maximum_kind':s['maximum']['kind'],'strict_maximum':s['maximum'],'absolute_differences':d})
save('b10-apex-root-trials-v1.json',trials)
out={'status':'FAIL' if violations else 'PASS_AVAILABLE_CONVERGENCE','comparisons':comparisons,'unavailable_cases':[x['id'] for x in comparisons if x['status']=='UNAVAILABLE'],'violations':violations,'qualification':'Origin-to-zero maximum classification, not whole-table apex accuracy or all-input application proof','exit_code':1 if violations else 0}
save('b10-apex-reference-outcome-v1.json',out);print(json.dumps(out,indent=2));sys.exit(out['exit_code'])
