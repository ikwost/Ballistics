---
type: Implementation Plan
title: Shot Timer microphone permission recovery
description: Defines a bounded permission-flow repair, regression cases, ownership and verification limits.
tags: [timer, permissions, android, implementation]
sources:
  - resource: ../../AGENTS.md
  - resource: ../agent-workflows.md
  - resource: ../features/shot-timer.md
  - resource: ../architecture/implementation-status.md
  - resource: ../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/ShotTimerScreen.kt
  - resource: https://developer.android.com/training/permissions/requesting
  - resource: https://developer.android.com/develop/ui/compose/notifications/notification-permission
status: stable
---

# Shot Timer microphone permission recovery

## Objective and scope

Repair APP-10's permission UX for both Start and Sensitivity. The current callback
reads microphone permission only from a potentially notification-only result map.
It can consequently refuse a permitted start and display an incorrect denial.
Add a rationale and a user-invoked system Settings recovery path, recheck actual
permission state after Settings, and report synchronous launch failures accurately.

This assignment authorizes implementation and focused tests. It does not change
DSP, timing, saved-session payloads, schemas, recording algorithms, manual-only
fallback, notification content or audio-focus policy. Those remain separate work.
No commit, ARTEMIS, storage clear or reset. Preserve all pre-existing edits.

## Ownership and effort

1. HIGH planning: inspect actual route, service boundary and permission contracts.
2. Parent owns this plan and handoffs. Preserve baseline diffs and exact owned
   files outside the checkout before changes; never reset the dirty tree.
3. MEDIUM localization specialist is the sole resource writer. Add the five keys
   below to every discovered locale, preserving existing bytes outside additions
   and alias equality. Report AI translations as provisional, not native approved.
4. MEDIUM implementation agent is then sole Kotlin/test writer. Read Shot Timer,
   design-system and MVI skills plus shared workflow. Extract a small route-local
   permission coordinator if useful; do not grow the ViewModel or add persistence.
5. HIGH reviewer checks the final behavior, source diff and actual test evidence.
6. Parent owns final documentation integration and source-scan publication.

One writer at a time; independent reviewers may read concurrently. Stop a single
failed hypothesis after three attempts and retain diagnostics. Do not repair
unrelated baseline failures to obtain a passing gate.

## Required user flow

| Situation | Required behavior |
| :--- | :--- |
| Microphone already granted | Permit the requested action; notification denial is not microphone denial. |
| Initial microphone request | Request from an explicit Start/Sensitivity action; never infer permanent denial merely from rationale=false before the first request. |
| Rationale indicated | Explain microphone use in a dismissible dialog with Continue and Cancel. Cancel starts nothing. |
| Microphone denied | Show accurate microphone feedback; do not start the timer or monitoring. |
| Denied with no further prompt available | Offer a dismissible explanation and explicit Open settings action; do not launch Settings automatically. |
| Result map omits microphone | Re-read checkSelfPermission; do not treat omission as denial. |
| Notification denied/omitted | Never block a microphone-authorized action or repeatedly solicit notifications on every Start. |
| Return from system Settings | Refresh permission state and clear stale request intent. Require an explicit new action; do not automatically record or restart the timer. |
| Rapid repeated taps or overlapping intents | At most one active permission request; dispatch only the current intended purpose once. |
| Delayed service binding | Recheck microphone before consuming a pending Start. Denied/disposed work cannot start capture later. |
| Foreground-service/start dispatch exception | Clear pending work and show the start-failure message; never mislabel a non-permission failure as microphone denial. |
| Settings launch unavailable | Remain usable, retain denied state and show permission feedback; no crash. |

Use actual permission state as authority after each result. Request tracking is a
local UI hint rather than an assertion that Android exposes a definitive permanent
denial flag. Cancelled/empty results must not create a Settings trap. Recovery must
also work after recreation without requiring a new database preference.

Android requires the microphone grant for microphone foreground services.
POST_NOTIFICATIONS is separate and is not a prerequisite for launching a foreground
service. Preserve the required service notification regardless of its drawer visibility.
Keep pending intent scoped to the route and consume it before dispatch; no repeated
side effects on recomposition or lifecycle resume.

## Resource handoff

All strings belong to core/common. No formatting arguments are needed.

| New key | English source copy |
| :--- | :--- |
| `shot_timer_permission_title` | Microphone access |
| `shot_timer_permission_rationale` | Shot Timer uses the microphone to detect shots and test sensitivity. Allow access to continue. |
| `shot_timer_permission_settings` | Microphone access is blocked. Enable microphone permission for BallisticSpec in system Settings, then try again. |
| `shot_timer_permission_open_settings` | Open settings |
| `shot_timer_recording_start_failed` | Could not start microphone recording. Try again. |

Reuse btn_continue, btn_cancel and shot_timer_permission_mic_required. Reuse
Material3/shared dialog components and semantic buttons. Preserve brand spelling,
XML escaping and he/iw, id/in, no/nb, fil/tl alias equality. Rediscover resource
counts; historical 75 files/761 keys are not constants for new parity checks.

## Regression and acceptance matrix

Reproduce the notification-only regression before the repair using the production
permission boundary, not a duplicate implementation in the test. Cover:

