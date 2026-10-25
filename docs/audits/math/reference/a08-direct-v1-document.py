"""Freeze execution evidence, then append six documents without changing their prefixes."""
from pathlib import Path
import hashlib, json, difflib, xml.etree.ElementTree as ET

root=Path.cwd(); ref=root/'docs/audits/math/reference'; prefix='a08-direct-v1'
def sha(data): return hashlib.sha256(data).hexdigest().upper()
def new(name, data):
    with (ref/name).open('xb') as file: file.write(data)
def jnew(name, value): new(name, (json.dumps(value, indent=2)+'\n').encode())
baseline=json.loads((ref/(prefix+'-baseline-pins.json')).read_text())
freeze=json.loads((ref/(prefix+'-test-freeze.json')).read_text())
for item in freeze['tests']:
    assert sha((root/item['path']).read_bytes())==item['sha256']
operations=json.loads((ref/(prefix+'-exact-operations.json')).read_text())
source_proofs=[]
for item in baseline[:3]:
    original=(root/item['snapshot']).read_bytes(); rebuilt=original
    newline='\r\n' if b'\r\n' in original else '\n'
    edits=[op for op in operations if op['path']==item['path']]
    for op in edits:
        before=op['old'].replace('\n',newline).encode(); after=op['new'].replace('\n',newline).encode()
        assert rebuilt.count(before)==1; rebuilt=rebuilt.replace(before,after,1)
    current=(root/item['path']).read_bytes(); assert rebuilt==current
    leaf=Path(item['path']).name
    new(prefix+'-after-'+leaf+'.snapshot',current)
    diff=''.join(difflib.unified_diff(original.decode().splitlines(True),current.decode().splitlines(True),fromfile=item['path']+' before',tofile=item['path']+' after'))
    new(prefix+'-owned-'+leaf+'.diff',diff.encode())
    source_proofs.append({'path':item['path'],'before':sha(original),'after':sha(current),'exact_replay':True,'outside_approved_replacements':'byte identical','replacement_count':len(edits)})

stages=['par-red3','service-red3','detector-red2','par-green','service-green','detector-green','compat-draft','compat-config','compat-vm','compat-lockout','compat-echo','compat-split']
results=[]
for stage in stages:
    xml=ref/(prefix+'-'+stage+'.xml'); suite=ET.parse(xml).getroot()
    exit_data=json.loads((ref/(prefix+'-'+stage+'-exit.json')).read_text())
    results.append({'stage':stage,'xml':str(xml.relative_to(root)).replace('\\','/'),'xml_sha256':sha(xml.read_bytes()),'native_exit':exit_data['exit'],
        'tests':int(suite.attrib['tests']),'failures':int(suite.attrib['failures']),'errors':int(suite.attrib['errors']),'skipped':int(suite.attrib['skipped']),
        'cases':[{'name':case.attrib['name'],'result':'FAIL' if case.find('failure') is not None else 'PASS'} for case in suite.findall('testcase')]})
    if 'red' not in stage: assert int(suite.attrib['failures'])==0 and exit_data['exit']==0
final=[row for row in results if 'red' not in row['stage']]
assert sum(row['tests'] for row in final)==84
compiled=list(ref.glob(prefix+'-*-executed_*.json'))
for path in compiled: assert json.loads(path.read_text())['incremental'] is False
execution={'source_proofs':source_proofs,'test_freeze':freeze,'fixture_corrections':[], 'native_runs':results,
    'final_named_tests':84,'final_native_exits_zero':9,'actual_compiler_doFirst_count':len(compiled),
    'selected_diagnostics':'selected is not executed; only doFirst counted',
    'not_executed_attempts':[{'attempt':'detector sandbox first','reason':'Access is denied before Gradle; no fresh XML','exit':'PowerShell wrapper 1'},
        {'attempt':'detector-red','reason':'Koin deferred validation compileDebugUnitTestKotlin; no fresh XML','exit':1}],
    'harness_correction':'existing timer module Koin plugin observed; invocation-only compileSafety false added conditional to timer as well as app; failure on absent plugin/extension retained; source/build untouched',
    'diagnostic_label_qualification':'detector-red2 first corrected harness labels JSON project as :app for both callbacks; project-specific filenames prove callback path. service-red3 and all subsequent records use actual project.path. No diagnostic artifact rewritten.',
    'clock_authority':'ShadowSystemClock.advanceBy(Duration) explicitly advances elapsedRealtime/nanos, then coroutine scheduler advances same bounded duration. No advanceUntilIdle. Watchdog strict >180000ms separately unchanged.',
    'test_scope':'Service/controller Binder/Intent and real shot event collector execute; lazy audio capture and buzzer boundaries mocked; minimal Koin repo/split usecase fixture; synthetic events are not PCM or physical timing evidence.',
    'first_coverage':'17 baseline controls pass; grouped assertions after first failures are GREEN-only evidence. Service MAX scheduling and grace/watchdog controls already baseline PASS, not new repair evidence.',
    'limitations':['No field/empirical accuracy claim','runtime timing/allocation NOT_RUN','capture hardware NOT_RUN','DI correctness NOT_RUN under invocation-only bypass','physical device foreground/notifications/IME/cursor/lifecycle NOT_RUN',
        'A04 STOPPED after three failed timing hypotheses; full ShotDetectorTest not run','A06 delay/target-shot/inactivity policies separate OPEN','B10 apex-origin OPEN; current-source final reconciliation NOT_RUN'],
    'runner_logs':'emitted summary/failure excerpts, not full Gradle stdout/stderr'}
