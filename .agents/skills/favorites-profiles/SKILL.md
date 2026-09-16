---
name: favorites-profiles
description: Use when changing saved firearm/ammunition profiles, Favorites forms, active-profile selection, or saved-session integration.
---

# favorites-profiles

Modules: :feature:favorites:api, :feature:favorites:impl

Implementation package: com.eli.ballisticspec.ui.favorites. API package names may differ; module ownership defines boundaries.

Read the [agent workflow](../../../docs/agent-workflows.md) for commands and optional
platform references. Use available host skills only when relevant; none of the
Gemini-specific global skill paths is required.

## Implemented behavior

Favorites manages saved profiles and selecting an active configuration. Route
saving/selection through existing use cases. Preserve the dirty-form discard
confirmation and distinguish active calibration from saved profiles/session summaries.

SaveFavoriteProfileUseCase trims the title, checks existing titles case-insensitively,
then performs a separate write. The database has no normalized unique title index.
UI title input is limited to 50 characters; the domain title validator only rejects
blank input. Do not describe the UI limit as a domain/database guarantee.

Profile fields preserve existing storage units: yards for distance/zero, inches
for geometry, grains for bullet weight, and a legacy velocity string interpreted
with velocityUnitName. Use model conversion accessors for normalized consumers.
SI storage and a global grams/grains preference are not implemented.

## Validation

Read ValidateProfileInputUseCase for numeric bounds and optional/blank behavior.
Notes are limited to 300 characters; blank bullet grain is accepted. Display
validation in BallisticUnitTextField does not by itself prevent emitting a parsed
value. Keep Locale.US formatting and validate before persistence.

## Open requirements and checks

APP-02/APP-03/APP-09 in
[implementation status](../../../docs/architecture/implementation-status.md)
track selection failures, storage migration and database-enforced uniqueness.
A uniqueness migration must define case/whitespace normalization and how existing
duplicates are resolved. Cover concurrent writes and direct domain calls bypassing
UI length limits.

## References

- [Save use case](../../../core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/SaveFavoriteProfileUseCase.kt)
- [Validation source](../../../core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/validation/ValidateProfileInputUseCase.kt)
- [Storage entity](../../../core/data/src/main/java/com/eli/ballisticspec/data/entity/TargetAnalysisEntity.kt)
- [Unit contract](../settings-prefs/references/unit-system-full-spec.md)
