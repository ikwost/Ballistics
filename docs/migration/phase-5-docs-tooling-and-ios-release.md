---
type: Migration Plan
title: 'Phase 5: Documentation Parity, Tooling Sync, and iOS Release Readiness'
description: Aligns OKF documentation, HTML guides, agent skills, and iOS App Store/TestFlight release metadata and signing workflows upon migration completion.
tags: [migration, kmp, phase-5, docs, ios, release]
sources:
  - id: adr-011
    resource: ../architecture/ADR-011-kmp-shared-logic-native-ui.md
  - id: impl-status
    resource: ../architecture/implementation-status.md
  - id: agents-md
    resource: ../../AGENTS.md
  - id: llms-txt
    resource: ../../llms.txt
status: stable
---

# Phase 5: Documentation Parity, Tooling Sync & iOS Release Readiness

- **Parent Plan:** [Master Migration Plan](master-plan.md)
- **Depends On:** [Phase 4](phase-4-ios-tca-features-and-hardware-adapters.md)
- **Host Requirement:** Mixed (Windows/Linux for OKF/docs; macOS for TestFlight archive/signing)
- **Estimated Scope:** 1–2 PRs

## 1. Objective

Close the migration by synchronizing all repository governance files, OKF architecture/feature contracts, skills, and HTML guides with the final `app/androidApp` + `app/shared` + `app/iosApp` + Metro + SwiftUI/TCA codebase, and completing Apple App Store / TestFlight release readiness.

## 2. Documentation & Agent Tooling Sync

1. **Governance & Registry Files:**
   - Update [AGENTS.md](../../AGENTS.md) and [llms.txt](../../llms.txt) with the final module registry (`:app:androidApp`, `:app:shared`, `build-logic/`), Metro DI references, and iOS build/test commands.[^agents-md][^llms-txt]
   - Keep `AGENTS.md` within the byte budget (`AgentsMdMaxBytes = 22000` enforced by `verify_docs.ps1`).
2. **OKF Architecture & Feature Contracts:**
   - Update [data-layer.md](../architecture/data-layer.md), [mvi-architecture.md](../architecture/mvi-architecture.md), [ui-navigation.md](../architecture/ui-navigation.md), [implementation-status.md](../architecture/implementation-status.md), and `docs/features/*.md` where source paths or iOS behavior contracts changed.[^impl-status]
   - Audit and update [ADR-001](../architecture/ADR-001-mvi-architecture.md)–[ADR-010](../architecture/ADR-010-sniper-mode.md) links or superseding notes only where required (never silently rewrite accepted history).
   - Sync `.agents/skills/*/SKILL.md` (`mvi-architecture`, `data-layer`, `ui-navigation`, feature skills) and `docs/*.html` + `scripts/agent/html-guide-inventory.json`.
3. **Validation:** Run `& ./scripts/agent/verify_docs.ps1`, `& ./scripts/agent/test_agent_tools.ps1`, `doc-drift-audit`, and `check_change_selection.py`.

> [!NOTE]
> **Phase 5 Completion Scope:** Governance files ([AGENTS.md](../../AGENTS.md), [llms.txt](../../llms.txt)), OKF architecture contracts ([data-layer.md](../architecture/data-layer.md), [ui-navigation.md](../architecture/ui-navigation.md), [implementation-status.md](../architecture/implementation-status.md)), agent skills (`.agents/skills/ui-navigation/SKILL.md`, `.agents/skills/data-layer/SKILL.md`), iOS release metadata (`PrivacyInfo.xcprivacy`, `Info.plist` with `UIBackgroundModes: [audio]`, `Assets.xcassets/AppIcon.appiconset`, `project.yml`, `NSURLIsExcludedFromBackupKey` audit), and `.github/workflows/ios_release.yml` (`ios-release-archive` on `macos-15`) are implemented and verified in CI. Physical iPhone hardware verification (`CoreMotion`, `CoreBluetooth`, `VisionKit`, `AVAudioEngine`, background audio) and signed App Store Connect / TestFlight distribution (guarded by repository secrets) remain `NOT_RUN` due to the absence of local macOS hardware and signing credentials.

## 3. iOS App Store & TestFlight Release Checklist

1. **Privacy & Entitlements:**
   - Author `PrivacyInfo.xcprivacy` declaring required-reason APIs (file timestamps, user defaults / preferences, disk space) and non-tracking data practices.
   - Verify `Info.plist` usage descriptions: `NSCameraUsageDescription`, `NSPhotoLibraryUsageDescription`, `NSMicrophoneUsageDescription`, `NSBluetoothAlwaysUsageDescription`, `NSMotionUsageDescription`, `UIBackgroundModes` (`audio` for shot timer), and `CFBundleURLTypes` (`app`).
2. **Storage & Backup Hygiene:**
   - Mark local SQLite database and temporary target photo cache directories appropriately (`NSURLIsExcludedFromBackupKey` for scratch/temp caches; consistent backup behavior for `TargetDatabase`).
3. **Branding, Signing & Distribution:**
   - AppIcon asset catalog matching BallisticSpec visual identity and LaunchScreen storyboard/SwiftUI launch config.
   - Xcode Release configuration with automatic/CI-managed code signing (App Store Connect API key secrets, never committed to git).
   - Release CI workflow on `macos-latest` producing signed `.ipa` archives and TestFlight uploads alongside Android `.aab` builds.

## 4. Final Migration Acceptance Gates

- **Android:** `android_ci.yml` + `release_nightly.yml` (`:app:androidApp:lintDebug`, `:app:androidApp:assembleRelease` R8 smoke build, host + instrumentation tests) **PASS**.
- **iOS:** `ios-gate` (`:app:shared:linkReleaseFrameworkIosArm64`, `xcodebuild archive`, `swift test`, `:app:shared:iosSimulatorArm64Test`) **PASS**.
- **Boundaries & Localization:** `verify_module_boundaries.ps1 -RequireAppleGraphs`, `verify_strings.ps1`, and Android/iOS string parity checks **PASS**.
- **OKF & Drift:** `verify_docs.ps1` **PASS** with zero errors/warnings.

[^adr-011]: [ADR-011-kmp-shared-logic-native-ui.md](../architecture/ADR-011-kmp-shared-logic-native-ui.md).
[^impl-status]: [implementation-status.md](../architecture/implementation-status.md).
[^agents-md]: [AGENTS.md](../../AGENTS.md).
[^llms-txt]: [llms.txt](../../llms.txt).
