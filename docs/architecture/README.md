# Architecture Decision Records (ADRs)

This directory documents the core architectural decisions, design patterns, and system invariants governing the codebase.

## Index of Records

| ADR | Title | Status | Date |
| :--- | :--- | :--- | :--- |
| [**ADR-001**](ADR-001-mvi-udf-and-domain-use-cases.md) | MVI Architecture, Unidirectional Data Flow (UDF), and Mandatory Domain Layer | Accepted | 2026-08-25 |
| [**ADR-002**](ADR-002-modularization-and-dependency-rules.md) | Multi-Module Architecture and Dependency Boundaries | Accepted | 2026-08-25 |
| [**ADR-003**](ADR-003-offline-first-data-layer-and-active-session.md) | Offline-First Data Layer, Persistence Tiers, and Active Session Lifecycle | Accepted | 2026-08-25 |
| [**ADR-004**](ADR-004-unit-system-ssot-and-granular-toggles.md) | Unit System SSOT, Granular Dimension Toggles, and Local Isolation | Accepted | 2026-08-25 |

---

## Guidelines for Adding New ADRs

1. When introducing a major architectural pattern, storage strategy, or cross-cutting contract, create a new `ADR-XXX-<title>.md`.
2. Follow the standard template:
   - **Status**: `PROPOSED`, `ACCEPTED`, `DEPRECATED`, or `SUPERSEDED`.
   - **Context & Problem Statement**: What technical challenge or design ambiguity triggered this decision?
   - **Decision & Invariants**: Concrete rules, data flows, and constraints.
   - **Consequences & Verification**: Positive trade-offs, negative trade-offs, and test coverage requirements.
3. Update this index table upon acceptance.
