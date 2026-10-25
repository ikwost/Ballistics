from pathlib import Path
import hashlib,json,subprocess
from fractions import Fraction
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference'
sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(name,data):
    with (ref/name).open('xb') as f:f.write(data)
paths=[
'feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/canvas/TargetCanvasOverlay.kt',
'feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/canvas/TargetCanvasGestureHandler.kt',
'feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/canvas/TargetCanvasActionSidebar.kt',
'feature/target/impl/src/test/java/com/eli/ballisticspec/ui/target/util/TargetImageCoordinateUtilTest.kt',
'feature/target/impl/src/test/java/com/eli/ballisticspec/ui/target/util/TargetZoomMetricsTest.kt']
sources=[]
for path in paths:
    data=(root/path).read_bytes();snapshot='t02-before-'+Path(path).name+'.snapshot';create(snapshot,data)
    sources.append(dict(path=path,sha256=sha(data),snapshot=snapshot))
cases=[]
for w,h,z,x,y in [(400,300,Fraction(3,2),180,-140),(400,300,1,100,-75),(200,100,2,180,-140),(400,300,2,180,-140)]:
    bx=Fraction(w)*(z-1)/2;by=Fraction(h)*(z-1)/2
    cases.append(dict(width_px=w,height_px=h,zoom=str(z),pan_before=[x,y],bounds=[str(bx),str(by)],expected=[str(min(bx,max(-bx,x))),str(min(by,max(-by,y)))]))
policy=dict(status='Planning only; no source seam/test/repair executed',local_checkpoint='2026-10-11',sources=sources,
    source_routes=dict(owner='TargetCanvasOverlay remembered zoomScale/panOffset/canvasSize',gesture='TargetCanvasGestureHandler multi-pointer and single drag clamp with width*(zoom-1)/2, height*(zoom-1)/2; pan multiplier2 preserved',sidebar='Overlay zoom in/out callbacks change zoom only; Sidebar delegates existing callbacks',resize='Overlay onSizeChanged updates canvasSize only',reset='LaunchedEffect URI/scanner reset and explicit reset both zoom1/pan0; preserve'),
    independent_geometry='Centered scaled canvas covers viewport when absolute pan <= dimension*(zoom-1)/2. Exact Fraction literals are independent geometry, not a copied production helper.',cases=cases,absolute_tolerance_px=.001,
    proposed_observation_seam='Subject to HIGH: add internal read-only custom semantics keys for remembered zoom, panX/panY and canvas width/height plus one stable testTag to the untransformed Overlay outer Box. No setters/actions/public callback/behavior changes. Freeze exact tag spans and inverse-byte proof; HIGH mechanical gate before baseline.',
    proposed_actual_regressions='Named app SDK34 NATIVE TargetCanvasPanBoundaryTest mounts actual Overlay with encoded image, measured400x300 mdpi, empty impacts/no calibration handles. Real existing sidebar Zoom In twice establishes zoom2. Actual pointer drag establishes observed pan180,-140 with factor2; assert exact preparation before Zoom Out twice and resize200x100. Observe actual remembered state via semantics, never set state through seam or copy callbacks into test harness. Reset and gesture-clamp controls separately attributed.',
    injection_policy='Freeze precise pointer coordinates/timing after seam review and actual node bounds. Coordinate transforms needed solely in test injection from measured root/local geometry; no app inverse-zoom patch. A single deliberate event delta avoids inference from multiple dynamically transformed moves. If exact setup fails, classify harness precondition, not clamp RED; max3 hypotheses.',
    controls='Initial1/pan0; sidebar zoom-in valid pan unchanged; explicit reset; URI/scanner existing reset; gesture clamp stays valid. Existing coordinate/zoom classes unchanged compatibility. Native mobile touch/device behavior NOT_RUN; existing instrumentation not executed.',
    repair_scope='Only after actual RED/HIGH: shared physical clamp for zoom/sidebar/resize routes, preserving gesture factor2/local coordinates/hit tests/zoom1..5/reset policy. Any old gesture clamp extraction requires exact mechanical HIGH before execution; new helper references are first coverage, never nonexistent-helper RED.',
    primary=[dict(url='https://developer.android.com/develop/ui/compose/touch-input/pointer-input/understand-gestures',accessed='2026-10-11',supports='Official raw pointer events and performTouchInput testing; source/runtime proof still needed for exact transformed local coordinates')],
    cost='Clamp arithmetic is constant source cost; pointer hit-test and rendering costs unchanged. Timing/allocation/device claims NOT_RUN.')
create('t02-predeclared-planning.json',(json.dumps(policy,indent=2)+'\n').encode('utf-8'))
for name,args in [('t02-before-worktree-status.raw',['git','status','--porcelain=v1','-z','--untracked-files=all']),('t02-before-owned-source-diff.txt',['git','diff','--',*paths])]:
    result=subprocess.run(args,cwd=root,capture_output=True);assert result.returncode==0;create(name,result.stdout)
protected=[]
for name in ['t13-final-source-review-packet.json','t13-documentation-final-review-packet.json','t05-final-source-review-packet.json','t17-final-source-review-packet.json']:
    data=(ref/name).read_bytes();packet=json.loads(data)
    for p in packet['pinned_files']:assert sha((root/p['path']).read_bytes())==p['sha256']
    protected.append(dict(packet=name,sha256=sha(data),pins_checked=len(packet['pinned_files']),mismatches=0))
names=[s['snapshot'] for s in sources]+['t02-predeclared-planning.json','t02-before-worktree-status.raw','t02-before-owned-source-diff.txt','t02-freeze-planning.py']
pins=[dict(path='docs/audits/math/reference/'+n,sha256=sha((ref/n).read_bytes())) for n in names]
pins.extend(dict(path=s['path'],sha256=s['sha256']) for s in sources)
create('t02-planning-review-packet.json',(json.dumps(dict(status='T02 HIGH planning pending; production/tests NOT_RUN',protected=protected,pinned_files=pins),indent=2)+'\n').encode('utf-8'))
print(sha((ref/'t02-planning-review-packet.json').read_bytes()),len(pins))
