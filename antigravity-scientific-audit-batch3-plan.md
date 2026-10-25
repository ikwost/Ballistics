# Antigravity: Scientific Audit Batch 3 — Shot Timer, Read Only

## Authorization and objective

Audit five actual remaining REVIEW entries covering audio capture, detector timing, foreground-service lifecycle, timer state and permission coordination. This is static software-boundary review, not certification of microphone accuracy or live-fire detection.

All repository files remain read-only: production code, tests, resources, schemas, configuration, documentation, routing, attestations, skills and scans. No fixes, rollback, mapping refresh, publication, commits, resets, restores, cache deletion or `clean`. Preserve user-owned skills/Graphify changes; do not launch Graphify or ARTEMIS automatically. Production/signing work remains deferred by the user.

Use a timestamped external evidence directory. Read `AGENTS.md`, `docs/agent-workflows.md`, `.agents/subagents/ballistics-math-auditor.md`, `.agents/skills/shot-timer/SKILL.md`, `docs/features/shot-timer.md`, applicable data/MVI contracts, and the earlier audit-only plans.

## Starting checkpoint

- Accepted Batch 2 directory: `C:\Users\ikwos\AppData\Local\Temp\ballisticspec-scientific-batch2-20261025-192335`.
- ZIP length: 67,796 bytes.
- ZIP SHA-256: `7dd7711f5837a683030f71eaa1b843c880a541fd0fa6935a85a0b67f62c2c1e4`.
- Master inventory: 210 unique REVIEW entries; nine qualified static reviews and 201 triage-only rows.
- Batch 2 is accepted as UI/conversion/caller review, not scientific model certification.

Preserve all previous packages unchanged. Do not count already-MAPPED engines as newly reviewed REVIEW rows. They may be pinned supporting context when necessary.

## Phase 1: Carry forward evidence corrections

In the new external successor summary and ledgers:

1. Correct the packaged retained `MonteCarloWezSimulatorTest.xml` metadata: two passing tests, 0.067 seconds, timestamp `2026-09-23T02:17:58.854Z`. Withdraw the unsupported five-test/0.450-second/10,000-pass claims.
2. The packaged report does not match the current live report. Preserve each report's own identity and source; do not silently replace one or extend historical applicability to current code.
3. Correct the actual `wez_pass_count` text to `1,000 PASS`.
4. Keep small-angle error estimates, gust ratios and unbenchmarked literature as model observations/candidate references, not validated physical guarantees.
5. Retain prior pilot corrections: generated logs are summaries, JUnit is retained evidence unless fresh execution is independently captured, DA tests have sampled consistency scope, APP-05 qualifications remain open, and migration/bisection findings are withdrawn.

No separate correction cycle or repeat of passing tests is required before beginning this batch. Record corrections in `carry-forward-corrections.md`.

## Phase 2: Snapshot and exact file selection

These are the intended five production paths:

1. `feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/audio/AudioCaptureManager.kt`
2. `feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/audio/ShotDetector.kt`
3. `feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/service/ShotTimerService.kt`
4. `feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/ShotTimerViewModel.kt`
5. `feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/ShotTimerPermissionCoordinator.kt`

Verify their current existence, hashes, manifest REVIEW membership and triage-only status. Record any moved or changed path before extending checkpoint conclusions; do not substitute scope silently.

Capture current source/input hashes, HEAD, raw Git status, index/staged state and pinned source bytes externally. Existing status-line counts alone do not establish preservation. If another session changes reviewed inputs, identify which conclusions apply only to the captured bytes.

## Phase 3: Source-specific branch and boundary review

Read each complete file and relevant callers. For each inspected branch record symbol/line context, trigger/preconditions, inputs/outputs with units, guards, state transitions, side effects, evidence and unresolved questions. Follow dependencies only as needed and distinguish those supporting files from the five inventory rows.

### 1. AudioCaptureManager

- Trace audio encoding/channel/sample-rate fallback, buffer sizing, partial reads, errors and initialization failure handling.
- Identify integer versus Float PCM normalization, clipping/nonfinite handling and frame/channel accounting actually implemented.
- Trace timestamp origin, clock/timebase, sample-count accumulation, rounding, chunk boundaries and overflow assumptions.
- Inspect capture epochs, cancellation, replacement of capture sessions, stale callbacks and stop/release ordering.
- Separate mathematical sample-time consistency from observed device/HAL delivery. Do not assume dropped hardware frames, timestamp equivalence or drift magnitude without evidence.

### 2. ShotDetector

- Identify actual detector state machine, sample rate assumptions, filters/envelopes/windows, thresholding and refractory/debounce behavior.
- Trace event timestamps across chunk boundaries, epoch changes, resets, empty/partial chunks and discontinuities where implemented.
- Inspect ordering, finite handling, overflow/rounding and retained state across different formats/rates.
- Check whether prior timing/chunk-boundary repairs are still reflected in source and applicable test evidence; preserve historical failures rather than presenting old failures as current without reproduction.
- Do not infer empirical sensitivity, false-positive rates or firearm accuracy from synthetic signals alone.

### 3. ShotTimerService

