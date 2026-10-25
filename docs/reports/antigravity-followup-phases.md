---
type: Playbook
title: Antigravity follow-up assignments by phase
description: Assigns pending emulator validation and evidence collection while keeping production implementation in Codex.
tags: [validation, emulator, handoff]
sources:
  - resource: ../../AGENTS.md
  - resource: ../agent-workflows.md
  - resource: agent-delivery-phases.md
  - resource: antigravity-validation-plan.md
  - resource: shot-timer-permission-plan.md
status: draft
---

# Antigravity follow-up assignments by phase

## Copy-paste assignment

```text
Follow docs/antigravity-followup-phases.md with the exact build/checkpoint supplied
by Codex. Read AGENTS.md, docs/agent-workflows.md and the phased ownership plan.
Keep application sources, resources, Gradle and schemas read-only. Write reports,
proposed corrections and raw evidence outside the checkout. Do not rebuild shared
outputs or run instrumentation while Codex edits/builds the same checkout.
Use HIGH planning/review and MEDIUM execution if available; record actual controls.
Reuse explicit dedicated-emulator/action grants already supplied. Do not assume
an old APK contains the new microphone fix. Start with AG-1 below, then assigned
AG-2 cases. Return exact pending coverage, evidence and defects for Codex to fix.
Do not repeat completed cases solely to increase totals. No commits, ARTEMIS,
storage clear, uninstall, automatic uploads or claims of native-human review.
```

This is a future assignment, not a new test result. It supplements the
[original evidence rules](antigravity-validation-plan.md) and follows the
[phased ownership plan](agent-delivery-phases.md). Codex supplies implementation
and automated test code. Antigravity owns matched emulator observations and
external evidence; it does not apply production fixes during this assignment.

## Intake before every batch

Record exact source checkpoint/build/APK linkage, installed APK/split hashes,
serial/model/API, locale/IME/font/window and permission state. Preserve the old
qualified packet unchanged; create a new evidence directory and uniquely named
archive. Retained evidence keeps its original execution timestamps and source
applicability. Unknown APK/source linkage means qualified observations, not current
source validation. Version name alone is insufficient.

Use one controller per device. Reserve instrumentation/build windows with Codex;
tests must consume the pinned source rather than whatever code happens to be
present after a later edit. Reuse existing authorized actions without asking
again; absent prerequisites stay BLOCKED/NOT_RUN. Do not reset private user data.

## AG-1: validate the microphone repair first

Use the new [permission repair checkpoint](shot-timer-permission-plan.md), not the
older general-validation APK. On available supported APIs, split these into
individual rows with actual initial permission state:

1. Microphone granted, notifications granted: Start once, then stop normally.
2. Microphone granted, notification-only denial or cancellation: Start is not
   blocked and no microphone-denial message appears. Repeat Start without a
   repeated notification prompt for the retained route state.
3. Initial microphone denial: no recording. On retry when rationale is indicated,
   verify Continue requests access and Cancel/back starts nothing.
4. Explicit denial with no prompt available: dismissible Settings recovery; no
   automatic Settings launch and no recording.
5. Open Settings, return with microphone still denied: no capture/request replay.
   Repeat with access granted: a fresh explicit action is required.
6. Sensitivity requests microphone only and does not start a drill. Cancel and
   return/rotation do not replay a pending recording or sensitivity action.
7. Rapid taps, recreation during a request, background/return and screen lock:
   record actual outcomes. A restored permission-history hint is not a restored
   command to record.
8. Start/stop and route departure: observe indicators/notification and available
   own-app lifecycle evidence. A UI label alone does not prove microphone cleanup.

Delayed binding, revocation during dispatch, and forced platform errors need a
supported reproducible seam. Ask Codex for a bounded harness if unavailable;
do not manufacture faults by editing production or mark them passed from host
tests. Keep real OS-dialog results separate from Robolectric results. No loud
audio, gunfire benchmark or physical acoustic claim is required.

## AG-2: remaining interaction and lifecycle coverage

Execute assigned gaps in useful batches, preserving each case's scope:

| Batch | Required observations |
| :--- | :--- |
| Saved-data regression | Disposable profile/settings save, restart, process-death/re-entry, selection, delete and supported retry. Visible state and durable DB evidence are separate. |
| Async publication | Rapid input changes and navigation across calculations/WEZ/truing/crop ownership; latest supported result wins. No kernel harness is assumed necessary. |
| Genuine gestures | At least two simultaneous pointers for pinch; pan/zoom limits/reset, target calibration handles and reticle interaction. Single-finger swipe is not pinch. |
| RTL | Actual Hebrew/Arabic/Persian app text and direction; asymmetric target fixtures, LEFT/RIGHT/CW/CCW physical meaning, mixed units/signs/digits. Do not infer Canvas geometry from an empty target screen. |
| Accessibility | Labels, focus traversal, announcements/errors, spoken output where capturable, and font/window/IME layouts. Visual focus alone proves only visual focus. |
| Numeric editing | Cursor/selection/paste, empty/minus/trailing decimal, supported comma/RTL input, external reset and unit changes; observe field-specific acceptance. |
| Camera and files | FileProvider URI permission, external camera/PhotoPicker return, cancel/background/crop failure, EXIF and owned-cache behavior with nonpersonal fixtures. |
| Scanner availability | First-use versus prepared offline behavior, without assuming Play services downloads already exist. |
| Configurations | Available older supported API, modern API, phone/tablet/landscape/window sizes. Explicitly list untested combinations. |

