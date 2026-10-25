from pathlib import Path
import hashlib,json,difflib
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference'
sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(name,data):
    with (ref/name).open('xb') as f:f.write(data)
texts={
'docs/audits/math/report.md': '''
## T02 synchronized pan bounds checkpoint, 2026-10-11

High [preparation](reference/t02-preparation-review-packet.json) SHA `0BB23D868D03D076298443473F5CB6A41D194171B706B465C0B43027B3FAAEDA` and [source review](reference/t02-final-source-review-packet.json) SHA `EAE693C8C045AE25F689A5F6E8009B44DBD0D2E886DBDB9FDD369270218AFC5E` (94 pins) approve the bounded pan-clamp repair. The initial T02 FAIL row remains unchanged. TargetCanvasOverlay remains the owner of remembered zoom, pan and viewport size. A production-active internal clamp now serves synchronous owner zoom/pan and size/pan updates, sidebar zoom in/out, and both existing gesture clamp sites. The old Float bounds `width * (zoom - 1) / 2` and height equivalent, identity-zoom zero, zoom range 1..5, gesture factor 2, local pointer coordinates, cached gesture pan, handles, effects and resets are preserved. No new unsupported-input policy or inverse-zoom application transform is introduced.

A separately reviewed mechanical seam adds only five internal read-only Float semantics entries and an outer untransformed Box tag. Its inverse recovers source0 exactly; no setter, action, public API, layout or pointer behavior was added. The tagged source is the actual RED baseline. The first pretest init still named a protected prior Koin diagnostic; this was corrected to a fresh leaf before execution, preserving the old packet. It was a pre-execution artifact-name correction, not a failed native runtime.

Actual configured SDK 34 desktop NATIVE baseline 9 / 3 assertion failures / 0 errors at UTC 2026-10-11 05:15:11.121Z proves all load, density 1, root/canvas 400 x 300 and zoom 2/pan (180,-140) preparation. Real sidebar clicks establish zoom 2; a single root-pixel delta (180,-140) is delivered as local (90,-70), then the existing factor 2 produces the observed pan. Zoom-out to 1.5 should give (100,-75), to 1 should give (0,0), and resize to 200 x 100 at zoom 2 should give (100,-50). Each defect first fails panX: actual 180 versus 100/0/100. PanY remains observed -140, but its later assertion was not independently RED. Six new controls already pass, including current gesture clamping and reset/URI/scanner policies.

Unchanged native 9 pass at 05:18:15.821Z; six new internal helper references first pass at 05:18:36.077Z, not fabricated old-helper RED. Existing coordinate 4 pass at 05:18:46.528Z and zoom-metrics 8 at 05:18:56.944Z: 27 PASS, four native exits 0 and 52 actual compiler doFirst incremental=false records. Every XML was archived immediately. Full-file inverses preserve all source outside the owned two-file spans; Sidebar and regression fixtures are byte-exact. Native multi-pointer pinch is NOT_RUN; its shared arithmetic/cached-state integration is source-reviewed, while single-pointer injection is actually exercised.

Clamp arithmetic is constant source work; inherited O(impacts) hit checks and image/render work remain. Timing/allocation, DI correctness and physical-device gesture/hardware behavior are NOT_RUN. Device pointer/back/resize parity remains TODO after software work because this checkpoint uses desktop native input and no emulator/device. T13 docs [497E9901](reference/t13-documentation-final-review-packet.json) now have final high PASS, retaining pending-at-freeze history. Current 102 cases/initial matrices remain; broader invalid geometry, T03/T15 and final source reconciliation remain open. This documentation freeze requires its own review.
''',
'docs/audits/math/evidence.md': '''
## T02 pan-clamp evidence, 2026-10-11

[Planning](reference/t02-planning-review-packet.json) freezes independent exact Fraction geometry: centered viewport dimensions times `(zoom - 1) / 2` bound translation. At 400 x 300, zoom 1.5 gives bounds 100/75; zoom 1 gives zero. At 200 x 100, zoom 2 gives 100/50. The predeclared absolute tolerance is .001 px. [Semantics seam](reference/t02-semantics-seam-review-packet.json) recovers original source0 by removing only metadata. [Corrected pretest](reference/t02-pretest-corrected-review-packet.json) changes only the stale Koin CREATE_NEW filename before execution; the initial five-pin pretest remains immutable.

[Actual RED](reference/t02-native-red.xml) is 9/3/0 at UTC 05:15:11.121Z, exit 1. Encoded PNG, actual Overlay load/crossfade, density 1, observed root/canvas 400 x 300, real zoom controls and actual pointer delivery all pass preparation. Empty groups/impacts and absent calibration handles isolate pan. Root down(80,220) to (260,80) at zoom 2 yields local (+90,-70), then unchanged factor 2 yields actual (+180,-140); no private state setter or copied owner callback is used. Resize remembered dimensions 200 x 100 are also asserted before failure. Three first panX assertions reproduce sidebar 1.5/1 and resize deficits; later panY assertions are GREEN coverage despite independently observed stale -140. Six controls already PASS.

[Native GREEN](reference/t02-native-green.xml) passes unchanged nine methods at 05:18:15.821Z. [New helper six](reference/t02-clamp-green.xml) at 05:18:36.077Z are analytical FIRST coverage. [Coordinate four](reference/t02-coordinate-compat.xml) and [metrics eight](reference/t02-metrics-compat.xml) are unchanged compatibility. All four exits 0 and actual compiler false counts 22/10/10/10 are retained; selected-only records do not establish execution. Helper output is the helper-emitted excerpt/PASS, not full Gradle stdout. Conditional Koin safety bypass means DI correctness is NOT_RUN.

[Owned source proof](reference/t02-owned-repair-proof.json) reverses every change to recover complete tagged Overlay and original GestureHandler. The helper retains Float bound expression order; both gesture routes retain pan addition, captured currentPan, factor 2 and control flow. Owner zoom/size updates clamp synchronously. Sidebar, reset keys, zoom limits, hit coordinates, RTL and public API remain unchanged. Supported inputs are framework nonnegative viewport sizes and existing zoom range; no new nonfinite/invalid policy is asserted. Multi-pointer arithmetic is source-reviewed, but actual pinch execution is NOT_RUN. Constant clamp source cost does not certify overall gesture/render cost, runtime allocation or device throughput.
''',
'docs/audits/math/inventory.md': '''
## T02 current pan-bound attachment, 2026-10-11

Existing T02 now attaches `feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/canvas/TargetCanvasPanClamp.kt:clampTargetCanvasPan`, actual `TargetCanvasOverlay` owner zoom/sidebar/size callbacks and both `TargetCanvasGestureHandler.detectTargetCanvasGestures` clamp sites. Units are viewport/pan physical px and dimensionless zoom; unchanged Float centered bounds produce clamped Offset. The tightly coupled shared expression replaces the existing T02 bounds, without a new inventory ID. Read-only internal semantics metadata exposes existing owner values for regression; it does not create a public state/action API.

Actual nine-case native baseline 9/3 becomes unchanged 9 PASS; six new helper FIRST references and existing coordinate 4/metrics 8 pass, total 27. Three first panX deficits are reproduced, with later panY coverage qualified; six controls already pass. Source arithmetic is constant, inherited gesture hit checks remain O(impacts), and runtime/allocation/device/DI/pinch execution is NOT_RUN. Current 102/original 99 and dated O05/W21/W22 history remain unchanged. Invalid viewport/zoom policies, T03/T15 and final-source reconciliation remain open.
''',
'docs/audit-remediation.md': '''
## T02 shared pan-bound checkpoint, 2026-10-11

[T02 checkpoint](audits/math/report.md#t02-synchronized-pan-bounds-checkpoint-2026-10-11) has high bounded source/test PASS EAE693C8 (94 pins). Three actual sidebar/resize first panX failures become unchanged nine native PASS; six helper FIRST references plus existing 4/8 compatibility pass, total 27. A shared internal clamp synchronizes owner zoom/pan and size/pan and serves both gesture sites. Existing factor 2, local coordinates, cached pan, zoom limits, handles and reset policies remain unchanged.

The source0-to-tagged metadata seam and pre-execution diagnostic filename correction are separately preserved. T13 docs 497E9901 have final high PASS, retaining all prior freezes. Current 102 cases and original matrices remain. Device/resize/gesture parity, actual pinch, DI correctness and timing/allocation remain NOT_RUN/TODO; no emulator/device ran. T03/T15, unsupported geometry policies and final reconciliation remain open. This documentation has a separate high gate.
''',
'docs/features/target-analysis.md': '''
## Synchronized viewport pan bounds, 2026-10-11

TargetCanvasOverlay keeps its remembered zoom, pan and viewport size synchronized: sidebar/gesture zoom changes clamp the current pan immediately, and viewport size changes clamp against the new dimensions. Both existing gesture clamp sites use the same internal physical-pixel bounds helper. For the existing zoom range, centered bounds are width/height times `(zoom - 1) / 2`; zoom 1 clears pan. Factor 2 gesture motion, physical local pointer coordinates, zoom limits, reference handles and image/scanner/reset policies are preserved.

[T02 evidence](../audits/math/report.md#t02-synchronized-pan-bounds-checkpoint-2026-10-11) records actual desktop sidebar/resize failures and unchanged nine native PASS, with helper six FIRST references and coordinate/metrics 4/8 compatibility. The internal read-only semantics seam is observation metadata, not a user action or public API. Actual single-pointer gesture controls pass; multi-pointer pinch is source-reviewed only. Physical-device parity, timing/allocation and unsupported invalid viewport/zoom policy remain unverified; no inverse-zoom coordinate patch or new validity rule is introduced.
''',
'docs/architecture/implementation-status.md': '''
## APP-01/APP-08 synchronized Canvas pan bounds, 2026-10-11

[T02 checkpoint](../audits/math/report.md#t02-synchronized-pan-bounds-checkpoint-2026-10-11) has bounded high source/test PASS EAE693C8. The remembered Canvas owner now synchronizes zoom/pan and size/pan through the same clamp used at both gesture sites. Sidebar zoom-out and resize reproduce three first panX failures, then unchanged native nine pass; six helper FIRST references and existing coordinate four/metrics eight bring the total to 27. The old Float bounds, factor 2, cached/local gesture state, callbacks, reset/zoom policy and public contracts are retained.

T13 documentation now has final high PASS, with prior pending snapshots retained. Current 102 cases remain unchanged. Constant clamp source arithmetic does not measure overall image/gesture cost. DI correctness, actual multi-pointer pinch, timing/allocation and physical-device gesture/resize parity are NOT_RUN; device checks are TODO after software work. Unsupported geometry, T03/T15, wider APP-01/APP-08 and final audit reconciliation remain open; this is a bounded subset closure.
'''}
records=[]
for path,text in texts.items():
    before=(root/path).read_bytes();leaf=Path(path).stem;snap=f't02-doc-before-{leaf}.md.snapshot';create(snap,before)
    after=before+('\n\n'+text.strip()+'\n').encode();(root/path).write_bytes(after)
    diff=f't02-doc-{leaf}.diff';create(diff,''.join(difflib.unified_diff(before.decode().splitlines(True),after.decode().splitlines(True),fromfile=path+' before',tofile=path+' appended')).encode())
    records.append(dict(path=path,before_sha=sha(before),after_sha=sha(after),prefix_bytes=len(before),before=snap,diff=diff,prefix_exact=after.startswith(before)))
create('t02-documentation-append-proof.json',(json.dumps(dict(records=records,current_cases=102,history='All initial/prior bytes retained; no ID/matrix changes'),indent=2)+'\n').encode())
print('Appended six exact-prefix documents')
