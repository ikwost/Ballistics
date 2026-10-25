---
name: ui-navigation
description: Use when changing the app drawer, deep links or the app URI scheme, Navigation3 NavKey destinations, NavDisplay entries/transitions, back stack or predictive back behavior, ViewModel scoping per destination, or feature-to-feature route payloads.
---

# ui-navigation

Modules: :app, :core:navigation, :core:designsystem, :feature:*:api (route contracts)
Implementation package: com.eli.ballisticspec.ui.navigation. API package names may differ; module ownership defines boundaries.

Read the [OKF contract](../../../docs/architecture/ui-navigation.md) and [agent workflow](../../../docs/agent-workflows.md) before editing. The contract records current shipped behavior; open APP requirements remain in the central register.

## Entry points

- Destinations, intent resolver, back stack and `NavDisplay`: [AppScreenNavigation.kt](../../../app/src/main/java/com/eli/ballisticspec/ui/navigation/AppScreenNavigation.kt).
- Drawer: [AppNavigationDrawer.kt](../../../app/src/main/java/com/eli/ballisticspec/ui/components/navigation/AppNavigationDrawer.kt). Navigator interface: [AppNavigator.kt](../../../core/navigation/src/main/java/com/eli/ballisticspec/core/navigation/AppNavigator.kt).
- Canonical deep links and adb commands: the intent registry in [AGENTS.md](../../../AGENTS.md).

## Action constraints

Keep app-owned Navigation3 assembly, canonical deep links, and transient timer-to-scoring handoff. Inspect current back/modal state.

- ViewModels are Activity-scoped: `NavDisplay` has no entry decorators. A ViewModel outlives its popped entry and is reused on re-entry. For parameterized routes pass `koinViewModel(key = ...)` (see `AddProfileScreen`) until APP-16 is decided.
- The resolver compares raw `dataString` using complete-string `when (data)` literals. Accept only `app://token` and `app://token/` for the twelve lowercase tokens in the navigation contract (including `match` and `matches` for Match Management and `sniper` for Sniper Mode); do not trim, casefold, parse/reconstruct, or accept payload suffixes. Keep branches as one-line literal lists with a final `else -> null` so the documentation validator can check the restricted grammar.
- The `app` scheme is exported and `BROWSABLE`; deep links must only navigate and must never carry trusted payloads (APP-20).
- The drawer uses legacy `BackHandler`; do not claim predictive-back behavior without fresh device evidence.

## Checklist: new destination or deep link

1. Add a `@Serializable` `NavKey` to `AppDestinations` and an `entry<...>` in the `entryProvider`.
2. Optional deep link: update the exact literal allowlist, registry-validator mapping, contract and adversarial resolver tests together; add an AGENTS.md intent row only for a canonical link.
3. Drawer item labels and content descriptions come from `core/common` strings.
4. Run the resolver test and `verify_docs.ps1`, which compares documented deep links with the resolver.

## Verification

Review APP-11, APP-12, APP-16 and APP-20. Run targeted route tests and obtain fresh device evidence for picker, deep-link delivery, or predictive-back claims.

- `& ./scripts/agent/run_test.ps1 -Class MainActivityViewModelTest -q` covers resolver logic only, not OS delivery or warm start.
- `& ./scripts/agent/verify_docs.ps1`

Optional supplements when installed (local OKF contracts take precedence): navigation-3, navigation-event, android-intent-security.
