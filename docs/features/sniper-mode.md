---
type: Feature Contract
title: Sniper Mode
description: Describes the tactical HUD, separate solver, and WEZ estimate boundaries.
tags: [ballistics, sniper, wez]
sources:
  - resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/util/SniperBallisticsSolver.kt
  - resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/util/MonteCarloWezSimulator.kt
  - resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/util/VectorBallisticsEngine.kt
  - resource: ../../core/data/src/main/java/com/eli/ballisticspec/data/weather/OpenMeteoWeatherDataSource.kt
  - resource: ../../core/data/src/main/java/com/eli/ballisticspec/data/sensor/AndroidDeviceSensorDataSource.kt
  - resource: ../../core/data/src/main/java/com/eli/ballisticspec/data/ble/AndroidBlePeripheralDataSource.kt
  - resource: ../../feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/WezSimulationSheet.kt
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

The model defines five provenance labels (`MANUAL_INPUT`, `INTERNET_WEATHER`,
`DEVICE_BLE`, `PHONE_SENSOR`, `CALCULATED_TOOL`); labels alone do not establish
working acquisition paths. Manual input and calculated tools are implemented.
Phone sensors provide pressure when a barometer is available and orientation
when supported; missing hardware is represented in state. Optional online weather
fetches Open-Meteo using fixed Jerusalem coordinates (31.7683, 35.2137), not
device location. Network delivery and device accuracy have not been verified here.

The BLE adapter requests only the Environmental Sensing pressure characteristic.
Its parser has branches for pressure, temperature, humidity and wind speed, but no
range parser. The HUD collector requires a nonnull target range before consuming
BLE data and does not apply atmospheric readings. End-to-end BLE atmosphere/LRF
support remains incomplete; `DEVICE_BLE` is an available provenance label.

The Density Altitude tool computes pressure from entered altitude with a standard
barometric formula; entered temperature is applied separately afterward. This is
not a temperature-compensated density-altitude inversion. Dual-reference wind direction supports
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

Moist-atmosphere calculations use humidity for density altitude and sound speed.
The live firing solution nevertheless passes dry pressure/temperature density to
RK4 integration; SIMPLE bore zeroing uses standard dry conditions. The vector
engine also has a COMPLEX zeroing path using moist density, which does not imply
that the current live solution uses it. `MonteCarloWezSimulator`
uses 1,000 samples with configurable deterministic seed, default 42. It does not
adaptively stop between 100 and 1,000 samples. It returns a Wilson 95% hit-probability
interval and covariance-based dispersion ellipses; the WEZ sheet displays the interval.
Repeatability of a seeded estimate is not real-world accuracy. APP-07 in the
[requirements register](../architecture/implementation-status.md) tracks these
remaining modeling and acceptance gaps. APP-12 through APP-15 also track match
handoff, DA inversion, BLE integration and location/weather boundaries.

[Match Management](match-management.md) stores sectors, stages and target entries;
its current load-stage callback opens this HUD without transferring entries.

Reticle/image coordinates remain physical under RTL. Hardware/sensor availability
and lifecycle belong to platform adapters; tool-dialog return behavior follows
current [navigation](../architecture/ui-navigation.md), returning to the HUD.

