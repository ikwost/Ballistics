"""Bounded documentation checkpoint; no application writes or native app runs."""
import datetime
import hashlib
import json
import re
import subprocess
import sys
import zipfile
from pathlib import Path
import xml.etree.ElementTree as ET

ROOT = Path.cwd()
LEAF = Path(__file__).resolve().parent
REL = LEAF.relative_to(ROOT).as_posix() + '/'
TESTBASE = 'core/domain/src/test/java/com/eli/ballisticspec/domain/util/'
TESTS = [TESTBASE+n+'.kt' for n in ('SniperCooperativeCancellationTest','WezCooperativeCancellationTest')]
FIXTURE = 'core/domain/src/test/resources/cooperative-cancellation/uncancelled-v1.json'
INDEX = 'docs/audits/math/reference/index.md'
OWNED_EXTERNAL = TESTS+[FIXTURE]

def sha(data): return hashlib.sha256(data).hexdigest().upper()
def pin(p):
    data=p.read_bytes()
    return {'path':p.relative_to(ROOT).as_posix(),'bytes':len(data),'sha256':sha(data)}
def load(name): return json.loads((LEAF/name).read_text(encoding='utf-8'))
def save(name,data,replace=False):
    with (LEAF/name).open('w' if replace else 'x',encoding='utf-8',newline='\n') as f:
        json.dump(data,f,indent=2); f.write('\n')
def git(*args): return subprocess.check_output(['git',*args],cwd=ROOT)
def run_capture(name,cmd):
    started=datetime.datetime.now(datetime.timezone.utc).isoformat()
    result=subprocess.run(cmd,cwd=ROOT,capture_output=True)
    # Only closed subprocess streams are published under docs.
    for channel,data in [('stdout',result.stdout),('stderr',result.stderr)]:
        with (LEAF/(name+'-'+channel+'.txt')).open('xb') as f:f.write(data)
    record={'command':cmd,'started_utc':started,'finished_utc':datetime.datetime.now(datetime.timezone.utc).isoformat(),
            'native_exit':result.returncode,'streams':[pin(LEAF/(name+'-'+s+'.txt')) for s in ('stdout','stderr')],
            'capture':'subprocess.run(capture_output=True); files created only after process exit'}
    save(name+'-execution.json',record,replace=True)
    return record
def all_regular():
    names=sorted(set(git('ls-files','-c','-o','--exclude-standard','-z').decode().split('\0')))
    return [pin(ROOT/n) for n in names if n and not n.startswith(REL)
            and n not in OWNED_EXTERNAL and n != TESTBASE+'CooperativeCancellationCompatibilityCaptureTest.kt'
            and (ROOT/n).is_file() and not (ROOT/n).is_symlink()]

