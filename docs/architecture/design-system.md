---
type: Architecture Guide
title: Design system and numeric fields
description: Describes shared Material3 components, numeric text editing, and Canvas presentation.
tags: [architecture, design, text-input]
sources:
  - resource: ../../core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/components/BallisticUnitTextField.kt
  - resource: ../../core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/components/BallisticSpecTextField.kt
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
