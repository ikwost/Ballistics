"""Explicit bounded A05 evidence actions; import/default writes nothing."""
import argparse
from datetime import datetime, timezone
import hashlib
import json
from pathlib import Path
import subprocess

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[4]
PROD = 'feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/audio/BuzzerPlayer.kt'
TESTROOT = 'feature/shottimer/impl/src/test/java/com/eli/ballisticspec/shottimer/audio/'
POWERSHELL = Path('C:/Windows/System32/WindowsPowerShell/v1.0/powershell.exe')

def now():
    return datetime.now(timezone.utc).isoformat()

def pin(path):
    raw=path.read_bytes()
    return {'bytes':len(raw),'sha256':hashlib.sha256(raw).hexdigest().upper()}

def new(name,value):
    raw=value if isinstance(value,bytes) else (json.dumps(value,indent=2)+'\n').encode('utf-8')
    with (HERE/name).open('xb') as f:
        f.write(raw)

def git(*args):
    return subprocess.check_output(['git',*args],cwd=ROOT,stderr=subprocess.PIPE)

def baseline():
    assert pin(ROOT/PROD)['sha256']=='FF6C292840FB731C2088A615870511CBC7A9C3481BF9B44BE43E5C67EC4A1D1F'
    paths=[p for p in git('ls-files','-z','feature/shottimer').decode().split('\0') if p]
    paths += ['scripts/agent/run_test.ps1','scripts/agent/common.ps1',
              'docs/audits/math/reference/wez-wind-scientific-acceptance-v1/review-manifest.json',
              'docs/audits/math/reference/index.md','docs/audits/math/reference/nondevice-continuation-v1/progress-checklist.md']
    paths += [p.relative_to(ROOT).as_posix() for p in (ROOT/'feature/shottimer/impl/build/test-results').glob('**/*.xml')]
    new('baseline.json',{'captured_utc':now(),'head':git('rev-parse','HEAD').decode().strip(),
                         'raw_index':pin(ROOT/'.git/index'),'records':[{'path':p,**pin(ROOT/p)} for p in sorted(set(paths)) if (ROOT/p).is_file()]})
    new('baseline-BuzzerPlayer.kt.snapshot',(ROOT/PROD).read_bytes())
    new('baseline-status.txt',git('status','--porcelain=v1','--untracked-files=all'))
    new('baseline-worktree.diff',git('diff','--binary','--no-ext-diff'))
    new('baseline-index.diff',git('diff','--cached','--binary','--no-ext-diff'))
    print('Scoped baseline captured; no builds/tests')

def freeze():
    original=(HERE/'baseline-BuzzerPlayer.kt.snapshot').read_text(encoding='utf-8')
    candidate=(ROOT/PROD).read_text(encoding='utf-8')
    reconstructed=candidate.replace('import kotlinx.coroutines.CoroutineDispatcher\n','').replace(
        'class BuzzerPlayer(\n    private val context: Context,\n    private val dispatcher: CoroutineDispatcher = Dispatchers.Default\n) {',
        'class BuzzerPlayer(private val context: Context) {').replace('withContext(dispatcher)','withContext(Dispatchers.Default)')
    assert reconstructed==original,'Seam inverse mismatch'
    raw=(ROOT/PROD).read_bytes()
    newline=b'\r\n' if b'\r\n' in raw else b'\n'
    inverse=raw.replace(b'import kotlinx.coroutines.CoroutineDispatcher'+newline,b'').replace(
        newline.join([b'class BuzzerPlayer(',b'    private val context: Context,',b'    private val dispatcher: CoroutineDispatcher = Dispatchers.Default',b') {']),
        b'class BuzzerPlayer(private val context: Context) {').replace(b'withContext(dispatcher)',b'withContext(Dispatchers.Default)')
    assert inverse==(HERE/'baseline-BuzzerPlayer.kt.snapshot').read_bytes(),'Raw inverse mismatch'
    records=[]
    for path in [ROOT/PROD,*sorted((ROOT/TESTROOT).glob('Buzzer*.kt')),HERE/'protocol.md']:
        name='frozen-'+path.name+'.snapshot'
        new(name,path.read_bytes())
        records.append({'path':path.relative_to(ROOT).as_posix(),**pin(path),'snapshot':name})
    new('seam.diff',git('diff','--binary','--no-ext-diff','--',PROD))
    new('preexecution-pins.json',{'frozen_utc':now(),'seam_inverse_exact_text':True,'seam_inverse_exact_raw_bytes':True,
                                'line_ending_qualification':'Text and raw byte inverse both match; original line endings preserved.',
                                'records':records})
    print(json.dumps({'frozen':len(records),'inverse':'PASS'}))

