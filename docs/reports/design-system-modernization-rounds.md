---
type: Reference
title: Design modernization round reconciliation
description: Assigns every original modernization round a disposition and execution slice without treating shipped claims as verified behavior.
tags: [design, planning, scope]
sources:
  - resource: design-system-modernization-plan.md
  - resource: ../architecture/design-system.md
  - resource: ../../AGENTS.md
status: stable
---

# Design modernization round reconciliation

> **Status update (`2026-11-20`):** Phases 1–3 completed and verified in [execution-state.json](../../context-optimization-evidence/design-modernization-20261108/execution-state.json); the initial [change-record.json](../../context-optimization-evidence/design-modernization-20261108/change-record.json) and [scope-status.json](../../context-optimization-evidence/design-modernization-20261108/scope-status.json) remain preserved baseline records. Pre-completion "implementation remains paused" wording below is historical pre-execution context superseded by completion.

This is the complete numbered scope of the external 178-round v2.1.0 master whose hash is recorded in the [revised execution plan](design-system-modernization-plan.md). It is not implementation evidence. Every ID 1 through 178 occurs once below. Original focus/target labels are retained as historical identifiers, not assumed current paths or proof that an anti-pattern exists. Some labels name nonexistent files or symbols held elsewhere; use the source resolution section and PSI before editing.

`PRESERVE`: no rewrite; retain current implementation/contracts. An original SHIPPED label is not re-attested and may be disputed. `IMPLEMENT`: planned missing presentation delta. `VERIFY`: inspect exact current source and accept already-satisfied behavior only with evidence; implement a demonstrated gap under the linked slice gates. `SPLIT`: preserve the shipped portion and implement only the stated delta. `OPTIONAL-PRESERVE`: original optional product-policy change is not activated. `ALL` means cross-phase verification/consumer selection; `P3-*` means every affected integration slice. Each row also inherits G01..G14, all applicable C01..C16 checks, preview inspection and named host behavioral requirements under the 2026-11-09 task-scoped owner decision (device certification OUT_OF_SCOPE) and the full final suite in the main plan. A row requiring adoption stays open after primitive creation until all designated consumers migrate and pass their gates. *(Historical pre-execution baseline — superseded by [execution-state.json](../../context-optimization-evidence/design-modernization-20261108/execution-state.json): at planning time, only partial P1-A source/tests existed and implementation was paused.)* Android CLI discovered/rendered/inspected PNGs are the sole visual UI acceptance route; no emulator/device/ADB/instrumentation gate applies. Host assertions/source-contract preservation remain required; device-only certification is OUT_OF_SCOPE, never PASS.

