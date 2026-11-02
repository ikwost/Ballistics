# BallisticSpec

[![Kotlin](https://img.shields.io/badge/Kotlin-language-7F52FF.svg?style=flat&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4.svg?style=flat&logo=android&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Navigation3](https://img.shields.io/badge/AndroidX-Navigation%203-3DDC84.svg?style=flat&logo=android&logoColor=white)](https://developer.android.com/guide/navigation)

**BallisticSpec** is an offline-first Android application for precision target analysis, multi-group bullet impact dispersion measurement, practical shooting scoring, acoustic shot timing, and exterior ballistics simulation. Built for range use without network connectivity, it combines Google ML Kit perspective scanning, normalized-coordinate canvas calibration, Point of Aim (POA) vs Mean Point of Impact (MPI) zeroing, and MOA/MIL turret adjustments.

---

## Setup, Limitations & Developer Workflows

- **Git LFS Audit Archives:** Audit evidence ZIP/JAR archives use Git LFS. Run `git lfs install` and `git lfs pull` after cloning before running doc verification. Raw archived text under `docs/audits/math/reference/` bypasses line-ending normalization to preserve recorded hashes.
- **ML Kit Prerequisite:** Document scanning downloads components via Google Play services on first use; initialize online before offline range visits ([Google scanner setup](https://developers.google.com/ml-kit/vision/doc-scanner/android)). Camera, gallery, and manual crop remain separate workflows.
- **Contracts & Open Requirements:** Read [implementation status](docs/architecture/implementation-status.md) for session recovery, unit synchronization, canonical storage units, numerical limitations, and permission behavior (feature descriptions do not imply benchmarked accuracy claims).
- **Workflows & Compatibility:** See [agent workflows](docs/agent-workflows.md) for host-specific commands and [Android Studio releases](https://developer.android.com/studio/releases) for IDE/AGP compatibility. This checkout has no `LICENSE` file.

## Key Features

1. **Target Photo Analysis & Homography Scanning ([contract](docs/features/target-analysis.md)):**
   - **Perspective Scanning:** Google ML Kit automatic perspective correction, plus manual quadrilateral homography crop (`Matrix.setPolyToPoly`; see `APP-08` for open validation gaps).
   - **Normalized Canvas & Loupe:** Strictly bounded $[0.0, 1.0]$ image-space coordinates (explicit crop/display transforms) with a real-time auto-magnifier loupe offset above touch input.
2. **Shot Grouping & Zeroing Calculations:**
   - **Calibration & Grouping:** Dual-pin scale calibration (in/cm) and color-coded multi-group impact marking.
   - **Dispersion & Turret Clicks:** Extreme Spread (in, mm, MOA), Mean Radius, Radial SD, MPI offset, and integer-rounded turret click adjustments ($1/4\text{ MOA}$, $1/8\text{ MOA}$, $1/2\text{ MOA}$, $0.1\text{ MIL}$, $0.05\text{ MIL}$) with $\text{UP}/\text{DOWN}/\text{LEFT}/\text{RIGHT}$ guidance.
3. **G1 Exterior Ballistics Trajectory Table ([contract](docs/features/ballistic-table.md)):**
   - **Drag Solver:** Float-state Euler trajectory integration with Mach-dependent G1 drag lookup and shared Double/RK4 bore zeroing (main-loop RK4 migration, G7 selection, explicit impossible-zero failure, and accuracy guarantees remain open).
   - **Sight Height & Overrides:** Platform presets (AR-15, Handgun, Bolt-Action), optic riser mounts (Lower 1/3, 1.93", Unity FAST), and transient table distance/unit overrides isolated from global preferences.
4. **Acoustic Shot Timer & Bimodal DSP Engine ([contract](docs/features/shot-timer.md)):**
   - **Live & Dry Fire Detection:** Separate transient detectors with lockout/threshold echo handling (environmental/device noise and reflection rejection require per-device verification).
   - **Audio & Screen-Off Capture:** Float PCM with 16-bit fallback and timestamp hints; Android 14/15/16 Foreground Service (`FOREGROUND_SERVICE_TYPE_MICROPHONE`), `START_STICKY`, and `PARTIAL_WAKE_LOCK` (subject to OS/OEM battery policy and permissions).
5. **Practical Shooting Hit Factor Scoring ([contract](docs/features/hit-factor.md)):**
   - **Calculator & Power Factors:** Computes $HF = \text{Points} / \text{Time}$ across Major/Minor valuations for Alpha ($5/5$), Charlie ($4/3$), Delta ($2/1$), and Miss/No-Shoot/Procedural penalties ($-10$), plus split-time break-even analytics.
6. **Sniper Mode Tactical HUD, WEZ & Match Management ([Sniper](docs/features/sniper-mode.md), [Match](docs/features/match-management.md)):**
   - **3DOF Solver & Reticle:** Point-mass live RK4 integration with station pressure, moist-air density altitude, sound speed, powder temperature sensitivity, rifle cant tilt correction, transonic boundary detection ($0.8 \le \text{Mach} \le 1.2$), and hardware-accelerated MIL/MOA Christmas-tree vector reticle.
   - **WEZ, Truing & Milling:** Fixed $N=1000$ Monte Carlo hit-probability simulation with Wilson 95% confidence interval, empirical MV/BC truing, and stadiametric MIL range milling.
   - **Match Management:** Sector/stage CRUD, default DOPE cards, target entries, and compressed payload import/export (stage loading currently opens Sniper Mode without transferring entries; online weather uses fixed coordinates; sensor/BLE paths have scoped limits).
7. **Profiles & Preferences ([Favorites](docs/features/favorites-profiles.md), [Settings](docs/features/settings-prefs.md), [Units](docs/architecture/unit-system.md)):**
   - **Firearm/Ammo Profiles & 11-Dimension Units:** Saves rifles, calibers, bullet weights (gr), G1 BCs, and MVs. Original scale/distance/turret/velocity controls synchronize repositories sequentially; added granular unit controls update settings directly and format display/input while preserving canonical storage.

---

## Architecture, Modules & Documentation Index

- **MVI / UDF & Domain Layer:** Features expose observable state and route actions through explicit boundaries coordinated by domain use cases ([MVI & module boundaries](docs/architecture/mvi-architecture.md)).
- **Two-Tier Persistence & Navigation:** Typed JSON DataStore (`OfflineFirstUserSettingsRepository`), Room SQLite DB (`DefaultTargetRepository`), and type-safe `@Serializable` Jetpack Navigation 3 routes/scenes with predictive back ([Data Layer](docs/architecture/data-layer.md), [UI Navigation](docs/architecture/ui-navigation.md), [Design System](docs/architecture/design-system.md)).
- **Module & Contract Entry Points:**
  - [OKF Documentation Bundle](docs/index.md) & [OKF Profile](docs/okf-profile.md): Progressive index of all feature/architecture contracts and offline validation commands.
  - [ADR Index](docs/architecture/README.md): Master index and lifecycle rules for Architecture Decision Records.
  - [llms.txt](llms.txt) & [settings.gradle.kts](settings.gradle.kts): LLM system registry and authoritative 22-module Gradle hierarchy.
  - [AGENTS.md](AGENTS.md) & [SKILL_TEMPLATE.md](.agents/skills/SKILL_TEMPLATE.md): Machine-readable ADB/intent harness, subsystem skill pointers, and skill template.

---

## Tech Stack & Dependencies

- **Core & UI:** Kotlin ([libs.versions.toml](gradle/libs.versions.toml)), Jetpack Compose (Material 3 + Compose BOM), Jetpack Navigation 3 (`androidx.navigation3`), Coroutines & `StateFlow`.
- **DI & Persistence:** Koin BOM 4.2.2 (`koin-android`, `koin-androidx-compose`, Compiler Plugin 1.2.1), Room Database (KSP), Jetpack typed JSON DataStore.
- **Vision, Media & Serialization:** Google ML Kit Document Scanner, Coil 3.6.3, ZXing 3.5.4, `kotlinx-serialization-json` 1.12.0, `kotlinx-collections-immutable` 0.5.2.
- **Testing:** JUnit 4, Turbine, MockK, Robolectric, Kotlin Coroutines Test.

---

## Building & Running

- **Prerequisites:** Android Studio/JDK/SDK matching [libs.versions.toml](gradle/libs.versions.toml) and [app/build.gradle.kts](app/build.gradle.kts) (`compileSdk 37`, `targetSdk 37`, `minSdk 26`, JVM 21). `release` enables R8 minification/resource shrinking with `signingConfigs.getByName("debug")` (configure release signing before distribution). Native Windows scripts run in Windows PowerShell 5.1 or `pwsh`; Bash requires `sh` and `pwsh`; ADB requires SDK `platform-tools` on `PATH`.

```powershell
# Native Windows PowerShell: run localized string parity test & assemble debug APK
& ./scripts/agent/run_test.ps1 -Class AllLanguagesStringParityTest -q
& ./gradlew.bat assembleDebug
```

```bash
# Bash: run localized string parity test & assemble debug APK
pwsh -NoProfile -File ./scripts/agent/run_test.ps1 -Class AllLanguagesStringParityTest -q
sh ./gradlew assembleDebug
```

```bash
# Install, launch main route, or deep-link (see AGENTS.md intent registry)
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -S -n com.eli.ballisticspec/.MainActivity
adb shell am start -S -n com.eli.ballisticspec/.MainActivity -d 'app://ballistics'
```
