# ADR-003: Offline-First Data Layer, Persistence Tiers, and Active Session Lifecycle

## Status
**ACCEPTED** (2026-08-25)

---

## Context & Problem Statement
The app must function 100% reliably in offline shooting ranges without requiring internet access. Furthermore, state during an active range session (current target calibration, reference markers, group calculation) needs to persist seamlessly across bottom-bar navigation (switching between Target Analysis, Ballistics Table, and Favorites) without prematurely writing unfinalized sessions to disk or losing temporary calibration.

---

## Architectural Decisions & Invariants

### 1. Three-Tier State Architecture
The data layer divides data storage into three distinct tiers:

```
┌────────────────────────────────────────────────────────────────────────┐
│ 1. Persistent User Preferences (Proto DataStore)                       │
│    UserSettingsRepository: Theme, default units, dot styles, colors    │
├────────────────────────────────────────────────────────────────────────┤
│ 2. Persistent Database Records (Room DB - target_analysis_database v9) │
│    • TargetRepository: Saved shooting profiles, finalized target       │
│      analyses (target_analyses), persisted shot groups, calibration    │
│    • ShotTimerRepository: Persisted drill sessions                     │
│      (shot_timer_sessions) and individual shot splits (shot_records)   │
├────────────────────────────────────────────────────────────────────────┤
│ 3. In-Memory Active Session (StateFlow Lifecycle)                      │
│    ActiveSessionRepository: TargetCalibration, temporary reference    │
│    points (P1/P2), active gun type, riser height, session metadata     │
└────────────────────────────────────────────────────────────────────────┘
```

### 2. Active Session Repository Pattern (`ActiveSessionRepository`)
- Holds `activeCalibration: StateFlow<TargetCalibration>` as a singleton in-memory source of truth for the current live session.
- Enables seamless screen navigation: when a user sets up calibration on the Target screen, navigates to the Ballistics Table, and returns, their calibration and sight adjustments remain intact.
- Calling `ResetActiveCalibrationUseCase` or completing `SaveTargetSessionUseCase` safely resets the active calibration state.

### 3. Repository Interfaces in `:core:domain`, Implementations in `:core:data`
- All repository interfaces (`UserSettingsRepository`, `TargetRepository`, `ActiveSessionRepository`, `ShotTimerRepository`) are declared in `:core:domain`.
- All implementations (`OfflineFirstUserSettingsRepository`, `DefaultTargetRepository`, `DefaultActiveSessionRepository`, `OfflineFirstShotTimerRepository`) live in `:core:data`.
- This ensures domain use cases and ViewModels remain completely decoupled from Room, Proto DataStore, or Android framework APIs.


---

## Consequences & Verification
- **Zero Latency**: UI observes cold `Flow` or hot `StateFlow` streams that emit cached state immediately.
- **Resilience**: Session progress is protected from navigation teardowns while avoiding unnecessary SQLite writes until the user explicitly saves a session.
