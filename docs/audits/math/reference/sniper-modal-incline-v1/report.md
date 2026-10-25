---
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
read-only implicit-wait suppression scope. Fields retain stable identities,
full editable text, focus state and finite positive geometry across one serviced
frame. Title/button checks compare identities and bounds across that frame,
with literal labels present and controls displayed. The ViewModel scheduler remains at virtual time zero,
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
