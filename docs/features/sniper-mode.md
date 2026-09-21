---
type: Feature Contract
title: Sniper Mode
description: Describes the tactical HUD, separate solver, and WEZ estimate boundaries.
tags: [ballistics, sniper, wez]
sources:
  - resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/util/SniperBallisticsSolver.kt
  - resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/util/MonteCarloWezSimulator.kt
  - resource: ../../feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/SniperViewModel.kt
  - resource: ../../feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/TacticalSplitScreenScaffold.kt
  - resource: ../../feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/ReticleCanvasView.kt
  - resource: ../../feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/DensityAltitudeDialog.kt
  - resource: ../../feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/MovingTargetSpeedDialog.kt
status: stable
---

# Sniper Mode

Sniper Mode uses a separate solver, environmental inputs, and a vector reticle
HUD, beyond the simpler [trajectory table](ballistic-table.md). Follow the active
profile's declared drag model and units: public inputs and results still include
inches, grains, fps, and other named units even where integration normalizes
internally. The [HUD decision](../architecture/ADR-010-sniper-mode.md) explains
the separation.

## Tactical HUD and Split-Screen Architecture

The portrait layout employs `TacticalSplitScreenScaffold` with animated weight
distribution between the reticle scope viewport and controller deck. Animated
weights are clamped to 0.01 to 0.99 to satisfy Compose layout weight constraints,
and the controller deck is completely uncomposed when the scope is fully expanded
to prevent runtime crashes.

## Environmental Inputs and Provenance

Atmospheric inputs track 5-source data provenance (`MANUAL_INPUT`,
`INTERNET_WEATHER`, `DEVICE_BLE`, `PHONE_SENSOR`, `CALCULATED_TOOL`). A dedicated
Density Altitude tool inverts the standard barometric formula to compute station
pressure from target DA and temperature. Dual-reference wind direction supports
both Direction-of-Fire (relative clock) and Compass North (absolute geographical)
modes with wind direction locking across target azimuth adjustments, and real-time
aerodynamic jump (AJ) correction.

## Moving Target Estimation and Reticle Subtension

Target speed estimation calculates linear velocity from angular subtension drift
over elapsed time using an integrated stopwatch. The vector reticle supports
trajectory subtension mapping along stadia lines, turret dial origin re-indexing,
multi-target stage overlays with active target pulsing indicators, and separated
two-pointer gesture handling (distinguishing pinch and pan from double-tap recentering).

## Simulation and WEZ Boundaries

Atmospheric density currently uses station pressure and temperature. Humidity is
stored but does not affect that density calculation. `MonteCarloWezSimulator`
uses 1,000 samples with configurable deterministic seed, default 42. It does not
adaptively stop between 100 and 1,000 samples or report a confidence interval.
Repeatability of a seeded estimate is not real-world accuracy. APP-07 in the
[requirements register](../architecture/implementation-status.md) tracks these
unimplemented modeling extensions.

Reticle/image coordinates remain physical under RTL. Hardware/sensor availability
and lifecycle belong to platform adapters; tool-dialog return behavior follows
current [navigation](../architecture/ui-navigation.md), returning to the HUD.

