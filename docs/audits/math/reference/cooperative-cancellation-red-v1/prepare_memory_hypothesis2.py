"""Read cached primary MockK sources, archive hypothesis2 and named method -Plan only."""
import hashlib,json,subprocess,zipfile
from pathlib import Path
ROOT=Path.cwd();LEAF=Path(__file__).resolve().parent
def sha(b):return hashlib.sha256(b).hexdigest().upper()
def pin(p):
    b=p.read_bytes();return dict(path=p.relative_to(ROOT).as_posix(),bytes=len(b),sha256=sha(b))
test=ROOT/'core/domain/src/test/java/com/eli/ballisticspec/domain/util/SniperCooperativeCancellationTest.kt'
oldzip=LEAF/'sniper-red-attempt1-sources.zip'
with zipfile.ZipFile(oldzip) as z:prior=z.read(test.relative_to(ROOT).as_posix())
old=prior.decode();now=test.read_text(encoding='utf-8')
added='''            // Counts above are independent of MockK's verification log. Keep the real answers
            // and arithmetic, but avoid retaining each RK4 call and its four drag lookups.
            excludeRecords {
                VectorBallisticsEngine.stepRk4(any(), any(), any(), any(), any(), any(), any(),
                    any(), any(), any(), any(), any(), any(), any(), any(), any(), any())
                VectorBallisticsEngine.getDragCoefficient(any(), any())
            }
'''
assert now.replace('import io.mockk.excludeRecords\n','').replace(added,'')==old
assert 'verify(' not in now
snapshot=LEAF/'memory-hypothesis2-sniper-test.kt.snapshot'
with snapshot.open('xb') as f:f.write(test.read_bytes())
api_records=[]
cache=Path.home()/'.gradle/caches/modules-2/files-2.1/io.mockk'
with zipfile.ZipFile(LEAF/'memory-hypothesis2-cached-api-sources.zip','x',compression=zipfile.ZIP_DEFLATED) as out:
    for module in ['mockk-jvm','mockk-dsl-jvm']:
        jar=next((cache/module/'1.14.11').rglob('*-sources.jar'))
        with zipfile.ZipFile(jar) as z:
            for n in z.namelist():
                if n.endswith(('/MockK.kt','/API.kt','/MockKStub.kt','/AnsweringState.kt','/ExclusionState.kt')):
                    raw=z.read(n);out.writestr(module+'/'+n,raw)
                    api_records.append(dict(jar=str(jar),jar_sha256=sha(jar.read_bytes()),entry=n,bytes=len(raw),sha256=sha(raw)))
selector='com.eli.ballisticspec.domain.util.SniperCooperativeCancellationTest.velocityForward2PrimaryStopsAtRealStep32'
cmd=[r'C:\Windows\System32\WindowsPowerShell\v1.0\powershell.exe','-NoProfile','-ExecutionPolicy','Bypass',
     '-Command','& ./scripts/agent/run_test.ps1 -Plan -Module :core:domain -Class '+selector+' -q']
p=subprocess.run(cmd,cwd=ROOT,capture_output=True)
for channel,data in [('stdout',p.stdout),('stderr',p.stderr)]:
    with (LEAF/('memory-hypothesis2-plan-'+channel+'.txt')).open('xb') as f:f.write(data)
assert p.returncode==0
route=json.loads(p.stdout)
assert route['Arguments']==[':core:domain:testDebugUnitTest','--tests',selector,'-q']
fixture=ROOT/'core/domain/src/test/resources/cooperative-cancellation/uncancelled-v1.json'
assert sha(fixture.read_bytes())=='804D346619C1537FB87604EEC7F71D0898997EFB4BFFFDB90D4D6A9AB0DDBD31'
with (LEAF/'memory-hypothesis2-preflight.json').open('x',encoding='utf-8',newline='\n') as f:
    json.dump(dict(hypothesis=2,prior_attempt='sniper-red-attempt1: four forward2 OOM; NOT valid regression RED',
        patch='Only import and excludeRecords(stepRk4/getDragCoefficient); exclude retained verification log only',
        unchanged_oracles='17 real arguments; every answers/callOriginal; manual counts; real zero-buffer identity; marker32; strict zero extra work; all frozen compatibility data',
        primary_api_evidence=api_records,api_archive=pin(LEAF/'memory-hypothesis2-cached-api-sources.zip'),
        answering_path='AnsweringState.call invokes stub.recordCall then stub.answer; exclusion suppresses retained recordCall entries without skipping stub.answer/originalCall',
        per_step_source='VectorBallisticsEngine.stepRk4 calls private evaluateDerivativesArray four times; each invokes public getDragCoefficient once. Private calls are not recorded (default recordPrivateCalls=false).',
        test=pin(test),snapshot=pin(snapshot),fixture=pin(fixture),plan=dict(command=cmd,exit=p.returncode,route=route),
        native_execution='NOT_RUN; parent command required; do not classify OOM as RED'),f,indent=2);f.write('\n')
print(json.dumps(dict(test=pin(test),fixture=pin(fixture),plan=route)))
