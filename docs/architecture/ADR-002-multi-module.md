﻿# ADR-002: Multi-Module Architecture and Dependency Boundaries

## Status
**ACCEPTED** (2026-08-25)

*Rationale and context for this decision have been moved to `.agents/skills/mvi-architecture/references/adr-002-rationale.md`.*
*Canonical constraints are now managed in `.agents/skills/mvi-architecture/SKILL.md`.*

---

## HARD CONSTRAINTS

```yaml
DO:
  - "Declare all repository interfaces in :core:domain and implementations in :core:data."
  - "Expose public interfaces and navigation destinations via :feature:<name>:api modules."
  - "Place internal implementation, Compose screens, ViewModels, and private UI components in :feature:<name>:impl modules."
  - "Route cross-feature communication via :api contracts or domain use cases."
NEVER:
  - "Introduce direct dependencies between two :feature:*:impl modules."
  - "Reference other feature :impl packages directly from a feature module."
```

---

## Consequences & Verification
**Verification:**
`& .\scripts\agent\run_test.ps1 -Class "ModuleBoundaryIntegrationTest"`

