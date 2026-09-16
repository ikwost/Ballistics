---
name: shot-timer
description: Use when changing acoustic shot detection, recording lifecycle, split timing, drills, or timer history.
---

# shot-timer

Modules: :feature:shottimer:api, :feature:shottimer:impl

Implementation package: com.eli.ballisticspec.shottimer. API package names may differ; module ownership defines boundaries.

Read the [agent workflow](../../../docs/agent-workflows.md) for commands and optional
platform references. Use available host skills only when relevant; none of the
Gemini-specific global skill paths is required.

## Recording and permissions

The recording path uses Float PCM with a 16-bit fallback. Hardware timing hints and
timestamp availability are device-dependent; do not promise measured microsecond
accuracy from an API choice. Preserve monotonic timing and the implemented timestamp
fallback, listener cleanup and service lifecycle.

ShotTimerScreen requests RECORD_AUDIO and, when needed on supported Android versions,
POST_NOTIFICATIONS. Denial currently produces the microphone-required snackbar.
There is no implemented rationale dialog, permanent-denial Settings action or
manual-only fallback matching the former spec. The callback checks the result map
for audio permission, so a notification-only request can be misclassified.

## State and navigation

Use the current service/controller/ViewModel state for idle, countdown, recording
and finished behavior. Sensitivity and lockout options come from source validation.
Unsaved results launch Hit Factor with elapsed time and shot count and a null session
ID. Saved history can include an ID; the receiving screen currently consumes values
without loading the record by ID. Do not invent a mandatory save step.

## Open requirements and evidence

See APP-10/APP-11 in
[implementation status](../../../docs/architecture/implementation-status.md).
Cover first/permanent denial, audio-already-granted plus notification-only request,
Settings return, background/stop lifecycle and unavailable audio formats. Clarify
the intended focus policy before adding focus calls. Report device checks separately
from hermetic unit tests; ARTEMIS remains explicitly on demand.

## References

- [DSP rationale](references/adr-008-rationale.md)
- [Screen and permission flow](../../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/ShotTimerScreen.kt)
- [Hit Factor contract](../hit-factor/SKILL.md)
