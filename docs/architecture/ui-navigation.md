---
type: Architecture Guide
title: UI navigation
description: Describes Navigation3 destinations, deep links, back behavior, and feature handoffs.
tags: [architecture, navigation]
sources:
  - id: deep-link-resolver
    resource: ../../app/src/main/java/com/eli/ballisticspec/ui/navigation/AppScreenNavigation.kt
  - resource: ../../core/navigation/src/main/java/com/eli/ballisticspec/core/navigation/AppNavigator.kt
status: stable
---

# UI navigation

- **Navigation3 Assembly & ViewModel Scoping ([ADR-007](ADR-007-navigation3-architecture.md), `APP-16`):**
  - `:app` owns `NavDisplay`, `entryProvider`, and the saved back stack using serializable `NavKey` destinations implementing `AppDestination` (`AppNavigator.goTo(destination: AppDestination)`).
  - `NavDisplay` configures `rememberSaveableStateHolderNavEntryDecorator()` and `rememberViewModelStoreNavEntryDecorator()`, and resolves `BallisticTableViewModel` lazily inside `entry<AppDestinations.BallisticTable>` (`AddProfileScreen` continues to key `koinViewModel(key = ...)` by profile ID).
  - The navigation drawer closes via legacy `androidx.activity.compose.BackHandler`. `navigateDrawerRoute` preserves non-`TargetAnalysis` callers on `backStack` when opening `Favorites` so `FavoritesRoute.onProfileApplied` or Back returns directly to the calling screen (such as `SniperMode`), while other drawer selections clear back to Target Analysis via `navigateTopLevel`. `NavDisplay` handles predictive pop transitions, `SniperMode` scopes `BallisticNightVisionColorScheme` and applies an `80.dp` bottom inset to `BallisticSnackbarHost` (verify predictive-back, modal, dirty-form, and picker behavior on a device before changing gestures).
- **Deep Link Contract & Resolver Grammar (`APP-20`):**
  - `MainActivity` exports a `BROWSABLE` intent filter for the generic `app` scheme, so routes remain strictly navigation-only and ignore intent extras.
  - `AppDestinations.fromIntentOrNull` matches raw `dataString` against 24 exact spellings (`app://token` and `app://token/` for `ballistics`, `target`, `timer`, `shottimer`, `hitfactor`, `scoring`, `sniper`, `favorites`, `profiles`, `settings`, `match`, `matches`; the 8 URIs in [AGENTS.md](../../AGENTS.md) are canonical examples, including `app://match` for [Match Management](../features/match-management.md)).[^deep-link-resolver]
  - Rejects case variants, whitespace, foreign schemes, userinfo, ports, non-root paths, backslashes, percent encodings, opaque URIs, and queries/fragments without normalization. Unmatched/null input returns `null` (`fromIntent` falls back to Target Analysis; active unknown intents emit no navigation event; `hitfactor`/`scoring` construct default Hit Factor payloads).
  - `verify_docs.ps1` parses the restricted one-line `when (data)` literal grammar and `else -> null` fallback statically; `MainActivityViewModelTest` tests resolver/event logic only, not OS intent delivery or warm start.
- **Cross-Feature Route Handoffs (`APP-11`, `APP-12`):**
  - **Match Management -> Sniper Mode (`APP-12`):** `onLoadStageIntoSniperHud` records `pendingMatchStageTargets` with a monotonic `pendingMatchStageRequestId`, routes via `navigateMatchToSniperHud`, and delivers entries in `SniperHudRoute` to `SniperUiAction.LoadMatchStageTargets`, populating `rangeCardTargets` and `activeTargetId` ([requirements register](implementation-status.md)).
  - **Shot Timer / History -> Hit Factor (`APP-11`):** [Shot Timer](../features/shot-timer.md) to [Hit Factor](../features/hit-factor.md) passes elapsed time, shot count, and an optional session ID (`null` for unsaved runs). The [corrected H04 supplement](../audits/math/reference/h04-fresh-owner-restore-v1/result-supplement-corrected.md) (`2026-10-19`, `2` desktop PASS) verifies Parcel/Bundle roundtrip and fresh-owner restoration of original `B`/null-ID payloads and subsequent history `A` selection without discarded edits (OS process death, external delivery, and general per-entry scoping `APP-11`/`APP-16` remain open). Use rendered accessibility labels/descriptions for UI automation, never resource-key names.

[^deep-link-resolver]: [AppDestinations.fromIntentOrNull](../../app/src/main/java/com/eli/ballisticspec/ui/navigation/AppScreenNavigation.kt).
