# BallisticSpec Architecture Export for External AI Audit
This document contains the core architecture files, including global skills, local skills, and high-level directives.

## File: README.md

`markdown
# BallisticSpec

[![Kotlin](https://img.shields.io/badge/Kotlin-2.0+-7F52FF.svg?style=flat&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4.svg?style=flat&logo=android&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Navigation3](https://img.shields.io/badge/AndroidX-Navigation%203-3DDC84.svg?style=flat&logo=android&logoColor=white)](https://developer.android.com/guide/navigation)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](LICENSE)

**BallisticSpec** is an offline-first Android application engineered for precision shooting analysis, multi-group bullet impact dispersion measurement, and G1 exterior ballistics trajectory simulation.

Designed specifically for field use on shooting ranges without cellular or internet access, BallisticSpec combines Google ML Kit perspective document scanning, sub-pixel canvas calibration, Point of Aim (POA) vs Mean Point of Impact (MPI) zeroing calculations, and scope turret click adjustments in MOA and MIL.

---

## Key Features

### 1. Target Photo Analysis & Homography Scanning
* **Document Perspective Scanning**: Powered by Google ML Kit and custom homography quadrilateral correction to automatically rectify skewed or angled target photos.
* **Normalized Canvas Coordinates**: Coordinate mapping strictly bounded in $[0.0, 1.0]$ image space, ensuring 100% precision across screen sizes, densities, and orientations.
* **Auto-Magnifier Loupe**: Real-time magnified lens preview offset above the touch finger during precision dot placement and drag adjustments.

### 2. Shot Grouping & Zeroing Calculations
* **Scale Calibration**: Dual-pin visual calibration against real-world reference lengths (inches or centimeters).
* **Multi-Group Impact Marking**: Color-coded grouping supporting multiple shot strings per target.
* **Dispersion Metrics**: Real-time Extreme Spread (in, mm, MOA), Mean Radius, Radial Standard Deviation, and Center of Impact (MPI) offset.
* **Scope Turret Correction**: Exact turret click adjustments ($1/4\text{ MOA}$, $1/2\text{ MOA}$, or $0.1\text{ MIL}$) with directional guidance ($\text{UP}/\text{DOWN}/\text{LEFT}/\text{RIGHT}$).

### 3. G1 Exterior Ballistics Trajectory Table
* **Aerodynamic Drag Solver**: Point-mass numerical integration ($\Delta t = 0.5\text{ ms}$) simulating bullet drop, velocity decay, kinetic energy, and flight time.
* **Optical Sight Height Physics**: Accounts for baseline gun platform offsets (AR-15, Handgun, Bolt-Action) and optic riser mounts (Lower 1/3, 1.93", Unity FAST).
* **Transient Table Overrides**: On-the-fly distance and unit changes isolated from global user preferences.

### 4. Acoustic Shot Timer & Bimodal DSP Engine
* **Live Fire Steep-Gradient Detection**: Analyzes the mathematical rise-time gradient of clipped supersonic N-waves ($\Delta \ge 0.80$, $|x| \ge 0.95$) to detect 1â€“3 sample gunshots while rejecting shouting, dropped phones, and adjacent bay cross-talk.
* **Dry Fire TKEO Practice**: Discrete Teager-Kaiser Energy Operator ($\Psi[x[n]] = x^2[n] - x[n+1] \cdot x[n-1]$) with dynamic SNR hysteresis to capture subtle striker falls, hammer drops, and trigger resets.
* **Indoor Reverb & Echo Masking**: Adaptive dynamic exponential threshold decay ($0.995^\tau$) across the lockout window ($80\text{--}120\text{ ms}$) to suppress backstop reflections and steel target ringing.
* **Hardware Fast Path & Microsecond Anchoring**: 32-bit Float PCM stream matched to native device rate ($48\text{ kHz}$), `UNPROCESSED` source AGC bypass, directional beamforming (`MIC_DIRECTION_TOWARDS_USER`), and `AudioTimestamp` sub-sample nanosecond extrapolation.
* **Screen-Off Range Operation**: Android 14/15/16 Foreground Service (`FOREGROUND_SERVICE_TYPE_MICROPHONE`), `START_STICKY`, and `PARTIAL_WAKE_LOCK` for continuous pocket and belt usage.

### 5. Practical Shooting Hit Factor Scoring
* **IPSC / USPSA Stage Scoring**: Calculates gross score minus penalties divided by stage elapsed time to determine exact Hit Factor ($HF = \text{Points} / \text{Time}$).
* **Major vs Minor Power Factor**: Dynamic point valuation across Alpha ($5/5$), Charlie ($4/3$), Delta ($2/1$), and Miss/No-Shoot/Procedural penalties ($-10$).
* **Tactical Break-Even Analytics**: Real-time calculus determining exact split time margins required to justify make-up shots on misses or extra aim time for Alpha vs Charlie hits.

### 6. Sniper Mode Tactical HUD & Vector Reticle
* **High-Precision 3DOF Ballistics**: Full 3-degree-of-freedom point-mass solver incorporating station pressure, moist air density, powder temperature sensitivity, rifle cant tilt correction, and transonic boundary determination ($0.9 \le \text{Mach} < 1.2$).
* **Interactive Reticle Canvas**: Hardware-accelerated vector reticle rendering (MIL / MOA stadia lines, Christmas tree wind hold dots, dynamic Point of Aim holdover indicator).
* **Weapon Employment Zone (WEZ) Simulation**: Monte Carlo stochastic simulation ($N=1000$ iterations) perturbing muzzle velocity, wind, range estimation, and rifle dispersion to compute true hit probability percentage against target silhouettes.
* **Trajectory Truing & Target Milling**: Empirical muzzle velocity / BC calibration at transonic distance, and stadiametric range calculation from subtended reticle MIL measurements.

### 7. Profiles & Preferences
* **Firearm & Ammo Profiles**: Save custom rifles, calibers, bullet weights (grains), ballistic coefficients (G1), and muzzle velocities.
* **Granular Unit Orthogonality**: Independent 4-dimensional unit controls (`scaleUnit`, `distanceUnit`, `turretIncrement`, `velocityUnit`) with Single Source of Truth (SSOT) atomic synchronization.

---

## ðŸ—ï¸ Architecture & Design Patterns

BallisticSpec is built according to Modern Android Development (MAD) recommendations and Now in Android principles:

* **Model-View-Intent (MVI) & Unidirectional Data Flow (UDF)**: ViewModels expose a single `uiState: StateFlow<UiState>` and dispatch user actions via a single `onAction(action: UiAction)` entry point.
* **Mandatory Domain Layer**: Business logic and math algorithms live exclusively in isolated, single-responsibility Use Cases in `:core:domain`.
* **Two-Tier Persistence Architecture**:
  1. **User Preferences**: Proto DataStore (`OfflineFirstUserSettingsRepository`).
  2. **Relational Records**: Room SQLite DB (`DefaultTargetRepository`).
  * **Jetpack Navigation 3**: Type-safe `@Serializable` destination routes and backstack scenes with predictive back support.

---

## Multi-Module Project Structure

```
                                    Ã¢â€Å’Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€Â
                                    Ã¢â€â€š     :app     Ã¢â€â€š
                                    Ã¢â€â€Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€Â¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€Ëœ
                                           Ã¢â€â€š
         Ã¢â€Å’Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€Â¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€Â¼Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€Â¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€Â
         Ã¢â€“Â¼               Ã¢â€“Â¼                 Ã¢â€“Â¼                 Ã¢â€“Â¼               Ã¢â€“Â¼
Ã¢â€Å’Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€ÂÃ¢â€Å’Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€ÂÃ¢â€Å’Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€ÂÃ¢â€Å’Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€ÂÃ¢â€Å’Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€Â
Ã¢â€â€š :feature:target Ã¢â€â€šÃ¢â€â€š:feature:ballisticsÃ¢â€â€šÃ¢â€â€š:feature:favoritesÃ¢â€â€šÃ¢â€â€š:feature:settingsÃ¢â€â€šÃ¢â€â€š:feature:shottimerÃ¢â€â€š
Ã¢â€â€š  :api / :impl   Ã¢â€â€šÃ¢â€â€š  :api / :impl   Ã¢â€â€šÃ¢â€â€š  :api / :impl   Ã¢â€â€šÃ¢â€â€š  :api / :impl   Ã¢â€â€šÃ¢â€â€š  :api / :impl   Ã¢â€â€š
Ã¢â€â€Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€Â¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€ËœÃ¢â€â€Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€Â¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€ËœÃ¢â€â€Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€Â¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€ËœÃ¢â€â€Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€Â¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€ËœÃ¢â€â€Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€Â¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€Ëœ
         Ã¢â€â€š                  Ã¢â€â€š                  Ã¢â€â€š                  Ã¢â€â€š                  Ã¢â€â€š
         Ã¢â€â€š                  Ã¢â€“Â¼                  Ã¢â€“Â¼                  Ã¢â€â€š                  Ã¢â€â€š
         Ã¢â€â€š         Ã¢â€Å’Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€ÂÃ¢â€Å’Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€Â         Ã¢â€â€š                  Ã¢â€â€š
         Ã¢â€â€š         Ã¢â€â€š:feature:hitfactorÃ¢â€â€šÃ¢â€â€š :feature:sniper Ã¢â€â€š         Ã¢â€â€š                  Ã¢â€â€š
         Ã¢â€â€š         Ã¢â€â€š  :api / :impl   Ã¢â€â€šÃ¢â€â€š  :api / :impl   Ã¢â€â€š         Ã¢â€â€š                  Ã¢â€â€š
         Ã¢â€â€š         Ã¢â€â€Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€Â¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€ËœÃ¢â€â€Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€Â¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€Ëœ         Ã¢â€â€š                  Ã¢â€â€š
         Ã¢â€â€š                  Ã¢â€â€š                  Ã¢â€â€š                  Ã¢â€â€š                  Ã¢â€â€š
         Ã¢â€â€Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€Â´Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€Â¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€Â´Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€Â´Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€Ëœ
                                      Ã¢â€“Â¼
                    Ã¢â€Å’Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€Â
                    Ã¢â€â€š            :core Layer            Ã¢â€â€š
                    Ã¢â€â€š :model, :domain, :data, :ui,      Ã¢â€â€š
                    Ã¢â€â€š :designsystem, :common, :navigationÃ¢â€â€š
                    Ã¢â€â€Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€â‚¬Ã¢â€Ëœ
```

| Module | Responsibility |
| :--- | :--- |
| **`:app`** | Application orchestrator, top-level Koin DI assembly (`AppModule.kt`), and `MainActivity`. |
| **`:core:model`** | Pure Kotlin data models, enums (`UnitPreferences`, `ShootingProfile`), and domain errors (`Result`, `DataError`). Zero Android dependencies. |
| **`:core:common`** | Common coroutine dispatchers, math functions, extensions, and string resources. |
| **`:core:domain`** | Pure business rules, 3DOF trajectory math, grouping geometry, and repository contracts. |
| **`:core:data`** | Room DB implementation (`target_analysis_database` v9), Proto DataStore, and repository implementations. |
| **`:core:designsystem`** | Material 3 theme tokens, typography, colors, and reusable atomic UI widgets. |
| **`:core:ui`** | Shared Compose components, canvas touch coordinate math, loupe magnifier overlay, and dialogs. |
| **`:core:navigation`** | Centralized Navigation3 contracts, `NavKey` base definitions, and `AppNavigator` interface. |
| **`:feature:target:api` / `:impl`** | Target photo capture, perspective crop, calibration, shot marking, and MPI group statistics. |
| **`:feature:ballistics:api` / `:impl`** | G1 exterior ballistics drop table, trajectory simulation, and custom distance calculations. |
| **`:feature:favorites:api` / `:impl`** | Firearm and ammunition profile management and active configuration selection. |
| **`:feature:shottimer:api` / `:impl`** | Real-time acoustic shot timer, bimodal DSP detection, split analytics, and foreground service. |
| **`:feature:hitfactor:api` / `:impl`** | Practical shooting scoring (IPSC/USPSA), Major/Minor power factors, and tactical break-even trade-offs. |
| **`:feature:sniper:api` / `:impl`** | Tactical sniper HUD, vector reticle canvas, WEZ Monte Carlo simulation, and trajectory truing. |
| **`:feature:settings:api` / `:impl`** | Global unit preferences SSOT, top bar customization, visual canvas styles, and locale settings. |

---

## AI & Agent Instructions
BallisticSpec features a strict token-optimized multi-agent architecture.
Documentation, view hierarchies, and constraints have been refactored into modular skills located in .agents/skills.
**Primary Agent Entry Point:** .agents/skills/SKILL_TEMPLATE.md

## Architecture Skills

Core architectural decisions, system invariants, and state machines are documented as distinct skills in .agents/skills/:
- [ADR Index](docs/architecture/README.md): Master index and lifecycle guidelines for Architecture Decision Records.
- [Target Analysis & Photo Calibration](.agents/skills/target-analysis/SKILL.md): Target photo capture, perspective crop, calibration, shot marking, and MPI group statistics.
- [Ballistic Table](.agents/skills/ballistic-table/SKILL.md): Exterior ballistics drop table, trajectory simulation, and custom distance calculations.
- [Shot Timer & Acoustic DSP](.agents/skills/shot-timer/SKILL.md): Real-time acoustic shot timer, split analytics, and drill history.
- [Hit Factor Scoring](.agents/skills/hit-factor/SKILL.md): Practical shooting scoring, Major/Minor power factors, and tactical break-even trade-offs.
- [Sniper Mode HUD & WEZ](.agents/skills/sniper-mode/SKILL.md): Tactical sniper HUD, vector reticle canvas, WEZ Monte Carlo simulation, and trajectory truing.
- [Favorites & Profiles](.agents/skills/favorites-profiles/SKILL.md): Firearm and ammunition profile management and active configuration selection.
- [Settings & Unit System](.agents/skills/settings-prefs/SKILL.md): Global unit preferences, top bar customization, visual canvas styles, and locale settings.
- [UI Navigation & Deep Links](.agents/skills/ui-navigation/SKILL.md): Navigation3 backstack scenes, NavKey destinations, modal transitions, and deep link contracts.
- [Design System & UI Components](.agents/skills/design-system/SKILL.md): Material 3 theme tokens, typography, atomic UI components, and bidirectional state sync.
- [Data Layer & Multi-Module](.agents/skills/data-layer/SKILL.md): Dependency boundaries, persistence tiers, Room DB v9, and Proto DataStore.
- [MVI Architecture](.agents/skills/mvi-architecture/SKILL.md): Invariants for MVI state encapsulation, UDF, single onAction entry points, and domain use case orchestration.

---

## Machine-Readable Operational Manuals

For autonomous AI agents, automated testing harnesses, and CI/CD pipelines:
* [**`AGENTS.md`**](AGENTS.md): Machine-readable harness containing ADB execution recipes, intent registry, subsystem-reference pointer list, best practices, and Global Hard Constraints.
* [**`llms.txt`**](llms.txt): LLM index file describing system invariants, API boundaries, and architecture entry points.

---

## Tech Stack & Dependencies

* **Language**: Kotlin 2.0+
* **UI Toolkit**: Jetpack Compose (Material 3 + Compose BOM)
* **Navigation**: Jetpack Navigation 3 (`androidx.navigation3`)
* **Dependency Injection**: Koin (`koin-android`, `koin-androidx-compose`)
* **Database**: Room Database with KSP Code Generation
* **Persistence**: Jetpack Proto DataStore
* **Computer Vision**: Google ML Kit Document Scanner
* **Concurrency**: Kotlin Coroutines & `StateFlow`
* **Testing**: JUnit 4, Turbine, MockK, Robolectric, Kotlin Coroutines Test

---

## Building & Running

### Prerequisites
* Android Studio Ladybug (2024.2.1+) or newer
* JDK 21
* Android SDK (API 35+ recommended, Min SDK 26)

### Gradle Commands
```bash
# Run all unit and invariant contract tests
./gradlew test

# Assemble Debug APK
./gradlew assembleDebug

