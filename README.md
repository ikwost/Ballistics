# BallisticSpec

The [OKF documentation bundle](docs/index.md) starts at `docs/`. Its
[project profile](docs/okf-profile.md) explains the initial scope and
offline validation commands. Feature skills remain the operative contracts
until a later feature knowledge migration.

[![Kotlin](https://img.shields.io/badge/Kotlin-2.0+-7F52FF.svg?style=flat&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4.svg?style=flat&logo=android&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Navigation3](https://img.shields.io/badge/AndroidX-Navigation%203-3DDC84.svg?style=flat&logo=android&logoColor=white)](https://developer.android.com/guide/navigation)

**BallisticSpec** is an offline-first Android application engineered for precision shooting analysis, multi-group bullet impact dispersion measurement, and G1 exterior ballistics trajectory simulation.

Designed specifically for field use on shooting ranges without cellular or internet access, BallisticSpec combines Google ML Kit perspective document scanning, sub-pixel canvas calibration, Point of Aim (POA) vs Mean Point of Impact (MPI) zeroing calculations, and scope turret click adjustments in MOA and MIL.

---


## Setup, limitations and developer workflows

ML Kit document scanning downloads components through Google Play services on first
use. Prepare scanning online before a range visit; camera/gallery/manual crop are
separate workflows. See [Google scanner setup](https://developers.google.com/ml-kit/vision/doc-scanner/android).

Read [implemented contracts and open requirements](docs/architecture/implementation-status.md)
for session recovery, unit synchronization, storage units, numerical limitations and
permission behavior. A feature description does not imply a benchmarked accuracy claim.

See [agent workflows](docs/agent-workflows.md) for host-specific commands and required
tools. IDE/AGP compatibility is listed in [Android Studio releases](https://developer.android.com/studio/releases).
This checkout has no LICENSE file; the previous unverified license badge was removed.

## Key Features

### 1. Target Photo Analysis & Homography Scanning
* **Document Perspective Scanning**: Powered by Google ML Kit and custom homography quadrilateral correction to automatically rectify skewed or angled target photos.
* **Normalized Canvas Coordinates**: Coordinate mapping strictly bounded in $[0.0, 1.0]$ image space, reducing device-pixel coupling; crop/display coordinates require explicit transforms.
* **Auto-Magnifier Loupe**: Real-time magnified lens preview offset above the touch finger during precision dot placement and drag adjustments.

### 2. Shot Grouping & Zeroing Calculations
* **Scale Calibration**: Dual-pin visual calibration against real-world reference lengths (inches or centimeters).
* **Multi-Group Impact Marking**: Color-coded grouping supporting multiple shot strings per target.
* **Dispersion Metrics**: Real-time Extreme Spread (in, mm, MOA), Mean Radius, Radial Standard Deviation, and Center of Impact (MPI) offset.
* **Scope Turret Correction**: Exact turret click adjustments ($1/4\text{ MOA}$, $1/2\text{ MOA}$, or $0.1\text{ MIL}$) with directional guidance ($\text{UP}/\text{DOWN}/\text{LEFT}/\text{RIGHT}$).

### 3. G1 Exterior Ballistics Trajectory Table
* **Aerodynamic Drag Solver**: Float state with Euler-style integration and a fixed G1-scaled drag coefficient. RK4/G1-G7 tables and percentage accuracy guarantees are not implemented for this table.
* **Optical Sight Height Physics**: Accounts for baseline gun platform offsets (AR-15, Handgun, Bolt-Action) and optic riser mounts (Lower 1/3, 1.93", Unity FAST).
* **Transient Table Overrides**: On-the-fly distance and unit changes isolated from global user preferences.

### 4. Acoustic Shot Timer & Bimodal DSP Engine
* **Live Fire Detection**: A dedicated acoustic detector processes sharp transients; noise rejection depends on the device and environment.
* **Dry Fire Practice**: A separate detector path supports quieter mechanical events; verify sensitivity in the intended environment.
* **Echo Handling**: Lockout and threshold behavior reduce repeat detections; they do not guarantee rejection of every reflection or neighboring shot.
* **Device Audio Capture**: Float PCM with a 16-bit fallback and hardware/timestamp hints where supported. Device availability and measured timing accuracy require separate verification.
* **Screen-Off Range Operation**: Android 14/15/16 Foreground Service (`FOREGROUND_SERVICE_TYPE_MICROPHONE`), `START_STICKY`, and `PARTIAL_WAKE_LOCK` for continuous pocket and belt usage.

### 5. Practical Shooting Hit Factor Scoring
* **Practical Scoring Calculator**: Calculates gross score minus penalties divided by stage elapsed time to calculate Hit Factor ($HF = \text{Points} / \text{Time}$).
* **Major vs Minor Power Factor**: Dynamic point valuation across Alpha ($5/5$), Charlie ($4/3$), Delta ($2/1$), and Miss/No-Shoot/Procedural penalties ($-10$).
* **Tactical Break-Even Analytics**: Calculations estimating split-time tradeoffs required to justify make-up shots on misses or extra aim time for Alpha vs Charlie hits.

### 6. Sniper Mode Tactical HUD & Vector Reticle
* **3DOF Ballistics**: A 3-degree-of-freedom point-mass solver incorporating station pressure, pressure/temperature-based air density (humidity effects are not implemented), powder temperature sensitivity, rifle cant tilt correction, and transonic boundary determination ($0.9 \le \text{Mach} < 1.2$).
* **Interactive Reticle Canvas**: Hardware-accelerated vector reticle rendering (MIL / MOA stadia lines, Christmas tree wind hold dots, dynamic Point of Aim holdover indicator).
* **Weapon Employment Zone (WEZ) Simulation**: Monte Carlo stochastic simulation ($N=1000$ iterations) perturbing muzzle velocity, wind, range estimation, and rifle dispersion to compute an estimated hit probability percentage against target silhouettes.
* **Trajectory Truing & Target Milling**: Empirical muzzle velocity / BC calibration at transonic distance, and stadiametric range calculation from subtended reticle MIL measurements.

### 7. Profiles & Preferences
* **Firearm & Ammo Profiles**: Save custom rifles, calibers, bullet weights (grains), ballistic coefficients (G1), and muzzle velocities.
* **Granular Unit Orthogonality**: Independent 4-dimensional unit controls (`scaleUnit`, `distanceUnit`, `turretIncrement`, `velocityUnit`) with sequential cross-repository synchronization (see implementation status).

---

## Architecture & Design Patterns

BallisticSpec is built according to Modern Android Development (MAD) recommendations and Now in Android principles:

* **Model-View-Intent (MVI) & Unidirectional Data Flow (UDF)**: ViewModels expose a single `uiState: StateFlow<UiState>` and dispatch user actions via a single `onAction(action: UiAction)` entry point.
* **Mandatory Domain Layer**: Business logic and math algorithms live exclusively in isolated, single-responsibility Use Cases in `:core:domain`.
* **Two-Tier Persistence Architecture**:
  1. **User Preferences**: typed JSON DataStore (`OfflineFirstUserSettingsRepository`).
  2. **Relational Records**: Room SQLite DB (`DefaultTargetRepository`).
  * **Jetpack Navigation 3**: Type-safe `@Serializable` destination routes and backstack scenes with predictive back support.

---

## Multi-Module Project Structure

```
                                    ┌──────────────┐
                                    │     :app     │
                                    └──────┬───────┘
                                           │
         ┌───────────────┬─────────────────┼─────────────────┬───────────────┐
         ▼               ▼                 ▼                 ▼               ▼
┌─────────────────┐┌─────────────────┐┌─────────────────┐┌─────────────────┐┌─────────────────┐
│ :feature:target ││:feature:ballistics││:feature:favorites││:feature:settings││:feature:shottimer│
│  :api / :impl   ││  :api / :impl   ││  :api / :impl   ││  :api / :impl   ││  :api / :impl   │
└────────┬────────┘└────────┬────────┘└────────┬────────┘└────────┬────────┘└────────┬────────┘
         │                  │                  │                  │                  │
         │                  ▼                  ▼                  │                  │
         │         ┌─────────────────┐┌─────────────────┐         │                  │
         │         │:feature:hitfactor││ :feature:sniper │         │                  │
         │         │  :api / :impl   ││  :api / :impl   │         │                  │
         │         └────────┬────────┘└────────┬────────┘         │                  │
         │                  │                  │                  │                  │
         └──────────────────┴─────────┬────────┴──────────────────┴──────────────────┘
                                      ▼
                    ┌───────────────────────────────────┐
                    │            :core Layer            │
                    │ :model, :domain, :data, :ui,      │
                    │ :designsystem, :common, :navigation│
                    └───────────────────────────────────┘
```

| Module | Responsibility |
| :--- | :--- |
| **`:app`** | Application orchestrator, top-level Koin DI assembly (`AppModule.kt`), and `MainActivity`. |
| **`:core:model`** | Pure Kotlin data models, enums (`UnitPreferences`, `ShootingProfile`), and domain errors (`Result`, `DataError`). Zero Android dependencies. |
| **`:core:common`** | Common coroutine dispatchers, math functions, extensions, and string resources. |
| **`:core:domain`** | Pure business rules, 3DOF trajectory math, grouping geometry, and repository contracts. |
| **`:core:data`** | Room DB implementation (`target_analysis_database` v9), typed JSON DataStore, and repository implementations. |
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
**Primary Agent Entry Point:** [AGENTS.md](AGENTS.md) (Machine-readable operational manual).
**Skill Scaffolding Template:** [SKILL_TEMPLATE.md](.agents/skills/SKILL_TEMPLATE.md) (Template for creating new skills).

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
- [Data Layer & Multi-Module](.agents/skills/data-layer/SKILL.md): Dependency boundaries, persistence tiers, Room DB v9, and typed JSON DataStore.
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
* **Persistence**: Jetpack typed JSON DataStore
* **Computer Vision**: Google ML Kit Document Scanner
* **Concurrency**: Kotlin Coroutines & `StateFlow`
* **Testing**: JUnit 4, Turbine, MockK, Robolectric, Kotlin Coroutines Test

---

## Building & Running

### Prerequisites
* Android Studio Quail 4 (2026.1.4) or a newer release compatible with AGP 9.4.0
* JDK 21
* Android SDK API 37 (compile/target SDK 37; Min SDK 26)

### Gradle Commands
```bash
# Run all unit and invariant contract tests
pwsh -NoProfile -File ./scripts/agent/run_test.ps1 -Class AllLanguagesStringParityTest -q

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
