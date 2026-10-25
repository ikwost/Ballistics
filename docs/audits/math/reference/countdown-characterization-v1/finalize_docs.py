"""Bounded W24 documentation freeze. No native application execution or source edits."""
import datetime,hashlib,json,runpy,subprocess,sys,zipfile
from pathlib import Path
import xml.etree.ElementTree as ET

ROOT=Path.cwd();LEAF=Path(__file__).resolve().parent;REL=LEAF.relative_to(ROOT).as_posix()+'/'
INDEX='docs/audits/math/reference/index.md'
PS=r'C:\Windows\System32\WindowsPowerShell\v1.0\powershell.exe'
TESTS={
 'feature/sniper/impl/src/test/java/com/eli/ballisticspec/feature/sniper/ui/SniperStageCountdownCharacterizationTest.kt':'846F145AB9543DA0D4FB189A1DEBCEB92AB6F6F3EFE1C3EE266A33CAB6408ACA',
 'app/src/test/java/com/eli/ballisticspec/ui/sniper/SniperStageCountdownHeaderCharacterizationTest.kt':'C54B3B6D9012EA7A1BACFFF6274C8DE27928516719DF4237F2D1768993B7AE4B'}
def utc():return datetime.datetime.now(datetime.timezone.utc).isoformat()
def sha(b):return hashlib.sha256(b).hexdigest().upper()
def pin(p):
    p=Path(p);b=p.read_bytes();return dict(path=p.relative_to(ROOT).as_posix(),bytes=len(b),sha256=sha(b))
def save(n,d,replace=False):
    with (LEAF/n).open('w' if replace else 'x',encoding='utf-8',newline='\n') as f:json.dump(d,f,indent=2);f.write('\n')
def load(n):return json.loads((LEAF/n).read_text(encoding='utf-8'))
def git(*args):return subprocess.run(['git',*args],cwd=ROOT,check=True,capture_output=True).stdout
def inventory():
    names=sorted(set(git('ls-files','-c','-o','--exclude-standard','-z').decode().split('\0')))
    return [pin(ROOT/n) for n in names if n and not n.startswith(REL) and (ROOT/n).is_file() and not (ROOT/n).is_symlink()]
def state(label):
    rows={}
    for k,args in {'head':['rev-parse','HEAD'],'status':['status','--porcelain=v1'],'status-all':['status','--porcelain=v1','--untracked-files=all'],
                   'staged':['diff','--cached','--binary','--no-ext-diff'],'unstaged':['diff','--binary','--no-ext-diff']}.items():
        result=subprocess.run(['git',*args],cwd=ROOT,capture_output=True,check=True)
        for channel,b in [('stdout',result.stdout),('stderr',result.stderr)]:
            p=LEAF/(label+'-'+k+('.patch' if k in ['staged','unstaged'] else '.txt') if channel=='stdout' else label+'-'+k+'-git.stderr.txt')
            with p.open('xb') as f:f.write(b)
            if channel=='stdout':rows[k]=pin(p)
    rows['index']=pin(ROOT/'.git/index');rows['shared_indexes']=[pin(p) for p in sorted((ROOT/'.git').glob('sharedindex.*'))]
    return rows
def native_verify():
    results=[]
    for attempt,stamp in [('vm-attempt1','2026-10-18T15:41:48.314Z'),('header-attempt1','2026-10-18T15:42:12.646Z')]:
        pre=load(attempt+'-prelaunch.json');run=load(attempt+'-execution.json')
        assert run['runner_exit']==0 and run['outcome']=='PASS' and run['xml']['fresh'] and run['preservation_pass'] and run['source_pins_unchanged']
        assert pre['source_pins']==run['post_source_pins']
        assert pin(ROOT/pre['source_archive']['path'])==pre['source_archive']
        with zipfile.ZipFile(ROOT/pre['source_archive']['path']) as z:
            names=z.namelist();assert len(names)==len(set(names))==len(pre['source_pins'])
            assert set(names)=={r['path'] for r in pre['source_pins']}
            for r in pre['source_pins']:
                b=z.read(r['path']);assert len(b)==r['bytes'] and sha(b)==r['sha256']
                assert pin(ROOT/r['path'])==r,r['path']
        row=run['xml'];assert pin(ROOT/row['pin']['path'])==row['pin']
        tree=ET.parse(ROOT/row['pin']['path']).getroot()
        assert [int(tree.attrib[k]) for k in ['tests','failures','errors','skipped']]==[8,0,0,0]
        assert tree.attrib['timestamp']==stamp and dict(tree.attrib)==row['suite']
        assert [dict(t.attrib) for t in tree.findall('testcase')]==row['cases']
        started=datetime.datetime.fromisoformat(run['started_utc']);finished=datetime.datetime.fromisoformat(run['finished_utc'])
        assert started<=datetime.datetime.fromisoformat(stamp)<=finished
        for channel in ['system-out','system-err']:
            assert (LEAF/(attempt+'-'+channel+'.txt')).read_bytes()==(tree.findtext(channel) or '').encode('utf-8')
        for copy in run['closed_stream_copies']:assert pin(ROOT/copy['closed_copy']['path'])==copy['closed_copy'] and copy['copy_matches_temp']
        for label in ['before','after']:
            p=load(attempt+'-'+label+'-preservation.json')
            assert all(p[k] for k in ['only_authorized_test_additions','head_unchanged','index_unchanged','shared_indexes_unchanged','staged_unchanged','unstaged_unchanged'])
        results.append(dict(attempt=attempt,runner_exit=0,tests=8,failures=0,errors=0,skipped=0,timestamp=stamp,
             source_count=len(pre['source_pins']),archive=pre['source_archive'],xml=row['pin'],source_live_and_archive_pins='PASS',closed_copy_pins='PASS'))
    return results

