---
type: Migration Phase
title: KMP phase 0 — Qualify the toolchain and Android baseline
description: Establishes the documented toolchain decision and tests the exact combination with an Android consumer and both Apple targets.
tags: [migration, kotlin-multiplatform, gradle, verification]
sources:
  - resource: kmp-migration-plan.md
  - resource: ../../gradle/libs.versions.toml
  - resource: ../../gradle/wrapper/gradle-wrapper.properties
  - resource: ../../app/build.gradle.kts
  - resource: ../../core/data/build.gradle.kts
  - resource: ../agent-workflows.md
status: draft
---

# Phase 0 — Qualify the toolchain and Android baseline

[Master plan](kmp-migration-plan.md) · [Next phase](kmp-migration-phase-01-model.md)

## Goal and archive guidance

Produce a reproducible Android reference and decide whether one candidate toolchain can support the existing app and both Kotlin/Native targets. `android/migrate-from-android` lines 44–144 and 146–202 sequence dependency inventory and environment preparation. `android/multiplatform-project-agp-9-migration` lines 4–32 and 223–273 separate the app from the Android-KMP library. `common/multiplatform-compatibility-guide` lines 22–37 and 57–75, with `common/_upstream/kotlin-multiplatform-dev-docs/v.list` lines 30–37, supply the compatibility row and current Android DSL. `common/quickstart` distinguishes development hosts from the macOS/Xcode requirement. [Archive compatibility guide](https://kotlinlang.org/docs/multiplatform/multiplatform-compatibility-guide.html) · [Android SDK level support](https://developer.android.com/studio/releases#api-level-support)

## Preconditions and decision record

- Capture reference `HEAD`, `origin/master`, and the relevant checkout state on the host. The reviewed reference is `b3dd7cbfd6adea2e8df0bb660c796d24deae3378`. Use a task worktree for all qualification modifications and keep it isolated from the reference evidence.
- Use the wrapper and its distribution checksum, JDK 21, SDK platform `android-37.1`, and existing minimum, target and compile SDK settings. Record the installed SDK package revision. Run the Apple probes on Apple Silicon with Xcode 26.4 from the archive row, record `xcode-select` and `xcodebuild` output, and verify the installed simulator runtime. The combined Gradle checkout also configures Android projects on macOS, so install or configure the qualified Android SDK there through the normal environment setup.
- Record two fields for each tuple. **Documented support** gives the vendor range and independent dependency limitations. **Candidate behavior** gives actual build, test and link evidence. A project owner can accept an out-of-matrix combination for a specific revision and duration after the full pilot. The exception records its scope, CI coverage and upgrade/requalification trigger.

| Tuple to evaluate | Documented outcome and selection rule |
| --- | --- |
| Reference AGP `9.5.3`, Gradle `9.9.2`, KGP `2.4.21` | Capture current Android results. Both AGP and Gradle exceed the archive's fully supported KMP range. Keep the pins for the reference. Require the real integration probe and owner disposition before using this tuple for the migration. |
| Requested AGP `9.5.2` with KGP `2.4.21` | Changing only the AGP patch leaves the vendor compatibility question open. Google lists Gradle `9.6.0` as the AGP 9.5 minimum. A Gradle downgrade to the KGP range cannot bring AGP 9.5 into that range. |
| Candidate AGP `9.3.1`, Gradle `9.7.0`, KGP `2.4.21` | SDK `37.1` requires AGP `9.3.1` and Kotlin `2.4.21` lists it as the maximum. Gradle `9.7.0` is within both documented ranges. Probe AAR metadata, current Android plugins, and the full app before proposing a version change. |
| Koin compiler `1.2.3`, KSP `2.3.14`, Compose and serialization compiler plugins | Independently verify resolved versions and Android compilation. Koin compiler `1.2.3` lists Kotlin verification through `2.4.20`. KSP's exact compiler behavior is a pilot check. Avoid catalog reductions or compiler bypasses inside the migration. |

[AGP 9.3 compatibility](https://developer.android.com/build/releases/agp-9-3-0-release-notes#compatibility) · [AGP 9.5 compatibility](https://developer.android.com/build/releases/agp-9-5-0-release-notes#compatibility) · [Koin compiler 1.2.3 release](https://github.com/InsertKoinIO/koin-compiler-plugin/releases/tag/1.2.3) · [KSP 2.3.14 release](https://github.com/google/ksp/releases/tag/2.3.14)

## Work order and files

Proposed pilot files include the app consumer test at this path.

```text
app/src/test/java/probe/AndroidProbeConsumptionTest.kt
```

1. Run the [mandatory Android gate](kmp-migration-plan.md#mandatory-android-gate-for-every-phase) and resolved module boundaries on the reference before making a pilot change. Save the APK, merged manifest, resource and Room schema checks, named report records, and the app's debug/release dependency evidence. Capture device and preview baselines for Settings and app launch. Choose observable assertions and a performance comparison protocol before running the candidate.
2. In the pilot worktree, add `kotlin-multiplatform` and `android-kotlin-multiplatform-library` version-catalog aliases using `version.ref = "kotlin"` and `version.ref = "agp"`. Declare each root alias `apply false`. Include a disposable `:kmp-probe` project in `settings.gradle.kts`. Use the existing `pluginManagement` and dependency repositories and record actual marker resolution.
3. Create `kmp-probe/build.gradle.kts` with the paired plugins, serialization plugin, SDK `release(37) { minorApiLevel = 1 }`, `minSdk = 26`, unique namespace, JVM 21, opt-in Android host tests, and both iOS targets. Add one common serializable fixture with a fixed JSON test and the `kotlin("test")` dependency. Add a synthetic Android resource and a minimal manifest under `src/androidMain/`. In the pilot only, add `implementation(project(":kmp-probe"))` in `app/build.gradle.kts`. Add `AndroidProbeConsumptionTest` to resolve one probe class and resource from the app's merged resources. This proves a real consumer edge as well as library assembly. Follow `android/multiplatform-integrate-in-existing-app` lines 64–118 and `common/multiplatform-publish-lib-setup` lines 159–218. [Android-KMP plugin and tests](https://developer.android.com/kotlin/multiplatform/plugin)
4. Keep the same root KGP version reference for KMP, the Compose compiler and serialization. Check effective KGP in root/app/probe build environments and compiler diagnostics. Google's built-in Kotlin guide describes alignment from the root declaration. Preserve `:app` built-in Kotlin and `:core:data` KSP/Room. Inspect compile output for plugin incompatibilities and confirm that the runtime DI checks execute. Capture fresh compilation and a second incremental build after a small probe-source change. Retain the repository's configuration-cache settings and record reuse or any failure. [Built-in Kotlin version selection](https://developer.android.com/build/migrate-to-built-in-kotlin#choose-a-kotlin-gradle-plugin-version)
5. Configure `binaries.framework` for the probe's two Apple targets using `common/multiplatform-build-native-binaries`. Compile and link both targets on macOS. Run a named simulator test, verify its test selector and report path, and record SDK, architecture, platform variant and header. Check that the repository's Android build also configures successfully on this combined checkout.
6. Produce the signed-off toolchain record before Phase 1. If the alternative tuple is selected, treat actual catalog or wrapper changes as an independently reviewed implementation candidate with the full Android gate. Preserve the reference pin evidence and the qualification worktree identity.

## Commands and target evidence

The repository commands below use existing entry points. `:kmp-probe` and the `probe.KmpProbeTest` class are created in the qualification worktree. Discover its task inventory before claiming a task exists. The conventional test runner has legacy-only routing at this point, so the qualification probe uses its Gradle tasks directly.

```powershell
& .\gradlew.bat --version
& .\gradlew.bat buildEnvironment :app:buildEnvironment :kmp-probe:buildEnvironment --console=plain
& .\gradlew.bat :kmp-probe:tasks --all --console=plain
& .\gradlew.bat :kmp-probe:testAndroidHostTest --tests 'probe.KmpProbeTest' --console=plain
& .\gradlew.bat :app:checkDebugAarMetadata :app:assembleDebug --console=plain
& .\scripts\agent\run_test.ps1 -Module :app -Class 'probe.AndroidProbeConsumptionTest' -q
& .\gradlew.bat :app:lintDebug :app:assembleRelease --console=plain
& .\scripts\agent\verify_module_boundaries.ps1
```

```bash
xcode-select -p
xcodebuild -version
xcrun simctl list devices available
./gradlew :kmp-probe:tasks --all --console=plain
./gradlew :kmp-probe:compileKotlinIosArm64 :kmp-probe:compileKotlinIosSimulatorArm64 --console=plain
./gradlew :kmp-probe:linkDebugFrameworkIosArm64 :kmp-probe:linkDebugFrameworkIosSimulatorArm64 --console=plain
./gradlew :kmp-probe:iosSimulatorArm64Test --tests 'probe.KmpProbeTest' --console=plain
```

Check `help --task` on the selected simulator test task during qualification and verify filtering with both a known class and a deliberate no-match. If the candidate task cannot filter as shown, use a targeted Kotlin Native test run configured through the archive-test DSL and require the same named-case evidence before Phase 1. The Kotlin 2.4.21 implementation uses its own test-filter layer and can accept a no-match without failing. An XML report containing the named assertions or equivalent attributable test output is required. [Kotlin Native test implementation](https://github.com/JetBrains/kotlin/blob/v2.4.21/libraries/tools/kotlin-gradle-plugin/src/common/kotlin/org/jetbrains/kotlin/gradle/targets/native/tasks/KotlinNativeTest.kt) · [Kotlin test DSL](https://kotlinlang.org/docs/multiplatform/multiplatform-dsl-reference.html)

## Invariants, exit, and rollback

- Preserve app ID, namespace, application configuration, Android SDK floor, existing Gradle and CI behavior, and the historical schema identity. Keep `android.enableLegacyVariantApi`, Kotlin built-in opt-outs, and unsupported SDK suppression out of the candidate. Synthetic probe resources must have unique names.
- Exit only when the reference Android gate is green, the integrated candidate passes the same gate, Android consumes the AAR, both Apple targets compile/link, the named simulator test executes, and the toolchain support disposition is recorded. Store reports and the lockable catalog/wrapper identity in the phase evidence directory.
- Stop on an unavailable admissible tuple, unresolved AAR metadata, or failed target. Preserve the baseline and first failing logs. Revert or retire disposable pilot commits without resetting the user's worktree or touching app data.
