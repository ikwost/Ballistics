# BallisticSpec

[![Kotlin](https://img.shields.io/badge/Kotlin-2.0+-7F52FF.svg?style=flat&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4.svg?style=flat&logo=android&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Navigation3](https://img.shields.io/badge/AndroidX-Navigation%203-3DDC84.svg?style=flat&logo=android&logoColor=white)](https://developer.android.com/guide/navigation)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](LICENSE)

**BallisticSpec** is an offline-first Android application engineered for precision shooting analysis, multi-group bullet impact dispersion measurement, and G1 exterior ballistics trajectory simulation.

Designed specifically for field use on shooting ranges without cellular or internet access, BallisticSpec combines Google ML Kit perspective document scanning, sub-pixel canvas calibration, Point of Aim (POA) vs Mean Point of Impact (MPI) zeroing calculations, and scope turret click adjustments in MOA and MIL.

---

## 🎯 Key Features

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
* **Live Fire Steep-Gradient Detection**: Analyzes the mathematical rise-time gradient of clipped supersonic N-waves ($\Delta \ge 0.80$, $|x| \ge 0.95$) to detect 1–3 sample gunshots while rejecting shouting, dropped phones, and adjacent bay cross-talk.
* **Dry Fire TKEO Practice**: Discrete Teager-Kaiser Energy Operator ($\Psi[x[n]] = x^2[n] - x[n+1] \cdot x[n-1]$) with dynamic SNR hysteresis to capture subtle striker falls, hammer drops, and trigger resets.
* **Indoor Reverb & Echo Masking**: Adaptive dynamic exponential threshold decay ($0.995^\tau$) across the lockout window ($80\text{--}120\text{ ms}$) to suppress backstop reflections and steel target ringing.
* **Hardware Fast Path & Microsecond Anchoring**: 32-bit Float PCM stream matched to native device rate ($48\text{ kHz}$), `UNPROCESSED` source AGC bypass, directional beamforming (`MIC_DIRECTION_TOWARDS_USER`), and `AudioTimestamp` sub-sample nanosecond extrapolation.
* **Screen-Off Range Operation**: Android 14/15/16 Foreground Service (`FOREGROUND_SERVICE_TYPE_MICROPHONE`), `START_STICKY`, and `PARTIAL_WAKE_LOCK` for continuous pocket and belt usage.

### 5. Profiles & Preferences
* **Firearm & Ammo Profiles**: Save custom rifles, calibers, bullet weights (grains), ballistic coefficients (G1), and muzzle velocities.
* **Granular Unit Orthogonality**: Independent 4-dimensional unit controls (`scaleUnit`, `distanceUnit`, `turretIncrement`, `velocityUnit`) with Single Source of Truth (SSOT) atomic synchronization.

---

## 🏗️ Architecture & Design Patterns

BallisticSpec is built according to Modern Android Development (MAD) recommendations and Now in Android principles:

* **Model-View-Intent (MVI) & Unidirectional Data Flow (UDF)**: ViewModels expose a single `uiState: StateFlow<UiState>` and dispatch user actions via a single `onAction(action: UiAction)` entry point.
* **Mandatory Domain Layer**: Business logic and math algorithms live exclusively in isolated, single-responsibility Use Cases in `:core:domain`.
* **Three-Tier Persistence Architecture**:
  1. **User Preferences**: Proto DataStore (`OfflineFirstUserSettingsRepository`).
  2. **Relational Records**: Room SQLite DB (`DefaultTargetRepository`).
  3. **In-Memory Active Session**: `DefaultActiveSessionRepository` for seamless navigation continuity without premature disk writes.
* **Jetpack Navigation 3**: Type-safe `@Serializable` destination routes and backstack scenes with predictive back support.

---

## 📦 Multi-Module Project Structure

```
                                    ┌──────────────┐
                                    │     :app     │
                                    └──────┬───────┘
                                           │
         ┌───────────────────┬─────────────┼─────────────┬───────────────────┬───────────────────┐
         ▼                   ▼             ▼             ▼                   ▼                   ▼
┌──────────────────┐┌──────────────────┐┌──────────────────┐┌──────────────────┐┌──────────────────┐
│ :feature:target  ││:feature:ballistics││:feature:shottimer││:feature:favorites││:feature:settings │
│   :api / :impl   ││   :api / :impl   ││   :api / :impl   ││   :api / :impl   ││   :api / :impl   │
└────────┬─────────┘└────────┬─────────┘└────────┬─────────┘└────────┬─────────┘└────────┬─────────┘
         │                   │                   │                   │                   │
         └───────────────────┴─────────────┬─────┴───────────────────┴───────────────────┘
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
| **`:core:domain`** | Business rules, trajectory math, grouping geometry, and repository contracts. |
| **`:core:data`** | Room DB implementation, Proto DataStore serializers, and repository implementations. |
| **`:core:ui` / `:core:designsystem`** | Shared Compose components, theme typography, colors, and canvas drawing utilities. |
| **`:core:navigation`** | Navigation composition locals and `AppNavigator` interface. |
| **`:feature:<name>:api`** | Public contract interfaces and navigation destinations. |
| **`:feature:<name>:impl`** | Feature UI screens, ViewModels, and private components. Direct cross-`:impl` dependencies are strictly prohibited. |

---

## 📜 Architecture Decision Records (ADRs)

Core architectural decisions and system invariants are documented in [`docs/architecture/`](docs/architecture/README.md):

| ADR | Title | Scope |
| :--- | :--- | :--- |
| [**ADR-001**](docs/architecture/ADR-001-mvi-udf-and-domain-use-cases.md) | MVI Architecture, Unidirectional Data Flow, and Mandatory Domain Layer | Presentation & Domain Layer |
| [**ADR-002**](docs/architecture/ADR-002-modularization-and-dependency-rules.md) | Multi-Module Architecture and Dependency Boundaries | Module Isolation & API/Impl Rules |
| [**ADR-003**](docs/architecture/ADR-003-offline-first-data-layer-and-active-session.md) | Offline-First Data Layer, Persistence Tiers, and Active Session Lifecycle | Proto DataStore, Room DB & Session State |
| [**ADR-004**](docs/architecture/ADR-004-unit-system-ssot-and-granular-toggles.md) | Unit System SSOT, Granular Dimension Toggles, and Local Isolation | 4D `UnitPreferences` & Transient Isolation |
| [**Spec: Unit System**](docs/architecture/unit-system-specification.md) | Unit System Specification & Multi-Dimension Operational Guide | Full App Behavior, SSOT Triad & Checklists |
| [**ADR-005**](docs/architecture/ADR-005-target-canvas-coordinates-gestures-and-homography.md) | Target Canvas Normalized Coordinates, Gesture Transformation & Homography | Canvas Coordinate Math & Scanner |
| [**ADR-006**](docs/architecture/ADR-006-exterior-ballistics-simulation-and-sight-geometry.md) | G1 Exterior Ballistics Simulation Engine & Optical Sight Height Geometry | Aerodynamics Math & Sight Physics |
| [**ADR-007**](docs/architecture/ADR-007-navigation3-type-safe-scenes-and-deep-links.md) | Jetpack Navigation 3 Type-Safe Scene Architecture & Deep Link Contracts | Navigation 3 Routes & Deep Linking |
| [**ADR-008**](docs/architecture/ADR-008-acoustic-shot-timer-and-dsp-engine.md) | Acoustic Shot Timer and Bimodal DSP Engine | Real-Time Time-Domain DSP, MMAP Fast Path & FGS |

---

## 🤖 Machine-Readable Operational Manuals

For autonomous AI agents, automated testing harnesses, and CI/CD pipelines:
* [**`AGENTS.md`**](AGENTS.md): Machine-readable harness containing ADB execution recipes, view hierarchy semantic IDs, canvas touch coordinate formulas, validation schemas, and the Window Transition Graph (WTG).
* [**`llms.txt`**](llms.txt): LLM index file describing system invariants, API boundaries, and architecture entry points.

---

## 🛠️ Tech Stack & Dependencies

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

## 🚀 Building & Running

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
adb shell am start -S -n com.eli.testai/.MainActivity
```

### Deep Link Launching
```bash
# Deep link directly to Ballistic Table
adb shell am start -S -n com.eli.testai/.MainActivity -d 'app://ballistics'

# Deep link directly to Target Analysis
adb shell am start -S -n com.eli.testai/.MainActivity -d 'app://target'

# Deep link directly to Shot Timer
adb shell am start -S -n com.eli.testai/.MainActivity -d 'app://timer'
```
