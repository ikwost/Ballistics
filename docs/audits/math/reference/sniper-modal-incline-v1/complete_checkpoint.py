"""Record bounded Sniper results without rewriting earlier attempt evidence."""
import datetime
import hashlib
import json
import pathlib
import subprocess

root = pathlib.Path.cwd()
leaf = pathlib.Path(__file__).resolve().parent


def pin(path):
    data = path.read_bytes()
    return dict(path=path.relative_to(root).as_posix(), bytes=len(data),
                sha256=hashlib.sha256(data).hexdigest().upper())


def save(name, value):
    (leaf / name).write_text(json.dumps(value, indent=2) + '\n', encoding='utf-8')


results = {}
for name, count in [('incline-attempt1', 6), ('field-preflight-attempt3', 1), ('modal-full-attempt2', 14)]:
    row = json.loads((leaf / (name + '-execution.json')).read_text(encoding='utf-8'))
    assert row['outcome'] == 'PASS' and row['runner_exit'] == 0 and row['source_pins_unchanged']
    assert row['xml']['fresh'] and row['xml']['tests'] == count
    assert not any(row['xml'][x] for x in ['failures', 'errors', 'skipped'])
    results[name] = dict(execution=pin(leaf / (name + '-execution.json')), xml=row['xml']['pin'],
                         tests=count, runner_exit=0, outcome='PASS')
save('current-results.json', dict(recorded_utc=datetime.datetime.now(datetime.timezone.utc).isoformat(),
    unique_new_cases=20, preflight_is_repeat_not_additional_coverage=True, results=results,
    production_repair='NONE', scientific_accuracy='NOT_ASSESSED', device='NOT_RUN'))

(leaf / 'report.md').write_text('''---
type: Audit Report
title: Sniper HUD modal and direct incline presentation coverage
description: Records twenty passing new software cases, bounded public Compose owner servicing, and retained failed harness attempts.
tags: [audit, testing, sniper]
sources:
  - resource: current-results.json
  - resource: modal-full-attempt2-execution.json
  - resource: incline-attempt1-execution.json
  - resource: ../source-context-resolution-v1/ROOT_NEXT_UI_PLAN_CORRECTION.txt
  - resource: ../../../../../app/src/test/java/com/eli/ballisticspec/ui/sniper/SniperRangeCardModalCoverageTest.kt
  - resource: ../../../../../app/src/test/java/com/eli/ballisticspec/ui/sniper/SniperRangeCardInclinePresentationTest.kt
status: draft
---

# Sniper HUD modal and direct incline presentation coverage

The final named modal class passes all 14 cases with native runner exit 0,
fresh XML, no failures/errors/skips and unchanged pre/post source pins. The
separate direct incline presentation class passes all six cases under the same
evidence checks. The single successful field preflight repeats a final modal
case and adds no unique coverage. These are 20 new passing software cases.

The real HUD and real ViewModel exercise Cancel; six rejected distance values
(NaN, positive/negative infinity, positive/negative zero and -1); three rejected
inclines (NaN and positive/negative infinity); correction to 400 meters/0 degrees;
malformed distance/incline fallback to 500 meters/0 degrees; raw whitespace in
the name; 500 yards converted to 457.2 meters within 5e-5; and valid/NaN-recovery
landscape cases. Rejection retains the dialog and complete field text, emits no
Add action and preserves the full observable ViewModel state. Recovery checks
one intercepted actual Add action before forwarding, one stored card, actual
rendered name/range and dismissal. The earlier prospective plan's trimmed-name
expectation was corrected before these tests: the raw name stays unchanged.

The six direct public-prop incline cases characterize current display behavior:
NaN becomes a 0-degree badge, infinities become integer extrema, finite zero has
no badge, and positive/negative 12.75 truncate to positive/negative 12 degrees.
These malformed direct props do not bypass the ordinary ingress validation in
the modal tests. No scientific accuracy claim follows from presentation checks.

## Harness history and synchronization

Every attempt remains in this leaf. Initial smoke failed first at implicit
idling, then at absent dialog nodes. The third smoke runtime passed after
bounded paired Compose/Android frame servicing. Its initial capture recovery
does not reconstruct the missing numeric runner exit from the first failed
runtime; that exit remains explicitly unrecorded. The earlier sandbox rejection
ran no tests.

The first full class executed 14 cases, passing smoke and failing 13 at an
overstrict passive pending-work guard after field editing. The second field
hypothesis removed that guard but timed out at ordinary synchronization. The
third and final field hypothesis services actual public Compose owners and
passes both the representative preflight and the full 14-case class. No fourth
field workaround was attempted. Earlier failures are harness observations,
not verdicts about validation that had not yet executed.

The final fixture captures the actual HUD LocalView and traverses public trees
of showing dialogs with fixed inventory limits. Each mutation receives exactly
60 paired Compose frames/Android main-looper steps with public snapshot
notifications, zero-time auxiliary coroutine drains and public test-owner
measure/layout servicing. Actual attached owners must have no pending layout
work before ordinary synchronization. Text/action mutations occur outside the
read-only implicit-wait suppression scope. Fields and title/buttons retain
stable identities, full text, focus state and finite positive geometry across
one serviced frame. The ViewModel scheduler remains at virtual time zero,
before its initial 30ms debounce, and the solver receives zero calls. This
bounded timing arrangement does not imply that a null profile disables solving.

The old presentation test and its twelve historically blocked standalone
modal methods remain unchanged and were not rerun or retroactively passed.
Existing protected A04/W11/W20 dispositions are unchanged. Production Kotlin,
resources, Gradle and schemas receive no edits in this task. The two new test
files and this evidence packet are the feature changes. Native execution uses
the existing named-test runner; full Gradle streams are unavailable through
that runner, so closed runner streams, XML and extracted system text are kept.

## Remaining work

The next task is the real dependency injection graph, following `next-di-plan.json`
and its correction. Calculation cancellation, countdown characterization/policy,
partial-save policy, legacy velocity overflow, fresh-owner Hit Factor restore,
B13 documentation, educational copy and final reconciliation remain pending.
Countdown and partial-save policy questions have no recorded answer. Final
source-scan publication stays last after all software writes. Physical checks
remain deferred. No commit, installation, ARTEMIS, emulator or ADB action ran.
''', encoding='utf-8')

