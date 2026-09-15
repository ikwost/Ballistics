---
name: mvi-architecture
description: >-
  Use when implementing, debugging, or modifying MVI architecture,
  Unidirectional Data Flow (UDF), StateFlow management, Domain Use Cases,
  multi-module architecture, or dependency boundaries.
---

# MVI Architecture

```yaml
metadata:
  modules: [":core:ui", ":core:domain"]
  package: "com.eli.ballisticspec"
  scope: "UI | DOMAIN"
  primary_adr: ["ADR-001", "ADR-002"]

```

## TIER 2 PLATFORM INHERITANCE
This project relies on standard Modern Android Development patterns. When scaffolding UI architectures, you MUST also refer to the global Tier 2 platform definitions:
- **`android-architecture`**
- **`android-viewmodel-state-manager`**

## HARD CONSTRAINTS
```yaml
DO:
  - "Declare all repository interfaces in :core:domain and implementations in :core:data."
  - "Expose public interfaces and navigation destinations via :feature:<name>:api modules."
  - "Place internal implementation, Compose screens, ViewModels, and private UI components in :feature:<name>:impl modules."
  - "Route cross-feature communication via :api contracts or domain use cases."
  - "Adhere to strict MVI principles: a single immutable data class representing the entire UI state, and a sealed interface representing all possible user actions."
  - "Expose a single onAction(action: UiAction) method in ViewModels for UI dispatch."
  - "Exempt high-frequency continuous Compose gestures (Canvas pan/pinch-zoom) from the MVI loop; these MUST be held in local Composable Animatable/MutableState to prevent 60Hz GC churn."
  - "Expose UI state via StateFlow<UiState> using Kotlin explicit backing fields."
  - "Isolate business rules and repository orchestrations into Single-Responsibility Use Cases."
  - "Return AppResult<T, AppError> for operations that can fail, rather than throwing uncaught exceptions."
NEVER:
  - "Introduce direct dependencies between two :feature:*:impl modules."
  - "Reference other feature :impl packages directly from a feature module."
  - "Fragment mutable state across multiple variables in ViewModels."
  - "Leak business logic and repository coordination into presentation layers (ViewModels and Composables)."
```

## COMPONENTS
```yaml
components:
  - id: "StateFlow"
    description: "Two-tier reactive streams combine long-lived repository flows with user actions via combine, map, and stateIn."
  - id: "Aggregated Feature Use Cases"
    description: "Related use cases are bundled into an immutable holder class per feature to simplify constructor injection and testing."

dependency_injection:
  framework: "Koin (koin-android, koin-androidx-compose)"
  assembly_point: ":app/AppModule.kt"
  patterns:
    - "Declare module-scoped Koin modules in each :feature:*:impl module."
    - "Use constructor injection for ViewModels, UseCases, and Repositories."
    - "Bind repository interfaces (:core:domain) to implementations (:core:data) via single<Interface> { Impl() }."
    - "Use viewModelOf() factory for ViewModel declarations."
  forbidden:
    - "Never use Hilt or manual DI — Koin is the sole canonical DI framework."
    - "Never inject Android Context into ViewModels; use Koin's androidContext() only in :core:data and :app."
```



## REFERENCES
- [ adr-001-rationale-mvi.md ](./references/adr-001-rationale-mvi.md)
- [ adr-002-rationale.md ](./references/adr-002-rationale.md)

