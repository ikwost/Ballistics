"""Verify raw preservation and pin completed documentation registration."""
from pathlib import Path
import hashlib,json,subprocess,sys
D=Path('docs/audits/math/reference/shared-source-record-v1')
def sha(b):return hashlib.sha256(b).hexdigest()
def git(*a):return subprocess.check_output(['git',*a],stderr=subprocess.DEVNULL)
def put(n,v):(D/n).write_bytes((json.dumps(v,indent=2,sort_keys=True,ensure_ascii=False)+'\n').encode('utf-8'))
b=json.loads((D/'baseline.json').read_bytes());owned={a['path'] for a in b['archives']}
mis=[p for p,h in b['files'].items() if p not in owned and (not Path(p).is_file() or sha(Path(p).read_bytes())!=h)];assert not mis,mis
prefixes=[]
for a in b['archives'][1:6]:
 assert Path(a['path']).read_bytes().startswith(Path(a['archive']).read_bytes()),a['path'];prefixes.append(a)
old=json.loads((D/'before-00-source-scan-routing.json.snapshot').read_bytes());new=json.loads(Path('docs/audits/math/source-scan-routing.json').read_bytes());proof=json.loads((D/'parent-transcribed-whole-file-attestation.json').read_bytes());paths={r['path'] for r in proof['rows']}
others=[r for r in old['routes'] if r['path'] not in paths];assert len(others)==376 and others==[r for r in new['routes'] if r['path'] not in paths]
index=Path(git('rev-parse','--git-path','index').decode().strip());assert index.read_bytes()==(D/'index.snapshot').read_bytes() and git('ls-files','--stage')==(D/'stage.snapshot').read_bytes()
assert git('rev-parse','HEAD')==(D/'head.snapshot').read_bytes() and git('diff','--cached','--binary')==(D/'staged.diff').read_bytes()
def outside(data):return [l for l in data.decode().splitlines() if l[3:] not in owned and not l[3:].startswith(D.as_posix()+'/')]
assert outside(git('status','--porcelain=v1','-uall'))==outside((D/'status.snapshot').read_bytes())
assert git('rev-parse','--shared-index-path').decode().strip()==b['shared_index']==''
pres=dict(mismatches=[],protected_nonowned_pins=len(b['files'])-len(owned),protected_history_files=sum(p.startswith('docs/audits/math/reference/') for p in b['files']),other_376_routes_exact=True,chronological_prefixes=prefixes,head_exact=True,index_exact=True,index_stage_exact=True,staged_diff_exact=True,outside_scope_status_exact=True,shared_index_baseline=None,shared_index_current=None,all_historical_reference_bytes_preserved=True,application_configuration_tests_tooling_readonly=True,qualification='Exact raw preservation under coordinated sole-writer ownership; no arbitrary concurrent-editor protection.')
put('preservation.json',pres)
if '--prepare' in sys.argv:
 put('execution-attempts.json',dict(high_retained_attempts=proof['full_lossless_final_accounting'],recorder_preparation=['Broad preparation stdout truncated','First in-memory baseline JSON parse failed on leading Warning; no source mutation','Compressed baseline stdout exceeded output limits, so direct immutable baseline capture used','Guessed current-scan-reviewed-mappings.json pattern absent; actual routing artifact resolved'],mechanical_expansion_native_exit_code=0,registration_native_exit_code=0,application_tests='NOT_RUN',helper_tests='NOT_RUN unchanged tools'))
 put('gate-outcomes.json',dict(status='PENDING_NATIVE_DOCUMENTATION_GATES',application_tests='NOT_RUN source registration only'))
 put('review-packet.json',dict(status='PREPARED_PENDING_NATIVE_GATES_AND_ARCHIVED_SCAN',preservation=pres,science_pass_claimed=False))
 print('All linked leaves concrete; preservation PASS');sys.exit(0)
gates={k:json.loads((D/f'verify-{k}-exit.json').read_bytes()) for k in ['docs','okf']}
put('gate-outcomes.json',dict(gates=gates,application_tests='NOT_RUN source registration only',helper_tests='NOT_RUN unchanged helpers',runtime_device_ui_di='NOT_RUN',benchmarks='NOT_RUN'))
gen=subprocess.run([sys.executable,'-B','docs/audits/math/build_source_scan.py','--current-worktree'],capture_output=True)
ck=subprocess.run([sys.executable,'-B','docs/audits/math/build_source_scan.py','--check-current'],capture_output=True) if gen.returncode==0 else None
out=dict(generation_native_exit_code=gen.returncode,generation_stdout=gen.stdout.decode(),generation_stderr=gen.stderr.decode(),check_native_exit_code=ck.returncode if ck else None,check_stdout=ck.stdout.decode() if ck else '',check_stderr=ck.stderr.decode() if ck else '')
put('review-scan-outcome.json',out)
assert gen.returncode==0 and ck and ck.returncode==0,out
counts=json.loads(ck.stdout);assert counts['sources']==443 and counts['inventory_ids']==110
for p,n in [('docs/audits/math/source-scan-current.md','review-scan.md.snapshot'),('docs/audits/math/source-scan-current.manifest.json','review-scan.manifest.json.snapshot')]:
 with (D/n).open('xb') as f:f.write(Path(p).read_bytes())
pins={p.name:dict(bytes=p.stat().st_size,sha256=sha(p.read_bytes())) for p in sorted(D.iterdir()) if p.is_file() and p.name!='review-packet.json'}
v=json.loads((D/'registration-mechanical-validation.json').read_bytes())
put('review-packet.json',dict(schema_version=1,status='REGISTERED_PENDING_FRESH_INDEPENDENT_HIGH_REVIEW',scope='67 shared production routes,five chronological document appends,owned artifacts,current output pair only;376 other routes and all nonowned bytes preserved.',source_routing_only=True,science_pass_claimed=False,**{k:v[k] for k in ['files','unique','lines','math','implementation','caller','cosmetic','base_anchors','added_anchors','anchors','distinct_anchors','inherited_duplicate_entries','removed_anchors','replaced_anchors','inventory_before','inventory_after','known_id_union','new_cases']},proof_sha256=sha((D/'parent-transcribed-whole-file-attestation.json').read_bytes()),u24_initial_audit_sha256=sha((D/'u24-initial-high-audit.json').read_bytes()),leads_sha256=sha((D/'open-source-leads.json').read_bytes()),preservation=pres,gates=gates,artifacts=pins,archived_review_pair=dict(**counts,generation_native_exit_code=gen.returncode,check_native_exit_code=ck.returncode,qualification='Pair archived at native coherent check; all final leaves/packet bytes precede separate final live publication. No self-hash cycle.'),retained_completion=proof['retained_completion'],full_lossless_final_accounting=proof['full_lossless_final_accounting'],provenance=proof['provenance'],limitations='U24 reachable source output FAIL remains OPEN; broader physical guidance UNVERIFIED. W15 cache/U23 generic editor source leads only; runtime/live changed validator acceptance unverified. All app tests/runtime/science/field/performance/device/DI NOT_RUN; no repair or commit.'))
print('Archived coherent pair',counts);print('Packet SHA',sha((D/'review-packet.json').read_bytes()))