- Trace explicit start/stop/error transitions, foreground notification/service type, binding, wake-lock and audio-resource ownership where present.
- Distinguish Home/backgrounding, route unbinding, explicit STOP, process destruction and permission revocation.
- Existing intended behavior permits an active recording to continue across Home and in-app navigation until explicit stop/failure. Do not report that continuity itself as a defect.
- Inspect cleanup idempotency, cancellation ordering, session identity and late callback/result handling.
- Separate source guarantees from Android OS/hardware behavior requiring actual device verification.

### 4. ShotTimerViewModel

- Trace drill state transitions, delayed start/cancellation, shot accumulation, elapsed/split time units, reset and history publication.
- Inspect service/controller binding contracts, duplicate actions, stale session/result rejection and shutdown behavior.
- Identify scoring/history transfer units, numeric precision and valid/invalid boundaries where owned here.
- Do not claim lifecycle/cursor/process-restoration guarantees from unrelated tests or static inspection.

### 5. ShotTimerPermissionCoordinator

- Enumerate microphone grant/deny/rationale/permanent-denial/settings-return cases and notification-permission combinations.
- Trace pending-action identity, rapid actions, route/activity lifecycle, cancellation and explicit user intent.
- Notification denial must not be presumed to block audio merely because the permissions are requested in the same workflow; inspect actual decision logic.
- Distinguish sensitivity-meter activation from starting a drill. Inspect whether returning from Settings can start recording without a new action under the actual contract.
- State which decisions belong to the coordinator and which require caller/OS evidence.

## Phase 4: Evidence standards and optional verification

Static inspection is the default. Separate these dimensions throughout:

- Code-path behavior supported by source.
- Software consistency established by named tests.
- Android device lifecycle behavior established by action traces.
- Acoustic/HAL behavior requiring physical hardware.

No broad builds, device campaigns or new hardware experiments are required. Do not write new tests/fixtures or change repository configuration.

If an existing exact named test answers a recorded question:

1. Discover the real class/module; inspect `run_test.ps1 -Plan` before execution. No unfiltered tests or invented class names.
2. Preserve actual command, UTC start/end, native exit, unmodified stdout/stderr and JUnit report bytes externally.
3. Report fresh versus cached/retained execution honestly. A copied XML does not prove wrapper exit or an exact invocation.
4. Never generate substitute PASS logs, claimed timestamps or measurements.
5. If the operation would rewrite repository-controlled files, mark NOT_RUN. Record incidental status changes without restoring files automatically.

Use precise primary references for platform/audio claims only where actually accessed; identify version and timebase assumptions. Independent calculations need declared inputs/outputs, units, tolerances and an independent reference. Synthetic signals may establish software invariants, not microphone accuracy.

POTENTIAL-03 remains an unverified OEM scheduling/HAL hypothesis unless new concrete evidence supports a failure. Do not revive unsupported `<5 ms` limits or 120-second drift thresholds. Missing hardware evidence is a gap, not a confirmed bug.

## Phase 5: Findings and accounting

For each concern record exact file/hash/symbol, trigger, expected behavior and its contract/reference, observed/static consequence, reachability, impact, confidence and execution status. Distinguish confirmed defects, potential concerns, known limitations and absent evidence.

Keep review scope separate from outcome. Whole-file status requires actual complete branch/responsibility inspection; otherwise mark PARTIAL_REVIEW and list remaining branches. Avoid blanket “all sound,” universal race-free claims or recommendations to refresh hashes merely because anchors exist.

Maintain all 210 unique master rows. If the five intended rows receive complete qualified static inspection, expected accounting becomes 14 reviewed static and 196 triage-only. Derive actual counts; supporting context, tests and already-MAPPED files do not inflate progress.

Recommend code or documentation follow-up externally only when justified. Undocumented changes and stale mappings do not justify rollback. No mapping, attestation or source-scan edit is applied.

## Phase 6: External checkpoint delivery

Deliver a new timestamped directory/ZIP with:

- Carry-forward corrections and qualified summary.
- Five source-specific reviews with source pins, branch/state tables, caller/clock/resource-ownership evidence and residual questions.
- Updated 210-row master ledger, findings/reference/verification ledgers and derived counts.
- Genuine retained/fresh test evidence, separately identified, and any external independent calculations.
- Baseline/final preservation comparison and explanation of any differences.
- A proposed next batch selected from actual remaining triage-only REVIEW rows, with selection justification.
- File SHA-256/byte-length manifest excluding itself; separately computed ZIP path/length/hash.
- Explicit writer/Gradle ownership release.

Return the checkpoint to Codex HIGH review before expanding the audit. No production fix or repository documentation/publication is authorized by this plan.

```text
### [AGENT_HANDSHAKE_RESPONSE]
Agent: Antigravity / ballistics-math-auditor
Status: COMPLETED | INCOMPLETE | BLOCKED
Scope: five-file timer software-boundary audit, not physical acoustic certification
Attempts: actual number
Files Touched: none in repository; external evidence directory
Verification: exact static inspection / retained evidence / fresh named test / independent comparison -> actual outcome or NOT_RUN
Summary: corrections, static/partial/triage row counts, findings and limitations, package path/hash, preservation result, ownership release
```
