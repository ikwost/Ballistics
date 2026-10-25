"""Prospectively frozen S1 Mach-knot precision hypothesis, independent of Kotlin.

Import/default/--verify write nothing. Explicit generation exclusively creates
two artifacts in this exact leaf; old generator mains are never invoked.
"""
from __future__ import annotations
import argparse
import hashlib
import importlib.util
import json
import math
from pathlib import Path
import platform

HERE=Path(__file__).resolve().parent
ROOT=HERE.parents[4]
S1=HERE.parent/'wez-wind-scientific-acceptance-v1'

def digest(path):return hashlib.sha256(path.read_bytes()).hexdigest().upper()

def validate_inputs():
    register=json.loads((HERE/'source-register.json').read_text(encoding='utf-8'))
    assert digest(HERE/'protocol.json')==register['protocol']['sha256']
    for row in register['current_records']+register['protected_old_packet_records']:
        assert digest(ROOT/row['path'])==row['sha256'],row['path']
    protocol=json.loads((HERE/'protocol.json').read_text(encoding='utf-8'))
    old=json.loads((S1/'protocol.json').read_text(encoding='utf-8'))
    assert protocol['frozen_S1_point_mass_contract']==old['point_mass']
    return protocol

def reference_module():
    path=ROOT/'docs/audits/math/reference/sniper_point_mass_reference.py'
    spec=importlib.util.spec_from_file_location('immutable_s1_constants_atmosphere',path)
    module=importlib.util.module_from_spec(spec);spec.loader.exec_module(module)
    return module

def segmented_solve(distance,angle,rho,sound,wind_tuple,omega_tuple,settings,ref,np,solve_ivp):
    wind=np.asarray(wind_tuple,dtype=float);omega=np.asarray(omega_tuple,dtype=float)
    scale=math.pi*rho/(8.0*ref.BC_SI_PER_LB_IN2*ref.BC)
    cd_min=float(np.min(ref.CD))
    critical=math.sqrt((ref.G+2*float(np.linalg.norm(omega))*float(np.linalg.norm(wind)))/(scale*cd_min))
    state=np.array((0.0,-ref.SIGHT,0.0,ref.MUZZLE*math.cos(angle),ref.MUZZLE*math.sin(angle),0.0))
    def air_speed(y):return float(np.linalg.norm(y[3:6]-wind))
    def derivative(t,y):
        velocity=y[3:6];relative=velocity-wind
        speed=float(np.linalg.norm(relative))
        cd=float(np.interp(speed/sound,ref.MACH,ref.CD))
        drag=-scale*cd*speed*relative
        coriolis=-2.0*np.cross(omega,velocity)
        return np.r_[velocity,drag+coriolis+np.array((0.0,-ref.G,0.0))]
    initial_mach=air_speed(state)/sound
    node_index=int(np.searchsorted(ref.MACH,initial_mach,side='left'))-1
    output={'range_m':distance,'angle_rad':angle,'rho_kg_m3':rho,'sound_mps':sound,
        'wind_xyz_mps':list(wind_tuple),'omega_xyz_rad_s':list(omega_tuple),
        'drag_scale':scale,'Cd_global_min':cd_min,'critical_air_speed_mps':critical,
        'initial_air_mach':initial_mach,'initial_lower_node_index':node_index,'segments':[]}
    current_time=0.0
    if air_speed(state)<=critical:
        return {**output,'status':'UNSUPPORTED_INITIAL_MONOTONIC_DOMAIN','terminal_time_s':current_time,'terminal_state':state.tolist()}
    for segment_index in range(len(ref.MACH)+2):
        active_node=float(ref.MACH[node_index]) if node_index>=0 else None
        def range_event(t,y):return float(y[0]-distance)
        range_event.direction=1;range_event.terminal=True
        def knot_event(t,y):return air_speed(y)/sound-active_node
        knot_event.direction=-1;knot_event.terminal=True
        def domain_event(t,y):return air_speed(y)-critical
        domain_event.direction=-1;domain_event.terminal=True
        events=[range_event]
        names=['downrange']
        if active_node is not None:
            events.append(knot_event);names.append('Mach_knot')
        events.append(domain_event);names.append('monotonic_domain_boundary')
        result=solve_ivp(derivative,(current_time,10.0),state,method='DOP853',
            events=events,rtol=settings['rtol'],atol=settings['atol'],max_step=settings['max_step_s'])
        event_records=[]
        for name,times,states in zip(names,result.t_events,result.y_events,strict=True):
            for time,event_state in zip(times,states,strict=True):
                value=float(event_state[0]-distance) if name=='downrange' else (air_speed(event_state)/sound-active_node if name=='Mach_knot' else air_speed(event_state)-critical)
                event_records.append({'name':name,'time_s':float(time),'state':event_state.tolist(),'root_residual':value})
        rows=[]
        for time,y in zip(result.t,result.y.T,strict=True):
            speed=air_speed(y);rate=float(np.dot((y[3:6]-wind)/speed,derivative(float(time),y)[3:6]))
            rows.append({'time_s':float(time),'state':y.tolist(),'air_mach':speed/sound,
                         'air_mach_rate_per_s':rate/sound,'monotonic_domain_speed_margin_mps':speed-critical,
                         'conservative_speed_rate_upper_bound_mps2':-scale*cd_min*speed*speed+ref.G+2*float(np.linalg.norm(omega))*float(np.linalg.norm(wind))})
        output['segments'].append({'segment_index':segment_index,'start_time_s':current_time,'active_lower_node_index':node_index,
            'active_lower_mach_node':active_node,'status':int(result.status),'success':bool(result.success),'message':result.message,
            'nfev':int(result.nfev),'njev':int(result.njev),'nlu':int(result.nlu),'events':event_records,'accepted_mesh':rows})
        finite=bool(np.all(np.isfinite(result.y))) and bool(np.all(np.isfinite(result.t)))
        final_state=result.y[:,-1];final_time=float(result.t[-1])
        output['terminal_state']=final_state.tolist();output['terminal_time_s']=final_time
        if not result.success or not finite:
            output['status']='SOLVER_FAILURE_OR_NONFINITE';return output
        by_name={r['name']:r for r in event_records}
        if 'downrange' in by_name:
            event=by_name['downrange'];output['status']='RANGE_REACHED';output['terminal_state']=event['state'];output['terminal_time_s']=event['time_s'];return output
        if 'monotonic_domain_boundary' in by_name:
            output['status']='UNSUPPORTED_MONOTONIC_DOMAIN';return output
        if 'Mach_knot' in by_name:
            event=by_name['Mach_knot']
            if event['time_s']<=current_time:
                output['status']='NO_TIME_PROGRESS';return output
            state=np.asarray(event['state']);current_time=event['time_s'];node_index-=1
            continue
        output['status']='NO_RANGE_WITHIN_10_SECONDS';return output
    output['status']='SEGMENT_GUARD_FAILURE';return output

