"""Bounded cancellation GREEN evidence: normal named runner, retained SYSTEMTEMP live streams."""
import datetime,hashlib,json,subprocess,sys,tempfile,time,zipfile
from pathlib import Path
import xml.etree.ElementTree as ET

ROOT=Path.cwd();LEAF=Path(__file__).resolve().parent;REL=LEAF.relative_to(ROOT).as_posix()+'/'
DOMAIN='core/domain/src/main/java/com/eli/ballisticspec/domain/'
PRODUCTION=[DOMAIN+n for n in ['util/SniperBallisticsSolver.kt','util/VectorBallisticsEngine.kt','util/MonteCarloWezSimulator.kt',
                              'usecase/CalculateSniperSolutionUseCase.kt','usecase/SimulateWezHitProbabilityUseCase.kt','usecase/ValidateTrajectoryTruingUseCase.kt']]
TESTBASE='core/domain/src/test/java/com/eli/ballisticspec/domain/util/'
PROTECTED={TESTBASE+'SniperCooperativeCancellationTest.kt':'FAB9F78F70E6C71282C8FE202B3119CEA9B35A01569CC445323A61F24ED1F494',
           TESTBASE+'WezCooperativeCancellationTest.kt':'1E6871DEA53B61CC2CF891B202D7BE82605F55E46AFA1750DBFE673BA0FB5729',
           'core/domain/src/test/resources/cooperative-cancellation/uncancelled-v1.json':'804D346619C1537FB87604EEC7F71D0898997EFB4BFFFDB90D4D6A9AB0DDBD31'}
def digest(b):return hashlib.sha256(b).hexdigest().upper()
def pin(p):
    b=p.read_bytes();return dict(path=p.relative_to(ROOT).as_posix(),bytes=len(b),sha256=digest(b))
def save(n,v):
    with (LEAF/n).open('x',encoding='utf-8',newline='\n') as f:json.dump(v,f,indent=2);f.write('\n')
def git(*args):return subprocess.check_output(['git',*args],cwd=ROOT)
def inventory():
    names=sorted(set(git('ls-files','-c','-o','--exclude-standard','-z').decode().split('\0')))
    return [pin(ROOT/n) for n in names if n and not n.startswith(REL) and (ROOT/n).is_file() and not (ROOT/n).is_symlink()]
def state(label):
    result={}
    for n,b in {'head':git('rev-parse','HEAD'),'status':git('status','--porcelain=v1'),
                'status-all':git('status','--porcelain=v1','--untracked-files=all'),
                'staged':git('diff','--cached','--binary','--no-ext-diff'),
                'unstaged':git('diff','--binary','--no-ext-diff')}.items():
        p=LEAF/(label+'-'+n+('.patch' if n in ['staged','unstaged'] else '.txt'))
        with p.open('xb') as f:f.write(b)
        result[n]=pin(p)
    result['index']=pin(ROOT/'.git/index')
    result['shared_indexes']=[pin(p) for p in sorted((ROOT/'.git').glob('sharedindex.*'))]
    return result
def protected():
    for p,h in PROTECTED.items():assert pin(ROOT/p)['sha256']==h,p
def source_paths(selector):
    names=PRODUCTION+list(PROTECTED)+['core/domain/build.gradle.kts','core/model/build.gradle.kts',
        'gradle/libs.versions.toml','gradle.properties','settings.gradle.kts','scripts/agent/run_test.ps1','scripts/agent/common.ps1',
        REL+'native-whitelist.json']
    paths={ROOT/n for n in names}|set(LEAF.glob('*.py'))|set((ROOT/'core/domain/src/main').rglob('*.kt'))|set((ROOT/'core/model/src/main').rglob('*.kt'))
    paths.update(p for p in (ROOT/'core/domain/src/test/resources').rglob('*') if p.is_file())
    for base in ['core/domain/src/test','feature/sniper/impl/src/test']:
        paths.update(p for p in (ROOT/base).rglob('*.kt') if p.stem==selector.split('.')[-1])
    return sorted(paths)

mode=sys.argv[1]
if mode=='baseline':
    protected()
    index=ROOT/'docs/audits/math/reference/index.md'
    with (LEAF/'baseline-reference-index.md.snapshot').open('xb') as f:f.write(index.read_bytes())
    with zipfile.ZipFile(LEAF/'original-six-production.zip','x',compression=zipfile.ZIP_DEFLATED) as z:
        for n in PRODUCTION:z.write(ROOT/n,n)
    save('baseline.json',dict(utc=datetime.datetime.now(datetime.timezone.utc).isoformat(),state=state('baseline'),
        inherited_regular_files=inventory(),only_exclusion=REL,production=[pin(ROOT/n) for n in PRODUCTION],
        protected=[pin(ROOT/n) for n in PROTECTED],prior_reference_index=pin(index),original_archive=pin(LEAF/'original-six-production.zip')))
    print('Complete baseline preserved before production writes')
