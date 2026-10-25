"""Qualified partial-save checkpoint freeze; no application or native execution."""
import datetime,hashlib,json,runpy,subprocess,sys,zipfile
from pathlib import Path
import xml.etree.ElementTree as ET
ROOT=Path.cwd();LEAF=Path(__file__).resolve().parent;REL=LEAF.relative_to(ROOT).as_posix()+'/'
INDEX='docs/audits/math/reference/index.md';PS=r'C:\Windows\System32\WindowsPowerShell\v1.0\powershell.exe'
def sha(b):return hashlib.sha256(b).hexdigest().upper()
def pin(p):
    b=p.read_bytes();return dict(path=p.relative_to(ROOT).as_posix(),bytes=len(b),sha256=sha(b))
def load(n):return json.loads((LEAF/n).read_text(encoding='utf-8'))
def save(n,d,replace=False):
    with (LEAF/n).open('w' if replace else 'x',encoding='utf-8',newline='\n') as f:json.dump(d,f,indent=2);f.write('\n')
def git(*a):return subprocess.run(['git',*a],capture_output=True,check=True).stdout
def inventory():
    return [pin(ROOT/n) for n in sorted(set(git('ls-files','-c','-o','--exclude-standard','-z').decode().split('\0'))) if n and not n.startswith(REL) and (ROOT/n).is_file() and not (ROOT/n).is_symlink()]
def state(label):
    d={}
    for k,a in {'head':['rev-parse','HEAD'],'status':['status','--porcelain=v1'],'status-all':['status','--porcelain=v1','--untracked-files=all'],'staged':['diff','--cached','--binary','--no-ext-diff'],'unstaged':['diff','--binary','--no-ext-diff']}.items():
        r=subprocess.run(['git',*a],capture_output=True,check=True)
        for c in ['stdout','stderr']:
            p=LEAF/(label+'-'+k+('.patch' if k in ['staged','unstaged'] else '.txt') if c=='stdout' else label+'-'+k+'-git.stderr.txt')
            with p.open('xb') as f:f.write(getattr(r,c))
            if c=='stdout':d[k]=pin(p)
    d['index']=pin(ROOT/'.git/index');d['shared_indexes']=[pin(p) for p in sorted((ROOT/'.git').glob('sharedindex.*'))];return d
def archive_verify(archive,records):
    with zipfile.ZipFile(archive) as z:
        assert len(z.namelist())==len(set(z.namelist()))==len(records)
        assert set(z.namelist())=={r['path'] for r in records}
        for r in records:
            b=z.read(r['path']);assert len(b)==r['bytes'] and sha(b)==r['sha256'].upper(),r['path']
