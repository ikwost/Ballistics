---
type: Feature Contract
title: Ballistic trajectory table
description: Describes the shipped G1-scaled trajectory table and its unit boundaries.
tags: [ballistics, trajectory, units]
sources:
  - resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/util/BallisticTrajectoryMath.kt
  - resource: ../../feature/ballistics/impl/src/main/java/com/eli/ballisticspec/ui/ballistics/BallisticTableViewModel.kt
  - resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/util/VectorBallisticsEngine.kt
status: stable
---

# Ballistic trajectory table

## Independent energy preference checkpoint, 2026-10-21

[Energy readouts](../reports/energy-unit-preferences.md) now follow the independent
joule/foot-pound preference in the grid and PNG export. Local table unit overrides
remain independent; energy-only settings updates preserve physical parameters,
results and calculation counts. CSV ENERGY_J and its exact byte fixture remain.
Historical nearest-integer table rounding remains. All 78 selected host cases,
assembly and HIGH source/evidence review pass; device sharing remains unverified.

## Existing numerical and editing boundaries

The [numeric editor recovery](../reports/numeric-editor-recovery.md) keeps the parameter
card at one composition callsite across successful and failed calculations.
Advanced expansion, focus and raw input survive those controlled publications;
the shared field also retains pending text when canonical props are unchanged.
Valid 2800 fps yields approximately 853.44 m/s canonically, displayed as 853 by
the existing whole-number formatter. Conversion formulas and validation limits
are unchanged. Host regression7 plus compatibility12/9/34 pass; the new APK still
requires matched device/IME retesting of the reported input/toggle sequence.

