---
name: design-system
description: Use when changing Material3 theme, colors, typography, spacing or motion tokens, shared components in core/designsystem or core/ui (pickers, bottom sheets, charts), BallisticUnitTextField numeric editing, user-visible strings, Canvas presentation, or formatting.
---

# design-system

Modules: :core:designsystem (theme, tokens, base components), :core:ui (shared composite components and UI helpers), :core:common (strings)
Implementation package: com.eli.ballisticspec.core.designsystem. API package names may differ; module ownership defines boundaries.

Read the [OKF contract](../../../docs/architecture/design-system.md) and [agent workflow](../../../docs/agent-workflows.md) before editing. The contract records current shipped behavior; open APP requirements remain in the central register.

## Entry points

- Theme and tokens: `core/designsystem/.../ui/theme/` ([Theme.kt](../../../core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/theme/Theme.kt), [Spacing.kt](../../../core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/theme/Spacing.kt), `Color.kt`, `Type.kt`, `Shape.kt`, `BallisticMotion.kt`).
- Base components: `core/designsystem/.../ui/components/` (`BallisticSpec*`, [BallisticUnitTextField.kt](../../../core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/components/BallisticUnitTextField.kt)).
- Composite components: `core/ui/.../components/` (pickers such as [BallisticSpecPickerField.kt](../../../core/ui/src/main/java/com/eli/ballisticspec/core/ui/components/picker/BallisticSpecPickerField.kt), bottom sheets, chart, data grid).

## Action constraints

- Use shared `MaterialTheme` and `Spacing` tokens; color literals are permitted only in named feature palettes (e.g., `BallisticNightVisionColorScheme` / `ballisticNightVisionColorScheme`) or marker colors.
- Search `core/designsystem` and `core/ui` before creating components; extend existing components instead of duplicating in features.
- No user-visible literal strings in `Text("...")`, `contentDescription`, or `drawText("...")`, including PNG exports (APP-19; CSV headers stay canonical English/ASCII); use `stringResource`/`UiText`.
- New string keys go to `core/common` and all discovered locales; localization-specialist owns translations.
- Text fields retain String `value`/`onValueChange` API until APP-05 is decided; do not claim cursor/selection preservation. Preserve `BallisticUnitTextField`'s pending draft and `onDraftValidityChange` contract so invalid edits block Save without overwriting committed values.
- Keep numerical formatting parseable with `Locale.US` and Canvas coordinates physical.
- `BallisticTrajectoryChart` intentionally keys `remember(...)` for its 64-entry LRU `labelLayoutCache` on `java.util.Locale.getDefault(Locale.Category.FORMAT)` (enforced by `BallisticTrajectoryChartCacheRetentionTest`; never replace with `LocalLocale.current.platformLocale`).

## Verification

Review APP-05 and APP-19; test incomplete decimals, cursor, reset, unit toggle, locale, and downstream validation:
- `& ./scripts/agent/run_test.ps1 -Class BallisticUnitTextFieldBoundaryTest -q`
- `& ./scripts/agent/run_test.ps1 -Kind instrumentation -Module :app:androidApp -Class com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecTextFieldTest`
- Strings: `& ./scripts/agent/verify_strings.ps1` and `& ./scripts/agent/run_test.ps1 -Class AllLanguagesStringParityTest -q`
- Previews & A11y: Select required previews, runtime checks, and deadlines under the [canonical change policy](../../../docs/agent-workflows.md#proportionate-change-verification). For required previews, run `& ./scripts/agent/render_all_previews.ps1 -TargetModule :core:designsystem` (or `:core:ui`; requires Android CLI; reports rendering separately from the observed layout-bounds screen; physical touch regions/accessibility remain `NOT_RUN` without runtime evidence). Visually inspect modified components across core permutations (Light/Dark, Compact/Expanded, Font Scale/RTL).

Optional supplements when installed (local OKF contracts take precedence): material-3, jetpack-compose-performance, android-accessibility, android-localization.

Verification selection and readiness follow the [canonical change policy](../../../docs/agent-workflows.md#proportionate-change-verification).
