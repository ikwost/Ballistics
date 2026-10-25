from pathlib import Path
import hashlib,json
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference'
sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(name,data):
    with (ref/name).open('xb') as f:f.write(data)
path='app/src/test/java/com/eli/ballisticspec/ui/target/TargetCanvasPanBoundaryTest.kt'
fixture=(root/path).read_bytes();assert fixture.count(b'@Test fun ')==9
create('t02-native-pretest.kt.snapshot',fixture)
base=(ref/'t17-native-green.init.gradle').read_bytes();assert base.count(b"def prefix = 't17-native-green'")==1
init=base.replace(b"def prefix = 't17-native-green'",b"def prefix = 't02-native-red'",1)
create('t02-native-red.init.gradle',init)
policy=dict(status='Pre-output fixture; native tests NOT_RUN',methods=9,intended_defects=['Sidebar zoom2->1.5 clamp','Sidebar zoom2->1 zero pan separate case','Viewport400x300->200x100 at zoom2 clamp'],controls=6,
    actual_route='TargetCanvasOverlay with actual encoded PNG400x300, CALIBRATE_SCALE/no refs, empty groups/impacts, real Sidebar callbacks and pointerInput',
    measured_preconditions='SDK34 NATIVE/mdpi, density1, remembered canvas400x300, outer untransformed bounds400x300, real Zoom In loaded; complete existing180ms Crossfade with200ms before interactions',
    input='Two actual Zoom In clicks ->zoom2. Single root down(80,220),moveTo(260,80),up ->physical delta180,-140, inverse graphicsLayer local90,-70, unchanged panSpeedMultiplier2 ->pan180,-140. Assert preparation before deficit assertions; no setter/direct callback/private state injection.',
    gesture_control='Root down60,240->300,80 at zoom2; physical240,-160 local120,-80 then factor2; clamp expected200,-150',
    expectations='Zoom1.5->100,-75; zoom1->0,0 separate method; resized200x100zoom2->100,-50. Absolute tolerance.001px. Initial/reset/URI/scanner control policies unchanged.',
    attribution='A preparation failure is fixture geometry/dispatch limitation, not production clamp RED; classify first assertions. Callback/coordinate changes forbidden; max3 fixture hypotheses.',
    seam='Keys remain internal; app fixture reads actual SemanticsConfiguration entries by stable key name. Internal read-only metadata seam HIGH C038A8B1, no actions/setters/public APIs.',
    harness='Existing exact invocation early incremental=false, fresh diagnostics prefix only; conditional Koin bypass DI correctness NOT_RUN. Direct named PowerShell helper, UTF8noBOM logs and immediate byte-exact XML archive. No emulator/device/build changes.')
create('t02-native-pretest-policy.json',(json.dumps(policy,indent=2)+'\n').encode('utf-8'))
pins=[dict(path=path,sha256=sha(fixture))]
for name in ['t02-native-pretest.kt.snapshot','t02-native-red.init.gradle','t02-native-pretest-policy.json','t02-freeze-pretest.py']:
    pins.append(dict(path='docs/audits/math/reference/'+name,sha256=sha((ref/name).read_bytes())))
create('t02-pretest-review-packet.json',(json.dumps(dict(status='HIGH fixture adequacy required before execution',pinned_files=pins),indent=2)+'\n').encode('utf-8'))
print(sha((ref/'t02-pretest-review-packet.json').read_bytes()),len(pins))
