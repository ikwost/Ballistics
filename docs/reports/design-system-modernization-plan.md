---
type: Implementation Plan
title: Design system modernization with compatibility gates
description: Reconciles the modernization proposal into three phases with explicit presentation contracts, consumer gates, and unexecuted acceptance requirements.
tags: [design, planning, compatibility, verification]
sources:
  - resource: ../../AGENTS.md
  - resource: ../agent-workflows.md
  - resource: ../architecture/design-system.md
  - resource: ../architecture/implementation-status.md
  - resource: ../../core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/components/BallisticSpecNoticeBanner.kt
  - resource: ../../core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/modifier/BounceClickModifier.kt
  - resource: ../../core/ui/src/main/java/com/eli/ballisticspec/core/ui/components/chart/BallisticTrajectoryChart.kt
  - resource: ../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/components/ShotTimerDialogs.kt
  - resource: ../../feature/settings/impl/src/main/java/com/eli/ballisticspec/ui/settings/components/TopBarCustomizationBottomSheet.kt
  - resource: ../../feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/match/MatchManagementViewModel.kt
status: stable
---

# Design system modernization with compatibility gates

> **Status update (`2026-11-20`):** Phases 1–3 completed and verified in [execution-state.json](../../context-optimization-evidence/design-modernization-20261108/execution-state.json) (`ALL PHASES COMPLETE`, 26/26 mandatory suites PASS under the 2026-11-09 task-scoped verification policy); the initial [change-record.json](../../context-optimization-evidence/design-modernization-20261108/change-record.json) and [scope-status.json](../../context-optimization-evidence/design-modernization-20261108/scope-status.json) remain preserved baseline records. Pre-completion "paused" statements below are historical pre-execution planning text superseded by that completion record.

## Decision and scope

This is the proposed v2.2 execution plan after six review passes of the external v2.1.0 proposal. It is a plan, not a shipped contract or application verification report. The original execution prompt is **not ready**: its contradictory instructions, incomplete gates and incorrect source premises must not be executed verbatim. *(Historical pre-execution planning state — superseded by [execution-state.json](../../context-optimization-evidence/design-modernization-20261108/execution-state.json): at planning time, partial P1-A application source and focused tests existed in the worktree, no phase was complete, and implementation was paused.)* This document makes the corrections explicit; it does not promise that review alone prevents every regression.

Deliver a more consistent Material3 design system: reusable metric, navigation, FAB, banner, input-modal, photo-picker and turret presentation; centralized typography/palette ownership; accessible touch regions and responsive layouts; localized labels; and measured reductions at confirmed expensive UI sites. Preserve domain outputs, physical coordinate meaning, persistence, permissions and navigation lifetimes.

Use the [178-round reconciliation](design-system-modernization-rounds.md) as the complete scope register. No original round disappears. `PRESERVE` means retain current behavior and reconcile the original shipped claim; it does not attest that the original claim was true. `IMPLEMENT` is a planned delta, not completed work. `VERIFY` requires inspecting the identified current source and making the change only if a demonstrated gap exists. `OPTIONAL-PRESERVE` retains existing behavior for the source proposal's optional reset-policy item; it does not authorize a new confirmation/undo policy. No mandatory item may be silently deferred. An unresolved mandatory acceptance requirement holds completion. Creating a primitive does not close a round that also requires adoption: that row closes only after every designated feature consumer migrates and its gates pass. `P3-*` in the register means all affected Phase 3 integration slices, not an optional later follow-up.

User instructions, runtime permissions and [repository policy](../../AGENTS.md) govern. Current curated contracts and exact current source determine the baseline. This plan corrects the conflicting external proposals; it does not override an existing product contract or authorize a contract-test waiver. Load each affected feature skill before its implementation slice. Keep one writer. Never commit, launch ARTEMIS, clear storage, change hooks/configuration to bypass checks, or reset/restore the worktree as recovery.

## Task-scoped owner decision (2026-11-09)

The owner directed: "update plan, no need for emulator usage at all, use android cli preview render for ui testing, its enough". Android CLI discovery of actual FQNs, rendering and **visual inspection of the resulting PNGs** are the sole visual UI acceptance route for this modernization task. No emulator/device/ADB/instrumentation prerequisite or gate applies. This dated scope decision governs this plan and register, including inherited workflow language; it does not change global repository policy. Device-only certification is **OUT_OF_SCOPE**, never PASS, and is not a physical-only completion blocker. Preserve archived FAIL/NOT_RUN evidence. All 26 mandatory suites, affected supplements, G01..G14, C01..C16 functional assertions, boundaries, strings, docs, independent review and applicable host performance evidence remain required.

| Property | Required preview/host evidence | Excluded certification |
| :--- | :--- | :--- |
| Sheet, bars, IME | Explicit zero/nonzero system-bar and IME-inset previews at compact/short/expanded sizes; C01 named host/Robolectric bounded-viewport, caller-scroll, last-action and dismiss assertions; review inset ownership. | Actual OS keyboard delivery/system-bar integration. |
| Focus/accessibility/activation | Focused/disabled/loading previews; C03/C06/C14/C15 named host semantic-tree, complete-value, key/semantic activation, haptic-callback, deduplication and reorder assertions; preserve modal/focus ownership. | TalkBack speech/focus trapping and physical haptic sensation. |
| Photos/permissions | Mandatory absent/loading/error/ready previews; C08 host close-before-action, once-only callbacks and denied/cancelled result-retention traces; preserve launcher/permission/image-lifetime owners. | OS permission prompts and camera/gallery delivery. |
| Canvas/touch | Density/zoom/bounds/RTL previews; C05/C09/C11 host coordinates, hit regions, overlap, pinch/pan/loupe and cancellation fixtures; retain locked masks/physical axes. | Physical gesture dispatch and effective device touch-region certification. |
| Lifecycle/hardware/restoration | C12/C13/C16 named host cancellation/epoch tests, controlled lifecycle/recreation/result fixtures and source-contract preservation; retain domain suites. | Actual process death, services, DSP/device timing, sensors/BLE/hardware behavior. |

