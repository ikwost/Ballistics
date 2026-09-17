---
type: Architecture Guide
title: MVI and module boundaries
description: Describes observable UI state, use-case orchestration, and module ownership.
tags: [architecture, mvi, modules]
sources:
  - resource: ../../settings.gradle.kts
  - resource: ../../app/src/main/java/com/eli/ballisticspec/AppModule.kt
  - resource: ../../core/model/src/main/java/com/eli/ballisticspec/core/model/Result.kt
status: stable
---

# MVI and module boundaries

Features expose immutable observable state and route discrete actions through
their own action/use-case boundaries. Actual implementations differ in StateFlow
exposure and may compose state holders. Continuous Canvas pan/zoom can remain
local UI state. Domain use cases keep business coordination out of rendering;
this does not mean every feature has identical backing fields or all effects go
through a single `onAction` function. The [MVI decision](ADR-001-mvi-architecture.md)
records the tradeoff between explicit contracts and mapping code.

The layout has app assembly, shared core modules, and feature
API/implementation pairs. [settings.gradle.kts](../../settings.gradle.kts)
lists the current modules. Repository interfaces belong to `core/domain`,
implementations to `core/data`; feature API modules expose contracts. Avoid direct
feature-implementation dependencies. Kotlin package names do not define Gradle
boundaries; some implementation modules already depend on `core/data`. The
[module decision](ADR-002-multi-module.md) records this current limit.

The app assembles feature Koin modules in `AppModule.kt`. The shared result type
is `core.model.Result<D,E>` with contract-specific errors; `AppResult`/`AppError`
are not these repository APIs. A DI creation test does not verify all dependency
edges or imports. Global unit changes coordinate multiple repositories
sequentially; see [settings](../features/settings-prefs.md),
[unit ownership](unit-system.md), and APP-01/APP-02 in the
[requirements register](implementation-status.md).
