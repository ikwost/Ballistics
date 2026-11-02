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

- **Persistence Tiers ([ADR-003](ADR-003-data-layer.md)):**
  - **Relational Store:** Room `target_analysis_database` (`TargetDatabase`) persists saved profiles, completed target summaries, timer records, and the sector/stage/target-card/entry hierarchy used by [Match Management](../features/match-management.md).
  - **Preferences Store:** Typed DataStore with `kotlinx.serialization` JSON in `user_settings.json` (`OfflineFirstUserSettingsRepository`; not Protobuf).
  - **Stored Units & Inspection:** Entities retain yards, inches, grains, and legacy velocity metadata—never reinterpret old records as SI ([unit contract](unit-system.md), [settings](../features/settings-prefs.md), `APP-02`/`APP-03`). Always inspect device DBs via consistent snapshots (`query_db.ps1`), as copying a live main SQLite file alone omits journal/WAL state.
- **Active Session Lifetime (`APP-01`):** `DefaultActiveSessionRepository` is a Koin singleton holding process-local calibration in `MutableStateFlow`, while `TargetDomainStateHolder` owns groups/image state in the [Target Analysis](../features/target-analysis.md) ViewModel (only a transient UI subset uses `SavedStateHandle`). ViewModel retention, recreation, and OS process death have distinct recovery outcomes, and saving a target summary does not reset the active session ([requirements register](implementation-status.md)).
- **Domain Interfaces, Hardware Bindings & Image Acquisition (`APP-17`):**
  - Repository interfaces live in `core/domain` and implementations in `core/data` (verified by [verify_module_boundaries.ps1](../../scripts/agent/verify_module_boundaries.ps1)). `DataModule` binds named `IoDispatcher` and `DefaultDispatcher` (plus a legacy unqualified IO `CoroutineDispatcher`) and registers lazy singleton Android sensor, Open-Meteo weather, and BLE (`ApplicationScope`) repositories that do not start collection/scanning/network calls on resolution.
  - `ImageAcquisitionRepository` uses URI strings and nullable `CameraTempImage` (separate file and capture URI strings); `AndroidImageAcquisitionRepository` delegates `TargetImageFileHelper` (preserving stream/descriptor/asset/file fallback order, prefixes, original URI on empty/unreadable input, and nullable camera failure, distinct from `ImageFileRepository` deletion policy). POSIX path handling in AndroidX `FileProvider` prevents real provider mapping in Windows host tests.
- **Database Schema & Pre-Release Migration Policy (`APP-18`):**
  - Schema `12` is the first preserved baseline; current schema `13` adds an explicit non-destructive `12 -> 13` migration for normalized profile-name uniqueness ([profile-name uniqueness](../reports/profile-name-uniqueness.md), 7 host suites / `42` PASS, recovering exported schema-12 records and preserving the DB on duplicate/invalid name refusal).
  - Under the [zero-user pre-release policy](../reports/database-prerelease-policy.md), only disposable development versions `1–11` permit destructive recreation (fixed allowlist; no legacy `3 -> 12` chain; unknown newer versions such as `14 -> 13` are refused). Future schema bumps require explicit migrations and real baseline-to-next recovery tests.

## Integration and safety checkpoints (`2026-10-19` – `2026-10-20`)

- **Sequential Partial-Save & Retry (`2026-10-19`, [partial-save report](../audits/math/reference/partial-save-green-v1/report.md)):** Settings, Target, Shot Timer, and Favorites callers handle sequential partial completion with reported failure and safe retry (`45` unique passing cases / `52` executions; protection suite `246/248` PASS, `2` raw FAIL, `full_green=false`). Global velocity conversion preflights representability before writes while preserving velocity tags and valid Float formatting (does not make cross-store updates atomic or roll back earlier writes; same-ID reselection, wider races, durable recovery, and physical deletion remain open).
- **Favorites Image Retention (`2026-10-20`, [image-retention repair](../reports/favorites-image-retention-repair.md)):** Supersedes the earlier open cleanup-admission race: Favorites Save, Discard, and Reset retain form image URIs instead of requesting file deletion (URI strings do not prove exclusive ownership; 7 host suites / `121` PASS including 6 real-file cases; unused cache files may accumulate and remain subject to OS cache eviction).
- **File-Backed Storage Reopen (`2026-10-20`, [persistence reopen verification](../reports/persistence-reopen-verification.md)):** Adds 8 real-file host persistence cases (4 suites / `17` unique PASS): native Room close/reopen preserves tagged profiles, active selection, edits, and deletion fallback; recreated typed JSON DataStore scopes preserve settings via an internal testable constructor (Android process death, production delegate lifecycle, and photo bytes remain separate).