Map prospective C01..C16 assertions to real host/Robolectric class/methods before their slice closes; prospective fixture names are not execution evidence. A render cannot PASS a host behavior test, and a host fixture cannot certify an excluded property.

### Operational roles and bounded handoffs

| Assignment | Requested dispatch model | Reasoning | Ownership |
| :--- | :--- | :--- | :--- |
| UI preview/testing/evidence | `gpt-6.1-terra` (Terra 6.1) | high | Design UI/host tests and author needed test fixtures, execute selected host tests/previews and record evidence after implementation resumes; receive sole-writer handoff for test/evidence edits. |
| Code and preview review | `gpt-6.1-sol` (Sol 6.1) | high | Independent read-only review of stable candidate and acceptance coverage. |
| Implementation/source execution; this documentation revision | `gpt-6.1-sol` (Sol 6.1) | medium | Own implementation/source edits within its sole-writer assignment; this documentation assignment owns only both reports and mutable execution state. |

These are requested host dispatch parameters, not backend model-introspection proof. Use `fork_turns="none"` for model/reasoning overrides and pass bounded task, allowed paths, candidate, contracts and evidence context. No silent model fallback: report unavailable dispatch and seek owner direction for substitution. Keep one writer including parent; read-only reviewers may run in parallel. Transfer sole-writer ownership to Terra for authorized test-fixture/evidence edits and back to Sol for implementation/source edits; Sol does not permanently own every repository write. Handoffs record actual dispatch parameters, owned files, source/fixture hashes, commands/native statuses, paths, unresolved failures and ownership release. Serialize builds/renders against a stable candidate and invalidate only affected evidence after edits. Reuse known contracts and valid results; avoid repeated full scans/unrelated reruns. *(Historical pre-execution handoff note, superseded by [execution-state.json](../../context-optimization-evidence/design-modernization-20261108/execution-state.json): at planning time, documentation validation was allowed while application tests, builds and preview renders were paused.)* Role labels authorize no child writers, installs, hooks/configuration changes, commits or ARTEMIS.

## Source identity and review lineage

The external input directory was `<external-brain-dir>/2df45cd7-7821-44d3-b74f-d74ce38e793a`. These inputs were read and hash-checked; they are not portable repository dependencies:

| Input | SHA256 |
| :--- | :--- |
| `final_execution_plan.md` | `F1E13C4AD78DC7E71AC637A90ACE4D94C002BF013E70270614D87F56CAEBBC10` |
| `design_system_audit_plan.md` | `34A8D3FEA4C9E9B97AD5C850411EA7125A00E02774BC942D44D791E9722C1EE5` |
| `design_system_plan_impact_audit.md` | `75A54A446C618DB840673C60281BD347DB464B581B7F6264D4A316DE85A650D3` |

Review baseline HEAD: `188df0dc56e3cf80c24b379c614050204aa43f14`. Initial worktree: staged `gradle/libs.versions.toml` changes (AGP, Navigation3, Koin plugin versions) and untracked `.serena/logs/`. Preserve both. Their presence is not evidence that application tests pass on this worktree. Before implementation, re-record HEAD, staged/unstaged/untracked inputs, source hashes and the full intended candidate scope. Re-evaluate affected findings when inputs change.

The impact audit links another brain directory, uses obsolete source paths, and conflicts with three-mode theme preservation and dynamic locale discovery. Its A1/A2/B1..B5/C1..C7 hazards are retained below as G01..G14; conflicting remedies and obsolete round numbers are not executable instructions.

### Additional grilling passes 4, 5 and 6

| Pass | Challenge established by current source/review | Required correction |
| :--- | :--- | :--- |
| 4 | Adding a color parameter can change the notice banner's positional/trailing-lambda callable shape. | Preserve the existing overload; require a distinct appearance argument for the new overload; compile old call forms. |
| 4 | `bounceClick` can own interactions/haptics/clicks as well as a Material control. | One activation owner, shared interaction source, one documented haptic policy. |
| 4 | Generic input dialogs can collapse blank, invalid, disable and dismiss into one behavior. | Hoisted raw strings and separate callbacks; feature-owned parsing and commit rules. |
| 4 | Feature turret types and photo launchers could leak into core UI. | Presentation-only inputs/callbacks; existing facades own interpretation, permissions and lifecycle. |
| 5 | Shared primitive edits reach real feature consumers during Phase 1. | Gate each change against its existing consumers immediately, not only at final integration. |
| 5 | Identical-pixel requirements conflict with intended design improvements. | Lock contractual geometry and behavior; declare allowed presentation changes separately. |
| 5 | The claimed shipped node migration is not present in `bounceClick`. | Preserve current implementation; do not smuggle a modifier rewrite into a preservation task. |
| 6 | Blanket live regions on the timer would attach announcements to frequently changing elapsed-time descriptions. | Event-based, deduplicated announcements; never announce every elapsed-time or RMS update. |
| 6 | `ExportQrDialog` receives an already-built bitmap; export runs in the ViewModel's injected dispatcher. | Do not add encoding or another worker to the dialog. Verify the producer before any optimization. |
| 6 | A green preview catalog and resource-parity gate can omit new components, configurations or hardcoded source strings. | Explicit preview/acceptance coverage and separate source-string review; preserve each gate's actual scope. |
| 6 | Even corrected prose can conceal omitted rounds or invented test coverage. | Exactly 178 numbered dispositions, all 26 mandatory existing selectors, separate prospective checks and final independent review. |

