---
type: Feature Contract
title: Sniper Mode
description: Describes the tactical HUD, separate solver, and WEZ estimate boundaries.
tags: [ballistics, sniper, wez]
sources:
  - resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/util/SniperBallisticsSolver.kt
  - resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/util/MonteCarloWezSimulator.kt
  - resource: ../../feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/SniperViewModel.kt
status: stable
---

# Sniper Mode

Sniper Mode uses a separate solver, environmental inputs, and a vector reticle
HUD, beyond the simpler [trajectory table](ballistic-table.md). Follow the active
profile's declared drag model and units: public inputs and results still include
inches, grains, fps, and other named units even where integration normalizes
internally. The [HUD decision](../architecture/ADR-010-sniper-mode.md) explains
the separation.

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
