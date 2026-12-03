---
type: Architecture Decision
title: 'ADR-007: Jetpack Navigation 3 Type-Safe Scene Architecture and Deep Link Contracts'
description: Centralizes serializable Navigation3 routes, back-stack handling, and strict raw-URI deep-link resolution in `:app:androidApp`.
tags: [architecture, decision]
sources:
  - id: nav3-host
    resource: ../../app/androidApp/src/main/java/com/eli/ballisticspec/ui/navigation/AppScreenNavigation.kt
  - resource: ../../app/androidApp/src/main/AndroidManifest.xml
  - resource: ../../core/navigation/src/main/java/com/eli/ballisticspec/core/navigation/AppNavigator.kt
status: stable
---

# ADR-007: Jetpack Navigation 3 Type-Safe Scene Architecture and Deep Link Contracts

- **Status:** Accepted (2026-08-27); reconciled with implementation on 2026-09-16 (prior record at Git `7290a9d`; does not claim proposed migrations are implemented).
- **Decision:** Use serializable Navigation3 keys with app-owned assembly and explicit external-intent resolution.[^nav3-host]
- **Tradeoffs & Boundaries:** Serializable keys and app-owned assembly support saved back stacks and feature isolation but require route serialization and entry lifecycle checks; intent resolution provides direct entry points and fallback routing (device delivery and back gestures require runtime verification). The Hit Factor route carries transient timer values and an optional ID so unsaved results can be scored; an ID-only redesign must handle saving, missing records, and restore behavior (`APP-11`). Broader replacement requires a new proposed ADR with migration/compatibility costs and acceptance evidence.
- **Contracts:** [OKF contract](ui-navigation.md) | [Open implementation requirements](implementation-status.md).
- **Verification (file-existence gate only; not executed on doc edits):** `& ./scripts/agent/run_test.ps1 -Class "MainActivityViewModelTest" -q`.

[^nav3-host]: [AppScreenNavigation.kt](../../app/androidApp/src/main/java/com/eli/ballisticspec/ui/navigation/AppScreenNavigation.kt).
