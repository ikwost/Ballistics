---
type: Architecture Guide
title: Data layer and session lifetime
description: Describes Room, typed JSON DataStore, and process-local active session state.
tags: [architecture, persistence, state]
sources:
  - id: target-database
    resource: ../../core/database/src/commonMain/kotlin/com/eli/ballisticspec/data/database/TargetDatabase.kt
  - resource: ../../core/database/src/commonMain/kotlin/com/eli/ballisticspec/data/dao/TargetDao.kt
  - resource: ../../core/data/src/main/java/com/eli/ballisticspec/data/repository/OfflineFirstUserSettingsRepository.kt
  - id: portable-settings
    resource: ../../core/preferences-data/src/commonMain/kotlin/com/eli/ballisticspec/core/preferences/data/PortableUserSettingsRepository.kt
  - id: ios-settings
    resource: ../../core/preferences-data/src/iosMain/kotlin/com/eli/ballisticspec/core/preferences/data/IosUserSettingsRepository.kt
  - id: ios-appearance-lifetime
    resource: ../../app/shared/src/iosMain/kotlin/com/eli/ballisticspec/shared/IosAppearanceSettings.kt
  - id: shared-appearance-graph
    resource: ../../app/shared/src/commonMain/kotlin/com/eli/ballisticspec/shared/SharedAppearanceGraph.kt
  - resource: ../../core/data/src/main/java/com/eli/ballisticspec/data/repository/AndroidAppearancePreferencesRepository.kt
  - resource: ../../core/preferences-data/src/commonMain/kotlin/com/eli/ballisticspec/core/preferences/data/AppearancePreferencesStore.kt
  - resource: ../../core/preferences-data/src/commonMain/kotlin/com/eli/ballisticspec/core/preferences/data/AppearancePreferencesSerializer.kt
  - resource: ../../core/domain/src/commonMain/kotlin/com/eli/ballisticspec/domain/repository/DefaultActiveSessionRepository.kt
  - resource: ../../core/domain/src/commonMain/kotlin/com/eli/ballisticspec/domain/di/CoroutinesBindings.kt
  - resource: ../../core/database/src/commonMain/kotlin/com/eli/ballisticspec/data/di/DatabaseBindings.kt
  - resource: ../../core/network/src/commonMain/kotlin/com/eli/ballisticspec/data/di/NetworkBindings.kt
  - resource: ../../core/data/src/main/java/com/eli/ballisticspec/data/di/AndroidDataBindings.kt
  - resource: ../../app/shared/src/commonMain/kotlin/com/eli/ballisticspec/shared/SharedAppGraph.kt
  - resource: ../../app/shared/src/iosMain/kotlin/com/eli/ballisticspec/shared/IosAppGraph.kt
  - id: ios-host-bridge
    resource: ../../app/shared/src/iosMain/kotlin/com/eli/ballisticspec/shared/IosHostBridge.kt
  - resource: ../../app/shared/src/iosMain/kotlin/com/eli/ballisticspec/shared/IosImageAdapters.kt
  - resource: ../../app/shared/src/iosMain/kotlin/com/eli/ballisticspec/shared/IosSensorAndBleAdapters.kt
  - resource: ../../app/shared/src/iosMain/kotlin/com/eli/ballisticspec/shared/IosScannerAndTimerAdapters.kt
  - resource: ../../core/database/src/commonMain/kotlin/com/eli/ballisticspec/data/entity/SectorEntities.kt
  - resource: ../../core/hardware-ports/src/commonMain/kotlin/com/eli/ballisticspec/domain/repository/ImageAcquisitionRepository.kt
  - resource: ../../core/hardware-ports/src/commonMain/kotlin/com/eli/ballisticspec/domain/repository/ImageFileRepository.kt
  - resource: ../../core/hardware-ports/src/commonMain/kotlin/com/eli/ballisticspec/domain/scanner/DocumentScannerEngine.kt
  - resource: ../../core/hardware-ports/src/commonMain/kotlin/com/eli/ballisticspec/domain/sensor/DeviceSensorRepository.kt
  - resource: ../../core/database/src/commonMain/kotlin/com/eli/ballisticspec/core/database/ForeignKeysEnforcingDriver.kt
  - resource: ../../core/database/src/commonMain/kotlin/com/eli/ballisticspec/core/database/SqliteNormalizedMigration.kt
  - resource: ../../core/network/src/commonMain/kotlin/com/eli/ballisticspec/core/network/TransportClient.kt
  - resource: ../../core/network/src/commonMain/kotlin/com/eli/ballisticspec/core/network/GzipCodec.kt
  - resource: ../../core/network/src/commonMain/kotlin/com/eli/ballisticspec/core/network/WeatherHttpClient.kt
  - resource: ../../core/network/src/commonMain/kotlin/com/eli/ballisticspec/core/network/CompressedTextEnvelope.kt
  - resource: ../../core/network/src/commonMain/kotlin/com/eli/ballisticspec/data/weather/OpenMeteoWeatherDataSource.kt
  - resource: ../../core/data/src/main/java/com/eli/ballisticspec/data/repository/AndroidImageAcquisitionRepository.kt
  - resource: ../../core/data/src/main/java/com/eli/ballisticspec/data/util/TargetImageFileHelper.kt
  - id: android-data-di
    resource: ../../core/data/src/main/java/com/eli/ballisticspec/data/di/AndroidDataBindings.kt
  - resource: ../../feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/TargetDomainStateHolder.kt
  - resource: ../../core/database/schemas/com.eli.ballisticspec.data.database.TargetDatabase/12.json
  - resource: ../../core/database/schemas/com.eli.ballisticspec.data.database.TargetDatabase/13.json
  - resource: ../../core/database/schemas/com.eli.ballisticspec.data.database.TargetDatabase/14.json
  - resource: ../../scripts/agent/verify_module_boundaries.ps1
  - resource: ../../scripts/agent/query_db.ps1
