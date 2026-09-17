---
name: design-system
description: Use when changing Material3 components, design tokens, BallisticUnitTextField numeric editing, Canvas presentation, or formatting.
---

# design-system

Modules: :core:designsystem, :core:ui, :core:common
Implementation package: com.eli.ballisticspec.core.designsystem. API package names may differ; module ownership defines boundaries.

Read the [OKF contract](../../../docs/architecture/design-system.md) and [agent workflow](../../../docs/agent-workflows.md) before editing. The contract records current shipped behavior; open APP requirements remain in the central register.

## Action constraints

Use shared Material3 tokens and core/common strings. Keep numerical formatting parseable with Locale.US and Canvas coordinates physical.

## Verification

Review APP-05; test incomplete decimals, cursor, reset, unit toggle, locale, and downstream validation when changing numeric fields.
