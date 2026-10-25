from pathlib import Path
import hashlib
import json
import difflib

root = Path.cwd()
ref = root / 'docs/audits/math/reference'
blocks = {
'docs/audits/math/report.md': '''

## U23 converted canonical finite boundary checkpoint, 2026-10-09

High bounded source/test PASS is frozen at [U23 source packet](reference/u23-final-source-review-packet.json), SHA `5A09ABC22599B8E0117AEC54705AFFBA71EE88660F272B33165B3E3915763522` (66 pins). Only BallisticUnitTextField now rejects a nonfinite converted canonical value before changing lastEmittedCanonical or invoking onCanonicalValueChange. Raw editing and display validation still run; finite zero/negative values, canonical echo, reset, unit formatting and public interfaces are preserved. The externally changed BallisticSpecTextField, Setup card, converter, resources, schema and build remain unchanged. Current source is `3AB341D4C89D909A5DDA2F91B7E374D996B74B3032D060FA637DECEDC42F88A8`.

[Preparation](reference/u23-preparation-review-packet.json) proves three genuine callback assertion REDs from finite imperial edits whose conversion returns NaN, positive infinity or negative infinity. Corrected field baseline is 12 tests / 3 failures / zero errors at UTC 2026-10-09 10:15:17.974Z, with nine controls already passing. The unchanged 12 tests now pass; raw retention, validator and recovery assertions following the first rejection assertion execute on GREEN, but are not separately claimed as baseline RED. Setup has three first-coverage controls and an unchanged three-test compatibility rerun: canonical 800.25 m/s survives mount and actual unit toggles while displaying 800 or 2625; actual edits emit the expected 801.5 and 853.44 Float bits/actions. Typed NaN/Infinity letters were already filtered to empty, not a typed nonfinite-value defect.

The first field execution was 12 / 10: three production failures plus seven fixture mismatches because EditableText includes the visual unit suffix. The authorized getter-only change to InputText preserves every expected literal/assertion. Setup received that correction before its first execution. The first Python capture wrapper stalled after tests executed; its helper exit is UNAVAILABLE. Original XML was recovered after a delay and archived before verified owned PID 33292 termination. No child, Java service or cache was terminated/modified; inherited pipe handles are an inference, not a proven cause. Corrected direct PowerShell runs retain native exits 1/0, and repair runs 0/0, with immediate XML archives and explicit UTF-8 logs.

Actual compiler doFirst records prove invocation-only incremental=false; selected metadata alone is not execution. Conditional Koin safety bypass leaves DI validation NOT_RUN. Source cost is one O(1) finite guard; latency/allocation, emulator/device keyboard/IME and physical process lifecycle are NOT_RUN. O05 corrected docs `3B13657200996B88908B2AA1D11B25E8CD7CFC4330B8A502E0AA9A96715E3603` have final high PASS, superseding older pending prose chronologically. Original 102 cases/history, frozen packets and wider work remain; this is not full audit completion. This append-only documentation checkpoint awaits its own high gate.
''',
'docs/audits/math/evidence.md': '''

## U23 canonical conversion rejection evidence, 2026-10-09

[Frozen source proof](reference/u23-final-source-proof.json) reconstructs the exact original UnitText bytes by removing the single canonical.isFinite guard. The [112-pin preparation](reference/u23-preparation-review-packet.json) retains predeclared fixtures and corrected 12 / 3 RED. Conversion callbacks return NaN/+Infinity/-Infinity after a finite typed edit; rejection checks precede later raw/validation/recovery checks. The unchanged 12 / 12 GREEN and Setup 3 / 3 establish bounded software behavior, not device text-entry certification. Setup first coverage also passed 3 / 3 before repair.

InputText is the observed raw semantic property; EditableText includes the unit suffix. First 12 / 10 is explicitly three callback defects plus seven fixture mismatches, and the Setup getter correction preceded execution. Existing German comma, incomplete signs/dots, trailing-dot echo, external/reset/unit replacement, external nonfinite display/validator and typed-letter filtering controls retain their meanings. No external nonfinite formatting/reset policy or cursor guarantee is invented. Mount/toggle retains exact 800.25f canonical bits with 800/2625 display; actual edits assert 801.5f and 853.44f action bits, not new conversion accuracy.

First capture helper exit remains UNAVAILABLE; delayed original XML recovery and exact owned-wrapper termination are pinned in preparation. Corrected direct PowerShell native exits and immediate archives are distinct evidence. First wrapper teardown did not kill Gradle/Kotlin services; inherited handle causation remains inferred. Actual doFirst false and Koin true-to-false records qualify compiler execution separately from DI correctness NOT_RUN. One O(1) guard is source-inspected; runtime/allocation, device/IME and field behavior are NOT_RUN. No numerical solver, formatter, resource or schema changes occurred.
''',
'docs/audits/math/inventory.md': '''

## U23 current caller attachment, 2026-10-09

Current count remains 102; the original U23 row and all initial audit/history matrices are preserved. U23's active boundary is BallisticUnitTextField.onValueChange: raw String -> parsed finite display Float -> supplied conversion -> finite canonical Float -> lastEmittedCanonical/callback. Canonical physical units remain caller-owned. BallisticSpecTextField retains filtering and suffix presentation; actual BallisticTableSetupCard supplies m/s/FPS conversions, formatting, validation and UpdateMuzzleVelocity actions.

[U23 checkpoint](report.md#u23-converted-canonical-finite-boundary-checkpoint-2026-10-09) records high source/test PASS, three callback REDs -> unchanged field 12 GREEN and Setup 3 compatibility GREEN. New app fixtures are BallisticUnitTextFieldBoundaryTest and BallisticSetupUnitBoundaryTest; desktop SDK34 evidence does not replace existing device text tests. Typed-letter nonfinite strings already filter to empty; converted nonfinite canonical values are now rejected before tracking/emission. No new production caller, interface, schema or positive-value policy is added. Cost is O(1) guard beyond existing text work; runtime/allocation and device evidence remain NOT_RUN.
''',
'docs/audit-remediation.md': '''

## U23 bounded conversion boundary closure, 2026-10-09

[U23 checkpoint](audits/math/report.md#u23-converted-canonical-finite-boundary-checkpoint-2026-10-09) has high source/test PASS at 5A09ABC2...5763522: three genuine converted nonfinite callback REDs -> unchanged field 12 GREEN; Setup first coverage and compatibility each pass three. Only the canonical finite guard changes production, before tracking/callback; raw/validation and existing finite behavior remain. Fixture suffix mismatch and aborted capture history are qualified independently, not additional application defects.

O05 corrected documentation 3B136572...715E3603 has final high PASS; historical frozen pending metadata remains. Current 102/history and wider queue remain open. Device TODO: keyboard/IME/cursor and physical process recreation need device evidence because desktop semantics do not reproduce those input/lifecycle paths; no emulator is used. DI correctness under temporary compile-safety bypass, timing/allocation and final current-source scan are NOT_RUN. This documentation batch awaits its separate high gate.
''',
'docs/architecture/design-system.md': '''

## Converted canonical finite boundary, 2026-10-09

[U23 checkpoint](../audits/math/report.md#u23-converted-canonical-finite-boundary-checkpoint-2026-10-09) records the bounded repair: BallisticUnitTextField checks the supplied conversion result is finite before lastEmittedCanonical or onCanonicalValueChange. A rejected conversion leaves the raw edit available for display validation and a subsequent valid edit can recover. Finite zero/negative values remain supported; no domain range or positivity rule is introduced. Existing echo, reset, unit synchronization, Locale.US formatting and externally changed BallisticSpecTextField are preserved.

Actual desktop field 12 / 3 RED -> unchanged 12 / 12 GREEN isolates three converted NaN/infinity callback defects. Setup three first-coverage/compatibility controls preserve canonical 800.25 m/s while rendering rounded 800/2625 and emitting proper finite edit actions. Raw assertions use InputText; visual EditableText includes the suffix. Typed NaN/Infinity letters already filter to empty. This does not establish cursor/IME/device lifecycle behavior or new formatting/conversion accuracy, and APP-05's broader text-state migration remains open.
''',
'docs/architecture/implementation-status.md': '''

## U23 current numeric boundary, 2026-10-09

[U23 checkpoint](../audits/math/report.md#u23-converted-canonical-finite-boundary-checkpoint-2026-10-09) has high bounded source/test PASS: one finite converted-canonical guard before internal emission tracking/callback, unchanged field 12 GREEN and Setup 3 compatibility GREEN. Three rejection assertions were genuine RED; later raw/validator/recovery checks are GREEN coverage, nine controls already passed and Setup's initial three tests are first coverage. Original visual-suffix fixture mismatches and aborted capture/native-exit uncertainty are retained with correct attribution.

SpecText user edits, Setup, converter, interfaces, resources, schema and calculations remain unchanged. Display validation stays separate from domain validation; finite zero/negative values remain accepted. O05 corrected docs have final high PASS, superseding pending prose chronologically while preserving snapshots and 102 cases. APP-05 text-state/cursor work, DI correctness, device input/lifecycle, runtime/allocation and full current-source reconciliation remain open or NOT_RUN. No whole-audit completion or new U04 wiring is claimed.
''',
}
records = []
for relative, block in blocks.items():
    path = root / relative
    before = path.read_bytes()
    snapshot = ref / ('u23-doc-before-' + path.name + '.snapshot')
    with snapshot.open('xb') as stream: stream.write(before)
    after = before + block.encode('utf-8')
    assert path.read_bytes() == before
    path.write_bytes(after)
    diff_path = ref / ('u23-doc-' + path.name + '.diff')
    with diff_path.open('x', encoding='utf-8', newline='\n') as stream:
        stream.writelines(difflib.unified_diff(before.decode().splitlines(True), after.decode().splitlines(True), fromfile='before/'+relative, tofile='after/'+relative))
    records.append({'path':relative,'before_snapshot':snapshot.relative_to(root).as_posix(),'before_sha256':hashlib.sha256(before).hexdigest().upper(),'after_sha256':hashlib.sha256(after).hexdigest().upper(),'prefix_preserved':after.startswith(before),'diff':diff_path.relative_to(root).as_posix()})
with (ref/'u23-doc-append-proof.json').open('x',encoding='utf-8',newline='\n') as stream:
    json.dump({'records':records,'status':'append-only six-doc checkpoint; gates/review pending'},stream,indent=2);stream.write('\n')
print('Six append-only U23 documentation records prepared.')
