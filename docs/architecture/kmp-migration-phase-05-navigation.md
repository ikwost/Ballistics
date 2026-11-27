---
type: Migration Phase
title: KMP phase 5 — Separate route contracts from Android navigation
description: Moves portable navigation declarations while keeping the Android back stack, intents, and saved-state registry stable.
tags: [migration, kotlin-multiplatform, navigation, android]
sources:
  - resource: kmp-migration-plan.md
  - resource: ../../core/navigation/src/main/java/com/eli/ballisticspec/core/navigation/AppNavigator.kt
  - resource: ../../feature/settings/api/src/main/java/com/eli/ballisticspec/feature/settings/api/SettingsRoute.kt
  - resource: ../../app/src/main/java/com/eli/ballisticspec/ui/navigation/AppScreenNavigation.kt
  - resource: ../../app/src/main/java/com/eli/ballisticspec/MainActivityViewModel.kt
  - resource: ui-navigation.md
status: draft
---

# Phase 5 — Separate route contracts from Android navigation

[Master plan](kmp-migration-plan.md) · [Previous phase](kmp-migration-phase-04-data.md) · [Next phase](kmp-migration-phase-06-presentation.md)

## Goal and archive guidance

Make portable navigation contracts available without requiring a UI runtime. `common/multiplatform-project-recommended-structure` lines 11–34 and 304–322 separates shared logic and app entry points. `android/compose-android-only-components` lines 14–55 describes Android UI boundaries. `common/multiplatform-hierarchy` lines 22–116 defines the intermediate sets. `common/compose-navigation-3` describes multiplatform navigation for teams sharing Compose UI. The native SwiftUI host owns its own navigation. [Recommended structure](https://kotlinlang.org/docs/multiplatform/multiplatform-project-recommended-structure.html) · [Navigation 3 guidance](https://kotlinlang.org/docs/multiplatform/compose-navigation-3.html)

## Preconditions

The paired Android-KMP plugins and AAR variant selection are qualified. The source and test runners recognize the KMP paths. Capture the Android cold/startup and warm/intent tests before changing navigation's Gradle variant. Review release consumers as well as debug consumers because this module has several Android dependents.

## Work order and files

Proposed source-set paths.

```text
core/navigation/src/commonMain/kotlin/com/eli/ballisticspec/core/navigation/NavigationContracts.kt
core/navigation/src/androidMain/kotlin/com/eli/ballisticspec/core/navigation/AppNavigator.kt
feature/settings/api/src/commonMain/kotlin/com/eli/ballisticspec/feature/settings/api/SettingsRoute.kt
```

1. Convert `core/navigation/build.gradle.kts` to the paired KMP plugins with the Phase 1 Android/JVM settings and both Apple targets. Declare the existing Android Compose BOM and Compose UI only in `androidMain.dependencies`. Keep the namespace and any applicable Android bytecode configuration. Discover and preserve the use of any resource or manifest from the baseline. The tracked sources in this module currently have no manifest to relocate.
2. Move the `AppDestination` and `AppNavigator` declarations from `core/navigation/src/main/java/com/eli/ballisticspec/core/navigation/AppNavigator.kt` to the `commonMain` contract above. Preserve package and signatures. Move `LocalAppNavigator` to the `androidMain` path while keeping the basename for the Android property getter and preserving the existing missing-provider behavior. Ensure common sources compile independently of the Android Compose dependency.
3. Convert `feature/settings/api/build.gradle.kts` to the paired plugins plus serialization. Move `feature/settings/api/src/main/java/com/eli/ballisticspec/feature/settings/api/SettingsRoute.kt` to the `commonMain` route path above. Preserve its package, its `data object` declaration and `@Serializable` identity. Capture baseline serialization before the move, then verify matching encoding and decoding in `SettingsRouteContractTest.kt` under `src/commonTest/kotlin` in the same package. Phase 7 consumes the token inside its settings session factory. It adds no public Swift type.
4. Keep `app/src/main/java/com/eli/ballisticspec/ui/navigation/AppScreenNavigation.kt`, `MainActivityViewModel.kt`, the Android manifest, and the app's Navigation3/Compose dependencies in Android. `AppDestinations.Settings` is the real Android entry key. Preserve the renderer and its back-stack identity while changing the contract module. The other six feature API modules keep their current Android plugin and project edges.
5. Run variant resolution for the app and direct Android consumers on both debug and release. Make the KMP resolution check report selected attributes and unresolved IDs for the intended Android and Apple variants. Compile both Apple target libraries individually. Reject Android Compose and feature implementation dependencies on common and Native configurations.

## Parity scenarios

| Scenario | Assert |
| --- | --- |
| Cold launch | A recognized Settings deep link takes precedence. Unknown input falls back to the active start-screen preference or the current default before settings load. Preserve action and URI acceptance as currently implemented. |
| Warm delivery | Deliver a recognized Settings link to a running Activity and verify its navigation effect. An unknown URI leaves the current route intact. Verify the optional trailing slash. |
| Return and recreation | Android Back returns through the current stack. Activity recreation preserves the existing restored entry state, ViewModel lifecycle and saved-state decorator behavior. |
| Scope and feature edges | Keep the current Android navigation context and all zero-cross-feature-`impl` boundaries. The Swift settings host owns a native settings entry with the shared contract used internally. |

## Gate and rollback

Run the [mandatory Android gate](kmp-migration-plan.md#mandatory-android-gate-for-every-phase), resolved graph, and the following tests. Use authorized device evidence for cold/warm Settings link delivery and Back. Record device state and serial and retain existing data. Record activity/process identity to distinguish warm reuse from a relaunch.

```powershell
& .\gradlew.bat :core:navigation:outgoingVariants :feature:settings:api:outgoingVariants --console=plain
& .\scripts\agent\run_test.ps1 -Module :app -Class 'com.eli.ballisticspec.MainActivityLaunchRoutingTest' -q
& .\scripts\agent\run_test.ps1 -Module :app -Class 'com.eli.ballisticspec.MainActivityViewModelTest' -q
& .\scripts\agent\run_test.ps1 -Module :feature:settings:api -Class 'com.eli.ballisticspec.feature.settings.api.SettingsRouteContractTest' -q
```

```bash
./gradlew :core:navigation:compileKotlinIosArm64 :core:navigation:compileKotlinIosSimulatorArm64 --console=plain
./gradlew :feature:settings:api:compileKotlinIosArm64 :feature:settings:api:compileKotlinIosSimulatorArm64 --console=plain
./gradlew :feature:settings:api:iosSimulatorArm64Test --tests 'com.eli.ballisticspec.feature.settings.api.SettingsRouteContractTest' --console=plain
```

The phase exits with fresh execution evidence and the same Android launch/back behavior. Revert each plugin conversion with its exact source-set moves. Existing Android app route/manifest inputs remain appropriate for both sides of the revert.
