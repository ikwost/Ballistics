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

