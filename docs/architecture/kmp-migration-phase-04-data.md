---
type: Migration Phase
title: KMP phase 4 — Bridge Android preferences and add portable storage
description: Connects the shared preferences domain to the original Android writer and an independently owned portable DataStore file.
tags: [migration, kotlin-multiplatform, persistence, datastore]
sources:
  - resource: kmp-migration-plan.md
  - resource: ../../core/data/src/main/java/com/eli/ballisticspec/data/repository/OfflineFirstUserSettingsRepository.kt
  - resource: ../../core/data/src/main/java/com/eli/ballisticspec/data/di/DataModule.kt
  - resource: ../../core/data/src/main/java/com/eli/ballisticspec/data/database/TargetDatabase.kt
  - resource: ../../core/data/schemas/com.eli.ballisticspec.data.database.TargetDatabase/14.json
  - resource: ../../core/data/src/test/java/com/eli/ballisticspec/data/repository/OfflineFirstUserSettingsPersistenceTest.kt
  - resource: data-layer.md
status: draft
---

# Phase 4 — Bridge Android preferences and add portable storage

[Master plan](kmp-migration-plan.md) · [Previous phase](kmp-migration-phase-03-domain.md) · [Next phase](kmp-migration-phase-05-navigation.md)

## Goal and archive guidance

Use the same appearance repository interface in Android and iOS while preserving the Android store and all Room invariants. `common/multiplatform-ktor-sqldelight` lines 266–326 and 963–1009 demonstrates platform factories and platform composition. The example's database library is illustrative. `common/multiplatform-add-dependencies` and `common/multiplatform-connect-to-apis` provide the variant and interface guidance. `ios/multiplatform-ios-dependencies` lines 3–11 describes access to platform SDK APIs. [DataStore KMP setup](https://developer.android.com/kotlin/multiplatform/datastore) · [OkioSerializer API](https://developer.android.com/reference/kotlin/androidx/datastore/core/okio/OkioSerializer)

## Preconditions

Record variant resolution for `androidx.datastore:datastore-core:1.3.0`, `androidx.datastore:datastore-core-okio:1.3.0`, and the direct compatible `com.squareup.okio:okio` version on Android and both Apple targets. Verify the persisted file result using the pinned versions. Preserve the app's existing `androidx.datastore:datastore` dependency. Fixture storage uses a temporary file per test and ownership is closed between writers.

## Work order and files

Proposed module build file.

```text
core/preferences-data/build.gradle.kts
```

1. Include `:core:preferences-data` and register it in `llms.txt`. Configure its module build file with the paired plugins, serialization, and common dependencies on the preferences model/domain, Coroutines, serialization JSON, DataStore core/core-okio and Okio. Add the DataStore aliases in `gradle/libs.versions.toml` with `version.ref = "datastore"`. Pin the qualified Okio version explicitly. The Android variant participates in host tests. Production Android keeps its existing writer.
2. Add `AppearancePreferencesStore.kt`, `AppearancePreferencesSerializer.kt`, and `DataStoreAppearancePreferencesRepository.kt` in `core/preferences-data/src/commonMain/kotlin/com/eli/ballisticspec/core/preferences/data/`. Use `DataStoreFactory` with `OkioStorage` and `OkioSerializer`. Inject the filesystem, an absolute app-owned path, the owner scope and context through the composition root. Build one store per path. Use `updateData` to compute one change against the current record. Close by canceling and joining the owner job, then release ownership of the path before reopen.
3. Define the separate iOS filename `appearance_preferences.json`. Version 1 stores explicit, stable theme codes `system`, `light` and `dark`, and either the designated `system` language code or a stable `AppLanguage.code`. Use a versioned DTO so Kotlin enum names and Swift enum cases can evolve independently of this file. An absent file yields system appearance and language. Classify decoding failure separately from file access errors and unsupported future versions. A future schema version must fail without replacing the bytes. Keep any corruption replacement policy explicit and covered by a separate fixture. Test invalid data through the real `DataStore` read path.
4. Add `AndroidAppearancePreferencesRepository.kt` in `core/data/src/main/java/com/eli/ballisticspec/data/repository/`, with direct `:core:preferences-model` and `:core:preferences-domain` dependencies in the Android data build script. Map `UserSettingsRepository.userSettings` to appearance state and suppress duplicate projections if the flow emits unrelated changes. For each write, use the original repository's `updateSettings` transform to update just the named field. A language update preserves an existing Android-specific theme. Unrelated fields and ordered lists survive intact. Add the passive singleton binding to `core/data/src/main/java/com/eli/ballisticspec/data/di/DataModule.kt` against the original `UserSettingsRepository`.
5. Add the shared domain test dependency to `app/build.gradle.kts` as `testImplementation` so `AppModuleRuntimeGraphTest` can assert that the adapter resolves as a singleton and does so passively in the app graph. The file-backed and repository-adapter tests own actual persistence and observation checks. Android feature implementations continue to exclude `:core:data` from their production classpaths.
6. Add `AppearancePreferencesPersistenceTest.kt` under `core/preferences-data/src/commonTest/kotlin/com/eli/ballisticspec/core/preferences/data/`, with any needed test-only paths supplied by platform test fixtures or a qualified temporary/fake filesystem library. Add `AndroidAppearancePreferencesRepositoryTest.kt` to the existing Android data host test tree under the adapter's package. Verify bidirectional observation of writes between both Android views of the record, preservation of unrelated fields, expected failure and cancellation, and concurrency of two independent field updates. Verify reopen, format versions, missing files, malformed bytes and I/O errors in the portable store.