# Install and launch via ADB
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -S -n com.eli.ballisticspec/.MainActivity
```

### Deep Link Launching
```bash
# Deep link directly to Ballistic Table
adb shell am start -S -n com.eli.ballisticspec/.MainActivity -d 'app://ballistics'

# Deep link directly to Target Analysis
adb shell am start -S -n com.eli.ballisticspec/.MainActivity -d 'app://target'

# Deep link directly to Shot Timer
adb shell am start -S -n com.eli.ballisticspec/.MainActivity -d 'app://timer'

# Deep link directly to Hit Factor Scoring
adb shell am start -S -n com.eli.ballisticspec/.MainActivity -d 'app://hitfactor'

# Deep link directly to Sniper Mode HUD
adb shell am start -S -n com.eli.ballisticspec/.MainActivity -d 'app://sniper'

# Deep link directly to Favorites / Profiles
adb shell am start -S -n com.eli.ballisticspec/.MainActivity -d 'app://favorites'

# Deep link directly to Settings
adb shell am start -S -n com.eli.ballisticspec/.MainActivity -d 'app://settings'
```


``n
## File: llms.txt

`markdown
# BallisticSpec

> BallisticSpec is an offline-first Android application designed for precision target analysis, shot group dispersion measurement, practical shooting scoring, real-time acoustic shot timing, and tactical 3DOF exterior ballistics simulation with HUD reticle visualization. Built with Jetpack Compose, Material 3, Navigation3, Room DB v9, Proto DataStore, and strict MVI architecture with isolated domain use cases.

encoding: UTF-8
ai-crawl: allow
ai-summary: allowed
content-license: Apache-2.0
last-updated: 2026-09-07
system-invariants: Strict Model-View-Intent (MVI) with Unidirectional Data Flow (UDF); 2-tier StateFlow streams using Kotlin explicit backing fields (_uiState / uiState); Strict Unidirectional Data Flow (UDF) with ephemeral UI events; Single Source of Truth (SSOT) unit preferences triad synchronized atomically via UpdateUnitPreferencesUseCase; zero cross-feature :impl coupling; complete offline shooting range independence (no mandatory network dependencies; however, the Transactional Outbox pattern is strictly staged for future cloud synchronization).

## Architecture & Governance
- [Project Overview (README.md)](README.md): Primary project overview, feature matrix, tech stack, and build instructions.
- [ADR Index](docs/architecture/README.md): Master index and lifecycle guidelines for Architecture Decision Records.
- [Target Analysis & Photo Calibration](.agents/skills/target-analysis/SKILL.md): Target photo capture, perspective crop, calibration, shot marking, and MPI group statistics.
- [Ballistic Table](.agents/skills/ballistic-table/SKILL.md): Exterior ballistics drop table, trajectory simulation, and custom distance calculations.
- [Shot Timer & Acoustic DSP](.agents/skills/shot-timer/SKILL.md): Real-time acoustic shot timer, split analytics, and drill history.
- [Hit Factor Scoring](.agents/skills/hit-factor/SKILL.md): Practical shooting scoring, Major/Minor power factors, and tactical break-even trade-offs.
- [Sniper Mode HUD & WEZ](.agents/skills/sniper-mode/SKILL.md): Tactical sniper HUD, vector reticle canvas, WEZ Monte Carlo simulation, and trajectory truing.
- [Favorites & Profiles](.agents/skills/favorites-profiles/SKILL.md): Firearm and ammunition profile management and active configuration selection.
- [Settings & Unit System](.agents/skills/settings-prefs/SKILL.md): Global unit preferences, top bar customization, visual canvas styles, and locale settings.
- [UI Navigation & Deep Links](.agents/skills/ui-navigation/SKILL.md): Navigation3 backstack scenes, NavKey destinations, modal transitions, and deep link contracts.
- [Design System & UI Components](.agents/skills/design-system/SKILL.md): Material 3 theme tokens, typography, atomic UI components, and bidirectional state sync.
- [Data Layer & Multi-Module](.agents/skills/data-layer/SKILL.md): Dependency boundaries, persistence tiers, Room DB v9, and Proto DataStore.
- [MVI Architecture](.agents/skills/mvi-architecture/SKILL.md): Invariants for MVI state encapsulation, UDF, single onAction entry points, and domain use case orchestration.

## Multi-Module System Registry (22 Modules)
- :app: Android application entry point, Navigation3 root host, and Koin dependency injection graph assembler.
- **Core Modules (7)**:
  - `:core:model`: Fundamental domain entities, enums, value objects, and Result monads.
  - `:core:common`: Shared utilities, math functions, extensions, and dispatchers.
  - `:core:domain`: Pure business logic, exterior ballistics solvers, and domain use cases.
  - `:core:data`: Room DB v9 entities/DAOs, Proto DataStore, and repository implementations.
  - `:core:designsystem`: Material 3 theme tokens, typography, colors, and atomic UI components.
  - `:core:ui`: Shared composable widgets, canvas math, loupe magnifier, and dialogs.
  - `:core:navigation`: Centralized Navigation3 contracts, NavKey definitions, and navigator interfaces.
- **Feature Modules (14: 7 API + 7 Impl pairs)**:
  - `:feature:target:api` / `:feature:target:impl`: Target photo capture, perspective crop, calibration, shot marking, and MPI group statistics.
  - `:feature:ballistics:api` / `:feature:ballistics:impl`: Exterior ballistics drop table, trajectory simulation, and custom distance calculations.
  - `:feature:favorites:api` / `:feature:favorites:impl`: Firearm and ammunition profile management and active configuration selection.
  - `:feature:shottimer:api` / `:feature:shottimer:impl`: Real-time acoustic shot timer, split analytics, and drill history.
  - `:feature:hitfactor:api` / `:feature:hitfactor:impl`: Practical shooting scoring, Major/Minor power factors, and tactical break-even trade-offs.
  - `:feature:sniper:api` / `:feature:sniper:impl`: Tactical sniper HUD, vector reticle canvas, WEZ Monte Carlo simulation, and trajectory truing.
  - `:feature:settings:api` / `:feature:settings:impl`: Global unit preferences, top bar customization, visual canvas styles, and locale settings.

## Machine-Readable Operational Manuals
- [AGENTS.md Operational Manual](AGENTS.md): Machine-readable harness containing ADB execution recipes, intent registry, subsystem-reference pointer list, best practices, and Global Hard Constraints.

## Project Build Configuration
- [Settings Gradle Configuration](settings.gradle.kts): Root project module hierarchy definition defining core and feature modules.
- [Version Catalog (libs.versions.toml)](gradle/libs.versions.toml): Centralized dependency catalog for Jetpack Compose, Navigation3, Room, Koin, ML Kit, and test harnesses.

``n
## File: AGENTS.md

`markdown
# AGENTS.md: Machine-Readable Operational Manual for BallisticSpec

```yaml
schema_version: "1.0.0"
app_name: "BallisticSpec"
package_name: "com.eli.ballisticspec"
main_activity: "com.eli.ballisticspec.MainActivity"
file_provider_authority: "com.eli.ballisticspec.fileprovider"
default_locale: "en"
ui_toolkit: "Jetpack Compose (Material3 + Navigation3)"
```

For project architecture, API boundaries, and documentation links, please consult @llms.txt.

---

## 1. Application Metadata & ADB Execution Harness

```yaml
adb_commands:
  launch_app: "adb shell am start -S -n com.eli.ballisticspec/.MainActivity"
  stop_app: "adb shell am force-stop com.eli.ballisticspec"
  clear_storage: "adb shell pm clear com.eli.ballisticspec"
  grant_camera_permission: "adb shell pm grant com.eli.ballisticspec android.permission.CAMERA"
  dismiss_ime: "adb shell input keyevent 111"
  send_system_back: "adb shell input keyevent 4"
  dump_ui_hierarchy: "& .\\scripts\\agent\\dump_ui.ps1"
  dump_ui_filtered: "& .\\scripts\\agent\\dump_ui.ps1 -Filter '%s'"
  capture_screenshot: "adb exec-out screencap -p > screenshot.png"
  input_text: "adb shell input text '%s'"
  tap_coordinates: "adb shell input tap %d %d"
  drag_coordinates: "adb shell input draganddrop %d %d %d %d %d"
  query_db: "& .\\scripts\\agent\\query_db.ps1 -Query '%s'"
  run_test: "& .\\scripts\\agent\\run_test.ps1 -Class '%s'"
  verify_docs: "& .\\scripts\\agent\\verify_docs.ps1"
```

---

## 2. Capability & Intent Registry

```yaml
intents:
  - id: "intent_main_launch"
    description: "Launches default main entry route (Target Analysis)."
    action: "android.intent.action.MAIN"
    category: "android.intent.category.LAUNCHER"
    component: "com.eli.ballisticspec/.MainActivity"
    adb_command: "adb shell am start -S -n com.eli.ballisticspec/.MainActivity"
    target_route: "AppDestinations.TargetAnalysis"

  - id: "intent_deeplink_ballistics"
    description: "Deep link directly bypassing GUI to open Ballistic Trajectory Table."
    action: "android.intent.action.VIEW"
    component: "com.eli.ballisticspec/.MainActivity"
    data_uri: "app://ballistics"
    adb_command: "adb shell am start -S -n com.eli.ballisticspec/.MainActivity -d 'app://ballistics'"
    target_route: "AppDestinations.BallisticTable"

  - id: "intent_deeplink_target"
    description: "Deep link directly to Target Analysis screen."
    action: "android.intent.action.VIEW"
    component: "com.eli.ballisticspec/.MainActivity"
    data_uri: "app://target"
    adb_command: "adb shell am start -S -n com.eli.ballisticspec/.MainActivity -d 'app://target'"
    target_route: "AppDestinations.TargetAnalysis"

  - id: "intent_deeplink_shottimer"
    description: "Deep link directly to Shot Timer screen."
    action: "android.intent.action.VIEW"
    component: "com.eli.ballisticspec/.MainActivity"
    data_uri: "app://timer"
    adb_command: "adb shell am start -S -n com.eli.ballisticspec/.MainActivity -d 'app://timer'"
    target_route: "AppDestinations.ShotTimer"

  - id: "intent_deeplink_hitfactor"
    description: "Deep link directly to Hit Factor practical scoring screen."
    action: "android.intent.action.VIEW"
    component: "com.eli.ballisticspec/.MainActivity"
    data_uri: "app://hitfactor"
    adb_command: "adb shell am start -S -n com.eli.ballisticspec/.MainActivity -d 'app://hitfactor'"
    target_route: "AppDestinations.HitFactor"

  - id: "intent_deeplink_sniper"
    description: "Deep link directly to Sniper Mode tactical HUD."
    action: "android.intent.action.VIEW"
    component: "com.eli.ballisticspec/.MainActivity"
    data_uri: "app://sniper"
    adb_command: "adb shell am start -S -n com.eli.ballisticspec/.MainActivity -d 'app://sniper'"
    target_route: "AppDestinations.SniperMode"

  - id: "intent_deeplink_favorites"
    description: "Deep link directly to Favorites / Profiles screen."
    action: "android.intent.action.VIEW"
    component: "com.eli.ballisticspec/.MainActivity"
    data_uri: "app://favorites"
    adb_command: "adb shell am start -S -n com.eli.ballisticspec/.MainActivity -d 'app://favorites'"
    target_route: "AppDestinations.Favorites"

  - id: "intent_deeplink_settings"
    description: "Deep link directly to Settings screen."
    action: "android.intent.action.VIEW"
    component: "com.eli.ballisticspec/.MainActivity"
    data_uri: "app://settings"
    adb_command: "adb shell am start -S -n com.eli.ballisticspec/.MainActivity -d 'app://settings'"
    target_route: "AppDestinations.Settings"


file_provider_spec:
  authority: "com.eli.ballisticspec.fileprovider"
  paths:
    - path_name: "temp_images"
      relative_dir: "cache/temp_images/"
      purpose: "Temporary target photo storage for CameraX / external camera captures"
```

---

## 3. Subsystem References (Migrated)

The detailed state machines, physics equations, view hierarchies, and constraints for all subsystems have been modularized to conserve token context.
Agent MUST read the corresponding SKILL.md when interacting with these features:
- Target Analysis: @.agents/skills/target-analysis/SKILL.md
- Ballistic Table: @.agents/skills/ballistic-table/SKILL.md
- Shot Timer: @.agents/skills/shot-timer/SKILL.md
- Hit Factor: @.agents/skills/hit-factor/SKILL.md
- Sniper Mode: @.agents/skills/sniper-mode/SKILL.md
- Favorites & Profiles: @.agents/skills/favorites-profiles/SKILL.md
- Settings & Preferences: @.agents/skills/settings-prefs/SKILL.md
- UI Navigation: @.agents/skills/ui-navigation/SKILL.md
- Design System: @.agents/skills/design-system/SKILL.md
- Data Layer: @.agents/skills/data-layer/SKILL.md
- MVI Architecture: @.agents/skills/mvi-architecture/SKILL.md


## 4. Agent Operational Best Practices & Token Efficiency

To prevent token waste and context pollution, agents MUST adhere to:
1. **Targeted Gradle Testing**: Use & .\scripts\agent\run_test.ps1 -Class <ClassName> -q. Never run unfiltered .\gradlew test (burns ~10k tokens).
2. **Compact UI Inspection**: Use & .\scripts\agent\dump_ui.ps1 -Filter "<Keyword>". Never run raw uiautomator dump (burns ~11k tokens).
3. **File Slicing**: Run grep_search(MatchPerLine=true) to locate symbols, then call view_file with explicit 60-line windows.
4. **Subagent Research Gates**: Use invoke_subagent to explore unfamiliar architectural subsystems spanning >3 packages.

---
## 5. Global Hard Constraints

```yaml
DO:
  - "Enforce Locale.US in all editable numerical formatters: String.format(Locale.US, '%.0f', it) to prevent parsing crashes."
  - "Enforce strict read-only mode on application source code during documentation/audit tasks."
NEVER:
  - "Modify .kt files during documentation auditing."
```
``n
## File: scaffolding-standards\SKILL.md

`markdown
---
name: scaffolding-standards
description: >-
  Enforces Single Responsibility, Dependency Inversion, vertical-slice modularity (api/ vs impl/),
  strict complexity thresholds (max 400 lines/file, 50 lines/function), Rule of Three deduplication,
  and spec-before-code discipline. Use when scaffolding new features, creating modules, splitting
  monolithic files, structuring architecture, or conducting code quality audits.
---

# Code Scaffolding & Quality Standards

```yaml
metadata:
  scope: "GLOBAL | ARCHITECTURE, SCAFFOLDING & AUDITING"
  principles: "Single Responsibility, Dependency Inversion, Vertical-Slice Modularity, Rule of Three, Spec-Before-Code Discipline"
  version: "2.1.0"
  status: "stable"
  changelog: "Iteratively audited and decomposed into core scaffolding and modular satellite standards."
```

## HARD CONSTRAINTS

