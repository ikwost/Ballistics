---
type: Architecture Guide
title: Design system and numeric fields
description: Describes shared Material3 components, numeric text editing, and Canvas presentation.
tags: [architecture, design, text-input]
sources:
  - resource: ../../core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/components/BallisticUnitTextField.kt
  - resource: ../../core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/components/BallisticSpecTextField.kt
  - resource: ../../scripts/agent/verify_strings.ps1
  - resource: ../../core/ui/src/main/java/com/eli/ballisticspec/core/ui/components/picker/ParameterExplanation.kt
  - resource: ../../core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/theme/BallisticPreviewEnvironment.kt
  - resource: ../../core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/preview/BallisticMultiPreviews.kt
  - resource: ../../core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/preview/BallisticUnitFieldPresets.kt
status: stable
---

# Design system and numeric fields

`BallisticSpecTextField` uses a `String` `value`/`onValueChange` API (there is no `BaseTextField`). `BallisticUnitTextField` wraps it with canonical value tracking, unit conversion/formatting, unit mode, display validation, and `externalResetKey`.

## Numeric text synchronization and finite boundaries

- **Draft & Echo Reconciliation ([numeric editor recovery](../reports/numeric-editor-recovery.md)):** Initializes local `String` state with `remember(externalResetKey)` and separates the last observed canonical prop from `lastEmittedCanonical` emitted by typing. Recomposition with unchanged old props preserves pending drafts, and latest-value acknowledgment preserves trailing decimals while changed external values, explicit `externalResetKey`, and unit switches still reconcile (controlled composition `7` + boundary `12` + screen `9` + ViewModel `34` host PASS; matched device/IME retesting and `APP-05` `TextFieldState`/cursor/selection migration remain open).
- **Converted Canonical Finite Guard ([U23 checkpoint](../audits/math/report.md#u23-converted-canonical-finite-boundary-checkpoint-2026-10-09)):** Verifies that the converted value is finite before updating `lastEmittedCanonical` or invoking `onCanonicalValueChange` (rejected conversions retain the raw edit for display validation and recover on subsequent valid edits; finite zero/negative values remain supported; display validation is separate from domain validation). Editable numerical formatting must remain parseable with `Locale.US`.
- **Physical Canvas Coordinates:** Canvas image/domain coordinates are physical and never mirror under RTL. Distinguish normalized image space, displayed pixels, and `dp` ([Target Analysis](../features/target-analysis.md)); automation tap offsets do not define product spacing or hit-test rules.

## Components, tokens and strings

- **Modules & Palettes:** `core/designsystem` owns theme tokens (`Theme`, `Color`, `Type`, `Shape`, `Spacing`, `BallisticMotion`, dynamic color) and `BallisticSpec*` base components; `core/ui` owns composite widgets (pickers, wheel picker, bottom sheets, trajectory chart, data grid). Some feature screens still contain raw `dp` or `Color(0x...)` literals; `SniperHudTheme` is an intentional feature palette.
- **Centralized Strings (`APP-19`):** User-facing labels, actions, accessibility descriptions, and PNG export labels belong in `core/common` resources ([localized export labels](../reports/localized-export-labels.md), [implementation status](implementation-status.md)). Discover locale directories and keys dynamically (75 locale XML files with `1,196` keys as of `2026-11-01`); structural parity does not certify native-human translation quality or rendered layout fit.

### Localization boundaries

- **Technical Data & Schemas:** Keep machine IDs, persistence keys, interchange/CSV schema headers, developer inspection labels, preview samples, canonical cartridge designations, and compact Canvas unit symbols as technical data (never alter storage/export schemas or overflow Canvas layouts via localization).
- **User-Facing Resources:** Place all user-facing phrases, format masks (including numeric/unit templates), drill names, and proper nouns in `core/common` string resources. Preserve placeholder index/type signatures across all discovered locales and keep editable/machine-readable numeric formatting compatible with `Locale.US`. Run `verify_strings.ps1` after resource edits.

## Education copy, resource audit and preview infrastructure

- **Education Copy & `U24` Resolution (`2026-10-13` -> `2026-11-01`):**
  - Initial [shared source registration](../audits/math/report.md#shared-whole-file-registration-and-u24-discovery-2026-10-13) and [U24 HIGH audit](../audits/math/reference/shared-source-record-v1/u24-initial-high-audit.json) identified unit-context mismatches in `ParameterExplanation` (`TARGET_DISTANCE` and `ZERO_DISTANCE` callbacks using fixed yard/metre assumptions on raw `100`), plus [open source leads](../audits/math/reference/shared-source-record-v1/open-source-leads.json) for uncapped `W15` chart label-cache growth and `U23` generic editor prop-only draft retention.
  - Superseded in the `2026-10-19` [educational copy execution review](../audits/math/reference/educational-copy-v1/integration/final-execution-review.md) (`194` PASS: `PhysicalCopy` 6, `ResourcePresentationSemantic` 7, `StringParity` 4, `DistanceWithdrawal` 118, `DistanceCaller` 59 across 75 locales / 761 keys at that checkpoint) and `2026-11-01` [Phase 4 repair](../reports/phase4-application-repair.md): `TARGET_DISTANCE` and `ZERO_DISTANCE` item callbacks remain withdrawn; `ParameterExplanation` uses `UiText` (`UiText.StringResource` in `core/common` for `GUN_TYPE`, `RISER_HEIGHT`, `CALIBER`, `TURRET_INCREMENT`, `UNIT_SYSTEM`, `AMMO_PRESET`), localized MOA/MIL turret masks with isolated RTL fields, and 8 supported `CALIBER` callbacks describing marker preset diameter/display limits (4-px marker floor) without drag/scale claims.
- **Resource Presentation Audit Limits (`2026-10-13`):** The [bounded resource audit](../audits/math/report.md#resource-source-registration-and-bounded-presentation-audit-2026-10-13) and [98-row proof](../audits/math/reference/resource-source-record-v1/physical-resource-review-table.json) keep all 75 locale files `U19` `AUDITED_OPEN` ([99 Serbian sentinel keys](../audits/math/reference/resource-source-record-v1/serbian-sentinel-findings.json) showed unit/text loss; Slovak ammo-label lead is dormant; 13 text and 10 icon exclusions are bounded non-math/cosmetic reviews; Chart/Buzzer whole-file rows retain reused-context provenance).
- **Preview Infrastructure (`2026-11-01`):** `BallisticPreviewEnvironment` (`ui/theme/`), `BallisticMultiPreviews.kt` (`BallisticThemePreviews`, `BallisticDevicePreviews`, `BallisticFontScalePreviews`, `BallisticLocalePreviews`, `BallisticScreenPreviews`), and `BallisticUnitFieldPresets.kt` (`ui/preview/`) pair with feature-owned debug state providers to keep deterministic preview fixtures outside runtime routes (see [preview implementation record](../reports/android-preview-readiness-plan.md)).
