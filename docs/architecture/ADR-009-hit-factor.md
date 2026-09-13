# ADR-009: Practical Shooting Hit Factor Scoring and Tactical Analytics Engine

## Status
**ACCEPTED** (2026-09-07)

*Rationale and context for this decision have been moved to `.agents/skills/hit-factor/references/adr-009-rationale.md`.*
*Canonical constraints are now managed in `.agents/skills/hit-factor/SKILL.md`.*

---


## Consequences & Verification
**Verification:**
`& .\scripts\agent\run_test.ps1 -Class "HitFactorScoreTest" -q`
`& .\scripts\agent\run_test.ps1 -Class "HitFactorViewModelTest" -q`
