---
name: data-layer
description: Use when changing persistence, Room entities, typed JSON DataStore, repositories, or active-session lifetime.
---

# data-layer

Modules: :core:data, :core:domain, :core:model

Implementation package: com.eli.ballisticspec.data. API package names may differ; module ownership defines boundaries.

Read the [agent workflow](../../../docs/agent-workflows.md) for commands and optional
platform references. Use available host skills only when relevant; none of the
Gemini-specific global skill paths is required.

## Current storage contract

Room database target_analysis_database (version 9) persists profiles, completed
target summaries and timer records. Settings use typed DataStore serialized with
kotlinx.serialization JSON in user_settings.json; there is no protobuf schema.

DefaultActiveSessionRepository is a Koin singleton with process-local calibration
in MutableStateFlow. TargetDomainStateHolder owns additional groups/image state in
the target ViewModel. Only transient UI state is SavedStateHandle-backed. Retaining
a ViewModel is different from recreating it or restarting the process; do not
promise full active-session recovery. Saving a summary does not itself reset it.

## Changes and boundaries

- Repository interfaces belong to core/domain; implementations belong to core/data.
  Domain code must not depend on Room or Android implementations.
- Preserve units declared by existing entity fields and unit metadata. A legacy
  velocityFps string can represent the velocityUnitName unit. Do not infer SI from
  a field's consumer or silently reinterpret persisted records.
- Do not write unfinished target sessions merely because the user navigates.
  Define draft ownership and recovery before adding persistence.
- Current migrations cover 3 through 9, with destructive fallback for unsupported
  paths. Treat a migration change as an implementation task with compatibility tests.
- Query through the consistent-snapshot query_db.ps1 helper; never copy only the
  live main SQLite file while ignoring its journal/WAL.

## Evidence and open requirements

See [implementation status](../../../docs/architecture/implementation-status.md)
APP-01 through APP-03 before changing session ownership or units. Documentation
verification does not prove persistence semantics or migration safety.

## References

- [Storage rationale](references/adr-003-rationale.md)
- [Database](../../../core/data/src/main/java/com/eli/ballisticspec/data/database/TargetDatabase.kt)
- [Settings repository](../../../core/data/src/main/java/com/eli/ballisticspec/data/repository/OfflineFirstUserSettingsRepository.kt)
