"""Bounded elapsed countdown archive/documentation freeze; never runs application tests."""
import datetime, hashlib, json, runpy, subprocess, sys, zipfile
from pathlib import Path
import xml.etree.ElementTree as ET

ROOT=Path.cwd(); LEAF=Path(__file__).resolve().parent; REL=LEAF.relative_to(ROOT).as_posix()+'/'
INDEX='docs/audits/math/reference/index.md'
PS=r'C:\Windows\System32\WindowsPowerShell\v1.0\powershell.exe'
def sha(b): return hashlib.sha256(b).hexdigest().upper()
def pin(p):
    p=Path(p); b=p.read_bytes(); return dict(path=p.relative_to(ROOT).as_posix(),bytes=len(b),sha256=sha(b))
def save(n,d,replace=False):
    with (LEAF/n).open('w' if replace else 'x',encoding='utf-8',newline='\n') as f: json.dump(d,f,indent=2); f.write('\n')
def load(n): return json.loads((LEAF/n).read_text(encoding='utf-8'))
def git(*a): return subprocess.run(['git',*a],cwd=ROOT,check=True,capture_output=True).stdout
def inventory():
    names=sorted(set(git('ls-files','-c','-o','--exclude-standard','-z').decode().split('\0')))
    return [pin(ROOT/n) for n in names if n and not n.startswith(REL) and (ROOT/n).is_file() and not (ROOT/n).is_symlink()]
def state(label):
    d={}
    for k,a in {'head':['rev-parse','HEAD'],'status':['status','--porcelain=v1'],'status-all':['status','--porcelain=v1','--untracked-files=all'],'staged':['diff','--cached','--binary','--no-ext-diff'],'unstaged':['diff','--binary','--no-ext-diff']}.items():
        r=subprocess.run(['git',*a],cwd=ROOT,capture_output=True,check=True)
        for c in ['stdout','stderr']:
            p=LEAF/(label+'-'+k+('.patch' if k in ['staged','unstaged'] else '.txt') if c=='stdout' else label+'-'+k+'-git.stderr.txt')
            with p.open('xb') as f:f.write(getattr(r,c))
            if c=='stdout':d[k]=pin(p)
    d['index']=pin(ROOT/'.git/index');d['shared_indexes']=[pin(p) for p in sorted((ROOT/'.git').glob('sharedindex.*'))]
    return d
def verify_native():
    rows=[]
    for name,counts,exitcode in [('red-attempt1',[11,5,0,0],1),('green-attempt1',[14,0,0,0],0),('header-protection-attempt1',[8,0,0,0],0),('existing-vm-protection-attempt1',[33,0,0,0],0),('graph-protection-attempt1',[1,0,0,0],0)]:
        pre=load(name+'-prelaunch.json');run=load(name+'-execution.json')
        assert run['runner_exit']==exitcode and run['xml']['fresh'] and run['source_pins_unchanged'] and run['preservation_pass']
        assert pre['source_pins']==run['post_source_pins']
        assert pin(ROOT/pre['source_archive']['path'])==pre['source_archive']
        with zipfile.ZipFile(ROOT/pre['source_archive']['path']) as z:
            assert len(z.namelist())==len(set(z.namelist()))==len(pre['source_pins'])
            assert set(z.namelist())=={r['path'] for r in pre['source_pins']}
            for r in pre['source_pins']:
                b=z.read(r['path']);assert len(b)==r['bytes'] and sha(b)==r['sha256']
                if exitcode==0:assert pin(ROOT/r['path'])==r,r['path']
        assert pin(ROOT/run['xml']['pin']['path'])==run['xml']['pin']
        tree=ET.parse(ROOT/run['xml']['pin']['path']).getroot()
        assert [int(tree.attrib[k]) for k in ['tests','failures','errors','skipped']]==counts
        assert dict(tree.attrib)==run['xml']['suite'] and [dict(t.attrib) for t in tree.findall('testcase')]==run['xml']['cases']
        stamp=datetime.datetime.fromisoformat(tree.attrib['timestamp'])
        assert datetime.datetime.fromisoformat(run['started_utc'])<=stamp<=datetime.datetime.fromisoformat(run['finished_utc'])
        for c in ['system-out','system-err']:assert (LEAF/(name+'-'+c+'.txt')).read_bytes()==(tree.findtext(c) or '').encode()
        for c in run['closed_stream_copies']:assert pin(ROOT/c['closed_copy']['path'])==c['closed_copy'] and c['copy_matches_temp']
        assert load(name+'-before-inventory.json')==load(name+'-after-inventory.json')
        rows.append(dict(attempt=name,runner_exit=exitcode,counts=counts,timestamp=tree.attrib['timestamp'],source_count=len(pre['source_pins']),archive=pre['source_archive'],xml=run['xml']['pin']))
    old=ROOT/'docs/audits/math/reference/countdown-characterization-v1'
    manifest=json.loads((old/'manifest.json').read_text())
    assert sha((old/'manifest.json').read_bytes())=='47BE44E878AB4DFAA13E317454936726296812C5164097734526EF42D572DB16'
    for r in manifest['owned']:assert pin(ROOT/r['path'])==r
    return dict(status='PASS',results=rows,green_cases=56,red_failures=5,old_packet_owned_retained=len(manifest['owned']),limits='RED source identities historical; GREEN source pins equal current freeze bytes. Closed stream copies verified; SYSTEMTEMP reread NOT_RUN; copy_matches_temp is original capture observation. Full Gradle streams UNAVAILABLE. No native rerun.')
