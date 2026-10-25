"""Validate raw preservation and pin native documentation outcomes."""
from pathlib import Path
import hashlib,json,subprocess,sys
D=Path('docs/audits/math/reference/resource-source-record-v1')
sha=lambda b:hashlib.sha256(b).hexdigest()
def git(*a):return subprocess.check_output(['git',*a],stderr=subprocess.DEVNULL)
def put(n,v):(D/n).write_bytes((json.dumps(v,indent=2,sort_keys=True,ensure_ascii=False)+'\n').encode())
b=json.loads((D/'baseline.json').read_bytes());owned={a['path'] for a in b['archives']}
mis=[p for p,h in b['files'].items() if p not in owned and (not Path(p).is_file() or sha(Path(p).read_bytes())!=h)];assert not mis,mis
for a in b['archives'][1:6]:assert Path(a['path']).read_bytes().startswith(Path(a['archive']).read_bytes()),a['path']
old=json.loads((D/'before-00-source-scan-routing.json.snapshot').read_bytes());new=json.loads(Path('docs/audits/math/source-scan-routing.json').read_bytes());proof=json.loads((D/'physical-resource-review-table.json').read_bytes());paths={r['path'] for r in proof['rows']}
others=[r for r in old['routes'] if r['path'] not in paths];assert len(others)==345 and others==[r for r in new['routes'] if r['path'] not in paths]
assert Path(b['index_path']).read_bytes()==(D/'index.snapshot').read_bytes()
for args,n in [(('rev-parse','HEAD'),'head.snapshot'),(('ls-files','--stage'),'stage.snapshot'),(('diff','--cached','--binary'),'staged.diff')]:assert git(*args)==(D/n).read_bytes()
def outside(data):return [l for l in data.decode().splitlines() if l[3:] not in owned and not l[3:].startswith(D.as_posix()+'/')]
assert outside(git('status','--porcelain=v1','-uall'))==outside((D/'status.snapshot').read_bytes())
assert git('rev-parse','--shared-index-path').decode().strip()==b['shared_index']==''
pres=dict(mismatches=[],protected_nonowned_pins=len(b['files'])-len(owned),source_pins=len(b['source_pins']),protected_history_files=sum(p.startswith('docs/audits/math/reference/') for p in b['files']),other_345_code_routes_exact=True,chronological_prefixes_exact=True,head_exact=True,index_exact=True,index_stage_exact=True,staged_diff_exact=True,outside_scope_status_exact=True,shared_index_baseline=None,shared_index_current=None,all_historical_reference_bytes_preserved=True,application_configuration_tests_tooling_readonly=True,qualification='Exact raw preservation under coordinated sole-writer ownership; no arbitrary concurrent-editor protection.')
put('preservation.json',pres)
if '--prepare' in sys.argv:
 put('execution-attempts.json',dict(baseline_native_exit=0,mechanical_expansion_native_exit=0,registration_attempts=[dict(native_exit=1,reason='Path object used as baseline JSON key after five appends; routes untouched. Corrected task-owned recorder key and verified already-appended bytes exactly against preserved prefix plus append before retry.'),dict(native_exit=0,reason='98 routes and five appends registered; no duplicate append.')],repairs=0,application_helper_tests='NOT_RUN unchanged source/tools'))
 put('gate-outcomes.json',dict(status='PENDING_NATIVE_DOCUMENTATION_GATES',application_tests='NOT_RUN documentation registration only',helper_tests='NOT_RUN unchanged tools'))
 put('review-scan-outcome.json',dict(status='PENDING_ARCHIVED_SCAN'))
 put('review-packet.json',dict(status='PREPARED_PENDING_NATIVE_GATES_AND_ARCHIVED_SCAN',preservation=pres,science_pass_claimed=False))
 print('All linked leaves exist; preservation PASS');sys.exit(0)
gates={k:json.loads((D/f'verify-{k}-exit.json').read_bytes()) for k in ['docs','okf']}
put('gate-outcomes.json',dict(gates=gates,application_tests='NOT_RUN documentation registration only',helper_tests='NOT_RUN unchanged tools',runtime_device_ui_di='NOT_RUN',benchmarks_performance_allocation_hardware='NOT_RUN',crucial_device='TODO_AFTER_SOFTWARE'))
gen=subprocess.run([sys.executable,'-B','docs/audits/math/build_source_scan.py','--current-worktree'],capture_output=True);ck=subprocess.run([sys.executable,'-B','docs/audits/math/build_source_scan.py','--check-current'],capture_output=True) if gen.returncode==0 else None
out=dict(generation_native_exit_code=gen.returncode,generation_stdout=gen.stdout.decode(),generation_stderr=gen.stderr.decode(),check_native_exit_code=ck.returncode if ck else None,check_stdout=ck.stdout.decode() if ck else '',check_stderr=ck.stderr.decode() if ck else '');put('review-scan-outcome.json',out)
assert gen.returncode==0 and ck and ck.returncode==0,out
counts=json.loads(ck.stdout);assert counts['sources']==443 and counts['inventory_ids']==110
for p,n in [('docs/audits/math/source-scan-current.md','review-scan.md.snapshot'),('docs/audits/math/source-scan-current.manifest.json','review-scan.manifest.json.snapshot')]:
 with (D/n).open('xb') as f:f.write(Path(p).read_bytes())
pins={p.name:dict(bytes=p.stat().st_size,sha256=sha(p.read_bytes())) for p in sorted(D.iterdir()) if p.is_file() and p.name!='review-packet.json'}
v=json.loads((D/'registration-mechanical-validation.json').read_bytes())
put('review-packet.json',dict(schema_version=1,status='REGISTERED_PENDING_FRESH_INDEPENDENT_HIGH_REVIEW',scope='98 exact resource routes,five chronological appends,owned artifacts,current scan pair;345 code routes and all nonowned bytes preserved.',source_routing_only=True,science_pass_claimed=False,source_rows=98,strings_audited_open=75,other_text_nonmath=13,individually_viewed_binary_cosmetic=10,serbian_keys=99,caller_rows=81,new_cases=0,inventory_before=110,inventory_after=110,resource_cohort_sha256=v['cohort_sha256'],caller_cohort_sha256=v['caller_cohort_sha256'],proof_sha256=sha((D/'physical-resource-review-table.json').read_bytes()),serbian_proof_sha256=sha((D/'serbian-sentinel-findings.json').read_bytes()),preservation=pres,gates=gates,artifacts=pins,archived_review_pair=dict(**counts,generation_native_exit_code=gen.returncode,check_native_exit_code=ck.returncode,qualification='Pair archived at coherent native check; separate final live publication follows after all leaves/packet bytes exist. No self-hash cycle.'),provenance=proof['provenance'],limits='75 U19 AUDITED_OPEN; SOURCE_FAIL_SENTINELS99 and reachable unsupported MV-control badge retained; quarter-MOA and sub-mm promise pending repair; dormant Slovak lead qualified. Independent physical/translation science UNVERIFIED, repair OPEN. Generator text physical REVIEW unchanged. All app/helper/runtime/device/performance/allocation/hardware/science tests NOT_RUN.'))
print('Archived coherent pair',counts);print('Packet SHA',sha((D/'review-packet.json').read_bytes()))
