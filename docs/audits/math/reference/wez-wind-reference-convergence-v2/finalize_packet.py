"""Local immutable-artifact arithmetic/preservation/format publication only."""
import argparse
from datetime import datetime,timezone
import hashlib
import json
import math
from pathlib import Path
import re
import subprocess

HERE=Path(__file__).resolve().parent
ROOT=HERE.parents[4]

def pin(path):
    raw=path.read_bytes();return {'bytes':len(raw),'sha256':hashlib.sha256(raw).hexdigest().upper()}

def new(name,value):
    raw=value if isinstance(value,bytes) else (json.dumps(value,indent=2,allow_nan=False)+'\n').encode()
    with (HERE/name).open('xb') as f:f.write(raw)

def git(*args):return subprocess.check_output(['git',*args],cwd=ROOT,stderr=subprocess.PIPE)

def main():
    p=argparse.ArgumentParser();p.add_argument('--finalize',action='store_true');a=p.parse_args()
    if not a.finalize:p.print_help();return
    protocol=json.loads((HERE/'protocol.json').read_text());register=json.loads((HERE/'source-register.json').read_text())
    raw=json.loads((HERE/'reference-raw.json').read_text());comparison=json.loads((HERE/'comparison.json').read_text())
    assert pin(HERE/'protocol.json')==register['protocol']
    assert all(json.loads((HERE/(mode+'-execution.json')).read_text())['native_exit_code']==0 for mode in ('generate','verify'))
    limits=protocol['frozen_S1_point_mass_contract']['convergence_absolute']
    maxima={k:0.0 for k in limits if k!='zero_residual_m'}
    for normal,strict,record in zip(raw['normal']['cases'],raw['strict']['cases'],comparison['per_case_channel_residuals'],strict=True):
        assert normal['name']==strict['name']==record['name']
        for channel in maxima:
            signed=normal[channel]-strict[channel];absolute=abs(signed)
            assert signed==record['channels'][channel]['signed_normal_minus_strict']
            assert absolute==record['channels'][channel]['absolute_difference']
            assert absolute<=limits[channel]
            maxima[channel]=max(maxima[channel],absolute)
    assert maxima==comparison['maximum_absolute_channel_differences']
    diagnostics={}
    for mode in ('normal','strict'):
        value=raw[mode];assert len(value['cases'])==21 and abs(value['zero_residual_m'])<=limits['zero_residual_m']
        traces=[trial['integration'] for trial in value['zero_root_trials']]+[row['integration'] for row in value['cases']]
        rows=[row for trace in traces for segment in trace['segments'] for row in segment['accepted_mesh']]
        events=[event for trace in traces for segment in trace['segments'] for event in segment['events']]
        assert all(trace['status']=='RANGE_REACHED' for trace in traces)
        assert all(row['monotonic_domain_speed_margin_mps']>0 and row['air_mach_rate_per_s']<0 and row['conservative_speed_rate_upper_bound_mps2']<0 for row in rows)
        assert all(math.isfinite(number) for row in rows for number in [row['time_s'],*row['state'],row['air_mach'],row['air_mach_rate_per_s']])
        for trace in traces:
            segments=trace['segments']
            assert all(segment['success'] for segment in segments)
            for previous,current in zip(segments,segments[1:]):
                assert current['active_lower_node_index']==previous['active_lower_node_index']-1
                assert current['start_time_s']==previous['events'][0]['time_s']
                assert current['accepted_mesh'][0]['state']==previous['events'][0]['state']
        diagnostics[mode]={'live_cases':len(value['cases']),'zero_root_trials':len(value['zero_root_trials']),
            'segments_including_zero_trials':sum(len(trace['segments']) for trace in traces),'accepted_mesh_rows_including_shared_segment_endpoints':len(rows),
            'nfev_including_zero_trials':sum(segment['nfev'] for trace in traces for segment in trace['segments']),
            'minimum_monotonic_speed_margin_mps':min(row['monotonic_domain_speed_margin_mps'] for row in rows),
            'maximum_actual_mach_rate_per_s':max(row['air_mach_rate_per_s'] for row in rows),
            'maximum_conservative_speed_rate_upper_bound_mps2':max(row['conservative_speed_rate_upper_bound_mps2'] for row in rows),
            'max_abs_range_event_root_residual_m':max(abs(event['root_residual']) for event in events if event['name']=='downrange'),
            'max_abs_mach_event_root_residual':max(abs(event['root_residual']) for event in events if event['name']=='Mach_knot')}
    new('artifact-checks.json',{'checked_utc':datetime.now(timezone.utc).isoformat(),'status':'PASS','scope':'Existing JSON binary64 residual arithmetic, event/index/state continuity and finite mesh/domain checks only; no new integration',
        'case_channel_cells':147,'maxima_recomputed':maxima,'diagnostics':diagnostics})
    mismatches=[r['path'] for r in register['current_records']+register['protected_old_packet_records'] if pin(ROOT/r['path'])['sha256']!=r['sha256']]
    a05=json.loads((HERE.parent/'a05-buzzer-repair-v1/review-manifest.json').read_text())
    a05_live_match=all(pin(ROOT/r['path'])['sha256']==r['sha256'] for r in a05['current_owned_source_records'])
    prefix=HERE.relative_to(ROOT).as_posix()+'/'
    def filtered(raw_status):return [line for line in raw_status.decode().splitlines() if prefix not in line]
    preservation={'checked_utc':datetime.now(timezone.utc).isoformat(),'current_records':len(register['current_records']),
        'protected_old_records':len(register['protected_old_packet_records']),'mismatches':mismatches,'A05_current_source_pins_unchanged':a05_live_match,
        'head_unchanged':git('rev-parse','HEAD').decode().strip()==register['head'],
        'status_unchanged_excluding_exact_new_leaf':filtered(git('status','--porcelain=v1','--untracked-files=all'))==filtered((HERE/'baseline-status.txt').read_bytes()),
        'raw_index_before':register['raw_index'],'raw_index_after':pin(ROOT/'.git/index'),
        'qualification':'Scoped current numerical inputs, old S1/A05 packets and held views only; no global source/physical certification or U06 historical index inference.'}
    preservation['status']='PASS' if not mismatches and a05_live_match and preservation['head_unchanged'] and preservation['status_unchanged_excluding_exact_new_leaf'] else 'FAIL'
    new('preservation.json',preservation)
    import yaml
    report=HERE/'report.md';front=yaml.safe_load(report.read_text().split('---',2)[1])
    new('index.md',('# Wez Wind Reference Convergence V2\n\n## '+front['type']+'\n\n* ['+front['title']+'](report.md) - '+front['description']+'\n').encode())
    errors=[]
    for path in HERE.iterdir():
        if not path.is_file():continue
        content=path.read_bytes()
        try:text=content.decode('utf-8')
        except UnicodeDecodeError:errors.append(path.name+': invalid UTF8');continue
        if content.startswith(b'\xef\xbb\xbf'):errors.append(path.name+': BOM')
        if path.suffix=='.json':json.loads(text)
        if path.suffix=='.md':
            if path.name!='index.md':
                assert text.startswith('---\n');doc=yaml.safe_load(text.split('---',2)[1]);assert all(key in doc for key in ('type','title','description','tags','status'))
            for link in re.findall(r'\]\(([^)]+)\)',text):
                if '://' not in link and not link.startswith('#') and not (path.parent/link.split('#')[0]).exists():errors.append(path.name+': missing '+link)
    new('local-validation.json',{'checked_utc':datetime.now(timezone.utc).isoformat(),'status':'PASS' if not errors else 'FAIL','errors':errors,
        'scope':'New-leaf UTF8/noBOM/JSON/frontmatter/links/explicit deterministic index only; distinct checker, no old S1 or ordinary broad gate call',
        'preservation':preservation['status'],'artifact_checks':'PASS'})
    manifest={'schema':'ballisticspec.s1.precision-review.v2','frozen_utc':datetime.now(timezone.utc).isoformat(),
        'status':'NUMERICAL_CONVERGENCE_PASS_PENDING_HIGH_READINESS_REVIEW','execution_attempts':'One generation pair, one exact reproduction process; no tuning',
        'records':[{'path':path.relative_to(ROOT).as_posix(),**pin(path)} for path in sorted(HERE.iterdir()) if path.is_file()],
        'limits':'No app/native/field correctness; required fresh-context HIGH remains open; old S1 failure and old checker STOPPED3 unchanged',
        'self_hash_policy':'Manifest and digest sidecar excluded; sidecar hashes complete manifest bytes.'}
    new('review-manifest.json',manifest);digest=pin(HERE/'review-manifest.json')['sha256']
    new('review-manifest.sha256',(digest+'  review-manifest.json\n').encode())
    print(json.dumps({'manifest_sha256':digest,'records':len(manifest['records']),'preservation':preservation['status'],'local_errors':errors,'diagnostics':diagnostics}))

if __name__=='__main__':main()
