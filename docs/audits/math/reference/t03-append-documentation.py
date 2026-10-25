from pathlib import Path
import hashlib,json,difflib
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference'
sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(name,data):
    with (ref/name).open('xb') as f:f.write(data)
texts={
'docs/audits/math/report.md': '''
## T03 centered edge loupe checkpoint, 2026-10-11

High [preparation](reference/t03-preparation-review-packet.json) SHA `18289126E5EE44A72D1EFDCD3FD4E82526A782A3CD4B20DB84295FAD55F70735` and [source review](reference/t03-final-source-review-packet.json) SHA `9C57E70F3358869D6C248D9C7EE1FC47C3035B7AD780BE9DE46BADFB49AC6F2E` (78 pins) approve the bounded loupe repair. The original T03 FAIL row is retained. Clamping the source crop then stretching it to the full lens shifted the touched source pixel away from the fixed crosshair near bitmap edges. The repaired actual drawTouchPreviewIndicator uses the original bitmap in a scoped affine translate/scale: image magnification is displayScale times existing effective zoom; translation is lens center minus bitmap touch times that magnification, with scale pivot Offset.Zero. This preserves a logical centered crop and leaves the existing lens background as padding outside the bitmap.

Pointer touch is already local after the image graphicsLayer; the separate loupe Canvas remains unscaled, so no extra inverse-zoom application transform is added. Existing centered-X/top-aligned aspect fit, 3 x zoom policy, circular clip, background, crosshair/mode glyphs/title, caller and bitmap ownership remain byte-exact outside two crop/draw spans and required imports. Scoped transform restoration precedes reticle drawing. Source inspection confirms no per-frame bitmap create/copy/recycle was introduced; this is not a measured allocation claim.

Configured SDK 34 desktop NATIVE baseline 19 / 16 assertion failures / 0 errors at UTC 2026-10-11 05:29:41.454Z executes the actual public drawer. All 19 density 1/capture 520 x 520 preconditions pass. Eight padding cases first fail red channel 255 versus 16; eight marker-centering cases first fail red channel 255 versus 0. They are 16 render cases of one centered-crop capability, not 16 independent defects. Three interior/centered-horizontal-fit/top-aligned-fit controls already pass. Later channels, inside-padding probes and remaining marker diagonals are GREEN coverage rather than independently RED assertions.

The fixed fixture uses a white source and a ten-by-ten blue marker around the touched bitmap point, a lens center (260,154), radius 130, source 600 x 600 and display 520 x 520. Logical crop 100 at zoom 1 gives edge offsets -26/+26 from lens center; crop 50 at zoom 2 gives -52/+52. Separate padding and marker cases use independently frozen probes and absolute 20-per-channel tolerance. All 19 pass at 05:32:51.114Z; existing coordinate 4 pass at 05:33:12.416Z, total 23. Both native exits are 0, with 22/10 actual compiler doFirst incremental=false records. Baseline and GREEN 19 PNGs are immutable; the fixture differs only by its predeclared capture filename prefix, recovered exactly by inverse proof. No assertion/input/oracle tuning occurred.

This direct-drawer presentation fixture does not inject the full Overlay input lifecycle or certify every mode/style/title. Those source spans are preserved, while physical-device loupe/input parity remains TODO after software tasks because no emulator/device was used. Fixed raster samples do not establish arbitrary-pixel identity, physical accuracy, runtime allocation/latency or DI correctness. Official API search excerpts and cached ui-graphics 1.12.1 reference source corroborate transform restoration/pivot/default filtering; full reference-page fetches hit the tool 4 MB limit, and no dependency-resolution or download execution is claimed.

T02 docs [332016A5](reference/t02-documentation-review-packet.json) now have final high PASS, retaining pending-at-freeze history. Current 102 cases and all initial matrices remain unchanged. Broader T03 hit-radius/annotation policy, T15 grid scale, device verification and final source reconciliation remain open. This documentation freeze requires separate high review.
''',
'docs/audits/math/evidence.md': '''
## T03 centered loupe evidence, 2026-10-11

[Planning](reference/t03-planning-review-packet.json) freezes independent centered-crop geometry: a source point appears at `lensCenter + (sourcePoint - bitmapTouch) * 260 / crop`. A 520/600 aspect fit and 3 x zoom yield magnification 2.6/crop 100; touch 10 and bitmap edge 0 give lens-center offset -26 (lens-left +104). Opposite edge gives +26; zoom 2 crop 50 gives +/-52. The direct public drawer's touch is already pointer-local, with horizontal centering and top alignment; there is no new inverse zoom. [Pre-output fixture](reference/t03-pretest-review-packet.json) freezes 19 methods, source marker bounds, padding/white/blue RGB, probes, density/dimensions and absolute channel tolerance 20.

[Actual RED XML](reference/t03-native-red.xml) at 05:29:41.454Z is 19/16/0, exit 1 and 22 actual compiler false records. All viewport controls execute. Eight independent padding methods first fail red255 versus16 and eight separate marker methods first fail red255 versus0 at diagonal (252,146); their later probes/channels are not independently RED. Three interior, centered-X narrow-bitmap and top0 short-bitmap controls pass. All 19 baseline captures are pinned in the [preparation packet](reference/t03-preparation-review-packet.json).

[GREEN XML](reference/t03-native-green.xml) at 05:32:51.114Z passes 19, and [coordinate compatibility](reference/t03-coordinate-compat.xml) at 05:33:12.416Z passes 4. Exits are 0/0; actual doFirst false counts 22/10 are distinct from selected task metadata. The [source packet](reference/t03-final-source-review-packet.json) pins all 19 GREEN captures. [Owned inverse proof](reference/t03-owned-repair-proof.json) restores the complete original drawer and original fixture, the latter by reversing only the predeclared capture prefix. Two crop/draw spans plus imports change; all source ownership, background/clip/crosshair/title/caller bytes remain exact. An owned missing final LF was restored before tests, not by whole-file recovery.

[Cached API proof](reference/t03-cached-draw-api-proof.json) pins ui-graphics 1.12.1 source members and shows scoped save/restore, pivot-zero scale and default filtering. This is a cached reference version, not a separately executed dependency-resolution test. Official [DrawScope](https://developer.android.com/reference/kotlin/androidx/compose/ui/graphics/drawscope/DrawScope) search excerpts were accessed 2026-10-11; full-page opens exceeded the tool 4 MB limit. The affine draw uses the original bitmap and restores the context before reticle drawing. No per-frame bitmap copy/create/recycle is present by source inspection; existing Path/text/render work and actual allocation/latency were not measured. Desktop direct-drawer samples do not certify full Overlay input/lifecycle, physical-device behavior, arbitrary raster identity or DI correctness.
''',
'docs/audits/math/inventory.md': '''
## T03 current centered-crop attachment, 2026-10-11

Existing T03 attaches `feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/canvas/TargetTouchPreviewLoupeDrawer.kt:drawTouchPreviewIndicator`, consumed by the separate unscaled loupe Canvas in `TargetCanvasOverlay`. Units are already-local Canvas touch px, bitmap px, dimensionless aspect-fit/zoom magnification and lens px. The active affine draw maps touched source position to the fixed lens center, retaining padding rather than clamping/stretching a smaller source region. No new independent helper or inventory ID is introduced.

Actual native 19/16 first-channel RED becomes 19 PASS plus unchanged coordinate 4 PASS. Sixteen rendering cases cover one capability; three controls already pass. Bitmap ownership/background/clip/reticle/title/caller and pointer-local semantics are preserved. Constant affine arithmetic and absence of new bitmap-copy calls are source findings, not runtime allocation/performance certification. Direct drawer evidence does not cover physical-device/full Overlay lifecycle; broader hit-radius/annotation policies remain open. Current 102/original 99 and dated O05/W21/W22 history are unchanged; T15 and final source reconciliation remain pending.
''',
'docs/audit-remediation.md': '''
## T03 centered edge loupe checkpoint, 2026-10-11

[T03 checkpoint](audits/math/report.md#t03-centered-edge-loupe-checkpoint-2026-10-11) has bounded high source/test PASS 9C57E70F (78 pins). Actual direct-drawer 19/16 first-channel failures become 19 PASS, with existing coordinate 4 PASS. One centered-crop capability accounts for the 16 edge render cases; three fit/interior controls already pass. A scoped affine draw keeps the original touched pixel under the fixed crosshair and leaves existing background padding beyond bitmap edges; no per-frame bitmap copies or extra inverse zoom are introduced by source.

T02 docs 332016A5 now have final high PASS, retaining earlier freezes. Current 102 cases/initial matrices remain. Direct presentation samples and preserved source do not certify full Overlay input lifecycle, every style/title, DI, latency/allocation or device behavior. Physical loupe parity remains TODO after software tasks because no emulator/device ran. T03 wider hit-radius/annotation policy, T15 and final reconciliation remain open. This documentation has a separate high gate.
''',
'docs/features/target-analysis.md': '''
## Centered loupe padding at bitmap edges, 2026-10-11

The loupe keeps its logical crop centered on the already-local touched bitmap point even near an edge. It draws the original bitmap with scoped translation and scaling, leaving the existing lens background in out-of-bitmap areas. The fixed crosshair remains centered over the touched source position. The unscaled loupe Canvas, centered-X/top-aligned image fit, existing 3 x zoom policy, circular clipping, reticle/title and source bitmap ownership are unchanged; no additional inverse zoom or per-frame source bitmap copy is added.

[T03 evidence](../audits/math/report.md#t03-centered-edge-loupe-checkpoint-2026-10-11) records actual desktop edge-padding and marker-centering failures, then 19 rendering PASS plus four coordinate compatibility PASS. The fixture uses the actual drawer with fixed raster probes; it does not exercise the full Overlay gesture lifecycle or every visual mode/style. Physical-device parity remains TODO after remaining software work; runtime allocation, latency, DI and arbitrary-pixel accuracy remain unverified.
''',
'docs/architecture/implementation-status.md': '''
## APP-01 centered edge-loupe rendering, 2026-10-11

[T03 checkpoint](../audits/math/report.md#t03-centered-edge-loupe-checkpoint-2026-10-11) has bounded high source/test PASS 9C57E70F. The original-bitmap affine draw preserves logical centered crops and background padding, replacing only the clamped-crop/stretch spans and imports. Existing crosshair, title, clip, source lifetime, caller and local-pointer semantics remain exact. Actual direct drawer 19/16 first-channel RED becomes 19 PASS; coordinate four pass, total 23. Three controls already passed, and later color/probe assertions are GREEN coverage. The capture prefix-only fixture exception is independently reversible.

T02 documentation now has final high PASS, preserving all historical pending snapshots. Current 102 cases remain. No per-frame bitmap copy is added by source inspection; image drawing, existing Path/text work and runtime allocation/latency are not measured. Full Overlay input/lifecycle, every style/title, DI and physical-device loupe behavior remain NOT_RUN. T03 wider annotation/hit-radius policy, T15, whole APP-01 and final reconciliation remain open; this is a bounded presentation subset.
'''}
records=[]
for path,text in texts.items():
    before=(root/path).read_bytes();leaf=Path(path).stem;snap=f't03-doc-before-{leaf}.md.snapshot';create(snap,before)
    after=before+('\n\n'+text.strip()+'\n').encode();(root/path).write_bytes(after)
    diff=f't03-doc-{leaf}.diff';create(diff,''.join(difflib.unified_diff(before.decode().splitlines(True),after.decode().splitlines(True),fromfile=path+' before',tofile=path+' appended')).encode())
    records.append(dict(path=path,before_sha=sha(before),after_sha=sha(after),prefix_bytes=len(before),before=snap,diff=diff,prefix_exact=after.startswith(before)))
create('t03-documentation-append-proof.json',(json.dumps(dict(records=records,current_cases=102,history='All prior bytes retained; no ID/matrix changes'),indent=2)+'\n').encode())
print('Appended six exact-prefix records')
