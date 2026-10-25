---
type: Audit Report
title: Bounded application DI runtime graph checkpoint
description: Records a fresh named runtime graph test and preserves its bounded source and execution evidence.
tags: [audit, dependency-injection, runtime, checkpoint]
sources:
  - resource: ../../../../../app/src/test/java/com/eli/ballisticspec/di/AppModuleRuntimeGraphTest.kt
  - resource: ../../../../../app/src/main/java/com/eli/ballisticspec/BallisticSpecApplication.kt
  - resource: ../../../../../core/data/src/main/java/com/eli/ballisticspec/data/di/DataModule.kt
  - resource: attempt2-execution.json
  - resource: attempt2-native.xml
  - resource: archive-verification-final.json
  - resource: parent-review-provenance.json
  - resource: ../sniper-modal-incline-v1/next-di-plan-correction.json
status: stable
---

# Bounded application DI runtime graph checkpoint

The normal named app runner passed one fresh runtime graph test: runner exit 0,
one test, zero failures/errors/skips, suite timestamp 2026-10-18T06:55:59.764Z.
The exact method is
`application_graph_resolves_roots_with_real_owner_saved_state_and_binding_lifetimes`.
[Execution](attempt2-execution.json), [native XML](attempt2-native.xml), and
[archive verification](archive-verification-final.json) retain the result and pins.
XML SHA256 is E0DA4D4DB9C0547001F34E64E5CCA0E01BC19B742ACA69DF7A8A33CEF1E7F54D.

The sole new test uses real TestAiApplication startup/global Koin and resolves all
11 startup ViewModel roots through real ComponentActivity stores, default creation
extras, resolveViewModel and the Koin root scope. Each owner/key retains identity;
ShotTimer uses distinct instances for another key and another owner. Actual Intent
JSON restores sensitivity 0.37/0.61 into direct config/configFlow assertions, with
no immediate UiState assumption and no monitoring action. Real unqualified IO,
named IO/Default and singleton ApplicationScope bindings are checked, including
an active Job and IO interceptor. Three Sniper use-case factories yield distinct
instances and have Default constructor dispatchers, inspected through their
defaultDispatcher field without executing calculations.

Cleanup destroys owners, cancels the application scope and stops Koin after the
assertions. Asynchronous application warmup remains intact and cannot be explicitly
joined; the shared database is not manually closed. No replacement graph, override,
manual ViewModel construction, init script or DI compile-safety bypass was used.
The command was `& ./scripts/agent/run_test.ps1 -Module :app -Class com.eli.ballisticspec.di.AppModuleRuntimeGraphTest -q`.

Attempt1 exited 1 at the sandbox C:\.gradle wrapper lock and produced no native XML
or executed tests. A pending child escalation launch request was interrupted before
launch; the parent then obtained approval and executed attempt2 successfully.
That interrupted request does not mean the overall task was cancelled. Both
executed attempts retain source ZIPs and exact exposed runner stdout/stderr;
the normal harness does not expose full Gradle streams. The
[parent review provenance](parent-review-provenance.json) is a retained summary;
original mailbox bytes and exact messages are UNAVAILABLE. The original
[self-review](self-review.json) remains a historical pre-run record whose NOT_RUN
statement is superseded by the fresh result here.

This establishes bounded graph resolution, binding and lifetime behavior. It does
not establish all ViewModel behavior, module dependency edges, numerical accuracy,
performance, device behavior or physical calibration. No application production
source, resources, build configuration, schemas or existing tests changed in this
phase. The only software addition is AppModuleRuntimeGraphTest.kt, SHA256
AD44B6E345F18185761D3BF05C8C86C0FF37E42B4C9A0615C9CE152AB754E7D8.

The original baseline/post/preservation artifacts remain byte-exact. The final
[preservation comparison](preservation-final.json) permits only the generated
reference discovery index among 11,729 inherited regular files; own-leaf artifacts
and the sole new test were explicit baseline exclusions. Documentation, OKF and
index gate native exits and closed streams are in `gates-complete.json`.
The earlier gate capture failure is retained in gates-final.json: its open capture
stream inside the documentation tree blocked the verifier's file read. The repeat
captures use temporary streams outside that tree and copy them only after closing.
The first OKF run also reported missing links to the not-yet-created final gate
and preservation records. Those records and corrected report references precede
the repeat gates; all initial failures remain archived.
Helper regression and string gates are NOT_RUN because helpers/resources did not
change; the prior 577 helper PASS is historical, not a new run. No native tests
were rerun for this documentation freeze.

Continue with the [regression-first cancellation plan](../sniper-modal-incline-v1/next-cancellation-plan.json),
then the [remaining queue](../nondevice-review-checkpoint-v2/remaining-task-handoffs.md).
The queue's older trimmed-name modal expectation was superseded by the completed
modal packet; do not repeat it. Countdown elapsed/background/pause-fraction and
partial-save retry versus rollback choices remain unanswered. Physical work is
DEFERRED; current source publication is STALE and must be LAST after all remaining
software writes. A04/W11/W20 STOPPED3 boundaries remain unchanged. The older modal
packet remains frozen, with its 14 modal plus six incline cases complete.
