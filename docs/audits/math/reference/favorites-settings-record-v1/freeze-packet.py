"""Freeze registration gates, preservation and distinct archived review pair."""
from pathlib import Path
import hashlib,json,subprocess,sys
D=Path('docs/audits/math/reference/favorites-settings-record-v1')
def sha(b): return hashlib.sha256(b).hexdigest()
def git(*args): return subprocess.check_output(['git',*args])
def dump(v): return (json.dumps(v,indent=2,sort_keys=True,ensure_ascii=False)+'\n').encode()
def put(name,v): (D/name).write_bytes(dump(v))
b=json.loads((D/'baseline.json').read_bytes())
owned={a['path'] for a in b['archives']}; mismatches=[]
for p,h in b['files'].items():
    if p not in owned and (not Path(p).is_file() or sha(Path(p).read_bytes())!=h): mismatches.append(p)
prefixes=[]
for a in b['archives'][1:6]:
    assert Path(a['path']).read_bytes().startswith(Path(a['archive']).read_bytes()); prefixes.append(a)
old=json.loads((D/'before-00-source-scan-routing.json.snapshot').read_bytes()); new=json.loads(Path('docs/audits/math/source-scan-routing.json').read_bytes())
proof=json.loads((D/'parent-transcribed-whole-file-attestation.json').read_bytes()); paths={r['path'] for r in proof['rows']}
otherold=[r for r in old['routes'] if r['path'] not in paths]; othernew=[r for r in new['routes'] if r['path'] not in paths]
assert len(otherold)==407 and otherold==othernew and not mismatches
index=Path(git('rev-parse','--git-path','index').decode().strip())
assert index.read_bytes()==(D/'index.snapshot').read_bytes() and git('ls-files','--stage')==(D/'stage.snapshot').read_bytes()
assert git('rev-parse','HEAD')==(D/'head.snapshot').read_bytes() and git('diff','--cached','--binary')==(D/'staged.diff').read_bytes()
def outside(data): return [line for line in data.decode().splitlines() if line[3:] not in owned and not line[3:].startswith(D.as_posix()+'/')]
assert outside(git('status','--porcelain=v1','-uall'))==outside((D/'status.snapshot').read_bytes())
shared=git('rev-parse','--shared-index-path').decode().strip()
assert not shared,'Unexpected shared index requires baseline comparison'
pres=dict(mismatches=mismatches,baseline_nonowned_pins=len(b['files'])-len(owned),other_407_routes_exact=True,chronological_prefixes=prefixes,head_exact=True,index_exact=True,index_stage_exact=True,staged_diff_exact=True,outside_scope_status_exact=True,shared_index_baseline=None,shared_index_current=None,all_historical_reference_bytes_preserved=True,application_configuration_tests_tooling_readonly=True,preservation_qualification='All preexisting nonowned raw file hashes and outside-scope status exact; source/test/config/history bytes and inherited edits preserved. Optimistic coordinated sole-writer check, not arbitrary concurrency protection.')
put('preservation.json',pres)
gates={name:json.loads((D/f'verify-{name}-exit.json').read_bytes()) for name in ['docs','okf']}; assert all(v['native_exit_code']==0 for v in gates.values())
put('gate-outcomes.json',dict(gates=gates,application_tests='NOT_RUN unchanged source/test/config',benchmarks='NOT_RUN source registration only',tool_tests='NOT_RUN unchanged tool/helper behavior',runtime_device_ui_di='NOT_RUN no emulator/ADB/ARTEMIS'))
result=subprocess.run([sys.executable,'-B','docs/audits/math/build_source_scan.py','--current-worktree'],capture_output=True)
assert result.returncode==0,result.stderr.decode()
check=subprocess.run([sys.executable,'-B','docs/audits/math/build_source_scan.py','--check-current'],capture_output=True)
assert check.returncode==0,check.stderr.decode()
counts=json.loads(check.stdout); assert counts==dict(sources=443,inventory_ids=108,MAPPED=159,REVIEW=154,EXCLUDED=130)
for source,name in [('docs/audits/math/source-scan-current.md','review-scan.md.snapshot'),('docs/audits/math/source-scan-current.manifest.json','review-scan.manifest.json.snapshot')]:
    with (D/name).open('xb') as f: f.write(Path(source).read_bytes())
put('review-scan-outcome.json',dict(generation_native_exit_code=result.returncode,check_native_exit_code=check.returncode,counts=counts))
pins={p.name:dict(bytes=p.stat().st_size,sha256=sha(p.read_bytes())) for p in sorted(D.iterdir()) if p.is_file() and p.name!='review-packet.json'}
put('review-packet.json',dict(schema_version=1,status='REGISTERED_PENDING_FRESH_INDEPENDENT_HIGH_REVIEW',scope='Only36 favorites/settings routes, five chronological document appends, new recording artifacts and generated current pair. Other407 routes and application/configuration/tests/tooling/settings contract/other docs remain immutable.',source_routing_only=True,science_pass_claimed=False,reviewed_rows=36,reviewed_lines=5938,math=22,explicit_nonmath=14,anchors=249,inventory_count=108,new_cases=[],reviewed_ids=json.loads((D/'registration-mechanical-validation.json').read_bytes())['known_id_union'],proof_sha256=sha((D/'parent-transcribed-whole-file-attestation.json').read_bytes()),preservation=pres,gates=gates,artifacts=pins,archived_review_pair=dict(**counts,generation_native_exit_code=0,check_native_exit_code=0,qualification='Exact archived review pair was current at native check; later packet/status bytes intentionally expire live freshness. Final live pair regenerated and checked separately after all names exist.'),open_source_leads=json.loads((D/'open-source-leads.json').read_bytes())['leads'],original_completion=proof['original_completion'],provenance=proof['provenance'],limitations='Completed source audit and mechanical source registration only. No scientific PASS, runtime reproduction, app test, numerical benchmark, UI/device/DI/ARTEMIS or repair; historical physical/live-context/partial-write limits remain unchanged.'))
print('Frozen review packet',sha((D/'review-packet.json').read_bytes()))
print('Preservation PASS; archived pair',counts)
