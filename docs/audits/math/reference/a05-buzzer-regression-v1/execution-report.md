---
type: Audit Regression Report
title: A05 actual buzzer cancellation and duration RED
description: Records two cancellation regressions and ten safe duration-boundary failures with six passing desktop controls.
tags: [audit, timer, audio, regression]
sources:
  - resource: protocol.md
  - resource: preexecution-pins.json
  - resource: cancellation-red-attempt2-native.xml
  - resource: duration-red-attempt1-native.xml
status: draft
---

# A05 actual buzzer cancellation and duration RED

The actual BuzzerPlayer reproduced twelve frozen regressions across eighteen named desktop tests; six controls passed. Cancellation start/par failed2/5, and custom/malformed duration failed10/13. Both native runs exited1 with zero errors/skips. No bug was repaired: the only production change remains the authorized optional dispatcher seam, whose inverse matches every original byte. HIGH source/fixture review must precede any production fix.

## Frozen source and execution

[Protocol](protocol.md) and [preexecution pins](preexecution-pins.json) froze the behavioral contract, source and three new test/helper files before either named test ran. Original BuzzerPlayer SHA256 is `FF6C292840FB731C2088A615870511CBC7A9C3481BF9B44BE43E5C67EC4A1D1F`; candidate seam SHA256 is `E02BEC95062FC0A359D9E5EB86ECCD74EF0FDDF7D852661E9FEC3AA7AF849CE2`. The optional CoroutineDispatcher defaults to Dispatchers.Default and replaces only the three existing withContext dispatcher arguments. [Exact seam diff](seam.diff), original raw snapshot and frozen candidate are retained; both normalized text and raw-byte inverse checks pass, including original line endings. Constructor callers, source sample rate, waveforms, envelopes, amplitudes and cache branches are unchanged.

The executor is explicitly reused Sol6.1 MEDIUM due root's reported fresh-thread service cap. Both [cancellation plan](cancellation-plan-execution.json) and [duration plan](duration-plan-execution.json) passed and selected only the exact named unit class in `:feature:shottimer:impl:testDebugUnitTest`. The first [cancellation launcher attempt](cancellation-red-attempt1-execution.json) returned5 because Windows denied gradlew.bat before Gradle/native execution; no XML existed, so it is NOT_EXECUTED and supplies no RED evidence. Root inspected the exact diagnostic and authorized one scoped same-wrapper retry plus the duration run if actual named execution succeeded. Automatic approval accepted those scoped launcher requests. [Authorization supplement](authorization-supplement.json) preserves this post-freeze operational permission without changing the oracle.

The [actual cancellation execution](cancellation-red-attempt2-execution.json) produced fresh5/2FAIL/0errors/0skips XML at2026-10-16T08:49:43.475Z, SHA256 `EBC2BFD323F94F7B3573F581485683021F3A0D9E9E2947620C5AEECC5242C152`. The [actual duration execution](duration-red-attempt1-execution.json) produced13/10FAIL/0errors/0skips at2026-10-16T08:50:45.055Z, SHA256 `AEADEFDD444F61BCE69EDF941D5993F3B0FD0EE05415A93F373A24F6A4B53439`. Each raw XML was archived before another class ran. Complete runner stdout/stderr are retained separately; full Gradle stdout/stderr are UNAVAILABLE because the unchanged runner suppresses them. Native testsuite/system-out and system-err text is extracted with ElementTree itertext, with exact provenance in each execution record; no XmlElement.ToString rendering is used. No init script, DI bypass, dependency install or configuration change occurred.

## Cancellation causality and controls

The actual class used StandardTestDispatcher and virtual time, constructed-mock AudioTrack.Builder, mocked returned AudioTrack and vibrator boundaries, and a ToneGenerator constructor/start/release shadow. Tests confirm actual track.play and first haptic before cancellation; they then record the complete causal post-cancel effect sequence. This is software boundary evidence, not audible/hardware measurement or a job.isCancelled-only assertion.

| Case | Actual post-cancel effects | Result |
| --- | --- | --- |
| Start200 during first delay | haptic, fallback.construct, fallback.start, fallback.release, track.release | RED |
| Par150 during first delay | haptic, fallback.construct, fallback.start, fallback.release, track.release | RED |
| Completion80 first burst | track.release only | PASS control |
| Existing fallback during its delay | fallback.release only | PASS control |

Start/par each release the original AudioTrack exactly once, but their broad Exception handlers catch cancellation from delay and execute a second haptic plus a new fallback tone before its own cancelled delay returns. [Native boundary output](cancellation-red-attempt2-system-out.txt) distinguishes those concrete effects. Completion's subsequent delay50 already prevents a second track, and enclosing withContext cancellation already prevents fallback replay. Neither control is mislabeled RED. Ordinary AudioTrack build failure also passes: one haptic, one fallback construction/start/release, and zero release calls on an unreturned track. Fallback availability must survive any later repair.

## Duration causality and PCM controls