mode=sys.argv[1]
if mode=='prepare':
    existing=[pin(p) for p in sorted(LEAF.rglob('*')) if p.is_file() and p.name!='finalize_docs.py']
    save('documentation-baseline.json',dict(utc=utc(),preexisting_owned=existing,current_state=state('doc-start'),
         ownership='Only this leaf and generated global reference index',original_mailbox_bytes='UNAVAILABLE'))
    for name,h in TESTS.items():assert pin(ROOT/name)['sha256']==h
    results=native_verify()
    with zipfile.ZipFile(LEAF/'historical-tests.zip','x',compression=zipfile.ZIP_DEFLATED) as z:
        for name in TESTS:z.write(ROOT/name,name)
    save('native-archive-verification.json',dict(status='PASS',verified_utc=utc(),native_results=results,total_cases=16,
         test_payload_archive=pin(LEAF/'historical-tests.zip'),test_payloads=[pin(ROOT/n) for n in TESTS],
         limits='Archived source/native identity only; no reruns; closed copies are process-exit snapshots. Live SYSTEMTEMP reread NOT_RUN, copy_matches_temp is the original process observation; full Gradle streams UNAVAILABLE.'))
    save('parent-review-provenance.json',dict(transport='Retained parent /root handoff to reused idle doc-maintainer context because platform thread limit prevented fresh agent',
         original_mailbox_bytes='UNAVAILABLE',original_exact_messages='UNAVAILABLE',
         native_summary='Parent reports normal named pair PASS8+8 with source/inherited pins stable; doc-maintainer independently checks saved XML, source ZIPs, runner records and closed stream pins.',
         policy_summary='Parent relays actual user choices: elapsed running/background time with retained pause fractions; future partial-save failure reporting with safe retry using existing stores, not rollback.',
         authority='Choices authorize future separately granted implementation, not a retrospective elapsed-policy PASS; historical unanswered notes stay frozen.'))
    save('restart-handoff.json',dict(status='COMPLETE_BOUNDED_COUNTDOWN_BASELINE',native_baseline='16 PASS, zero failures/errors/skips; no elapsed-policy implementation yet',
         native_records=['vm-attempt1-execution.json','header-attempt1-execution.json','native-archive-verification.json'],
         historical_test_archive='historical-tests.zip',
         external_test_pins='Freeze-time historical identities only; VM old-behavior characterization may later be archived/removed ONLY in the separately granted elapsed phase. Header stays unchanged. No forever-live VM contract.',
         policy_decisions='policy-decisions.json; actual user choices accepted',
         immediate_next='Separately reviewed regression-first elapsed countdown implementation: monotonic action-time deadline, running/background elapsed time, preserved paused milliseconds, ceiling displayed seconds; bounded state-holder/lifetime design; native evidence then independent review.',
         scope_limits=['W18 stopwatch unchanged','Stage.timeLimitSeconds wiring unchanged','Current production/tests unchanged in documentation phase'],
         remaining=['APP02/U07 safe retry/error reporting plus global velocity overflow','H04 fresh-owner restore','B13 documentation','U19/U24 educational copy','Final consolidation and source publication LAST'],
         physical='DEFERRED',scientific_accuracy='NOT_ASSESSED',performance='NOT_ASSESSED',source_publication='STALE; LAST after remaining software writes',
         protected='A04/W11/W20 unchanged; historical packets immutable',documentation_gate='documentation-gates.json',preservation='final-preservation.json',
         helper_gate='NOT_RUN: no shared helper changes',strings_gate='NOT_RUN: no resource changes',application_reruns='NOT_RUN during documentation phase',
         prohibited='No commit/install/ARTEMIS/devices/ADB/cache delete/reset',writer_lock='HAND BACK after immutable freeze; no repository writes after freeze'))
    save('documentation-gates.json',dict(status='PENDING; all referenced records exist before gate',application_reruns='NOT_RUN',helper='NOT_RUN',strings='NOT_RUN'))
    save('freeze-verification.json',dict(status='PREPARED; final prefreeze checks pending'))
    report='''---
type: Audit Report
title: W24 countdown characterization baseline
description: Freezes sixteen pre-implementation countdown and header characterization passes while preserving accepted elapsed-time policy as future work.
tags: [audit, countdown, baseline, evidence]
sources:
  - resource: native-archive-verification.json
  - resource: vm-attempt1-native.xml
  - resource: header-attempt1-native.xml
  - resource: historical-tests.zip
  - resource: policy-decisions.json
  - resource: parent-review-provenance.json
  - resource: ../../../../agent-workflows.md
status: stable
---

# W24 countdown characterization baseline

This packet is `COMPLETE_BOUNDED_COUNTDOWN_BASELINE`: 16 baseline cases pass through the normal named runners, with zero failures, errors or skips. These characterize the existing countdown and header. They are not GREEN evidence for the accepted elapsed-time policy, and no production implementation occurred in this phase.

| Archived native result | Cases | Runner exit | Suite timestamp UTC |
| :--- | ---: | ---: | :--- |
| [ViewModel baseline](vm-attempt1-native.xml) | 8 PASS | 0 | 2026-10-18T15:41:48.314Z |
| [Header baseline](header-attempt1-native.xml) | 8 PASS | 0 | 2026-10-18T15:42:12.646Z |

The [ViewModel execution](vm-attempt1-execution.json) records 90 distinct one-second ticks, zero completion and no negative/reloaded zero restart, reset/restart isolation, cancelled pending writes after clear, and pause/reset before launch dispatch. The existing pause discards its elapsed fraction: after pausing at 1,750 ms with 89 displayed, resume waits a new full second. Holding one actual delayed continuation while virtual time reaches 5,100 ms produces 89 when released, rather than the elapsed policy's 85. These old-behavior assertions are a historical baseline and must not be treated as the future policy oracle.

The [header execution](header-attempt1-execution.json) uses the actual Compose header under desktop Robolectric SDK 34, native graphics and 400 by 1,400 dp qualifiers. Public `TextLayoutResult` semantics check actual text and style color, with actual start/pause/reset callbacks. Null defaults to `01:30`; 90/60 seconds display `01:30`/`01:00`. Running 0/15 are urgent; stopped 0/15 and running 16/60/90 use the primary color. This is bounded software text/style/callback evidence, not device or background-lifecycle testing.

The [archive verification](native-archive-verification.json) checks the exact two source ZIP inventories and payloads, source pre/post/live pins at this freeze, native XML identities and timestamps, extracted system text, runner exits and retained closed stream copies. [Historical test payloads](historical-tests.zip) retain both exact test sources. The external test pins are freeze-time historical identities. A separately authorized elapsed phase may archive/remove the old VM characterization and replace its old-policy expectations; the header characterization stays unchanged. This report deliberately cites immutable archives instead of linking the live old VM test.

The original [pre-run handoff](native-handoff.json), [source observations](source-findings.json) and [cached API review](cached-api-review.json) remain unchanged historical preparation records. Their NOT_RUN labels describe preparation time and are superseded only for the two actual captures recorded here. Native live streams were written in unique retained SYSTEMTEMP directories and copied after process exit. Closed-copy hashes are rechecked here; live-temp reread is NOT_RUN, and original `copy_matches_temp` values are capture-process observations only. Full Gradle streams remain UNAVAILABLE through the normal runner. No init-script/DI bypass was used.

Both [user policy decisions](policy-decisions.json) are now accepted: elapsed running time includes background/delayed wakes, paused remaining milliseconds are preserved, displayed seconds use ceiling, and the monotonic deadline is captured at action time. Future partial saves should report failure and allow safe retry through existing stores; rollback is not selected. [Parent provenance](parent-review-provenance.json) records the retained handoff; original mailbox bytes are UNAVAILABLE. Older frozen unanswered-policy notes remain historical. Immediate next work is separately reviewed regression-first elapsed countdown implementation. W18 stopwatch, stage time-limit wiring and lifetime contracts remain unchanged.

[Final preservation](final-preservation.json) permits only the generated global reference index among 12,184 inherited regular files: 12,183 unchanged, zero missing; the only additions outside this leaf are the two owned test files. HEAD, Git index, shared indexes and staged/unstaged binary diffs remain unchanged. All preexisting owned artifacts retain their original bytes. The current discovery index and both current test identities are external freeze pins, with exact test payloads archived.

[Documentation gates](documentation-gates.json) record actual documentation/OKF/index results after all referenced records exist. Shared helper regressions and strings checks are NOT_RUN because no shared helper or resource changed; no application tests were rerun in this documentation phase. [Freeze verification](freeze-verification.json) checks the inherited/owned/archive boundaries before the final manifest and sidecar.

The [restart handoff](restart-handoff.json) retains APP02/U07 plus velocity overflow, H04 fresh-owner restore, B13 docs, U19/U24 copy and final consolidation. Source publication remains STALE and must be LAST after remaining software writes. Physical work is DEFERRED; science and performance are NOT_ASSESSED. A04/W11/W20 dispositions remain unchanged. No commit, install, ARTEMIS, device/ADB action, cache deletion or reset occurred.
'''
    with (LEAF/'report.md').open('x',encoding='utf-8',newline='\n') as f:f.write(report)
    print('Prepared truthful baseline report, immutable source archive, provenance and restart records')
