from pathlib import Path
import hashlib, json, subprocess, struct
from fractions import Fraction

root = Path(__file__).resolve().parents[4]
ref = root / 'docs/audits/math/reference'
sha = lambda b: hashlib.sha256(b).hexdigest().upper()
def create(name, data):
    with (ref / name).open('xb') as f:
        f.write(data)
def stored(value):
    return Fraction(struct.unpack('!f', struct.pack('!f', value))[0])

paths = [
    'feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/canvas/TargetGridDrawer.kt',
    'feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/canvas/TargetCanvasOverlay.kt',
    'feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/util/TargetImageCoordinateUtil.kt',
    'feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/util/TargetZoomMetrics.kt',
    'app/src/androidTest/java/com/eli/ballisticspec/ui/target/components/canvas/TargetGridDrawerTest.kt',
]
sources = []
for path in paths:
    data = (root / path).read_bytes()
    name = 't15-before-' + Path(path).name + '.snapshot'
    create(name, data)
    sources.append(dict(path=path, sha256=sha(data), snapshot=name))

span = (stored(.2) - stored(.15)) * 400
period = span / 10
policy = dict(
    status='T15 read-only planning; tests, extraction and repair NOT_RUN', checkpoint='2026-10-11', sources=sources,
    active_route='Public DrawScope.drawPhysicalTargetGrid already accepts zoomScale default1. Overlay passes owner zoom inside its scaled image Canvas. Existing native instrumentation is crash-only and NOT_RUN here; direct desktop native drawer fixtures can exercise actual rendering without extraction.',
    source_finding='Current valid distance/referenceLength is floored to10 local pixels. Missing references/bitmap/calibration fabricate100 local pixels. These are source findings awaiting actual baseline, not executed RED.',
    supported_policy='Require bitmap, positive finite viewport dimensions and referenceLength, two finite distinct normalized references, finite positive projected distance and one-unit spacing. Preserve coordinate fit, physical selected-unit meaning, anchor modulo, line colors/strokes/every-fifth major pattern and existing public signature/default zoom. Hide when spacing*zoomScale<10 screen pixels; equality visible. Supported owner zoom1..5. No new unit conversion, calibration mutation, API or unrelated nonfinite policy.',
    independent_references=dict(stored_float_normalized_span_canvas_px=str(span), stored_float_period_local_px=str(period), ideal_period_local_px=2, zoom1='hidden', zoom5='visible near10 screen px; fixture must account for actual storedFloat rounding', tolerance_local_px=.001, unit_example='50.8 bitmap px at400/1000 fit gives20.32 local span; divide by2.54cm ->8 local px per cm, divide by1inch ->20.32 local px per inch. 2.54*cmPeriod=inchPeriod, not equal one-unit grids.'),
    fixture_plan='App SDK34 NATIVE actual public drawer on measured400x400/mdpi black Canvas, bitmap1000x1000, controlled red grid. Freeze independent pixel probes/count windows before outputs. Separate no-calibration/one-reference/no-bitmap/zero-or-invalid-length/coincident-reference suppression cases; valid ordinary spacing control; fine spacing zoom1 hidden vs zoom5 visible with source transform scaling. Use binary-exact normalized reference span for equality10 threshold to avoid .15/.2 rounding ambiguity. Unit fixtures pin8 versus20.32 local periods and proportional equivalence separately. Invalid numeric cases must avoid old endless loop; review baseline safety before launch.',
    numerical_scope='No helper exists; actual native renderer RED carries provenance. If internal layout helper is introduced after actualRED, its analytical tests are FIRST coverage. Do not fabricate absent-helper compileRED. Exact storedFloat reference above is independent Fraction arithmetic before pixel outputs, not a copy of future implementation.',
    cost='At supported maxzoom5, visibility requires local spacing>=2px. For400px full Canvas, at most201 lines per axis and804 shadow+color draw calls total, compared with old10px floor at most164 calls. Source work can increase; O(width/spacing+height/spacing) with constant per-line work. No timing/allocation/hardware claim or unnecessary optimization.',
    gates='HIGH planning, then frozen actual native fixture/oracle before outputs; genuine baseline attribution then HIGH preparation before source. Preserve prior T03 source/docs and all earlier kernels. Exact fixed thresholds/assertions; no fourth failed fixture hypothesis. Relevant coordinate4/ZoomMetrics8 compatibility after bounded repair; instrumentation/device/DI/runtime allocation/timing NOT_RUN.'
)
create('t15-predeclared-planning.json', (json.dumps(policy, indent=2) + '\n').encode())
for name, args in [('t15-before-worktree-status.raw', ['git','status','--porcelain=v1','-z','--untracked-files=all']), ('t15-before-owned-source-diff.txt', ['git','diff','--',*paths])]:
    result = subprocess.run(args, cwd=root, capture_output=True)
    assert result.returncode == 0
    create(name, result.stdout)
protected = []
for name in ['t03-final-source-review-packet.json', 't03-documentation-review-packet.json', 't02-final-source-review-packet.json', 't13-final-source-review-packet.json', 't05-final-source-review-packet.json', 't17-final-source-review-packet.json']:
    data = (ref / name).read_bytes()
    packet = json.loads(data)
    for p in packet['pinned_files']:
        assert sha((root / p['path']).read_bytes()) == p['sha256']
    protected.append(dict(packet=name, sha256=sha(data), pins_checked=len(packet['pinned_files']), mismatches=0))
names = [s['snapshot'] for s in sources] + ['t15-predeclared-planning.json', 't15-before-worktree-status.raw', 't15-before-owned-source-diff.txt', 't15-freeze-planning.py']
pins = [dict(path='docs/audits/math/reference/' + n, sha256=sha((ref / n).read_bytes())) for n in names]
pins += [dict(path=s['path'], sha256=s['sha256']) for s in sources]
create('t15-planning-review-packet.json', (json.dumps(dict(status='HIGH planning pending; application unchanged', protected=protected, pinned_files=pins), indent=2) + '\n').encode())
print(sha((ref / 't15-planning-review-packet.json').read_bytes()), len(pins), float(period))