| Round | Original focus | Original target label | Disposition | Slice | Specific correction or acceptance |
| :---: | :--- | :--- | :--- | :--- | :--- |
| 1 | Turret Dial Unification | `TurretDialTile.kt` & `SniperLargeTurretDialView.kt` | IMPLEMENT | P2-A/P3-A/P3-B | Apply linked slice contract and affected-consumer, inspected-preview and named host behavioral gates before completion. |
| 2 | Contextual Banners | `DigitalCoachBanner`, `TurretZeroedBanner`, `BallisticArcBanner` | IMPLEMENT | P1-B/P3-A/P3-D | Apply linked slice contract and affected-consumer, inspected-preview and named host behavioral gates before completion. |
| 3 | Metric Badges & Pills | `TargetDispersionMetricsGrid.kt`, `HitFactorHeroCard.kt` | IMPLEMENT | P1-A/P3-* | Apply linked slice contract and affected-consumer, inspected-preview and named host behavioral gates before completion. |
| 4 | Settings Action Rows | `SettingsAppearanceCard.kt`, `TacticalToolsBottomSheet.kt` | IMPLEMENT | P1-A/P3-B/P3-F | Apply linked slice contract and affected-consumer, inspected-preview and named host behavioral gates before completion. |
| 5 | Custom Modifiers Performance | `BounceClickModifier.kt`, `ShakeModifier.kt` | PRESERVE | All affected phases | Disputed SHIPPED claim: current bounceClick uses composed; preserve current interaction behavior, no Node rewrite. |
| 6 | Collection Stability | `compose_stability.conf` | VERIFY | P1-A | Preserve explicit List/Set/Map entries, not a broadened wildcard. |
| 7 | Touch Target Size | `TargetGroupStatsCard.kt`, `BallisticSpecCard.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 8 | Rollout Phasing | Whole repository | VERIFY | ALL | Phase transitions follow affected consumers, including existing features during Phase 1. |
| 9 | Dialog Architecture | `TargetMillingDialog.kt`, `ParTimeDialog.kt` | IMPLEMENT | ALL | C07; layout reuse only, preserve each feature parser and passive-dismiss policy. |
| 10 | BottomSheet Standard | `TacticalToolsBottomSheet.kt` | IMPLEMENT | ALL | C01/C06; migrate tools rows through the new callback-only row primitive. |
| 11 | Canvas Hot-Path Loop | `TargetShotImpactDrawer.kt` | IMPLEMENT | P3-A | G03/G04/C11; primitive mapping and effect cache invalidation, one world transform. |
| 12 | TextField State Flow | `BallisticUnitTextField.kt` | PRESERVE | All affected phases | G11; preserve draft reconciliation; no new cursor-selection guarantee. |
| 13 | Typography Hierarchy | `Type.kt` and feature text views | IMPLEMENT | P1-A/P3-* | Apply linked slice contract and affected-consumer, inspected-preview and named host behavioral gates before completion. |
| 14 | Adaptive Layouts | `TacticalSplitScreenScaffold.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 15 | Night Vision Theming | `core/designsystem` & `feature:sniper` | IMPLEMENT | P1-A/P3-B | Preserve all roles and global three-mode enum; alias feature palette in P3-B. |
| 16 | Empty & Error States | `EmptyMatchView`, `FavoritesUiState.Error` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 17 | Motion Token Harmonization | `BallisticMotion.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 18 | TalkBack String Parity | `ShotTimerLiveDisplay.kt` | IMPLEMENT | P3-C | C14; centralized resource review plus XML parity, not XML parity alone. |
| 19 | Data Grid Virtualization | `BallisticDataGrid.kt` | VERIFY | P2-D | C10; keyed eager grid exists; inspect real scroll owner before virtualization. |
| 20 | Audio RMS Deferral | `AcousticListeningRadar.kt` | IMPLEMENT | P3-C | C13; optimize caller read boundary as well as meter drawing. |
| 21 | Target Loupe Path Reuse | `TargetTouchPreviewLoupeDrawer.kt` | IMPLEMENT | P3-A | G04/C11; screen-space loupe and full text-measurement cache identity. |
| 22 | Stepper Touch Targets | `HitFactorScoringCard.kt` (`HitCounterRow`) | IMPLEMENT | P3-D | Apply linked slice contract and affected-consumer, inspected-preview and named host behavioral gates before completion. |
| 23 | Profile Draft Forms | `AddProfileScreen.kt`, `AddEditProfileViewModel.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 24 | Navigation 3 Transitions | `AppScreenNavigation.kt` | PRESERVE | All affected phases | G13; preserve Activity store ownership and route transfer keys. |
| 25 | Reticle Vector Reuse | `ReticleCanvasView.kt` | PRESERVE | P3-B | Existing reticle retains/rewinds silhouette path; optimize only another measured site. |
| 26 | Background QR Export | `ExportQrDialog.kt` | PRESERVE | P3-B | ExportQrDialog receives prebuilt bitmap; producer launches on injected dispatcher. Preserve existing offload. |
| 27 | Strict Locale.US Math | `UnitConverterUtil.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 28 | BottomSheet IME Insets | `BallisticSpecBottomSheet.kt` | IMPLEMENT | P1-C | G01/C01; no shared scroll or double inset; explicit IME/system-bar preview fixtures and host bounded-scroll/dismiss assertions. |
| 29 | RTL Segmented Control | `BallisticSpecSegmentedControl.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 30 | Tactical Snackbars | `BallisticSpecSnackbar.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 31 | Printable Dope Cards | `BallisticDopeCardCanvasRenderer.kt` | IMPLEMENT | P3-G | C16; printable palette independent of app theme; CSV bytes unchanged. |
| 32 | Binary Search Text | `BallisticSpecAutoResizeText.kt` | IMPLEMENT | P1-D | G02/C02; complete bounds/style/font invalidation and grow-back behavior. |
| 33 | Wheel Picker Snapping | `BallisticWheelPicker.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 34 | WEZ Point Pre-Packing | `WezTargetScatterCanvas.kt` | IMPLEMENT | P3-B | C12; immutable input epoch, geometry, cancellation and stale-publication checks. |
| 35 | TopBar Drag Persistence | `TopBarCustomizationBottomSheet.kt` | PRESERVE | P3-F | C15; buffer already exists; preserve explicit Save, no save on drag end or dismissal. |
| 36 | AMOLED Surface Tints | `Color.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 37 | Bounce & Ripple Coexistence | `BounceClickModifier.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 38 | Hermetic Preview Gate | Build scripts & Preview catalogs | VERIFY | ALL | Apply linked slice contract and affected-consumer, inspected-preview and named host behavioral gates before completion. |
| 39 | Counter Tabular Jitter | `BallisticAnimatedCounter.kt` | SPLIT | P1-E | Split status: preserve shipped tabular digit animation; IMPLEMENT missing full-value semantics under C03. |
| 40 | Chip 48dp Hitbox | `BallisticSpecChip.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 41 | Slider Locale.US & Haptics | `BallisticSpecSlider.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 42 | Switch Row 56dp MinHeight | `BallisticSpecSwitchRow.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 43 | Tag Contrast Compliance | `BallisticSpecTag.kt` | IMPLEMENT | P1-A | Visual acceptance: measure actual composited foreground/container contrast; no blanket AA claim. |
| 44 | Selection Row Semantics | `BallisticSpecSelectionRow.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 45 | Spectrum Slider Track | `BallisticDotColorGradientSlider.kt` | IMPLEMENT | P2-B | C09; thumb center travel, multiple widths and densities. |
| 46 | Dot Icon Vector Draw | `BallisticNoveltyDotPreviewDrawers.kt` | IMPLEMENT | P3-A | Preserve marker identities and physical geometry; change only accepted presentation roles. |
| 47 | Attachment Header Shimmer | `BallisticPhotoAttachmentHeader.kt` | IMPLEMENT | P2-B | C08/C09; mandatory absent/loading/error/ready previews; intentional 36dp-to-48dp layouts with no overlap; host close-before-action and retention traces. |
| 48 | Chart Path Reuse | `BallisticTrajectoryChart.kt` | VERIFY | P2-C | G10; four retained paths already exist; preserve label alpha 0.8 and cache/epoch structure. |
| 49 | BottomSheet Consolidation | `BallisticActionListBottomSheet.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 50 | Dropdown Chip Modernization | `BallisticSpecChip.kt` (`BallisticSpecDropdownChip`) | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 51 | Educational Content Specs | `ParameterExplanationContentView.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 52 | Canvas Pinch Guard | `TargetCanvasGestureHandler.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 53 | Pan Clamping Inlining | `TargetCanvasPanClamp.kt` | VERIFY | P3-A | C11; verify actual allocations and primitive bounds parity before change. |
| 54 | Drawing Layer Split Preservation | `TargetCanvasDrawingLayer.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 55 | Export Badge Vector Scale | `TargetBadgeDrawer.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 56 | Scanner Quad Touch Radius | `TargetScannerQuadDrawer.kt` | IMPLEMENT | P3-A | C11; hit owner is gesture handler; resolve radius-vs-diameter/screen-space policy before edit. |
| 57 | Calibration Label Offset | `TargetCalibrationDrawer.kt` | IMPLEMENT | P3-A | C11; preserve physical perpendicular label placement and invalidate effects on dotScale. |
| 58 | Canvas Sidebar Haptics | `TargetCanvasActionSidebar.kt` | IMPLEMENT | P3-A | G09/C06; preserve outer semantics and icon geometry, one haptic policy. |
| 59 | Instruction Banner Merge | `ModeInstructionBanner.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 60 | Parameters Row Badges | `BallisticParametersRow.kt` | VERIFY | P3-A | G11/W19; keep existing picker callbacks/descriptions and withdrawal policy. |
| 61 | Sniper TopBar Sensor Tints | `SniperHudTopAppBar.kt` | VERIFY | P3-B | Verify actual connection-state source and role semantics before tint changes. |
| 62 | Sector Detail Card Specs | `MatchSectorDetailSection.kt` | IMPLEMENT | P3-B | Preserve delete callback and active-state meaning; no unsolicited persistent pulse. |
| 63 | Wind Rose Pre-Calculation | `MatchWindDraft.kt` | VERIFY | P3-B | Cache only size/density invariant geometry; preserve wind angle/callback semantics. |
| 64 | Milling Calculator Dialog | `TargetMillingDialog.kt` | IMPLEMENT | P3-B | C07; milling inputs remain raw feature drafts with unchanged conversions. |
| 65 | Shot Split Pre-Formatting | `ShotSplitTable.kt` | VERIFY | P3-C | C13; format current identity/locale/unit values; no stale formatted split rows. |
| 66 | Responsive Chip Grid | `DrillPresetsDialog.kt`, `ParTimeDialog.kt` | IMPLEMENT | P3-C | C07; wrap chips without changing labels, ms parsing or action availability. |
| 67 | Sensitivity Meter Deferral | `SensitivityDialog.kt` | IMPLEMENT | P3-C | C13; caller collection, sampled text and owned capture disposal are part of this slice. |
| 68 | Scoring Zone Palette | `HitFactorScoringCard.kt` | VERIFY | P3-D | Preserve H01 scoring, sign/decimal representation and single score node. |
| 69 | Hit Factor Insights Banner | `HitFactorInsightsSection.kt` | IMPLEMENT | P3-D | Use current HitFactorTacticalCard, not a presumed InsightsSection file; retain expansion behavior. |
| 70 | Timer Transfer Dialog | `HitFactorTimerTransferDialog.kt` | VERIFY | P3-D | No separate transfer-dialog file is present; verify current route and preserve payload behavior, do not invent a new modal. |
| 71 | Twist Direction Selector | `BallisticFirearmPlatformSection.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 72 | Optics Mounting Click Units | `BallisticOpticsMountingSection.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 73 | Stability Metric Banner | `GyroscopicStabilitySection.kt` | IMPLEMENT | P3-E | Display-only badge; no gyroscopic stability formula or unit changes. |
| 74 | Powder Temp Sensitivity | `MvTemperatureNodeDefaults.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 75 | Units Card Dividers | `SettingsUnitsCard.kt` | IMPLEMENT | P3-F | G14/W19; inline distance control and current reset label remain. |
| 76 | Appearance Card Polish | `SettingsAppearanceCard.kt` | VERIFY | P3-F | Preserve existing three-theme segmented control; polish only a demonstrated layout/accessibility gap. |
| 77 | TopBar Drag Accessibility | `TopBarCustomizationBottomSheet.kt` | IMPLEMENT | P3-F | C15; localized bounded move actions share local reorder draft, explicit Save only. |
| 78 | Preview Catalog Gate | Preview catalogs | VERIFY | ALL | Apply linked slice contract and affected-consumer, inspected-preview and named host behavioral gates before completion. |
| 79 | Bitmap Downsampling & EXIF | `TargetCanvasBitmapDecoder.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 80 | Perspective Warp Validation | `PerspectiveWarpUtil.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 81 | Scoped Storage URI Hygiene | `TargetImageFileHelper.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 82 | Sub-Pixel Coordinate Clamping | `TargetImageCoordinateUtil.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 83 | Atomic Group State Mutations | `TargetAnalysisViewModel.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 84 | Zoom Stroke Scaling Bounds | `TargetZoomMetrics.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 85 | Novelty Bullet Hole Vectors | `TargetCustomDotDrawers.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 86 | Target TopBar Actions | `TargetAnalysisTopBar.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 87 | Group Stats Monospace Readout | `TargetGroupStatsCard.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 88 | Turret POI-to-POA Sync | `TargetTurretDialsSection.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 89 | Audio Buffer Hardware Sizing | `AudioCaptureManager.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 90 | Buzzer AudioTrack Synthesis | `BuzzerPlayer.kt` | PRESERVE | All affected phases | Retain audio behavior; source SHIPPED label is not device latency proof. |
| 91 | TKEO Dry-Fire Invariance | `ShotDetector.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 92 | Dual Energy Envelope Reject | `ShotDetector.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 93 | Foreground Service WakeLock | `ShotTimerService.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 94 | Hardware PTT Trigger Interop | `ShotTimerController.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 95 | Timer Mode Dialog Modernize | `OperatingModeDialog.kt` | IMPLEMENT | P3-C | Apply linked slice contract and affected-consumer, inspected-preview and named host behavioral gates before completion. |
| 96 | Lockout Preset Chips FlowRow | `LockoutDialog.kt` | IMPLEMENT | P3-C | Apply linked slice contract and affected-consumer, inspected-preview and named host behavioral gates before completion. |
| 97 | Range Environment Containers | `RangeEnvDialog.kt` | IMPLEMENT | P3-C | Apply linked slice contract and affected-consumer, inspected-preview and named host behavioral gates before completion. |
| 98 | Save Session Input Modal | `SaveSessionDialog.kt` | IMPLEMENT | P3-C | Apply linked slice contract and affected-consumer, inspected-preview and named host behavioral gates before completion. |
| 99 | RK4 Step-Size Numerical Math | `SniperBallisticsSolver.kt` | PRESERVE | All affected phases | Domain read-only; no algorithm rewrite based on the external universal-RK4 description. |
| 100 | Vector Trajectory Zero-Alloc | `VectorBallisticsEngine.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 101 | Transonic Mach Divergence | `SniperBallisticsSolver.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 102 | Moist Air Density Modeling | `VectorBallisticsEngine.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 103 | Coriolis & Eötvös Vectors | `SniperBallisticsSolver.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 104 | Gyroscopic Spin Drift Math | `SniperBallisticsSolver.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 105 | Zero Truing Solver Speed | `VectorBallisticsEngine.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 106 | CSV Trajectory RFC 4180 | `BallisticTableExporter.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 107 | Trajectory Coroutine Offload | `BallisticTrajectoryCoordinator.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 108 | Trajectory Summary Badges | `BallisticSummaryCard.kt` | IMPLEMENT | P3-G | Apply linked slice contract and affected-consumer, inspected-preview and named host behavioral gates before completion. |
| 109 | Reticle Focal Plane Scaling | `ReticleCanvasView.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 110 | WEZ Monte Carlo Background | `WezSimulationEngine.kt` | PRESERVE | All affected phases | Preserve pipeline; use WezCooperativeCancellationTest for coroutine property, centroid test for arithmetic only. |
| 111 | Sniper HUD WakeLock | `SniperHudScreen.kt` | VERIFY | P3-B | Inspect existing flag ownership; keep-screen-on only in active scope with cleanup, no permission/service expansion. |
| 112 | Stage Sector MVI Flow | `MatchManagementViewModel.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 113 | Sector Cascade Deletion | `SectorDao.kt`, `SectorEntities.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 114 | BLE GATT Auto-Reconnect | `AndroidBlePeripheralDataSource.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 115 | Sensor Fusion Orientation | `AndroidDeviceSensorDataSource.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 116 | Weather API Offline Cache | `OpenMeteoWeatherDataSource.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 117 | Compressed Dope QR Export | `ExportQrDialog.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 118 | Turret Knob Display Integrity | `SniperLargeTurretDialView.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 119 | Hit Factor Zero-Division | `CalculateHitFactorUseCase.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 120 | Score Counter Clamping | `HitFactorScoringCard.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 121 | Hit Factor Tabular Counter | `HitFactorHeroCard.kt` | IMPLEMENT | P3-D | C03; retain full score value semantics and current rounding. |
| 122 | Break-Even Tactical Advice | `CalculateTacticalBreakEvenUseCase.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 123 | Power Factor Matrix Safety | `HitFactorUseCases.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 124 | Reset Score Confirmation | `HitFactorScreen.kt` | OPTIONAL-PRESERVE | P3-D | Optional source proposal: preserve current reset action; no new confirmation/undo policy in this compatibility migration. |
| 125 | Hit Factor Transfer Lifetime | `HitFactorScreen.kt`, `HitFactorViewModel.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 126 | Power Factor Selector | `HitFactorScoringCard.kt` / `HitFactorScreen.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 127 | Notice Banner Error Variant | `BallisticSpecNoticeBanner.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 128 | Formatted Match Text Export | `HitFactorScreen.kt` (`generateHitFactorShareText`) | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 129 | Room Unique Profile Index | `TargetDatabase.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 130 | IO Coroutine Dispatching | `TargetDao.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 131 | Atomic String Transactions | `ShotTimerDao.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 132 | In-Memory Cache Invalidate | `OfflineFirstTargetRepository.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 133 | Timer Draft Autosave | `OfflineFirstShotTimerRepository.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 134 | Profile Entity Null Guards | `ShootingProfileMapper.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 135 | NonCancellable DB Writes | `ProfileSaveCancellationPolicyTest.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 136 | Orphaned Image Cleanup | `CleanUpTempImageUseCase.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 137 | Hermetic Migration Tests | `TargetDatabaseMigrationTest.kt` | PRESERVE | All affected phases | Keep schema/migrations unchanged; mandatory existing migration test remains required. |
| 138 | Active Session Scope Sync | `DefaultActiveSessionRepository.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 139 | Typed DataStore Writes | `OfflineFirstUserSettingsRepository.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 140 | Global Unit Sync Flow | `UnitAndSettingsMappers.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 141 | Energy Unit Overflow Guard | `UnitConverterUtil.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 142 | Atmospheric Pressure Guards | `UnitConverterUtil.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 143 | Reset Preferences Dialog | `SettingsScreen.kt`, `SettingsViewModel.kt` | PRESERVE | All affected phases | G14; exact existing reset-confirmation resource and semantics. |
| 144 | TopBar Persistence Buffer | `TopBarCustomizationBottomSheet.kt` | PRESERVE | P3-F | Duplicate of round 35; preserve explicit Save buffer, zero passive-dismiss writes. |
| 145 | Dynamic Language Switching | `AppLanguageManager.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 146 | System Info Standard Card | `SettingsSystemCard.kt` | VERIFY | P3-F | Inspect existing card/copy actions first; preserve technical identifiers and callbacks. |
| 147 | Velocity Unit Boundary Proof | `SettingsGlobalVelocityFailurePolicyTest.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 148 | Dark Theme Auto-Reaction | `SettingsAppearanceCard.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 149 | Domain Model Immutability | `compose_stability.conf` | PRESERVE | All affected phases | Preserve config; stability declarations do not prove every domain object immutable. |
| 150 | Strong Skipping Verification | Compiler config | VERIFY | P1-A | Verify compiler behavior only with current configuration; no dependency or blanket annotation migration. |
| 151 | Scroll Threshold Optimization | `derivedStateOf` usage | VERIFY | ALL | Only demonstrated threshold reads; do not delay discrete actions or sample domain logic. |
| 152 | Event Lambda Freshness | `rememberUpdatedState` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 153 | LazyList Recycling Types | `MultiGroupTabBar.kt`, `BallisticDataGrid.kt` | VERIFY | P2-D | C10; actual lazy lists only; grid scroll/virtualization design first. |
| 154 | Intrinsic-Safe AutoResizeText | `BallisticSpecAutoResizeText.kt` | IMPLEMENT | P1-D | Apply linked slice contract and affected-consumer, inspected-preview and named host behavioral gates before completion. |
| 155 | Edge-to-Edge System Bars | TopBars and BottomSheets | VERIFY | P1-C | C01; review inset ownership; explicit zero/nonzero system-bar/IME previews and host composition assertions; OS certification OUT_OF_SCOPE. |
| 156 | Keyboard IME Coordination | `BallisticSpecBottomSheet.kt` | IMPLEMENT | P1-C | Apply linked slice contract and affected-consumer, inspected-preview and named host behavioral gates before completion. |
| 157 | Process Death Restoration | `SavedStateHandle` & Navigation | PRESERVE | All affected phases | Retain current restoration; listed unit suites are not blanket process-death proof. |
| 158 | Adaptive Window Breakpoints | `TacticalSplitScreenScaffold.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 159 | Dynamic Locale Parity Gate | `verify_strings.ps1` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 160 | Canvas Drawing Semantics | `ReticleCanvasView.kt`, `BallisticTrajectoryChart.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 161 | Composite Card Semantics | Metric cards and rows | VERIFY | ALL | Group display-only content; do not merge away independent nested controls or locked unmerged nodes. |
| 162 | LiveRegion Shot Audio Alert | `ShotTimerLiveDisplay.kt` | IMPLEMENT | P3-C | C14; discrete deduplicated shot/status events, not every elapsed/RMS frame. |
| 163 | Touch Boundary Enforcement | All buttons, chips, icons | IMPLEMENT | ALL | C06/C09; non-overlapping 48dp preview layouts and host hit-test/callback assertions; physical touch certification OUT_OF_SCOPE. |
| 164 | Monospace Tabular Readouts | `BallisticSpecMetricBadge.kt`, `BallisticDataGrid.kt` | IMPLEMENT | P1-A/P2-D/P3-* | Apply linked slice contract and affected-consumer, inspected-preview and named host behavioral gates before completion. |
| 165 | RTL Mirroring Validation | All layouts and controls | VERIFY | ALL | Apply linked slice contract and affected-consumer, inspected-preview and named host behavioral gates before completion. |
| 166 | WCAG 2.2 AA Contrast | `Color.kt` | VERIFY | P1-A | Actual supported themes/roles and alpha compositing; fixture applicability recorded. |
| 167 | 200% Font Scaling Safety | All cards and dialogs | VERIFY | ALL | Coverage matrix: 1x/1.5x/2x, compact/short/expanded, long locale; inspect images. |
| 168 | Modal Focus Trapping | `BallisticSpecDialog.kt`, `BallisticSpecBottomSheet.kt` | VERIFY | ALL | Focused modal previews, host focus/back/dismiss assertions and preserved platform ownership; TalkBack focus-trap certification OUT_OF_SCOPE. |
| 169 | M3 Expressive Tokens | `Theme.kt`, `Color.kt` | IMPLEMENT | P1-A | Apply linked slice contract and affected-consumer, inspected-preview and named host behavioral gates before completion. |
| 170 | Centralized Type Tokens | `Type.kt` | IMPLEMENT | P1-A | Apply linked slice contract and affected-consumer, inspected-preview and named host behavioral gates before completion. |
| 171 | Harmonized Spring Motion | `BallisticMotion.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 172 | Button Family Standard | `BallisticSpecButton.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 173 | Spring FAB Components | `BallisticSpecFab.kt` | IMPLEMENT | P1-A | C06; one Material activation owner, interaction source and host-asserted haptic callback; physical sensation OUT_OF_SCOPE. |
| 174 | Card Container Hierarchy | `BallisticSpecCard.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 175 | Unified Empty State | `BallisticSpecEmptyState.kt` | PRESERVE | All affected phases | Retain current behavior; reconcile original SHIPPED assertion, no reimplementation. |
| 176 | Clean Module Boundaries | Project build configuration | PRESERVE | All affected phases | Preserve edges; source-only gate is not full graph or core-edge proof. |
| 177 | Android CLI Preview Proof | Preview catalog | VERIFY | ALL | Discover actual primitive/feature FQNs, render required fixtures and inspect PNGs as sole visual acceptance; host outcomes separate; device certification OUT_OF_SCOPE. |
| 178 | Hermetic Regression Suite | Automated test harnesses | VERIFY | ALL | All26 mandatory selectors plus mapped C01..C16/affected consumers; actual counts and native reports. |