elif mode=='indexes':
    sys.path.insert(0,str(ROOT/'scripts/okf'))
    api=runpy.run_path(str(ROOT/'scripts/okf/okf.py'),run_name='countdown_okf_renderer')
    bundle=ROOT/'docs';issues,concepts=api['inspect'](bundle,ROOT,'spec')
    expected={}
    for directory in sorted({bundle,*(p.parent for p in concepts)},key=str):
        target=directory/'index.md';content=api['render_index'](bundle,directory,concepts)
        if not target.exists() or target.read_text(encoding='utf-8')!=content:expected[target]=content
    assert set(expected)=={LEAF/'index.md',ROOT/INDEX},list(expected)
    before={str(p.relative_to(ROOT)):pin(p) if p.exists() else None for p in expected}
    for target,content in expected.items():target.write_text(content,encoding='utf-8',newline='\n')
    save('index-generation.json',dict(renderer='Unchanged scripts/okf/okf.py render_index',only_changed=list(before),before=before,after=[pin(p) for p in expected]))
    print('Generated only owned index and global reference index')
elif mode=='preserve':
    baseline=load('baseline.json');a={x['path']:x for x in baseline['inherited_regular_files']};b={x['path']:x for x in inventory()}
    changed=[n for n in a if a[n]!=b.get(n)];missing=[n for n in a if n not in b];added=[n for n in b if n not in a]
    assert len(a)==12184 and changed==[INDEX] and not missing and set(added)==set(TESTS)
    s=state('final')
    checks=dict(head_unchanged=(LEAF/'baseline-head.txt').read_bytes()==(LEAF/'final-head.txt').read_bytes(),
                index_unchanged=baseline['git_index']['sha256']==s['index']['sha256'],
                shared_indexes_unchanged=[dict(name=Path(x['path']).name,bytes=x['bytes'],sha256=x['sha256']) for x in s['shared_indexes']]==baseline['shared_indexes'],
                staged_unchanged=(LEAF/'baseline-staged.patch').read_bytes()==(LEAF/'final-staged.patch').read_bytes(),
                unstaged_unchanged=(LEAF/'baseline-unstaged.patch').read_bytes()==(LEAF/'final-unstaged.patch').read_bytes())
    assert all(checks.values())
    retained=load('documentation-baseline.json')['preexisting_owned']
    for r in retained:assert pin(ROOT/r['path'])==r,r['path']
    for name,h in TESTS.items():assert pin(ROOT/name)['sha256']==h
    save('final-preservation.json',dict(status='PASS',state=s,inherited_count=len(a),unchanged_inherited=12183,changed_inherited=changed,
         missing_inherited=missing,added_outside_owned_leaf=added,preexisting_owned_count=len(retained),preexisting_owned_unchanged=True,
         only_expected_global_index_and_two_new_tests=True,checks=checks,external_pins=[pin(ROOT/n) for n in list(TESTS)+[INDEX]]))
    print('PASS:12183 unchanged inherited, only global index changed, two owned test additions; preexisting owned bytes retained')