Source queries for declaration quick-info on `ExportQrDialog` and `BallisticSpecDialog` failed with Serena HTTP 500 / `DocumentationNotSupportedException`. A narrower exact-body retrieval recovered `ExportQrDialog`; no claim about uninspected dialog internals or dependency default colors follows from the failed lookup. Do not change plugin configuration as recovery.

## Invariants and permitted improvements

The 14 historical hazards are numbered independently of the 12 contract IDs in the prompt. Some hazards protect the same contract. Every changed consumer must retain these conditions:

| ID / original hazard | Invariant | Required evidence before the affected phase closes |
| :--- | :--- | :--- |
| G01 / A1 | Shared sheet stays non-scrolling; callers own bounded lazy or scrollable bodies. Insets must not be consumed/applied twice. | C01; real caller host fixture; compact-height explicit IME/system-bar inset previews. |
| G02 / A2 | Auto-resizing text supports intrinsic parents; no `SubcomposeLayout`. | C02, intrinsic-parent composition and resize/font-change cases. |
| G03 / B1 / T03 | Top-centered aspect fit: `left=(canvasWidth-drawWidth)/2`, `top=0`; normalized-to-untransformed coordinates stay physical. Zoom/pan applied once. | Existing coordinate/gesture tests plus target fixtures with narrow/wide images and zoom transitions. |
| G04 / B2 / T03 | Keep world Canvas and separate screen-space loupe Canvas. | `TargetLoupeEdgeRenderingTest`; host pinch/pan/loupe traces and inspected zoom-state previews. |
| G05 / B3 | Start-relative segmented indicator stays start-relative; no manual second RTL inversion. | Existing RTL probe/selected control tests; LTR and RTL previews. |
| G06 / B4 | Retain banner enum values and all three diagnostic color states. | C04; unchanged old variants and diagnostic forwarding. |
| G07 / B5 | Preserve the existing explicit `kotlin.collections.List`, `Set`, `Map` and core model stability entries. Do not broaden to a wildcard or assert arbitrary objects immutable. | Config diff review; unchanged stability inputs. |
| G08 / C1 / T17,T04,W20 | Retain feature facade signatures, physical icon masks/tags, count-node structure and neutral-only turret ring. Preserve responsive sizing; `88.dp` is the tested large-width knob, not a universal fixed size. | `TargetPhysicalDirectionRtlTest`, `TurretCapacityWithdrawalTest`, C05. |
| G09 / C2 / T17,T04 | Sidebar keeps outer clickable semantics on 48dp button and 24dp inner icon. | Existing physical-direction suite and activation-count check. |
| G10 / C3 / W15 | Preserve chart label alpha as well as `onSurfaceVariant`, cache slots/invalidation, locale numerals and result-epoch inspection behavior. | Both chart suites; unchanged locale/style/epoch assertions. |
| G11 / C4 / U23,H04 | Raw String drafts, finite live canonical emission, invalid-draft Save blocking, reset identity and unit-switch behavior remain intact. | Numeric boundary/recovery suites and affected forms. No new cursor/IME guarantee. |
| G12 / C5 / H04 | Full score remains matchable/announced as one intended value; knob counts remain single Text nodes in the unmerged tree. | C03; HF lifetime/reentry suites; W20. |
| G13 / C6 / H04 | Keep existing Activity ViewModel-store and transfer-key ownership; no navigation decorator/lifetime migration. | HF lifetime/reentry suites; diff review. |
| G14 / C7 | Settings confirmation keeps the existing reset resource label and action meaning. | `SettingsScreenTest`; no persistence-policy change. |

Additional invariants: keep `ThemeMode` at SYSTEM/LIGHT/DARK; night vision remains the dedicated HUD mode. Preserve feature-owned photo acquisition and image-retention rules; localized badge font/scale/locale invalidation; reticle physical directions and accessibility strings; par-time `BigDecimal` parsing; delivered-PCM clock and detector logic (A04/A06/A08); H01 scoring; Room schema 13, saved data and JSON settings; unit/canonical values; CSV schemas and byte fixtures; and all feature public facade parameters/defaults. Domain engines, migrations, service/permission behavior and route lifetimes are not modernization targets. Do not restate an invented universal solver algorithm as a new invariant: the [table](../features/ballistic-table.md) and [sniper](../features/sniper-mode.md) engines have distinct current contracts.

Allowed improvements must be recorded per component before editing: spacing, min touch layout bounds, semantic grouping, typography aliases, surface hierarchy and motion. Examples include increasing the photo header's existing 36dp action layouts to non-overlapping 48dp layouts, replacing fixed row heights with a 56dp minimum that can grow with text, and wrapping chips. No blanket pixel-identity claim applies to these intentional changes. Locked turret/sidebar masks and withdrawn overlays remain unchanged. Do not relax a test to accept a regression; an intended contract change requires a separate owner decision.

