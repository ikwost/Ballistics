"""Non-native named -Plan captures and immutable RED readiness pins."""
import hashlib,json,subprocess
from pathlib import Path
ROOT=Path.cwd();LEAF=Path(__file__).resolve().parent
def pin(p):
    data=p.read_bytes();return dict(path=p.relative_to(ROOT).as_posix(),bytes=len(data),sha256=hashlib.sha256(data).hexdigest().upper())
plans=[]
for label,selector in [('sniper','SniperCooperativeCancellationTest'),('wez','WezCooperativeCancellationTest')]:
    cmd=[r'C:\Windows\System32\WindowsPowerShell\v1.0\powershell.exe','-NoProfile','-ExecutionPolicy','Bypass',
         '-Command','& ./scripts/agent/run_test.ps1 -Plan -Module :core:domain -Class com.eli.ballisticspec.domain.util.'+selector+' -q']
    result=subprocess.run(cmd,cwd=ROOT,capture_output=True)
    for channel,data in [('stdout',result.stdout),('stderr',result.stderr)]:
        with (LEAF/(label+'-red-plan-'+channel+'.txt')).open('xb') as f:f.write(data)
    assert result.returncode==0
    route=json.loads(result.stdout)
    assert route['Task']==':core:domain:testDebugUnitTest'
    plans.append(dict(command=cmd,exit=result.returncode,route=route))
names=['core/domain/src/test/java/com/eli/ballisticspec/domain/util/'+s+'.kt' for s in ['SniperCooperativeCancellationTest','WezCooperativeCancellationTest']]
names+=['core/domain/src/test/resources/cooperative-cancellation/uncancelled-v1.json']
pins=[pin(ROOT/n) for n in names]+[pin(p) for p in sorted(LEAF.glob('*.py'))]
with (LEAF/'red-readiness.json').open('x',encoding='utf-8',newline='\n') as f:
    json.dump(dict(plans=plans,pins=pins,capture_source_live=False,fixture_generation_in_regression=False,
                   scientific_accuracy='NOT_ASSESSED',expected_red='Actual post-cancellation work counts must establish defect; no product PASS claim'),f,indent=2);f.write('\n')
print(json.dumps(dict(plans=plans,pins=pins[:3])))
