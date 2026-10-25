---
type: Reference
title: Target image binding readiness RED execution
description: Records buffered registration results, configuration-gap SDK policies, caller disposal, outer-copy cancellation and Main-entry policy regressions without production edits.
tags: [target, lifecycle, regression]
sources:
  - resource: ../../../../../app/src/test/java/com/eli/ballisticspec/ui/target/TargetImageBindingReadinessTest.kt
  - resource: ../../../../../app/src/test/java/com/eli/ballisticspec/ui/target/TargetImageBindingFixture.kt
  - resource: oracles.json
  - resource: outcomes.json
  - resource: https://developer.android.com/training/basics/intents/result
  - resource: https://raw.githubusercontent.com/robolectric/robolectric/robolectric-4.17/shadows/framework/src/main/java/org/robolectric/android/controller/ActivityController.java
status: stable
---

# Target image binding readiness RED execution

The final named desktop SDK34 execution has 29 cases: 17 PASS and 12 assertion
RED. Seven failures concern valid original buffered activity results; four are
the separately requested SDK configuration-gap policy, and one is the separately
requested asynchronous worker-to-Main public action policy. The actual current
partial candidate remains unapproved. No historical production was executed and
no production design was implemented or authorized by this packet.

The new external ComponentActivity host uses actual Robolectric 4.17
ActivityController.recreate. Its one-shot hook runs after controlled registry
public Bundle restoration and before setContent. Dispatching the original raw
request code there has no registered callback: the saved public Bundle contains
the result, and actual managed registration removes that result without another
dispatch or replay. Every buffered case passes independent presence/drain and
one-dispatch controls, distinct Activity/registry controls, old destruction with
changingConfigurations=true, identical actual Activity ViewModelStore and actual
Target VM, and ten stable managed keys/codes for two independent composed
rememberTargetImageLaunchers call sites. Root and Screen are labelled fixture
call sites, not a new full AppScreenNavigation recreation claim.

Valid gallery/fallback results remain null; valid scanner data/clip preserve B;
permission grant launches zero cameras; permission denial makes zero notices.
An additional Root buffered-gallery case also fails before its copy oracle after
ordinary Screen disposal. Selection/copy/reset/effect assertions beyond the first
failed production assertion are NOT_REACHED, not independently passing evidence.
The six obsolete clear/replacement buffered cases and canceled-result control
pass with whole UI/transient/active-calibration preservation and no effects.

SDK successes and failures use real TaskCompletionSource completed on a bounded
worker; its default listeners run on Main. Both completion after recreation and
completion in the pre-registration hook are tested. Old physical registry launch
counts remain zero; new registry success count and failure notice count are zero
against the frozen requested count of one. These are NEW_REQUESTED policy REDs,
separate from buffered-result compatibility loss and from the six earlier
post-registration lifecycle REDs. Clear/replacement/new acquisition controls and
ordinary Screen exit/reentry revocation pass. Successful SDK rebinding through a
new ready launcher is NOT_REACHED because the candidate drops those completions.

Ordinary Screen disposal preserves a Root pending request and its one actual
copy; Screen SDK work is revoked by exit/reentry. Cross-caller cases after real
recreation pass, but also apply explicit B replacement after the second
acquisition. They prove combined supersession and do not isolate cross-caller
acquisition authority. Their limited evidence must not be promoted to a stronger
claim. Same-contract origin ambiguity remains OPEN; no result-origin identifier
is fabricated and the frozen earlier occurrence probes are unchanged.

Entered outer IO copy cases pass across actual recreation. The supported
cooperative helper boundary does not complete after cancellation; the separately
qualified NonCancellable helper boundary completes but its canceled original
outer composition job cannot publish. Neither case replays or transfers that IO
job into the VM, and whole edited UI/transient/active state remains unchanged.
Valid buffered restoration starting one new-composition copy is NOT_REACHED at
the earlier selection failures. No physical file/provider or ML Kit accuracy is
claimed by constructor/parser/SDK boundary fakes.

Instrumentation wraps the exact SavedStateHandle supplied to the actual VM
constructor with mockkObject and calls the original set implementation. Actual
Main SetTargetImageUri writes SavedState before returning and passes. The worker
case observes that same handle immediately after worker join and before Main or
virtual-scheduler drain; the candidate already published A synchronously, failing
the requested asynchronous submission policy. Its trace records main=false on
the worker SavedState write. Later Main-drain assertions are NOT_REACHED. A
synchronized ownership bundle alone does not satisfy this thread policy.

## Execution provenance and fixture correction

Attempt 1 exited 5 before Gradle because the sandbox denied launching gradlew.bat;
it is infrastructure NOT_REACHED. The single escalation retry (attempt 2) executed
all 29 cases: ten PASS, five intended SDK/Main policy REDs, and fourteen fixture
failures at an unsupported launched-key-removal assertion. These fourteen are
fixture protocol failures, not production RED. Original fixture bytes, source ZIP,
fresh XML and runner capture were archived before correction. The configured
Activity Compose version is 1.13.0 and Robolectric is 4.17 in the unchanged catalog.
Cached primary AndroidX registry source shows register removes pendingResults
without removing launchedKeys; the pinned observation records its source JAR.

Only the new fixture's unsupported launched-key-removal check was removed. Real
buffer presence/drain, one-dispatch and retained-Activity controls remain. No
test assertion or frozen oracle changed; oracles.json SHA256 is
AC351692326F51528431236D029031C0A40BE0E15E2CCD5AA9F3DB93652C7FE7.
Attempt 3 executed the corrected fixture and unchanged 29 test cases. Each
archived suite timestamp is strictly later than its UTC invocation start; mtime
alone is not the freshness gate. Full repository paths are preserved in both
source ZIP archives, including the four unchanged production pins and old test
fixtures.

Runner text is a PowerShell all-stream renderer captured as UTF-8 without BOM,
not native stdout/stderr bytes. Exact XML is archived; stdout/stderr derived views
are XML InnerText extraction. Attempt-2-runtime-stdout/stderr.txt are preserved
unusable extraction diagnostics containing System.Xml.XmlElement; the separately
named attempt-2 stdout/stderr derived files contain the actual XML text. No
capture is falsely represented as byte-exact native streams.

Documentation/OKF gates, preservation findings and the final packet pin are in
completion.json and review-packet.json. Existing baseline documentation failures
are recorded without editing frozen leaves, indexes or shared captures. Device,
emulator, ADB, ARTEMIS, process death, physical I/O and DI correctness are NOT_RUN.
Public VM import/crop lease-null lifetime and already-entered saves remain baseline;
no new Screen-exit cancellation rule is introduced. Wider APP requirements and
production readiness design remain open for the separate HIGH review.