## Component interfaces and ownership

| Component | Required interface/ownership | Acceptance |
| :--- | :--- | :--- |
| Metric badge / type tokens | Display-only text, optional unit/status presentation, modifier and style. No unit conversion, parsing, mutable counters or persistence. Map existing styles before changing callsites; preserve timer normal/high-visibility sizes. | Tabular numbers, sign/decimal/unit reading order, long text, 2x fonts; no spurious button role. |
| Navigation row | 56dp minimum, not exact height; explicit enabled/action state; leading/trailing slots; caller owns text/resources. | One action node, one callback; grows with localized text; no clipped trailing value at 320dp. |
| FAB family | Material control owns activation. Share one interaction source with `bounceClick`; omit its `onClick`, disable its haptics. Wrapper emits at most one activation haptic according to enabled/loading state. | C06 covers pointer, cancelled press, keyboard and accessibility activation and disabled/loading state. Preserve ripple. |
| Notice banner | Keep existing signature/defaults. Add an unambiguous overload with required appearance/colors argument; retain callback-last calling forms. Default appearance preserves all old variants. Specify border/background/icon/title roles independently. | C04 compiles positional, named and trailing-lambda calls; verifies outer action and nested action independently without double dispatch. |
| Input dialog | Layout shell with hoisted raw String drafts, labels, errors, `confirmEnabled`, confirm/dismiss and optional distinct secondary action. No generic Double parser or automatic blur commit. | C07 and existing feature parser tests; back/outside dismissal does not commit or disable values. |
| Turret composite | Core-UI visual inputs only; do not accept target-impl `TurretDirection` or sniper-impl `SniperFiringSolution`. Facades map signed values, units, direction, confirmation and dial/reset callbacks. | C05 plus unchanged T17/T04 and W20. Preserve null-solution behavior and paired callback order. |
| Photo-picker sheet | Camera/gallery/remove/dismiss callbacks; remove action only when applicable. No permissions, launchers, repository, file creation or URI ownership inside core sheet. | C08: close once, then act once; cancelled/denied acquisition retains current image. |

## Execution order and phase transitions

Keep Phase 1 -> Phase 2 -> Phase 3. The preparation below is a precondition, not a fourth implementation phase. Within each phase, complete one slice and its affected-consumer checks before starting a dependent slice. An absent/failing required check holds that transition. No implementation or test-environment dependency installation is authorized by this document alone.

### Preparation: characterize the actual candidate

1. Record the candidate and initial diffs using the [change record](../../.github/change-record-template.md). Recheck all changed symbols/callers with Serena. Resolve every VERIFY row to existing behavior or a demonstrated missing requirement before modifying that slice; record the evidence and keep the original row visible.
2. Run the complete mandatory suite listed below on the baseline; retain initial failures, selected reports, actual test counts, tool versions and environment. Existing failures remain FAIL and hold readiness unless the owner accepts a scoped exception. A `-Plan` route is not a test result.
3. Capture deterministic pre-change fixtures for every planned visual delta, including contracted glyphs, semantics/callback traces, themes, locale, density, font scale and animation clock. Discover preview FQNs rather than inventing them. For new primitives add deterministic previews during implementation and include each in the coverage matrix.
4. Identify all old source call forms and consumers of changed APIs. Compare full candidate scope, including the initial staged catalog edits, before choosing final gates; do not absorb or discard those edits. Load the relevant feature/design/localization/architecture skills before changing their subsystem.
5. Establish Android CLI preview and named host/Robolectric prerequisites without installs or configuration changes. Discover actual targets/FQNs/flags and map explicit preview state/inset fixtures and host assertions before editing. No phone/emulator/device/ADB/instrumentation prerequisite applies. Missing in-scope tooling leaves required checks NOT_RUN; continue independent work only.

### Phase 1: foundations and compatible primitives

| Slice | Work | Gate before continuing |
| :--- | :--- | :--- |
| P1-A | Inventory existing tokens/components; add metric/type/navigation/FAB/dialog interfaces with deterministic previews. Preserve existing default theme/type values. Add a centralized copy of the current night palette without activating it globally; feature alias migration occurs in P3-B. | C04/C06/C07 where relevant; old call forms compile; inspected new primitive previews; source boundaries and strings. |
| P1-B | Extend banners through compatible overloads, preserve old appearance, define semantic roles and three diagnostic overrides. | C04; named existing banner consumers and both appearance states. |
| P1-C | Fix sheet inset ownership without adding scroll; preserve caller scroll and dismissal. | C01, caller host scroll/dismiss assertions and explicit IME-inset previews; `ParameterExplanationDistanceCallerTest` as an existing consumer supplement. |
| P1-D | Implement intrinsic-safe autosizing, with complete style/constraints/font invalidation and grow-back behavior. | C02; stat/turret card fixtures at intrinsic dimensions, 320dp and 2x fonts. |
| P1-E | Improve counter semantics without changing digit animation or circular-knob Text nodes. Choose full-value semantics deliberately; do not merge multiple independent controls. | C03; `TargetPhysicalDirectionRtlTest`, `HitFactorLifetimeBoundaryTest`, `HitFactorRouteReentryTest`; relevant stat-card consumer fixture. |

