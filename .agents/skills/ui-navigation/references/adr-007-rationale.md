# Navigation rationale

Serializable Navigation3 keys and app-owned assembly support saved back stacks and
feature isolation. Intent resolution provides direct entry points and a fallback
destination; device delivery and back gestures still require runtime verification.

The existing Hit Factor route carries transient timer values and an optional ID so
unsaved results can be scored. Replacing it with ID-only loading requires a decision
about saving, missing records and restore behavior. See the [current skill](../SKILL.md).