def mode_compute(name,p,settings,ref,np,solve_ivp,brentq):
    zero=p['dry_zero'];live=p['live']
    zr,zs=ref.atmosphere(zero['pressure_hpa'],zero['temperature_c'],zero['rh_percent'])
    rho,sound=ref.atmosphere(live['pressure_hpa'],live['temperature_c'],live['rh_percent'])
    trials=[]
    def zero_error(angle):
        trace=segmented_solve(zero['distance_m'],angle,zr,zs,zero['wind_xyz_mps'],zero['omega_xyz_rad_s'],settings,ref,np,solve_ivp)
        trial={'angle_rad':float(angle),'integration':trace,'residual_m':trace['terminal_state'][1] if trace['status']=='RANGE_REACHED' else None}
        trials.append(trial)
        if trace['status']!='RANGE_REACHED':raise RuntimeError('Dry-zero trial '+trace['status'])
        return float(trace['terminal_state'][1])
    output={'mode':name,'settings':settings,'zero_density_kg_m3':zr,'zero_sound_mps':zs,'live_density_kg_m3':rho,'live_sound_mps':sound,'zero_root_trials':trials,'cases':[]}
    try:
        angle=brentq(zero_error,*zero['root_bracket_rad'],xtol=zero['brent_xtol_rad'],rtol=zero['brent_rtol'])
        residual=zero_error(angle)
        output.update({'bore_rad':angle,'zero_residual_m':residual,'zero_status':'PASS' if abs(residual)<=p['convergence_absolute']['zero_residual_m'] else 'FAIL'})
    except Exception as error:
        output.update({'zero_status':'FAIL','zero_exception_type':type(error).__name__,'zero_exception':str(error)})
        return output
    for distance in p['main_grid']['range_m']:
        scenarios=[(0.0,None)]+[(speed,clock) for speed in p['main_grid']['wind_speed_mps'] for clock in p['main_grid']['clock']]
        for speed,clock in scenarios:
            directions={0:(-1.0,0.0,0.0),3:(0.0,0.0,-1.0),9:(0.0,0.0,1.0)}
            wind=tuple(speed*v for v in directions[clock]) if clock is not None else (0.0,0.0,0.0)
            case_name=f'r{distance}_u{speed:g}_clock{clock}' if clock is not None else f'r{distance}_calm_control'
            trace=segmented_solve(distance,angle,rho,sound,wind,live['omega_xyz_rad_s'],settings,ref,np,solve_ivp)
            row={'name':case_name,'range_m':distance,'wind_speed_mps':speed,'clock':clock,'wind_xyz_mps':list(wind),'status':trace['status'],'integration':trace}
            if trace['status']=='RANGE_REACHED':
                y=np.asarray(trace['terminal_state']);ground=float(np.linalg.norm(y[3:6]));air=float(np.linalg.norm(y[3:6]-np.asarray(wind)))
                row.update({'drop_m':float(y[1]),'lateral_m':float(y[2]),'speed_mps':ground,'air_relative_speed_mps':air,
                            'time_s':trace['terminal_time_s'],'mach':air/sound,'energy_j':0.5*ref.MASS_KG*ground*ground})
            output['cases'].append(row)
            print(json.dumps({'progress_mode':name,'case':case_name,'status':row['status'],'segments':len(trace['segments'])}),flush=True)
    for row in output['cases']:
        if row['status']=='RANGE_REACHED':
            calm=next(x for x in output['cases'] if x['clock'] is None and x['range_m']==row['range_m'])
            if calm['status']=='RANGE_REACHED':row['incremental_lateral_minus_rotating_calm_m']=row['lateral_m']-calm['lateral_m']
    return output

