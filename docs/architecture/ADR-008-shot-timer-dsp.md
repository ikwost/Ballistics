# ADR-008: Bimodal Acoustic Shot Detection and DSP Pipeline

## Status
**ACCEPTED** (2026-08-27)

*Rationale and context for this decision have been moved to `.agents/skills/shot-timer/references/adr-008-rationale.md`.*
*Canonical constraints are now managed in `.agents/skills/shot-timer/SKILL.md`.*

---


## Consequences & Verification
**Verification:**
`& .\scripts\agent\run_test.ps1 -Class "ShotTimerDspEngineTest"`
`& .\scripts\agent\run_test.ps1 -Class "AudioRecordFastPathValidator"`
