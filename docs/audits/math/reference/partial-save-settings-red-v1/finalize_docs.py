"""Freeze tests-only RED evidence. No application/native execution or source mutations."""
import datetime,hashlib,json,runpy,struct,subprocess,sys,zipfile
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
OVERFLOW='core/domain/src/test/java/com/eli/ballisticspec/domain/usecase/GlobalVelocityOverflowFailurePolicyTest.kt'
def native_verify():
    rows=[]
    attempts=[('red-attempt1',9,7),('selection-red-attempt1',4,4),('save-red-attempt1',1,1),('delete-red-attempt1',2,2),('settings-overflow-red-attempt1',1,1),('overflow-red-attempt1',7,4),('overflow-red-attempt2',7,3)]
    for name,total,failed in attempts:
        pre=load(name+'-prelaunch.json');run=load(name+'-execution.json');assert run['runner_exit']==1 and run['xml']['fresh'] and run['source_pins_unchanged'] and run['preservation_pass']
        assert pre['source_pins']==run['post_source_pins'] and pin(ROOT/pre['source_archive']['path'])==pre['source_archive']
        with zipfile.ZipFile(ROOT/pre['source_archive']['path']) as z:
            assert len(z.namelist())==len(set(z.namelist()))==len(pre['source_pins']) and set(z.namelist())=={r['path'] for r in pre['source_pins']}
            historical=[]
            for r in pre['source_pins']:
                b=z.read(r['path']);assert len(b)==r['bytes'] and sha(b)==r['sha256']
                if pin(ROOT/r['path'])!=r:historical.append(r['path'])
            assert set(historical)<={OVERFLOW},historical
        row=run['xml'];assert pin(ROOT/row['pin']['path'])==row['pin'];tree=ET.parse(ROOT/row['pin']['path']).getroot()
        assert [int(tree.attrib[k]) for k in ['tests','failures','errors','skipped']]==[total,failed,0,0]
        assert dict(tree.attrib)==row['suite'] and [dict(t.attrib) for t in tree.findall('testcase')]==row['cases']
        assert datetime.datetime.fromisoformat(run['started_utc'])<=datetime.datetime.fromisoformat(tree.attrib['timestamp'])<=datetime.datetime.fromisoformat(run['finished_utc'])
        for c in ['system-out','system-err']:assert (LEAF/(name+'-'+c+'.txt')).read_bytes()==(tree.findtext(c) or '').encode()
        for c in run['closed_stream_copies']:assert pin(ROOT/c['closed_copy']['path'])==c['closed_copy'] and c['copy_matches_temp']
        assert load(name+'-before-inventory.json')==load(name+'-after-inventory.json')
        rows.append(dict(attempt=name,tests=total,failures=failed,runner_exit=1,timestamp=tree.attrib['timestamp'],archive=pre['source_archive'],xml=row['pin'],historical_source_differences=historical))
    correction=load('overflow-oracle-correction-review.json');assert correction['only_literal_change'] and correction['prior_captures_changed']==[] and correction['outcome']=='PASS'
    with zipfile.ZipFile(LEAF/'overflow-red-attempt1-sources.zip') as z:old=z.read(OVERFLOW)
    current=(ROOT/OVERFLOW).read_bytes();assert old.count(b'304.8')==1 and current==old.replace(b'304.8',b'304.80002')
    factor=struct.unpack('f',struct.pack('f',0.3048))[0];converted=struct.unpack('f',struct.pack('f',1000.0*factor))[0]
    assert converted==304.8000183105469 and struct.pack('f',converted).hex().upper()=='67669843'
    assert rows[-1]['xml']['sha256']=='16D4F12AB1BC3E27547F8F45A9FB3C5B9ECC2F1F1CF673F7765E0F2091DB7AD9'
    return dict(status='PASS',attempts=rows,latest_six_selectors=dict(tests=24,policy_failures=18,compatibility_passes=6,errors=0,skips=0),original_overflow='7/4 includes one INVALID_ORACLE; retained historical capture, excluded from latest total',oracle_correction='Exact single expected literal; independent stdlib binary32 proof PASS',limits='Closed stream pins verified; SYSTEMTEMP reread NOT_RUN; copy_matches_temp original capture observation. Full Gradle streams UNAVAILABLE. Wrapper completion is not native success. No native reruns.')
