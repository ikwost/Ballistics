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

`BallisticSpecTextField` uses a String `value`/`onValueChange` API.
`BallisticUnitTextField` wraps it with canonical value, conversion/formatting,
unit mode, display validation, and `externalResetKey`. There is no `BaseTextField`
component. Shared Material3/theme tokens and centralized `core/common` strings
serve the screens.

## Numeric text synchronization

The wrapper initializes a local String with `remember(externalResetKey)` and
tracks the last canonical value emitted from typing. It can preserve an echoed
edit such as a trailing decimal while reconciling changed units, external values,
and explicit reset keys. Formatting must remain parseable with `Locale.US`.
Display validation supplies error text, but a finite parsed value may still emit;
domain validation is a separate boundary. A String API does not establish perfect
cursor/selection preservation. A `TextFieldState` migration remains APP-05 in the
[requirements register](implementation-status.md); test typing, cursor,
incomplete decimals, locale, unit toggles, and external resets when changing it.

Canvas image/domain positions are physical coordinates and do not mirror for RTL.
Distinguish image coordinates, displayed pixels, and dp; see
[Target Analysis](../features/target-analysis.md). Automation tap offsets do not
define product spacing or hit-test rules.

## Converted canonical finite boundary

`BallisticUnitTextField` checks that the supplied conversion result is finite
before updating `lastEmittedCanonical` or calling `onCanonicalValueChange`. A
rejected conversion leaves the raw edit for display validation, and a later valid
edit recovers. Finite zero/negative values remain supported; no domain range rule
is introduced. Evidence, test counts and limits are in the
[U23 checkpoint](../audits/math/report.md#u23-converted-canonical-finite-boundary-checkpoint-2026-10-09);
cursor/IME/device lifecycle behavior and the APP-05 migration remain open.

## Components, tokens and strings

`core/designsystem` holds the theme (`Theme`, `Color`, `Type`, `Shape`, `Spacing`,
`BallisticMotion`, dynamic color support) and `BallisticSpec*` base components.
`core/ui` holds composite components: pickers, wheel picker, bottom sheets,
trajectory chart and data grid. Feature code still uses many raw `dp` and some
`Color(0x…)` literals; `SniperHudTheme` is a deliberate feature palette.
User-facing labels, actions, accessibility descriptions and export prose belong
in `core/common` string resources; see [localized export labels](../reports/localized-export-labels.md)
and APP-19 in [implementation status](implementation-status.md). Discover locale
files and keys when validating instead of prescribing a fixed count. Structural
parity does not establish native-language approval or rendered layout quality.

### Localization boundaries

- Keep machine identifiers, persistence keys, interchange/CSV schema headers,
  developer inspection labels and preview-only samples as technical data. A
  localization change must not silently change a storage or export schema.
- Keep canonical cartridge designations and deliberately stable unit symbols as
  technical data, with presentation mapping outside domain models. Do not replace
  a compact Canvas symbol with a longer explanatory label without checking layout.
- Put user-facing phrases and format masks in resources, including phrases that
  contain numeric values, units or punctuation. Preserve placeholder signatures
  and resource parity across all discovered locales. Editable and machine-readable
  numerical formatting remains compatible with `Locale.US` parsing.
- User-facing drill names and proper nouns use resource keys even when their
  wording is retained across languages; locales can provide appropriate renderings.

Run `verify_strings.ps1` for structural and argument-signature checks after resource
changes. These rules preserve the applicable policy from the completed string
audit; its historical migration totals and unsupported blanket PASS claims are
not current verification.


## Shared education unit contract discovery, 2026-10-13

The [completed shared source registration](../audits/math/report.md#shared-whole-file-registration-and-u24-discovery-2026-10-13) records U24 after its [full initial HIGH audit](../audits/math/reference/shared-source-record-v1/u24-initial-high-audit.json). ParameterExplanation callbacks receive an active Any? item without range-unit context. TARGET_DISTANCE uses a yard-based MOA inch coefficient and metre-based MRAD centimetre coefficient on the same narrowed input; numeric preset 100 therefore yields incorrect metre MOA or yard MRAD education. ZERO_DISTANCE can label metre 100 as `100 yd Zero`. These confirmed source output failures leave solver/input state separate; static trajectory/catalogue accuracy remains unverified. This chronologically supersedes earlier educational exclusion while preserving history. No repair/withdrawal/unit-aware design is implemented.

[W15 chart cache and U23 shared editor leads](../audits/math/reference/shared-source-record-v1/open-source-leads.json) remain source leads: label cache storage across distinct result labels has no explicit cap, while prop-only replacement can retain remembered draft/validation in the generic editor. Runtime heap impact and changed production validator acceptance are unverified; existing inspection-epoch and transformed-finite boundary repairs remain intact. Tests/runtime/IME/device/allocation NOT_RUN in this registration.


## Resource presentation audit limits, 2026-10-13

The [completed bounded initial resource audit](../audits/math/report.md#resource-source-registration-and-bounded-presentation-audit-2026-10-13) retains an [independent98-row proof](../audits/math/reference/resource-source-record-v1/physical-resource-review-table.json). All75 strings remain U19 AUDITED_OPEN; structural760-key/token parity does not establish physical wording or translation correctness. [99 Serbian sentinel keys](../audits/math/reference/resource-source-record-v1/serbian-sentinel-findings.json) confirm meaningful unit/text loss with exact caller evidence, without claiming all99 live. Unsupported MV-Temp control badge, quarter-MOA .25inch wording and sub-mm calibration accuracy promise remain pending repair; Slovak ammo-label lead is dormant, with no demonstrated live mass conversion defect. U24 executable mixed-unit education remains separately open. Thirteen text and ten individually viewed icon exclusions are bounded nonmath/cosmetic reviews, not scientific approval. Generator physical text REVIEW is unchanged; no application/resource/tool/schema repair or runtime verification accompanies this registration.


## Final nondevice integration checkpoint, 2026-10-19

The [educational copy execution review](../audits/math/reference/educational-copy-v1/integration/final-execution-review.md)
records194 PASS across PhysicalCopy6, ResourcePresentationSemantic7,
StringParity4, DistanceWithdrawal118 and DistanceCaller59. At that 2026-10-19
checkpoint, all 75 discovered locale XML files had 761 keys with structural parity
(now expanded to 1,196 keys across all 75 locale files as checked by
`verify_strings.ps1` on 2026-11-01; see also
[implementation status](implementation-status.md)). Exactly two owned copy
bodies changed and one localized format key was added per file; only eight
supported CALIBER callbacks changed in Kotlin. Gun presets describe baseline
caliber/turret/riser values; caliber education describes marker preset diameter
and display limits, with no drag/calibration-scale claim. Unsupported callbacks
remain null; withdrawn mixed-unit distance callbacks remain withdrawn.

Structural/executable-formula exclusions are exact path/hash reviews, not
translation fluency or physical wording approval. Remaining numeric labels,
four-pixel marker floor, native-language semantics, RTL/device rendering and
scientific calibration remain qualified. The retained Chart and Buzzer
whole-file rows keep their original reused-context provenance and limitations;
wrapping them for scanner schema does not create a fresh review.

## Pending numeric drafts, 2026-10-19

The [numeric editor recovery](../reports/numeric-editor-recovery.md) distinguishes the last
observed canonical prop from the last value emitted by typing. Recomposition with
unchanged old props no longer overwrites a pending draft, while a latest-value
acknowledgment preserves its trailing decimal. Changed external values, explicit
reset keys and units still reconcile. The String API, finite-conversion rejection
and validation/emission policy remain unchanged. No arbitrary callback-version or
device cursor guarantee follows. New controlled composition7 plus existing
boundary12, screen9 and ViewModel34 tests pass; matched device retesting is pending.

## Current education and preview infrastructure, 2026-11-01

The historical U24 discovery above is superseded by the distance-callback
withdrawal recorded in the 2026-10-19 checkpoint. `ParameterExplanation` now
uses `UiText` for its title, description, influence, recommendations and optional
item specs. GUN_TYPE, RISER_HEIGHT, CALIBER, TURRET_INCREMENT, UNIT_SYSTEM and
AMMO_PRESET use `UiText.StringResource` keys in `core/common`. Resource-backed
format masks alone do not establish complete translation of arguments. The
[Phase 4 repair](../reports/phase4-application-repair.md) moves turret prose into
localized MOA/MIL masks with technical numeric arguments and isolated RTL fields.
TARGET_DISTANCE and ZERO_DISTANCE item callbacks
remain withdrawn; this is not a new unit-aware education implementation.

`BallisticPreviewEnvironment` in `ui/theme/` supplies the shared visual preview
wrapper. `ui/preview/BallisticMultiPreviews.kt` defines `BallisticThemePreviews`,
`BallisticDevicePreviews`, `BallisticFontScalePreviews`, `BallisticLocalePreviews`
and the combined `BallisticScreenPreviews`. `BallisticUnitFieldPresets.kt`
provides reusable numeric-field presets. Feature-owned debug state providers
keep deterministic samples outside runtime route wiring. See the
[preview implementation record](../reports/android-preview-readiness-plan.md)
for recorded evidence, remaining visual defects and runtime limitations.