- Microphone already granted with notification allowed, denied, or omitted.
- Microphone grant, ordinary denial, repeated denial, empty/cancelled callback,
  rationale cancel/continue and Settings recovery without automatic capture.
- Start versus Sensitivity purpose, rapid taps, callback delivered once,
  recomposition/recreation and route disposal while a request is pending.
- Pending binder start with permission revoked, and synchronous service-start
  failure with no stale pending dispatch.
- Dialog text/buttons and Settings intent package URI, using Robolectric/Compose
  tests or explicit fakes at the Android boundary as appropriate.

Prefer observable actions/state and real production callbacks over source-text
assertions. Unit tests cannot establish system permission dialogs, foreground-service
behavior or real hardware cleanup. Report device cases separately as NOT_RUN if
no matched run occurs. Do not claim full APP-10 closure from software checks.

Inspect named test routes with run_test.ps1 -Plan, then run only actual selected
classes. Target the new permission regression class and existing ShotTimerViewModelTest
as relevant; resource gates are verify_strings.ps1, AllLanguagesStringParityTest
and applicable resource compilation. Invoke PowerShell scripts directly with &.
Do not add Gradle dependencies unless the actual test harness requires them.

If a dedicated authorized emulator is available, verify first denial, grant,
notification-only denial, rationale cancellation, repeated denial, Settings return,
Start/Sensitivity separation and permission revocation. Use explicit serial and
fresh inspected selectors; never clear app storage, guess coordinates or silently
grant real-device permissions. No loud audio or live-fire test is required here.

## Evidence and completion

Store closed command output, native exits and fresh named JUnit XML outside the
checkout with source hashes and timestamps. Distinguish retained runs and new runs.
Report targeted regression counts, resource parity, compilation, documentation and
device results independently. Structural parity is not native linguistic approval.

Update the Shot Timer contract and APP-10 register to describe implemented behavior
and remaining limits, without overwriting historical audit evidence. Generate OKF
indexes and run verify_docs.ps1. Existing frozen audit pins remain historical when
their source changes; do not rewrite their authority to look current.

After every intended repository write and final review, regenerate the current
source-scan pair and run its check-current gate LAST. New or changed paths may
require explicit review classification; do not silently retain obsolete whole-file
pins. Stop repository writes after publication. Final handoff links this plan,
summarizes behavior and tests, and lists genuine remaining limitations.

## Implementation checkpoint, 2026-10-19

HIGH planning/review and separate MEDIUM implementation completed the bounded
repair. The actual production route first reproduced the notification-only bug
(one test, one assertion failure: expected StartTimer, received no action).
The final named helper runs passed with zero failures/errors:

| Class | Tests | Scope |
| :--- | ---: | :--- |
| `ShotTimerPermissionRouteTest` | 26 | Actual Compose route with fake Android result registry/context and mocked ViewModel/controller; callbacks, dialogs, Settings intent, restoration, binding and error feedback. |
| `ShotTimerPermissionCoordinatorTest` | 20 | Purpose ownership, authoritative grant decisions, request hints and once-only consumption. |
| `ShotTimerViewModelTest` | 14 | Existing compatibility suite; unchanged ViewModel, run before the final route-only binding refinements. |
| `AllLanguagesStringParityTest` | 4 | Structural resource parity. |

The [route tests](../../app/src/test/java/com/eli/ballisticspec/ui/shottimer/ShotTimerPermissionRouteTest.kt)
and [coordinator tests](../../app/src/test/java/com/eli/ballisticspec/ui/shottimer/ShotTimerPermissionCoordinatorTest.kt)
are host tests, not on-device permission or foreground-service evidence.
All selected runs returned exit 0. The strings script passed for 75 discovered
files and 766 keys; five additions per file preserve all pre-existing bytes and
four alias pairs. App test compilation consumed the merged resources. New
translations remain provisional AI text with native linguistic approval NOT_RUN.

Final behavior deliberately restores only permission-history hints, never an
in-flight action or an open sensitivity capture dialog. A fresh explicit action
recovers after recreation. Deferred starts create no foreground-service side
effect before a valid service connection, and failed bindings report failure on
an explicit Start rather than silently waiting forever.

Closed runner output, fresh JUnit XML, native exits, exact source hashes and the
RED/GREEN ledger are retained outside the checkout in system-temp directory
`BallisticSpec-mic-permission-7ddbb8d61c3b4efbbcb893983f108831`.
The ledger distinguishes the first cache-lock infrastructure failure and an
initial test-selector setup failure from the genuine behavioral RED. One early
setup run used direct named Gradle; the genuine RED and final runs used the
required helper. Helper excerpts are not full Gradle transcripts. Cache access
used the existing user Gradle directory with approval; no build configuration,
dependency, ViewModel, capture, service, persistence or timing code was changed.

Real Android permission dialogs, Settings return on a device, foreground-service
lifetime and hardware recording remain NOT_RUN for this change. Manual-only
fallback, audio focus and complete asynchronous capture-error feedback remain
separate APP-10 work. Existing frozen math/source review pins are historical
after these source/resource changes; this checkpoint does not renew their
whole-file or scientific approval.
