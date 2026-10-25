"""One-time prospective protocol freeze; no default/import writes."""
import argparse
from datetime import datetime, timezone
import hashlib
import json
from pathlib import Path
import subprocess

HERE=Path(__file__).resolve().parent
ROOT=HERE.parents[4]
S1=HERE.parent/'wez-wind-scientific-acceptance-v1'
A05=HERE.parent/'a05-buzzer-repair-v1'

def pin(path):
    raw=path.read_bytes();return {'bytes':len(raw),'sha256':hashlib.sha256(raw).hexdigest().upper()}

def new(name,value):
    raw=value if isinstance(value,bytes) else (json.dumps(value,indent=2,allow_nan=False)+'\n').encode('utf-8')
    with (HERE/name).open('xb') as f:f.write(raw)

def git(*args):return subprocess.check_output(['git',*args],cwd=ROOT,stderr=subprocess.PIPE)

def main():
    parser=argparse.ArgumentParser();parser.add_argument('--freeze',action='store_true');args=parser.parse_args()
    if not args.freeze:parser.print_help();return
    assert pin(S1/'review-manifest.json')['sha256']=='6832337A0C354016762F60771BC9142798DE6B029798270C549D7E9C3FF5B8E5'
    assert pin(S1/'protocol.json')['sha256']=='85458CEC13070CA15958F2E407E4B9CE11FB95FAB7FEDB8C8FDCC2651FD638CD'
    old=json.loads((S1/'protocol.json').read_text(encoding='utf-8'))
    protocol={
        'schema':'ballisticspec.s1.precision-reference.v2',
        'frozen_utc':datetime.now(timezone.utc).isoformat(),
        'phase':'Independent precision hypothesis only; no application comparison/native tests',
        'authority':'Explicit root grant, reused Sol6.1 Medium due fresh-thread service cap; new leaf only',
        'hypothesis':'Piecewise-linear Cd slope corners may benefit from step segmentation; not an assertion that they caused the old failure.',
        'old_S1_manifest':pin(S1/'review-manifest.json'),'old_S1_protocol':pin(S1/'protocol.json'),
        'frozen_S1_point_mass_contract':old['point_mass'],
        'inheritance_rule':'This entire old contract is retained as input provenance. All case/model/constants/physical context/limits remain identical. Only numerical integration and old reference-reuse implementation are superseded by integration_override; no analytical controls are rerun.',
        'environment_required':old['environment_required'],
        'integration_override':{
            'method':'DOP853, full six-state ODE, explicit restart at each crossed strictly lower Mach table knot',
            'normal':{'rtol':1e-12,'atol':1e-13,'max_step_s':0.00125},
            'strict':{'rtol':1e-13,'atol':1e-14,'max_step_s':0.000625},
            'Cd_policy':'Exactly the same 79-node G1 table, numpy linear interpolation and endpoint clamping. No smoothing, node alteration or force/context change.',
            'events':[
                {'name':'downrange','equation':'state.x-requested_range','direction':1,'terminal':True,'priority':'first event in solve_ivp events list'},
                {'name':'Mach_knot','equation':'norm(v_ground-wind)/sound-active_node','direction':-1,'terminal':True},
                {'name':'monotonic_domain_boundary','equation':'norm(v_ground-wind)-critical_speed','direction':-1,'terminal':True,'outcome':'UNSUPPORTED_MONOTONIC_DOMAIN; whole reference acceptance FAIL; retain partial raw arrays, never silently omit case'}
            ],
            'initial_node':'Use searchsorted(Mach_nodes, initial_air_Mach, side=left)-1: strictly below initial Mach; if initial value equals a node, select the next lower node.',
            'restart':'At a terminal Mach event retain the complete six-state event root state and absolute event time unchanged; decrement the existing node index exactly once rather than recomputing from rounded Mach. Reinstall downrange and the next strictly lower Mach event. No time/state nudge and no artificial Cd change. Event at downrange ends the case; an event coincidence is resolved by downrange priority when returned. Otherwise a subsequent initial downrange zero ends without a Mach loop.',
            'root_mechanics':'solve_ivp locates event roots using its DOP853 continuous interpolant and internal root solver, as in S1; final output uses y_events/t_events, never station/state linear interpolation. The event-root interpolant is explicitly preregistered. Crossing residuals recorded for every terminal event.',
            'monotonic_domain_proof':'Let u=v-w, k=pi*rho/(8*BC_SI), Cd_min=min(all fixed table nodes)>0 including clamped ends. d|u|/dt=-k*Cd*|u|^2+u_hat dot gravity-2*u_hat dot (Omega cross w) <= -k*Cd_min*|u|^2+g+2*|Omega|*|w|. Set critical_speed=sqrt((g+2*|Omega|*|w|)/(k*Cd_min)). Above that boundary derivative is strictly negative, so only descending Mach knots can be crossed. Stop with an explicit unsupported-domain failure if the trajectory reaches the boundary before range. Log the bound, speed margins and actual derivative on every accepted mesh; no silent assumption of globally monotone physics.',
            'guard_policy':'Both modes, every zero-root trial and all21 live cases must start above critical_speed and remain finite. Unsupported initial/domain/horizon/segment-loop conditions are FAIL, not removed cases. No fallback numerical method or tuning after failure.',
            'time_domain_s':[0,10],
            'maximum_segment_guard':'len(Mach_nodes)+2, exact monotonic index decrease required at Mach restarts',
            'logging':'Per segment preserve absolute t mesh, all six accepted states, air Mach, actual Mach rate, conservative speed margin; nfev/njev/nlu/status/message and event arrays/root residuals; retain all bore root trials with their segment traces/endstates and final residual for both modes.',
            'zero_root':'Identical S1 dry-zero model/bracket/Brent xtol/rtol; solve independently in both precision modes, preserve all root trials and final residual <=1e-9m in each.',
            'channels':'Exactly original drop_m,lateral_m,speed_mps,air_relative_speed_mps,time_s,mach,energy_j; preserve every signed and absolute per-case residual even on FAIL.',
            'acceptance':'All21 cases, both zero residuals, all original channel limits required. Reproduction is a separate check and does not confer convergence or empirical accuracy.'
        },
        'canonical_source_correction':{
            'primary_url':'https://jbmballistics.com/downloads/mcg1.txt',
            'download_index':'https://jbmballistics.com/downloads.html',
            'consulted_date_utc':'2026-10-16',
            'scope':'Canonical primary TXT retrieved as79 web text lines; download page identifies G1 Cd/Mach table and BRL provenance. Existing raw table pin unchanged; no new raw-byte web download hash claimed.',
            'historical_metadata':'Old S1 source-register URL /ballistics/downloads/text/mcg1.txt is historical incorrect/404 metadata per root. It remains byte-exact and is corrected prospectively here only.'
        },
        'write_policy':'Import/default/--verify write nothing. --generate exclusively creates reference-raw.json,comparison.json in exact new leaf after protocol/source pins validate. Capture wrapper explicitly creates unique stdout/stderr/execution leaves. No application/native/analytical reruns, installs or old writes.',
        'execution_budget':'One new scientific generation and one independent read-only verification of same frozen inputs. If convergence FAIL preserve all raw results and stop; no second numerical pair/tuning.',
        'review_limits':'Conditional point-mass numerical conformance only. Old S1 FAIL unchanged; analytical fixtures provisionally accepted in reused HIGH context. Fresh-context review unavailable; new readiness pending HIGH. No application defect/causal/field claim.'
    }
    new('protocol.json',protocol)
    old_register=json.loads((S1/'source-register.json').read_text())
    current=[]
    for r in old_register['records']:
        assert pin(ROOT/r['path'])['sha256']==r['sha256'],r['path']
        current.append({'path':r['path'],**pin(ROOT/r['path']),'historical_snapshot':(S1/r['snapshot']).relative_to(ROOT).as_posix()})
    current += [{'path':p,**pin(ROOT/p)} for p in ('docs/audits/math/reference/index.md','docs/audits/math/reference/nondevice-continuation-v1/progress-checklist.md')]
    protected=[{'path':p.relative_to(ROOT).as_posix(),**pin(p)} for directory in (S1,A05) for p in sorted(directory.iterdir()) if p.is_file()]
    register={'frozen_utc':datetime.now(timezone.utc).isoformat(),'protocol':pin(HERE/'protocol.json'),'current_records':current,
        'protected_old_packet_records':protected,'head':git('rev-parse','HEAD').decode().strip(),'raw_index':pin(ROOT/'.git/index'),
        'preservation_scope':'Only current scientific inputs, held shared views and entire old S1/A05 repair packets; no duplicate global11126 archive.'}
    new('source-register.json',register);new('baseline-status.txt',git('status','--porcelain=v1','--untracked-files=all'))
    print(json.dumps({'protocol':register['protocol'],'current_inputs':len(current),'protected_old_files':len(protected),'frozen_utc':protocol['frozen_utc']}))

if __name__=='__main__':main()
