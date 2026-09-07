# ADR-001: MVI Architecture, Unidirectional Data Flow (UDF), and Mandatory Domain Layer

## Status
**ACCEPTED** (2026-08-25)

---

## Context & Problem Statement
As Android applications grow in complexity, UI state management often suffers from:
1. Fragmented mutable state scattered across multiple variables in ViewModels.
2. Race conditions and unpredictable UI updates when multiple asynchronous events trigger parallel state mutations.
3. Leaking business logic and repository coordination into presentation layers (ViewModels and Composables).

---

## Architectural Decisions & Invariants

### 1. Model-View-Intent (MVI) & Unidirectional Data Flow (UDF)
Every screen or feature must adhere to strict MVI principles:
- **State**: A single immutable data class or sealed interface representing the entire UI state (e.g. `SettingsUiState`, `BallisticTableUiState`).
- **Intent / Action**: A sealed interface representing all possible user or lifecycle actions (e.g. `SettingsUiAction`, `TargetAnalysisUiAction`).
- **Single Entry Point**: ViewModels expose a single `onAction(action: UiAction)` method for UI dispatch.

### 2. State-of-the-Art StateFlow Management
- ViewModels expose UI state via `StateFlow<UiState>` using Kotlin explicit backing fields:
  ```kotlin
  val uiState: StateFlow<MyUiState>
      field = MutableStateFlow<MyUiState>(MyUiState.Initial)
  ```
- Two-tier reactive streams combine long-lived repository flows with user actions via `combine`, `map`, and `stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ...)`.

### 3. Mandatory Domain Layer (Use Cases)
- **Single-Responsibility Use Cases**: Business rules and repository orchestrations MUST live in isolated Use Case classes (e.g. `CalculateShotGroupUseCase`, `UpdateUnitPreferencesUseCase`, `SelectActiveProfileUseCase`).
- **Aggregated Feature Use Cases**: Related use cases are bundled into an immutable holder class per feature (e.g. `SettingsUseCases`, `BallisticUseCases`, `TargetUseCases`) to simplify constructor injection and testing.
- **Result Monad Error Handling**: Operations that can fail return `Result<T, DataError>` rather than throwing uncaught exceptions.

### 4. Bidirectional Compose State Synchronization Pattern (`BallisticUnitTextField`)
For user-editable numerical inputs bound to canonical domain state (e.g. muzzle velocity, ballistic coefficient, reference length):
- **Direct Initialization Invariant**: Local mutable text state, tracking keys, and last emitted canonical values MUST be initialized synchronously at composition time:
  ```kotlin
  var textInput by remember(externalResetKey) { mutableStateOf(formatDisplay(initialCanonicalVal)) }
  var lastEmittedCanonical by remember(externalResetKey) { mutableStateOf(initialCanonicalVal) }
  ```
- **Prohibition on Empty Mutation**: NEVER initialize with empty string `""` and mutate state inside a `remember` block. Doing so triggers snapshot race conditions, double recompositions, and renders false validation error states on the first frame.
- **Synchronous Prop Reconciliation**: When external canonical state changes from outside typing (`canonicalValue != lastEmittedCanonical`), reconcile synchronously in the composable body before rendering child components.
- **User Typing Cursor Protection**: When the user actively edits the field, preserve trailing decimal points and active cursor positions by suppressing updates if `canonicalValue == lastEmittedCanonical`.

---

## Consequences & Verification
- **Testability**: Presentation layers and domain logic are 100% testable via MockK/Fakes and Turbine `test { ... }` without Android runtime dependencies.
- **Predictability**: UI state transitions are deterministic and replayable.
- **Zero-Flicker Inputs**: Input fields render valid initial values on frame 1 without transient error flashes.
