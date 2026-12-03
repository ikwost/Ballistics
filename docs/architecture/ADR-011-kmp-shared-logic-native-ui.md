---
type: Architecture Decision
title: 'ADR-011: Shared KMP Core with Native UI (Android Compose + iOS SwiftUI/TCA) and Metro DI'
description: Adopts a shared KMP core with native Android Jetpack Compose and iOS SwiftUI/TCA UIs alongside a planned migration from Koin 4.x to Metro DI.
tags: [architecture, decision, kmp, ios, tca, metro]
sources:
  - id: root-settings
    resource: ../../settings.gradle.kts
  - id: db-ksp
    resource: ../../core/database/build.gradle.kts
  - id: ci-gate
    resource: ../../.github/workflows/android_ci.yml
status: stable
---

# ADR-011: Shared KMP Core with Native UI (Android Compose + iOS SwiftUI/TCA) and Metro DI

- **Status:** Accepted on 2026-12-02. Phase 0a introduces iOS Room KSP and the `.klib` CI gate. The `app/androidApp` / `app/shared` / `app/iosApp` layout, Metro DI migration, and iOS TCA host are scheduled for later phases.
- **Decision:** Share domain, persistence, networking, and hardware-port contracts via Kotlin Multiplatform across Android and iOS only (no desktop, web, or backend targets), while building native UI on each platform under the `app/androidApp`, `app/shared`, and `app/iosApp` layout.[^root-settings]
  - **Native UI per platform:** Android retains Jetpack Compose (`:core:designsystem`, `:core:ui`, `:core:navigation`, `:feature:*:impl`, Android `strings.xml`, and [ADR-007](ADR-007-navigation3-architecture.md) Navigation3). iOS will use native SwiftUI with The Composable Architecture (TCA: `@Reducer`, `State`, `Action`, `Effect`, `@Dependency`). There is no Compose Multiplatform UI migration.
  - **Retained KMP & feature boundaries:** Keep `:feature:<name>:{api,impl,domain}` isolation, Room KMP v14 (`:core:database`), Ktor KMP (`:core:network`), `:core:hardware-ports`, `:core:preferences-*`, and `:core:localization` (`StringKey`/`UiText` feeding Android `strings.xml` and iOS `Localizable.xcstrings`).
  - **Dependency Injection (Metro):** Target Metro (compile-time KMP DI, adopted by `JetBrains/kotlinconf-app` on `2026-03-09`) to replace current Koin 4.x in a dedicated migration phase; iOS TCA `@Dependency` clients will resolve shared repositories and use cases from the `:app:shared` Metro graph. Shipped Android modules remain on Koin 4.x until that phase executes.
  - **Swift Interop & Hardware Ports:** Export `:app:shared` as an iOS framework with SKIE (or equivalent) once on macOS so Kotlin `suspend`, `Flow`, and `sealed` types map cleanly to Swift `async/await`, `AsyncSequence`, and `switch` inside TCA `Effect.run`. Implement `:core:hardware-ports` on iOS in Swift or `iosMain`.
- **Verification without a macOS host:** Windows workstations and `ubuntu-latest` CI verify iOS targets via Kotlin/Native `.klib` cross-compilation (`compileKotlinIosArm64`, `compileKotlinIosSimulatorArm64`, and `compileTestKotlinIosSimulatorArm64`), including unconditional Room KSP processing for iOS targets.[^db-ksp][^ci-gate] Final iOS framework linking, SKIE export, Xcode/TCA compilation, and simulator/device runtime remain `NOT_RUN` until a macOS host is available.
- **Consequences:**
  - Preserves Track A KMP modules, Android Jetpack Compose UI, and existing Android string resources without rewriting ~51k lines of UI to Compose Multiplatform.
  - TCA `@Reducer` owns iOS feature state; `:feature:settings:presentation` will be re-evaluated so shared use cases/actions are exposed cleanly without duplicating state machines across KMP presenters and TCA reducers.
  - Migrating from Koin 4.x to Metro will update DI modules and graph tests (`AppModuleKoinTest`, `AppModuleRuntimeGraphTest`, `SettingsKoinWiringTest`) in its own dedicated phase.
- **Migration Phases:**
  - **P0a:** Record ADR-011, enable unconditional iOS Room KSP, and add the iOS `.klib` cross-compilation gate in CI.
  - **P0b:** Add `build-logic/` convention plugins and centralize Android SDK/JVM versions in `libs.versions.toml`.
  - **P1:** Extract any remaining pure business logic from `feature/*/impl` into KMP `feature/*/domain` modules, and split `:app` into `:app:androidApp` plus the umbrella KMP `:app:shared` facade.
  - **P2:** Migrate DI from Koin 4.x to Metro across shared and Android modules.
  - **P3 (Requires macOS):** Create `app/iosApp` (Xcode + SwiftUI/TCA), configure XCFramework + SKIE export from `:app:shared`, wire TCA `@Dependency` clients to the Metro graph, and bridge `:core:localization` to `Localizable.xcstrings`.
  - **P4 (Requires macOS):** Implement iOS SwiftUI/TCA features and `:core:hardware-ports` iOS adapters incrementally (calculator features first, then camera/VisionKit, BLE/sensors, and `AVAudioEngine` shot timer).
  - **P5:** Update repository manuals, boundary checks, and iOS release metadata (`PrivacyInfo.xcprivacy`, icons, signing).
- **Contracts:** [Migration master plan](../migration/master-plan.md) | [Multi-module & data layer](data-layer.md) | [MVI architecture](mvi-architecture.md) | [UI navigation](ui-navigation.md) | [Open implementation requirements](implementation-status.md).

[^root-settings]: [settings.gradle.kts](../../settings.gradle.kts).
[^db-ksp]: [core/database/build.gradle.kts](../../core/database/build.gradle.kts).
[^ci-gate]: [android_ci.yml](../../.github/workflows/android_ci.yml).
