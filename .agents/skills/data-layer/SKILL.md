---
name: data-layer
description: Use when changing persistence, Room entities, DAOs, database version or migrations, exported schemas, typed JSON DataStore settings or serializers, repositories, coroutine dispatchers, or active-session lifetime.
---

# data-layer

Modules: :core:database, :core:network, :core:hardware-ports, :core:data, :core:domain, :core:model, :core:preferences-data, :app:shared
Implementation packages: com.eli.ballisticspec.data (:core:database Room KMP v14, repositories, & Metro `DatabaseBindings`; :core:network Ktor OpenMeteoWeatherDataSource & Metro `NetworkBindings`; :core:data Android hardware, sensor, ML Kit/EXIF scanner, image files, DataStore settings, appearance adapter, and Metro `AndroidDataBindings`), com.eli.ballisticspec.core.database (:core:database SQLite drivers/helpers), com.eli.ballisticspec.core.network (:core:network WeatherHttpClient & CompressedTextEnvelope), com.eli.ballisticspec.domain (:core:domain `DefaultActiveSessionRepository`, `CoroutinesQualifiers`, & `CoroutinesBindings`), and com.eli.ballisticspec.shared (:app:shared `SharedAppGraph` & `IosAppGraph`). API package names may differ; module ownership defines boundaries.

Read the [OKF contract](../../../docs/architecture/data-layer.md) and [agent workflow](../../../docs/agent-workflows.md) before editing. The contract records current shipped behavior; open APP requirements remain in the central register.

## Entry points

- Database, migrations, and builder: [TargetDatabase.kt](../../../core/database/src/commonMain/kotlin/com/eli/ballisticspec/data/database/TargetDatabase.kt), [SectorEntities.kt](../../../core/database/src/commonMain/kotlin/com/eli/ballisticspec/data/entity/SectorEntities.kt); exported schemas in `core/database/schemas/`.
- Network & weather transport: [OpenMeteoWeatherDataSource.kt](../../../core/network/src/commonMain/kotlin/com/eli/ballisticspec/data/weather/OpenMeteoWeatherDataSource.kt), [WeatherHttpClient.kt](../../../core/network/src/commonMain/kotlin/com/eli/ballisticspec/core/network/WeatherHttpClient.kt), [CompressedTextEnvelope.kt](../../../core/network/src/commonMain/kotlin/com/eli/ballisticspec/core/network/CompressedTextEnvelope.kt).
- Settings store and serializer: [OfflineFirstUserSettingsRepository.kt](../../../core/data/src/main/java/com/eli/ballisticspec/data/repository/OfflineFirstUserSettingsRepository.kt).
- Android appearance adapter: [AndroidAppearancePreferencesRepository.kt](../../../core/data/src/main/java/com/eli/ballisticspec/data/repository/AndroidAppearancePreferencesRepository.kt). Portable appearance store: [AppearancePreferencesStore.kt](../../../core/preferences-data/src/commonMain/kotlin/com/eli/ballisticspec/core/preferences/data/AppearancePreferencesStore.kt) and [AppearancePreferencesSerializer.kt](../../../core/preferences-data/src/commonMain/kotlin/com/eli/ballisticspec/core/preferences/data/AppearancePreferencesSerializer.kt).
- In-memory active session repository & Metro qualifiers: [DefaultActiveSessionRepository.kt](../../../core/domain/src/commonMain/kotlin/com/eli/ballisticspec/domain/repository/DefaultActiveSessionRepository.kt) (`@SingleIn(AppScope::class) @ContributesBinding(AppScope::class) @Inject`) and [CoroutinesQualifiers.kt](../../../core/domain/src/commonMain/kotlin/com/eli/ballisticspec/domain/di/CoroutinesQualifiers.kt).
- Bindings, dispatchers, and application scope: Metro `@BindingContainer`s [CoroutinesBindings.kt](../../../core/domain/src/commonMain/kotlin/com/eli/ballisticspec/domain/di/CoroutinesBindings.kt), [DatabaseBindings.kt](../../../core/database/src/commonMain/kotlin/com/eli/ballisticspec/data/di/DatabaseBindings.kt), [NetworkBindings.kt](../../../core/network/src/commonMain/kotlin/com/eli/ballisticspec/data/di/NetworkBindings.kt), [AndroidDataBindings.kt](../../../core/data/src/main/java/com/eli/ballisticspec/data/di/AndroidDataBindings.kt), and iOS graph [IosAppGraph.kt](../../../app/shared/src/iosMain/kotlin/com/eli/ballisticspec/shared/IosAppGraph.kt).

## Action constraints

