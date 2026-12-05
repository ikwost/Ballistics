---
type: Migration Plan
title: 'BallisticSpec KMP + Native UI (Compose & iOS TCA) Migration Master Plan'
description: Coordinates the multi-phase migration to a shared Kotlin Multiplatform core with native Android Jetpack Compose and iOS SwiftUI/TCA UIs and Metro compile-time DI.
tags: [migration, kmp, architecture, ios, tca, metro]
sources:
  - id: adr-011
    resource: ../architecture/ADR-011-kmp-shared-logic-native-ui.md
  - id: settings-gradle
    resource: ../../settings.gradle.kts
  - id: libs-catalog
    resource: ../../gradle/libs.versions.toml
  - id: android-ci
    resource: ../../.github/workflows/android_ci.yml
  - resource: ../architecture/data-layer.md
  - resource: ../architecture/mvi-architecture.md
  - resource: ../architecture/ui-navigation.md
status: stable
---

# BallisticSpec KMP + Native UI Migration Master Plan

This master plan operationalizes [ADR-011](../architecture/ADR-011-kmp-shared-logic-native-ui.md): **Shared KMP Core + Native UI (Android Jetpack Compose + iOS SwiftUI/TCA) with Metro DI**, targeting Android and iOS only.[^adr-011]

## 1. Architectural Direction

- **Shared KMP Core:** `:core:*`, `:feature:*:domain`, and the future `:app:shared` umbrella module own models, unit conversions, ballistics/WEZ/DSP math, Room KMP v14 persistence, Ktor networking, hardware port interfaces, domain repositories, use cases, and localization keys.
- **Native UI per Platform (no Compose Multiplatform UI):**
  - **Android (`:app:androidApp`):** Retains Jetpack Compose, Material 3, Navigation3 ([ADR-007](../architecture/ADR-007-navigation3-architecture.md)), `:core:designsystem`, `:core:ui`, `:feature:*:impl`, and Android `strings.xml`.
  - **iOS (`app/iosApp`):** Uses native SwiftUI + The Composable Architecture (TCA: `@Reducer`, `State`, `Action`, `Effect`, `@Dependency`) backed by an `:app:shared` XCFramework exported with Touchlab SKIE and `Localizable.xcstrings`.
- **Dependency Injection:** Migrates from Koin `4.2.2` to **Metro** (`dev.zacsweers.metro`) in [Phase 2](phase-2-metro-di-migration.md) so Android (`AndroidAppGraph`) and iOS (`IosAppGraph`) share one compile-time verified graph.
- **Explicit Exclusions:** No desktop (`jvm` UI), web (`wasmJs`/`js`), Ktor backend, or single monolithic `:app:shared` UI module; existing `:feature:<name>:{api,domain,impl}` boundaries remain enforced.

## 2. Baseline Snapshot (Starting State)

- **Modules:** 34 declared Gradle modules in [settings.gradle.kts](../../settings.gradle.kts):[^settings-gradle]
  - **14 KMP modules** (declaring Android + `iosArm64` + `iosSimulatorArm64`): `:core:model`, `:core:units`, `:core:ballistics-math`, `:core:preferences-model`, `:core:preferences-domain`, `:core:preferences-data`, `:core:localization`, `:core:hardware-ports`, `:core:domain`, `:core:database`, `:core:network`, `:feature:hitfactor:domain`, `:feature:shottimer:domain`, `:feature:settings:presentation`.
  - **20 Android-only modules:** `:app`, `:core:common`, `:core:data`, `:core:designsystem`, `:core:ui`, `:core:navigation`, and all 7 `:feature:*:api` + `:feature:*:impl` pairs.
- **Toolchain ([libs.versions.toml](../../gradle/libs.versions.toml)):** Kotlin `2.4.21`, AGP `9.5.3`, KSP `2.3.14`, Room `2.8.5`, Ktor `3.5.2`, DataStore `1.3.0`, Okio `3.18.1`, Compose BOM `2026.11.01`, Navigation3 `1.2.2`, Metro `1.6.1`.[^libs-catalog]
- **Host Reality:** Active development runs on **Windows without a Mac**. Phases P0a–P2 are designed and verified via Windows/Linux builds and `.klib` cross-compilation (`android_ci.yml`); Phases P3–P5 require a macOS host for Xcode, SKIE, framework linking, and simulator/device runs.[^android-ci]

## 3. Target Repository Layout