def native_verify():
    rows=[];protection=[];rootpass=[];edgepass=[]
    for p in sorted(LEAF.rglob('*-execution.json')):
        run=json.loads(p.read_text(encoding='utf-8'))
        if not isinstance(run,dict) or not isinstance(run.get('xml'),dict):continue
        name=p.name[:-len('-execution.json')];parent=p.parent
        pre=json.loads((parent/(name+'-prelaunch.json')).read_text(encoding='utf-8'))
        assert run['xml']['fresh'] and run['source_pins_unchanged'] and run['preservation_pass']
        assert pre['source_pins']==run['post_source_pins'] and pin(ROOT/pre['source_archive']['path'])==pre['source_archive']
        archive_verify(ROOT/pre['source_archive']['path'],pre['source_pins'])
        row=run['xml'];assert pin(ROOT/row['pin']['path'])==row['pin'];tree=ET.parse(ROOT/row['pin']['path']).getroot()
        assert dict(tree.attrib)==row['suite'] and [dict(t.attrib) for t in tree.findall('testcase')]==row['cases']
        total,failed,errors,skipped=[int(tree.attrib[k]) for k in ['tests','failures','errors','skipped']];assert errors==skipped==0
        assert run['runner_exit']==(1 if failed else 0)
        assert datetime.datetime.fromisoformat(run['started_utc'])<=datetime.datetime.fromisoformat(tree.attrib['timestamp'])<=datetime.datetime.fromisoformat(run['finished_utc'])
        for c in ['system-out','system-err']:assert (parent/(name+'-'+c+'.txt')).read_bytes()==(tree.findtext(c) or '').encode()
        for c in run['closed_stream_copies']:assert pin(ROOT/c['closed_copy']['path'])==c['closed_copy'] and c['copy_matches_temp']
        before=parent/(name+'-before-inventory.json');after=parent/(name+'-after-inventory.json');assert json.loads(before.read_text(encoding='utf-8'))==json.loads(after.read_text(encoding='utf-8'))
        failures=[t.attrib['name'] for t in tree.findall('testcase') if t.find('failure') is not None]
        diffs=[r['path'] for r in pre['source_pins'] if pin(ROOT/r['path'])!=r]
        record=dict(attempt=p.relative_to(LEAF).as_posix(),tests=total,failures=failed,runner_exit=run['runner_exit'],failing_methods=failures,timestamp=tree.attrib['timestamp'],archive=pre['source_archive'],xml=row['pin'],historical_source_differences=diffs)
        rows.append(record)
        if name.startswith('protection-'):protection.append(record)
        elif parent==LEAF and failed==0:rootpass.append(record)
        elif parent!=LEAF and failed==0:edgepass.append(record)
    assert len(rows)==41 and len(protection)==22 and sum(r['tests'] for r in protection)==248 and sum(r['failures'] for r in protection)==2
    assert sum(r['tests'] for r in rootpass)==40 and sum(r['tests'] for r in edgepass)==12
    expected={'saveBeforeAnyAcceptedInitializationRejectsWithoutDefaultProfileEffects','alreadyStartedSuspendedDeletionCannotCompleteAfterBSelectsX'}
    assert {n for r in protection for n in r['failing_methods']}==expected
    focused_edge=next(r for r in edgepass if '/edge-green-' in r['attempt']);assert focused_edge['tests']==5
    red=next(r for r in rows if '/edge-red-' in r['attempt']);assert red['tests']==5 and red['failures']==3
    test='core/domain/src/test/java/com/eli/ballisticspec/domain/usecase/DeleteFavoriteProfileRetryEdgeTest.kt'
    with zipfile.ZipFile(ROOT/red['archive']['path']) as a,zipfile.ZipFile(ROOT/focused_edge['archive']['path']) as b:assert a.read(test)==b.read(test)==(ROOT/test).read_bytes()
    current=load('delete-retry-edge/protection-prepared4.json');assert len(current['source_pins'])==827
    for r in current['source_pins']:assert pin(ROOT/r['path'])==r
    owned=load('implementation-source-pins-prepared4.json');assert len(owned)==33
    for r in owned:assert pin(ROOT/r['path'])==r
    archive_verify(LEAF/'implementation-owned-sources-prepared4.zip',owned)
    preauthority=load('pre-authority-archive.json');assert pin(ROOT/preauthority['archive']['path'])==preauthority['archive'];archive_verify(ROOT/preauthority['archive']['path'],preauthority['physical_records'])
    old=ROOT/'docs/audits/math/reference/partial-save-settings-red-v1';oldmanifest=json.loads((old/'manifest.json').read_text(encoding='utf-8'))
    assert sha((old/'manifest.json').read_bytes())=='BB450B791FE3368E8781BEDE6B994CF0CE644BB1E2C214503401AC3DA062742E'
    for r in oldmanifest['owned']:assert pin(ROOT/r['path'])==r
    return dict(status='PASS_ARCHIVE_IDENTITY_WITH_QUALIFIED_NATIVE_FAILURES',attempts=rows,protection=dict(classes=22,tests=248,passes=246,raw_failures=2,errors=0,skips=0),focused=dict(initial_successes=40,later_successes=12,raw_successful_executions=52,unique_cases=45,source_scope='33 unaffected initial cases retained at earlier source versions plus12 current edge/impacted cases; not45 at one source snapshot'),current_pins=dict(owned=33,source_inputs=827),old_red_owned=len(oldmanifest['owned']),full_green=False,limits='Archived source/XML/closed stream identity verified, no native reruns. Historical source differences listed per attempt. SYSTEMTEMP reread NOT_RUN, copy_matches_temp capture observation only; full Gradle streams UNAVAILABLE. Native failures remain raw failures.')