mode=sys.argv[1]
if mode=='inspect':
    before=[pin(p) for p in sorted(LEAF.iterdir()) if p.is_file()]
    save('doc-phase-entry.json',{'utc':datetime.datetime.now(datetime.timezone.utc).isoformat(),'artifacts':before,
         'scope':'Only this leaf and generated global reference index writable; inherited artifacts preserved'})
    rows=[]
    for name in ('capture-attempt1','sniper-red-attempt1','wez-red-attempt1','sniper-forward2-primary-red-attempt2','sniper-red-attempt2','wez-red-attempt2'):
        e=load(name+'-execution.json'); p=load(name+'-prelaunch.json')
        data=(LEAF/(name+'-native.xml')).read_bytes(); tree=ET.fromstring(data)
        assert pin(LEAF/(name+'-native.xml'))==e['xml']['pin'] and e['xml']['fresh']
        assert dict(tree.attrib)==e['xml']['suite'] and e['source_pins_unchanged']
        assert p['source_pins']==e['post_source_pins']
        assert pin(LEAF/(name+'-sources.zip'))==p['archive']
        with zipfile.ZipFile(LEAF/(name+'-sources.zip')) as z:
            assert len(z.namelist())==len(set(z.namelist()))
            for source in p['source_pins']:
                archived=z.read(source['path'])
                assert len(archived)==source['bytes'] and sha(archived)==source['sha256']
        cases=[{'name':t.attrib['name'],'failure':None if t.find('failure') is None else t.find('failure').attrib} for t in tree.findall('testcase')]
        rows.append({'attempt':name,'runner_exit':e['runner_exit'],'fresh':True,'native_xml':pin(LEAF/(name+'-native.xml')),
                    'suite':dict(tree.attrib),'source_archive_and_pre_post_pins':'PASS','cases':cases})
    extract=load('fixture-extraction.json')
    raw=(LEAF/'uncancelled-original-payload.json.snapshot').read_bytes()
    out=(LEAF/'capture-attempt1-system-out.txt').read_bytes()
    payload=[line[len(extract['marker']):].rstrip(b'\r\n') for line in out.splitlines(keepends=True) if line.startswith(extract['marker'].encode())]
    assert payload==[raw] and (ROOT/FIXTURE).read_bytes()==raw
    assert pin(ROOT/FIXTURE)==extract['current_resource']
    final_sniper=(LEAF/'sniper-red-attempt2-system-out.txt').read_text()
    markers=final_sniper.splitlines()
    assert len(markers)==12 and all('marker=true phaseSteps=32' in m for m in markers)
    extra=[int(re.search(r'afterCancel=(\d+)',m).group(1)) for m in markers]
    assert min(extra)==1129 and max(extra)==27668
    assert 'OutOfMemory' not in (LEAF/'sniper-red-attempt2-native.xml').read_text()
    assert not (ROOT/(TESTBASE+'CooperativeCancellationCompatibilityCaptureTest.kt')).exists()
    save('evidence-verification.json',{'status':'PASS','runs':rows,'fixture_exact_single_payload_extraction':True,
         'fixture_pin':pin(ROOT/FIXTURE),'current_tests':[pin(ROOT/n) for n in TESTS],
         'final_sniper_markers':12,'final_sniper_extra_work_range':[min(extra),max(extra)],
         'final_actual_work_defect_reproductions':14,'final_compatibility_passes':2,
         'historical_helper_pins':'Verified in each archived context; not assumed equal to later helper revisions',
         'application_tests_executed_by_documentation_phase':0,'scientific_accuracy':'NOT_ASSESSED'})
    print('Evidence verification PASS: six captures/archive contexts, fixture identity, 12 final sniper markers')
elif mode=='indexes':
    print(json.dumps(run_capture('index-generation',[str(ROOT/'.venv-docs/Scripts/python.exe'),'-B','scripts/okf/okf.py','indexes','--bundle','docs'])))
elif mode=='gates':
    for name,script in [('verify-docs','verify_docs.ps1'),('verify-okf','verify_okf.ps1')]:
        record=run_capture(name,[r'C:\Windows\System32\WindowsPowerShell\v1.0\powershell.exe','-NoProfile','-ExecutionPolicy','Bypass','-Command','& ./scripts/agent/'+script])
        print(name,record['native_exit'])
