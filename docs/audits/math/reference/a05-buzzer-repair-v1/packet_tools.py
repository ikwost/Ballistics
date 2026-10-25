"""Explicit bounded A05 repair evidence actions; import/default writes nothing."""
import argparse
from datetime import datetime, timezone
import hashlib
import json
from pathlib import Path
import subprocess
import xml.etree.ElementTree as ET

HERE=Path(__file__).resolve().parent
ROOT=HERE.parents[4]
OLD=HERE.parent/'a05-buzzer-regression-v1'
PROD='feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/audio/BuzzerPlayer.kt'
TESTROOT='feature/shottimer/impl/src/test/java/com/eli/ballisticspec/shottimer/audio/'
NAMES=['BuzzerBoundaryFixture.kt','BuzzerPlayerCancellationTest.kt','BuzzerPlayerDurationBoundaryTest.kt']

def pin(path):
    raw=path.read_bytes()
    return {'bytes':len(raw),'sha256':hashlib.sha256(raw).hexdigest().upper()}

def new(name,value):
    raw=value if isinstance(value,bytes) else (json.dumps(value,indent=2)+'\n').encode('utf-8')
    with (HERE/name).open('xb') as f:f.write(raw)

def git(*args):
    return subprocess.check_output(['git',*args],cwd=ROOT,stderr=subprocess.PIPE)

def baseline():
    assert pin(OLD/'review-manifest.json')['sha256']=='26BB55127F17CB44A3577C2640FE881DB151CB90E166D91B4B4933BEF3CC93BD'
    paths=[PROD]+[TESTROOT+n for n in NAMES]+['scripts/agent/run_test.ps1','scripts/agent/common.ps1',
        'docs/audits/math/reference/index.md','docs/audits/math/reference/nondevice-continuation-v1/progress-checklist.md',
        'docs/audits/math/reference/wez-wind-scientific-acceptance-v1/review-manifest.json']
    records=[{'path':p,**pin(ROOT/p)} for p in paths]
    new('baseline.json',{'captured_utc':datetime.now(timezone.utc).isoformat(),'head':git('rev-parse','HEAD').decode().strip(),
                         'raw_index':pin(ROOT/'.git/index'),'records':records,
                         'regression_packet_records':[{'path':p.relative_to(ROOT).as_posix(),**pin(p)} for p in sorted(OLD.iterdir()) if p.is_file()]})
    for name,path in [('historical-BuzzerPlayer.kt.snapshot',ROOT/PROD),('historical-BuzzerPlayerDurationBoundaryTest.kt.snapshot',ROOT/TESTROOT/NAMES[2])]:new(name,path.read_bytes())
    new('baseline-status.txt',git('status','--porcelain=v1','--untracked-files=all'))
    new('baseline-worktree.diff',git('diff','--binary','--no-ext-diff'))
    new('baseline-index.diff',git('diff','--cached','--binary','--no-ext-diff'))
    print('Repair baseline captured; historical regression packet pinned')

