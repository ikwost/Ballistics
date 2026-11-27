---
type: Migration Plan
title: BallisticSpec Kotlin Multiplatform migration plan
description: Defines the reviewed sequence for sharing appearance settings with a native SwiftUI host while preserving the Android application.
tags: [architecture, migration, kotlin-multiplatform, verification]
sources:
  - resource: ../../settings.gradle.kts
  - resource: ../../gradle/libs.versions.toml
  - resource: ../../gradle/wrapper/gradle-wrapper.properties
  - resource: ../../gradle/gradle-daemon-jvm.properties
  - resource: mvi-architecture.md
  - resource: data-layer.md
  - resource: ui-navigation.md
  - resource: ../features/settings-prefs.md
  - resource: ../agent-workflows.md
status: draft
---

# BallisticSpec Kotlin Multiplatform migration plan

The target is the existing Android app and a native SwiftUI settings host that share appearance preferences, language identity, localized message keys, settings actions, and settings presentation logic. Android retains its Compose Material3 UI, Navigation3 shell, full settings model, Room database, and operational features. Firearm targeting, ballistics and WEZ, live-fire timing, related hardware integrations, and their data and exports stay within Android. The Swift framework surface consists of settings operations and plain settings values.

This is a proposal for implementation. The source baseline is `b3dd7cbfd6adea2e8df0bb660c796d24deae3378`, the observed `origin/master` when reviewed. It has 22 Gradle modules and no Apple host. The six proposed modules bring the total to 28. `iosApp` is an Xcode project. Phase 0 must qualify the build tuple before a production KMP module lands. [Settings contract](../features/settings-prefs.md) · [Architecture boundaries](mvi-architecture.md) · [Gradle settings](../../settings.gradle.kts)

## 1. Source-of-Truth Traceability Matrix

Start with `D:\multiplatform docs\index.yaml`. Resolve each `group/slug` through that group's `index.yaml`, read its `read_path`, and follow relevant `links_to`. The reviewed selection contains 44 entries from the prescribed reading paths and supporting references. Their `read_path` contents matched `sources.json` SHA-256 entries, and the selected catalog links resolved. Recheck the archive identity before substituting a newer copy. Preserve the original source and record the changed decision when updated evidence changes an instruction.

| Archive input | Review evidence |
| --- | --- |
| Root `index.yaml` | SHA-256 `ece824980db277b771eb09e1ccc57580101fd8d202c6bec4f9dc7aaf5496e837` |
| `sources.json` | Captured `2026-11-27T11:26:17.058486+00:00`, SHA-256 `b3b3c702d92f22cbb78018b942ca93e8dfc2652f3e1bfb5e49fe743bb14725e9` |
| Paths | Resolve `android/index.yaml`, `common/index.yaml`, and `ios/index.yaml` beneath the root. The phase files give exact IDs and local line anchors. Official links below supplement version and platform-specific questions. |

