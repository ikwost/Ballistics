from pathlib import Path
import hashlib,json,difflib
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference'
sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(name,data):
    with (ref/name).open('xb') as f:f.write(data)
path='feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/canvas/TargetCanvasOverlay.kt'
old=(ref/'t02-before-TargetCanvasOverlay.kt.snapshot').read_bytes();current=(root/path).read_bytes()
spans=[
'import androidx.compose.ui.platform.testTag\nimport androidx.compose.ui.semantics.SemanticsPropertyKey\nimport androidx.compose.ui.semantics.semantics\n',
'internal val TargetCanvasZoomKey = SemanticsPropertyKey<Float>("TargetCanvasZoom")\ninternal val TargetCanvasPanXKey = SemanticsPropertyKey<Float>("TargetCanvasPanX")\ninternal val TargetCanvasPanYKey = SemanticsPropertyKey<Float>("TargetCanvasPanY")\ninternal val TargetCanvasWidthKey = SemanticsPropertyKey<Float>("TargetCanvasWidth")\ninternal val TargetCanvasHeightKey = SemanticsPropertyKey<Float>("TargetCanvasHeight")\n\n',
'            .testTag("target-canvas-transform-state")\n            .semantics {\n                this[TargetCanvasZoomKey] = zoomScale\n                this[TargetCanvasPanXKey] = panOffset.x\n                this[TargetCanvasPanYKey] = panOffset.y\n                this[TargetCanvasWidthKey] = canvasSize.width\n                this[TargetCanvasHeightKey] = canvasSize.height\n            }\n']
inverse=current
for span in spans:
    b=span.encode('utf-8');assert inverse.count(b)==1;inverse=inverse.replace(b,b'',1)
if inverse!=old:
    assert inverse+b'\n'==old
    create('t02-seam-patch-eof-before.snapshot',current)
    current+=b'\n';(root/path).write_bytes(current);inverse+=b'\n'
assert inverse==old
create('t02-tagged-TargetCanvasOverlay.kt.snapshot',current)
create('t02-semantics-seam.diff',''.join(difflib.unified_diff(old.decode().splitlines(True),current.decode().splitlines(True),fromfile='original',tofile='read-only semantics seam')).encode())
create('t02-semantics-seam-proof.json',(json.dumps(dict(original_sha=sha(old),tagged_sha=sha(current),inverse_whole_file_exact=True,only_spans=spans,policy='Internal read-only test metadata; no actions/setters/description/layout/callback/glyph/geometry changes; compile/tests NOT_RUN',eof='Only owned missing final LF recovered if apply_patch removed it'),indent=2)+'\n').encode())
protected=[]
for name in ['t13-final-source-review-packet.json','t13-documentation-final-review-packet.json','t05-final-source-review-packet.json','t17-final-source-review-packet.json']:
    data=(ref/name).read_bytes();packet=json.loads(data)
    for p in packet['pinned_files']:assert sha((root/p['path']).read_bytes())==p['sha256']
    protected.append(dict(packet=name,sha256=sha(data),pins_checked=len(packet['pinned_files']),mismatches=0))
names=['t02-tagged-TargetCanvasOverlay.kt.snapshot','t02-semantics-seam.diff','t02-semantics-seam-proof.json','t02-freeze-semantics-seam.py']
optional=ref/'t02-seam-patch-eof-before.snapshot'
if optional.exists():names.append(optional.name)
pins=[dict(path='docs/audits/math/reference/'+n,sha256=sha((ref/n).read_bytes())) for n in names]
pins.append(dict(path=path,sha256=sha(current)))
create('t02-semantics-seam-review-packet.json',(json.dumps(dict(status='Mechanical HIGH required before tests; NOT_RUN',protected=protected,pinned_files=pins),indent=2)+'\n').encode())
print(sha((ref/'t02-semantics-seam-review-packet.json').read_bytes()),len(pins))