At Phase 1 exit run `BallisticUnitTextFieldBoundaryTest`, `RememberedNumericValidationBoundaryTest`, `BallisticNumericEditingRegressionTest` in addition to the slice tests above. Run resource parity/argument gates if resources changed. Render and inspect required core previews and changed feature consumers. Do not postpone shared-consumer regressions until Phase 3.

### Phase 2: shared composites and consumer-safe UI work

| Slice | Work | Gate before continuing |
| :--- | :--- | :--- |
| P2-A | Build the two turret render variants behind presentation-only APIs and photo-picker callback sheet. Preserve legacy facade signatures for later delegation. | C05/C08; render both variants, null/zero/signed states and mandatory absent/loading/error/ready photo states with removal availability. No feature-impl imports in core. |
| P2-B | Align gradient slider track with actual thumb travel. Increase photo-header action layout bounds to 48dp without overlapping actions; model absent/loading/error/ready explicitly as mandatory C08 states. | C08/C09; host hit-region/callback counts; injected preview painter; absent/loading/error/ready previews and cancellation/retention traces. |
| P2-C | Inspect chart allocations first. It already retains four paths. Preserve label `onSurfaceVariant.copy(alpha = 0.8f)`, all cache keys/slots, locale numerals and inspection epoch. Only optimize a measured remaining site. A no-op is correct if the alleged site is already fixed. | Both chart suites, selected physical rendering and measurement protocol below. |
| P2-D | Reconcile grid row keys/content types and typography; do not insert a nested unbounded LazyColumn. Existing grid is keyed eager rows inside a scrolling screen. Inspect real maximum row counts and benchmark before choosing virtualization. | C10; scope/scroll design resolved before code; table screen and exact-distance tests. |

For required virtualization, select one bounded vertical scroll owner across the real screen and grid, retaining setup-card composition identity through Success/Error, shared horizontal column scrolling, leading distance alignment, current selection and exact custom-distance callbacks. A screen-owned lazy layout is the preferred design to evaluate; no mechanical `Column`->`LazyColumn` substitution is authorized without that complete composition design. A measured no-op requires recorded evidence that the claimed issue is absent; it cannot silently waive a genuine virtualization acceptance requirement.

At Phase 2 exit run source boundaries, strings/parity when affected, `BallisticTrajectoryChartCacheRetentionTest`, `BallisticTrajectoryChartEpochTest`, `ParameterExplanationDistanceCallerTest`, relevant C05/C08/C09/C10 and inspected core/consumer previews. If Gradle dependency edges change, run the resolved graph gate before merge and affected consumer compile/tests now.

### Phase 3: integrate one feature slice at a time

Do not treat all seven features as one unchecked batch. All remaining IMPLEMENT/VERIFY rows in the appendix belong to these slices, including the tasks omitted by the external final checklist.

| Slice | Improvements and explicit limits | Existing supplemental suites / targeted acceptance |
| :--- | :--- | :--- |
| P3-A Target | Delegate turret/banner/metric presentation; keep facade signatures and diagnostic roles. Optimize confirmed overlay allocations with per-canvas path ownership; cache effects by effective dotScale and rebuild geometry for changed bounds/content. Sidebar haptics keep locked semantics/icons. Scanner hit testing changes belong in the gesture handler, not the drawer. | Target physical-direction, loupe, badge, drag suites; C05/C06/C11; existing coordinate and pan boundary tests. |
| P3-B Sniper and Match | Alias the existing `SniperNightVisionColorScheme` to the centralized palette; preserve every existing role. Do not rewrite retained reticle paths. If preclassifying WEZ points, bind the classification to the complete immutable input epoch, target geometry and result; cancel/discard obsolete work before publication. Cache wind ticks with density/size inputs. Reconcile keep-screen-on and QR claims before edits. | Reticle and WEZ suites; `WezCooperativeCancellationTest` for actual coroutine cancellation, separate centroid tests for numerical cancellation; C11/C12; Match wind/content tests if touched. |
| P3-C Timer | Wrap preset chips; retain exact `BigDecimal` ms parsing, test tags and lifecycle. Move RMS read boundary in the caller as well as meter child. Keep high-frequency drawing responsive while sampling visible text at no more than 10Hz; do not throttle sensitivity/detection logic or lose discrete trigger state. Centralize hardcoded timer accessibility copy and format masks. | ParTime, stopped-review, detector suites; C07/C13/C14; controlled host lifecycle/announcement assertions, short-window and explicit IME/focus-state previews; OS/TalkBack certification OUT_OF_SCOPE. |
| P3-D Hit Factor | Adopt metric/banner tokens and non-overlapping 48dp stepper layouts; preserve single score value, exact descriptions, clamp/disabled state, scoring, transfer and sharing. Existing Reset behavior remains; optional new confirmation/undo policy is not part of this compatibility migration. | All HF suites; C03/C06; old payload/score/share assertions unchanged. |
| P3-E Favorites | Use metric badge and shared photo sheet while retaining draft, image launcher/cache ownership and close-before-action ordering. | `AddProfileContentTest`, `MvTemperatureNodeButtonTest`, C08; existing real image-retention tests when affected. |
| P3-F Settings | Consolidate rows/dividers/system card; retain inline distance control and three theme modes. Add localized reorder accessibility actions; keep local saveable reorder buffer and explicit Save. Close/back/outside dismiss do not save. | `SettingsScreenTest`, distance caller suite, C15; host unit/theme/locale and Save/cancel/recreation assertions plus rendered reorder/focus states. |
| P3-G Table and exports | Adopt summary/type tokens and agreed grid design. Retain calculations, editable drafts, unit overrides and CSV schemas/bytes. Printable palette stays independent from app light/dark/NVG. | Numeric recovery, chart, table screen/ViewModel/exporter suites, C10/C16; inspect PNG output separately from CSV fixtures. |