status: stable
---

# Data layer and session lifetime

- **Persistence Tiers ([ADR-003](ADR-003-data-layer.md), [MVI boundaries](mvi-architecture.md)):**
  - **Relational Store:** Room `target_analysis_database` (`TargetDatabase`) persists saved profiles, completed target summaries, timer records, and the sector/stage/target-card/entry hierarchy used by [Match Management](../features/match-management.md).
  - **Android Preferences Store:** `OfflineFirstUserSettingsRepository` supplies the existing Android DataStore for `user_settings.json`, including the SharedPreferences migration and corruption replacement. It delegates reads, atomic updates, and reset to `PortableUserSettingsRepository`. The passive `AndroidAppearancePreferencesRepository` adapter applies one appearance field through the same writer.
  - **Portable Full Settings:** `:core:preferences-data` owns the shared typed JSON codec, Okio serializer, and repository.[^portable-settings] The iOS factory uses `user_settings.json` in the app's Application Support directory with a caller-owned store scope.[^ios-settings] The shared app module assembles `SharedAppearanceEntryPoint` (`repository` and `setAppearancePreference`) and `IosAppearanceSettings` alongside `SharedAppGraph` and `IosAppGraph` / `IosAppGraphFactory` (binding `CoroutinesBindings`, `DatabaseBindings`, `NetworkBindings`, and `IosDataBindings` for iOS Application Support storage, keeping `AppScope` single-owner lifetime and closing Room SQLite connections only when opened in `close()`).[^shared-appearance-graph][^ios-appearance-lifetime] `IosHostBootstrap`, `IosSettingsBridge`, `IosTrajectoryBridge`, `IosFavoritesBridge`, `IosMatchBridge`, `IosSniperBridge`, `IosTargetBridge`, and `IosShotTimerBridge` wrap `IosAppGraphFactory` with live iOS adapters across all 6 `:core:hardware-ports` contracts (`IosImageFileRepository`, `IosImageAcquisitionRepository`, `IosCoreMotionSensorRepository` / `AppleMotionDriver`, `IosCoreBluetoothBleRepository` / `AppleBluetoothDriver`, `IosVisionKitDocumentScannerEngine` / `AppleDocumentScannerDriver`, and `IosAvAudioShotTimerController` / `AppleAudioShotTimerDriver` driving `ShotDetector`), with zero unimplemented hardware stubs remaining.[^ios-host-bridge] On iOS, `TargetDatabase` and `user_settings.json` remain in `Application Support` under standard OS backup, whereas scratch target photo/camera caches (`IosImageAdapters.kt`) and perspective scans (`AppleScannerAndAudioDrivers.swift`) explicitly set `NSURLIsExcludedFromBackupKey = true`. Windows verification covers Android host tests and iOS Kotlin `.klib` compilation; Apple framework linking and iOS Simulator testing run in `macos-15` CI (`.github/workflows/ios_ci.yml`), while physical iPhone sensor/camera/BLE/audio acceptance remains `NOT_RUN`.
  - **Portable Appearance Store:** `:core:preferences-data` owns a separate v1 JSON file through DataStore and Okio. The caller supplies the store-lifetime scope and joins its cancelled job before reopening the file. Read failures and unsupported future versions preserve the original bytes. Successful v1 edits retain additive fields.
  - **Stored Units & Inspection:** Entities retain yards, inches, grains, and legacy velocity metadata—never reinterpret old records as SI ([unit contract](unit-system.md), [settings](../features/settings-prefs.md), `APP-02`/`APP-03`). Always inspect device DBs via consistent snapshots (`query_db.ps1`), as copying a live main SQLite file alone omits journal/WAL state.
