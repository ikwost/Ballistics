---
type: Audit Source Scan
title: Production source reconciliation at 3550f351
description: File-by-file second-pass screening and calculation-case routing.
tags: [audit, math, source-scan]
sources:
  - resource: inventory.md
status: draft
---

# Production source reconciliation

Revision `3550f35125667b7a87838c52bb5f1c2a674834af`. This is the second pass across all tracked `src/main` files. `mapped` means the file is named by a case or is a traceable integration caller; `screened` means no distinct application calculation was found in this file. A numeric-looking expression can be a layout constant or counter, while a calculation can hide behind a method call; the case inventory and source review are authoritative. The signature column flags candidate syntax for manual reconciliation, not proof of a mathematical algorithm.

Screened files: 423; mapped: 158; screened: 265; unresolved candidate files: 0.

| Production file | Signature | Disposition / case IDs |
| --- | --- | --- |
| `app/src/main/AndroidManifest.xml` | no | screened: resource/asset; no executable calculation |
| `app/src/main/java/com/eli/ballisticspec/AppModule.kt` | no | screened: no numeric calculation signature |
| `app/src/main/java/com/eli/ballisticspec/di/DomainModule.kt` | no | screened: no numeric calculation signature |
| `app/src/main/java/com/eli/ballisticspec/MainActivity.kt` | no | mapped: H04 |
| `app/src/main/java/com/eli/ballisticspec/MainActivityUseCases.kt` | yes | screened: I/O, interface, routing, validation, or record bookkeeping |
| `app/src/main/java/com/eli/ballisticspec/MainActivityViewModel.kt` | no | screened: no numeric calculation signature |
| `app/src/main/java/com/eli/ballisticspec/BallisticSpecApplication.kt` | no | screened: no numeric calculation signature |
| `app/src/main/java/com/eli/ballisticspec/ui/components/navigation/AppNavigationDrawer.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `app/src/main/java/com/eli/ballisticspec/ui/navigation/AppScreenNavigation.kt` | yes | mapped: H04 |
| `app/src/main/keepRules/rules.keep` | no | screened: resource/asset; no executable calculation |
| `app/src/main/res/mipmap-anydpi/ic_launcher.xml` | no | screened: resource/asset; no executable calculation |
| `app/src/main/res/mipmap-anydpi/ic_launcher_round.xml` | no | screened: resource/asset; no executable calculation |
| `app/src/main/res/mipmap-hdpi/ic_launcher.webp` | no | screened: resource/asset; no executable calculation |
| `app/src/main/res/mipmap-hdpi/ic_launcher_round.webp` | no | screened: resource/asset; no executable calculation |
| `app/src/main/res/mipmap-mdpi/ic_launcher.webp` | no | screened: resource/asset; no executable calculation |
| `app/src/main/res/mipmap-mdpi/ic_launcher_round.webp` | no | screened: resource/asset; no executable calculation |
| `app/src/main/res/mipmap-xhdpi/ic_launcher.webp` | no | screened: resource/asset; no executable calculation |
| `app/src/main/res/mipmap-xhdpi/ic_launcher_round.webp` | no | screened: resource/asset; no executable calculation |
| `app/src/main/res/mipmap-xxhdpi/ic_launcher.webp` | no | screened: resource/asset; no executable calculation |
| `app/src/main/res/mipmap-xxhdpi/ic_launcher_round.webp` | no | screened: resource/asset; no executable calculation |
| `app/src/main/res/mipmap-xxxhdpi/ic_launcher.webp` | no | screened: resource/asset; no executable calculation |
| `app/src/main/res/mipmap-xxxhdpi/ic_launcher_round.webp` | no | screened: resource/asset; no executable calculation |
| `app/src/main/res/resources.properties` | no | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/drawable/ic_launcher_background.xml` | no | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/drawable/ic_launcher_foreground.xml` | no | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/resources.properties` | no | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values/colors.xml` | no | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values/themes.xml` | no | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-af/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-ar/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-ar-rEG/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-ar-rIL/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-ar-rIQ/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-ar-rLB/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-ar-rMA/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-ar-rSD/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-bg/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-bn/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-ca/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-cs/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-da/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-de/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-el/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-en-rGB/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-en-rUS/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-es/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-et/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-fa/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-fi/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-fil/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-fr/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-gu/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-he/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-hi/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-hr/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-hu/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-id/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-in/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-it/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-iw/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-ja/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-kk/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-kn/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-ko/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-lt/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-lv/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-ml/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-mr/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-ms/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-nb/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-nl/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-no/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-pa/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-pl/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-pt/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-ro/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-ru/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-sk/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-sl/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-sr/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-sv/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-sw/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-ta/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-te/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-th/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-tl/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-tr/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-uk/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-ur/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-vi/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-zh-rCN/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/values-zh-rTW/strings.xml` | yes | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/xml/backup_rules.xml` | no | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/xml/data_extraction_rules.xml` | no | screened: resource/asset; no executable calculation |
| `core/common/src/main/res/xml/file_paths.xml` | no | screened: resource/asset; no executable calculation |
| `core/data/src/main/java/com/eli/ballisticspec/data/ble/AndroidBlePeripheralDataSource.kt` | yes | mapped: U09 |
| `core/data/src/main/java/com/eli/ballisticspec/data/dao/SectorDao.kt` | yes | mapped: W15 |
| `core/data/src/main/java/com/eli/ballisticspec/data/dao/ShotTimerDao.kt` | yes | mapped: A06, A07 |
| `core/data/src/main/java/com/eli/ballisticspec/data/dao/TargetDao.kt` | yes | mapped: O04, T05 |
| `core/data/src/main/java/com/eli/ballisticspec/data/database/TargetDatabase.kt` | no | screened: no numeric calculation signature |
| `core/data/src/main/java/com/eli/ballisticspec/data/di/DataModule.kt` | yes | screened: I/O, interface, routing, validation, or record bookkeeping |
| `core/data/src/main/java/com/eli/ballisticspec/data/entity/SectorEntities.kt` | no | screened: no numeric calculation signature |
| `core/data/src/main/java/com/eli/ballisticspec/data/entity/ShotTimerEntities.kt` | no | screened: no numeric calculation signature |
| `core/data/src/main/java/com/eli/ballisticspec/data/entity/TargetAnalysisEntity.kt` | no | screened: no numeric calculation signature |
| `core/data/src/main/java/com/eli/ballisticspec/data/mapper/ShootingProfileMapper.kt` | no | mapped: U05, U06 |
| `core/data/src/main/java/com/eli/ballisticspec/data/repository/AndroidImageFileRepository.kt` | yes | screened: I/O, interface, routing, validation, or record bookkeeping |
| `core/data/src/main/java/com/eli/ballisticspec/data/repository/DefaultActiveSessionRepository.kt` | yes | mapped: T05, U06 |
| `core/data/src/main/java/com/eli/ballisticspec/data/repository/OfflineFirstSectorRepository.kt` | no | screened: no numeric calculation signature |
| `core/data/src/main/java/com/eli/ballisticspec/data/repository/OfflineFirstShotTimerRepository.kt` | no | screened: no numeric calculation signature |
| `core/data/src/main/java/com/eli/ballisticspec/data/repository/OfflineFirstTargetRepository.kt` | yes | mapped: O04, T04, T05 |
| `core/data/src/main/java/com/eli/ballisticspec/data/repository/OfflineFirstUserSettingsRepository.kt` | no | screened: no numeric calculation signature |
| `core/data/src/main/java/com/eli/ballisticspec/data/scanner/AndroidDocumentScannerEngine.kt` | no | screened: no numeric calculation signature |
| `core/data/src/main/java/com/eli/ballisticspec/data/scanner/PerspectiveWarpUtil.kt` | yes | mapped: T13, T14 |
| `core/data/src/main/java/com/eli/ballisticspec/data/sensor/AndroidDeviceSensorDataSource.kt` | yes | mapped: U09 |
| `core/data/src/main/java/com/eli/ballisticspec/data/util/TargetImageFileHelper.kt` | yes | mapped: T13 |
| `core/data/src/main/java/com/eli/ballisticspec/data/weather/OpenMeteoWeatherDataSource.kt` | yes | mapped: U09 |
| `core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/components/BallisticAnimatedCounter.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/components/BallisticSpecAutoResizeText.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/components/BallisticSpecBottomSheet.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/components/BallisticSpecButton.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/components/BallisticSpecCard.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/components/BallisticSpecChip.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/components/BallisticSpecDialog.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/components/BallisticSpecEmptyState.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/components/BallisticSpecNavigationDrawerItem.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/components/BallisticSpecNoticeBanner.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/components/BallisticSpecSection.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/components/BallisticSpecSegmentedControl.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/components/BallisticSpecSegmentedControlRow.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/components/BallisticSpecSelectionListBottomSheet.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/components/BallisticSpecSelectionRow.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/components/BallisticSpecSlider.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/components/BallisticSpecSnackbar.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/components/BallisticSpecSwitchRow.kt` | no | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/components/BallisticSpecTag.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/components/BallisticSpecTextField.kt` | yes | mapped: U20, U23 |
| `core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/components/BallisticSpecTopAppBar.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/components/BallisticUnitTextField.kt` | yes | mapped: U20, U23 |
| `core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/icon/BallisticIcons.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/modifier/BounceClickModifier.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/modifier/ShakeModifier.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/theme/Background.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/theme/BallisticMotion.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/theme/Color.kt` | no | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/theme/Gradient.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/theme/Shape.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/theme/Spacing.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/theme/Theme.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/theme/Type.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/util/UiText.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/ble/BlePeripheralRepository.kt` | yes | screened: I/O, interface, routing, validation, or record bookkeeping |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/mapper/TargetCalibrationMappers.kt` | yes | mapped: T05, U05 |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/match/MatchExchangeManager.kt` | yes | screened: I/O, interface, routing, validation, or record bookkeeping |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/repository/ActiveSessionRepository.kt` | yes | screened: I/O, interface, routing, validation, or record bookkeeping |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/repository/ImageFileRepository.kt` | yes | screened: I/O, interface, routing, validation, or record bookkeeping |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/repository/SectorRepository.kt` | no | screened: I/O, interface, routing, validation, or record bookkeeping |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/repository/ShotTimerRepository.kt` | no | screened: I/O, interface, routing, validation, or record bookkeeping |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/repository/TargetRepository.kt` | no | screened: I/O, interface, routing, validation, or record bookkeeping |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/repository/UserSettingsRepository.kt` | no | screened: I/O, interface, routing, validation, or record bookkeeping |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/repository/WeatherRepository.kt` | yes | screened: I/O, interface, routing, validation, or record bookkeeping |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/scanner/DocumentScannerEngine.kt` | yes | screened: I/O, interface, routing, validation, or record bookkeeping |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/scanner/PerspectiveQuad.kt` | no | screened: I/O, interface, routing, validation, or record bookkeeping |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/sensor/DeviceSensorRepository.kt` | yes | screened: I/O, interface, routing, validation, or record bookkeeping |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/ApplyUnitSystemPresetUseCase.kt` | yes | mapped: U07 |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/CalculateBallisticTrajectoryUseCase.kt` | yes | mapped: U08 |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/CalculateRiserSightHeightUseCase.kt` | yes | mapped: B21 |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/CalculateShotGroupUseCase.kt` | yes | mapped: O04, T05, T17, T18 |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/CalculateSniperSolutionUseCase.kt` | yes | mapped: O02 |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/CalculateWezDistanceCurveUseCase.kt` | yes | mapped: O03 |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/calibration/CalculateSightScaleFactorUseCase.kt` | yes | mapped: W02 |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/ChangeTargetDistanceUnitUseCase.kt` | yes | mapped: U07 |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/ChangeTargetGunTypeUseCase.kt` | yes | mapped: U07 |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/ChangeTargetMeasurementUnitUseCase.kt` | yes | mapped: U07 |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/ChangeTargetTurretIncrementUseCase.kt` | yes | mapped: U07 |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/ChangeTargetVelocityUnitUseCase.kt` | yes | mapped: U07 |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/CleanUpTempImageUseCase.kt` | yes | screened: I/O, interface, routing, validation, or record bookkeeping |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/CropTargetDocumentUseCase.kt` | yes | mapped: T13, T14 |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/DeleteFavoriteProfileUseCase.kt` | yes | screened: I/O, interface, routing, validation, or record bookkeeping |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/FetchOnlineAtmosphericDataUseCase.kt` | yes | mapped: U09 |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/FormatShotTimerReportUseCase.kt` | yes | mapped: A07 |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/GetFavoritesUseCase.kt` | yes | screened: I/O, interface, routing, validation, or record bookkeeping |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/GetProfileByIdUseCase.kt` | yes | screened: I/O, interface, routing, validation, or record bookkeeping |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/GetReticleDefinitionsUseCase.kt` | yes | mapped: W14 |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/GetShootingProfilesUseCase.kt` | yes | screened: I/O, interface, routing, validation, or record bookkeeping |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/HitFactorUseCases.kt` | yes | mapped: H01 |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/ImportTargetImageUseCase.kt` | yes | screened: I/O, interface, routing, validation, or record bookkeeping |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/ObserveActiveCalibrationUseCase.kt` | no | screened: no numeric calculation signature |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/ObserveActiveProfileUseCase.kt` | yes | screened: I/O, interface, routing, validation, or record bookkeeping |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/ObserveUserSettingsUseCase.kt` | yes | screened: I/O, interface, routing, validation, or record bookkeeping |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/PlaceCalibrationPointUseCase.kt` | yes | mapped: T05 |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/PrepareProfileDraftUseCase.kt` | yes | mapped: U06 |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/ResetActiveCalibrationUseCase.kt` | no | screened: no numeric calculation signature |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/ResetUserSettingsUseCase.kt` | yes | mapped: U07 |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/ResolveBallisticTrajectoryParamsUseCase.kt` | yes | mapped: U06 |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/RotateTargetImageUseCase.kt` | yes | mapped: T04 |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/SaveFavoriteProfileUseCase.kt` | yes | mapped: U06 |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/SaveTargetSessionUseCase.kt` | yes | mapped: U05, U06 |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/SelectActiveProfileUseCase.kt` | yes | mapped: U06, U07 |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/ShotTimerUseCases.kt` | no | mapped: A07 |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/SimulateWezHitProbabilityUseCase.kt` | yes | mapped: O03 |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/TargetImpactOperationsUseCases.kt` | yes | mapped: O04 |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/UpdateActiveCalibrationUseCase.kt` | no | screened: no numeric calculation signature |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/UpdateUnitPreferencesUseCase.kt` | yes | mapped: U07 |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/UpdateUserSettingsUseCase.kt` | yes | screened: I/O, interface, routing, validation, or record bookkeeping |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/ValidateAnalysisModeTransitionUseCase.kt` | yes | mapped: T05, T06 |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/ValidateTrajectoryTruingUseCase.kt` | yes | mapped: O03, W01 |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/validation/ValidateProfileInputUseCase.kt` | yes | mapped: U04, U06, U22 |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/util/BallisticMath.kt` | yes | mapped: T06, T07, T08, T09, T10, T11, T17, U21 |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/util/BallisticTrajectoryMath.kt` | yes | mapped: B09, B12 |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/util/ImageTransformUtil.kt` | yes | mapped: T04 |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/util/MonteCarloWezSimulator.kt` | yes | mapped: W04 |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/util/MvTempInterpolator.kt` | yes | mapped: B13 |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/util/ShotGroupDomainFactory.kt` | yes | mapped: T05, T08, T09, T10 |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/util/SniperBallisticsSolver.kt` | yes | mapped: B03, B13, B14, B18, B20, B22 |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/util/StabilityCalculator.kt` | yes | mapped: B17 |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/util/UnitConverterUtil.kt` | yes | mapped: U01, U04, U10, U20, U21 |
| `core/domain/src/main/java/com/eli/ballisticspec/domain/util/VectorBallisticsEngine.kt` | yes | mapped: B01, B02, B04, B05, B06, B07 |
| `core/model/src/main/java/com/eli/ballisticspec/core/model/AdvancedProfileModels.kt` | no | screened: no numeric calculation signature |
| `core/model/src/main/java/com/eli/ballisticspec/core/model/BallisticError.kt` | no | screened: no numeric calculation signature |
| `core/model/src/main/java/com/eli/ballisticspec/core/model/BallisticFormatter.kt` | yes | mapped: U19 |
| `core/model/src/main/java/com/eli/ballisticspec/core/model/BallisticsModels.kt` | yes | mapped: B21, U05 |
| `core/model/src/main/java/com/eli/ballisticspec/core/model/BallisticTrajectoryModels.kt` | yes | mapped: B11, U05, U08 |
| `core/model/src/main/java/com/eli/ballisticspec/core/model/DataError.kt` | no | screened: no numeric calculation signature |
| `core/model/src/main/java/com/eli/ballisticspec/core/model/HitFactorModels.kt` | yes | mapped: H01 |
| `core/model/src/main/java/com/eli/ballisticspec/core/model/PointF.kt` | no | screened: no numeric calculation signature |
| `core/model/src/main/java/com/eli/ballisticspec/core/model/ProfileInput.kt` | yes | screened: I/O, interface, routing, validation, or record bookkeeping |
| `core/model/src/main/java/com/eli/ballisticspec/core/model/ProfileSaveError.kt` | yes | screened: I/O, interface, routing, validation, or record bookkeeping |
| `core/model/src/main/java/com/eli/ballisticspec/core/model/ProfileValidationError.kt` | no | screened: no numeric calculation signature |
| `core/model/src/main/java/com/eli/ballisticspec/core/model/Result.kt` | no | screened: no numeric calculation signature |
| `core/model/src/main/java/com/eli/ballisticspec/core/model/SectorModels.kt` | yes | mapped: W15 |
| `core/model/src/main/java/com/eli/ballisticspec/core/model/ShootingProfile.kt` | yes | mapped: U05, U06 |
| `core/model/src/main/java/com/eli/ballisticspec/core/model/ShotTimerModels.kt` | yes | mapped: A06, A08 |
| `core/model/src/main/java/com/eli/ballisticspec/core/model/SniperModels.kt` | yes | mapped: U05, W14 |
| `core/model/src/main/java/com/eli/ballisticspec/core/model/TargetDotStyles.kt` | no | screened: no numeric calculation signature |
| `core/model/src/main/java/com/eli/ballisticspec/core/model/UnitConverterUtil.kt` | yes | mapped: U01, U04, U10, U20, U21 |
| `core/model/src/main/java/com/eli/ballisticspec/core/model/UserSettings.kt` | no | screened: no numeric calculation signature |
| `core/model/src/main/java/com/eli/ballisticspec/core/model/WezModels.kt` | yes | mapped: W03 |
| `core/navigation/src/main/java/com/eli/ballisticspec/core/navigation/AppNavigator.kt` | no | screened: no numeric calculation signature |
| `core/ui/src/main/java/com/eli/ballisticspec/core/ui/AppSnackbar.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `core/ui/src/main/java/com/eli/ballisticspec/core/ui/components/BallisticDotColorGradientSlider.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `core/ui/src/main/java/com/eli/ballisticspec/core/ui/components/BallisticDotStylePreviewIcon.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `core/ui/src/main/java/com/eli/ballisticspec/core/ui/components/BallisticPhotoAttachmentHeader.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `core/ui/src/main/java/com/eli/ballisticspec/core/ui/components/chart/BallisticTrajectoryChart.kt` | yes | mapped: W15 |
| `core/ui/src/main/java/com/eli/ballisticspec/core/ui/components/grid/BallisticDataGrid.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `core/ui/src/main/java/com/eli/ballisticspec/core/ui/components/picker/BallisticActionListBottomSheet.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `core/ui/src/main/java/com/eli/ballisticspec/core/ui/components/picker/BallisticCustomValueBottomSheet.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `core/ui/src/main/java/com/eli/ballisticspec/core/ui/components/picker/BallisticMultiSelectBottomSheet.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `core/ui/src/main/java/com/eli/ballisticspec/core/ui/components/picker/BallisticParameterDropdownChip.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `core/ui/src/main/java/com/eli/ballisticspec/core/ui/components/picker/BallisticParameterExplanationBottomSheet.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `core/ui/src/main/java/com/eli/ballisticspec/core/ui/components/picker/BallisticPickerBottomSheet.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `core/ui/src/main/java/com/eli/ballisticspec/core/ui/components/picker/BallisticSpecPickerField.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `core/ui/src/main/java/com/eli/ballisticspec/core/ui/components/picker/BallisticWheelPicker.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `core/ui/src/main/java/com/eli/ballisticspec/core/ui/components/picker/ParameterExplanation.kt` | yes | mapped: T07, U02 |
| `core/ui/src/main/java/com/eli/ballisticspec/core/ui/components/picker/ParameterExplanationContentView.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `core/ui/src/main/java/com/eli/ballisticspec/core/ui/GeometryExt.kt` | no | screened: no numeric calculation signature |
| `core/ui/src/main/java/com/eli/ballisticspec/core/ui/mapper/LanguageSearchMapper.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `core/ui/src/main/java/com/eli/ballisticspec/core/ui/mapper/ModelMappers.kt` | yes | mapped: U19 |
| `core/ui/src/main/java/com/eli/ballisticspec/core/ui/qr/QrCodeGenerator.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `core/ui/src/main/java/com/eli/ballisticspec/core/ui/SavedStateSerializer.kt` | no | screened: no numeric calculation signature |
| `core/ui/src/main/java/com/eli/ballisticspec/core/ui/UiMessageManager.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `core/ui/src/main/java/com/eli/ballisticspec/core/ui/util/AppLanguageManager.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `feature/ballistics/api/src/main/java/com/eli/ballisticspec/feature/ballistics/api/BallisticsRoute.kt` | no | screened: no numeric calculation signature |
| `feature/ballistics/impl/src/main/java/com/eli/ballisticspec/ui/ballistics/BallisticTableExporter.kt` | yes | mapped: U19 |
| `feature/ballistics/impl/src/main/java/com/eli/ballisticspec/ui/ballistics/BallisticTableScreen.kt` | no | mapped: O01, U08 |
| `feature/ballistics/impl/src/main/java/com/eli/ballisticspec/ui/ballistics/BallisticTableState.kt` | yes | mapped: O01, U08 |
| `feature/ballistics/impl/src/main/java/com/eli/ballisticspec/ui/ballistics/BallisticTableViewModel.kt` | yes | mapped: U08 |
| `feature/ballistics/impl/src/main/java/com/eli/ballisticspec/ui/ballistics/BallisticTrajectoryCoordinator.kt` | yes | mapped: O01 |
| `feature/ballistics/impl/src/main/java/com/eli/ballisticspec/ui/ballistics/BallisticTransientStateManager.kt` | yes | mapped: U08 |
| `feature/ballistics/impl/src/main/java/com/eli/ballisticspec/ui/ballistics/BallisticUseCases.kt` | yes | mapped: O01, U08 |
| `feature/ballistics/impl/src/main/java/com/eli/ballisticspec/ui/ballistics/components/BallisticCustomDistanceSection.kt` | no | screened: no numeric calculation signature |
| `feature/ballistics/impl/src/main/java/com/eli/ballisticspec/ui/ballistics/components/BallisticSummaryCard.kt` | no | screened: no numeric calculation signature |
| `feature/ballistics/impl/src/main/java/com/eli/ballisticspec/ui/ballistics/components/BallisticTableHeader.kt` | no | screened: no numeric calculation signature |
| `feature/ballistics/impl/src/main/java/com/eli/ballisticspec/ui/ballistics/components/BallisticTableSetupCard.kt` | yes | mapped: U08 |
| `feature/ballistics/impl/src/main/java/com/eli/ballisticspec/ui/ballistics/di/BallisticsFeatureModule.kt` | no | screened: no numeric calculation signature |
| `feature/favorites/api/src/main/java/com/eli/ballisticspec/feature/favorites/api/AddEditProfileRoute.kt` | no | screened: no numeric calculation signature |
| `feature/favorites/api/src/main/java/com/eli/ballisticspec/feature/favorites/api/FavoritesRoute.kt` | no | screened: no numeric calculation signature |
| `feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/AddEditProfileUiState.kt` | yes | mapped: U06 |
| `feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/AddEditProfileUseCases.kt` | yes | mapped: U06 |
| `feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/AddEditProfileViewModel.kt` | yes | mapped: U06 |
| `feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/AddProfileScreen.kt` | no | screened: no numeric calculation signature |
| `feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/components/BallisticAmmunitionBallisticsSection.kt` | yes | mapped: B13, B17, U06 |
| `feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/components/BallisticDistanceSection.kt` | yes | mapped: U04, U06 |
| `feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/components/BallisticFirearmPlatformSection.kt` | no | screened: no numeric calculation signature |
| `feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/components/BallisticNotesSection.kt` | no | screened: no numeric calculation signature |
| `feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/components/BallisticOpticsMountingSection.kt` | yes | mapped: B21, U06 |
| `feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/components/BallisticSectionExplanationBottomSheet.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/components/BallisticSniperZeroSection.kt` | no | screened: no numeric calculation signature |
| `feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/di/FavoritesFeatureModule.kt` | no | screened: no numeric calculation signature |
| `feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/FavoritesScreen.kt` | yes | mapped: U06 |
| `feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/FavoritesState.kt` | no | screened: no numeric calculation signature |
| `feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/FavoritesUseCases.kt` | yes | mapped: U06 |
| `feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/FavoritesViewModel.kt` | no | screened: no numeric calculation signature |
| `feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/ProfileSaveErrorExtensions.kt` | no | screened: no numeric calculation signature |
| `feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/ProfileValidationErrorExtensions.kt` | no | screened: no numeric calculation signature |
| `feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/util/ProfileFormSnapshotMapper.kt` | yes | mapped: U06 |
| `feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/util/ProfileImageLaunchers.kt` | no | screened: no numeric calculation signature |
| `feature/hitfactor/api/src/main/java/com/eli/ballisticspec/feature/hitfactor/api/HitFactorRoute.kt` | no | screened: no numeric calculation signature |
| `feature/hitfactor/impl/src/main/java/com/eli/ballisticspec/feature/hitfactor/di/HitFactorFeatureModule.kt` | no | screened: no numeric calculation signature |
| `feature/hitfactor/impl/src/main/java/com/eli/ballisticspec/feature/hitfactor/ui/components/HitFactorHeroCard.kt` | yes | mapped: H01, H02 |
| `feature/hitfactor/impl/src/main/java/com/eli/ballisticspec/feature/hitfactor/ui/components/HitFactorPenaltiesCard.kt` | no | screened: no numeric calculation signature |
| `feature/hitfactor/impl/src/main/java/com/eli/ballisticspec/feature/hitfactor/ui/components/HitFactorScoringCard.kt` | yes | mapped: H01, H02 |
| `feature/hitfactor/impl/src/main/java/com/eli/ballisticspec/feature/hitfactor/ui/components/HitFactorStageTimeCard.kt` | yes | mapped: H02, H04 |
| `feature/hitfactor/impl/src/main/java/com/eli/ballisticspec/feature/hitfactor/ui/components/HitFactorTacticalCard.kt` | yes | mapped: H03 |
| `feature/hitfactor/impl/src/main/java/com/eli/ballisticspec/feature/hitfactor/ui/HitFactorScreen.kt` | yes | mapped: H01, H02, H03, H04 |
| `feature/hitfactor/impl/src/main/java/com/eli/ballisticspec/feature/hitfactor/ui/HitFactorUiState.kt` | no | screened: no numeric calculation signature |
| `feature/hitfactor/impl/src/main/java/com/eli/ballisticspec/feature/hitfactor/ui/HitFactorUseCases.kt` | no | mapped: H01 |
| `feature/hitfactor/impl/src/main/java/com/eli/ballisticspec/feature/hitfactor/ui/HitFactorViewModel.kt` | yes | mapped: H01, H02, H03, H04 |
| `feature/settings/api/src/main/java/com/eli/ballisticspec/feature/settings/api/SettingsRoute.kt` | no | screened: no numeric calculation signature |
| `feature/settings/impl/src/main/java/com/eli/ballisticspec/ui/settings/components/LanguagePickerBottomSheet.kt` | no | screened: no numeric calculation signature |
| `feature/settings/impl/src/main/java/com/eli/ballisticspec/ui/settings/components/SettingsAppearanceCard.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `feature/settings/impl/src/main/java/com/eli/ballisticspec/ui/settings/components/SettingsCanvasCard.kt` | no | screened: no numeric calculation signature |
| `feature/settings/impl/src/main/java/com/eli/ballisticspec/ui/settings/components/SettingsSystemCard.kt` | no | screened: no numeric calculation signature |
| `feature/settings/impl/src/main/java/com/eli/ballisticspec/ui/settings/components/SettingsTopBarCard.kt` | no | screened: no numeric calculation signature |
| `feature/settings/impl/src/main/java/com/eli/ballisticspec/ui/settings/components/SettingsUnitsCard.kt` | no | mapped: U07 |
| `feature/settings/impl/src/main/java/com/eli/ballisticspec/ui/settings/components/TopBarCustomizationBottomSheet.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `feature/settings/impl/src/main/java/com/eli/ballisticspec/ui/settings/di/SettingsFeatureModule.kt` | no | screened: no numeric calculation signature |
| `feature/settings/impl/src/main/java/com/eli/ballisticspec/ui/settings/SettingsScreen.kt` | no | screened: no numeric calculation signature |
| `feature/settings/impl/src/main/java/com/eli/ballisticspec/ui/settings/SettingsUiState.kt` | no | screened: no numeric calculation signature |
| `feature/settings/impl/src/main/java/com/eli/ballisticspec/ui/settings/SettingsUseCases.kt` | yes | mapped: U07 |
| `feature/settings/impl/src/main/java/com/eli/ballisticspec/ui/settings/SettingsViewModel.kt` | no | mapped: U07 |
| `feature/shottimer/api/src/main/java/com/eli/ballisticspec/feature/shottimer/api/ShotTimerRoute.kt` | no | screened: no numeric calculation signature |
| `feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/audio/AudioCaptureManager.kt` | yes | mapped: A01 |
| `feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/audio/BuzzerPlayer.kt` | yes | mapped: A05 |
| `feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/audio/ShotDetector.kt` | yes | mapped: A02 |
| `feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/di/ShotTimerFeatureModule.kt` | no | screened: no numeric calculation signature |
| `feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/service/ShotTimerController.kt` | yes | mapped: A06 |
| `feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/service/ShotTimerService.kt` | yes | mapped: A06 |
| `feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/components/DelayModeDialog.kt` | no | screened: no numeric calculation signature |
| `feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/components/DrillPresetsDialog.kt` | yes | mapped: A08 |
| `feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/components/LockoutDialog.kt` | no | screened: no numeric calculation signature |
| `feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/components/OperatingModeDialog.kt` | no | screened: no numeric calculation signature |
| `feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/components/ParTimeDialog.kt` | yes | mapped: A08 |
| `feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/components/ProfileSelectionDialog.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/components/RangeEnvDialog.kt` | no | screened: no numeric calculation signature |
| `feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/components/SaveSessionDialog.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/components/SensitivityDialog.kt` | yes | mapped: A03 |
| `feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/components/ShotSplitTable.kt` | yes | mapped: A07 |
| `feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/components/ShotTimerControlsBar.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/components/ShotTimerDialogs.kt` | no | screened: no numeric calculation signature |
| `feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/components/ShotTimerLiveDisplay.kt` | yes | mapped: A06, A07 |
| `feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/components/ShotTimerRifleCard.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/components/ShotTimerSetupBar.kt` | yes | mapped: A06, A08 |
| `feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/history/ShotTimerHistoryScreen.kt` | yes | mapped: A07 |
| `feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/history/ShotTimerHistoryViewModel.kt` | no | screened: no numeric calculation signature |
| `feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/ShotTimerScreen.kt` | yes | mapped: A06, A07, A08 |
| `feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/ShotTimerUseCases.kt` | yes | mapped: A07 |
| `feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/ShotTimerViewModel.kt` | yes | mapped: A06, A07, A08 |
| `feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/state/ShotTimerConfigManager.kt` | yes | mapped: A08 |
| `feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/state/ShotTimerServiceCoordinator.kt` | yes | mapped: A06 |
| `feature/sniper/api/src/main/java/com/eli/ballisticspec/feature/sniper/api/SniperNavigationContract.kt` | yes | mapped: W15 |
| `feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/di/SniperFeatureModule.kt` | no | screened: no numeric calculation signature |
| `feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/AtmosphericSensorSheet.kt` | yes | mapped: B02, U09 |
| `feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/DensityAltitudeDialog.kt` | yes | mapped: W10 |
| `feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/EngagementRangeCard.kt` | yes | mapped: W15 |
| `feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/MirageWindGuideDialog.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/ModeSegmentedSelector.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/MovingTargetSpeedDialog.kt` | yes | mapped: W12 |
| `feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/MultiTargetRangeCardView.kt` | yes | mapped: W15 |
| `feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/RangeInputBottomSheet.kt` | yes | mapped: U04, W15 |
| `feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/ReticleCanvasView.kt` | yes | mapped: W14, W19 |
| `feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/ReticleChooserDialog.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/ReticleGestureModifier.kt` | yes | mapped: W14 |
| `feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/ReticleScopeOrCardContent.kt` | no | screened: no numeric calculation signature |
| `feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/SniperElevationWindCard.kt` | yes | mapped: B19, W14, W20 |
| `feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/SniperHudLayouts.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/SniperHudTheme.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/SniperHudTopAppBar.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/SniperInputDeck.kt` | no | screened: no numeric calculation signature |
| `feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/SniperLargeTurretDialView.kt` | yes | mapped: W20 |
| `feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/StickyTacticalHudHeader.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/TacticalSplitScreenScaffold.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/TacticalToolsBottomSheet.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/TargetMillingDialog.kt` | yes | mapped: W11 |
| `feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/TrajectoryTruingDialog.kt` | yes | mapped: W01 |
| `feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/TransonicWarningBanner.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/WezSimulationSheet.kt` | yes | mapped: W03, W04, W05, W06, W07, W08, W09 |
| `feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/WindRoseDial.kt` | yes | mapped: W13 |
| `feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/match/MatchManagementScreen.kt` | yes | mapped: W15 |
| `feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/match/MatchManagementUiState.kt` | no | screened: no numeric calculation signature |
| `feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/match/MatchManagementViewModel.kt` | yes | mapped: O02, W15 |
| `feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/SniperHudScreen.kt` | yes | mapped: O02, W10, W11, W12, W13, W14, W15 |
| `feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/SniperUiState.kt` | no | screened: no numeric calculation signature |
| `feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/SniperViewModel.kt` | yes | mapped: O02, O03, U06, W11, W12, W13, W16, W17, W18 |
| `feature/target/api/src/main/java/com/eli/ballisticspec/feature/target/api/TargetAnalysisRoute.kt` | no | screened: no numeric calculation signature |
| `feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/BallisticAnalysisModeSegmentedRow.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/BallisticArcBanner.kt` | yes | mapped: U19 |
| `feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/BallisticParametersRow.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/canvas/TargetBadgeDrawer.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/canvas/TargetCalibrationDrawer.kt` | yes | mapped: T01, T05, T15 |
| `feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/canvas/TargetCanvasActionSidebar.kt` | no | screened: no numeric calculation signature |
| `feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/canvas/TargetCanvasBitmapDecoder.kt` | yes | mapped: T13 |
| `feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/canvas/TargetCanvasEmptyState.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/canvas/TargetCanvasGestureHandler.kt` | yes | mapped: T02 |
| `feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/canvas/TargetCanvasLoadingOverlay.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/canvas/TargetCanvasOverlay.kt` | yes | mapped: T02, T15 |
| `feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/canvas/TargetCanvasScannerControls.kt` | no | screened: no numeric calculation signature |
| `feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/canvas/TargetCanvasStyling.kt` | yes | mapped: T03 |
| `feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/canvas/TargetCustomDotDrawers.kt` | yes | mapped: T03, T15 |
| `feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/canvas/TargetGridDrawer.kt` | yes | mapped: T15 |
| `feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/canvas/TargetImageDrawer.kt` | yes | mapped: T01, T02 |
| `feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/canvas/TargetScannerQuadDrawer.kt` | yes | mapped: T12, T13 |
| `feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/canvas/TargetShotImpactDrawer.kt` | yes | mapped: T03, T15 |
| `feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/canvas/TargetTouchPreviewLoupeDrawer.kt` | yes | mapped: T03 |
| `feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/DigitalCoachBanner.kt` | yes | mapped: U19 |
| `feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/ModeInstructionBanner.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/MultiGroupTabBar.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/TargetAnalysisTopBar.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/TargetGroupStatsCard.kt` | yes | mapped: T16, U19 |
| `feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/TurretDialTile.kt` | yes | mapped: W20 |
| `feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/TurretZeroedBanner.kt` | yes | screened: cosmetic layout, color, animation, or UI control arithmetic |
| `feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/di/TargetFeatureModule.kt` | no | screened: no numeric calculation signature |
| `feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/TargetAnalysisScreen.kt` | yes | mapped: T01, T02, T05 |
| `feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/TargetAnalysisState.kt` | yes | mapped: T01, T02, T05 |
| `feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/TargetAnalysisViewModel.kt` | yes | mapped: O04, T02, T05 |
| `feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/TargetDomainStateHolder.kt` | yes | mapped: O04, T05 |
| `feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/TargetScannerManager.kt` | yes | mapped: T12, T13, T14 |
| `feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/TargetTransientStateManager.kt` | no | screened: no numeric calculation signature |
| `feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/TargetUseCases.kt` | yes | mapped: O04, T05 |
| `feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/util/TargetImageCoordinateUtil.kt` | yes | mapped: T01 |
| `feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/util/TargetImageLaunchers.kt` | no | screened: no numeric calculation signature |
| `feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/util/TargetScannerQuadUtil.kt` | yes | mapped: T12 |
| `feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/util/TargetZoomMetrics.kt` | yes | mapped: T03 |