elif mode=='preserve':
    protected();label=sys.argv[2]
    old=json.loads((LEAF/'baseline.json').read_text());a={r['path']:r for r in old['inherited_regular_files']};b={r['path']:r for r in inventory()}
    changed=[n for n in a if a[n]!=b.get(n)];added=[n for n in b if n not in a]
    s=state(label)
    row=dict(state=s,inherited_count=len(a),current_count=len(b),changed=changed,added=added,
        only_authorized_six_changed=set(changed)==set(PRODUCTION) and not added,
        head_unchanged=(LEAF/'baseline-head.txt').read_bytes()==(LEAF/(label+'-head.txt')).read_bytes(),
        index_unchanged=old['state']['index']==s['index'],shared_indexes_unchanged=old['state']['shared_indexes']==s['shared_indexes'],
        staged_unchanged=(LEAF/'baseline-staged.patch').read_bytes()==(LEAF/(label+'-staged.patch')).read_bytes(),
        production=[pin(ROOT/n) for n in PRODUCTION],protected=[pin(ROOT/n) for n in PROTECTED])
    save(label+'-preservation.json',row);print(json.dumps({k:v for k,v in row.items() if k not in ['state','production','protected']}))
elif mode=='run':
    protected();attempt,selector=sys.argv[2:4]
    whitelist=json.loads((LEAF/'native-whitelist.json').read_text())
    assert selector in whitelist,selector
    assert attempt.replace('-','').isalnum() and not any(LEAF.glob(attempt+'-*'))
    config=whitelist[selector];paths=source_paths(selector);before=[pin(p) for p in paths]
    with zipfile.ZipFile(LEAF/(attempt+'-sources.zip'),'x',compression=zipfile.ZIP_DEFLATED) as z:
        for p in paths:z.write(p,p.relative_to(ROOT).as_posix())
    xmlpath=ROOT/(config['module_path']+'/build/test-results/testDebugUnitTest/TEST-'+config['class']+'.xml')
    prior=pin(xmlpath) if xmlpath.exists() else None
    cmd=[r'C:\Windows\System32\WindowsPowerShell\v1.0\powershell.exe','-NoProfile','-ExecutionPolicy','Bypass','-Command',
         '& ./scripts/agent/run_test.ps1 -Module '+config['module']+' -Class '+config['class']+' -q']
    live=Path(tempfile.mkdtemp(prefix='ballisticspec_cancellation_green_'))
    start=datetime.datetime.now(datetime.timezone.utc);epoch=time.time()
    save(attempt+'-prelaunch.json',dict(command=cmd,started_utc=start.isoformat(),source_pins=before,
        source_archive=pin(LEAF/(attempt+'-sources.zip')),prior_xml=prior,live_stream_directory=str(live),cleanup='NONE; retain system-temp directory, daemon handles may linger'))
    with (live/'stdout').open('xb') as out,(live/'stderr').open('xb') as err:
        result=subprocess.run(cmd,cwd=ROOT,stdout=out,stderr=err)
    copies=[]
    for channel in ['stdout','stderr']:
        data=(live/channel).read_bytes();target=LEAF/(attempt+'-runner.'+channel+'.txt')
        with target.open('xb') as f:f.write(data)
        copies.append(dict(channel=channel,source_temp=str(live/channel),closed_copy=pin(target),copy_matches_temp=target.read_bytes()==data))
    xml=None
    if xmlpath.exists():
        raw=xmlpath.read_bytes();tree=ET.fromstring(raw)
        stamp=datetime.datetime.fromisoformat(tree.attrib['timestamp']).replace(tzinfo=datetime.timezone.utc)
        fresh=pin(xmlpath)!=prior and xmlpath.stat().st_mtime>=epoch-2 and stamp>=start-datetime.timedelta(seconds=2)
        dest=LEAF/(attempt+'-native.xml')
        with dest.open('xb') as f:f.write(raw)
        xml=dict(fresh=fresh,pin=pin(dest),suite=dict(tree.attrib),cases=[dict(t.attrib) for t in tree.findall('testcase')])
        for channel in ['system-out','system-err']:
            with (LEAF/(attempt+'-'+channel+'.txt')).open('x',encoding='utf-8',newline='') as f:f.write(tree.findtext(channel) or '')
    after=[pin(p) for p in paths];protected()
    passed=result.returncode==0 and xml and xml['fresh'] and int(xml['suite']['tests'])>0 and all(xml['suite'][k]=='0' for k in ['failures','errors','skipped']) and before==after
    row=dict(command=cmd,runner_exit=result.returncode,started_utc=start.isoformat(),finished_utc=datetime.datetime.now(datetime.timezone.utc).isoformat(),
        xml=xml,source_pins_unchanged=before==after,post_source_pins=after,closed_stream_copies=copies,
        live_stream_directory=str(live),cleanup='NONE; retained',outcome='PASS' if passed else 'NOT_PASS',
        full_gradle_streams='UNAVAILABLE: normal runner exposes bounded excerpts')
    save(attempt+'-execution.json',row);print(json.dumps({k:v for k,v in row.items() if k!='post_source_pins'}))
else:raise ValueError(mode)
