from pathlib import Path
from fractions import Fraction
import struct,hashlib,json,subprocess
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference'
sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(name,data):
    with (ref/name).open('xb') as f:f.write(data)
paths=[
'core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/PlaceCalibrationPointUseCase.kt',
'core/domain/src/test/java/com/eli/ballisticspec/domain/usecase/PlaceCalibrationPointUseCaseTest.kt',
'feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/TargetAnalysisViewModel.kt',
'feature/target/impl/src/test/java/com/eli/ballisticspec/ui/target/TargetAnalysisViewModelTest.kt']
sources=[]
for path in paths:
    b=(root/path).read_bytes();name='t05-before-'+Path(path).name+'.snapshot';create(name,b)
    sources.append(dict(path=path,sha256=sha(b),snapshot=name,test_methods=b.count(b'@Test') if '/test/' in path else None))
def q(x):return Fraction(struct.unpack('f',struct.pack('f',x))[0])
cases=[('landscape',2,(.7,.5),(.5,.8),(.5,.5),'P2'),('portrait',.5,(.8,.5),(.5,.7),(.5,.5),'P1'),('binary_tie',2,(.75,.5),(.5,1),(.5,.5),'P1')]
refs=[]
for name,a,p1,p2,tap,winner in cases:
    distances=[]
    for p in [p1,p2]:
        dx=q(tap[0])-q(p[0]);dy=q(tap[1])-q(p[1]);d=(q(a)*dx)**2+dy**2
        distances.append(str(d))
    assert ('P1' if Fraction(distances[0])<=Fraction(distances[1]) else 'P2')==winner
    refs.append(dict(name=name,aspect=a,p1=p1,p2=p2,tap=tap,expected=winner,squared_distances_exact_stored_float=distances))
policy=dict(status='T05 planning/pretest reference freeze; no new tests executed or production changed',cases=refs,
 baseline='Actual existing VM CALIBRATE_SCALE route uses old 2-argument use case. Add landscape/portrait assertions against actual action/state; intended baseline failures are nearest-pin identity, not nonexistent overload compilation.',
 compatibility='Keep existing two-argument invoke body and ABI byte-exact; existing domain4 and VM21 methods preserved. Initial P1/P2 placement, square and exact binary tie controls. New 3-argument image-aware references are FIRST coverage after addition.',
 repair='Explicit overload accepts positive finite aspect, including 0.005 (no 0.01 floor); convert coordinates to Double BEFORE subtraction, squared image metric (aspect*dx)^2+dy^2; <= ties select P1. Actual VM passes currentDomain.aspectRatio.',
 exclusions=['No new nonfinite-point policy','No 5px hit threshold','No rotation or reinitialization change','No resource/schema/API removal','No physical-device or accuracy certification'],
 reference='Exact Fraction arithmetic over stored IEEE Float coordinates; literal expectations fixed before observations',sources=sources)
create('t05-predeclared-planning.json',(json.dumps(policy,indent=2)+'\n').encode('utf-8'))
status=subprocess.run(['git','status','--porcelain=v1','-z','--untracked-files=all'],cwd=root,capture_output=True);assert status.returncode==0
create('t05-before-worktree-status.raw',status.stdout)
diff=subprocess.run(['git','diff','--',*paths],cwd=root,capture_output=True);assert diff.returncode==0
create('t05-before-owned-source-diff.txt',diff.stdout)
protected=[]
for name in ['t17-final-source-review-packet.json','t17-documentation-review-packet.json']:
    packet=json.loads((ref/name).read_bytes())
    for p in packet['pinned_files']:assert sha((root/p['path']).read_bytes())==p['sha256']
    protected.append(dict(packet=name,sha256=sha((ref/name).read_bytes()),pins_checked=len(packet['pinned_files']),mismatches=0))
names=[s['snapshot'] for s in sources]+['t05-predeclared-planning.json','t05-before-worktree-status.raw','t05-before-owned-source-diff.txt','t05-freeze-planning.py']
pins=[dict(path='docs/audits/math/reference/'+n,sha256=sha((ref/n).read_bytes())) for n in names]
pins.extend(dict(path=s['path'],sha256=s['sha256']) for s in sources)
create('t05-planning-review-packet.json',(json.dumps(dict(status='HIGH planning review pending; execution/patch NOT_RUN',protected=protected,pinned_files=pins),indent=2)+'\n').encode('utf-8'))
print(sha((ref/'t05-planning-review-packet.json').read_bytes()),len(pins),sources)
