---
type: Feature Contract
title: Ballistic trajectory table
description: Describes the shipped G1-scaled trajectory table and its unit boundaries.
tags: [ballistics, trajectory, units]
sources:
  - resource: ../../feature/ballistics/api/src/main/java/com/eli/ballisticspec/feature/ballistics/api/BallisticsRoute.kt
  - id: ballistics-table-math
    resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/util/BallisticTrajectoryMath.kt
  - resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/CalculateBallisticTrajectoryUseCase.kt
  - resource: ../../feature/ballistics/impl/src/main/java/com/eli/ballisticspec/ui/ballistics/BallisticTableScreen.kt
  - resource: ../../feature/ballistics/impl/src/main/java/com/eli/ballisticspec/ui/ballistics/BallisticTableViewModel.kt
  - id: ballistics-exporter
    resource: ../../feature/ballistics/impl/src/main/java/com/eli/ballisticspec/ui/ballistics/BallisticTableExporter.kt
  - resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/util/VectorBallisticsEngine.kt
  - id: trajectory-chart
    resource: ../../core/ui/src/main/java/com/eli/ballisticspec/core/ui/components/chart/BallisticTrajectoryChart.kt
status: stable
---

# Ballistic trajectory table

## Solver, unit, and UI contracts

- **Trajectory & zeroing engine:** `BallisticTrajectoryMath` computes optical offset (`maxDevMeters = -sightHeightMeters`), drop, velocity, and flight time using `Float` state and semi-implicit Euler integration (`dt = 0.00025 s`) with Mach-dependent G1 drag-table lookup from `VectorBallisticsEngine` (rho `1.225 kg/m³`, sound `340.29 m/s`, gravity `9.80665 m/s²`, BC unit `703.0695796391593 kg/m²`).[^ballistics-table-math] Bore zeroing delegates to `VectorBallisticsEngine`'s `Double`/RK4 search (max step `0.001 s`, `0.0005 m` residual, `1e-7 rad` bracket width). It is distinct from [Sniper Mode's solver](sniper-mode.md) and does not expose G7 selection or universal accuracy claims (`APP-06` in [implementation status](../architecture/implementation-status.md); see [ADR-006](../architecture/ADR-006-ballistics-engine.md)).
- **Unit normalization & local overrides:** Inputs normalize by declared units (`m/s` enters directly; `fps` converts via `UnitConverterUtil`, e.g., `2800 fps` -> `853.44 m/s` displayed as `853` by the whole-number formatter). Domain and saved-profile boundaries retain named non-SI units ([unit system](../architecture/unit-system.md), [data lifetime](../architecture/data-layer.md)). Local table distance/unit overrides do not write global [settings](settings-prefs.md).
- **Numeric editor, energy preference & chart cache:** The [numeric editor recovery](../reports/numeric-editor-recovery.md) keeps the parameter card at one composition callsite across `Success` and `Error` publications so advanced expansion, focus, and raw pending input survive (`APP-05`; matched device/IME retest remains pending; see [design system](../architecture/design-system.md), [MVI architecture](../architecture/mvi-architecture.md), and [UI navigation](../architecture/ui-navigation.md)). `BallisticTrajectoryChart` bounds `labelLayoutCache` with a 64-entry LRU `LinkedHashMap` keyed cleanly across `Locale.Category.FORMAT` changes.[^trajectory-chart] [Energy readouts](../reports/energy-unit-preferences.md) follow the independent joule/ft-lb preference in the grid and PNG export while preserving nearest-integer rounding, physical parameters, calculation counts, and canonical `ENERGY_J` CSV headers/fixtures.

## Bounded checkpoints and open caveats

