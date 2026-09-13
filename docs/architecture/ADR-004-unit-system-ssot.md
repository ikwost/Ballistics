# ADR-004: Unit System Normalization and Single Source of Truth (SSOT) Architecture

## Status
**ACCEPTED** (2026-08-25)

*Rationale and context for this decision have been moved to `.agents/skills/settings-prefs/references/adr-004-rationale.md`.*
*Canonical constraints are now managed in `.agents/skills/settings-prefs/SKILL.md`.*

---


## Consequences & Verification
**Verification:**
`& .\scripts\agent\run_test.ps1 -Class "UnitSystemInvariantsIntegrationTest" -q`
`& .\scripts\agent\run_test.ps1 -Class "UpdateUserSettingsUseCaseTest" -q`
