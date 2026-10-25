from pathlib import Path
import hashlib,json,difflib
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference'
sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(name,data):
    with (ref/name).open('xb') as f:f.write(data)
path='feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/canvas/TargetTouchPreviewLoupeDrawer.kt'
old=(ref/'t03-before-TargetTouchPreviewLoupeDrawer.kt.snapshot').read_bytes();current=(root/path).read_bytes()
spans=[('import androidx.compose.ui.graphics.drawscope.withTransform\n',''),('', 'import androidx.compose.ui.unit.IntOffset\nimport androidx.compose.ui.unit.IntSize\n')]
# Restore removed unit imports at their original location, then reverse just crop/draw blocks.
inverse=current.replace(b'import androidx.compose.ui.graphics.drawscope.withTransform\n',b'',1)
inverse=inverse.replace(b'import androidx.compose.ui.unit.sp\n',b'import androidx.compose.ui.unit.IntOffset\nimport androidx.compose.ui.unit.IntSize\nimport androidx.compose.ui.unit.sp\n',1)
new='    val imageMagnification = displayScale * effectiveZoom'
previous='''    val cropW = ((loupeRadius * 2f) / displayScale) / effectiveZoom
    val cropH = ((loupeRadius * 2f) / displayScale) / effectiveZoom
    val srcX = (bmX - cropW / 2f).coerceIn(0f, (imgW - cropW).coerceAtLeast(0f)).toInt()
    val srcY = (bmY - cropH / 2f).coerceIn(0f, (imgH - cropH).coerceAtLeast(0f)).toInt()
    val srcWidth = minOf(cropW.toInt().coerceAtLeast(1), (imgW.toInt() - srcX).coerceAtLeast(1))
    val srcHeight = minOf(cropH.toInt().coerceAtLeast(1), (imgH.toInt() - srcY).coerceAtLeast(1))'''
inverse=inverse.replace(new.encode(),previous.encode(),1)
draw_new='''    // Keep the touched source pixel at lens center; the existing background pads image edges.
    withTransform({
        translate(loupeCenter.x - bmX * imageMagnification, loupeCenter.y - bmY * imageMagnification)
        scale(imageMagnification, imageMagnification, pivot = Offset.Zero)
    }) {
        drawImage(image = bitmap)
    }'''
draw_old='''    drawImage(
        image = bitmap,
        srcOffset = IntOffset(srcX, srcY),
        srcSize = IntSize(srcWidth, srcHeight),
        dstOffset = IntOffset((loupeCenter.x - loupeRadius).toInt(), (loupeCenter.y - loupeRadius).toInt()),
        dstSize = IntSize((loupeRadius * 2f).toInt(), (loupeRadius * 2f).toInt())
    )'''
assert inverse.count(draw_new.encode())==1;inverse=inverse.replace(draw_new.encode(),draw_old.encode(),1)
if inverse!=old:
    assert inverse+b'\n'==old
    create('t03-repair-eof-before.snapshot',current);current+=b'\n';(root/path).write_bytes(current);inverse+=b'\n'
assert inverse==old
create('t03-repaired-drawer.kt.snapshot',current)
create('t03-owned-drawer.diff',''.join(difflib.unified_diff(old.decode().splitlines(True),current.decode().splitlines(True),fromfile='baseline',tofile='bounded affine padding')).encode())
fixture='app/src/test/java/com/eli/ballisticspec/ui/target/TargetLoupeEdgeRenderingTest.kt'
fixture_old=(ref/'t03-native-pretest.kt.snapshot').read_bytes();fixture_current=(root/fixture).read_bytes()
assert fixture_current.count(b't03-native-green-')==1
inv=fixture_current.replace(b't03-native-green-',b't03-native-red-',1)
if inv!=fixture_old:
    assert inv+b'\n'==fixture_old;fixture_current+=b'\n';(root/fixture).write_bytes(fixture_current);inv+=b'\n'
assert inv==fixture_old
create('t03-green-fixture.kt.snapshot',fixture_current)
create('t03-green-prefix-only.diff',''.join(difflib.unified_diff(fixture_old.decode().splitlines(True),fixture_current.decode().splitlines(True),fromfile='RED artifact prefix',tofile='GREEN artifact prefix')).encode())
create('t03-owned-repair-proof.json',(json.dumps(dict(path=path,before_sha=sha(old),after_sha=sha(current),inverse_whole_file_exact=True,fixture=fixture,fixture_before_sha=sha(fixture_old),fixture_after_sha=sha(fixture_current),fixture_inverse_exact=True,scope='Only crop/draw spans and required imports; reticle/title/background/clip/source bitmap ownership/caller/API byte-exact. No source bitmap creation/copy/recycle in repaired draw block.',eof='Owned final LF restored if needed before tests; no whole-file recovery'),indent=2)+'\n').encode())
for name,base,oldprefix in [('t03-native-green','t03-native-red.init.gradle','t03-native-red'),('t03-coordinate-compat','t02-coordinate-compat.init.gradle','t02-coordinate-compat')]:
    data=(ref/base).read_bytes();create(name+'.init.gradle',data.replace(oldprefix.encode(),name.encode()))
print('Whole drawer inverse and capture-prefix-only fixture inverse exact; fresh leaves frozen')
