import datetime, difflib, hashlib, json, pathlib, subprocess
root=pathlib.Path.cwd(); out=pathlib.Path(__file__).parent
def sha(raw): return hashlib.sha256(raw).hexdigest()
def put(name,raw):
    with (out/name).open('xb') as f: f.write(raw)
def dump(name,data): put(name,(json.dumps(data,indent=2)+'\n').encode())
prefix='feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/'
production=[prefix+'AddEditProfileViewModel.kt',prefix+'ProfileFormOperationOwnership.kt',prefix+'components/BallisticAmmunitionBallisticsSection.kt']
allowed=set(production[:2]); baseline=json.loads((out/'baseline.json').read_text())
deltas=[]
for row in baseline['files']:
    p=root/row['path']; current=sha(p.read_bytes()) if p.is_file() else None
    if current != row['sha256']: deltas.append(dict(path=row['path'],before_sha256=row['sha256'],after_sha256=current))
discovery={'docs/audits/math/reference/index.md'}
unexpected=[r for r in deltas if r['path'] not in allowed and r['path'] not in discovery]
assert not unexpected, unexpected
assert {r['path'] for r in deltas if r['path'] in allowed}==allowed
preserved=[]
for name,count in [('favorites-math-repair-v1',343),('favorites-math-repair-green-v1',95),('favorites-init-cleanup-red-v1',None)]:
    folder=root/'docs/audits/math/reference'/name
    packet_path=folder/('green-review-packet.json' if 'green' in name else 'red-review-packet.json')
    expected_packet={'favorites-math-repair-v1':'bdf67f68dae96c419d29b9060c1c40a1ac6b8c5b0dfd9ed584637150339be18d','favorites-math-repair-green-v1':'821854c7c796f7c76eaa4826a193ae89629f3f806c3209d156cc13eb93d46df2','favorites-init-cleanup-red-v1':'43d6a8fad3d9a2123633fd8c2d50369bed13138b643945b6948f3b52edf5351b'}[name]
    assert sha(packet_path.read_bytes())==expected_packet
    packet=json.loads(packet_path.read_text()); mismatches=[]; aliases=[]
    for row in packet['artifacts']:
        raw=(root/row['path']).read_bytes()
        if name=='favorites-math-repair-green-v1' and row['path'].endswith('/repair-report.md'):
            meta=json.loads((root/'docs/audits/math/reference/favorites-green-metadata-v1/metadata-view-manifest.json').read_text())
            view=meta['views'][0]; original=(root/view['rawSnapshotPath']).read_bytes(); prefix_bytes=(root/view['prefixPath']).read_bytes()
            assert sha(original)==row['sha256'] and raw==prefix_bytes+original
            aliases.append(dict(path=row['path'],raw_sha256=sha(original),live_sha256=sha(raw),resolution='favorites-green-metadata-v1/metadata-view-manifest.json'))
        elif sha(raw)!=row['sha256']: mismatches.append(row['path'])
    assert not mismatches,mismatches
    if count is not None: assert len(packet['artifacts'])==count
    preserved.append(dict(packet=str(packet_path.relative_to(root)).replace('\\','/'),sha256=sha(packet_path.read_bytes()),artifacts=len(packet['artifacts']),mismatches=mismatches,metadata_aliases=aliases))
oracles=json.loads((root/'docs/audits/math/reference/favorites-init-cleanup-red-v1/frozen-oracles.json').read_text())
assert sha((root/'docs/audits/math/reference/favorites-init-cleanup-red-v1/frozen-oracles.json').read_bytes())=='77e34d19a12378e1f42cdff5b8bbde7f2250ccbfd49c80de329cae18d8ec7ddf'
for row in oracles['tests']+oracles['unchanged_original_test_support']:
    assert sha((root/row['path']).read_bytes())==row['sha256'],row['path']
sources=[]; diff=[]
for p in production:
    raw=(root/p).read_bytes(); name=pathlib.Path(p).name; before=(out/(name+'.before.snapshot')).read_bytes()
    put(name+'.after.snapshot',raw)
    sources.append(dict(path=p,before_sha256=sha(before),sha256=sha(raw),snapshot=name+'.after.snapshot',review='Fresh HIGH whole-file branch review required',ids=['B13','B17','B21','U03','U04','U06','U11','U19','U20','U22','U23'] if name!='ProfileFormOperationOwnership.kt' else ['U06']))
    diff.extend(difflib.unified_diff(before.decode().splitlines(keepends=True),raw.decode().splitlines(keepends=True),fromfile='baseline/'+p,tofile='candidate/'+p))