def run(class_name,label,plan):
    assert class_name in ('BuzzerPlayerCancellationTest','BuzzerPlayerDurationBoundaryTest')
    command=[str(POWERSHELL),'-NoProfile','-ExecutionPolicy','Bypass','-File',str(ROOT/'scripts/agent/run_test.ps1'),
             '-Module',':feature:shottimer:impl','-Class',class_name,'-Plan' if plan else '-q']
    for r in json.loads((HERE/'preexecution-pins.json').read_text())['records']:
        assert pin(ROOT/r['path'])['sha256']==r['sha256'],r['path']
    xml=ROOT/'feature/shottimer/impl/build/test-results/testDebugUnitTest'/('TEST-com.eli.ballisticspec.shottimer.audio.'+class_name+'.xml')
    before=pin(xml) if xml.exists() else None
    started=now()
    result=subprocess.run(command,cwd=ROOT,stdout=subprocess.PIPE,stderr=subprocess.PIPE,check=False)
    new(label+'-runner-stdout.txt',result.stdout)
    new(label+'-runner-stderr.txt',result.stderr)
    after=pin(xml) if xml.exists() else None
    outcome={'command_argv':command,'started_utc':started,'ended_utc':now(),'runner_exit':result.returncode,
             'plan_only':plan,'xml_before':before,'xml_after':after,
             'capture_scope':'Complete runner OS stdout/stderr. Runner suppresses most Gradle output; full Gradle stdout/stderr UNAVAILABLE. No init or DI bypass.'}
    if not plan and xml.exists() and after!=before:
        import xml.etree.ElementTree as ET
        raw=xml.read_bytes()
        tree=ET.fromstring(raw)
        new(label+'-native.xml',raw)
        # Explicit text extraction, never XmlElement.ToString().
        for tag in ('system-out','system-err'):
            element=tree.find(tag)
            text=''.join(element.itertext()) if element is not None else ''
            new(label+'-'+tag+'.txt',text.encode('utf-8'))
        outcome['native_xml']={'tests':tree.attrib.get('tests'),'failures':tree.attrib.get('failures'),
                               'errors':tree.attrib.get('errors'),'skipped':tree.attrib.get('skipped'),'timestamp':tree.attrib.get('timestamp'),
                               'system_stream_provenance':'UTF-8 encoding of concatenated ElementTree itertext at exact testsuite/system-out and system-err; XML raw bytes retained.'}
    else:
        outcome['native_xml']='NOT_EXECUTED_OR_NO_FRESH_XML'
    new(label+'-execution.json',outcome)
    print(json.dumps(outcome))
    print(result.stdout.decode('utf-8',errors='replace'))
    print(result.stderr.decode('utf-8',errors='replace'))
    raise SystemExit(result.returncode)

def main():
    p=argparse.ArgumentParser()
    p.add_argument('action',choices=['baseline','freeze','plan','run'])
    p.add_argument('--class-name')
    p.add_argument('--label')
    a=p.parse_args()
    if a.action=='baseline': baseline()
    elif a.action=='freeze': freeze()
    else: run(a.class_name,a.label,a.action=='plan')

if __name__=='__main__': main()