```yaml
DO:
  # Single Responsibility & Complexity Limits
  - "Split a file the moment it serves two distinct responsibilities, even if it compiles cleanly."
  - "Ensure high class cohesion: methods within a class must operate on a shared subset of internal state fields; split classes whose methods manipulate disjoint fields."
  - "Enforce strict complexity limits: decompose any file, function, class, or parameter list exceeding the thresholds defined in SIZE & COMPLEXITY THRESHOLDS."
  - "Encapsulate cohesive domain parameters into strongly-typed Value Objects validating invariants at instantiation (smart constructors/factories); group 3+ related parameters into a Parameter Object (avoid Primitive Obsession)."
  - "Name domain classes with precise, single-operation verbs/nouns (e.g., CalculateTrajectory) exposing exactly one public execution entry point (e.g., invoke or execute); model secondary operations as independent use cases."
  - "Compose multi-step domain workflows via composite use cases orchestrating at most one level of subordinate use cases or repositories, avoiding deep transitive use case trees."
  # Conventions & Structural Templating
  - "Imitate an existing exemplary module as a structural template, and vet third-party dependencies for CVE vulnerabilities and permissive licensing before introduction."
  # Domain Purity & Boundary Isolation
  - "Keep domain business rules pure: zero framework imports (no platform frameworks, UI widgets, or database SDKs)."
  - "Isolate target-specific APIs (filesystem, OS bindings, hardware drivers) within dedicated platform adapter source sets, keeping common core logic 100% portable and accessible via abstractions."
  # Dependency & Execution Inversion
  - "Inject every dependency, dispatcher, and scheduler via the constructor; depend strictly on abstractions (interfaces), keeping domain functions pure and synchronous where possible."
  - "Align DI binding scopes with component lifecycles: bind repositories/SSOT pools as singletons, use cases as stateless bindings, and UI state holders strictly to screen/session scopes."
  - "Register feature capabilities in DI modules strictly under public api/ interface abstractions; never bind internal concrete implementation types to public visibility."
  - "Scope asynchronous tasks to structured concurrency contexts that cancel upon lifecycle teardown, and release hardware/native/IO resources via explicit disposal hooks."
  # Modularity (API vs Implementation)
  - "Structure multi-module features with a public API contract separated from private implementation."
  - "Declare type-safe navigation route keys in api/ containing only minimal primitive identifiers (IDs); fetch domain data via repositories at the destination rather than passing complex objects across routes."
  - "Constrain all classes, functions, and models within impl/ to module-private (internal) visibility; expose only api/ contracts publicly."
  - "Route cross-feature communication exclusively through public contracts declared in api/, mapping external contract inputs into internal domain models at the module boundary (never leaking domain entities)."
  - "Evolve public contracts in api/ via backward-compatible, additive changes (e.g., optional fields, default arguments, non-breaking interface expansions); deprecate superseded contracts with documented migration paths before removal."
  - "Route cross-feature events through strongly-typed contracts declared in api/ mediated by explicit coordinators or observers; never broadcast untyped objects or string-keyed notifications across global event buses."
  - "Expose extensible feature contributions via Service Provider Interfaces (SPI) declared in core and fulfilled by feature impl/ modules."
  - "Organize shared modules into a strict layered core hierarchy (`core/common`, `core/model`, `core/designsystem`, `core/data`) where `designsystem` never depends on `data` and core modules never depend upward on feature modules."
  # Minimal Diff & Rule of Three
  - "Generate the smallest self-contained diff satisfying the requirement; prefer several focused small files over one large file."
  - "Document route contracts, state invariants, error boundaries, and testable acceptance criteria in <feature-name>.md before writing implementation code (Spec-Before-Code)."
  - "Extract to a shared function/module once the same logic appears a 3rd time (Rule of Three)."
  - "Prune dead code, obsolete feature flags, and superseded endpoints aggressively; mark deprecated public contracts with removal targets and delete commented-out code blocks."
NEVER:
  # Single Responsibility & Complexity Limits
  - "Generate God-Files or exceed defined complexity thresholds (e.g., files > 400 lines, functions > 50 lines, > 4 function parameters, nesting depth > 3) without decomposing into focused sub-units."
  - "Co-locate methods that operate on disjoint internal state subsets within the same class (low cohesion / disguised dual responsibility)."
  - "Pass scattered lists of related primitive parameters across domain boundaries when 3+ parameters represent a single concept (Primitive Obsession), or instantiate Value Objects with unchecked constructors permitting invalid states."
  - "Group multiple distinct business operations into a single domain use case class, or create vague bucket classes named *Manager, *Helper, *Handler, or *Utils."
  - "Chain use cases into deep transitive dependency trees (orchestration depth > 1) or create circular invocations between use cases."
  # Conventions & Structural Templating
  - "Invent idiosyncratic directory/naming schemes deviating from exemplary codebase modules, or introduce unvetted third-party dependencies with known CVEs or incompatible licenses."
  # Domain Purity & Boundary Isolation
  - "Import platform frameworks, UI widgets, or database SDKs into domain modules, or invoke network and persistence I/O directly from UI/presentation components (Layer Bleed)."
  - "Import target-specific APIs, platform runtimes, or OS-native bindings directly into common, cross-platform source sets or portable domain modules."
  # Dependency & Execution Inversion
  - "Directly instantiate concrete dependencies, hardcode dispatchers/thread pools, or inject via setters/service locators/globals — use constructor injection of abstractions exclusively."
  - "Bind stateful UI components or screen state holders as global singletons in DI modules (lifecycle scoping leak)."
  - "Expose concrete feature implementation types in public DI bindings or inject internal implementation classes across module boundaries."
  - "Launch unconfined, detached, or fire-and-forget asynchronous tasks that ignore cancellation, or retain unreleased hardware/stream resources across component teardown."
  # Modularity (API vs Implementation)
  - "Let feature implementations import sibling internal packages directly, or leak internal domain entities and implementation classes into public api/ contracts."
  - "Pass complex domain objects, mutable entities, or large data payloads as navigation route arguments across module boundaries."
  - "Declare public visibility on classes, functions, or models residing within internal impl/ packages."
  - "Introduce circular dependencies between feature modules (e.g., A -> B -> A); extract shared contracts to a lower-level core module when mutual communication is required."
  - "Introduce breaking changes to public api/ contracts (e.g., removing fields, altering required parameters, or breaking binary/source compatibility) without backward-compatible defaults or a scheduled deprecation migration path."
  - "Hardcode static conditional switches or direct implementation class imports in core modules to enumerate pluggable feature capabilities."
  - "Use untyped global event buses, string-keyed notification centers, or wildcard object broadcasters for cross-feature communication (obscuring control flow and type safety)."
  - "Introduce upward dependencies from core modules to feature modules, or cross-layer leaks between core modules (such as `core/designsystem` importing `core/data`)."
  # Minimal Diff & Rule of Three
  - "Extract an abstraction on the first or second use of a pattern (follow the Rule of Three)."
  - "Bundle unrelated refactorings, speculative abstractions, or out-of-scope modifications into a feature diff."
  - "Leave commented-out code blocks, zombie functions, orphaned feature flags, or unreferenced private methods in committed feature files."
  # Specification Discipline
  - "Generate implementation code before defining or updating public contracts, error boundaries, and testable acceptance criteria in the feature specification."
```

## SIZE & COMPLEXITY THRESHOLDS

```yaml
thresholds:
  file_lines: 400                # Propose decomposition past this limit
  function_lines: 50             # Extract private sub-functions past this limit
  class_public_methods: 7        # Split class or interface into multiple responsibilities past this limit (Interface Segregation)
  ui_component_params: 6         # Hoist state or utilize slot/children APIs past this limit
  function_params: 4             # Use parameter objects or builders for standard functions
  control_flow_nesting_depth: 3  # Apply guard clauses / early returns past this limit for imperative branching (excludes declarative UI and functional transform pipelines)
  cyclomatic_complexity: 10      # Maximum decision points (if/when/catch/loops) per function before extracting sub-routines
  inheritance_depth: 2          # Maximum class inheritance hierarchy depth; enforce composition over inheritance past this
  ui_component_lines: 150          # Decompose screen into dedicated sub-component files past this limit
  reducer_max_events: 12        # Partition into domain sub-reducers or specialized state holders past this limit
  test_max_assertions: 3        # Maximum assertions per unit test to ensure focused failure diagnostics (Single Concept per Test)
  module_dag_depth: 3           # Maximum feature dependency DAG depth; flatten dependency chains past this limit
```

## DESIGN PATTERNS & COMPANION STANDARDS

- **Design Pattern Selection Registry**: For detailed pattern selection guides (use_when / avoid_when for 15 patterns), see [Design Pattern Selection Registry](./references/design-pattern-registry.md).
- **`error-resilience-standards`**: Result types, transient vs permanent errors, backoff, jitter, circuit breakers, idempotency keys, ACL, defensive decoding, and secret isolation.
- **`reactive-state-standards`**: UDF, deep immutability, single event dispatch, pure reducers, atomic transitions, lifecycle-aware collection, and state restoration.
- **`data-layer-standards`**: Offline-first SSOT, reactive data routing, optimistic locking, sync conflict resolution, explicit schema versioning, and Transactional Outbox.
- **`testing-standards`**: Hermetic unit testing, AAA structure, in-memory fakes, virtual time control, mutation resilience, property tests, and concurrency stress testing.

## FEATURE SCAFFOLDING BLUEPRINT

```text
<feature-name>/
├── api/                     # Public interface: route keys, contracts, data transfer models
├── impl/                    # Internal implementation
│   ├── presentation/        # Pure UI screens, state holders, sub-components
│   ├── domain/              # Feature-scoped business rules or use case aggregators
│   ├── di/                  # Composition root / DI module wiring implementation to API
│   └── test/                # Unit tests for domain calculations, state reducers, and business rules
└── <feature-name>.md        # Feature specification (routes, state invariants, error boundaries, acceptance criteria)
```

## CODE QUALITY AUDIT CHECKLIST

When asked to audit code quality or review a module:
1. **Size & Complexity Audit**: Flag any file > 400 lines, stateless declarative UI component > 150 lines (stateful screen Routes and their scaffold files may be up to 400 lines), function > 50 lines, cyclomatic complexity > 10 decision points, class or interface with > 7 public methods, class inheritance depth > 2 levels, standard function with > 4 parameters, UI component with > 6 parameters, state reducer with > 12 events, unit test with > 3 assertions, control flow nesting depth > 3 levels (excluding declarative UI layouts and functional transform pipelines), low class cohesion (methods operating on disjoint internal state subsets), domain signatures suffering from Primitive Obsession (3+ related parameters not grouped into a Parameter Object), Value Objects lacking invariant validation, domain use cases exposing > 1 public execution method, or use cases chained into deep transitive orchestration trees (depth > 1).
2. **Structural & Modularity Check**: Verify module directory layout and file naming mirror established exemplary modules (zero idiosyncratic directory structures or ad-hoc naming), internal `impl` classes are scoped to module-private/internal visibility, public `api/` contracts expose dedicated transfer models rather than leaking internal domain entities, navigation routes in `api/` pass only primitive IDs (no complex objects), sibling internals are not cross-imported, public `api/` contracts evolve through backward-compatible additive changes with documented deprecation paths rather than breaking existing callers, cross-feature events use strongly-typed contracts (zero untyped global event buses), core module layering preserves strict downward dependencies (`designsystem` never imports `data`, core never imports feature), pluggable capabilities are contributed via Service Provider Interfaces (SPI) without core-to-feature coupling, feature dependency DAG depth does not exceed 3 levels, and no circular module dependencies exist.
3. **Domain Purity & Layer Isolation**: Verify domain/logic classes contain no UI, framework, or persistence imports (zero layer bleed), target-specific APIs (filesystem, OS bindings, hardware drivers) are isolated in platform adapter source sets (keeping common logic 100% portable and accessible via abstractions), third-party dependencies are vetted for security vulnerabilities (CVEs) and permissive license compliance, and UI/presentation components contain no direct persistence or network I/O imports.
4. **Dependency & Concurrency Direction**: Verify all dependencies and execution dispatchers/schedulers are injected via constructor and point toward abstractions (no direct instantiation, service locators, or ambient globals), DI binding scopes match lifecycles (no UI state holder singletons), DI registrations bind public interface abstractions exclusively (zero concrete internal implementations exposed), async tasks are bound to cancellable structured scopes (no unconfined fire-and-forget tasks), and open resources wire explicit disposal hooks.
5. **Duplication & Dead Code**: Flag logic repeated 3+ times that has not been extracted, flag premature abstractions created on only 1st or 2nd use (Rule of Three), and verify all dead code, commented-out blocks, orphaned feature flags, and unused private elements are pruned.
6. **Specification Parity**: Verify the feature has an up-to-date specification (<feature-name>.md) drafted before code generation (Spec-Before-Code) covering public contracts, state invariants, error boundaries, and concrete acceptance criteria matching implemented tests.
7. **Specialized Domain Standards**: For deep domain-specific verification, execute the companion checklists in `error-resilience-standards`, `reactive-state-standards`, `data-layer-standards`, and `testing-standards`.

## SCAFFOLDING WORKFLOW SEQUENCE

1. **Register & Template Module**: Identify an exemplary module in the codebase as a structural template, then add module identifiers to the project build configuration.
2. **Author Specification & Public API**: Draft the feature specification in `<feature-name>.md` (documenting route contracts, state invariants, error boundaries, and testable acceptance criteria), then declare public contracts, route keys, and transfer models in `api/`.
3. **Declare External Contracts**: If persistence or cross-module data is needed, declare repository contracts in `api/` (or core domain), not private implementation.
4. **Implement Domain & State**: Build pure business rules, calculations, and state machines in `impl/domain/`, followed by state holders and UI components in `impl/presentation/`.
5. **Write Hermetic Unit Tests**: Cover pure domain calculations, business rules, and state transitions with deterministic unit tests in `impl/test/` before dependency wiring.
6. **Wire Dependency Injection**: Define the feature DI module registering public interface abstractions exclusively and link it to the application root.
7. **Execute Automated Verification Gates**: Run the automated test suite (hermetic unit tests, property tests, contract fixtures, and architectural fitness rules) to ensure zero regression failures.
8. **Comprehensive Quality Self-Audit**: Execute all checks in CODE QUALITY AUDIT CHECKLIST (size thresholds, modularity, domain purity, DI direction, duplication, specification parity, and specialized companion audits) before declaring scaffolding complete.





``n
## File: android-architecture\SKILL.md

