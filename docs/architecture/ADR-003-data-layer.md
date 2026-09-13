# ADR-003: Offline-First Data Layer, Persistence Tiers, and Active Session Lifecycle

## Status
**ACCEPTED** (2026-08-25)

*Rationale and context for this decision have been moved to `.agents/skills/data-layer/references/adr-003-rationale.md`.*
*Canonical constraints are now managed in `.agents/skills/data-layer/SKILL.md`.*

---


## Consequences & Verification
**Verification:**
`& .\scripts\agent\run_test.ps1 -Class "TargetDomainStateHolderTest" -q`
`& .\scripts\agent\run_test.ps1 -Class "DefaultActiveSessionRepositoryTest" -q`


