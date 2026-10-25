"""Task-owned immutable cancellation evidence. No production writes or build bypass."""
import datetime, hashlib, json, subprocess, sys, time, zipfile
from pathlib import Path
import xml.etree.ElementTree as ET

ROOT = Path.cwd()
LEAF = Path(__file__).resolve().parent
REL = LEAF.relative_to(ROOT).as_posix() + '/'
BASE = 'core/domain/src/test/java/com/eli/ballisticspec/domain/util/'
TESTS = [BASE + n + '.kt' for n in ['SniperCooperativeCancellationTest', 'WezCooperativeCancellationTest']]
CAPTURE = BASE + 'CooperativeCancellationCompatibilityCaptureTest.kt'
FIXTURE = 'core/domain/src/test/resources/cooperative-cancellation/uncancelled-v1.json'
OWNED = TESTS + [CAPTURE, FIXTURE]

def digest(data): return hashlib.sha256(data).hexdigest().upper()
def pin(path):
    data = path.read_bytes()
    return dict(path=path.relative_to(ROOT).as_posix(), bytes=len(data), sha256=digest(data))
def save(name, value):
    with (LEAF/name).open('x', encoding='utf-8', newline='\n') as f:
        json.dump(value, f, indent=2); f.write('\n')
def git(*args): return subprocess.check_output(['git', *args], cwd=ROOT)
def inventory():
    names = sorted(set(git('ls-files', '-c', '-o', '--exclude-standard', '-z').decode().split('\0')))
    return [pin(ROOT/n) for n in names if n and not n.startswith(REL) and n not in OWNED
            and (ROOT/n).is_file() and not (ROOT/n).is_symlink()]
def state(prefix):
    rows = {}
    for name, data in {
        'head': git('rev-parse','HEAD'), 'status':git('status','--porcelain=v1'),
        'status-all':git('status','--porcelain=v1','--untracked-files=all'),
        'staged':git('diff','--cached','--binary','--no-ext-diff'),
        'unstaged':git('diff','--binary','--no-ext-diff')}.items():
        p=LEAF/(prefix+'-'+name+('.patch' if name in ['staged','unstaged'] else '.txt'))
        with p.open('xb') as f: f.write(data)
        rows[name]=pin(p)
    rows['index']=pin(ROOT/'.git/index')
    rows['shared_indexes']=[pin(p) for p in sorted((ROOT/'.git').glob('sharedindex.*'))]
    return rows
def sources():
    names=OWNED + ['core/domain/build.gradle.kts','core/model/build.gradle.kts','gradle/libs.versions.toml',
                  'gradle.properties','settings.gradle.kts','scripts/agent/run_test.ps1','scripts/agent/common.ps1',
                  REL+'capture.py','docs/audits/math/reference/sniper-modal-incline-v1/next-cancellation-plan.json']
    return sorted({ROOT/n for n in names if (ROOT/n).is_file()} | set(LEAF.glob('*.py')) |
                  set((ROOT/'core/domain/src/main').rglob('*.kt')) |
                  set((ROOT/'core/model/src/main').rglob('*.kt')))

mode=sys.argv[1]
if mode=='baseline':
    assert not any((ROOT/n).exists() for n in OWNED)
    index=ROOT/'docs/audits/math/reference/index.md'
    with (LEAF/'baseline-reference-index.md.snapshot').open('xb') as f: f.write(index.read_bytes())
    save('baseline.json',dict(utc=datetime.datetime.now(datetime.timezone.utc).isoformat(),state=state('baseline'),
         inherited_regular_files=inventory(),exclusions=[REL]+OWNED,prior_reference_index=pin(index)))
    print('Baseline preserved')
