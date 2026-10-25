from pathlib import Path
import hashlib,json,difflib
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference';sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(n,b):
    with(ref/n).open('xb') as f:f.write(b)
p='app/src/test/java/com/eli/ballisticspec/ui/sniper/MovingTargetSpeedDisplayTest.kt'
old=(ref/'w12-pretest-MovingTargetSpeedDisplayTest.kt.snapshot').read_bytes();now=(root/p).read_bytes()
create('w12-diagnostic-MovingTargetSpeedDisplayTest.kt.snapshot',now)
create('w12-native-diagnostic.diff',''.join(difflib.unified_diff(old.decode().splitlines(True),now.decode().splitlines(True))).encode())
create('w12-native-diagnostic-review-packet.json',(json.dumps(dict(path=p,sha256=sha(now),previous_sha256=sha(old),qualification='Additive LocalView size/LocalDensity SideEffect capture and positive actual host dimensions/density precondition. Same7testmethods and product assertions/inputs/layouts. Native launch remains pendingHIGH.',snapshot='w12-diagnostic-MovingTargetSpeedDisplayTest.kt.snapshot'),indent=2)+'\n').encode());print(sha((ref/'w12-native-diagnostic-review-packet.json').read_bytes()))
