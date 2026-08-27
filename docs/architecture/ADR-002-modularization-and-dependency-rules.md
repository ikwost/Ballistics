# ADR-002: Multi-Module Architecture and Dependency Boundaries

## Status
**ACCEPTED** (2026-08-25)

---

## Context & Problem Statement
Monolithic Android modules lead to slow build times, accidental tight coupling between unrelated features, and lack of clear architectural ownership. A principled multi-module architecture is required to ensure scalable builds and strict interface boundaries.

---

## Architectural Decisions & Invariants

### 1. Modular Hierarchy
The codebase is structured into three distinct layers:

```
                                    ┌──────────────┐
                                    │     :app     │
                                    └──────┬───────┘
                                           │
         ┌───────────────────┬─────────────┴──────────────┬───────────────────┐
         ▼                   ▼                            ▼                   ▼
┌──────────────────┐┌──────────────────┐        ┌──────────────────┐┌──────────────────┐
│ :feature:target  ││:feature:ballistics│       │:feature:favorites││:feature:settings │
│   :api / :impl   ││   :api / :impl   │        │   :api / :impl   ││   :api / :impl   │
└────────┬─────────┘└────────┬─────────┘        └────────┬─────────┘└────────┬─────────┘
         │                   │                           │                   │
         └───────────────────┴─────────────┬─────────────┴───────────────────┘
                                           ▼
                         ┌───────────────────────────────────┐
                         │            :core Layer            │
                         │ :model, :domain, :data, :ui,      │
                         │ :designsystem, :common, :navigation│
                         └───────────────────────────────────┘
```

### 2. Core Module Responsibilities
- **`:core:model`**: Pure Kotlin data classes, domain models, enums (`UserSettings`, `ShootingProfile`, `UnitPreferences`), and domain errors (`DataError`, `Result`). Zero Android framework dependencies.
- **`:core:domain`**: Use cases, business logic algorithms (ballistics math, grouping geometry), repository interfaces, and scanner contracts.
- **`:core:data`**: Repository implementations (`OfflineFirstUserSettingsRepository`, `DefaultActiveSessionRepository`, `DefaultTargetRepository`), Room DAOs, Proto DataStore serializers, and Room entity mappers.
- **`:core:ui` / `:core:designsystem`**: Shared Compose UI components, theme palettes, typography, and canvas rendering utilities.
- **`:core:navigation`**: Type-safe navigation contracts, `AppNavigator`, and navigation composition locals.

### 3. Feature API / Implementation Separation (`:api` vs `:impl`)
- **`:feature:<name>:api`**: Public interfaces, navigation destinations, and contract interfaces exposed to other modules.
- **`:feature:<name>:impl`**: Internal implementation, Compose screens, ViewModels, and private UI components.
- Direct dependencies between two `:feature:*:impl` modules are **strictly forbidden**. Cross-feature communication routes via `:api` contracts or domain use cases.

### 4. Dependency Injection Assembly in `:app`
- `:app` is the only module that depends on all `:feature:*:impl` and `:core:*` modules.
- It provides top-level Koin dependency injection configuration (`AppModule.kt`) and the primary `MainActivity`.

---

## Consequences & Verification
- **Fast Incremental Builds**: Changes inside a feature's `:impl` module do not invalidate or rebuild other feature modules.
- **Compile-Time Boundary Enforcement**: Prohibits circular dependencies and unapproved cross-feature coupling.