def compute():
    protocol=validate_inputs()
    import numpy as np
    import scipy
    from scipy.integrate import solve_ivp
    from scipy.optimize import brentq
    environment={'python':platform.python_version(),'numpy':np.__version__,'scipy':scipy.__version__}
    assert all(environment[k]==protocol['environment_required'][k] for k in environment)
    ref=reference_module();p=protocol['frozen_S1_point_mass_contract']
    assert ref.BC==p['bc'] and ref.MUZZLE==p['muzzle_mps'] and ref.SIGHT==p['sight_m'] and len(ref.MACH)==79
    modes={name:mode_compute(name,p,protocol['integration_override'][name],ref,np,solve_ivp,brentq) for name in ('normal','strict')}
    channels={k:v for k,v in p['convergence_absolute'].items() if k!='zero_residual_m'}
    residuals=[];maxima={k:0.0 for k in channels};all_pass=True
    for name in ('normal','strict'):
        if modes[name]['zero_status']!='PASS' or len(modes[name]['cases'])!=21:all_pass=False
    for normal,strict in zip(modes['normal']['cases'],modes['strict']['cases'],strict=True):
        assert normal['name']==strict['name']
        if normal['status']!='RANGE_REACHED' or strict['status']!='RANGE_REACHED':
            all_pass=False;residuals.append({'name':normal['name'],'status':'FAIL_UNSUPPORTED_OR_UNREACHED','normal_status':normal['status'],'strict_status':strict['status']});continue
        fields={}
        for channel,bound in channels.items():
            signed=normal[channel]-strict[channel];absolute=abs(signed);maxima[channel]=max(maxima[channel],absolute)
            fields[channel]={'signed_normal_minus_strict':signed,'absolute_difference':absolute,'absolute_limit':bound,'status':'PASS' if absolute<=bound else 'FAIL'}
            if absolute>bound:all_pass=False
        residuals.append({'name':normal['name'],'channels':fields})
    raw={'schema':'ballisticspec.s1.precision-raw.v2','protocol_sha256':digest(HERE/'protocol.json'),'source_register_sha256':digest(HERE/'source-register.json'),
         'environment':environment,'normal':modes['normal'],'strict':modes['strict']}
    comparison={'schema':'ballisticspec.s1.precision-comparison.v2','protocol_sha256':digest(HERE/'protocol.json'),
        'reference_convergence':'PASS' if all_pass else 'FAIL','normal_cases':len(modes['normal']['cases']),'strict_cases':len(modes['strict']['cases']),
        'zero_residual_m':{name:modes[name].get('zero_residual_m') for name in ('normal','strict')},
        'maximum_absolute_channel_differences':maxima,'per_case_channel_residuals':residuals,
        'application_comparison':'NOT_RUN','native_tests':'NOT_RUN','analytical_controls':'NOT_RERUN',
        'limits':'Conditional numerical model conformance only; old S1 failure unchanged; no causal diagnosis, empirical or app correctness claim; HIGH readiness review pending.'}
    return raw,comparison

def main():
    parser=argparse.ArgumentParser(description=__doc__);group=parser.add_mutually_exclusive_group()
    group.add_argument('--generate',action='store_true');group.add_argument('--verify',action='store_true');args=parser.parse_args()
    if not(args.generate or args.verify):parser.print_help();return
    expected=ROOT/'docs/audits/math/reference/wez-wind-reference-convergence-v2'
    assert HERE.resolve()==expected.resolve(),'Output path outside exact new leaf'
    filenames=('reference-raw.json','comparison.json')
    if args.generate:assert not any((HERE/f).exists() for f in filenames),'Refuse overwrite'
    raw,comparison=compute()
    for name,value in zip(filenames,(raw,comparison),strict=True):
        normalized=json.loads(json.dumps(value,allow_nan=False))
        if args.generate:
            with (HERE/name).open('x',encoding='utf-8',newline='\n') as f:json.dump(value,f,indent=2,allow_nan=False);f.write('\n')
        else:assert json.loads((HERE/name).read_text(encoding='utf-8'))==normalized,name+' exact reproduction failed'
    print(json.dumps({'action':'verify' if args.verify else 'generate','reference_convergence':comparison['reference_convergence'],
        'maximum_absolute_channel_differences':comparison['maximum_absolute_channel_differences'],'zero_residual_m':comparison['zero_residual_m'],
        'reproduction':'PASS' if args.verify else 'NOT_APPLICABLE'},allow_nan=False),flush=True)
    raise SystemExit(0 if comparison['reference_convergence']=='PASS' else 1)

if __name__=='__main__':main()
