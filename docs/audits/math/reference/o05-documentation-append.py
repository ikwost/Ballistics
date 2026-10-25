"""Authorized append-only O05 closure; application/resources/tests stay frozen."""
from pathlib import Path
import hashlib
import json
import difflib
root = Path.cwd()
ref = root / 'docs/audits/math/reference'
sha = lambda p: hashlib.sha256(p.read_bytes()).hexdigest().upper()
content = {
'docs/audits/math/inventory.md': '''

## O05 current bounded picker routing, 2026-10-09

Existing O05 attaches both real index routes in `U/components/picker/BallisticWheelPicker.kt` (selection collection and item lookup) and its count/start to active internal `WheelPickerIndexMath.virtualCount`, `initialVirtualIndex`, `realIndex` and private `cycleCount`. Inputs/outputs remain unitless Int indices/counts; option T and physical Float units remain caller-owned. The Sheet still commits the exact original option, without a conversion or new public interface.

The [current checkpoint](report.md#o05-bounded-picker-indices-and-current-callback-checkpoint-2026-10-09) supersedes the dated initial SOURCE FAIL and repair-pending description. Source-preserving extraction passed equivalence before genuine core 12 / 5 and corrected desktop 12 / 3 RED; unchanged 12 + 12 pass after bounded Long cycles/modulo and current-callback repairs. Current inventory remains 102: original 99, O05 history 100 and W21/W22 dates are preserved. Reorder/count-change/reset/invalid viewport policies and final source reconciliation remain open. Existing device instrumentation is NOT_RUN; desktop public modal accessibility/back dispatch is qualified separately from physical input.
''',
'docs/audits/math/report.md': '''

## O05 bounded picker indices and current callback checkpoint, 2026-10-09

High bounded source/test review PASS is frozen at [final source packet](reference/o05-final-source-review-packet.json), SHA `23094A4EB9340CC02869BC6621298F51D7AAC3296372E8ECA40A476F9088FB50` (50 pins, 27 actual compiler doFirst records). This dated result supersedes O05 repair-pending prose without changing the original audits/current 102 IDs. W08 corrected documentation also has final high PASS at `B69CA7D5C4FE8C63E024CBA6A74B1285457462B7B18A6142A6DCBCE97054BB00`; its historical pending-at-freeze metadata remains immutable. The entire audit is not complete.

[Stage 1](reference/o05-stage1-extraction-review-packet.json) extracts the actual old Int count/start and both modulo expressions into an active internal helper with whole-Wheel byte-equivalence; this authorized mechanical exception to regression-first repairs nothing. The [initial baseline](reference/o05-stage2-baseline-review-packet.json) executes core 12 / 5 assertion failures / zero errors at UTC 2026-10-09 05:41:09.136Z. Seven controls already pass. Count/start overflow and double-modulo overflow are genuine failures. Corrected desktop [baseline/control evidence](reference/o05-corrected-controls-review-packet.json) is 12 / 3 failures / zero errors at 05:50:34.303Z: negative cyclic count, invalid finite-MAX option index and stale listener after B composition plus a distinct actual scroll. The stale-listener RED stops at B-receipt assertion; later A-empty assertion executes on GREEN, not as a separately observed RED.

The first native compile attempt is NOT_EXECUTED (fixture AbstractList/ImmutableList subList conflict). The initial executed 12 / 7 contains three production failures plus four fixture/control limitations. Observation-only modal diagnostic 1 / 1 is first coverage. Attempt 2 executes 12 / 5: two remaining scrim controls click the full-screen center over Sheet content. A missing-init launch rejects before Gradle; its accidentally copied previous XML is stale at 05:48:24.978Z, not a new execution. The actual third control run uses observed public scrim accessibility OnClick and the observed ComponentDialog dispatcher; nine controls pass, including four corrected first-PASS controls. Duplicate Custom labels select the first explicitly displayed copy of the same option. No selection bits/order assertions are weakened and these fixture corrections are not application defects.

For valid n > 1 with infinite mode, C = min(10000, floor(Int.MAX_VALUE / n)); Long count = n*C and start = floor(C/2)*n + safeInitialIndex are proved nonnegative and representable before Int casts. Ordinary n <= 214748 retains 10000 cycles; n = 214749 uses 9999; one cycle occurs only when n > Int.MAX_VALUE/2. Both supported nonnegative framework virtual-index routes use virtual % n without the overflowing +n. Latest selection callback uses rememberUpdatedState while effect keys, listState, mount suppression, haptic, empty return, clamp, viewport, animations, item tap and Sheet policies remain unchanged. Finite/singleton paths and public signatures/schema/resources/build are unchanged; no negative-index, reinitialization or geometry policy is invented.

Unchanged core 12 / 12 passes at 05:53:24.864Z; corrected native 12 / 12 passes at 05:53:47.474Z, with retained XML archived before the next task. The arithmetic/current callback is O(1), nearest viewport selection O(visible rows), and existing Sheet entry construction O(n), from source only. Timing/allocation and any 120 Hz claim are NOT_RUN/unverified. Invocation-only nonincremental compiler proof is separate from Koin safety bypass (DI correctness NOT_RUN). Existing instrumentation and physical scrim/back/device behavior remain TODO: desktop accessibility/public dispatcher tests do not reproduce physical input; no emulator is used. Reorder/count-change/reset/invalid viewport policies, other queued cases and final current-source scan remain open.
''',
'docs/audits/math/evidence.md': '''

## O05 independent integer boundaries and desktop controls, 2026-10-09

[Predeclared stage 2 policy](reference/o05-stage2-predeclared-plan.json) pins literal count/start expectations before outputs: n=3 infinite/index2 ->30000/15002, finite ->3/2, singleton ->1/0; n=214749 infinite/index0 ->2147275251/1073530251; n=Int.MAX_VALUE/index7 ->Int.MAX_VALUE/7; MAX modulo7 ->7. These are integer bounds, not a copied test kernel. For C in [1,10000], n*C <= MAX and floor(C/2) <= C-1 proves start < count for safe index < n. Nonnegative framework indices give modulo in [0,n). Empty handling/clamping remains in the actual Wheel. Source helper guard policies for invalid synthetic counts/negative virtual indices are not introduced.

The unchanged direct 12 tests transition from five genuine RED to all GREEN. Actual SDK34 mdpi NATIVE Wheel routes use an indexed ImmutableList of MAX size without materialization; infinite count and finite modulo tests are separate so a negative count cannot mask item lookup. Callback A first completes mount suppression/real scroll, B is latched with SideEffect, then a distinct real LazyColumn scroll proves the current listener. Default 52 dp/five rows, singleton/clamp, exact tap and small Sheet original 25.5f bits/selection-before-dismiss controls stay fixed.

Robolectric 4.17 [public latest-dialog API](https://robolectric.org/javadoc/4.17/org/robolectric/shadows/ShadowDialog.html) and Android [dispatcher-owner contract](https://developer.android.com/reference/androidx/activity/OnBackPressedDispatcherOwner) support the observed diagnostic: actual ModalBottomSheetDialogWrapper extends ComponentDialog and implements the owner. Captured merged/unmerged semantics expose Close sheet scrim OnClick, not a Dismiss action. Corrected tests invoke that public accessibility action and actual dialog dispatcher, not a private callback or Dialog.dismiss. Injected touch/hit geometry/device back remain NOT_RUN; custom/explanation dismiss-only and empty no-op are bounded desktop controls. Compile-only, duplicate-node, wrong activity route, touch-center and stale-XML history remains in immutable packets, explicitly separate from the three production failures.

[Final proof](reference/o05-final-source-proof.json) retains exact current sources, unchanged fixtures, fresh core/native XML and 27 actual doFirst incremental=false records; selected tasks alone are not execution evidence. Koin compileSafety bypass leaves DI validation NOT_RUN. No runtime/allocation, hardware performance or physical-unit accuracy benchmark is claimed. O05 reordering/geometry/reset policy and final scan remain unresolved.
''',
'docs/audit-remediation.md': '''

## O05 bounded picker closure, 2026-10-09

[O05 checkpoint](audits/math/report.md#o05-bounded-picker-indices-and-current-callback-checkpoint-2026-10-09) has high bounded source/test PASS at 23094A4E...8FB50: exact old-expression extraction/equivalence, genuine core 12 / 5 and corrected desktop 12 / 3 RED -> unchanged 24 GREEN. Three defects are repaired (virtual count/start overflow, both modulo routes, stale callback); four corrected fixture controls are first-PASS evidence rather than product defects. Sheet exact original Float selection/order and view policies remain unchanged.

W08 final corrected documentation B69CA7D5...54BB00 has high PASS; old frozen pending statuses/history remain. Current 102/original audits and other work are preserved. Device TODO: physical modal scrim/back and existing picker instrumentation are NOT_RUN because desktop public accessibility/dispatcher coverage does not reproduce physical input and emulator testing is excluded. Timing/allocation, reorder/count-change/reset/invalid viewport policy, wider queue and final current-source scan remain open. This append-only doc batch does not authorize new application work.
''',
'docs/features/sniper-mode.md': '''

## Shared picker boundary checkpoint, 2026-10-09

[O05 shared picker checkpoint](../audits/math/report.md#o05-bounded-picker-indices-and-current-callback-checkpoint-2026-10-09) repairs count/start Int overflow, both actual index routes and captured selection callback with bounded complete Long cycles and current callback state. Normal lists retain 10000 cycles, intermediate large lists fewer, and only n > Int.MAX_VALUE/2 uses one cycle; it is not universally endless. The picker still emits unitless index/original option T, and callers retain physical-unit interpretation. Empty/clamp/finite/singleton behavior, geometry/effects/haptic and Sheet exact-option commit/view policy are unchanged.

High source PASS and unchanged core/native 12 + 12 establish bounded software behavior. Corrected modal controls use observed desktop accessibility/public dialog dispatcher, not physical touch/back; device instrumentation, runtime/allocation and geometry/reorder/reset policies remain unverified. No Sniper solver, reticle, WEZ kernel, resource or storage behavior changes in O05. W08 corrected doc gate has high PASS while frozen earlier metadata remains historical; current 102 and final reconciliation/wider queue remain open.
''',
'docs/architecture/implementation-status.md': '''

## O05 current picker implementation boundary, 2026-10-09

[O05 checkpoint](../audits/math/report.md#o05-bounded-picker-indices-and-current-callback-checkpoint-2026-10-09) records high bounded source/test PASS: active WheelPickerIndexMath count/start/both modulo routes use representable bounded Long cycles and nonnegative framework modulo, while the actual Wheel collector reads the latest callback via rememberUpdatedState with existing effect keys. Original Sheet selection/dismiss/view semantics, signatures, physical-unit ownership, viewport and haptic remain intact. Ordinary n <= 214748 retains 10000 cycles; n=214749 uses 9999; only n > Int.MAX_VALUE/2 has one cycle.

Actual predeclared core 12 / 5 and corrected native 12 / 3 RED become unchanged 24 PASS. Original compile-only/fixture-control/touch-center/missing-init stale XML history is qualified; four corrected controls are first-PASS, not newly repaired product bugs. Desktop SDK34/Robolectric4.17 public accessibility and actual dialog back dispatch do not establish device touch/back behavior; existing instrumentation, timing/allocation and DI safety under bypass are NOT_RUN. Reorder/count-change/reset/invalid viewport policy remains open, with no invented reinitialization semantics. This dated result and final W08 doc high PASS supersede older pending prose chronologically; current 102/original matrices, remaining queue and final source scan are preserved.
'''
}
pins = []
for relative, append in content.items():
    path = root / relative
    old = path.read_bytes()
    leaf = relative.replace('/', '-')
    snapshot = ref / ('o05-doc-before-' + leaf + '.snapshot')
    with snapshot.open('xb') as stream: stream.write(old)
    assert not old.startswith(b'\xef\xbb\xbf')
    suffix = append.encode('utf-8')
    path.write_bytes(old + suffix)
    assert path.read_bytes()[:len(old)] == old
    delta = ''.join(difflib.unified_diff(old.decode('utf-8').splitlines(True), path.read_text(encoding='utf-8').splitlines(True), fromfile='before/' + relative, tofile=relative))
    artifact = ref / ('o05-doc-' + leaf + '.diff')
    with artifact.open('xb') as stream: stream.write(delta.encode('utf-8'))
    pins.append({'path': relative, 'before_sha256': sha(snapshot), 'current_sha256': sha(path), 'prefix_bytes': len(old), 'append_only': True, 'snapshot': str(snapshot.relative_to(root)).replace('\\','/'), 'diff': str(artifact.relative_to(root)).replace('\\','/')})
with (ref / 'o05-doc-append-proof.json').open('xb') as stream:
    stream.write((json.dumps(pins, indent=2) + '\n').encode('utf-8'))
print('Six append-only O05 records written; application/tests/resources frozen.')
