---
type: Migration Phase
title: KMP phase 7 — Assemble the iOS graph and umbrella framework
description: Builds an isolated Koin graph and a single static Swift-facing framework with a tested minimal public interface.
tags: [migration, kotlin-multiplatform, ios, dependency-injection]
sources:
  - resource: kmp-migration-plan.md
  - resource: ../../app/src/main/java/com/eli/ballisticspec/AppModule.kt
  - resource: ../../app/src/main/java/com/eli/ballisticspec/BallisticSpecApplication.kt
  - resource: ../../app/src/test/java/com/eli/ballisticspec/di/AppModuleRuntimeGraphTest.kt
  - resource: ../../gradle/libs.versions.toml
  - resource: mvi-architecture.md
status: draft
---

# Phase 7 — Assemble the iOS graph and umbrella framework

[Master plan](kmp-migration-plan.md) · [Previous phase](kmp-migration-phase-06-presentation.md) · [Next phase](kmp-migration-phase-08-ios-host.md)

## Goal and archive guidance

Build one Kotlin/Native framework and verify its internal project graph and Objective-C surface. `common/multiplatform-project-configuration` lines 65–109 and 122–144 explains the umbrella framework and duplicated runtime risk. `common/multiplatform-build-native-binaries` lines 276–298 and 407–465 describes selective exports and XCFramework task construction. `common/multiplatform-ktor-sqldelight` lines 963–1009 demonstrates a Koin startup from `iosMain`. `ios/kmp-for-ios` lines 190–206 recommends validating the Swift interface in Xcode. The iOS graph uses Koin's isolated application API instead of the global startup in the archive example. [Archive umbrella structure](https://kotlinlang.org/docs/multiplatform/multiplatform-project-configuration.html) · [Koin context isolation](https://insert-koin.io/docs/reference/koin-core/context-isolation/)

## Preconditions

The settings presenter, DataStore backend and Android action integration pass their respective tests. Verify `io.insert-koin:koin-core:4.2.2` on both Apple targets with the qualified Kotlin version. Capture current app initialization and runtime graph behavior. Android `BallisticSpecApplication.onCreate()` owns its global Koin start, its Android context binding and its existing warm-up. The iOS graph has an independent owner.

## Work order and files

1. Add the `koin-core-multiplatform` catalog alias for `io.insert-koin:koin-core` using `version.ref = "koinBom"`. Retain the current Koin compiler and BOM use in Android. Create `shared/build.gradle.kts` and include `:shared` in `settings.gradle.kts` and `llms.txt`. The source registry and CI path selection must recognize this top-level module.
2. In `shared/src/commonMain/kotlin/com/eli/ballisticspec/shared/`, add `AppearanceModule.kt` with regular Koin DSL for the shared use case, handler and presenter factories. Use constructor injection. Only the graph owner resolves its app-scoped services. The app owner provides a presenter with a screen scope. Declare dependencies so common runtime graph declarations never require Android Koin types. The Android settings feature retains the explicit registrations qualified in Phase 6.
3. Under `shared/src/iosMain/kotlin/com/eli/ballisticspec/shared/`, add `KmpBootstrap.kt`, `IosPreferencesModule.kt`, and `SettingsScreenSession.kt`. The Swift-facing `initKoin(applicationSupportPath)` starts an isolated `koinApplication` through the façade. It returns an app owner or a typed startup failure. Pass the normalized absolute path to one app-scoped preferences store. Use the existing common `SettingsRoute` token internally when creating a settings screen session. Keep Koin-specific types and global context out of any Swift-facing method.
4. Add `SettingsSnapshot.kt` and `SettingsSubscription.kt` alongside the façade. Export simple read-only fields and methods whose availability is checked from the actual header. Convert common message keys to their stable string codes at the boundary. Add a cancellation token for observation, and explicit `close()` semantics for screen sessions. The app owner closes sessions, cancels and joins the store scope, releases the path, and closes the isolated Koin application. Expose completion for the asynchronous shutdown so tests can safely reopen the same path.
5. Add `SettingsGraphTest.kt` in `shared/src/iosTest/kotlin/com/eli/ballisticspec/shared/`. Start two isolated owners with different temporary files and verify no graph or storage crossover. Test repeated screen open/close, one initial state, update and acknowledgement, no emissions from a canceled subscription after its identity is retired, and close before reopen. Reserve canonical paths under synchronized owner registration and reject a second live owner for the same file. Release the reservation when shutdown completes. Share one app owner across scenes and create a screen session on settings entry. Simple graph resolution stays passive.
6. Extend resolved graph verification for both Native target configurations and all used KMP Android variants. Discover actual configurations on the qualified candidate through Gradle and archive the resolved project component IDs and selected attributes. Assert the topology in the master plan, including zero production cross-feature implementation dependencies. Preserve the existing 34 Android checks. Run a source/signature check and compile both Native targets to catch fully qualified and transitive platform references.