For scanner interaction, resolve the source proposal's ambiguous "48dp radius" before implementation. Specify screen-space effective target dimensions, density/zoom conversion, overlapping-corner priority, hit slop and unchanged visible-ring geometry in C11 fixtures. Do not replace current pixel radii with dp literals or expand to a 96dp diameter by assumption. This interaction decision is mandatory slice preparation, not silently dropped scope.

For timer announcements use accepted-shot identity/count and meaningful start/stop/interruption events, localized and deduplicated. Do not attach a blanket live region to every elapsed-time/RMS update. Preserve detailed time/count semantics when focused, and test burst behavior and locale/recreation without repeated stale announcements. Ten-Hz text is an upper bound for the proposed meter display policy, not a requirement to recompose an entire screen at 10Hz.

## Acceptance checks to add or map to real assertions

These are requirements, not claims that test classes already exist. C01..C16 are identifiers, not invented `run_test` selectors. During preparation map each to existing methods where sufficient, otherwise create a focused test and record its real module/class/method before closing the slice. No test may pass by duplicating the production implementation or weakening the existing fixture.

| ID | Required observable assertions |
| :--- | :--- |
| C01 Sheet | Lazy and caller-scroll bodies compose with usable bounded viewport; last action reachable; dismiss works; explicit numeric-field IME-visible/hidden and system-bar inset fixtures at compact height have no double inset or host composition crash; inspect viewport. |
| C02 Autosize | Intrinsic Min/Max parents; same text shrink then grow; font family/spacing/style/density/font-scale/min changes; maxLines behavior; minimum-size overflow and readable semantics. |
| C03 Counter | During/after `7.9999`->`8.0000`, one intended complete value in host semantics; no outgoing-digit duplicate; sign/decimal/unit survive; W20 unmerged count remains intact. |
| C04 Banner API | Old positional/named/trailing-lambda calls compile; old variants unchanged; three coach diagnostics map border/icon/title roles correctly; independent outer/nested actions dispatch once. |
| C05 Turret | Old facade calls compile; mapped values/directions/rotation/units/null solution/dial/reset traces match; exact locked masks, geometry and unmerged counts; compact and expanded layouts. |
| C06 Activation | Host pointer, keyboard and semantic activation each act once with one chosen haptic callback; cancelled press/drag/disabled/loading do not dispatch; no nested click ownership or duplicate feedback. |
| C07 Dialog | Raw drafts stay feature-owned; valid/blank/invalid, comma, ms boundaries, confirmation, explicit Disable, Cancel and passive dismissal remain distinct. |
| C08 Photos | Close-before-action order; camera/gallery/remove fire once; absent image suppresses remove; host denied/cancelled acquisition-result fixtures preserve previous image and retention ownership; absent/loading/error/ready are mandatory and visually distinguishable. |
| C09 Slider/header | Gradient endpoints track actual thumb centers at multiple widths/densities; neighboring 48dp layout regions do not overlap in previews or invoke the wrong callback in host hit tests. |
| C10 Grid | Empty/one/many rows, result replacement, duplicate/nearby custom distances, exact removal identity, columns/units, horizontal synchronization, restoration, reachable last row; no new nested-scroll or editor-remount behavior. |
| C11 Canvas cache/gesture | Narrow/wide image fits; RTL physical axes; density, bounds, zoom and font changes invalidate correct caches; two instances do not share scratch objects; scanner nearest-corner/tie policy is deterministic. |
| C12 WEZ | Same frozen hit/miss classification and centroid for current input epoch; geometry/target/result replacement during work discards stale output; real cancellation stops computation. Centroid cancellation is a separate numerical property. |
| C13 RMS | Synthetic high-rate flow shows meter updates without parent-layout churn; text recomposition bounded by display policy; latest/discrete trigger state preserved; reopen/dismiss/background stops owned sensitivity capture exactly as before. |
| C14 Announcements | One intended localized announcement event in host semantics/traces; no elapsed/RMS announcement flood; bursts/stop/interruption and recreation/locale updates are deduplicated; focused details remain available. |
| C15 Reorder | Move actions respect first/last bounds and agree with drag ordering; toggle state retained; explicit Save writes once; passive dismissal writes zero times; recreation restores draft without changing persistence semantics. |
| C16 Export | Printable output readable under every app theme; exact canonical CSV fixtures unchanged; QR producer retains payload/bitmap association, existing dispatcher/lifecycle and cancellation. |

## Verification commands and evidence limits

The commands below remain required when implementation resumes, not fresh results of this documentation revision. Run named selectors only; record actual native exits, intended test counts, reports, candidate and environment. Missing/zero tests are not PASS. Keep initial failures when retrying. Reuse a result only while all relevant inputs match.

### Mandatory baseline and final suite

The following are the **26** unique original Section 5 selectors, including the four missing from the external final checklist. None is optional:

