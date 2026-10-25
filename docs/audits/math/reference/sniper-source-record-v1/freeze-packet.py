"""Preserve protected state, freeze native gates and a separate archived review pair."""
from pathlib import Path
import hashlib,json,subprocess,sys
D=Path('docs/audits/math/reference/sniper-source-record-v1')
def sha(b): return hashlib.sha256(b).hexdigest()
def git(*args): return subprocess.check_output(['git',*args])
def dump(v): return (json.dumps(v,indent=2,sort_keys=True,ensure_ascii=False)+'\n').encode('utf-8')
def put(name,v): (D/name).write_bytes(dump(v))
b=json.loads((D/'baseline.json').read_bytes()); owned={a['path'] for a in b['archives']}; mismatches=[]
for p,h in b['files'].items():
    if p not in owned and (not Path(p).is_file() or sha(Path(p).read_bytes())!=h): mismatches.append(p)
prefixes=[]
for a in b['archives'][1:6]:
    assert Path(a['path']).read_bytes().startswith(Path(a['archive']).read_bytes()),a['path']; prefixes.append(a)
old=json.loads((D/'before-00-source-scan-routing.json.snapshot').read_bytes()); new=json.loads(Path('docs/audits/math/source-scan-routing.json').read_bytes())
proof=json.loads((D/'parent-transcribed-whole-file-attestation.json').read_bytes()); paths={r['path'] for r in proof['rows']}
otherold=[r for r in old['routes'] if r['path'] not in paths]; othernew=[r for r in new['routes'] if r['path'] not in paths]
assert len(otherold)==406 and otherold==othernew and not mismatches,mismatches
index=Path(git('rev-parse','--git-path','index').decode().strip())
assert index.read_bytes()==(D/'index.snapshot').read_bytes() and git('ls-files','--stage')==(D/'stage.snapshot').read_bytes()
assert git('rev-parse','HEAD')==(D/'head.snapshot').read_bytes() and git('diff','--cached','--binary')==(D/'staged.diff').read_bytes()
def outside(data): return [line for line in data.decode().splitlines() if line[3:] not in owned and not line[3:].startswith(D.as_posix()+'/')]
assert outside(git('status','--porcelain=v1','-uall'))==outside((D/'status.snapshot').read_bytes())
shared=git('rev-parse','--shared-index-path').decode().strip(); assert not shared
historical=[p for p in b['files'] if p.startswith('docs/audits/math/reference/')]
pres=dict(mismatches=mismatches,baseline_nonowned_pins=len(b['files'])-len(owned),protected_history_files=len(historical),other_406_routes_exact=True,chronological_prefixes=prefixes,head_exact=True,index_exact=True,index_stage_exact=True,staged_diff_exact=True,outside_scope_status_exact=True,shared_index_baseline=None,shared_index_current=None,all_historical_reference_bytes_preserved=True,application_configuration_tests_tooling_readonly=True,preservation_qualification='All preexisting nonowned raw byte hashes/outside status exact; inherited application/test/config/helper/history edits preserved. Optimistic sole-writer protection, not arbitrary concurrent mutation protection.')
put('preservation.json',pres)
if '--prepare' in sys.argv:
    put('gate-outcomes.json',dict(status='PENDING_NATIVE_GATES',initial_docs_failure=dict(native_exit_code=1,reason='Five linked final artifact paths did not yet exist; create concrete artifacts then rerun, retained output/exit in attempt1 leaves.'),application_tests='NOT_RUN source registration only'))
    put('review-packet.json',dict(status='PREPARED_PENDING_GATES_AND_ARCHIVED_SCAN',preservation=pres,source_routing_only=True,science_pass_claimed=False))
    print('Protected state PASS; review packet/gate/preservation paths now concrete'); sys.exit(0)
gates={name:json.loads((D/f'verify-{name}-exit.json').read_bytes()) for name in ['docs','okf']}; assert all(v['native_exit_code']==0 for v in gates.values())
put('gate-outcomes.json',dict(gates=gates,initial_docs_attempt=dict(native_exit_code=1,output='verify-docs-attempt1-output.snapshot',exit='verify-docs-attempt1-exit.json',resolution='Linked concrete final artifacts created; subsequent native docs check passed.'),application_tests='NOT_RUN unchanged application/test/config',benchmarks='NOT_RUN source recording only',tool_tests='NOT_RUN unchanged helper/tool behavior',runtime_device_ui_di='NOT_RUN no emulator/ADB/ARTEMIS'))
result=subprocess.run([sys.executable,'-B','docs/audits/math/build_source_scan.py','--current-worktree'],capture_output=True)
assert result.returncode==0,result.stderr.decode()
check=subprocess.run([sys.executable,'-B','docs/audits/math/build_source_scan.py','--check-current'],capture_output=True)
assert check.returncode==0,check.stderr.decode()
counts=json.loads(check.stdout); assert counts==dict(sources=443,inventory_ids=109,MAPPED=191,REVIEW=117,EXCLUDED=135),counts
for source,name in [('docs/audits/math/source-scan-current.md','review-scan.md.snapshot'),('docs/audits/math/source-scan-current.manifest.json','review-scan.manifest.json.snapshot')]:
    with (D/name).open('xb') as f: f.write(Path(source).read_bytes())
put('review-scan-outcome.json',dict(generation_native_exit_code=result.returncode,check_native_exit_code=check.returncode,counts=counts,generation_stdout=result.stdout.decode(),generation_stderr=result.stderr.decode(),check_stdout=check.stdout.decode(),check_stderr=check.stderr.decode()))
pins={p.name:dict(bytes=p.stat().st_size,sha256=sha(p.read_bytes())) for p in sorted(D.iterdir()) if p.is_file() and p.name!='review-packet.json'}
put('review-packet.json',dict(schema_version=1,status='REGISTERED_PENDING_FRESH_INDEPENDENT_HIGH_REVIEW',scope='Only37 sniper routes,W24 new case,five chronological document appends,owned recording artifacts and current output pair.406 other routes/all nonowned bytes preserved.',source_routing_only=True,science_pass_claimed=False,reviewed_rows=37,reviewed_lines=9073,math=32,implementation=22,caller=10,explicit_nonmath=5,base_anchors=175,added_anchors=21,anchors=196,removed_anchors=0,replaced_anchors=0,inventory_count=109,new_cases=['W24'],reserved_untouched='U24',reviewed_ids=json.loads((D/'registration-mechanical-validation.json').read_bytes())['known_id_union'],proof_sha256=sha((D/'parent-transcribed-whole-file-attestation.json').read_bytes()),w24_initial_audit_sha256=sha((D/'w24-initial-high-audit.json').read_bytes()),preservation=pres,gates=gates,artifacts=pins,archived_review_pair=dict(**counts,generation_native_exit_code=0,check_native_exit_code=0,qualification='Exact archived pair current at native check; new packet/status leaves expire live freshness. Final live publication/check follows all filenames and final packet bytes without self-hash cycle.'),open_source_leads=json.loads((D/'open-source-leads.json').read_bytes())['leads'],retained_completion=proof['retained_completion'],failure_chronology=proof['failure_chronology'],reason_only_clarifications=proof['reason_only_clarifications'],provenance=proof['provenance'],limitations='Completed source routing and mechanical documentation recording only. W24 bounded tick semantics does not certify elapsed time. All prior REDs/STOPPED histories,later bounded repairs,science/performance/hardware limits preserved. No runtime reproduction,app test,benchmark,UI/device/DI/ARTEMIS,source repair or commit.'))
print('Frozen review packet',sha((D/'review-packet.json').read_bytes())); print('Preservation PASS; archived pair',counts)
