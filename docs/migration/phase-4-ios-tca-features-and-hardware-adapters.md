---
type: Migration Plan
title: 'Phase 4: iOS SwiftUI/TCA Features and Hardware Port Adapters'
description: Implements all 7 iOS SwiftUI/TCA feature modules in three waves alongside Swift and iosMain implementations of the 6 :core:hardware-ports contracts.
tags: [migration, kmp, phase-4, ios, tca, swiftui, hardware]
sources:
  - id: adr-011
    resource: ../architecture/ADR-011-kmp-shared-logic-native-ui.md
  - id: ble-port
    resource: ../../core/hardware-ports/src/commonMain/kotlin/com/eli/ballisticspec/domain/ble/BlePeripheralRepository.kt
  - id: scanner-port
    resource: ../../core/hardware-ports/src/commonMain/kotlin/com/eli/ballisticspec/domain/scanner/DocumentScannerEngine.kt
  - id: sensor-port
    resource: ../../core/hardware-ports/src/commonMain/kotlin/com/eli/ballisticspec/domain/sensor/DeviceSensorRepository.kt
  - id: timer-port
    resource: ../../core/hardware-ports/src/commonMain/kotlin/com/eli/ballisticspec/shottimer/service/ShotTimerController.kt
  - resource: ../../core/hardware-ports/src/commonMain/kotlin/com/eli/ballisticspec/domain/repository/ImageAcquisitionRepository.kt
  - resource: ../../core/hardware-ports/src/commonMain/kotlin/com/eli/ballisticspec/domain/repository/ImageFileRepository.kt
status: stable
---

# Phase 4: iOS SwiftUI/TCA Features & Hardware Adapters *(Requires macOS)*

- **Parent Plan:** [Master Migration Plan](master-plan.md)
- **Depends On:** [Phase 3](phase-3-ios-host-skie-and-tca-foundations.md)
- **Host Requirement:** **macOS** + physical iOS device for camera/BLE/microphone acceptance
- **Estimated Scope:** 7–10 PRs across 3 shippable waves
- **Progress:** All 3 waves are implemented and wired into `AppFeature` / `SharedGraphContainer`: Wave 1 (`HitFactorFeature`, `SettingsFeature`, `BallisticsFeature`), Wave 2 (`FavoritesFeature`, `MatchManagementFeature`, `SniperFeature`, Apple Foundation image, `CoreMotion`, and `CoreBluetooth` adapters), and Wave 3 (`TargetFeature`, `ShotTimerFeature`, `VisionKit`/`CoreImage` perspective warp, and `AVAudioEngine`/`ShotDetector` capture). All 6 `:core:hardware-ports` contracts have live iOS implementations; physical iPhone hardware validation (`CoreMotion`, `CoreBluetooth`, camera/`VisionKit`, live-fire `AVAudioEngine`) remains `NOT_RUN` due to Windows-only local host.

## 1. Objective

Implement all 7 BallisticSpec features natively in SwiftUI + TCA (`@Reducer` + SwiftUI Views) consuming the shared KMP `:app:shared` domain/database/network layer, and deliver iOS implementations for all 6 `:core:hardware-ports` contracts.

## 2. iOS Implementations for `:core:hardware-ports`

Because Swift accesses Apple frameworks cleanly without Kotlin/Native `cinterop` boilerplate, implement high-UI/framework adapters in Swift (registered into `IosAppGraph` at launch) or in `iosMain` where pure Foundation/C APIs suffice:

| KMP Port Interface | Android Implementation (`:core:data` / `:feature:shottimer:impl`) | iOS Implementation (`app/iosApp` Swift or `iosMain`) | Shared KMP Code Reused |
| :--- | :--- | :--- | :--- |
| `ImageFileRepository` | `AndroidImageFileRepository` | `NSFileManager` app support/cache storage + `CGImageSource` EXIF orientation | Path & cleanup rules |
| `ImageAcquisitionRepository` | `AndroidImageAcquisitionRepository` | `PhotosUI.PhotosPicker` + `UIImagePickerController` (camera/library) | `CameraTempImage` contract |
| `DeviceSensorRepository`[^sensor-port] | `AndroidDeviceSensorDataSource` | `CoreMotion.CMMotionManager` pitch/cant/barometer (`CMAltimeter`) | Sensor domain models & filtering |
| `BlePeripheralRepository`[^ble-port] | `AndroidBlePeripheralDataSource` | `CoreBluetooth` (`CBCentralManager` + `CBPeripheral`) | `BleGattPacketParser` (`commonMain`) |
| `DocumentScannerEngine`[^scanner-port] | `AndroidDocumentScannerEngine` (ML Kit) | `VisionKit.VNDocumentCameraViewController` + CoreImage/Metal perspective warp | `PerspectiveQuadMath` (`commonMain`) |
| `ShotTimerController`[^timer-port] | `ShotTimerService` + `AudioRecord` | `AVAudioSession` (`.playAndRecord`, background audio) + `AVAudioEngine` input tap | `ShotDetector` & `ShotSpectralFeatures` (`:feature:shottimer:domain`) |

## 3. Three-Wave Feature Delivery Roadmap

### Wave 1 — Standalone Calculators & Settings (Shippable iOS v1 Core)
1. **`HitFactorFeature` (PR 1):**
   - Consumes `HitFactorUseCases` (`CalculateHitFactorUseCase`, `CalculateTacticalBreakEvenUseCase`).
   - TCA `@Reducer` manages Major/Minor division, zone hit counts, elapsed time, and break-even scenarios; supports handoff payload from `ShotTimerFeature`.