## Framework configuration and public API

The KMP module is Apple-only. All dependencies are internal to the framework. Types used by Swift are declared in `:shared`, so the dependency export allowlist is empty. A future export would require an explicit Kotlin `api` dependency, a matching framework `export(...)`, and an ABI review. Keep `transitiveExport` at its default. [Native framework dependency exports](https://kotlinlang.org/docs/multiplatform/multiplatform-build-native-binaries.html#export-dependencies-to-binaries) · [Archive SwiftPM export examples](https://kotlinlang.org/docs/multiplatform/multiplatform-spm-export.html)

```kotlin
import org.jetbrains.kotlin.gradle.plugin.mpp.apple.XCFramework

plugins {
    alias(libs.plugins.kotlin.multiplatform)
}

kotlin {
    val sharedFramework = XCFramework("Shared")

    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        target.binaries.framework {
            baseName = "Shared"
            binaryOption("bundleId", "com.eli.ballisticspec.shared")
            isStatic = true
            sharedFramework.add(this)
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(libs.koin.core.multiplatform)
            implementation(libs.kotlinx.coroutines.core)
            implementation(project(":core:preferences-model"))
            implementation(project(":core:preferences-domain"))
            implementation(project(":core:preferences-data"))
            implementation(project(":core:localization"))
            implementation(project(":feature:settings:api"))
            implementation(project(":feature:settings:presentation"))
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}
```

| Public operation | Ownership and failure behavior |
| --- | --- |
| `initKoin` | Construct one app owner for the normalized app path. Map startup failure to a stable error code and close partial resources. No Kotlin exception crosses the Objective-C boundary. |
| `openSettings` | Create a session with an independently cancelable job. Its lifetime belongs to one UI presentation. Return a typed failure for a closed owner. |
| `subscribe` | Deliver a plain immutable value containing state code, optional theme/language fields, and the head pending message's opaque string ID and code. A canceled token can be canceled again. The receiving host checks session identity at observation time to ignore a callback already in flight. |
| `selectTheme`, `selectLanguage`, `acknowledge` | Dispatch typed operations using stable codes. Unknown input is rejected without a write. Keep queued messages in the snapshot until acknowledgement. Return shared read and write errors through the contract. |
| Session and owner `close` | Session close cancels observation and commands for that session. Owner close tears down all sessions and app resources. Tests await shutdown before reusing a path. |

Keep Compose classes, `StateFlow`, Koin, DataStore, `Throwable`, generic collections from repository types, and Kotlin implementation enums outside the Swift boundary. Generated Kotlin runtime declarations may still be present. Freeze the planned exported names only after an Objective-C header and Swift consumer compile review. [Kotlin Objective-C interop](https://kotlinlang.org/docs/native-objc-interop.html)

## Gate and rollback

Run the [mandatory Android gate](kmp-migration-plan.md#mandatory-android-gate-for-every-phase), resolved boundaries, and helper suite if the candidate changes helpers. Android still resolves the same root ViewModels, preserves dispatcher and instance lifetimes, and opens no sensor, audio, network or acquisition work on graph resolution. Verify independent Apple compilation, linking and the isolated graph suite on macOS.

```bash
./gradlew :shared:tasks --all --console=plain
./gradlew :shared:compileKotlinIosArm64 :shared:compileKotlinIosSimulatorArm64 --console=plain
./gradlew :shared:linkDebugFrameworkIosArm64 :shared:linkDebugFrameworkIosSimulatorArm64 --console=plain
./gradlew :shared:iosSimulatorArm64Test --tests 'com.eli.ballisticspec.shared.SettingsGraphTest' --console=plain
```

Retain actual variant graphs, linked headers/module maps, slice identity, nonempty Native reports, and Android graph evidence. Exit with a reviewed Swift interface and both linked slices. Revert the `:shared` module and its registration independently of the Android writer and feature bindings. Remove only task-owned fixtures after closing their owners.
