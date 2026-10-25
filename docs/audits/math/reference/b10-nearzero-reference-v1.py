"""Independent frozen B10 reference; no imports from app or old generators."""
import hashlib, json, math, platform, sys, traceback
from pathlib import Path
import numpy as np
import scipy
from scipy.integrate import solve_ivp
from scipy.optimize import brentq

HERE=Path(__file__).resolve().parent
def save(name,obj):
    with (HERE/name).open('x',encoding='utf-8',newline='\n') as out:
        json.dump(obj,out,indent=2); out.write('\n')
P=json.loads((HERE/'b10-nearzero-protocol-v1.json').read_text(encoding='utf-8'))
raw=(HERE/P['table']['file']).read_bytes()
assert hashlib.sha256(raw).hexdigest().upper()==P['table']['sha256']
table=np.loadtxt(HERE/P['table']['file'])
assert table.ndim==2 and table.shape[1]==2 and np.all(np.diff(table[:,0])>0)
I=P['inputs']
trial_logs=[]
def rhs(t,s):
    x,y,vx,vy=s
    speed=math.hypot(vx,vy)
    cd=float(np.interp(speed/I['sound_m_s'],table[:,0],table[:,1]))
    k=math.pi*I['rho_kg_m3']*cd*speed/(8*(0.45359237/0.0254**2)*I['bc_g1'])
    return (vx,vy,-k*vx,-I['g_m_s2']-k*vy)
def integrate(angle,far,settings):
    def near(t,s): return s[1]
    near.direction=1
    def apex(t,s): return s[3]
    apex.direction=-1
    def end(t,s): return s[0]-far
    end.direction=1; end.terminal=True
    return solve_ivp(rhs,P['events']['time_span_s'],[0,-I['sight_m'],I['velocity_m_s']*math.cos(angle),I['velocity_m_s']*math.sin(angle)],events=(near,apex,end),**settings)
def solve(far,settings):
    root_calls=[]
    trial_logs.append({'far_zero_m':far,'settings':settings,'root_calls':root_calls})
    def residual(angle):
        sol=integrate(angle,far,settings)
        record={'angle_rad':angle,'success':sol.success,'status':sol.status,'message':sol.message,'event_counts':[len(e) for e in sol.t_events],'nfev':sol.nfev,'terminal_y_m':float(sol.y[1,-1])}
        root_calls.append(record)
        if not sol.success or len(sol.t_events[2])!=1: raise RuntimeError(record)
        return record['terminal_y_m']
    B=P['brent']
    angle,root=brentq(residual,*B['bracket_rad'],xtol=B['xtol'],rtol=B['rtol'],full_output=True)
    sol=integrate(angle,far,settings)
    result={'far_zero_m':far,'angle_rad':angle,'success':sol.success,'status':sol.status,'message':sol.message,'root_converged':root.converged,'root_iterations':root.iterations,'root_calls':root_calls,'event_counts':[len(e) for e in sol.t_events],'nfev':sol.nfev,'zero_residual_m':float(sol.y[1,-1]),'raw_t':sol.t.tolist(),'raw_states':sol.y.tolist(),'events':{}}
    for index,name in enumerate(('near','apex','far')):
        result['events'][name]={'times_s':sol.t_events[index].tolist(),'states':sol.y_events[index].tolist()}
    return result

save('b10-nearzero-environment-v1.json',{'python':sys.version,'executable':sys.executable,'numpy':np.__version__,'scipy':scipy.__version__,'platform':platform.platform(),'protocol_sha256':hashlib.sha256((HERE/'b10-nearzero-protocol-v1.json').read_bytes()).hexdigest().upper(),'generator_sha256':hashlib.sha256(Path(__file__).read_bytes()).hexdigest().upper()})
outputs={}; violations=[]
for level in ('normal','strict'):
    cases=[]
    try:
        for far in I['far_zero_m']:
            case=solve(far,P[level]); cases.append(case)
            if not case['success'] or not case['root_converged'] or case['event_counts']!=[1,1,1]: violations.append({'level':level,'far':far,'event_failure':case['event_counts']})
    except Exception:
        violations.append({'level':level,'exception':traceback.format_exc()})
    outputs[level]=cases
    save('b10-nearzero-'+level+'-raw-v1.json',cases)
comparisons=[]
if len(outputs['normal'])==2 and len(outputs['strict'])==2:
    for normal,strict in zip(outputs['normal'],outputs['strict']):
        differences={'angle_rad':abs(normal['angle_rad']-strict['angle_rad']),'normal_zero_residual_m':abs(normal['zero_residual_m']),'strict_zero_residual_m':abs(strict['zero_residual_m']),'zero_residual_difference_m':abs(normal['zero_residual_m']-strict['zero_residual_m'])}
        if normal['event_counts']==strict['event_counts']==[1,1,1]:
            for name,columns in (('near',{'x_m':0,'vy_m_s':3}),('apex',{'x_m':0,'y_m':1})):
                a,b=normal['events'][name],strict['events'][name]
                differences[name+'_t_s']=abs(a['times_s'][0]-b['times_s'][0])
                for key,col in columns.items(): differences[name+'_'+key]=abs(a['states'][0][col]-b['states'][0][col])
        else: violations.append({'far':normal['far_zero_m'],'missing_required_events':True})
        comparisons.append({'far_zero_m':normal['far_zero_m'],'absolute_differences':differences})
        for key,value in differences.items():
            if not math.isfinite(value) or value>P['absolute_convergence_limits'][key]: violations.append({'far':normal['far_zero_m'],'key':key,'actual':value,'limit':P['absolute_convergence_limits'][key]})
else: violations.append({'missing_cases':True})
summary={'status':'FAIL' if violations else 'PASS','comparisons':comparisons,'violations':violations,'exit_code':1 if violations else 0}
save('b10-nearzero-root-trials-v1.json',trial_logs)
save('b10-nearzero-reference-outcome-v1.json',summary)
print(json.dumps(summary,indent=2))
sys.exit(summary['exit_code'])
