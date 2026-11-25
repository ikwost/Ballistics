---
type: Architecture Guide
title: Design system and numeric fields
description: Describes shared Material3 components, numeric text editing, and Canvas presentation.
tags: [architecture, design, text-input]
sources:
  - id: unit-text-field
    resource: ../../core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/components/BallisticUnitTextField.kt
  - resource: ../../core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/components/BallisticSpecTextField.kt
  - resource: ../../core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/theme/Theme.kt
  - resource: ../../core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/theme/Color.kt
  - resource: ../../core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/theme/Type.kt
  - resource: ../../core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/theme/Shape.kt
  - resource: ../../core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/theme/Spacing.kt
  - resource: ../../core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/theme/BallisticMotion.kt
  - resource: ../../core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/util/UiText.kt
  - resource: ../../core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/theme/BallisticPreviewEnvironment.kt
  - resource: ../../core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/preview/BallisticMultiPreviews.kt
  - resource: ../../core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/preview/BallisticUnitFieldPresets.kt
  - resource: ../../core/ui/src/main/java/com/eli/ballisticspec/core/ui/components/picker/ParameterExplanation.kt
  - id: chart-format-locale
    resource: ../../core/ui/src/main/java/com/eli/ballisticspec/core/ui/components/chart/BallisticTrajectoryChart.kt
  - resource: ../../core/ui/src/main/java/com/eli/ballisticspec/core/ui/components/BallisticNightVisionColorSlider.kt
  - resource: ../../feature/ballistics/impl/src/main/java/com/eli/ballisticspec/ui/ballistics/BallisticTableExporter.kt
  - resource: ../../core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/theme/BallisticNightVisionColorScheme.kt
  - resource: ../../core/common/src/main/res/values/strings.xml
  - resource: ../../scripts/agent/verify_strings.ps1
status: stable
---

# Design system and numeric fields

`BallisticSpecTextField` uses a `String` `value`/`onValueChange` API (there is no `BaseTextField`). `BallisticUnitTextField` wraps it with canonical value tracking, unit conversion/formatting, unit mode, display validation, and `externalResetKey`.[^unit-text-field]

## Numeric text synchronization and finite boundaries

- **Draft & Echo Reconciliation:** Initializes local `String` state with `remember(externalResetKey)` and separates the last observed canonical prop from `lastEmittedCanonical` emitted by typing. Recomposition with unchanged old props preserves pending drafts, and latest-value acknowledgment preserves trailing decimals while changed external values, explicit `externalResetKey`, and unit switches still reconcile (matched device/IME retesting and `APP-05` `TextFieldState`/cursor/selection migration remain open).
- **Converted Canonical Finite Guard (`U23`):** Verifies that the converted value is finite before updating `lastEmittedCanonical` or invoking `onCanonicalValueChange` (rejected conversions retain the raw edit for display validation and recover on subsequent valid edits; finite zero/negative values remain supported; display validation is separate from domain validation). Editable numerical formatting must remain parseable with `Locale.US`.
- **Physical Canvas Coordinates & Chart Cache:** Canvas image/domain coordinates are physical and never mirror under RTL. Distinguish normalized image space, displayed pixels, and `dp` ([Target Analysis](../features/target-analysis.md)); automation tap offsets do not define product spacing or hit-test rules.

`BallisticTrajectoryChart` bounds `labelLayoutCache` via a 64-entry LRU `LinkedHashMap` (`APP-06`) and intentionally keys `remember(...)` on `java.util.Locale.getDefault(java.util.Locale.Category.FORMAT)` (enforced by `BallisticTrajectoryChartCacheRetentionTest`; do not replace with `LocalLocale.current.platformLocale`).[^chart-format-locale]

## Components, tokens and strings

