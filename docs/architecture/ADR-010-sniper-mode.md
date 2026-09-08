# ADR-010: Sniper Mode Tactical HUD, Vector Reticle Engine, and Environmental Ballistics Physics

## Status
**ACCEPTED** (2026-09-07)

*Rationale and context for this decision have been moved to `.agents/skills/sniper-mode/references/adr-010-rationale.md`.*
*Canonical constraints are now managed in `.agents/skills/sniper-mode/SKILL.md`.*

---

## HARD CONSTRAINTS

```yaml
DO:
  - "Implement 3-degree-of-freedom point-mass numerical integration using piecewise linear interpolation over standard G1 and G7 Mach tables."
  - "Calculate ambient moist air density using dry air pressure and saturation water vapor pressure."
  - "Dynamically compensate muzzle velocity for propellant temperature coefficients."
  - "Correct for rifle cant error, translating axial tilt into coupled elevation drop and lateral windage deflection."
  - "Identify transonic state (Supersonic, Transonic, Subsonic) and issue UI warnings when velocity enters the destabilization corridor (Mach 0.9 - 1.2)."
  - "Execute Weapon Employment Zone (WEZ) Monte Carlo with N=1000 iterations to evaluate hit probability."
  - "Offload intensive 3DOF and Monte Carlo calculations to Dispatchers.Default with structured cancellation."
NEVER:
  - "Run Monte Carlo simulations or 3DOF numerical integration on the main UI thread."
  - "Assume standard atmosphere without accounting for station pressure, temperature, and relative humidity."
```

---

## Consequences & Verification
**Verification:**
`& .\scripts\agent\run_test.ps1 -Class "SniperBallisticsSolverTest"`
`& .\scripts\agent\run_test.ps1 -Class "SniperViewModelTest"`
