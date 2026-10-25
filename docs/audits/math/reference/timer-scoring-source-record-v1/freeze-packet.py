"""Check protection and archive a coherent scan; final live publication is separate."""
from pathlib import Path
import hashlib,json,subprocess,sys
D=Path('docs/audits/math/reference/timer-scoring-source-record-v1')
def sha(b):return hashlib.sha256(b).hexdigest()
def git(*a):return subprocess.check_output(['git',*a])
def put(n,v):(D/n).write_bytes((json.dumps(v,indent=2,sort_keys=True,ensure_ascii=False)+'\n').encode('utf-8'))
b=json.loads((D/'baseline.json').read_bytes());owned={a['path'] for a in b['archives']}
mis=[p for p,h in b['files'].items() if p not in owned and (not Path(p).is_file() or sha(Path(p).read_bytes())!=h)]
assert not mis,mis
prefixes=[]
for a in b['archives'][1:7]:
    assert Path(a['path']).read_bytes().startswith(Path(a['archive']).read_bytes()),a['path'];prefixes.append(a)
old=json.loads((D/'before-00-source-scan-routing.json.snapshot').read_bytes());new=json.loads(Path('docs/audits/math/source-scan-routing.json').read_bytes())
proof=json.loads((D/'parent-transcribed-whole-file-attestation.json').read_bytes());paths={r['path'] for r in proof['rows']}
others=[r for r in old['routes'] if r['path'] not in paths]
assert len(others)==403 and others==[r for r in new['routes'] if r['path'] not in paths]
index=Path(git('rev-parse','--git-path','index').decode().strip())
assert index.read_bytes()==(D/'index.snapshot').read_bytes() and git('ls-files','--stage')==(D/'stage.snapshot').read_bytes()
assert git('rev-parse','HEAD')==(D/'head.snapshot').read_bytes() and git('diff','--cached','--binary')==(D/'staged.diff').read_bytes()
def outside(data):return [l for l in data.decode().splitlines() if l[3:] not in owned and not l[3:].startswith(D.as_posix()+'/')]
assert outside(git('status','--porcelain=v1','-uall'))==outside((D/'status.snapshot').read_bytes())
assert git('rev-parse','--shared-index-path').decode().strip()==b['shared_index']==''
pres=dict(mismatches=[],protected_nonowned_pins=len(b['files'])-len(owned),protected_history_files=sum(p.startswith('docs/audits/math/reference/') for p in b['files']),other_403_routes_exact=True,chronological_prefixes=prefixes,head_exact=True,index_exact=True,index_stage_exact=True,staged_diff_exact=True,outside_scope_status_exact=True,shared_index_baseline=None,shared_index_current=None,all_historical_reference_bytes_preserved=True,application_configuration_tests_tooling_readonly=True,qualification='Exact raw byte protection under coordinated sole-writer ownership; not arbitrary concurrent-editor protection.')
put('preservation.json',pres)
if '--prepare' in sys.argv:
    put('gate-outcomes.json',dict(status='PENDING_NATIVE_GATES',application_tests='NOT_RUN unchanged source'))
    put('review-packet.json',dict(status='PREPARED_PENDING_NATIVE_GATES_AND_ARCHIVED_SCAN',preservation=pres,science_pass_claimed=False))
    print('All document-linked artifact paths concrete; protected baseline PASS');sys.exit(0)
gates={k:json.loads((D/f'verify-{k}-exit.json').read_bytes()) for k in ['docs','okf']}
assert all(v['native_exit_code']==0 for v in gates.values())
put('gate-outcomes.json',dict(gates=gates,application_tests='NOT_RUN source registration only',tool_tests='NOT_RUN unchanged helpers/tool behavior',runtime_device_ui_di='NOT_RUN no emulator/ADB/ARTEMIS',benchmarks='NOT_RUN source registration only'))
gen=subprocess.run([sys.executable,'-B','docs/audits/math/build_source_scan.py','--current-worktree'],capture_output=True)
assert gen.returncode==0,gen.stderr.decode()
ck=subprocess.run([sys.executable,'-B','docs/audits/math/build_source_scan.py','--check-current'],capture_output=True)
assert ck.returncode==0,ck.stderr.decode()
counts=json.loads(ck.stdout);assert counts['sources']==443 and counts['inventory_ids']==109
for p,n in [('docs/audits/math/source-scan-current.md','review-scan.md.snapshot'),('docs/audits/math/source-scan-current.manifest.json','review-scan.manifest.json.snapshot')]:
    with (D/n).open('xb') as out:out.write(Path(p).read_bytes())
put('review-scan-outcome.json',dict(generation_native_exit_code=gen.returncode,check_native_exit_code=ck.returncode,counts=counts,generation_stdout=gen.stdout.decode(),generation_stderr=gen.stderr.decode(),check_stdout=ck.stdout.decode(),check_stderr=ck.stderr.decode()))
pins={p.name:dict(bytes=p.stat().st_size,sha256=sha(p.read_bytes())) for p in sorted(D.iterdir()) if p.is_file() and p.name!='review-packet.json'}
validation=json.loads((D/'registration-mechanical-validation.json').read_bytes())
put('review-packet.json',dict(schema_version=1,status='REGISTERED_PENDING_FRESH_INDEPENDENT_HIGH_REVIEW',scope='Only40 timer/scoring routes,six chronological docs appends,owned artifacts,current output pair.403 other routes and all nonowned bytes preserved.',source_routing_only=True,science_pass_claimed=False,reviewed_rows=40,reviewed_lines=6746,math=37,implementation=18,caller=19,explicit_nonmath=3,base_anchors=207,added_anchors=37,anchors=244,removed_anchors=0,replaced_anchors=0,inventory_count=109,new_cases=[],reserved_untouched='U24',w24_preserved=True,reviewed_ids=validation['known_id_union'],proof_sha256=sha((D/'parent-transcribed-whole-file-attestation.json').read_bytes()),case_reviews_sha256=sha((D/'case-initial-reviews.json').read_bytes()),lead_sha256=sha((D/'open-source-leads.json').read_bytes()),preservation=pres,gates=gates,artifacts=pins,archived_review_pair=dict(**counts,generation_native_exit_code=0,check_native_exit_code=0,qualification='Exact pair archived at native coherent check. New packet/status leaves expire live freshness; final live publication follows all final leaves/bytes, no self-hash cycle.'),retained_completion=proof['retained_completion'],full_lossless_final_accounting=proof['full_lossless_final_accounting'],provenance=proof['provenance'],limitations='Source routing only; H01 share existing OPEN display limit, A06 NOT_DEFECT_MODULAR_SUBTRACTION, A04 KNOWN_FAIL STOPPED3/inactive, protected A08 historical84+stable30 and exact precheck remain independent. All app runtime/tests/science/performance/hardware/device/DI NOT_RUN; no repair/commit.'))
print('Archived coherent pair',counts);print('Review packet SHA',sha((D/'review-packet.json').read_bytes()))