Actual service callers use start200ms, par150ms and completion80ms. The44740ms case is a custom API boundary, not a current service or UI request. Correct Long arithmetic requires2147520 samples and4295040 bytes at48000Hz. Both actual custom calls throw NegativeArraySizeException before any Android effect because the existing Int product wraps negative. They are genuine production-code arithmetic REDs against the frozen contract.

Both start and par also reproduce each malformed-boundary failure below. These selected old arithmetic paths allocate at most32 samples; no enormous allocation or OOM experiment ran. Coroutine delays use virtual time.

| Input | Actual behavior | Required frozen contract |
| --- | --- | --- |
| -1ms | NegativeArraySizeException, no Android effects | Explicit IllegalArgumentException before effects |
| 0ms | Builds/writes/plays empty PCM, haptic, stop/release | Reject before effects; no PCM exists |
| Int.MAX_VALUE | NegativeArraySizeException, no Android effects | Reject unrepresentable sample count before allocation |
| 22369622ms | Builds/plays32 samples/64 bytes with haptic | Reject unrepresentable2147483712-byte PCM buffer |

[Duration native output](duration-red-attempt1-system-out.txt) records every actual exception/effect/buffer size; [result summary](result-summary.json) preserves exact testcase names, failure types/messages and the separated counts. No assertion bands, inputs, sample rate, envelope or expected waveform was retuned after seeing the outputs.

Three normal service-preset controls pass: start9600 samples/19200bytes/release1, par7200/14400/release1, completion two identical3840/7680 bursts/release2. Actual signed little-endian16-bit PCM hashes provide a frozen compatibility baseline for later repair:

| Preset | Actual SHA256 |
| --- | --- |
| Start200 | cf31249bf939fbf658562cf81c52389395c0106f4d8c06bff2765b83933d03f4 |
| Par150 | b9f9f55168da39c7f48715e0449588572fcb77bfbc21a163b6305dc43950be6e |
| Completion80, both bursts | 0f04d252c1848464e93641a11fd28bac6853a109c1e9c672fb70ae926fd18c25 |

These are captured implementation compatibility identities, not independently calibrated tone/acoustic accuracy. The exact seam inverse protects all original generator code in this RED phase; the tests do not duplicate its waveform as expected implementation.

## Proposed minimal repair for HIGH review

Required cancellation repair: rethrow CancellationException before the start/par broad Exception fallback handlers, preserving ordinary build-failure fallback and finally release behavior. Completion/fallback observable cancellation controls already pass; broader catch-policy changes need explicit review rather than an invented RED.

Required duration repair: share checked Long sample/PCM-byte sizing before either ShortArray allocation, reject duration<=0 and sample/byte counts outside their representable positive Int ranges with IllegalArgumentException, then retain existing oscillators/envelopes/caches and AudioTrack configuration. No arbitrary duration cap is proposed. The later acceptance run must keep these literal tests and require the three preset PCM identities to remain unchanged. No repair is implemented in this packet.

## Preservation and limitations

The scoped [baseline](baseline.json) records41 relevant existing paths, fresh HEAD/raw index, complete status and staged/worktree binary diffs; it does not duplicate the S1 full-workspace archive. The inherited service XML was copied byte-exact while still matching its baseline hash before native output turnover. [Preservation](preservation.json) distinguishes that archived generated-output identity from unchanged-live application/test/configuration sources and the intentional seam change. The S1 manifest and both held ancestor navigation views remain unchanged. All inherited user source edits are preserved. New tests/helper source diffs and frozen byte snapshots are retained.

Local validation is recorded separately in `local-validation.json` after report/result/preservation files exist, before the final manifest. The leaf index is scoped and deterministic; ancestor progress/index updates remain held during S1 review, so broad repository index freshness is not claimed. Ordinary docs/helper/strings gates are parent-owned batched work and NOT_RUN here. DI assembly, empirical audio levels/frequencies/latency, actual vibration, Android lifecycle/device behavior and physical hardware remain NOT_RUN/DEFERRED. Only the two named desktop classes executed; no emulator/ADB/ARTEMIS, unfiltered tests, installation, cache deletion, process kill, commit or unrelated repair ran.

### [AGENT_HANDSHAKE_RESPONSE]

Agent: test-engineer, A05 regression executor (reused MEDIUM context)
Status: COMPLETED (regression evidence phase; repair pending HIGH review)
Attempts: cancellation launcher2 (one preexecution block, one actual native); duration1 actual native; no fixture correction
Files Touched: BuzzerPlayer dispatcher seam; three new focused test/helper files; new a05-buzzer-regression-v1 packet only
Verification: plans PASS0/0; actual cancellation FAIL1,5/2RED/3controlsPASS; duration FAIL1,13/10RED/3controlsPASS; no errors/skips; scoped preservation/local checks recorded separately
Summary: actual12RED/6controlsPASS; exact raw seam inverse; no bug repair; full suppressed Gradle streams unavailable; await HIGH source/fixture review before repair.