elif mode=='gates':
    assert (LEAF/'final-preservation.json').exists()
    rows=[]
    for label,cmd in [('verify-docs',[PS,'-NoProfile','-ExecutionPolicy','Bypass','-Command','& ./scripts/agent/verify_docs.ps1']),
                      ('verify-okf',[PS,'-NoProfile','-ExecutionPolicy','Bypass','-Command','& ./scripts/agent/verify_okf.ps1']),
                      ('indexes-check',[str(ROOT/'.venv-docs/Scripts/python.exe'),'-B','scripts/okf/okf.py','indexes','--bundle','docs','--check'])]:
        start=utc();result=subprocess.run(cmd,cwd=ROOT,capture_output=True)
        for channel,b in [('stdout',result.stdout),('stderr',result.stderr)]:
            b.decode('utf-8')
            with (LEAF/(label+'.'+channel+'.txt')).open('xb') as f:f.write(b)
        rows.append(dict(command=cmd,started_utc=start,finished_utc=utc(),native_exit=result.returncode,
                         streams=[pin(LEAF/(label+'.'+c+'.txt')) for c in ['stdout','stderr']]))
        print(label,result.returncode,flush=True)
    save('documentation-gates.json',dict(status='PASS' if all(r['native_exit']==0 for r in rows) else 'FAIL',gates=rows,
        stream_capture='subprocess.run(capture_output=True); files created only after process exits',
        helper='NOT_RUN: no shared helper changes',strings='NOT_RUN: no resource changes',application_reruns='NOT_RUN during documentation phase'),replace=True)
    assert all(r['native_exit']==0 for r in rows)
