---
name: data-layer
description: Use when changing persistence, Room entities, DAOs, database version or migrations, exported schemas, typed JSON DataStore settings or serializers, repositories, coroutine dispatchers, or active-session lifetime.
---

# data-layer

Modules: :core:data, :core:domain, :core:model
Implementation package: com.eli.ballisticspec.data. API package names may differ; module ownership defines boundaries.

Read the [OKF contract](../../../docs/architecture/data-layer.md) and [agent workflow](../../../docs/agent-workflows.md) before editing. The contract records current shipped behavior; open APP requirements remain in the central register.

## Entry points

- Database, migrations and builder: [TargetDatabase.kt](../../../core/data/src/main/java/com/eli/ballisticspec/data/database/TargetDatabase.kt), [SectorEntities.kt](../../../core/data/src/main/java/com/eli/ballisticspec/data/entity/SectorEntities.kt); exported schemas in `core/data/schemas/`.
- Settings store and serializer: [OfflineFirstUserSettingsRepository.kt](../../../core/data/src/main/java/com/eli/ballisticspec/data/repository/OfflineFirstUserSettingsRepository.kt).
- Bindings, dispatchers and application scope: [DataModule.kt](../../../core/data/src/main/java/com/eli/ballisticspec/data/di/DataModule.kt).

## Action constraints

Keep repository interfaces in core/domain and implementations in core/data. Preserve declared stored units and use consistent DB snapshots.

- Inject `named("IoDispatcher")` / `named("DefaultDispatcher")`; do not consume the unqualified `CoroutineDispatcher` binding in new code.
- Schema 12 is the first preserved baseline. Zero-user development databases 1-11 are explicitly disposable; only those source versions permit destructive recreation. Do not extend that fixed allowlist automatically when bumping the schema. New versions require an explicit migration and real baseline-to-next recovery tests.
- Additive `UserSettings` fields need Kotlin defaults; a corrupt `user_settings.json` is replaced with defaults by the corruption handler.
- Never reinterpret stored yards/inches/grains/legacy velocity values as SI (APP-03). `AddEditProfileViewModel` never deletes local image files on Save, replacement/removal, Discard, or Reset: URI strings do not prove exclusive ownership, and `TargetHistoryEntity` or sibling `UserProfile` records may share them. See the [image-retention repair](../../../docs/reports/favorites-image-retention-repair.md).
- Inspect devices with `query_db.ps1` (consistent backup or `-Snapshot`), never a copied live database file.

## Checklist: database version bump

1. Change the entity, increment `version`, write `MIGRATION_n_(n+1)` and add it to `addMigrations`.
2. Build once so Room exports `n+1.json`; keep the schema with the change. Gradle and schema files are read-only during documentation tasks.
3. Add real file-backed migration/recovery coverage from the preserved baseline, using `MigrationTestHelper` or an equivalent actual Room fixture. `ProfileNameMigrationTest` covers actual exported schema 12 to current schema 13, including unchanged-data refusal for invalid/conflicting names. `TargetDatabaseMigrationTest` separately covers current reopen, disposable versions and unknown-newer refusal. Future version bumps need their own recovery cases. Recovery from disposable development versions 1-11 is not required under the zero-user policy (APP-18).
4. Update the contract and APP-03 if stored units or metadata change.

## Verification

Review APP-01 through APP-03 and APP-18. Migration or draft changes need compatibility, recovery, and failure-path tests.

- `& ./scripts/agent/run_test.ps1 -Class TargetDatabaseMigrationTest -q`
- `& ./scripts/agent/run_test.ps1 -Class OfflineFirstUserSettingsRepositoryTest -q`
- `& ./scripts/agent/run_test.ps1 -Class DefaultActiveSessionRepositoryTest -q`
- DAO on device: `& ./scripts/agent/run_test.ps1 -Kind instrumentation -Module :app -Class com.eli.ballisticspec.data.dao.TargetDaoTest`

Optional supplements when installed (local OKF contracts take precedence): room-migrations-and-schemas, android-data-layer.