`markdown
---
name: android-architecture
description: >-
  Comprehensive Android App Architecture guidelines and code patterns following Modern Android Development (MAD) recommendations and Now in Android architecture. Enforces MVI (Model-View-Intent) architecture with a mandatory Domain Layer (Use Cases), Koin DI, Ktor Client, Room DB, Proto DataStore, kotlinx.serialization, Coil, AppResult monad error handling, and MockK+Turbine unit testing. Make sure to use this skill whenever building, refactoring, reviewing, or asking about Android app architecture, UI layers (ViewModels, UI state, UDF, events, SavedState), Domain layers (Use Cases), Data layers (Repositories, DataSources, Offline-First, Room, DataStore), Paging 3, background tasks (WorkManager), App Startup, or modularization patterns.
---

# Android MVI App Architecture Skill (Now in Android Pattern)

This skill provides comprehensive rules, standards, and code patterns for building Android applications using **MVI (Model-View-Intent)** architecture with a **mandatory Domain Layer**, inspired directly by Google's official **Now in Android** reference application and Modern Android Development (MAD) recommendations.

## Tech Stack Overview

- **Architecture**: MVI (`sealed interface UiState`, `UiAction`, `StateFlow`) + Mandatory Domain Layer (`operator fun invoke()`)
- **State Production Pipeline**: Decoupled 2-Tier `combine()` Streams + `SavedStateHandle.getStateFlow()` + `stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(5_000), initialValue = UiState.Loading)`
- **Dependency Injection**: Koin (`koinViewModel()`, `viewModelOf`, `singleOf`, `factoryOf`, `module`, `startKoin`)
- **Networking**: Ktor Client (`HttpClient`, `ContentNegotiation`, `kotlinx.serialization`)
- **Local Database (SSOT)**: Room Database (`@Dao`, `@Upsert`, `Flow`)
- **Fault-Tolerance Pipeline**: Domain `AppResult<D, E>` Monad + `AppError` sealed interfaces
- **User Preferences**: Proto DataStore (`DataStore<UserPreferences>`)
- **Image Loading**: Coil (`AsyncImage`)
- **Type-Safe Navigation**: Jetpack Navigation Compose (2.8+) or Navigation 3 (`androidx.navigation3`) explicitly using `kotlinx.serialization` (`@Serializable`) to define type-safe `NavKey` routes and arguments.
- **Unit Testing**: MockK + Turbine + `kotlinx-coroutines-test`

---

## Core Architectural Principles

1. **MVI Architecture & 2-Tier NiA Flow Pipeline**
   - **Model**: Use `sealed interface UiState` (`Loading`, `Success`, `Error`) for mutually exclusive top-level screen states. Use a `data class` for the payload of the `Success` state (or the entire state if it's compound, like `val isLoading: Boolean`) when multiple UI properties can co-exist.
   - **View**: Declarative Jetpack Compose UI (`*Route` vs `*Screen`) that renders `UiState` and emits user intents via `onAction`.
   - **Intent / User Action**: Explicit `UiAction` / `UiEvent` sealed interfaces sent to ViewModel.
   - **Pure UI Action Contracts**: Never pass `Context`, `View`, `Bitmap`, or `Uri` into `UiAction` sealed interfaces or ViewModel public methods.
   - **One-Shot UI Events (Anti-Pattern Guardrail)**: NEVER use `Channel<UiEvent>` or `SharedFlow` to send one-shot events from the ViewModel to the UI (this is an official anti-pattern). Instead, model UI events as state (e.g., `userMessage: String?` in `UiState`). The UI observes the state and triggers a callback to clear it (`onUserMessageShown()`).
   - **Lifecycle-Aware Flow Collection**: ALWAYS use `collectAsStateWithLifecycle()` in Jetpack Compose to collect UI state from ViewModels. Never use `collectAsState()`, to prevent wasteful background collection.
   - **Flow `combine` Sealed Type Casting**: Explicitly cast `combine` lambda outputs (`as UiState`) or specify type parameters to prevent Kotlin type inference from narrowing the flow to `UiState.Success` when `.catch { emit(UiState.Error) }` is appended.
   - **2-Tier StateHolders Decomposition Pattern (for screens with >4-5 flows)**:
     - **Tier 1 (Specialized Sub-StateHolders / Coordinators)**: Plain Kotlin classes (`DomainStateHolder`, `TransientStateManager`, `ScannerManager`, `UiMessageManager`) managing heavy calculations (guarded by `.distinctUntilChanged()`), hardware scanners, and process death state in isolation.
     - **Tier 2 (ViewModel Presentation Orchestration)**: Merges <= 5 high-level Tier 1 streams using standard `combine(f1, f2, f3, f4, f5)` into `uiState`, preserving 100% type inference without custom `combine` extensions or tuple gymnastics.
   - **Flow Parameter Limit Standard (<=5 Flows per `combine`)**: Never exceed 5 flows per `combine()`. When more streams are needed, decompose into Tier 1 StateHolders (see companion skill `android-viewmodel-state-manager`).
   - **State Restoration**: Use `var filterState by savedStateHandle.saved { UserFilterState(...) }` delegate for type-safe, JSON-backed draft/dialog persistence across process death (requires `lifecycle-viewmodel-savedstate` and `@Serializable`).
   - **Atomic State Updates**: Use `StateFlow.update { current -> ... }` instead of direct `.value = ...` assignments in ViewModels for thread-safety.
   - **Single Source of Truth Alignment**: Use observed `StateFlow.value` as the SSOT inside ViewModel event handlers instead of un-synchronized `SavedStateHandle.get()` calls.
   - **Composable Screen File Decomposition**: Decompose any screen file >400 lines into modular components under `ui.<feature>.components` (e.g. `*Header`, `*SetupCard`, `*DataGrid`, `*SummaryCard`).

2. **Mandatory State Handling Guardrails**
   - **No Collection Mutation**: Never mutate a `MutableList` inside a `StateFlow.value` directly; `StateFlow` will not emit an update. Always emit a new list copy (`items = current.items + newItem`).
   - **No Fragmented StateFlows**: Avoid maintaining 10 separate `MutableStateFlow`s in ViewModel requiring manual synchronization. Combine them into sub-tuple streams (`UiToggles`).
   - **SavedStateHandle Delegation**: Never read `savedStateHandle.get("key")` inside background coroutines; observe `savedStateHandle.getStateFlow("key", default)`. For simple UI-bound state, use property delegation: `by savedStateHandle.saveable { mutableStateOf(...) }`. Note that `SavedStateHandle` must remain small (e.g., IDs) to avoid `TransactionTooLargeException`; use Room/DataStore for large datasets.
   - **No Hot Flow Leakage**: Always use `SharingStarted.WhileSubscribed(5_000)` instead of `Eagerly`/`Lazily` to stop upstream flows 5 seconds after all UI collectors stop observing.
   - **UI Stateholders vs ViewModels**: Differentiate between pure UI Logic (e.g., managing scrolling position, bottom sheet states, navigation logic) and Business Logic. UI logic belongs in plain Compose stateholder classes (e.g., `rememberMyAppState()`), whereas business logic belongs in ViewModels.
   - **Paging 3 Caching**: Always apply `.cachedIn(viewModelScope)` to `Flow<PagingData>` streams to ensure they survive configuration changes without re-triggering network pipelines.

3. **Mandatory Domain Layer**
   - **Concept-Driven Use Cases**: Use Cases encapsulate screen-agnostic business rules and cross-repository data aggregation (`GetUserNewsResourcesUseCase` pattern). Domain models represent core business concepts, NOT specific UI screens.
   - **No Screen-Coupled Domain Wrappers**: Never declare omnibus wrappers (e.g. `*ScreenDomainData`, `ObserveHomeScreenDomainUseCase`) in `:core:domain`. Screen state assembly belongs in feature ViewModels or feature stateholders.
   - **Feature-Level UseCase Bundling (`*UseCases`)**: In feature modules, group required atomic UseCases into a dedicated data class bundle (e.g., `TargetUseCases`, `BallisticUseCases`) injected into the ViewModel constructor to simplify DI and testing.
   - **Main-Safety Guarantee**: Heavy domain math must be wrapped in `withContext(defaultDispatcher)` or `flowOn(ioDispatcher)`.

4. **Single Source of Truth (SSOT), Offline-First & Synchronization**
   - Local DB (Room) and Proto DataStore serve as the **SSOT**.
   - **Stale-While-Revalidate (SWR) Read Pipeline**: Expose Room DB `Flow` as SSOT for 0ms cached UI loading; trigger background Ktor fetch to update Room, which auto-emits fresh data.
   - **Outbox Pattern for Resilient Offline Writes**: Write local mutations into a transactional Room outbox. A real outbox requires a Room transaction writing both the aggregate and an immutable outbox record containing operation ID, aggregate ID, sequence/revision, payload snapshot, idempotency key, attempts, next-attempt time, and lease state. The worker must claim ordered rows, send idempotency keys, and acknowledge by compare-and-set revision.
   - **Room Entity Isolation Boundary**: Room `@Entity` classes are internal implementation details of the data layer. Repositories must map `@Entity` models to pure domain models before emitting `Flow` streams.
   - For dedicated data layer patterns, refer to the companion skill `android-data-layer`.

5. **Type-Safe Domain `AppResult<D, E>` Monad & Resilient Error Pipeline**
   - Data sources, repositories, and Use Cases return explicit `AppResult<D, E : AppError>` types (`AppResult.Success` or `AppResult.Error(AppError)`).
   - Prohibit throwing raw exceptions or returning silent null/empty fallbacks when disk writes or network calls fail.

6. **Unidirectional Data Flow (UDF)**
   - **State flows down** from ViewModel/UseCases to UI Composables as read-only streams (`StateFlow`).
   - **Events flow up** from UI Composables to the ViewModel.

7. **Strict Top-of-File Imports Guardrail**
   - All Kotlin `import` statements MUST be placed exclusively at the top of the file directly below `package ...`. Never insert `import` statements in the middle of file bodies during edits.
8. **Strict UI Modularization Boundary (Now in Android Pattern)**
   To prevent circular dependencies and domain-leakage, UI components must be strictly divided across two distinct core modules:
   - **`:core:designsystem` (The Atomic UI Layer)**
     - **Rule**: MUST be 100% domain-agnostic. It serves as the pure visual identity of the app.
     - **Allowed**: Pure UI tokens (colors, typography, shapes), generic composables (`AppButton`, `AppCard`, `AppBottomSheet`), standard Kotlin types (`String`, `Boolean`, `Int`), Compose generic types (`ImageVector`, `Color`), and generic `<T>` types.
     - **Forbidden**: It must **NEVER** depend on `:core:model`, `:core:domain`, feature modules, or contain business logic/enums.
     - **Anti-Pattern Example**: `fun AppProfileCard(profile: UserProfile)`
     - **Correct Example**: `fun AppProfileCard(title: String, subtitle: String, icon: ImageVector)`
   - **`:core:ui` / `:core:common` (The Composite Shared UI Layer)**
     - **Rule**: Contains domain-aware UI components that are shared across multiple feature modules (e.g., a custom wheel picker tied to domain Enums, a generic NewsFeedCard).
     - **Dependencies**: This module depends on **both** `:core:designsystem` and `:core:model`.
     - **The Translator Pattern**: These components act as "translators". They accept domain state models directly, deconstruct the raw data, and pass primitives down to the atomic `:core:designsystem` components.
     - **Example**:
       ```kotlin
       @Composable
       fun SharedUserProfileCard(profile: UserProfile, modifier: Modifier = Modifier) {
           // Translates domain model into primitive design system inputs
           AppProfileCard(
               title = profile.fullName,
               subtitle = profile.membershipLevel.name,
               icon = Icons.Default.Person,
               modifier = modifier
           )
       }
       ```
---

- **Companion Skills**:
  - **`android-data-layer`** - Dedicated runbook for Room SSOT, Outbox Pattern, Stale-While-Revalidate (SWR), Ktor 3.x, and AppResult monad.
  - **`android-viewmodel-state-manager`** - Dedicated runbook for Kotlin 2.4 `field =`, 2-Tier state streams, `SavedStateHandle` serialization, and consumable messages.
- **MVI UI Layer & State Handling Guide**: [ui_layer.md](./references/ui_layer.md)
  - MVI state pipeline (`sealed interface UiState`), 2-Tier decoupled Flow streams, state anti-pattern guardrails, atomic state updates (`.update {}`), process death restoration, and UI state events.
- **Mandatory Domain Layer Guide**: [domain_layer.md](./references/domain_layer.md)
  - Use Cases (`operator fun invoke()`), multi-repository data aggregation, main-safety (`withContext(defaultDispatcher)`), statelessness, and KMP readiness.
- **Data Layer & AppResult monad Guide**: [data_layer.md](./references/data_layer.md)
  - Offline-first architecture, `AppResult<D, E>` monad, `AppError` sealed interfaces, Room DAO, Entity mapping encapsulation, Ktor client, and Proto DataStore.
- **Unit Testing Guide**: [testing.md](./references/testing.md)
  - ViewModel & UseCase testing with MockK, Turbine (`.test {}`), `MainDispatcherRule`, and AppResult monad assertions.
- **Modularization Guide**: [modularization.md](./references/modularization.md)
  - Multi-module Android architecture (`:feature:*`, `:core:domain`, `:core:data`, `:core:database`, `:core:network`).
  - Use the **API/Implementation module split** pattern (e.g., `:feature:foo:api` and `:feature:foo:impl`) to prevent cascading recompilations in scalable codebases.
- **Paging 3 Guide**: [paging.md](./references/paging.md)
  - Paging 3 integration with Room & RemoteMediator.
- **Background Tasks & App Startup Guide**: [background_and_startup.md](./references/background_and_startup.md)
  - WorkManager background sync tasks & App Startup initializer.
``n
## File: android-data-layer\SKILL.md

`markdown
---
name: android-data-layer
description: Expert guidelines and production code patterns for building an offline-first Android Data Layer using Room DB (SSOT), Ktor Client 3.x, Proto DataStore, WorkManager Outbox Pattern, Stale-While-Revalidate (SWR), Koin DI, and the AppResult monad. Use whenever designing, refactoring, or auditing Repositories, DAOs, DataSources, sync logic, or network error mapping.
---

# Android Data Layer & Offline-First Synchronization

This skill provides production-ready rules, architecture patterns, and code standards for building a resilient, offline-first **Android Data Layer** following Modern Android Development (MAD) recommendations and Now in Android (`android/nowinandroid`) architecture.

## Tech Stack Overview

- **Local Database (SSOT)**: Room Database (`@Dao`, `@Upsert`, `Flow<List<Entity>>`)
- **Offline Read Pipeline**: **Stale-While-Revalidate (SWR)** query pattern
- **Offline Mutation Pipeline**: **Outbox Pattern** (Transactional Event Tracking + `WorkManager` background dispatch)
- **Remote Networking**: Ktor Client 3.x (`HttpClient`, `ContentNegotiation`, `kotlinx.serialization`)
- **Local User Preferences**: Proto DataStore (`DataStore<UserPreferences>`)
- **Dependency Injection**: Koin (`singleOf`, `bind<T>()`, `module`, `startKoin`)
- **Error Handling Pipeline**: Domain `AppResult<D, E>` Monad + `AppError` sealed interfaces

---

## Core Architectural Principles

### 1. Single Source of Truth (SSOT) & Offline-First
- Local persistence (Room DB & Proto DataStore) is the **sole Single Source of Truth (SSOT)** for application data.
- UI and Domain layers **only observe data streams (`Flow`) from the local database**.
- Remote network operations update local storage; the UI automatically reacts when the local database emits new snapshots.

### 2. Stale-While-Revalidate (SWR) Read Pipeline
- **Read Fast**: Expose an observable `Flow` from Room DB that emits cached data immediately (0ms UI latency).
- **Background Sync**: Trigger a network fetch asynchronously via Ktor Client, mapping response DTOs to Room entities and upserting them.
- **Auto-Reactivity**: Room automatically emits the updated list to active collectors upon database upsert.

### 3. Outbox Pattern for Resilient Offline Writes
- **Transactional Mutation**: When the user performs a write/edit/delete, update Room immediately with a transactional write containing BOTH the aggregate state and an immutable `OutboxEventEntity` (operation ID, sequence, idempotency key, lease state).
- **Worker Drain**: The worker must drain outbox entries sequentially from the database, send idempotency keys, and acknowledge by compare-and-set revision to prevent remote refresh from overwriting dirty local data.
- **Classification**: Distinguish transient, permanent, authentication, and conflict failures in the worker.
- **Never** use a derived `syncStatus` column as a delivery protocol.

### 4. Strict Entity & DTO Isolation Boundary
- **Network DTOs** (`@Serializable`) and **Room Entities** (`@Entity`) are private implementation details of the Data layer.
- **Never** leak `@Entity` or DTO classes to ViewModels, Domain UseCases, or Jetpack Compose UI.
- Repositories must map `@Entity` models to clean, immutable domain models (`asExternalModel()`) before emitting `Flow` streams.

### 5. Type-Safe Domain `AppResult<D, E>` Monad
- DataSources and Repositories return explicit `AppResult<D, E : AppError>` monad types (`AppResult.Success` or `AppResult.Error(AppError)`).
- **Prohibit throwing raw runtime exceptions** or returning silent null/empty fallbacks across layer boundaries.

### 6. Dependency Injection with Koin
- Bind Repository interfaces to their offline-first implementations cleanly using Koin:
  ```kotlin
  val dataModule = module {
      singleOf(::OfflineFirstNewsRepository) { bind<NewsRepository>() }
  }
  ```

---

## Pre-Flight Data Layer Implementation Checklist

- [ ] Local Room DB / DataStore is the Single Source of Truth (SSOT).
- [ ] DAOs return `Flow<List<Entity>>` for observable reads; write operations use `@Upsert` / `@Delete`.
- [ ] Repositories map Room entities to pure Domain models before emitting (`asExternalModel()`).
- [ ] Network errors and storage failures are mapped into explicit `AppError` sealed types wrapped in `AppResult<D, E>`.
- [ ] Offline mutations use the Outbox Pattern with transactional outbox event tracking and `WorkManager` synchronization.
- [ ] Ktor HTTP calls run safely on `Dispatchers.IO` via `withContext(ioDispatcher)`.
- [ ] Repositories are registered in Koin modules via `singleOf(::Impl) { bind<Interface>() }`.

---

## Detailed Reference Guides

- **[Offline Sync & Outbox Pattern Guide](./references/offline_sync_and_outbox.md)**: Full implementation of Stale-While-Revalidate, Outbox transactional tables, Room DAO queries, and `WorkManager` `OutboxSyncWorker`.
- **[Room DB & Proto DataStore Guide](./references/room_and_datastore.md)**: Room KMP setup, entity isolation, `@Upsert`, converters, and Proto DataStore preferences.
- **[Ktor Client & AppResult monad Guide](./references/ktor_and_result_monad.md)**: Ktor 3.x setup, `AppResult<D, E>` monad, `AppError` sealed hierarchy, and error mapping.








