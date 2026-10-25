"""Unique documentation retry and manifest freeze after parent daemon release."""
import datetime
import hashlib
import json
import subprocess
import sys
import zipfile
from pathlib import Path

ROOT=Path.cwd(); LEAF=Path(__file__).resolve().parent
REL=LEAF.relative_to(ROOT).as_posix()+'/'
BASE='core/domain/src/test/java/com/eli/ballisticspec/domain/util/'
EXTERNAL=[BASE+n+'.kt' for n in ['SniperCooperativeCancellationTest','WezCooperativeCancellationTest']]+['core/domain/src/test/resources/cooperative-cancellation/uncancelled-v1.json']
INDEX='docs/audits/math/reference/index.md'
def sha(data):return hashlib.sha256(data).hexdigest().upper()
def pin(p):
    b=p.read_bytes();return dict(path=p.relative_to(ROOT).as_posix(),bytes=len(b),sha256=sha(b))
def load(n):return json.loads((LEAF/n).read_text(encoding='utf-8'))
def save(n,data,replace=False):
    with (LEAF/n).open('w' if replace else 'x',encoding='utf-8',newline='\n') as f:json.dump(data,f,indent=2);f.write('\n')
def git(*args):return subprocess.check_output(['git',*args],cwd=ROOT,stderr=subprocess.PIPE)

if sys.argv[1]=='retry':
    name='verify-docs-attempt2'
    cmd=[r'C:\Windows\System32\WindowsPowerShell\v1.0\powershell.exe','-NoProfile','-ExecutionPolicy','Bypass','-Command','& ./scripts/agent/verify_docs.ps1']
    started=datetime.datetime.now(datetime.timezone.utc).isoformat()
    result=subprocess.run(cmd,cwd=ROOT,capture_output=True)
    for s,data in [('stdout',result.stdout),('stderr',result.stderr)]:
        with (LEAF/(name+'-'+s+'.txt')).open('xb') as f:f.write(data)
    record={'command':cmd,'started_utc':started,'finished_utc':datetime.datetime.now(datetime.timezone.utc).isoformat(),
            'native_exit':result.returncode,'streams':[pin(LEAF/(name+'-'+s+'.txt')) for s in ['stdout','stderr']],
            'capture':'subprocess.run(capture_output=True); publish files only after process exit',
            'first_attempt':'verify-docs-execution.json unchanged; FAIL1 file-sharing conflict',
            'release_provenance':'parent-daemon-stop-provenance.json'}
    save(name+'-execution.json',record,replace=True);print('Documentation retry native exit',result.returncode)
elif sys.argv[1]=='freeze':
    assert load('verify-docs-attempt2-execution.json')['native_exit']==0
    assert load('verify-okf-execution.json')['native_exit']==0
    baseline=load('baseline.json'); a={r['path']:r for r in baseline['inherited_regular_files']}
    names=sorted(set(git('ls-files','-c','-o','--exclude-standard','-z').decode().split('\0')))
    now=[pin(ROOT/n) for n in names if n and not n.startswith(REL) and n not in EXTERNAL+[BASE+'CooperativeCancellationCompatibilityCaptureTest.kt'] and (ROOT/n).is_file() and not (ROOT/n).is_symlink()]
    b={r['path']:r for r in now};changed=[n for n in a if n in b and a[n]!=b[n]]
    assert changed==[INDEX] and set(a)==set(b)
    prior=load('final-preservation.json');state=prior['state']
    for key,args in [('head',['rev-parse','HEAD']),('status',['status','--porcelain=v1']),('staged',['diff','--cached','--binary','--no-ext-diff']),('unstaged',['diff','--binary','--no-ext-diff'])]:
        assert git(*args)==(ROOT/state[key]['path']).read_bytes()
    assert pin(ROOT/'.git/index')==state['index']
    assert [pin(p) for p in sorted((ROOT/'.git').glob('sharedindex.*'))]==state['shared_indexes']
    retained=load('doc-phase-entry.json')['artifacts']
    for r in retained:assert pin(ROOT/r['path'])==r
    evidence=load('evidence-verification.json')
    for r in evidence['current_tests']+[evidence['fixture_pin']]:assert pin(ROOT/r['path'])==r
    assert load('restart-handoff.json')['status']=='COMPLETE_BOUNDED_CANCELLATION_RED'
    save('freeze-verification.json',{'status':'PASS','inherited_count':len(a),'unchanged_count':len(a)-len(changed),'changed':changed,'added':[],'missing':[],
         'head_index_shared_indexes_staged_and_actual_unstaged':'UNCHANGED vs final-preservation.json and baseline',
         'normal_status':'UNCHANGED; untracked-files=all expands with owned packet additions only',
         'earlier_owned_artifacts_unchanged':len(retained),'current_tests_fixture_unchanged':True,
         'documentation_retry_native_exit':0,'prior_okf_native_exit':0,'original_docs_failure_retained':True},replace=True)
    with zipfile.ZipFile(LEAF/'final-owned-sources.zip','x',compression=zipfile.ZIP_DEFLATED) as z:
        for n in EXTERNAL:z.write(ROOT/n,n)
    rows=[pin(p) for p in sorted(LEAF.rglob('*')) if p.is_file() and p.name not in ['manifest.json','manifest.sha256']]
    external=[pin(ROOT/n) for n in EXTERNAL+[INDEX]]
    save('manifest.json',{'schema_version':1,'status':'COMPLETE_BOUNDED_CANCELLATION_RED','owned_artifacts':rows,'owned_artifact_count':len(rows),
         'current_external_pins':external,'external_pin_count':len(external),'self_exclusion':'manifest.json and manifest.sha256 excluded to avoid self-reference',
         'meaning':'14 actual-work RED defects and two compatibility PASS; product GREEN not claimed'})
    manifest=pin(LEAF/'manifest.json')
    with (LEAF/'manifest.sha256').open('x',encoding='ascii',newline='\n') as f:f.write(manifest['sha256']+'  manifest.json\n')
    for r in rows+external:assert pin(ROOT/r['path'])==r
    assert (LEAF/'manifest.sha256').read_text().split()[0]==sha((LEAF/'manifest.json').read_bytes())
    print(json.dumps({'manifest':manifest,'owned_artifacts':len(rows),'external_pins':len(external),'verification':'PASS; writer lock handed back; no more writes'}))
else:raise ValueError(sys.argv[1])
