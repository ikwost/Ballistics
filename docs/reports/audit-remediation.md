---
type: Audit Record
title: 'Documentation audit remediation'
description: Records the historical documentation audit and remediation.
tags: [documentation]
sources:
  - resource: ../../AGENTS.md
status: deprecated
superseded_by: documentation-audit-2026-10-28.md
---

# Documentation audit remediation

This is a historical audit record. The [OKF profile](../okf-profile.md) describes
the later foundation migration; the results below retain their original scope.

2026-10-05 application-math work is tracked separately in the
[math audit report](../audits/math/report.md). Its T14 crop checkpoint has bounded
geometry, failure-flow, late-cancellation and one Android pixel-case passes; wider
fault-injection and device evidence remains open.

The [2026-10-07 W01 truing checkpoint](../audits/math/report.md#w01-trajectory-truing-checkpoint-2026-10-07--bounded-pass)
records a separate bounded application repair and review. Its desktop inverse
and dialog tests do not establish empirical ballistic accuracy or complete HUD
context integration; the historical documentation-only verification below is
unchanged.

The [2026-10-07 W10/W16 density-altitude checkpoint](../audits/math/report.md#w10w16-density-altitude-inversion-checkpoint-2026-10-07--bounded-pass)
records inversion of the existing humid model with bounded endpoint handling and
desktop ViewModel/dialog evidence. It does not certify empirical atmosphere
accuracy; localization, unsupported-combination feedback and device checks remain
open. The continuation uses GPT-6.1 Sol high for planning/review and medium for
execution. Per the user's updated verification policy, no emulator is required;
crucial device-only checks will be listed with reasons after other work completes.

The [2026-10-07 W04 WEZ checkpoint](../audits/math/report.md#w04-wez-wind-isolation-and-failure-boundary-checkpoint-2026-10-07--bounded-pass)
records bounded signed wind isolation, input/overflow rejection and failure-safe
publication. Its isolated historical diagnostic reproduces the two failing legacy
probability assertions using the pre-W04 simulator with current dependencies;
neither those assertions nor desktop timing are empirical accuracy evidence.

The [2026-10-07 W14/W19 reticle checkpoint](../audits/math/report.md#w14w19-reticle-optical-mapping-and-range-label-checkpoint-2026-10-07--bounded-pass)
records separate mark/physical optical scales, signed lead and removal of fixed
range labels/control. Source-selecting geometry and desktop native Canvas checks
passed; device gesture and optical calibration evidence remains unrun. The earlier
mixed-source prototype is retained as superseded evidence.

The [2026-10-07 U06 profile foundation](../audits/math/report.md#u06-profile-save-and-temperature-node-unit-checkpoint-2026-10-07--bounded-pass)
records tagged metric saves, raw/advanced validation, four-field edit metadata and
uneditable latitude preservation, plus canonical FPS Add-node creation. Domain,
ViewModel and actual desktop button regressions passed. Other zero-field draft
round trips, node validation/live consumption and atomic save/uniqueness remain open. Source/math/test already received high PASS; foundation documentation received final high PASS after the reviewed ID/helper corrections; the earlier quota pause is retained in the checkpoint.

Baseline: `7290a9d`; audit performed on 2026-09-16. This ledger covers documentation,
subagent instructions, and agent tooling. Kotlin, Gradle and schemas remain unchanged.
A separate minimal localization repair corrected two XML format specifiers found
by the stronger parity check. A documented implementation gap is not a completed
application feature; see [implementation status](../architecture/implementation-status.md).

## Progress

| Findings | Work | Status |
| :--- | :--- | :--- |
| C1, M1, M2 | Safe recovery, portable roles, ownership and truthful completion | Repaired; independent role review passed |
| M3, M8 | Complete documentation inventory, link/hygiene checks, locale signatures | Repaired; docs and all 45 resource files pass |
| M4-M7, M20 | Test, inspection, database, ARTEMIS and hook helpers | Repaired; independent review findings resolved and 42 hermetic assertions pass |
| M9-M18, N1-N7 | Reconcile implemented contracts, prerequisites and examples | Docs repaired; APP-01 through APP-11 remain application follow-ups |
| M19, N2 | Retire stale snapshots, repair dossier generation and ADR lifecycle | Repaired; complete manifest and literal provenance sections verified |
| All | Tooling regression checks and final documentation verification | Complete for documentation/tooling scope; local checks pass |

## Verification recorded

- Windows PowerShell 5.1: verify_docs.ps1 passes across 56 documents, 256 references,
  22 modules and seven role registrations. References to 18 test files exist; this
  particular gate does not execute them.
- test_agent_tools.ps1: 42 assertions pass using fake device commands and isolated
  Git fixtures. No production hooks or device state were changed by these checks.
- verify_strings.ps1: 45 files, 640 base keys, argument signatures and aliases pass.
- AllLanguagesStringParityTest: passed through the targeted Gradle runner. Gradle
  initially required sandbox escalation; the authorized rerun passed.
- skill-creator quick_validate.py: all 11 installed project skills pass. Template
  and unrelated directories are not installed project skills.
- Final independent review identified Unix wrapper mode, unknown enabled state,
  automatic environment synchronization and relative output resolution issues.
  The runner uses sh on Unix, taps require ADB confirmation when state is unknown,
  ARTEMIS uses a prepared interpreter directly, and artifact paths resolve through
  PowerShell. New fixture assertions cover those corrections.
- Git diff whitespace checks pass. Application Kotlin, Gradle and schema files
  remain unchanged; the two localized format corrections are the only resource edits.
- CI now runs docs, locale and helper checks on Windows and Ubuntu. That remote
  matrix has not been executed in this local session. Live devices and numerical
  benchmarks were not run; real ARTEMIS execution remains explicitly on demand.

## Resume procedure

1. Read this ledger and inspect the working-tree diff; preserve all existing edits.
2. Documentation/tooling repairs are complete. Any application implementation work
   starts from the APP requirements in implementation-status.md under its appropriate
   implementation scope. Do not restart the audit or restore existing edits.
3. Record checks with their actual result, including unavailable environments.
4. Keep application implementation follow-ups separate from completed doc repairs.

No commits, live device automation, or ARTEMIS execution are part of this repair.

The [2026-10-07 W09 withdrawal checkpoint](../audits/math/report.md#w09-unsupported-distance-curve-withdrawal-checkpoint-2026-10-07---bounded-pass) records compatible empty curve output and removal of Range view, while preserving three views and range SD controls. Actual public-route/desktop gates pass; two unrelated legacy probability assertions still FAIL unchanged. Raw desktop probe observations are not speed guarantees. Bounded source/math/tests/performance and substantive docs now have independent high PASS following the recorded quota pause and successful same-model review after availability resumed; no empirical accuracy claim was made.

The [2026-10-07 U19 checkpoint](../audits/math/report.md#u19-live-csv-and-hold-quantum-formatting-checkpoint-2026-10-07---bounded-pass) records actual-unit live CSV headers from the result snapshot, fractional distance and quantum-preserving dormant formatter display. Exporter 7/7 and formatter 11/11 pass after actual REDs; independent bounded source/math/test review passed. Legacy unit-unknown/integer-rounded CSV, physical-model accuracy, share-sheet/device behavior and performance remain distinct limits. APP-06's stale zero/terminal fallback prose was refreshed from current source and prior frozen evidence, without new trajectory changes or measurements.

The [2026-10-07 U06 zero-init correction](../audits/math/report.md#u06-advanced-zero-initialization-checkpoint-2026-10-07---bounded-pass) preserves ten stored zero fields, initializes existing errors and tracks reversible edits without public/draft schema changes. Corrected57/26 RED to fresh57/57 GREEN and bounded high source/math/test PASS cover save/reload and unsupported-value recovery. Unsaved advanced-zero draft serialization and hardware process-death evidence remain open.

The [B15 reference prerequisite](../audits/math/report.md#b15-zero-atmosphere-reference-prerequisite-2026-10-07---reference-pass-application-comparison-not_run) now has high reference PASS after a preserved first convergence FAIL and solver-control-only second attempt with unchanged limits. It does not claim a B15 application comparison or production repair; those remain NOT_RUN.

The [B15 dry-zero application repair](../audits/math/report.md#b15-sniper-dry-zero-atmosphere-checkpoint-2026-10-07---bounded-pass) received bounded high source/math/test and observational performance PASS: actual6/3 RED to12/12 final GREEN, helper-context2/1 FAIL to2/2 fresh PASS and unchanged legacy WEZ5/2 FAIL. Public SIMPLE/COMPLEX compatibility is preserved; only represented Sniper dry T/P zero uses the internal adapter. The earlier reference prerequisite NOT_RUN application status is historical and superseded by this checkpoint. Full zero/truing context and empirical/device evidence remain open. U06 zero-init documentation also received final high PASS before this phase.

The [W15 checkpoint](../audits/math/report.md#w15-stage-overlay-withdrawal-and-chart-result-epoch-checkpoint-2026-10-07---bounded-pass) has bounded high source/presentation/test PASS: corrected native6/4->6/6 and committed-result chart5/4->5/5, with unchanged native5/5/geometry9/9 compatibility. Unsupported stage overlays are withdrawn; public stage/card actions and main solution mapping remain. Timing-qualified intermediate tests and unmeasured hardware/performance are retained. B15 final docs PASS is the reviewed91DB snapshot; its38C18 application evidence remains pinned.

The [O05 initial high source audit](../audits/math/report.md#o05-picker-selection-initial-high-audit-2026-10-07---source-fail-repair-pending) registers current case100 while preserving original99. Picker count overflow and stale same-size callback are failing source findings awaiting regressions/repair; reorder/reset/geometry policy and runtime remain open. No picker application change or test execution occurred in this documentation phase.

The [O01/B10 checkpoint](../audits/math/report.md#o01-latest-attempt-and-exact-distance-identity-checkpoint-2026-10-07---bounded-pass) received bounded high source/orchestration/identity/test PASS: strengthened30/10->30/30, separate boxed34/2->34/34 and classification7/1->7/7; duplicate/Infinity/no-match boundaries already passed baseline. Publication guards operate at emitted parameters with cancel-and-join waits, not immediate CPU interruption. Current-unit removal protects pending display; arbitrary callback origin in matching units remains open. All11 XML stages and source-archive limits are retained. Runtime/hardware are NOT_RUN.

The [B11 remaining boundary](../audits/math/report.md#b11-energy-representability-remaining-boundary-2026-10-07---open) is high source-confirmed nonfinite energy representability for public/legacy Infinity or huge grain inputs, awaiting separate regression/guard scope. No energy repair is claimed. W15/O05 final docs high PASS retains historical3381D75B review snapshot and unchanged original06B23 source packet.

The [W03 checkpoint](../audits/math/report.md#w03-shared-target-contour-checkpoint-2026-10-08---bounded-pass), local2026-10-08 with UTC2026-10-07 XML, received high bounded source/math/integration/test PASS at7F13148C3034C68993980304B85B10A89AE1069C4D9809F732D9B28FA00455F8. Shared app-template hit/paint geometry has actual17/17,6/6,11/11 and scoped compatibility gates. Restored-original XML, grouped RED qualifications, compile-only failure and temporary invocation settings remain explicit. Legacy5/2 FAIL is untuned; six mixed raw distributions and +40B observations establish no causal speed or field-accuracy claim. DI validation under native bypass and hardware evidence are NOT_RUN.

The [W21 initial high source audit](../audits/math/report.md#w21-dormant-target-size-helper-initial-high-audit-2026-10-08---source-fail-not_run) registers case101 after original99/O05 history100. Retained dormant Float targetSizePx has a source-confirmed huge-finite overflow; direct regression/performance and guard policy remain pending, with no current Canvas bug claim. Actual W03 Canvas sizing uses Double. Artistic/statistical floors, private malformed scatter inputs and W05-W08 policy work remain open. W03 documentation review is pending this frozen batch; this is not completion of the entire audit queue.

The [W05/W06 checkpoint](../audits/math/report.md#w05-statistical-reference-and-w06-interval-presentation-checkpoint-2026-10-08---bounded-pass), dated 2026-10-08, has bounded high source/test PASS at 7366C3B6D7E8D7DD0AC0ABBC51C7DC2F861FAAC415F5E03C986067A5E18EBC7B. W05 independent fixed Gaussian reference 1/1 PASS adds coverage without tuning or a probability repair. W06 actual 6 RED -> 6 GREEN and native Run 2 RED -> 2 GREEN now show actual bounds with US punctuation; Float interval construction is preserved through the reviewed internal helper. New helper 5 PASS and deterministic endpoint 2 PASS retain predeclared tolerance and fixture-history qualifications. No resources/API/schema, sampling or statistical policy changed.

W03 documentation received final high PASS at reviewed22EF snapshot; older pending wording and source packets remain historical. Current inventory 101 preserves original 99/O05/W21. W07/W08/W21 and empirical/device evidence remain open. DI validation under the native bypass and hardware checks are NOT_RUN. This W05/W06 documentation batch awaits high review; it does not complete the full queue.

## W07 partial domain checkpoint, 2026-10-08

The [population-moment checkpoint](../audits/math/report.md#w07-population-moments-checkpoint-2026-10-08---domain-only-bounded-pass) has final high domain source/math/test PASS at EC022C2434B1AE584ACC20F898E35E1F3EC476C2D43E75B007B8F422592F479B and separate observational performance PASS. It preserves original Float extraction and C744 SOURCE FIX REQUIRED history, actual isotropic 2 RED -> 2 GREEN, final 10 / 11 / 2 plus scoped dependency gates, raw nine distributions and +184 B median allocation. W05/W06 final documentation high PASS at DA26 snapshot is now recorded without rewriting frozen historical metadata.

W07 remains partially open: old Canvas centering/rotation/eligibility and the prepared native 15-case baseline are BLOCKED / NOT_EXECUTED by concurrent external resource errors, with ownership clarification pending. No resource or native retry is authorized in this phase. W08 statistical policies, W21 dormant sizing and empirical/hardware evidence remain open; DI correctness under native bypass is NOT_RUN. Current inventory 101 and original 99/O05/W21 history remain intact. Partial documentation review is pending; this is not completion of the full audit queue.

## B11 bounded energy publication checkpoint, 2026-10-08

The [B11 checkpoint](../audits/math/report.md#b11-energy-representability-checkpoint-2026-10-08---bounded-pass) closes only effective-mass/row-energy representability with high source/test PASS at 64344850A72DB44B8264A7B8E6CD122C91ABA680A995661C5AE1732FF17ED56A. Exact original fallback and Float energy expression remain; actual expanded 10 / 5 RED -> 10 / 10 GREEN and Math 7 / Calculate 5 / Resolver 11 / reference 2 / unreachable 1 pass. Independent units/fixed analytic ratio and raw performance limitations are pinned. Median allocation remains 22,496 B, while an after 23,448 B sample prevents claiming identical allocations. No physical accuracy or causal latency claim.

W07 partial-domain docs have final high PASS at 02AFE5, retaining original frozen history. External resource errors were corrected outside this writer's scope; no resource ownership or native success follows. The original W07 15-case Canvas baseline has not resumed, and rendering/coverage/W08/W21 remain open. Current inventory 101 / original 99 history is preserved. This B11 documentation awaits high review; no emulator or resource/native retry occurred.

## W07 renderer / W22 initial audit checkpoint, 2026-10-08

The [current W07/W22 checkpoint](../audits/math/report.md#w07-renderer-and-w22-centroid-projection-checkpoint-2026-10-08---bounded-pass) has high source/math/test PASS at 6A6CA4CA8DB7E18132E0A87429A8447C6EE6E35AC28086EBD72E0AAF1AE03CCA, 190 pins. Current count is 102: original 99 and O05/W21 dated 100/101 history remain intact. Initial W22 naive centroid SOURCE FAIL is preserved with actual cancellation 4 / 3 RED -> 4 / 4 GREEN; 12 projection methods are new first-PASS coverage. Corrected controlled native comparison is 15 / 12 RED old5C616 -> 15 / 15 GREEN42487; original/first-repair/diagnostic background-confounded stages remain archived.

Final fresh 4 / 12 / 15 / 11 / 2 (44) PASS supersedes the earlier external-resource BLOCKED/native NOT_EXECUTED status chronologically. No resource ownership/edit claim follows. The inactive diagnostic is archived byte-exact and its owned active file removed; the configuration-only reused diagnostic filename was corrected once, without source/test tuning. W07 domain docs 02AFE5 and B11 docs 8CE776 have final high PASS while frozen historical pending metadata remains unchanged.

UI runtime/allocation, DI correctness under native bypass and hardware/device checks remain NOT_RUN. Rounded rank-one factors and non-Gaussian field coverage are uncalibrated; W08, W21, private malformed viewport policy, final current-source reconciliation and the wider queue remain open. W02 preparation AC340A has high PASS but production repair has not started. This is a bounded checkpoint, not completion of the audit. Current documentation review is pending.

## W02 bounded tall-target guards, 2026-10-08

The [W02 checkpoint](../audits/math/report.md#w02-tall-target-representability-checkpoint-2026-10-08---bounded-pass) has high source/test PASS at C7A539FEDA75A8E3410771482AA9C01584141E346A75451C9F1969E66DCD0F08. Actual 17 / 10 RED with seven already-PASS controls becomes unchanged 17 / 17 GREEN; existing full Vector class 4 / 4 passes. Retained 17 XML was restored with its original timestamp, not a fresh repeat execution. The spaced method -Plan rejection was before Gradle. Only finite/principal-branch/derived-value guards changed; exact formulas, public types and positive subnormal support remain.

W02 still has no production caller/Koin wiring. Source O(1) is not timing or physical calibration evidence. Current inventory 102 and all initial/history counts remain intact; dedicated test existence is corrected only in current prose. W07/W22 documentation B934A4 has final high PASS while frozen pending metadata is preserved. W08, W21, final current-source reconciliation and field/hardware checks remain open. This new documentation batch awaits high review; the entire audit is not complete.

## B20 dormant scalar normalization, 2026-10-08

The [B20 checkpoint](../audits/math/report.md#b20-dormant-scalar-drag-checkpoint-2026-10-08---bounded-pass) has high public-scalar source/test PASS at 557DC10A81F056AEBD71F5C6DA63D8AC4AC49B909C5AFD737CB951DC62CC69E2. Actual fixed 19 / 16 RED -> 19 / 19 GREEN and unchanged solver 17 / 17 / point-mass 3 / 3 pass with immediately archived XML. Only scalar normalization/finite/zero/final-representability handling changed; outside-body source bytes match. Original DEAD/LATENT audit status remains historical, not rewritten as explicit initial FAIL.

No live caller or private zeroing completion is claimed. Existing O(log table) lookup plus O(1) scalar has no measured runtime/allocation evidence; public/API/schema/resources/build remain compatible. W02 docs 63F8 have final high PASS with frozen history retained. Current 102 and initial matrices are intact; W08/W21/current-source reconciliation, private zeroing capability and field evidence remain open. This B20 documentation awaits high review; no emulator or commits.

## W21 dormant helper representability, 2026-10-08

The [W21 checkpoint](../audits/math/report.md#w21-dormant-target-size-checkpoint-2026-10-08---bounded-pass) has high bounded source/test PASS at B89575FB0361D0120E291DCC042C36C3A5AA6DC1F673E5CF6538BA256F703591. Actual 14 / 8 RED -> unchanged 14 / 14 GREEN and geometry 9 / 9 pass; six baseline controls and grouped-first-failure limits are retained. Only dormant targetSizePx consumed-field guards/Double chain/final Float representability changed. Positive subnormal output is supported; final zero underflow/overflow reject without caps/artistic floors or unrelated guards.

Initial W21 case 101 SOURCE FAIL and earlier snapshots remain, current 102 unchanged. Actual Canvas and eight other live geometry test methods are unaffected; two dormant target calls are compatibility, not paint proof. O(1) source cost is separate from timing/allocation/optics/field NOT_RUN. B20 docs 57215 have final high PASS; W08, private/artistic geometry policy, current-source reconciliation and empirical/device evidence remain open. This W21 documentation awaits high review; no full-audit completion or emulator claim.

## W08 modeled variance and localized notes, 2026-10-09

The [W08 checkpoint](../audits/math/report.md#w08-modeled-variance-summaries-and-localized-presentation-checkpoint-2026-10-09---bounded-pass) has separate high domain PASS DA703DCC and final UI/resource PASS 9BBD1196D2D5D9508C59A186A2A81FBC3ED3BFD7783D3BD8CC770982ABEB4D72. Actual public 11/10 ->11/11, helper 11 new first coverage, exact eight-case mechanics16,000 / 104 bit patterns and scoped dependencies pass. Conditional Double range/clutter variance, both cant effects, unsampled wind angle0 and grouped greatest modeled trace replace old heuristic summaries without changing samples/hits/solver/model/schema. Paired performance is mixed with +184 B median allocation, not a speed guarantee.

UI 19/18 ->19/19, translated 4 and existing15/11/2 native compatibility pass. First 55PASS still showed visual note overlap; only 6 dp before new notes corrects it, preserving source/XML/captures and drawing kernels. Final 51 desktopPASS plus parity 4 retains exact physical viewports. 75 files/760 keys have only 17 additions each and byte restoration proof; fil/tl borrowed-English Air drag and draft linguistic status are explicit.

W21 final documentation 0727 has high PASS; original 102/history matrices and frozen pending-at-stage snapshots remain. Bounded W08 software closure does not close empirical gain/coverage, quantitative fixed-bias/cant interface, private/artistic policies, other queued cases, current-source reconciliation or device evidence. Native DI safety correctness and all-language human quality are NOT_RUN. No emulator, resources ownership claim, ARTEMIS or commit; this append-only documentation batch awaits high review.


## O05 bounded picker closure, 2026-10-09

[O05 checkpoint](../audits/math/report.md#o05-bounded-picker-indices-and-current-callback-checkpoint-2026-10-09) has high bounded source/test PASS at 23094A4E...8FB50: exact old-expression extraction/equivalence, genuine core 12 / 5 and corrected desktop 12 / 3 RED -> unchanged 24 GREEN. Three defects are repaired (virtual count/start overflow, both modulo routes, stale callback); four corrected fixture controls are first-PASS evidence rather than product defects. Sheet exact original Float selection/order and view policies remain unchanged.

W08 final corrected documentation B69CA7D5...54BB00 has high PASS; old frozen pending statuses/history remain. Current 102/original audits and other work are preserved. Device TODO: physical modal scrim/back and existing picker instrumentation are NOT_RUN because desktop public accessibility/dispatcher coverage does not reproduce physical input and emulator testing is excluded. Timing/allocation, reorder/count-change/reset/invalid viewport policy, wider queue and final current-source scan remain open. This append-only doc batch does not authorize new application work.


## U23 bounded conversion boundary closure, 2026-10-09

[U23 checkpoint](../audits/math/report.md#u23-converted-canonical-finite-boundary-checkpoint-2026-10-09) has high source/test PASS at 5A09ABC2...5763522: three genuine converted nonfinite callback REDs -> unchanged field 12 GREEN; Setup first coverage and compatibility each pass three. Only the canonical finite guard changes production, before tracking/callback; raw/validation and existing finite behavior remain. Fixture suffix mismatch and aborted capture history are qualified independently, not additional application defects.

O05 corrected documentation 3B136572...715E3603 has final high PASS; historical frozen pending metadata remains. Current 102/history and wider queue remain open. Device TODO: keyboard/IME/cursor and physical process recreation need device evidence because desktop semantics do not reproduce those input/lifecycle paths; no emulator is used. DI correctness under temporary compile-safety bypass, timing/allocation and final current-source scan are NOT_RUN. This documentation batch awaits its separate high gate.


## U04 bounded velocity formatting closure, 2026-10-09

[U04 checkpoint](../audits/math/report.md#u04-bounded-velocity-string-and-form-unit-checkpoint-2026-10-09) has high source/test PASS at 7A3AE5D6...00CA27D: converter 14 / 10 and final VM 77 / 16 RED -> unchanged 14 / 14 and 77 / 77 GREEN, with PrepareDraft 4 and validator 13 compatibility PASS. Nonfinite/exact-Int guards preserve existing rounding; numeric conversion failure retains raw/source tag/error while other local form-system units still update. Malformed/blank and finite negative/zero policy remain. Historical compile/fixture resource errors are not extra application defects; later no-write/recovery checks are GREEN coverage rather than independently baseline RED.

U23 corrected docs 16C859E1...74309BA4 have final high PASS. Original 102/history and wider queue remain preserved. U04 distance parsing/storage meaning, final current-source reconciliation and broader audit work remain open. Device TODO: real keyboard/IME/cursor and physical process recreation need evidence beyond desktop form/semantics tests; no emulator is used. Timing/allocation, DI graph validation and field calibration are NOT_RUN. This append-only documentation closure awaits its separate high gate.


## T17 and T04 bounded physical RTL controls, 2026-10-10

[Checkpoint](../audits/math/report.md#t17-and-t04-physical-direction-glyph-checkpoint-2026-10-10) has high source/test PASS at `5C9A1F35...C8C8F17`: adequate desktop 12 / 7 RED -> 12 GREEN, plus unchanged rotation 3/coordinate 4 PASS. Only physical Filled arrow/RotateRight imports and references change in three components; explicit CCW and navigation Undo behavior remain. Callback/display arithmetic is preserved. Earlier mdpi fixture limitations/false-negative and the tag-only seam are retained as distinct history, not extra product defects.

U04 final documentation `815732DA...D7A25E` has high PASS; old frozen pending fields/prefixes remain. Original 102 audit history and wider work are preserved. Deferred device TODO: real RTL target controls, pointer hit geometry and photo interaction need device evidence because explicit desktop composition and semantic callbacks do not exercise hardware input or full app-language integration; no emulator is used. T17 numeric ties/nonfinite/T16 integration, T04 zero-canvas/reinit, timing/allocation, DI validation and final current-source reconciliation remain open or NOT_RUN. This documentation closure awaits its own high review.


## T05 nearest calibration reference, 2026-10-10

[T05 checkpoint](../audits/math/report.md#t05-image-space-calibration-pin-checkpoint-2026-10-10) has high bounded source/test PASS: actual landscape/portrait pin selection 27/2 RED becomes unchanged VM 27 PASS; existing core 4 plus seven new analytical references pass 11. A new explicit image-aware overload and actual captured aspect caller correct only nearest-pin distance; the old two-argument body/ABI, initial placement and <= P1 tie are retained. Positive .005 aspect is supported with no floor or new invalid-point policy.

Source/test artifacts are frozen; current documentation requires separate high review. T17/T04 docs A355F7E0 now have final high PASS while historical pending snapshots remain. Current 102 cases/initial matrices are preserved. Runtime/allocation, physical-device and physical-calibration validation remain NOT_RUN; T05 surrogate/separation, rotation/reinit/numerical policies and whole audit final reconciliation remain open. No emulator or resource/build/schema changes occurred.


## T13 EXIF reflection checkpoint, 2026-10-11

[T13 checkpoint](../audits/math/report.md#t13-reflected-exif-decode-checkpoint-2026-10-11) has bounded high source/test PASS at B544FBF4 (76 pins). Actual desktop decoder SDK 27 and public warp SDK 34 each reproduce five first-assertion failures; unchanged fixtures then pass 20 and existing compatibility passes 15. Only two BitmapFactory orientation spans change: flip horizontally before clockwise EXIF/manual rotation for 2/4/5/7. Modern ImageDecoder, sampling/ownership, warp geometry and public types remain unchanged.

The normal-path performance probe is separately observational; no causal reflection speedup, allocation or device claim. T05 docs 3D261C67 now have final high PASS, with historical pending snapshots preserved. Current 102 cases/initial matrices remain. T13 physical API 26-27 camera/provider/codec checks remain TODO after software tasks: no emulator/device was used. Modern decoder integration, broader ownership/fault-injection, T02/T03/T15 and final reconciliation remain open. This documentation stage has its own review gate.


## T02 shared pan-bound checkpoint, 2026-10-11

[T02 checkpoint](../audits/math/report.md#t02-synchronized-pan-bounds-checkpoint-2026-10-11) has high bounded source/test PASS EAE693C8 (94 pins). Three actual sidebar/resize first panX failures become unchanged nine native PASS; six helper FIRST references plus existing 4/8 compatibility pass, total 27. A shared internal clamp synchronizes owner zoom/pan and size/pan and serves both gesture sites. Existing factor 2, local coordinates, cached pan, zoom limits, handles and reset policies remain unchanged.

The source0-to-tagged metadata seam and pre-execution diagnostic filename correction are separately preserved. T13 docs 497E9901 have final high PASS, retaining all prior freezes. Current 102 cases and original matrices remain. Device/resize/gesture parity, actual pinch, DI correctness and timing/allocation remain NOT_RUN/TODO; no emulator/device ran. T03/T15, unsupported geometry policies and final reconciliation remain open. This documentation has a separate high gate.


## T03 centered edge loupe checkpoint, 2026-10-11

[T03 checkpoint](../audits/math/report.md#t03-centered-edge-loupe-checkpoint-2026-10-11) has bounded high source/test PASS 9C57E70F (78 pins). Actual direct-drawer 19/16 first-channel failures become 19 PASS, with existing coordinate 4 PASS. One centered-crop capability accounts for the 16 edge render cases; three fit/interior controls already pass. A scoped affine draw keeps the original touched pixel under the fixed crosshair and leaves existing background padding beyond bitmap edges; no per-frame bitmap copies or extra inverse zoom are introduced by source.

T02 docs 332016A5 now have final high PASS, retaining earlier freezes. Current 102 cases/initial matrices remain. Direct presentation samples and preserved source do not certify full Overlay input lifecycle, every style/title, DI, latency/allocation or device behavior. Physical loupe parity remains TODO after software tasks because no emulator/device ran. T03 wider hit-radius/annotation policy, T15 and final reconciliation remain open. This documentation has a separate high gate.


## T15 physical grid spacing checkpoint, 2026-10-11

[T15 checkpoint](../audits/math/report.md#t15-physical-grid-spacing-checkpoint-2026-10-11) has bounded high source/test PASS BBCB4DD4 (90 pins). Actual native 15/11 first-assertion RED becomes 15 PASS; coordinate 4/metrics 8 bring total 27, with three exits 0 and 42 actual compiler false records. Nine absence and two line failures cover one capability; four controls already pass, later probes are GREEN-only. Only grid validity/spacing guards change: one selected-unit period, hidden below 10 screen pixels, exact equality visible. Float projection and public/default/caller/draw/ownership contracts are preserved.

Stored-Float near-equality stays below threshold; separate binary-exact equality is visible. Cm 8 and inch 20.32 periods are proportional 2.54, not equal. O(1) setup and inherited line loops can issue 804 calls at 400 x 400/zoom 5 versus old-floor 164; no timing/allocation gain is claimed. T03 docs 3D8FDA95 have final high PASS, retaining history. Current 102 cases/initial matrices remain. Physical-device grid/zoom parity remains TODO after software work; full Overlay lifecycle, DI, accuracy and instrumentation are NOT_RUN. Wider T15 caliber/calibration policies and final reconciliation remain open. This documentation has a separate high gate.


## W11 target milling and range presentation checkpoint, 2026-10-11

[W11 checkpoint](../audits/math/report.md#w11-target-milling-and-range-presentation-checkpoint-2026-10-11) records bounded source/test HIGH PASS 2DB9FF93 and final selected helper 27 + native Display 21 of 22 + whole ViewModel 33 = 81 PASS. Native exits are 0/0/0 with actual incremental=false compiler records 9/22/9. Double finite-positive validation rejects invalid Custom input without fallback, repairs unsafe intermediates and requires representable positive Float meters without an Int cap. Valid presets preserve ordinary legacy Float callback bits after validation; unsafe preset intermediates use promoted results. MIL/MOA constants, >.05 angle, >10 apply, quantization, units, callback and dismiss contracts remain.

Exact two-sided display guards retain ordinary Dialog/HUD rounding and Card meter truncation, with finite-large Locale.US scientific output and nonfinite placeholders. Separate yard constants remain; Card independently guards canonical/meters-to-yards values before consuming the HUD transit. Nonfinite Slider presentation uses existing 25 m only and leaves canonical state/callbacks unchanged; finite values remain exact.

Legacy-helper FIRST baseline 26/17 genuine failures/9 controls becomes unchanged 26 PASS; the new preset overflow control was already-supported FIRST coverage. Original native Display 20/14 failures separate 12 display regressions, one NaN Slider exception and one idling fixture failure. Slider recovery/no-emission assertions are later GREEN-only. Default-preset 508 m callback integration is separate FIRST coverage. The initial GREEN exact508 failure is retained; reviewed source compatibility repair changed no oracle or tolerance.

The public Custom500 route remains software text/callback/IME/layout UNVERIFIED after three desktop idling hypotheses, and the last fixed720dp precondition passed before idling. Its unchanged fixture is retained; final actual filter excludes exactly `hudMillingAppliesCanonicalMetersAndDismissAction`. No all22/full40/fullDialog GREEN or fourth retry is claimed. Physical-device Custom/IME parity is TODO after software work because this desktop route idled and no emulator/device ran. DI under native Koin bypass, optical accuracy, full lifecycle, timing and allocation are NOT_RUN. O(1) arithmetic does not establish runtime performance; parsing/formatting depend on text length.

T15 docs B527E1CC now have HIGH PASS while frozen pending history remains. Current102/original99, initial matrices and findings remain unchanged. This bounded append leaves wider queue and final source reconciliation open.


## W12/W18 moving-target timing and current speed checkpoint, 2026-10-12

[W12/W18 checkpoint](../audits/math/report.md#w12w18-moving-target-stopwatch-and-speed-checkpoint-2026-10-12) has bounded source/test HIGH PASS E2CF1C77 (264 pins), unchanged VM/native/large 18 + 7 + 1 and existing 33 + 20 = 79 PASS, five exits 0 and 71 actual compiler false records. Synchronous monotonic Start/Stop and Long carry retain exact observed milliseconds across pause; generation/running guards block old ticks. Atomic input refresh and fresh finite stopped Apply repair stale estimates, preserving >0.1 m/s, broadside 90 and rejected-dialog/target/heading state. Public API/state/schema/units/solver and Reset zeros remain.

Actual generic subtension follows selected MIL/MOA with model factors 1000/3437.75. The HUD renders its actual unit through existing shared two-decimal formats; unavailable numeric/unit state shows an emdash. Original Slider.value/callback remains because NaN compatibility already passed. Ordinary Float unit display products retain formatting; metric finite-large overflow has a separately frozen genuine Infinity RED/unchanged GREEN, imperial large handling is source inspection only. Existing hardcoded prose remains a localization gap; no resource/layout code changes.

VM RED 18/15 and corrected native RED 7/5 are qualified separately from six initial standalone outer-host diagnostic failures; later post-failure assertions are GREEN-only. Desktop actual bounds/density and displayed large text do not certify every font/language or device. Full source inverses preserve inherited edits/W11 HUD behavior outside moving changes, and 4,085 inherited reference leaves stay exact. W11 documentation has final HIGH PASS A92577BA; current 102/original matrices remain unchanged. O(1) arithmetic is inspected, timing/allocation/lock contention and bypassed DI are NOT_RUN. Physical timing/start-stop/pause/background/reticle/BLE checks are TODO after software work; no emulator/ADB/device ran. Wider groups and final source reconciliation remain open; this documentation requires separate HIGH review.


## W13 finite clock and physical dial checkpoint, 2026-10-12

[W13 checkpoint](../audits/math/report.md#w13-wind-dial-and-clock-boundary-checkpoint-2026-10-12) records source/test HIGH PASS96E6C368 and 108 selected PASS (14 math+10 wind boundary+31 native+33 VM+20 async). Finite modulo 12 precedes degrees,0/turns become 12, near-top touch retains its angle, exact center/nonfinite pointer inputs emit nothing, and nonfinite actions are rejected before changing state/provenance or scheduling recalculation. Nonfinite props use emdash and suppress wind/gust paint only. Compass/lock geographic semantics and legacy degree-sync limit, speed/AJ/public units/API/schema/solver/layout remain unchanged; no safety cap or radial deadzone is invented.

Genuine first-assertion RED is 14/9,10/8,31/17; twenty-one controls already pass. Initial compile-only BLE StateFlow fixture 1 is not numerical RED. Paint checks behind failed wrapped/huge captions and solver-zero checks after state rejection are GREEN-only; NaN prop rounding precedes geometry/paint baseline. Actual SDK 34 native 160dp/density 1 touch/drag LTR/RTL and literal paint are desktop software conformance. All 4,440 inherited references, source inverses/unrelated tracked diff and original 102 matrices/history are exact. Actual 107 incremental=false compiler records are execution evidence, separate from DI NOT_RUN under native bypass. O(1) arithmetic/fixed 12 ticks does not establish runtime/allocation. Crucial physical-device touch/center/drag and compass/lock lifecycle parity is TODO because no device/ADB/emulator ran; field accuracy, callback replacement, speed robustness/localized hardcoded text and final reconciliation remain open. W12/W18 docs now have final HIGH935293FC while frozen pending history remains.


## W17 primary aerodynamic-jump publication checkpoint, 2026-10-12

The [W17 repair](../audits/math/report.md#w17-primary-aerodynamic-jump-publication-checkpoint-2026-10-12) replaces duplicated ViewModel Sg1.5/right-twist preview with exact guarded primary-solution AJ publication and neutral zero pending/unavailable. HIGH source/test PASS93BB9322/115 pins; genuine RED8/8 became unchanged GREEN8/8 and named VM33/async20/wind-clock10 pass (71 total,0errors/skips). Pre-output HIGH froze explicit .1 solver fixture/settled await while preserving all existing numeric assertions/tolerances; wind-lock9/12 settled tests remain unchanged. Stale/nonprimary results are isolated. Exact inverse/unrelated diff/4613 historical leaves are preserved. Solver math, public units/API/schema and wind-reference/lock policy remain unchanged. Empirical AJ accuracy, performance/allocations, physical device and DI creation evidence remain NOT_RUN; persisted/editable LEFT_HAND is still ignored by profile-overload forwarding and remains a separate open B18/B19 defect.


## B18/B19 profile handedness handoff checkpoint, 2026-10-12

[Bounded handoff](../audits/math/report.md#b18b19-profile-handedness-handoff-checkpoint-2026-10-12) has HIGH proposal5DBEEF96/final source C2905A41 PASS. Exactly two imports and one profile argument consume existing typed twistDirection; raw Boolean/default and parser/formulas/API/schema/UI/units remain unchanged. LH and existing aliases forward correctly, with RH/unknown/empty/null unchanged. Actual domain5/3FAIL and real-LH publication1/1FAIL become unchanged5 and full9 PASS; named pointmass3/solver17/integration2/VM33/async20/clock10 bring99 PASS/native0 and48 actual compiler false records. V1 missing-argument rejection, first resumed Access-denied/stale XML failure and all old artifacts remain preserved; no oracle/tolerance tuning.

This closes W17's separate profile handoff subset only. Raw sign mirrors and exact forwarding/publication equality do not calibrate spin/AJ empirical accuracy. Stored inches/grains/FPS2600->Float792.48m/s and moist-density recomputation remain. Six byte prefixes,4811 inherited leaves and unrelated tracked diff are exact; original99/current102 matrices are unchanged. W17 docs now have final HIGH26569C08. Runtime/allocation, DI, physical accuracy/device lifecycle remain NOT_RUN; device parity TODO after software work with no emulator/ADB/ARTEMIS. Wider groups and final source reconciliation remain open.


## W20 unsupported turret revolution display checkpoint, 2026-10-12

[W20 checkpoint](../audits/math/report.md#w20-unsupported-turret-revolution-display-checkpoint-2026-10-12) has bounded source/test HIGH PASS7CEDB6FF/39 pins and unchanged native6/6 PASS, exit0 (baseline6/5FAIL/1 compatibility PASS).

The existing click-size preference supplies angular value per click, but no actual turret revolution capacity. W20 withdraws the elevation REV calculation based on assumed 100 MIL/60 MOA clicks per turn and both knobs' modulo-100 progress arcs. Counts, angular values, gust text, dialed toggle/reset, neutral rims and twelve fixed grooves remain. No physical capacity, calibration, new API/schema, solver formula or unit change is introduced.

The measured desktop annuli33..46dp/density1 retain neutral rims672 each with zero primary-blue pixels; original blue336/94 demonstrates the withdrawn arcs. Counts/angles/gust/toggle/reset compatibility already passed baseline and stays GREEN. Five hunks/six operations preserve public/private contracts; strict byte-equality evidence replaces stopped inverse-preparation attempts. Compiler records distinguish23 selected from22 executed incremental=false.

This supersedes only the unsupported revolution-display subset. Physical rotation/calibration remains scoped and unverified. Desktop native software conformance does not establish field/scientific accuracy, runtime/allocation or physical-device behavior; DI correctness under invocation-only Koin compileSafety=false is NOT_RUN. Crucial device paint/touch/toggle/reset parity remains TODO after software work; no emulator/ADB/device/ARTEMIS ran. Current 102 cases/original 99 matrices and historical findings remain unchanged; current-source reconciliation is NOT_RUN, with B13/B10 near-range and A08 still open.

B18/B19 source C2905A41/141 pins,99 PASS and documentation035B18FC/24 pins remain historical closures. This append preserves old prefixes and awaits separate HIGH documentation review.


## B13 dormant interpolation and node-guard repair, 2026-10-12

[B13 checkpoint](../audits/math/report.md#b13-dormant-temperature-interpolation-and-profile-guards-2026-10-12) records the bounded four-file source repair and HIGH source PASS6AA94137. Internal/shared domain and private equivalent feature guards validate every raw node regardless of enabled flag, preserve invalid legacy visibility/prior valid draft without JSON encoding, block direct Save and recover after removal. Interpolation uses Celsius/FPS/FPS-per-F with Double affine intermediates, represented equality and positive finite final Float. No API/schema/UI state/resources or PrepareDraft change occurred.

Original RED12/6,14/1 grouped,81/3 and first GREEN81/2 remain preserved. Fresh final VM81 PASS follows exactly two HIGH-approved source-derived save-counter corrections; all numerical fixtures/tolerances stay frozen. Prior unchanged classes78 PASS yield aggregate159 selected PASS. Validator/dormancy FIRST and later GREEN-only assertions remain qualified. This append awaits fresh combined HIGH review and records fresh docs/OKF gates separately in its handoff packet.

Live solver node consumption, full zero-temperature/environment context, node-specific feedback, empirical thermal calibration and atomic title/save/selection remain OPEN. Performance/allocation, DI under bypass and hardware/device checks are NOT_RUN; crucial device checks remain TODO after software work, with no emulator/ADB/ARTEMIS. Current102/original99 and historical W20 source/doc/archive closures remain exact history; complete current-source reconciliation is still open.


## B10 near-zero interpolation checkpoint, 2026-10-12

The bounded near-zero endpoint subset is repaired after the preceding fresh HIGH mechanical/source/science/docs PASS. The immutable [mechanical packet](../audits/math/reference/b10-nearzero-review-packet-v1.json) remains historical; its pinned endpoint source is the archived snapshot, while the current math source intentionally advances. The [execution freeze](../audits/math/reference/b10-nearzero-execution-freeze-v2.json) records the three test sources and unchanged reference inputs/bounds before any app output. The independent NORMAL/STRICT DOP853 + Brent reference already passed four integrations with one near/apex/far event each and no convergence violations. Neither those generators nor old point-mass oracles were rewritten or rerun.

Fresh named seam RED is 14 tests / 8 genuine first-assertion failures / 6 controls, exit 1; the analytical 10.8 m crossing previously returned 12 m. The initial sandbox access-denied exit 5 has no fresh XML and is not numerical RED. Unchanged seam GREEN is 14/14; frozen strict physical 100/200 m and imperial equivalents are 4/4. Four full-trajectory snapshots preserve every result/parameter/row/dense field and exact Float bits except nearZeroDistance, through a separately frozen capture fixture (baseline 1 PASS, GREEN 1 PASS). Grouped assertions after an initial failed assertion, including remaining nonfinite inputs, are GREEN-only evidence.

Only the internal primitive helper changes: all five inputs must be finite; previous y is negative, current y nonnegative, and x advances. Double affine interpolation precedes one Float conversion; the represented crossing must remain finite and satisfy the old strict >0.5 m and <farZeroMeters-1 m exclusions. Both eligibility decisions use the crossing rather than the endpoint. Finite intermediate overflow cases pass. The existing null-only caller guard, public interfaces/model/schema, stored units, Locale.US, bore solve, Float semi-implicit main integration (dt .00025 s), Double RK4 zero integration (max step .001 s, .0005 m residual, 1e-7 rad width), drag/constants, and apex update remain byte-identical outside this helper. No per-step arrays or collections are introduced by source.

Named domain compatibility is 7 Math + 2 prior Reference + 1 Unreachable + 10 Energy + 5 Calculate use case + 12 BallisticMath = 37 PASS. Downstream is 34 ViewModel + 7 Exporter + 9 Robolectric Compose Screen = 50 PASS. Together the twelve final named classes are 106 PASS with twelve native exits 0 and no errors/skips; baseline capture is separately counted. There are 60 actual incremental=false compiler doFirst records across the test invocations; selected records alone are not execution. Native downstream calls use the reviewed invocation-only conditional Koin compileSafety bypass: DI correctness is NOT_RUN. Runner logs retain emitted summaries/failure excerpts, not complete Gradle stdout/stderr; fresh XML is archived before subsequent class execution.

The frozen engineering bounds are near100 <=1 m / near200 <=.25 m, apex distance <=1 m, apex height and far ordinate <=.002 m, with exact requested tagged-Float far metadata; imperial distances/bounds divide by .9144 and heights by .0254. Passing these two model fixtures does not establish universal or empirical field accuracy. Runtime timing/allocation, hardware/device lifecycle and current-source final reconciliation are NOT_RUN. Crucial device near-zero/table/units/export parity remains TODO after software work; no emulator/ADB/device/ARTEMIS ran. Apex-origin omission remains a separate OPEN B10 subset; A08 and the wider queue remain unfinished. Original 99/current 102 case matrices and historical findings are preserved. Earlier Astra history and the user's later Sol 6.1 HIGH-review/MEDIUM-implementation policy remain chronological history; no retrospective approval is claimed.

This append closes only the confirmed endpoint/interpolation subset. Fresh combined HIGH review is pending; documentation/OKF native exits and preservation proofs are separately pinned in the [execution outcomes](../audits/math/reference/b10-nearzero-execution-results-v2.json), followed by the immutable combined packet `b10-nearzero-execution-review-packet-v2.json`.


## A08 bounded direct-input repair, 2026-10-12

The [checkpoint](../audits/math/report.md#a08-direct-input-and-exact-par-dialog-checkpoint-2026-10-12) implements the fresh HIGH plan's exact-decimal par guard, service stage/monitor entry guards and detector setters only. Original source hashes matched immediately before writes. Frozen tests precede outputs; actual RED dialog20/13, service26/19 and detector7/4 becomes unchanged GREEN53. Captured enabled Apply handler independently rejects current invalid raw; initial1501/MAX precision, untruncated MAX bounds and finite/nonnegative compatibility are retained. No source-derived fixture correction or tolerance change occurred.

Named compatibility31 and boundary53 give84 PASS/nine final native exits0 with fresh archived XML. Access denial/Koin compilation were NOT_EXECUTED, not RED. [Execution results](../audits/math/reference/a08-direct-v1-execution-results.json) pin exact replacements/outside bytes, diagnostics and clock authority. Conditional existing Koin compileSafety bypass is invocation-only; DI correctness NOT_RUN. All timing/DSP loops and par subtraction remain unchanged; bounded MAX software scheduling, independent strict >180s inactivity and real collector300/301/model-MAX controls do not implement a new deadline.

Six append-only doc updates preserve prefixes/history; near-zero106 PASS/HIGH7988184B and original99/current102 remain unchanged. The demonstrated A08 input subset awaits fresh combined HIGH closure; A04 STOPPED3/inactive/full-class exclusion, A06 delay/target-shot/inactivity policies, B10 apex-origin and final current-source reconciliation remain open. Runtime/allocation, empirical acoustics and physical device capture/foreground/notification/IME/cursor/lifecycle are NOT_RUN, device TODO after software. No emulator/ADB/ARTEMIS/install/reset/cache deletion/commit occurred.


## A08 decimal expansion guard supplement, 2026-10-12

The earlier combined HIGH review of immutable packet CAF14140CE452DFBE4DC903B62343AD1DE570DA21F8EB5DE22333B5743079EC7 failed on one parser-cost issue: movePointRight(3) preceded the MAX rejection and could expand a short positive-exponent coefficient. This [frozen supplement](../audits/math/reference/a08-decimal-v1-freeze.json) changes only the private parser's three-line span: parse seconds, compare exact [0.001, BigDecimal.valueOf(Long.MAX_VALUE,3)] seconds, then convert accepted values and retain down-truncation. It adds no cap, public seam, units/schema change or deadline policy. UI raw text, callbacks, confirmation checks, initialization/formatting and exception handling remain exact outside that span; service/detector sources and all three original boundary classes are untouched.

The new reflective actual-private-parser class10 passes before and after; baseline is compatibility PASS, never behavioral RED. Fixed safe 1e1000/1e-1000, scientific MIN/fraction/MAX and adjacent untruncated bounds preserve rejection/acceptance. The unchanged real dialog class20 passes postpatch, giving30 final selected PASS/two final native exits0, no errors/skips. Fresh XML and environment/probe output are archived. Safe 1e1000 has parsed precision1/scale-1000 versus legacy movePointRight precision1004/scale0; the exact seconds precheck rejects it before that expansion. [Source proof](../audits/math/reference/a08-decimal-v1-source-proof.json) establishes the branch order and outside bytes, not a latency or universal complexity claim. Android's [movePointRight contract](https://developer.android.com/reference/java/math/BigDecimal#movePointRight(int)) and [OpenJDK21 implementation](https://raw.githubusercontent.com/openjdk/jdk/jdk-21%2B35/src/java.base/share/classes/java/math/BigDecimal.java) explain negative-scale normalization.

This explicitly supersedes earlier O(input length) decimal-processing claims: strict linear arbitrary-precision parse/compare cost is not established. The repair avoids out-of-range conversion coefficient expansion; measured latency/distributions, thread allocations and runtime OOM are NOT_RUN. No giant exponents were executed. One sandbox Access-denied exit5/no fresh XML is NOT_EXECUTED; one CRLF/LF literal precondition failed before writing, and an early overlapping run is NOT_VERIFIED/unusable repaired evidence. All are retained in [preparation diagnostics](../audits/math/reference/a08-decimal-v1-preparation-diagnostics.json); unchanged green2 ran after the completed patch.

Original A08 genuine RED53/36 failures/17 controls, GREEN53+compatibility31=84 PASS/nine exits0 remain historical, without rerunning untouched service/DSP suites. Earlier14 launches/two NOT_EXECUTED and nine compiler-blocked records are not numerical RED;143 actual doFirst incremental=false records and156 selected across13 graphs remain separate historical counts. New selected/doFirst diagnostics are separately pinned; invocation-only conditional Koin bypass leaves DI correctness NOT_RUN. Near-zero106 PASS/HIGH7988184B, original99/current102 matrices and all old history/prefixes remain exact. A04 STOPPED3/inactive, A06 timing policies, B10 apex-origin and final current-source reconciliation stay OPEN/NOT_RUN. Physical capture/foreground/notification/IME/cursor/lifecycle, field accuracy and allocation parity remain NOT_RUN/device TODO after software; no emulator/ADB/ARTEMIS/install/reset/cache deletion/shared process kill/commit occurred. Fresh HIGH review must close this performance guard before A08 completion; this append makes no retrospective approval claim.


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


## Domain review registration recovery, 2026-10-12

The completed fresh Sol 6.1 HIGH domain review is registered from six saved transport chunks after the preceding writer stopped at an account limit before live registration. This MEDIUM recovery is transcription and registration, not a new audit or retrospective approval. The [whole-file attestation](../audits/math/reference/domain-registration-recovery-v1/parent-transcribed-whole-file-attestation.json) preserves all70 paths, case IDs,240 literal anchors, reasons and original reviewer roles.69 transmitted source hashes match; ResetActiveCalibrationUseCase has an invalid-length transmitted SHA despite unchanged source/cohort/old-baseline hashes. Its original payload remains exact and its route remains REVIEW for fresh HIGH verification; the [exception record](../audits/math/reference/domain-registration-recovery-v1/transport-exception.json) pins both values. Original HIGH scope was70 files/5850 lines with63 mathematical routes and7 nonmathematical exclusions. Delegate/dormant roles translate to caller/implementation, except the pure UnitConverterUtil typealias remains alias; original roles are retained. The other373 route records remain exact. MAPPED establishes whole-file source routing only, never scientific PASS.

Four independent cases B23-B26 receive their completed HIGH initial bounded source/unit-composition audit. The [exact initial audits](../audits/math/reference/domain-registration-recovery-v1/initial-case-audits.json) preserve branches, units, provenance limits, callers and separate dispositions: source composition PASS; science UNVERIFIED; runtime and focused numerical tests NOT_RUN; no new confirmed numerical defect or production fix authorized. Current inventory107 extends original99 through O05/W21/W22/W23 and these four cases; earlier99/102/103 counts and pending-review statements remain chronological history.

B23 uses fixed10mph (4.4704m/s) crosswind with nonnegative flight-time lag and angular mean times1.5 gust. B24 uses fixed3mph (1.34112m/s) perpendicular lead times flight time. B25 uses fixed.254m height, current integration-step vx/vy and zero fallback at angle<=.001rad; it does not interpolate station slope. B26 uses fixed10-inch circle,1MOA sigma, .01m sigma floor and centered Gaussian-style cumulative probability. These independent table policies cannot inherit sniper or WEZ accuracy.

Vector3D operators remain dormant B04, not a new case; group capacity/color/index is cosmetic O04 and not T19. W09 remains withdrawn empty-list compatibility. B03 dry zero/live moist density and independent B17/B22 remain distinct. B10 apex-origin/all-input transfer UNVERIFIED_SOURCE_LEAD, bounded near-zero106/two-fixture horizon evidence, B13 prior159 PASS with live powder/nodes handoff OPEN, BryanLitz5/2 FAIL, A04 STOPPED3 inactive and W11 IME STOPPED3 remain unchanged. Runtime/allocation, field accuracy, device lifecycle and DI under historical bypass remain separate NOT_RUN. No application/configuration/test/tooling source changed and no app test, emulator, ADB, ARTEMIS or commit ran. The inherited NUMERIC regex mojibake is deferred to a fresh tooling task; it supplies no coverage proof.

A fresh independent HIGH registration review is pending. Native documentation/OKF outcomes, exact input/archive hashes, preservation checks and review scan archive are pinned in the [recovery packet](../audits/math/reference/domain-registration-recovery-v1/review-packet.json). This packet precedes final live scan publication to avoid a self-hash cycle; the final current pair is validated separately. Earlier review packets and historical sentences are preserved byte-for-byte.


## Favorites/settings initial source review findings, 2026-10-13

The completed fresh Sol 6.1 HIGH review is [registered with exact payload](../audits/math/reference/favorites-settings-record-v1/open-source-leads.json); registration is documentation work, not remediation. B17/U06 FAV_B17_RESTORED_EXISTING_DRAFT_SG is CONFIRMED_SOURCE_FIELD_MISMATCH_RUNTIME_NOT_RUN: existing-profile draft geometry is displayed/saved but persisted geometry drives initial Sg. Severity is result/input incoherence; empirical accuracy remains UNVERIFIED. Independent t^-2 fixture shape, twist-only/length-only/combined drafts, new-profile control and edit recovery need meaningful regressions. No fix or executed regression is claimed.

U06 FAV_U06_LATE_INIT_OVERWRITES_CURRENT_FORM and FAV_U06_LATE_SAVE_PUBLISHES_IN_NEW_FORM are UNVERIFIED_SOURCE_SCHEDULING_LEAD, concerning current physical form/baseline and newer draft/success publication after suspended init/save across same-key reset/reentry. They need delayed real-use-case repository/Flow tests of actual values, persistence, dirty/draft state and callback consumption, including old error paths. Older saveA remains authorized; the lead concerns its publication into newerB. Device/runtime occurrence remains NOT_RUN.

All three repairs are deferred until all initial audits complete and a separately authorized HIGH-reviewed proposal/MEDIUM execution. APP-02 partial writes and B13 dormant/live-context scientific limits, historical failures and STOPPED3 entries remain unchanged. No application/configuration/test/tooling source changed and no app test, benchmark, emulator, ADB, ARTEMIS or commit ran. [Recording packet](../audits/math/reference/favorites-settings-record-v1/review-packet.json) pins documentation gates and preservation separately from scientific/runtime status.


## Sniper initial source review registration and pending leads, 2026-10-13

The [exact 37-file source review](../audits/math/reference/sniper-source-record-v1/parent-transcribed-whole-file-attestation.json) registers new [W24 full initial HIGH audit](../audits/math/reference/sniper-source-record-v1/w24-initial-high-audit.json) before routes: bounded source0..90 delayed tick/pause/reset/mm:ss semantics PASS, elapsed wall/monotonic timing accuracy UNVERIFIED and scheduler/pause/background policy OPEN. No tick/header regression or timing measurement ran. W18 remains separate; U24 is reserved and untouched. Inventory108->109 records an initial audit, not remediation.

[Full pending leads](../audits/math/reference/sniper-source-record-v1/open-source-leads.json) retain W13/W23/O02/B16 metric footer stored-vs-estimated gust as SOURCE-CONSISTENCY LEAD; W15/U01/U19/O02 raw NaN card-distance roundToInt as SOURCE/API-CONFIRMED REACHABLE LEAD; W15 portrait stage/card-ID highlight as SOURCE-CONFIRMED PRESENTATION LEAD. Each exact trigger/parameter/guard/output flow and meaningful public-path regression shape is retained. None is an executed RED; runtime/regression NOT_RUN. Product semantics for estimated footer must be clarified; raw NaN rejection/render policy and correct card-ID consumer need separately authorized repairs after all initial audits. No production/test/tool/config edit occurred.

Historical failed SHA accounting and one explicitly authorized metadata-only correction/final PASS remain chronological evidence, distinct from source mutations and prior runtime failures/STOPPED entries. W21 raw audit historical overflow attribution does not withdraw its later documented dormant bounded repair. All science/performance/hardware/model/truing/cancellation limits and old packets remain independent and byte-preserved. [Recording packet](../audits/math/reference/sniper-source-record-v1/review-packet.json) pins documentation gates and preservation; fresh HIGH registration review is pending.


## Timer and scoring source registration with existing limits, 2026-10-13

[Completed exact40-file HIGH routing proof](../audits/math/reference/timer-scoring-source-record-v1/parent-transcribed-whole-file-attestation.json) records37 mappings(18 implementation/19 caller),3 exclusions,244 literal anchors and13 existing IDs; inventory109/W24 remain and U24 reserved. No new audit case or app repair.

[Five complete leads](../audits/math/reference/timer-scoring-source-record-v1/open-source-leads.json) retain H01/U19 independent share Int products/sign overflow as PINNED_EXISTING_OPEN_LIMITATION after the protected Long repair. Actual-share Major/Minor/category/penalty threshold regressions with independent Long references are proposed, NOT_RUN. A06 immediate-skip overflow is WITHDRAWN/NOT_DEFECT_MODULAR_SUBTRACTION; extreme-delay/target/inactivity/Steel policies remain OPEN. Async draft ownership/stale publication and H04 APP-16 re-entry remain existing OPEN, without reproduced race/device failure. A04 active timing defects remain KNOWN_FAIL/STOPPED3/inactive prototype; full detector class/fourth hypothesis prohibited.

A08 original84+stable30/closed A1C21 packet/exact precheck remain protected with no new recertification. Acoustic calibration, physical rules, arbitrary-precision/runtime/allocation/device/notification/foreground/IME remain separate NOT_RUN/UNVERIFIED. Windows206 failed before process creation then short metadata validation passed; transport lost-store recovery is disclosed, not silently erased. [Recording packet](../audits/math/reference/timer-scoring-source-record-v1/review-packet.json) pins actual docs gates/preservation and awaits fresh HIGH registration review.


## Shared source registration and U24 open failure, 2026-10-13

[Completed 67-file HIGH proof](../audits/math/reference/shared-source-record-v1/parent-transcribed-whole-file-attestation.json) registers 23 mappings/44 explicit exclusions and 287 literal entries (273+14; nine inherited duplicates, no removals). Other 376 routes and historical bytes remain exact. [Full initial U24 HIGH audit](../audits/math/reference/shared-source-record-v1/u24-initial-high-audit.json) precedes inventory 109->110 registration after W24. Historical educational exclusion is chronologically superseded, not removed. U24 source confirms mixed yard-MOA/metre-MRAD products without unit context and metre ZERO_DISTANCE labeled yards; correctness FAIL_SOURCE_CONFIRMED and TARGET science FAIL_UNIT_CONSISTENCY. Broader guidance/catalogue/field accuracy UNVERIFIED, repair OPEN; separate HIGH plans own design/repair decisions.

[W15/U23 leads](../audits/math/reference/shared-source-record-v1/open-source-leads.json) retain chart label cache source growth and generic remembered editor prop/validator behavior without measured heap/live production acceptance failure. No repair, regression or app runtime test ran. All protected historical limits, STOPPED3 entries and bounded repairs remain independent. [Recording packet](../audits/math/reference/shared-source-record-v1/review-packet.json) pins actual documentation gates/preservation and awaits fresh HIGH registration review.


## Resource source registration and open wording findings, 2026-10-13

[Completed98-row resource proof](../audits/math/reference/resource-source-record-v1/physical-resource-review-table.json) records75 U19 AUDITED_OPEN strings,13 bounded text exclusions and10 individually viewed binary icon exclusions. [99 Serbian sentinel keys/caller rows](../audits/math/reference/resource-source-record-v1/serbian-sentinel-findings.json) retain SOURCE_FAIL; unsupported MV-control badge under U19/B13, quarter-MOA wording under U02/T07 and sub-mm promise remain pending repairs. Slovak mass-label lead remains qualified dormant, not a live conversion failure. Science/translation semantics UNVERIFIED, physical obligations OPEN; no new case, source repair, model PASS or runtime test. [Registration report](../audits/math/report.md#resource-source-registration-and-bounded-presentation-audit-2026-10-13) and [packet](../audits/math/reference/resource-source-record-v1/review-packet.json) preserve exact provenance,345 code routes,inventory110 and all historical prefixes/packets. Fresh HIGH registration review pending.


## Recorded case reconciliation, 2026-10-15

The [case matrix](../audits/math/final-case-matrix.md) records all110 inventory IDs against446 current source routes. Historical766 discovery partitions446 then-current paths plus320 preserved archival copies; the approved exact-context scanner now discovers446. Source/proof/inverse joins establish routing only. Initial99 Astra and11 later initial audits, bounded repairs, confirmed historical failures and current withdrawals remain attributed with exact evidence.

Current U24 distance callbacks are withdrawn; wider education remains UNVERIFIED. Current bounded Favorites, Sniper, Shared, Target, Timer and H04 corrections retain their independent review scopes and remaining runtime/policy limits. Resource physical review stays AUDITED_OPEN and generator REVIEW; science/translation remains UNVERIFIED. All six qualified desktop performance groups remain separate from causal or physical-device claims. A04/W11/W20 remain STOPPED3; A06 overflow stays withdrawn; Bryan Litz failures and APP02/APP16 software policies remain explicit.

Existing adb was unavailable; physical checks are NOT_RUN and the exact-case checklist remains TODO_AFTER_SOFTWARE. Scientific references, DI assembly and software policies are separate work. [Actual final batched verification](../audits/math/reference/final-case-matrix-v1/gate-outcomes.json) is recorded without predicting success; no application tests or benchmarks were rerun. This completes scoped documentation/tooling reconciliation only, not a universal mathematical, scientific or hardware audit. Final HIGH matrix review and parent-owned source-scan publication remain separate.


## Final nondevice integration checkpoint, 2026-10-19

The [v2 integration record](../audits/math/reference/final-case-matrix-v2/report.md) and
[case matrix](../audits/math/final-case-matrix.md) supersede older current-status paragraphs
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
