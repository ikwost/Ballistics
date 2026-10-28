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
  - resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/repository/ImageAcquisitionRepository.kt
  - resource: ../../core/data/src/main/java/com/eli/ballisticspec/data/repository/AndroidImageAcquisitionRepository.kt
  - resource: ../../core/data/src/main/java/com/eli/ballisticspec/data/util/TargetImageFileHelper.kt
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
`ImageAcquisitionRepository` crosses this boundary using URI strings and a nullable
`CameraTempImage` with separate file and capture URI strings. Its factory-created
Android adapter delegates `TargetImageFileHelper`: stream/descriptor/asset/file
fallback order, requested prefixes, original URI on empty/unreadable input and
nullable camera failure stay unchanged. This acquisition policy is distinct from
the existing `ImageFileRepository` result/error and deletion policy. No cleanup
or exclusive image ownership is added. AndroidX FileProvider's POSIX path handling
prevents real provider mapping in the Windows host tests; labelled provider-boundary
fixtures do not certify Android camera integration.

`DataModule` owns the lazy singleton Android device sensor, Open-Meteo weather and
BLE repositories. Their constructors and BLE named `ApplicationScope` are
unchanged; assembling or resolving these bindings does not start collection,
scanning or weather fetches. Feature modules retain only domain-facing bindings.
The [module gate](../../scripts/agent/verify_module_boundaries.ps1) checks source
references and actual production variant graphs separately from runtime DI tests.

Schema 12 is the first preserved baseline; current schema 13 registers an explicit
12-to-13 migration for normalized profile-name keys. Under the explicitly authorized
zero-user pre-release policy, source versions 1-11 are disposable and may be
destructively recreated with all tables dropped. The fixed allowlist excludes
12 and every later version; there is no blanket destructive fallback or legacy
3-to-12 migration chain. An unknown newer database is refused. Future schema
bumps require an explicit migration and real baseline-to-next recovery coverage.
Historical exported schema JSON remains unchanged; keeping it does not promise
recovery from disposable development databases. The native file policy tests
exercise recreation/refusal and current-schema reopening. The additional
[profile-name migration tests](../reports/profile-name-uniqueness.md) recover real exported
schema-12 records into 13 and preserve the original database on duplicate/invalid
name refusal. Future version bumps still require their own recovery coverage.
See the [policy checkpoint](../reports/database-prerelease-policy.md).
The data module binds IO and Default dispatchers by name and also registers an
unqualified IO `CoroutineDispatcher`. Existing entity fields retain yards, inches, grains, and legacy velocity
metadata; do not reinterpret old records as SI. See the
[unit contract](unit-system.md), [settings](../features/settings-prefs.md), and
APP-02/APP-03 for cross-store consistency and migration. Inspect databases from
a consistent snapshot; a live main SQLite file alone may omit journal/WAL state.


## Final nondevice integration checkpoint, 2026-10-19

The [qualified partial-save checkpoint](../audits/math/reference/partial-save-green-v1/report.md)
records accepted sequential partial completion with reported failure and safe
retry through existing stores. Relevant Settings, Target, Shot Timer and
Favorites callers handle results, including nested Save/Delete paths. Global
velocity conversion preflights representability before writes and preserves
stored velocity tags and existing valid Float formatting. This does not make
cross-store updates atomic or restore completed earlier writes.

Focused evidence is45 unique passing cases across source versions,52 successful
executions; protection is248 cases with246 PASS and2 raw FAIL, full_green=false.
Stable retry identity, owned-success consumption and observed active-identity
snapshots have bounded desktop coverage. The withdrawn before-Init oracle is
separate from the OPEN already-started image-delete API limitation. Same-ID
reselection, wider races, durable recovery and physical deletion are not proven.

## Favorites image retention supersession, 2026-10-20

The [image safety repair](../reports/favorites-image-retention-repair.md) supersedes the
older OPEN Favorites cleanup-admission finding above. Save and Discard no longer
submit destructive cleanup for form image URIs; Reset retains them as well.
Arbitrary URI strings do not establish exclusive temporary-file ownership.
Seven named host suites pass 121 tests, including six real-file cases and an
explicit-delete boundary control. This prevents the Favorites admission race;
it does not revoke already accepted repository deletes. Unused cache files may
accumulate and Android can still evict cached photos. Durable storage and safe
garbage collection remain separate work. Original failed results remain historical.
## File-backed storage reopen checkpoint, 2026-10-20

[Storage verification](../reports/persistence-reopen-verification.md) adds eight real-file
host persistence cases; four named suites pass 17 unique tests including existing
protection. Native Room close/reopen preserves complete tagged profile records,
selection, edits and deletion fallback. Independently closed/recreated typed JSON
DataStore scopes preserve settings through the actual repository/serializer.
The public Context constructor is unchanged; an internal DataStore constructor
provides testability. Android process death, production delegate lifecycle,
SharedPreferences migration, old Room migrations and photo bytes remain unverified.
This is bounded host storage evidence, not cross-store atomicity or device closure.

## Profile-name integrity checkpoint, 2026-10-20

[Normalized profile-name uniqueness](../reports/profile-name-uniqueness.md) is implemented
in schema 13, with an explicit non-destructive 12-to-13 migration. This supersedes
earlier pending migration/uniqueness statements in this document. Seven host suites
pass 42 cases. Destructive source versions remain 1-11. Android process death,
production DataStore delegate lifecycle and broader device testing remain separate.