| Decision | Archive document IDs | Application to this repository |
| --- | --- | --- |
| Keep platform entry points and migrate incrementally | `android/migrate-from-android`, `android/multiplatform-integrate-in-existing-app`, `android/multiplatform-project-agp-9-migration`, `common/multiplatform-project-recommended-structure` | Keep `:app` on `com.android.application` and built-in Kotlin. Conventional Android libraries keep their variants. Qualify the paired KMP and Android-KMP plugins in a repo integration pilot. [AGP 9 migration](https://kotlinlang.org/docs/multiplatform/multiplatform-project-agp-9-migration.html) |
| Select source sets and hierarchy | `android/multiplatform-android-layout`, `android/multiplatform-android-dependencies`, `common/multiplatform-compatibility-guide`, `common/multiplatform-discover-project`, `common/multiplatform-hierarchy`, `common/multiplatform-dsl-reference` | Follow the Google plugin's single-variant `kotlin { android { ... } }` and `androidHostTest`/`androidDeviceTest`. Place platform dependencies in platform sets. Declaring both iOS targets creates their `iosMain` and `iosTest` intermediate sets. [Current Android plugin guide](https://developer.android.com/kotlin/multiplatform/plugin#migrate) |
| Resolve common dependencies and services | `common/multiplatform-add-dependencies`, `common/multiplatform-connect-to-apis`, `common/multiplatform-expect-actual`, `ios/multiplatform-ios-dependencies` | Check actual Gradle metadata and target variants. Inject an interface for storage and long-lived services. Keep platform libraries in platform scopes. Reserve `expect`/`actual` for a small primitive that truly requires compile-time platform binding. [Choosing a platform API boundary](https://kotlinlang.org/docs/multiplatform/multiplatform-connect-to-apis.html) |
| Keep the Android UI and share settings actions | `common/multiplatform-project-configuration`, `common/compose-multiplatform-new-project`, `common/multiplatform-upgrade-app`, `common/compose-viewmodel`, `common/compose-lifecycle`, `android/compose-android-only-components`, `common/compose-navigation-3` | Keep Android route resolution, `NavKey`, `NavDisplay`, screen previews, and lifecycle owners. Share an appearance presenter and its use case, with an explicitly owned scope and Swift observation. [Multiplatform ViewModel guidance](https://kotlinlang.org/docs/multiplatform/compose-viewmodel.html) |
| Keep Android resources and add native resolution | `common/compose-multiplatform-resources-setup`, `common/compose-multiplatform-resources-usage`, `common/compose-localize-strings`, `common/compose-regional-format`, `common/compose-rtl`, `common/compose-localization-tests` | Apply the locale, fallback, typed formatting, and RTL guidance. Keep centralized Android resources and choose native `.xcstrings` for the SwiftUI host. [Archive localization guidance](https://kotlinlang.org/docs/multiplatform/compose-localize-strings.html) · [Apple string catalogs](https://developer.apple.com/documentation/xcode/localizing-and-varying-text-with-a-string-catalog) |
| Split persistence and verification by target | `common/multiplatform-ktor-sqldelight`, `common/multiplatform-run-tests`, `common/multiplatform-publish-lib-setup`, `common/compose-test`, `common/github-actions-for-kmp` | Use the archive's platform construction pattern and common test layout. Adopt the pinned DataStore core/Okio APIs for the separate iOS preferences file. Keep Room and the Android writer in their existing owners. [DataStore KMP](https://developer.android.com/kotlin/multiplatform/datastore) |
| Build an umbrella and choose integration | `ios/multiplatform-ios-integration-overview`, `ios/multiplatform-direct-integration`, `ios/multiplatform-spm-local-integration`, `ios/multiplatform-spm-export`, `ios/multiplatform-spm-import`, `common/multiplatform-build-native-binaries` | Build a single static `Shared` framework for direct Xcode use. Package a two-slice release XCFramework separately. The planned ABI types live in `:shared`, so the explicit dependency-export allowlist is empty. [Direct Xcode integration](https://kotlinlang.org/docs/multiplatform/multiplatform-direct-integration.html) |
| Define Native API, SwiftUI ownership, and privacy | `ios/kmp-for-ios`, `ios/multiplatform-privacy-manifest`, `ios/compose-swiftui-integration`, `ios/compose-uikit-integration`, `common/quickstart` | Use Kotlin/Native's Objective-C bridge and Swift's Observation API. SwiftUI is the rendering boundary. The optional Compose controller-hosting examples are reference material for a different UI architecture. Inventory actual SDK and API use in the built host and framework. [Kotlin/Native Swift interoperability](https://kotlinlang.org/docs/native-objc-interop.html) · [Apple privacy manifest guide](https://developer.apple.com/documentation/bundleresources/privacy-manifest-files) |

### Four review iterations

Each iteration challenged the previous draft, checked the cited source or current repository, and tightened the implementation decision. Open findings stay visible as phase exit criteria.

| Iteration | Assumption challenged and evidence | Revision and remaining gate |
| --- | --- | --- |
| **1. Toolchain and source sets** | An isolated sample could qualify the checkout's AGP 9.5.3/Gradle 9.9.2/KGP 2.4.21 tuple. The archive's matrix excludes both the app's AGP/wrapper and the requested AGP 9.5.2. SDK 37.1 constrains the lower bound. Koin compiler 1.2.3 lists verification through Kotlin 2.4.20. The older layout page's test names differ from Google's plugin. | Establish two independent facts, documented support and observed candidate behavior. Make the real app consume a synthetic AAR. Treat AGP 9.3.1/Gradle 9.7.0 as a documented-overlap candidate. Verify effective KGP, SDK 37.1, plugin markers, KSP/Room and Koin, incremental builds, and Apple links. Phase 0 holds if an owner decision or gate is missing. |
| **2. Graph, data, and Android parity** | Moving the full settings ViewModel and repository would preserve behavior. PSI showed shared Android use-case callers, `SavedStateHandle`, one-shot message timing, and broader reset and synchronization. The file-backed test bypasses the production `SharedPreferencesMigration` delegate. `assembleDebug` misses modules with no app edge. | Keep Android's original store and ViewModel ownership. Add a two-field projection over atomic updates. Test empty, failed, concurrent, and canceled writes. Exercise unconsumed KMP modules directly. Preserve existing Android graph checks and add resolved KMP allowlists, including Native variants. |
| **3. Swift API and distribution** | A Swift consumer needs transitive exports and the task named `embedAndSignAppleFrameworkForXcode` embeds static code. Exact KGP source gates actual embedding/signing on dynamic frameworks. Exporting a common DTO dependency would widen the stable ABI. Swift `.environment` alone does not relocalize bundle-resolved strings. | Define UIKit-free bridge types only in `:shared`. Use an app-owned isolated iOS Koin graph and a cancellable SwiftUI observation boundary. Link the static framework from Xcode. Inspect both platform variants, the header, independent binary consumer, and localized bundle. |
| **4. Execution and evidence** | An exit-zero runner, successful app build, or arm64 artifact alone would prove completion. The runner hardcodes legacy test paths and reports process exit, CI excludes new host tasks by default, and both Apple slices share the same architecture. | Add routing and nonempty report checks before source moves. Gate each KMP project on its own host/Native tests. Require both Apple platform identities, signed archive evidence at release, and separate visual/device/behavior outcomes. Keep draft Markdown discoverable without changing the shipped contracts. |

### Toolchain and dependencies

| Item | Baseline | Review decision |
| --- | --- | --- |
| Toolchain | AGP `9.5.3`, Gradle `9.9.2`, Kotlin `2.4.21`, JDK and Android JVM target `21`, compile SDK `37.1`, target `37`, minimum `26` | Archive KGP range is AGP `8.5.2–9.3.1`, Gradle `7.6.3–9.7.0`, Xcode `26.4`. Google requires AGP `9.3.1` for SDK `37.1`, and AGP 9.3 requires Gradle `9.5.0` or later. The supported-range overlap for this SDK and Kotlin fixes AGP at `9.3.1` and Gradle in `9.5.0–9.7.0`. Actual compatibility with the app's catalog is a separate probe. [Kotlin compatibility](https://kotlinlang.org/docs/multiplatform/multiplatform-compatibility-guide.html#version-compatibility) · [SDK 37.1 minimum](https://developer.android.com/studio/releases#api-level-support) |
| Android compiler and UI | KSP `2.3.14`, Koin BOM `4.2.2` and compiler `1.2.3`, Compose BOM `2026.11.01`, Navigation3 `1.2.2`, Lifecycle `2.11.1` | Qualify the effective KGP selected for Android, current KSP/Room, Koin graph, and Compose AAR metadata. Keep existing Android owners and apply Koin's runtime DSL in shared code. [Koin compiler 1.2.3](https://github.com/InsertKoinIO/koin-compiler-plugin/releases/tag/1.2.3) |
| Portable runtime | Coroutines `1.11.0`, serialization `1.13.0`, immutable collections `0.5.2`, Turbine `1.2.1` | Resolve and compile variants before adding a dependency. The archive's serialization example uses `1.11.0`. Begin with Coroutines, Serialization and Kotlin Test. Adopt additional test libraries only where the tests use them. |
| Persistence | Room `2.8.5`, DataStore `1.3.0` | Preserve the Android driver, schema and migration fixtures. Resolve `datastore-core`, `datastore-core-okio` and a compatible direct Okio version for the separate settings store. |
| Android libraries and tests | Coil `3.6.3`, ZXing `3.5.4`, ML Kit scanner `16.0.0`, ExifInterface `1.4.2`, MockK `1.14.12`, Robolectric `4.18.1` | Keep their current platform scopes. A matching package name alone is insufficient evidence of a usable Native variant. |

## 2. Target Module Topology & Dependency Graph

`Android library` means `com.android.library` with the existing variants. `KMP + Android` means `org.jetbrains.kotlin.multiplatform` and `com.android.kotlin.multiplatform.library` with the Android library target, `iosArm64`, and `iosSimulatorArm64`. `Apple KMP` means KMP with the two iOS targets only. Plugin suffixes name existing compiler, serialization, Koin, or KSP plugins. `Feature base` names direct edges to `:core:navigation`, `:core:common`, `:core:model`, `:core:domain`, and `:core:ui`.

| Module | Target and extra plugins | Direct project edges |
| --- | --- | --- |
| `:app` | Android app, Compose compiler, serialization, Koin compiler | Seven existing core modules, seven feature implementations, `:feature:sniper:api`, and `:core:preferences-domain` for the runtime graph test |
| `:core:model` | Android library, serialization | `api(:core:preferences-model)` for public `AppLanguage` |
| `:core:common` | Android library | Android string and resource owner |
| `:core:domain` | Android library, serialization | `:core:model` |
| `:core:data` | Android library, serialization, Koin compiler, KSP | `:core:model`, `:core:common`, `:core:domain`, `:core:preferences-domain`, `:core:preferences-model` |
| `:core:designsystem` | Android library, Compose compiler | `:core:common` |
| `:core:ui` | Android library, Compose compiler, serialization | `:core:domain`, `api(:core:common)`, `api(:core:model)`, `api(:core:designsystem)` |
| `:core:navigation` | KMP + Android | No project dependency. Compose UI and BOM in `androidMain`. |
| `:feature:target:api` | Android library, serialization | None |
| `:feature:target:impl` | Android library, Compose compiler, serialization, Koin compiler | Feature base, own API, `:feature:ballistics:api`, `:core:data` for tests |
| `:feature:ballistics:api` | Android library, serialization | None |
| `:feature:ballistics:impl` | Android library, Compose compiler, serialization, Koin compiler | Feature base, own API, `:core:data` for tests |
| `:feature:favorites:api` | Android library, serialization | None |
| `:feature:favorites:impl` | Android library, Compose compiler, serialization, Koin compiler | Feature base, own API, `:core:data` for tests |
| `:feature:hitfactor:api` | Android library, serialization | `:core:navigation` |
| `:feature:hitfactor:impl` | Android library, Compose compiler, serialization, Koin compiler | Feature base, `:core:designsystem`, own API |
| `:feature:settings:api` | KMP + Android, serialization | None |
| `:feature:settings:impl` | Android library, Compose compiler, serialization, Koin compiler | Feature base, own API, `:core:preferences-model`, `:core:preferences-domain`, `:core:localization`, `:feature:settings:presentation` |
| `:feature:shottimer:api` | Android library, serialization | `:core:navigation` |
| `:feature:shottimer:impl` | Android library, Compose compiler, serialization, Koin compiler | Feature base, `:core:designsystem`, own API |
| `:feature:sniper:api` | Android library, serialization | `:core:navigation` |
| `:feature:sniper:impl` | Android library, Compose compiler, Koin compiler | Feature base, `:core:designsystem`, own API |
| **New** `:core:preferences-model` | KMP + Android, serialization | None |
| **New** `:core:localization` | KMP + Android | None |
| **New** `:core:preferences-domain` | KMP + Android | `api(:core:preferences-model)` |
| **New** `:core:preferences-data` | KMP + Android, serialization | `:core:preferences-domain`, `:core:preferences-model` |
| **New** `:feature:settings:presentation` | KMP + Android | `:core:preferences-domain`, `:core:preferences-model`, `:core:localization` |
| **New** `:shared` | Apple KMP, static `Shared` framework | `:core:preferences-data`, `:core:preferences-domain`, `:core:preferences-model`, `:core:localization`, `:feature:settings:api`, `:feature:settings:presentation`. Internal `implementation` edges. |

The Android application reaches the original writer through its existing feature and data graphs. The Android feature talks to a portable preferences interface and cannot resolve the Android data implementation on its production classpath. The iOS graph reaches its own portable backend. The data module's Android variant has direct test coverage. Production Android uses the adapter over its existing store. No production feature implementation depends on another feature implementation.

```mermaid
flowchart LR
    Android[Android app] --> AndroidUI[Android Settings ViewModel]
    Android --> AndroidData[Existing Android data and preferences adapter]
    AndroidUI --> Presenter[Shared settings actions and presentation]
    AndroidData --> Port[Shared preferences interface]
    Presenter --> Port
    Presenter --> Keys[String keys]
    Port --> Models[Portable preference models]
    SwiftUI[SwiftUI settings host] --> Umbrella[Shared framework façade]
    Umbrella --> Presenter
    Umbrella --> DataStore[Portable DataStore implementation]
    DataStore --> Port
```

## 3. JVM/Android-to-KMP Replacement Matrix

| Baseline coupling | Planned disposition and acceptance evidence |
| --- | --- |
| [UserSettings.kt](../../core/model/src/main/java/com/eli/ballisticspec/core/model/UserSettings.kt) contains `AppLanguage` alongside Android's larger persisted settings record. | Move only `AppLanguage` at the same package and serialization identity. Add a two-field common appearance projection. Verify old JSON, aliases, and defaults. |
| BigDecimal, `Locale.US`, JVM identifier generation, seeded random, Unicode normalization, weak references, Java streams, GZIP and Base64 are already used by model, domain, editors, and import/export code. | Keep their Android behavior and test ownership. `BallisticFormatter.kt`, `ProfileTitlePolicy.kt`, `ShotTimerDraftOwnership.kt`, `MonteCarloWezSimulator.kt`, and `MatchExchangeManager.kt` mark existing boundaries. The appearance migration has no numeric or exchange format change. |
| `core/common/src/main/res/values*/strings.xml`, `R`, `@StringRes`, Android `UiText`, and `AppLanguageManager`. | Android keeps its resources, resolver, language selection, and configuration. The common settings code emits stable keys. A settings-specific Android bridge and the Swift string catalog resolve them independently. |
| `OfflineFirstUserSettingsRepository.kt` uses Android context, stream serialization, a typed DataStore delegate, and SharedPreferences migration. | Keep the delegate and single writer. Project and update individual fields through its interface. Use DataStore core/Okio on a separate file for the native settings host. |
| Room `TargetDatabase`, DAOs, entities, driver, and support SQLite migrations. | Keep `:core:data`, Room 2.8.5, the historical schema exports, and the unchanged v14 identity and migration behavior. [Phase 4 data guardrails](kmp-migration-phase-04-data.md) |
| `OpenMeteoWeatherDataSource.kt`, BLE, sensors, camera/scanner/pickers, file permissions, bitmaps, Coil, ML Kit, Exif, rendering, sharing, and audio/service integrations. | Retain the current Android owners and lazy bindings. The shared preference graph has no network or hardware dependency. |
| `LocalAppNavigator`, `NavKey`, `NavDisplay`, Android `Intent`, saved state and app route handling. | Share `AppDestination` and `AppNavigator` declarations and a settings route token. Keep Android composition, route identity, saved-state decorators, and intent resolution in Android. |
| `SettingsViewModel`, its dialogs, `UiMessageManager`, and `AppSnackbarManager`. | Keep the original Android lifecycle and message queue. Share the preference mutation and portable presentation state. Swift owns an independently cancellable session and a typed, acknowledged message projection. |
| JVM testing tools, Android instrumented UI, and previews. | Keep JUnit, MockK and Robolectric in conventional tests or `androidHostTest`. Use `kotlin.test` and portable fakes in `commonTest`. Keep previews and instrumentation in their actual platform owners. Preserve the existing `ciExcludeQuarantined` behavior on JVM `Test` tasks. |

The Android owners of `MainActivityViewModel`, `SettingsViewModel`, `BallisticTableViewModel`, `AddEditProfileViewModel`, `FavoritesViewModel`, `HitFactorViewModel`, `ShotTimerViewModel`, `ShotTimerHistoryViewModel`, `SniperViewModel`, `MatchManagementViewModel`, and `TargetAnalysisViewModel` remain intact. `SettingsViewModel` delegates theme and language mutations covered by the portable contract and retains its existing state and actions. The Apple presenter owns the narrower settings screen state.

## 4. Multi-Phase Migration Roadmap

| Phase | Candidate exit condition |
| --- | --- |
| [0. Baseline and qualification](kmp-migration-phase-00-qualification.md) | Reference evidence, documented support or owner exception, real Android KMP consumption, and both Apple links |
| [1. Models and test routing](kmp-migration-phase-01-model.md) | `AppLanguage` has the same wire identity and KMP test routes prove execution |
| [2. Localization contracts](kmp-migration-phase-02-localization.md) | Stable keys, centralized resource parity, and tested Android resolution |
| [3. Domain port and actions](kmp-migration-phase-03-domain.md) | Atomic two-field contract and portable failure/cancellation tests |
| [4. Persistence and Android adapter](kmp-migration-phase-04-data.md) | One Android writer, portable reopen and recovery evidence, unchanged Room history |
| [5. Navigation contracts](kmp-migration-phase-05-navigation.md) | Valid single-variant Android graph, route wire contract, and launch/back behavior |
| [6. Presentation](kmp-migration-phase-06-presentation.md) | Normal Android Settings entry uses the shared mutations. Swift-ready presentation contract passes target tests. |
| [7. DI and framework](kmp-migration-phase-07-framework.md) | Isolated iOS graph, two Apple slices, and a reviewed Objective-C header |
| [8. SwiftUI, CI, and handoff](kmp-migration-phase-08-ios-host.md) | Native consumer and localization tests, final Android comparison, packaging and release evidence |

### Mandatory Android gate for every phase

Run the commands below on each complete candidate before proceeding. For Phase 0 run them first on the exact reference revision, then on the integrated pilot candidate. Run additional phase commands named in each phase file. On POSIX substitute `./gradlew` for `& .\gradlew.bat` and run the PowerShell helpers with the supported shell. Avoid unfiltered local Gradle unit or device test invocations.

```powershell
& .\gradlew.bat :app:assembleDebug --console=plain -q
& .\scripts\agent\run_test.ps1 -Module :app -Class 'com.eli.ballisticspec.di.AppModuleKoinTest' -q
& .\scripts\agent\run_test.ps1 -Module :app -Class 'com.eli.ballisticspec.di.AppModuleRuntimeGraphTest' -q
& .\scripts\agent\run_test.ps1 -Module :app -Class 'com.eli.ballisticspec.util.AllLanguagesStringParityTest' -q
& .\scripts\agent\run_test.ps1 -Module :core:data -Class 'com.eli.ballisticspec.data.database.TargetDatabaseMigrationTest' -q
& .\scripts\agent\run_test.ps1 -Module :core:data -Class 'com.eli.ballisticspec.data.database.ProfileNameMigrationTest' -q
& .\scripts\agent\verify_strings.ps1
& .\scripts\agent\verify_docs.ps1
```

- Run `& .\scripts\agent\verify_module_boundaries.ps1` on graph changes. Keep the existing 28 production and six real-data fixture classpath checks and add named tests of the new KMP graph. `-SourceOnly` gives source evidence and leaves the resolved graph `NOT_RUN`.
- Run `& .\scripts\agent\test_agent_tools.ps1` for changes to `scripts/agent/`. The Phase 1 harness verifies module, exact class filter, task, fresh report, and test count. A `-Plan` result proves routing only. A successful wrapper with missing, cached without attributable inputs, skipped, canceled or zero matching tests provides no execution pass.
- Archive command, native exit, counts and scoped report paths under `build/agent-evidence/kmp-migration/<phase>/<candidate>/`. Record source revision, fixture identities, clean/staged/worktree scope, JDK and SDK package revisions, and device or simulator identity where used. Preserve the first failure and explain later retries.
- A failed or missing required check holds the next phase. A recorded owner exception names the affected candidate and check, retained outcome, risk, expiry, and resolution. Keep separate Android source, JVM, device and preview results and separate Native compile, link, simulator and package results.
- Implement each phase on a task branch off the then-current `origin/master`. Apply the repository's Stage A and conditional Stage B, change-selection, commit, push, and PR workflow. Reevaluate evidence when input files or the integration base move. [Repository readiness and evidence rules](../agent-workflows.md#candidate-and-readiness-rules)

### Review status

Archive identity, repository module inventory, and named test paths were verified. The source audit of `b3dd7cbf` recorded `PASS` for `verify_docs.ps1`, `verify_strings.ps1` with 75 resource files and 1,248 keys, source-only module boundaries, and named selector planning. The phases require fresh runs on their candidates. The Android build, test execution, resolved variant checks, Apple compile/link, and Xcode simulator checks are `NOT_RUN` for this proposal.

## 5. iOS SwiftUI Integration Blueprint & Readiness Checklist

- [ ] Select a qualified Kotlin, Gradle, AGP, Android SDK, JDK and Xcode tuple with documented support status and retained candidate evidence.
- [ ] Finish the Android phase gates with the same application namespace, variants, navigation behavior, resources, Room schemas and preferences. Use separate current evidence for previews, Android runtime, and performance comparison.
- [ ] Compile both Apple targets and resolve the common metadata and both Native graphs. Inspect full qualified references and signatures for `android.*`, `java.*`, `javax.*`, Compose UI and Android resource symbols. Allow only the listed project components in the Apple graph.
- [ ] Import the static umbrella from Swift using direct Xcode integration. Check the generated Objective-C header, Swift module import, strict Swift concurrency, state updates, message acknowledgement, and bounded lifetime.
- [ ] Reopen the settings file across app launches. Verify theme and language updates, locale override and fallback, RTL and availability on an Apple Silicon simulator with the deployment target recorded.
- [ ] Build the release XCFramework, inspect both `arm64` platform variants, and compile an independent consumer. If publishing binary SwiftPM, validate checksum and reproducible package resolution. Archive the privacy evidence separately from feature smoke tests.
- [ ] Record the tested Android integration candidate, Xcode settings, results and owners before the documentation and implementation PRs can claim readiness. [Framework plan](kmp-migration-phase-07-framework.md) · [Host and packaging plan](kmp-migration-phase-08-ios-host.md)
