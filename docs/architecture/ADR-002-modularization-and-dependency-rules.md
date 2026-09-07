# ADR-002: Multi-Module Architecture and Dependency Boundaries

## Status
**ACCEPTED** (2026-08-25)

---

## Context & Problem Statement
Monolithic Android modules lead to slow build times, accidental tight coupling between unrelated features, and lack of clear architectural ownership. A principled multi-module architecture is required to ensure scalable builds and strict interface boundaries.

---

## Architectural Decisions & Invariants

### 1. Modular Hierarchy
The codebase is structured into three distinct layers across 22 modules:

```
                                      ┌──────────────┐
                                      │     :app     │
                                      └──────┬───────┘
                                             │
   ┌───────────────────┬──────────────┬──────┴───────┬──────────────┬───────────────────┬───────────────────┐
   ▼                   ▼              ▼              ▼              ▼                   ▼                   ▼
┌──────────────┐┌──────────────┐┌──────────────┐┌──────────────┐┌──────────────┐┌──────────────┐┌──────────────┐
│:feature:     ││:feature:     ││:feature:     ││:feature:     ││:feature:     ││:feature:     ││:feature:     │
│target        ││ballistics    ││favorites     ││settings      ││shottimer     ││hitfactor     ││sniper        │
│:api / :impl  ││:api / :impl  ││:api / :impl  ││:api / :impl  ││:api / :impl  ││:api / :impl  ││:api / :impl  │
└──────┬───────┘└──────┬───────┘└──────┬───────┘└──────┬───────┘└──────┬───────┘└──────┬───────┘└──────┬───────┘
       │               │               │               │               │               │               │
       └───────────────┴───────────────┴───────┬───────┴───────────────┴───────────────┴───────────────┘
                                               ▼
                             ┌───────────────────────────────────┐
                             │            :core Layer            │
                             │ :model, :domain, :data, :ui,      │
                             │ :designsystem, :common,           │
                             │ :navigation                       │
                             └───────────────────────────────────┘
```

### 2. Complete Module Registry (22 Modules)
- **Application (`1`)**: `:app` (Root DI wiring, `MainActivity`, `AppScreenNavigation`).
- **Core Platform (`7`)**:
  - `:core:common`: Android string resources, app branding, shared utilities.
  - `:core:model`: Pure Kotlin immutable data models (`UserSettings`, `ShootingProfile`, `UnitPreferences`, `HitFactorScore`, `SniperFiringSolution`).
  - `:core:domain`: Business logic, physics solvers (`BallisticTrajectoryMath`, `SniperBallisticsSolver`), repository interfaces, and use cases.
  - `:core:data`: Persistence implementations (`OfflineFirstTargetRepository`, `OfflineFirstUserSettingsRepository`, `DefaultActiveSessionRepository`, `OfflineFirstShotTimerRepository`), Room DAOs, DataStore serializers.
  - `:core:ui`: Shared composable components, pickers, and view wrappers.
  - `:core:designsystem`: Material 3 theme palette, typography, atomic components, and centralized icons (`BallisticIcons`).
  - `:core:navigation`: Type-safe navigation contracts, `AppNavigator`, `LocalAppNavigator`.
- **Features (`14 = 7 API + 7 Impl`)**:
  - `:feature:target:api` / `:feature:target:impl`: Target canvas, homography perspective scanner, bullet hole marking, scale calibration, group statistics.
  - `:feature:ballistics:api` / `:feature:ballistics:impl`: Exterior ballistics drop table, trajectory simulation, custom ranges, turret clicks.
  - `:feature:favorites:api` / `:feature:favorites:impl`: Saved rifle and ammo profiles, authoring/editing forms.
  - `:feature:settings:api` / `:feature:settings:impl`: Global unit system SSOT triad, appearance themes, canvas dot styling.
  - `:feature:shottimer:api` / `:feature:shottimer:impl`: Fast path audio capture, bimodal gunshot detection DSP, split timing, drill presets, foreground service.
  - `:feature:hitfactor:api` / `:feature:hitfactor:impl`: Practical shooting scoring (IPSC/USPSA), Major/Minor power factor, tactical break-even analysis.
  - `:feature:sniper:api` / `:feature:sniper:impl`: Tactical HUD, vector reticle canvas, atmospheric sensors, wind rose dial, Monte Carlo WEZ, trajectory truing.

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