``n
## File: android-viewmodel-state-manager\SKILL.md

`markdown
---
name: android-viewmodel-state-manager
description: >-
  Enforces state-of-the-art Android ViewModel architecture using Kotlin 2.4 Explicit Backing Fields (`field =`), Unidirectional Data Flow (UDF), 2-Tier reactive `combine` / `stateIn` streams, `SavedStateHandle` serialization delegates, consumable message queues, and Lifecycle 2.9.0+ / Compose 1.8+ standards. Trigger when creating or refactoring ViewModels, preserving state across process death, or managing UI state streams.
---

# Android ViewModel State Manager (MAD & Kotlin 2.4 Edition)

## Purpose
This skill enforces state-of-the-art Android ViewModel architecture using **Unidirectional Data Flow (UDF)**, **`StateFlow`**, **Kotlin 2.4 Explicit Backing Fields (`field =`)**, **`SavedStateHandle` serialization delegates**, and **Lifecycle 2.9.0+ / Compose 1.8+ APIs**, following Google's official Modern Android Development (MAD) recommendations and Now in Android (`android/nowinandroid`) reference architecture.

---

## Architectural Standards & Guidelines

### 1. State Modeling Hierarchy
- **Async Data Screens (Feeds, Catalogs, Details)**: Define screen-specific `sealed interface UiState` containing three distinct visual states: `Loading`, `Loaded` (or `Success`), and `Error`. The payload of `Loaded` should be an immutable `data class`.
- **Interactive Form / Local Screens (Editors, Forms, Creators)**: For screens driven by immediate user inputs and local form validation, model state directly using a single immutable `data class UiState`.

---

### 2. Kotlin 2.4 Explicit Backing Fields Standard (`field =`)

Starting with Kotlin 2.4 (KT-14663 / KEEP-278), explicit backing fields are stable. 
**NEVER** use the legacy backing property pattern (`private val _state = MutableStateFlow(...)` + `val state: StateFlow = _state.asStateFlow()`) for mutable properties or stateholders.

#### The Explicit Backing Field Syntax
```kotlin
//  Kotlin 2.4 Standard
val uiState: StateFlow<MyUiState>
    field = MutableStateFlow(MyUiState())
```

#### Key Compiler Semantics & Guardrails
1. **Zero Wrapper Allocation**: Eliminates runtime `ReadonlyStateFlow` wrapper objects generated by `.asStateFlow()`.
2. **Internal Smart Casting**: Inside the declaring class, the Kotlin compiler smart-casts the property to its backing type (`MutableStateFlow<T>`), allowing direct mutations:
   ```kotlin
   uiState.update { current -> current.copy(...) }
   ```
3. **CRITICAL Type Inference Guardrail with Persistent Collections**:
   When initializing a backing field with a persistent collection (e.g., `persistentListOf()`), **always explicitly provide the full generic type parameter** on `MutableStateFlow`:
   ```kotlin
   // ? Anti-pattern: Compiler infers MutableStateFlow<PersistentList<UserMessage>>
   val messages: StateFlow<ImmutableList<UserMessage>>
       field = MutableStateFlow(persistentListOf()) // Fails when calling .toImmutableList()

   //  Correct: Explicitly type the StateFlow generic argument
   val messages: StateFlow<ImmutableList<UserMessage>>
       field = MutableStateFlow<ImmutableList<UserMessage>>(persistentListOf())
   ```
4. **Declarative Stream ViewModels**: If `uiState` is produced via a reactive stream (`combine(...) .stateIn(...)`), `stateIn` already returns a read-only `StateFlow`. No mutable backing field is needed for `uiState`, but `field =` should be used for internal sub-stateholders and helper triggers.

---

### 3. Process Death Restoration (`SavedStateHandle.saved` Delegate)
- Persist transient user inputs (search queries, form drafts, selected tab IDs, dialog modes) directly into `SavedStateHandle`.
- **Usage in ViewModels**: Use the official `androidx.lifecycle.savedstate` delegate (requires `androidx.lifecycle:lifecycle-viewmodel-savedstate` and Kotlinx Serialization `@Serializable` data classes).
  ```kotlin
  var draftState: FormTransientDraft by savedStateHandle.saved { FormTransientDraft() }
      private set
  ```
- **Binder 1MB Guardrail**: **NEVER** save domain model lists, bitmaps, or large datasets in `SavedStateHandle`. Store only minimal primitive IDs or draft strings to avoid `TransactionTooLargeException`.

---

### 4. Multi-Flow Composition & 2-Tier StateHolders Architecture (Cognitive Heuristic)

When a screen requires coordinating many reactive streams (>5 flows: domain repositories, active profiles, user settings, transient UI states, camera/scanner coordinates, message queues), **NEVER** build custom high-arity utility combiners (`combine(f1..f9)`) or nested tuple gymnastics. 

Instead, adopt the **2-Tier StateHolders Decomposition Pattern**:

```mermaid
graph TD
    subgraph Tier1["Tier 1: Specialized Coordinators / Sub-StateHolders (Pure Kotlin)"]
        DSH["DomainStateHolder<br/>(Calculations, Shot Groups, Flow Transforms)"]
        TSM["TransientStateManager<br/>(Toggles, Dialogs, SavedStateHandle)"]
        SM["ScannerManager<br/>(Hardware / Quad / Crop Engine)"]
        UMM["UiMessageManager<br/>(Consumable Messages Queue)"]
        USM["UserSettingsManager<br/>(User Preferences, Locale)"]
    end

    subgraph Tier2["Tier 2: ViewModel Presentation Orchestrator"]
        VM["TargetAnalysisViewModel<br/>combine(dshFlow, tsmFlow, smFlow, ummFlow, usmFlow)"]
    end

    DSH -->|calculatedGroupsFlow| VM
    TSM -->|transientStateFlow| VM
    SM -->|scannerState| VM
    UMM -->|messages| VM
    USM -->|settingsFlow| VM

    VM -->|stateIn(WhileSubscribed(5_000))| UI["Compose Route / Screen (collectAsStateWithLifecycle)"]
```

#### 1. Tier 1: Specialized Coordinators (Sub-StateHolders)
- Plain Kotlin classes with zero Android framework/Compose dependencies.
- Encapsulate domain calculations, coordinate transformations, hardware scanner state, or transient UI drafts.
- Guard heavy computations with `.distinctUntilChanged()`.
- Expose read-only `StateFlow<T>` or `Flow<T>` streams.
- Easily testable in pure JVM unit tests without mocking ViewModels or SavedStateHandle lifecycles.

#### 2. Tier 2: ViewModel Presentation Orchestrator
- Merges <= 5 high-level Tier 1 coordinator streams using standard library `combine(f1, f2, f3, f4, f5)` into `uiState`.
- Retains 100% strict Kotlin compiler type inference without casting or boxing overhead.
- Delegates UI actions to the respective Tier 1 coordinator or domain Use Case.

#### 3. Initialization & Deadlock Prevention Invariants
- **Hazard**: Kotlin Coroutines `combine()` **suspends indefinitely until EVERY input flow has emitted at least one value**.
- **Rule**: Every Tier 1 coordinator stream MUST emit immediately upon collection:
  - Back by `MutableStateFlow(initialValue)` for synchronous availability.
  - Or prepend `.onStart { emit(initialValue) }` for cold flow streams.

#### 4. Hot Flow Conversion Pipeline
- Convert the combined cold stream to a hot `StateFlow` via `.stateIn()`:
  ```kotlin
  val uiState: StateFlow<UiState> = combine(
      domainStateHolder.calculatedFlow,
      transientStateManager.transientFlow,
      scannerManager.scannerState,
      messageManager.messages,
      userSettingsManager.settingsFlow
  ) { domain, transient, scanner, messages, settings ->
      UiState.Loaded(
          domain = domain, 
          transient = transient, 
          scanner = scanner, 
          messages = messages,
          settings = settings
      ) as UiState
  }
  .catch { emit(UiState.Error(it.message ?: "Unknown error") as UiState) }
  .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = UiState.Loading
  )
  ```
  The `5_000`ms grace period survives configuration changes (rotations) while canceling upstream calculations 5 seconds after the app is backgrounded.

#### 5. STRICT "No Async in `init`" Rule
- **NEVER launch unmanaged coroutines (`viewModelScope.launch`) in the ViewModel `init` block.**
- If you need to react to a dynamic domain stream (e.g. `observeActiveProfile()`), chain it directly into the reactive flow:
  ```kotlin
  private val activeProfileFlow = useCases.observeActiveProfile()
      .onEach { profile -> if (profile != null) applyProfile(profile) }
  ```
  and include `activeProfileFlow` in the `combine` pipeline or coordinate it within a Tier 1 StateHolder.

---

### 5. Consumable Event Messages & Navigation
- **No Fire-and-Forget (Anti-Pattern Guardrail)**: Avoid `Channel` or `SharedFlow` for one-off ViewModel events (which drop events on rotation).
- **Consumable Message Queue (`UiMessageManager`)**: Model single-shot messages as consumable state properties (`userMessages: ImmutableList<UserMessage>`). The UI consumes the message in a `LaunchedEffect`, shows the Snackbar, and dispatches a clearing action (`onAction(MessageConsumed(id))`).
- **Navigation**:
  - **User-Initiated Navigation**: Handle entirely in the UI layer (Compose lambdas) without passing through the ViewModel.
  - **Business-Logic Navigation**: Update a declarative state property (e.g., `isLoggedIn = true` or `saveSuccess = true`). The Compose UI observes the state and executes navigation.

---

### 6. Dependency Injection & Explicit Constructors (Koin Standard)
Declare `SavedStateHandle` as a required constructor parameter without default arguments:
```kotlin
class MyViewModel(
    private val useCases: MyUseCases,
    private val savedStateHandle: SavedStateHandle
) : ViewModel()
```
- In **Koin**: `viewModelOf(::MyViewModel)` automatically binds constructor parameters and injects the framework `SavedStateHandle` at runtime.
- In **Compose**: Inject via `val viewModel: MyViewModel = koinViewModel()`.
- In **Unit Tests**: Pass explicit test handles: `MyViewModel(mockUseCases, SavedStateHandle())`.

---

### 7. Compose UI Decoupling (`*Route` vs `*Screen`)
- **`*Route` (Stateful Container)**: Injects ViewModel, collects `UiState` via `collectAsStateWithLifecycle()`, manages snackbars via `LaunchedEffect`, and delegates rendering.
- **`*Screen` (Stateless UI)**: Accepts raw state models and event lambdas (`onAction: (UiAction) -> Unit`). Contains zero ViewModel dependencies, enabling instant Android Studio `@Preview` rendering.

---

## Production Reference Patterns

For full code implementations of the above patterns (Multi-Stream Repositories, Interactive Forms with Kotlin 2.4 `field =`, and 2-Tier Orchestrators), refer to the cookbook:
📖 [cookbook_viewmodel.md](./references/cookbook_viewmodel.md)

---

## Mandatory ViewModel Guardrails Checklist

| # | Guardrail | Enforcement Rule |
| :- | :--- | :--- |
| 1 | **No LiveData** | Rely exclusively on `StateFlow` and `SharedFlow`. |
| 2 | **Kotlin 2.4 `field =`** | Use `val prop: StateFlow<T> field = MutableStateFlow<T>(...)` instead of `_prop` backing properties. |
| 3 | **Type Parameter Typing** | Always specify explicit generic types for backing fields with collections: `MutableStateFlow<ImmutableList<T>>(persistentListOf())`. |
| 4 | **No Async in `init`** | Use `.onStart { ... }` or chain streams via `.onEach { ... }` inside `combine`. Never `viewModelScope.launch` in `init`. |
| 5 | **Process Death Survival** | Persist form drafts, query strings, and dialog IDs via `var state by savedStateHandle.saved { ... }`. |
| 6 | **Immutable Collections** | All list properties in UI state MUST be `ImmutableList<T>` to maintain Compose Strong Skipping compiler stability. |
| 7 | **<=5 Flows per `combine`** | Combine <=5 flows as a readability/ergonomics heuristic. If >5 correlated flows exist, expose a transactionally consistent repository snapshot or a versioned reducer state instead. |
| 8 | **WhileSubscribed(5_000)** | Always use `SharingStarted.WhileSubscribed(5_000)` on `.stateIn()` to stop cold streams 5s after backgrounding. |
| 9 | **ViewModel Purity** | Zero `android.*` framework references (no `Context`, `View`, `Bitmap`, `Uri`, or Compose `mutableStateOf` in ViewModel). |
| 10 | **Explicit DI Constructors** | Declare `savedStateHandle: SavedStateHandle` as a strict, non-default constructor parameter. |









``n
## File: .agents\skills\mvi-architecture\SKILL.md

`markdown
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
```



## REFERENCES
- [ adr-001-rationale-mvi.md ](./references/adr-001-rationale-mvi.md)
- [ adr-002-rationale.md ](./references/adr-002-rationale.md)


``n
## File: .agents\skills\data-layer\SKILL.md

`markdown
---
name: data-layer
description: >-
  Use when implementing, debugging, or modifying persistence tiers, Room DB, or Proto DataStore.
---

# Data Layer

```yaml
metadata:
  modules: [":core:data", ":core:domain", ":core:model"]
  package: "com.eli.ballisticspec.core.data"
  scope: "DATA | DOMAIN"
  primary_adr: "ADR-003"

```

## TIER 2 PLATFORM INHERITANCE
This project relies on standard Modern Android Development patterns. When scaffolding data layer features (Room, Ktor, DataStore), you MUST also refer to the global Tier 2 platform definitions:
- **`android-architecture`**
- **`android-data-layer`**

## HARD CONSTRAINTS
```yaml
DO:
  - "Strictly use Room DB and Proto DataStore as the exclusive Single Sources of Truth (SSOT). In-memory caching must be a reactive, read-only Flow projection of the database, not an independent SSOT."
  - "Never use ActiveSessionRepository or any singleton as an in-memory SSOT. All active session state must be persisted directly to disk or handled strictly within UI-scoped StateHolders."
  - "Reset the active calibration state only when calling ResetActiveCalibrationUseCase or completing SaveTargetSessionUseCase."
  - "Execute `& .\\scripts\\agent\\query_db.ps1 -Query \"...\"` to query SQLite databases without corrupting binary headers."
NEVER:
  - "Prematurely write unfinalized sessions to disk during active range sessions."
  - "Couple domain use cases or ViewModels to Room, Proto DataStore, or Android framework APIs."
  - "Use `adb exec-out ... > temp.db` to pull SQLite files, as it pipes standard output as text and corrupts binary headers."
```

## MODULE REGISTRY
```yaml
modules:
  - id: ":app"
    description: "Application Host & DI Root. Depends on all :feature:*:impl and :core:* modules."
  - id: ":core:model"
    description: "Pure Kotlin immutable data models."
  - id: ":core:domain"
    description: "Business logic, physics solvers, repository interfaces, and use cases."
  - id: ":core:data"
    description: "Persistence implementations, Room DAOs, DataStore serializers."
```






## REFERENCES
- [ adr-003-rationale.md ](./references/adr-003-rationale.md)


``n
## File: .agents\skills\ui-navigation\SKILL.md

`markdown
---
name: ui-navigation
description: >-
  Use when implementing, debugging, or modifying the AppNavigationDrawer, deep
  links, predictive back gesture handling, or Jetpack Navigation 3 transitions.
---

# UI Navigation

```yaml
metadata:
  modules: [":app", ":core:designsystem", ":core:navigation"]
  package: "com.eli.ballisticspec.ui.navigation"
  scope: "UI"
  primary_adr: "ADR-007"

```

## TIER 2 PLATFORM INHERITANCE
This project relies on standard Modern Android Development patterns. When working with UI routing and navigation, you MUST also refer to the global Tier 2 platform definitions:
- **`android-architecture`**
- **`navigation-3`** (Built-in global Antigravity skill for Jetpack Navigation 3)

