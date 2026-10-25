from pathlib import Path
import hashlib,json,difflib
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference'
sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(name,data):
    with (ref/name).open('xb') as f:f.write(data)
overlay='feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/canvas/TargetCanvasOverlay.kt'
gesture='feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/canvas/TargetCanvasGestureHandler.kt'
maps={overlay:[
('    fun updateCanvasZoom(newZoom: Float) {\n        zoomScale = newZoom\n        panOffset = clampTargetCanvasPan(panOffset, canvasSize, newZoom)\n    }\n\n',''),
('                                .onSizeChanged {\n                                    canvasSize = it.toSize()\n                                    panOffset = clampTargetCanvasPan(panOffset, canvasSize, zoomScale)\n                                }','                                .onSizeChanged { canvasSize = it.toSize() }'),
('                                        onZoomChange = { updateCanvasZoom(it) },','                                        onZoomChange = { zoomScale = it },'),
('                                        onPanChange = { panOffset = clampTargetCanvasPan(it, canvasSize, zoomScale) },','                                        onPanChange = { panOffset = it },'),
('                                onZoomIn = { updateCanvasZoom((zoomScale + 0.5f).coerceAtMost(5.0f)) },','                                onZoomIn = { zoomScale = (zoomScale + 0.5f).coerceAtMost(5.0f) },'),
('                                onZoomOut = { updateCanvasZoom((zoomScale - 0.5f).coerceAtLeast(1.0f)) },','                                onZoomOut = { zoomScale = (zoomScale - 0.5f).coerceAtLeast(1.0f) },')],gesture:[('import androidx.compose.ui.geometry.Size\n','')]}
for indent,zoom in [('                    ','newZoom'),('                            ','currentZoom')]:
    new=f'{indent}val newPan = currentPan + panChange\n{indent}val clampedPan = clampTargetCanvasPan(newPan, Size(canvasWidth, canvasHeight), {zoom})'
    old=f'{indent}val maxPanX = (canvasWidth * ({zoom} - 1f)) / 2f\n{indent}val maxPanY = (canvasHeight * ({zoom} - 1f)) / 2f\n{indent}val newPan = currentPan + panChange\n{indent}val clampedPan = Offset(\n{indent}    newPan.x.coerceIn(-maxPanX, maxPanX),\n{indent}    newPan.y.coerceIn(-maxPanY, maxPanY)\n{indent})'
    maps[gesture].append((new,old))
proof=[]
for path,spans in maps.items():
    original=(ref/('t02-tagged-TargetCanvasOverlay.kt.snapshot' if path==overlay else 't02-before-TargetCanvasGestureHandler.kt.snapshot')).read_bytes()
    current=(root/path).read_bytes();inverse=current
    for new,old in spans:
        b=new.encode();assert inverse.count(b)==1;inverse=inverse.replace(b,old.encode(),1)
    if inverse!=original:
        assert inverse+b'\n'==original
        create('t02-repair-eof-before-'+Path(path).name+'.snapshot',current)
        current+=b'\n';(root/path).write_bytes(current);inverse+=b'\n'
    assert inverse==original
    diff='t02-repair-'+Path(path).stem+'.diff';create(diff,''.join(difflib.unified_diff(original.decode().splitlines(True),current.decode().splitlines(True),fromfile='baseline',tofile='bounded repair')).encode())
    snap='t02-repaired-'+Path(path).name+'.snapshot';create(snap,current)
    proof.append(dict(path=path,original_sha=sha(original),current_sha=sha(current),inverse_whole_file_exact=True,spans=spans,diff=diff,snapshot=snap))
create('t02-owned-repair-proof.json',(json.dumps(dict(records=proof,scope='Owner synchronous zoom/pan,size/pan; exact shared gesture bounds, factor2/cached currentPan/coordinates/reset unchanged',guard_policy='No new validity policy for unsupported inputs; same framework viewport and zoom1..5'),indent=2)+'\n').encode())
helper='feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/canvas/TargetCanvasPanClamp.kt'
test='feature/target/impl/src/test/java/com/eli/ballisticspec/ui/target/components/canvas/TargetCanvasPanClampTest.kt'
create('t02-clamp-reference-pretest.json',(json.dumps(dict(helper=helper,helper_sha=sha((root/helper).read_bytes()),test=test,test_sha=sha((root/test).read_bytes()),methods=6,policy='FIRST coverage; no fabricated original-helper RED',literals='400x300 z1.5:100,-75; z1:0;200x100z2:100,-50;400x300z2 cap200,-150;180,-140 retained; Size.Zero->0',tolerance_absolute_px=.001),indent=2)+'\n').encode())
for name,base,old in [('t02-native-green','t02-native-red-corrected.init.gradle','t02-native-red'),('t02-clamp-green','t13-decoder-green.init.gradle','t13-decoder-green'),('t02-coordinate-compat','t13-decoder-green.init.gradle','t13-decoder-green'),('t02-metrics-compat','t13-decoder-green.init.gradle','t13-decoder-green')]:
    data=(ref/base).read_bytes();assert old.encode() in data
    create(name+'.init.gradle',data.replace(old.encode(),name.encode()))
print('Exact two-file inverses, helper reference pretest and four fresh invocation leaves frozen')