```powershell
& ./scripts/agent/run_test.ps1 -Class AllLanguagesStringParityTest -q
& ./scripts/agent/run_test.ps1 -Class BallisticUnitTextFieldBoundaryTest -q
& ./scripts/agent/run_test.ps1 -Class RememberedNumericValidationBoundaryTest -q
& ./scripts/agent/run_test.ps1 -Class BallisticNumericEditingRegressionTest -q
& ./scripts/agent/run_test.ps1 -Class TurretCapacityWithdrawalTest -q
& ./scripts/agent/run_test.ps1 -Class TargetPhysicalDirectionRtlTest -q
& ./scripts/agent/run_test.ps1 -Class TargetLoupeEdgeRenderingTest -q
& ./scripts/agent/run_test.ps1 -Class TargetLocalizedBadgeRenderingTest -q
& ./scripts/agent/run_test.ps1 -Class TargetCanvasDragRegressionTest -q
& ./scripts/agent/run_test.ps1 -Class BallisticTrajectoryChartCacheRetentionTest -q
& ./scripts/agent/run_test.ps1 -Class BallisticTrajectoryChartEpochTest -q
& ./scripts/agent/run_test.ps1 -Class ParameterExplanationDistanceCallerTest -q
& ./scripts/agent/run_test.ps1 -Class ReticleCanvasViewTest -q
& ./scripts/agent/run_test.ps1 -Class WezCentroidCancellationTest -q
& ./scripts/agent/run_test.ps1 -Class ParTimeDialogBoundaryTest -q
& ./scripts/agent/run_test.ps1 -Class ShotTimerStoppedReviewTest -q
& ./scripts/agent/run_test.ps1 -Class HitFactorLifetimeBoundaryTest -q
& ./scripts/agent/run_test.ps1 -Class HitFactorRouteReentryTest -q
& ./scripts/agent/run_test.ps1 -Class HitFactorContentTest -q
& ./scripts/agent/run_test.ps1 -Class SettingsScreenTest -q
& ./scripts/agent/run_test.ps1 -Class AddProfileContentTest -q
& ./scripts/agent/run_test.ps1 -Class MvTemperatureNodeButtonTest -q
& ./scripts/agent/run_test.ps1 -Class ShotDetectorTest -q
& ./scripts/agent/run_test.ps1 -Class SniperBallisticsSolverTest -q
& ./scripts/agent/run_test.ps1 -Class VectorBallisticsEngineTest -q
& ./scripts/agent/run_test.ps1 -Class TargetDatabaseMigrationTest -q
```

Additional existing selectors required for their affected slice: `WezCooperativeCancellationTest`, `BallisticTableScreenTest`, `BallisticTableViewModelTest`, `BallisticTableExporterTest`, `TargetImageCoordinateUtilTest`, `TargetCanvasPanBoundaryTest`, `MatchManagementContentTest`, `MatchManagementViewModelTest`, `MatchWindDraftTest`, `MatchWindDialogIntegrationTest`. Validate routing with `-Plan` before execution; a route proves selection only. Add the real classes implementing C01..C16; do not replace the 26-selector floor with this supplemental list. Select any further consumer tests from the complete candidate diff.

### Boundaries, strings, documentation and DI

```powershell
& ./scripts/agent/verify_module_boundaries.ps1 -SourceOnly
& ./scripts/agent/verify_strings.ps1
& ./scripts/agent/verify_docs.ps1
```

The source-only boundary helper screens seven feature implementation source directories for data-implementation references; it does not prove all core/feature edges or absence of cycles. Review all new core/API imports through PSI and run `verify_module_boundaries.ps1` **without** `-SourceOnly` before merge if dependency edges change. For DI edits add the actual host runtime graph and Koin creation tests. Keep no-DI/no-edge-change dispositions reviewable rather than asserting an unrun graph PASS.

Resource helpers establish XML key/signature/alias parity. They do not find every hardcoded UI string or certify translation quality. Review changed Text/contentDescription/Canvas/export/format strings separately against APP-19; use all dynamically discovered locale files and keep technical CSV/schema identifiers unchanged. Update the curated contract only for intentional shipped behavior changes; documentation gate runs before completion. Helper suite is required only if helper behavior changes.

### Android CLI visual and host behavioral coverage

Before changing a slice, record target, discovered preview FQN, fixture state, width/height, theme, locale, density/font scale, animation state, evidence path and reviewer. Each new primitive, both turret variants, and every changed feature facade must appear explicitly; a module-wide discovery command is not coverage by itself.

Required configurations: 320dp compact width; relevant short landscape (including the stopped-review 320x160/2x fixture); representative expanded/tablet width; light/dark; actual HUD night theme for HUD consumers; 1x/1.5x/2x font scales; LTR and RTL; at least one long localized label. Pairwise coverage is acceptable when reviewed, but every applicable dimension and locked fixture must be represented. Use actual supported theme/color combinations for contrast fixtures, including alpha compositing and disabled/focus/error states; require 4.5:1 normal text and 3:1 graphical boundaries where applicable, recording applicability rather than making a blanket sunlight/NVG performance claim.

When implementation resumes, read the Android CLI skill, resolve the installed CLI and inspect `preview --help`. For each actual module/build target, use only discovered targets/FQNs:

```text
android preview list <actual-target>
android preview render <actual-target> --fqn=<discovered-fqn> --output=<fresh-evidence-directory>
```

