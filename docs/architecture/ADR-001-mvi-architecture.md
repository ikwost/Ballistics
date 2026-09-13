# ADR-001: MVI Architecture, Unidirectional Data Flow (UDF), and Mandatory Domain Layer

## Status
**ACCEPTED** (2026-08-25)

*Rationale and context for this decision have been moved to `.agents/skills/mvi-architecture/references/adr-001-rationale-mvi.md`.*
*Canonical constraints are now managed in `.agents/skills/mvi-architecture/SKILL.md`.*

---


## Consequences & Verification
**Verification:**
`& .\scripts\agent\run_test.ps1 -Class "TargetAnalysisViewModelTest" -q`
`& .\scripts\agent\run_test.ps1 -Class "BallisticTableViewModelTest" -q`
