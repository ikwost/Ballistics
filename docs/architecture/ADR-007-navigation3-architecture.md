# ADR-007: Jetpack Navigation 3 Type-Safe Scene Architecture and Deep Link Contracts

## Status
**ACCEPTED** (2026-08-27)

*Rationale and context for this decision have been moved to `.agents/skills/ui-navigation/references/adr-007-rationale.md`.*
*Canonical constraints are now managed in `.agents/skills/ui-navigation/SKILL.md`.*

---

## HARD CONSTRAINTS

```yaml
DO:
  - "Orchestrate navigation via androidx.navigation3 (NavDisplay, entryProvider, rememberNavBackStack) inside AppScreenNavigation.kt."
  - "Implement NavKey and annotate with @Serializable for all navigation keys inside AppDestinations."
  - "Expose top-level destinations and screen routes via :feature:<name>:api modules."
  - "Resolve external deep links (app://ballistics, app://target) before Composable composition via AppDestinations.fromIntent(intent)."
  - "Use centralized motion specs from BallisticMotion for screen transitions (e.g. slideForward/slideBack, slideUpOverlay)."
NEVER:
  - "Reference other feature :impl packages directly from a feature module (all transitions must route via callbacks passed from :app)."
```

---

## Consequences & Verification
**Verification:**
`& .\scripts\agent\run_test.ps1 -Class "AppScreenNavigationTest"`
`& .\scripts\agent\run_test.ps1 -Class "DeepLinkResolutionTest"`
