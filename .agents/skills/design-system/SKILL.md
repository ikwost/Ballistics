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

Use shared Material3 tokens and core/common strings. Keep numerical formatting parseable with Locale.US and Canvas coordinates physical.

- Search `core/designsystem` and `core/ui` before creating a component; extend an existing one instead of duplicating it in a feature.
- New code uses `MaterialTheme` and `Spacing` tokens. Color literals are acceptable only in a named feature palette (for example `SniperHudTheme`) or user-selectable marker colors.
- No user-visible literal in `Text("...")`, `contentDescription`, or `drawText("...")`, including PNG and CSV export output (APP-19). Use `stringResource`/`UiText`.
- New string keys go to `core/common` and every discovered locale; the localization-specialist role owns translations.
- Text fields keep the String `value`/`onValueChange` API until APP-05 is decided; do not claim cursor/selection preservation. Preserve `BallisticUnitTextField`'s pending draft and `onDraftValidityChange` contract so out-of-range or partial edits block Save without overwriting committed model values.

## Verification

Review APP-05 and APP-19. Test incomplete decimals, cursor, reset, unit toggle, locale, and downstream validation when changing numeric fields.

- `& ./scripts/agent/run_test.ps1 -Class BallisticUnitTextFieldBoundaryTest -q`
- `& ./scripts/agent/run_test.ps1 -Kind instrumentation -Module :app -Class com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecTextFieldTest`
- Strings: `& ./scripts/agent/verify_strings.ps1` and `& ./scripts/agent/run_test.ps1 -Class AllLanguagesStringParityTest -q`

Optional supplements when installed (local OKF contracts take precedence): material-3, compose-performance, android-accessibility, android-localization.
