# Architecture

## Architecture Decision

* [ADR-001: MVI Architecture, Unidirectional Data Flow (UDF), and Mandatory Domain Layer](ADR-001-mvi-architecture.md) - Mandates immutable observable UI state, explicit action boundaries, and domain use cases while permitting local continuous gesture state.
* [ADR-002: Multi-Module Architecture and Dependency Boundaries](ADR-002-multi-module.md) - Enforces the 22-module `:app:androidApp`, `:core:*`, and `:feature:*:{api,impl}` hierarchy isolating `:core:data` from production features.
* [ADR-003: Offline-First Data Layer, Persistence Tiers, and Active Session Lifecycle](ADR-003-data-layer.md) - Separates durable Room records and typed JSON DataStore preferences from process-local active calibration state.
* [ADR-004: Unit System Normalization and Single Source of Truth (SSOT) Architecture](ADR-004-unit-system-ssot.md) - Governs sequential four-field unit synchronization across calibration, profile, and settings alongside direct granular unit preferences.
* [ADR-005: Target Canvas Normalized Coordinates, Gesture Transformation, and Perspective Homography Pipeline](ADR-005-target-canvas-coordinates.md) - Stores target marks in normalized image coordinates and separates display transforms from perspective crop homography validation.
* [ADR-006: G1 Exterior Ballistics Simulation Engine and Optical Sight Height Geometry](ADR-006-ballistics-engine.md) - Isolates table trajectory computation and optical sight-height geometry behind domain use cases using G1 drag lookup and RK4 bore zeroing.
* [ADR-007: Jetpack Navigation 3 Type-Safe Scene Architecture and Deep Link Contracts](ADR-007-navigation3-architecture.md) - Centralizes serializable Navigation3 routes, back-stack handling, and strict raw-URI deep-link resolution in `:app:androidApp`.
* [ADR-008: Bimodal Acoustic Shot Detection and DSP Pipeline](ADR-008-shot-timer-dsp.md) - Isolates microphone capture and live/dry-fire acoustic DSP from UI state behind foreground-service permission and lifecycle controls.
* [ADR-009: Practical Shooting Hit Factor Scoring and Tactical Analytics Engine](ADR-009-hit-factor.md) - Places Major/Minor Hit Factor scoring and break-even calculations in shared model and domain contracts decoupled from UI entry.
* [ADR-010: Sniper Mode Tactical HUD, Vector Reticle Engine, and Environmental Ballistics Physics](ADR-010-sniper-mode.md) - Keeps the 3DOF moist-air RK4 sniper solver and Monte Carlo WEZ simulator separate from HUD presentation and the simple trajectory table.
* [ADR-011: Shared KMP Core with Native UI (Android Compose + iOS SwiftUI/TCA) and Metro DI](ADR-011-kmp-shared-logic-native-ui.md) - Adopts a shared KMP core with native Android Jetpack Compose and iOS SwiftUI/TCA UIs alongside a planned migration from Koin 4.x to Metro DI.

## Architecture Guide

* [Data layer and session lifetime](data-layer.md) - Describes Room, typed JSON DataStore, and process-local active session state.
* [Design system and numeric fields](design-system.md) - Describes shared Material3 components, numeric text editing, and Canvas presentation.
* [MVI and module boundaries](mvi-architecture.md) - Describes observable UI state, use-case orchestration, and module ownership.
* [Architecture Decision Records (ADR) Index](README.md) - Summarizes architecture decisions and their lifecycle.
* [UI navigation](ui-navigation.md) - Describes Navigation3 destinations, deep links, back behavior, and feature handoffs.
* [Current unit-system contract](unit-system.md) - Defines shipped unit dimensions, synchronization order, and storage meanings.

## Requirements Register

* [Implemented contracts and open application requirements](implementation-status.md) - Tracks implemented contracts and open application requirements.