## HARD CONSTRAINTS
```yaml
DO:
  - "Orchestrate navigation via androidx.navigation3 (NavDisplay, entryProvider, rememberNavBackStack) inside AppScreenNavigation.kt."
  - "Implement NavKey and annotate with @Serializable for all navigation keys inside AppDestinations."
  - "Expose top-level destinations and screen routes via :feature:<name>:api modules."
  - "Resolve external deep links (app://ballistics, app://target) before Composable composition via AppDestinations.fromIntent(intent)."
  - "Use centralized motion specs from BallisticMotion for screen transitions (e.g. slideForward/slideBack, slideUpOverlay)."
```

## VIEW HIERARCHY
### Navigation Drawer (`AppNavigationDrawer`)
Modal drawer accessible from TopBar menu button or edge swipe on root destinations.

| Machine Identifier / Resource Key | Semantic Context (`contentDescription` / Text) | Action / Navigation Target |
| :--- | :--- | :--- |
| `active_profile_card` | `Active Profile: {ProfileName}` | Navigates to `Favorites` |
| `menu_target_analysis` | `Target Analysis` | Navigates to `TargetAnalysis` |
| `ballistic_table_title` | `Ballistic Trajectory Table` | Navigates to `BallisticTable` |
| `menu_sniper_mode` | `Sniper Mode` (literal label) | Navigates to `SniperMode` |
| `favorites_title` | `Favorites` | Navigates to `Favorites` |
| `menu_shot_timer` | `Shot Timer` | Navigates to `ShotTimer` |
| `menu_hit_factor` | `Hit Factor Scoring` | Navigates to `HitFactor` |
| `toggle_group_row_cd` | `Toggle shot group bar` | Toggles group tab bar visibility |
| `toggle_grid_cd` | `Toggle target grid overlay` | Toggles canvas grid lines |
| `menu_add_target_photo` | `Add target picture` | Expands nested photo options |
| `scan_target_mlkit` | `Scan Target (Google ML Kit)` | Launches ML Kit Document Scanner |
| `take_photo_camera` | `Camera` | Launches device camera capture |
| `pick_photo_gallery` | `Gallery` | Launches system photo picker |
| `remove_target_photo` | `Remove Photo` | Clears current target image |
| `reset_calibration` | `Reset Scale Calibration` | Resets calibration pin state |
| `settings_title` | `Settings` | Navigates to `Settings` |




## REFERENCES
- [ adr-007-rationale.md ](./references/adr-007-rationale.md)


``n
## File: .agents\skills\ballistic-table\SKILL.md

`markdown
---
name: ballistic-table
description: >-
  Use when implementing, debugging, or modifying the Ballistic Trajectory Table,
  exterior ballistics simulation engine, distance drop table, ammo presets,
  or unit toggles.
---

# Ballistic Table

```yaml
metadata:
  modules: [":feature:ballistics:api", ":feature:ballistics:impl"]
  package: "com.eli.ballisticspec.feature.ballistics"
  scope: "UI | DOMAIN"
  primary_adr: "ADR-006"

```

## TIER 2 PLATFORM INHERITANCE
This project relies on standard Modern Android Development patterns. When scaffolding new features, you MUST also refer to the global Tier 2 platform definitions:
- **`android-architecture`**
- **`android-viewmodel-state-manager`** (Mandatory for implementing the reactive UI State, 5-flow combine limits, and SavedStateHandle lifecycle tied to this feature's ViewModel)

## HARD CONSTRAINTS
```yaml
DO:
  - "Integrate standard G1/G7 projectile drag equations using Runge-Kutta 4 (RK4) integration with explicit retardation tables and strict error tolerance."
  - "Execute all internal simulation math in standard SI units before formatting for presentation."
  - "Solve initial barrel launch angle to intersect optical Line of Sight at zero distance."
  - "Execute trajectory calculations exclusively on an injected CoroutineDispatcher token to guarantee hermetic testability."
  - "Dynamically assemble effective calculation parameters according to strict precedence rules (Overrides > Active Profile > Calibration > Presets)."
  - "Preserve meters per second directly; convert feet per second via UnitConverterUtil.fpsToMps based on calibration.velocityUnit."
  - "Define strict failure behaviors for zero-solve conditions (e.g., target beyond max projectile range or invalid velocity). Never silently fallback to presets if a firing solution is impossible."
NEVER:
  - "Execute trajectory integration on the UI main thread or hardcode Dispatchers.Default."
  - "Calculate scope turret zero adjustments without converting linear drop at range to angular scope clicks."
```

## STATE SHAPE
```yaml
states:
  STATE_BALLISTIC_TABLE:
    transitions:
      - trigger: "tap(back) | back_press"
        target: "popBackStack()"
      - trigger: "tap(btn_column)"
        target: "MODAL_COLUMNS_BOTTOM_SHEET"
      - trigger: "tap(add_distance)"
        target: "DIALOG_ADD_CUSTOM_DISTANCE"
```

## VIEW HIERARCHY
### Header & Actions (`BallisticTableHeader`)
| Machine Identifier / Resource Key | Semantic Context | Action / Behavior |
| :--- | :--- | :--- |
| `back` | `Back` | Pops backstack to previous screen |
| `share_table` | `Share Table` | Generates formatted trajectory image/text share intent |

### Setup Card (`BallisticTableSetupCard`)
| Machine Identifier / Resource Key | Semantic Context | Input Mechanism / Backing Field | Format / Constraints | Error String Res |
| :--- | :--- | :--- | :--- | :--- |
| `unit_system` | `Unit System` | Segmented toggle (`state.params.unitSystem`) | `Imperial (yd, in, fps)` vs `Metric (m, cm, m/s)` | N/A |
| `zero_distance` | `Zero Distance` | Wheel/Dropdown picker (`state.params.zeroDistance`) | 10 to 3000 (yd or m) | `err_invalid_zero_distance_yards` / `err_invalid_zero_distance_meters` |
| `ammo_preset` | `Ammunition Preset` | Dropdown selector (`state.params.ammoPreset`) | 10+ standard trajectory presets | N/A |
| `riser_height` | `Scope Riser Height` | Dropdown selector (`state.params.riserHeightMeters`) | Mount height offset presets | N/A |
| `advanced_parameters` | `Advanced Parameters` | Collapsible section toggle | Velocity & G1 BC overrides | N/A |
| `muzzle_velocity` | `Muzzle Velocity` | `BaseTextField` (`state.params.muzzleVelocityMps`) | `Locale.US`, 0 decimals | `err_invalid_velocity_mps` |
| `ballistic_coefficient` | `Ballistic Coefficient` | `BallisticSpecTextField` (`state.params.ballisticCoefficientG1`) | `Locale.US`, 3 decimals | `err_invalid_bc` |

### Custom Distance Controls (`BallisticCustomDistanceSection`)
| Machine Identifier / Resource Key | Semantic Context | Action / Behavior |
| :--- | :--- | :--- |
| `add_distance` | `Range` | Opens custom distance input dialog |
| `btn_column` | `Column` | Opens Add/Remove Columns bottom sheet |
| `cd_remove_custom_distance` | `Remove Custom Distance` | Deletes user-added range row |

### Data Grid Columns (`BallisticDataGrid`)
| Column Identifier | Header Label | Unit Options (Tap to Toggle) |
| :--- | :--- | :--- |
| `col_distance` | `RANGE` | `yd` / `m` |
| `col_elevation` | `DROP` | `in` / `cm` / `MOA` / `MIL` |
| `col_scope` | `SCOPE` | `1/4 MOA Clicks` / `0.1 MIL Clicks` |
| `col_velocity` | `VELOCITY` | `fps` / `m/s` |
| `col_energy` | `ENERGY` | `ft-lbs` / `Joules` |
| `col_time` | `TIME` | `ms` |

## VALIDATION SCHEMAS
```yaml
ballistic_table:
  muzzle_velocity_mps:
    type: "float"
    required: true
    min: 30.0
    max: 1524.0
    unit: "m/s"
    error_message_res: "err_invalid_velocity_mps"
  muzzle_velocity_fps:
    type: "float"
    required: true
    min: 100.0
    max: 5000.0
    unit: "fps"
    error_message_res: "err_invalid_velocity_fps"
  ballistic_coefficient_g1:
    type: "float"
    required: true
    min: 0.001
    max: 1.500
    unit: "G1"
    error_message_res: "err_invalid_bc"
```

## PHYSICS & MATH
```yaml
equations:
  - id: "G1_G7_Drag"
    formula: "a_drag = -(k_drag / BC) * ||v|| * v, a_gravity = [0, -g]. Must use explicit G1 or G7 retardation tables."
  - id: "Bore_Angle"
    formula: "Solve theta_bore such that y=0 at x=zeroDistanceMeters"
  - id: "Sight_Height"
    formula: "h_sight = h_platform_base + h_riser_mount"
  - id: "Angular_Deviation"
    formula: "alpha = arctan(y/x)"
```

## PRECEDENCE ARCHITECTURE
```yaml
flow:
  - id: "ResolveBallisticTrajectoryParamsUseCase"
    precedence:
      1: "Manual User Overrides (ProfileOverride)"
      2: "Active Shooting Profile (ShootingProfile?)"
      3: "Target Analysis Calibration (TargetCalibration)"
      4: "Ammunition Trajectory Preset Defaults (AmmoTrajectoryPreset.default())"
```






## REFERENCES
- [ adr-006-rationale.md ](./references/adr-006-rationale.md)


``n
## File: .agents\skills\design-system\SKILL.md

`markdown
---
name: design-system
description: >-
  Use when implementing, debugging, or modifying Material 3 components, atomic
  design tokens, BaseTextField (Move BaseTextField and bidirectional ballistic numerical behavior to :core:ui or :feature:ballistics), Canvas math, or numerical formatting.
---

# Design System

```yaml
metadata:
  modules: [":core:designsystem", ":core:ui", ":core:common"]
  package: "com.eli.ballisticspec.core.designsystem"
  scope: "UI"
  related_adr: "ADR-001"
```

