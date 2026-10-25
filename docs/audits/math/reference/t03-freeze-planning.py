from pathlib import Path
import hashlib,json,subprocess
from fractions import Fraction
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference'
sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(name,data):
    with (ref/name).open('xb') as f:f.write(data)
paths=['feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/canvas/TargetTouchPreviewLoupeDrawer.kt','feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/canvas/TargetCanvasOverlay.kt','feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/canvas/TargetImageDrawer.kt','feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/util/TargetImageCoordinateUtil.kt','feature/target/impl/src/test/java/com/eli/ballisticspec/ui/target/util/TargetImageCoordinateUtilTest.kt']
sources=[]
for path in paths:
    data=(root/path).read_bytes();name='t03-before-'+Path(path).name+'.snapshot';create(name,data);sources.append(dict(path=path,sha256=sha(data),snapshot=name))
cases=[]
for zoom,crop in [(1,Fraction(100)),(2,Fraction(50))]:
    for side,touch,edge in [('left',10,0),('right',590,600),('top',10,0),('bottom',590,600)]:
        cases.append(dict(zoom=zoom,side=side,touch_bitmap_px=touch,crop_bitmap_px=str(crop),logical_crop_start=str(Fraction(touch)-crop/2),edge_relative_lens_center_px=str((edge-touch)*260/crop)))
policy=dict(status='T03 read-only planning; native tests/extraction/repair NOT_RUN',checkpoint='2026-10-11',sources=sources,
    active_route='Overlay activeTouchPos is already pointer-local after its graphicsLayer. The separate loupe Canvas is unscaled. Actual public DrawScope.drawTouchPreviewIndicator performs top-aligned aspect-fit: scale=min(canvasW/imgW,canvasH/imgH), imgLeft=(canvasW-imgW*scale)/2,imgTop0; bitmap touch=(localTouch-imgOffset)/scale. No extra touch inverse zoom.',
    source_finding='Current crop origin clamps to bitmap bounds and stretches intersected integer source to full260 lens. Near edges the touched source point shifts from lens center; actual native baseline still required.',
    independent_reference='Keep logical centered crop even outside bitmap. Source point maps to lensCenter+(sourcePoint-bitmapTouch)*260/crop. Crop=260/(displayScale*3*max(zoom,1)). Outside-bitmap region is existing lens background, not stretched content.',cases=cases,
    actual_drawer_fixture='Proposed appSDK34 NATIVE/mdpi Canvas520x520 invoking ACTUAL public drawer with ImageBitmap600x600, source white with10x10blue marker around frozen bitmap touch, isScannerMode true/gridRed to avoid custom dots, existing crosshair preserved; showImpactNumbersfalse removes optional caption from probes only. loupeCenterXOverride260 =>lenscenter260,154,radius130,left130,top24. Measured capture520/density1 before pixels.',
    pixel_oracle='Predeclare marker diagonal samples center(+/-8,+/-8) blue away from reticle axes/dot. For bitmap touch10/crop100, edge=center-26; padding sample atcenter-34/backgroundRGB16,18,26 and inside samplecenter-18/white atperpendicular+70. Right/bottom signs reverse. Zoom2 usesedge52/padding60/inside44. Corner samples combine signs. Center marker and edge bounds are independent literal geometry, not derived from repaired helper.',
    provisional_methods='Left/right/top/bottom atzoom1 plus oppositecorners and left/right atzoom2; interior control; centeredX narrowbitmap300x600 touch150,300 canvas260,260 interior; top-aligned shortbitmap600x300 touch300,150 canvas260,130 interior. Final exact fixture/probes/channel tolerance and counts require separate HIGH pre-output gate.',
    proposed_repair='Only after actualRED/HIGH: preserve centered affine map with existing circularclip/background. Prefer scoped translate(lensCenter-bitmapTouch*imageMagnification),scale(imageMagnification,pivotZero),drawImage(originalBitmap). This renders the original bitmap through affine clip and leaves padding; no per-frame Bitmap.copy/create/recycle or shifted crosshair. Keep calibration/aim/shotreticle/title/background/mode/caller/zoom clamp unchanged. Source processing remains rendering-dependent, no allocation/latency claim.',
    primary=[dict(url='https://developer.android.com/reference/kotlin/androidx/compose/ui/graphics/drawscope/DrawScope',accessed='2026-10-11',supports='drawImage source/destination offsets and reusable DrawScope rendering'),dict(url='https://developer.android.com/reference/kotlin/androidx/compose/ui/graphics/drawscope/package-summary',accessed='2026-10-11',supports='Scoped drawing transforms/clip; transformation implementation reviewed before repair')],
    gates='HIGH planning then immutable native fixture/oracle beforeoutputs; actual drawerRED then HIGHprep. No absent-helper RED or extraction needed because public active DrawScope function is directly callable. Unchanged coordinate4 compatibility and source-bounded Overlay pointer/caller proof after repair. Device loupe parity/IME/hardware NOT_RUN noemulator; timing/nativeallocation unmeasured.')
create('t03-predeclared-planning.json',(json.dumps(policy,indent=2)+'\n').encode())
for name,args in [('t03-before-worktree-status.raw',['git','status','--porcelain=v1','-z','--untracked-files=all']),('t03-before-owned-source-diff.txt',['git','diff','--',*paths])]:
    result=subprocess.run(args,cwd=root,capture_output=True);assert result.returncode==0;create(name,result.stdout)
protected=[]
for name in ['t02-final-source-review-packet.json','t02-documentation-review-packet.json','t13-final-source-review-packet.json','t05-final-source-review-packet.json','t17-final-source-review-packet.json']:
    data=(ref/name).read_bytes();packet=json.loads(data)
    for p in packet['pinned_files']:assert sha((root/p['path']).read_bytes())==p['sha256']
    protected.append(dict(packet=name,sha256=sha(data),pins_checked=len(packet['pinned_files']),mismatches=0))
names=[s['snapshot'] for s in sources]+['t03-predeclared-planning.json','t03-before-worktree-status.raw','t03-before-owned-source-diff.txt','t03-freeze-planning.py']
pins=[dict(path='docs/audits/math/reference/'+n,sha256=sha((ref/n).read_bytes())) for n in names]
pins += [dict(path=s['path'],sha256=s['sha256']) for s in sources]
create('t03-planning-review-packet.json',(json.dumps(dict(status='HIGH planning pending; application unchanged',protected=protected,pinned_files=pins),indent=2)+'\n').encode())
print(sha((ref/'t03-planning-review-packet.json').read_bytes()),len(pins))
