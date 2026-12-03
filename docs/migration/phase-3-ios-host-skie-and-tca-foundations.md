---
type: Migration Plan
title: 'Phase 3: iOS Host, SKIE Export, and TCA Foundations'
description: Creates the Xcode iOS host, configures Touchlab SKIE XCFramework export from :app:shared, bridges Metro IosAppGraph into TCA dependencies, and adds macOS CI.
tags: [migration, kmp, phase-3, ios, skie, tca, swiftui]
sources:
  - id: adr-011
    resource: ../architecture/ADR-011-kmp-shared-logic-native-ui.md
  - id: ui-nav
    resource: ../architecture/ui-navigation.md
  - id: string-key
    resource: ../../core/localization/src/commonMain/kotlin/com/eli/ballisticspec/core/localization/StringKey.kt
  - id: android-ci
    resource: ../../.github/workflows/android_ci.yml
  - resource: ../../.github/workflows/ios_ci.yml
  - resource: ../../scripts/agent/sync_ios_strings.py
  - resource: ../../scripts/agent/verify_ios_strings.ps1
status: stable
---

# Phase 3: `app/iosApp`, SKIE Export & TCA Foundations *(Requires macOS)*

- **Parent Plan:** [Master Migration Plan](master-plan.md)
- **Depends On:** [Phase 2](phase-2-metro-di-migration.md)
- **Host Requirement:** **macOS** (Xcode, Swift Package Manager, `xcodebuild`, iOS Simulator, `macos-15` CI)
- **Estimated Scope:** 2–3 PRs
- **Progress:** **Complete** via GitHub Actions `macos-15` CI (`ios-gate`): Slice P3.1 ([PR #32](https://github.com/ikwost/Ballistics/pull/32)) configured Touchlab SKIE `0.10.16` + `XCFramework("Shared")` on `:app:shared`, added `IosHostBridge.kt` (`IosHostBootstrap`, `IosSettingsBridge`, `IosTrajectoryBridge`), scaffolded `app/iosApp` (XcodeGen `project.yml`, `Info.plist`, `PrivacyInfo.xcprivacy`, `BallisticSpecIOS` TCA Swift Package with `@Dependency` clients and `AppFeature`), and added `.github/workflows/ios_ci.yml` (`ios-gate`). Slice P3.2 completes Phase 3 with deterministic Android `strings.xml` → Apple String Catalog generation (`sync_ios_strings.py` / `verify_ios_strings.ps1`), `Bundle.module` `LocalizedStringResource` resolution, `xcstringstool compile`, and `BallisticSpecLocalizationTests`.

## 1. Objective

Stand up the native iOS application shell under `app/iosApp`, link the `:app:shared` XCFramework with Touchlab SKIE for ergonomic Swift concurrency and enums, wrap Metro's `IosAppGraph` behind TCA `@Dependency` clients, and establish a macOS CI gate.

## 2. Target `app/iosApp` Structure

```text
app/iosApp/
├── BallisticSpec.xcodeproj/     # App target, URL scheme app://, permissions Info.plist
├── BallisticSpecApp.swift       # @main App hosting StoreOf<AppFeature> + onOpenURL
├── Packages/BallisticSpecIOS/   # Local Swift Package for fast modular builds & TestStore tests
│   ├── Package.swift            # Depends on swift-composable-architecture & Shared.xcframework
│   ├── Sources/
│   │   ├── AppFeature/          # Root @Reducer, NavigationStack/sidebar, theme & deep links
│   │   ├── Clients/             # TCA @DependencyClient wrappers around Metro IosAppGraph
│   │   ├── DesignSystem/        # SwiftUI colors (Light, Dark, Night Vision), typography, fields
│   │   └── Localization/        # StringKey -> Localizable.xcstrings bridge
│   └── Tests/                   # Swift Testing / XCTest TCA TestStore suites
└── Resources/
    └── Localizable.xcstrings    # String catalog bridged from :core:localization / strings.xml
```

## 3. Touchlab SKIE & Swift Interop Configuration

Configure Touchlab SKIE in `:app:shared` (pinning a SKIE release supporting Kotlin `2.4.21`+):
- **Coroutines & Flows:** SKIE bridges `suspend` domain use cases to Swift `async throws` (respecting structured cancellation from TCA `Effect.run`) and `StateFlow`/`Flow` (`ObserveUserSettingsUseCase`, `ObserveActiveProfileUseCase`, `ObserveActiveCalibrationUseCase`) to Swift `AsyncSequence`.
- **Sealed & Enum Hierarchies:** SKIE generates exhaustive Swift `enum`s for Kotlin `sealed interface`/`sealed class` results (`Result`, `DataError`, `ProfileSaveError`, `UnitSynchronizationError`, `BallisticError`, `StringKey`) so TCA `@Reducer`s switch exhaustively without fallback `default:` casts.
- **Framework Export (`:app:shared`):** Export `:core:model`, `:core:units`, `:core:localization`, `:core:preferences-model`, `:core:hardware-ports`, `:core:domain`, `:feature:hitfactor:domain`, and `:feature:shottimer:domain` cleanly inside `Shared.xcframework`.

## 4. Bridging Metro `IosAppGraph` into TCA `@Dependency`

1. At app launch (`BallisticSpecApp.swift`), instantiate Swift hardware adapters and pass them into `IosAppGraphFactory.create(...)`, producing a single `IosAppGraph` instance for the process.
2. Expose domain capabilities as fine-grained TCA `@DependencyClient` structs rather than injecting the whole `IosAppGraph` into reducers:
   - `SettingsClient` (`observeUserSettings`, `updateUserSettings`, `resetUserSettings`, `change*Unit`, `applyUnitSystemPreset`)
   - `ProfileClient` (`getFavorites`, `saveFavoriteProfile`, `deleteFavoriteProfile`, `selectActiveProfile`, `observeActiveProfile`)
   - `BallisticsClient` (`calculateBallisticTrajectory`, `calculateSniperSolution`, `simulateWezHitProbability`, `validateTrajectoryTruing`, `fetchOnlineAtmosphericData`)
   - `TargetClient` (`saveTargetSession`, `calculateShotGroup`, `importTargetImage`, `cropTargetDocument`, `observeActiveCalibration`)
   - `SectorClient` (`observeSectors`, `saveSector`, `exportMatch`, `importMatch`)
   - `ShotTimerClient` (`observeSessions`, `saveSession`, `saveDraft`, `calculateShotSplits`, `formatShotTimerReport`)
   - `HitFactorClient` (`calculateHitFactor`, `calculateTacticalBreakEven`)
3. Each `DependencyKey` sets `liveValue` to delegate to `IosAppGraph` and `testValue` / `previewValue` to deterministic in-memory Swift mocks so TCA `TestStore` and Xcode Previews run fast without Kotlin/Native initialization overhead.

## 5. Root TCA `AppFeature`, Deep Links & Localization

- **Navigation Shell (`AppFeature`):** Uses TCA `@Reducer` + `NavigationStack` (`StackState<Path.State>`) and root destination switching matching `AppDestinations` ([ui-navigation.md](../architecture/ui-navigation.md)).[^ui-nav]
- **Deep Links:** Register custom URL scheme `app` in `Info.plist`. `onOpenURL` parses `app://target`, `app://ballistics`, `app://timer` (`shottimer`), `app://hitfactor` (`scoring`), `app://sniper`, `app://favorites` (`profiles`), `app://settings`, and `app://match` (`matches`) into `AppFeature.Action.deepLinkReceived`, matching the cold vs. warm fallback rules in `AGENTS.md` §2.
- **Theme:** Observe `SettingsClient.observeUserSettings()` for Light, Dark, System, and Night Vision red-preserving theme tokens.
- **Localization (`:core:localization` → `Localizable.xcstrings`):** Extend `StringKey` ([StringKey.kt](../../core/localization/src/commonMain/kotlin/com/eli/ballisticspec/core/localization/StringKey.kt)) beyond settings as features port, add a `StringKey` → Swift `LocalizedStringResource` resolver, and add a Python/PowerShell parity check validating keys between Android `core/common/src/main/res/values*/strings.xml` and `Localizable.xcstrings`.[^string-key]

## 6. macOS CI Gate

Add an `ios-gate` job on `macos-latest` (triggered on iOS/shared/domain path changes or `workflow_dispatch` to control runner minutes):
1. `./gradlew :app:shared:linkDebugFrameworkIosSimulatorArm64 :app:shared:iosSimulatorArm64Test --console=plain`
2. `./scripts/agent/verify_module_boundaries.ps1 -RequireAppleGraphs`
3. `xcodebuild -project app/iosApp/BallisticSpec.xcodeproj -scheme BallisticSpec -destination 'platform=iOS Simulator,name=iPhone 16' build`
4. `swift test --package-path app/iosApp/Packages/BallisticSpecIOS`

## 7. Exit Criteria

- `:app:shared` builds `Shared.xcframework` with SKIE cleanly on macOS.
- `app/iosApp` launches on iOS Simulator with working `AppFeature` navigation shell, theme switching, and `app://` deep-link routing.
- `ios-gate` passes on `macos-latest`, while `android-gate` remains unaffected on `ubuntu-latest`.[^android-ci]

[^adr-011]: [ADR-011-kmp-shared-logic-native-ui.md](../architecture/ADR-011-kmp-shared-logic-native-ui.md).
[^ui-nav]: [ui-navigation.md](../architecture/ui-navigation.md).
[^string-key]: [StringKey.kt](../../core/localization/src/commonMain/kotlin/com/eli/ballisticspec/core/localization/StringKey.kt).
[^android-ci]: [.github/workflows/android_ci.yml](../../.github/workflows/android_ci.yml).
