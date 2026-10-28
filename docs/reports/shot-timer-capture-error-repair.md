---
type: Implementation Report
title: Shot timer capture error repair
description: Records owned microphone failure cleanup, localized feedback, software evidence and remaining device coverage.
tags: [timer, audio, lifecycle, validation]
sources:
  - resource: ../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/audio/AudioCaptureManager.kt
  - resource: ../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/service/ShotTimerService.kt
  - resource: ../../core/ui/src/main/java/com/eli/ballisticspec/core/ui/AppSnackbar.kt
status: stable
---

# Shot timer capture error repair

## Implemented behavior, 2026-10-20

Microphone startup failure aborts stage creation before the buzzer and returns an
actionable state (Idle on an initial start, or the retained finished result).
Unexpected read failure or recording interruption stops
the current stage, retains its existing stopped-result and draft rules, and
shows a localized consumable message through the existing AppSnackbarManager.
Retry requires an explicit user action. Sensitivity failure preserves an existing
finished result. Platform exception strings are not shown to users.

Each capture owns its recorder, worker, executor and failure callback. Cleanup
releases the recorder even when stop fails. Parent cancellation before the worker
starts also releases resources. Detached workers cannot submit data or failures
to a replacement capture. Service owner tokens reject queued callbacks after
Stop, Reset, Destroy or replacement. A delayed foreground-service start request
is acknowledged and then demoted when no active stage remains.

Active recording continues across Home/background and in-app navigation; route
unbinding does not stop the service. Explicit Stop or capture failure releases
capture, wake lock and foreground notification. Existing format/source/rate
fallback, sample conversion, timing math and detector algorithms remain unchanged.
This repair does not implement manual mode or an audio-focus policy.

The interruption key is added to all 75 discovered locale catalogs (767 keys).
All prior resource bytes are unchanged outside that insertion. Translations are
provisional AI copy; native linguistic review is NOT_RUN.

## Verification and qualifications

The final passing selection contains 160 tests across 14 named suites, with zero
failures, errors or skips. It includes AudioCaptureFailureTest (13) and
ShotTimerCaptureFailureTest (11), permission route (26), coordinator (20),
ViewModel (14), resource parity (4), UI messages (12), service input (26),
configuration (9), draft statistics (5), publication (2), ownership (12), save
snapshot (2), and Room integration (4). Each native exit is 0.

The separate ShotDetectorTest run FAILS: 33 tests, 10 failures, 23 passes, native
exit 1. Detector source and test diff sections exactly match the archived
pretask baseline. These timing/gating/chunk-boundary failures are outside this
repair and remain unresolved; no detector assertion or algorithm was changed.
Across all final suites this is 193 tests, 183 passes and 10 failures.

Initial behavioral RED evidence is retained: manager 7 tests with 5 failures and
2 controls, service 3 tests with 3 failures. An earlier service GREEN of 10 is
superseded by the final 11 and is not counted twice. A cache-access-blocked launch
and an initial missing-import compilation failure are setup outcomes, not RED.
Mocks of successful capture in five existing fixtures now explicitly return true
for the Boolean startup result; their existing assertions remain intact.

Coverage includes PCM16 conversion, parent cancellation before worker start,
callback handoff, stale reads/data, queued callbacks, explicit retry, consumed
feedback, rebind, late foreground demotion and retained shot/draft payloads.
The in-read replacement tests use deterministic reentrant scheduling, not parallel
native audio stress. Robolectric and mocked AudioRecord do not establish live
Android microphone, acoustic accuracy or hardware scheduling behavior.

verify_strings.ps1 and AllLanguagesStringParityTest PASS. Debug assembly PASS
(exit 0); no instrumentation or device run occurred. APK:
`app/build/outputs/apk/debug/app-debug.apk`, 33,420,799 bytes, SHA256
`750575731e7d5a0255739eb69fb7b817769f82b61fb3644067f8092bd365b6a0`.

Evidence is external at
`C:\Users\ikwos\AppData\Local\Temp\capture-errors-20261020`.
The final source manifest freezes 85 owned paths; the test ledger pins XML hashes,
counts and exits. Resource and detector baseline audits and APK pins are retained.
The parent independently verified all final source/XML/APK pins and counts.
HIGH planning and provisional source review preceded fresh MEDIUM execution.
Reopening or spawning a separate final HIGH reviewer was blocked by the thread
limit; the parent completed final source/evidence review without claiming a
separate final approval. No reset, commit or ARTEMIS occurred.

## Historical device-validation scope

The original follow-up criteria covered matched-build Start/Stop, Sensitivity,
Home/navigation continuity, return/rebind and observed AppOps/foreground cleanup.
Startup and active-capture fault cases required separate evidence for feedback,
cleanup, retained results, explicit retry and absence of stale failure replay.
Permission revocation alone did not establish a particular AudioRecord error;
visible screen state did not establish hardware cleanup.

These criteria are retained as the checkpoint's evidence boundary, not an active
assignment. The [completion record](remaining-implementation-execution.md) records
later phase closure. Broader API, real-audio and fault-injection qualifications
retain their historical scopes.

## Later detector checkpoint, 2026-10-20

The ten unchanged detector failures reported in this historical capture-error
selection were subsequently repaired under the [explicit continuity contract](shot-detector-continuity-repair.md).
Its newer build replaces the APK above for current validation. The earlier
193-test selection and its recorded failures remain exact historical evidence;
they are not rewritten as passing runs.
