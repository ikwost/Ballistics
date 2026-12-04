---
type: Architecture Guide
title: UI navigation
description: Describes Navigation3 destinations, deep links, back behavior, and feature handoffs.
tags: [architecture, navigation]
sources:
  - id: deep-link-resolver
    resource: ../../app/androidApp/src/main/java/com/eli/ballisticspec/ui/navigation/AppScreenNavigation.kt
  - resource: ../../core/navigation/src/main/java/com/eli/ballisticspec/core/navigation/AppNavigator.kt
  - id: manifest-browsable
    resource: ../../app/androidApp/src/main/AndroidManifest.xml
  - resource: ../../app/androidApp/src/main/java/com/eli/ballisticspec/MainActivity.kt
  - resource: ../../app/androidApp/src/main/java/com/eli/ballisticspec/ui/components/navigation/AppNavigationDrawer.kt
  - resource: ../../feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/AddProfileScreen.kt
  - resource: ../../feature/favorites/api/src/main/java/com/eli/ballisticspec/feature/favorites/api/FavoritesRoute.kt
  - resource: ../../core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/theme/BallisticNightVisionColorScheme.kt
  - resource: ../../app/iosApp/Packages/BallisticSpecIOS/Sources/BallisticSpecClients/DeepLinkParser.swift
  - resource: ../../app/iosApp/Packages/BallisticSpecIOS/Sources/BallisticSpecAppFeature/AppFeature.swift
  - resource: ../../scripts/agent/verify_docs.ps1
status: stable
---

# UI navigation

- **Cold-Start Launch Screen & Root Navigation:**
  - `MainActivity` waits for the first non-null `UserSettings` emission before composing `AppScreenNavigation`, computes `configuredRoot = userSettings.startScreen.toNavKey()` once, and resolves `startDestination = MainActivityViewModel.resolveStartDestination(intent, userSettings.startScreen)` so explicit deep links (`AppDestinations.fromIntentOrNull`) always route directly to their target screen while normal launcher or unknown intents open the configured `AppStartScreen` (`TargetAnalysis`, `BallisticTable`, `ShotTimer`, `HitFactor`, `SniperMode`, `MatchManagement`, or `Favorites`). Subsequent in-session changes to `startScreen` in Settings do not reset the active back stack.
  - `navigateDrawerRoute` and `navigateTopLevel` anchor to `rootDestination`, all back callbacks guard `if (backStack.size > 1) backStack.removeLastOrNull()`, and all seven main feature screens expose `onOpenDrawer` in `BallisticSpecTopAppBar` / `SniperHudTopAppBar` when `backStack.size <= 1` (`onNavigateBack = null` at root) and `onNavigateBack` when `backStack.size > 1` (with `HitFactorContent` hiding its bottom Done button when `onNavigateBack == null`).
- **Navigation3 Assembly & ViewModel Scoping ([ADR-007](ADR-007-navigation3-architecture.md), [MVI boundaries](mvi-architecture.md), `APP-16`):**
  - `:app:androidApp` owns `NavDisplay`, `entryProvider`, and the saved back stack using serializable `NavKey` destinations implementing `AppDestination` (`AppNavigator.goTo(destination: AppDestination)`).
  - `NavDisplay` wires `rememberSaveableStateHolderNavEntryDecorator()` plus a local pass-through `rememberViewModelStoreNavEntryDecorator()` shim (`AppScreenNavigation.kt`) re-providing the Activity `LocalViewModelStoreOwner`. `BallisticTableViewModel` resolves lazily inside `entry<AppDestinations.BallisticTable>`, `TargetAnalysisViewModel` resolves eagerly at root, and `AddProfileScreen` keys `metroViewModel(key = ...)` by profile ID; all ViewModels remain Activity-scoped in effect until true per-entry `ViewModelStore` scoping is implemented (`APP-16`).
  - The navigation drawer closes via legacy `androidx.activity.compose.BackHandler`. `navigateDrawerRoute` preserves non-`rootDestination` callers on `backStack` when opening [Favorites](../features/favorites-profiles.md) so `FavoritesRoute.onProfileApplied` or Back returns directly to the calling screen (such as [Sniper Mode](../features/sniper-mode.md)), while other drawer selections clear back to `rootDestination` via `navigateTopLevel`. `NavDisplay` handles predictive pop transitions, `MainActivity` applies app-wide `BallisticSpecTheme` (`ThemeMode.NIGHT_VISION` + `NightVisionColor` via `BallisticNightVisionColorScheme` and `enableEdgeToEdge` dark-bar detection, [Design System](design-system.md)), and `AppScreenNavigation` applies an `80.dp` bottom inset to `BallisticSnackbarHost` when `SniperMode` is active (verify predictive-back, modal, dirty-form, and picker behavior on a device before changing gestures).
