
## ballistic-table
`yamlyaml
DO:
  - "Integrate standard G1/G7 projectile drag equations using Runge-Kutta 4 (RK4) integration with explicit retardation tables and strict error tolerance."
  - "Execute all internal simulation math in standard SI units before formatting for presentation."
  - "Solve initial barrel launch angle to intersect optical Line of Sight at zero distance."
  - "Execute trajectory calculations exclusively on an injected CoroutineDispatcher token to guarantee hermetic testability."
  - "Dynamically assemble effective calculation parameters according to strict precedence rules (Overrides > Active Profile > Calibration > Presets)."
  - "Preserve meters per second directly; convert feet per second via UnitConverterUtil.fpsToMps based on calibration.velocityUnit."
  - "Define strict failure behaviors for zero-solve conditions (e.g., target beyond max projectile range or invalid velocity). Never silently fallback to presets if a firing solution is impossible."
NEVER:
  - "Execute trajectory integration on the UI main thread or hardcode Dispatchers.Default."
  - "Calculate scope turret zero adjustments without converting linear drop at range to angular scope clicks."
``n
## data-layer
`yamlyaml
DO:
  - "Strictly use Room DB and Proto DataStore as the exclusive Single Sources of Truth (SSOT). In-memory caching must be a reactive, read-only Flow projection of the database, not an independent SSOT."
  - "Never use ActiveSessionRepository or any singleton as an in-memory SSOT. All active session state must be persisted directly to disk or handled strictly within UI-scoped StateHolders."
  - "Reset the active calibration state only when calling ResetActiveCalibrationUseCase or completing SaveTargetSessionUseCase."
  - "Execute `& .\\scripts\\agent\\query_db.ps1 -Query \"...\"` to query SQLite databases without corrupting binary headers."
NEVER:
  - "Prematurely write unfinalized sessions to disk during active range sessions."
  - "Couple domain use cases or ViewModels to Room, Proto DataStore, or Android framework APIs."
  - "Use `adb exec-out ... > temp.db` to pull SQLite files, as it pipes standard output as text and corrupts binary headers."
``n
## design-system
`yamlyaml
DO:
  - "Use androidx.compose.foundation.text.input.TextFieldState for all text input components to eliminate async composition cursor jump bugs."
  - "Pass TextFieldState down to UI components rather than hoisting primitive Strings for complex editable forms."
NEVER:
  - "Use legacy String-based value/onValueChange pairs with remember(key) synchronization workarounds for formatting-heavy numerical inputs."
``n
## favorites-profiles
`yamlyaml
DO:
  - "Favorites uniqueness needs a normalized, case/collation-aware database unique index, not merely UI validation. Commits to Room DB MUST dispatch a use case. Require unique profile names and enforce required-field validation before saving."
  - "Prompt user with a discard-unsaved-changes dialog when navigating away with dirty state."
  - "Apply selected profile to active session when a profile card is tapped."
NEVER:
  - "Navigate back without prompting if there are unsaved changes in the profile form."
