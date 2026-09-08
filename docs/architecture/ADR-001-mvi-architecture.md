# ADR-001: MVI Architecture, Unidirectional Data Flow (UDF), and Mandatory Domain Layer

## Status
**ACCEPTED** (2026-08-25)

*Rationale and context for this decision have been moved to `.agents/skills/mvi-architecture/references/adr-001-rationale-mvi.md`.*
*Canonical constraints are now managed in `.agents/skills/mvi-architecture/SKILL.md`.*

---

## HARD CONSTRAINTS

```yaml
DO:
  - "Adhere to strict MVI principles: a single immutable data class representing the entire UI state, and a sealed interface representing all possible user actions."
  - "Expose a single onAction(action: UiAction) method in ViewModels for UI dispatch."
  - "Expose UI state via StateFlow<UiState> using Kotlin explicit backing fields."
  - "Isolate business rules and repository orchestrations into Single-Responsibility Use Cases."
  - "Return Result<T, DataError> for operations that can fail, rather than throwing uncaught exceptions."
NEVER:
  - "Fragment mutable state across multiple variables in ViewModels."
  - "Leak business logic and repository coordination into presentation layers (ViewModels and Composables)."
```

---

## Consequences & Verification
**Verification:**
`& .\scripts\agent\run_test.ps1 -Class "MviArchitectureTest"`