2. **`SettingsFeature` (PR 2):**
   - Consumes `ObserveUserSettingsUseCase`, `UpdateUserSettingsUseCase`, `ResetUserSettingsUseCase`, `ApplyUnitSystemPresetUseCase`, and the 4 granular unit change use cases.
   - Implements global physical unit selectors, Night Vision / Light / Dark / System appearance, keep-screen-on toggle (`UIApplication.shared.isIdleTimerDisabled`), and searchable language picker (`AppLanguage` NFD search from `:core:preferences-model`).
3. **`BallisticsFeature` (PR 3):**
   - Consumes `CalculateBallisticTrajectoryUseCase`, `ResolveBallisticTrajectoryParamsUseCase`, and `BallisticCsvEncoder`.
   - Native SwiftUI trajectory drop table, Swift Charts drop/energy curve, custom distance calculator, and `ShareLink` CSV export.

### Wave 2 — Profiles, Matches & Tactical Sniper HUD
4. **`FavoritesFeature` (PR 4):**
   - Consumes `GetFavoritesUseCase`, `GetProfileByIdUseCase`, `SaveFavoriteProfileUseCase`, `DeleteFavoriteProfileUseCase`, `SelectActiveProfileUseCase`, `ValidateProfileInputUseCase`, `PrepareProfileDraftUseCase`.
   - Implements firearm/ammo profile CRUD, active profile switching, `PhotosPicker`/camera photo attachment (retaining shared URIs on save/discard per `data-layer` contract), and `Locale.US`-compatible numeric field formatting via `BallisticFormatter`.
5. **`MatchManagementFeature` & `SniperFeature` (PRs 5–6):**
   - Consumes `CalculateSniperSolutionUseCase`, `SimulateWezHitProbabilityUseCase`, `CalculateWezDistanceCurveUseCase`, `ValidateTrajectoryTruingUseCase`, `FetchOnlineAtmosphericDataUseCase` (Ktor), `SectorRepository`, and `MatchExchangeManager` (`BSPEC1:` compressed transfer).
   - Native SwiftUI `Canvas` reticle using shared `ReticleGeometryMath`, WEZ scatter ellipse visualization, `CIQRCodeGenerator` QR share sheet, `CoreMotion` cant/elevation telemetry, `CoreBluetooth` weather meter stream, and stage countdown timer.

### Wave 3 — Target Vision & Real-Time Acoustic Shot Timer
6. **`TargetFeature` (PRs 7–8):**
   - Consumes `TargetAnalysis` use cases (`ImportTargetImageUseCase`, `CropTargetDocumentUseCase`, `PlaceCalibrationPointUseCase`, `AddTargetImpactUseCase`, `CalculateShotGroupUseCase`, `SaveTargetSessionUseCase`, `ObserveActiveCalibrationUseCase`).
   - SwiftUI interactive zoom/pan/loupe target canvas (`TargetImageCoordinateMath`), `VisionKit` perspective document scan + manual corner adjustment, calibration & impact markers, and MPI dispersion/turret readout.
7. **`ShotTimerFeature` (PRs 9–10):**
   - Connects `AVAudioEngine` 48 kHz mono float buffer tap directly into shared `ShotDetector` (`:feature:shottimer:domain`) with `AVAudioSession` background audio and interruption handling.
   - Consumes `SaveShotTimerDraftUseCase`, `ObserveLatestShotTimerDraftUseCase`, `SaveShotTimerSessionUseCase`, `CalculateShotSplitsUseCase`, `FormatShotTimerReportUseCase`, and navigates to `HitFactorFeature` with recorded stage time.

## 4. Verification Strategy per Feature PR

- **Shared KMP verification:** `./gradlew :app:shared:iosSimulatorArm64Test` + `android_ci.yml` suites for any touched `:core:domain` / `:feature:*:domain` files.
- **TCA reducer verification:** Exhaustive Swift `TestStore` unit tests per `@Reducer` (state transitions, `Effect` cancellation, error paths, `AppDestinations` handoffs) using `testValue` `@Dependency` mocks.
- **UI & Hardware verification:**
  - Wave 1: iOS Simulator smoke test + VoiceOver accessibility labels + Light/Dark/Night Vision snapshots.
  - Waves 2–3: Physical iPhone validation for `VisionKit` scanning, `CoreMotion`, `CoreBluetooth` BLE packets, and `AVAudioEngine` 48 kHz live/dry-fire acoustic detection latency.

[^adr-011]: [ADR-011-kmp-shared-logic-native-ui.md](../architecture/ADR-011-kmp-shared-logic-native-ui.md).
[^ble-port]: [BlePeripheralRepository.kt](../../core/hardware-ports/src/commonMain/kotlin/com/eli/ballisticspec/domain/ble/BlePeripheralRepository.kt).
[^scanner-port]: [DocumentScannerEngine.kt](../../core/hardware-ports/src/commonMain/kotlin/com/eli/ballisticspec/domain/scanner/DocumentScannerEngine.kt).
[^sensor-port]: [DeviceSensorRepository.kt](../../core/hardware-ports/src/commonMain/kotlin/com/eli/ballisticspec/domain/sensor/DeviceSensorRepository.kt).
[^timer-port]: [ShotTimerController.kt](../../core/hardware-ports/src/commonMain/kotlin/com/eli/ballisticspec/shottimer/service/ShotTimerController.kt).
