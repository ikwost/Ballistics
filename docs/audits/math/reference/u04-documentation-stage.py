from pathlib import Path
import hashlib,json,difflib
root=Path.cwd();ref=root/'docs/audits/math/reference'
blocks={
'docs/audits/math/report.md': '''

## U04 bounded velocity-string and form-unit checkpoint, 2026-10-09

High preparation PASS [53FFB4B0 packet](reference/u04-preparation-review-packet.json) and high source/test PASS [7A3AE5D6 packet](reference/u04-final-source-review-packet.json), SHA `7A3AE5D6BE815C55F7CF568F456C9A2214D8E6C8097BA0EF90F8C699E00CA27D` (50 pins), close the bounded velocity subset. Only UnitConverterUtil's two velocity String helpers and AddEditProfileViewModel's manual velocity-unit/local ToggleMetricSystem routes change. Helpers reject nonfinite or non-Int-representable converted Floats with the existing empty sentinel, comparing converted.toDouble against exact Int bounds before unchanged rounding. This avoids Float(Int.MAX_VALUE)=2147483648 masquerading as a valid upper bound. Source/current hashes and exact outside-span bytes are pinned in [final proof](reference/u04-final-source-proof.json).

FPS-to-m/s retains roundToInt; m/s-to-FPS retains round and the strict abs(fps-tensRounded) < 2.5f near-ten branch. Finite negative/zero values remain supported; no positivity rule or physical velocity cap is added. Parsed numeric conversion failure preserves raw value, source velocity tag and existing error. Manual failure leaves the form state intact; local ToggleMetricSystem still changes the other existing form units while retaining the velocity pair/error. Malformed/unparseable and blank retain the old empty-result/new-tag policy. There is no reactive settings-flow collector or new synchronization wiring.

Actual converter baseline is 14 tests / 10 failures / zero errors at UTC 2026-10-09 10:38:03.394Z: one NaN runtime exception and nine corrupted-output assertions. Four rounding/malformed/negative/zero controls already pass. Final VM baseline is 77 / 16 at 10:45:54.262Z: two FPS NaN runtime exceptions and fourteen raw corruption assertions across two directions and two form actions; 61 prior/control tests pass. Unchanged fixtures become converter 14 / 14 at 10:48:59.590Z and VM 77 / 77 at 10:50:03.640Z. PrepareProfileDraftUseCaseTest 4 / 4 at 10:51:18.391Z and ValidateProfileInputUseCaseTest 13 / 13 at 10:51:35.423Z also pass: 108 tests total. Later no-write/error/tag/recovery checks now execute on GREEN; they are not separately claimed as baseline RED. Existing domain limits remain 100..5000 FPS / 30..1524 m/s; validators/Save and the current PrepareDraft source/test remain unchanged.

The first VM attempt failed during fixture compilation after an inline host handoff stripped quotes from only the added block and normalized LF to CRLF. Tests were NOT_EXECUTED; copied Oct8 57-case XML is stale history. The exact failed fixture/log remain. A saved UTF-8 script corrected only the added block and reversed the owned newline conversion, restoring the original 57-test prefix byte-exact. First actual 77 / 16 at 10:43:26.506Z has eight FPS genuine failures plus eight mps wrong-initial-resource fixture failures. High authorized only the expected existing err_invalid_velocity_mps distinction; all behavioral expectations stayed fixed before final RED. Runtime exceptions remain classified as JUnit failures, not assertion RED.

Independent represented-Float references and official Kotlin 2.4 API contracts are [predeclared](reference/u04-converter-predeclared-policy.json). Formatting stays intentionally lossy; these checks are not physical calibration or round-trip accuracy. Numeric bounds/arithmetic are O(1), while parsing/formatting and existing form work depend on text length; latency/allocation and physical device/IME lifecycle are NOT_RUN. Four direct named invocations retain exit 0, immediate XML archives and 17 actual compiler doFirst incremental=false records. No DI graph validation, emulator, resources/build/schema changes or commits occurred. U23 corrected docs `16C859E15F874E7324A56BA7D21803A7EDD0441B1B2215A07C605A9A74309BA4` have final high PASS, superseding their older pending prose chronologically. Original 102 audits/history and U04 distance parser/tagged-storage meanings remain untouched; the full audit/final source reconciliation is not complete. This append-only documentation checkpoint awaits its own high gate.
''',
'docs/audits/math/evidence.md': '''

## U04 velocity-string representation evidence, 2026-10-09

[Independent Float references](reference/u04-pretest-float-reference.json) use Python stdlib binary32 packing and exact represented Float operands; their product fits binary64 before one binary32 rounding. No Kotlin/app output feeds the oracle. Stored inputs 7045550080 FPS and 654553024 m/s each convert to Float 2147483648, outside exact Int.MAX_VALUE=2147483647. Fixed ordinary references are 3000 FPS -> 914, 914.4 m/s -> 3000, 305 -> 1000, 306 -> 1004, and 299.46600341796875 m/s -> exact 982.5 FPS -> 982, proving the strict near-ten boundary. Negative finite and zero compatibility and empty malformed/blank sentinel remain.

Official Kotlin 2.4 documentation, accessed 2026-10-09, specifies [roundToInt](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin.math/round-to-int.html) nearest rounding with ties toward positive infinity, range saturation and NaN exception; [round](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin.math/round.html) uses ties to even and retains nonfinite values; [Float.toInt](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-float/to-int.html) maps NaN to zero and saturates out-of-range values. These API contracts explain the original failure modes; they do not certify physical conversion accuracy. Existing coefficients/Float operations and rounding order are unchanged.

[Preparation](reference/u04-preparation-review-packet.json) retains core 14 / 10 and final VM 77 / 16 genuine failures, plus passing controls. The actual VM loads otherwise valid legacy profiles with stored numeric NaN/infinities/1e30 in both source units; typed UI NaN is not claimed. Existing unit-specific validation blocks Save, and unchanged GREEN checks assert zero save/activation writes before correction, retained raw/tag/error and successful finite conversion afterward. Malformed/blank continue their old behavior. ToggleMetricSystem is a local form action, not an external settings-flow test. First compile-only/stale XML and the initial wrong mps error-resource expectation remain distinct historical artifacts.

[Final proof](reference/u04-final-source-proof.json) preserves both exact source prefixes/suffixes, fixed test bytes, current PrepareDraft source/test and all protected U23/O05/W08 evidence with only authorized source counterparts/old log exceptions. Fresh 14 + 77 + 4 + 13 tests pass, with direct native exits and actual compiler false records. Numeric checks are O(1); whole text paths are not claimed constant-cost. Timing/allocation, DI graph validation, physical device/IME process behavior and field accuracy are NOT_RUN. No physics, public interface, schema or resource change occurred.
''',
'docs/audits/math/inventory.md': '''

## U04 current velocity caller attachment, 2026-10-09

Current count remains 102 and the original U04 row/audits stay unchanged. Active velocity symbols are UnitConverterUtil.fpsToMpsString and mpsToFpsString: raw text in named FPS/m/s units -> parsed Float -> existing Float coefficient -> finite exact-Int-representable converted value -> original integer String rounding or empty sentinel. Both actual callers are AddEditProfileViewModel.onVelocityUnitToggled and toggleMetricSystem. The latter is the local whole-form unit action; there is no new reactive settings collector.

[U04 checkpoint](report.md#u04-bounded-velocity-string-and-form-unit-checkpoint-2026-10-09) records actual VelocityStringBoundaryTest 14 and expanded AddEditProfileViewModelTest 77, plus unchanged PrepareDraft 4/validator 13 PASS. The original row's UnitConverterUtilTest label does not establish an executed dedicated test; the new actual direct class is VelocityStringBoundaryTest. Existing 57 VM tests remain byte-exact before the added methods. Parsed numeric conversion failure retains caller raw/source tag/error; malformed/blank keep old empty/new-tag policy. No new caller/API/schema is added. Distance parse/format unit-parameter behavior and wider storage migration remain outside this velocity repair. O(1) numeric bounds plus existing text work are source-inspected; runtime/allocation/device evidence remain NOT_RUN.
''',
'docs/audit-remediation.md': '''

## U04 bounded velocity formatting closure, 2026-10-09

[U04 checkpoint](audits/math/report.md#u04-bounded-velocity-string-and-form-unit-checkpoint-2026-10-09) has high source/test PASS at 7A3AE5D6...00CA27D: converter 14 / 10 and final VM 77 / 16 RED -> unchanged 14 / 14 and 77 / 77 GREEN, with PrepareDraft 4 and validator 13 compatibility PASS. Nonfinite/exact-Int guards preserve existing rounding; numeric conversion failure retains raw/source tag/error while other local form-system units still update. Malformed/blank and finite negative/zero policy remain. Historical compile/fixture resource errors are not extra application defects; later no-write/recovery checks are GREEN coverage rather than independently baseline RED.

U23 corrected docs 16C859E1...74309BA4 have final high PASS. Original 102/history and wider queue remain preserved. U04 distance parsing/storage meaning, final current-source reconciliation and broader audit work remain open. Device TODO: real keyboard/IME/cursor and physical process recreation need evidence beyond desktop form/semantics tests; no emulator is used. Timing/allocation, DI graph validation and field calibration are NOT_RUN. This append-only documentation closure awaits its separate high gate.
''',
'docs/features/favorites-profiles.md': '''

## Velocity unit formatting boundary, 2026-10-09

[U04 checkpoint](../audits/math/report.md#u04-bounded-velocity-string-and-form-unit-checkpoint-2026-10-09) records the current form contract: manual velocity-unit and local ToggleMetricSystem actions use the two existing named-unit String helpers. Converted numeric values must be finite and within exact Int bounds before existing integer display rounding. On a parsed numeric conversion failure the raw velocity, source unit tag and existing validation error are retained. The whole-form action still changes the other existing unit preferences; it does not force a failed velocity conversion into the new unit. Malformed/unparseable and blank preserve the old empty/new-tag behavior.

Existing FPS nearest rounding and m/s near-ten strict < 2.5 policy are retained, including finite negative/zero helper compatibility. Domain velocity ranges and Save validation remain separate and unchanged. Actual stored-legacy-profile tests cover both directions/actions, blocked writes and valid recovery; they are not typed UI NaN or ongoing global settings-flow tests. PrepareDraft source/test, metadata, persistence/public schema and other profile fields remain unchanged. These lossy integer strings are not a canonical float round-trip or physical calibration guarantee; broader draft/atomicity and device lifecycle gaps remain.
''',
'docs/architecture/implementation-status.md': '''

## U04 current velocity-string boundary, 2026-10-09

[U04 checkpoint](../audits/math/report.md#u04-bounded-velocity-string-and-form-unit-checkpoint-2026-10-09) has high bounded source/test PASS. Only the two velocity String helpers and two existing local profile form actions change: converted finite/exact-Int guards before unchanged rounding, numeric failure raw/tag/error retention, other form units still updated. Malformed/blank and strict near-ten/negative/zero semantics are preserved. Converter 14 and VM 77 regressions plus unchanged draft 4/validator 13 compatibility pass; initial compile/stale XML and unit-specific error expectation history are qualified.

U23 final corrected docs have high PASS; historical snapshots/pending metadata and 102 original/current case history remain. APP-09 schema, Save/domain limits, PrepareDraft and other profile state are unchanged. No new external settings collector, velocity cap, physical accuracy or whole-string O(1) claim is made. Distance parsing/tagged-storage migration, remaining queued cases and final source scan stay open; latency/allocation, DI graph and physical-device/IME lifecycle are NOT_RUN. This documentation stage requires its own high review.
''',
}
records=[]
for relative,block in blocks.items():
    path=root/relative;before=path.read_bytes();after=before+block.encode('utf-8')
    snapshot=ref/('u04-doc-before-'+path.name+'.snapshot')
    with snapshot.open('xb') as stream:stream.write(before)
    assert path.read_bytes()==before;path.write_bytes(after)
    diffpath=ref/('u04-doc-'+path.name+'.diff')
    with diffpath.open('x',encoding='utf-8',newline='\n') as stream:stream.writelines(difflib.unified_diff(before.decode().splitlines(True),after.decode().splitlines(True),fromfile='before/'+relative,tofile='after/'+relative))
    records.append({'path':relative,'before_snapshot':snapshot.relative_to(root).as_posix(),'before_sha256':hashlib.sha256(before).hexdigest().upper(),'after_sha256':hashlib.sha256(after).hexdigest().upper(),'prefix_preserved':after.startswith(before),'diff':diffpath.relative_to(root).as_posix()})
with (ref/'u04-doc-append-proof.json').open('x',encoding='utf-8',newline='\n') as stream:json.dump({'records':records,'status':'Six append-only U04 records; gates/review pending.'},stream,indent=2);stream.write('\n')
print('Six U04 documentation records appended; original prefixes archived.')
