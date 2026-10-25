---
type: Audit Regression Protocol
title: A05 buzzer cancellation and duration regression protocol
description: Freezes actual-class cancellation and safe duration-boundary oracles before native RED execution.
tags: [audit, timer, audio, regression]
sources:
  - resource: ../../../../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/audio/BuzzerPlayer.kt
  - resource: ../../../../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/service/ShotTimerService.kt
status: draft
---

# A05 buzzer cancellation and duration regression protocol

This new bounded regression packet uses the explicitly reused Sol6.1 MEDIUM executor because root reported the fresh-thread service cap. It leaves the closed S1 packet unchanged. The only authorized production edit before real RED and HIGH review is an optional CoroutineDispatcher constructor parameter defaulting to Dispatchers.Default, used by the three existing withContext calls. No bug repair is authorized yet. Before native execution, the inverse must reproduce every original source byte, SHA256 `FF6C292840FB731C2088A615870511CBC7A9C3481BF9B44BE43E5C67EC4A1D1F`. The default service constructor path remains source compatible; no DI assembly, dependency or build configuration changes.

## Frozen cancellation contract

After actual AudioTrack.play and its first haptic, cancellation during the first suspended playback delay must release that track exactly once and produce no second haptic, fallback ToneGenerator construction/start or new AudioTrack. The actual class runs under StandardTestDispatcher and a shared virtual scheduler. The causal sequence is launch, runCurrent until actual mocked track play/first haptic, record effects, cancel, runCurrent, assert the post-cancel effect sequence is track.release only. Job cancellation state alone is not an oracle. Android audible behavior is not measured.

Start200 and par150 are the expected REDs: the current broad Exception catch includes delay and invokes another haptic and fallback after cancellation. Completion80 first-burst cancellation is a control: its subsequent delay50 should already propagate cancellation before a second burst. Fallback cancellation is another control: the existing enclosing withContext should propagate cancellation while the ToneGenerator finally releases once. Ordinary AudioTrack build failure must retain one haptic and one fallback construction/start/release; no AudioTrack was returned, so no track release is expected there. These controls are not predetermined formula failures.

The fixture constructs the real BuzzerPlayer, constructor-mocks AudioTrack.Builder into a mocked AudioTrack, mocks AudioManager at fixed48000Hz and Vibrator/VibratorManager, and uses a local Robolectric ToneGenerator shadow to record constructor/start/release separately. AudioAttributes/AudioFormat and VibrationEffect creation use the desktop Android environment. SDK34 is desktop test configuration, not device evidence. Generated PCM and all coroutine/control flow remain production code. Effects are captured in native system-out to establish failure causality, including returned buffer sample/byte counts and cleanup counts.

## Frozen duration contract and allocation safety

Actual service callers request only start200ms, par150ms and two completion80ms bursts. Custom44740ms and malformed values are direct API boundaries, not current UI/service requests. At48000Hz,44740ms requires `44740L*48000L/1000L = 2147520` samples and4295040 bytes. It must generate/play/release normally for start and par, without fallback. The old Int product wraps to-2147447296; division truncates toward zero to-2147447, so the RED path throws before allocation. It cannot allocate the requested4.3MB until the later authorized fix.

The required API contract rejects nonpositive duration, unrepresentable sample count or unrepresentable PCM byte count with explicit IllegalArgumentException before audio construction, playback, haptic or fallback. Zero is invalid because it contains no PCM; no arbitrary duration cap is proposed. Validate using checked Long sample/byte arithmetic and representation constraints, not aesthetic limits. Source sample rate, oscillator frequencies, attack/decay envelopes and amplitude remain unchanged.

Both start and par test each malformed value below. Old-code sizes are analytically bounded before running, so no giant allocation occurs:

| durationMs | Mathematical samples at48000Hz | Old signed Int product /1000 | Required result |
| --- | ---: | ---: | --- |
| -1 | -48 | -48 | Reject before effects |
| 0 | 0 | 0 | Reject before effects |
| Int.MAX_VALUE | 103079215056 | -48 | Reject sample representation before allocation |
| 22369622 | 1073741856 | 32 | Reject2147483712-byte representation before allocation |

The byte-overflow boundary is deliberately selected so current buggy arithmetic allocates only32 samples. Virtual time handles any old delay; no wall-clock sleep is used. Unexpected exceptions are captured by the tests and classified by exact runtime type. No OutOfMemoryError experiment or huge buffer allocation is authorized.

Three preset compatibility controls assert9600/7200/3840 samples and19200/14400/7680 bytes for start/par/each completion burst, and expected release counts1/1/2. They capture SHA256 of the actual generated signed little-endian16-bit PCM for later repair comparison; they do not duplicate the implementation's waveform as expected values. The seam's exact inverse independently protects every original generation/envelope/cache byte in this RED phase. Same completion PCM across both bursts is a wiring control, not acoustic accuracy.

## Execution, ownership and evidence

Expected classes are BuzzerPlayerCancellationTest5 tests and BuzzerPlayerDurationBoundaryTest13 tests. Plans precede exact named execution through the unchanged `scripts/agent/run_test.ps1 -Module :feature:shottimer:impl -Class <ExactClass> -q`, launched with the observed existing absolute Windows PowerShell executable. Latest successful U06 execution used the normal runner; no init script, DI bypass or configuration change will be added if normal startup works. Root explicitly authorizes no automatic escalation if sandbox startup fails: record it without inventing native evidence. Maximum three attempts per hypothesis. Only these two named classes may run.

Complete runner stdout/stderr are captured as separate OS byte streams. The runner itself suppresses most Gradle output and emits a summary or last35 failure lines; full Gradle stdout/stderr are UNAVAILABLE and will not be reconstructed or mislabeled. Fresh XML is copied before the next class can replace outputs, and exact testsuite/system-out and system-err text is extracted using itertext, never XmlElement.ToString(). Test totals, failure/error/skip counts, timestamps and exit codes remain distinct from launcher/compile failures. Plans, frozen source/fixture pins, exact seam/test diffs and source preservation are recorded before the report/leaf index and final manifest. No circular self pins.

Scoped baseline pins cover the shot-timer tracked cohort, runner/common, inherited native XML, and S1/current parent navigation identities; fresh full status and staged/worktree binary diffs preserve unrelated inherited work. Ancestor progress/index writes stay held during S1 HIGH review. No application repair, other module edit, broad ordinary gate, dependency install, build/XML/schema edit, device/emulator/ADB/ARTEMIS or commit occurs. After actual RED/control evidence, release the writer and await HIGH review of the proposed minimal repair.
