# Acoustic timer rationale

Live and dry-fire detection have different signal characteristics. A dedicated
recording/DSP path separates capture timing, detection and UI updates. Device audio
processing, buffer delivery, timestamps and hardware hints vary; Float PCM has a
16-bit fallback. Timestamp precision is not measured detection accuracy.

This trades lifecycle and permission complexity for reusable capture/detection logic.
The current denial flow and notification-only edge case are documented in the
[current skill](../SKILL.md). Strong claims about noise rejection, raw capture
availability or sub-millisecond accuracy require device/reference measurements.
