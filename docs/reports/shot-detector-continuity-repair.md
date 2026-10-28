---
type: Implementation Report
title: Shot detector delivered PCM continuity repair
description: Defines explicit stream continuity and records bounded gate, timestamp, regression and performance evidence.
tags: [timer, audio, continuity, validation]
sources:
  - resource: ../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/audio/ShotDetector.kt
  - resource: ../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/audio/AudioCaptureManager.kt
  - resource: ../../feature/shottimer/impl/src/test/java/com/eli/ballisticspec/shottimer/audio/ShotDetectorContinuityTest.kt
status: stable
---

# Shot detector delivered PCM continuity repair

## Contract and scope, 2026-10-20

Each capture owns a PcmCaptureEpoch identity. AudioCaptureManager passes that
identity and its delivered-frame cursor with every positive read. The cursor
advances by actual read count; zero reads do not advance it. Reuse retains the
capture identity and replacement creates a new one. Existing ownership checks
still prevent stale workers from submitting samples. The counter describes
delivered PCM adjacency, not proof that hardware never lost frames.

The explicit six-argument detector API retains history only when identity,
sample rate and expected next frame position match. A gap, overlap, restart or
rate change clears raw/filter/TKEO history, short-term energy, stored preceding
sample time and pending candidate. It preserves configuration, ambient/CFAR/
long-term calibration, last-shot timing and LOCKOUT/DECAYING suppression.
Nonfinite PCM retains A02 rejection and finite RMS behavior and invalidates
history. Disarmed ingestion clears unprocessed signal history. Reset and arm
retain their broader existing behavior and invalidate the continuity baseline.

Four-argument calls mean adjacent delivered PCM at the same rate, independently
of timestamp differences. They cannot describe omitted frames. Switching between
implicit and explicit modes starts fresh history. Nonpositive counts are no-ops.
Positive calls require count within the array, positive rate, and explicit frame
positions in [0, Long.MAX_VALUE-count]; invalid arguments fail before mutation.

Armed blanking now advances DSP history for every delivered sample while
suppressing pre-gate onsets. Advancing a gate beyond an unconfirmed candidate
cancels it before further evaluation; emission independently checks eligibility.
This establishes sequential/interchunk behavior, not atomic pause-versus-emission
semantics across threads. Service beep, delay, target-count and inactivity
policies are unchanged.

Timestamp arithmetic remains anchor + floor(index * 1e9 / rate). Dry TKEO at
index zero uses the stored actual timestamp of the preceding chunk's last sample.
Storage is primitive Long plus a validity flag, avoiding nullable-Long boxing.
Small or large estimated anchor corrections do not establish a PCM gap. Both
current capture timestamp sources use BOOTTIME. Recorder restart uses a new epoch.
Switching to another clock domain remains unsupported without a separate reset/
reanchoring policy. Universal nanosecond partition identity is not
claimed: nested integer floors can differ by 1 ns at some partitions/rates.

Android documents capture timestamps at the earliest available pipeline point
and frame-count reset after stop/start; it does not establish a nanosecond jitter
threshold or an application read-counter guarantee about physical frame loss.
See [AudioRecord](https://developer.android.com/reference/android/media/AudioRecord#getTimestamp(android.media.AudioTimestamp,%20int)).

## Relationship to stopped A04 work

The [historical A04 checkpoint](../audits/math/report.md#a04-sample-time-repair-checkpoint-2026-10-05--open)
and inactive prototype remain unchanged. Earlier approaches inferred continuity
from timestamp agreement or retained history across unspecified omissions. This
repair adds explicit epoch/frame information rather than retrying that hypothesis.
Two original fixtures intentionally omit PCM: they now declare positions
9600/19200 and 0/160800/172800, respectively. All original event count and exact
timestamp assertions remain unchanged. An audit proves the entire original test
class is recovered by removing only two epoch declarations and five metadata
argument additions.

## Software evidence

The original ShotDetectorTest ran 33 tests with 10 failures before repair, then
33/33 PASS after repair. Inert API scaffolding produced 17 continuity tests with
8 genuine failures and 9 controls. Final continuity coverage is 20/20 PASS.
HIGH review additionally found stale history across disarmed ingestion; its
targeted RED ran 19 tests with 1 failure, then GREEN after cleanup. Earlier
18/19-case GREEN reports are retained and excluded from final totals.

| Final named suite | Tests | Result |
| :--- | ---: | :--- |
| ShotDetectorTest | 33 | PASS |
| ShotDetectorContinuityTest | 20 | PASS |
| AudioCaptureFailureTest | 14 | PASS |
| ShotDetectorInputBoundaryTest | 7 | PASS |
| ShotDetectorLockoutBoundaryTest | 1 | PASS |
| ShotTimerServiceInputBoundaryTest | 26 | PASS |
| ShotTimerServiceDraftStatsTest | 5 | PASS |
| ShotTimerCaptureFailureTest | 11 | PASS |
| ShotDetectorPerformanceProbeTest | 1 | PASS, observational |
| ShotDetectorGatedPerformanceProbeTest | 1 | PASS, observational |

All 119 final tests have zero failures/errors/skips and native exit 0: 117
functional cases plus two observational probes. Coverage includes explicit gaps,
overlaps, epoch/rate changes, reset/rearm, invalid PCM, disarmed input, both API
mode transitions, stored timestamps at 16/44.1/48 kHz, gate boundaries, candidate
continuity, echo suppression, metadata ownership and recent capture-error cleanup.

The two probes use 1024 quiet samples at 48 kHz, 100 warmups and 51 observations
each on Windows 11 / Adoptium JDK 21.0.7. Armed median/P90/max were
0.0737/0.0756/0.0804 ms; wholly blanked were 0.0751/0.0772/0.2198 ms. Each recorded
16 calling-thread bytes every fourth observation and zero otherwise. These are
postrepair observations, not a paired causal speed comparison or an acoustic/
device deadline guarantee. The old quiet probe's chunk_deadline_ms label means
nominal block duration only. Processing previously skipped blanked chunks adds
real DSP work; continuity checks and timestamp storage use constant-size state.

Debug assembly PASS, exit 0. APK: app/build/outputs/apk/debug/app-debug.apk,
33,420,799 bytes, SHA256
`c8803002bd423bcede10547da5413d646b55092a74ad7e198177531451954b90`.
No device installation, instrumentation, ARTEMIS, reset or commit occurred.

## Evidence and historical scope

External evidence: `C:\Users\ikwos\AppData\Local\Temp\detector-continuity-20261020`.
Exact baselines, behavioral RED reports, final XML/native exits, six frozen
source/test files, assertion audit and APK checkpoint are retained. HIGH planning
preceded execution. Fresh MEDIUM delegation hit the thread limit; the parent
executed locally without claiming a MEDIUM runtime setting. The HIGH agent
reviewed source and tests, identified and checked two corrections, and reviewed
final evidence separately.

This closes the ten represented software failures. Full A01/A03/A04 acoustic
accuracy, hardware frame-loss recovery, anchor discontinuity policy, capture
deadlines, native allocation and concurrent pause/emission remain unverified.
Current numerical source routing must reflect changed hashes; software PASS is
not scientific calibration. The earlier stopped history is not retrospectively
approved. The [completion record](remaining-implementation-execution.md)
preserves subsequent implementation closure and its evidence qualifications.

The historical device criteria used this exact APK/source manifest for ordinary
recording, Stop, background/navigation continuity and retry. They are not an active
assignment. Synthetic host PCM tests do not replace device evidence, and visible
recording alone does not establish a hardware dropped-frame test.
