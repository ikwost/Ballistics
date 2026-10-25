"""Explicit bounded S2 Gaussian test evidence; no default/import writes."""
import argparse
from datetime import datetime,timezone
import hashlib
import json
from pathlib import Path
import subprocess
import xml.etree.ElementTree as ET

HERE=Path(__file__).resolve().parent
ROOT=HERE.parents[4]
TEST='core/domain/src/test/java/com/eli/ballisticspec/domain/util/WezGaussianAcceptanceTest.kt'
RESOURCE='core/domain/src/test/resources/wez/s1-fixtures.json'
ORACLE='docs/audits/math/reference/wez-wind-scientific-acceptance-v1/fixtures.json'
EXPECTED={
 'core/domain/src/main/java/com/eli/ballisticspec/domain/util/MonteCarloWezSimulator.kt':'6921AFA81DD3D52858E6A7DE5CE183973D8F8B9793424A30571A1AC339B1FEA3',
 'core/model/src/main/java/com/eli/ballisticspec/core/model/WezModels.kt':'E18B1850033E14FA1051349C59BEF92444A22872F953851784A6F969676123BF',
 'core/model/src/main/java/com/eli/ballisticspec/core/model/TargetContour.kt':'C5A9F7AEBFDDCAE8D7C948224F978DB0049BC989A1076AC7E2DFA705D9F18A53',
 'core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/SimulateWezHitProbabilityUseCase.kt':'04C7CE0D18C0DD38C0061D0584835306811FAD63EB8A43B34E2E664473427E95',
 'core/model/src/main/java/com/eli/ballisticspec/core/model/SniperModels.kt':'A8B1C4F909114E9EF79BB04ABC64089B9AC0BDC274215AAD76A40DF69FE46909'}

def pin(path):
    raw=path.read_bytes();return {'bytes':len(raw),'sha256':hashlib.sha256(raw).hexdigest().upper()}

def new(name,value):
    raw=value if isinstance(value,bytes) else (json.dumps(value,indent=2)+'\n').encode()
    with (HERE/name).open('xb') as f:f.write(raw)

def git(*args):return subprocess.check_output(['git',*args],cwd=ROOT,stderr=subprocess.PIPE)

def baseline():
    assert not(ROOT/TEST).exists() and not(ROOT/RESOURCE).exists(),'Only new owned files authorized'
    for path,expected in EXPECTED.items():assert pin(ROOT/path)['sha256']==expected,path
    assert pin(ROOT/ORACLE)=={'bytes':49909,'sha256':'F62B1AF66C83A26C21D891E96D656DD93805636E86488A4588377A5BEE16CA05'}
    current=list(EXPECTED)+['core/domain/build.gradle.kts','core/model/build.gradle.kts','scripts/agent/run_test.ps1','scripts/agent/common.ps1',
        'docs/audits/math/reference/index.md','docs/audits/math/reference/nondevice-continuation-v1/progress-checklist.md']
    leaves=['wez-wind-scientific-acceptance-v1','wez-wind-reference-convergence-v2','wez-wind-reference-capture-correction-v1','a05-buzzer-regression-v1','a05-buzzer-repair-v1']
    protected=[{'path':p.relative_to(ROOT).as_posix(),**pin(p)} for leaf in leaves for p in sorted((HERE.parent/leaf).iterdir()) if p.is_file()]
    new('baseline.json',{'captured_utc':datetime.now(timezone.utc).isoformat(),'head':git('rev-parse','HEAD').decode().strip(),
        'raw_index':pin(ROOT/'.git/index'),'current_records':[{'path':p,**pin(ROOT/p)} for p in current],
        'protected_old_records':protected,'new_test':TEST,'new_resource':RESOURCE,'independent_oracle':{'path':ORACLE,**pin(ROOT/ORACLE)}})
    new('baseline-status.txt',git('status','--porcelain=v1','--untracked-files=all'))
    new('baseline-index.diff',git('diff','--cached','--binary','--no-ext-diff'))
    new('baseline-worktree.diff',git('diff','--binary','--no-ext-diff'))
    target=ROOT/RESOURCE;target.parent.mkdir(parents=True,exist_ok=True)
    with target.open('xb') as f:f.write((ROOT/ORACLE).read_bytes())
    assert pin(target)==pin(ROOT/ORACLE)
    print(json.dumps({'baseline_sources':len(current),'protected_old_files':len(protected),'fixture_copy':pin(target)}))