Cover core/designsystem, core/ui and each changed feature module from the matrix. Use installed component-tree options to diagnose bounds/semantics where supported. Inspect selected PNGs; record target/FQN/configuration, source/fixture hashes, render/layout/visual outcomes, paths and reviewer. Command success/name matching is not visual PASS. Missing required fixtures or uninspected PNGs keep acceptance NOT_RUN. Preserve archived layout FAIL and physicalAccessibility NOT_RUN fields; device certification remains OUT_OF_SCOPE by the owner decision.

Named host behavioral checks have a before-merge deadline: C01 inset/scroll/focus/dismiss fixtures; C06 activation/haptic-callback counts; C11 scanner/gesture coordinates; C08 denied/cancelled result and image-retention traces; C13 controlled sensitivity open/close/background; C14 event semantics; C15 reorder/Save/cancel/recreation. Use named host/Robolectric tests, explicit fixtures and source-contract review as mapped above. All applicable C01..C16 functional assertions remain mandatory. No emulator/device/ADB/instrumentation execution is required or authorized by this plan. OS/TalkBack/permission/hardware/lifecycle certification is OUT_OF_SCOPE, never PASS.

### Performance evidence

Do not optimize from a filename or an old anti-pattern description. Before each performance edit identify the allocation/recomposition site, workload, input fixture, tested host build/configuration and measurement method (named Robolectric composition counters, synthetic RMS/WEZ workloads or host allocation/timing benchmarks as applicable). Compare the same workload/configuration after editing; require a measured reduction at that site and no regression in selected host composition/allocation/timing metrics beyond declared measurement noise. Declare repeat count and tolerance before measuring, not after failure. Functional gates remain required even when a performance result improves. If the alleged work is already retained/offloaded, record the source evidence and preserve it; do not manufacture a change for checklist completion. Retain before/after artifacts and independent interpretation; these host workloads establish no device frame-rate, battery, hardware or DSP claim. Avoid broad "zero allocation" or "100% immune" claims.

## Completion and current evidence

Completion requires every mandatory inventory delta closed or source-verified as already satisfied, G01..G14 retained, C01..C16 mapped and passed where applicable, all 26 mandatory suites and affected supplements passed, boundaries, strings/parity and documentation gates passed, discovered/rendered/inspected previews and due named host checks passed, and independent review of the actual candidate. A docs PASS is not application readiness. No failed/absent gate may be self-waived; only an owner can accept a scoped exception with candidate, missing evidence, risk and expiry/resolution.

Implementation is **COMPLETE** across Phase 1, Phase 2, and Phase 3, satisfying the full modernization scope under the task-scoped owner decision. All 26 mandatory test suites, new contract suites, Android CLI preview inspections, module boundaries, string parity, and documentation gates have passed. The mutable record is `context-optimization-evidence/design-modernization-20261108/execution-state.json`; its verification policy supersedes the device/runtime selection in the preserved historical initial `change-record.json` for this task; retain each run's candidate/source hashes rather than assuming universal freshness.

| Recorded evidence before this revision | Actual recorded outcome / limit |
| :--- | :--- |
| `baseline-tests/current-summary.json` in that evidence directory | 26 mandatory suites, 295 tests PASS after three reviewed fixture repairs; three extra graph tests PASS. Initial five failing suites/33 failures and invocation diagnostics remain archived. Baseline evidence is not a final-candidate rerun. |
| `p1a-tests/BallisticSpecFabActivationTest.run1.xml` and `BallisticSpecInputDialogContractTest.run1.xml` | Five FAB and five input-dialog tests PASS for recorded inputs. |
| `p1a-tests/BallisticSpecMetricBadgeTest.run3.xml` | Four tests, one FAIL; review identified an oracle-reconstruction issue. Correction not applied; preserve FAIL and earlier runs. |
| Navigation row and new primitive preview renders | NOT_RUN; no P1-A visual acceptance or phase closure. |
| Earlier baseline PNG inspection / narrow device smoke | Historical only; retain sheet visual FAIL and coverage gaps. Device smoke creates no future gate/certification. |

Historical planning-only snapshot: application tests/builds/runtime/previews/contrast/performance were NOT_RUN at original publication; selector discovery then proved routing only. The initial documentation gate passed (exit 0): 3050 docs, 148 OKF concepts, zero project failures. These historical statuses are not current application or documentation results. No prior evidence file is overwritten by this revision.

### Historical planning review outcome

Passes 4 and 5 established the API/ownership and early-consumer defects above. Pass 6 independently reviewed the revised document and found no implementation-safety blocker, with a traceability clarification about primitive creation versus feature-adoption closure; that clarification is now explicit in both documents. This is review evidence, not certification that implementation will be regression-free.

Mechanical scope checks passed: 178 rows, 178 unique IDs, first ID 1, last ID 178, 26 unique mandatory selectors and no missing mandatory test filenames. New routing checks for `WezCooperativeCancellationTest`, `MatchWindDialogIntegrationTest` and `BallisticTableExporterTest` passed with `-Plan`; the tests themselves were NOT_RUN. Those routing observations are historical, not a statement that later baseline tests were unrun. The documentation gate for this revision is reported with delivery rather than predicted here. *(Historical pre-execution status — superseded by [execution-state.json](../../context-optimization-evidence/design-modernization-20261108/execution-state.json): at planning time, application readiness was unestablished and implementation was paused.)*

The first candidate documentation gate failed (exit 1) on six abbreviated paths in the source-resolution table. Those abbreviations were replaced with exact checkout paths; the failure remains part of this record. This was a document-reference defect, not an application failure. Final validation must run after these corrections and the review clarification.