```text
BallisticSpec/
├── build-logic/                 # (P0b) Convention plugins + catalog SDK alignment
├── app/
│   ├── androidApp/              # (P1) Android Application, MainActivity, Nav3 host, Service
│   ├── shared/                  # (P1) KMP umbrella module + Metro SharedAppGraph/IosAppGraph (P2)
│   └── iosApp/                  # (P3, macOS) Xcode project + SwiftUI/TCA package + SKIE consumer
├── core/                        # KMP core modules + Android-only UI modules (:designsystem, :ui, :navigation, :common)
└── feature/<name>/              # :api (Android Nav3), :domain (KMP logic), :impl (Android Compose UI)
```

## 4. Phase Dependency Graph

```mermaid
flowchart LR
    P0a["P0a: iOS KSP & CI klib Gate (Windows/Linux)"] --> P0b["P0b: build-logic Conventions (Windows/Linux)"]
    P0b --> P1["P1: KMP Domain & app/androidApp + app/shared Split (Windows/Linux)"]
    P1 --> P2["P2: Koin to Metro DI Migration (Windows/Linux)"]
    P2 --> P3["P3: iosApp, SKIE & TCA Foundations (macOS Required)"]
    P3 --> P4["P4: iOS TCA Features & Hardware Adapters (macOS Required)"]
    P4 --> P5["P5: Docs, Tooling & iOS Release Readiness (Mixed)"]
```

## 5. Phase Index

