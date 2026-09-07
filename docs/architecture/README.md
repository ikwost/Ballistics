# Architecture Decision Records (ADRs)

This directory documents the core architectural decisions, design patterns, and system invariants governing the codebase.

## Index of Records

| ADR | Title | Status | Date |
| :--- | :--- | :--- | :--- |
| [**ADR-001**](ADR-001-mvi-udf-and-domain-use-cases.md) | MVI Architecture, Unidirectional Data Flow (UDF), and Mandatory Domain Layer | Accepted | 2026-08-25 |
| [**ADR-002**](ADR-002-modularization-and-dependency-rules.md) | Multi-Module Architecture and Dependency Boundaries | Accepted | 2026-08-25 |
| [**ADR-003**](ADR-003-offline-first-data-layer-and-active-session.md) | Offline-First Data Layer, Persistence Tiers, and Active Session Lifecycle | Accepted | 2026-08-25 |
| [**ADR-004**](ADR-004-unit-system-ssot-and-granular-toggles.md) | Unit System SSOT, Granular Dimension Toggles, and Local Isolation | Accepted | 2026-08-25 |
| [**Spec: Unit System**](unit-system-specification.md) | Unit System Specification & Multi-Dimension Operational Guide | Canonical | 2026-08-28 |
| [**ADR-005**](ADR-005-target-canvas-coordinates-gestures-and-homography.md) | Target Canvas Normalized Coordinates, Gesture Transformation, and Perspective Homography | Accepted | 2026-08-27 |
| [**ADR-006**](ADR-006-exterior-ballistics-simulation-and-sight-geometry.md) | G1 Exterior Ballistics Simulation Engine and Optical Sight Height Geometry | Accepted | 2026-08-27 |
| [**ADR-007**](ADR-007-navigation3-type-safe-scenes-and-deep-links.md) | Jetpack Navigation 3 Type-Safe Scene Architecture and Deep Link Contracts | Accepted | 2026-08-27 |
| [**ADR-008**](ADR-008-acoustic-shot-timer-and-dsp-engine.md) | Acoustic Gunshot Detection DSP Pipeline, HAL Hardware Timing, and Android 14 FGS | Accepted | 2026-08-31 |
| [**ADR-009**](ADR-009-hit-factor-scoring-and-tactical-analytics.md) | Practical Shooting Hit Factor Scoring and Tactical Analytics Engine | Accepted | 2026-09-07 |
| [**ADR-010**](ADR-010-sniper-mode-hud-reticle-and-environmental-physics.md) | Sniper Mode Tactical HUD, Vector Reticle Engine, and Environmental Ballistics Physics | Accepted | 2026-09-07 |

---

## Guidelines for Adding New ADRs

1. When introducing a major architectural pattern, storage strategy, or cross-cutting contract, create a new `ADR-XXX-<title>.md`.
2. Follow the standard template:
   - **Status**: `PROPOSED`, `ACCEPTED`, `DEPRECATED`, or `SUPERSEDED`.
   - **Context & Problem Statement**: What technical challenge or design ambiguity triggered this decision?
   - **Decision & Invariants**: Concrete rules, data flows, and constraints.
   - **Consequences & Verification**: Positive trade-offs, negative trade-offs, and test coverage requirements.
3. Update this index table upon acceptance.
