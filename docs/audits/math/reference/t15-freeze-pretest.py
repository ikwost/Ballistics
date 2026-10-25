from pathlib import Path
import hashlib, json
root=Path(__file__).resolve().parents[4]
ref=root/'docs/audits/math/reference'
sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(name,data):
    with (ref/name).open('xb') as f:f.write(data)
path='app/src/test/java/com/eli/ballisticspec/ui/target/TargetPhysicalGridRenderingTest.kt'
fixture=(root/path).read_bytes()
assert fixture.count(b'@Test fun ')==15
create('t15-native-pretest.kt.snapshot',fixture)
init=(ref/'t03-native-red.init.gradle').read_bytes().replace(b't03-native-red',b't15-native-red')
assert b't03-' not in init
create('t15-native-red.init.gradle',init)
policy=dict(status='T15 pre-output fixture frozen; tests NOT_RUN',methods=15,fixture=path,actual_route='Public drawer in scoped scale(zoom,pivot200,200), same owner zoom supplied once; measured400x400/mdpi before pixels. No bitmap display/Overlay gesture or instrumentation execution claim.',
    references='Binary .25/.75 at400 length100 gives exact2px local and10px screen atzoom5; line x10/20/30/40 at y207. Stored .15/.2 /10 stagedFloat yields9.999998092651367screen atzoom5, hidden. Ordinary length10 gives20px local. Unit span50px/6.25cm gives8px; represented inch length6.25f/2.54f givesapproximately20.32px. Atzoom2,pivot200: centimeter lines12/28/44/60; inch lines22/63/103/144. Literal gap probes separate.',
    thresholds='Absent: entire capturedredchannel>.1 count0. Visible literal x probe ±1pixel, red>.1 at y207; gap red<.02. These fixed raster thresholds freeze before outputs, no tuning.',
    controls='showfalse and nonfinite ref may already PASS. Missing/one/no-bitmap/coincident/zero/NaN/Inf length and fine threshold cases attributed individually only. Finitepositive viewport400 andzoom1/2/5 only; no zero-size/nativeunsupportedinput claims.',
    lineage='All15 baseline PNGs CREATE_NEW t15-native-red prefix. GREEN later permits ONLY t15-native-red->t15-native-green capture filename prefix with inverse proof; assertions/oracles unchanged, not whole-byte fixture identity.',
    source='No source patch/extraction; new helper direct tests later FIRSTcoverage if introduced. No device/DI/timing/allocation claims.')
create('t15-predeclared-native-policy.json',(json.dumps(policy,indent=2)+'\n').encode())
for leaf in ['t15-native-red-koin-diagnostic.json','t15-native-red-compiler-diagnostic.json']:
    assert not (ref/leaf).exists()
names=['t15-native-pretest.kt.snapshot','t15-native-red.init.gradle','t15-predeclared-native-policy.json','t15-freeze-pretest.py']
pins=[dict(path='docs/audits/math/reference/'+n,sha256=sha((ref/n).read_bytes())) for n in names]
pins.append(dict(path=path,sha256=sha(fixture)))
create('t15-pretest-review-packet.json',(json.dumps(dict(status='HIGH pretest pending; application unchanged',planning='C998C00AB1C9007C383EEBC7AF979E516132E38D6FF671ED80219FEBCCE34D52',supplement='C9A1A32892448F2D8C4F98B9A6F8203093E98ABD75F864900E6D2671DE9334A6',pinned_files=pins),indent=2)+'\n').encode())
print(sha((ref/'t15-pretest-review-packet.json').read_bytes()),len(pins))