def freeze():
    before=(HERE/'historical-BuzzerPlayer.kt.snapshot').read_bytes()
    candidate=(ROOT/PROD).read_bytes()
    n=b'\r\n' if b'\r\n' in candidate else b'\n'
    helper=n.join([b'    private fun checkedSampleCount(durationMs: Int): Int {',
        b'        require(durationMs > 0) { "Buzzer duration must be positive" }',
        b'        val samples = durationMs.toLong() * sampleRate.toLong() / 1000L',
        b'        require(samples > 0L && samples <= Int.MAX_VALUE.toLong()) { "Buzzer sample count is unrepresentable" }',
        b'        val bytes = samples * 2L',
        b'        require(bytes > 0L && bytes <= Int.MAX_VALUE.toLong()) { "Buzzer PCM byte count is unrepresentable" }',
        b'        return samples.toInt()',b'    }',b'',b''])
    inverse=candidate.replace(b'import kotlinx.coroutines.CancellationException'+n,b'').replace(helper,b'')
    inverse=inverse.replace(b'val numSamples = checkedSampleCount(durationMs)',b'val numSamples = (durationMs * sampleRate) / 1000')
    for spaces in (8,12):
        indent=b' '*spaces
        inverse=inverse.replace(indent+b'} catch (cancelled: CancellationException) {'+n+indent+b'    throw cancelled'+n,b'')
        # Preserve the broad catch's original closing-brace indentation, which the prefix owns.
    assert inverse==before,'Production inverse outside approved spans differs'
    duration=(ROOT/TESTROOT/NAMES[2]).read_bytes()
    added=[line for line in duration.splitlines(keepends=True) if b'assertEquals("cf31249' in line or b'assertEquals("b9f9f551' in line or b'assertEquals("0f04d252' in line]
    assert len(added)==4
    for line in added:duration=duration.replace(line,b'')
    assert duration==(HERE/'historical-BuzzerPlayerDurationBoundaryTest.kt.snapshot').read_bytes(),'Prior assertions changed'
    oldpins=json.loads((OLD/'preexecution-pins.json').read_text())['records']
    for name in NAMES[:2]:
        r=next(r for r in oldpins if r['path']==TESTROOT+name)
        assert pin(ROOT/r['path'])['sha256']==r['sha256'],name
    records=[]
    for path in [ROOT/PROD,*[ROOT/(TESTROOT+n) for n in NAMES],HERE/'protocol.md']:
        name='frozen-'+path.name+'.snapshot';new(name,path.read_bytes())
        records.append({'path':path.relative_to(ROOT).as_posix(),**pin(path),'snapshot':name})
    new('preexecution-pins.json',{'frozen_utc':datetime.now(timezone.utc).isoformat(),'production_inverse_exact_raw_bytes':True,
        'test_inverse_removing_only_four_literal_hash_assertions_exact':True,'cancellation_test_and_fixture_byte_exact':True,'records':records})
    import difflib
    for name,a,b in [('production-repair.diff',before,candidate),('test-additions.diff',(HERE/'historical-BuzzerPlayerDurationBoundaryTest.kt.snapshot').read_bytes(),(ROOT/TESTROOT/NAMES[2]).read_bytes())]:
        new(name,''.join(difflib.unified_diff(a.decode().splitlines(keepends=True),b.decode().splitlines(keepends=True),fromfile='before',tofile='after')).encode())
    print('Repair candidate/test scope inverse PASS; frozen before GREEN')

def run(class_name,label):
    assert class_name in ('BuzzerPlayerCancellationTest','BuzzerPlayerDurationBoundaryTest')
    for r in json.loads((HERE/'preexecution-pins.json').read_text())['records']:
        assert pin(ROOT/r['path'])['sha256']==r['sha256'],r['path']
    command=['C:/Windows/System32/WindowsPowerShell/v1.0/powershell.exe','-NoProfile','-ExecutionPolicy','Bypass','-File',str(ROOT/'scripts/agent/run_test.ps1'),'-Module',':feature:shottimer:impl','-Class',class_name,'-q']
    xml=ROOT/'feature/shottimer/impl/build/test-results/testDebugUnitTest'/('TEST-com.eli.ballisticspec.shottimer.audio.'+class_name+'.xml')
    before=pin(xml) if xml.exists() else None
    started=datetime.now(timezone.utc).isoformat()
    result=subprocess.run(command,cwd=ROOT,stdout=subprocess.PIPE,stderr=subprocess.PIPE,check=False)
    new(label+'-runner-stdout.txt',result.stdout);new(label+'-runner-stderr.txt',result.stderr)
    outcome={'command_argv':command,'started_utc':started,'ended_utc':datetime.now(timezone.utc).isoformat(),'runner_exit':result.returncode,
        'xml_before':before,'xml_after':pin(xml) if xml.exists() else None,
        'capture_scope':'Complete runner OS stdout/stderr; full suppressed Gradle streams UNAVAILABLE; no init/DI bypass'}
    if xml.exists() and pin(xml)!=before:
        raw=xml.read_bytes();tree=ET.fromstring(raw);new(label+'-native.xml',raw)
        for tag in ('system-out','system-err'):
            element=tree.find(tag);text=''.join(element.itertext()) if element is not None else ''
            new(label+'-'+tag+'.txt',text.encode('utf-8'))
        outcome['native_xml']=tree.attrib
        outcome['system_text_provenance']='UTF8 encoded exact testsuite/system-out and system-err itertext; raw XML retained'
    else:outcome['native_xml']='NO_FRESH_XML_NOT_EXECUTED'
    new(label+'-execution.json',outcome)
    print(json.dumps(outcome));print(result.stdout.decode('utf-8',errors='replace'));print(result.stderr.decode('utf-8',errors='replace'))
    raise SystemExit(result.returncode)

def main():
    p=argparse.ArgumentParser();p.add_argument('action',choices=['baseline','freeze','run']);p.add_argument('--class-name');p.add_argument('--label');a=p.parse_args()
    if a.action=='baseline':baseline()
    elif a.action=='freeze':freeze()
    else:run(a.class_name,a.label)

if __name__=='__main__':main()
