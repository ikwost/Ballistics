# BallisticSpec - Comprehensive System & Architecture Audit Dossier

> **Single-File Consolidated Architecture & Specification Audit Document**
> 
> - **Application**: `BallisticSpec` (`com.eli.ballisticspec`)
> - **Generated At**: 2026-09-09 14:02:13 +03:00
> - **Git Revision**: `unknown`
> - **Total Included Documents**: 25 authoritative files
> - **Target Platform**: Android (SDK 35), Jetpack Compose, Material 3, Navigation 3, Room v9, Proto DataStore, Koin DI

---

## Master Table of Contents

### Part I: Executive Overview & Architectural System Foundations

- [README.md - Project Overview & Tech Stack](#part-1-1) (`README.md`)
- [llms.txt - System Registry & Architecture Invariants](#part-1-2) (`llms.txt`)
### Part II: Architecture Decision Records (ADRs)

- [docs/architecture/README.md - Master ADR Index & Governance](#part-2-0) (`docs/architecture/README.md`)
- [ADR-001: MVI Architecture & Unidirectional Data Flow](#part-2-1) (`docs/architecture/ADR-001-mvi-architecture.md`)
- [ADR-002: Multi-Module Architecture & Inward-Only Boundaries](#part-2-2) (`docs/architecture/ADR-002-multi-module.md`)
- [ADR-003: Offline-First Data Layer (Room DB v9 + Proto DataStore)](#part-2-3) (`docs/architecture/ADR-003-data-layer.md`)
- [ADR-004: Unit System Preferences SSOT (Atomic Triad)](#part-2-4) (`docs/architecture/ADR-004-unit-system-ssot.md`)
- [ADR-005: Target Canvas Normalized Coordinate Space](#part-2-5) (`docs/architecture/ADR-005-target-canvas-coordinates.md`)
- [ADR-006: 3DOF Numerical Ballistics Simulation Engine](#part-2-6) (`docs/architecture/ADR-006-ballistics-engine.md`)
- [ADR-007: Jetpack Navigation3 & NavKey Architecture](#part-2-7) (`docs/architecture/ADR-007-navigation3-architecture.md`)
- [ADR-008: Acoustic Shot Timer DSP Pipeline](#part-2-8) (`docs/architecture/ADR-008-shot-timer-dsp.md`)
- [ADR-009: Hit Factor Practical Shooting Scoring](#part-2-9) (`docs/architecture/ADR-009-hit-factor.md`)
- [ADR-010: Sniper Mode HUD, WEZ & Trajectory Truing](#part-2-10) (`docs/architecture/ADR-010-sniper-mode.md`)
### Part III: Subsystem Domain & Technical Specifications

- [Target Analysis & Photo Calibration Specification](#part-3-1) (`.agents/skills/target-analysis/SKILL.md`)
- [Ballistic Trajectory Table Specification](#part-3-2) (`.agents/skills/ballistic-table/SKILL.md`)
- [Shot Timer & Acoustic DSP Specification](#part-3-3) (`.agents/skills/shot-timer/SKILL.md`)
- [Hit Factor Practical Scoring Specification](#part-3-4) (`.agents/skills/hit-factor/SKILL.md`)
- [Sniper Mode Tactical HUD & WEZ Monte Carlo Specification](#part-3-5) (`.agents/skills/sniper-mode/SKILL.md`)
- [Favorites & Firearms Profiles Specification](#part-3-6) (`.agents/skills/favorites-profiles/SKILL.md`)
- [Settings & Preferences Specification](#part-3-7) (`.agents/skills/settings-prefs/SKILL.md`)
- [UI Navigation & Deep Link Specification](#part-3-8) (`.agents/skills/ui-navigation/SKILL.md`)
- [Design System, Tokens & Canvas UI Specification](#part-3-9) (`.agents/skills/design-system/SKILL.md`)
- [Data Layer & Persistence Architecture Specification](#part-3-10) (`.agents/skills/data-layer/SKILL.md`)
- [MVI Architecture & Use Case Flow Specification](#part-3-11) (`.agents/skills/mvi-architecture/SKILL.md`)
### Part IV: Operational Manual, Testing & Trap Invariants

- [AGENTS.md - Machine-Readable Operational Manual & Trap Registry](#part-4-1) (`AGENTS.md`)

---

# Part I: Executive Overview & Architectural System Foundations

<a id="part-1-1"></a>
## Section 1: README.md - Project Overview & Tech Stack

> **Source Path**: `README.md`  
> **File Size**: 15.9 KB | **Last Modified**: 2026-09-08 23:36:01

---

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
* **Three-Tier Persistence Architecture**:
  1. **User Preferences**: Proto DataStore (`OfflineFirstUserSettingsRepository`).
  2. **Relational Records**: Room SQLite DB (`DefaultTargetRepository`).
  3. **In-Memory Active Session**: `DefaultActiveSessionRepository` for seamless navigation continuity without premature disk writes.
* **Jetpack Navigation 3**: Type-safe `@Serializable` destination routes and backstack scenes with predictive back support.

---

## Multi-Module Project Structure

```
                                    â”Œâ”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”
                                    â”‚     :app     â”‚
                                    â””â”€â”€â”€â”€â”€â”€â”¬â”€â”€â”€â”€â”€â”€â”€â”˜
                                           â”‚
         â”Œâ”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”¬â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”¼â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”¬â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”
         â–¼               â–¼                 â–¼                 â–¼               â–¼
â”Œâ”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”â”Œâ”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”â”Œâ”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”â”Œâ”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”â”Œâ”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”
â”‚ :feature:target â”‚â”‚:feature:ballisticsâ”‚â”‚:feature:favoritesâ”‚â”‚:feature:settingsâ”‚â”‚:feature:shottimerâ”‚
â”‚  :api / :impl   â”‚â”‚  :api / :impl   â”‚â”‚  :api / :impl   â”‚â”‚  :api / :impl   â”‚â”‚  :api / :impl   â”‚
â””â”€â”€â”€â”€â”€â”€â”€â”€â”¬â”€â”€â”€â”€â”€â”€â”€â”€â”˜â””â”€â”€â”€â”€â”€â”€â”€â”€â”¬â”€â”€â”€â”€â”€â”€â”€â”€â”˜â””â”€â”€â”€â”€â”€â”€â”€â”€â”¬â”€â”€â”€â”€â”€â”€â”€â”€â”˜â””â”€â”€â”€â”€â”€â”€â”€â”€â”¬â”€â”€â”€â”€â”€â”€â”€â”€â”˜â””â”€â”€â”€â”€â”€â”€â”€â”€â”¬â”€â”€â”€â”€â”€â”€â”€â”€â”˜
         â”‚                  â”‚                  â”‚                  â”‚                  â”‚
         â”‚                  â–¼                  â–¼                  â”‚                  â”‚
         â”‚         â”Œâ”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”â”Œâ”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”         â”‚                  â”‚
         â”‚         â”‚:feature:hitfactorâ”‚â”‚ :feature:sniper â”‚         â”‚                  â”‚
         â”‚         â”‚  :api / :impl   â”‚â”‚  :api / :impl   â”‚         â”‚                  â”‚
         â”‚         â””â”€â”€â”€â”€â”€â”€â”€â”€â”¬â”€â”€â”€â”€â”€â”€â”€â”€â”˜â””â”€â”€â”€â”€â”€â”€â”€â”€â”¬â”€â”€â”€â”€â”€â”€â”€â”€â”˜         â”‚                  â”‚
         â”‚                  â”‚                  â”‚                  â”‚                  â”‚
         â””â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”´â”€â”€â”€â”€â”€â”€â”€â”€â”€â”¬â”€â”€â”€â”€â”€â”€â”€â”€â”´â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”´â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”˜
                                      â–¼
                    â”Œâ”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”
                    â”‚            :core Layer            â”‚
                    â”‚ :model, :domain, :data, :ui,      â”‚
                    â”‚ :designsystem, :common, :navigationâ”‚
                    â””â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”˜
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
- [Data Layer & Multi-Module](.agents/skills/data-layer/SKILL.md): Dependency boundaries, persistence tiers, Room DB v9, Proto DataStore, and ActiveSessionRepository.
- [MVI Architecture](.agents/skills/mvi-architecture/SKILL.md): Invariants for MVI state encapsulation, UDF, single onAction entry points, and domain use case orchestration.

---

## Machine-Readable Operational Manuals

For autonomous AI agents, automated testing harnesses, and CI/CD pipelines:
* [**`AGENTS.md`**](AGENTS.md): Machine-readable harness containing ADB execution recipes, view hierarchy semantic IDs, canvas touch coordinate formulas, validation schemas, and the Window Transition Graph (WTG).
* [**`llms.txt`**](llms.txt): LLM index file describing system invariants, API boundaries, and architecture entry points.

---

## ðŸ› ï¸ Tech Stack & Dependencies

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

---

<a id="part-1-2"></a>
## Section 2: llms.txt - System Registry & Architecture Invariants

> **Source Path**: `llms.txt`  
> **File Size**: 5.41 KB | **Last Modified**: 2026-09-09 13:28:05

---

# BallisticSpec

> BallisticSpec is an offline-first Android application designed for precision target analysis, shot group dispersion measurement, practical shooting scoring, real-time acoustic shot timing, and tactical 3DOF exterior ballistics simulation with HUD reticle visualization. Built with Jetpack Compose, Material 3, Navigation3, Room DB v9, Proto DataStore, and strict MVI architecture with isolated domain use cases.

encoding: UTF-8
ai-crawl: allow
ai-summary: allowed
content-license: Apache-2.0
last-updated: 2026-09-07
system-invariants: Strict Model-View-Intent (MVI) with Unidirectional Data Flow (UDF); 2-tier StateFlow streams using Kotlin explicit backing fields (_uiState / uiState); bidirectional Compose state sync via DisposableEffect; Single Source of Truth (SSOT) unit preferences triad synchronized atomically via UpdateUnitPreferencesUseCase; zero cross-feature :impl coupling; complete offline shooting range independence (no mandatory network dependencies).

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
- [Data Layer & Multi-Module](.agents/skills/data-layer/SKILL.md): Dependency boundaries, persistence tiers, Room DB v9, Proto DataStore, and ActiveSessionRepository.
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
- [AGENTS.md Operational Manual](AGENTS.md): Machine-readable harness containing ADB execution recipes, view hierarchy semantic IDs, canvas touch coordinate formulas, validation schemas, Window Transition Graph (WTG), and anti-pattern trap registry.

## Project Build Configuration
- [Settings Gradle Configuration](settings.gradle.kts): Root project module hierarchy definition defining core and feature modules.
- [Version Catalog (libs.versions.toml)](gradle/libs.versions.toml): Centralized dependency catalog for Jetpack Compose, Navigation3, Room, Koin, ML Kit, and test harnesses.

## Optional & Attributions

---

# Part II: Architecture Decision Records (ADRs)

<a id="part-2-0"></a>
## Section 3: docs/architecture/README.md - Master ADR Index & Governance

> **Source Path**: `docs/architecture/README.md`  
> **File Size**: 0.7 KB | **Last Modified**: 2026-09-08 23:36:01

---

# Architecture Decision Records (ADR) Index

| ADR | Title |
| :--- | :--- |
| [ADR-001](ADR-001-mvi-architecture.md) | MVI Architecture & UDF |
| [ADR-002](ADR-002-multi-module.md) | Multi-Module Dependencies |
| [ADR-003](ADR-003-data-layer.md) | Data Layer & Sessions |
| [ADR-004](ADR-004-unit-system-ssot.md) | Unit System & SSOT |
| [ADR-005](ADR-005-target-canvas-coordinates.md) | Target Canvas |
| [ADR-006](ADR-006-ballistics-engine.md) | Ballistics Engine |
| [ADR-007](ADR-007-navigation3-architecture.md) | UI Navigation |
| [ADR-008](ADR-008-shot-timer-dsp.md) | Shot Timer DSP |
| [ADR-009](ADR-009-hit-factor.md) | Hit Factor Scoring |
| [ADR-010](ADR-010-sniper-mode.md) | Sniper Mode Physics |

---

<a id="part-2-1"></a>
## Section 4: ADR-001: MVI Architecture & Unidirectional Data Flow

> **Source Path**: `docs/architecture/ADR-001-mvi-architecture.md`  
> **File Size**: 0.45 KB | **Last Modified**: 2026-09-08 23:36:01

---

# ADR-001: MVI Architecture, Unidirectional Data Flow (UDF), and Mandatory Domain Layer

## Status
**ACCEPTED** (2026-08-25)

*Rationale and context for this decision have been moved to `.agents/skills/mvi-architecture/references/adr-001-rationale-mvi.md`.*
*Canonical constraints are now managed in `.agents/skills/mvi-architecture/SKILL.md`.*

---


## Consequences & Verification
**Verification:**
`& .\scripts\agent\run_test.ps1 -Class "MviArchitectureTest"`

---

<a id="part-2-2"></a>
## Section 5: ADR-002: Multi-Module Architecture & Inward-Only Boundaries

> **Source Path**: `docs/architecture/ADR-002-multi-module.md`  
> **File Size**: 0.43 KB | **Last Modified**: 2026-09-08 23:36:01

---

# ADR-002: Multi-Module Architecture and Dependency Boundaries

## Status
**ACCEPTED** (2026-08-25)

*Rationale and context for this decision have been moved to `.agents/skills/mvi-architecture/references/adr-002-rationale.md`.*
*Canonical constraints are now managed in `.agents/skills/mvi-architecture/SKILL.md`.*

---


## Consequences & Verification
**Verification:**
`& .\scripts\agent\run_test.ps1 -Class "ModuleBoundaryIntegrationTest"`

---

<a id="part-2-3"></a>
## Section 6: ADR-003: Offline-First Data Layer (Room DB v9 + Proto DataStore)

> **Source Path**: `docs/architecture/ADR-003-data-layer.md`  
> **File Size**: 0.5 KB | **Last Modified**: 2026-09-08 23:36:01

---

# ADR-003: Offline-First Data Layer, Persistence Tiers, and Active Session Lifecycle

## Status
**ACCEPTED** (2026-08-25)

*Rationale and context for this decision have been moved to `.agents/skills/data-layer/references/adr-003-rationale.md`.*
*Canonical constraints are now managed in `.agents/skills/data-layer/SKILL.md`.*

---


## Consequences & Verification
**Verification:**
`& .\scripts\agent\run_test.ps1 -Class "ActiveSessionRepositoryTest"`
`& .\scripts\agent\run_test.ps1 -Class "TargetRepositoryTest"`

---

<a id="part-2-4"></a>
## Section 7: ADR-004: Unit System Preferences SSOT (Atomic Triad)

> **Source Path**: `docs/architecture/ADR-004-unit-system-ssot.md`  
> **File Size**: 0.53 KB | **Last Modified**: 2026-09-08 23:36:01

---

# ADR-004: Unit System Normalization and Single Source of Truth (SSOT) Architecture

## Status
**ACCEPTED** (2026-08-25)

*Rationale and context for this decision have been moved to `.agents/skills/settings-prefs/references/adr-004-rationale.md`.*
*Canonical constraints are now managed in `.agents/skills/settings-prefs/SKILL.md`.*

---


## Consequences & Verification
**Verification:**
`& .\scripts\agent\run_test.ps1 -Class "UnitSystemInvariantsIntegrationTest"`
`& .\scripts\agent\run_test.ps1 -Class "UpdateUnitPreferencesUseCaseTest"`

---

<a id="part-2-5"></a>
## Section 8: ADR-005: Target Canvas Normalized Coordinate Space

> **Source Path**: `docs/architecture/ADR-005-target-canvas-coordinates.md`  
> **File Size**: 0.54 KB | **Last Modified**: 2026-09-08 23:36:01

---

# ADR-005: Target Canvas Normalized Coordinates, Gesture Transformation, and Perspective Homography Pipeline

## Status
**ACCEPTED** (2026-08-27)

*Rationale and context for this decision have been moved to `.agents/skills/target-analysis/references/adr-005-rationale.md`.*
*Canonical constraints are now managed in `.agents/skills/target-analysis/SKILL.md`.*

---


## Consequences & Verification
**Verification:**
`& .\scripts\agent\run_test.ps1 -Class "TargetImageCoordinateUtilTest"`
`& .\scripts\agent\run_test.ps1 -Class "TargetScannerQuadUtilTest"`

---

<a id="part-2-6"></a>
## Section 9: ADR-006: 3DOF Numerical Ballistics Simulation Engine

> **Source Path**: `docs/architecture/ADR-006-ballistics-engine.md`  
> **File Size**: 0.55 KB | **Last Modified**: 2026-09-08 23:36:01

---

# ADR-006: G1 Exterior Ballistics Simulation Engine and Optical Sight Height Geometry

## Status
**ACCEPTED** (2026-08-27)

*Rationale and context for this decision have been moved to `.agents/skills/ballistic-table/references/adr-006-rationale.md`.*
*Canonical constraints are now managed in `.agents/skills/ballistic-table/SKILL.md`.*

---


## Consequences & Verification
**Verification:**
`& .\scripts\agent\run_test.ps1 -Class "CalculateBallisticTrajectoryUseCaseTest"`
`& .\scripts\agent\run_test.ps1 -Class "ResolveBallisticTrajectoryParamsUseCaseTest"`

---

<a id="part-2-7"></a>
## Section 10: ADR-007: Jetpack Navigation3 & NavKey Architecture

> **Source Path**: `docs/architecture/ADR-007-navigation3-architecture.md`  
> **File Size**: 0.51 KB | **Last Modified**: 2026-09-08 23:36:01

---

# ADR-007: Jetpack Navigation 3 Type-Safe Scene Architecture and Deep Link Contracts

## Status
**ACCEPTED** (2026-08-27)

*Rationale and context for this decision have been moved to `.agents/skills/ui-navigation/references/adr-007-rationale.md`.*
*Canonical constraints are now managed in `.agents/skills/ui-navigation/SKILL.md`.*

---


## Consequences & Verification
**Verification:**
`& .\scripts\agent\run_test.ps1 -Class "AppScreenNavigationTest"`
`& .\scripts\agent\run_test.ps1 -Class "DeepLinkResolutionTest"`

---

<a id="part-2-8"></a>
## Section 11: ADR-008: Acoustic Shot Timer DSP Pipeline

> **Source Path**: `docs/architecture/ADR-008-shot-timer-dsp.md`  
> **File Size**: 0.48 KB | **Last Modified**: 2026-09-08 23:36:01

---

# ADR-008: Bimodal Acoustic Shot Detection and DSP Pipeline

## Status
**ACCEPTED** (2026-08-27)

*Rationale and context for this decision have been moved to `.agents/skills/shot-timer/references/adr-008-rationale.md`.*
*Canonical constraints are now managed in `.agents/skills/shot-timer/SKILL.md`.*

---


## Consequences & Verification
**Verification:**
`& .\scripts\agent\run_test.ps1 -Class "ShotTimerDspEngineTest"`
`& .\scripts\agent\run_test.ps1 -Class "AudioRecordFastPathValidator"`

---

<a id="part-2-9"></a>
## Section 12: ADR-009: Hit Factor Practical Shooting Scoring

> **Source Path**: `docs/architecture/ADR-009-hit-factor.md`  
> **File Size**: 0.49 KB | **Last Modified**: 2026-09-08 23:36:01

---

# ADR-009: Practical Shooting Hit Factor Scoring and Tactical Analytics Engine

## Status
**ACCEPTED** (2026-09-07)

*Rationale and context for this decision have been moved to `.agents/skills/hit-factor/references/adr-009-rationale.md`.*
*Canonical constraints are now managed in `.agents/skills/hit-factor/SKILL.md`.*

---


## Consequences & Verification
**Verification:**
`& .\scripts\agent\run_test.ps1 -Class "HitFactorScoreTest"`
`& .\scripts\agent\run_test.ps1 -Class "HitFactorViewModelTest"`

---

<a id="part-2-10"></a>
## Section 13: ADR-010: Sniper Mode HUD, WEZ & Trajectory Truing

> **Source Path**: `docs/architecture/ADR-010-sniper-mode.md`  
> **File Size**: 0.51 KB | **Last Modified**: 2026-09-08 23:36:01

---

# ADR-010: Sniper Mode Tactical HUD, Vector Reticle Engine, and Environmental Ballistics Physics

## Status
**ACCEPTED** (2026-09-07)

*Rationale and context for this decision have been moved to `.agents/skills/sniper-mode/references/adr-010-rationale.md`.*
*Canonical constraints are now managed in `.agents/skills/sniper-mode/SKILL.md`.*

---


## Consequences & Verification
**Verification:**
`& .\scripts\agent\run_test.ps1 -Class "SniperBallisticsSolverTest"`
`& .\scripts\agent\run_test.ps1 -Class "SniperViewModelTest"`

---

# Part III: Subsystem Domain & Technical Specifications

<a id="part-3-1"></a>
## Section 14: Target Analysis & Photo Calibration Specification

> **Source Path**: `.agents/skills/target-analysis/SKILL.md`  
> **File Size**: 5.19 KB | **Last Modified**: 2026-09-08 23:36:01

---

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

## HARD CONSTRAINTS
```yaml
DO:
  - "Store all domain coordinates (PointF, calibrationPoint1, calibrationPoint2, aimPoint, TargetImpact.x/y) strictly in Normalized Image Coordinate Space ranging from (0.0, 0.0) to (1.0, 1.0)."
  - "Separate Transform Gestures (pan, pinch-zoom) from Action Gestures (tap-to-place, drag-to-reposition)."
  - "Evaluate canvas bounds, zoom scale, and active analysis mode dynamically via lambda suppliers to prevent stale closure bugs."
  - "Use canvas-space Euclidean distance with a touch slop radius for Euclidean Hit-Testing."
  - "Validate strictly convex polygon via vector cross-products of all 4 consecutive edges before executing homography crop."
NEVER:
  - "Store touch coordinates in raw device pixels or Compose Dp."
  - "Allow perspective document scanning with non-convex quadrilaterals."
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
        condition: "quadrilateral.isConvex == true"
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
| `cd_target_rotate_90` | `Rotate Photo 90Â°` |  Rotates target image 90 degrees clockwise |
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
    remedy: "Validate that quadrilateral.isConvex == true before executing homography transformation."
```

---

<a id="part-3-2"></a>
## Section 15: Ballistic Trajectory Table Specification

> **Source Path**: `.agents/skills/ballistic-table/SKILL.md`  
> **File Size**: 5.27 KB | **Last Modified**: 2026-09-08 23:38:41

---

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

## HARD CONSTRAINTS
```yaml
DO:
  - "Integrate standard G1 projectile drag equations using a discrete numerical step size of 0.5 ms."
  - "Execute all internal simulation math in standard SI units before formatting for presentation."
  - "Solve initial barrel launch angle to intersect optical Line of Sight at zero distance."
  - "Execute trajectory calculations encapsulated in CalculateBallisticTrajectoryUseCase on Dispatchers.Default."
  - "Dynamically assemble effective calculation parameters according to strict precedence rules (Overrides > Active Profile > Calibration > Presets)."
  - "Preserve meters per second directly; convert feet per second via UnitConverterUtil.fpsToMps based on calibration.velocityUnit."
  - "Safely fallback to preset default if resolved muzzle velocity is outside bounds [30.0, 1524.0] m/s or [100, 5000] fps."
NEVER:
  - "Execute trajectory integration on the UI main thread."
  - "Calculate scope turret zero adjustments without converting linear drop at range to angular scope clicks."
```

## STATE SHAPE
```yaml
states:
  STATE_BALLISTIC_TABLE:
    transitions:
      - trigger: "tap(back) | back_press"
        target: "STATE_TARGET_ANALYSIS"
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
| `riser_height` | `Scope Riser Height` | Dropdown selector (`state.params.riserHeightInches`) | Mount height offset presets | N/A |
| `advanced_parameters` | `Advanced Parameters` | Collapsible section toggle | Velocity & G1 BC overrides | N/A |
| `muzzle_velocity` | `Muzzle Velocity` | `BallisticUnitTextField` (`state.params.muzzleVelocityMps`) | `Locale.US`, 0 decimals | `err_invalid_velocity_mps` |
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
  - id: "G1_Drag"
    formula: "a_drag = -(k_drag / BC_G1) * ||v|| * v, a_gravity = [0, -g]"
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

---

<a id="part-3-3"></a>
## Section 16: Shot Timer & Acoustic DSP Specification

> **Source Path**: `.agents/skills/shot-timer/SKILL.md`  
> **File Size**: 4.28 KB | **Last Modified**: 2026-09-08 23:36:01

---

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

## HARD CONSTRAINTS
```yaml
DO:
  - "Execute AudioRecord on a dedicated high-priority worker thread (Process.THREAD_PRIORITY_URGENT_AUDIO)."
  - "Use 32-bit Float PCM Mono (AudioFormat.ENCODING_PCM_FLOAT) for audio format to eliminate integer wrap-around clipping distortion."
  - "Dynamically query AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE and PROPERTY_OUTPUT_FRAMES_PER_BUFFER to keep the stream on the HAL Fast Path."
  - "Apply AudioRecord.setPreferredMicrophoneDirection(MicrophoneDirection.MIC_DIRECTION_TOWARDS_USER) to focus cardioid reception on the shooter."
  - "Implement addOnRoutingChangedListener (API 24+) to handle peripheral (Bluetooth / wired headset) connect/disconnect transitions."
  - "Evaluate the discrete first derivative (rise-time gradient) across consecutive samples for Live Fire detection."
  - "Map detection sample index to hardware frame position for sub-sample hardware timestamp synchronization."
  - "Engage a refractory lockout window (80-120 ms) upon shot detection and apply adaptive dynamic exponential decay masking."
  - "Declare ShotTimerService with android:foregroundServiceType='microphone' and initiate exclusively via direct user interaction while in the foreground."
  - "Hold active PowerManager.PARTIAL_WAKE_LOCK during recording to prevent CPU sleep during pocket/screen-off operation."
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
        target: "STATE_TARGET_ANALYSIS"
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

---

<a id="part-3-4"></a>
## Section 17: Hit Factor Practical Scoring Specification

> **Source Path**: `.agents/skills/hit-factor/SKILL.md`  
> **File Size**: 3.42 KB | **Last Modified**: 2026-09-08 23:36:01

---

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

## HARD CONSTRAINTS
```yaml
DO:
  - "Evaluate points and penalties strictly according to standard rulebooks (Minor vs Major power factor)."
  - "Ensure Raw Points floor is non-negative: max(0, Gross Points - Penalties)."
  - "Safely output Hit Factor = 0.0 if Stage Time <= 0.001s to prevent division by zero."
  - "Provide Tactical Break-Even Insights for C-to-A Aim Delay Window and Miss Make-Up Shot Break-Even Window."
  - "Decouple Hit Factor calculations from the UI into :core:model and :core:domain."
  - "Pre-populate time and shot count when launching directly from Shot Timer or Shot Timer History."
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
        target: "STATE_TARGET_ANALYSIS"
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
    formula: "HF = max(0, Gross Points - Penalties) / max(0.001, Stage Time)"
  - id: "Gross_Points"
    formula: "5 * N_A + P_C(PF) * N_C + P_D(PF) * N_D"
  - id: "Penalties"
    formula: "10 * (N_miss + N_no_shoot + N_procedural)"
  - id: "C_to_A_Aim_Delay"
    formula: "Delta t = (Points_A - Points_C) / HF"
  - id: "MakeUp_Shot_BreakEven"
    formula: "Delta t = 15.0 / HF"
```

---

<a id="part-3-5"></a>
## Section 18: Sniper Mode Tactical HUD & WEZ Monte Carlo Specification

> **Source Path**: `.agents/skills/sniper-mode/SKILL.md`  
> **File Size**: 5.24 KB | **Last Modified**: 2026-09-08 23:36:01

---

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

## HARD CONSTRAINTS
```yaml
DO:
  - "Implement 3-degree-of-freedom point-mass numerical integration using piecewise linear interpolation over standard G1 and G7 Mach tables."
  - "Calculate ambient moist air density using dry air pressure and saturation water vapor pressure."
  - "Dynamically compensate muzzle velocity for propellant temperature coefficients."
  - "Correct for rifle cant error, translating axial tilt into coupled elevation drop and lateral windage deflection."
  - "Identify transonic state (Supersonic, Transonic, Subsonic) and issue UI warnings when velocity enters the destabilization corridor (Mach 0.9 - 1.2)."
  - "Execute Weapon Employment Zone (WEZ) Monte Carlo with N=1000 iterations to evaluate hit probability."
  - "Offload intensive 3DOF and Monte Carlo calculations to Dispatchers.Default with structured cancellation."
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
        target: "STATE_TARGET_ANALYSIS"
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

---

<a id="part-3-6"></a>
## Section 19: Favorites & Firearms Profiles Specification

> **Source Path**: `.agents/skills/favorites-profiles/SKILL.md`  
> **File Size**: 4.7 KB | **Last Modified**: 2026-09-08 23:36:01

---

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

## HARD CONSTRAINTS
```yaml
DO:
  - "Require unique profile names and enforce required-field validation before saving."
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
        target: "STATE_TARGET_ANALYSIS"
      - trigger: "tap(add_profile_title)"
        target: "STATE_ADD_PROFILE"
      - trigger: "tap(edit_profile_title)"
        target: "STATE_EDIT_PROFILE"
      - trigger: "tap(delete_profile_title)"
        target: "DIALOG_DELETE_CONFIRMATION"
      - trigger: "tap(profile_card)"
        target: "STATE_TARGET_ANALYSIS"
        effect: "Applies selected profile to active session"

  STATE_ADD_PROFILE:
    transitions:
      - trigger: "tap(btn_save_profile)"
        target: "STATE_FAVORITES"
        condition: "validation.passed == true"
      - trigger: "tap(back) | back_press"
        target: "STATE_FAVORITES"
        condition: "has_unsaved_changes == false"
      - trigger: "tap(back) | back_press"
        target: "DIALOG_DISCARD_CHANGES"
        condition: "has_unsaved_changes == true"

  STATE_EDIT_PROFILE:
    transitions:
      - trigger: "tap(btn_save_changes)"
        target: "STATE_FAVORITES"
        condition: "validation.passed == true"
      - trigger: "tap(back) | back_press"
        target: "STATE_FAVORITES"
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

---

<a id="part-3-7"></a>
## Section 20: Settings & Preferences Specification

> **Source Path**: `.agents/skills/settings-prefs/SKILL.md`  
> **File Size**: 3.8 KB | **Last Modified**: 2026-09-08 23:36:01

---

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

## HARD CONSTRAINTS
```yaml
DO:
  - "Route all global unit mutations exclusively through UpdateUnitPreferencesUseCase."
  - "Keep the SSOT triad strictly in lockstep: UserSettingsRepository (Proto DataStore), ActiveSessionRepository (In-Memory), TargetRepository (Active Profile DB)."
  - "Propagate exact UnitPreferences to both UserSettingsRepository and ActiveSessionRepository simultaneously when selecting an active profile."
  - "Keep Ballistics Table unit overrides strictly transient (BallisticTransientState)."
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
        target: "STATE_TARGET_ANALYSIS"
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

---

<a id="part-3-8"></a>
## Section 21: UI Navigation & Deep Link Specification

> **Source Path**: `.agents/skills/ui-navigation/SKILL.md`  
> **File Size**: 2.47 KB | **Last Modified**: 2026-09-08 23:38:32

---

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

---

<a id="part-3-9"></a>
## Section 22: Design System, Tokens & Canvas UI Specification

> **Source Path**: `.agents/skills/design-system/SKILL.md`  
> **File Size**: 1.04 KB | **Last Modified**: 2026-09-09 13:18:43

---

---
name: design-system
description: >-
  Use when implementing, debugging, or modifying Material 3 components, atomic
  design tokens, BallisticUnitTextField, Canvas math, or numerical formatting.
---

# Design System

```yaml
metadata:
  modules: [":core:designsystem", ":core:ui", ":core:common"]
  package: "com.eli.ballisticspec.core.designsystem"
  scope: "UI"
  related_adr: "ADR-001"
```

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
  - id: "BallisticUnitTextField"
    description: "Bidirectional Compose State Synchronization for numerical inputs."
  - id: "BallisticSpecDialog"
    description: "Shared dialog component."
```

---

<a id="part-3-10"></a>
## Section 23: Data Layer & Persistence Architecture Specification

> **Source Path**: `.agents/skills/data-layer/SKILL.md`  
> **File Size**: 1.66 KB | **Last Modified**: 2026-09-08 23:38:11

---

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

## HARD CONSTRAINTS
```yaml
DO:
  - "Divide data storage into three distinct tiers: Persistent User Preferences (Proto DataStore), Persistent Database Records (Room DB), and In-Memory Active Session (StateFlow Lifecycle)."
  - "Use ActiveSessionRepository to hold activeCalibration as a singleton in-memory source of truth for the current live session."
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

---

<a id="part-3-11"></a>
## Section 24: MVI Architecture & Use Case Flow Specification

> **Source Path**: `.agents/skills/mvi-architecture/SKILL.md`  
> **File Size**: 2.04 KB | **Last Modified**: 2026-09-08 23:38:17

---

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

## HARD CONSTRAINTS
```yaml
DO:
  - "Declare all repository interfaces in :core:domain and implementations in :core:data."
  - "Expose public interfaces and navigation destinations via :feature:<name>:api modules."
  - "Place internal implementation, Compose screens, ViewModels, and private UI components in :feature:<name>:impl modules."
  - "Route cross-feature communication via :api contracts or domain use cases."
  - "Adhere to strict MVI principles: a single immutable data class representing the entire UI state, and a sealed interface representing all possible user actions."
  - "Expose a single onAction(action: UiAction) method in ViewModels for UI dispatch."
  - "Expose UI state via StateFlow<UiState> using Kotlin explicit backing fields."
  - "Isolate business rules and repository orchestrations into Single-Responsibility Use Cases."
  - "Return Result<T, DataError> for operations that can fail, rather than throwing uncaught exceptions."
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

---

# Part IV: Operational Manual, Testing & Trap Invariants

<a id="part-4-1"></a>
## Section 25: AGENTS.md - Machine-Readable Operational Manual & Trap Registry

> **Source Path**: `AGENTS.md`  
> **File Size**: 6.34 KB | **Last Modified**: 2026-09-09 13:17:18

---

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

---

