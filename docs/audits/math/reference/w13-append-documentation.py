from pathlib import Path
import hashlib, json, difflib

root = Path(__file__).resolve().parents[4]
ref = root / 'docs/audits/math/reference'
sha = lambda b: hashlib.sha256(b).hexdigest().upper()

def create(name, data):
    with (ref / name).open('xb') as f:
        f.write(data)

source_packet = json.loads((ref / 'w13-final-source-review-packet.json').read_bytes())
for pin in source_packet['pinned_files']:
    assert sha((root / pin['path']).read_bytes()) == pin['sha256']

sections = {
'docs/audits/math/report.md': '''

## W13 wind dial and clock boundary checkpoint, 2026-10-12

Bounded source/test HIGH PASS is pinned at `96E6C3688A39E4F8484B1DF5194C51F6E2090F7811F8BA6A243A05CC31DA7F16` (209 pins). The internal clock helper normalizes finite represented hours modulo 12 before multiplying by 30; zero and signed whole turns become 12 hours/0 degrees. Both actual dial DOWN and DRAG now preserve top=12, right=3, bottom=6 and left=9, including an unclamped near-1-degree direction. Exact center and nonfinite positions produce no callback; no radial deadzone or arbitrary clock cap is introduced. Nonfinite wind actions return before state/provenance/recalculation changes. Nonfinite direction props show the existing em-dash presentation convention and omit only the wind arrow/gust dot, retaining ring, ticks and bore.

The [frozen arithmetic/unit-circle references](evidence.md#w13-clock-and-physical-dial-software-references-2026-10-12) are software conformance evidence. Huge represented Float values use exact integer remainder oracles; positive subnormal degree raw bits 30 remain supported. Negative directions immediately below twelve may round to canonical Float hour 12, with degrees derived from that rounded hour; no sub-Float angular precision is promised. The actual manual action in COMPASS/LOCKED mode still follows the existing geographic route, which may overwrite its relative clock. Geographic-minus-heading mapping, its legacy directionDegrees synchronization limit, wind speeds, AJ formula/sign, solver routing, public APIs/state/schema/persisted units and layout remain unchanged.

Actual [math RED 14/9 failures](reference/w13-math-red-corrected.xml), [ViewModel RED 10/8](reference/w13-vm-red.xml) and [native RED 31/17](reference/w13-native-red.xml) become unchanged 14/14, 10/10 and 31/31 GREEN. Five math, two ViewModel and fourteen native controls already passed baseline. The first invocation was a compile-only BLE Flow/StateFlow fixture mismatch, native exit 1 with no assertions executed; its reviewed null-StateFlow type correction changed no oracle/assertion and is preserved separately. Nonfinite-action full-state identity is genuine RED; the later zero-solver-call check is GREEN-only coverage. Wrapped/huge caption failures precede their paint assertions, so those literal paint probes are GREEN-only; ordinary 3-hour LTR/RTL paint controls already passed. NaN prop rounding is a genuine product exception before its measurement/paint assertions, which were NOT_RUN baseline.

The final [results and inverse proofs](reference/w13-final-source-results.json) record new 55 plus existing ViewModel 33 and asynchronous publication 20 = **108 PASS**, five GREEN native exits 0, no failures/errors/skips. SDK34 Robolectric NATIVE measures actual dial bounds `(280,86)-(440,246)` at density 1 (160 dp), with root 720 x 252 px. Fixed physical vector probes use the declared .65-radius body and +/-2-pixel aperture, without output tuning. Original production bytes are recovered by the owned dial seam/repair and ViewModel inverses; all 4,440 inherited reference leaves and unrelated tracked binary diff remain exact. The nine invocation compiler doFirst counts are 9/9/9/22/9/9/22/9/9, totaling 107 actual incremental=false records; selected task modes remain separate from execution proof. Successful helper logs are not complete Gradle stdout/stderr; archived XML retains native test output.

Clock/pointer conversion is O(1) and the dial retains twelve ticks by source inspection; runtime, allocation, font/fullscreen integration, latest-callback replacement behavior, physical timing, field wind accuracy and DI correctness under the native compiler-safety bypass are NOT_RUN. Crucial physical-device touch/drag/center and compass/lock integration checks are TODO after software work: no emulator/ADB/device ran, and desktop injected events do not establish device input/lifecycle parity. Existing hardcoded labels and speed-input robustness remain separate. W12/W18 documentation now has final HIGH PASS `935293FC` while its frozen pending history remains. Initial findings/matrices and current 102 cases are preserved; wider groups and final current-source reconciliation remain unfinished.
''',
'docs/audits/math/evidence.md': '''

## W13 clock and physical dial software references, 2026-10-12

The [frozen final reference file](reference/w13-frozen-final-references.json) precedes application output and is approved with fixture HIGH `2F82E21F`. Its clockwise physical convention is top12/right3/bottom6/left9, zero equivalent12. Exact represented Float.MAX_VALUE is `(2^24-1)*2^104` hours, remainder0; its preceding Float is `(2^24-2)*2^104`, remainder8 (240 degrees), and the negative preceding value has remainder4 (120 degrees). Float.MIN_VALUE is `2^-149`; multiplying by30 yields literal subnormal raw bits30. Ordinary negative-hour and signed-whole-turn references are exact. Negative tiny normalized hours can round to12; degrees follow the canonical rounded Float hour. These are analytical software references, not empirical wind/trajectory accuracy sources.

Literal unit-circle sin/cos for1 degree are `.01745240643728351` and `.9998476951563913`; expected clock is1/30 hour. Frozen absolute hour tolerances are2e-7 for the specified helper Float coordinates and1e-6 for actual native Float event coordinates; cardinal hours and declared degree outputs use zero tolerance. Native measured bounds/density establish160dp before events; fixed .65-radius magenta body probes have a +/-2px aperture and no opposite-clock magenta. Root is720 x252px, dial is160 x160px at density1, SDK34/Robolectric NATIVE. LTR/RTL DOWN and DRAG cardinals, near1-degree and exact center execute the actual pointer paths.

The [source results](reference/w13-final-source-results.json) archive genuine math14/9, VM10/8 and native31/17 first-assertion RED, then unchanged55 GREEN plus existing33/20 compatibility (108 PASS; five GREEN native exits0). Original compile-only BLE StateFlow mismatch1 has no product assertions and is retained in the [type-only correction packet](reference/w13-fixture-type-review-packet.json). Full-state rejection failures precede zero-solver checks; wrapped/huge label failures precede their paint checks; those later assertions are GREEN-only. NaN prop rounding throws before baseline measurement/paint. Ordinary3-hour physical paint LTR/RTL and twenty-one total controls already passed. No assertion/tolerance tuning follows output.

Source/test HIGH is `96E6C368` with209 exact pins; all4,440 inherited leaves, combined production inverses, unchanged fixtures and unrelated tracked diff are preserved. Actual107 doFirst incremental=false records are distinct from selected compiler modes. Native Koin compileSafety bypass leaves DI correctness NOT_RUN. Helper logs are not full Gradle logs. O(1) source arithmetic/fixed12 ticks do not measure runtime/allocation. Compass/locked world callback interpretation, geographic clock mapping and its degree-sync limit, AJ/speed/public units/API/schema/solver stay unchanged. Physical-device input/compass/lock lifecycle is TODO because no device/emulator/ADB ran; field accuracy, broader fonts/localization, performance and final current-source scan remain NOT_RUN/open. W12/W18 docs now have final HIGH935293FC, retaining historical pending snapshots.
''',
'docs/audits/math/inventory.md': '''

## W13 bounded current clock/dial boundary, 2026-10-12

[W13 checkpoint](report.md#w13-wind-dial-and-clock-boundary-checkpoint-2026-10-12) has source/test HIGH PASS96E6C368 (209 pins): internal WindClockMath, both WindRoseDial touch sites and only the existing UpdateWindDirection branch normalize finite clock hours before degrees, map0/turns to12, ignore exact center/nonfinite points, reject nonfinite actions without state/recalculate mutation, and present unavailable nonfinite props without directional paint. Public units/API/schema/solver, compass/lock world interpretation and legacy degree-sync limit, speed and AJ signs/formula remain. Original W13/W17/B16 rows, initial matrices/current102 are unchanged; this append supersedes only the bounded dial/clock finding.

Actual math14/9, VM10/8 and native31/17 genuine first-assertion RED become unchanged55 GREEN; existing33+20 brings108 PASS/exits0. Compile-only BLE StateFlow fixture1 is separate; twenty-one controls already passed. Later wrapped/huge paint and solver-zero assertions are GREEN-only, while NaN prop rounding precedes baseline geometry/paint. Measured SDK34 NATIVE160dp/density1 and physical LTR/RTL injected events are desktop evidence. Combined inverses, unrelated tracked diff and all4,440 old reference leaves are exact. O(1) conversion/fixed12 ticks is source cost, not measured runtime/allocation. Device touch/drag/compass/lock parity is TODO after software work (no device/ADB/emulator); field accuracy, DI under native bypass, callback replacement, hardcoded labels/speed guards and final source reconciliation remain open/NOT_RUN. W12/W18 docs now have HIGH935293FC, with historical pending snapshots preserved.
''',
'docs/audit-remediation.md': '''

## W13 finite clock and physical dial checkpoint, 2026-10-12

[W13 checkpoint](audits/math/report.md#w13-wind-dial-and-clock-boundary-checkpoint-2026-10-12) records source/test HIGH PASS96E6C368 and108 selected PASS (14 math+10 wind boundary+31 native+33 VM+20 async). Finite modulo12 precedes degrees,0/turns become12, near-top touch retains its angle, exact center/nonfinite pointer inputs emit nothing, and nonfinite actions retain state/provenance/recalculate. Nonfinite props use emdash and suppress wind/gust paint only. Compass/lock geographic semantics and legacy degree-sync limit, speed/AJ/public units/API/schema/solver/layout remain unchanged; no safety cap or radial deadzone is invented.

Genuine first-assertion RED is14/9,10/8,31/17; twenty-one controls already pass. Initial compile-only BLE StateFlow fixture1 is not numerical RED. Paint checks behind failed wrapped/huge captions and solver-zero checks after state rejection are GREEN-only; NaN prop rounding precedes geometry/paint baseline. Actual SDK34 native160dp/density1 touch/drag LTR/RTL and literal paint are desktop software conformance. All4,440 inherited references, source inverses/unrelated tracked diff and original102 matrices/history are exact. Actual107 incremental=false compiler records are execution evidence, separate from DI NOT_RUN under native bypass. O(1) arithmetic/fixed12 ticks does not establish runtime/allocation. Crucial physical-device touch/center/drag and compass/lock lifecycle parity is TODO because no device/ADB/emulator ran; field accuracy, callback replacement, speed robustness/localized hardcoded text and final reconciliation remain open. W12/W18 docs now have final HIGH935293FC while frozen pending history remains.
''',
'docs/architecture/implementation-status.md': '''

## APP-01/APP-07 physical wind-clock input boundary, 2026-10-12

[W13 checkpoint](../audits/math/report.md#w13-wind-dial-and-clock-boundary-checkpoint-2026-10-12) closes only the reproduced dial wrap/near-top/undefined-center, finite-degree overflow/wrap and nonfinite action/prop subsets with source/test HIGH96E6C368 and108 selected PASS. Modulo12 before degree multiplication and canonical12 headwind preserve physical clockwise LTR/RTL signs; exact center/nonfinite touches emit nothing. Invalid actions retain state/provenance/recalculation; invalid props show emdash and omit wind/gust vectors, preserving ring/ticks/bore. Compass/lock geographic action interpretation and directionDegrees sync limits, speeds/AJ/public API/schema/units/solver are unchanged.

Actual first-assertion RED14/9+10/8+31/17 becomes unchanged55 GREEN plus existing33/20 compatibility. Compile-only StateFlow fixture failure1 is separate; twenty-one controls already passed. Later paint/solver-zero checks are GREEN-only and NaN baseline prop rounding precedes measurement/paint. Native160dp at density1 is measured desktop input/paint evidence; source inverses/all4,440 historical leaves and current102 remain exact. O(1) arithmetic/fixed12 ticks is not runtime/allocation evidence; field accuracy, DI under native bypass, fonts/localization, callback replacement and full current-source reconciliation are NOT_RUN/open. Device touch/drag/center and compass/lock lifecycle parity is TODO after software work because no device/emulator/ADB ran. W12/W18 documentation now has final HIGH935293FC, retaining old pending snapshots; broader APP-01/APP-07 and remaining repair groups remain unfinished.
''',
'docs/features/sniper-mode.md': '''

## Physical wind-clock dial boundary, 2026-10-12

The [W13 checkpoint](../audits/math/report.md#w13-wind-dial-and-clock-boundary-checkpoint-2026-10-12) has bounded source/test HIGH PASS96E6C368 and108 selected PASS. Finite clock hours normalize modulo12 before degrees; zero/turns map12. Actual DOWN/DRAG top12/right3/bottom6/left9 and near1-degree inputs remain physical under LTR/RTL. Exact center/nonfinite points emit no direction; invalid actions retain state/provenance/recalculate and invalid direction props show emdash without wind/gust vectors, keeping ring/ticks/bore. No radial deadzone or arbitrary cap is added. Negative tiny normalized Float hours may round12; positive subnormal degree bits30 remain supported.

Compass/locked geographic-minus-heading behavior, manual callback interpretation and its legacy degree-sync limit, speeds/AJ formula/sign, solver/public units/API/state/schema and layout remain unchanged. Genuine first-assertion math14/9, VM10/8 and native31/17 RED becomes unchanged55 GREEN with existing33/20 compatibility. Initial BLE StateFlow compilation failure1 is fixture-only; twenty-one controls already passed. Wrapped/huge paint and zero-solver checks behind prior failures are GREEN-only; NaN rounding precedes baseline measurement/paint. Native bounds160dp/density1 and root720x252 establish desktop software behavior, not device/field accuracy.

All4,440 inherited reference leaves and owned production inverses are exact. O(1) conversion/fixed12 ticks does not establish runtime/allocation; DI under native bypass, callback replacement, hardcoded label localization, speed-input robustness, full lifecycle and final source scan remain NOT_RUN/open. Crucial device touch/drag/center and compass/lock parity is TODO after software work because no device/emulator/ADB ran. W12/W18 documentation now has final HIGH935293FC while its frozen pending history remains; wider repair groups and audit reconciliation are unfinished.
'''
}

proofs = []
for path, section in sections.items():
    target = root / path
    before = target.read_bytes()
    assert not before.startswith(b'\xef\xbb\xbf')
    before.decode('utf-8')
    name = target.name
    create('w13-doc-before-' + name + '.snapshot', before)
    appended = section.encode('utf-8')
    with target.open('ab') as f:
        f.write(appended)
    after = target.read_bytes()
    assert after[:len(before)] == before
    assert after[len(before):] == appended
    create('w13-doc-' + name + '.diff', ''.join(difflib.unified_diff(before.decode().splitlines(True), after.decode().splitlines(True), fromfile=path, tofile=path)).encode())
    proofs.append(dict(path=path, original_bytes=len(before), appended_bytes=len(appended), old_sha256=sha(before), new_sha256=sha(after), prefix_exact=True))

create('w13-documentation-append-proof.json', (json.dumps(dict(proofs=proofs, qualification='Six append-only UTF-8/no-BOM documentation edits after final source HIGH96E6C368; all old byte prefixes preserved.'), indent=2) + '\n').encode())
print('Six documentation appends complete; old byte prefixes exact')