def preserve(label):
    base=load('baseline.json');a={r['path']:r for r in base['inherited_regular_files']};b={r['path']:r for r in inventory()}
    changed=[n for n in a if a[n]!=b.get(n)];added=sorted(set(b)-set(a));assert changed==[INDEX] and not(set(a)-set(b))
    assert len(a)==12570 and len(added)==7 and all('/src/test/' in n and n.endswith('.kt') for n in added)
    expansion=load('expansion-baseline.json');e={r['path']:r for r in expansion['inherited_regular_files']};assert len(e)==12571 and [n for n in e if e[n]!=b.get(n)]==[INDEX]
    s=state(label);checks={k:(ROOT/base['state'][k]['path']).read_bytes()==(ROOT/s[k]['path']).read_bytes() for k in ['head','staged','unstaged']}
    checks.update(index=s['index']==base['state']['index'],shared_indexes=s['shared_indexes']==base['state']['shared_indexes']);assert all(checks.values())
    for r in load('documentation-baseline.json')['preexisting_owned']:assert pin(ROOT/r['path'])==r
    return dict(status='PASS',state=s,original_inherited_count=len(a),original_unchanged=12569,expansion_inherited_count=len(e),expansion_unchanged=12570,modified_inherited=changed,missing=[],added_outside_leaf=added,checks=checks,preexisting_owned_unchanged=True,external_pins=[pin(ROOT/n) for n in added+[INDEX]])
mode=sys.argv[1]
if mode=='prepare':
    if not (LEAF/'documentation-baseline.json').exists():save('documentation-baseline.json',dict(state=state('doc-start'),preexisting_owned=[pin(p) for p in sorted(LEAF.rglob('*')) if p.is_file() and p.name!='finalize_docs.py']))
    save('native-archive-verification.json',native_verify())
    save('parent-review-provenance.json',dict(original_mailbox_bytes='UNAVAILABLE',transport='Parent-transcribed bounded assignment',policy='Report partial failures and allow safe retry through existing stores; no rollback selected; validate global velocity overflow before writes',authority='Regression-first tests only; future repair requires separate grant; no feature completion claimed'))
    save('restart-handoff.json',dict(status='COMPLETE_BOUNDED_RED_CHECKPOINT',feature='NOT_IMPLEMENTED',next='Independent review and separately authorized repair of partial-save/error/retry/global-velocity policies; preserve exact RED assertions and old captures',remaining=['APP02/U07 repair and GREEN protection','H04 desktop fresh-owner restore','B13 docs','U19/U24 copy','Final consolidation'],source_publication='STALE; LAST',physical='DEFERRED',science='NOT_ASSESSED',performance='NOT_ASSESSED',protected='A04/W11/W20 STOPPED3 unchanged',external_scope='Current test/global-index identities are historical freeze pins; source ZIPs retain exact payloads for future authorized compatibility changes',application_contracts='Deferred to final parent consolidation',prohibited='No commits/devices/ARTEMIS/cache deletion/reset'))
    for n in ['documentation-gates.json','final-preservation.json','freeze-verification.json']:save(n,dict(status='PREPARED; actual check pending'))
    print('Prepared RED archive verification and handoff')
elif mode=='indexes':
    sys.path.insert(0,str(ROOT/'scripts/okf'));api=runpy.run_path(str(ROOT/'scripts/okf/okf.py'),run_name='red_index');bundle=ROOT/'docs';_,concepts=api['inspect'](bundle,ROOT,'spec');rows=[]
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
    save('documentation-gates.json',dict(status='PASS' if all(r['exit']==0 for r in rows) else 'FAIL',gates=rows,capture='subprocess.run capture_output; writes after exit only',helper='NOT_RUN: no shared helper changes',strings='NOT_RUN: no resource changes',native_reruns='NOT_RUN during docs'),True);assert all(r['exit']==0 for r in rows)
elif mode=='freeze':
    assert load('documentation-gates.json')['status']=='PASS';native_verify();p=preserve('freeze');assert p['external_pins']==load('final-preservation.json')['external_pins']
    save('freeze-verification.json',dict(status='PASS',preservation=p,native_archive='PASS',boundary='Manifest and digest sidecar excluded from owned records',no_repository_writes_after_manifest=True),True)
    owned=[pin(p) for p in sorted(LEAF.rglob('*')) if p.is_file() and p.name not in ['manifest.json','manifest.sha256']];external=p['external_pins']
    save('manifest.json',dict(schema_version=1,status='COMPLETE_BOUNDED_RED_CHECKPOINT',owned=owned,external=external,external_scope='Historical freeze-time current test and global-index identities; exact source payloads retained in ZIPs',latest_tests=24,policy_failures=18,compatibility_passes=6,feature='NOT_IMPLEMENTED',science='NOT_ASSESSED',performance='NOT_ASSESSED'))
    h=sha((LEAF/'manifest.json').read_bytes());(LEAF/'manifest.sha256').write_text(h+'  manifest.json\n',encoding='ascii')
    for r in owned+external:assert pin(ROOT/r['path'])==r
    assert (LEAF/'manifest.sha256').read_text().split()[0]==h
    print(json.dumps(dict(status='FROZEN_VERIFIED',owned=len(owned),external=len(external),records=len(owned)+len(external),manifest_sha256=h)))
else:raise ValueError(mode)
