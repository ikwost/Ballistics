from pathlib import Path
import hashlib,json,subprocess,xml.etree.ElementTree as ET
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference'
sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(name,data):
    with (ref/name).open('xb') as f:f.write(data)
stages=['t02-native-green','t02-clamp-green','t02-coordinate-compat','t02-metrics-compat']
results=[];names=[]
for stage in stages:
    suite=ET.parse(ref/(stage+'.xml')).getroot();assert suite.attrib['failures']=='0' and suite.attrib['errors']=='0'
    assert json.loads((ref/(stage+'-exit.json')).read_bytes())['native_exit']==0
    records=sorted(p for p in ref.iterdir() if p.name.startswith(stage+'-executed') and p.suffix=='.json')
    for p in records:assert json.loads(p.read_bytes())['incremental'] is False
    results.append(dict(stage=stage,**suite.attrib,native_exit=0,actual_doFirst_false=len(records)))
    names += [stage+'.xml',stage+'-exit.json',stage+'-helper-output.txt',stage+'.init.gradle']
    names += [p.name for p in ref.iterdir() if p.name.startswith(stage+'-') and p.suffix=='.json']
fixture='app/src/test/java/com/eli/ballisticspec/ui/target/TargetCanvasPanBoundaryTest.kt'
assert (root/fixture).read_bytes()==(ref/'t02-native-pretest.kt.snapshot').read_bytes()
proof=json.loads((ref/'t02-owned-repair-proof.json').read_bytes());counterparts={p['path']:p for p in proof['records']}
for path,p in counterparts.items():assert sha((root/path).read_bytes())==p['current_sha']
protected=[]
for name in ['t02-planning-review-packet.json','t02-semantics-seam-review-packet.json','t02-pretest-corrected-review-packet.json','t02-preparation-review-packet.json','t13-final-source-review-packet.json','t13-documentation-final-review-packet.json','t05-final-source-review-packet.json','t17-final-source-review-packet.json']:
    data=(ref/name).read_bytes();packet=json.loads(data);exceptions=[]
    for p in packet['pinned_files']:
        current=sha((root/p['path']).read_bytes())
        if current==p['sha256']:continue
        assert p['path'] in counterparts
        exceptions.append(dict(path=p['path'],reason='Authorized T02 owned clamp source spans; tagged/original snapshots preserved'))
    protected.append(dict(packet=name,sha256=sha(data),pins_checked=len(packet['pinned_files']),approved_exceptions=exceptions,mismatches=0))
diff=subprocess.run(['git','diff','--check'],cwd=root,capture_output=True)
create('t02-source-diff-output.txt',diff.stdout+diff.stderr);assert diff.returncode==0
create('t02-source-diff-exit.json',(json.dumps(dict(native_exit=diff.returncode))+'\n').encode())
qualification=dict(native='Unchanged9 methods GREEN; original3 first panX RED now PASS; panY later assertions GREEN coverage',new_helper='Six analytical references FIRST coverage PASS, not old-helper RED',gesture='Real single-pointer injection/control executed; shared multi-pointer arithmetic source-integrated but native pinch execution NOT_RUN',cost='Bounds arithmetic constant source work; existing O(impacts) handle checks preserved; timing/allocation/device/DI correctness NOT_RUN',scope='Owner synchronous zoom/pan,size/pan plus both gesture clamp sites; factor2/local coordinates/cached state/controls/effectkeys/reset/Sidebar/API unchanged')
create('t02-final-source-results.json',(json.dumps(dict(results=results,qualification=qualification),indent=2)+'\n').encode())
names += ['t02-final-source-results.json','t02-owned-repair-proof.json','t02-freeze-repair.py','t02-clamp-reference-pretest.json','t02-freeze-final-source.py','t02-source-diff-output.txt','t02-source-diff-exit.json']
for p in proof['records']:names += [p['diff'],p['snapshot']]
names += [p.name for p in ref.iterdir() if p.name.startswith('t02-repair-eof-before-')]
paths=list(counterparts)+[fixture,'feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/canvas/TargetCanvasPanClamp.kt','feature/target/impl/src/test/java/com/eli/ballisticspec/ui/target/components/canvas/TargetCanvasPanClampTest.kt','feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/canvas/TargetCanvasActionSidebar.kt','feature/target/impl/src/test/java/com/eli/ballisticspec/ui/target/util/TargetImageCoordinateUtilTest.kt','feature/target/impl/src/test/java/com/eli/ballisticspec/ui/target/util/TargetZoomMetricsTest.kt']
pins=[dict(path='docs/audits/math/reference/'+n,sha256=sha((ref/n).read_bytes())) for n in sorted(set(names))]
pins += [dict(path=p,sha256=sha((root/p).read_bytes())) for p in paths]
packet=dict(status='T02 bounded source/test freeze; HIGH review pending',results=results,qualification=qualification,protected=protected,pinned_files=pins)
create('t02-final-source-review-packet.json',(json.dumps(packet,indent=2)+'\n').encode())
print(sha((ref/'t02-final-source-review-packet.json').read_bytes()),len(pins));print([(r['stage'],r['tests'],r['timestamp'],r['actual_doFirst_false']) for r in results])
