---
type: Architecture Decision
title: 'ADR-002: Multi-Module Architecture and Dependency Boundaries'
description: Enforces the 22-module `:app:androidApp`, `:core:*`, and `:feature:*:{api,impl}` hierarchy isolating `:core:data` from production features.
tags: [architecture, decision]
sources:
  - resource: ../../settings.gradle.kts
  - id: di-assembly
    resource: ../../app/androidApp/src/main/java/com/eli/ballisticspec/di/AndroidAppGraph.kt
  - resource: ../../core/data/src/main/java/com/eli/ballisticspec/data/di/AndroidDataBindings.kt
  - resource: ../../scripts/agent/verify_module_boundaries.ps1
status: stable
---

# ADR-002: Multi-Module Architecture and Dependency Boundaries

- **Status:** Accepted (2026-08-25); reconciled with implementation on 2026-09-16 (prior record at Git `7290a9d`; does not claim proposed migrations are implemented).
- **Decision:** Keep app-owned assembly, core modules, and seven feature API/implementation pairs, avoiding cross-feature implementation dependencies.[^di-assembly]
- **Tradeoffs & Boundaries:** Explicit ownership trades off against dependency/DI maintenance; package names are not Gradle boundaries (`ui.<feature>` vs `.impl`). Per the `2026-10-23` (`APP-17`) and `2026-11-20` annotations, all seven production `:feature:*:impl` modules exclude `:core:data`, `:core:database`, `:core:network`, and `:core:preferences-data` and depend on the ten `:core:domain` repository interfaces (`ActiveSessionRepository`, `ImageAcquisitionRepository`, `ImageFileRepository`, `SectorRepository`, `ShotTimerRepository`, `TargetRepository`, `UserSettingsRepository`, `WeatherRepository`, `BlePeripheralRepository`, `DeviceSensorRepository`); only Ballistics, Target, and Favorites retain `testImplementation(project(":core:data"))` for real implementation fixtures. Broader replacement requires a new proposed ADR with migration/compatibility costs and acceptance evidence; see [llms.txt](../../llms.txt).
- **Contracts:** [OKF contract](mvi-architecture.md) | [Open implementation requirements](implementation-status.md) | [Module-boundary gate](../../scripts/agent/verify_module_boundaries.ps1).
- **Verification (file-existence gate only; not executed on doc edits):** `& ./scripts/agent/run_test.ps1 -Class "AndroidAppMetroGraphTest" -q` (checks DI graph creation/resolution); `& ./scripts/agent/verify_module_boundaries.ps1 -SourceOnly` (checks production imports/references; leaves resolved debug/release classpaths `NOT_RUN`); `AppModuleRuntimeGraphTest` checks repository lifetimes, ViewModel roots, and inactive external services on simple resolution (does not establish hardware integration).

[^di-assembly]: [AndroidAppGraph.kt](../../app/androidApp/src/main/java/com/eli/ballisticspec/di/AndroidAppGraph.kt).