``n
## hit-factor
`yamlyaml
DO:
  - "Evaluate points and penalties strictly according to standard rulebooks (e.g. IPSC/USPSA 2024 Handgun Rules) (Minor vs Major power factor)."
  - "Ensure Raw Points floor is non-negative: max(0, Gross Points - Penalties)."
  - "Safely output Hit Factor = 0.0 if Stage Time <= 0.001s to prevent division by zero."
  - "Provide Tactical Break-Even Insights for C-to-A Aim Delay Window and Miss Make-Up Shot Break-Even Window. Validate HF > 0 to prevent divide-by-zero errors in these calculations."
  - "Ensure hit counts strictly respect target/round-limit stage constraints (e.g. required hits per target limits) where applicable."
  - "Decouple Hit Factor calculations from the UI into :core:model and :core:domain."
  - "Pass a session ID when launching from Shot Timer and load the data via a UseCase to strictly adhere to ID-only navigation."
NEVER:
  - "Allow negative raw points to be returned from HitFactorScore logic."
  - "Perform raw hit calculations directly in the UI layer."
``n
## mvi-architecture
`yamlyaml
DO:
  - "Declare all repository interfaces in :core:domain and implementations in :core:data."
  - "Expose public interfaces and navigation destinations via :feature:<name>:api modules."
  - "Place internal implementation, Compose screens, ViewModels, and private UI components in :feature:<name>:impl modules."
  - "Route cross-feature communication via :api contracts or domain use cases."
  - "Adhere to strict MVI principles: a single immutable data class representing the entire UI state, and a sealed interface representing all possible user actions."
  - "Expose a single onAction(action: UiAction) method in ViewModels for UI dispatch."
  - "Expose UI state via StateFlow<UiState> using Kotlin explicit backing fields."
  - "Isolate business rules and repository orchestrations into Single-Responsibility Use Cases."
  - "Return AppResult<T, AppError> for operations that can fail, rather than throwing uncaught exceptions."
NEVER:
  - "Introduce direct dependencies between two :feature:*:impl modules."
  - "Reference other feature :impl packages directly from a feature module."
  - "Fragment mutable state across multiple variables in ViewModels."
  - "Leak business logic and repository coordination into presentation layers (ViewModels and Composables)."
``n
## settings-prefs
`yamlyaml
DO:
  - "Define explicit unit precedence: effectiveUnits = transient override > granular preference > system default. Route all global unit mutations exclusively through UpdateUnitPreferencesUseCase."
  - "Strictly persist user preferences into Proto DataStore as the sole SSOT. Eliminate triple-writes to in-memory caches."
  - "Propagate exact UnitPreferences reactively via Flow emissions instead of imperative dual-writes."
  - "Keep Ballistics Table unit overrides strictly transient (BallisticTransientState)."
NEVER:
  - "Update unit state in isolation within a ViewModel or Repository without routing through UpdateUnitPreferencesUseCase."
  - "Create two-way side effects between unit dimensions (e.g. mutating distanceUnit must not touch scaleUnit)."
  - "Call UpdateUnitPreferencesUseCase from BallisticTableViewModel."
``n
## shot-timer
`yamlyaml
DO:
  - "Abstract AudioRecord behind a strict Service Provider Interface (SPI) to prevent Android framework bleed into the core domain."
  - "Execute AudioRecord on a dedicated high-priority worker thread (Process.THREAD_PRIORITY_URGENT_AUDIO)."
  - "Use 32-bit Float PCM Mono (AudioFormat.ENCODING_PCM_FLOAT) for audio format to eliminate integer wrap-around clipping distortion. Fallback to 16-bit PCM if unsupported."
  - "Dynamically query AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE and PROPERTY_OUTPUT_FRAMES_PER_BUFFER to keep the stream on the HAL Fast Path."
  - "Apply AudioRecord.setPreferredMicrophoneDirection() conditionally (API 29+ only) as a best-effort hint, not a guarantee."
  - "Implement addOnRoutingChangedListener (API 24+) to handle peripheral (Bluetooth / wired headset) connect/disconnect transitions."
  - "Evaluate the discrete first derivative (rise-time gradient) across consecutive samples for Live Fire detection."
  - "Map detection sample index to hardware frame position for sub-sample hardware timestamp synchronization."
  - "Engage a refractory lockout window (80-120 ms) upon shot detection and apply adaptive dynamic exponential decay masking."
  - "Declare ShotTimerService with android:foregroundServiceType='microphone' and initiate exclusively via direct user interaction while in the foreground."
  - "Hold active PowerManager.PARTIAL_WAKE_LOCK during recording to prevent CPU sleep, but guarantee its release in a finally block."
  - "Always manage AudioManager audio focus and explicitly abandon focus when recording stops to release OS resources."