def preserve(label):
    base=load('baseline.json');a={r['path']:r for r in base['inventory']};b={r['path']:r for r in inventory()};scope=load('implementation-scope.json')
    changed=[n for n in a if a[n]!=b.get(n)];added=sorted(set(b)-set(a));expected=set(scope['changed_inherited'])|{INDEX}
    assert len(a)==12960 and set(changed)==expected and not(set(a)-set(b))
    assert set(added)==set(scope['added'])|{'core/domain/src/test/java/com/eli/ballisticspec/domain/usecase/DeleteFavoriteProfileRetryEdgeTest.kt'}
    s=state(label);doc=load('documentation-baseline.json');checks={k:(ROOT/base['state'][k]['path']).read_bytes()==(ROOT/s[k]['path']).read_bytes() for k in ['head','staged']}
    checks.update(index=s['index']==base['state']['index'],shared_indexes=s['shared_indexes']==base['state']['shared_indexes'],docphase_unstaged=(ROOT/doc['state']['unstaged']['path']).read_bytes()==(ROOT/s['unstaged']['path']).read_bytes());assert all(checks.values())
    for r in doc['preexisting_owned']:assert pin(ROOT/r['path'])==r
    return dict(status='PASS',state=s,inherited_count=len(a),unchanged_inherited=len(a)-len(changed),modified_inherited=changed,missing=[],new_owned_sources=added,checks=checks,preexisting_owned_unchanged=True,unstaged_scope='Authorized implementation differs from baseline; docphase preserves implementation diff byte-exact',external_pins=[pin(ROOT/n) for n in sorted(expected|set(added))])
mode=sys.argv[1]
if mode=='prepare':
    if not (LEAF/'documentation-baseline.json').exists():save('documentation-baseline.json',dict(state=state('doc-start'),preexisting_owned=[pin(p) for p in sorted(LEAF.rglob('*')) if p.is_file() and p.name!='finalize_docs.py']))
    save('native-archive-verification.json',native_verify())
    save('parent-review-provenance.json',dict(original_mailbox_bytes='UNAVAILABLE',transport='Parent-transcribed bounded task assignment; fresh thread limit required retained doc-maintainer context',high_review='/root/delete_retry_high_review approved separate qualifications for withdrawn constructor oracle and unresolved started-delete failure; no fullGREEN',feature_work_policy='User requested HIGH planning/review and MEDIUM execution for feature tasks; documentation uses retained existing context',authority='User accepted partial-failure reporting and safe retry through existing stores, no rollback; no physical/durable/global concurrent ownership approval'))
    save('qualified-failures.json',dict(full_green=False,withdrawn_policy_oracle=dict(class_name='ProfileInitializationSaveEligibilityTest',tests=8,raw_failures=1,method='saveBeforeAnyAcceptedInitializationRejectsWithoutDefaultProfileEffects',status='WITHDRAWN_POLICY_ORACLE',authority='docs/audits/math/reference/favorites-constructor-compat-v1/constructor-report.md',positive_current='ProfileConstructorDefaultSaveCompatibilityTest1PASS'),started_delete=dict(class_name='ProfileImageCleanupLivenessTest',tests=5,raw_failures=1,method='alreadyStartedSuspendedDeletionCannotCompleteAfterBSelectsX',status='KNOWN_OPEN_STARTED_DELETE_FAILURE/UNRESOLVED_API_LIMITATION',qualification='NOT withdrawn, NOT PASS. Existing before-call ownership guards cannot revoke already-started IO through unchanged API. Actual UI URI reuse/disk unlink unproved.'),review_provenance='parent-review-provenance.json'))
    save('restart-handoff.json',dict(status='COMPLETE_QUALIFIED_PARTIAL_SAVE_CHECKPOINT',full_green=False,focused='45unique cases qualified across source versions;52successful focused executions',protection='248cases246PASS2rawFAIL; separate qualifications retained',remaining=['H04 tests-only approved HIGH plan','B13 docs','U19/U24 educational copy across75locale files','Final v2 routing/matrix/source pair'],source_publication='STALE; LAST',physical='DEFERRED',science='NOT_ASSESSED',performance='NOT_ASSESSED',protected='A04/W11/W20 STOPPED3 unchanged; older frozen packets immutable',pre_authority='pre-authority-archive.json;590physical records before index/authority mutation;249matrix inputs match',application_contracts='Deferred to final parent consolidation',prohibited='No commits/devices/ARTEMIS/cache deletion/publication',writer_handoff='No writes after freeze; parent owns next phase'))
    for n in ['documentation-gates.json','final-preservation.json','freeze-verification.json']:save(n,dict(status='PREPARED; actual check pending'))
    print('Prepared qualified native/archive verification')
