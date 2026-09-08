---
name: data-layer
description: >-
  Use when implementing, debugging, or modifying the multi-module architecture,
  dependency boundaries, persistence tiers, Room DB, or Proto DataStore.
---

# Data Layer

```yaml
metadata:
  modules: [":core:data", ":core:domain", ":core:model"]
  package: "com.eli.testai.core.data"
  scope: "DATA | DOMAIN"
  primary_adr: "ADR-002"
```

## HARD CONSTRAINTS
```yaml
DO:
  - "Declare all repository interfaces in :core:domain and implementations in :core:data."
  - "Expose public interfaces and navigation destinations via :feature:<name>:api modules."
  - "Place internal implementation, Compose screens, ViewModels, and private UI components in :feature:<name>:impl modules."
  - "Route cross-feature communication via :api contracts or domain use cases."
  - "Execute `& .\\scripts\\agent\\query_db.ps1 -Query \"...\"` to query SQLite databases without corrupting binary headers."
NEVER:
  - "Introduce direct dependencies between two :feature:*:impl modules."
  - "Reference other feature :impl packages directly from a feature module."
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