elif mode=='freeze':
    assert load('documentation-gates.json')['status']=='PASS'
    p=load('final-preservation.json');assert p['status']=='PASS'
    old=load('documentation-baseline.json')['preexisting_owned']
    for r in old:assert pin(ROOT/r['path'])==r
    a={r['path']:r for r in load('baseline.json')['inherited_regular_files']};b={r['path']:r for r in inventory()}
    assert [n for n in a if a[n]!=b.get(n)]==[INDEX] and set(b)-set(a)==set(TESTS) and not(set(a)-set(b))
    for name,h in TESTS.items():assert pin(ROOT/name)['sha256']==h
    with zipfile.ZipFile(LEAF/'historical-tests.zip') as z:
        assert set(z.namelist())==set(TESTS) and len(z.namelist())==2
        for n,h in TESTS.items():assert z.read(n)==(ROOT/n).read_bytes() and sha(z.read(n))==h
    save('freeze-verification.json',dict(status='PASS',verified_utc=utc(),preexisting_owned_records=len(old),preexisting_owned_byte_identity=True,
         inherited_count=12184,unchanged_inherited=12183,only_global_index_changed=True,zero_missing=True,only_two_test_additions=True,
         external_pins=[pin(ROOT/n) for n in list(TESTS)+[INDEX]],test_payload_archive=pin(LEAF/'historical-tests.zip'),
         test_archive_identity='PASS: exact two current historical payloads; old VM live file may be superseded in separately authorized elapsed phase',
         native_source_archive_verification='native-archive-verification.json',documentation='documentation-gates.json',
         no_repository_writes_after_manifest=True),replace=True)
    owned=[pin(x) for x in sorted(LEAF.rglob('*')) if x.is_file() and x.name not in ['manifest.json','manifest.sha256']]
    external=[pin(ROOT/n) for n in list(TESTS)+[INDEX]]
    save('manifest.json',dict(schema_version=1,status='COMPLETE_BOUNDED_COUNTDOWN_BASELINE',owned=owned,external=external,
        external_scope='Freeze-time test/global-index identities; immutable archived test payloads retain historical VM behavior after future live-test supersession',
        native_cases=16,failures=0,errors=0,skips=0,science='NOT_ASSESSED',performance='NOT_ASSESSED'))
    manifest=LEAF/'manifest.json'
    with (LEAF/'manifest.sha256').open('x',encoding='ascii',newline='\n') as f:f.write(sha(manifest.read_bytes())+'  manifest.json\n')
    # Verification below is stdout-only: no repository writes after freeze.
    d=load('manifest.json');assert set(r['path'] for r in d['owned'])==set(x.relative_to(ROOT).as_posix() for x in LEAF.rglob('*') if x.is_file() and x.name not in ['manifest.json','manifest.sha256'])
    for r in d['owned']+d['external']:assert pin(ROOT/r['path'])==r,r['path']
    assert (LEAF/'manifest.sha256').read_text().split()[0]==sha(manifest.read_bytes())
    print(json.dumps(dict(status='FROZEN_VERIFIED',manifest_sha256=sha(manifest.read_bytes()),owned=len(owned),external=len(external),records=len(owned)+len(external),native_baseline='16PASS;NOT elapsed-policy GREEN',documentation='PASS',inherited_unchanged=12183)))
else:raise ValueError(mode)