- **Zero search & reachability (`2026-10-02`):** Bounded finite-progress, bracket, and residual guards reject unsupported zero requests and unreached requested distances instead of returning terminal state, mapping ordinary failure to `CalculationFailed` and propagating cancellation ([2026-10-02 checkpoint](../audits/math/report.md#repair-checkpoint-2026-10-02-supersedes-the-active-work-paragraph-above)).
- **CSV headers & hold formatting (`U19`, `2026-10-07`):** Live CSV export labels headers with stored field units (`metres`/`yards` from result params with round-trip `Float` text; MOA, quarter-MOA click, inches, FPS, seconds, joules, percent, yards) while keeping enum column order, CRLF, UTF-8, `Locale.US` decimals, and two-argument legacy encoder compatibility (unit-unknown headers, integer distance).[^ballistics-exporter] Dormant `BallisticFormatter` retains `ROUNDED` step-derived precision and `PRECISE` two-decimal formatting with no production callers ([U19 checkpoint](../audits/math/report.md#u19-live-csv-and-hold-quantum-formatting-checkpoint-2026-10-07---bounded-pass)).
- **Chart inspection epoch (`W15`, `2026-10-07`):** Binds inspection/haptic memory, both pointer-input handlers, and the exiting tooltip subtree to the result epoch, clearing old inspection and cancelling held gestures on result/unit replacement while preserving inspection across same-result MIL/MOA toggles; Android runtime interaction and allocation remain unmeasured ([W15 checkpoint](../audits/math/report.md#w15-stage-overlay-withdrawal-and-chart-result-epoch-checkpoint-2026-10-07---bounded-pass)).
- **Latest attempt & custom-distance identity (`O01`, `2026-10-07`):** Publishes the latest effective-parameter attempt (cancelling superseded transforms) and removes custom distances by exact boxed `Float` identity (`100` vs `100.02`, `100.00001`, `NaN`/signed-zero `Error` rows) only when `CURRENT` displayed units match coordinator units, ignoring `Loading` ([O01 checkpoint](../audits/math/report.md#o01-latest-attempt-and-exact-distance-identity-checkpoint-2026-10-07---bounded-pass)).
- **Energy representability (`B11`, `2026-10-08`):** Retains `raw > 1` grain / preset fallback and guards finite positive mass (`kg`) and finite nonnegative `Float` row energy (`+Infinity`/overflow maps to `CalculationFailed`; [B11 checkpoint](../audits/math/report.md#b11-energy-representability-checkpoint-2026-10-08---bounded-pass)).
- **Near-zero affine interpolation & 12-second horizon (`B10`, `2026-10-12`):** The internal near-zero crossing helper uses `Double` affine interpolation before one `Float` cast when all 5 inputs are finite, previous `y < 0`, current `y >= 0`, `x` advances, and the crossing satisfies `> 0.5 m` and `< farZeroMeters - 1 m` (see [math audit report](../audits/math/report.md)). All-input Double/RK4-to-Float apex-origin transfer remains `UNVERIFIED_SOURCE_LEAD` (`NO_REPRODUCTION` across velocity `50..2000 m/s`, G1 BC `0.01..1.5`, sight `0.1..10 in`, bore zero `0.001..3000 m`), while guarded horizon cases (`fast_low_bc` `2000 m/s` / `BC 0.01` reaching `x(12) = 269.42 m` and `slow_low_bc` `50 m/s` / `BC 0.01` reaching `x(12) = 103.57 m`) raise `IllegalStateException("Trajectory did not reach every requested distance within 12 seconds")`.
- **Domain policies (`B23`–`B26`, `2026-10-12`):** `ResetActiveCalibrationUseCase` is `MAPPED` (`U05`) in the domain source registry. Table estimation policies keep `B23` (`10 mph` / `4.4704 m/s` crosswind, `1.5` gust), `B24` (`3 mph` / `1.34112 m/s` lead), `B25` (`0.254 m` danger space, `0` at angle `<= 0.001 rad`), and `B26` (`10 in` circle, `1 MOA` sigma, `0.01 m` floor). `Vector3D` (`B04`), group color/index metadata (`O04`), `BryanLitz` (`5/2` FAIL), `A04`, and `W11` IME remain in their documented baseline states.

[^ballistics-table-math]: [BallisticTrajectoryMath](../../core/domain/src/main/java/com/eli/ballisticspec/domain/util/BallisticTrajectoryMath.kt).
[^ballistics-exporter]: [BallisticTableExporter](../../feature/ballistics/impl/src/main/java/com/eli/ballisticspec/ui/ballistics/BallisticTableExporter.kt).
[^trajectory-chart]: [BallisticTrajectoryChart](../../core/ui/src/main/java/com/eli/ballisticspec/core/ui/components/chart/BallisticTrajectoryChart.kt).
