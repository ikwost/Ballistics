# BallisticSpec

The [OKF documentation bundle](docs/index.md) starts at `docs/`. Its
[project profile](docs/okf-profile.md) explains the curated feature and
architecture contracts and offline validation commands. Skills remain concise
operational entry points for agents.

[![Kotlin](https://img.shields.io/badge/Kotlin-language-7F52FF.svg?style=flat&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4.svg?style=flat&logo=android&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Navigation3](https://img.shields.io/badge/AndroidX-Navigation%203-3DDC84.svg?style=flat&logo=android&logoColor=white)](https://developer.android.com/guide/navigation)

**BallisticSpec** is an offline-first Android application engineered for precision shooting analysis, multi-group bullet impact dispersion measurement, and G1 exterior ballistics trajectory simulation.

Designed specifically for field use on shooting ranges without cellular or internet access, BallisticSpec combines Google ML Kit perspective document scanning, normalized-coordinate canvas calibration, Point of Aim (POA) vs Mean Point of Impact (MPI) zeroing calculations, and scope turret click adjustments in MOA and MIL.

---


## Setup, limitations and developer workflows

Audit evidence ZIP/JAR archives use Git LFS. After cloning, run `git lfs install`
then `git lfs pull` before documentation verification; a source-only checkout
without those objects cannot verify the archived evidence. Raw archived text
under `docs/audits/math/reference/` intentionally bypasses line-ending
normalization to preserve its recorded hashes.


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
* **Document Perspective Scanning**: Google ML Kit document scanner provides automatic perspective correction when available. A separate manual quadrilateral crop path uses homography transformation (`Matrix.setPolyToPoly`) with user-positioned corners; see APP-08 for its open validation gaps.
* **Normalized Canvas Coordinates**: Coordinate mapping strictly bounded in $[0.0, 1.0]$ image space, reducing device-pixel coupling; crop/display coordinates require explicit transforms.
* **Auto-Magnifier Loupe**: Real-time magnified lens preview offset above the touch finger during precision dot placement and drag adjustments.

### 2. Shot Grouping & Zeroing Calculations
* **Scale Calibration**: Dual-pin visual calibration against real-world reference lengths (inches or centimeters).
* **Multi-Group Impact Marking**: Color-coded grouping supporting multiple shot strings per target.
* **Dispersion Metrics**: Real-time Extreme Spread (in, mm, MOA), Mean Radius, Radial Standard Deviation, and Center of Impact (MPI) offset.
* **Scope Turret Correction**: Calculated turret click recommendations ($1/4\text{ MOA}$, $1/8\text{ MOA}$, $1/2\text{ MOA}$, $0.1\text{ MIL}$, or $0.05\text{ MIL}$) rounded to the nearest integer click, with directional guidance ($\text{UP}/\text{DOWN}/\text{LEFT}/\text{RIGHT}$).

### 3. G1 Exterior Ballistics Trajectory Table
* **Aerodynamic Drag Solver**: Float state with Euler-style trajectory integration and Mach-dependent G1 drag-table lookup. Bore zeroing uses the shared Double/RK4 engine. Main-loop RK4 migration, G7 selection, explicit impossible-zero failure and accuracy guarantees remain open requirements.
* **Optical Sight Height Physics**: Accounts for baseline gun platform offsets (AR-15, Handgun, Bolt-Action) and optic riser mounts (Lower 1/3, 1.93", Unity FAST).
* **Transient Table Overrides**: On-the-fly distance and unit changes isolated from global user preferences.

### 4. Acoustic Shot Timer & Bimodal DSP Engine
* **Live Fire Detection**: A dedicated acoustic detector processes sharp transients; noise rejection depends on the device and environment.
* **Dry Fire Practice**: A separate detector path supports quieter mechanical events; verify sensitivity in the intended environment.
* **Echo Handling**: Lockout and threshold behavior reduce repeat detections; they do not guarantee rejection of every reflection or neighboring shot.
* **Device Audio Capture**: Float PCM with a 16-bit fallback and hardware/timestamp hints where supported. Device availability and measured timing accuracy require separate verification.
* **Screen-Off Range Operation**: Android 14/15/16 Foreground Service (`FOREGROUND_SERVICE_TYPE_MICROPHONE`), `START_STICKY`, and `PARTIAL_WAKE_LOCK` support screen-off recording. Actual behavior depends on the Android version, device OEM battery policy, and granted permissions.

### 5. Practical Shooting Hit Factor Scoring
* **Practical Scoring Calculator**: Calculates gross score minus penalties divided by stage elapsed time to calculate Hit Factor ($HF = \text{Points} / \text{Time}$).
* **Major vs Minor Power Factor**: Dynamic point valuation across Alpha ($5/5$), Charlie ($4/3$), Delta ($2/1$), and Miss/No-Shoot/Procedural penalties ($-10$).
* **Tactical Break-Even Analytics**: Calculations estimating split-time tradeoffs required to justify make-up shots on misses or extra aim time for Alpha vs Charlie hits.

### 6. Sniper Mode Tactical HUD & Vector Reticle
* **3DOF Ballistics**: A 3-degree-of-freedom point-mass solver incorporating station pressure, humidity-dependent density altitude, sound speed, and moist-air density in live RK4 trajectory integration, plus powder temperature sensitivity, rifle cant tilt correction, and transonic boundary determination ($0.8 \le \text{Mach} \le 1.2$).
* **Interactive Reticle Canvas**: Hardware-accelerated vector reticle rendering (MIL / MOA stadia lines, Christmas tree wind hold dots, dynamic Point of Aim holdover indicator).
* **Weapon Employment Zone (WEZ) Simulation**: Monte Carlo stochastic simulation ($N=1000$ iterations) perturbing muzzle velocity, wind, range estimation, and rifle dispersion to compute an estimated hit probability percentage against target silhouettes, with a Wilson 95% confidence interval. Sampling remains fixed rather than adaptive.
* **Trajectory Truing & Target Milling**: Empirical muzzle velocity / BC calibration at transonic distance, and stadiametric range calculation from subtended reticle MIL measurements.

### 7. Profiles & Preferences
* **Firearm & Ammo Profiles**: Save custom rifles, calibers, bullet weights (grains), ballistic coefficients (G1), and muzzle velocities.
* **Granular Unit Orthogonality**: Eleven physical unit preferences, including grains/grams, bullet dimensions, energy, wind speed, and environmental units. The original scale, distance, turret and velocity controls synchronize repositories sequentially; added granular controls update settings directly and drive display/input formatting across Favorites, Sniper HUD, Match Management, Shot Timer, and Trajectory Table readouts while preserving canonical storage (see [Unit System](docs/architecture/unit-system.md) and [Implementation Status](docs/architecture/implementation-status.md)).

Match Management also supports sector/stage creation, listing and deletion, default DOPE cards, target entries, and compressed payload import/export. Loading a stage currently opens Sniper Mode without transferring its entries. Optional online weather uses fixed coordinates; phone sensor inputs and partial BLE paths have separate limitations. See [Match Management](docs/features/match-management.md) and [Sniper Mode](docs/features/sniper-mode.md).

---

## Architecture & Design Patterns

BallisticSpec is built according to Modern Android Development (MAD) recommendations and Now in Android principles:

* **Model-View-Intent (MVI) & Unidirectional Data Flow (UDF)**: Features expose observable state and route discrete actions through their own state/action boundaries; implementations vary. See [MVI and module boundaries](docs/architecture/mvi-architecture.md).
* **Mandatory Domain Layer**: Domain use cases coordinate business behavior; model and domain utilities also contain calculations. See [MVI and module boundaries](docs/architecture/mvi-architecture.md).
* **Two-Tier Persistence Architecture**:
  1. **User Preferences**: typed JSON DataStore (`OfflineFirstUserSettingsRepository`).
  2. **Relational Records**: Room SQLite DB (`DefaultTargetRepository`).
  * **Jetpack Navigation 3**: Type-safe `@Serializable` destination routes and backstack scenes with predictive back support.

---

## Multi-Module Project Structure

The app assembles feature API/implementation modules around shared core modules.
[llms.txt](llms.txt) explains their responsibilities, and
[settings.gradle.kts](settings.gradle.kts) is the authoritative module list.
The [MVI and module guide](docs/architecture/mvi-architecture.md) describes
current dependency boundaries.

---

## AI & Agent Instructions
Curated feature and architecture contracts, with decisions and current behavior,
live in the [OKF documentation bundle](docs/index.md). Skills in `.agents/skills/`
are operational entry points that link to those contracts.
**Primary Agent Entry Point:** [AGENTS.md](AGENTS.md) (Machine-readable operational manual).
**Skill Scaffolding Template:** [SKILL_TEMPLATE.md](.agents/skills/SKILL_TEMPLATE.md) (Template for creating new skills).

## Feature and Architecture Contracts

Browse the curated contracts and architecture decisions in `docs/`:
- [ADR Index](docs/architecture/README.md): Master index and lifecycle guidelines for Architecture Decision Records.
- [Target Analysis & Photo Calibration](docs/features/target-analysis.md): Target photo capture, perspective crop, calibration, shot marking, and MPI group statistics.
- [Ballistic Table](docs/features/ballistic-table.md): Exterior ballistics drop table, trajectory simulation, and custom distance calculations.
- [Shot Timer & Acoustic DSP](docs/features/shot-timer.md): Real-time acoustic shot timer, split analytics, and drill history.
- [Hit Factor Scoring](docs/features/hit-factor.md): Practical shooting scoring, Major/Minor power factors, and tactical break-even trade-offs.
- [Match Management](docs/features/match-management.md): Sector/stage creation, listing/deletion, DOPE cards, import/export, and Sniper HUD stage handoff boundaries.
- [Sniper Mode HUD & WEZ](docs/features/sniper-mode.md): Tactical sniper HUD, vector reticle canvas, WEZ Monte Carlo simulation, and trajectory truing.
- [Favorites & Profiles](docs/features/favorites-profiles.md): Firearm and ammunition profile management and active configuration selection.
- [Settings & Unit System](docs/features/settings-prefs.md): Global unit preferences, top bar customization, visual canvas styles, and locale settings.
- [Unit System Contract](docs/architecture/unit-system.md): Shipped physical unit dimensions, synchronization order, and storage meanings.
- [UI Navigation & Deep Links](docs/architecture/ui-navigation.md): Navigation3 backstack scenes, NavKey destinations, modal transitions, and deep link contracts.
- [Design System & UI Components](docs/architecture/design-system.md): Material 3 theme tokens, typography, atomic UI components, and numeric field synchronization.
- [Data Layer & Multi-Module](docs/architecture/data-layer.md): Dependency boundaries, persistence tiers, Room, and typed JSON DataStore.
- [MVI Architecture](docs/architecture/mvi-architecture.md): Observable state, feature action boundaries, and domain use case orchestration.

---

## Machine-Readable Operational Manuals

For autonomous AI agents, automated testing harnesses, and CI/CD pipelines:
* [**`AGENTS.md`**](AGENTS.md): Machine-readable harness containing ADB execution recipes, intent registry, subsystem-reference pointer list, best practices, and Global Hard Constraints.
* [**`llms.txt`**](llms.txt): LLM index file describing system invariants, API boundaries, and architecture entry points.

---

## Tech Stack & Dependencies

* **Language**: Kotlin; see [version catalog](gradle/libs.versions.toml) for the current plugin version.
* **UI Toolkit**: Jetpack Compose (Material 3 + Compose BOM)
* **Navigation**: Jetpack Navigation 3 (`androidx.navigation3`)
* **Dependency Injection**: Koin BOM 4.2.2 (`koin-android`, `koin-androidx-compose`) with Koin Compiler Plugin 1.2.1
* **Database**: Room Database with KSP Code Generation
* **Persistence**: Jetpack typed JSON DataStore
* **Computer Vision**: Google ML Kit Document Scanner
* **Concurrency**: Kotlin Coroutines & `StateFlow`
* **Images and QR**: Coil 3.6.3; ZXing 3.5.4
* **Serialization and collections**: `kotlinx-serialization-json` 1.12.0; `kotlinx-collections-immutable` 0.5.2
* **Testing**: JUnit 4, Turbine, MockK, Robolectric, Kotlin Coroutines Test

---

## Building & Running

### Prerequisites

Use an Android Studio/JDK/SDK combination compatible with the current
[version catalog](gradle/libs.versions.toml) and [app build configuration](app/build.gradle.kts).

The current app uses compile SDK 37, target SDK 37, minimum SDK 26 and JVM 21.
The `release` build enables R8 minification and resource shrinking, and currently
uses `signingConfigs.getByName("debug")`; configure distribution signing before
publishing a release.
Native Windows commands use Windows PowerShell 5.1 or PowerShell 7. Bash commands
require Bash/sh and PowerShell 7 (`pwsh`) for agent scripts. ADB commands require
Android SDK platform-tools on PATH.

### Native Windows PowerShell

```powershell
# Run the localized string parity test
& ./scripts/agent/run_test.ps1 -Class AllLanguagesStringParityTest -q

# Assemble Debug APK
& ./gradlew.bat assembleDebug
```

### Bash

```bash
# Run the localized string parity test
pwsh -NoProfile -File ./scripts/agent/run_test.ps1 -Class AllLanguagesStringParityTest -q

# Assemble Debug APK
sh ./gradlew assembleDebug
```

### Install and launch

Run these commands from either shell with an authorized device connected:

```text
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -S -n com.eli.ballisticspec/.MainActivity
```

### Deep Link Launching

For example, launch the Ballistic Table directly:

```bash
adb shell am start -S -n com.eli.ballisticspec/.MainActivity -d 'app://ballistics'
```

The [AGENTS.md intent registry](AGENTS.md) lists the documented launch examples.
