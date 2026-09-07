# ADR-007: Jetpack Navigation 3 Type-Safe Scene Architecture and Deep Link Contracts

## Status
**ACCEPTED** (2026-08-27)

---

## Context & Problem Statement
The application requires a robust navigation system that supports:
1. Decoupled feature modules without direct circular dependencies.
2. System predictive back gesture handling and backstack restoration.
3. External deep linking (`app://ballistics`, `app://target`) bypassing standard UI flows.
4. Smooth transitions and modal overlay scenes (e.g. Add/Edit Profile sheets).

---

## Architectural Decisions & Invariants

### 1. Jetpack Navigation 3 Foundation
- Navigation is orchestrated via `androidx.navigation3` (`NavDisplay`, `entryProvider`, `rememberNavBackStack`) inside [`AppScreenNavigation.kt`](../../app/src/main/java/com/eli/testai/ui/navigation/AppScreenNavigation.kt).
- Navigation keys implement `NavKey` and are annotated with `@Serializable` inside [`AppDestinations`](../../app/src/main/java/com/eli/testai/ui/navigation/AppScreenNavigation.kt):
  - `AppDestinations.TargetAnalysis`
  - `AppDestinations.BallisticTable`
  - `AppDestinations.Favorites`
  - `AppDestinations.AddProfile(profileId: String? = null)`
  - `AppDestinations.Settings`
  - `AppDestinations.ShotTimer`
  - `AppDestinations.ShotTimerHistory`
  - `AppDestinations.HitFactor(initialTimeSeconds: Double = 0.0, initialShotsCount: Int = 0, sessionId: String? = null)`
  - `AppDestinations.SniperMode`

### 2. Feature API Contract Decoupling
- Top-level destinations and screen routes are exposed via `:feature:<name>:api` modules ([`TargetAnalysisRoute.kt`](../../feature/target/api/src/main/java/com/eli/testai/feature/target/api/TargetAnalysisRoute.kt), [`BallisticsRoute.kt`](../../feature/ballistics/api/src/main/java/com/eli/testai/feature/ballistics/api/BallisticsRoute.kt), [`FavoritesRoute.kt`](../../feature/favorites/api/src/main/java/com/eli/testai/feature/favorites/api/FavoritesRoute.kt), [`SettingsRoute.kt`](../../feature/settings/api/src/main/java/com/eli/testai/feature/settings/api/SettingsRoute.kt), [`ShotTimerRoute.kt`](../../feature/shottimer/api/src/main/java/com/eli/testai/feature/shottimer/api/ShotTimerRoute.kt), [`HitFactorRoute.kt`](../../feature/hitfactor/api/src/main/java/com/eli/testai/feature/hitfactor/api/HitFactorRoute.kt), [`SniperNavigationContract.kt`](../../feature/sniper/api/src/main/java/com/eli/testai/feature/sniper/api/SniperNavigationContract.kt)).
- Features never reference other feature `:impl` packages; all navigation transitions route via callbacks passed from `:app`.


### 3. Type-Safe Deep Link Resolution
- External Intents (e.g. `app://ballistics`, `app://target`, or ADB launcher commands) are resolved before Composable composition via [`AppDestinations.fromIntent(intent)`](../../app/src/main/java/com/eli/testai/ui/navigation/AppScreenNavigation.kt):
  ```kotlin
  val startDestination = viewModel.resolveDeepLink(intent)
  ```
- Defaults safely to `AppDestinations.TargetAnalysis` for unhandled or blank URIs.

### 4. Transition & Motion Specifications
- Screen transitions use centralized motion specs from [`BallisticMotion`](../../core/designsystem/src/main/java/com/eli/testai/core/designsystem/ui/theme/BallisticMotion.kt):
  - Standard root screens: `BallisticMotion.slideForward()` / `slideBack()`.
  - Full-screen modal sheets (`AddProfile`): `BallisticMotion.slideUpOverlay()` / `slideDownOverlay()`.

---

## Consequences & Verification

- **Predictive Back Support**: Built-in support for Android predictive back gestures without custom back handler hacks.
- **Deep Link Testability**: Intent decoders and start destination resolution are 100% testable via unit tests.
