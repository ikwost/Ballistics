from pathlib import Path
import hashlib,json,difflib
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference'
sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(name,data):
    with (ref/name).open('xb') as f:f.write(data)
texts={
'docs/audits/math/report.md': '''
## T05 image-space calibration pin checkpoint, 2026-10-10

High preparation [0C51C8E8](reference/t05-preparation-review-packet.json) and source [E2A1B546](reference/t05-final-source-review-packet.json), SHA `E2A1B5460AB2C74965014B4B347E299D109AEB358FE7A8BD765000820FDD0F7F` (38 pins), approve the bounded nearest-reference-pin repair. The actual CALIBRATE_SCALE CanvasTap route now passes its captured currentDomain.aspectRatio into a new explicit three-argument PlaceCalibrationPointUseCase overload. The entire existing two-argument body and signature remain byte-exact. No 5 px separation, coordinate rendering, rotation, reinitialization, invalid-point/aspect, schema or resource policy changes.

For normalized finite points and positive finite aspect, image-space squared distance is `(aspect * dx)^2 + dy^2`; both coordinate operands are promoted to Double before subtraction. Equal distances still select P1. Initial P1/P2 placement is unchanged. Positive aspect .005 is supported without a .01 floor; existing reciprocal rotation can produce that aspect. Independent Fraction calculations use exact represented Float inputs: aspect 2 with P1(.7,.5), P2(.5,.8), tap(.5,.5) selects P2; aspect .5 with P1(.8,.5), P2(.5,.7) selects P1. Exact binary tie aspect 2 with P1(.75,.5), P2(.5,1), tap(.5,.5) selects P1.

Actual original-route ViewModel baseline is 27 / 2 assertion failures / 0 errors at UTC 2026-10-10 19:23:41.659Z; landscape and portrait fail the first selected.P1 identity assertion. Mode, aspect and initial pins are explicitly checked first. Photo setup is an action rather than a separate photo-URI assertion; actual pin changes prove the existing photo guard passed. Later selected.P2 assertions are GREEN coverage, not independent baseline RED. The other 25 cases pass, including three new controls and all 22 existing methods. The frozen planning description's tentative 21-method count is qualified by the fresh authoritative 22 count without rewriting its artifact.

Unchanged ViewModel fixtures pass 27 / 27 at UTC 19:28:15.750Z. Legacy core 4 pass before repair at 19:24:19.001Z; repaired core 11 pass at 19:27:29.735Z, comprising those four unchanged methods and seven new analytical overload references, FIRST coverage rather than fabricated old-helper RED. Both final native exits are 0; actual compiler doFirst incremental=false records are 10 and 3. Direct UTF-8 no BOM helper logs and fresh XML were archived immediately. Constant two-pin arithmetic is source-inspected; runtime/allocation, physical-device behavior, DI correctness and physical calibration accuracy are NOT_RUN.

T17/T04 documentation [A355F7E0](reference/t17-documentation-review-packet.json) has final high PASS, superseding prior pending prose chronologically while retaining all snapshots and its first documentation FAIL/correction history. Current 102 cases and initial audit matrices remain unchanged. T05 wider calibration/surrogate behavior, T17 numerical policies, T04 zero-canvas/reinit and current-source final reconciliation remain open. This documentation freeze requires its own high gate.
''',
'docs/audits/math/evidence.md': '''
## T05 image-space nearest-pin evidence, 2026-10-10

[Planning](reference/t05-planning-review-packet.json), [fixture](reference/t05-pretest-review-packet.json), [actual preparation](reference/t05-preparation-review-packet.json) and [source gate](reference/t05-final-source-review-packet.json) preserve the staged evidence. Exact Fraction arithmetic over stored IEEE Float coordinates independently compares squared image-space lengths after scaling normalized x by width/height aspect. Landscape selects P2 and portrait P1; the exact binary tie selects P1. These are geometry references, not field-calibration measurements. Positive .005, square and initial-placement controls are frozen in [new-overload reference metadata](reference/t05-repair-reference-pretest.json) before outputs.

Actual VM [RED 27/2](reference/t05-vm-red.xml) at 19:23:41.659Z reaches observed mode/aspect/pin preparation then fails selected.P1 identity in both new defect cases; later P2 assertions were not independently executed there. Photo setup action and actual pin mutation establish passage through the photo guard, not an explicit URI assertion. The other 25 methods already pass. [GREEN 27](reference/t05-vm-green.xml) at 19:28:15.750Z uses byte-identical fixtures. [Legacy core 4](reference/t05-legacy-compat.xml) at 19:24:19.001Z is unchanged compatibility; [core 11](reference/t05-core-green.xml) at 19:27:29.735Z adds seven FIRST-PASS analytical references to the new overload. Original 22-method VM source and original core four methods are recovered exactly by insertion inverses. Frozen descriptive count 21 is historical shorthand; current metadata records 22.

Source inverses recover the complete old two-argument helper and the VM outside its sole aspect argument. Both coordinate operands become Double before subtraction; squared-distance comparison preserves <= P1 ties without a new point/aspect guard or floor. Final native exits 0/0 and actual compiler false records 3/10 are retained. Selected-only task metadata is not execution proof. No emulator, device, timing/allocation, DI correctness or physical-accuracy claim is made; no prior T17 numeric/rotation policies are closed by this geometry repair.
''',
'docs/audits/math/inventory.md': '''
## T05 current nearest-pin attachment, 2026-10-10

Existing T05 now attaches the explicit image-aware `PlaceCalibrationPointUseCase.invoke(calibration, point, imageAspectRatio)` and actual `TargetAnalysisViewModel.handleCanvasTap` CALIBRATE_SCALE caller. Units are normalized Float points plus dimensionless positive finite width/height aspect, promoted Double image-relative squared distance and selected reference-point identity. The retained two-argument overload keeps its original normalized Euclidean behavior and ABI. Independent source symbols and caller proof are in the [T05 source packet](reference/t05-final-source-review-packet.json).

Actual VM 27/2 RED becomes unchanged 27 PASS; four legacy core methods plus seven new overload references pass 11. The 22 existing VM methods and all prior inventory bytes remain unchanged; tentative frozen 21 count is historical and qualified. No new case ID: current 102/original 99 and O05/W21/W22 history remain. Two-pin arithmetic is constant source cost; timing/allocation/device/field calibration NOT_RUN. Wider T05 surrogate/separation behavior and final source reconciliation remain open.
''',
'docs/audit-remediation.md': '''
## T05 nearest calibration reference, 2026-10-10

[T05 checkpoint](audits/math/report.md#t05-image-space-calibration-pin-checkpoint-2026-10-10) has high bounded source/test PASS: actual landscape/portrait pin selection 27/2 RED becomes unchanged VM 27 PASS; existing core 4 plus seven new analytical references pass 11. A new explicit image-aware overload and actual captured aspect caller correct only nearest-pin distance; the old two-argument body/ABI, initial placement and <= P1 tie are retained. Positive .005 aspect is supported with no floor or new invalid-point policy.

Source/test artifacts are frozen; current documentation requires separate high review. T17/T04 docs A355F7E0 now have final high PASS while historical pending snapshots remain. Current 102 cases/initial matrices are preserved. Runtime/allocation, physical-device and physical-calibration validation remain NOT_RUN; T05 surrogate/separation, rotation/reinit/numerical policies and whole audit final reconciliation remain open. No emulator or resource/build/schema changes occurred.
''',
'docs/features/target-analysis.md': '''
## Nearest calibration pin in image space, 2026-10-10

In CALIBRATE_SCALE, CanvasTap passes the captured image width/height aspect to the explicit image-aware PlaceCalibrationPointUseCase overload. For supported finite normalized points and positive finite aspect, x differences are scaled by aspect before squared-distance comparison; both operands are promoted before subtraction. Ties select P1 and first/second pin placement is unchanged. Positive .005 aspect is supported without the setter's .01 floor being imposed on this helper. The existing two-argument overload preserves its original normalized Euclidean behavior and signature.

[T05 checkpoint](../audits/math/report.md#t05-image-space-calibration-pin-checkpoint-2026-10-10) records actual landscape/portrait failures, unchanged VM 27 PASS and core 11 PASS including seven new references. This repair does not change the 5 px reference-separation threshold, coordinate transforms, invalid-point/aspect, rotation or reinitialization policy. Desktop unit/state evidence does not certify physical calibration accuracy or physical-device interaction; those checks remain NOT_RUN.
''',
'docs/architecture/implementation-status.md': '''
## APP-01 image-space nearest calibration pin, 2026-10-10

[T05 checkpoint](../audits/math/report.md#t05-image-space-calibration-pin-checkpoint-2026-10-10) has high bounded source/test PASS. CALIBRATE_SCALE now consumes current captured image aspect through an explicit additive overload, preserving the old two-argument ABI/body. Double image-relative squared distances select the nearest normalized reference point, with <= P1 ties and unchanged initial placement. VM 27/2 actual RED becomes unchanged 27 PASS; core legacy four plus seven FIRST-coverage analytical methods pass 11. No point/separation/rotation/reinit policy, resource or schema changes.

T17/T04 presentation docs now have high PASS; their historical pending metadata is retained. Existing 102 cases and original matrices remain. This closes only the nearest-pin subset, not wider APP-01/APP-08/T05 behavior. Constant arithmetic is source-inspected; runtime/allocation, physical-device interaction, DI and physical-calibration accuracy remain NOT_RUN. Current documentation awaits separate review, and final audit reconciliation remains unfinished.
'''}
records=[]
for path,text in texts.items():
    before=(root/path).read_bytes();leaf=Path(path).stem
    snap=f't05-doc-before-{leaf}.md.snapshot';create(snap,before)
    after=before+('\n\n'+text.strip()+'\n').encode('utf-8');(root/path).write_bytes(after)
    diff=f't05-doc-{leaf}.diff';create(diff,''.join(difflib.unified_diff(before.decode('utf-8').splitlines(True),after.decode('utf-8').splitlines(True),fromfile=path+' before',tofile=path+' appended')).encode('utf-8'))
    records.append(dict(path=path,before_sha=sha(before),after_sha=sha(after),prefix_bytes=len(before),before=snap,diff=diff,prefix_exact=after.startswith(before)))
create('t05-documentation-append-proof.json',(json.dumps(dict(records=records,current_cases=102,history='All prior bytes preserved; no ID/matrix edits'),indent=2)+'\n').encode('utf-8'))
print(records)