- **Active Session Lifetime (`APP-01`):** `DefaultActiveSessionRepository` is Metro-contributed (`@SingleIn(AppScope::class) @ContributesBinding(AppScope::class) @Inject`) in `:core:domain` holding process-local calibration in `MutableStateFlow`, while `TargetDomainStateHolder` owns groups/image state in the [Target Analysis](../features/target-analysis.md) ViewModel (only a transient UI subset uses `SavedStateHandle`). ViewModel retention, recreation, and OS process death have distinct recovery outcomes, and saving a target summary does not reset the active session ([requirements register](implementation-status.md)).
- **Domain Interfaces, KMP Persistence/Network & Hardware Bindings (`APP-17`):**
  - `:core:database` owns Room KMP `2.8.5` (`TargetDatabase` v14 with `@ConstructedBy`, SQLiteConnection migrations, all 7 entities, DAOs, `ShootingProfileMapper`, `OfflineFirst*Repository`, `SqliteNormalizedMigration`, `ForeignKeysEnforcingDriver` forwarding `hasConnectionPool`, and exported schemas `9.json`–`14.json`; Android retains framework/`AndroidSQLiteDriver` builders and iOS uses `BundledSQLiteDriver`).
  - `:core:network` owns Ktor `3.5.2` `OpenMeteoWeatherDataSource` (lazy `createTransportClient()`, `CancellationException` rethrow), `WeatherHttpClient`, `TransportErrorClassifier`, `GzipCodec`, and `CompressedTextEnvelope`.
  - `:core:hardware-ports` owns the 6 shared hardware/media port interfaces plus `BleGattPacketParser` (`BlePeripheralRepository`, `BleGattPacketParser`, `ImageAcquisitionRepository`, `ImageFileRepository`, `DocumentScannerEngine`, `DeviceSensorRepository`, `ShotTimerController`).
  - Application repository interfaces and the in-memory `DefaultActiveSessionRepository` live in `:core:domain` (`commonMain`, alongside `CoroutinesBindings`), while `:core:database` owns `DatabaseBindings`, `:core:network` owns `NetworkBindings`, and `:core:data` owns Android hardware, BLE, sensor, ML Kit/EXIF scanner, image-file, DataStore settings, appearance adapter, and Metro `AndroidDataBindings` (verified by [verify_module_boundaries.ps1](../../scripts/agent/verify_module_boundaries.ps1)). `CoroutinesBindings` provides `@IoDispatcher`/`@DefaultDispatcher`/`@ApplicationScope`, `DefaultActiveSessionRepository` is contributed in `:core:domain`, `DatabaseBindings` provides Room DAOs/`OfflineFirst*Repository`, `NetworkBindings` provides `Json`/lazy `OpenMeteoWeatherDataSource`, and `AndroidDataBindings` provides Android `TargetDatabase`, `UserSettingsRepository`, `AppearancePreferencesRepository`, and lazy singleton/factory Android hardware adapters without starting collection, scanning, or network calls on resolution.[^android-data-di]
  - `ImageAcquisitionRepository` uses URI strings and nullable `CameraTempImage` (separate file and capture URI strings); `AndroidImageAcquisitionRepository` delegates `TargetImageFileHelper` (preserving stream/descriptor/asset/file fallback order, prefixes, original URI on empty/unreadable input, and nullable camera failure, distinct from `ImageFileRepository` deletion policy). POSIX path handling in AndroidX `FileProvider` prevents real provider mapping in Windows host tests.

