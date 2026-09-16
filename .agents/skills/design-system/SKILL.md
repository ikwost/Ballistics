---
name: design-system
description: Use when changing Material3 components, design tokens, BallisticUnitTextField numeric editing, Canvas presentation, or formatting.
---

# design-system

Modules: :core:designsystem, :core:ui, :core:common

Implementation package: com.eli.ballisticspec.core.designsystem. API package names may differ; module ownership defines boundaries.

Read the [agent workflow](../../../docs/agent-workflows.md) for commands and optional
platform references. Use available host skills only when relevant; none of the
Gemini-specific global skill paths is required.

## Implemented text APIs

BallisticSpecTextField exposes String value/onValueChange. BallisticUnitTextField
wraps it with canonicalValue, onCanonicalValueChange, isMetric, conversion/format
functions, display validation and externalResetKey. There is no BaseTextField API.

The wrapper initializes local String state with remember(externalResetKey), tracks
lastEmittedCanonical and reconciles changed units/external values before rendering.
Preserve echoed user text and incomplete edits. Validation supplies error text; a
finite parsed value may still emit, so downstream domain validation remains needed.

## UI constraints

- Keep parseable numerical formatting in Locale.US. Test incomplete decimal text,
  external reset, unit change, negative input where supported, and locale changes.
- Use Material3/theme tokens and existing atomic components rather than per-screen
  copies. Use accessible semantics and centralized core/common string resources.
- Canvas domain/image positions are physical coordinates; RTL presentation must
  not mirror them. Distinguish image coordinates from display pixels and dp.
- A tap offset used in automation is not a product spacing or hit-test requirement.

TextFieldState adoption remains a proposed migration (APP-05 in
[implementation status](../../../docs/architecture/implementation-status.md)).
Do not claim current String APIs guarantee perfect selection/cursor behavior.

## References

- [Current text synchronization rationale](references/adr-001-rationale-textfield.md)
- [Numeric wrapper](../../../core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/components/BallisticUnitTextField.kt)
- [Base styled component](../../../core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/components/BallisticSpecTextField.kt)