## Preservation and classification

| Existing path or behavior | Candidate requirement |
| --- | --- |
| `user_settings.json` and `ballistic_user_settings_prefs` | Keep the Android context delegate, migration key checks, serializer flags, locale-sensitive defaults, corruption handler and store scope. The existing file-backed persistence test constructs its own `DataStoreFactory` and does not establish production delegate migration coverage. If a future candidate modifies that delegate, require an isolated legacy fixture through the production constructor before proceeding. |
| Room v9–v14 exports | Entire `core/data/schemas` path matches the comparison revision. Room v14 identity is `080e46ee8b5dd1ee4754118cb8719e94`. The reviewed `14.json` SHA-256 is `61eafe0f7d574ebffe364f316c96853348ab487fdce0151652765e2538fe45b5`. |
| `TargetDatabaseMigrationTest` | Keep its original driver and `openHelper` fixture. Preserve file-backed reopen, 12→14 and 13→14 preservation, the legacy reset allowlist, and newer-version refusal. |
| `ProfileNameMigrationTest` | Preserve accepted and rejected v12→13 migration behavior and its fixture identity. Versions 9–11 are historical exports within the existing reset policy. |
| Portable store | One writer per absolute path, standalone iOS file, stable format, typed parser errors, canceled writes remain canceled, and storage failure remains observable. Construction and graph resolution have no eager hardware or network side effects. |

Room's official KMP guidance describes `@ConstructedBy` and `BundledSQLiteDriver` for a database with a portable schema. This plan keeps the current Room store in its Android owner and uses DataStore for the iOS settings slice. [Room KMP documentation](https://developer.android.com/kotlin/multiplatform/room) · [DataStore KMP documentation](https://developer.android.com/kotlin/multiplatform/datastore)

## Gate and rollback

Run the [mandatory Android gate](kmp-migration-plan.md#mandatory-android-gate-for-every-phase), including both Room tests and the expanded app runtime graph test, and run resolved boundaries plus the following. Check that the portable storage module executes its own Android host and Native tests even without an Android production edge.

```powershell
git diff --exit-code origin/master -- core/data/schemas
Get-FileHash -Algorithm SHA256 -LiteralPath 'core/data/schemas/com.eli.ballisticspec.data.database.TargetDatabase/14.json'
& .\scripts\agent\run_test.ps1 -Module :core:data -Class 'com.eli.ballisticspec.data.repository.OfflineFirstUserSettingsPersistenceTest' -q
& .\scripts\agent\run_test.ps1 -Module :core:data -Class 'com.eli.ballisticspec.data.repository.OfflineFirstUserSettingsRepositoryTest' -q
& .\scripts\agent\run_test.ps1 -Module :core:data -Class 'com.eli.ballisticspec.data.repository.AndroidAppearancePreferencesRepositoryTest' -q
& .\scripts\agent\run_test.ps1 -Module :core:preferences-data -Class 'com.eli.ballisticspec.core.preferences.data.AppearancePreferencesPersistenceTest' -q
```

```bash
./gradlew :core:preferences-data:compileKotlinIosArm64 :core:preferences-data:compileKotlinIosSimulatorArm64 --console=plain
./gradlew :core:preferences-data:iosSimulatorArm64Test --tests 'com.eli.ballisticspec.core.preferences.data.AppearancePreferencesPersistenceTest' --console=plain
```

Exit when Android uses one original writer and both platform-specific sets prove the new contract. Roll back the adapter and test-only app edge together when needed. The independent portable backend can be reverted separately before the Apple host consumes it. Keep real Android and iOS data owned by the user intact.
