from pathlib import Path
import hashlib,json
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference'
sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(name,data):
    with (ref/name).open('xb') as f:f.write(data)
path='app/src/test/java/com/eli/ballisticspec/ui/target/TargetLoupeEdgeRenderingTest.kt';fixture=(root/path).read_bytes();assert fixture.count(b'@Test fun ')==19
assert not any(p.name.startswith('t03-native-red-') and p.suffix=='.png' for p in ref.iterdir())
create('t03-native-pretest.kt.snapshot',fixture)
init=(ref/'t02-native-green.init.gradle').read_bytes();assert b't02-native-green' in init
create('t03-native-red.init.gradle',init.replace(b't02-native-green',b't03-native-red'))
policy=dict(status='HIGH pre-output adequacy required; tests NOT_RUN',methods=19,defect_cases=16,controls=3,
    inputs='Canvas520x520 mdpi/density1; actual public drawer; bitmap600x600 white,10x10 blue marker integer [x-5,x+5) and[y-5,y+5), isScannerModetrue keeps existing Red reticle/crosshair, no custom mode dot; optional title disabled by existing showImpactNumbersfalse argument; lenscenter260,154/radius130. Sourcebitmap created once in test, no production changes.',
    padding_cases='Left/right/top/bottom zoom1, oppositecorners, left/rightzoom2 separate from marker cases. Edge relativecenter26 atz1,52 atz2. Padding-first outside sample±34 vsinside±18 atperpendicular+70;zoom2±60/±44. Corner probesboth±34 vsboth±18. IndependentexpectedpaddingRGB16,18,26,insidewhite255x3. Markers not at edge-color probes.',
    marker_cases='Separate sameeightedge cases; diagonal lenscenter(+/-8,+/-8) expectedblue0,0,255. Centerdotradius4.5/axisstroke/ring/title cannot cover declared samples. Tenpixelmarker at2.6scale coversdiagonals with >3px border margin; at5.2scale greater margin.',
    control_literals='Interior 600x600 touch (300,300) / local (260,260); narrow 300x600 touch (150,300) / local (260,260) proves centered X; short 600x300 touch (300,150) / local (260,130) proves top 0. Same blue marker oracle.',
    tolerance='Absolute20 per8bitR/G/Bchannel fixedbeforeoutputs; capture520x520/density1 exact beforepixels; no color/range threshold tuning afteroutputs',
    capture_protocol='CREATE_NEW t03-native-red-method.png before colorassertions; baselinepaths immutable. Predeclared GREEN fixture exception only filenameprefix t03-native-red->t03-native-green, exactinverseproof; assertions/inputs/oracle/drawargsunchanged. No PNGoverwrite/delete/move.',
    attribution='Separatepadding/markermethods; first failedchannel is independentlyRED, laterchannels/probesGREENcoverage. Failedcapture/preconditions are fixture/harness outcomes, not geometryRED.',
    source='Planning14 current sources unchanged; no extraction/seam needed. Primaryfullpage fetch4MB failure; officialsearchAPIexcerpts used, cached transform/defaultfilter tocorroborate beforefuturepatch. No fullarchivedprimaryclaim.',
    harness='Existing nativeSDK34 scoped compilerfalse/Koinbypass freshleaf; DIcorrectnessNOT_RUN. Nativeinputinteraction/Overlaylifecycle not exercised by directdrawer presentation fixture, physicaldevice/latency/allocationNOT_RUN.')
create('t03-native-pretest-policy.json',(json.dumps(policy,indent=2)+'\n').encode())
pins=[dict(path=path,sha256=sha(fixture))]
for name in ['t03-native-pretest.kt.snapshot','t03-native-red.init.gradle','t03-native-pretest-policy.json','t03-freeze-pretest.py']:
    pins.append(dict(path='docs/audits/math/reference/'+name,sha256=sha((ref/name).read_bytes())))
create('t03-pretest-review-packet.json',(json.dumps(dict(status='HIGH fixture review pending; sourceunchanged',pinned_files=pins),indent=2)+'\n').encode())
print(sha((ref/'t03-pretest-review-packet.json').read_bytes()),len(pins))
