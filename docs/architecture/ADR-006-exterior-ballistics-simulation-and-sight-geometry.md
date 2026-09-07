# ADR-006: G1 Exterior Ballistics Simulation Engine and Optical Sight Height Geometry

## Status
**ACCEPTED** (2026-08-27)

---

## Context & Problem Statement
Precision ballistic simulation requires modeling projectile aerodynamics, gravitational drop, flight time, and velocity decay to generate accurate trajectory tables and calculate scope turret zero adjustments (MOA / MIL clicks).

Prior challenges addressed:
1. **Sight-to-Bore Alignment**: Bullets exit the barrel below the optical line of sight (LOS). Firearm riser mounts (e.g. Lower 1/3, 1.93", Unity FAST) shift the initial vertical offset significantly ($y_0 = -h_{sight}$), requiring accurate initial bore angle ($\theta_{bore}$) solving.
2. **Real-Time Performance**: Numerical trajectory integration must compute within milliseconds on mobile CPUs without blocking the UI main thread.
3. **Angular vs Linear Units**: Zero correction requires precise trigonometry converting linear drop at range into angular scope clicks.

---

## Architectural Decisions & Invariants

### 1. Point-Mass Aerodynamic Simulation Model
- The physics engine ([`BallisticTrajectoryMath`](../../core/domain/src/main/java/com/eli/testai/domain/util/BallisticTrajectoryMath.kt)) integrates standard G1 projectile drag equations using a discrete numerical step size of $\Delta t = 0.5\text{ ms}$ ($0.0005\text{ s}$):
  $$\vec{a}_{drag} = -\frac{k_{drag}}{BC_{G1}} \cdot \|\vec{v}\| \cdot \vec{v}, \quad \vec{a}_{gravity} = [0, -g]$$
  where $g = 9.80665\text{ m/s}^2$ and $k_{drag} = 0.0000412$.
- All internal simulation math executes in standard SI units ($\text{meters}, \text{m/s}, \text{seconds}, \text{kg}$) before formatting for presentation.

### 2. Bore Angle & Zeroing Solver
- Before simulating drop, the engine solves the initial barrel launch angle $\theta_{bore}$ via `solveBoreAngle(...)` such that the bullet trajectory intersects the optical Line of Sight ($y = 0$) at exactly $x = \text{zeroDistanceMeters}$.
- Projectile launch begins at $x_0 = 0.0, y_0 = -\text{sightHeightMeters}$.

### 3. Sight Height Composition
- Total optical sight height $h_{sight}$ is calculated via [`CalculateRiserSightHeightUseCase`](../../core/domain/src/main/java/com/eli/testai/domain/usecase/CalculateRiserSightHeightUseCase.kt) as:
  $$h_{sight} = h_{platform\_base} + h_{riser\_mount}$$
  where $h_{platform\_base}$ defaults according to gun platform (e.g. AR-15 = 2.6", Handgun = 0.8", Bolt-Action = 1.5").

### 4. Angular Scope Turret Click Formulas
- Angular deviation at distance $x$ is computed using exact arctangent trigonometry:
  $$\alpha = \arctan\left(\frac{y}{x}\right)$$
- Conversion to angular units:
  - $\text{MOA} = \alpha_{degrees} \times 60$
  - $\text{MIL} = \alpha_{radians} \times 1000$
- Turret clicks are computed by dividing angular deviation by the active increment ($1/4\text{ MOA}$, $1/2\text{ MOA}$, or $0.1\text{ MIL}$).

### 5. Main-Thread Safety
- Trajectory calculations are encapsulated in [`CalculateBallisticTrajectoryUseCase`](../../core/domain/src/main/java/com/eli/testai/domain/usecase/CalculateBallisticTrajectoryUseCase.kt) and MUST execute with `withContext(defaultDispatcher)` on `Dispatchers.Default`.

### 6. Trajectory Parameter Resolution & Precedence Architecture
Calculation parameters are dynamically assembled in [`ResolveBallisticTrajectoryParamsUseCase`](../../core/domain/src/main/java/com/eli/testai/domain/usecase/ResolveBallisticTrajectoryParamsUseCase.kt) according to strict precedence rules:
1. **Manual User Overrides (`ProfileOverride`)**: User-driven parameter tweaks take highest precedence.
2. **Active Profile (`ShootingProfile`)**: Injects saved rifle zero, velocity, and ballistic coefficient.
3. **Target Analysis Calibration (`TargetCalibration`)**: Injects zero distance, optic height, and metadata velocity when navigating from target analysis without an active profile.
4. **Trajectory Preset Defaults (`AmmoTrajectoryPreset.default()`)**: Guaranteed fallback baseline.

### 7. Velocity Unit Mapping & Bounds Protection
- **Unit Respect**: Calibration metadata velocity MUST be evaluated against `calibration.velocityUnit`. Values in meters per second are preserved directly without conversion; values in feet per second are converted via `UnitConverterUtil.fpsToMps`.
- **Bounds Fallback**: Any resolved muzzle velocity outside $[30.0, 1524.0]\text{ m/s}$ (or $[100, 5000]\text{ fps}$) is discarded as corrupted/out-of-bounds and safely falls back to the preset default (`defaultMuzzleVelocityMps`), preventing downstream simulation errors or initial UI validation crashes.

---

## Consequences & Verification

- **Real-Time Responsiveness**: Continuous simulation computes 100+ dense trajectory points and discrete distance points in $< 2\text{ ms}$.
- **Mathematical Accuracy**: Trajectories verified against standard ballistic tables via [`CalculateBallisticTrajectoryUseCaseTest.kt`](../../core/domain/src/test/java/com/eli/testai/domain/usecase/CalculateBallisticTrajectoryUseCaseTest.kt) and [`CalculateRiserSightHeightUseCaseTest.kt`](../../core/domain/src/test/java/com/eli/testai/domain/usecase/CalculateRiserSightHeightUseCaseTest.kt).
- **Integration Stability**: Verified through multi-source parameter resolution tests in [`ResolveBallisticTrajectoryParamsUseCaseTest.kt`](../../core/domain/src/test/java/com/eli/testai/domain/usecase/ResolveBallisticTrajectoryParamsUseCaseTest.kt).