elif mode=='indexes':
    sys.path.insert(0,str(ROOT/'scripts/okf'));api=runpy.run_path(str(ROOT/'scripts/okf/okf.py'),run_name='partial_index');bundle=ROOT/'docs';_,concepts=api['inspect'](bundle,ROOT,'spec');rows=[]
    for d in sorted({bundle,*(p.parent for p in concepts)},key=str):
        p=d/'index.md';text=api['render_index'](bundle,d,concepts)
        if not p.exists() or p.read_text(encoding='utf-8')!=text:
            assert p in [LEAF/'index.md',ROOT/INDEX];p.write_text(text,encoding='utf-8',newline='\n');rows.append(pin(p))
    save('index-generation.json',dict(renderer='Unchanged OKF render_index',changed=rows));print('Indexes generated')
elif mode=='preserve':save('final-preservation.json',preserve('final'),True);print('Preservation PASS')
elif mode=='gates':
    rows=[]
    for label,cmd in [('verify-docs',[PS,'-NoProfile','-ExecutionPolicy','Bypass','-Command','& ./scripts/agent/verify_docs.ps1']),('verify-okf',[PS,'-NoProfile','-ExecutionPolicy','Bypass','-Command','& ./scripts/agent/verify_okf.ps1']),('indexes-check',[str(ROOT/'.venv-docs/Scripts/python.exe'),'-B','scripts/okf/okf.py','indexes','--bundle','docs','--check'])]:
        r=subprocess.run(cmd,capture_output=True)
        for c in ['stdout','stderr']:
            getattr(r,c).decode('utf-8')
            with (LEAF/(label+'.'+c+'.txt')).open('xb') as f:f.write(getattr(r,c))
        rows.append(dict(command=cmd,exit=r.returncode,streams=[pin(LEAF/(label+'.'+c+'.txt')) for c in ['stdout','stderr']]));print(label,r.returncode,flush=True)
    save('documentation-gates.json',dict(status='PASS' if all(r['exit']==0 for r in rows) else 'FAIL',gates=rows,capture='subprocess.run capture_output; files written after exit only',helper='NOT_RUN: no shared helper changes',strings='NOT_RUN: no resource changes',native_reruns='NOT_RUN during docs'),True);assert all(r['exit']==0 for r in rows)
elif mode=='freeze':
    assert load('documentation-gates.json')['status']=='PASS';native_verify();p=preserve('freeze');assert p['external_pins']==load('final-preservation.json')['external_pins']
    save('freeze-verification.json',dict(status='PASS',preservation=p,native_archive='PASS_IDENTITY; qualified raw failures retained',boundary='Manifest and digest sidecar excluded from owned records',no_repository_writes_after_manifest=True),True)
    owned=[pin(p) for p in sorted(LEAF.rglob('*')) if p.is_file() and p.name not in ['manifest.json','manifest.sha256']];external=p['external_pins']
    save('manifest.json',dict(schema_version=1,status='COMPLETE_QUALIFIED_PARTIAL_SAVE_CHECKPOINT',owned=owned,external=external,external_scope='Historical freeze-time current source and global-index identities; exact source payloads retained in ZIPs',focused_unique_cases=45,focused_source_versions='33unaffected retained+12current, not one45case snapshot',protection_tests=248,protection_passes=246,protection_raw_failures=2,full_green=False,science='NOT_ASSESSED',performance='NOT_ASSESSED'))
    h=sha((LEAF/'manifest.json').read_bytes());(LEAF/'manifest.sha256').write_text(h+'  manifest.json\n',encoding='ascii')
    for r in owned+external:assert pin(ROOT/r['path'])==r
    assert (LEAF/'manifest.sha256').read_text().split()[0]==h
    print(json.dumps(dict(status='FROZEN_VERIFIED',owned=len(owned),external=len(external),records=len(owned)+len(external),manifest_sha256=h,full_green=False)))
else:raise ValueError(mode)
