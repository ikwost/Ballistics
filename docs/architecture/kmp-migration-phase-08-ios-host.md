---
type: Migration Phase
title: KMP phase 8 — Verify the SwiftUI host and release handoff
description: Proves a native settings consumer can compile, persist, localize, and shut down through the packaged framework while Android retains baseline behavior.
tags: [migration, kotlin-multiplatform, swiftui, verification]
sources:
  - resource: kmp-migration-plan.md
  - resource: kmp-migration-phase-07-framework.md
  - resource: ../../.github/workflows/android_ci.yml
  - resource: ../../.github/workflows/release_nightly.yml
  - resource: ../../.github/workflows/verify_docs.yml
  - resource: ../agent-workflows.md
status: draft
---

# Phase 8 — Verify the SwiftUI host and release handoff

[Master plan](kmp-migration-plan.md) · [Previous phase](kmp-migration-phase-07-framework.md)

## Goal and archive guidance

Prove a native SwiftUI host imports and uses the packaged settings API. `ios/multiplatform-ios-integration-overview` lines 8–44 supplies the delivery choice. `ios/multiplatform-direct-integration` lines 49–111 gives the Xcode build phase. `ios/multiplatform-spm-local-integration` lines 75–105 applies if local Swift package targets need Kotlin. `ios/multiplatform-spm-export` lines 61–113, 147–178, and 236–302 supplies the framework assembly and remote package steps. `ios/multiplatform-privacy-manifest` lines 33–97 covers privacy manifest inventory and bundling. `common/github-actions-for-kmp` lines 139–181 models a separate macOS simulator job. [Direct integration](https://kotlinlang.org/docs/multiplatform/multiplatform-direct-integration.html) · [SwiftPM local integration](https://kotlinlang.org/docs/multiplatform/multiplatform-spm-local-integration.html) · [SwiftPM binary export](https://kotlinlang.org/docs/multiplatform/multiplatform-spm-export.html)

## Preconditions

Both `:shared` Apple targets compile and link. The public headers match the reviewed boundary. Use Apple Silicon, the qualified Xcode and installed simulator runtime, JDK 21, and the qualified SDK and Gradle setup. The smoke target's minimum iOS version is at least 17 for SwiftUI Observation, raised if an adopted dependency requires it. Verify the actual deployment floor in the Xcode settings and linked artifact. [Apple SwiftUI Observation](https://developer.apple.com/documentation/swiftui/migrating-from-the-observable-object-protocol-to-the-observable-macro)

## Work order and files

1. Add the sibling Xcode project `iosApp/BallisticSpecSettingsSmoke.xcodeproj` with a shared `BallisticSpecSettingsSmoke` scheme, a native app target, and unit and UI test targets. Add `SettingsSmokeApp.swift`, `SettingsScreen.swift`, `SettingsObservable.swift`, `SettingsStrings.swift`, and `Localizable.xcstrings` to the application target. The host manages settings, local filesystem ownership, and language resolution only. It has no hardware service bindings.
2. Have the Swift app owner obtain an absolute Application Support directory using `FileManager`, create it where appropriate, and call the `Shared` façade once. Present the native screen and share the app owner across its scenes. Keep UIKit/SwiftUI and `Bundle` resolution on the Swift side. In tests inject an isolated Application Support directory or scoped test fixture. Release the screen session on dismissal and the repository owner during explicit teardown.
3. Integrate the framework through Xcode's direct build phase below. Verify the generated `.framework`, module map, header and linker inputs using the pinned Kotlin Gradle plugin and `xcodebuild -showBuildSettings`. Use the archive's documented override to prevent duplicate IDE-managed Gradle invocation. The task consumes Xcode context and is exercised from Xcode.
4. Implement observation on the main actor. Copy each Kotlin callback snapshot into an immutable Swift value before using it across isolation boundaries. A SwiftUI `.task` may consume an `AsyncStream` with newest-state buffering. Keep pending message identity in the delivered state until acknowledged so state coalescing preserves it. Finish the stream and cancel the Kotlin token and session when the view is canceled. Reject late callbacks using the subscription identity. Test app-owner and session ownership separately. `common/multiplatform-upgrade-app` lines 488–506 and `ios/kmp-for-ios` lines 190–206 discuss optional interop libraries. The selected settings bridge uses explicit observation and no SKIE dependency.
5. Resolve `StringKey` stable codes through the Phase 2 catalog mapping. Use an exhaustive mapping to literal keys or an explicit runtime lookup table. Keep `SYSTEM` as use of the host's effective locale. For an explicit override, select the intended localization bundle and resolved layout direction. SwiftUI's environment locale handles locale-aware APIs, while the bundle resolver selects preformatted strings separately. Include script, regional, unsupported language, missing-key and RTL fixtures. Do not rewrite a preference just because its current message falls back.
6. Add `.github/workflows/kmp_ios.yml` with the repository's supported PR branch/required-check policy and runner identity. Use explicit Apple Silicon/macOS/Xcode selection. Include `shared/`, `iosApp/`, affected `core/` and `feature/settings/` paths, Gradle build files, and workflow changes. Have the Android CI select changes to the shared Android graph and run each named KMP host test and its existing app gates. Retain reports from both source layouts. Use the existing Android release workflow for lint/R8. Keep the macOS job's simulator test, Apple device link and binary packaging evidence distinct.
7. Update `llms.txt`, the repository architecture inventory and scoped documentation contracts after the implementation is verified. Keep these draft phase files and their historical support decisions attached to their candidate. Apply the repository change-selection algorithm to the complete migration diff and retain a result per phase.

## Xcode direct integration

Place the script before Compile Sources in the app target. Turn off **Based on dependency analysis** and set **User Script Sandboxing** to `No` for that target as required by the archive. Set `KOTLIN_FRAMEWORK_BUILD_TYPE` to `Debug` or `Release` for custom configuration names. Confirm `FRAMEWORK_SEARCH_PATHS` includes `$(inherited)` and the generated framework location under `$(SRCROOT)/../shared/build/xcode-frameworks/$(CONFIGURATION)/$(SDK_NAME)` for the checked-in sibling layout. The exact resolved product path and linker search path should agree in Xcode logs.

```sh
set -eu
if [ "${OVERRIDE_KOTLIN_BUILD_IDE_SUPPORTED:-}" = "YES" ]; then
    exit 0
fi
cd "$SRCROOT/.."
./gradlew :shared:embedAndSignAppleFrameworkForXcode
```

For Kotlin `2.4.21` and a static framework, the task graph assembles the selected framework and provisions Xcode's product linkage. The actual embed/sign action is for dynamic frameworks. Verify the static framework at link time and the app at runtime. If a distributed static framework carries resources, review Xcode's resource-bearing static bundle behavior and inspect the delivered archive. [Kotlin 2.4.21 Xcode task implementation](https://github.com/JetBrains/kotlin/blob/v2.4.21/libraries/tools/kotlin-gradle-plugin/src/common/kotlin/org/jetbrains/kotlin/gradle/plugin/mpp/apple/AppleXcodeTasks.kt#L234-L290) · [Apple static framework resources](https://developer.apple.com/documentation/xcode/creating-a-static-framework)

| Selected path | Inputs | Exit evidence |
| --- | --- | --- |
| Direct Xcode integration | One monorepo app target and the static `:shared` framework | Xcode builds the selected slice from source. Swift imports `Shared`. Runtime tests exercise the public contract. |
| Local SwiftPM if Swift package targets later require Kotlin | Static framework plus Build pre-action with settings from the app target | The Xcode scheme's package builds observe the prepared framework. The archive describes this in Xcode's environment. |
| Binary SwiftPM if distribution is chosen | Two-slice XCFramework, immutable HTTPS ZIP and checksum, explicit manually authored `Package.swift` | An independent consumer fetches and builds the binary without the source checkout. Manifest autogeneration in the archive depends on the later SwiftPM-import compiler feature. |

## Commands and execution evidence

Run the [mandatory Android gate](kmp-migration-plan.md#mandatory-android-gate-for-every-phase), Android Settings instrumentation, and resolved graph. Run `:app:lintDebug` and `:app:assembleRelease` from the qualified Android environment with the repository's existing release smoke configuration. Compare launch timing and relevant UI/render outcomes on the baseline and final staged candidates, using the same devices, app starting state, text scales and locale selections. Keep measured results and visual and runtime pass/fail separate.

```bash
xcodebuild -version
xcodebuild -list -project iosApp/BallisticSpecSettingsSmoke.xcodeproj
xcodebuild -showdestinations \
  -project iosApp/BallisticSpecSettingsSmoke.xcodeproj \
  -scheme BallisticSpecSettingsSmoke
xcrun simctl list devices available

xcodebuild build \
  -project iosApp/BallisticSpecSettingsSmoke.xcodeproj \
  -scheme BallisticSpecSettingsSmoke \
  -configuration Debug \
  -sdk iphonesimulator \
  -destination 'generic/platform=iOS Simulator' \
  -derivedDataPath build/ios-smoke \
  CODE_SIGNING_ALLOWED=NO

: "${KMP_SMOKE_SIMULATOR_UDID:?Use an available destination ID from Xcode}"
xcodebuild test \
  -project iosApp/BallisticSpecSettingsSmoke.xcodeproj \
  -scheme BallisticSpecSettingsSmoke \
  -configuration Debug \
  -destination "id=$KMP_SMOKE_SIMULATOR_UDID" \
  -derivedDataPath build/ios-smoke \
  -resultBundlePath build/ios-smoke-settings.xcresult \
  -only-testing:BallisticSpecSettingsSmokeTests \
  -only-testing:BallisticSpecSettingsSmokeUITests \
  CODE_SIGNING_ALLOWED=NO
```

Choose a fresh result bundle path for each repeated test invocation. Record the expected unit and UI target names in the checked-in scheme. Require executed assertions for app startup, language/theme writes, committed updates after reopen, fallback and RTL, failed write display, message acknowledgement, canceled observation, and fresh screen state after recreation. Verify XCTest locale selection using `-AppleLanguages` and `-AppleLocale` from `common/compose-localization-tests` lines 24–34 and the independent explicit in-app language override. Rerun the named portable simulator suites listed in Phases 1–7 on the final candidate.

## XCFramework, SwiftPM and privacy handoff

```bash
./gradlew :shared:assembleSharedReleaseXCFramework --console=plain
cd shared/build/XCFrameworks/release
plutil -p Shared.xcframework/Info.plist
ditto -c -k --keepParent Shared.xcframework Shared.xcframework.zip
swift package compute-checksum Shared.xcframework.zip
```

- Inspect `AvailableLibraries` and each `SupportedPlatformVariant` and architecture. Require iOS arm64 device and iOS arm64 simulator entries. Inspect headers and module maps from both slices and build an independent Xcode consumer using the packaged framework as its only Kotlin input. Record the exact archive hash and both build results.
- If selecting remote SwiftPM, publish the selected ZIP under an immutable release URL and set `binaryTarget(name: "Shared", url: ..., checksum: ...)` in the authored package manifest. Run `swift package reset` and `swift package show-dependencies --format json` from the separate consumer package. Verify the resolved binary and Xcode import. Use a fresh environment so the source-built framework cannot satisfy the consumer by accident. Publishing is a separate authorized release action.
- Inventory actual data collection, tracking domains and required-reason APIs for the host and linked SDKs. Use app resource membership for the app manifest and the qualified archive plugin when embedding a required framework manifest. Inspect the final `.app/PrivacyInfo.xcprivacy` and applicable `.framework/PrivacyInfo.xcprivacy` in each distribution slice and the signed archive. The unsigned simulator check and signed archive evidence serve different gates. [Apple privacy manifest placement](https://developer.apple.com/documentation/bundleresources/adding-a-privacy-manifest-to-your-app-or-third-party-sdk) · [Archive privacy guidance](https://kotlinlang.org/docs/multiplatform/multiplatform-privacy-manifest.html)

## Exit and rollback

Exit after the final integration candidate passes the Android and macOS gates, both framework slices and the independent Swift consumer are proved, the baseline comparison has reviewed evidence, and repository documentation and PR gates are complete. Report any signed archive or optional remote-distribution work at its actual deadline with its actual status. If the native host fails, revert its Xcode and CI changes independently of Android. If Android fails, retain the distinct baseline and candidate evidence and revert the earliest affected migration commit and its dependent changes. Do not clear or replace existing app data to recover a test.