Room schema `12` is the first preserved baseline; `12 -> 13` adds normalized profile-name uniqueness (`TargetDao` uses explicit ID lookup plus `INSERT`/`UPDATE` with `ABORT`—never `@Upsert` or `REPLACE`—and preserves referencing timer rows); current schema `14` adds explicit non-destructive `13 -> 14` (`MIGRATION_13_14`) adding nullable `stageTimeLimitMillis INTEGER DEFAULT NULL` to `shot_timer_sessions` while keeping destructive recreation (`fallbackToDestructiveMigrationFrom(1..11)` with `dropAllTables = true`) strictly limited to pre-release versions `1–11` (`APP-18`).[^target-database] Future schema bumps must not auto-expand this `1–11` allowlist and require explicit migrations plus real file-backed baseline-to-next recovery tests under the zero-user pre-release policy (unknown newer versions such as `15 -> 14` are refused; no legacy `3 -> 12` chain).

## Integration and safety checkpoints (`2026-10-19` – `2026-10-20`)

Canonical persistence closure owner for [Favorites](../features/favorites-profiles.md), [Settings](../features/settings-prefs.md), and [MVI](mvi-architecture.md):
- **Sequential Partial-Save & Retry (`2026-10-19`):** Settings, Target, Shot Timer, and Favorites callers handle sequential partial completion with reported failure and safe retry (protection suite `246/248` PASS, `2` raw FAIL, `full_green=false`). Global velocity conversion preflights representability before writes while preserving velocity tags and valid `Float` formatting (does not make cross-store updates atomic or roll back earlier writes; same-ID reselection, wider races, durable recovery, and physical deletion remain open).
- **Favorites Image Retention (`2026-10-20`):** Favorites Save, Discard, and Reset retain form image URIs instead of requesting file deletion (URI strings do not prove exclusive ownership; unused cache files may accumulate and remain subject to OS cache eviction).
- **File-Backed Storage Reopen (`2026-10-20`):** Native Room close/reopen preserves tagged profiles, active selection, edits, and deletion fallback, and recreated typed JSON DataStore scopes preserve settings via an internal testable constructor (Android OS process death, production delegate lifecycle, and photo bytes remain separate).

[^target-database]: [TargetDatabase.kt](../../core/database/src/commonMain/kotlin/com/eli/ballisticspec/data/database/TargetDatabase.kt).
[^portable-settings]: [PortableUserSettingsRepository.kt](../../core/preferences-data/src/commonMain/kotlin/com/eli/ballisticspec/core/preferences/data/PortableUserSettingsRepository.kt).
[^ios-settings]: [IosUserSettingsRepository.kt](../../core/preferences-data/src/iosMain/kotlin/com/eli/ballisticspec/core/preferences/data/IosUserSettingsRepository.kt).
[^ios-appearance-lifetime]: [IosAppearanceSettings.kt](../../app/shared/src/iosMain/kotlin/com/eli/ballisticspec/shared/IosAppearanceSettings.kt).
[^shared-appearance-graph]: [SharedAppearanceGraph.kt](../../app/shared/src/commonMain/kotlin/com/eli/ballisticspec/shared/SharedAppearanceGraph.kt).
[^ios-host-bridge]: [IosHostBridge.kt](../../app/shared/src/iosMain/kotlin/com/eli/ballisticspec/shared/IosHostBridge.kt).
[^android-data-di]: [AndroidDataBindings.kt](../../core/data/src/main/java/com/eli/ballisticspec/data/di/AndroidDataBindings.kt).