Without device sqlite3, durable inspection needs a supported consistent snapshot
or Codex-supplied test/debug harness. Never copy only a live main DB and call it
consistent, or equate a save/delete screenshot with proven disk cleanup.

Discover actual multipointer tools; use Codex-supplied instrumentation if needed.
Do not claim physical hardware is always required for emulator pinch testing.
Missing tools or timing seams remain explicit limitations, not universal
impossibility statements. No unsupported optical/rangefinder claim is introduced.

## AG-3: retest implementation batches from later phases

After Codex supplies a new pinned build, test only changed or previously uncovered
unit consumers, numeric editors, localized dialogs/exports, deep-link delivery,
DA recovery, draft/navigation behavior or selected optional features. Compare
against the supplied contract and original payload/value-unit policy. Propose
linguistic fixes outside the checkout and label them PROVISIONAL_AI.

Codex owns migration correctness, numerical references, domain boundaries and
performance interpretation. You may execute a supplied emulator performance or
protocol-fixture procedure with controlled inputs; state that it is emulator or
fixture evidence. Physical hardware/empirical accuracy stays outside this assignment.

## Commands and reporting discipline

Use the original plan's valid helper recipes and actual inspected selectors.
Use explicit serial for ADB/device helpers and no guessed coordinates. Ordinary
re-entry must not use am start -S, which force-stops the app. PowerShell helpers
run directly with &. Inspect named run_test.ps1 -Plan before execution; the runner
has no -Device argument and instrumentation can install/update packages. Verify
the actual authorized target and reserve its build/install window.

Every case records ID, source/APK, configuration, actual start/end UTC, steps,
expected, actual, PASS/FAIL/BLOCKED/NOT_RUN, classification and pinned evidence.
Keep host suites, connected test classes, individual test methods and manual
observations in separate totals. Preserve JUnit XML per named run before another
run overwrites it. Do not invent fractional timer precision from whole-second UI.

Deliver baseline/capabilities, case ledger, findings, coverage summary and raw
manifest with hashes/byte lengths, plus a pinned archive. Keep command/native
exits and timestamp/encoding provenance. Verify the archive and manifest, preserve
originals and redact shared copies without overwriting raw evidence. No uploads.
Avoid absolute claims such as zero DB pollution, all translations approved,
all accessibility passed, or actual hardware timing certified from limited cases.

Return FAIL cases for Codex repair with exact repro and expected/actual evidence.
Retest affected cases only after the repaired matching build arrives. A qualified
batch can close with named limitations; optional integrations and unavailable
hardware are not silently converted into mandatory implementation work.

## Capture-error build follow-up, 2026-10-20

Use the [new capture-error checkpoint and focused runbook](shot-timer-capture-error-repair.md#focused-antigravity-follow-up)
for this implementation. Its source/APK pins supersede older APKs only for new
validation; older packets retain their original applicability. Preserve active
recording across Home and in-app navigation, and verify cleanup after explicit
Stop. Forced startup/read failures require a reproducible supported mechanism;
without it record NOT_RUN/BLOCKED rather than importing host PASS. The report
also records the unchanged detector failures; no acoustic accuracy certification
is implied by the new message/cleanup tests.


## Detector continuity build follow-up, 2026-10-20

The [detector continuity checkpoint](shot-detector-continuity-repair.md) supplies
a newer APK and six-file source manifest. Use its exact hash for current ordinary
recording/Stop, background/navigation continuity and retry observations; earlier
packets retain their historical applicability. Ten prior software detector
failures are now host-verified fixed. Do not interpret host stream metadata or
synthetic PCM as proof of hardware frame-loss recovery or acoustic accuracy.


## Favorites weight build follow-up, 2026-10-20

Use the exact [weight-editor APK checkpoint](favorites-bullet-weight-units.md)
for current validation. Check independent Settings grains/grams changes, Favorites
input/clear/trailing decimal, preset/reset and unchanged save/reopen behavior.
Existing canonical grains and other unit dimensions remain unchanged. No
production edits or shared rebuilds are part of this observation assignment;
keep captures and case ledgers external. Distinguish UI state from durable DB
inspection and list unsupported device cases explicitly.
