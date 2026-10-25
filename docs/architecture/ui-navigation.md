---
type: Architecture Guide
title: UI navigation
description: Describes Navigation3 destinations, deep links, back behavior, and feature handoffs.
tags: [architecture, navigation]
sources:
  - resource: ../../app/src/main/java/com/eli/ballisticspec/ui/navigation/AppScreenNavigation.kt
  - resource: ../../core/navigation/src/main/java/com/eli/ballisticspec/core/navigation/AppNavigator.kt
status: stable
---

# UI navigation

The app owns Navigation3 assembly with `NavDisplay`, an entry provider, and a
saved back stack. Destination keys are serializable `NavKey` values; feature API
modules expose contracts for app assembly. The
[navigation decision](ADR-007-navigation3-architecture.md) records the boundary.

`NavDisplay` declares no entry decorators, and the ViewModel Navigation3
integration is not a dependency. `koinViewModel()` therefore resolves against the
Activity `ViewModelStore`: a ViewModel outlives its popped entry and is reused when
the destination is opened again. `AddProfileScreen` keys its ViewModel by profile
ID as a workaround. `koin-compose-navigation3` is on the app classpath but unused.
APP-16 tracks per-entry scoping. The drawer closes through legacy
`androidx.activity.compose.BackHandler`, while `NavDisplay` supplies predictive pop
transitions. Drawer navigation pops back to Target Analysis before pushing the
selected destination.

The seven documented deep links in [AGENTS.md](../../AGENTS.md) are canonical
launch examples, not an exhaustive URI allowlist. Additional `match`/`matches`
tokens resolve to [Match Management](../features/match-management.md). The manifest accepts the `app`
scheme on an exported `BROWSABLE` filter, so any app or web page can launch these
URIs and other apps may claim the same generic scheme; resolved routes carry no
payload (APP-20). `AppDestinations.fromIntentOrNull` compares the raw URI against
24 exact spellings: `app://token` and `app://token/` for `ballistics`, `target`,
`timer`, `shottimer`, `hitfactor`, `scoring`, `sniper`, `favorites`, `profiles`,
`settings`, `match` and `matches`. Aliases retain their existing routes;
`hitfactor`/`scoring` create the default Hit Factor payload and intent extras are
ignored. Case variants, whitespace, foreign schemes, userinfo, ports, non-root
paths, backslashes, percent encodings, opaque forms and any query or fragment
(including an empty suffix) are rejected without normalization. Unmatched or
null input returns null; `fromIntent` falls back to Target Analysis, while active
unknown intents emit no navigation event. The registry validator recognizes only
the restricted raw-string `when (data)` grammar, exact route mappings and final
null fallback; it does not execute Kotlin. Tests cover resolver and ViewModel
event behavior, not device delivery or Activity warm-start behavior. Verify current
predictive-back, modal, dirty-form, and system picker behavior on a device before
changing gestures or automation.

Match Management's load-stage callback currently adds the Sniper Mode destination
without consuming `stageEntries`; APP-12 tracks the missing payload handoff.

The [Shot Timer](../features/shot-timer.md) to
[Hit Factor](../features/hit-factor.md) route carries elapsed time, shot count,
and an optional session ID. Unsaved results have no ID. An ID-only route would
need a saving and missing-record policy; APP-11 is in the
[requirements register](implementation-status.md). Drawer and picker automation
uses rendered labels/content descriptions, not inferred resource keys.


## Final nondevice integration checkpoint, 2026-10-19

The [corrected H04 result supplement](../audits/math/reference/h04-fresh-owner-restore-v1/result-supplement-corrected.md)
records two named desktop PASS after Parcel/Bundle roundtrip and destruction of
the old Activity/store, followed by fresh controlled owners. Passive initial
assertions recover the original B/null-ID payload and default scoring state;
history subsequently opens original A without discarded edits. The original
preparation report and raw result typo remain frozen. This extends software
restoration evidence only: actual OS process death, external delivery, full app
DI and a general per-entry lifetime policy remain unproven. APP-11/APP-16 remain
qualified; no nonce/eviction feature was introduced.
