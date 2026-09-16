---
name: sniper-mode
description: Use when changing the Sniper Mode HUD, solver interfaces, reticle presentation, environmental inputs, WEZ, or truing.
---

# sniper-mode

Modules: :feature:sniper:api, :feature:sniper:impl, :core:domain

Implementation package: com.eli.ballisticspec.feature.sniper. API package names may differ; module ownership defines boundaries.

Read the [agent workflow](../../../docs/agent-workflows.md) for commands and optional
platform references. Use available host skills only when relevant; none of the
Gemini-specific global skill paths is required.

## Current capabilities

Sniper Mode uses a separate solver and drag-model inputs from the trajectory table.
Follow the active profile's declared drag model and units. Internal integration and
UI/profile boundaries must not be conflated: several inputs/results remain inches,
grains, fps or other explicitly named units.

Atmospheric density currently uses station pressure and temperature. Relative
humidity is stored but does not affect the density calculation. Moist-air behavior
is an unmet requirement, not an implemented feature.

MonteCarloWezSimulator executes 1,000 samples with a configurable deterministic seed
(default 42). There is no adaptive 100-to-1,000 stopping rule or reported confidence
interval. Describe its outputs as the implemented estimate and avoid invented
convergence/accuracy guarantees. Read the simulator for actual uncertainty handling.

## HUD and lifecycle

Use existing vector reticle/tokens and centralized string resources; preserve physical
coordinate orientation under RTL. Hardware/sensor availability and lifecycle belong
to their platform adapters. Determine the current dialog/tool return route from the
navigation/state source; closing a tool dialog returns to the HUD rather than
assuming a tools-sheet state machine.

## Changes and verification

APP-07 in [implementation status](../../../docs/architecture/implementation-status.md)
tracks moist-air and convergence requirements. A numerical change requires a separate
benchmark-backed assignment. Keep deterministic test seeds; do not equate repeatability
with model accuracy. Explicitly state units in any example or displayed calculation.

## References

- [Rationale](references/adr-010-rationale.md)
- [Solver](../../../core/domain/src/main/java/com/eli/ballisticspec/domain/util/SniperBallisticsSolver.kt)
- [WEZ simulator](../../../core/domain/src/main/java/com/eli/ballisticspec/domain/util/MonteCarloWezSimulator.kt)