- Keep application repository interfaces and the in-memory `DefaultActiveSessionRepository` in `:core:domain` (`commonMain`), Room KMP persistence in `:core:database`, Ktor weather/envelopes in `:core:network`, hardware ports in `:core:hardware-ports`, and Android DataStore/hardware/DI bindings in `:core:data`. The shared appearance contract belongs to `:core:preferences-domain`.
- The shared `:core:hardware-ports` module owns [image acquisition](../../../core/hardware-ports/src/commonMain/kotlin/com/eli/ballisticspec/domain/repository/ImageAcquisitionRepository.kt), [image file](../../../core/hardware-ports/src/commonMain/kotlin/com/eli/ballisticspec/domain/repository/ImageFileRepository.kt), [document scanner](../../../core/hardware-ports/src/commonMain/kotlin/com/eli/ballisticspec/domain/scanner/DocumentScannerEngine.kt), and [device sensor](../../../core/hardware-ports/src/commonMain/kotlin/com/eli/ballisticspec/domain/sensor/DeviceSensorRepository.kt) ports. Android retains the platform implementations in `:core:data`.
- Verify that production feature classpaths exclude `:core:data`, `:core:database`, `:core:network`, and `:core:preferences-data` with `verify_module_boundaries.ps1`.
- Inject `@IoDispatcher` / `@DefaultDispatcher` / `@ApplicationScope` (`CoroutinesQualifiers.kt`) in Metro-injected `:core:domain` and `:core:data` classes; do not consume unqualified `CoroutineDispatcher` binding in new code.
- Schema 12 is the first preserved baseline. Zero-user development databases 1-11 are disposable; only those source versions permit destructive recreation. Do not extend allowlist automatically when bumping schema. New versions require explicit migrations and baseline-to-next recovery tests.
- `TargetDao` keeps explicit ID lookup plus `INSERT` and `UPDATE` with `OnConflictStrategy.ABORT`; never use `@Upsert` or `REPLACE` (`REPLACE` cascade-deletes referencing timer rows, and `@Upsert` can swallow secondary `normalizedProfileTitle` uniqueness collisions).
- Additive `UserSettings` fields require Kotlin defaults; corrupt `user_settings.json` is replaced with defaults by corruption handler.
- Use the Android writer's atomic transform for appearance-only updates to the full record. The independent portable v1 store uses the caller's lifetime, preserves unknown v1 fields and rejects writes to unreadable or unsupported files.
- Never reinterpret stored yards/inches/grains/legacy velocity values as SI (APP-03).
- `AddEditProfileViewModel` never deletes local image files on Save, replacement/removal, Discard, or Reset: URI strings do not prove exclusive ownership, and `TargetHistoryEntity` or sibling `UserProfile` records may share them; see [data layer contract](../../../docs/architecture/data-layer.md).
- On iOS (`app/shared/src/iosMain/...` and `BallisticSpecSharedBridge`), keep `TargetDatabase` and `user_settings.json` in `Application Support` under standard OS backup, and apply `NSURLIsExcludedFromBackupKey = true` to scratch photo/camera caches (`IosImageAdapters.kt`) and perspective scans (`AppleScannerAndAudioDrivers.swift`).
- Inspect devices with `query_db.ps1` (consistent backup or `-Snapshot`), never a copied live database file.

## Checklist: database version bump

1. Update entity, increment `version`, write `MIGRATION_n_(n+1)`, and register in `addMigrations`.
2. Build once so Room exports `n+1.json`; keep schema with change (Gradle/schemas remain read-only during documentation tasks).
3. Add file-backed migration coverage from preserved baseline using `MigrationTestHelper` or Room fixture (`ProfileNameMigrationTest` covers schema 12 to 13, including invalid/conflicting name refusal; `TargetDatabaseMigrationTest` covers reopen, disposable versions, and newer-version refusal; versions 1-11 recovery not required per zero-user policy under APP-18).
4. Update contract and APP-03 if stored units or metadata change.

## Verification

Review APP-01 through APP-03 and APP-18; migration/draft changes require compatibility, recovery, and failure tests:
- `& ./scripts/agent/run_test.ps1 -Class TargetDatabaseMigrationTest -q`
- `& ./scripts/agent/run_test.ps1 -Class OfflineFirstUserSettingsRepositoryTest -q`
- For the production delegate migration fixtures, set `KMP_MIGRATION_FIXTURE_DIR` to a fresh evidence directory and `KMP_MIGRATION_INITIALIZED` to `true` or `false`. Run each named fixture in its own JVM. Run `ProductionSettingsMigrationFirstOpenTest` to completion before `ProductionSettingsMigrationSecondOpenTest`, sharing only that scenario's snapshot directory.
- `& ./scripts/agent/run_test.ps1 -Class DefaultActiveSessionRepositoryTest -q`
- Metro DI verification: `& ./scripts/agent/run_test.ps1 -Module :core:database -Class com.eli.ballisticspec.data.di.DatabaseBindingsMetroTest`, `-Module :core:network -Class com.eli.ballisticspec.data.di.NetworkBindingsMetroTest`, `-Module :core:data -Class com.eli.ballisticspec.data.di.AndroidDataMetroGraphTest`, and `-Module :app:shared -Class com.eli.ballisticspec.shared.SharedAppGraphContractTest`.
- DAO on device: `& ./scripts/agent/run_test.ps1 -Kind instrumentation -Module :app:androidApp -Class com.eli.ballisticspec.data.dao.TargetDaoTest`

Optional supplements when installed (local OKF contracts take precedence): room-migrations-and-schemas, android-data-layer.

Verification selection and readiness follow the [canonical change policy](../../../docs/agent-workflows.md#proportionate-change-verification).