def preserve(label):
    a={r['path']:r for r in load('baseline.json')['inherited_regular_files']};b={r['path']:r for r in inventory()}
    changes=[n for n in a if n in b and a[n]!=b[n]];missing=sorted(set(a)-set(b));added=sorted(set(b)-set(a))
    expected=load('prepared-review.json')['changed_inherited'];deleted=load('prepared-review.json')['deleted_test_archive']['entry']
    assert set(changes)==(set(expected)-{deleted})|{INDEX} and missing==[deleted]
    assert len(added)==3 and all(n.startswith('feature/sniper/impl/src/') for n in added)
    s=state(label);doc=load('documentation-baseline.json')
    checks=dict(head_unchanged=(LEAF/'baseline-head.txt').read_bytes()==(ROOT/s['head']['path']).read_bytes(),index_unchanged=s['index']==load('baseline.json')['git_index'],shared_indexes_unchanged=s['shared_indexes']==doc['state']['shared_indexes'],staged_unchanged=(LEAF/'baseline-staged.patch').read_bytes()==(ROOT/s['staged']['path']).read_bytes(),docphase_unstaged_unchanged=(ROOT/doc['state']['unstaged']['path']).read_bytes()==(ROOT/s['unstaged']['path']).read_bytes())
    assert all(checks.values())
    for r in doc['preexisting_owned']:assert pin(ROOT/r['path'])==r
    return dict(status='PASS',state=s,inherited_count=len(a),unchanged_inherited=len(a)-len(changes)-len(missing),modified_inherited=changes,missing_inherited=missing,added_outside_owned_leaf=added,checks=checks,preexisting_owned_unchanged=True,unstaged_scope='Authorized elapsed production/test diff differs from implementation baseline; documentation phase preserves it byte-exact.',external_pins=[pin(ROOT/n) for n in sorted((set(expected)-{deleted})|set(added)|{INDEX})])

mode=sys.argv[1]
if mode=='prepare':
    save('documentation-baseline.json',dict(state=state('doc-start'),preexisting_owned=[pin(p) for p in sorted(LEAF.rglob('*')) if p.is_file() and p.name!='finalize_docs.py']))
    save('native-archive-verification.json',verify_native())
    save('parent-review-provenance.json',dict(original_mailbox_bytes='UNAVAILABLE',transport='Parent-transcribed task assignment; no verbatim reviewer mailbox artifact available',review='Parent reports independent source review PASS without blockers; doc maintainer independently checks archived native/source evidence.',accepted_policy='Elapsed running includes background delays, preserves paused fractions; monotonic action-time deadline; ceiling seconds; reset90 and zero remains0; W18/header/stage.timeLimit unchanged.',qualification='Independent review is reported parent provenance, not a reconstructed original reviewer message.'))
    save('restart-handoff.json',dict(status='COMPLETE_BOUNDED_ELAPSED_COUNTDOWN',green='56 PASS normal named runner, no DI bypass',red='11 cases,5 failing elapsed assertions,6 compatibility passes',feature_contract='Current W24 append deferred to final parent consolidation; old tick paragraph is historical and superseded by this checkpoint.',remaining=['APP02/U07 safe retry plus global velocity overflow','H04 desktop fresh-owner restore','B13 docs','U19/U24 copy','Final consolidation'],source_publication='STALE; LAST after remaining software writes',physical='DEFERRED',scientific_accuracy='NOT_ASSESSED',performance='NOT_ASSESSED',protected='A04/W11/W20 STOPPED3 unchanged; frozen packets unchanged',prohibited='No commits/devices/ARTEMIS/cache deletion/reset',external_pins='Freeze-time historical identities; future authorized partial-save work may update existing VM/graph tests. Exact sources retained in GREEN ZIPs.'))
    for n in ['documentation-gates.json','freeze-verification.json','final-preservation.json']:save(n,dict(status='PREPARED; pending actual checks'))
    print('Prepared verification, provenance and restart records')