## TIER 2 PLATFORM INHERITANCE
This project relies on standard Modern Android Development patterns. When scaffolding new features, you MUST also refer to the global Tier 2 platform definitions:
- **`android-architecture`**
- **`android-viewmodel-state-manager`** (Mandatory for implementing the reactive UI State, 5-flow combine limits, and SavedStateHandle lifecycle tied to this feature's ViewModel)

## HARD CONSTRAINTS
```yaml
DO:
  - "Use androidx.compose.foundation.text.input.TextFieldState for all text input components to eliminate async composition cursor jump bugs."
  - "Pass TextFieldState down to UI components rather than hoisting primitive Strings for complex editable forms."
NEVER:
  - "Use legacy String-based value/onValueChange pairs with remember(key) synchronization workarounds for formatting-heavy numerical inputs."
```

## COMPONENTS
```yaml
components:
  - id: "BaseTextField (Move BaseTextField and bidirectional ballistic numerical behavior to :core:ui or :feature:ballistics)"
    description: "Bidirectional Compose State Synchronization for numerical inputs."
  - id: "BallisticSpecDialog"
    description: "Shared dialog component."
```






## REFERENCES
- [ adr-001-rationale-textfield.md ](./references/adr-001-rationale-textfield.md)


``n
## File: .agents\skills\favorites-profiles\SKILL.md

`markdown
---
name: favorites-profiles
description: >-
  Use when implementing, debugging, or modifying the Favorites / Profiles screen,
  saved firearm/ammunition configurations, active profile state, or active session
  lifecycle.
---

# Favorites & Profiles

```yaml
metadata:
  modules: [":feature:favorites:api", ":feature:favorites:impl"]
  package: "com.eli.ballisticspec.feature.favorites"
  scope: "UI | DATA"
```

## TIER 2 PLATFORM INHERITANCE
This project relies on standard Modern Android Development patterns. When scaffolding new features, you MUST also refer to the global Tier 2 platform definitions:
- **`android-architecture`**
- **`android-viewmodel-state-manager`** (Mandatory for implementing the reactive UI State, 5-flow combine limits, and SavedStateHandle lifecycle tied to this feature's ViewModel)

## HARD CONSTRAINTS
```yaml
DO:
  - "Favorites uniqueness needs a normalized, case/collation-aware database unique index, not merely UI validation. Commits to Room DB MUST dispatch a use case. Require unique profile names and enforce required-field validation before saving."
  - "Prompt user with a discard-unsaved-changes dialog when navigating away with dirty state."
  - "Apply selected profile to active session when a profile card is tapped."
NEVER:
  - "Navigate back without prompting if there are unsaved changes in the profile form."
```

## STATE SHAPE
```yaml
states:
  STATE_FAVORITES:
    transitions:
      - trigger: "tap(back) | back_press"
        target: "popBackStack()"
      - trigger: "tap(add_profile_title)"
        target: "STATE_ADD_PROFILE"
      - trigger: "tap(edit_profile_title)"
        target: "STATE_EDIT_PROFILE"
      - trigger: "tap(delete_profile_title)"
        target: "DIALOG_DELETE_CONFIRMATION"
      - trigger: "tap(profile_card)"
        target: "popBackStack()"
        effect: "Applies selected profile to active session"

  STATE_ADD_PROFILE:
    transitions:
      - trigger: "tap(btn_save_profile)"
        target: "popBackStack()"
        condition: "validation.passed == true"
      - trigger: "tap(back) | back_press"
        target: "popBackStack()"
        condition: "has_unsaved_changes == false"
      - trigger: "tap(back) | back_press"
        target: "DIALOG_DISCARD_CHANGES"
        condition: "has_unsaved_changes == true"

  STATE_EDIT_PROFILE:
    transitions:
      - trigger: "tap(btn_save_changes)"
        target: "popBackStack()"
        condition: "validation.passed == true"
      - trigger: "tap(back) | back_press"
        target: "popBackStack()"
        condition: "has_unsaved_changes == false"
      - trigger: "tap(back) | back_press"
        target: "DIALOG_DISCARD_CHANGES"
        condition: "has_unsaved_changes == true"
```

## VIEW HIERARCHY
### Screen: Favorites / Profiles (`FavoritesRoute`)
| Machine Identifier / Resource Key | Semantic Context | Action / Navigation Target |
| :--- | :--- | :--- |
| `back` | `Back` | Pops backstack |
| `add_profile_title` | `Add Profile` (FAB) | Navigates to `AddProfile(profileId = null)` |
| `profile_card_{id}` | `{Profile Name}` | Tapping card applies profile to active session |
| `active_profile_badge` | `Active Profile` | Semantic indicator of currently selected profile |
| `edit_profile_title` | `Edit Profile` | Navigates to `AddProfile(profileId = id)` |
| `delete_profile_title` | `Delete Profile?` | Opens deletion confirmation dialog |
| `delete` (in Dialog) | `Delete` | Permanently deletes profile record |
| `cancel` (in Dialog) | `Cancel` | Dismisses deletion dialog |

### Screen: Add / Edit Profile (`AddProfileScreen`)
| Machine Identifier / Resource Key | Semantic Context | Input Type / Constraints |
| :--- | :--- | :--- |
| `profile_name_label` | `Profile / Rifle Name` | Text field (Mandatory, unique) |
| `attach_photo_desc` | `Add Picture` / `Change` | Launches photo picker for profile thumbnail |
| `firearm_platform_label` | `Firearm Platform` | Dropdown picker (Gun types) |
| `label_caliber` | `Caliber` | Dropdown picker |
| `label_turret_clicks` | `Turret Increment` | Dropdown picker (1/4 MOA, 0.1 MIL) |
| `riser_mount_label` | `Riser Mount Height` | Dropdown picker |
| `label_target_distance` | `Target Distance` | Numeric picker / text |
| `optic_zero_distance` | `Optic Zero Distance` | Numeric picker / text |
| `quick_ammo_preset_label` | `Quick Ammo Preset` | Preset selector (Autofills Grain, BC, Velocity) |
| `label_bullet_grain` | `Bullet Weight` | Numeric field (1 - 1000 gr) |
| `ballistic_coefficient` | `Ballistic Coefficient` | Decimal field (0.001 - 1.500 G1) |
| `muzzle_velocity` | `Muzzle Velocity` | Numeric field (FPS / m/s) |
| `label_notes` | `Notes` | Multi-line text field (Max 300 chars) |
| `btn_save_profile` / `btn_save_changes` | `Save Profile` / `Save Changes` | Validates and commits profile to Room DB |
| `discard_changes_title` | `Discard Unsaved Changes?` | Dialog on back press with unsaved changes |

## VALIDATION SCHEMAS
```yaml
profile:
  profile_name:
    type: "string"
    required: true
    min_length: 1
    max_length: 50
    unique: true
  bullet_grain:
    type: "float"
    min: 1.0
    max: 1000.0
    unit: "gr"
  ballistic_coefficient_g1:
    type: "float"
    min: 0.001
    max: 1.500
  muzzle_velocity_fps:
    type: "float"
    min: 100.0
    max: 5000.0
  muzzle_velocity_mps:
    type: "float"
    min: 30.0
    max: 1524.0
  zero_distance_yards:
    type: "int"
    min: 1
    max: 3000
  zero_distance_meters:
    type: "int"
    min: 1
    max: 2743
  notes:
    type: "string"
    max_length: 300
```







``n
## File: .agents\skills\hit-factor\SKILL.md

`markdown
---
name: hit-factor
description: >-
  Use when implementing, debugging, or modifying Hit Factor Scoring, practical shooting
  scoring logic (IPSC/USPSA), tactical break-even analysis, or stage calculations.
---

# Hit Factor

```yaml
metadata:
  modules: [":feature:hitfactor:api", ":feature:hitfactor:impl"]
  package: "com.eli.ballisticspec.feature.hitfactor"
  scope: "UI | DOMAIN"
  primary_adr: "ADR-009"

```

## TIER 2 PLATFORM INHERITANCE
This project relies on standard Modern Android Development patterns. When scaffolding new features, you MUST also refer to the global Tier 2 platform definitions:
- **`android-architecture`**
- **`android-viewmodel-state-manager`** (Mandatory for implementing the reactive UI State, 5-flow combine limits, and SavedStateHandle lifecycle tied to this feature's ViewModel)

## HARD CONSTRAINTS
```yaml
DO:
  - "Evaluate points and penalties strictly according to standard rulebooks (e.g. IPSC/USPSA 2024 Handgun Rules) (Minor vs Major power factor)."
  - "Ensure Raw Points floor is non-negative: max(0, Gross Points - Penalties)."
  - "Safely output Hit Factor = 0.0 if Stage Time <= 0.001s to prevent division by zero."
  - "Provide Tactical Break-Even Insights for C-to-A Aim Delay Window and Miss Make-Up Shot Break-Even Window. Validate HF > 0 to prevent divide-by-zero errors in these calculations."
  - "Ensure hit counts strictly respect target/round-limit stage constraints (e.g. required hits per target limits) where applicable."
  - "Decouple Hit Factor calculations from the UI into :core:model and :core:domain."
  - "Pass a session ID when launching from Shot Timer and load the data via a UseCase to strictly adhere to ID-only navigation."
NEVER:
  - "Allow negative raw points to be returned from HitFactorScore logic."
  - "Perform raw hit calculations directly in the UI layer."
```

## STATE SHAPE
```yaml
states:
  STATE_HIT_FACTOR:
    transitions:
      - trigger: "tap(back) | back_press"
        target: "popBackStack()"
```

## VIEW HIERARCHY
### Screen: Hit Factor Scoring (`HitFactorRoute`)
| Machine Identifier / Resource Key | Semantic Context | Action / Behavior |
| :--- | :--- | :--- |
| `back` | `Back` | Pops backstack |
| `share` | `Share` | Opens Android share intent with formatted score report |
| `hf_power_factor_minor` | `Minor (5/3/1)` | Selects Minor power factor scoring |
| `hf_power_factor_major` | `Major (5/4/2)` | Selects Major power factor scoring |
| `hf_btn_inc_alpha` | `Add Alpha hit` | Increments A count (+5 pts) |
| `hf_btn_dec_alpha` | `Remove Alpha hit` | Decrements A count |
| `hf_btn_inc_charlie` | `Add Charlie hit` | Increments C count (+3 / +4 pts) |
| `hf_btn_dec_charlie` | `Remove Charlie hit` | Decrements C count |
| `hf_btn_inc_delta` | `Add Delta hit` | Increments D count (+1 / +2 pts) |
| `hf_btn_dec_delta` | `Remove Delta hit` | Decrements D count |
| `hf_btn_inc_miss` | `Add Miss penalty` | Increments Miss penalty (-10 pts) |
| `hf_btn_dec_miss` | `Remove Miss penalty` | Decrements Miss penalty |
| `hf_btn_inc_noshoot` | `Add No-Shoot penalty` | Increments No-Shoot penalty (-10 pts) |
| `hf_btn_dec_noshoot` | `Remove No-Shoot penalty` | Decrements No-Shoot penalty |
| `hf_btn_inc_procedural` | `Add Procedural penalty` | Increments Procedural penalty (-10 pts) |
| `hf_btn_dec_procedural` | `Remove Procedural penalty` | Decrements Procedural penalty |
| `hf_btn_reset` | `Reset Hits` | Clears all hits and penalties to 0 |

## VALIDATION SCHEMAS
```yaml
hit_factor:
  stage_time_seconds:
    type: "float"
    required: true
    min: 0.01
    max: 999.99
    unit: "s"
  hit_counts:
    type: "int"
    min: 0
    fields: ["alphas", "charlies", "deltas", "misses", "no_shoots", "procedurals"]
```

## PHYSICS & MATH
```yaml
equations:
  - id: "Hit_Factor"
    formula: "HF = Stage Time <= 0.001 ? 0.0 : max(0, Gross Points - Penalties) / Stage Time"
  - id: "Gross_Points"
    formula: "5 * N_A + P_C(PF) * N_C + P_D(PF) * N_D"
  - id: "Penalties"
    formula: "10 * (N_miss + N_no_shoot + N_procedural)"
  - id: "C_to_A_Aim_Delay"
    formula: "Delta t = (Points_A - Points_C) / HF"
  - id: "MakeUp_Shot_BreakEven"
    formula: "Delta t = 15.0 / HF"
```










## REFERENCES
- [ adr-009-rationale.md ](./references/adr-009-rationale.md)
- [ original-feature-plan.md ](./references/original-feature-plan.md)


``n
## File: .agents\skills\settings-prefs\SKILL.md

`markdown
---
name: settings-prefs
description: >-
  Use when implementing, debugging, or modifying the Settings screen, global unit
  system preferences (Imperial vs Metric), single source of truth (SSOT) unit
  synchronization, or user appearance/language settings.
---

# Settings & Preferences

```yaml
metadata:
  modules: [":feature:settings:api", ":feature:settings:impl"]
  package: "com.eli.ballisticspec.feature.settings"
  scope: "UI | DOMAIN | DATA"
  primary_adr: "ADR-004"

```

## TIER 2 PLATFORM INHERITANCE
This project relies on standard Modern Android Development patterns. When scaffolding new features, you MUST also refer to the global Tier 2 platform definitions:
- **`android-architecture`**
- **`android-viewmodel-state-manager`** (Mandatory for implementing the reactive UI State, 5-flow combine limits, and SavedStateHandle lifecycle tied to this feature's ViewModel)

## HARD CONSTRAINTS
```yaml
DO:
  - "Define explicit unit precedence: effectiveUnits = transient override > granular preference > system default. Route all global unit mutations exclusively through UpdateUnitPreferencesUseCase."
  - "Strictly persist user preferences into Proto DataStore as the sole SSOT. Eliminate triple-writes to in-memory caches."
  - "Propagate exact UnitPreferences reactively via Flow emissions instead of imperative dual-writes."
  - "Keep Ballistics Table unit overrides strictly transient (BallisticTransientState)."
  - "Enforce strict SI Unit Normalization (Meters, Radians, m/s) at the persistence (Room) and core physics domain boundaries. Convert to Imperial/Metric strictly at the UI layer."
NEVER:
  - "Update unit state in isolation within a ViewModel or Repository without routing through UpdateUnitPreferencesUseCase."
  - "Create two-way side effects between unit dimensions (e.g. mutating distanceUnit must not touch scaleUnit)."
  - "Call UpdateUnitPreferencesUseCase from BallisticTableViewModel."
```

## STATE SHAPE
```yaml
states:
  STATE_SETTINGS:
    transitions:
      - trigger: "tap(back) | back_press"
        target: "popBackStack()"
      - trigger: "tap(language_label)"
        target: "MODAL_LANGUAGE_PICKER_SHEET"
      - trigger: "tap(customize_top_bar_label)"
        target: "DIALOG_CUSTOMIZE_TOP_BAR"
      - trigger: "tap(btn_reset_defaults)"
        target: "DIALOG_RESET_DEFAULTS"
```

## VIEW HIERARCHY
### Screen: Settings (`SettingsRoute`)
| Category / Component | Machine Identifier / Resource Key | Semantic Context | Options / Behaviors |
| :--- | :--- | :--- | :--- |
| **Appearance** | `theme_mode_label` | `Theme Mode` | `System`, `Light`, `Dark` |
| **Language** | `language_label` | `Language` | Opens `LanguagePickerBottomSheet` (en, es, etc.) |
| **Units** | `unit_system_global_label` | `Global Unit System` | `Imperial (yd, in, MOA)` vs `Metric (m, cm, MIL)` |
| **Granular Overrides** | `scale_unit_override_label` | `Target Scale Unit` | `Inches (in)` vs `Centimeters (cm)` |
| | `distance_unit_override_label` | `Target Range Unit` | `Yards (yd)` vs `Meters (m)` |
| | `turret_unit_override_label` | `Scope Click Unit` | `1/4 MOA` vs `0.1 MIL` |
| | `velocity_unit_override_label` | `Velocity / Speed Unit` | `Feet/sec (fps)` vs `Meters/sec (m/s)` |
| | `hide_inline_metric_buttons_label` | `Hide Main Screen Metric Buttons` | Switch toggle (Cleaner UI) |
| **Top Bar Customization** | `customize_top_bar_label` | `Customize Top Bar Shortcuts` | Opens `CustomizeTopBarDialog` (Reorder / Select top 3) |
| **Canvas Visual Style** | `calibration_dot_style_title` | `Calibration Dot Style` | Dot shape picker |
| | `calibration_dot_color_title` | `Calibration Dot Color` | Primary color palette picker |
| | `aim_dot_style_title` | `Aim Point Style (POA)` | Dot shape picker |
| | `aim_dot_color_title` | `Aim Point Color` | Primary color palette picker |
| | `shot_dot_style_title` | `Shot Impact Style` | Dot shape picker |
| | `shot_dot_color_title` | `Shot Impact Color` | Primary color palette picker |
| | `moa_dot_style_title` | `MOA Center Style (MPI)` | Dot shape picker |
| | `moa_dot_color_title` | `MOA Center Color` | Primary color palette picker |
| | `show_impact_numbers_label` | `Dot Text & Number Labels` | Switch toggle |
| | `haptic_feedback_label` | `Haptic Vibration Touch Feedback`| Switch toggle |
| | `auto_magnifier_label` | `Auto-Magnifier Loupe on Drag` | Switch toggle |
| **System & Data** | `btn_reset_defaults` | `Reset All Settings to Defaults` | Triggers confirmation dialog to wipe preferences |







## REFERENCES
- [ adr-004-rationale.md ](./references/adr-004-rationale.md)
- [ unit-system-full-spec.md ](./references/unit-system-full-spec.md)


``n
## File: .agents\skills\shot-timer\SKILL.md

`markdown
---
name: shot-timer
description: >-
  Use when implementing, debugging, or modifying the Shot Timer, acoustic gunshot detection,
  split timing, drill analytics, or stage history.
---

# Shot Timer

```yaml
metadata:
  modules: [":feature:shottimer:api", ":feature:shottimer:impl"]
  package: "com.eli.ballisticspec.feature.shottimer"
  scope: "UI | DOMAIN | DSP"
  primary_adr: "ADR-008"

```

## TIER 2 PLATFORM INHERITANCE
This project relies on standard Modern Android Development patterns. When scaffolding new features, you MUST also refer to the global Tier 2 platform definitions:
- **`android-architecture`**
- **`android-viewmodel-state-manager`** (Mandatory for implementing the reactive UI State, 5-flow combine limits, and SavedStateHandle lifecycle tied to this feature's ViewModel)

## HARD CONSTRAINTS
```yaml
DO:
  - "Abstract AudioRecord behind a strict Service Provider Interface (SPI) to prevent Android framework bleed into the core domain."
  - "Execute AudioRecord on a dedicated high-priority worker thread (Process.THREAD_PRIORITY_URGENT_AUDIO)."
  - "Use 32-bit Float PCM Mono (AudioFormat.ENCODING_PCM_FLOAT) for audio format to eliminate integer wrap-around clipping distortion. Fallback to 16-bit PCM if unsupported."
  - "Dynamically query AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE and PROPERTY_OUTPUT_FRAMES_PER_BUFFER to keep the stream on the HAL Fast Path."
  - "Apply AudioRecord.setPreferredMicrophoneDirection() conditionally (API 29+ only) as a best-effort hint, not a guarantee."
  - "Implement addOnRoutingChangedListener (API 24+) to handle peripheral (Bluetooth / wired headset) connect/disconnect transitions."
  - "Evaluate the discrete first derivative (rise-time gradient) across consecutive samples for Live Fire detection."
  - "Map detection sample index to hardware frame position for sub-sample hardware timestamp synchronization."
  - "Engage a refractory lockout window (80-120 ms) upon shot detection and apply adaptive dynamic exponential decay masking."
  - "Declare ShotTimerService with android:foregroundServiceType='microphone' and initiate exclusively via direct user interaction while in the foreground."
  - "Hold active PowerManager.PARTIAL_WAKE_LOCK during recording to prevent CPU sleep, but guarantee its release in a finally block."
  - "Always manage AudioManager audio focus and explicitly abandon focus when recording stops to release OS resources."
NEVER:
  - "Rely on standard amplitude thresholding for gunshot detection."
  - "Apply hardware AGC, Acoustic Echo Cancellation (AEC), or Noise Suppression (NS)."
  - "Initiate ShotTimerService from the background."
```

## STATE SHAPE
```yaml
states:
  STATE_SHOT_TIMER:
    transitions:
      - trigger: "tap(back) | back_press"
        target: "popBackStack()"
      - trigger: "tap(history_button)"
        target: "STATE_SHOT_TIMER_HISTORY"

  STATE_SHOT_TIMER_HISTORY:
    transitions:
      - trigger: "tap(back) | back_press"
        target: "STATE_SHOT_TIMER"
```

## VIEW HIERARCHY
### Screen: Shot Timer (`ShotTimerRoute`)
| Machine Identifier / Resource Key | Semantic Context | Action / Behavior |
| :--- | :--- | :--- |
| `back` | `Back` | Pops backstack |
| `history_button` | `Drill History` | Navigates to `ShotTimerHistory` |
| `start_button` | `START` | Initiates countdown delay and arms acoustic detection |
| `stop_button` | `STOP DRILL` | Halts active drill and stops audio capture |
| `reset_button` | `Reset` | Clears active splits and resets to Idle |
| `share_button` | `Share` | Opens Android share intent with formatted drill report |
| `save_button` | `Save` | Opens `SaveSessionDialog` |
| `drill_preset_chip` | `Drill: {Preset}` | Opens `DrillPresetsDialog` |
| `mode_chip` | `Live Fire` / `Dry Fire` | Opens `OperatingModeDialog` |
| `delay_chip` | `Delay: {Mode}` | Opens `DelayModeDialog` |
| `env_chip` | `Env: {Environment}` | Opens `RangeEnvDialog` |
| `sensitivity_chip` | `Sens: {Threshold}` | Opens `SensitivityDialog` with Live VU meter |
| `lockout_chip` | `Lockout: {ms}` | Opens `LockoutDialog` |
| `par_chip` | `Par: {Time}` | Opens `ParTimeDialog` |

### Screen: Shot Timer History (`ShotTimerHistoryRoute`)
| Machine Identifier / Resource Key | Semantic Context | Action / Behavior |
| :--- | :--- | :--- |
| `back` | `Back` | Pops backstack to Shot Timer |
| `session_card_{id}` | `{Drill Name}` | Expands detailed shot splits |
| `delete_session` | `Delete Session` | Opens confirmation dialog and deletes session record |

## VALIDATION SCHEMAS
```yaml
shot_timer:
  sensitivity:
    type: "float"
    min: 0.20
    max: 0.99
    default: 0.80
  lockout_ms:
    type: "int"
    allowed_values: [50, 80, 100, 120, 150, 200]
    unit: "ms"
    default: 100
  par_time_seconds:
    type: "float"
    min: 0.1
    max: 99.9
    unit: "s"
```

## PHYSICS & MATH
```yaml
equations:
  - id: "Gradient_Attack"
    formula: "Delta[i] = |x[i]| - |x[i-1]|"
  - id: "TKEO"
    formula: "Psi[x[n]] = x^2[n] - x[n+1] * x[n-1]"
  - id: "Dynamic_Decay"
    formula: "Threshold[k] = Threshold[k-1] * 0.995"
```






## REFERENCES
- [ adr-008-rationale.md ](./references/adr-008-rationale.md)


``n
## File: .agents\skills\sniper-mode\SKILL.md

`markdown
---
name: sniper-mode
description: >-
  Use when implementing, debugging, or modifying the Sniper Mode tactical HUD,
  3DOF ballistic solver, vector reticle rendering, environmental sensors, WEZ Monte
  Carlo simulation, or trajectory truing.
---

# Sniper Mode

```yaml
metadata:
  modules: [":feature:sniper:api", ":feature:sniper:impl"]
  package: "com.eli.ballisticspec.feature.sniper"
  scope: "UI | DOMAIN"
  primary_adr: "ADR-010"

```

## TIER 2 PLATFORM INHERITANCE
This project relies on standard Modern Android Development patterns. When scaffolding new features, you MUST also refer to the global Tier 2 platform definitions:
- **`android-architecture`**
- **`android-viewmodel-state-manager`** (Mandatory for implementing the reactive UI State, 5-flow combine limits, and SavedStateHandle lifecycle tied to this feature's ViewModel)

## HARD CONSTRAINTS
```yaml
DO:
  - "Implement 3-degree-of-freedom point-mass numerical integration using piecewise linear interpolation. Enforce strict G1-vs-G7 selection based on the active profile."
  - "Calculate ambient moist air density using dry air pressure and saturation water vapor pressure."
  - "Dynamically compensate muzzle velocity for propellant temperature coefficients."
  - "Correct for rifle cant error, translating axial tilt into coupled elevation drop and lateral windage deflection."
  - "Identify transonic state (Supersonic, Transonic, Subsonic) and issue UI warnings when velocity enters the destabilization corridor (Mach 0.9 - 1.2)."
  - "Execute Weapon Employment Zone (WEZ) Monte Carlo with N=1000 iterations to evaluate hit probability."
  - "Offload intensive 3DOF and Monte Carlo calculations strictly to an injected CoroutineDispatcher token. Never hardcode Dispatchers.Default."
  - "Model uncertainty with defined Normal distributions (mean=0, stdDev=0.1 MIL for wind/15 fps for velocity), bounds/correlation, simulation runs minimum 100 samples up to 1000, converging early only if delta < 0.1%, and confidence-interval interpretation. Set explicit convergence criteria for Monte Carlo. Require deterministic pseudorandom seeds for all Monte Carlo weapon employment zone (WEZ) simulations to ensure testability."
NEVER:
  - "Run Monte Carlo simulations or 3DOF numerical integration on the main UI thread."
  - "Assume standard atmosphere without accounting for station pressure, temperature, and relative humidity."
```

## STATE SHAPE
```yaml
states:
  STATE_SNIPER_HUD:
    transitions:
      - trigger: "tap(back) | back_press"
        target: "popBackStack()"
      - trigger: "tap(open_sensors)"
        target: "SHEET_ATMOSPHERIC_SENSORS"
      - trigger: "tap(tactical_tools)"
        target: "SHEET_TACTICAL_TOOLS"
      - trigger: "tap(engagement_range_card)"
        target: "SHEET_RANGE_INPUT"

  SHEET_ATMOSPHERIC_SENSORS:
    transitions:
      - trigger: "tap(scrim) | back_press"
        target: "STATE_SNIPER_HUD"

  SHEET_TACTICAL_TOOLS:
    transitions:
      - trigger: "tap(scrim) | back_press"
        target: "STATE_SNIPER_HUD"
      - trigger: "tap(open_wez)"
        target: "SHEET_WEZ_SIMULATION"
      - trigger: "tap(open_milling)"
        target: "DIALOG_TARGET_MILLING"
      - trigger: "tap(open_truing)"
        target: "DIALOG_TRAJECTORY_TRUING"
      - trigger: "tap(open_mirage)"
        target: "DIALOG_MIRAGE_GUIDE"
      - trigger: "tap(open_reticle_picker)"
        target: "DIALOG_RETICLE_CHOOSER"

  SHEET_WEZ_SIMULATION:
    transitions:
      - trigger: "tap(scrim) | back_press"
        target: "STATE_SNIPER_HUD"
```

## VIEW HIERARCHY
### Top App Bar (`SniperHudTopAppBar`)
| Machine Identifier / Resource Key | Semantic Context | Action / Behavior |
| :--- | :--- | :--- |
| `menu_navigation` | `Navigation Menu` / `Back` | Opens Navigation Drawer or pops backstack |
| `toggle_night_vision` | `Toggle Night Vision Mode` | Toggles red-monochrome night vision palette |
| `open_sensors` | `Sensors & Weather` | Opens AtmosphericSensorSheet |
| `tactical_tools` | `Tactical Mission Tools` | Opens TacticalToolsBottomSheet |

### Sticky Tactical Header (`StickyTacticalHudHeader`)
| Machine Identifier / Resource Key | Semantic Context | Action / Behavior |
| :--- | :--- | :--- |
| `stage_timer_toggle` | `Start Stage Timer` / `Pause Stage Timer` | Starts or pauses PRS match countdown timer |
| `stage_timer_reset` | `Reset Stage Timer` | Resets stage countdown timer to default (90s) |
| `stage_target_chip_{id}` | `{Target Name}` | Switches active stage target card |

### Tactical HUD Controls & Dials
| Component / Identifier | Semantic Context | Action / Behavior |
| :--- | :--- | :--- |
| `mode_scope_reticle` | `Scope Reticle` | Switches main view to vector reticle canvas |
| `mode_range_card` | `Range Card` | Switches main view to multi-target range card |
| `engagement_range_card` | `Engagement Distance` | Slider and micro-steppers. Tap opens `RangeInputBottomSheet` |
| `wind_rose_dial` | `Wind Direction & Velocity` | Touch dial for wind direction and speed slider |
| `turret_elevation_readout` | `Elevation Correction` | Scope adjustment in MIL/MOA and turret clicks |
| `turret_windage_readout` | `Windage Correction` | Scope adjustment in MIL/MOA and turret clicks |
| `reticle_canvas_view` | `Scope Reticle Canvas` | Interactive vector reticle with dynamic POA holdover dot and cant indicator |

## VALIDATION SCHEMAS
```yaml
sniper_hud:
  target_range_meters:
    type: "float"
    min: 10.0
    max: 3000.0
    unit: "m"
  target_range_yards:
    type: "float"
    min: 10.0
    max: 3280.0
    unit: "yd"
  wind_speed:
    type: "float"
    min: 0.0
    max: 20.0
    unit: "m/s"
  wind_angle_degrees:
    type: "int"
    min: 0
    max: 359
    unit: "deg"
```

## PHYSICS & MATH
```yaml
equations:
  - id: "Aerodynamic_Drag"
    formula: "a_d = -0.5 * rho * ((v^2 * pi * d^2) / (4 * m)) * (Cd / i_d)"
  - id: "Moist_Air_Density"
    formula: "rho = (Pd * Md + Pv * Mv) / (R * Tk)"
  - id: "Powder_Temp_Sensitivity"
    formula: "V(T) = V_zero + alpha_T * (T_ambient - T_zero)"
  - id: "Cant_Correction"
    formula: "Delta Elev = Elev_true * (1 - cos(theta_cant)), Delta Wind = Elev_true * sin(theta_cant)"
  - id: "Target_Milling"
    formula: "Distance = (Target Dimension * 10) / Milled Angle (MIL)"
```











## REFERENCES
- [ adr-010-rationale.md ](./references/adr-010-rationale.md)


``n
## File: .agents\skills\target-analysis\SKILL.md

`markdown
---
name: target-analysis
description: >-
  Use when implementing, debugging, or modifying the Target Analysis
  screen, canvas calibration, shot marking, perspective crop, or group
  dispersion statistics.
---

# Target Analysis

```yaml
metadata:
  modules: [":feature:target:api", ":feature:target:impl"]
  package: "com.eli.ballisticspec.feature.target"
  scope: "UI | DOMAIN"
  primary_adr: "ADR-005"

```

## TIER 2 PLATFORM INHERITANCE
This project relies on standard Modern Android Development patterns. When scaffolding new features, you MUST also refer to the global Tier 2 platform definitions:
- **`android-architecture`**
- **`android-viewmodel-state-manager`** (Mandatory for implementing the reactive UI State, 5-flow combine limits, and SavedStateHandle lifecycle tied to this feature's ViewModel)

## HARD CONSTRAINTS
```yaml
DO:
  - "Store all domain coordinates (pure Kotlin `data class Point(val x: Float, val y: Float)`, calibrationPoint1, calibrationPoint2, aimPoint, TargetImpact.x/y) strictly in Normalized Image Coordinate Space ranging from (0.0, 0.0) to (1.0, 1.0)."
  - "Separate Transform Gestures (pan, pinch-zoom) from Action Gestures (tap-to-place, drag-to-reposition)."
  - "Hold Transform Gestures entirely locally within the Compose UI layer. They MUST completely bypass the ViewModel onAction MVI loop to maintain 60fps."
  - "Evaluate canvas bounds, zoom scale, and active analysis mode dynamically via lambda suppliers to prevent stale closure bugs."
  - "Use canvas-space Euclidean distance with a touch slop radius for Euclidean Hit-Testing."
  - "Crop transition must check isConvex && isOrdered && area > minArea && !matrix.isSingular() in the transition guard. Saving target session to Room DB must route through a use case. Hardware stateholders (ScannerManager) must be pure Kotlin and use an injected scanner/crop port with Android/ML Kit implementations outside the pure module. Validate strictly convex polygon via vector cross-products of all 4 consecutive edges before executing homography crop."
NEVER:
  - "Store touch coordinates in raw device pixels or Compose Dp."
  - "Allow perspective document scanning with non-convex quadrilaterals."
  - "Use Android framework classes (like android.graphics.PointF or RectF) inside the domain or core data models."
  - "Assume raw canvas coordinates match image coordinates without explicitly applying EXIF rotation, scale, crop, and homography normalization matrices."
  - "Calculate convex hulls without minimum-area constraints, ordered vertices, and singular-matrix thresholds."
```

## STATE SHAPE
```yaml
states:
  STATE_TARGET_ANALYSIS:
    transitions:
      - trigger: "tap(target_topbar.ballistic_table_title) | drawer.ballistic_table_title"
        target: "STATE_BALLISTIC_TABLE"
      - trigger: "tap(active_profile_card) | drawer.favorites_title"
        target: "STATE_FAVORITES"
      - trigger: "drawer.settings_title"
        target: "STATE_SETTINGS"
      - trigger: "tap(cd_target_manual_crop)"
        target: "STATE_CROP_OVERLAY"
      - trigger: "tap(scan_target_mlkit)"
        target: "EXTERNAL_MLKIT_SCANNER"

  STATE_CROP_OVERLAY:
    transitions:
      - trigger: "tap(cd_target_approve_scan)"
        target: "STATE_TARGET_ANALYSIS"
        condition: "quadrilateral.isConvex && isOrdered && area > minArea && !matrix.isSingular() == true"
      - trigger: "tap(cd_target_discard_scan) | back_press"
        target: "STATE_TARGET_ANALYSIS"
```

## VIEW HIERARCHY
### Top App Bar (`TargetAnalysisTopBar`)
| Machine Identifier / Resource Key | Semantic Context | Action / Behavior |
| :--- | :--- | :--- |
| `menu_navigation` | `Navigation` | Opens Navigation Drawer |
| `more_options` | `More Options` | Opens TopBar overflow dropdown menu |
| `target_photo_cd` | `Target photo options` | Shortcut 1 (default): Opens Photo selection sheet |
| `ballistic_table_title` | `Ballistic Trajectory Table` | Shortcut 2 (default): Navigates to Ballistic Table |
| `toggle_grid_cd` | `Toggle target grid overlay` | Shortcut 3 (default): Toggles grid display |
| `save_target_session` | `Save Target Session` | Saves analysis record to Room DB |

### Mode Segmented Row (`BallisticAnalysisModeSegmentedRow`)
| Machine Identifier / Resource Key | Semantic Context | Action / State Change |
| :--- | :--- | :--- |
| `mode_calibrate` | `1. Calibrate` | Enters Scale Calibration mode |
| `mode_aim_point` | `2. Aim Point` | Enters Point of Aim (POA) mode |
| `mode_mark_shots` | `3. Mark Shots` | Enters Bullet Hole Marking mode |

### Multi-Group Tab Bar (`MultiGroupTabBar`)
| Machine Identifier / Resource Key | Semantic Context | Action / Behavior |
| :--- | :--- | :--- |
| `group_tab_{groupId}` | `Group {Name}` | Switches active shot group |
| `cd_target_add_group` | `Add Group` | Creates and activates a new shot group |

### Canvas Action Sidebar (`TargetCanvasActionSidebar`)
| Machine Identifier / Resource Key | Semantic Context | Action / Behavior |
| :--- | :--- | :--- |
| `cd_target_undo_back` | `Undo / Back` | Reverts last placed impact or calibration point |
| `cd_target_zoom_in` | `Zoom In` | Increases canvas zoom magnification |
| `cd_target_zoom_out` | `Zoom Out` | Decreases canvas zoom magnification |
| `cd_target_rotate_90` | `Rotate Photo 90Ã‚Â°` |  Rotates target image 90 degrees clockwise |
| `cd_target_manual_crop` | `Manual Crop & Perspective` | Toggles perspective distortion quadrilateral editor |
| `cd_target_reset_zoom` | `Reset Zoom` | Resets zoom factor and pans back to center |
| `cd_target_toggle_info` | `Toggle Bottom Info View` | Toggles Group Statistics floating card visibility |

### Scanner Perspective Controls (`TargetCanvasScannerControls`)
| Machine Identifier / Resource Key | Semantic Context | Action / Preconditions |
| :--- | :--- | :--- |
| `cd_target_discard_scan` | `Discard Scan` | Cancels crop and restores previous image |
| `cd_target_approve_scan` | `Approve Scan & Crop` | Executes homography crop (Requires strictly convex quadrilateral) |

### Group Statistics Card (`TargetGroupStatsCard`)
Floating overlay displaying calculated dispersion metrics: Extreme Spread, Mean Radius, Center of Impact (MPI) vs POA, Scope Turret Adjustment Clicks.

## VALIDATION SCHEMAS
```yaml
calibration:
  reference_length:
    type: "float"
    min: 0.01
    max: 500.0
  points_required: 2
```

## FORBIDDEN PATTERNS
```yaml
traps:
  - id: "TRAP_007"
    trigger: "Non-Convex Quadrilateral Perspective Crop"
    symptom: "Approving perspective crop with crossing/concave handles causes matrix inversion singularity or distorted images."
    remedy: "Validate that quadrilateral.isConvex && isOrdered && area > minArea && !matrix.isSingular() == true before executing homography transformation."
```










## REFERENCES
- [ adr-005-rationale.md ](./references/adr-005-rationale.md)


``n
