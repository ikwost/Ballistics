---
type: Architecture Decision
title: 'ADR-003: Offline-First Data Layer, Persistence Tiers, and Active Session Lifecycle'
description: Separates durable Room records and typed JSON DataStore preferences from process-local active calibration state.
tags: [architecture, decision]
sources:
  - id: room-target-db
    resource: ../../core/database/src/commonMain/kotlin/com/eli/ballisticspec/data/database/TargetDatabase.kt
  - resource: ../../core/data/src/main/java/com/eli/ballisticspec/data/repository/OfflineFirstUserSettingsRepository.kt
  - resource: ../../core/domain/src/commonMain/kotlin/com/eli/ballisticspec/domain/repository/DefaultActiveSessionRepository.kt
status: stable
---

# ADR-003: Offline-First Data Layer, Persistence Tiers, and Active Session Lifecycle

- **Status:** Accepted (2026-08-25); reconciled with implementation on 2026-09-16 (prior record at Git `7290a9d`; does not claim proposed migrations are implemented).
- **Decision:** Persist saved records in Room (`TargetDatabase`) and preferences in typed JSON DataStore, keeping unfinished target state distinct from saved summaries.[^room-target-db]
- **Tradeoffs & Boundaries:** Room and typed JSON DataStore keep saved records and settings offline while temporary range session state survives ordinary navigation without unintended saves; however, active calibration is process-local and target state is ViewModel-owned, so full process-death recovery is not guaranteed. Any draft-persistence or migration redesign must define ownership, restore/reset behavior, and failure handling (`APP-01`, `APP-02`). ML Kit's initial component download is a separate offline prerequisite. Broader replacement requires a new proposed ADR with migration/compatibility costs and acceptance evidence.
- **Contracts:** [OKF contract](data-layer.md) | [Open implementation requirements](implementation-status.md).
- **Verification (file-existence gate only; not executed on doc edits):** `& ./scripts/agent/run_test.ps1 -Class "TargetDomainStateHolderTest" -q`; `& ./scripts/agent/run_test.ps1 -Class "DefaultActiveSessionRepositoryTest" -q`.

[^room-target-db]: [TargetDatabase.kt](../../core/database/src/commonMain/kotlin/com/eli/ballisticspec/data/database/TargetDatabase.kt).
