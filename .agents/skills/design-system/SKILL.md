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
  primary_adr: "ADR-001"
```

## HARD CONSTRAINTS
```yaml
DO:
  - "Initialize text input synchronously in remember(key) directly with canonical value."
  - "Reconcile external changes synchronously in the composable body before rendering child components."
  - "Preserve trailing decimal points and active cursor positions when the user actively edits the field by suppressing updates if canonicalValue == lastEmittedCanonical."
  - "Always enforce Locale.US in all editable numerical formatters: String.format(Locale.US, '%.0f', it)."
NEVER:
  - "Initialize with empty string \"\" and mutate state inside a remember block (causes snapshot race conditions and double recompositions)."
  - "Mutate internal text inside remember blocks (causes infinite composition loops or cursor jump bugs)."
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
