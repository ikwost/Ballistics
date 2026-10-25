from pathlib import Path
import hashlib,json,subprocess,xml.etree.ElementTree as ET
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference'
sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(name,data):
    with (ref/name).open('xb') as f:f.write(data)
proof=json.loads((ref/'t15-owned-repair-proof.json').read_bytes());path=proof['path'];fixture=proof['fixture']
assert sha((root/path).read_bytes())==proof['after_sha'] and sha((root/fixture).read_bytes())==proof['fixture_after_sha']
results=[];names=[]
for stage in ['t15-native-green','t15-coordinate-compat','t15-metrics-compat']:
    suite=ET.parse(ref/(stage+'.xml')).getroot();assert suite.attrib['failures']=='0' and suite.attrib['errors']=='0'
    assert json.loads((ref/(stage+'-exit.json')).read_bytes())['native_exit']==0
    records=sorted(p for p in ref.iterdir() if p.name.startswith(stage+'-executed') and p.suffix=='.json')
    for p in records:assert json.loads(p.read_bytes())['incremental'] is False
    results.append(dict(stage=stage,**suite.attrib,native_exit=0,actual_doFirst_false=len(records)))
    names += [stage+'.xml',stage+'-exit.json',stage+'-helper-output.txt',stage+'.init.gradle']
    names += [p.name for p in ref.iterdir() if p.name.startswith(stage+'-') and p.suffix=='.json']
captures=sorted(p for p in ref.iterdir() if p.name.startswith('t15-native-green-') and p.suffix=='.png');assert len(captures)==15
names += [p.name for p in captures]
protected=[]
for name in ['t15-planning-review-packet.json','t15-planning-supplement-review-packet.json','t15-corrected-pretest-review-packet.json','t15-preparation-review-packet.json','t03-final-source-review-packet.json','t03-documentation-review-packet.json','t02-final-source-review-packet.json','t13-final-source-review-packet.json','t05-final-source-review-packet.json','t17-final-source-review-packet.json']:
    data=(ref/name).read_bytes();packet=json.loads(data);exceptions=[]
    for p in packet['pinned_files']:
        current=sha((root/p['path']).read_bytes())
        if current==p['sha256']:continue
        assert p['path'] in [path,fixture] and p['sha256']==(proof['before_sha'] if p['path']==path else proof['fixture_before_sha'])
        exceptions.append(dict(path=p['path'],reason='Authorized calibration/spacing span or predeclared output prefix only'))
    protected.append(dict(packet=name,sha256=sha(data),pins_checked=len(packet['pinned_files']),approved_exceptions=exceptions,mismatches=0))
diff=subprocess.run(['git','diff','--check'],cwd=root,capture_output=True)
create('t15-source-diff-output.txt',diff.stdout+diff.stderr);create('t15-source-diff-exit.json',(json.dumps(dict(native_exit=diff.returncode))+'\n').encode());assert diff.returncode==0
qualification=dict(rendering='Eleven first rendering assertions RED -> GREEN, four baseline controls PASS; one physical-grid capability. Later line/gap probes GREEN-only. All15 captures immutable per stage.',fixture='Only output prefix differs; original pre-output row207->213 correction preserved as unexecuted analytical fixture refinement.',source='Only validity/spacing/strict screen threshold span. Existing Float projection/hypot->Float/division/modulo, signature/defaultzoom/Overlay/strokes/colors/major pattern/loops/source ownership exact. No helper/new API.',reference='Original stored-input Fraction ideal differs stagedFloat; .15/.2/10 atzoom5 is9.99999809screen and remains hidden. Exact binary .25/.75/100 gives2local/10screen equality visible. Unit periods8cm versus20.32inch, proportional2.54 relation, not equal one-unit spacing.',cost='O(1) calibration setup; inherited O(width/spacing+height/spacing) lines. At400pxzoom5 minlocal2 supports201lines peraxis/804 draw calls; source count increases vs old10pxfloor164. No timing/allocation/hardware claim.',limits='Actual scaled direct drawer desktop; no full Overlay gestures/lifecycle/device/DI correctness or arbitrarypixel identity certification. Existing instrumentation NOT_RUN. Wider grid/calibration invalid policy remains outside bounded repair.')
create('t15-final-source-results.json',(json.dumps(dict(results=results,captures=15,qualification=qualification),indent=2)+'\n').encode())
names += ['t15-final-source-results.json','t15-owned-repair-proof.json','t15-freeze-repair.py','t15-freeze-final-source.py','t15-owned-drawer.diff','t15-green-prefix-only.diff','t15-repaired-drawer.kt.snapshot','t15-green-fixture.kt.snapshot','t15-source-diff-output.txt','t15-source-diff-exit.json']
if (ref/'t15-repair-eof-before.snapshot').exists():names.append('t15-repair-eof-before.snapshot')
pins=[dict(path='docs/audits/math/reference/'+n,sha256=sha((ref/n).read_bytes())) for n in sorted(set(names))]
pins += [dict(path=p,sha256=sha((root/p).read_bytes())) for p in [path,fixture,'feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/canvas/TargetCanvasOverlay.kt','feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/util/TargetImageCoordinateUtil.kt','feature/target/impl/src/test/java/com/eli/ballisticspec/ui/target/util/TargetImageCoordinateUtilTest.kt','feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/util/TargetZoomMetrics.kt','feature/target/impl/src/test/java/com/eli/ballisticspec/ui/target/util/TargetZoomMetricsTest.kt']]
create('t15-final-source-review-packet.json',(json.dumps(dict(status='T15 bounded source/test frozen; HIGH pending',results=results,qualification=qualification,protected=protected,pinned_files=pins),indent=2)+'\n').encode())
print(sha((ref/'t15-final-source-review-packet.json').read_bytes()),len(pins));print([(r['stage'],r['tests'],r['timestamp'],r['actual_doFirst_false']) for r in results])
