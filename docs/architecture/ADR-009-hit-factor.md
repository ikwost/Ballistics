# ADR-009: Practical Shooting Hit Factor Scoring and Tactical Analytics Engine

## Status
**ACCEPTED** (2026-09-07)

*Rationale and context for this decision have been moved to `.agents/skills/hit-factor/references/adr-009-rationale.md`.*
*Canonical constraints are now managed in `.agents/skills/hit-factor/SKILL.md`.*

---

## HARD CONSTRAINTS

```yaml
DO:
  - "Evaluate points and penalties strictly according to standard rulebooks (Minor vs Major power factor)."
  - "Ensure Raw Points floor is non-negative: max(0, Gross Points - Penalties)."
  - "Safely output Hit Factor = 0.0 if Stage Time <= 0.001s to prevent division by zero."
  - "Provide Tactical Break-Even Insights for C-to-A Aim Delay Window and Miss Make-Up Shot Break-Even Window."
  - "Decouple Hit Factor calculations from the UI into :core:model and :core:domain."
  - "Pre-populate time and shot count when launching directly from Shot Timer or Shot Timer History."
NEVER:
  - "Allow negative raw points to be returned from HitFactorScore logic."
  - "Perform raw hit calculations directly in the UI layer."
```

---

## Consequences & Verification
**Verification:**
`& .\scripts\agent\run_test.ps1 -Class "HitFactorScoreTest"`
`& .\scripts\agent\run_test.ps1 -Class "HitFactorViewModelTest"`
