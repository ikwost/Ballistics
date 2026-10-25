---
type: Audit Repair Protocol
title: A05 buzzer approved repair protocol
description: Freezes cancellation propagation and representable PCM sizing with unchanged literal regression oracles before GREEN.
tags: [audit, timer, audio, repair]
sources:
  - resource: ../a05-buzzer-regression-v1/review-manifest.json
  - resource: ../a05-buzzer-regression-v1/protocol.md
status: draft
---

# A05 buzzer approved repair protocol

Root relays HIGH approval of the regression/precise repair plan at manifest `26BB55127F17CB44A3577C2640FE881DB151CB90E166D91B4B4933BEF3CC93BD`, with46 packet and4 current-source records verified. The HIGH context was reused because of the reported service cap; no fresh-context review is claimed. The same MEDIUM executor is explicitly reused. This is a new repair packet; all old regression evidence, failures, snapshots and manifests remain byte-exact.

The sole production file is BuzzerPlayer.kt. Add CancellationException rethrows before broad Exception catches in exactly four outer suspending try sites: start, par, completion and ToneGenerator fallback. Start/par have actual frozen RED; completion/fallback are approved propagation consistency changes with passing pre-repair controls, not newly claimed failures. Synchronous stop/release/haptic/volume/vibrator exception handling, finally cleanup and ordinary fallback must remain unchanged. The existing optional dispatcher seam and default Dispatchers.Default remain.

Add exactly one shared sizing helper, called by both tone generators before ShortArray. Require durationMs>0; compute samples with durationMs.toLong()*sampleRate.toLong()/1000L; require samples>0 and samples<=Int.MAX_VALUE; compute bytes=samples*2L; require bytes>0 and bytes<=Int.MAX_VALUE; return samples.toInt(). Positive Int operands fit Long multiplication, and the sample bound makes subsequent byte multiplication safe. These are representation constraints, not an arbitrary duration cap. Frequencies, waveform/envelope math, amplitude, source sample rate/defaults, cache branches, AudioTrack configuration, service callers, resources, build and DI remain unchanged.

All18 original methods and assertions are protected. Cancellation test and boundary fixture remain byte-exact. Four additive preset hash assertions are authorized in the duration test only, using actual pre-repair little-endian16-bit PCM hashes: start `cf31249bf939fbf658562cf81c52389395c0106f4d8c06bff2765b83933d03f4`; par `b9f9f55168da39c7f48715e0449588572fcb77bfbc21a163b6305dc43950be6e`; completion `0f04d252c1848464e93641a11fd28bac6853a109c1e9c672fb70ae926fd18c25` for both bursts. No generated hash or waveform copy supplies an oracle.

Before GREEN, freeze candidate, tests and protocol, prove raw production inverse outside exactly the helper/call/import/four-catch spans, and prove deleting only the four literal assertions reconstructs every pre-repair duration-test byte. Verify unchanged cancellation/helper source hashes. Green acceptance is exactly BuzzerPlayerCancellationTest5 plus BuzzerPlayerDurationBoundaryTest13, native0/0 and18PASS/0failure/error/skip, including unchanged literal cancellation boundaries, valid44740ms2147520samples/4295040bytes for both methods, invalid boundary rejection before Android effects and all preset PCM identities. No unrelated service/DraftStats suite runs because those tests mock buzzer or cover unrelated statistics. Current module compilation supplies caller-constructor compatibility evidence, not full DI correctness.

Use the unchanged normal exact named runner/capture route. Prior sandbox denial is established; root authorizes scoped require_escalated launches of these exact two new-leaf capture commands through automatic review without replaying a known denied launch. No init/DI bypass, dependency install or unfiltered tests. Record complete runner OS stdout/stderr and fresh XML/explicit system-stream itertext; full suppressed Gradle stdout/stderr stay UNAVAILABLE. Archive each class XML before the next execution. At most three attempts per hypothesis; capture and diagnose failure without weakening oracles.

Capture scoped pre-repair baseline/pins/diffs and preserve all old packet records. Historical current-source identities for changed production/duration tests resolve to exact old frozen copies, not changed live bytes; unchanged cancellation/fixture stay live. Ancestor progress/index and S1 remain untouched. Report/local leaf index precede the final repair manifest, with no circular self checks. Ordinary repository gates remain parent-batched NOT_RUN. No device/emulator/ADB/ARTEMIS/install/cache deletion/process kill/commit or other task is authorized. Freeze and release for separate HIGH whole-file repair review after execution.
