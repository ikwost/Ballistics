# ADR-003: Offline-First Data Layer, Persistence Tiers, and Active Session Lifecycle

## Status
**ACCEPTED** (2026-08-25)

*Rationale and context for this decision have been moved to `.agents/skills/favorites-profiles/references/adr-003-rationale.md`.*
*Canonical constraints are now managed in `.agents/skills/favorites-profiles/SKILL.md`.*

---

## HARD CONSTRAINTS

```yaml
DO:
  - "Divide data storage into three distinct tiers: Persistent User Preferences (Proto DataStore), Persistent Database Records (Room DB), and In-Memory Active Session (StateFlow Lifecycle)."
  - "Use ActiveSessionRepository to hold activeCalibration as a singleton in-memory source of truth for the current live session."
  - "Reset the active calibration state only when calling ResetActiveCalibrationUseCase or completing SaveTargetSessionUseCase."
  - "Declare all repository interfaces in :core:domain and implementations in :core:data."
NEVER:
  - "Prematurely write unfinalized sessions to disk during active range sessions."
  - "Couple domain use cases or ViewModels to Room, Proto DataStore, or Android framework APIs."
```

---

## Consequences & Verification
**Verification:**
`& .\scripts\agent\run_test.ps1 -Class "ActiveSessionRepositoryTest"`
`& .\scripts\agent\run_test.ps1 -Class "TargetRepositoryTest"`