- **Modules & Palettes:** `core/designsystem` owns theme tokens (`Theme`, `Color`, `Type`, `Shape`, `Spacing`, `BallisticMotion`, dynamic color, `BallisticNightVisionColorScheme` / `BallisticNightVisionPalette` for 22 spectrum-ordered Night Vision palettes from `RED` through `WHITE_PHOSPHOR`, and `LocalNightVisionActive`) and `BallisticSpec*` base components (`BallisticSpecSegmentedControl` wraps up to 2 lines with auto-sizing); `core/ui` owns composite widgets (pickers, wheel picker, slider-only `BallisticNightVisionColorSlider` with no preset buttons, bottom sheets, trajectory chart, data grid). Under active Night Vision (`LocalNightVisionActive`), `BallisticTrajectoryChart` center indicator dots use `surfaceContainerLowest`, and Target banners/badges (`SubMoaBadgeContainer`, `BallisticArcBanner`, `DigitalCoachBanner`) switch to monochromatic `MaterialTheme.colorScheme` tokens; some non-NV feature surfaces still retain intentional photo-contrast or export literals ([MVI boundaries](mvi-architecture.md)).
- **Centralized Strings (`APP-19`):** User-facing labels, actions, accessibility descriptions, and PNG export labels belong in `core/common` resources ([Ballistic Table](../features/ballistic-table.md), [implementation status](implementation-status.md)). Discover locale directories and keys dynamically via `verify_strings.ps1` (`75` locale XML files with `1,233` keys as of `2026-11-25`); structural parity does not certify native-human translation quality or rendered layout fit.

### Localization boundaries

- **Technical Data & Schemas:** Keep machine IDs, persistence keys, interchange/CSV schema headers, developer inspection labels, preview samples, canonical cartridge designations, and compact Canvas unit symbols as technical data (never alter storage/export schemas or overflow Canvas layouts via localization; see [unit contract](unit-system.md)).
- **User-Facing Resources:** Place all user-facing phrases, format masks (including numeric/unit templates), drill names, and proper nouns in `core/common` string resources. Preserve placeholder index/type signatures across all discovered locales and keep editable/machine-readable numeric formatting compatible with `Locale.US`. Run `verify_strings.ps1` after resource edits.

## Education copy, resource audit and preview infrastructure

- **Education Copy & `U24` Resolution (`2026-10-13` -> `2026-11-01`):** `TARGET_DISTANCE` and `ZERO_DISTANCE` item callbacks remain withdrawn; `ParameterExplanation` uses `UiText.StringResource` in `core/common` for `GUN_TYPE`, `RISER_HEIGHT`, `CALIBER`, `TURRET_INCREMENT`, `UNIT_SYSTEM`, and `AMMO_PRESET`, localized MOA/MIL turret masks with isolated RTL fields, and 8 supported `CALIBER` callbacks describing marker preset diameter/display limits (`4-px` marker floor) without drag/scale claims (uncapped `W15` label-cache and `U23` prop-only leads resolved).
- **Resource Presentation Audit Limits (`2026-10-13`):** All 75 locale files remain `U19` `AUDITED_OPEN`: 99 Serbian sentinel keys showed unit/text loss, Slovak ammo-label lead stays dormant, and non-math/cosmetic exclusions are bounded.
- **Preview Infrastructure (`2026-11-01`):** `BallisticPreviewEnvironment` (`ui/theme/`), `BallisticMultiPreviews.kt` (`BallisticThemePreviews`, `BallisticDevicePreviews`, `BallisticFontScalePreviews`, `BallisticLocalePreviews`, `BallisticScreenPreviews`), and `BallisticUnitFieldPresets.kt` (`ui/preview/`) pair with feature-owned debug state providers to keep deterministic preview fixtures outside runtime routes.

[^unit-text-field]: [BallisticUnitTextField.kt](../../core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/components/BallisticUnitTextField.kt).
[^chart-format-locale]: [BallisticTrajectoryChart.kt](../../core/ui/src/main/java/com/eli/ballisticspec/core/ui/components/chart/BallisticTrajectoryChart.kt).