NEVER:
  - "Rely on standard amplitude thresholding for gunshot detection."
  - "Apply hardware AGC, Acoustic Echo Cancellation (AEC), or Noise Suppression (NS)."
  - "Initiate ShotTimerService from the background."
``n
## sniper-mode
`yamlyaml
DO:
  - "Implement 3-degree-of-freedom point-mass numerical integration using piecewise linear interpolation. Enforce strict G1-vs-G7 selection based on the active profile."
  - "Calculate ambient moist air density using dry air pressure and saturation water vapor pressure."
  - "Dynamically compensate muzzle velocity for propellant temperature coefficients."
  - "Correct for rifle cant error, translating axial tilt into coupled elevation drop and lateral windage deflection."
  - "Identify transonic state (Supersonic, Transonic, Subsonic) and issue UI warnings when velocity enters the destabilization corridor (Mach 0.9 - 1.2)."
  - "Execute Weapon Employment Zone (WEZ) Monte Carlo with N=1000 iterations to evaluate hit probability."
  - "Offload intensive 3DOF and Monte Carlo calculations strictly to an injected CoroutineDispatcher token. Never hardcode Dispatchers.Default."
  - "Model uncertainty with defined Normal distributions (mean=0, stdDev=0.1 MIL for wind/15 fps for velocity), bounds/correlation, simulation runs minimum 100 samples up to 1000, converging early only if delta < 0.1%, and confidence-interval interpretation. Set explicit convergence criteria for Monte Carlo. Require deterministic pseudorandom seeds for all Monte Carlo weapon employment zone (WEZ) simulations to ensure testability."
NEVER:
  - "Run Monte Carlo simulations or 3DOF numerical integration on the main UI thread."
  - "Assume standard atmosphere without accounting for station pressure, temperature, and relative humidity."
``n
## target-analysis
`yamlyaml
DO:
  - "Store all domain coordinates (pure Kotlin `data class Point(val x: Float, val y: Float)`, calibrationPoint1, calibrationPoint2, aimPoint, TargetImpact.x/y) strictly in Normalized Image Coordinate Space ranging from (0.0, 0.0) to (1.0, 1.0)."
  - "Separate Transform Gestures (pan, pinch-zoom) from Action Gestures (tap-to-place, drag-to-reposition)."
  - "Evaluate canvas bounds, zoom scale, and active analysis mode dynamically via lambda suppliers to prevent stale closure bugs."
  - "Use canvas-space Euclidean distance with a touch slop radius for Euclidean Hit-Testing."
  - "Crop transition must check isConvex && isOrdered && area > minArea && !matrix.isSingular() in the transition guard. Saving target session to Room DB must route through a use case. Hardware stateholders (ScannerManager) must be pure Kotlin and use an injected scanner/crop port with Android/ML Kit implementations outside the pure module. Validate strictly convex polygon via vector cross-products of all 4 consecutive edges before executing homography crop."
NEVER:
  - "Store touch coordinates in raw device pixels or Compose Dp."
  - "Allow perspective document scanning with non-convex quadrilaterals."
  - "Use Android framework classes (like android.graphics.PointF or RectF) inside the domain or core data models."
  - "Assume raw canvas coordinates match image coordinates without explicitly applying EXIF rotation, scale, crop, and homography normalization matrices."
  - "Calculate convex hulls without minimum-area constraints, ordered vertices, and singular-matrix thresholds."
``n
## ui-navigation
`yamlyaml
DO:
  - "Orchestrate navigation via androidx.navigation3 (NavDisplay, entryProvider, rememberNavBackStack) inside AppScreenNavigation.kt."
  - "Implement NavKey and annotate with @Serializable for all navigation keys inside AppDestinations."
  - "Expose top-level destinations and screen routes via :feature:<name>:api modules."
  - "Resolve external deep links (app://ballistics, app://target) before Composable composition via AppDestinations.fromIntent(intent)."
  - "Use centralized motion specs from BallisticMotion for screen transitions (e.g. slideForward/slideBack, slideUpOverlay)."
``n