elif mode=='indexes':
    sys.path.insert(0,str(ROOT/'scripts/okf'));api=runpy.run_path(str(ROOT/'scripts/okf/okf.py'),run_name='elapsed_index')
    bundle=ROOT/'docs';issues,concepts=api['inspect'](bundle,ROOT,'spec');changed=[]
    for d in sorted({bundle,*(p.parent for p in concepts)},key=str):
        p=d/'index.md';content=api['render_index'](bundle,d,concepts)
        if not p.exists() or p.read_text(encoding='utf-8')!=content:
            assert p in [LEAF/'index.md',ROOT/INDEX],p
            p.write_text(content,encoding='utf-8',newline='\n');changed.append(pin(p))
    save('index-generation.json',dict(renderer='Unchanged OKF render_index',changed=changed));print('Indexes generated')
elif mode=='preserve':save('final-preservation.json',preserve('final'),True);print('Preservation PASS')
elif mode=='gates':
    rows=[]
    for label,cmd in [('verify-docs',[PS,'-NoProfile','-ExecutionPolicy','Bypass','-Command','& ./scripts/agent/verify_docs.ps1']),('verify-okf',[PS,'-NoProfile','-ExecutionPolicy','Bypass','-Command','& ./scripts/agent/verify_okf.ps1']),('indexes-check',[str(ROOT/'.venv-docs/Scripts/python.exe'),'-B','scripts/okf/okf.py','indexes','--bundle','docs','--check'])]:
        r=subprocess.run(cmd,cwd=ROOT,capture_output=True)
        for c in ['stdout','stderr']:
            getattr(r,c).decode('utf-8')
            with (LEAF/(label+'.'+c+'.txt')).open('xb') as f:f.write(getattr(r,c))
        rows.append(dict(command=cmd,exit=r.returncode,streams=[pin(LEAF/(label+'.'+c+'.txt')) for c in ['stdout','stderr']]))
        print(label,r.returncode,flush=True)
    save('documentation-gates.json',dict(status='PASS' if all(r['exit']==0 for r in rows) else 'FAIL',gates=rows,capture='subprocess.run capture_output; logs written only after process exits',helper='NOT_RUN: no shared helper changed',strings='NOT_RUN: no resource changed',native_reruns='NOT_RUN during documentation phase'),True)
    assert all(r['exit']==0 for r in rows)
elif mode=='freeze':
    assert load('documentation-gates.json')['status']=='PASS';verify_native()
    p=preserve('freeze');assert p['external_pins']==load('final-preservation.json')['external_pins']
    save('freeze-verification.json',dict(status='PASS',preservation=p,native_archive_verification='PASS',owned_boundary='Manifest and sidecar excluded from self records',no_repository_writes_after_manifest=True),True)
    owned=[pin(p) for p in sorted(LEAF.rglob('*')) if p.is_file() and p.name not in ['manifest.json','manifest.sha256']];external=p['external_pins']
    save('manifest.json',dict(schema_version=1,status='COMPLETE_BOUNDED_ELAPSED_COUNTDOWN',owned=owned,external=external,external_scope='Freeze-time historical current source/global-index identities; GREEN source ZIPs preserve exact payloads for future authorized source supersession.',green_cases=56,red_cases=11,red_failures=5,science='NOT_ASSESSED',performance='NOT_ASSESSED'))
    h=sha((LEAF/'manifest.json').read_bytes());(LEAF/'manifest.sha256').write_text(h+'  manifest.json\n',encoding='ascii')
    for r in owned+external:assert pin(ROOT/r['path'])==r
    assert load('manifest.json')['owned']==owned and (LEAF/'manifest.sha256').read_text().split()[0]==h
    print(json.dumps(dict(status='FROZEN_VERIFIED',owned=len(owned),external=len(external),total=len(owned)+len(external),manifest_sha256=h)))
else:raise ValueError(mode)
