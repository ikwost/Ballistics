---
type: Architecture Guide
title: Data layer and session lifetime
description: Describes Room, typed JSON DataStore, and process-local active session state.
tags: [architecture, persistence, state]
sources:
  - resource: ../../core/data/src/main/java/com/eli/ballisticspec/data/database/TargetDatabase.kt
  - resource: ../../core/data/src/main/java/com/eli/ballisticspec/data/repository/OfflineFirstUserSettingsRepository.kt
  - resource: ../../core/data/src/main/java/com/eli/ballisticspec/data/repository/DefaultActiveSessionRepository.kt
  - resource: ../../core/data/src/main/java/com/eli/ballisticspec/data/entity/SectorEntities.kt
status: stable
---

# Data layer and session lifetime

Room `target_analysis_database` stores saved profiles, completed target
summaries, timer records, and the sector/stage/target-card/entry hierarchy used by
[Match Management](../features/match-management.md). Typed DataStore with kotlinx.serialization JSON in
`user_settings.json` stores settings; this is not a protobuf schema. The
[storage decision](ADR-003-data-layer.md) explains keeping saved records and
preferences local.

`DefaultActiveSessionRepository` is a Koin singleton with process-local
calibration in `MutableStateFlow`. The target ViewModel's
`TargetDomainStateHolder` owns groups/image state. Only a transient UI subset is
backed by `SavedStateHandle`. Retaining a ViewModel, recreating it, and restarting
the process have different recovery outcomes. Saving a summary does not reset
the active session. [Target Analysis](../features/target-analysis.md) uses this
state; APP-01 in the [requirements register](implementation-status.md) calls
for a draft ownership/recovery decision before persistence changes.

Repository interfaces live in `core/domain`, implementations in `core/data`.
The current database source defines its version and migrations, with destructive
fallback for unsupported paths. Existing entity fields retain yards, inches, grains, and legacy velocity
metadata; do not reinterpret old records as SI. See the
[unit contract](unit-system.md), [settings](../features/settings-prefs.md), and
APP-02/APP-03 for cross-store consistency and migration. Inspect databases from
a consistent snapshot; a live main SQLite file alone may omit journal/WAL state.
