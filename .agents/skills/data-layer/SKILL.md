---
name: data-layer
description: >-
  Use when implementing, debugging, or modifying persistence tiers, Room DB, or Proto DataStore.
---

# Data Layer

```yaml
metadata:
  modules: [":core:data", ":core:domain", ":core:model"]
  package: "com.eli.ballisticspec.core.data"
  scope: "DATA | DOMAIN"
  primary_adr: "ADR-003"

```

## TIER 2 PLATFORM INHERITANCE
This project relies on standard Modern Android Development patterns. When scaffolding data layer features (Room, Ktor, DataStore), you MUST also refer to the global Tier 2 platform definitions:
- **`android-architecture`**
- **`android-data-layer`**

## HARD CONSTRAINTS
```yaml
DO:
  - "Strictly use Room DB and Proto DataStore as the exclusive Single Sources of Truth (SSOT). In-memory caching must be a reactive, read-only Flow projection of the database, not an independent SSOT."
  - "Never use ActiveSessionRepository or any singleton as an in-memory SSOT. All active session state must be persisted directly to disk or handled strictly within UI-scoped StateHolders."
  - "Reset the active calibration state only when calling ResetActiveCalibrationUseCase or completing SaveTargetSessionUseCase."
  - "Execute `& .\\scripts\\agent\\query_db.ps1 -Query \"...\"` to query SQLite databases without corrupting binary headers."
NEVER:
  - "Prematurely write unfinalized sessions to disk during active range sessions."
  - "Couple domain use cases or ViewModels to Room, Proto DataStore, or Android framework APIs."
  - "Use `adb exec-out ... > temp.db` to pull SQLite files, as it pipes standard output as text and corrupts binary headers."
```

## MODULE REGISTRY
```yaml
modules:
  - id: ":app"
    description: "Application Host & DI Root. Depends on all :feature:*:impl and :core:* modules."
  - id: ":core:model"
    description: "Pure Kotlin immutable data models."
  - id: ":core:domain"
    description: "Business logic, physics solvers, repository interfaces, and use cases."
  - id: ":core:data"
    description: "Persistence implementations, Room DAOs, DataStore serializers."
```






## REFERENCES
- [ adr-003-rationale.md ](./references/adr-003-rationale.md)

