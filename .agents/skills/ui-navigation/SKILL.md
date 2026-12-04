---
name: ui-navigation
description: Use when changing the app drawer, deep links or the app URI scheme, Navigation3 NavKey destinations, NavDisplay entries/transitions, back stack or predictive back behavior, ViewModel scoping per destination, or feature-to-feature route payloads.
---

# ui-navigation

Modules: :app:androidApp, :core:navigation, :core:designsystem, :feature:*:api (route contracts)
Implementation package: com.eli.ballisticspec.ui.navigation. API package names may differ; module ownership defines boundaries.

Read the [OKF contract](../../../docs/architecture/ui-navigation.md) and [agent workflow](../../../docs/agent-workflows.md) before editing. The contract records current shipped behavior; open APP requirements remain in the central register.

## Entry points

- Destinations, intent resolver, back stack, and `NavDisplay`: [AppScreenNavigation.kt](../../../app/androidApp/src/main/java/com/eli/ballisticspec/ui/navigation/AppScreenNavigation.kt).
- Drawer: [AppNavigationDrawer.kt](../../../app/androidApp/src/main/java/com/eli/ballisticspec/ui/components/navigation/AppNavigationDrawer.kt); navigator interface: [AppNavigator.kt](../../../core/navigation/src/main/java/com/eli/ballisticspec/core/navigation/AppNavigator.kt).
- Canonical deep links and adb commands: intent registry in [AGENTS.md](../../../AGENTS.md).

## Action constraints

- Keep app-owned Navigation3 assembly, canonical deep links, and transient timer-to-scoring handoff; inspect current back/modal state.
- ViewModels are Activity-scoped (`NavDisplay` wires `rememberSaveableStateHolderNavEntryDecorator()` plus a local pass-through `rememberViewModelStoreNavEntryDecorator()` shim re-providing Activity `LocalViewModelStoreOwner`, so ViewModels outlive popped entries and reuse on re-entry; pass `metroViewModel(key = ...)` for parameterized routes per `AddProfileScreen` until APP-16 is decided).
- The resolver compares raw `dataString` using complete-string `when (data)` literals; accept only `app://token` and `app://token/` for twelve lowercase tokens in navigation contract (including `match` and `matches` for Match Management and `sniper` for Sniper Mode); do not trim, casefold, parse/reconstruct, or accept payload suffixes; keep branches as one-line literal lists with final `else -> null`.
- The `app` scheme is exported and `BROWSABLE`; deep links must only navigate and never carry trusted payloads (APP-20).
- Drawer uses legacy `BackHandler`; do not claim predictive-back behavior without fresh device evidence.
- Keep iOS `DeepLinkParser.swift` and `AppFeature.swift` (`app/iosApp/Packages/BallisticSpecIOS/`) in parity with Android `AppScreenNavigation.kt` whenever destinations, `app://` spellings, or cross-feature handoffs (`APP-11`, `APP-12`) change.

## Checklist: new destination or deep link

1. Add `@Serializable` `NavKey` to `AppDestinations` and `entry<...>` in `entryProvider`.
2. Optional deep link: update exact literal allowlist, registry-validator mapping, contract, and adversarial resolver tests together; add [AGENTS.md](../../../AGENTS.md) intent row only for canonical links.
3. Drawer item labels and content descriptions come from `core/common` strings.
4. Run resolver test and `verify_docs.ps1` (validates documented deep links against resolver).

## Verification

Review APP-11, APP-12, APP-16, and APP-20; run targeted route tests and obtain fresh device evidence for picker, deep-link delivery, or predictive-back claims:
- `& ./scripts/agent/run_test.ps1 -Class MainActivityViewModelTest -q` (covers resolver logic only, not OS delivery or warm start).
- `& ./scripts/agent/verify_docs.ps1`

Optional supplements when installed (local OKF contracts take precedence): navigation-3, navigation-event, android-intent-security.

Verification selection and readiness follow the [canonical change policy](../../../docs/agent-workflows.md#proportionate-change-verification).
