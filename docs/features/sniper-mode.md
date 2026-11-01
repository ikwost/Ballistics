---
type: Feature Contract
title: Sniper Mode
description: Describes the tactical HUD, separate solver, and WEZ estimate boundaries.
tags: [ballistics, sniper, wez]
sources:
  - resource: ../../app/src/main/AndroidManifest.xml
  - resource: ../../feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/ReticleCanvasGeometry.kt
  - resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/util/SniperBallisticsSolver.kt
  - resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/util/MonteCarloWezSimulator.kt
  - resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/util/VectorBallisticsEngine.kt
  - resource: ../../core/data/src/main/java/com/eli/ballisticspec/data/weather/OpenMeteoWeatherDataSource.kt
  - resource: ../../core/data/src/main/java/com/eli/ballisticspec/data/sensor/AndroidDeviceSensorDataSource.kt
  - resource: ../../core/data/src/main/java/com/eli/ballisticspec/data/ble/AndroidBlePeripheralDataSource.kt
  - resource: ../../feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/WezSimulationSheet.kt
  - resource: ../../feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/SniperViewModel.kt
  - resource: ../../feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/TacticalSplitScreenScaffold.kt
  - resource: ../../feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/ReticleCanvasView.kt
  - resource: ../../feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/DensityAltitudeDialog.kt
  - resource: ../../feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/MovingTargetSpeedDialog.kt
  - resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/CalculateSniperSolutionUseCase.kt
  - resource: ../../core/model/src/main/java/com/eli/ballisticspec/core/model/ShootingProfile.kt
  - resource: ../../core/model/src/main/java/com/eli/ballisticspec/core/model/SniperModels.kt
  - resource: ../../core/model/src/main/java/com/eli/ballisticspec/core/model/AdvancedProfileModels.kt
status: stable
---

# Sniper Mode

The app explicitly declares `android.permission.INTERNET` for the online weather
adapter. This normal permission does not add a runtime prompt. Weather lookup
continues to use the existing fixed-coordinate request and existing failure UI;
the declaration does not establish local-range weather or network delivery.

Sniper Mode uses a separate solver, environmental inputs, and a vector reticle
HUD, beyond the simpler [trajectory table](ballistic-table.md). Follow the active
profile's declared drag model and units: public inputs and results still include
inches, grains, fps, and other named units even where integration normalizes
internally. The [HUD decision](../architecture/ADR-010-sniper-mode.md) explains
the separation.

## Tactical HUD and Split-Screen Architecture

The portrait layout employs `TacticalSplitScreenScaffold` with animated weight
distribution between the reticle scope viewport and controller deck. Animated
weights are clamped to 0.01 to 0.99 to satisfy Compose layout weight constraints,
and the controller deck is completely uncomposed when the scope is fully expanded
to prevent runtime crashes.

## Environmental Inputs and Provenance

The model defines five provenance labels (`MANUAL_INPUT`, `INTERNET_WEATHER`,
`DEVICE_BLE`, `PHONE_SENSOR`, `CALCULATED_TOOL`); labels alone do not establish
working acquisition paths. Manual input and calculated tools are implemented.
Phone sensors provide pressure when a barometer is available and orientation
when supported; missing hardware is represented in state. Optional online weather
fetches Open-Meteo using fixed Jerusalem coordinates (31.7683, 35.2137), not
device location. Network delivery and device accuracy have not been verified here.

The BLE adapter requests only the Environmental Sensing pressure characteristic.
Its parser has branches for pressure, temperature, humidity and wind speed, but no
range parser. The HUD collector requires a nonnull target range before consuming
BLE data and does not apply atmospheric readings. End-to-end BLE atmosphere/LRF
support remains incomplete; `DEVICE_BLE` is an available provenance label.

