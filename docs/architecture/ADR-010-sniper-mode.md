# ADR-010: Sniper Mode Tactical HUD, Vector Reticle Engine, and Environmental Ballistics Physics

## Status
**ACCEPTED** (2026-09-07)

*Rationale and context for this decision have been moved to `.agents/skills/sniper-mode/references/adr-010-rationale.md`.*
*Canonical constraints are now managed in `.agents/skills/sniper-mode/SKILL.md`.*

---


## Consequences & Verification
**Verification:**
`& .\scripts\agent\run_test.ps1 -Class "SniperBallisticsSolverTest" -q`
`& .\scripts\agent\run_test.ps1 -Class "SniperViewModelTest" -q`
