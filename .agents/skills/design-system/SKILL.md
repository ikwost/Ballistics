---
name: design-system
description: >-
  Use when implementing, debugging, or modifying Material 3 components, atomic
  design tokens, BaseTextField (Move BaseTextField and bidirectional ballistic numerical behavior to :core:ui or :feature:ballistics), Canvas math, or numerical formatting.
---

# Design System

```yaml
metadata:
  modules: [":core:designsystem", ":core:ui", ":core:common"]
  package: "com.eli.ballisticspec.core.designsystem"
  scope: "UI"
  related_adr: "ADR-001"
```

## TIER 2 PLATFORM INHERITANCE
This project relies on standard Modern Android Development patterns. When scaffolding new features, you MUST also refer to the global Tier 2 platform definitions:
- **`android-architecture`**
- **`android-viewmodel-state-manager`** (Mandatory for implementing the reactive UI State, 5-flow combine limits, and SavedStateHandle lifecycle tied to this feature's ViewModel)

## HARD CONSTRAINTS
```yaml
DO:
  - "Use androidx.compose.foundation.text.input.TextFieldState for all text input components to eliminate async composition cursor jump bugs."
  - "Pass TextFieldState down to UI components rather than hoisting primitive Strings for complex editable forms."
NEVER:
  - "Use legacy String-based value/onValueChange pairs with remember(key) synchronization workarounds for formatting-heavy numerical inputs."
```

## COMPONENTS
```yaml
components:
  - id: "BaseTextField (Move BaseTextField and bidirectional ballistic numerical behavior to :core:ui or :feature:ballistics)"
    description: "Bidirectional Compose State Synchronization for numerical inputs."
  - id: "BallisticSpecDialog"
    description: "Shared dialog component."
```






## REFERENCES
- [ adr-001-rationale-textfield.md ](./references/adr-001-rationale-textfield.md)

