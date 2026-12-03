# Migration

## Migration Plan

* [BallisticSpec KMP + Native UI (Compose & iOS TCA) Migration Master Plan](master-plan.md) - Coordinates the multi-phase migration to a shared Kotlin Multiplatform core with native Android Jetpack Compose and iOS SwiftUI/TCA UIs and Metro compile-time DI.
* [Phase 0a: iOS Room KSP and Cross-Compilation CI Gate](phase-0a-ios-compilation-gate.md) - Enables unconditional Room KSP code generation for iOS targets and enforces iOS klib cross-compilation in Android CI without requiring a macOS host.
* [Phase 0b: build-logic Convention Plugins and Catalog SDK Alignment](phase-0b-build-logic-conventions.md) - Centralizes duplicated Android SDK versions, JVM toolchains, KMP target declarations, and Compose compiler settings across all modules via a build-logic composite build.
* [Phase 1: KMP Domain Completion and App Shell Split](phase-1-kmp-domain-and-app-split.md) - Completes KMP extraction of remaining feature domain logic and user settings persistence, and splits :app into :app:androidApp and the umbrella KMP :app:shared module.
* [Phase 2: Koin to Metro Compile-Time DI Migration](phase-2-metro-di-migration.md) - Replaces Koin 4.2.2 across shared KMP and Android modules with Metro compile-time dependency injection graphs for AndroidAppGraph and IosAppGraph.
* [Phase 3: iOS Host, SKIE Export, and TCA Foundations](phase-3-ios-host-skie-and-tca-foundations.md) - Creates the Xcode iOS host, configures Touchlab SKIE XCFramework export from :app:shared, bridges Metro IosAppGraph into TCA dependencies, and adds macOS CI.
* [Phase 4: iOS SwiftUI/TCA Features and Hardware Port Adapters](phase-4-ios-tca-features-and-hardware-adapters.md) - Implements all 7 iOS SwiftUI/TCA feature modules in three waves alongside Swift and iosMain implementations of the 6 :core:hardware-ports contracts.
* [Phase 5: Documentation Parity, Tooling Sync, and iOS Release Readiness](phase-5-docs-tooling-and-ios-release.md) - Aligns OKF documentation, HTML guides, agent skills, and iOS App Store/TestFlight release metadata and signing workflows upon migration completion.
