---
type: Audit Evidence
title: Primary-source calculation evidence at 3550f351
description: Records external standards, source-backed fixtures, tolerances and limits for the application math audit.
tags: [audit, math, evidence]
sources:
  - resource: inventory.md
  - resource: ../../../core/domain/src/main/java/com/eli/ballisticspec/domain/util/VectorBallisticsEngine.kt
  - resource: ../../../core/domain/src/main/java/com/eli/ballisticspec/domain/util/MonteCarloWezSimulator.kt
  - resource: ../../../core/model/src/main/java/com/eli/ballisticspec/core/model/HitFactorModels.kt
status: draft
---

# Primary-source calculation evidence

This packet is for the read-only mathematical audit at `3550f35125667b7a87838c52bb5f1c2a674834af`. Values below are **independent expected outputs** only where the cited primary source establishes the definition, table, rule or API contract. A reference identity can catch an implementation error without validating a point-mass trajectory against chronograph data. Tolerances are selected for the stated fixture and output before running the application; they are not a universal ballistic accuracy threshold. All tolerances include Float rounding where the production return type is Float. External source links were checked 2026-10-01; linked rulebooks/APIs may be revised later.

## Physical units and angular geometry (U01–U03, U10–U18, T07, W02/W11/W12)

The [NIST SI conversion table](https://www.nist.gov/pml/special-publication-811/nist-guide-si-appendix-b-conversion-factors/nist-guide-si-appendix-b8) and [NIST Handbook 130 conversion appendix](https://nvlpubs.nist.gov/nistpubs/Legacy/hb/nisthandbook130-2006.pdf) give the international inch as 0.0254 m, foot as 0.3048 m, yard as 0.9144 m, grain as 64.79891 mg, and foot-pound force as 1.355818 J. [NIST angle definitions](https://www.nist.gov/pml/special-publication-811/nist-guide-si-chapter-5-units-outside-si) give 1 MOA = π/10800 rad. The pressure conversion uses NIST's *conventional* inch of mercury, which is a defined pressure unit rather than a current thermometer reading. Use the app's declared storage meanings when testing round trips.

| Fixture, input units | Independent expected output | Acceptance tolerance and scope |
| --- | --- | --- |
| 100 yd → m; 1 in → cm; 3000 ft/s → m/s | 91.44 m; 2.54 cm; 914.4 m/s | absolute ≤0.0002 m, 0.00001 cm, 0.0002 m/s respectively for Float; round trip relative ≤2×10⁻⁶ for these magnitudes |
| 1 grain → g; 1 ft·lbf → J | 0.06479891 g; 1.355818 J | absolute ≤2×10⁻⁸ g and ≤2×10⁻⁶ J; these test U12/U18 factors only |
| 20 °C → °F | 68 °F | absolute ≤1×10⁻⁵ °F and round trip ≤1×10⁻⁵ °C; test negative temperatures too |
| 29.92 inHg → hPa, using app factor 33.86389 | 1013.2075888 hPa | absolute ≤0.0002 hPa; distinguishes conventional 29.92 inHg from 1013.25 hPa standard atmosphere |
| 1 MOA at 100 yd; 1 mrad at 100 yd | 1.04719758 in and 3.6000012 in using `distance×tan(angle)` | absolute ≤0.00002 in and ≤0.00001 in for app's small-angle constant; use exact trig only as reference |
| Tall target: range 100 m, dial 0.01 rad, observed 1 m | expected shift 1.0000333347 m, sight-scale factor 1.0000333347, true-click ratio ≈0.9999666664 | absolute ≤1×10⁻¹⁰ for Double outputs; pole, NaN, infinity and nonpositive cases require explicit handling decision |
| Two impacts (0,0) and (3,4) px; 1 px/in; aim (0,0) px | extreme spread 5 in; MPI x=1.5 in, y=−2 in; mean radius 2.5 in | absolute ≤1×10⁻⁵ in; image y increases downward; also test scale independence at 10 px/in |
| Offset 3.4377468 MOA, spread 0 MIL, metric target card | elevation subtitle ≈+1.00 MIL while spread remains 0 | absolute display rounding ≤0.01 MIL; this fixture isolates T16 from T08 and is a regression lead, not a trajectory benchmark |

Independent proportional and symmetry checks: changing a reference length from 1 in to 2 in at fixed pixel segment must halve pixels/in and double resulting measured inches; translating all points by the same pixel vector must leave spread and radius invariant; x reflection reverses MPI windage but preserves spread; 90° normalized rotation preserves pairwise pixel distance only if aspect-ratio changes are handled consistently. These are geometry invariants, not empirical projectile evidence. The test set must include zero, negative, nonfinite and degenerate values even where the documented scientific domain excludes them.

## Profile save and temperature-node unit boundaries (U06)

The [U06 frozen packet](reference/u06-profile-foundation-review-packet.json) pins
actual domain save, ViewModel save/draft and Compose button RED/GREEN stages.
The physical conversion above defines metric 800 m/s as 2624.671916 FPS;
the actual Add-node callback accepts an absolute 0.001 FPS Float tolerance.
Imperial 2800 FPS is unchanged. Temperature nodes remain Celsius: an empty table
starts at 15 °C and an existing 25 °C node proposes 35 °C, preserving the existing
10-degree sequence. These identities establish unit storage, not a calibrated
temperature/velocity response or interpolation model.

Raw stored distance and zero distance use their declared unit tag. Existing form
bounds are inclusive 1–2743 m or 1–3000 yd; exact endpoints remain accepted, while
0.99 and the maximum plus 0.01 reject before rounded display can hide the value.
The existing advanced validator bounds remain unchanged: temperature −50–60 °C,
pressure 300–1100 hPa, RH 0–100%, powder temperature −50–70 °C, look angle
−85–85°, azimuth 0–360°, crosswind −45–45 m/s, centimeter offsets −100–100,
twist 5–35 in, bullet length 0.20–3 in, SSF 0.5–1.5 and legacy height/offset
0–100 in. Persisted elevation/windage meter offsets multiply by 100 before
centimeter validation; ±1 m remains valid and ±1.0001 m rejects. Separate latitude
is finite within ±90°; riser is finite/nonnegative. These are existing supported
form ranges and bounded policy guards, not scientific measurement guarantees.

GREEN executes 51 nonfinite requests over 17 advanced numeric fields, no-write
checks, positive-field and selected endpoint fixtures, plus corrected-request
recovery. The grouped RED tests stop at their first failure; they do not prove 51
independent before-repair failures. Rejection preserves repository/activation
counters. Blank optional grain remains valid. Edit metadata fixtures assert exact
preservation of the four fields absent from `ProfileInput`, while the ViewModel
tests normal and restored-draft uneditable latitude and raw velocity/tag pairing.
Existing `DatabaseError` carries advanced failures through generic failed-save
presentation; no database failure or new sealed error category is inferred.
Other zero-field draft preservation, node validity, B13/U06 interpolation and live
consumption remain outside this evidence.

## Drag, atmosphere and numerical trajectory (B01–B21, W10/W16)

[NASA's drag equation](https://www1.grc.nasa.gov/beginners-guide-to-aeronautics/drag-equation/) states `D = Cd·ρ·V²·A/2`; [NASA's equation-of-state explanation](https://www1.grc.nasa.gov/beginners-guide-to-aeronautics/equation-of-state/) and [speed-of-sound derivation](https://www.grc.nasa.gov/WWW/k-12/VirtualAero/BottleRocket/airplane/snddrv508.html) supply dimensional checks. These support velocity-squared drag, pressure/temperature density and sound-speed relationships. They do **not** establish how this code's BC and interpolated `Cd` should be scaled together.

[JBM Ballistics' downloads provenance](https://jbmballistics.com/downloads.html) identifies its G1/G7 `Cd`–Mach tables as obtained from the US Army Ballistics Research Laboratory. It publishes [G1](https://jbmballistics.com/downloads/mcg1.txt) and [G7](https://jbmballistics.com/downloads/mcg7.txt) plain-text data, with Mach in the first column and dimensionless `Cd` in the second. This is a primary published data set for **table coefficient comparison**, not yet a validated drop/time benchmark for this engine's BC formulation.

| Mach, drag model | JBM published `Cd` | App `VectorBallisticsEngine` node | Comparison status |
| --- | --- | --- | --- |
| 0.00, G1 | 0.2629 | 0.2629 | exact listed node |
| 1.00, G1 | 0.4805 | 0.5482 | differs by +0.0677; B01 review lead |
| 2.00, G1 | 0.5934 | 0.5074 | differs by −0.0860; B01 review lead |
| 0.00, G7 | 0.1198 | 0.1198 | exact listed node |
| 1.00, G7 | 0.3803 | 0.2478 | differs by −0.1325; B01 review lead |
| 2.00, G7 | 0.2980 | 0.2721 | differs by −0.0259; B01 review lead |

Use ≤5×10⁻⁵ absolute `Cd` at identical published nodes **only if** B01 is intended to reproduce these BRL tables; otherwise first document the app's alternative table provenance and its coupled BC normalization. Linear interpolation at a midpoint has an independent arithmetic tolerance ≤1×10⁻⁵ `Cd` relative to the two app table nodes. A scientifically qualified trajectory test needs independently generated full inputs and outputs (G1 or G7 BC tied to the selected standard projectile, muzzle state, station pressure, temperature, humidity, zero and sight definitions, wind, step-independent reference solver or measured data). The point-mass fixture below supplies an independent **numerical model** comparison; it does not certify real-world projectile accuracy, which remains **UNVERIFIED**. A fixed-step halving study is a convergence diagnostic, not proof of real-world accuracy.

### Independent standard-drag point-mass fixture (numerical conformance only)

The audit now includes a reproducible [reference solver](reference/point_mass_reference.py) and its [generated outputs](reference/point_mass_fixture.json), derived independently from BallisticSpec code. The input files are JBM's published [BRL G1](reference/jbm_mcg1.txt) (SHA-256 `0E40F44240ABC62427065D5BF2DB67FE4522A093E8A9A6C839F2ACC930074635`) and [BRL G7](reference/jbm_mcg7.txt) (SHA-256 `7338F3BFA037B9C39C39894C269E1E7D46D81C27397CAAB43A9260EA3607FCD8`) `Cd` tables; the [table emitter](reference/emit_drag_tables.py) checks both hashes before producing Kotlin literals. The physical relation uses [NASA drag](https://www1.grc.nasa.gov/beginners-guide-to-aeronautics/drag-equation/), [Sierra's G-model BC definition](https://www.sierrabullets.com/wp-content/uploads/2018/10/the_ballistic_coefficient.pdf), and the U.S. Army's conventional reference-curve definition below, with `BC_unit = 0.45359237 kg / (0.0254 m)²` and `a_drag = −πρ·Cd(Mach)·|v|v/(8·BC_unit·BC)`. Physics Astra accepted the matched G1/G7 conventional BC-and-Cd normalization for numerical model conformance; this is not measured field accuracy. [SciPy's official `solve_ivp` documentation](https://docs.scipy.org/doc/scipy/reference/generated/scipy.integrate.solve_ivp.html) recommends DOP853 for high precision; the audit uses SciPy **1.18.0**, NumPy **2.5.3**, Python **3.14.7**, DOP853 and Brent's root via the isolated ignored `.venv-math/Scripts/python.exe` interpreter. It does not call the app's RK4 or Euler routines.

Fixed fixture inputs: density 1.225 kg/m³, sound speed 340.29 m/s, gravity 9.80665 m/s², sight 0.0381 m, zero at 100 m, level/no wind/no Earth rotation. Cases are G1 BC .5 at 800 m/s and G7 BC .25 at 800 m/s sampled at 25/100/300/500/1000/1500 m; G1 BC .3 at 400 m/s sampled at 100/300/500 m crosses transonic. DOP853 `rtol=1e−10`, `atol=1e−11`, `max_step=.005 s`, `brentq` bore root bracket −.05..+.15 rad. A stricter `rtol=1e−12`, `atol=1e−13`, `max_step=.0025 s` run differs by at most `7.8426e−8 m` drop, `7.2190e−7 m/s` speed and `2.7292e−9 s` time, meeting the **preselected** reference stability limits `1e−6 m`, `1e−6 m/s`, `1e−8 s`. The original `.01/.005 s` step pair missed the speed stability limit (`1.6381e−6 m/s`); steps were tightened, not acceptance limits relaxed.

Preselected app-output conformance tolerances under the same model assumptions: Double vector RK4 drop `max(.002 m, 2e−5×|drop|)`, speed `max(.02 m/s, 2e−5×speed)`, flight time `max(.00002 s, 1e−5×time)`, zero residual ≤.0005 m and elevation angle ≤.003 mrad. Float table Euler path: zero residual ≤.002 m, drop `max(.02 m, .001×|drop|)`, speed ≤.25 m/s and time ≤.0005 s. Published table nodes use absolute `Cd` ≤5e−7 (midpoint ≤1e−6), derived scalar acceleration ≤.01 m/s². These are output-specific numerical-conformance limits, **not** certified field accuracy. [Sierra's manufacturer trajectory table for a .308 168-gr MatchKing](https://www.sierrabullets.com/wp-content/uploads/2019/03/308-168-gr.-HPBT-MatchKing.pdf) supplies useful broad external context but lacks complete atmosphere/BC-vs-velocity inputs on the table page, so it cannot justify tight app comparison tolerances by itself.

The [CIPM-2007 original moist-air paper](https://www.nist.gov/system/files/documents/calibrations/CIPM-2007.pdf) and [NIST's formula summary](https://tsapps.nist.gov/publication/get_pdf.cfm?pub_id=902889) express humid density in terms of total pressure Pa, absolute temperature K, water-vapor fraction and distinct dry/vapor molar masses. [ICAO's standard-atmosphere worked equations](https://www.icao.int/sites/default/files/sp-files/environmental-protection/Documents/SGAR_2018_ETM_Vol_I.pdf) use 1013.25 hPa and 15 °C at sea level with a lapse formula. A useful analytical dry-air fixture is `p=101325 Pa, T=288.15 K, RH=0%`: using the ideal-gas `R_d=287.05 J/(kg·K)` gives `ρ≈1.2250 kg/m³`; allow absolute ≤0.003 kg/m³ for the app's simplified constants, not as a bound for CIPM measurement accuracy. At fixed pressure and temperature, nonzero RH must lower density relative to dry air. Audit B03's *live integration* humidity path separately from the atmosphere card.

Sierra Bullets' [primary ballistic-coefficient explanation](https://www.sierrabullets.com/wp-content/uploads/2018/10/the_ballistic_coefficient.pdf) defines conventional G-model `BC = bullet weight in pounds / (form factor × diameter in inches squared)`. The [U.S. Army TR-3620](https://www.govinfo.gov/content/pkg/GOVPUB-D101-PURL-LPS124329/pdf/GOVPUB-D101-PURL-LPS124329.pdf), PDF pp. 20–21, Eq. 9, independently states `C = m/(D² i_Form)` and identifies `i_Form` as the ratio of actual-bullet to reference-curve drag coefficient. Together with NASA's drag law and circular frontal area `πD²/4`, this yields the scalar `πρ/(8·BC_SI)` used in the independent solver. This confirms the standard-reference area normalization for the G1 convention; applying the same normalization to JBM's G7 table remains a separately stated standard-projectile assumption for auditor review. [Hornady's external-ballistics explanation](https://www.hornady.com/team-hornady/ballistic-information/ballistic-resources/external-ballistics) identifies its G1 BC as a measured comparison with the G1 standard projectile. At Mach 2, G1 `Cd=0.5934`, `ρ=1.225 kg/m³`, `v=680.58 m/s`, `BC=0.5`, the derived drag magnitude is 376.1262 m/s² with arithmetic tolerance ≤0.01 m/s². This is a model-reference fixture, not a field-accuracy claim.

Don Miller's [original 2005 twist-rule paper](https://jbmballistics.com/ballistics/bibliography/articles/miller_stability_1.pdf) is the primary source for the semi-empirical Sg formula, its grain/inch/fps inputs and atmospheric correction. Check B17's two independent implementations against its equation and domain limits; the formula is an estimate, not a verified stability measurement for every projectile. Muzzle velocity temperature response, spin drift, aerodynamic jump, Coriolis correction constants, WEZ sensitivities and table Euler scale factors do not gain empirical accuracy from these general references. Preserve those as explicit unresolved model evidence where no primary calibration data exist.

For B04/B18, [University of California San Diego mechanics notes](https://newmaeweb.ucsd.edu/~cgibson/lecture.2.1.html) and the [University of Kentucky rotating-frame derivation](https://clp.math.uky.edu/clp3/sec_vectors.html) give the apparent Coriolis acceleration `−2 Ω × v`; this verifies the algebraic sign fixture, not empirical long-range correction accuracy. With right-handed local `(x forward, y up, z right)` at the equator looking east, Earth rotation has `Ωz = −7.2921159×10⁻⁵ rad/s`, and an 800 m/s forward projectile has initial vertical acceleration `−9.6899761456 m/s²` including gravity (absolute tolerance `5×10⁻⁷ m/s²`). The integrated vertical Coriolis contribution must be counted once in the reported correction.

For W14, [Leupold's manufacturer focal-plane explanation](https://www.leupold.com/blog/post/front-focal-plane-optics-vs-rear-focal-plane-optics) states that a second-focal-plane reticle's subtensions are correct only at its calibration magnification and that a 1 MIL mark spans 2 MIL at half that power. At calibration 10× and current 5×, a physical 5 mrad hold should therefore span 2.5 marked MIL intervals, while an FFP reticle remains at 5 intervals. This checks optical overlay geometry, not a specific scope's magnification calibration or field distortion.

### Reticle optical mapping and range-label suppression fixtures (W14/W19)

The manufacturer relation above gives a calibrated-mark display scale and a
separate physical-angle scale. At a 260 px MIL lens, base scale is 10 px/MIL.
SFP calibration 10× and current 5×/10×/20× leave a marked 1 MIL at 10 px while
physical 5 MIL maps to 25/50/100 px. FFP physical 5 MIL stays at 50 px in this
relative mark representation. Digital gesture scale 2 doubles both maps; pan
(7,11) px translates both equally. These fixtures test relative angular mapping,
not measured optical magnification or distortion.

The actual Canvas uses the internal
[geometry helper](../../../feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/ReticleCanvasGeometry.kt)
for marks, dial-reindexed hold, target size, lead and stage placement. At SFP 5×,
elevation 5 MIL minus dial 1 maps to y=20 px; total windage +2 with right dial +1
maps to x=−5 px. Lead +1/−1 MIL maps to x=−5/+5 px as a signed hold component,
visible when its absolute magnitude exceeds 0.05 MIL. A 100 cm target at 500 m
subtends 2 MIL, giving 20 px FFP or 10 px SFP 5× before the existing 4 dp artistic
floor. Absolute tolerance is 0.001 px; scale-ratio tolerance is 0.00001.

An 800 px MOA lens has base 10 px/MOA. Dial, target angular size and lead retain
their existing single MIL→MOA conversion by 3.43775; the hold still reads stored
`elevationMoa`/`windageMoaAvg`, independently of MIL fields. A calibrated fixture
with stored MOA elevation 8/windage 6 but MIL elevation 99/windage −99, and 1 MIL
dials, expects x=−25.6225/y=45.6225 px. That source-selection fixture passed on
the corrected pre-repair baseline. Dial/target conversion identities also passed
before the scale/sign repair; they are preserved formulas, not newly fixed ones.

Nonfinite/nonpositive lens size, gesture or magnification, nonfinite pan and
nonfinite/nonpositive derived scales suppress the mapping instead of inventing
coordinates. The public getter's calibration floor at 1× remains unchanged;
behavior below 1× and broader invalid-action policy remain unverified.

[Desktop SDK 34 native Canvas tests](reference/w19-native-canvas-postrepair.xml)
compare every rendered pixel for flag false/true across MIL/MOA and null/non-null
solution, require nonuniform rendered content and separately assert the control
is absent. The frozen-clock [RED](reference/w19-native-canvas-frozen-clock-prerepair.xml)
failed all five cases before removal, including four actual pixel differences.
The same five cases pass after removal. This proves desktop suppression of the
fixed stadia-range text without relying on Compose text semantics alone. It does
not test a new trajectory inverse or certify device graphics/gesture behavior.
The [frozen packet](reference/w14-w19-final-review-packet.json) preserves corrected
source-selecting geometry 9/5 RED→9/9 GREEN, superseded mixed-source stages,
source hashes and exact native evidence.

### Independent humid-air and wind point-mass fixture (B03/B16/B19)

The [six-state DOP853 reference program](reference/sniper_point_mass_reference.py) and its [frozen outputs](reference/sniper_point_mass_fixture.json) extend the dry point-mass fixture to independent moist-air density, constant three-axis wind and Earth rotation. The program asserts the published BRL G1 source hash `0E40F44240ABC62427065D5BF2DB67FE4522A093E8A9A6C839F2ACC930074635`; program SHA-256 for the three-case 2026-10-04 fixture is `76B4076740554DA26A7B849BCF6E2F97FC9846DECBA71391E07478F39BD1EE15`, generated JSON SHA-256 `3F431D1DF00E5E0A597AF97D63A244A89DAD3610CFB53253E52A4100CF35021D`. Python 3.14.7, SciPy 1.18.0, NumPy 2.5.3; `solve_ivp(method="DOP853")` integrates independently of application RK4 and Brent solves the dry SIMPLE bore zero. The normal run uses `rtol=1e-10`, `atol=1e-11`, maximum step .005 s; strict verification uses `1e-12`, `1e-13`, .0025 s. Maximum normal/strict differences across all three cases were 1.794e-8 m signed drop, 8.060e-7 m/s ground speed, 8.090e-7 m/s air-relative speed, 2.235e-9 s flight time, 2.374e-9 physical Mach and 3.041e-6 J energy.

The right-handed ground frame is **x forward/north, y up, z right/east** at latitude 0°, heading 0°, level look. Positive lateral displacement is right; signed `drop_m` is negative below line of sight. Drag evaluates `Cd` at the projectile's **air-relative** speed `|v_ground−wind|/sound`; Coriolis is `−2Ω×v_ground`, gravity is `(0,−9.80665,0)` m/s². The dry 100 m zero uses 1.225 kg/m³, 340.29 m/s sound, 800 m/s muzzle speed, G1 BC .5, a 0.0381 m sight offset and no wind/rotation. Live cases use the independent stated Magnus–ideal-mixture approximation, not CIPM metrology. Terminal reported speed and kinetic energy use the ground-frame three-axis velocity. Physical Mach and transonic classification use air-relative three-axis velocity. [NASA's relative-velocity explanation](https://www1.grc.nasa.gov/beginners-guide-to-aeronautics/relative-velocity/) defines airspeed as the vector difference between ground velocity and wind; [NASA's Mach discussion](https://www.grc.nasa.gov/www/k-12/BGP/mach.html) ties compressibility to object speed relative to air, and a [NASA wind/Mach analysis](https://ntrs.nasa.gov/api/citations/19730009295/downloads/19730009295.pdf) explicitly changes Mach with headwind/tailwind at fixed ground speed. This led to a separately reproduced B19 output defect: crosswind physical Mach is `1.0166733228`, whereas the prior ground-speed ratio was `1.0171888203`.

| Live case and wind air-velocity vector | Signed ordinate, terminal ground speed, time | Physical Mach, ground kinetic energy |
| --- | --- | --- |
| 800 m, 30 °C, 1013.25 hPa, 100% RH, `(0,0,0)` m/s | −6.821087724 m; 421.310135605 m/s; 1.389931735 s | 1.199059391; 966.16388821 J |
| 1000 m, 15 °C, 1013.25 hPa, 50% RH, `(0,0,+30)` m/s, 9 o'clock wind-from-left | −13.273100036 m; 346.611323444 m/s; 1.954642951 s | 1.016673323; 653.93183404 J |
| 1000 m, 15 °C, 1013.25 hPa, 50% RH, `(0,0,−30)` m/s, 3 o'clock wind-from-right | −13.276799404 m; 346.611268329 m/s; 1.954643038 s | 1.016673962; 653.93162608 J |

The output-specific app limits were frozen before comparison: signed ordinate `max(.002 m, 2e-5×|ordinate|)`, ground speed `max(.02 m/s, 2e-5×speed)`, time `max(.00002 s, 1e-5×time)`, physical Mach `max(.0001, 2e-5×Mach)` and ground kinetic energy `max(.15 J, 4e-5×energy)`. The named test failed 1/2 before the air-relative Mach repair, then passed 2/2. After adding the clock-adapter cases, it failed 2/3 because the former mapping sent a wind from 9 o'clock to `−z` and a wind from 3 o'clock to `+z`; the independent fixture expected the opposite. The [preserved red XML](reference/sniper-clock-wind-prerepair.xml) and [green XML](reference/sniper-clock-wind-postrepair.xml) record 3/2 failures and 3/3 passing, respectively, after the physical lateral wind sign repair. The existing positive 3-o'clock scalar windage hold remains a distinct convention. These are **model-conformance** comparisons under the stated force law and wind-from-clock interpretation, not measured shot accuracy or an empirical validation of the Didion/AJ hold terms.

## WEZ statistics (W03–W09)

The [NIST statistical handbook's Wilson interval section](https://www.itl.nist.gov/div898/handbook/prc/section2/prc241.htm) and [Wilson's 1927 paper](https://jhanley.biostat.mcgill.ca/c607/ch08/wilson_jasa_1927.pdf) ground a binomial proportion interval. For `n=1000`, `z=1.96`, use the Wilson center/half-width formula with **independent arithmetic** expected percentages:

| Hits in 1000 | Point estimate | 95% Wilson lower–upper | Tolerance |
| --- | --- | --- | --- |
| 0 | 0% | 0–0.38268986% | ≤0.00002 percentage points |
| 500 | 50% | 46.90690342–53.09309658% | ≤0.00005 percentage points |
| 1000 | 100% | 99.61731014–100% | ≤0.00002 percentage points |

For W07, a 2D zero-mean Gaussian with covariance diag(4,1) cm² has ellipse axes `√(χ²₂,p)×(2,1)` cm and zero tilt (or an equivalent 180° axis orientation). The app's declared multipliers 1.1774 (50%) and 2.1460 (90%) imply axes (2.3548,1.1774) and (4.2920,2.1460) cm; tolerance ≤0.002 cm for the rounded constants. Reproducible seed 42 establishes determinism, while a separate seeded isotropic zero-bias synthetic distribution can test statistical coverage with a preselected binomial confidence band. The hand-coded W04 sensitivity coefficients, clutter distribution, target silhouette choices, transonic multiplier, danger-space proxy and W09 analytic curve have no independent calibration in the cited material. W09's `nominalSolution` argument is unused in its implementation, so its range curve cannot respond to nominal drag/velocity changes; review as a model-contract defect, not a Wil­son arithmetic error.

## WEZ wind-isolation and finite-input fixtures (W04)

The solver forms signed total windage as pure wind plus cant, minus spin and
horizontal Coriolis, plus moving-target lead. W04 therefore recovers
`pureWindMil = total − lead − cant + spin + Coriolis`. The angular geometry above
gives displacement `R×tan(pureWindMil/1000)` on its principal branch; the bounded
WEZ coefficient divides this represented displacement by the supplied positive
nominal wind speed. This isolates existing output terms; it does not calibrate a
physical wind derivative or the other empirical sensitivities.

The [named boundary test](../../../core/domain/src/test/java/com/eli/ballisticspec/domain/util/WezUncertaintyBoundaryTest.kt)
drives actual packed production samples with seed 42 and all nonwind SDs zero.
Total 1.5 MIL, cant 0.25, spin 1, Coriolis 0.5 and lead 0.75 recover +2 MIL.
Independent expected `dX/dW` at R=1000 m and W=10 m/s is
0.20000026666709333 m/(m/s), absolute tolerance 0.000001; R=1 m gives
0.00020000026666709333, tolerance 0.000000001. Changing total/lead together by +8,
total by −4/spin by +4, total/cant together by +2, or total by −3/Coriolis by +3
leaves wind-only coordinates unchanged within 0.0001 cm. A recovered −2 MIL
reverses sampled X within 0.0001 cm. Supplied W=0.2 and 0.4 m/s inverse-scale X
within 0.001 cm; no 0.5 m/s substitution is allowed. The test reconstructs only
Java Random draw positions and the independent displacement identity, rather than
copying the production sensitivity implementation.

Finite recovered angles must satisfy `abs(pureWindMil/1000) < π/2`. Fixtures reject
±π and the nearest Float MIL representation of ±π/2 (which lies outside the real
pole), plus their outward neighbors. Signed angles 0.01 rad inside the pole use
wind SD 0.001 m/s and test actual coefficients within 0.003 m/(m/s), plus sign
symmetry within 0.001 cm. This finite fixture fits the existing Float covariance
range; valid angles closer to the pole may still exceed that representability.

All twelve SD/precision inputs, including currently unused wind-angle SD, must be
finite and nonnegative. Used nominal fields and target aspect must be finite;
range, target width/height, remaining fps, Mach and Sg must be positive. Negative
or nonfinite nominal W is unsupported. Exactly zero W is accepted only when
wind-speed, downrange-wind and wind-angle SDs are all zero, with an unused zero
wind derivative; this is a conservative supported-input policy, not wind-angle
physics. The all-zero perturbation/reticle-hold fixture produces exact zero XY.
Derived sensitivities, effective SD, samples, accumulators and published statistics
must remain finite; finite huge values that overflow reject with an ordinary
failure rather than publish a numerical result. Unused cosmetic model fields are
outside this validation contract.

The [final packet](reference/w04-final-review-packet.json) pins initial and revised
RED/GREEN XML, source/test hashes and the identical before/first-GREEN/final probe
protocol. The historical simulator fixture is a diagnostic using current solver
dependencies, with unchanged legacy assertions; it is not an accuracy reference.
Wind-direction uncertainty, caller wind context, covariance/Pareto models and the
analytic distance curve still require separate work and empirical evidence.

## Geometry and Android platform boundaries (T12–T14, U09, A01, W18)

Android's [`Matrix.setPolyToPoly` contract](https://developer.android.com/reference/android/graphics/Matrix#setPolyToPoly(float%5B%5D,int,float%5B%5D,int,int)) specifies ordered source/destination point arrays and a Boolean success result. Crop tests should include convex, crossing, collinear, repeated and nearly singular quads, plus EXIF rotation and canvas aspect-fit mapping; expected corners come from independently constructed affine/projective fixtures, with ≤1 bitmap px corner error for nearest-neighbor results. The API contract does not guarantee a particular rendered pixel color under bitmap filtering. Preserve a separate timing/allocation measurement for 2048×2048 warp on the same device/input before and after repair.

[Open-Meteo forecast API documentation](https://open-meteo.com/en/docs) defines `temperature_2m` in °C, `relative_humidity_2m` in %, and `surface_pressure` in hPa; wind defaults to km/h unless `wind_speed_unit=ms` is requested. The app currently requests `wind_speed_10m` without that selector but does not consume the wind response in `OpenMeteoWeatherDataSource`; verify this boundary before enabling any wind field. The [Bluetooth Environmental Sensing Service 1.0.1](https://www.bluetooth.com/specifications/specs/environmental-sensing-service-1-0-1/) is the protocol authority; characteristic format and exponent must be checked against the particular characteristic definitions before asserting BLE scaling. Android sensor data and hardware precision require device evidence.

The Bluetooth SIG [GATT Specification Supplement dated 2026-09-09](https://btprodspecificationrefs.blob.core.windows.net/gatt-specification-supplement/GATT_Specification_Supplement.pdf) supplies those characteristic definitions: §3.195 Pressure is **uint32**, 0.1 Pa per count; §3.235 Temperature is sint16, 0.01 °C per count (0x8000 unknown); §3.134 Humidity is uint16, 0.01% per count (0xFFFF unknown); §3.260 True Wind Speed is uint16, 0.01 m/s per count. Pressure raw `1013250` should decode to 1013.25 hPa within 0.001 hPa; raw `0x80000000` must be interpreted unsigned if accepted, and physically invalid values should be rejected rather than wrapped negative. The [NIST SP811 pressure table](https://www.nist.gov/pml/special-publication-811/nist-guide-si-appendix-b-conversion-factors/nist-guide-si-appendix-b9) fixes the *conventional* inHg at 3386.389 Pa, distinct from temperature-qualified 32 °F and 60 °F inHg conventions. [Open-Meteo's parameter definitions](https://open-meteo.com/en/docs) distinguish `surface_pressure` at the selected terrain from `pressure_msl` reduced to sea level; the sniper atmosphere needs station/surface pressure.

[Android `AudioRecord.getTimestamp`](https://developer.android.com/reference/android/media/AudioRecord#getTimestamp(android.media.AudioTimestamp,int)) reports frame delivery and lets the caller choose `TIMEBASE_BOOTTIME`; [AudioTimestamp](https://developer.android.com/reference/android/media/AudioTimestamp) identifies the capture time of its frame position. [Android `SystemClock`](https://developer.android.com/reference/android/os/SystemClock) says `elapsedRealtimeNanos()` includes deep sleep and is monotonic, while `System.currentTimeMillis()` is wall time and may jump. At 48,000 samples/s, frame index 480 after a chunk anchor must add 10,000,000 ns (≤1 ns integer arithmetic tolerance); 16-bit PCM input −32768/0/32767 maps to −1/0/0.9999694824 after division by 32768 (≤1×10⁻⁷). Test discontinuous hardware timestamps and sample-rate changes without claiming microphone accuracy. W18's elapsed-time measurement uses wall time and should be checked against this official clock contract.

The same Android [AudioRecord contract](https://developer.android.com/reference/android/media/AudioRecord#getTimestamp(android.media.AudioTimestamp,int)) resets frame count to zero when `startRecording()` follows `stop()`. [`AudioTimestamp`](https://developer.android.com/reference/android/media/AudioTimestamp) explicitly maps `TIMEBASE_BOOTTIME` to `SystemClock.elapsedRealtimeNanos()` and `TIMEBASE_MONOTONIC` to `System.nanoTime()`. Any A01 anchor must pair frame position with the same recording epoch and clock base. Android's [sensor position conventions](https://developer.android.com/develop/sensors-and-location/sensors/sensors_position) specify positive pitch when the top edge tilts toward the ground. For a level-screen gravity vector `(0,0,+g)`, moving the top edge toward ground yields `ay<0`: a single-axis 45° fixture `(ax,ay,az)=(0,-g/√2,+g/√2)` should read +45° pitch under that convention; `atan2(ay,az)` returns −45°. This checks U09's fallback sign independently of device accuracy.

## Practical scoring and timer handoff (A06–A08, H01–H04)

The current [USPSA Competition Rules, September 2026](https://uspsa.org/documents/rules/current/USPSA-Competition-Rules.pdf), Appendix B1 (printed page 86), awards A=5/5, C=4/3 and D=2/1 for Major/Minor. This corrects this audit's earlier B2 citation; the historical fixture values are unchanged. Rule 9.2.2.1 defines Comstock hit factor as scored hits minus penalties divided by total time **recorded to two decimal places**. Rule 9.4.4 gives a miss penalty of twice the maximum hit value, subject to stage exceptions. The app's aggregate 10-point procedural counter is an existing calculator policy; procedural penalties depend on rule and circumstance and are not universally 10 points. The app does not adjudicate complete official stages from these counters, so do not infer full match-rule correctness from H01.

The [IPSC January 2026 handgun rulebook index](https://www.ipsc.org/ipsc-rules/rule-books/) links the official current handgun edition separately. This audit's point fixtures below use the directly accessible USPSA September 2026 rulebook; a regional/IPSC stage policy must be stated before claiming its complete adjudication. For scope zeroing, [Leupold's manufacturer support](https://www.leupold.com/riflescope-support) says U/D/L/R dial markings describe the direction of *point-of-impact movement*. Its [zeroing guide](https://www.leupold.com/blog/post/how-to-sight-in-a-scope) gives a right miss as a leftward windage correction. Thus a group high/right of aim at the calibration distance requires DOWN/LEFT scope adjustment, assuming ordinary POI-marked turrets. The [U.S. Army rifle task manual](https://www.first.army.mil/Portals/102/STP%2021-1-SMCT.pdf) lists M16A2/A3/A4 front sight as 1.25 MOA per click with CW-UP, CCW-DOWN; this is model-specific iron-sight evidence, not a universal scope convention.

| Fixture | Expected output | Tolerance and limit |
| --- | --- | --- |
| Major A=1,C=1,D=1, no penalties, time 2.00 s | 11 points; HF 5.5 points/s | exact integer points; ≤1×10⁻¹² HF Double |
| Minor same hits/time | 9 points; HF 4.5 points/s | exact integer points; ≤1×10⁻¹² HF Double |
| Minor A=2, miss=1, time 2.00 s | gross 10, miss penalty 10, net 0, HF 0 | exact integer/Double zero |
| 3 shots at 450, 700, 1020 ms absolute, splits 450,250,320 ms | first 450, total 1020, best split 250, worst 320, average split 285 ms | exact integer ms; assumes chronologically ordered records |
| Timer payload 1020 ms → scoring | 1.02 s | ≤1×10⁻¹² s Double after division; saved-ID behavior is separate integration policy |

The 300 ms grace handling belongs only to the configured fixed-time/drill behavior. USPSA Rule 9.4.6.2 allows a 0.30 s overage for fixed-time static cardboard; do not project it onto Comstock scoring. Detector classification and par-late accuracy require controlled waveform tests and device recordings, respectively. Buzzer amplitude/envelope tests can verify generated PCM range and duration, not audibility on every speaker.

## Density-altitude inverse of the current moist model (W10/W16)

The checked algorithm is the repository's [VectorBallisticsEngine.computeMoistAtmosphere](../../../core/domain/src/main/java/com/eli/ballisticspec/domain/util/VectorBallisticsEngine.kt) at source SHA-256 `E91B312CDDAC5232562A22CFAF93719F0730F97B0D5BFDFEED221101B1748A81`; this differs from the prior `472BAB491F5A0DD45730387C4FE3872A5D507798417A2CA1D4591AD7A4844995` **only in three explanatory comments**. It uses rounded dry/vapor gas constants and a Tetens-style saturation-vapor approximation, not the full CIPM-2007 moist-air formulation cited above. The following inverse is an independent algebraic rearrangement of that current source, rather than an empirical meteorological reference:

```text
rho_target = 1.225 * (1 - DA_m / 44330)^(1 / 0.234969)  kg/m^3
vapor_hPa = (RH_percent / 100) * 6.1078 * 10^(7.5 * T_C / (T_C + 237.3))
station_hPa = rho_target * 287.058 * (T_C + 273.15) / 100
              + vapor_hPa * (1 - 287.058 / 461.495)
```

All intermediate inversions use Double; the forward app model publishes Float. The supported forward inputs are station pressure 300–1200 hPa, temperature −50–60 °C and RH 0–100%. A positive density requires DA < 44,330 m. Rejected inputs must be checked **before** the forward model's clamps. Inverting a Float DA generated from an exact 300 or 1200 hPa forward input can produce a Double pressure just outside that endpoint; the repair accepts no more than 0.001 hPa of such numeric disagreement **and** requires the requested Float DA to lie within that temperature/RH snapshot's forward Float endpoint DAs. It then uses the exact physical endpoint. This allowance does not admit DA one Float step outside either endpoint.

| DA (m) | T (°C) | RH (%) | Independent expected station pressure (hPa) | Preselected test tolerance |
| ---: | ---: | ---: | ---: | --- |
| 0 | 15 | 0 | 1013.268093075 | ±0.002 hPa |
| 0 | 30 | 0 | 1066.015000575 | ±0.002 hPa |
| 0 | 30 | 50 | 1074.0332075512492 | ±0.002 hPa |
| 0 | 30 | 100 | 1082.0514145274985 | ±0.002 hPa |
| 1000 | 30 | 50 | 975.3859809488757 | ±0.002 hPa |
| 6096 | 30 | 50 | 575.996215697444 | ±0.002 hPa |
| −609.6 | −30 | 0 | 906.199149751873 | ±0.002 hPa |

The production-forward DA round trip is checked separately to ±0.02 m. The input examples −609.6 m/50 °C/RH100%, 0 m/60 °C/RH100%, and 10,000 m/−50 °C/RH0% imply about 1250.9766, 1246.8407 and 264.3614 hPa respectively and must be rejected, not silently clamped. The [named ViewModel regression](../../../feature/sniper/impl/src/test/java/com/eli/ballisticspec/feature/sniper/ui/SniperViewModelTest.kt) asserts literal expected pressures, preserves state on rejection, and separately checks 24 pressure endpoint round trips plus 24 one-Float-step-outward rejections. Its source inputs and tolerance were recorded in the failing [prerepair XML](reference/w10-w16-viewmodel-prerepair.xml) before the inverse was changed; the endpoint grid was added after the first GREEN as a review-requested coverage check. The [desktop dialog regression](../../../app/src/test/java/com/eli/ballisticspec/ui/sniper/DensityAltitudeDialogTest.kt) checks the removed unsupported preview, finite draft initialization and the visible editing bounds. Its first RED used a superseded slider-normalization expectation; the [revised RED](reference/w10-dialog-expanded-prerepair.xml) pins preservation of legacy 20,000 ft / 60 °C initial drafts with matching visible slider limits. Direct DA 6096 m equals 20,000 international feet by the exact NIST conversion above, but the direct-action test does not prove slider gesture accuracy or full Android device behavior.

The [dated W10/W16 checkpoint](report.md#w10w16-density-altitude-inversion-checkpoint-2026-10-07--bounded-pass) records executed XML, frozen hashes and the independent bounded review. This evidence certifies arithmetic conformance to the app's current model only; it does not certify CIPM metrology, weather measurements, simultaneous external sensor updates, physical DA accuracy or measured runtime.

## Trajectory truing reference and performance (W01)

The [NIST SI conversion appendix](https://www.nist.gov/pml/special-publication-811/nist-guide-si-appendix-b-conversion-factors) defines the international foot as exactly 0.3048 m and yard as exactly 0.9144 m. Thus 2600 ft/s is 792.48 m/s and 800 m/s is about 2624.6719 ft/s; the unit-plumbing fixtures allow 0.0001 m/s and 0.001 ft/s respectively for the app's `Float` output. A metric-tagged zero raw value of 100 means 100 m, while an imperial-tagged 100 yd means 91.44 m. The profile preset AR15 base 2.60 in plus a 0.50 in riser is 3.10 in or 0.07874 m exactly at this conversion boundary. The app's existing click convention divides MOA by **3.43775** mil/MOA; 0.25 MOA per click times true-click ratio 1.05 gives about 0.076358083 mil/click and 40 clicks give 3.0543233 mil (test absolute limit 0.000001 mil). This rounded application convention is distinct from the exact [NIST angle definition](https://www.nist.gov/pml/special-publication-811/nist-guide-si-chapter-5-units-outside-si) of one minute of arc as π/10800 rad. Direct MIL/MOA observations are already angles and bypass the true-click multiplier.

The [SciPy 1.18 `brentq` contract](https://docs.scipy.org/doc/scipy/reference/generated/scipy.optimize.brentq.html) documents a root bracket with opposite-sign endpoint responses. W01 uses bounded bisection rather than Brent interpolation, with velocity endpoints 300/1500 m/s and BC endpoints 0.05/1.5. A finite endpoint whose residual is strictly below 0.005 mil is a valid root; otherwise the sign bracket must hold before iteration. The acceptance residual is an angle, not a bound on calibrated velocity/BC error, and a response span below that resolution is treated as unsupported by conservative software policy. A same-distance zero with different live and SIMPLE-zero atmosphere is not evidence of exact physical non-identifiability. Float midpoint stalling, nonfinite forward output, missing bracket and iteration exhaustion cannot establish convergence.

The [W01 forward-generated fixtures](../../../core/domain/src/test/java/com/eli/ballisticspec/domain/usecase/ValidateTrajectoryTruingBoundaryTest.kt) use production `SniperBallisticsSolver.solve` to generate observed elevations, then ask the inverse use case to recover a result. Their target is 300 m with the app's default target latitude 32°, standard live atmosphere and SIMPLE zero fields, not the separate independent sniper reference fixture's latitude 0° setup. The affected forward solver SHA-256 at this checkpoint is `F86828BA65247E61250590743FD49D7469E621610436861FB8CD54EFFB6244CC`; profile model SHA-256 is `C0A1166F31B80D959097C7371FC3DBBC97C18E31170BA71D945B5A563CB121C4`. The separate [independent DOP853/JBM point-mass fixture](reference/sniper_point_mass_fixture.json) supports the declared forward regime only; it has different target and zero context and is **not** an exact W01 inverse expected-output fixture. The ±5 m/s check in two generated cases is a selected plumbing-regression tolerance for those cases, and `|simulated−observed|<0.005 mil` is checked separately. Neither is measured-field or general inverse parameter accuracy.

The [unchanged named inverse probe](../../../core/domain/src/test/java/com/eli/ballisticspec/domain/usecase/ValidateTrajectoryTruingPerformanceProbeTest.kt) SHA-256 `2CDEDB9DC96F52280BC3FF2CBBFE01A38A6B43FF311CB77164BF6CD4835E8023` records fixed imperial 2650 ft/s, BC 0.462, target 300 m and observed 1.3 mil, with two warmups and five samples. Both [pre](reference/w01-inverse-performance-prerepair.xml) and [post](reference/w01-inverse-performance-postrepair.xml) raw XML contain worker metadata and sample nanoseconds/bytes. It uses `Dispatchers.Unconfined`, measuring its calling thread rather than normal background-dispatch delay. Corrected gun geometry and other represented profile fields change the derived velocity and number of forward trials. Small sample count, JIT/order effects, changed workload and calling-thread-only allocation prevent an isolated performance claim; probe assertions check finite convergence, not timing. The dependency catalog at this checkpoint has SHA-256 `2CDBE757752A9771AF0B1B8B00D7860A8D7897DADC2460A4E3D62842072A51E7`. UI and hardware timing, native allocations and empirical parameter accuracy remain **NOT_RUN** or **UNVERIFIED** as described in the [dated W01 checkpoint](report.md#w01-trajectory-truing-checkpoint-2026-10-07--bounded-pass).

## Evidence still required for scientific accuracy

For B01 and B05–B20, the pinned independent DOP853/JBM fixture now supports **numerical conformance** of dry, level, no-wind/no-rotation point-mass drop, velocity and flight time under its declared BC model. Measured range/chronograph series with bullet, BC, atmosphere and zero provenance are still required for empirical field accuracy; wind, Coriolis and higher-order effects need separate references. For W04–W09, obtain calibrated uncertainty distributions or empirical hit data to substantiate probability predictions; Wilson coverage alone checks the interval calculation. For A02–A04, record synchronized reference impulse times and signal conditions on the target devices; synthetic waveforms check sample arithmetic and state transitions only. Unavailable evidence remains `UNVERIFIED` in the report rather than being replaced with code-against-code fixtures.

## Unsupported WEZ distance-curve withdrawal (W09)

The previous curve varied only generic distance scaling, target dimensions and a subset of uncertainty inputs; it ignored its nominal solution and fabricated Mach bands. Withdrawal supplies no new scientific reference or accuracy claim. The [production-route regression](../../../core/domain/src/test/java/com/eli/ballisticspec/domain/util/WezDistanceCurveWithdrawalTest.kt) uses actual solver-generated, physically different nominal solutions and tests the public helper/use case for empty output. It independently checks that simulation retains finite scatter/statistics; it does not compare a mirrored curve formula. The [actual desktop sheet regression](../../../app/src/test/java/com/eli/ballisticspec/ui/sniper/WezSheetWithdrawalTest.kt) passes a nonempty legacy curve and also tests null result, then verifies the remaining tab headings and preserved Range Error SD. No native pixel benchmark is needed for a removed unreachable Canvas.

The [frozen packet](reference/w09-withdrawal-review-packet.json) records exact source/test/XML hashes, RED-to-GREEN counts, unchanged legacy failures, raw 21-sample performance distributions and actual runtime metadata. Before/first-after probe commands executed; final-after repeats the same UP-TO-DATE XML after comment-only simulator recovery. Calling-thread timing/allocation cannot establish a causal speed gain or hardware behavior. Seven accidental encoding-only line changes were corrected against exact archived source, not a baseline application repair. The [dated checkpoint](report.md#w09-unsupported-distance-curve-withdrawal-checkpoint-2026-10-07---bounded-pass) records actual bounded high PASS and unresolved physical/statistical evidence. The earlier quota pause and successful same-model review after availability resumed remain recorded. U06 source/math/test already had high PASS; its foundation documentation received final high PASS after the ID/helper corrections.

## Live CSV fields and hold-quantum fixtures (U19)

The actual [exporter test](../../../feature/ballistics/impl/src/test/java/com/eli/ballisticspec/ui/ballistics/BallisticTableExporterTest.kt) verifies metric/imperial result snapshots with distance 25.5, German locale, selected enum order, empty headers, UTF-8/no BOM and CRLF. Deliberately different paired MOA/MIL and FPS/m/s values prove existing physical fields remain the sources. A mismatched selected/result-unit fixture tests the public exporter directly, not an asynchronous live-flow race.

| Live CSV header | Stored value/convention |
| --- | --- |
| DISTANCE_M / DISTANCE_YD | distance; result.params.unitSystem owns its unit |
| ELEVATION_ANGLE_MOA | elevationMOA |
| TURRET_CLICKS_QUARTER_MOA | turretClicksQuarterMOA; existing clk suffix |
| WINDAGE_AVG_MOA | windageMOA |
| WINDAGE_GUST_MOA | windageGustMOA |
| MOVING_LEAD_MOA | leadMOA |
| DROP_OFFSET_IN | dropInches |
| REMAINING_VELOCITY_FPS | remainingVelocityFps |
| MACH_NUMBER | machNumber |
| FLIGHT_TIME_S | flightTimeMs / 1000 |
| ENERGY_J | energyJoules |
| HIT_PROBABILITY_PCT | hitProbabilityPercent; existing percent suffix |
| DANGER_SPACE_YD | dangerSpaceYards |
| MAX_ORDINATE_IN | maxOrdinateInches |

Headers label existing values; they do not validate physical predictions. Live distance uses round-trip Float text, all other formats stay unchanged. The compatibility two-argument CSV method still has unit-unknown headers and integer-rounded distance.

The [public formatter class](../../../core/model/src/test/java/com/eli/ballisticspec/core/model/BallisticFormatterTest.kt) checks literal .05/.125/default .1 expectations, existing Float ties, positive-left wind convention, finite holds, invalid used steps and quotient overflow. Decimal precision is derived from step.toString and decimal trailing-zero removal; no new scientific angular conversion or sub-ULP guarantee is implied. PRECISE two-decimal behavior ignores unused steps. Product-overflow guard has source review only. The helper has no production callers. [Dated evidence](report.md#u19-live-csv-and-hold-quantum-formatting-checkpoint-2026-10-07---bounded-pass) and [packet](reference/u19-csv-formatter-review-packet.json) preserve actual 7/4 -> 7/7 and 11/4 -> 11/11 execution stages, hashes and independent bounded high PASS; no timing, hardware or share-sheet measurement was made.

## Stored advanced zero fields and dirty-baseline fixtures (U06)

The [actual ViewModel class](../../../feature/favorites/impl/src/test/java/com/eli/ballisticspec/ui/favorites/AddEditProfileViewModelTest.kt) uses existing save/selection use cases and repository/session fakes. Its COMPLEX fixture stores T30/P850/RH75/powder25, look-12.5, azimuth123.4, crosswind-4.5, elevation+.1234 m/windage-.2345 m and latitude42.5. Ten individual init cases and ten edit/reverse cases drive actual state/actions. Offsets allow absolute1e-4 cm at UI and1e-6 m after save; other represented literals compare exactly. Title-only save/recreated edit and saved-title draft restoration verify persisted fields; title reversal cannot hide zero edits. LegacyT70/PNaN/offset1.0001 m remain visible with existing error IDs, zero writes and correction recovery. Validator domains are unchanged, not new physical accuracy bounds.

The [dated checkpoint](report.md#u06-advanced-zero-initialization-checkpoint-2026-10-07---bounded-pass) and [packet](reference/u06-zero-init-review-packet.json) distinguish superseded counter-fixture57/26 RED from corrected57/26 RED and fresh57/57 GREEN. Success asserts positive writes plus actual saved/reloaded fields; invalid requests assert exactly zero writes. Public snapshots/drafts are unchanged: a private baseline fingerprint covers only these ten fields. Unsaved advanced-zero draft serialization and hardware process-death verification remain open; no allocation or latency measurement was made. Independent bounded high source/math/test review passed.

## Independent zero-atmosphere prerequisite (B15)

The new [reference script](reference/b15_zero_atmosphere_reference.py) uses the pinned published [JBM G1 data](https://jbmballistics.com/downloads/mcg1.txt), [NASA drag law](https://www1.grc.nasa.gov/beginners-guide-to-aeronautics/drag-equation/), [Sierra BC definition](https://www.sierrabullets.com/wp-content/uploads/2018/10/the_ballistic_coefficient.pdf), and [SciPy DOP853](https://docs.scipy.org/doc/scipy/reference/generated/scipy.integrate.solve_ivp.html)/[Brent](https://docs.scipy.org/doc/scipy/reference/generated/scipy.optimize.brentq.html) methods already identified by the independent point-mass packet. No Kotlin imports, extracted application equations or application outputs supply its expected values. Dry density is100*P/(287.058*(T+273.15)); sound is20.047*sqrt(T+273.15). Three declared zero states and fixed live atmosphere isolate zero-atmosphere numerical behavior; a fourth fixed public-SIMPLE diagnostic is separate.

Outputs include signed zero residual, bore, density/sound, y/z/three-axis velocity/time, ground and air-relative speed, Mach and kinetic energy. Mapping fields define linearDropCm=-100*y and elevationMIL=1000*atan2(-y,800); they are not application comparisons. [First FAIL](reference/b15_attempt1_b15_zero_atmosphere_review_manifest.json) retains unchanged speed limit and qualified reconstructed first executable/repeated raw arrays. [Second manifest](reference/b15_zero_atmosphere_review_manifest.json) pins actual environment, solver-control refinement only, exact old-strict/new-normal reproducibility and all convergence limits. Eight old reference/application hashes remain protected and seven first-attempt artifacts archived.

The [reference checkpoint](report.md#b15-zero-atmosphere-reference-prerequisite-2026-10-07---reference-pass-application-comparison-not_run) records independent high reference PASS. Reference normal/strict limits are bore1e-10 rad, residual1e-8 m, y/z1e-6 m, ground/air speed1e-6 m/s, time/Mach1e-8 and energy1e-4 J. Predeclared future app limits retain absolute/relative combinations and .003 MIL/.003 mrad/.0005 m software acceptance; no measured field or universal accuracy follows. Application comparison and B15 production changes were NOT_RUN at that reference-only checkpoint; the subsequent B15 application checkpoint records their bounded evidence.

## Sniper dry-zero application boundary (B07/B15)

The [dated checkpoint](report.md#b15-sniper-dry-zero-atmosphere-checkpoint-2026-10-07---bounded-pass) and [frozen application packet](reference/b15-application-review-packet.json) attach actual public-solver/use-case routes to the independent frozen dry reference. The eighteen numeric literals, six outputs per case, are:

| Zero T/P | Signed y (m) | Speed (m/s) | Time (s) | Mach | Energy (J) | Elevation (MIL) |
| :--- | ---: | ---: | ---: | ---: | ---: | ---: |
| 15.0/1013.25 | -5.745230237184132 | 404.6425436146931 | 1.4195179555809803 | 1.1890848331197956 | 891.230561531633 | 7.181414338929085 |
| 15.0/650.0 | -5.871798977004116 | 404.64387085558116 | 1.4195175244069655 | 1.1890887333572637 | 891.2364080724901 | 7.3396169234179025 |
| 40.0/1013.25 | -5.768448475233434 | 404.6427876584989 | 1.4195178726864457 | 1.1890855502682829 | 891.2316365513861 | 7.210435633675371 |

Signed y is -linearDropCm/100; elevation is 1000*atan2(-y,800). Frozen limits are y max(.002 m,2e-5*abs(y)), speed max(.02 m/s,2e-5*speed), time max(.00002 s,1e-5*time), Mach max(.0001,2e-5*Mach), energy max(.15 J,4e-5*energy), elevation .003 MIL absolute, absolute bore error3e-6 rad and absolute dry forward zero ordinate .0005 m. Standard dry case already passed the6/3 RED; low-pressure/hot grouped tests stopped at their first y failures. Internal finite guards/clamps are software support boundaries, not universal physical validity. Public legacy SIMPLE and COMPLEX policy are preserved; represented Sniper zero T/P alone use the internal dry seam.

Actual fresh before/after probe summaries use lower-P90 at sorted index18 of21:

| Phase/case | ns min/median/lower-P90/max | Calling-thread bytes min/median/max |
| :--- | :--- | :--- |
| before/standard | 1768100/1814200/1922400/2012400 | 1288/1288/1288 |
| before/low_pressure | 1719000/1841300/1893900/2045300 | 1232/1232/1288 |
| before/hot | 1789400/1814900/1875500/2014200 | 1232/1232/1232 |
| after/standard | 1859000/1911900/1942300/2053500 | 1288/1288/1288 |
| after/low_pressure | 1675100/1806400/1946700/2300700 | 1232/1232/1288 |
| after/hot | 1703400/1744000/1898900/2021000 | 1232/1232/2184 |

The packet and raw XML retain every unsorted sample and actual Adoptium21.0.7+6/Windows11 amd64 metadata. Twenty warmups and21 measured complete public solves per case place input creation outside the clock; allocation is calling-thread bytes only. No timing assertions, causal gain, hardware guarantee or empirical accuracy follows. Shared-ODE2/1 FAIL to2/2 PASS is only matching zero-temperature fixture plumbing, with original assertions/tolerances. Old point-mass3/3 is historical standard-zero compatibility, not replacement reference certification. Full zero RH/COMPLEX/powder/truing context, node consumption and empirical spin/AJ remain open. The eight unchanged reference-stage pins describe that earlier stage; Solver/Engine now change legitimately while independent scripts/data remain pinned.

## Stage withdrawal and chart epoch desktop evidence (W15)

The [checkpoint](report.md#w15-stage-overlay-withdrawal-and-chart-result-epoch-checkpoint-2026-10-07---bounded-pass) and [frozen packet](reference/w15-stage-chart-review-packet.json) separate corrected native6/4 RED ->6/6 GREEN from the initial wrong-case selector6/5 stage. Every actual native pixel is compared at frozen clock for MIL/MOA active/inactive stage300 m against main500 m solution; base images must be nonuniform. Null and independent stage/card callbacks already passed baseline. Existing native5/5 and unchanged W14 geometry9/9 pass; desktop NATIVE paints are not hardware optical accuracy.

Corrected chart5/4 ->5/5 proves exact B composition after TWO explicit frames32 ms before testing old-tooltip absence; a first close frame still shows retained A. Earlier two5/1 attempts and1/1 latch diagnostic qualify one-frame scheduling, not new physical-model failures. Same-result angular selection is GREEN-only. Actual0/100/200-range fixtures differ in deviation, hold, speed and time; measured bounds and Locale.US/restoration avoid guessed input coordinates or global locale leaks. Source/test/XML hashes and before/tag-only/scoped-diff artifacts are pinned. Key equality can traverse result data; no timing/allocation or hardware claim is made. B15 final doc high PASS retains historical91DB snapshot and unchanged38C18 application evidence.

## Picker selector arithmetic source evidence (O05)

The [initial high audit](report.md#o05-picker-selection-initial-high-audit-2026-10-07---source-fail-repair-pending) pins Wheel/Sheet source and registers the100th current case without altering99 original findings. Signed Int count214749*10000 wraps to -2147477296; the first-emission-suppressed effect captures its callback until listState/items.size changes. These are source findings awaiting actual regressions. Viewport-center selection and modulo feed exact original options, so they are calculation input boundaries; scale/alpha/rotation are cosmetic exclusions. Empty/singleton/direct-tap/draft-dismiss behavior is source-observed, not newly executed. Existing two-case instrumentation does not establish centered selection, overflow, callback freshness or sheet commit correctness. Runtime/allocation, reorder/reset and invalid geometry policies remain unverified; no units are converted by the generic selector.

The dated O05 supplemental high source finding also covers both redundant normalized modulo expressions: n=Int.MAX_VALUE, virtual=7 produces -2147483642 after signed Int addition overflow. Valid framework virtual indices are nonnegative, so the approved future plan uses virtual % n at both item lookup and selection collection. Long count/start arithmetic alone is insufficient. This analytical source check is not an executed regression or picker repair; tests remain NOT_RUN.

## Latest table attempts and exact input identity (O01/B10)

The [dated checkpoint](report.md#o01-latest-attempt-and-exact-distance-identity-checkpoint-2026-10-07---bounded-pass) and [frozen packet](reference/o01-latest-distance-review-packet.json) retain strengthened30/10 RED ->30/30 GREEN, separate boxed34/2 ->34/34 and Math7/1 ->7/7. Actual ViewModel observations follow A930/held B901/C902/D903 through a mocked use-case seam: B returns under cancellation; C waits for noncooperative release, and obsolete success/error/ordinary throw cannot publish or end recovery. This is deterministic emitted-parameter publication evidence, not immediate synchronous CPU cancellation or solver speed measurement.

NaN/signed-zero Error identities alone supplied the separate two failures; Infinity/no-match NaN and duplicate station merging already passed baseline. Removal uses boxed Float.equals consistent with distinct(), while custom classification uses exact membership. Zero-station tolerance and trajectory formulas/literals are unchanged. Intermediate30-test source archives are absent, explicitly not hash-certified; original20 and final34 source plus all11 XML artifacts are retained.

Current-unit evidence observes old metric display with converted manual[100.00001,109.361336]; old raw100 is ignored, then actual imperial row100.00001 deletion works. Loading is ignored and Error recovery remains. Float-only actions cannot identify arbitrary obsolete callback origins when represented current units match. Runtime/allocation/hardware evidence remains NOT_RUN; no physical accuracy follows. The [B11 remaining boundary](report.md#b11-energy-representability-remaining-boundary-2026-10-07---open) records only high source-confirmed energy representability risk pending its own regression/guard scope.

## Shared target contour and paint evidence (W03)

The [Oct8 local checkpoint](report.md#w03-shared-target-contour-checkpoint-2026-10-08---bounded-pass) and [source packet](reference/w03-contour-source-review-packet.json) received bounded high PASS. Literal app-template expectations are independent of the production helper: IPSC90x150cm head(0,60)/(15,60) hit and15.01 miss; NATO100x200 shoulder(37.5,60) hit/37.51 miss and head(25,80) hit/25.01 miss. Signed60-degree aspect halves horizontal extent; near-edge-on89.9 has no fabricated cosine floor. Finite positive Float.MIN_VALUE dimensions retain center containment through Double halves. Zero/negative/nonfinite dimensions, nonfinite coordinates and abs(aspect)>=90 are unsupported. Grouped first-failure provenance does not claim every later member was RED; legacy flag authority in direct model tests already passed.

Static normalized vertices and piecewise membership describe the same software polygons; ellipses use both width and height. The prepared predicate is reused once per simulation/draw for actual impact membership/coloring. Native literal paint controls are fixed before repair: scatter IPSC(15,30) outside head,(4,30) inside,(15,10) inside body; NATO(20,42) outside head,(5,42) inside,(23,30) outside shoulder,(15,30) inside. Corrected xhdpi viewport is536x440px, density2 and min440, supplying >=3px margins; expected coordinates/booleans never changed. Reticle276mdpi outer with8px padding yields260lens/1px per cm at100m MIL FFP: IPSC100x160 head(25,-64) outside/(5,-64) inside/body(40,-32) inside; NATO80x160 head(25,-64) outside/(5,-64) inside and shoulder(35,-48) outside/(25,-48) inside. GONG40x80 legacytrue(5,-30) is inside ellipse, legacyfalse(17,-30) outside; A-zone80x80 legacytrue(32,-32) is inside rectangle; aspect60 GONG80x80(30,-10) is outside. Separate +90/-90/NaN reticle cases suppress only silhouette. Model17/11 ->17/17, simulator6/3 ->6/6 and corrected native11/11 ->11/11 are actual unchanged-expectation gates; later grouped controls are not separate baseline failures.

Compatibility13/2/2/9/5/6 PASS and unchanged Bryan5/2 FAIL retain their exact XML provenance. Boundary/simulator recovery restored original first post-repair UTC23:20:34.344/23:20:51.769, not fresh execution. Earlier incremental compiler failure produced no test execution; nonincremental selected-mode diagnostics differ from actual doFirst execution records. Native Koin DI compile validation is NOT_RUN. Reference packet raw inputs/protocols and primary Kotlin/Koin/Gradle sources pin these temporary harness settings; no source/build/catalog or manual cache cleanup changes support a DI correctness claim.

| Template/stage | Min ms | Median ms | LowerP90 ms | Max ms | Median calling-thread bytes |
| --- | --- | --- | --- | --- | --- |
| GONG before | 1.1180 | 1.1406 | 1.1762 | 1.2066 | 9792 |
| GONG after | 1.1747 | 1.2111 | 1.3734 | 1.7227 | 9832 |
| IPSC before | 1.1457 | 1.3189 | 1.7433 | 1.9924 | 9792 |
| IPSC after | 1.1178 | 1.1530 | 1.2119 | 1.2762 | 9832 |
| NATO before | .7134 | 1.1432 | 1.3472 | 1.9798 | 10512 |
| NATO after | .5979 | 1.0625 | 1.2074 | 1.2275 | 10552 |

All six unsorted21-sample nanosecond/allocation arrays remain in the source packet and linked XML. LowerP90 is sorted index floor(.9*(21-1))=18;20 warmups, seed42 and public inputs are identical, nominal solve outside clock. JDK21.0.7+6-LTS Eclipse Adoptium/Win11 amd64 match. Mixed medians and late timing drops in BOTH NATO runs indicate process/JIT variability; before/after compilation harness also differs. Observed +40B per run is calling-thread-only and not a causal allocation attribution, stable latency, speedup or hardware measurement.

Bounds and artwork differ: reticle4dp/1.5ocular and scatter40cm viewport policies remain, as do .05m danger/Pareto summary floors/W05-W08 context. General malformed private scatter dimensions are unsupported/NOT_RUN; no new public seam/fallback or universal invalid-input safety proof was added. Actual aspect UI is0..60, while direct geometry admits finite abs<90. These software shapes are not official IPSC/NATO specifications or field probability references.

## Dormant Float target-size source evidence (W21)

The [new high initial audit](report.md#w21-dormant-target-size-helper-initial-high-audit-2026-10-08---source-fail-not_run) records source FAIL/NOT_RUN and case101 without altering original99/O05 history100. Retained Float targetSizePx multiplies Float.MAX_VALUE*10 before division; the intermediate is Infinity although the mathematical result at1000m is approximately3.4028235e36px and Float-representable. Predeclared relative tolerance2e-6 plus exact1px/5px ordinary MIL and3.43775px MOA(abs1e-5) belong to a future direct regression, not an executed measurement. Existing target-size tests remain dormant compatibility; W14 create/hold/lead and actual W03 Double Canvas mapping remain active. No live huge-target bug, hardware coverage, performance result or completed repair is claimed.

W21 retained-call precision: `ReticleCanvasGeometryTest.targetApparentSizeUsesPhysicalScaleBeforeArtisticFloor` contains the only two helper calls, 100cm/500m ->20px FFP and10px SFP5/10 within .001px. The other eight tests cover shared live geometry methods. Class9/9 execution does not execute the predeclared huge-finite W21 counterexample.

## Rayleigh reference and actual Wilson endpoint presentation (W05/W06)

Primary sources are [NIST Rayleigh CDF](https://www.itl.nist.gov/div898/software/dataplot/refman2/auxillar/raycdf.htm), [NIST binomial distribution](https://www.itl.nist.gov/div898/handbook/eda/section3/eda366i.htm) and [NIST Wilson interval](https://www.itl.nist.gov/div898/handbook/prc/section2/prc241.htm). The Rayleigh scale here is the per-coordinate normal sigma, with location zero; alternate Weibull scale conventions must not be substituted. Integrating the specified iid normal joint density in polar coordinates gives1-exp(-r^2/(2sigma^2)). At r=sigma this gives.3934693402873666. Binomial N 1000 has mean 393.46934 and SD approximately 15.45 hits. The inclusive 343..445 software regression band was declared before observing seed 42; it is a fixed statistical smoke band, not a confidence interval on observed field probability.

[Predeclared literals](reference/w05-w06-predeclared-primary-reference.json) and [preparation provenance](reference/w05-w06-primary-evidence-preparation.txt) preserve the independent formulas and fixed inputs. Actual W05 reference gives 393/1000 and identical repeated packed output. No simulation probability algorithm or conversion constant was repaired by W05.

| Hits/N 1000 | Independent Wilson lower percent | Independent Wilson upper percent | Required one-decimal bound tokens |
| :--- | :--- | :--- | :--- |
| 0 | 0 | .3826898586390522 | 0.0%, 0.4% |
| 1 | .01765418290572713 | .5642702960160471 | 0.0%, 0.6% |
| 500 | 46.90690341793595 | 53.09309658206405 | 46.9%, 53.1% |
| 999 | 99.43572970398398 | 99.98234581709428 | 99.4%, 100.0% |
| 1000 | 99.61731014136095 | 100 | 99.6%, 100.0% |

These z 1.96 literals are compared to the active extracted Float helper with 1e-5 percent tolerance. Half-width field consistency is a separate implementation check. The actual all-hit Float upper 99.99999 is preserved. No universal point-plus/minus-halfwidth reinterpretation or interval clamping was added. displayText uses Locale.US point plus the actual stored bounds.

The [checkpoint](report.md#w05-statistical-reference-and-w06-interval-presentation-checkpoint-2026-10-08---bounded-pass) and [source packet](reference/w06-source-review-packet.json) retain isolated getter 6 RED -> 6 GREEN, native Run 2 RED -> 2 GREEN, new helper 5 PASS and fixed endpoint 2 PASS. Native German first-token failures combine locale/bounds visibility; five US getter cases isolate missing bounds and the German point case isolates punctuation. Grouped methods establish only their first failed assertion; zero-hit lower 0.0 already appeared under US, while upper 0.4 was missing. Superseded locale fixtures, compile-only omission and exact-upper fixture correction are retained honestly. These are software numerical/presentation checks, not calibrated interval coverage for real shots, truing, clutter or optics.

## W07 population-moment evidence and partial domain repair

The [domain checkpoint](report.md#w07-population-moments-checkpoint-2026-10-08---domain-only-bounded-pass) attaches [frozen primary preparation](reference/w07-baseline-primary-preparation.json), [predeclared numerical/UI policy](reference/w07-approved-supplemental-reference-plan.json) and [final source/test evidence](reference/w07-final-domain-source-review-packet.json). [Sandia SAND2008-6212](https://digital.library.unt.edu/ark:/67531/metadc837537/m2/1/high_res_d/1028931.pdf) supplies centered incremental mean/M2 and covariance formulations; [NumPy covariance documentation](https://numpy.org/doc/stable/reference/generated/numpy.cov.html) identifies population normalization with ddof=0. Neither source certifies app trajectories. [NIST chi-square](https://www.itl.nist.gov/div898/handbook/eda/section3/eda3666.htm) supports the Gaussian two-coordinate interpretation; rounded app factors remain compatibility constants, including rank one, without calibrated rank-specific/non-Gaussian coverage.

Fixed population references are four points (2,1), (2,-1), (-2,1), (-2,-1): mean zero / covariance diag(4,1); rotated (3,3),(-3,-3),(1,-1),(-1,1): covariance (5,5,4), eigenvalues (9,1), tilt 45 degrees, also translated (+10,-20); rank-one (-2,-4),(-1,-2),(1,2),(2,4): covariance (2.5,10,5), eigenvalues (12.5,0), tilt 63.4349488 degrees; repeated (7,-3), repeated actual Float 1e20 and singleton: exact zero axes; Float base1e8 with X offsets -16/+16 and Y offsets -8/+8: covariance diag(256,64). Ordinary mean/covariance absolute tolerance is 1e-8, large-translation tolerance 1e-4, axes .002 cm and nondegenerate tilt modulo 180 tolerance .001 degree. Empty and nonfinite controls reject. Original 10 tests had five genuine failures; five controls already passed. Public fixed no-error/quantized -4 cm controls preserve packed coordinates/hits while removing fake axes.

The [eigen policy inputs](reference/w07-eigen-policy-predeclared-inputs.json) were frozen before new reference execution. diag(1,1e-20) retains positive minor; cov=1+32*ulp(1) for diag(1,1) produces negative determinant exactly at the 64-ULP product allowance, while +33 rejects. New 11-case reference coverage first passed; it is not original-source RED. The [isotropic supplement](reference/w07-isotropic-predeclared.json) freezes five exact Float points (0,0),(1,0),(-1,0),(0,1),(0,-1), mean zero / population covariance diag(.4,.4), and a direct active eigen control. Both revealed the introduced first-repair ordering failure, then passed unchanged after <=4-ULP positive-order normalization. The two ULP rules are engineering limits; larger violations reject and positive tiny variance remains. Original 64-ULP policy and rounded multipliers are unchanged.

Final high numerical/provenance PASS is domain-only at EC022C packet. C744 remains first-repair SOURCE FIX REQUIRED; source-preserving extraction, exact snapshots, RED/GREEN UTC times and grouped first-failure limits are preserved. [Raw performance](reference/w07-final-domain-performance-summary.json) contains all nine distributions, unchanged probe protocols and +184 B median allocation delta; JIT/process drift and the before IPSC outlier preclude causal timing claims. Native 15-case baseline is NOT_EXECUTED due external resource compilation failures. Android documents escaped leading [question-mark/at-sign string resources](https://developer.android.com/guide/topics/resources/string-resource); this is diagnostic support only, not resource ownership or a translation repair. No native, field, hardware or DI validation claim is made.

## B11 independent units, fallback identity and energy representation

[NIST SP 811 Appendix B.9](https://www.nist.gov/pml/special-publication-811/nist-guide-si-appendix-b-conversion-factors/nist-guide-si-appendix-b9) lists the grain-to-kilogram factor 6.479891E-05; [NIST SP 330 section 2](https://www.nist.gov/pml/special-publication-330/sp-330-section-2) gives joule dimensions kg m^2 s^-2. These primary sources support units/conversion, not trajectory accuracy. The ratio 175/40 = 4.375 at identical velocity follows analytically from energy proportional to mass. The [pretest plan](reference/b11-pretest-reference-plan.json) fixes Double ratio tolerance 2e-6, exact Float fallback energy bits, and exact nonenergy rows/dense data before observations.

Actual metric 800 m/s, BC .5, sight 1.5 in, zero 100 m and custom 175 m calculations expose +Infinity and 1e38 grain failures, including real Calculate use-case error/recovery and the unchanged legacy-profile Resolver chain. Initial 9 / 4 RED and expanded 10 / 5 RED are distinct preserved stages; five controls already passed and later recovery assertions were not reached after the initial failure. Final 10 / 10 passes unchanged. NaN/-Infinity/-1/signed zero/.5/1 fallback controls exactly match explicit preset 175/40; 1e30 and 2-grain finite controls remain software conformance, not physical ammunition claims. The [bounded checkpoint](report.md#b11-energy-representability-checkpoint-2026-10-08---bounded-pass) pins final source and named downstream results.

The [paired raw probe](reference/b11-paired-performance-summary.json) preserves identical default 62-grain table_1500m inputs and source, 20 warmups / 21 timings, sorted calling-thread allocations and actual environment/compiler mode. Median 1.0026 -> 1.0484 ms and P90 1.0366 -> 1.1663 ms are observations. Median allocation is 22,496 B on both sides; after includes one 23,448 B value. Sorted bytes are not timing-paired. No causal speed/latency, device or scientific-accuracy conclusion follows.

## W07 controlled renderer and W22 initial kernel evidence

The [current checkpoint](report.md#w07-renderer-and-w22-centroid-projection-checkpoint-2026-10-08---bounded-pass) and [final packet](reference/w07-w22-final-source-review-packet.json) preserve the earlier domain sources/references and add actual renderer evidence. [Projection policy and fixed literals](reference/w07-ellipse-projection-preparation-review-packet.json) were reviewed before implementation. Direct centroid (10,-20) cm, origin (100,100) px and scale 2 yield (120,140) px. A separate presentation ellipse with major 4.292 cm / minor 2.146 cm / physical tilt 45 degrees has major endpoint (126.0698046,133.9301954) px within .01 px. This is a projection fixture, not a claim that these axes equal the domain's rotated covariance reference.

Finite tilt normalization controls are +225 -> -45 Canvas degrees, -225 -> +45, 2^30 -> -64 and Float.MAX_VALUE -> 0. Invalid packed arrays or individual axes/tilt and unrepresentable geometry suppress only the affected ellipse outputs. Extreme center (2e38,2e38) px with local radii 20 / 5 px and physical tilt 90 is a finite local-frame reference, without an offscreen precision claim. Rank-one diameter, rank-zero omission, positive axes below .1 cm, independent 50/90 validity/rotation, result replacement and Float projection overflow have declared references. These 12 methods were new coverage and first passed; original old-Canvas behavior is evidenced separately by actual native RED.

For the new W22 initial audit, exact stored Float 1e20 is integer 100000002004087734272. Fraction arithmetic over [a,1,-a,1] gives exact mean 1/2 cm; explicit sequential Double additions give .25, while reversal gives 0. The [frozen cancellation oracle](reference/w22-centroid-cancellation-predeclared.json) fixes absolute tolerance 1e-8 cm before outputs. Actual X/Y/reversal methods failed; paired cancellation already passed. Neumaier compensation then passes the unchanged four methods. This is a new-helper defect and repair, not an invented original-app baseline. Compensation reduces the demonstrated cancellation without universal exactness under arbitrary conditioning.

The original native 15 / 12, first-repair 15 / 2 and diagnostic 2 / 2 stages are retained with their background attribution. The only controlled-theme adjustment was surfaceContainer=Black; all expected paint coordinates/masks/assertions remained unchanged. [Controlled old/repaired source comparison](reference/w07-controlled-background-protocol-review-packet.json) proves actual 15 / 12 RED -> 15 / 15 GREEN on exact old5C616/repaired42487 via owned-hunk reversal/reapplication. All measured density/viewport/target-selector prerequisites passed. The permanent corrected fixture is B0BB; F20B diagnostic bytes are archived and removed only from the active test tree. Final compensated-helper rendering and compatibility are fresh 15 / 11 / 2 PASS, alongside 4 cancellation and 12 projection PASS.

All timestamps, source hashes, compiler/DI records and the configuration-only filename failure are in the final packet. Source-audited O(n) identity-cached mean / O(1) projection is separate from UI runtime/allocation NOT_RUN. Domain probe arrays are not UI benchmarks. In-place mutation is unsupported; rounded rank-one factors, non-Gaussian/field confidence coverage, private malformed viewport inputs, GPU/hardware precision, W08 and W21 remain unresolved. External resource corrections are prerequisites, not edits or ownership attributed to this writer.

## W02 independent tall-target arithmetic and represented boundaries

The [predeclared reference policy](reference/w02-predeclared-reference-policy.json), [independent script](reference/w02_tall_target_decimal_reference.py) and [captured Decimal output](reference/w02-decimal-reference-captured-stdout.json) precede the actual regression baseline. [NIST DLMF 4.19 E1](https://dlmf.nist.gov/4.19#E1) and [E2](https://dlmf.nist.gov/4.19#E2) give sine/cosine series; the checked source version is 1.2.8, released 2026-09-15. Decimal precision 90 with 50 terms at exact decimal .01 rad yields fixed R=100 m / observed=1 m SSF 1.0000333346667207 and TCV .9999666664444423. Observed=2 m yields .5000166673333604 and 1.9999333328888846. Absolute tolerance 1e-10 and R/observed scaling by 10 and .01 were declared before Kotlin outputs; no app Math.tan result supplied the independent literals. Reference stdout is a deterministic repeated capture before app testing, not recovered first-process output.

Actual utility boundaries cover +Infinity in every field, theta PI/2 and 3PI/4, expected overflow/underflow, SSF overflow/underflow and reciprocal overflow. Already-passing NaN/negative-infinity/nonpositive controls retain their attribution. Double.MIN_VALUE range and observation with PI/4 supports expected MIN_VALUE and both ratios 1; finite positive subnormal representation is not rejected categorically. The [final packet](reference/w02-final-source-review-packet.json) retains 17 / 10 RED -> 17 / 17 GREEN and existing four-case compatibility, including restored-original GREEN XML and the Plan validation nonexecution history. Original formula order and fallback-free interface are unchanged; no live caller, scope calibration, performance measurement or universal physical accuracy is claimed.

## B20 independent scalar SI normalization evidence

The [standalone Decimal80 oracle](reference/b20_drag_decimal_reference.py), [captured output](reference/b20-drag-decimal-reference-output.json) and [predeclared policy](reference/b20-predeclared-reference-policy.json) use the previously pinned JBM Mach-2 Cd values G1 .5934 / G7 .2980 and conventional BC unit .45359237 kg / (.0254 m)^2. [NASA's drag law](https://www1.grc.nasa.gov/beginners-guide-to-aeronautics/drag-equation/), [Sierra's conventional BC definition](https://www.sierrabullets.com/wp-content/uploads/2018/10/the_ballistic_coefficient.pdf), [JBM's Army BRL provenance](https://jbmballistics.com/downloads.html) and [NIST SI conversions](https://www.nist.gov/pml/special-publication-811/nist-guide-si-appendix-b-conversion-factors/nist-guide-si-appendix-b8) are existing primary provenance; no fresh download is claimed. Fixed decimal pi is pinned in the independent script. The formula is pi*rho*Cd*V^2/(8*BC_unit*effectiveBC), rho=1.225*densityRatio. There are no Kotlin imports, extracted production equations or application-output expected values in this oracle.

At stored Float speed 680.58001708984375 m/s, Mach 2, BC .5 and density ratio 1, fixed references are G1 376.126204449123195 and G7 188.887106379910199 m/s^2. Half density gives 188.063102224561598 / 94.443553189955100. BC .005 uses the unchanged stored .01f floor and references 18806.3106428099593 / 9444.3555300933061. Absolute tolerance is 0.01 m/s^2, declared before results. Decimal80 outputs and prior Double-derived literals differ only far below that limit; no expected value or tolerance was tuned. Ideal decimal 680.58 speed and its older G1 literal are a different input representation, not replacements for stored-Float references.

Pinned point_mass_reference.py SHA D6C8FB3A72D19C265ECAF27AA5DFE99406E55E8F12752095FF8B19A0116894E6 and published G1/G7 data hashes 0E40F44240ABC62427065D5BF2DB67FE4522A093E8A9A6C839F2ACC930074635 / 7338F3BFA037B9C39C39894C269E1E7D46D81C27397CAAB43A9260EA3607FCD8 remain unchanged. [Actual scalar RED/GREEN and compatibility](reference/b20-final-source-review-packet.json) preserve 19 / 16 -> 19 / 19, three already-PASS controls, grouped-first-assertion qualifications and fresh 17 / 3 compatibility. Scalar finite/zero/underflow policies are supported software boundaries, not universal physical validity. Private unused zeroing, live caller absence, timing/allocation NOT_RUN and field accuracy limits remain explicit.

## W21 exact stored-Float apparent-size boundaries

The [predeclared Fraction references](reference/w21-exact-float-predeclared-reference.json) represent exact IEEE binary32 MAX/MIN values. Exact centimeter-to-meter/MIL scaling supplies factor 10; static test literals and expected bit patterns precede helper outputs rather than deriving expected values from production code. The [policy](reference/w21-predeclared-boundary-policy.json) fixes huge MAX cm/1000 m/scale1 at approximately 3.4028235e36 px with relative 2e-6 and rounded MOA at 3.43775 px within absolute 1e-5. Ordinary 10 cm/100 m = 1 px and 50 cm/100 m = 5 px are exact. MAX cm/MAX m = 10 px; MIN cm/10 m = MIN px; MIN cm/MAX m with MAX scale = 10*MIN px; 10 cm/100 m with MAX scale = MAX px. The rounded Float MOA multiplier is preserved, without an exact optics claim.

The [final packet](reference/w21-final-source-review-packet.json) preserves actual 14 / 8 RED -> 14 / 14 GREEN and unchanged geometry 9 / 9, including six already-passing controls and first-NaN grouped rejection attribution. Only finite-positive consumed fields are required; unused center/mark values are outside this method's contract. Double intermediates recover representable final subnormals and large values; final Float zero/infinity reject. No floor/cap is introduced. This dormant helper has no actual Canvas caller; the two ordinary target calls in one old geometry test are compatibility, not new native paint evidence. O(1) source cost, runtime/allocation/paint/optical/field NOT_RUN and broader geometry policies remain explicit.

## W08 independent variance model and staged presentation evidence

[Predeclared exact Fraction references](reference/w08-predeclared-fraction-reference.json) model Y=a(G+C)+b(G+C)^2, with G normal mean0/variance s^2 and independent ideal C weights .85/.075/.075 at 0/-15/+25 m. Raw moments are mu1=.75, mu2=s^2+63.75, mu3=2.25*s^2+918.75, mu4=3*s^4+382.5*s^2+33093.75. Variance is a^2*(mu2-mu1^2)+2*a*b*(mu3-mu1*mu2)+b^2*(mu4-mu2^2). The production implementation instead uses the nonnegative conditional formulation, avoiding a copied oracle kernel. a=dY_dR.toDouble(), b=(.5f*d2Y_dR2).toDouble() and s=sigmaRangeM.toDouble() represent the stored gains. [ASCII descriptive supplement](reference/w08-fraction-description-ascii-supplement.json) clarifies old descriptive encoding loss without replacing frozen numeric references.

[NIST normal parameters](https://www.itl.nist.gov/div898/handbook/pmc/section5/pmc51.htm) and [normal skewness/kurtosis](https://itl.nist.gov/div898/handbook/eda/section3/eda35b.htm) support Gaussian mean/variance and zero third/fourth-moment factor3; the Fraction mixture expansion is independently derived. [Java 21 Random](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/Random.html) describes approximately uniform finite 24-bit nextFloat and approximately normal nextGaussian mean0/SD1. These primary facts qualify ideal distributions versus actual seeded Float sampling; they do not certify empirical trajectory sensitivities or an exact RNG population. Root checked these sources on 2026-10-08; no new download or field study is claimed.

[New helper first-coverage policy](reference/w08-helper-firstcoverage-predeclared.json) freezes absolute 1e-9 m^2/exactzero references before execution: (a,b,s,clutter)=(1,2,3,true) ->2072907/16; same without clutter ->657; (-50,1,2,true) ->1765707/16; (0,1,0,true) ->464475/16; (1,0,4,true) ->1267/16; zero ->0; (1,-2,3,true) ->1959699/16. Signed finite gains/nonnegative sigma, explicit unsupported overflow, fixed trace ties/tiny positives and unclamped percentage bounds have new production-active first-PASS coverage, not prior-helper RED. The [cant/MV refinement](reference/w08-cant-mv-postbaseline-reference-supplement.json) is post-baseline and independent; original 50.0 +/- .002 percentage-point tolerance remains. Public mixed range/precision expected shares 63.929128870997644 /36.070871129002356 were frozen at .002 percentage points. No observed sample count or old benchmark threshold tuned these inputs.

[Exact mechanical comparison](reference/w08-mechanical-before-after-comparison.json) compares archived dictionaries, not just the repeatability test: eight cases, 2,000 packed bit patterns and 13 metric bit patterns each, hit/round counts/seed exact. That covers total 16,000 / 104 bit patterns. The fixed-bias .04 MIL case is separate public coverage; snapshot dial_precision uses nominal10 MIL. RNG, impacts, Wilson, ellipses/spread and hits therefore remain compatible for the declared cases. Test/source/normalized line-ending qualifications and grouped first failures are pinned in the [domain final packet](reference/w08-final-source-review-packet.json).

[Before raw probes](reference/w08-before-probe-summary.json) and [after raw probes](reference/w08-after-probe-summary.json) retain all six paired unsorted21 timing/allocation arrays, seed42/20 warmups, identical byte sources/input/mode and nominal solve outside clock. Actual environment is Eclipse Adoptium 21.0.7+6-LTS  / Windows 11 amd64. Lower P90 is sorted index floor(.9*(21-1))=18, median index10. Calling-thread allocation does not measure other threads or UI.

| Type | Median before/after ms | Lower P90 before/after ms | Range before/after ms | Median allocation before/after B |
| :--- | :--- | :--- | :--- | :--- |
| GONG | 1.1021 /1.1194 | 1.2333 /1.1955 | 1.0625-1.5265 /1.1050-1.2702 | 10016 /10200 |
| IPSC_FULL | 1.1152 /1.1375 | 1.1833 /1.3395 | 1.1003-1.3955 /1.0888-1.4758 | 10016 /10200 |
| NATO_E_TYPE | .7380 /.6486 | 1.1456 /1.1724 | .6061-1.5812 /.6218-1.3683 | 10736 /10920 |

All median allocation differences are +184 B. Mixed median/tail behavior and late NATO timing shifts are observational process/JIT variation, not causal improvement, stable latency or an allocation-free claim. No extra UI timing or scientific accuracy measurement was performed.

[UI preparation](reference/w08-ui-preparation-review-packet.json) contains actual19/18 assertion RED, including already-PASS unknown fallback and first-caption limits. [Final UI/resource proof](reference/w08-ui-final-review-packet.json) retains first55PASS despite visible note overlap, only 6 dp correction, fresh final51PASS plus retained parity 4, eight original/eight corrected PNGs, and all actual UTC timestamps. New translated four-case coverage uses Android de/he/ar/fa resource qualifiers; the original German-JVM/default-English fixture is not translated-locale evidence. Readable scripts/no red intrusion were inspected in desktop text-node captures, not full-device/font/all-language certification.

[Additive byte proof](reference/w08-resource-additive-byte-proof.json) reconstructs all 75 baseline files exactly by removing one17-key block; 743 old keys/values and alias equality remain. 1,275 Unicode values match after XML parsing/inverse Android escapes. [Android escaping guidance](https://developer.android.com/guide/topics/resources/string-resource#escaping_quotes) requires Android string escapes in addition to XML encoding; XML apostrophe entities alone do not supply Android escaping. The [draft catalog](reference/w08-new-key-translation-catalog.json) is qualified by [fil/tl Air drag fallback](reference/w08-translation-fallback-qualification.json), preserving the early empty-list history. Structural parity does not establish linguistic quality.

Final source and old test masks/physical viewport are protected. Actual compiler doFirst false proof and native Koin safety bypass/DI NOT_RUN remain separate. Device/GPU/font/field evidence, all-language human review, empirical confidence/gains, missing quantitative fixed-bias/cant representation and final current-source scan remain open. Existing Bryan probability failures are untouched, not new accuracy evidence.


## O05 independent integer boundaries and desktop controls, 2026-10-09

[Predeclared stage 2 policy](reference/o05-stage2-predeclared-plan.json) pins literal count/start expectations before outputs: n=3 infinite/index2 ->30000/15002, finite ->3/2, singleton ->1/0; n=214749 infinite/index0 ->2147275251/1073530251; n=Int.MAX_VALUE/index7 ->Int.MAX_VALUE/7; MAX modulo7 ->7. These are integer bounds, not a copied test kernel. For C in [1,10000], n*C <= MAX and floor(C/2) <= C-1 proves start < count for safe index < n. Nonnegative framework indices give modulo in [0,n). Empty handling/clamping remains in the actual Wheel. Source helper guard policies for invalid synthetic counts/negative virtual indices are not introduced.

The unchanged direct 12 tests transition from five genuine RED to all GREEN. Actual SDK34 mdpi NATIVE Wheel routes use an indexed ImmutableList of MAX size without materialization; infinite count and finite modulo tests are separate so a negative count cannot mask item lookup. Callback A first completes mount suppression/real scroll, B is latched with SideEffect, then a distinct real LazyColumn scroll proves the current listener. Default 52 dp/five rows, singleton/clamp, exact tap and small Sheet original 25.5f bits/selection-before-dismiss controls stay fixed.

Robolectric 4.17 [public latest-dialog API](https://robolectric.org/javadoc/4.17/org/robolectric/shadows/ShadowDialog.html) and Android [dispatcher-owner contract](https://developer.android.com/reference/androidx/activity/OnBackPressedDispatcherOwner) support the observed diagnostic: actual ModalBottomSheetDialogWrapper extends ComponentDialog and implements the owner. Captured merged/unmerged semantics expose Close sheet scrim OnClick, not a Dismiss action. Corrected tests invoke that public accessibility action and actual dialog dispatcher, not a private callback or Dialog.dismiss. Injected touch/hit geometry/device back remain NOT_RUN; custom/explanation dismiss-only and empty no-op are bounded desktop controls. Compile-only, duplicate-node, wrong activity route, touch-center and stale-XML history remains in immutable packets, explicitly separate from the three production failures.

[Final proof](reference/o05-final-source-proof.json) retains exact current sources, unchanged fixtures, fresh core/native XML and 27 actual doFirst incremental=false records; selected tasks alone are not execution evidence. Koin compileSafety bypass leaves DI validation NOT_RUN. No runtime/allocation, hardware performance or physical-unit accuracy benchmark is claimed. O05 reordering/geometry/reset policy and final scan remain unresolved.


## U23 canonical conversion rejection evidence, 2026-10-09

[Frozen source proof](reference/u23-final-source-proof.json) reconstructs the exact original UnitText bytes by removing the single canonical.isFinite guard. The [112-pin preparation](reference/u23-preparation-review-packet.json) retains predeclared fixtures and corrected 12 / 3 RED. Conversion callbacks return NaN/+Infinity/-Infinity after a finite typed edit; rejection checks precede later raw/validation/recovery checks. The unchanged 12 / 12 GREEN and Setup 3 / 3 establish bounded software behavior, not device text-entry certification. Setup first coverage also passed 3 / 3 before repair.

InputText is the observed raw semantic property; EditableText includes the unit suffix. First 12 / 10 is explicitly three callback defects plus seven fixture mismatches, and the Setup getter correction preceded execution. Existing German comma, incomplete signs/dots, trailing-dot echo, external/reset/unit replacement, external nonfinite display/validator and typed-letter filtering controls retain their meanings. No external nonfinite formatting/reset policy or cursor guarantee is invented. Mount/toggle retains exact 800.25f canonical bits with 800/2625 display; actual edits assert 801.5f and 853.44f action bits, not new conversion accuracy.

First capture helper exit remains UNAVAILABLE; delayed original XML recovery and exact owned-wrapper termination are pinned in preparation. Corrected direct PowerShell native exits and immediate archives are distinct evidence. First wrapper teardown did not kill Gradle/Kotlin services; inherited handle causation remains inferred. Actual doFirst false and Koin true-to-false records qualify compiler execution separately from DI correctness NOT_RUN. One O(1) guard is source-inspected; runtime/allocation and physical-device/IME field behavior are NOT_RUN. No numerical solver, formatter, resource or schema changes occurred.


## U04 velocity-string representation evidence, 2026-10-09

[Independent Float references](reference/u04-pretest-float-reference.json) use Python stdlib binary32 packing and exact represented Float operands; their product fits binary64 before one binary32 rounding. No Kotlin/app output feeds the oracle. Stored inputs 7045550080 FPS and 654553024 m/s each convert to Float 2147483648, outside exact Int.MAX_VALUE=2147483647. Fixed ordinary references are 3000 FPS -> 914, 914.4 m/s -> 3000, 305 -> 1000, 306 -> 1004, and 299.46600341796875 m/s -> exact 982.5 FPS -> 982, proving the strict near-ten boundary. Negative finite and zero compatibility and empty malformed/blank sentinel remain.

Official Kotlin 2.4 documentation, accessed 2026-10-09, specifies [roundToInt](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin.math/round-to-int.html) nearest rounding with ties toward positive infinity, range saturation and NaN exception; [round](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin.math/round.html) uses ties to even and retains nonfinite values; [Float.toInt](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-float/to-int.html) maps NaN to zero and saturates out-of-range values. These API contracts explain the original failure modes; they do not certify physical conversion accuracy. Existing coefficients/Float operations and rounding order are unchanged.

[Preparation](reference/u04-preparation-review-packet.json) retains core 14 / 10 and final VM 77 / 16 genuine failures, plus passing controls. The actual VM loads otherwise valid legacy profiles with stored numeric NaN/infinities/1e30 in both source units; typed UI NaN is not claimed. Existing unit-specific validation blocks Save, and unchanged GREEN checks assert zero save/activation writes before correction, retained raw/tag/error and successful finite conversion afterward. Malformed/blank continue their old behavior. ToggleMetricSystem is a local form action, not an external settings-flow test. First compile-only/stale XML and the initial wrong mps error-resource expectation remain distinct historical artifacts.

[Final proof](reference/u04-final-source-proof.json) preserves both exact source prefixes/suffixes, fixed test bytes, current PrepareDraft source/test and all protected U23/O05/W08 evidence with only authorized source counterparts/old log exceptions. Fresh 14 + 77 + 4 + 13 tests pass, with direct native exits and actual compiler false records. Numeric checks are O(1); whole text paths are not claimed constant-cost. Timing/allocation, DI graph validation, physical device/IME process behavior and field accuracy are NOT_RUN. No physics, public interface, schema or resource change occurred.


## T17 and T04 physical RTL rendering evidence, 2026-10-10

[Predeclared final protocol](reference/t17-native-capture3-pretest-review-packet.json) uses SDK34 desktop NATIVE, xhdpi/Compose density 2 and explicit LTR/RTL composition. Independent fixed Filled glyphs render under forced LTR; production source tokens supply the backdrop, not sampled RGB. Full reference uses surfaceContainerHigh/2dp then centered 28dp red-alpha-.18 circle, badge the same outer surface plus surfaceContainerHighest-alpha-.5, compact surfaceContainerHigh/0dp plus secondary-alpha-.12, and sidebar the unchanged 48/24dp black control. Actual captures assert 36/22/24/96px. Red mask thresholds >.65 / green and blue <.25, minimum eight pixels and maximum two disagreements stay fixed. Asymmetric reference versus its horizontal mirror must differ by more than two before any product comparison; mirrors use actual capture width.

The [cached primary source proof](reference/t17-cached-icon-primary-proof.json) pins Material icons 1.7.8 source jars and extracted members, with no new download claim. AutoMirrored RotateRight sets autoMirror=true; Filled omits it and materialIcon's default false reaches ImageVector.Builder. Both materialPath spans are byte-identical. The official [ImageVector API](https://developer.android.com/reference/kotlin/androidx/compose/ui/graphics/vector/ImageVector), accessed 2026-10-10, describes autoMirror as RTL mirroring. This supports ambient-layout interpretation, not physical turret calibration.

[Preparation](reference/t17-preparation-review-packet.json) retains all three stages. Initial and capture-before-click mdpi 12 / 7 results contain independent control/precondition failures and the spin false-negative; capture2 has 21 PNGs. Final baseline at 18:59:58.213Z has adequate 12 / 7 genuine RTL rendering assertions and five already-PASS controls. Independent reviewer masks corroborate LTR exact zero mismatches and RTL full LEFT/RIGHT 128/160, compact LEFT/RIGHT 46/66, CW/CCW 34/34 and photo 162. The final adequate baseline has 29 CREATE_NEW PNGs. Confirmation and photo 90/180 callback assertions execute before saved-mask comparisons and already pass baseline.

[Final source packet](reference/t17-final-source-review-packet.json) pins fresh native 12, unchanged rotation 3 and image-transform 4 PASS, each XML immediately archived before another class. Final native has 29 new captures; baseline captures remain at their original paths. Fixture bytes change only the predeclared output filename prefix, with inverse proof, not oracle/assertion changes. Three whole-source inverses recover tagged baselines; the earlier tag seam inverses recover source0, including user changes. All-stream helper excerpts/native exits and 22 + 3 + 3 actual incremental=false doFirst records are distinct from full Gradle stdout and from DI validation. Compile-safety bypass does not certify production DI. Source cost is static icon selection, with UI runtime/allocation and physical-device rendering/touch NOT_RUN; no emulator is used. Numerical ties/nonfinite inputs, zero-canvas/reinit, calibration and whole-audit closure are not established.


## T05 image-space nearest-pin evidence, 2026-10-10

[Planning](reference/t05-planning-review-packet.json), [fixture](reference/t05-pretest-review-packet.json), [actual preparation](reference/t05-preparation-review-packet.json) and [source gate](reference/t05-final-source-review-packet.json) preserve the staged evidence. Exact Fraction arithmetic over stored IEEE Float coordinates independently compares squared image-space lengths after scaling normalized x by width/height aspect. Landscape selects P2 and portrait P1; the exact binary tie selects P1. These are geometry references, not field-calibration measurements. Positive .005, square and initial-placement controls are frozen in [new-overload reference metadata](reference/t05-repair-reference-pretest.json) before outputs.

Actual VM [RED 27/2](reference/t05-vm-red.xml) at 19:23:41.659Z reaches observed mode/aspect/pin preparation then fails selected.P1 identity in both new defect cases; later P2 assertions were not independently executed there. Photo setup action and actual pin mutation establish passage through the photo guard, not an explicit URI assertion. The other 25 methods already pass. [GREEN 27](reference/t05-vm-green.xml) at 19:28:15.750Z uses byte-identical fixtures. [Legacy core 4](reference/t05-legacy-compat.xml) at 19:24:19.001Z is unchanged compatibility; [core 11](reference/t05-core-green.xml) at 19:27:29.735Z adds seven FIRST-PASS analytical references to the new overload. Original 22-method VM source and original core four methods are recovered exactly by insertion inverses. Frozen descriptive count 21 is historical shorthand; current metadata records 22.

Source inverses recover the complete old two-argument helper and the VM outside its sole aspect argument. Both coordinate operands become Double before subtraction; squared-distance comparison preserves <= P1 ties without a new point/aspect guard or floor. Final native exits 0/0 and actual compiler false records 3/10 are retained. Selected-only task metadata is not execution proof. No emulator, device, timing/allocation, DI correctness or physical-accuracy claim is made; no prior T17 numeric/rotation policies are closed by this geometry repair.


## T13 reflected EXIF evidence, 2026-10-11

The [planning](reference/t13-planning-review-packet.json), [pre-output fixture](reference/t13-pretest-review-packet.json), [baseline preparation](reference/t13-preparation-review-packet.json) and [final source](reference/t13-final-source-review-packet.json) packets retain the staged provenance. The original planning SDK wording is qualified by the pretest: display legacy decoder actually executes SDK 27, while public BitmapFactory warp executes SDK 34 and is an all-SDK route. Official [ExifInterface](https://developer.android.com/reference/androidx/exifinterface/media/ExifInterface) semantics and the cached 1.4.2 source establish horizontal flip before clockwise rotation; [Matrix](https://developer.android.com/reference/android/graphics/Matrix) postRotate left-multiplies the existing transform. Primary references were accessed on 2026-10-10; cached source/member hashes are in planning, with no fresh artifact-download claim.

Frozen fixtures encode asymmetric 400 x 300 JPEG quality 100 with raw TL/TR/BL/BR quadrants R/G/Y/B, save EXIF and assert its readback before calling actual APIs. Independent literal output mappings are 1:R/G/Y/B; 2:G/R/B/Y; 3:B/Y/G/R; 4:Y/B/R/G; 5:R/Y/G/B; 6:Y/R/B/G; 7:B/G/Y/R; 8:G/B/R/Y. Orientations 1-4 retain 400 x 300; 5-8 use 300 x 400. Normal plus manual 90 uses Y/R/B/G; reflected 2 plus manual 90 uses B/G/Y/R, both 300 x 400. Samples at 25/75 percent centers use the predeclared absolute channel tolerance 40; exact dimensions and all assertions remain unchanged.

[Warp RED](reference/t13-warp-red.xml) is 10/5/0 at 04:53:23.844Z; [decoder RED](reference/t13-decoder-red.xml) is 10/5/0 at 04:55:59.458Z and prints actual SDK 27. Five controls per class already pass. Only first failed channel assertions for 2/4/2manual90 and first width assertions for 5/7 are individually RED. [Warp GREEN](reference/t13-warp-green.xml) 10, [decoder GREEN](reference/t13-decoder-green.xml) 10, [warp compatibility](reference/t13-warp-compat.xml) 9 and [sampling compatibility](reference/t13-decoder-compat.xml) 6 establish 35 functional PASS; later assertions first execute successfully there. This is desktop bitmap evidence, not physical codec/provider/camera equivalence.

[Owned repair proof](reference/t13-owned-repair-proof.json) recovers both complete originals by replacing only orientation spans, including all inherited dirty-source work. [EOF recovery](reference/t13-owned-eof-recovery.json) preserves the bounded pre-test LF correction. Current decoder SHA is `9AAEBC005307A7558599E917452BE993815B79237C58C71D2806F1D3968F99F8`; warp is `AA20D5FD8DBDAD6BC65A0E0CD8FA5089ACFAF2CCA47BFA3EF2206D1A85A3791E`. No modern decoder, sampling, ownership or crop-mapping formula was changed.

[Raw before](reference/t13-warp-probe-before.xml), [raw after](reference/t13-warp-probe-after.xml) and [summary](reference/t13-final-performance-summary.json) preserve all nine unsorted times per run and unchanged probe SHA `DA673801EA8B1284F1E62D03B3DB2F1BF39F03C35812C8F91BAE16571A36D1D5`. Three warmups precede timed normal 2048 x 2048 decode/warp/encode/EXIF/output processing. Median/index-7 P90 are 117.8295/146.1332 versus 46.7084/56.6235 ms, on Adoptium Java 21.0.7, Windows 11 amd64, SDK 34 NATIVE. Process/JIT/runtime variability prevents causal reflection or hardware claims. Native allocation and reflected-path cost were not measured. Final exits 0 x 5 and actual doFirst false records 4/10/4/10/4 are archived; no tests ran in the documentation phase.


## T02 pan-clamp evidence, 2026-10-11

[Planning](reference/t02-planning-review-packet.json) freezes independent exact Fraction geometry: centered viewport dimensions times `(zoom - 1) / 2` bound translation. At 400 x 300, zoom 1.5 gives bounds 100/75; zoom 1 gives zero. At 200 x 100, zoom 2 gives 100/50. The predeclared absolute tolerance is .001 px. [Semantics seam](reference/t02-semantics-seam-review-packet.json) recovers original source0 by removing only metadata. [Corrected pretest](reference/t02-pretest-corrected-review-packet.json) changes only the stale Koin CREATE_NEW filename before execution; the initial five-pin pretest remains immutable.

[Actual RED](reference/t02-native-red.xml) is 9/3/0 at UTC 05:15:11.121Z, exit 1. Encoded PNG, actual Overlay load/crossfade, density 1, observed root/canvas 400 x 300, real zoom controls and actual pointer delivery all pass preparation. Empty groups/impacts and absent calibration handles isolate pan. Root down(80,220) to (260,80) at zoom 2 yields local (+90,-70), then unchanged factor 2 yields actual (+180,-140); no private state setter or copied owner callback is used. Resize remembered dimensions 200 x 100 are also asserted before failure. Three first panX assertions reproduce sidebar 1.5/1 and resize deficits; later panY assertions are GREEN coverage despite independently observed stale -140. Six controls already PASS.

[Native GREEN](reference/t02-native-green.xml) passes unchanged nine methods at 05:18:15.821Z. [New helper six](reference/t02-clamp-green.xml) at 05:18:36.077Z are analytical FIRST coverage. [Coordinate four](reference/t02-coordinate-compat.xml) and [metrics eight](reference/t02-metrics-compat.xml) are unchanged compatibility. All four exits 0 and actual compiler false counts 22/10/10/10 are retained; selected-only records do not establish execution. Helper output is the helper-emitted excerpt/PASS, not full Gradle stdout. Conditional Koin safety bypass means DI correctness is NOT_RUN.

[Owned source proof](reference/t02-owned-repair-proof.json) reverses every change to recover complete tagged Overlay and original GestureHandler. The helper retains Float bound expression order; both gesture routes retain pan addition, captured currentPan, factor 2 and control flow. Owner zoom/size updates clamp synchronously. Sidebar, reset keys, zoom limits, hit coordinates, RTL and public API remain unchanged. Supported inputs are framework nonnegative viewport sizes and existing zoom range; no new nonfinite/invalid policy is asserted. Multi-pointer arithmetic is source-reviewed, but actual pinch execution is NOT_RUN. Constant clamp source cost does not certify overall gesture/render cost, runtime allocation or device throughput.


## T03 centered loupe evidence, 2026-10-11

[Planning](reference/t03-planning-review-packet.json) freezes independent centered-crop geometry: a source point appears at `lensCenter + (sourcePoint - bitmapTouch) * 260 / crop`. A 520/600 aspect fit and 3 x zoom yield magnification 2.6/crop 100; touch 10 and bitmap edge 0 give lens-center offset -26 (lens-left +104). Opposite edge gives +26; zoom 2 crop 50 gives +/-52. The direct public drawer's touch is already pointer-local, with horizontal centering and top alignment; there is no new inverse zoom. [Pre-output fixture](reference/t03-pretest-review-packet.json) freezes 19 methods, source marker bounds, padding/white/blue RGB, probes, density/dimensions and absolute channel tolerance 20.

[Actual RED XML](reference/t03-native-red.xml) at 05:29:41.454Z is 19/16/0, exit 1 and 22 actual compiler false records. All viewport controls execute. Eight independent padding methods first fail red255 versus16 and eight separate marker methods first fail red255 versus0 at diagonal (252,146); their later probes/channels are not independently RED. Three interior, centered-X narrow-bitmap and top0 short-bitmap controls pass. All 19 baseline captures are pinned in the [preparation packet](reference/t03-preparation-review-packet.json).

[GREEN XML](reference/t03-native-green.xml) at 05:32:51.114Z passes 19, and [coordinate compatibility](reference/t03-coordinate-compat.xml) at 05:33:12.416Z passes 4. Exits are 0/0; actual doFirst false counts 22/10 are distinct from selected task metadata. The [source packet](reference/t03-final-source-review-packet.json) pins all 19 GREEN captures. [Owned inverse proof](reference/t03-owned-repair-proof.json) restores the complete original drawer and original fixture, the latter by reversing only the predeclared capture prefix. Two crop/draw spans plus imports change; all source ownership, background/clip/crosshair/title/caller bytes remain exact. An owned missing final LF was restored before tests, not by whole-file recovery.

[Cached API proof](reference/t03-cached-draw-api-proof.json) pins ui-graphics 1.12.1 source members and shows scoped save/restore, pivot-zero scale and default filtering. This is a cached reference version, not a separately executed dependency-resolution test. Official [DrawScope](https://developer.android.com/reference/kotlin/androidx/compose/ui/graphics/drawscope/DrawScope) search excerpts were accessed 2026-10-11; full-page opens exceeded the tool 4 MB limit. The affine draw uses the original bitmap and restores the context before reticle drawing. No per-frame bitmap copy/create/recycle is present by source inspection; existing Path/text/render work and actual allocation/latency were not measured. Desktop direct-drawer samples do not certify full Overlay input/lifecycle, physical-device behavior, arbitrary raster identity or DI correctness.


## T15 physical grid evidence, 2026-10-11

[Preparation](reference/t15-preparation-review-packet.json) freezes actual [RED XML](reference/t15-native-red.xml): 15/11/0 at 05:45:53.932Z, native exit 1, 22 actual compiler false records and 15 captures. Nine first absence failures and two first line failures reproduce one physical-grid capability; four controls already pass. Later line/gap probes are GREEN-only. The pre-output row 207-to-213 correction is an explicitly preserved analytical refinement before execution.

[GREEN XML](reference/t15-native-green.xml) passes 15 at 05:49:46.238Z; [coordinate XML](reference/t15-coordinate-compat.xml) passes 4 and [metrics XML](reference/t15-metrics-compat.xml) passes 8, total 27. Exits are 0/0/0 and actual doFirst incremental=false counts 22/10/10, distinct from selected-only records. [Source freeze](reference/t15-final-source-review-packet.json) pins 90 unchanged files and captures; [inverse proof](reference/t15-owned-repair-proof.json) recovers the entire source and capture-prefix-only fixture exactly.

Float-stage arithmetic matters: stored .15/.2 with length 10 produces 9.99999809 screen pixels at zoom 5, hidden by the strict below-10 rule. Binary-exact .25/.75 with length 100 produces 2 local/10 screen pixels, visible. An ideal Fraction calculation is not the staged Float result. Corresponding cm/inch calibration lengths give periods 8/20.32 local pixels, proportional by 2.54 rather than equal selected-unit periods. The actual Float projection/hypot conversion/division/modulo are preserved.

The unchanged line loops do O(width/spacing + height/spacing) work after O(1) calibration setup. Exact 2-local-pixel spacing on 400 x 400 at zoom 5 can issue 804 shadow/color calls versus the old-floor 164; no runtime timings or allocation were measured. Direct scaled drawer samples do not exercise full Overlay gestures/lifecycle or certify physical accuracy, arbitrary raster identity, DI or hardware behavior. Instrumentation/device checks remain NOT_RUN/TODO after software work; no emulator/device ran.


## W11 target milling and range presentation checkpoint, 2026-10-11

[W11 checkpoint](report.md#w11-target-milling-and-range-presentation-checkpoint-2026-10-11) records bounded source/test HIGH PASS 2DB9FF93 and final selected helper 27 + native Display 21 of 22 + whole ViewModel 33 = 81 PASS. Native exits are 0/0/0 with actual incremental=false compiler records 9/22/9. Double finite-positive validation rejects invalid Custom input without fallback, repairs unsafe intermediates and requires representable positive Float meters without an Int cap. Valid presets preserve ordinary legacy Float callback bits after validation; unsafe preset intermediates use promoted results. MIL/MOA constants, >.05 angle, >10 apply, quantization, units, callback and dismiss contracts remain.

Exact two-sided display guards retain ordinary Dialog/HUD rounding and Card meter truncation, with finite-large Locale.US scientific output and nonfinite placeholders. Separate yard constants remain; Card independently guards canonical/meters-to-yards values before consuming the HUD transit. Nonfinite Slider presentation uses existing 25 m only and leaves canonical state/callbacks unchanged; finite values remain exact.

Legacy-helper FIRST baseline 26/17 genuine failures/9 controls becomes unchanged 26 PASS; the new preset overflow control was already-supported FIRST coverage. Original native Display 20/14 failures separate 12 display regressions, one NaN Slider exception and one idling fixture failure. Slider recovery/no-emission assertions are later GREEN-only. Default-preset 508 m callback integration is separate FIRST coverage. The initial GREEN exact508 failure is retained; reviewed source compatibility repair changed no oracle or tolerance.

The public Custom500 route remains software text/callback/IME/layout UNVERIFIED after three desktop idling hypotheses, and the last fixed720dp precondition passed before idling. Its unchanged fixture is retained; final actual filter excludes exactly `hudMillingAppliesCanonicalMetersAndDismissAction`. No all22/full40/fullDialog GREEN or fourth retry is claimed. Physical-device Custom/IME parity is TODO after software work because this desktop route idled and no emulator/device ran. DI under native Koin bypass, optical accuracy, full lifecycle, timing and allocation are NOT_RUN. O(1) arithmetic does not establish runtime performance; parsing/formatting depend on text length.

T15 docs B527E1CC now have HIGH PASS while frozen pending history remains. Current102/original99, initial matrices and findings remain unchanged. This bounded append leaves wider queue and final source reconciliation open.


## W12/W18 moving-target conformance references and clocks, 2026-10-12

The [predeclared seam/reference packet](reference/w12-seam-review-packet.json), [frozen fixtures](reference/w12-fixture-review-packet.json), [measured-dialog diagnostic amendment](reference/w12-dialog-measurement-review-packet.json) and [approved source preparation](reference/w12-repair-amended-review-packet.json) preserve references before outputs/source changes. The independent broadside model is speed = range_m * angle / divisor / elapsed_s, using declared divisors 1000 MIL and 3437.75 MOA. This is the app's small-angle convention, not calibrated optics or empirical speed accuracy.

| Range m | Angle | Time s | Expected m/s | Absolute tolerance m/s |
| :--- | :--- | :--- | :--- | :--- |
| 500 | 2 MIL | 2 | 0.5 | 1e-6 |
| 500 | 4 MIL | 2 | 1 | 1e-6 |
| 1000 | 4 MIL | 2 | 2 | 1e-6 |
| 1000 | 13.751 MOA | 2 | 2 | 1e-6 |
| 1000 | 4 MOA | 2 | 0.5817758708457567 | 1e-7 |
| 500 | 2 MIL | 2.037 | 1000/2037 = 0.49091801669121254 | 6e-8 |

Short elapsed assertions use 2e-7 s absolute tolerance; the 51 ms supported control uses 2e-6 m/s. The long-carry fixture observes 16,777,217 ms, pauses 5 s and adds one observed millisecond: expected represented Float seconds 16,777.21875, compared by exact bits. Legacy Float reconstruction restored 16,777,216 ms and retained 16,777.216796875 seconds. Private Long carry repairs that loss; the public Float presentation does not promise every millisecond at long durations. No tolerance or oracle was tuned from application output.

[Android SystemClock](https://developer.android.com/reference/android/os/SystemClock) distinguishes adjustable wall time from monotonic elapsedRealtime, including sleep. The approved mechanical seam initially retained the exact old queued wall-clock anchor/Float algorithm and its full-file inverse. Independent fake wall and elapsed clocks then reproduced +60 s and backward jumps as 62 and -58 seconds for a 2 s interval, delayed Start as 1.9 rather than 2 s and Stop as 2 rather than 2.037 s. Actual public actions and profile/BLE collectors exercise stopped refresh and guarded Apply; a reset hook during the old tick reproduces stale publication. These are deterministic desktop/software observations, not Android hardware-clock or touch-latency measurements.

Actual baseline and final XMLs are [VM RED](reference/w12-vm-red.xml)/[GREEN](reference/w12-vm-green.xml), [first native diagnostic failure](reference/w12-display-red.xml), [corrected native RED](reference/w12-display-red-dialog.xml)/[GREEN](reference/w12-display-green.xml), and [finite-large FIRST RED](reference/w12-large-first-red.xml)/[GREEN](reference/w12-large-green.xml). Native measurement failures are separated from product failures; NaN Slider compatibility passed before its recovery-caption failure. Metric Float.MAX_VALUE auxiliary conversion failed with Infinity; its unchanged finite-display invariant passes after overflow promotion. Imperial large conversion is source inspection only. Later assertions after a first failing assertion are GREEN-only.

[Final selected results](reference/w12-final-source-results.json) record unchanged 18 + 7 + 1 and existing compatibility 33 + 20 = 79 PASS, five exits 0 and 71 actual compiler false records. Ordinary dialog bounds are 560 x 456 px at density 1/HUD 720 x 1200; large text bounds become 560 x 540 px and remain displayed. DI under native bypass, timing/allocation, physical angle/lead accuracy and full device lifecycle are NOT_RUN. Crucial device start/stop/pause/background/reticle/BLE checks are TODO after software work, with no emulator/ADB use. Inherited audit matrices and 4,085 reference leaves remain historical and exact; final source reconciliation is still open.


## W13 clock and physical dial software references, 2026-10-12

The [frozen final reference file](reference/w13-frozen-final-references.json) precedes application output and is approved with fixture HIGH `2F82E21F`. Its clockwise physical convention is top 12/right 3/bottom 6/left 9, zero equivalent 12. Exact represented Float.MAX_VALUE is `(2^24-1)*2^104` hours, remainder 0; its preceding Float is `(2^24-2)*2^104`, remainder 8 (240 degrees), and the negative preceding value has remainder 4 (120 degrees). Float.MIN_VALUE is `2^-149`; multiplying by 30 yields literal subnormal raw bits 30. Ordinary negative-hour and signed-whole-turn references are exact. Negative tiny normalized hours can round to 12; degrees follow the canonical rounded Float hour. These are analytical software references, not empirical wind/trajectory accuracy sources.

Literal unit-circle sin/cos for 1 degree are `.01745240643728351` and `.9998476951563913`; expected clock is 1/30 hour. Frozen absolute hour tolerances are 2e-7 for the specified helper Float coordinates and 1e-6 for actual native Float event coordinates; cardinal hours and declared degree outputs use zero tolerance. Native measured bounds/density establish 160dp before events; fixed .65-radius magenta body probes have a +/-2px aperture and no opposite-clock magenta. Root is 720 x 252px, dial is 160 x 160px at density 1, SDK 34/Robolectric NATIVE. LTR/RTL DOWN and DRAG cardinals, near 1-degree and exact center execute the actual pointer paths.

The [source results](reference/w13-final-source-results.json) archive genuine math 14/9, VM 10/8 and native 31/17 first-assertion RED, then unchanged 55 GREEN plus existing 33/20 compatibility (108 PASS; five GREEN native exits 0). Original compile-only BLE StateFlow mismatch 1 has no product assertions and is retained in the [type-only correction packet](reference/w13-fixture-type-review-packet.json). Full-state rejection failures precede zero-solver checks; wrapped/huge label failures precede their paint checks; those later assertions are GREEN-only. NaN prop rounding throws before baseline measurement/paint. Ordinary 3-hour physical paint LTR/RTL and twenty-one total controls already passed. No assertion/tolerance tuning follows output.

Source/test HIGH is `96E6C368` with 209 exact pins; all 4,440 inherited leaves, combined production inverses, unchanged fixtures and unrelated tracked diff are preserved. Actual 107 doFirst incremental=false records are distinct from selected compiler modes. Native Koin compileSafety bypass leaves DI correctness NOT_RUN. Helper logs are not full Gradle logs. O(1) source arithmetic/fixed 12 ticks do not measure runtime/allocation. Compass/locked world callback interpretation, geographic clock mapping and its degree-sync limit, AJ/speed/public units/API/schema/solver stay unchanged. Physical-device input/compass/lock lifecycle is TODO because no device/emulator/ADB ran; field accuracy, broader fonts/localization, performance and final current-source scan remain NOT_RUN/open. W12/W18 docs now have final HIGH935293FC, retaining historical pending snapshots.


## W17 primary aerodynamic-jump publication evidence, 2026-10-12

[W17 source packet](reference/w17-final-source-review-packet.json), HIGH PASS93BB9322/115 pins, and [results](reference/w17-final-source-results.json) pin genuine original-source RED8/8 and unchanged GREEN8/8 plus existing compatibility63/63. Float MIL=mrad publication uses raw-bit equality with independent fake +.025/-.0375, paused pending zero, ordinary failure/cancellation recovery, stale noncooperative success/failure and late inactive-card isolation. The real profile uses twist8in, bullet length1.25in, wind5m/s3h and verifies Sg differs from1.5, comparing actual primary solver output without reimplementing its empirical AJ equation. This is publication agreement, not numerical model calibration.

The [frozen reference](reference/w17-pretest-ref.json) and [fixture transform](reference/w17-w13-fixture-transforms.json) predate outputs: only explicit .1 primary result plus settled await adapt the existing wind-clock assertion; all numerical values/tolerances remain. VM Wind Direction Lock awaits were already present. Exact owned inverses preserve inherited W01/W13 and other source;4613 historical reference leaves remain pinned. Five invocations each have9 actual incremental=false compiler doFirst diagnostics distinct from selected tasks. No native/device test, runtime/alloc distribution or empirical AJ benchmark was run. Profile LEFT_HAND remains persisted/editable but ignored by the profile-overload handoff's raw right-hand default; signed fake publication is not left-hand profile support.


## B18/B19 profile handedness handoff evidence, 2026-10-12

[Preparation](reference/b18-b19-preparation-review-packet.json) freezes ED758182 domain tests and468FC036 publication tests before output. [V2 exact proposal](reference/b18-b19-v2-exact-proposal-review-packet.json), HIGH PASS5DBEEF96, is the only applied proposal; V1 missing-argument rejection remains historical. [Final source packet](reference/b18-b19-resume-final-source-review-packet.json), HIGH PASS C2905A41, and [eight-run results](reference/b18-b19-resume-final-source-results.json) pin99/99 PASS/native0 and48 actual incremental=false compiler records. [Preservation](reference/b18-b19-resume-source-preservation.json) verifies4811 inherited leaves and unrelated tracked diff before the six byte-prefix appends.

Original domain5/3FAIL and selected real-LH publication1/1FAIL are actual assertion REDs. RH/unknown/empty/null controls and raw RH/LH mirrors already pass; later assertions after first failures are GREEN-only. Fresh unchanged domain5 and whole publication9 pass alongside pointmass3/solver17/integration2/VM33/async20/clock10. First resumed Access-denied invocation never executed Gradle and refused stale XML; it is excluded. No tolerance/oracle tuning occurred. Existing eight W17 methods, parser/model and raw overload remain unchanged; task inverse restores EB0A3999 from final1C4ACADC.

Use stored inches/grains/FPS2600->Float792.48m/s, not invented millimeter units. standardSeaLevel's50%RH is consumed by recomputed moist density; no1.225 density oracle. [Frozen raw output](reference/b18-b19-raw-reference.txt) gives +/-spin0.14387958 and AJ0.031979755 MIL for175gr/.308in/twist10in/length1.25in/G7BC.243 at500m/5m/s3h; comparison is raw-overload forwarding conformance, not empirical accuracy. Calm/opposite wind, typed aliases and primary publication add software coverage. Source constant-size handoff does not measure solver timing/allocation. DI, field accuracy, runtime and device/lifecycle evidence are NOT_RUN; device checks TODO after software work, with no emulator/ADB. W17 docs HIGH26569C08 and original/current matrices remain preserved; wider audit is unfinished.


## W20 unsupported turret revolution display checkpoint, 2026-10-12

The existing click-size preference supplies angular value per click, but no actual turret revolution capacity. W20 withdraws the elevation REV calculation based on assumed 100 MIL/60 MOA clicks per turn and both knobs' modulo-100 progress arcs. Counts, angular values, gust text, dialed toggle/reset, neutral rims and twelve fixed grooves remain. No physical capacity, calibration, new API/schema, solver formula or unit change is introduced.

The [source packet](reference/w20-source-review-packet-v2.json) and [39 handoff pins](reference/w20-source-handoff-pins-v2.json) bind original E395EB76, approved2286A1CF and unchanged test80D1F0A2. The [strict byte proof](reference/w20-strict-diff-prep-v1.json) preserves five changed-byte records/six untouched segments for five hunks/six operations after three STOPPED preparation attempts. Rejected/preparation artifacts are immutable; no fourth inverse retry is claimed.

Frozen [RED XML](reference/w20-native-red-v1.xml) records6 tests/5 genuine failures/1 compatibility PASS; [GREEN XML](reference/w20-native-green-v1.xml) records6 PASS/0 errors/skips, native exit0. The same semantic-center ROI33..46dp, density1, yields RED blue336/94 and neutral298/560, then GREEN blue0/0 and neutral672/672. The independent positive control prevents treating missing rendering as success. The pre-output oracle and test remain unchanged.23 selected compiler tasks are distinct from22 actual incremental=false doFirst execution records. DI under Koin bypass is NOT_RUN; pre-Gradle launch denial is excluded.

This supersedes only the unsupported revolution-display subset. Physical rotation/calibration remains scoped and unverified. Desktop native software conformance does not establish field/scientific accuracy, runtime/allocation or physical-device behavior; DI correctness under invocation-only Koin compileSafety=false is NOT_RUN. Crucial device paint/touch/toggle/reset parity remains TODO after software work; no emulator/ADB/device/ARTEMIS ran. Current 102 cases/original 99 matrices and historical findings remain unchanged; current-source reconciliation is NOT_RUN, with B13/B10 near-range and A08 still open.


## B13 affine references, failure chronology and recovery, 2026-10-12

The [original source packet](reference/b13-review-packet.json), HIGH PASS6AA94137/195 pins, preserves numerical fixtures frozen before numerical outputs and final VM matrix additions frozen before its FIRST output. Independent elementary piecewise affine and exact represented-Float references cover Celsius/FPS/FPS-per-F, overflow, tiny temperature separations and old .001 snapping. They do not certify thermal/chronograph accuracy. Validator internal-method coverage was frozen after repair before its first output; dormancy is FIRST coverage. Later assertions after first grouped failures are GREEN-only.

Genuine [interpolator RED](reference/b13-interpolator-red.xml)12/6, [save RED](reference/b13-save-red.xml)14/1 and [VM RED](reference/b13-viewmodel-red.xml)81/3 include actual JSON encoding failures. [First VM GREEN attempt](reference/b13-viewmodel-green.xml)81/2 remains FAIL: incorrect expected-one recovery counters. The independent [call graph](reference/b13-recovery-callgraph.json) establishes two real repository saves: initial save then active-profile selection; fake addSync does not count. [Original fixture](reference/b13-recovery-original.snapshot), [corrected fixture](reference/b13-recovery-corrected.snapshot) and [two-span diff](reference/b13-recovery-fixture-diff.diff) retain this source-derived correction without changing numerical expectations, tolerances, other assertions, fakes or application code.

[Final VM XML](reference/b13-recovery-viewmodel-green.xml)81/0/0/0 at06:04:11.545Z and [runtime record](reference/b13-recovery-runtime.json) establish native exit0 and9 actual compiler doFirst incremental=false records. The sandbox launcher denial did not execute Gradle and is excluded; escalation ran the named class. Prior unchanged classes total78 PASS, with first validator14/dormancy1 identified; aggregate159 selected PASS does not imply rerunning those classes. Selected compiler metadata is not execution. DI remains NOT_RUN under conditional Koin compileSafety=false.

Four production hashes and all other fixtures stay frozen. The [start preservation manifest](reference/b13-recovery-start-freeze.json) pins5208 historical evidence leaves; six docs are append-only. W20 historical source38+rawdiff/doc66+archive records and final98F73C66 closure29 pins/docs308/OKF34 remain exact historical evidence, not assertions that old live doc pins still match. Current102/original99 history remains. Node feedback/live consumption/full context are OPEN; empirical calibration, timing/allocation and hardware/device checks remain NOT_RUN/TODO after software work. No emulator/ADB/ARTEMIS was used.


## B10 near-zero interpolation checkpoint, 2026-10-12

The bounded near-zero endpoint subset is repaired after the preceding fresh HIGH mechanical/source/science/docs PASS. The immutable [mechanical packet](reference/b10-nearzero-review-packet-v1.json) remains historical; its pinned endpoint source is the archived snapshot, while the current math source intentionally advances. The [execution freeze](reference/b10-nearzero-execution-freeze-v2.json) records the three test sources and unchanged reference inputs/bounds before any app output. The independent NORMAL/STRICT DOP853 + Brent reference already passed four integrations with one near/apex/far event each and no convergence violations. Neither those generators nor old point-mass oracles were rewritten or rerun.

Fresh named seam RED is 14 tests / 8 genuine first-assertion failures / 6 controls, exit 1; the analytical 10.8 m crossing previously returned 12 m. The initial sandbox access-denied exit 5 has no fresh XML and is not numerical RED. Unchanged seam GREEN is 14/14; frozen strict physical 100/200 m and imperial equivalents are 4/4. Four full-trajectory snapshots preserve every result/parameter/row/dense field and exact Float bits except nearZeroDistance, through a separately frozen capture fixture (baseline 1 PASS, GREEN 1 PASS). Grouped assertions after an initial failed assertion, including remaining nonfinite inputs, are GREEN-only evidence.

Only the internal primitive helper changes: all five inputs must be finite; previous y is negative, current y nonnegative, and x advances. Double affine interpolation precedes one Float conversion; the represented crossing must remain finite and satisfy the old strict >0.5 m and <farZeroMeters-1 m exclusions. Both eligibility decisions use the crossing rather than the endpoint. Finite intermediate overflow cases pass. The existing null-only caller guard, public interfaces/model/schema, stored units, Locale.US, bore solve, Float semi-implicit main integration (dt .00025 s), Double RK4 zero integration (max step .001 s, .0005 m residual, 1e-7 rad width), drag/constants, and apex update remain byte-identical outside this helper. No per-step arrays or collections are introduced by source.

Named domain compatibility is 7 Math + 2 prior Reference + 1 Unreachable + 10 Energy + 5 Calculate use case + 12 BallisticMath = 37 PASS. Downstream is 34 ViewModel + 7 Exporter + 9 Robolectric Compose Screen = 50 PASS. Together the twelve final named classes are 106 PASS with twelve native exits 0 and no errors/skips; baseline capture is separately counted. There are 60 actual incremental=false compiler doFirst records across the test invocations; selected records alone are not execution. Native downstream calls use the reviewed invocation-only conditional Koin compileSafety bypass: DI correctness is NOT_RUN. Runner logs retain emitted summaries/failure excerpts, not complete Gradle stdout/stderr; fresh XML is archived before subsequent class execution.

The frozen engineering bounds are near100 <=1 m / near200 <=.25 m, apex distance <=1 m, apex height and far ordinate <=.002 m, with exact requested tagged-Float far metadata; imperial distances/bounds divide by .9144 and heights by .0254. Passing these two model fixtures does not establish universal or empirical field accuracy. Runtime timing/allocation, hardware/device lifecycle and current-source final reconciliation are NOT_RUN. Crucial device near-zero/table/units/export parity remains TODO after software work; no emulator/ADB/device/ARTEMIS ran. Apex-origin omission remains a separate OPEN B10 subset; A08 and the wider queue remain unfinished. Original 99/current 102 case matrices and historical findings are preserved. Earlier Astra history and the user's later Sol 6.1 HIGH-review/MEDIUM-implementation policy remain chronological history; no retrospective approval is claimed.

This append closes only the confirmed endpoint/interpolation subset. Fresh combined HIGH review is pending; documentation/OKF native exits and preservation proofs are separately pinned in the [execution outcomes](reference/b10-nearzero-execution-results-v2.json), followed by the immutable combined packet `b10-nearzero-execution-review-packet-v2.json`.


## A08 direct-input evidence, 2026-10-12

The [execution freeze](reference/a08-direct-v1-test-freeze.json) pins ParTimeDialogBoundaryTest (:app SDK34 native Compose), ShotTimerServiceInputBoundaryTest (:feature:shottimer:impl SDK34 Robolectric) and ShotDetectorInputBoundaryTest before outputs. Exact decimal and mutation-preservation oracles remain unchanged. [Results](reference/a08-direct-v1-execution-results.json) record RED 20/13, 26/19, 7/4 and unchanged GREEN 20/20, 26/26, 7/7 with actual XML/exits. Baseline includes 17 controls already PASS; assertions after a first failing assertion have GREEN-only evidence. No source-derived fixture correction occurred.

The stale-handler oracle independently invokes the previously enabled Compose OnClick after invalid raw replacement, reaching actual onConfirm's current state; raw retention and zero callbacks/dismissals are asserted. Other separate methods freeze exact boundary .0005 reject, .0011 ->1 ms, 1.5009 ->1500, trimmed German 1,501 ->1501, MAX .807 accept, .808/.8071 reject before truncation, invalid-to-2.5 recovery, blank/Disable and presets. Initial decimal precision is exact at 1501 and Long.MAX_VALUE.

Service fixtures execute actual public methods, LocalBinder and ACTION_START_STAGE Intent through minimal Koin repository/split-calculator DI. Lazy capture/buzzer external boundaries are mocked; no whole-app graph or permission/hardware claim follows. A valid recording stage and shot precede each rejected stage input; active job/session/shot/snapshot/config/wake lock/notification and capture count remain. NaN and both infinities, negative lockout and negative par have separate cases per entry route. Invalid monitor cases retain run/config and do not add capture. Detector finite extremes, all nonnegative Int lockouts and volatile backing fields are controls.

Explicit ShadowSystemClock.advanceBy supplies software monotonic elapsed time, followed by equal bounded coroutine scheduling. Long.MAX_VALUE par runs for five seconds then stops/destroys and cancels; no advanceUntilIdle walks its huge timer or continuous ticker. Strict inactivity at exactly 180 seconds remains Recording and stops on the following second. Synthetic ShotDetectionEvent injection traverses the real collector for par=3000 and 3300/3301 event timestamps, producing 300/301 ms classification. Separate ShotRecord near-MAX algebra is a model invariant, not physically meaningful giant service timestamps or a timing benchmark. Existing par subtraction, par=0 positive-buzzer condition and all timing/DSP loops are unchanged.

Compatibility 5+9+14+1+1+1=31, final named software total84 PASS. The full pending A04 detector class is excluded; A04 remains STOPPED3/inactive. Logs are runner summaries/excerpts, fresh XML is authoritative. The access-denied and Koin compile failures are NOT_EXECUTED. Existing Koin compileSafety is conditionally disabled only for the invocation, with observed plugin/extension checks and actual prior/effective records; DI correctness NOT_RUN. The first detector corrected harness has a static :app metadata label in timer's filename; later records are corrected without rewriting old evidence. Actual compiler doFirst count is in results; selected tasks are not execution.

O(1) entry/setter guards and input-length decimal work do not add PCM scans. Runtime/allocation, empirical acoustic/field accuracy, device capture/foreground/notifications/IME/cursor/lifecycle are NOT_RUN, with crucial device parity TODO after software. Delay/target-shots/inactivity policy, B10 apex-origin and final current-source reconciliation remain OPEN. Frozen historical artifacts and original99/current102 are preserved; combined HIGH review follows this append.


## A08 decimal expansion guard supplement, 2026-10-12

The earlier combined HIGH review of immutable packet CAF14140CE452DFBE4DC903B62343AD1DE570DA21F8EB5DE22333B5743079EC7 failed on one parser-cost issue: movePointRight(3) preceded the MAX rejection and could expand a short positive-exponent coefficient. This [frozen supplement](reference/a08-decimal-v1-freeze.json) changes only the private parser's three-line span: parse seconds, compare exact [0.001, BigDecimal.valueOf(Long.MAX_VALUE,3)] seconds, then convert accepted values and retain down-truncation. It adds no cap, public seam, units/schema change or deadline policy. UI raw text, callbacks, confirmation checks, initialization/formatting and exception handling remain exact outside that span; service/detector sources and all three original boundary classes are untouched.

The new reflective actual-private-parser class10 passes before and after; baseline is compatibility PASS, never behavioral RED. Fixed safe 1e1000/1e-1000, scientific MIN/fraction/MAX and adjacent untruncated bounds preserve rejection/acceptance. The unchanged real dialog class20 passes postpatch, giving30 final selected PASS/two final native exits0, no errors/skips. Fresh XML and environment/probe output are archived. Safe 1e1000 has parsed precision1/scale-1000 versus legacy movePointRight precision1004/scale0; the exact seconds precheck rejects it before that expansion. [Source proof](reference/a08-decimal-v1-source-proof.json) establishes the branch order and outside bytes, not a latency or universal complexity claim. Android's [movePointRight contract](https://developer.android.com/reference/java/math/BigDecimal#movePointRight(int)) and [OpenJDK21 implementation](https://raw.githubusercontent.com/openjdk/jdk/jdk-21%2B35/src/java.base/share/classes/java/math/BigDecimal.java) explain negative-scale normalization.

This explicitly supersedes earlier O(input length) decimal-processing claims: strict linear arbitrary-precision parse/compare cost is not established. The repair avoids out-of-range conversion coefficient expansion; measured latency/distributions, thread allocations and runtime OOM are NOT_RUN. No giant exponents were executed. One sandbox Access-denied exit5/no fresh XML is NOT_EXECUTED; one CRLF/LF literal precondition failed before writing, and an early overlapping run is NOT_VERIFIED/unusable repaired evidence. All are retained in [preparation diagnostics](reference/a08-decimal-v1-preparation-diagnostics.json); unchanged green2 ran after the completed patch.

Original A08 genuine RED53/36 failures/17 controls, GREEN53+compatibility31=84 PASS/nine exits0 remain historical, without rerunning untouched service/DSP suites. Earlier14 launches/two NOT_EXECUTED and nine compiler-blocked records are not numerical RED;143 actual doFirst incremental=false records and156 selected across13 graphs remain separate historical counts. New selected/doFirst diagnostics are separately pinned; invocation-only conditional Koin bypass leaves DI correctness NOT_RUN. Near-zero106 PASS/HIGH7988184B, original99/current102 matrices and all old history/prefixes remain exact. A04 STOPPED3/inactive, A06 timing policies, B10 apex-origin and final current-source reconciliation stay OPEN/NOT_RUN. Physical capture/foreground/notification/IME/cursor/lifecycle, field accuracy and allocation parity remain NOT_RUN/device TODO after software; no emulator/ADB/ARTEMIS/install/reset/cache deletion/shared process kill/commit occurred. Fresh HIGH review must close this performance guard before A08 completion; this append makes no retrospective approval claim.


## B10 apex-origin evidence recovery, 2026-10-12

The literal table initializer omission remains an **UNVERIFIED_SOURCE_LEAD**: maxDevMeters starts at -999f and the first recorded origin is not a maximum candidate. No reachable successful wrong apex output has been demonstrated, so production is unchanged. Supported table clamps remain velocity 50..2000 m/s, G1 BC .01..1.5 and sight .1..10 inches; bore zero supports .001..3000 m with .0005 m residual. Sniper's separate solver already seeds its signed maximum from the represented origin. Continuous ascent reasoning does not establish a rigorous transfer through Double/RK4 bore search, Float theta and the Float semi-implicit table loop for every accepted successful input. That all-input transfer bound is NOT_RUN; this disposition does not assert universal unreachability or accuracy.

The fresh HIGH exact-candidate fixture review passed before this MEDIUM test/doc-only recovery. The [correction manifest](reference/b10-apex-recovery-correction-manifest-v1.json), approved diff and execution freeze were created before new application outputs. Exact candidate SHA54A27655D0A1B61432080962D9CA0C2F144B0F1ECB594BC347BC7C465ED8D299 explicitly selects METRIC and separates controls into16 methods. Original SHA C9DADDE3CE1754900B36F1514BBF9681E42A3E008FC890B535E82CD14402A984 and original11 tests /2 fixture-control failures /9 PASS remain archived; source-default IMPERIAL prevented the original labelled metre cohort from establishing metric coverage. This corrects source-derived fixture assumptions only: no numerical oracle or tolerance changed. Low finite raw/clamped extremes compare the same fixed exception class/message and literal supported-bracket guard; .001 m passes the table minimum then hits the bore bracket guard. High finite extremes and raw zero sight retain successful exact equality controls.

Fresh [execution results](reference/b10-apex-recovery-execution-results-v1.json) are16/16 apex fixture plus unchanged4/4 strict physical reference, two executed named-class native exits0, no errors/skips. This is **FIRST_CORRECTED_COVERAGE**, not a retrospective RED-to-GREEN numerical repair. Metric normal100/200, slow_high_bc, fast_high_bc and high_sight succeeded with signed apex at least the represented origin; fast_low_bc and slow_low_bc hit the existing trajectory reachability guard. Both imperial normal equivalents succeeded. Separate short/high-sight/low-long/custom request guards and six nonfinite rejections passed. No signed-apex failure was reproduced in these finite successful cohorts (**NO_REPRODUCTION**); guard outcomes are not apex-defect evidence. The initial native5 sandbox access denial has no fresh XML and is NOT_EXECUTED. Archived fresh XML precedes subsequent class execution; selected incremental=false compiler diagnostics and actual doFirst execution records remain distinct. Conditional invocation-only existing Koin compileSafety bypass leaves DI correctness NOT_RUN; runner summaries/excerpts are not complete Gradle stdout/stderr.

The previously frozen independent seven NORMAL/STRICT DOP853/Brent pairs converged: six interior maxima, one high-sight terminal boundary maximum, zero origin maxima. Their window is origin to first forward far-zero boundary, distinct from the table's extended maxDist+denseStep+1+step-overshoot or12-second horizon. The high-sight boundary cannot validate whole-table apex accuracy. Raw JSON, root trials, environment and tool-observed reference native0 are retained; dedicated complete reference stdout is NOT_RUN because it was not redirected. No old writing generator/compatibility capture class was imported or rerun. Unchanged normal100/200 engineering bounds remain apex distance1 m, apex height/far ordinate .002 m, near1/.25 m, with imperial conversions .9144/.0254; these two model fixtures confer no universal or field accuracy.

All750 production/configuration pins,5999 prior history pins, original test archive, six exact prephase doc prefixes and unrelated dirty diff are preserved. Original99/current102 matrices and Astra/Sol chronology remain historical. The protected near-zero106 PASS/HIGH packet7988184BA99CC796FCA8E28E5D02377DCDCB20DED3253A5CA548022243F5ACA4 and A08 HIGH closed packetA1C21A64B2FE71EA7259EE204B627F52B03273E4A55B9B5E3997C5D8FACD247E (original84 plus stable30) are immutable; earlier pending-review statements are chronological. A04 STOPPED3/inactive, A06 timing policies, runtime/allocation, empirical field accuracy, device lifecycle and final current-source reconciliation remain separate OPEN/NOT_RUN. Crucial device parity remains TODO after software; no emulator/ADB/ARTEMIS/install/reset/whole-file restore/cache deletion/shared process kill/unfiltered Gradle/commit ran. Fresh combined HIGH review must close this recovery evidence; no production apex repair or universal PASS is claimed.


Guard classification supplement: both guarded metric cohorts raise java.lang.IllegalStateException with exact message "Trajectory did not reach every requested distance within 12 seconds", after bore solving returns and the table's final all-target check fails, before any apex/result publication. They request default25/50/100/200/300 m plus their zero45.5/1.2 m. Frozen independent STRICT roots nevertheless converge: fast_low_bc angle .00028360751898060384 rad, zero time .05821851012051341 s, residual5.046920319813283e-13 m; slow_low_bc angle .004501751892081055 rad, zero time .024240169539343197 s, residual4.446922973085077e-19 m. The [guard classification](reference/b10-apex-recovery-guard-classification-v1.json) retains both NORMAL/STRICT data. Those references stop at zero and do not test the300 m whole-table request or12-second limit. This confirms table-horizon unavailability, not physical impossibility of zero. The appropriateness of that conservative rejection versus a separate B05/B10 support/zeroing lead remains UNVERIFIED for fresh HIGH classification, distinct from apex RED; no production fix is authorized. The exact fixture approval is a [parent-transcribed handoff](reference/b10-apex-recovery-high-handoff-v1.json), explicitly not a fabricated reviewer-authored artifact.


## B10 two-fixture horizon support classification, 2026-10-12

The frozen [horizon protocol](reference/b10-horizon-support-protocol-v1.json) extends the earlier zero-only independent references to the requested stations and 12-second window. Both METRIC fixtures use G1 BC .01, sight .1 inches, riser0, default preset/62 grains and no custom distances. Fast2000 m/s requests25/45.5/50/100/200/300 m; slow50 m/s requests1.2/25/50/100/200/300 m. The prior zero-only roots established zero solvability, not whole-table reachability or a whole-table apex oracle. The table extends its apex window to maxDist+denseStep+1 (303.5 m here), subject to12 seconds and last-step overshoot;303.5 m is not a requested station.

The [independent outcome](reference/b10-horizon-support-reference-outcome-v1.json) passes all four NORMAL/STRICT pairs: two nominal and two separately solved binary32-represented input cohorts. DOP853/Brent uses the pinned G1 table, rho1.225 kg/m3, sound340.29 m/s, gravity9.80665 m/s2 and BC-unit703.0695796391593 kg/m2, with frozen provenance, roots and convergence limits. All states remain finite with positive forward velocity and finite nonnegative drag; no convergence violations occur. STRICT nominal fast x(12)=269.41773435415496 m (30.58226564584504 m below300), represented269.41772903455524 m; both reach25/45.5/50/100/200, not300 m. STRICT nominal slow x(12)=103.57332356232234 m, represented103.57332187338842 m; both reach their represented zero/25/50/100, not200/300 m. All have terminal time12 s and wide separation from the frozen299 m classification boundary. Complete redirected native reference stdout/stderr, native exit0, environment, root trials and raw NORMAL/STRICT arrays are retained; no generator or tolerance was rewritten or rerun during documentation closure.

Fresh original full-path [application execution](reference/b10-horizon-support-boundary-access-v1-exit.json) is2/2 PASS, native0, no failures/errors/skips, XML timestamp2026-10-12T12:07:28.422Z. The previously frozen BallisticTrajectoryTableHorizonBoundaryTest source asserts exact java.lang.IllegalStateException and message "Trajectory did not reach every requested distance within 12 seconds" for each fixture. Bore solving returns; the final all-target check fails before result/apex publication. This is FIRST_COVERAGE/compatibility of existing guards, not RED-to-GREEN or a production repair. Initial access-denied native5/no fresh XML remains NOT_EXECUTED. Three actual incremental=false compiler doFirst records establish execution; selected diagnostics are separately preserved. Invocation-only conditional existing Koin compileSafety bypass leaves DI correctness NOT_RUN. Runner logs contain summaries/emitted excerpts, not complete Gradle stdout/stderr.

This closes only the two-fixture support lead as bounded independent nominal-model horizon nonreachability with represented-input corroboration, consistent with the observed application guards. It does not prove permanent physical impossibility, reproduce the Float terminal state or establish the causal Float guard boundary. Application terminal capture and optional use-case recovery are NOT_RUN. The apex-origin omission and rigorous all-accepted-input Double/RK4-to-Float transfer remain UNVERIFIED_SOURCE_LEAD; no successful wrong apex is demonstrated and production is unchanged. Original99/current102 matrices, near-zero106 PASS/HIGH packet7988184BA99CC796FCA8E28E5D02377DCDCB20DED3253A5CA548022243F5ACA4, A08 HIGH closed packetA1C21A64B2FE71EA7259EE204B627F52B03273E4A55B9B5E3997C5D8FACD247E (original84 plus stable30), and apex-recovery packetC0AE2DEC4D534ABFAE0650F2775CC3D1AC25A9FC561049FB6AF7DC3955E36EC7 remain immutable chronological history. Six old doc prefixes,750 production/config pins,215 existing test pins and6032 historical leaves are preserved; historical packet document pins resolve to exact byte archives, not rewritten packets.

Fresh combined HIGH closure review is pending. Wider all-case/current-source reconciliation, performance/timing/allocation, empirical field accuracy and device lifecycle remain unfinished/NOT_RUN. A04 STOPPED3/inactive and A06 timing policies remain separate. Crucial device near-zero/table/units/export and other repaired software parity remains TODO after software work. No emulator/ADB/device/ARTEMIS/install/reset/whole-file restore/cache deletion/shared process kill/unfiltered Gradle/commit ran. This is bounded science/evidence disposition, not universal accuracy or complete audit closure. Final gate outcomes/preservation and the immutable review packet will be separate new artifacts after archives are complete.


## W23 initial source audit and chronological HIGH handoffs, 2026-10-12

Fresh Sol 6.1 HIGH, under the explicit user model override, completed the initial W23 source audit; this is separate from the historical Astra audits. The current inventory is now 103: original 99 plus O05, W21, W22 and W23. Earlier counts, packets and pending-review statements remain chronological history. The parent-transcribed handoff records the source hashes and bounded dispositions; it is not a fabricated reviewer-authored artifact.

W23 maps qualitative mirage/foliage card selection to fixed Float average wind speeds {0.5, 1.8, 2.9, 4.5, 6.7} m/s. MirageWindGuideDialog invokes onSelectWindSpeedMps(card.representativeMps); SniperHudScreen emits UpdateWindSpeed(averageMps = it, gustMps = it * 1.4f). The fixed values are positive and finite and each emitted pair has gust >= average. Values fit the rounded mph/m/s card ranges; the highest 13+ mph card still selects fixed 6.7 m/s and supplies no universal upper bound. UpdateWindSpeed preserves direction. This is bounded source correctness PASS, not scientific calibration. No pinned primary cue-to-speed or 1.4 gust basis exists in this handoff; the calm versus line-of-sight description remains scientifically UNVERIFIED.

Dependencies are U16/W13/O02/B16. The five-card callback is O(1) by source; active-card update maps n range cards, and background solver scheduling is inherited. Runtime allocation, DI correctness, empirical accuracy and device behavior are NOT_RUN. Existing SniperViewModelTest, SniperAsyncPublicationTest and SniperBallisticsSolverTest are downstream coverage only; a focused W23 mapping test was not executed. The preserved windForCard policy uses each card average with shared global gust: an inactive average 7 m/s may later pair with 0.7 m/s gust. This remains W13/O02 POLICY_OPEN, not a confirmed W23 numerical defect; no production repair or interface change occurred.

The separate HIGH horizon closure at packet SHA02FFABE80451F55D5DE7F01ABAD02AF494912DDF6622278274542AB7817419D2 is bounded PASS for the two frozen fixtures only. Apex-origin omission and the all-input Double/RK4-to-Float transfer remain UNVERIFIED_SOURCE_LEAD. The HIGH current-table performance handoff at packet SHA4414D017F3AF89505862C0A2FC58844B2A49CD5BE197E3E348C9E5416EB485AE records 20 warmups and 21 samples: median 1.1133 ms, lower P90 1.3928 ms, range 1.0063..1.5576 ms, and 22496 allocated bytes in every calling-thread sample. It is current-only evidence and supports no causal near-zero before/after performance claim. Original packets are unchanged. Resource presentation/physical-bound review remains pending; no locale changed. Device parity remains TODO after software work.

Evidence: [parent-transcribed W23 HIGH handoff](reference/model-data-w23-v1/w23-parent-transcribed-high-handoff.json).


## Model/data corrected source-mapping handoff, 2026-10-12

The direct completed fresh HIGH read-only handoff approves exactly 42 corrected core/model and core/data source routes, with 42/42 frozen source-hash matches and no mapping-review exceptions or new case candidates. This approves source mapping only, not universal numerical or scientific correctness. The immutable transcribed handoff retains the reviewer IDs, anchors, roles and reasons. Routing schema translation records integration/delegate as caller, implementation composites as implementation, and nine explicit noncalculating exclusions as cosmetic (the existing schema transport category), with reviewer_role preserved. All mapped math retains proposed-review because the frozen generator lacks approved-mapping support; those files remain generator REVIEW pending a separate tooling-policy extension. The 42-row mapping approval is therefore distinct from full current-source reconciliation.

Inline model conversions remain independent implementations, not aliases. Both dormant W08 cumulative getters remain separate implementations; physical migration and serialization metadata remain included. The initially questioned session-unit lead is DISMISSED: unit-system documentation explicitly records normalized-yard sessions versus tagged raw profile values, and getTargetSessionsStream has no production restoration consumer. No new confirmed source defect is claimed. Preset provenance, official silhouette equivalence, precision-divisor calibration, hardware accuracy, below-1x optics and empirical temperature behavior remain scientifically UNVERIFIED. Existing historical U09/U19/W03/W06/W08/B13 evidence was read; no test was rerun or pin recertified. Runtime/allocation, DI, real migration recovery and hardware/device evidence remain NOT_RUN.

Only these 42 routes and the existing three W23 integration paths changed. The other 398 route records retain their exact prephase values. The original 98 exact resource exclusions remain pending separate presentation/physical-bound review. Generator/tooling tests/workflow and historical scan/generator archive are unchanged. The frozen generator's hardcoded sentence that W23 is outside the inventory is stale after registration; the validated inventory and inverse contain 103 cases. Correcting that presentation and approved-mapping semantics requires the separate fresh tooling phase.

Evidence: [exact corrected 42-row HIGH handoff](reference/model-data-w23-v1/model-data-high-handoff.json).


## Domain review registration recovery, 2026-10-12

The completed fresh Sol 6.1 HIGH domain review is registered from six saved transport chunks after the preceding writer stopped at an account limit before live registration. This MEDIUM recovery is transcription and registration, not a new audit or retrospective approval. The [whole-file attestation](reference/domain-registration-recovery-v1/parent-transcribed-whole-file-attestation.json) preserves all70 paths, case IDs,240 literal anchors, reasons and original reviewer roles.69 transmitted source hashes match; ResetActiveCalibrationUseCase has an invalid-length transmitted SHA despite unchanged source/cohort/old-baseline hashes. Its original payload remains exact and its route remains REVIEW for fresh HIGH verification; the [exception record](reference/domain-registration-recovery-v1/transport-exception.json) pins both values. Original HIGH scope was70 files/5850 lines with63 mathematical routes and7 nonmathematical exclusions. Delegate/dormant roles translate to caller/implementation, except the pure UnitConverterUtil typealias remains alias; original roles are retained. The other373 route records remain exact. MAPPED establishes whole-file source routing only, never scientific PASS.

Four independent cases B23-B26 receive their completed HIGH initial bounded source/unit-composition audit. The [exact initial audits](reference/domain-registration-recovery-v1/initial-case-audits.json) preserve branches, units, provenance limits, callers and separate dispositions: source composition PASS; science UNVERIFIED; runtime and focused numerical tests NOT_RUN; no new confirmed numerical defect or production fix authorized. Current inventory107 extends original99 through O05/W21/W22/W23 and these four cases; earlier99/102/103 counts and pending-review statements remain chronological history.

B23 uses fixed10mph (4.4704m/s) crosswind with nonnegative flight-time lag and angular mean times1.5 gust. B24 uses fixed3mph (1.34112m/s) perpendicular lead times flight time. B25 uses fixed.254m height, current integration-step vx/vy and zero fallback at angle<=.001rad; it does not interpolate station slope. B26 uses fixed10-inch circle,1MOA sigma, .01m sigma floor and centered Gaussian-style cumulative probability. These independent table policies cannot inherit sniper or WEZ accuracy.

Vector3D operators remain dormant B04, not a new case; group capacity/color/index is cosmetic O04 and not T19. W09 remains withdrawn empty-list compatibility. B03 dry zero/live moist density and independent B17/B22 remain distinct. B10 apex-origin/all-input transfer UNVERIFIED_SOURCE_LEAD, bounded near-zero106/two-fixture horizon evidence, B13 prior159 PASS with live powder/nodes handoff OPEN, BryanLitz5/2 FAIL, A04 STOPPED3 inactive and W11 IME STOPPED3 remain unchanged. Runtime/allocation, field accuracy, device lifecycle and DI under historical bypass remain separate NOT_RUN. No application/configuration/test/tooling source changed and no app test, emulator, ADB, ARTEMIS or commit ran. The inherited NUMERIC regex mojibake is deferred to a fresh tooling task; it supplies no coverage proof.

A fresh independent HIGH registration review is pending. Native documentation/OKF outcomes, exact input/archive hashes, preservation checks and review scan archive are pinned in the [recovery packet](reference/domain-registration-recovery-v1/review-packet.json). This packet precedes final live scan publication to avoid a self-hash cycle; the final current pair is validated separately. Earlier review packets and historical sentences are preserved byte-for-byte.

### B23 initial HIGH audit

Source sha256: 9a917c1993d4e00792775358bff004af42530224caa36df129019d3956aefa13.

Inputs units: Interpolated flight time seconds, requested station metres, clamped v0 m/s; fixed average crosswind4.4704m/s.

Formulas: lag=max(interpT-targetM/v0,0); driftM=4.4704*lag; angle=atan2(driftM,targetM) when targetM>.001 else0; MIL=1000*angle; MOA=60*degrees(angle); gust angular values=average angular values*1.5.

Bounds: Inherits finite positive requested station input, table clamped v0[50,2000] and successful 12-second trajectory. Angle branch>.001m; lag floor0. No user wind/direction/gust input..

Source correctness: PASS for bounded dimensional/source composition and exact branch identification; no new confirmed defect.

Expected vs actual: Source computes lag drift under fixed crosswind then angular correction and fixed1.5 angular gust. These are the observed expressions; no independent full trajectory/wind oracle executed. The1.5 angle multiplier is not identical to recalculating atan2 at1.5 wind speed, so it is explicitly a presentation estimate..

Science: UNVERIFIED: independent wind-field/lag and1.5 gust-angle provenance/validated support range absent.

Runtime: NOT_RUN: O(1) source cost per emitted table row, no measured branch latency/allocation.

Test status: NOT_RUN: no focused table wind numerical-reference assertion found in bounded test search; table snapshots/exporter fixture fields are preservation/presentation evidence only.


### B24 initial HIGH audit

Source sha256: 9a917c1993d4e00792775358bff004af42530224caa36df129019d3956aefa13.

Inputs units: Interpolated flight time seconds and requested station metres; fixed perpendicular walker speed1.34112m/s.

Formulas: leadM=1.34112*interpT; angle=atan2(leadM,targetM) if targetM>.001 else0; MIL=1000*angle; MOA=60*degrees(angle).

Bounds: Inherits successful finite table station crossing and12s horizon; no user heading/speed, no signed opposite crossing.

Source correctness: PASS for bounded dimensional/source composition and exact branch identification; no new confirmed defect.

Expected vs actual: A fixed positive perpendicular3mph-equivalent speed produces time-dependent displacement then exact atan2. Unlike sniper B18's configurable heading/sign and small-angle MIL function, this code is independent. No numerical lead oracle executed..

Science: UNVERIFIED: chosen walker-speed/geometry scope and field/reference accuracy absent; unit dimensional consistency is not calibration.

Runtime: NOT_RUN: O(1) source operations per emitted table row, no branch benchmark.

Test status: NOT_RUN: no focused table lead reference found in bounded test search; exporter authored lead fields do not test calculation.


### B25 initial HIGH audit

Source sha256: 9a917c1993d4e00792775358bff004af42530224caa36df129019d3956aefa13.

Inputs units: Current integration-step vy/vx m/s and fixed target height0.254m, resulting distance metres/yards.

Formulas: fall=atan2(abs(vy),abs(vx)); dangerM=max(.254/tan(fall),0) when fall>.001rad else0; yard conversion via centralized converter.

Bounds: Angle threshold>.001rad; angle from absolute current-step component values, not interpolated requested-station velocity. Current table loop/zero guards bound successful trajectories, not empirical danger-space support..

Source correctness: PASS for bounded units/nonnegative branch/source identification; numerical row approximation and threshold policy UNVERIFIED.

Expected vs actual: Observed fixed-height tangent quotient and0 small-angle fallback. Source uses the loop's endpoint vx/vy when any requested rows cross in that step; time/speed are separately interpolated. No independent station-slope oracle or step-error tolerance executed, so no confirmed interpolation defect is claimed..

Science: UNVERIFIED: fixed height, small-angle zero fallback and danger-space physical interpretation lack pinned accepted reference.

Runtime: NOT_RUN: O(1) per emitted row plus unit conversion, no timing/allocation evidence.

Test status: NOT_RUN: no focused table danger-space reference found; sniper/WEZ danger-space tests concern distinct algorithms.


### B26 initial HIGH audit

Source sha256: 9a917c1993d4e00792775358bff004af42530224caa36df129019d3956aefa13.

Inputs units: Requested station metres; fixed radius0.127m; angular sigma1MOA converted to radians; percent output.

Formulas: sigmaM=max((1/60)*(pi/180)*targetM,.01m); percent=clamp(100*(1-exp(-.5*.127^2/sigmaM^2)),0,100).

Bounds: sigma floor.01m;0..100 percent clamp; independent fixed centered isotropic model, no target shape/uncertainty/user precision fields. Inherits successfully reached table stations..

Source correctness: PASS for bounded dimensional/source expression identification; distribution/roundoff accuracy UNVERIFIED.

Expected vs actual: Observed centered circular Gaussian/Rayleigh-style cumulative expression uses fixed10-inch diameter and1-MOA sigma interpretation. This is independently implemented from WEZ W03-W09 and cannot inherit their test/reference PASS. No literal probability oracle or finiteFloat cancellation study executed..

Science: UNVERIFIED: empirical dispersion model, meaning of1MOA standard shooter dispersion and range support/probability calibration lack pinned provenance.

Runtime: NOT_RUN: O(1) per row, exponential intrinsic; no branch allocation/latency measurement.

Test status: NOT_RUN: no focused table hit-probability reference found; exporter authored percent fields and legacy WEZ/Bryan Litz assertions do not validate this algorithm.



## Fresh HIGH reset mapping registration, 2026-10-12

The fresh independent HIGH domain-registration review passed the prior [recovery packet](reference/domain-registration-recovery-v1/review-packet.json), SHA B8D26C37B7918136DE37589D6DD78CCBCF735496F5B0E111599F37E59BE0A6EE. A separate fresh HIGH entire-file review then approved ResetActiveCalibrationUseCase as U05 caller, with exact source SHA cc7d9e405563208e3e24b67ad1f063d7cfab6d0b11695fb5a97c0dd63695b392 checked at start/end. The 285-byte,11-LF-line wrapper delegates unconditionally to repository.resetCalibration(); it contains no arithmetic, conversion, branch or catch. Repository reset and both ViewModel callers were reviewed; tagged model defaults and dependent getters belong to U05. The [exact row and bounded handoff](reference/reset-mapping-record-v1/parent-transcribed-fresh-high-attestation.json) are MEDIUM writer transcription of the parent-relayed HIGH record, not a reviewer-authored artifact; reviewer_role caller is retained.

Only this route changes to reviewed-mapping with a pinned whole-file proof. The other442 route records remain exact. Current source443/inventory107 yields96 MAPPED,243 REVIEW,104 EXCLUDED; this is source routing approval, never scientific PASS. Original invalid-length transport chunks and prior pending statements remain unchanged chronological history. B23-B26 bounded source/unit composition PASS, science UNVERIFIED and focused tests/runtime NOT_RUN remain separate. Wider physical/resource, empirical, performance and device limits remain unchanged. No application, configuration, test or tooling code changed; app tests, emulator, ADB, ARTEMIS and commits were NOT_RUN.

The [new review packet](reference/reset-mapping-record-v1/review-packet.json) pins preappend document/routing/current-pair archives, native documentation/OKF outcomes and exact preservation evidence. Its review scan archive precedes final live publication to avoid a self-hash cycle; final current-pair freshness is checked separately after every artifact name exists.


## Target/table reviewed routing evidence and T19 provenance, 2026-10-13

The [recorder-authored proof](reference/target-table-record-v1/parent-transcribed-whole-file-attestation.json) registers completed fresh HIGH whole-file source routing for53 files/9531 lines,41 mathematical routes and12 explicit nonmathematical exclusions. Direct raw transport parts and pinned frozen-cohort provenance are retained beside the expanded canonical rows. All53 exact64-hex hashes and309 literal anchors pass recorder mechanical current/frozen registration checks; this does not repeat the HIGH source audit or establish numerical/scientific accuracy. The [exact count correction](reference/target-table-record-v1/transport-completion.json) is245 frozen occurrences minus1 duplicate plus65 additions=309, superseding the imprecise247+62 narrative without changing reviewed decisions. Other390 routes and historical evidence remain exact.

The [full T19 initial audit](reference/target-table-record-v1/t19-initial-high-audit.json) supplies authoritative source evidence for hidden/count/floor/strict-ratio branches, inch/cm display and caller boundaries. Supported finite nonnegative representable composition is SOURCE_BOUNDED_PASS; the scientific basis for minimum3, ratio1.6, .01-inch floor and suggested causes is UNVERIFIED. Existing NIST inch/cm evidence calibrates unit conversion, not diagnostic classification. Source analytical examples were not executed tests. Invalid inputs are POLICY_OPEN; focused tests, runtime/allocation, empirical cause inference and device behavior are NOT_RUN. T10 owns upstream dimensions; no new independent reference or tolerance was fabricated.

The [two OPEN lead records](reference/target-table-record-v1/open-source-leads.json) retain initiators, suspension points, superseding actions, affected state, absent guards, test gaps and required bounded reproductions for delayed gallery/cache and crop publication. Neither is a confirmed runtime defect. Resource coaching text and physical-bound presentation remain a separate review handoff; no locale or test source changed. Current108-case registration does not close whole-audit science, B10 all-input transfer, B13 live context, performance or device parity. The [packet](reference/target-table-record-v1/review-packet.json) separates native documentation outcomes and archived review scan from the final live pair; no application test or benchmark was rerun.


## Favorites/settings registration evidence, 2026-10-13

The [recorder-authored proof](reference/favorites-settings-record-v1/parent-transcribed-whole-file-attestation.json) joins immutable direct HIGH transport to frozen cohort SHA E4D6EDD0138DDCA10C78FE23EF95223F6E6395EC9DE1E7CBD160AA09CE9712E2. Mechanical expansion retains36 exact rows,249 anchors (215+34),22 mappings/14 exclusions and12 existing IDs. [Mechanical checks](reference/favorites-settings-record-v1/registration-mechanical-validation.json) establish current hash/literal/schema equality, not a new audit/science result. [Preappend input archives](reference/favorites-settings-record-v1/preappend-input-pins.json) resolve predecessor scan input pins before live append; historical packets/scans remain immutable and their formerly live document freshness expires where append changes bytes.

[Exact leads and regression shapes](reference/favorites-settings-record-v1/open-source-leads.json) preserve source-confirmed restored Sg operand mismatch separately from runtime-unverified init/save interleavings. No regression, numerical benchmark, app test, runtime/DI/UI/device or empirical evidence was executed. [Baseline](reference/favorites-settings-record-v1/baseline.json), [preservation](reference/favorites-settings-record-v1/preservation.json) and [review packet](reference/favorites-settings-record-v1/review-packet.json) pin raw Git/doc/source history and native documentation gates. Archived review scan and final live pair are separate; arbitrary post-check concurrent edits remain outside optimistic one-writer freshness guarantees.


## Sniper registration evidence, 2026-10-13

The [exact recorder proof](reference/sniper-source-record-v1/parent-transcribed-whole-file-attestation.json) pins all eight raw HIGH transport parts and expands37 rows/9073 lines,32 mappings(22 implementation/10 caller),5 exclusions,196 literal anchors(175+21) and45 IDs(44 existing+W24) from the frozen cohort. Original roles/reasons/decision/full-file flags and explicit added anchors are retained; no decision is inferred from proposals. [Mechanical validation](reference/sniper-source-record-v1/registration-mechanical-validation.json) checks current hashes/literals/counts; it is separate from the retained failed historical accounting and authorized two-field correction/single final PASS chronology. [W24 full initial audit](reference/sniper-source-record-v1/w24-initial-high-audit.json) precedes inventory109/route registration and claims bounded source tick semantics only, not elapsed-time accuracy. U24 is untouched.

[Three lossless leads](reference/sniper-source-record-v1/open-source-leads.json) preserve gust-label source inconsistency, NaN source/API-confirmed reachable roundToInt exception and portrait stage/card-ID presentation mismatch, exact parameter paths and focused pending regressions. Runtime reproduction,app tests,benchmarks,device/UI/DI and measurements remain NOT_RUN. All historical numerical/scientific/hardware limitations, REDs, STOPPED attempts and later bounded repairs remain pinned independently. No repair or source-only executed RED is asserted.

[Preappend input archives](reference/sniper-source-record-v1/preappend-input-pins.json) resolve all prior current-scan input hashes, while old packets remain byte-immutable even where their live freshness expires. [Baseline](reference/sniper-source-record-v1/baseline.json), [preservation](reference/sniper-source-record-v1/preservation.json), [gate outcomes](reference/sniper-source-record-v1/gate-outcomes.json) and [review packet](reference/sniper-source-record-v1/review-packet.json) distinguish raw protected Git/source/history bytes, chronological document prefixes and native docs/OKF checks from scientific/runtime evidence. Archived review pair and final live publication are separate; all filenames exist before final publication/check under coordinated one-writer ownership. Arbitrary concurrent mutation after optimistic checks is unsupported.


## Timer and scoring registration evidence, 2026-10-13

The [exact proof](reference/timer-scoring-source-record-v1/parent-transcribed-whole-file-attestation.json) pins16 lossless direct completed-HIGH literal parts, all40 explicit frozen bases/overrides and FINAL row3,row6/A06 corrections. [Mechanical validation](reference/timer-scoring-source-record-v1/registration-mechanical-validation.json) independently checks40 hashes/6746 lines/244 literal anchors,37 mappings(18 implementation/19 caller),3 exclusions and13 existing IDs. Inventory109 remains; no new case/U24 registration. [Full13 case statuses](reference/timer-scoring-source-record-v1/case-initial-reviews.json) preserve independent algebra/science/performance/history boundaries.

[Five exact leads](reference/timer-scoring-source-record-v1/open-source-leads.json) retain reachable H01 share Int thresholds/signs and a meaningful actual-share independent-Long proposed regression, A06 NOT_DEFECT_MODULAR_SUBTRACTION withdrawal, OPEN draft ownership/order, H04 APP-16 re-entry and A04 KNOWN_FAIL/STOPPED3. No executed RED/regression or repair is claimed. Original Windows206 validation failure was before process creation; short metadata checks then PASS. Transport lost-store/conversation recovery, frozen metadata truncation and bounded recovery remain disclosed in the full final accounting. Old named PASS/tests are historical, not recertified.

[Baseline](reference/timer-scoring-source-record-v1/baseline.json) and [preappend input archives](reference/timer-scoring-source-record-v1/preappend-input-pins.json) pin inherited dirty state and all prior coherent scan input bytes, including old proof packets. [Preservation](reference/timer-scoring-source-record-v1/preservation.json), [native gates](reference/timer-scoring-source-record-v1/gate-outcomes.json) and [recording packet](reference/timer-scoring-source-record-v1/review-packet.json) separate exact untouched source/test/config/tool/history/Git state and403 routes from chronological appends and new current outputs. Archived scan pair is independently pinned; all leaves precede final live publication/check. Optimistic one-writer checks do not protect against arbitrary concurrent mutation. All runtime/app tests/device/UI/DI/hardware/science/performance measurements NOT_RUN.


## Shared registration and U24 evidence, 2026-10-13

[Exact proof](reference/shared-source-record-v1/parent-transcribed-whole-file-attestation.json) pins fourteen lossless DIRECT messages, exact frozen bases and reviewed values. [Mechanical validation](reference/shared-source-record-v1/registration-mechanical-validation.json) checks 67 hashes/11,334 lines, 23 mappings (10 implementation/13 caller), 44 exclusions and 287 literal entries/278 distinct per file. Nine inherited duplicates retained; 14 additions and no removals/replacements. Other 376 routes exact. [Full U24 initial HIGH audit](reference/shared-source-record-v1/u24-initial-high-audit.json) was saved before inventory 109->110/route registration; it retains formulas, unit-tag loss, four callers, confirmed preset failures, bounds/API narrowing, primary evidence, science/performance limits and missing focused tests. Former educational exclusion remains historical, chronologically superseded.

[Two complete existing leads](reference/shared-source-record-v1/open-source-leads.json) retain W15 label cache source O(u) growth and U23 remembered prop/validator generic API behavior; runtime impact/live changed validation unverified, no new case or repair. All earlier numerical/hardware/science/STOPPED/repair histories remain independent. [Preappend pins](reference/shared-source-record-v1/preappend-input-pins.json) archive all nineteen coherent predecessor inputs, including immutable packets. [Baseline](reference/shared-source-record-v1/baseline.json), [preservation](reference/shared-source-record-v1/preservation.json), [attempt chronology](reference/shared-source-record-v1/execution-attempts.json), [gate outcomes](reference/shared-source-record-v1/gate-outcomes.json) and [review packet](reference/shared-source-record-v1/review-packet.json) distinguish exact Git/source/history/prefix protection and native documentation/scan checks from app/scientific evidence. All runtime/app tests/device/UI/DI/measurements NOT_RUN. Archived pair/final live publication are separate; no self-hash cycle or arbitrary concurrent-editor protection claimed.


## Resource registration evidence, 2026-10-13

The [independent explicit physical resource table](reference/resource-source-record-v1/physical-resource-review-table.json) records the completed initial HIGH resource audit: 98 unchanged paths, 75 strings (74 S plus Serbian S99), 13 individually justified other text files and 10 individually viewed binary launcher icons. [Twelve lossless DIRECT parts and mechanical expansion](reference/resource-source-record-v1/registration-mechanical-validation.json) preserve exact classifications; [historical start provenance](reference/resource-source-record-v1/audit-start-provenance.json) recovers the exact raw start manifest SHA3ee1a027a888938f1960373393ca18cd7da31f316d6ff5ac922a3482e168ebd9 from an immutable predecessor snapshot. Frozen manifest-order resource digest509101ae065a95f1dc0df9438002bda2f80a743026b2d050994ab8b85aa9dbe8 and [81 caller pins](reference/resource-source-record-v1/caller-source-pins.json) digest a32d424f478f80880c07caaaba3c0bab355b379955a6fa0bc9936f1373eb28f4 match independently. No classifications inferred from extensions or old proposals.

All 75 strings are U19 AUDITED_OPEN, science and translation semantics UNVERIFIED. All 57,000 XML elements (760 per file), values/attributes and structural token multisets were reviewed; structural parity does not prove wording or physical correctness. [99 explicit Serbian sentinel keys](reference/resource-source-record-v1/serbian-sentinel-findings.json) retain raw base/Serbian values and exact direct caller rows. SOURCE_FAIL_SENTINELS99 replaces meaningful words/units with КСИЗ00 while preserving arguments; not all99 keys are claimed reachable. Generic string arguments, integer counts/distances and real values retain caller-dependent dimensions; literal percent in 50% RH is not a format argument, and %% is literal percent.

[Confirmed findings and qualified leads](reference/resource-source-record-v1/wording-findings-and-audit-limits.json) preserve reachable unsupported `Controlled by MV-Temp Table` badge under U19/B13 (live solver has no table consumer), quarter-MOA .25 inch wording versus about .261799 inch at100yd under U02/T07, and the unsupported sub-mm calibration accuracy promise. These remain pending repair; U24 executable callback findings remain separate. Slovak125g/220g/40g labels are a DORMANT_SOURCE_LABEL_LEAD: deprecated nameRes has no demonstrated production consumer, live technical displayName differs; no live mass-conversion defect inferred. Validator captions and solver-specific clamps remain distinct. Timer/HF/WEZ references transfer no model/rules/physical PASS.

The 13 text exclusions have explicit bounded nonmath reasons/anchors and integration/cosmetic reviewer roles. Each of10 binary rows retains exact raw hash, individually viewed72/48/96/144/192 pixel dimensions, manifest23/25 caller pin and verified cosmetic-only use. Existing binary_cosmetic_review records these exclusions; no extension-wide exclusion, tool or schema change. Formula screening and physical presentation remain separate: generator text resource REVIEW stays truthful; this table records completed bounded presentation review without automatic physical PASS.

Inventory110 is unchanged, zero new cases; all345 code routes and application/configuration/tests/tools/old packet bytes remain exact. [Baseline](reference/resource-source-record-v1/baseline.json), [20 predecessor input pins](reference/resource-source-record-v1/preappend-input-pins.json), [preservation](reference/resource-source-record-v1/preservation.json), [native gate outcomes](reference/resource-source-record-v1/gate-outcomes.json), [attempt accounting](reference/resource-source-record-v1/execution-attempts.json) and [review packet](reference/resource-source-record-v1/review-packet.json) retain dirty status/HEAD/index/stage/staged state and document prefixes. Archived coherent scan and final live publication are separate; every linked filename precedes gates and final publication. Sole-writer optimistic checks do not protect arbitrary concurrent edits. Fresh independent HIGH registration review remains pending. Source repairs, native app/helper tests, benchmarks, allocation/performance/runtime/device/UI/DI/hardware are NOT_RUN; crucial hardware TODO_AFTER_SOFTWARE. Science/translation accuracy and remaining physical obligations stay OPEN.


## Source-scan numeric signature hygiene (2026-10-13)

A bounded regression-first tooling correction replaces only the whitespace-delimited operator class's mojibake glyphs with escaped U+2212. ASCII +, -, *, / and % retain their screening behavior. U+2212 screens physical presentation in comments, quoted strings and XML; it does not claim Kotlin operator syntax. Every other regex alternative, CLI/schema, exact-path proof policy, source routing and scientific qualifications remain unchanged. Regex screening does not establish universal calculation coverage.

Seven named fixture regressions were frozen before execution. [Predeclared oracles](reference/source-scan-numeric-hygiene-v1/predeclared-oracles.json) expected precisely six baseline assertion failures: three missed U+2212 examples and three isolated mojibake false positives. Native [RED](reference/source-scan-numeric-hygiene-v1/red.utf8.log) exited 1 (41 tests, six expected failures); all ASCII/control/math/coerce/proof/disposition tests passed. After the minimal patch, unchanged tests produced native [GREEN](reference/source-scan-numeric-hygiene-v1/green.utf8.log) exit 0 (41 tests). The exact approved whole-file proof reconciles identically with both signature flags. Unclassified paths remain REVIEW; physical resource exclusion remains executable-formula screening only with independent data/presentation REVIEW.

The inherited dirty worktree, existing user edits, source/config/tests, inventory 110 IDs, historical 3550f351 scan/generator and predecessor packets are preserved against the fresh [baseline](reference/source-scan-numeric-hygiene-v1/baseline.json). Prior tool/test bytes and current pair are archived. Tool/evidence changes expire the old live pair's full-status freshness; this task does not publish a replacement before independent review and ownership handoff. Publication still uses coordinated one-writer optimistic checks, not atomic compare-and-swap. No application/Gradle tests, device/ADB, ARTEMIS, installs, commit or reset ran.


## Final nondevice integration checkpoint, 2026-10-19

The [v2 integration record](reference/final-case-matrix-v2/report.md) and
[case matrix](final-case-matrix.md) supersede older current-status paragraphs
only within their stated scope. Discovery is dynamic: 452 production paths and
113 refreshed or new routes (38 Kotlin, 75 XML), including six newly classified
production paths. All inventory IDs retain exact inverse routes; mapping joins
path, current hash, IDs, anchors, reason and pinned whole-file proof. Source
mapping establishes no scientific accuracy. The archived v1 heading-based XML
assignments are historical; v2 uses explicit packet applicability assignments.

Completed bounded software work includes cancellation162 PASS; elapsed HUD
countdown56 PASS; qualified partial-save/retry45 unique passing cases across
versions (52 successful executions); H04 fresh-owner2 PASS; and educational
copy194 PASS across five named runs. Partial-save protection remains246 PASS
and2 raw FAIL across248 cases, full_green=false. The withdrawn before-Init
constructor oracle and the OPEN inability to revoke an already-started image
delete API call are distinct. Accepted sequential partial writes/retry do not
provide rollback, global ownership or durable recovery. Historical raw exits,
invalid attempts, failures and original source versions remain preserved.

W20 retains three STOPPED3 inverse-preparation script attempts separately from
the actual six-test GREEN withdrawal. Its current disposition is QUALIFIED_OPEN;
38 denotes source artifacts, not38 tests, and additional protection remains
UNVERIFIED. A04/W11 STOPPED3 and A06/U24 withdrawn branches remain protected.
The twelve historically tracked performance dependencies show changed sources
for table, sniper and WEZ groups: their current performance is NOT_RUN and case
measurements remain HISTORICAL. The three unchanged groups retain at most
QUALIFIED applicability with original desktop caveats; no old measurement is
repinned to new solver source.

Native-language fluency, physical marker calibration, RTL/device rendering,
Android lifecycle and empirical science remain separately qualified or physical
DEFERRED; no native Gradle/device/scientific/performance rerun occurred here.
The old4362 publication-index raw identity remains UNRESOLVED. Exact590-file
partial-save archival reconstruction and all249 old matrix-input identities
remain historical authority, without generic aliases or exemptions.

Final source-pair publication is a parent-owned handoff after HIGH review and
every repository write. Freshness at any later time is defined by the actual
`--check-current` result and manifest, rather than a timeless publication claim.
This checkpoint does not publish the pair.