- **Deep Link Contract & Resolver Grammar (`APP-20`):**
  - `MainActivity` exports a `BROWSABLE` intent filter for the generic `app` scheme, so routes remain strictly navigation-only and ignore intent extras.[^manifest-browsable]
  - `AppDestinations.fromIntentOrNull` matches raw `dataString` against 24 exact spellings (`app://token` and `app://token/` for `ballistics`, `target`, `timer`, `shottimer`, `hitfactor`, `scoring`, `sniper`, `favorites`, `profiles`, `settings`, `match`, `matches`; the 8 URIs in [AGENTS.md](../../AGENTS.md) are canonical examples, including `app://match` for [Match Management](../features/match-management.md)).[^deep-link-resolver]
  - Rejects case variants, whitespace, foreign schemes, userinfo, ports, non-root paths, backslashes, percent encodings, opaque URIs, and queries/fragments without normalization. Unmatched/null input returns `null` (`fromIntent(intent, fallback)` defaults to `TargetAnalysis` and is parameterized with `startScreen.toNavKey()` during cold start; active unknown intents emit no navigation event; `hitfactor`/`scoring` construct default Hit Factor payloads).
  - `verify_docs.ps1` parses the restricted one-line `when (data)` literal grammar and `else -> null` fallback statically; `MainActivityViewModelTest` tests resolver/event logic only, not OS intent delivery or warm start.
- **Cross-Feature Route Handoffs (`APP-11`, `APP-12`):**
  - **Match Management -> Sniper Mode (`APP-12`):** Canonical handoff owner alongside [Match Management](../features/match-management.md). `onLoadStageIntoSniperHud` records `pendingMatchStageTargets` with a monotonic `pendingMatchStageRequestId`, routes via `navigateMatchToSniperHud`, and delivers entries in `SniperHudRoute` to `SniperUiAction.LoadMatchStageTargets`, populating `rangeCardTargets` and `activeTargetId` ([requirements register](implementation-status.md)).
  - **Shot Timer / History -> Hit Factor (`APP-11`):** [Shot Timer](../features/shot-timer.md) to [Hit Factor](../features/hit-factor.md) passes elapsed time, shot count, and an optional session ID (`null` for unsaved runs). The corrected `H04` restore verification (`2026-10-19`, `2` desktop PASS) verifies Parcel/Bundle roundtrip and fresh-owner restoration of original `B`/null-ID payloads and subsequent history `A` selection without discarded edits (OS process death, external delivery, and general per-entry scoping `APP-11`/`APP-16` remain open). Use rendered accessibility labels/descriptions for UI automation, never resource-key names.
- **iOS Native Navigation Parity (`app/iosApp`):** `AppFeature` and `AppRootView` mirror the 8 `AppDestination` screens (plus `Settings` and `Favorites` profile editor) with sidebar/drawer selection, root/pushed navigation, and `DeepLinkParser` matching the exact 24 `app://` spellings from `AppScreenNavigation.kt`, including `APP-11` Timer -> Hit Factor and `APP-12` Match -> Sniper handoffs (`DeepLinkParser` and `AppFeatureTests` run in `ios-gate`; physical iOS OS URL-scheme delivery remains `NOT_RUN`).

[^manifest-browsable]: [AndroidManifest.xml](../../app/androidApp/src/main/AndroidManifest.xml).
[^deep-link-resolver]: [AppScreenNavigation.kt](../../app/androidApp/src/main/java/com/eli/ballisticspec/ui/navigation/AppScreenNavigation.kt).