old = json.loads((leaf / 'restart-handoff.json').read_text(encoding='utf-8'))
old.update(status='TEST_EXECUTION_COMPLETE_CHECKPOINT_VALIDATION_PENDING',
    current_source=pin(root / 'app/src/test/java/com/eli/ballisticspec/ui/sniper/SniperRangeCardModalCoverageTest.kt'),
    current_failures=[],
    retained_failure_history='All earlier failures remain archived; final third field hypothesis passed preflight1 and full14.',
    immediate_next='Complete documentation/preservation review for this packet, then real DI runtime graph per next-di-plan.json and correction.',
    stop_boundaries='Third smoke and third field hypotheses passed; no fourth workaround. Preserve unrelated W11/A04/W20 dispositions.',
    ownership='Parent owns checkpoint; no child writer active.',
    independent_review='Final modal source independently reviewed PASS; final runtime archive review pending.',
    final_source_scan='STALE; publication last after remaining software writes')
old['completed'].append('Final field preflight1 and complete actual-HUD modal14 freshPASS runner0, final source19E08D5F; 20 unique new passing cases including six incline.')
save('restart-handoff.json', old)

baseline = json.loads((leaf / 'baseline.json').read_text(encoding='utf-8'))
changed, missing = [], []
for row in baseline['records']:
    path = root / row['path']
    if not path.is_file():
        missing.append(row['path'])
    elif pin(path) != row:
        changed.append(dict(before=row, after=pin(path)))
head = subprocess.run(['git', 'rev-parse', 'HEAD'], capture_output=True, check=True).stdout
stage = subprocess.run(['git', 'diff', '--cached', '--binary', '--no-ext-diff'], capture_output=True, check=True).stdout
assert not missing and not changed, (missing, changed)
assert head == (leaf / 'baseline-head.txt').read_bytes()
assert stage == (leaf / 'baseline-index.diff').read_bytes()
save('pre-index-preservation.json', dict(inherited_records=len(baseline['records']), unchanged=len(baseline['records']),
    missing=missing, changed=changed, head_unchanged=True, staged_diff_unchanged=True))
print(json.dumps(dict(unique_new_cases=20, inherited_preserved=len(baseline['records']))))