| Phase | Plan | Host Required | Primary Outcome | Est. PRs | Status |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **P0a** | [Phase 0a: iOS Compilation Gate](phase-0a-ios-compilation-gate.md) | Windows / Linux | Unconditional iOS Room KSP, `.klib` CI step, ADR-011 | 1 | Merged ([PR #17](https://github.com/ikwost/Ballistics/pull/17)) |
| **P0b** | [Phase 0b: build-logic Conventions](phase-0b-build-logic-conventions.md) | Windows / Linux | Shared Gradle convention plugins & catalog SDK versions | 3 | **Complete:** [PR #18](https://github.com/ikwost/Ballistics/pull/18) and [PR #19](https://github.com/ikwost/Ballistics/pull/19) merged; `bspec.metro` convention plugin completes `build-logic/` |
| **P1** | [Phase 1: KMP Domain & App Split](phase-1-kmp-domain-and-app-split.md) | Windows / Linux | Extract remaining domain logic; split `:app` into `:app:androidApp` + `:app:shared` | 7 | **Complete (Windows):** Core shell & settings ([PR #20](https://github.com/ikwost/Ballistics/pull/20)–[PR #22](https://github.com/ikwost/Ballistics/pull/22)) and TCA-ready domain slices ([PR #28](https://github.com/ikwost/Ballistics/pull/28)–[PR #30](https://github.com/ikwost/Ballistics/pull/30)) delivered |
| **P2** | [Phase 2: Metro DI Migration](phase-2-metro-di-migration.md) | Windows / Linux | Migrate 39 Koin call sites to Metro `SharedAppGraph` / `AndroidAppGraph` / `IosAppGraph` | 4 | **Complete:** Shared appearance ([PR #23](https://github.com/ikwost/Ballistics/pull/23)), P2.1 ([PR #24](https://github.com/ikwost/Ballistics/pull/24)), P2.2 ([PR #25](https://github.com/ikwost/Ballistics/pull/25)), P2.3 ([PR #26](https://github.com/ikwost/Ballistics/pull/26)), and P2.4 ([PR #27](https://github.com/ikwos/Ballistics/pull/27)) merged |
| **P3** | [Phase 3: iOS Host, SKIE & TCA Foundations](phase-3-ios-host-skie-and-tca-foundations.md) | **macOS** | Stand up `app/iosApp`, SKIE XCFramework, TCA `@Dependency` clients, `Localizable.xcstrings`, macOS CI | 2–3 | **Complete:** P3.1 ([PR #32](https://github.com/ikwost/Ballistics/pull/32)) + P3.2 (`Localizable.xcstrings` SSOT generator/parity + `LocalizedStringResource` resolver) delivered via GitHub Actions `macos-15` CI (`ios-gate`) |
| **P4** | [Phase 4: iOS TCA Features & Hardware Adapters](phase-4-ios-tca-features-and-hardware-adapters.md) | **macOS** | Build 7 SwiftUI/TCA features in 3 waves + 6 iOS hardware port adapters | 7–10 | **Complete (Code & CI):** All 7 SwiftUI/TCA features across Waves 1–3 (`HitFactor`, `Settings`, `Ballistics`, `Favorites` [PR #36](https://github.com/ikwost/Ballistics/pull/36), `MatchManagement` & `Sniper` [PR #37](https://github.com/ikwost/Ballistics/pull/37), `Target` & `ShotTimer` [PR #38](https://github.com/ikwost/Ballistics/pull/38)) and all 6 iOS hardware port adapters merged to `master`; physical iPhone hardware verification `NOT_RUN` |
| **P5** | [Phase 5: Docs, Tooling & iOS Release](phase-5-docs-tooling-and-ios-release.md) | Mixed | Sync OKF docs/skills/HTML guides, privacy manifest, App Store signing & release CI | 1–2 | **Complete (Code & CI):** Governance (`AGENTS.md`, `llms.txt`), OKF contracts & skills, `PrivacyInfo.xcprivacy`, `Info.plist` (`UIBackgroundModes: audio`), opaque `AppIcon`, backup exclusion audit, and `.github/workflows/ios_release.yml` (`ios-release-archive`) delivered; physical iPhone hardware & signed TestFlight upload remain `NOT_RUN` (no local Mac or App Store Connect credentials) |

## 6. Cross-Cutting Invariants & Delivery Gates

Every PR across Phases P0a–P5 must preserve these repository invariants:

1. **Database Schema Stability:** `TargetDatabase` remains at version `14`; exported schemas in `core/database/schemas/` (`9.json`–`14.json`) must remain byte-identical unless an explicit migration ADR/bump is separately authorized.
2. **Module Boundaries:** Production `:feature:*:impl` modules never import `com.eli.ballisticspec.data.*` or depend on `:core:data`, `:core:database`, `:core:network`, or `:core:preferences-data` ([verify_module_boundaries.ps1](../../scripts/agent/verify_module_boundaries.ps1)).
3. **Numeric & Unit Parity:** Canonical storage units (`yards`, `inches`, `grains`, legacy velocity tags) and `Locale.US` numeric formatting rules in `:core:units` remain intact ([unit-system.md](../architecture/unit-system.md)).
4. **Truthful Verification Reporting:** On Windows/Linux hosts, report iOS `.klib` cross-compilation results separately from `NOT_RUN` framework linking, Xcode builds, and simulator/device runtime. Never extrapolate Android host test passes to iOS runtime.
5. **Repository Delivery Flow:** Dedicated branch off `origin/master`, `& ./scripts/agent/verify_local.ps1` / `verify_docs.ps1`, and commit locally; before user-requested push/PR against `master`, run `doc-drift-audit` Stage A/B ([SKILL.md](../../.agents/skills/doc-drift-audit/SKILL.md)) and update `.github/change-selection.json` validated with `check_change_selection.py`.

## 7. Cross-Phase Risk Register

| Risk | Affected Phases | Mitigation | Re-Plan Trigger |
| :--- | :--- | :--- | :--- |
| Kotlin `2.4.21` plugin incompatibility with Metro or SKIE | P2, P3 | Pin compatible Metro (`1.6.x+`) and SKIE versions in `libs.versions.toml` before migrating code; verify compiler plugin smoke builds first. | Compiler plugin crashes or requires Kotlin toolchain downgrade. |
| `:app` rename breaks agent scripts, CI, and OKF tests | P1 | Ship tool/CI updates (`verify_docs.ps1`, `test_agent_tools.ps1`, `render_all_previews.ps1`, workflows) in the **exact same PR** as the module split. | `test_agent_tools.ps1` or `verify_docs.ps1` fails on path resolution. |
| Duplicate state machines between KMP presenters and TCA `@Reducer` | P1, P4 | Keep KMP domain stateless/repository-driven; re-evaluate `:feature:settings:presentation` so TCA reducers own iOS UI state directly. | Two-way state drift or awkward TCA binding layers. |
| Navigation3 `SavedStateHandle` & `ShotTimerService` wiring under Metro | P2 | Verify `CreationExtras`/`SavedStateHandle` injection for `TargetAnalysisViewModel` and service graph lookup early in P2.3. | `MainActivityLaunchRoutingTest` or `ShotTimerServiceLifecycleAndFocusTest` fails. |
| Deferred macOS verification accumulates silent iOS runtime bugs | P0a–P2 | Keep iOS `.klib` main & test cross-compilation green on every PR; validate first real iOS link immediately upon macOS availability in P3. | First macOS `linkDebugFrameworkIos*` uncovers `cinterop`/SQLite/memory errors. |

[^adr-011]: [ADR-011-kmp-shared-logic-native-ui.md](../architecture/ADR-011-kmp-shared-logic-native-ui.md).
[^settings-gradle]: [settings.gradle.kts](../../settings.gradle.kts).
[^libs-catalog]: [gradle/libs.versions.toml](../../gradle/libs.versions.toml).
[^android-ci]: [.github/workflows/android_ci.yml](../../.github/workflows/android_ci.yml).
