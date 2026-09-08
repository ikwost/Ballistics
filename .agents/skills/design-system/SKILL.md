---
name: design-system
description: >-
  Use when implementing, debugging, or modifying Material 3 components, atomic
  design tokens, BallisticUnitTextField, Canvas math, or numerical formatting.
---

# Design System

```yaml
metadata:
  modules: [":core:designsystem", ":core:ui", ":core:common"]
  package: "com.eli.testai.core.designsystem"
  scope: "UI"

```

## HARD CONSTRAINTS
```yaml
DO:
  - "Use androidx.compose.foundation.text.input.TextFieldState for all text input components to eliminate async composition cursor jump bugs."
  - "Pass TextFieldState down to UI components rather than hoisting primitive Strings for complex editable forms."
  - "Always enforce Locale.US in all editable numerical formatters: String.format(Locale.US, '%.0f', it)."
NEVER:
  - "Use legacy String-based value/onValueChange pairs with remember(key) synchronization workarounds for formatting-heavy numerical inputs."
  - "Use String.format() without Locale.US for numerical formatting (crashes on non-US locales)."
```

## COMPONENTS
```yaml
components:
  - id: "BallisticUnitTextField"
    description: "Bidirectional Compose State Synchronization for numerical inputs."
  - id: "BallisticSpecDialog"
    description: "Shared dialog component."
```