put('repair-only.diff',''.join(diff).encode())
leaves=['readiness-2','cleanup-1','async-1','stability-1','presentation-1','viewmodel-1','snapshot-1','prepare-1','save-1','select-1','validate-1','calculator-1','nodebutton-1','dormancy-1','velocity-3','units-1']
results=[]; tests=[]
for leaf in leaves:
    result=json.loads((out/(leaf+'-outcome.json')).read_text()); results.append(result)
    expected_failures={'cleanup-1':1,'viewmodel-1':2}.get(leaf,0)
    assert result['native_exit']==(1 if expected_failures else 0)
    assert result['failures']==expected_failures and result['errors']==result['skipped']==0
    assert datetime.datetime.fromisoformat(result['timestamp'].replace('Z','+00:00'))>=datetime.datetime.fromisoformat(result['started_utc'].replace('Z','+00:00')),(leaf,'stale XML')
    name=result['class'].removesuffix('*').rstrip('.'); module=result['module'].strip(':').replace(':','/')
    matches=list((root/module/'src/test').rglob(name+'.kt')); assert len(matches)==1
    raw=matches[0].read_bytes(); put(name+'.source.snapshot',raw)
    tests.append(dict(path=matches[0].relative_to(root).as_posix(),sha256=sha(raw),snapshot=name+'.source.snapshot'))
fixture=root/'feature/favorites/impl/src/test/java/com/eli/ballisticspec/ui/favorites/ProfilePublicationFixture.kt'
put(fixture.name+'.source.snapshot',fixture.read_bytes())
assert results[0]['tests']==8 and results[1]['tests']==5
assert [c['name'] for c in results[1]['testcases'] if c['outcome']=='FAIL']==['alreadyStartedSuspendedDeletionCannotCompleteAfterBSelectsX']
assert sum(r['tests'] for r in results[2:5])==27
assert sum(r['tests'] for r in results[5:])==147
preservation=dict(baseline_files=len(baseline['files']),authorized_source_deltas=[r for r in deltas if r['path'] in allowed],discovery_index_deltas=[r for r in deltas if r['path'] in discovery],unexpected_baseline_changes=unexpected,historical_packets=preserved,frozen_oracles_and_original_test_support_unchanged=True,temperature_section_unchanged=sources[2]['sha256']==sources[2]['before_sha256'],pass_status=True)
dump('preservation.json',preservation)
put('final-status.snapshot',subprocess.check_output(['git','status','--porcelain=v1','-z']))
artifacts=[dict(path=p.relative_to(root).as_posix(),sha256=sha(p.read_bytes())) for p in sorted(out.iterdir()) if p.is_file()]
packet=dict(phase='Bounded readiness and before-delete remediation executed; full cleanup class remains FAIL1 at the unchanged already-started boundary; fresh HIGH review pending',production_sources=sources,test_sources=tests,fresh_results=results,fresh_total=sum(r['tests'] for r in results),fresh_pass=sum(r['tests']-r['failures'] for r in results),fresh_fail=sum(r['failures'] for r in results),regressions=27,compatibility=147,new_frozen_cases=13,preservation=preservation,excluded_attempts=[dict(leaf='readiness-1',native_exit=5,disposition='Sandbox AccessDenied before Gradle; no fresh XML; not counted')],limits=['Already-started suspended deletion remains FAILED/UNVERIFIED: unchanged repository API cannot revoke/conditionally unlink; exact old URI caller reachability unproved','Conservative skipped stale-generation cleanup retains possible orphan files; no deferred cleanup queue/global refcount','Failed-read fallback behavior outside approved tests NOT_RUN; no recovery claim','APP-02 cross-repository atomicity OPEN','B13 live ambient/powder/node/zero-temperature consumption OPEN','UI/ADB/emulator/device/process-death/hardware/disk unlink NOT_RUN','Empirical/scientific accuracy UNVERIFIED; runtime/allocation NOT_RUN','DI creation NOT_RUN; normal native harness without init script or Koin bypass','No live proof/routes/scan/ledger publication'],artifacts=artifacts)
packet['phase']='Bounded candidate executed; readiness PASS8; full cleanup FAIL1; compatibility FAIL2 awaiting HIGH policy review; sole writer released after freeze'
packet['excluded_attempts'].extend([dict(leaf='velocity-1',native_exit=0,disposition='Historical 2026-10-13T11:28 XML reuse; not counted'),dict(leaf='velocity-2',native_exit=0,disposition='Historical 2026-10-09 XML reuse; not counted')])
packet['legacy_compatibility_failures']=[dict(method='saveProfile when successful sets saveSuccess state and saves entity',expectation='One stored entity with title My Rifle and success publication',observed='Zero entities after pre-Init Save'),dict(method='metricVelocitySaveRetainsRawValueUnitAndCanonicalCalibration',expectation='Single stored 800m/s entity and active canonical calibration',observed='No entity after pre-Init Save')]
packet['limits'].append('Before-ANY-Init Save may be established capability; conflicts with new frozen policy; fresh HIGH decision required, no harmlessness claim')
packet['documentation_gates']={name:json.loads((out/(name+'-exit.json')).read_text()) for name in ['verify-docs','verify-okf']}
dump('remediation-review-packet.json',packet)
print(json.dumps(dict(packet_sha256=sha((out/'remediation-review-packet.json').read_bytes()),fresh_total=packet['fresh_total'],pass_count=packet['fresh_pass'],fail_count=packet['fresh_fail'],production_sources=sources,preservation=preservation),indent=2))