## Current source resolution

These are existing checkout locations established by filename discovery or bounded symbolic retrieval. They correct the stale directory assumptions in the external inputs; a resolved filename alone does not prove its behavior or test execution.

| Historical label | Current source or ownership |
| :--- | :--- |
| Chart | `core/ui/src/main/java/com/eli/ballisticspec/core/ui/components/chart/BallisticTrajectoryChart.kt` |
| Grid | `core/ui/src/main/java/com/eli/ballisticspec/core/ui/components/grid/BallisticDataGrid.kt` |
| Wheel picker | Discover the existing filename; do not assume the external flat directory. |
| Target drawers/gesture handler | `feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/canvas/` |
| Target coordinate utility | `feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/util/TargetImageCoordinateUtil.kt` |
| Night palette/reticle/turret/WEZ view | `feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/` |
| Bounce modifier | `core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/modifier/BounceClickModifier.kt` (singular directory) |
| AcousticListeningRadar | Symbol inside `ShotSplitTable.kt`, not a separate file. |
| Sensitivity RMS parent | `feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/components/ShotTimerDialogs.kt` |
| ExportQrDialog | Symbol inside `feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/match/MatchManagementDialogs.kt`; receives a prebuilt bitmap. |
| QR producer | `MatchManagementViewModel.onAction`, ExportSector branch; injected-dispatcher launch. |
| HitFactorInsightsSection | No such file in filename inventory; current tactical presentation is `HitFactorTacticalCard.kt`; preserve expansion and score-based visibility. |
| HitFactorTimerTransferDialog | No separate file; inspect current route/content before any change, do not create a new workflow from a stale label. |
| CalculateHitFactorUseCase / CalculateTacticalBreakEvenUseCase | Resolve symbols in domain `HitFactorUseCases.kt`, not presumed standalone files; domain remains read-only. |
| WezSimulationEngine | Historical label; use current use-case/simulator identity and actual cooperative-cancellation test, not an invented engine file. |
| New metric/row/FAB/input/photo/turret components | Proposed APIs. Discover existing reusable equivalents first and add only genuinely missing presentation components in the owning core module. |

For all other original labels, resolve exact filename and symbol via current repository filename discovery and Serena before starting their slice. Multiple candidates, absent paths or unavailable symbol tools hold dependent source edits/claims; never create a duplicate merely to satisfy an old filename. Keep the scope row visible while resolving it.
