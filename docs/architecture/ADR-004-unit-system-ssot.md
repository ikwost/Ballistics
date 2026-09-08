# ADR-004: Unit System Normalization and Single Source of Truth (SSOT) Architecture

## Status
**ACCEPTED** (2026-08-25)

*Rationale and context for this decision have been moved to `.agents/skills/settings-prefs/references/adr-004-rationale.md`.*
*Canonical constraints are now managed in `.agents/skills/settings-prefs/SKILL.md`.*

---

## HARD CONSTRAINTS

```yaml
DO:
  - "Route all global unit mutations exclusively through UpdateUnitPreferencesUseCase."
  - "Keep the SSOT triad strictly in lockstep: UserSettingsRepository (Proto DataStore), ActiveSessionRepository (In-Memory), TargetRepository (Active Profile DB)."
  - "Propagate exact UnitPreferences to both UserSettingsRepository and ActiveSessionRepository simultaneously when selecting an active profile."
  - "Keep Ballistics Table unit overrides strictly transient (BallisticTransientState)."
NEVER:
  - "Update unit state in isolation within a ViewModel or Repository without routing through UpdateUnitPreferencesUseCase."
  - "Create two-way side effects between unit dimensions (e.g. mutating distanceUnit must not touch scaleUnit)."
  - "Call UpdateUnitPreferencesUseCase from BallisticTableViewModel."
```

---

## Consequences & Verification
**Verification:**
`& .\scripts\agent\run_test.ps1 -Class "UnitSystemInvariantsIntegrationTest"`
`& .\scripts\agent\run_test.ps1 -Class "UpdateUnitPreferencesUseCaseTest"`
