from pathlib import Path
import hashlib,json,difflib
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference'
sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(name,data):
    with (ref/name).open('xb') as f:f.write(data)
path='feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/canvas/TargetGridDrawer.kt'
old=(ref/'t15-before-TargetGridDrawer.kt.snapshot').read_bytes();current=(root/path).read_bytes()
start=b'    val bitmapW =';newstart=b'    val bitmap =';end=b'    val metrics = TargetZoomMetrics.of(zoomScale)'
oldstart=old.index(start);newstartpos=current.index(newstart);oldend=old.index(end);newend=current.index(end)
inverse=current[:newstartpos]+old[oldstart:oldend]+current[newend:]
if inverse!=old:
    assert inverse+b'\n'==old
    create('t15-repair-eof-before.snapshot',current);current+=b'\n';(root/path).write_bytes(current);inverse+=b'\n'
assert inverse==old
create('t15-repaired-drawer.kt.snapshot',current)
create('t15-owned-drawer.diff',''.join(difflib.unified_diff(old.decode().splitlines(True),current.decode().splitlines(True),fromfile='original',tofile='physical spacing')).encode())
fixture='app/src/test/java/com/eli/ballisticspec/ui/target/TargetPhysicalGridRenderingTest.kt'
fixture_old=(root/fixture).read_bytes();assert fixture_old==(ref/'t15-native-pretest-row213.kt.snapshot').read_bytes()
fixture_current=fixture_old.replace(b't15-native-red-',b't15-native-green-');assert fixture_current.replace(b't15-native-green-',b't15-native-red-')==fixture_old
(root/fixture).write_bytes(fixture_current)
create('t15-green-fixture.kt.snapshot',fixture_current)
create('t15-green-prefix-only.diff',''.join(difflib.unified_diff(fixture_old.decode().splitlines(True),fixture_current.decode().splitlines(True),fromfile='baseline output prefix',tofile='GREEN output prefix')).encode())
create('t15-owned-repair-proof.json',(json.dumps(dict(path=path,before_sha=sha(old),after_sha=sha(current),inverse_whole_file_exact=True,fixture=fixture,fixture_before_sha=sha(fixture_old),fixture_after_sha=sha(fixture_current),fixture_inverse_exact=True,scope='Only calibration validity/spacing/visibility span; public signature/default zoom/Overlay/projection order/modulo/strokes/colors/major pattern/loops/source ownership unchanged. No helper or new schema/API.',cost='Constant calibration setup and inherited O(width/spacing+height/spacing) draw work; max400pxzoom5 permits804 calls. No runtime allocation or timing measurement.',eof='Only owned final LF restored before execution if needed'),indent=2)+'\n').encode())
for name,base,prefix in [('t15-native-green','t15-native-red.init.gradle','t15-native-red'),('t15-coordinate-compat','t03-coordinate-compat.init.gradle','t03-coordinate-compat'),('t15-metrics-compat','t02-metrics-compat.init.gradle','t02-metrics-compat')]:
    create(name+'.init.gradle',(ref/base).read_bytes().replace(prefix.encode(),name.encode()))
print('Exact owned span inverse, prefix-only fixture and fresh invocation leaves frozen')