elif mode=='preserve':
    label=sys.argv[2]
    old=json.loads((LEAF/'baseline.json').read_text())
    now=inventory(); a={x['path']:x for x in old['inherited_regular_files']}; b={x['path']:x for x in now}
    s=state(label)
    row=dict(state=s,inherited_count=len(a),current_count=len(b),unchanged=a==b,
             changed=[n for n in a if a[n]!=b.get(n)],added=[n for n in b if n not in a],
             head_unchanged=(LEAF/'baseline-head.txt').read_bytes()==(LEAF/(label+'-head.txt')).read_bytes(),
             index_unchanged=old['state']['index']==s['index'],
             shared_indexes_unchanged=old['state']['shared_indexes']==s['shared_indexes'],
             staged_unchanged=(LEAF/'baseline-staged.patch').read_bytes()==(LEAF/(label+'-staged.patch')).read_bytes(),
             unstaged_unchanged=(LEAF/'baseline-unstaged.patch').read_bytes()==(LEAF/(label+'-unstaged.patch')).read_bytes())
    save(label+'-preservation.json',row); print(json.dumps({k:v for k,v in row.items() if k!='state'}))
elif mode=='run':
    name, selector=sys.argv[2:4]
    assert name.replace('-','').isalnum() and not any(LEAF.glob(name+'-*'))
    allowed=['CooperativeCancellationCompatibilityCaptureTest','SniperCooperativeCancellationTest','WezCooperativeCancellationTest']
    assert selector.split('.')[0] in allowed
    if selector.split('.')[0]!='CooperativeCancellationCompatibilityCaptureTest': assert (ROOT/FIXTURE).is_file()
    paths=sources(); before=[pin(p) for p in paths]
    with zipfile.ZipFile(LEAF/(name+'-sources.zip'),'x',compression=zipfile.ZIP_DEFLATED) as z:
        for p in paths:z.write(p,p.relative_to(ROOT).as_posix())
    full='com.eli.ballisticspec.domain.util.'+selector
    # Full class is retained separately: a method selector must not alter XML class routing.
    classname=selector.split('.')[0]
    xmlpath=ROOT/('core/domain/build/test-results/testDebugUnitTest/TEST-com.eli.ballisticspec.domain.util.'+classname+'.xml')
    prior=pin(xmlpath) if xmlpath.exists() else None
    cmd=[r'C:\Windows\System32\WindowsPowerShell\v1.0\powershell.exe','-NoProfile','-ExecutionPolicy','Bypass',
         '-Command','& ./scripts/agent/run_test.ps1 -Module :core:domain -Class '+full+' -q']
    start=datetime.datetime.now(datetime.timezone.utc); epoch=time.time()
    save(name+'-prelaunch.json',dict(command=cmd,started_utc=start.isoformat(),source_pins=before,
         archive=pin(LEAF/(name+'-sources.zip')),prior_xml=prior))
    with (LEAF/(name+'-runner.stdout.txt')).open('xb') as out,(LEAF/(name+'-runner.stderr.txt')).open('xb') as err:
        result=subprocess.run(cmd,cwd=ROOT,stdout=out,stderr=err)
    xml=None
    if xmlpath.exists():
        data=xmlpath.read_bytes(); tree=ET.fromstring(data)
        stamp=datetime.datetime.fromisoformat(tree.attrib['timestamp']).replace(tzinfo=datetime.timezone.utc)
        fresh=pin(xmlpath)!=prior and xmlpath.stat().st_mtime>=epoch-2 and stamp>=start-datetime.timedelta(seconds=2)
        with (LEAF/(name+'-native.xml')).open('xb') as f:f.write(data)
        xml=dict(fresh=fresh,pin=pin(LEAF/(name+'-native.xml')),suite=dict(tree.attrib),
                 cases=[dict(t.attrib) for t in tree.findall('testcase')])
        for channel in ['system-out','system-err']:
            with (LEAF/(name+'-'+channel+'.txt')).open('x',encoding='utf-8',newline='') as f:f.write(tree.findtext(channel) or '')
    after=[pin(p) for p in paths]
    row=dict(command=cmd,runner_exit=result.returncode,started_utc=start.isoformat(),
             finished_utc=datetime.datetime.now(datetime.timezone.utc).isoformat(),xml=xml,
             source_pins_unchanged=before==after,post_source_pins=after,
             runner_streams=[pin(LEAF/(name+'-runner.'+n+'.txt')) for n in ['stdout','stderr']],
             full_gradle_streams='UNAVAILABLE: normal runner exposes bounded failure excerpts')
    save(name+'-execution.json',row)
    print(json.dumps({k:v for k,v in row.items() if k not in ['post_source_pins']}))
else:raise ValueError(mode)
