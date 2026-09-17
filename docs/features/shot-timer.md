---
type: Feature Contract
title: Shot timer
description: Describes acoustic capture, timer lifecycle, permissions, and scoring handoff.
tags: [timer, audio, recording]
sources:
  - resource: ../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/ShotTimerScreen.kt
  - resource: ../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/ShotTimerViewModel.kt
  - resource: ../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/audio/AudioCaptureManager.kt
status: stable
---

# Shot timer

Recording uses Float PCM with a 16-bit fallback. Capture timing, detection, and UI
updates are separate concerns; live and dry-fire detection have different signal
characteristics. Hardware hints and timestamps depend on the device, so they do
not establish measured detection accuracy. The
[DSP decision](../architecture/ADR-008-shot-timer-dsp.md) records this tradeoff.

The screen requests microphone permission and, where applicable, notification
permission. A denial shows a microphone-required snackbar. The result callback
can mistake a notification-only result for microphone denial. Rationale UI,
permanent-denial Settings action, manual-only fallback, and an audio-focus policy
are not implemented; see APP-10 in the
[requirements register](../architecture/implementation-status.md).

The service/controller/ViewModel govern idle, countdown, recording, and finished
states. Preserve monotonic timing, fallback timestamps, listener cleanup, and
service lifetime when editing them. An unsaved result can open
[Hit Factor](hit-factor.md) with elapsed time and shot count and no session ID;
saved history may provide an ID. The receiving calculation consumes route values
without loading that ID. [Navigation](../architecture/ui-navigation.md) and APP-11
describe this handoff.
