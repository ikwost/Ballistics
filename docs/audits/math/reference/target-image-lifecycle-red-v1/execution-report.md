---
type: Reference
title: Target image lifecycle structural RED execution
description: Records actual retained-activity registry restoration failures and bounded launch-occurrence observations before production redesign.
tags: [target, lifecycle, regression]
sources:
  - resource: ../../../../../app/src/test/java/com/eli/ballisticspec/ui/target/TargetImageRegistrationRestorationTest.kt
  - resource: ../../../../../app/src/test/java/com/eli/ballisticspec/ui/target/TargetImageLaunchOccurrenceTest.kt
  - resource: ../../../../../app/src/test/java/com/eli/ballisticspec/ui/target/TargetImageLifecycleFixture.kt
  - resource: oracles.json
  - resource: https://raw.githubusercontent.com/robolectric/robolectric/robolectric-4.17/shadows/framework/src/main/java/org/robolectric/android/controller/ActivityController.java
  - resource: https://developer.android.com/training/basics/intents/result
status: stable
---

# Target image lifecycle structural RED execution

Actual desktop SDK34 tests execute the current unapproved partial candidate, not
archived production. Historical source remains SOURCE_ONLY. This packet does not
approve a production redesign, mapping update, process-death policy or mathematical
correctness. The oracles were frozen before native output.

The 16 registration/restoration cases execute with 10 PASS and six production
assertion RED. Every restored-result case first verifies distinct old/new activity
and registry, the old activity's changingConfigurations=true destruction, identical
actual retained Activity ViewModelStore and actual Target VM, restored registration
keys/request codes and pending launched keys, no acquisition relaunch and exactly
one original-code raw result dispatch. The host restores the registry's public
saved Bundle before the same unconditional launcher callsite; it uses actual
ActivityController.recreate, not a Compose remount or StateRestorationTester.

The six REDs are valid pending gallery, GetContent fallback, scanner data and clip
results, granted camera permission and denied camera permission across configuration.
Gallery/fallback remain null, scanner preserves old B, permission grant launches no
camera and permission denial notifies zero times. Each failure reaches the intended
production behavior assertion after restoration controls pass. No RED oracle was
changed after seeing output. Current-copy/calibration/reset assertions following a
failed selection remain unreachable, so they are not separately certified.

The 10 PASS controls cover canceled gallery delivery, camera registration/raw
delivery, six obsolete clear/replacement cases, and ordinary screen-exit task/copy
invalidation. Camera temporary URI recovery remains POLICY_OPEN: the historical
remember-only URI was already non-saveable. Screen exit here removes the launcher
composition while retaining its activity/VM, with changingConfigurations=false; it
is separate from root/activity recreation.

The seven occurrence cases PASS as bounded observations. Four launch A and B in
the same arm/contract before any result, then deliver both raw results in either
order, including equal source URIs with distinct launch ordinals. The same registry
code contains no origin identifier. The first arriving payload consumes the current
slot and produces one completed controlled copy; the second is delivered and drops.
Forward and reverse probes use distinct declared cache outputs. This is explicitly
PROTOCOL_AMBIGUITY_OPEN, not an arbitrary-origin correctness verdict. Clear/new-B
between launch and result are separate passing obsolete controls. The public worker
VM action is a Main-affinity diagnostic, not an introduced compatibility loss or a
decision between Main marshaling and an explicit Main-entry contract.
The observed public worker action returns without exception in this desktop
runtime and writes transient_state on Thread-7 with main=false. The call-through
handle trace proves that thread observation; absence of an exception proves no
marshaling or Android device compatibility policy.

The actual SavedStateHandle instance already held by the real VM is instrumented
with mockkObject; every observed set calls the original implementation. It is not
a detached spy clone. The host traces action class names without constructing or
mutating internal actions. Real SDK TaskCompletionSource completes on a worker;
the default SDK listener executes on Main. Registry launch/delivery is asserted
Main. Controlled file/scanner/parser boundaries are qualified: ML Kit result parser
returns null so production data/clip fallback runs; no physical scanner, file I/O,
emulator, ADB or ARTEMIS is executed. The file helper's controlled real-IO coroutine
entry and actual outer completion are waited through runCurrent and bounded
completion signals; no advanceUntilIdle or sleep is used. Full UI state, persisted
transient JSON and active calibration are captured in runtime XML output.

Named -Plan checks PASS. Native registration attempt 1 stops before Gradle with
AccessDenied exit5; the escalation retry reaches compilation and fails on a new
fixture Compose rule interface mismatch. The correction affects only the new
fixture. Native registration attempt3 executes 16/10 PASS/6 RED. Adding exact-handle
call-through observation then repeats the same 16/10/6 outcome. Both occurrence
runs execute seven PASS. Fresh XML is copied only when its filesystem timestamp
is later than the invocation start; suite timestamps and invocation UTC starts
remain in the packet. Runner text contains the helper's failure excerpt or PASS
summary, not complete Gradle stdout/stderr; runtime stdout/stderr comes from the
fresh XML. No direct or unfiltered Gradle task or Koin bypass is used.
There are 23 unique cases (17 PASS, six RED), across four executed runtime suites
and 46 case executions (34 PASS, 12 RED). The pre-Gradle and compile failures
execute zero cases. The tested-versions-observed archive/pins are authoritative
for the final call-through fixture; the earlier tested-versions-final archive is
the initial runtime version before that observation was added.

Current four production pins match the parent-provided candidate: VM
3349E47A4BD839515AF05173943557969449359C46A7E6D86D7A7561EB221D4D,
domain F543C1D019D08EF388E73D9382C7BB9DE454A3765AC182A98B63FF0BDA76904E,
ownership 5A209E4542C8440021B98E121646D19B831EE641A9878709AB747E6439A9236D,
launchers E07F2555462A0F9F06072EF1B4740AF5AACF332BEEEA196F7E6A6345D0856AB6.
Tested source/config versions, baseline status/diff and preservation hashes are
archived. Old tests, production, resources, Gradle, schema, routes, ledger and
frozen packets remain read-only. The shared reference index is the sole explicitly
authorized existing-file discovery edit. The old original RED packet's shared-index
alias remains historically qualified; this packet does not recertify old packets or
old native test histories.

Documentation/OKF gates retain the inherited failures: the frozen shared-unit
freshness runner has an unclosed fence and target-async-repair-v1 has a stale index.
They are preserved; the source-scan pair remains stale/read-only. Actual gate
captures and final preservation outcomes are recorded in completion.json.
Initial 2>&1 gate views omit PowerShell information-stream Write-Host text and
are not complete diagnostics. A native Start-Process capture attempt never launches
because of duplicate Path/PATH environment keys; its empty allstreams artifacts
are invalid setup evidence. The final capture.bin files preserve the exact UTF-8
bytes of the merged PowerShell *>&1 text rendition, and capture.txt files are
strict UTF-8 derived views of those bytes. They are complete helper stream
renditions, not a claim to raw underlying Gradle process bytes. No gate source or
environment state is edited to obtain them.