def freeze():
    paths=[TEST,RESOURCE,*EXPECTED,'scripts/agent/run_test.ps1','scripts/agent/common.ps1',
        (HERE/'protocol.md').relative_to(ROOT).as_posix(),(HERE/'packet_tools.py').relative_to(ROOT).as_posix()]
    for path,expected in EXPECTED.items():assert pin(ROOT/path)['sha256']==expected,path
    assert pin(ROOT/RESOURCE)==pin(ROOT/ORACLE)
    new('frozen-WezGaussianAcceptanceTest.kt.snapshot',(ROOT/TEST).read_bytes())
    output={'frozen_utc':datetime.now(timezone.utc).isoformat(),'records':[{'path':p,**pin(ROOT/p)} for p in paths],
        'scope':'Actual test/source/fixture/runner/protocol bytes pinned before plan/native launch; run checks all before and after subprocess'}
    new('preexecution-pins.json',output)
    print(json.dumps({'preexecution_record_count':len(paths),'test':pin(ROOT/TEST),'fixture':pin(ROOT/RESOURCE)}))

def launch(plan):
    label='plan' if plan else 'native-attempt1'
    records=json.loads((HERE/'preexecution-pins.json').read_text())['records']
    before=[{'path':r['path'],**pin(ROOT/r['path'])} for r in records]
    assert all(a['sha256']==b['sha256'] for a,b in zip(records,before,strict=True))
    command=['C:/Windows/System32/WindowsPowerShell/v1.0/powershell.exe','-NoProfile','-ExecutionPolicy','Bypass','-File',
        str(ROOT/'scripts/agent/run_test.ps1'),'-Module',':core:domain','-Class','WezGaussianAcceptanceTest','-Plan' if plan else '-q']
    xml=ROOT/'core/domain/build/test-results/testDebugUnitTest/TEST-com.eli.ballisticspec.domain.util.WezGaussianAcceptanceTest.xml'
    prior=pin(xml) if xml.exists() else None
    started=datetime.now(timezone.utc).isoformat()
    new(label+'-prelaunch.json',{'validated_utc':started,'command_argv':command,'pins':before,'xml_before':prior})
    result=subprocess.run(command,cwd=ROOT,stdout=subprocess.PIPE,stderr=subprocess.PIPE,check=False)
    new(label+'-runner-stdout.txt',result.stdout);new(label+'-runner-stderr.txt',result.stderr)
    unchanged=all(pin(ROOT/r['path'])['sha256']==r['sha256'] for r in records)
    outcome={'command_argv':command,'started_utc':started,'ended_utc':datetime.now(timezone.utc).isoformat(),'runner_exit':result.returncode,
        'plan_only':plan,'preexecution_all_pins_match':True,'postexecution_all_pins_unchanged':unchanged,'xml_before':prior,
        'xml_after':pin(xml) if xml.exists() else None,'capture_scope':'Complete runner OS stdout/stderr only; full Gradle stdout/stderr suppressed by existing runner and UNAVAILABLE; no init/DI bypass'}
    if not plan and xml.exists() and pin(xml)!=prior:
        raw=xml.read_bytes();tree=ET.fromstring(raw);new(label+'-native.xml',raw)
        for tag in ('system-out','system-err'):
            element=tree.find(tag);text=''.join(element.itertext()) if element is not None else ''
            new(label+'-'+tag+'.txt',text.encode('utf-8'))
        outcome['native_xml']=tree.attrib
        outcome['system_text_provenance']='Exact testsuite/system-out and system-err itertext encoded UTF8; raw XML archived; no XmlElement.ToString rendering'
    else:outcome['native_xml']='NOT_EXECUTED_OR_NO_FRESH_XML'
    new(label+'-execution.json',outcome)
    print(json.dumps(outcome));print(result.stdout.decode('utf-8',errors='replace'));print(result.stderr.decode('utf-8',errors='replace'))
    raise SystemExit(result.returncode if unchanged else 2)

def main():
    p=argparse.ArgumentParser();p.add_argument('action',choices=['baseline','freeze','plan','run']);a=p.parse_args()
    if a.action=='baseline':baseline()
    elif a.action=='freeze':freeze()
    else:launch(a.action=='plan')

if __name__=='__main__':main()