The Density Altitude tool now inverts the existing simplified moist-air model
using entered DA and temperature plus the HUD snapshot's humidity. It rejects
nonfinite or unsupported inputs before publishing pressure and atmosphere together;
only successful publication dismisses the dialog and recalculates the solution.
The [W10/W16 checkpoint](../audits/math/report.md#w10w16-density-altitude-inversion-checkpoint-2026-10-07--bounded-pass)
pins independent pressure fixtures and desktop dialog evidence. Supported model
inputs are −50–60 °C, RH 0–100% and station pressure 300–1200 hPa; Float DA
endpoint representation has a separately bounded ±0.001 hPa accommodation.
Dialog editing bounds remain −2,000–20,000 ft and −40–60 °C. Nonfinite initial
props use inert finite drafts and disable Apply until each affected slider is edited.
The dialog omits its former humidity-free pressure preview; rejected Apply
attempts keep the dialog open with retained slider drafts, clear inline error
feedback, and localized `core/common` strings (see [density-altitude feedback recovery](../reports/density-altitude-feedback-recovery.md)).
This is conformance to the existing model, not empirical density-altitude accuracy.
Dual-reference wind direction supports
both Direction-of-Fire (relative clock) and Compass North (absolute geographical)
modes with wind direction locking across target azimuth adjustments, and real-time
aerodynamic jump (AJ) correction.

## Moving Target Estimation and Reticle Subtension

Target speed estimation calculates linear velocity from angular subtension drift
over elapsed time using an integrated stopwatch. The vector reticle supports
trajectory subtension mapping along stadia lines, turret dial origin re-indexing,
computed main-solution hold/target overlays and separated
two-pointer gesture handling (distinguishing pinch and pan from double-tap recentering).

The [W14/W19 repair](../audits/math/report.md#w14w19-reticle-optical-mapping-and-range-label-checkpoint-2026-10-07--bounded-pass)
keeps calibrated marks fixed under SFP optical magnification while physical holds,
target angular sizes and signed lead use current/calibration scale. Digital pinch
scales both maps and pan translates both. MOA holds retain their stored MOA fields;
the public scale getter is unchanged. The built-in catalog currently contains FFP
reticles only, so SFP evidence covers the supported model/direct Canvas path.
The unsupported Subtension control and fixed stadia-range labels are removed;
the existing flag/state/action remain for compatibility. No range inverse replaces
them. Unsupported distance-squared stage overlays and pulsing indicators are now withdrawn by W15; per-stage physical solution context remains unavailable. Artistic size floors, calibration
below 1× and broader invalid-action handling remain open. Native desktop paint
checks passed; device gestures and measured optical calibration/distortion were
not tested.

## Simulation and WEZ Boundaries

Moist-atmosphere calculations use humidity for density altitude and sound speed.
The live firing solution now passes moist-air density to RK4 integration for the
represented station pressure, temperature and humidity. The [independent point-mass
reference](../audits/math/evidence.md#independent-humid-air-and-wind-point-mass-fixture-b03b16b19)
supports bounded numerical conformance, not measured field accuracy. Sniper SIMPLE bore
zeroing now uses represented dry zero temperature/pressure; public vector SIMPLE retains its legacy standard constants; the vector engine's separate COMPLEX
zeroing path does not mean every profile's COMPLEX zero field reaches the live solver.
`MonteCarloWezSimulator`
uses 1,000 samples with configurable deterministic seed, default 42. It does not
adaptively stop between 100 and 1,000 samples. It returns a Wilson 95% hit-probability
interval and covariance-based dispersion ellipses; the WEZ sheet displays the interval.
Repeatability of a seeded estimate is not real-world accuracy. APP-07 in the
[requirements register](../architecture/implementation-status.md) tracks these
remaining modeling and acceptance gaps. APP-12 through APP-15 also track match
handoff, DA inversion, BLE integration and location/weather boundaries.

The [W04 repair](../audits/math/report.md#w04-wez-wind-isolation-and-failure-boundary-checkpoint-2026-10-07--bounded-pass)
isolates signed wind displacement from total lead/cant/spin/Coriolis hold, uses
actual positive range and supplied positive nominal wind speed, and rejects
nonfinite inputs, unsupported tangent branches and derived overflow. Exactly zero
wind is supported only when all three wind SDs are zero. Ordinary WEZ failure
keeps the valid firing solution and leaves the estimate unavailable; stale failure
cannot clear a newer result, and coroutine cancellation propagates.
The current use-case interface still omits nominal wind speed/direction and uses
the simulator's 4.47 m/s default. Wind-angle SD is validated but unused numerically;
true-click context, target sizing floors and covariance/attribution heuristics
remain open. These guards and desktop
fixtures do not establish calibrated hit probabilities.

Trajectory truing reads the profile's declared velocity and distance units,
represented zero temperature/pressure, gun preset and riser, and true-click ratio.
Its bounded velocity/BC inverse search requires a finite signed bracket or an
endpoint within the 0.005 mil angular residual. The dialog suppresses unavailable
results and stale responses after edits, mode/profile replacement or dismissal;
session and saved-profile Apply preserve the velocity tag. These are the scoped
[W01 repair findings](../audits/math/report.md#w01-trajectory-truing-checkpoint-2026-10-07--bounded-pass),
not a field calibration guarantee. The dialog does not yet pass the HUD's current
atmosphere, wind, look angle or latitude. The existing three-field zero adapter
does not represent all COMPLEX zero parameters, and cancellation inside one
synchronous trajectory integration remains unmeasured.

[Match Management](match-management.md) stores sectors, stages and target entries;
its current load-stage callback opens this HUD without transferring entries.

Reticle/image coordinates remain physical under RTL. Hardware/sensor availability
and lifecycle belong to platform adapters; tool-dialog return behavior follows
current [navigation](../architecture/ui-navigation.md), returning to the HUD.

The [W09 withdrawal](../audits/math/report.md#w09-unsupported-distance-curve-withdrawal-checkpoint-2026-10-07---bounded-pass) removes the unsupported nominal-independent distance curve and Range view. Public curve methods and result field remain compatible but return empty; legacy nonempty values cannot expose the removed view. Scatter, H-Pareto, V-Pareto and Range Error SD remain. Public-route and desktop regressions pass; bounded source/math/tests/performance and substantive docs have independent high PASS after the recorded quota pause. No physical curve replacement, temperature/shape model or calibrated probability claim is supplied.

The [B15 checkpoint](../audits/math/report.md#b15-sniper-dry-zero-atmosphere-checkpoint-2026-10-07---bounded-pass) records bounded high source/math/test/performance PASS for the internal dry-zero adapter, using calibrated zero velocity and finite T/P before existing T -50..60 C/P300..1200 hPa clamps (profile form P<=1100). Public vector SIMPLE1.225/340.29, COMPLEX and live powder/moist ODE are preserved. Actual public/reference12/12 and shared-ODE2/2 are desktop numerical evidence; full zero RH/COMPLEX/powder/truing context and empirical spin/AJ accuracy remain unresolved.

The [W15 repair](../audits/math/report.md#w15-stage-overlay-withdrawal-and-chart-result-epoch-checkpoint-2026-10-07---bounded-pass) preserves public stage props/models, stage header switching and range-card lists/callbacks while withdrawing unsupported stage names/positions/rings from Canvas. Main computed solution overlays remain. Chart result-epoch evidence is separate from reticle geometry: desktop native6/6 and existing9/9 geometry do not demonstrate field optics or a replacement per-stage trajectory model.

The [W03 shared-contour checkpoint](../audits/math/report.md#w03-shared-target-contour-checkpoint-2026-10-08---bounded-pass) makes target type authoritative for both hit membership and actual scatter/reticle paint. Finite positive width/height and finite abs(aspect)<90 use prepared Double projection; IPSC/NATO app-template body/head/taper, independent-axis ellipses and rectangular A-zone share geometry. Legacy isCircular is retained for compatibility. These templates do not certify official target standards or field hit probabilities. Simulator rejects unsupported geometry before sampling; public invalid reticle geometry suppresses only its silhouette, retaining valid main holds, lead and marks.

Actual desktop model17/17, domain6/6 and SDK34 native11/11 pass after recorded REDs. Native reticle evidence uses MIL FFP at100m; scatter uses measured density2 and literal centimeter probes. Actual aspect control is0..60 degrees. General private malformed scatter dimensions remain unsupported/NOT_RUN, and hardware optics/GPU/gestures remain unverified. Scatter40cm viewport minimum, reticle4dp minimum/1.5ocular maximum and downstream .05m danger/Pareto dimensions remain separate artistic/statistical policies. No measured speed or calibrated probability claim follows from the mixed desktop probes.

W14 shared create/hold/marks/lead mapping remains active. Actual target sizing is now Double arithmetic in Canvas; its former Float targetSizePx helper is dormant. Existing target-size helper assertions are compatibility checks, with the new [W21 initial source finding](../audits/math/report.md#w21-dormant-target-size-helper-initial-high-audit-2026-10-08---source-fail-not_run) awaiting a separate direct regression/guard policy.

The [W05/W06 checkpoint](../audits/math/report.md#w05-statistical-reference-and-w06-interval-presentation-checkpoint-2026-10-08---bounded-pass) adds a fixed independent Rayleigh software reference and changes interval text to the point estimate plus actual stored lower/upper bounds with Locale.US punctuation. The four interval fields, existing Float Wilson calculation and sampling remain compatible. No new caption/resources or symmetric invented bounds are added. Actual Run-action desktop tests verify zero/near-endpoint supplied interval callouts under German Locale; the one-hit fixture is presentation evidence, not a one-hit simulated trajectory claim. Getter6/6, native 2/2, new helper 5/5 and fixed zero/all simulator controls 2/2 pass. W05 statistical fixture1/1 passes without probability tuning. Field coverage, W07/W08 statistical policy and W21 dormant sizing remain unverified/open.

The [W07 partial domain checkpoint](../audits/math/report.md#w07-population-moments-checkpoint-2026-10-08---domain-only-bounded-pass) replaces raw Float moments/fake spread floors with origin-centered Double population moments of the exact stored samples. Empty/nonfinite or unrepresentable results reject; singleton/repeated samples have zero axes. Engineering determinant/order roundoff limits preserve positive tiny minor variance. RNG, sampled impacts, hits, interval construction and rounded Gaussian drawing factors remain compatible. Domain source/test review passes; empirical/rank-specific coverage remains unverified.

The [W07/W22 renderer checkpoint](../audits/math/report.md#w07-renderer-and-w22-centroid-projection-checkpoint-2026-10-08---bounded-pass) now centers each ellipse on the validated compensated packed-sample mean and uses its own normalized negative Canvas rotation. The mean is cached by FloatArray identity; in-place mutation is unsupported. Invalid packed input suppresses ellipses only. Each ellipse independently validates ordered nonnegative finite axes and representable local-frame geometry: rank zero omits, rank one draws a diameter and tiny positive axes remain eligible. Target/crosshair/impact order and viewport are preserved.

The corrected controlled-background native fixture proves 15 / 12 old-Canvas RED -> 15 / 15 repaired GREEN; final helper cancellation 4 / 4, projection 12 / 12, contour compatibility 11 / 11 and interval callout 2 / 2 pass. New W22 references are software coverage; rounded rank-one confidence factors and non-Gaussian/field coverage are not calibrated. This supersedes the earlier resource-blocked native stage without attributing externally corrected resources to this writer. UI timing/allocation, native-bypass DI correctness and hardware/GPU behavior remain unverified. W08 summaries, W21 dormant sizing and private malformed viewport inputs remain separate boundaries.

The [W02 tall-target checkpoint](../audits/math/report.md#w02-tall-target-representability-checkpoint-2026-10-08---bounded-pass) guards the separate CalculateSightScaleFactorUseCase against nonfinite/nonpositive inputs, unsupported tangent branches and unrepresentable derived SSF/TCV values. It preserves R*tan(theta), expected/observed and 1/SSF, including a supported positive subnormal control. This utility has no live Sniper caller or Koin wiring, so its desktop 17 / 17 reference/boundary and four-case compatibility PASS do not establish HUD truing integration or measured scope calibration. W07/W22 documentation has final high PASS at B934A4; empirical confidence coverage, W08/W21 and hardware evidence remain open.

The [B20 dormant scalar checkpoint](../audits/math/report.md#b20-dormant-scalar-drag-checkpoint-2026-10-08---bounded-pass) corrects the separate public calculateDragAcceleration to conventional G1/G7 BC SI normalization. Finite nonnegative speed/Mach/density ratio and finite positive BC precede positive-zero handling; the .01f BC floor remains, speed is squared in Double and final Float representability is checked. Fixed scalar 19 / 19 and unchanged solver 17 / 17 / point-mass 3 / 3 pass. This scalar still has only a private unused zeroing caller; its repair changes no live trajectory routing and does not close the private loop's 3 s/.0005 s integration or validate field ballistics. Dormant timing/allocation is NOT_RUN. W02 documentation has final high PASS; W08/W21 and empirical/hardware gaps remain separate.

The [W21 dormant target-size checkpoint](../audits/math/report.md#w21-dormant-target-size-checkpoint-2026-10-08---bounded-pass) now guards positive finite consumed size/range/physical scale and uses Double intermediates before requiring representable positive Float pixels. Rounded MOA conversion and positive subnormal support remain, with no cap or artistic floor. Its 14 / 14 reference/boundary and old geometry 9 / 9 PASS supersede the earlier pending direct-helper status. The helper still has no actual Canvas caller after W03; two ordinary FFP/SFP calls in one geometry test are dormant compatibility, not paint or optical evidence. Actual Canvas sizing/marks/holds/lead are unchanged. Dormant runtime/allocation/field evidence is NOT_RUN; broader private/artistic geometry, W08 and hardware gaps remain. B20 documentation has final high PASS at 57215.

## Modeled variance summaries and localized limits, 2026-10-09

The [W08 checkpoint](../audits/math/report.md#w08-modeled-variance-summaries-and-localized-presentation-checkpoint-2026-10-09---bounded-pass) supersedes the older heuristic-summary boundary. It models represented-gain range curvature/clutter variance in Double, includes cant in both axes, assigns modeled horizontal wind to speed and gives unsampled wind angle zero. Largest grouped 2D variance trace selects a stable source token with fixed ties, all zero None; it is not an explanation of observed misses. Exact seeded impacts/hits/Wilson/ellipses/spread remain compatible. Empirical sensitivity gains and ideal distribution assumptions remain uncalibrated.

The three localized captions describe modeled variance. Notes explain unsampled angle, cant in the vertical denominator without a displayed cant bar (shown components may total less than 100 percent), and fixed click bias excluded from variance. No quantitative bias value or public cant field is inferred from centroid or added to the schema. Eleven tokens/four old labels map to shared core/common resources; unknown text stays visible. Existing Run/result guards/controls/tabs and physical drawing code remain unchanged. Only6dp before new notes resolves inspected Pareto paint intrusion without altering the viewport.

Final unchanged UI 19, actual German/Hebrew/Arabic/Persian4, ellipse15, contour11 and Wilson2 desktop tests pass, with retained language parity 4. The resource block adds17 keys to all 75 files / 760 keys while preserving old bytes/aliases. Fil/tl Air drag is a recorded English technical fallback; translations are drafts and parity is not linguistic certification. Desktop captures are readable/clear of overlap, not hardware/font/fullscreen or all-language quality proof. Native Koin bypass leaves DI validation NOT_RUN. Full-simulation timing is mixed/+184 B allocation and does not measure UI speed. W21 docs 0727 have high PASS; current102/history, wider queue, private/artistic policy, empirical/device evidence and final source reconciliation remain open.


## Shared picker boundary checkpoint, 2026-10-09

[O05 shared picker checkpoint](../audits/math/report.md#o05-bounded-picker-indices-and-current-callback-checkpoint-2026-10-09) repairs count/start Int overflow, both actual index routes and captured selection callback with bounded complete Long cycles and current callback state. Normal lists retain 10000 cycles, intermediate large lists fewer, and only n > Int.MAX_VALUE/2 uses one cycle; it is not universally endless. The picker still emits unitless index/original option T, and callers retain physical-unit interpretation. Empty/clamp/finite/singleton behavior, geometry/effects/haptic and Sheet exact-option commit/view policy are unchanged.

High source PASS and unchanged core/native 12 + 12 establish bounded software behavior. Corrected modal controls use observed desktop accessibility/public dialog dispatcher, not physical touch/back; device instrumentation, runtime/allocation and geometry/reorder/reset policies remain unverified. No Sniper solver, reticle, WEZ kernel, resource or storage behavior changes in O05. W08 corrected doc gate has high PASS while frozen earlier metadata remains historical; current 102 and final reconciliation/wider queue remain open.


## W11 target milling and range presentation checkpoint, 2026-10-11

[W11 checkpoint](../audits/math/report.md#w11-target-milling-and-range-presentation-checkpoint-2026-10-11) records bounded source/test HIGH PASS 2DB9FF93 and final selected helper 27 + native Display 21 of 22 + whole ViewModel 33 = 81 PASS. Native exits are 0/0/0 with actual incremental=false compiler records 9/22/9. Double finite-positive validation rejects invalid Custom input without fallback, repairs unsafe intermediates and requires representable positive Float meters without an Int cap. Valid presets preserve ordinary legacy Float callback bits after validation; unsafe preset intermediates use promoted results. MIL/MOA constants, >.05 angle, >10 apply, quantization, units, callback and dismiss contracts remain.

Exact two-sided display guards retain ordinary Dialog/HUD rounding and Card meter truncation, with finite-large Locale.US scientific output and nonfinite placeholders. Separate yard constants remain; Card independently guards canonical/meters-to-yards values before consuming the HUD transit. Nonfinite Slider presentation uses existing 25 m only and leaves canonical state/callbacks unchanged; finite values remain exact.

Legacy-helper FIRST baseline 26/17 genuine failures/9 controls becomes unchanged 26 PASS; the new preset overflow control was already-supported FIRST coverage. Original native Display 20/14 failures separate 12 display regressions, one NaN Slider exception and one idling fixture failure. Slider recovery/no-emission assertions are later GREEN-only. Default-preset 508 m callback integration is separate FIRST coverage. The initial GREEN exact508 failure is retained; reviewed source compatibility repair changed no oracle or tolerance.

The public Custom500 route remains software text/callback/IME/layout UNVERIFIED after three desktop idling hypotheses, and the last fixed720dp precondition passed before idling. Its unchanged fixture is retained; final actual filter excludes exactly `hudMillingAppliesCanonicalMetersAndDismissAction`. No all22/full40/fullDialog GREEN or fourth retry is claimed. Physical-device Custom/IME parity is TODO after software work because this desktop route idled and no emulator/device ran. DI under native Koin bypass, optical accuracy, full lifecycle, timing and allocation are NOT_RUN. O(1) arithmetic does not establish runtime performance; parsing/formatting depend on text length.

T15 docs B527E1CC now have HIGH PASS while frozen pending history remains. Current102/original99, initial matrices and findings remain unchanged. This bounded append leaves wider queue and final source reconciliation open.


## Moving-target stopwatch and current-input estimate, 2026-10-12

[W12/W18 checkpoint](../audits/math/report.md#w12w18-moving-target-stopwatch-and-speed-checkpoint-2026-10-12) records bounded source/test HIGH PASS E2CF1C77 and unchanged selected 79 PASS. Start/Stop use synchronous monotonic elapsedRealtime timestamps; private Long carry excludes paused time without reconstructing milliseconds from public Float seconds. The existing 50 ms ticker checks generation/running state before publication. Public elapsed Float still loses long-duration detail. Stopped estimates refresh with subtension, selected-reticle/profile unit, manual/step/card/match/stage/BLE range changes inside atomic transforms.

The generic subtension remains in selected reticle MIL/MOA, using the same small-angle divisors 1000/3437.75 with guarded Double intermediates and final positive finite Float speed. Only valid stopped speed above the existing 0.1 m/s policy applies, with broadside 90 degrees and success-only dismiss; rejected Apply preserves target speed/heading/dialog. Reset keeps public zeros. Actual unit captions reuse existing shared two-decimal formats, unavailable values show an emdash, and the public dialog wrapper remains. At this 2026-10-12 checkpoint, original Slider.value/callback and resource/layout code were unchanged and hardcoded title/prose remained a localization gap (subsequently extracted to `core/common` across all 75 locales in the 2026-10-22/23 localization checkpoints below). Metric finite-large auxiliary display has direct coverage, imperial large conversion source inspection only.

The checkpoint separates genuine VM/native/large REDs from initial outer-host measurement failures, NaN Slider compatibility and later GREEN-only assertions. Actual desktop dialog/root bounds and Locale.US controls do not establish calibrated angular drift, lead accuracy, every font/language or hardware lifecycle. DI under native bypass and runtime/allocation are NOT_RUN. Crucial device start/stop/pause/background/reticle/BLE checks are TODO after software work; no emulator/ADB/device ran. W11 docs have final HIGH PASS A92577BA while historical statuses remain; current 102 and final current-source reconciliation/wider groups remain open.


## Physical wind-clock dial boundary, 2026-10-12

The [W13 checkpoint](../audits/math/report.md#w13-wind-dial-and-clock-boundary-checkpoint-2026-10-12) has bounded source/test HIGH PASS96E6C368 and 108 selected PASS. Finite clock hours normalize modulo 12 before degrees; zero/turns map 12. Actual DOWN/DRAG top 12/right 3/bottom 6/left 9 and near 1-degree inputs remain physical under LTR/RTL. Exact center/nonfinite points emit no direction; invalid actions are rejected before changing state/provenance or scheduling recalculation and invalid direction props show emdash without wind/gust vectors, keeping ring/ticks/bore. No radial deadzone or arbitrary cap is added. Negative tiny normalized Float hours may round 12; positive subnormal degree bits 30 remain supported.

Compass/locked geographic-minus-heading behavior, manual callback interpretation and its legacy degree-sync limit, speeds/AJ formula/sign, solver/public units/API/state/schema and layout remain unchanged. Genuine first-assertion math 14/9, VM 10/8 and native 31/17 RED becomes unchanged 55 GREEN with existing 33/20 compatibility. Initial BLE StateFlow compilation failure 1 is fixture-only; twenty-one controls already passed. Wrapped/huge paint and zero-solver checks behind prior failures are GREEN-only; NaN rounding precedes baseline measurement/paint. Native bounds 160dp/density 1 and root 720x 252 establish desktop software behavior, not device/field accuracy.

All 4,440 inherited reference leaves and owned production inverses are exact. O(1) conversion/fixed 12 ticks does not establish runtime/allocation; DI under native bypass, callback replacement, hardcoded label localization, speed-input robustness, full lifecycle and final source scan remain NOT_RUN/open. Crucial device touch/drag/center and compass/lock parity is TODO after software work because no device/emulator/ADB ran. W12/W18 documentation now has final HIGH935293FC while its frozen pending history remains; wider repair groups and audit reconciliation are unfinished.


## Primary aerodynamic-jump publication, 2026-10-12

The [W17 checkpoint](../audits/math/report.md#w17-primary-aerodynamic-jump-publication-checkpoint-2026-10-12) replaces the duplicate nominal-stability preview with the exact primary solution AJ value under existing generation/input guards. During recalculation, the previous valid primary solution, aerodynamic-jump value and range-card solutions remain visible through the 30 ms debounce and background solve; only the WEZ result is cleared immediately. Before the first solution or on calculation failure, the primary solution is null, aerodynamic jump is zero and card solutions are null; late inactive-card and stale results cannot supply it. Relative wind clocks/locking and solver math remain unchanged. Software publication and real-profile twist/length agreement pass; empirical aerodynamic-jump accuracy, physical-device behavior and runtime/allocation distributions were not measured. Persisted/editable LEFT_HAND is still ignored by the profile-overload solver handoff, which retains the raw right-hand default; signed fake publication tests do not establish left-hand profile support.


## Profile twist-direction handoff, 2026-10-12

The [B18/B19 checkpoint](../audits/math/report.md#b18b19-profile-handedness-handoff-checkpoint-2026-10-12) supersedes the earlier LEFT_HAND handoff limitation. The profile overload now forwards the existing typed twist direction to the raw solver Boolean. Existing LH/LEFT aliases select left-hand behavior; RIGHT_HAND, unknown/empty names and null profile retain the right-hand fallback. The unchanged solver supplies signed spin drift/AJ and W17 publishes its primary AJ exactly. Profile persistence, stored inches/grains/FPS, formulas and public contracts remain unchanged.

HIGH source/test PASS C2905A41 and99 named software tests verify forwarding and publication; they do not establish empirical spin/AJ accuracy. Atmospheric density still recomputes from model T/P/RH. Physical-device/lifecycle parity, DI correctness and runtime/allocation remain NOT_RUN; device verification is TODO after software tasks with no emulator/ADB run. W17 documentation has final HIGH26569C08 while all historical snapshots remain.


## W20 unsupported turret revolution display checkpoint, 2026-10-12

[W20 checkpoint](../audits/math/report.md#w20-unsupported-turret-revolution-display-checkpoint-2026-10-12) has bounded source/test HIGH PASS7CEDB6FF/39 pins and unchanged native6/6 PASS, exit0 (baseline6/5FAIL/1 compatibility PASS).

The existing click-size preference supplies angular value per click, but no actual turret revolution capacity. W20 withdraws the elevation REV calculation based on assumed 100 MIL/60 MOA clicks per turn and both knobs' modulo-100 progress arcs. Counts, angular values, gust text, dialed toggle/reset, neutral rims and twelve fixed grooves remain. No physical capacity, calibration, new API/schema, solver formula or unit change is introduced.

The measured desktop annuli33..46dp/density1 retain neutral rims672 each with zero primary-blue pixels; original blue336/94 demonstrates the withdrawn arcs. Counts/angles/gust/toggle/reset compatibility already passed baseline and stays GREEN. Five hunks/six operations preserve public/private contracts; strict byte-equality evidence replaces stopped inverse-preparation attempts. Compiler records distinguish23 selected from22 executed incremental=false.

This supersedes only the unsupported revolution-display subset. Physical rotation/calibration remains scoped and unverified. Desktop native software conformance does not establish field/scientific accuracy, runtime/allocation or physical-device behavior; DI correctness under invocation-only Koin compileSafety=false is NOT_RUN. Crucial device paint/touch/toggle/reset parity remains TODO after software work; no emulator/ADB/device/ARTEMIS ran. Current 102 cases/original 99 matrices and historical findings remain unchanged; current-source reconciliation is NOT_RUN, with B13/B10 near-range and A08 still open.

B18/B19 source C2905A41/141 pins,99 PASS and documentation035B18FC/24 pins remain historical closures. This append preserves old prefixes and awaits separate HIGH documentation review.


## B13 dormant temperature-node software checkpoint, 2026-10-12

[B13 checkpoint](../audits/math/report.md#b13-dormant-temperature-interpolation-and-profile-guards-2026-10-12) validates the dormant Celsius/FPS node table and FPS-per-F sensitivity. Double affine arithmetic with exact represented snapping supports empty/single and sorted-copy multi-node interpolation/extrapolation; nonfinite/nonpositive nodes, duplicate +/-0, invalid fallback/query/sensitivity and nonpositive/nonfinite final Float are rejected. Domain/direct-save and private equivalent Favorites guards preserve invalid legacy raw visibility, prior valid draft, safe JSON persistence and removal recovery; inactive valid raw nodes remain unchanged. No API/schema/UI state/resources or PrepareDraft change occurred.

This does not connect stored nodes to the live solution. Real-profile empty/nonempty x enabled/disabled FIRST coverage confirms that the existing live ambient-based estimate remains independent of the table. Live consumption, full zero-temperature/environment context, node feedback and empirical thermal calibration remain OPEN. Frozen affine references establish bounded software conformance, not physical thermal accuracy.

The live solution uses the manually entered profile MV normalized by its stored velocity-unit tag. Its existing ambient-based estimate is `liveV0Mps = (manualV0Mps + fpsToMps((liveAmbientC - zeroAmbientC) * 1.8 * sensitivityFpsPerF)).coerceIn(100f, 2000f)`: the Celsius difference becomes a Fahrenheit difference, sensitivity produces an FPS shift, and the shift is converted to m/s before the 100-2000 m/s clamp. `ZeroConditions` transports zero distance, ambient temperature and station pressure; it does not transport stored `zeroPowderTempCelsius`. Stored `MvTempNode` values carry only Celsius/FPS, with no temperature kind, calibration identity or reference-MV context, and remain dormant in the live solution. A physical ammunition-temperature model requires a separately defined policy, dataset and calibration; it is not implemented. Manual MV, existing guards and node dormancy remain unchanged. Historical selected159 PASS is retained evidence; this documentation clarification reruns or recertifies no tests.

Original RED12/6,14/1 grouped and81/3 plus first GREEN81/2 incorrect save-counter fixtures remain archived. Two HIGH-approved source-derived counters follow initial save plus active selection's second save; fresh VM81 passes with native0 and9 actual incremental=false compilers. Prior unchanged78 PASS gives159 selected PASS. Numerical expectations/tolerances are unchanged; FIRST coverage and GREEN-only later assertions remain qualified. Performance/allocation, DI under bypass and hardware/lifecycle are NOT_RUN; crucial device checks are TODO after software work, with no emulator/ADB/ARTEMIS. Current102/original99 and historical closures remain preserved; combined HIGH review and wider reconciliation remain open.


## W23 initial source audit and chronological HIGH handoffs, 2026-10-12

Fresh Sol 6.1 HIGH, under the explicit user model override, completed the initial W23 source audit; this is separate from the historical Astra audits. The current inventory is now 103: original 99 plus O05, W21, W22 and W23. Earlier counts, packets and pending-review statements remain chronological history. The parent-transcribed handoff records the source hashes and bounded dispositions; it is not a fabricated reviewer-authored artifact.

W23 maps qualitative mirage/foliage card selection to fixed Float average wind speeds {0.5, 1.8, 2.9, 4.5, 6.7} m/s. MirageWindGuideDialog invokes onSelectWindSpeedMps(card.representativeMps); SniperHudScreen emits UpdateWindSpeed(averageMps = it, gustMps = it * 1.4f). The fixed values are positive and finite and each emitted pair has gust >= average. Values fit the rounded mph/m/s card ranges; the highest 13+ mph card still selects fixed 6.7 m/s and supplies no universal upper bound. UpdateWindSpeed preserves direction. This is bounded source correctness PASS, not scientific calibration. No pinned primary cue-to-speed or 1.4 gust basis exists in this handoff; the calm versus line-of-sight description remains scientifically UNVERIFIED.

Dependencies are U16/W13/O02/B16. The five-card callback is O(1) by source; active-card update maps n range cards, and background solver scheduling is inherited. Runtime allocation, DI correctness, empirical accuracy and device behavior are NOT_RUN. Existing SniperViewModelTest, SniperAsyncPublicationTest and SniperBallisticsSolverTest are downstream coverage only; a focused W23 mapping test was not executed. The preserved windForCard policy uses each card average with shared global gust: an inactive average 7 m/s may later pair with 0.7 m/s gust. This remains W13/O02 POLICY_OPEN, not a confirmed W23 numerical defect; no production repair or interface change occurred.

The separate HIGH horizon closure at packet SHA02FFABE80451F55D5DE7F01ABAD02AF494912DDF6622278274542AB7817419D2 is bounded PASS for the two frozen fixtures only. Apex-origin omission and the all-input Double/RK4-to-Float transfer remain UNVERIFIED_SOURCE_LEAD. The HIGH current-table performance handoff at packet SHA4414D017F3AF89505862C0A2FC58844B2A49CD5BE197E3E348C9E5416EB485AE records 20 warmups and 21 samples: median 1.1133 ms, lower P90 1.3928 ms, range 1.0063..1.5576 ms, and 22496 allocated bytes in every calling-thread sample. It is current-only evidence and supports no causal near-zero before/after performance claim. Original packets are unchanged. Resource presentation/physical-bound review remains pending; no locale changed. Device parity remains TODO after software work.

Evidence: [parent-transcribed W23 HIGH handoff](../audits/math/reference/model-data-w23-v1/w23-parent-transcribed-high-handoff.json).


## Model/data corrected source-mapping handoff, 2026-10-12

The direct completed fresh HIGH read-only handoff approves exactly 42 corrected core/model and core/data source routes, with 42/42 frozen source-hash matches and no mapping-review exceptions or new case candidates. This approves source mapping only, not universal numerical or scientific correctness. The immutable transcribed handoff retains the reviewer IDs, anchors, roles and reasons. Routing schema translation records integration/delegate as caller, implementation composites as implementation, and nine explicit noncalculating exclusions as cosmetic (the existing schema transport category), with reviewer_role preserved. All mapped math retains proposed-review because the frozen generator lacks approved-mapping support; those files remain generator REVIEW pending a separate tooling-policy extension. The 42-row mapping approval is therefore distinct from full current-source reconciliation.

Inline model conversions remain independent implementations, not aliases. Both dormant W08 cumulative getters remain separate implementations; physical migration and serialization metadata remain included. The initially questioned session-unit lead is DISMISSED: unit-system documentation explicitly records normalized-yard sessions versus tagged raw profile values, and getTargetSessionsStream has no production restoration consumer. No new confirmed source defect is claimed. Preset provenance, official silhouette equivalence, precision-divisor calibration, hardware accuracy, below-1x optics and empirical temperature behavior remain scientifically UNVERIFIED. Existing historical U09/U19/W03/W06/W08/B13 evidence was read; no test was rerun or pin recertified. Runtime/allocation, DI, real migration recovery and hardware/device evidence remain NOT_RUN.

Only these 42 routes and the existing three W23 integration paths changed. The other 398 route records retain their exact prephase values. The original 98 exact resource exclusions remain pending separate presentation/physical-bound review. Generator/tooling tests/workflow and historical scan/generator archive are unchanged. The frozen generator's hardcoded sentence that W23 is outside the inventory is stale after registration; the validated inventory and inverse contain 103 cases. Correcting that presentation and approved-mapping semantics requires the separate fresh tooling phase.

Evidence: [exact corrected 42-row HIGH handoff](../audits/math/reference/model-data-w23-v1/model-data-high-handoff.json).


## Stage countdown and retained source leads, 2026-10-13

The [W24 initial HIGH source audit](../audits/math/reference/sniper-source-record-v1/w24-initial-high-audit.json) describes the independent HUD countdown: default/reset90 nominal integer seconds, then delay1000ms/decrement one tick until0; pause preserves the last published integer. Header mm:ss uses integer division/remainder by60 and urgency<=15 only while running. Current callers bound values0..90. This is bounded source tick semantics; accumulated scheduling drift, discarded partial pause delay, background/lifecycle timing and elapsed-time accuracy remain UNVERIFIED/OPEN. W18 monotonic moving-target stopwatch and stored match stage time limits are separate; no stage-limit persistence/handoff is claimed. Tick/header virtual-time regressions remain NOT_RUN.

The completed [37-file HIGH source reconciliation](../audits/math/report.md#sniper-completed-source-review-registration-2026-10-13) retains three [full source leads](../audits/math/reference/sniper-source-record-v1/open-source-leads.json): metric Avg/Gust footer uses average*1.5 while stored gust may follow mirage1.4/shared-card policy; raw HUD Add distance NaN reaches card roundToInt before solver handling; portrait card highlight receives stage ID while card selection updates a separate card ID. Their statuses respectively are SOURCE-CONSISTENCY LEAD, SOURCE/API-CONFIRMED REACHABLE LEAD and SOURCE-CONFIRMED PRESENTATION LEAD. Runtime reproduction/regressions remain NOT_RUN; no repair is claimed. Stored-vs-estimated gust labeling/provenance needs product clarification, while scalar gust science remains UNVERIFIED. Existing contour/reticle/dormant helper repairs, withdrawn unsupported overlays, WEZ assumptions, temperature/truing contexts and hardware limits remain independent. Source routing approval does not close these leads or establish field accuracy.


## Final nondevice integration checkpoint, 2026-10-19

The [elapsed countdown packet](../audits/math/reference/countdown-elapsed-v1/report.md)
supersedes the prior tick policy: the independent HUD starts at90 seconds,
captures an elapsedRealtime deadline at action time, includes delayed/background
wakes, preserves exact paused milliseconds and displays ceiling seconds. Reset
is stopped90; zero remains stopped0. Generation/cancellation guards reject late
writes. Stored stage.timeLimit remains unwired and W18 is unchanged. Four named
GREEN runs total56 PASS, including runtime-graph protection without DI bypass;
actual device background delivery remains DEFERRED.

The [cancellation checkpoint](../audits/math/reference/cooperative-cancellation-green-v1/report.md)
records162 bounded PASS. Suspend work checks captured coroutine context through
active zero/primary RK4, truing and WEZ prepare/sample boundaries. Public
synchronous behavior and frozen numerical/RNG compatibility remain bounded by
the original fixtures. Physical accuracy and current performance are not inferred.
The existing B13 ambient/manual-MV clarification remains authoritative: powder
zero transport and live node consumption are absent; historical159 PASS is not
rerun or recertified.


## Independent wind display checkpoint, 2026-10-20

[Both wind dial layouts](../reports/wind-speed-preference.md) now follow the independent
mph/m/s/knots/km/h preference. Existing settings observation publishes the enum;
canonical m/s, stored gust, physical direction and slider/solver behavior remain.
Fresh121/121 selected host cases and debug assembly pass with HIGH review.
Device validation is retained for the consolidated implementation handoff.

## Independent atmosphere display checkpoint, 2026-10-20

[Atmosphere sheet and DA readouts](../reports/atmosphere-unit-preferences.md) now follow
independent temperature, pressure and altitude preferences. Canonical sliders,
drafts, provenance and solver scheduling retain their contracts. Fresh66 selected
host cases, debug assembly and HIGH source/evidence review pass. DA rejection
feedback and localization follow in the remaining implementation queue.

## Independent energy display checkpoint, 2026-10-21

[Both HUD layouts](../reports/energy-unit-preferences.md) now follow the independent
joule/foot-pound preference. Existing settings observation forwards the enum;
canonical solution data and calculation counts remain unchanged. Historical HUD
integer truncation remains. All 78 selected host cases, assembly and HIGH review
pass within the report's scope; device and physical accuracy remain separate.