elif mode=='preserve':
    base=load('baseline.json'); now=all_regular()
    a={r['path']:r for r in base['inherited_regular_files']}; b={r['path']:r for r in now}
    changed=[n for n in a if n in b and a[n]!=b[n]]; missing=sorted(a.keys()-b.keys()); added=sorted(b.keys()-a.keys())
    states={}
    for key,args,ext in [('head',['rev-parse','HEAD'],'.txt'),('status',['status','--porcelain=v1'],'.txt'),
           ('status-all',['status','--porcelain=v1','--untracked-files=all'],'.txt'),
           ('staged',['diff','--cached','--binary','--no-ext-diff'],'.patch'),('unstaged',['diff','--binary','--no-ext-diff'],'.patch')]:
        p=LEAF/('final-'+key+ext)
        with p.open('xb') as f:f.write(git(*args))
        states[key]=pin(p)
    states['index']=pin(ROOT/'.git/index'); states['shared_indexes']=[pin(p) for p in sorted((ROOT/'.git').glob('sharedindex.*'))]
    retained=load('doc-phase-entry.json')['artifacts']
    for r in retained:assert pin(ROOT/r['path'])==r
    check={'status':'PASS','inherited_count':len(a),'current_count':len(b),'changed':changed,'missing':missing,'added':added,
           'only_permitted_change':INDEX,'unchanged_inherited_files':len(a)-len(changed),
           'prior_reference_index_archived_exactly':sha((LEAF/'baseline-reference-index.md.snapshot').read_bytes())==a[INDEX]['sha256'],
           'head_unchanged':(LEAF/'baseline-head.txt').read_bytes()==(LEAF/'final-head.txt').read_bytes(),
           'index_unchanged':states['index']==base['state']['index'],'shared_indexes_unchanged':states['shared_indexes']==base['state']['shared_indexes'],
           'staged_diff_unchanged':(LEAF/'baseline-staged.patch').read_bytes()==(LEAF/'final-staged.patch').read_bytes(),
           'unstaged_diff_unchanged':(LEAF/'baseline-unstaged.patch').read_bytes()==(LEAF/'final-unstaged.patch').read_bytes(),
           'unstaged_diff_qualification':'Git diff excludes untracked packet and untracked new tests/fixture; all inherited regular files compared separately',
           'earlier_owned_artifacts_unchanged':len(retained),'state':states,'current_owned_external':[pin(ROOT/n) for n in OWNED_EXTERNAL]}
    assert changed==[INDEX] and not missing and not added
    assert all(check[k] for k in ['prior_reference_index_archived_exactly','head_unchanged','index_unchanged','shared_indexes_unchanged','staged_diff_unchanged','unstaged_diff_unchanged'])
    save('final-preservation.json',check)
    print(json.dumps({k:v for k,v in check.items() if k not in ('state','current_owned_external')}))
elif mode=='freeze':
    assert load('verify-docs-execution.json')['native_exit']==0 and load('verify-okf-execution.json')['native_exit']==0
    assert load('final-preservation.json')['status']=='PASS'
    assert load('restart-handoff.json')['status']=='COMPLETE_BOUNDED_CANCELLATION_RED'
    archive=LEAF/'final-owned-sources.zip'
    with zipfile.ZipFile(archive,'x',compression=zipfile.ZIP_DEFLATED) as z:
        for n in OWNED_EXTERNAL:z.write(ROOT/n,n)
    rows=[pin(p) for p in sorted(LEAF.rglob('*')) if p.is_file() and p.name not in ('manifest.json','manifest.sha256')]
    external=[pin(ROOT/n) for n in OWNED_EXTERNAL+[INDEX]]
    save('manifest.json',{'schema_version':1,'status':'COMPLETE_BOUNDED_CANCELLATION_RED','owned_artifacts':rows,
         'owned_artifact_count':len(rows),'current_external_pins':external,'external_pin_count':len(external),
         'self_exclusion':'manifest.json and manifest.sha256 excluded to avoid self-reference',
         'meaning':'14 expected actual-work RED defects plus 2 compatibility PASS; product GREEN not claimed'})
    manifest=pin(LEAF/'manifest.json')
    with (LEAF/'manifest.sha256').open('x',encoding='ascii',newline='\n') as f:f.write(manifest['sha256']+'  manifest.json\n')
    for r in rows+external:assert pin(ROOT/r['path'])==r
    assert (LEAF/'manifest.sha256').read_text().split()[0]==sha((LEAF/'manifest.json').read_bytes())
    print(json.dumps({'manifest':manifest,'owned_artifact_count':len(rows),'external_pin_count':len(external),'verification':'PASS; no more packet writes'}))
else:raise ValueError(mode)