The table computes optical offset, drop, velocity, and flight time with `Float`
state and Euler-style trajectory integration with Mach-dependent G1 drag-table
lookup from `VectorBallisticsEngine`. Bore zeroing delegates to that engine's
Double/RK4 search. It is
distinct from [Sniper Mode's solver](sniper-mode.md). The
[trajectory decision](../architecture/ADR-006-ballistics-engine.md) records the
model tradeoff.

Inputs are normalized according to declared units: m/s enters directly, while
fps is converted through `UnitConverterUtil`. Domain and saved-profile boundaries
still contain named non-SI units. Local table distance/unit overrides do not write
global [settings](settings-prefs.md). Numeric validation and fallback behavior
come from the actual use cases and input components, not a documentation schema.

Zero search now has bounded finite-progress, bracket and residual guards; unsupported
zero requests fail. Requested distances not visited within the supported integration
window fail instead of receiving terminal state. The domain use case maps ordinary
failure to the existing CalculationFailed result and propagates cancellation. These
are prior bounded repairs recorded in the [2026-10-02 checkpoint](../audits/math/report.md#repair-checkpoint-2026-10-02-supersedes-the-active-work-paragraph-above),
not newly measured behavior in the formatting batch. The main trajectory loop has not migrated to RK4/Double and does not expose G7
selection. Universal accuracy claims are not established. APP-06 in the
[requirements register](../architecture/implementation-status.md) requires
benchmark provenance, input units, and tolerances before numerical claims.

## CSV and hold formatting boundaries

The [U19 repair](../audits/math/report.md#u19-live-csv-and-hold-quantum-formatting-checkpoint-2026-10-07---bounded-pass) makes live CSV headers identify the actual stored fields. Distance is labelled metres/yards from the result calculation's params, with round-trip Float text; other fields keep their existing MOA, quarter-MOA click, inches, FPS, seconds, joules, percent and yards sources/formats. Selected column enum order, CRLF, UTF-8 and Locale.US decimals remain. A newer selected unit cannot relabel an older result snapshot. The compatibility two-argument CSV encoder retains unit-unknown headers and integer-rounded distance. Exporter desktop tests pass 7/7; this does not test platform share-sheet behavior or validate predictions.

The dormant `BallisticFormatter` retains public signatures and Float rounding/sign conventions, derives ROUNDED display precision from a valid used step, rejects unsupported numeric values and keeps PRECISE two-decimal formatting with unused step ignored. Tests pass 11/11; it has no production callers and supplies no hardware or sub-ULP precision guarantee. Bounded source/math/test review passed independently; public models, resources and storage are unchanged.

## Chart inspection lifecycle

The [W15 repair](../audits/math/report.md#w15-stage-overlay-withdrawal-and-chart-result-epoch-checkpoint-2026-10-07---bounded-pass) binds current/retained inspection and haptic-distance memory, both pointer-input handlers and the exiting tooltip subtree to the result epoch. A changed result, including unit-only replacement, clears old inspection and cancels an old held gesture; changing MIL/MOA selection for the same result retains inspection. Closest-point/plot arithmetic and public signatures are unchanged. Corrected desktop5/4 RED ->5/5 GREEN proves replacement composition after32 ms rather than waiting out fade. Structural result equality may traverse data; runtime/allocation and Android interaction behavior were not measured.

## Latest calculations and distance command identity

The [O01 repair](../audits/math/report.md#o01-latest-attempt-and-exact-distance-identity-checkpoint-2026-10-07---bounded-pass) publishes the latest emitted effective-parameter attempt, preserving attempted params for ordinary failure and later recovery. A newer attempt cancels the old transform; noncooperative work can hold cancel-and-join until completion. No immediate CPU interruption or measured latency claim follows; existing Default calculation dispatch remains.

Custom removal follows exact boxed Float identity consistent with distinct distances, preserving100 versus100.02 and allowing represented NaN/signed-zero Error rows to be removed. CURRENT displayed result/error units must match coordinator units; Loading removal is ignored. An old metric raw100 command cannot delete a converted imperial station before display catches up; a normal action then uses the actual row Float100.00001. Float-only actions still do not identify arbitrary obsolete callbacks in matching units. Exact custom membership no longer labels nearby default rows as custom; zero tolerance and numeric integration remain unchanged. Desktop34/34 ViewModel,7/7 Math and the existing screen/reference gates pass; device evidence remains separate; B11 represented mass/energy publication is now guarded as described below.

## Energy representability boundary

The [B11 repair](../audits/math/report.md#b11-energy-representability-checkpoint-2026-10-08---bounded-pass) retains the existing raw-grain > 1 / preset fallback and exact Float energy expression, adding finite positive effective mass and finite nonnegative row energy guards. Unrepresentable +Infinity/large finite values fail through the existing CalculationFailed use-case result; corrected valid requests recover. NaN, negative and <=1 fallback behavior remains compatible; no blanket raw-grain rejection or mass cap is introduced. Actual boundary 10 / 10 and scoped reference/use-case tests pass. These guards prevent unsupported numeric publication; they do not certify physical ammunition or trajectory accuracy. Raw performance is observational, with no causal latency/device claim.


## B10 near-zero interpolation checkpoint, 2026-10-12

The bounded near-zero endpoint subset is repaired after the preceding fresh HIGH mechanical/source/science/docs PASS. The immutable [mechanical packet](../audits/math/reference/b10-nearzero-review-packet-v1.json) remains historical; its pinned endpoint source is the archived snapshot, while the current math source intentionally advances. The [execution freeze](../audits/math/reference/b10-nearzero-execution-freeze-v2.json) records the three test sources and unchanged reference inputs/bounds before any app output. The independent NORMAL/STRICT DOP853 + Brent reference already passed four integrations with one near/apex/far event each and no convergence violations. Neither those generators nor old point-mass oracles were rewritten or rerun.

Fresh named seam RED is 14 tests / 8 genuine first-assertion failures / 6 controls, exit 1; the analytical 10.8 m crossing previously returned 12 m. The initial sandbox access-denied exit 5 has no fresh XML and is not numerical RED. Unchanged seam GREEN is 14/14; frozen strict physical 100/200 m and imperial equivalents are 4/4. Four full-trajectory snapshots preserve every result/parameter/row/dense field and exact Float bits except nearZeroDistance, through a separately frozen capture fixture (baseline 1 PASS, GREEN 1 PASS). Grouped assertions after an initial failed assertion, including remaining nonfinite inputs, are GREEN-only evidence.

Only the internal primitive helper changes: all five inputs must be finite; previous y is negative, current y nonnegative, and x advances. Double affine interpolation precedes one Float conversion; the represented crossing must remain finite and satisfy the old strict >0.5 m and <farZeroMeters-1 m exclusions. Both eligibility decisions use the crossing rather than the endpoint. Finite intermediate overflow cases pass. The existing null-only caller guard, public interfaces/model/schema, stored units, Locale.US, bore solve, Float semi-implicit main integration (dt .00025 s), Double RK4 zero integration (max step .001 s, .0005 m residual, 1e-7 rad width), drag/constants, and apex update remain byte-identical outside this helper. No per-step arrays or collections are introduced by source.

Named domain compatibility is 7 Math + 2 prior Reference + 1 Unreachable + 10 Energy + 5 Calculate use case + 12 BallisticMath = 37 PASS. Downstream is 34 ViewModel + 7 Exporter + 9 Robolectric Compose Screen = 50 PASS. Together the twelve final named classes are 106 PASS with twelve native exits 0 and no errors/skips; baseline capture is separately counted. There are 60 actual incremental=false compiler doFirst records across the test invocations; selected records alone are not execution. Native downstream calls use the reviewed invocation-only conditional Koin compileSafety bypass: DI correctness is NOT_RUN. Runner logs retain emitted summaries/failure excerpts, not complete Gradle stdout/stderr; fresh XML is archived before subsequent class execution.

The frozen engineering bounds are near100 <=1 m / near200 <=.25 m, apex distance <=1 m, apex height and far ordinate <=.002 m, with exact requested tagged-Float far metadata; imperial distances/bounds divide by .9144 and heights by .0254. Passing these two model fixtures does not establish universal or empirical field accuracy. Runtime timing/allocation, hardware/device lifecycle and current-source final reconciliation are NOT_RUN. Crucial device near-zero/table/units/export parity remains TODO after software work; no emulator/ADB/device/ARTEMIS ran. Apex-origin omission remains a separate OPEN B10 subset; A08 and the wider queue remain unfinished. Original 99/current 102 case matrices and historical findings are preserved. Earlier Astra history and the user's later Sol 6.1 HIGH-review/MEDIUM-implementation policy remain chronological history; no retrospective approval is claimed.

This append closes only the confirmed endpoint/interpolation subset. Fresh combined HIGH review is pending; documentation/OKF native exits and preservation proofs are separately pinned in the [execution outcomes](../audits/math/reference/b10-nearzero-execution-results-v2.json), followed by the immutable combined packet `b10-nearzero-execution-review-packet-v2.json`.


## B10 apex-origin evidence recovery, 2026-10-12

The literal table initializer omission remains an **UNVERIFIED_SOURCE_LEAD**: maxDevMeters starts at -999f and the first recorded origin is not a maximum candidate. No reachable successful wrong apex output has been demonstrated, so production is unchanged. Supported table clamps remain velocity 50..2000 m/s, G1 BC .01..1.5 and sight .1..10 inches; bore zero supports .001..3000 m with .0005 m residual. Sniper's separate solver already seeds its signed maximum from the represented origin. Continuous ascent reasoning does not establish a rigorous transfer through Double/RK4 bore search, Float theta and the Float semi-implicit table loop for every accepted successful input. That all-input transfer bound is NOT_RUN; this disposition does not assert universal unreachability or accuracy.

The fresh HIGH exact-candidate fixture review passed before this MEDIUM test/doc-only recovery. The [correction manifest](../audits/math/reference/b10-apex-recovery-correction-manifest-v1.json), approved diff and execution freeze were created before new application outputs. Exact candidate SHA54A27655D0A1B61432080962D9CA0C2F144B0F1ECB594BC347BC7C465ED8D299 explicitly selects METRIC and separates controls into16 methods. Original SHA C9DADDE3CE1754900B36F1514BBF9681E42A3E008FC890B535E82CD14402A984 and original11 tests /2 fixture-control failures /9 PASS remain archived; source-default IMPERIAL prevented the original labelled metre cohort from establishing metric coverage. This corrects source-derived fixture assumptions only: no numerical oracle or tolerance changed. Low finite raw/clamped extremes compare the same fixed exception class/message and literal supported-bracket guard; .001 m passes the table minimum then hits the bore bracket guard. High finite extremes and raw zero sight retain successful exact equality controls.

Fresh [execution results](../audits/math/reference/b10-apex-recovery-execution-results-v1.json) are16/16 apex fixture plus unchanged4/4 strict physical reference, two executed named-class native exits0, no errors/skips. This is **FIRST_CORRECTED_COVERAGE**, not a retrospective RED-to-GREEN numerical repair. Metric normal100/200, slow_high_bc, fast_high_bc and high_sight succeeded with signed apex at least the represented origin; fast_low_bc and slow_low_bc hit the existing trajectory reachability guard. Both imperial normal equivalents succeeded. Separate short/high-sight/low-long/custom request guards and six nonfinite rejections passed. No signed-apex failure was reproduced in these finite successful cohorts (**NO_REPRODUCTION**); guard outcomes are not apex-defect evidence. The initial native5 sandbox access denial has no fresh XML and is NOT_EXECUTED. Archived fresh XML precedes subsequent class execution; selected incremental=false compiler diagnostics and actual doFirst execution records remain distinct. Conditional invocation-only existing Koin compileSafety bypass leaves DI correctness NOT_RUN; runner summaries/excerpts are not complete Gradle stdout/stderr.

The previously frozen independent seven NORMAL/STRICT DOP853/Brent pairs converged: six interior maxima, one high-sight terminal boundary maximum, zero origin maxima. Their window is origin to first forward far-zero boundary, distinct from the table's extended maxDist+denseStep+1+step-overshoot or12-second horizon. The high-sight boundary cannot validate whole-table apex accuracy. Raw JSON, root trials, environment and tool-observed reference native0 are retained; dedicated complete reference stdout is NOT_RUN because it was not redirected. No old writing generator/compatibility capture class was imported or rerun. Unchanged normal100/200 engineering bounds remain apex distance1 m, apex height/far ordinate .002 m, near1/.25 m, with imperial conversions .9144/.0254; these two model fixtures confer no universal or field accuracy.

All750 production/configuration pins,5999 prior history pins, original test archive, six exact prephase doc prefixes and unrelated dirty diff are preserved. Original99/current102 matrices and Astra/Sol chronology remain historical. The protected near-zero106 PASS/HIGH packet7988184BA99CC796FCA8E28E5D02377DCDCB20DED3253A5CA548022243F5ACA4 and A08 HIGH closed packetA1C21A64B2FE71EA7259EE204B627F52B03273E4A55B9B5E3997C5D8FACD247E (original84 plus stable30) are immutable; earlier pending-review statements are chronological. A04 STOPPED3/inactive, A06 timing policies, runtime/allocation, empirical field accuracy, device lifecycle and final current-source reconciliation remain separate OPEN/NOT_RUN. Crucial device parity remains TODO after software; no emulator/ADB/ARTEMIS/install/reset/whole-file restore/cache deletion/shared process kill/unfiltered Gradle/commit ran. Fresh combined HIGH review must close this recovery evidence; no production apex repair or universal PASS is claimed.


Guard classification supplement: both guarded metric cohorts raise java.lang.IllegalStateException with exact message "Trajectory did not reach every requested distance within 12 seconds", after bore solving returns and the table's final all-target check fails, before any apex/result publication. They request default25/50/100/200/300 m plus their zero45.5/1.2 m. Frozen independent STRICT roots nevertheless converge: fast_low_bc angle .00028360751898060384 rad, zero time .05821851012051341 s, residual5.046920319813283e-13 m; slow_low_bc angle .004501751892081055 rad, zero time .024240169539343197 s, residual4.446922973085077e-19 m. The [guard classification](../audits/math/reference/b10-apex-recovery-guard-classification-v1.json) retains both NORMAL/STRICT data. Those references stop at zero and do not test the300 m whole-table request or12-second limit. This confirms table-horizon unavailability, not physical impossibility of zero. The appropriateness of that conservative rejection versus a separate B05/B10 support/zeroing lead remains UNVERIFIED for fresh HIGH classification, distinct from apex RED; no production fix is authorized. The exact fixture approval is a [parent-transcribed handoff](../audits/math/reference/b10-apex-recovery-high-handoff-v1.json), explicitly not a fabricated reviewer-authored artifact.


## B10 two-fixture horizon support classification, 2026-10-12

The frozen [horizon protocol](../audits/math/reference/b10-horizon-support-protocol-v1.json) extends the earlier zero-only independent references to the requested stations and 12-second window. Both METRIC fixtures use G1 BC .01, sight .1 inches, riser0, default preset/62 grains and no custom distances. Fast2000 m/s requests25/45.5/50/100/200/300 m; slow50 m/s requests1.2/25/50/100/200/300 m. The prior zero-only roots established zero solvability, not whole-table reachability or a whole-table apex oracle. The table extends its apex window to maxDist+denseStep+1 (303.5 m here), subject to12 seconds and last-step overshoot;303.5 m is not a requested station.

The [independent outcome](../audits/math/reference/b10-horizon-support-reference-outcome-v1.json) passes all four NORMAL/STRICT pairs: two nominal and two separately solved binary32-represented input cohorts. DOP853/Brent uses the pinned G1 table, rho1.225 kg/m3, sound340.29 m/s, gravity9.80665 m/s2 and BC-unit703.0695796391593 kg/m2, with frozen provenance, roots and convergence limits. All states remain finite with positive forward velocity and finite nonnegative drag; no convergence violations occur. STRICT nominal fast x(12)=269.41773435415496 m (30.58226564584504 m below300), represented269.41772903455524 m; both reach25/45.5/50/100/200, not300 m. STRICT nominal slow x(12)=103.57332356232234 m, represented103.57332187338842 m; both reach their represented zero/25/50/100, not200/300 m. All have terminal time12 s and wide separation from the frozen299 m classification boundary. Complete redirected native reference stdout/stderr, native exit0, environment, root trials and raw NORMAL/STRICT arrays are retained; no generator or tolerance was rewritten or rerun during documentation closure.

Fresh original full-path [application execution](../audits/math/reference/b10-horizon-support-boundary-access-v1-exit.json) is2/2 PASS, native0, no failures/errors/skips, XML timestamp2026-10-12T12:07:28.422Z. The previously frozen BallisticTrajectoryTableHorizonBoundaryTest source asserts exact java.lang.IllegalStateException and message "Trajectory did not reach every requested distance within 12 seconds" for each fixture. Bore solving returns; the final all-target check fails before result/apex publication. This is FIRST_COVERAGE/compatibility of existing guards, not RED-to-GREEN or a production repair. Initial access-denied native5/no fresh XML remains NOT_EXECUTED. Three actual incremental=false compiler doFirst records establish execution; selected diagnostics are separately preserved. Invocation-only conditional existing Koin compileSafety bypass leaves DI correctness NOT_RUN. Runner logs contain summaries/emitted excerpts, not complete Gradle stdout/stderr.

This closes only the two-fixture support lead as bounded independent nominal-model horizon nonreachability with represented-input corroboration, consistent with the observed application guards. It does not prove permanent physical impossibility, reproduce the Float terminal state or establish the causal Float guard boundary. Application terminal capture and optional use-case recovery are NOT_RUN. The apex-origin omission and rigorous all-accepted-input Double/RK4-to-Float transfer remain UNVERIFIED_SOURCE_LEAD; no successful wrong apex is demonstrated and production is unchanged. Original99/current102 matrices, near-zero106 PASS/HIGH packet7988184BA99CC796FCA8E28E5D02377DCDCB20DED3253A5CA548022243F5ACA4, A08 HIGH closed packetA1C21A64B2FE71EA7259EE204B627F52B03273E4A55B9B5E3997C5D8FACD247E (original84 plus stable30), and apex-recovery packetC0AE2DEC4D534ABFAE0650F2775CC3D1AC25A9FC561049FB6AF7DC3955E36EC7 remain immutable chronological history. Six old doc prefixes,750 production/config pins,215 existing test pins and6032 historical leaves are preserved; historical packet document pins resolve to exact byte archives, not rewritten packets.

Fresh combined HIGH closure review is pending. Wider all-case/current-source reconciliation, performance/timing/allocation, empirical field accuracy and device lifecycle remain unfinished/NOT_RUN. A04 STOPPED3/inactive and A06 timing policies remain separate. Crucial device near-zero/table/units/export and other repaired software parity remains TODO after software work. No emulator/ADB/device/ARTEMIS/install/reset/whole-file restore/cache deletion/shared process kill/unfiltered Gradle/commit ran. This is bounded science/evidence disposition, not universal accuracy or complete audit closure. Final gate outcomes/preservation and the immutable review packet will be separate new artifacts after archives are complete.


## Domain review registration recovery, 2026-10-12

The completed fresh Sol 6.1 HIGH domain review is registered from six saved transport chunks after the preceding writer stopped at an account limit before live registration. This MEDIUM recovery is transcription and registration, not a new audit or retrospective approval. The [whole-file attestation](../audits/math/reference/domain-registration-recovery-v1/parent-transcribed-whole-file-attestation.json) preserves all70 paths, case IDs,240 literal anchors, reasons and original reviewer roles.69 transmitted source hashes match; ResetActiveCalibrationUseCase has an invalid-length transmitted SHA despite unchanged source/cohort/old-baseline hashes. Its original payload remains exact and its route remains REVIEW for fresh HIGH verification; the [exception record](../audits/math/reference/domain-registration-recovery-v1/transport-exception.json) pins both values. Original HIGH scope was70 files/5850 lines with63 mathematical routes and7 nonmathematical exclusions. Delegate/dormant roles translate to caller/implementation, except the pure UnitConverterUtil typealias remains alias; original roles are retained. The other373 route records remain exact. MAPPED establishes whole-file source routing only, never scientific PASS.

Four independent cases B23-B26 receive their completed HIGH initial bounded source/unit-composition audit. The [exact initial audits](../audits/math/reference/domain-registration-recovery-v1/initial-case-audits.json) preserve branches, units, provenance limits, callers and separate dispositions: source composition PASS; science UNVERIFIED; runtime and focused numerical tests NOT_RUN; no new confirmed numerical defect or production fix authorized. Current inventory107 extends original99 through O05/W21/W22/W23 and these four cases; earlier99/102/103 counts and pending-review statements remain chronological history.

B23 uses fixed10mph (4.4704m/s) crosswind with nonnegative flight-time lag and angular mean times1.5 gust. B24 uses fixed3mph (1.34112m/s) perpendicular lead times flight time. B25 uses fixed.254m height, current integration-step vx/vy and zero fallback at angle<=.001rad; it does not interpolate station slope. B26 uses fixed10-inch circle,1MOA sigma, .01m sigma floor and centered Gaussian-style cumulative probability. These independent table policies cannot inherit sniper or WEZ accuracy.

Vector3D operators remain dormant B04, not a new case; group capacity/color/index is cosmetic O04 and not T19. W09 remains withdrawn empty-list compatibility. B03 dry zero/live moist density and independent B17/B22 remain distinct. B10 apex-origin/all-input transfer UNVERIFIED_SOURCE_LEAD, bounded near-zero106/two-fixture horizon evidence, B13 prior159 PASS with live powder/nodes handoff OPEN, BryanLitz5/2 FAIL, A04 STOPPED3 inactive and W11 IME STOPPED3 remain unchanged. Runtime/allocation, field accuracy, device lifecycle and DI under historical bypass remain separate NOT_RUN. No application/configuration/test/tooling source changed and no app test, emulator, ADB, ARTEMIS or commit ran. The inherited NUMERIC regex mojibake is deferred to a fresh tooling task; it supplies no coverage proof.

A fresh independent HIGH registration review is pending. Native documentation/OKF outcomes, exact input/archive hashes, preservation checks and review scan archive are pinned in the [recovery packet](../audits/math/reference/domain-registration-recovery-v1/review-packet.json). This packet precedes final live scan publication to avoid a self-hash cycle; the final current pair is validated separately. Earlier review packets and historical sentences are preserved byte-for-byte.
