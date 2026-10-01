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

The seven documented deep links in [AGENTS.md](../../AGENTS.md) are canonical
launch examples, not an exhaustive URI allowlist. Additional `match`/`matches`
substrings resolve to [Match Management](../features/match-management.md). The manifest accepts the `app`
scheme; `AppDestinations.fromIntentOrNull` checks URI substrings (including aliases
such as `scoring` and `profiles`) in order. Unmatched or null input falls back to
Target Analysis through `fromIntent`. Existing tests cover resolver behavior, not
device delivery or warm-start behavior. Verify current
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