jnew(prefix+'-execution-results.json',execution)

report='''

## A08 direct input and exact par dialog checkpoint, 2026-10-12

The preceding fresh HIGH source plan authorized only ParTimeDialog initialization/private parsing/formatting/Apply guards, the two service entry guards and existing detector property setters. The [frozen tests](reference/a08-direct-v1-test-freeze.json) predate all application outputs and source patches. The [execution results](reference/a08-direct-v1-execution-results.json) pin the exact seven byte replacements, original/final source bytes, unchanged test sources, XML and native exits. No fixture or oracle corrections were needed.

Genuine baseline RED on original current bytes is dialog 20 tests/13 failures, service 26/19 and detector 7/4, all zero errors/skips with native exit 1. The detector first sandbox access denial and later Koin compiler-validation failure had no fresh XML and are NOT_EXECUTED, not behavioral RED. The original corrected detector harness diagnostic uses an inaccurate static :app label in both project records; distinct filenames identify actual callback projects. Subsequent records use actual project.path. The conditional invocation-only bypass observes the existing plugin/extension and logs prior true/effective false; DI correctness remains NOT_RUN. No build, catalog or DI source changed.

Unchanged GREEN is 20+26+7=53 PASS. The independent captured-handler test edits valid 2.5, captures enabled Apply's SemanticsActions.OnClick, replaces the current raw state with .8071 above the Long maximum, then invokes the old wrapper directly. Baseline incorrectly selected Long.MAX_VALUE; GREEN emits no selection/dismissal and retains the raw edit. Separate disabled-state tests cover NaN, both infinities, malformed, zero, negative, submillisecond and above-maximum inputs. Initial 1501 ms and Long.MAX_VALUE round-trip as 1.501 and 9223372036854775.807 seconds exactly. Parsing normalizes trim/comma only locally, multiplies BigDecimal seconds by 1000, checks untruncated [1,Long.MAX_VALUE] ms, then truncates down. Blank Apply and explicit Disable select null; all existing presets and valid recovery remain supported.

Service validation rejects the whole invalid invocation before job cancellation, shot/snapshot/session/config changes, wake lock, foreground notification or capture. Public service, Binder and Intent tests retain the active job, recorded shot, configuration, state, session, wake lock and notification; invalid monitoring neither changes sensitivity nor starts extra capture. Detector setters retain their last valid values for nonfinite sensitivity/negative lockout while accepting every finite sensitivity and nonnegative Int lockout; existing volatile backing fields remain. There is no PCM traversal or DSP/timing-loop change.

The seven service controls already passed baseline and remain GREEN. Explicit Robolectric SystemClock advancement, separately paired with bounded coroutine scheduling, checks a five-second Long.MAX_VALUE horizon and cancellation. Coroutine virtual time alone is not software elapsed realtime. The existing parMs-minus-elapsed monotonic schedule and strict inactivity >180000 ms remain separate. Actual collector events relative to par=3000 at 3300/3301 ms produce delta 300 grace/301 overtime; synthetic flow injection does not test acoustics. Independent near-Long.MAX_VALUE ShotRecord algebra uses par MAX-400 and absolute MAX-100/MAX-99; it does not feed giant physical nanosecond timestamps into the service. No par+300 deadline or new watchdog is introduced, and direct par=0 keeps its prior valid/no-par-buzzer behavior.

Named compatibility is draft 5, config 9, timer ViewModel 14, lockout 1 and only the existing echo/split detector methods 1 each: 31 PASS. Together nine final named invocations are 84 PASS, nine native exits 0, zero failures/errors/skips. XML was archived immediately. Selected compiler diagnostics do not prove execution; results count only actual incremental=false doFirst artifacts. A02 chunk rejection, A07 draft snapshot and earlier A08 configuration/Long lockout repairs remain preserved. A04's three-attempt stopped prototype remains archived/inactive; neither a fourth repair nor the full pending ShotDetectorTest class was run.

This closes only the demonstrated A08 dialog/direct-input subset, pending fresh combined HIGH review. Guard source cost is O(1); decimal processing is O(input length) outside PCM, with no performance improvement claim. Measured runtime/allocation, acoustic field accuracy, capture timing, physical device foreground/notification parity and IME/cursor/lifecycle behavior are NOT_RUN. Crucial device checks remain TODO after software work. A06 delay, target-shots and inactivity policies remain separate OPEN; B10 apex-origin and current-source final reconciliation remain OPEN/NOT_RUN. Original 99/current 102 matrices, historical findings and near-zero 106 PASS/fresh HIGH packet 7988184B remain unchanged. No emulator, ADB, ARTEMIS, install, reset, cache deletion or commit ran. Six chronological appends preserve every prior byte prefix.
'''
evidence='''

## A08 direct-input evidence, 2026-10-12

The [execution freeze](reference/a08-direct-v1-test-freeze.json) pins ParTimeDialogBoundaryTest (:app SDK34 native Compose), ShotTimerServiceInputBoundaryTest (:feature:shottimer:impl SDK34 Robolectric) and ShotDetectorInputBoundaryTest before outputs. Exact decimal and mutation-preservation oracles remain unchanged. [Results](reference/a08-direct-v1-execution-results.json) record RED 20/13, 26/19, 7/4 and unchanged GREEN 20/20, 26/26, 7/7 with actual XML/exits. Baseline includes 17 controls already PASS; assertions after a first failing assertion have GREEN-only evidence. No source-derived fixture correction occurred.

The stale-handler oracle independently invokes the previously enabled Compose OnClick after invalid raw replacement, reaching actual onConfirm's current state; raw retention and zero callbacks/dismissals are asserted. Other separate methods freeze exact boundary .0005 reject, .0011 ->1 ms, 1.5009 ->1500, trimmed German 1,501 ->1501, MAX .807 accept, .808/.8071 reject before truncation, invalid-to-2.5 recovery, blank/Disable and presets. Initial decimal precision is exact at 1501 and Long.MAX_VALUE.

Service fixtures execute actual public methods, LocalBinder and ACTION_START_STAGE Intent through minimal Koin repository/split-calculator DI. Lazy capture/buzzer external boundaries are mocked; no whole-app graph or permission/hardware claim follows. A valid recording stage and shot precede each rejected stage input; active job/session/shot/snapshot/config/wake lock/notification and capture count remain. NaN and both infinities, negative lockout and negative par have separate cases per entry route. Invalid monitor cases retain run/config and do not add capture. Detector finite extremes, all nonnegative Int lockouts and volatile backing fields are controls.

Explicit ShadowSystemClock.advanceBy supplies software monotonic elapsed time, followed by equal bounded coroutine scheduling. Long.MAX_VALUE par runs for five seconds then stops/destroys and cancels; no advanceUntilIdle walks its huge timer or continuous ticker. Strict inactivity at exactly 180 seconds remains Recording and stops on the following second. Synthetic ShotDetectionEvent injection traverses the real collector for par=3000 and 3300/3301 event timestamps, producing 300/301 ms classification. Separate ShotRecord near-MAX algebra is a model invariant, not physically meaningful giant service timestamps or a timing benchmark. Existing par subtraction, par=0 positive-buzzer condition and all timing/DSP loops are unchanged.

Compatibility 5+9+14+1+1+1=31, final named software total84 PASS. The full pending A04 detector class is excluded; A04 remains STOPPED3/inactive. Logs are runner summaries/excerpts, fresh XML is authoritative. The access-denied and Koin compile failures are NOT_EXECUTED. Existing Koin compileSafety is conditionally disabled only for the invocation, with observed plugin/extension checks and actual prior/effective records; DI correctness NOT_RUN. The first detector corrected harness has a static :app metadata label in timer's filename; later records are corrected without rewriting old evidence. Actual compiler doFirst count is in results; selected tasks are not execution.

O(1) entry/setter guards and input-length decimal work do not add PCM scans. Runtime/allocation, empirical acoustic/field accuracy, device capture/foreground/notifications/IME/cursor/lifecycle are NOT_RUN, with crucial device parity TODO after software. Delay/target-shots/inactivity policy, B10 apex-origin and final current-source reconciliation remain OPEN. Frozen historical artifacts and original99/current102 are preserved; combined HIGH review follows this append.
'''
inventory='''

## A08 direct-input boundary inventory checkpoint, 2026-10-12

The [checkpoint](report.md#a08-direct-input-and-exact-par-dialog-checkpoint-2026-10-12) adds boundary coverage without changing original99/current102 calculation IDs or historical rows. Three production paths change only exact par initialization/private parser/formatter/confirmation, service stage/monitor entry guards and detector configuration setters. Public APIs, units, models, resources, schemas, DI/build configuration and DSP/timing loops remain untouched. No caller or coordinator receives a new policy.

Frozen native dialog20, service26 and detector7 tests yield RED53/36 failures then unchanged GREEN53 PASS; named draft5/config9/ViewModel14/lockout1/filtered echo1/split1 give total84 PASS. Seventeen controls already passed baseline. Injections/decimal invariants are software conformance, not calibrated timing or empirical acoustics. Explicit software SystemClock supplies bounded elapsed time; model MAX-adjacent algebra is separate from service nanoseconds. The [results](reference/a08-direct-v1-execution-results.json) pin exact byte preservation, tests, XML/exits and compiler execution records.

O(1) setter/entry guards and O(input length) decimal parsing occur outside PCM; no measured speed/allocation claim follows. A02/A07/prior A08 remain preserved. Full A04 class remains excluded and stopped prototype inactive after three failed hypotheses. A08's demonstrated input subset awaits combined HIGH review; A06 delay/target-shots/inactivity policy, B10 apex-origin and final current-source reconciliation remain OPEN. Runtime/allocation, field/device/capture/foreground/notifications/IME/cursor and DI correctness under invocation-only bypass are NOT_RUN. Device parity is TODO after software; no emulator/ADB/ARTEMIS/commits ran.
'''
feature='''

## Exact par and direct-input guards, 2026-10-12

The [A08 direct-input checkpoint](../audits/math/report.md#a08-direct-input-and-exact-par-dialog-checkpoint-2026-10-12) records exact decimal par editing. Initialization retains every millisecond, including 1501 ->1.501 and Long.MAX_VALUE ->9223372036854775.807 seconds. Parsing trims/replaces comma locally, validates untruncated decimal milliseconds in [1,Long.MAX_VALUE], then truncates down. Invalid nonblank input disables Apply; its callback independently reparses current raw state and emits/dismisses nothing when invalid. Blank Apply and Disable select no par; raw edits, presets and recovery remain.

Invalid service sensitivity/negative lockout/negative par rejects the whole invocation before replacing the current stage. Invalid monitoring does not alter sensitivity or capture. Detector setters retain valid state for nonfinite sensitivity/negative lockout and still accept all finite sensitivity/nonnegative Int values. Existing volatile fields, capture cleanup, monotonic par subtraction, direct par=0 behavior, DSP and timing loops remain unchanged; no new deadline/watchdog is added.

Frozen boundary53 and named compatibility31 software tests pass. The real collector preserves 300 ms grace/301 ms overtime; explicit software clock checks a bounded MAX par and existing strict >180s inactivity separately. These are software controls, not physical timing/accuracy evidence. A04 remains STOPPED3/inactive; delay/target-shot/inactivity policies remain separate OPEN. Runtime/allocation, device capture/foreground/notification and IME/cursor/lifecycle parity are NOT_RUN/TODO after software. Full A08 closure and combined HIGH review remain pending.
'''
status='''

## A08 exact par and service/detector input checkpoint, 2026-10-12

The [bounded checkpoint](../audits/math/report.md#a08-direct-input-and-exact-par-dialog-checkpoint-2026-10-12) covers three authorized production files. Par uses exact BigDecimal initialization/parse and checks untruncated [1,Long.MAX_VALUE] milliseconds before down-truncation. Invalid raw edits disable Apply and are independently rejected by its current-state callback without selection/dismissal; blank/Disable, presets and valid recovery remain. Service invalid stage arguments reject before all mutation; invalid monitoring retains sensitivity/capture. Detector setters retain last valid values for nonfinite sensitivity/negative lockout, preserving volatile fields and all finite/nonnegative compatibility.

Actual original-source RED53/36 failures becomes unchanged GREEN53; named compatibility31 gives84 PASS, nine native exits0, zero errors/skips. Seventeen baseline controls are first coverage/compatibility, not repair RED. Explicit SystemClock drives bounded MAX scheduling/cancellation and unchanged strict >180s inactivity; real collector300/301 classification and separate near-MAX model algebra do not add a grace deadline. The [results](../audits/math/reference/a08-direct-v1-execution-results.json) distinguish access/compile NOT_EXECUTED from behavioral RED, compiler selection from doFirst execution, and invocation-only DI bypass from DI correctness.

Only this A08 input subset is evidenced and awaits fresh combined HIGH review. A02/A07/prior A08, all six old doc prefixes, historical findings and original99/current102 remain preserved. A04 is STOPPED3/inactive, full detector class excluded. Delay/target-shots/inactivity policies and B10 apex-origin remain OPEN; final current-source reconciliation is NOT_RUN. O(1) guard/input-length decimal source cost makes no timing/allocation claim. Runtime, acoustic field/capture/foreground/notifications/IME/cursor/device lifecycle and DI correctness are NOT_RUN; crucial device parity remains TODO after software. No emulator/ADB/ARTEMIS/commit ran.
'''
ledger='''

## A08 bounded direct-input repair, 2026-10-12

The [checkpoint](audits/math/report.md#a08-direct-input-and-exact-par-dialog-checkpoint-2026-10-12) implements the fresh HIGH plan's exact-decimal par guard, service stage/monitor entry guards and detector setters only. Original source hashes matched immediately before writes. Frozen tests precede outputs; actual RED dialog20/13, service26/19 and detector7/4 becomes unchanged GREEN53. Captured enabled Apply handler independently rejects current invalid raw; initial1501/MAX precision, untruncated MAX bounds and finite/nonnegative compatibility are retained. No source-derived fixture correction or tolerance change occurred.

Named compatibility31 and boundary53 give84 PASS/nine final native exits0 with fresh archived XML. Access denial/Koin compilation were NOT_EXECUTED, not RED. [Execution results](audits/math/reference/a08-direct-v1-execution-results.json) pin exact replacements/outside bytes, diagnostics and clock authority. Conditional existing Koin compileSafety bypass is invocation-only; DI correctness NOT_RUN. All timing/DSP loops and par subtraction remain unchanged; bounded MAX software scheduling, independent strict >180s inactivity and real collector300/301/model-MAX controls do not implement a new deadline.

Six append-only doc updates preserve prefixes/history; near-zero106 PASS/HIGH7988184B and original99/current102 remain unchanged. The demonstrated A08 input subset awaits fresh combined HIGH closure; A04 STOPPED3/inactive/full-class exclusion, A06 delay/target-shot/inactivity policies, B10 apex-origin and final current-source reconciliation remain open. Runtime/allocation, empirical acoustics and physical device capture/foreground/notification/IME/cursor/lifecycle are NOT_RUN, device TODO after software. No emulator/ADB/ARTEMIS/install/reset/cache deletion/commit occurred.
'''
appendices={'docs/audits/math/report.md':report,'docs/audits/math/evidence.md':evidence,'docs/audits/math/inventory.md':inventory,
    'docs/features/shot-timer.md':feature,'docs/architecture/implementation-status.md':status,'docs/audit-remediation.md':ledger}
for item in baseline[5:]:
    path=root/item['path']; old=path.read_bytes(); assert sha(old)==item['sha256']
    addition=appendices[item['path']].encode(); path.write_bytes(old+addition)
    new(prefix+'-doc-'+Path(item['path']).name+'.diff',(''.join(difflib.unified_diff(old.decode().splitlines(True),(old+addition).decode().splitlines(True),fromfile=item['path']+' before',tofile=item['path']+' after'))).encode())
print('Execution results frozen; six prefixes preserved and chronological documentation appended.')
