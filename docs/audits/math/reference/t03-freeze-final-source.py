from pathlib import Path
import hashlib,json,subprocess,xml.etree.ElementTree as ET
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference'
sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(name,data):
    with (ref/name).open('xb') as f:f.write(data)
proof=json.loads((ref/'t03-owned-repair-proof.json').read_bytes());path=proof['path'];fixture=proof['fixture']
assert sha((root/path).read_bytes())==proof['after_sha'];assert sha((root/fixture).read_bytes())==proof['fixture_after_sha']
results=[];names=[]
for stage in ['t03-native-green','t03-coordinate-compat']:
    suite=ET.parse(ref/(stage+'.xml')).getroot();assert suite.attrib['failures']=='0' and suite.attrib['errors']=='0'
    assert json.loads((ref/(stage+'-exit.json')).read_bytes())['native_exit']==0
    records=sorted(p for p in ref.iterdir() if p.name.startswith(stage+'-executed') and p.suffix=='.json')
    for p in records:assert json.loads(p.read_bytes())['incremental'] is False
    results.append(dict(stage=stage,**suite.attrib,native_exit=0,actual_doFirst_false=len(records)))
    names += [stage+'.xml',stage+'-exit.json',stage+'-helper-output.txt',stage+'.init.gradle']
    names += [p.name for p in ref.iterdir() if p.name.startswith(stage+'-') and p.suffix=='.json']
captures=sorted(p for p in ref.iterdir() if p.name.startswith('t03-native-green-') and p.suffix=='.png');assert len(captures)==19;names += [p.name for p in captures]
protected=[]
for name in ['t03-planning-review-packet.json','t03-pretest-review-packet.json','t03-preparation-review-packet.json','t02-final-source-review-packet.json','t02-documentation-review-packet.json','t13-final-source-review-packet.json','t05-final-source-review-packet.json','t17-final-source-review-packet.json']:
    data=(ref/name).read_bytes();packet=json.loads(data);exceptions=[]
    for p in packet['pinned_files']:
        current=sha((root/p['path']).read_bytes())
        if current==p['sha256']:continue
        assert p['path'] in [path,fixture]
        assert p['sha256']==(proof['before_sha'] if p['path']==path else proof['fixture_before_sha'])
        exceptions.append(dict(path=p['path'],reason='Authorized bounded drawer spans or predeclared capture-prefix-only fixture exception'))
    protected.append(dict(packet=name,sha256=sha(data),pins_checked=len(packet['pinned_files']),approved_exceptions=exceptions,mismatches=0))
diff=subprocess.run(['git','diff','--check'],cwd=root,capture_output=True);create('t03-source-diff-output.txt',diff.stdout+diff.stderr);create('t03-source-diff-exit.json',(json.dumps(dict(native_exit=diff.returncode))+'\n').encode());assert diff.returncode==0
qualification=dict(rendering='Sixteen edge rendering cases corrected, one centered-crop capability; three controls baselinePASS. Baseline first red-channel onlyRED; later channels/inside/diagonal probes GREEN coverage.',fixture='All assertions/inputs/oracle exact; only predeclared capture filenameprefix changed. Baseline19 and GREEN19 PNGs immutable.',source='Only crop/draw spans/imports; existing circularclip/background/crosshair/title/bitmapownership/caller/pointer-localcoords exact. Affine originalbitmap with scopedrestore no per-frame bitmap create/copy/recycle by source inspection.',limits='Direct drawer presentation, no actual Overlay input/lifecycle or physicaldevice equivalence. No runtimeallocation/timing/DI correctness certification. Float transform/filtering and raster precision are bounded by fixed probes, not exact arbitrarypixel claims.')
create('t03-final-source-results.json',(json.dumps(dict(results=results,captures=19,qualification=qualification),indent=2)+'\n').encode())
names += ['t03-final-source-results.json','t03-owned-repair-proof.json','t03-freeze-repair.py','t03-freeze-final-source.py','t03-owned-drawer.diff','t03-green-prefix-only.diff','t03-repaired-drawer.kt.snapshot','t03-green-fixture.kt.snapshot','t03-source-diff-output.txt','t03-source-diff-exit.json']
if (ref/'t03-repair-eof-before.snapshot').exists():names.append('t03-repair-eof-before.snapshot')
pins=[dict(path='docs/audits/math/reference/'+n,sha256=sha((ref/n).read_bytes())) for n in sorted(set(names))]
pins += [dict(path=p,sha256=sha((root/p).read_bytes())) for p in [path,fixture,'feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/canvas/TargetCanvasOverlay.kt','feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/util/TargetImageCoordinateUtil.kt','feature/target/impl/src/test/java/com/eli/ballisticspec/ui/target/util/TargetImageCoordinateUtilTest.kt']]
create('t03-final-source-review-packet.json',(json.dumps(dict(status='T03 bounded source/test freeze; HIGH pending',results=results,qualification=qualification,protected=protected,pinned_files=pins),indent=2)+'\n').encode())
print(sha((ref/'t03-final-source-review-packet.json').read_bytes()),len(pins));print([(r['stage'],r['tests'],r['timestamp'],r['actual_doFirst_false']) for r in results])
