# ADR-010: Sniper Mode Tactical HUD, Vector Reticle Engine, and Environmental Ballistics Physics

## Status
**ACCEPTED** (2026-09-07)

---

## Context & Problem Statement
Extreme long-range (ELR) shooting and tactical field engagements require significantly more rigorous physics modeling than standard flat-range ballistic drop tables. Beyond simple gravity and nominal drag, long-range accuracy depends on:
1. **Atmospheric Variations**: Non-standard air density, station pressure, temperature, humidity, and density altitude altering aerodynamic drag.
2. **Slant Angle & Rifle Cant**: Incline/decline fire compressing horizontal range, while axial rifle tilt (cant angle) induces coupled elevation drop and lateral deflection.
3. **Aerodynamic Drag Regimes**: Differences between flat-base projectile drag (G1) and modern low-drag boat-tail projectile drag (G7), as well as projectile instability in the transonic transition zone ($0.9 \le \text{Mach} < 1.2$).
4. **Stochastic Uncertainty (WEZ)**: Deterministic firing solutions do not convey hit probability; shooters need Weapon Employment Zone Monte Carlo modeling incorporating variable wind, velocity spread (ES/SD), and range estimation error.
5. **Dynamic Vector Reticle & Milling**: Shooters need real-time heads-up reticle subtension rendering with dynamic holdover dots and stadiametric rangefinding (milling).

---

## Decision & Invariants

### 1. 3DOF Exterior Ballistics Engine (`SniperBallisticsSolver`)
The physics solver in `core/domain/util/SniperBallisticsSolver.kt` implements a 3-degree-of-freedom point-mass numerical integration engine:
- **Aerodynamic Drag Tables**: Piecewise linear interpolation over standard G1 and G7 Mach tables (`G1_DRAG_TABLE`, `G7_DRAG_TABLE`). Projectile drag deceleration is governed by:
  $$a_d = -\frac{1}{2} \rho \frac{v^2 \cdot \pi d^2}{4 m} \cdot \frac{C_d(\text{Mach})}{i_d}$$
  where $\rho$ is ambient air density, $d$ is caliber diameter, $m$ is projectile mass, and $i_d$ is the form factor derived from Ballistic Coefficient ($BC$).
- **Moist Air Density & Environmental Modeling**:
  Ambient air density $\rho$ is calculated using dry air pressure and saturation water vapor pressure ($P_{\text{sat}}$) across temperature $T$ (°C), barometric station pressure $P_{\text{station}}$ (hPa), and relative humidity $RH$ (%):
  $$\rho = \frac{P_d \cdot M_d + P_v \cdot M_v}{R \cdot T_K}$$
  Comparison with standard atmosphere ($\rho_0 = 1.225\,\text{kg/m}^3$ at 1013.25 hPa, 15°C) produces the density ratio used to scale aerodynamic resistance.
- **Powder Temperature Sensitivity**: Muzzle velocity is dynamically compensated for propellant temperature coefficients:
  $$V(T) = V_{\text{zero}} + \alpha_T \cdot (T_{\text{ambient}} - T_{\text{zero}})$$
- **Slant Angle (Cosine / Incline Geometry)**: Computes equivalent horizontal range and gravity vector projection for elevated or declined target engagements.
- **Rifle Cant Angle Correction**: Corrects for shooter cant error ($\theta_{\text{cant}}$):
  $$\Delta \text{Elevation} = \text{Elevation}_{\text{true}} \cdot (1 - \cos \theta_{\text{cant}})$$
  $$\Delta \text{Windage} = \text{Elevation}_{\text{true}} \cdot \sin \theta_{\text{cant}}$$
- **Transonic State Classifier**: Identifies projectile boundary transitions (`TransonicState.SUPERSONIC`, `TRANSONIC`, `SUBSONIC`), issuing UI warnings when flight velocity crosses Mach 1.2 into the destabilization corridor.

### 2. Tactical Analytics Subsystems
- **Weapon Employment Zone (WEZ) Monte Carlo Engine (`SimulateWezHitProbabilityUseCase`)**:
  Executes $N=1000$ stochastic iterations per target engagement. Randomizes muzzle velocity ($\sim \mathcal{N}(V_0, \sigma_v^2)$), crosswind velocity ($\sim \mathcal{N}(W_0, \sigma_w^2)$), target distance ($\sim \mathcal{N}(R_0, \sigma_r^2)$), and rifle mechanical dispersion ($\sim \text{Rayleigh}(\sigma_{\text{system}})$). Reports overall Hit Probability percentage and dispersion ellipses against user-defined target silhouettes (e.g. IPSC, Circle, Rectangle).
- **Trajectory Truing (`ValidateTrajectoryTruingUseCase`)**:
  Enables empirical calibration against real-world impacts. Given an observed drop deviation at known transonic range, the engine solves for corrected muzzle velocity (when trued near Mach 1.2–1.5) or corrected Ballistic Coefficient / Form Factor (when trued beyond Mach 1.0).
- **Stadiametric Target Milling (`TargetMillingDialog`)**:
  Calculates exact target distance from optic reticle subtension:
  $$\text{Distance (m)} = \frac{\text{Target Dimension (cm)} \times 10}{\text{Milled Angle (MIL)}}$$
  $$\text{Distance (yd)} = \frac{\text{Target Dimension (in)} \times 27.778}{\text{Milled Angle (MIL)}}$$

### 3. Vector Reticle Canvas Engine (`ReticleCanvasView`)
- Reticle geometries (crosshairs, MIL/MOA stadia lines, windage tree dots, numbering) are defined parametrically via `ReticleDefinition` and `ReticleStadiaMark`.
- Renders via Jetpack Compose `Canvas` with hardware acceleration.
- Dynamically overlays the calculated **Point of Aim (POA) holdover dot** showing exact elevation hold and wind hold-off under current live environmental and cant conditions.

### 4. Device Sensors & MVI Architecture (`SniperViewModel`)
- `SniperViewModel` orchestrates inputs via `SniperUiState`:
  - Profile parameters from `ObserveActiveProfileUseCase`.
  - Live azimuth, tilt/incline, and cant from `DeviceSensorRepository`.
  - Ambient weather from `FetchOnlineAtmosphericDataUseCase` or manual sensor card overrides.
- Offloads intensive 3DOF and Monte Carlo calculations to `Dispatchers.Default` using structured coroutine cancellation to ensure 60fps UI responsiveness.

---

## Consequences & Verification

### Positive Consequences
- Military-grade accuracy matching Bryan Litz / Pejsa 3DOF trajectory predictions.
- Instantaneous visual feedback on cant error and wind brackets directly inside the reticle view.
- Offline-first capability with automatic fallback to standard ICAO atmospheric modeling.

### Negative Consequences & Mitigations
- Monte Carlo simulations ($N=1000$) require significant CPU cycles: Mitigated by parallel batching on `Dispatchers.Default` and caching solutions for unchanged target parameters.

### Verification Requirements
- `core/domain/src/test/java/com/eli/testai/domain/util/SniperBallisticsSolverTest.kt`:
  - Validate G1 vs G7 drag trajectory divergence.
  - Assert zero transposition across differing zero and ambient atmospheric densities.
  - Verify cant angle lateral shift direction and magnitude.
- `feature/sniper/impl/src/test/java/com/eli/testai/feature/sniper/ui/SniperViewModelTest.kt`:
  - Validate state updates, sensor flow integration, and WEZ simulation invocation.
