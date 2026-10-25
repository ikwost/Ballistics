---
type: Implementation Plan
title: Remaining agent work by phase and owner
description: Sequences the remaining backlog between Codex implementation and Antigravity emulator validation.
tags: [planning, implementation, validation, handoff]
sources:
  - resource: ../../AGENTS.md
  - resource: ../agent-workflows.md
  - resource: ../architecture/implementation-status.md
  - resource: shot-timer-permission-plan.md
  - resource: antigravity-validation-plan.md
status: draft
---

# Remaining agent work by phase and owner

## Scope and ownership

This plan organizes future work; creating it starts no implementation, device
interaction or optional migration. Here means this Codex workspace, with HIGH
planning/review and fresh MEDIUM execution agents where available. Antigravity
owns emulator validation and external evidence packets. Application changes,
test code, resources, Gradle, database schemas and final repository documentation
stay here. Antigravity reports defects and proposes corrections outside the checkout.

The [requirements register](../architecture/implementation-status.md) includes dated
history: reconcile later checkpoints before treating an old OPEN/NOT_RUN line as
a new task. The microphone repair is implemented, with 26 route, 20 coordinator,
14 unchanged-ViewModel and 4 resource-parity host tests passing. Its Android
system-dialog/service behavior still needs validation on a matching new build.
The earlier Antigravity emulator packet is a qualified baseline, not evidence for
the later permission code or the five newly added resource keys.

Only agent-executable work is scheduled here. Native-human translation approval,
real ammunition/acoustic/optical calibration and unavailable physical peripherals
are outside completion claims. AI linguistic suggestions remain provisional.
Emulator and protocol-fixture results never certify physical accuracy.

## Execution order

| Phase | Work here | Work for Antigravity | Exit condition |
| :--- | :--- | :--- | :--- |
| 0. Establish the handoff baseline | Reconcile completed work; prepare an exact source/build checkpoint and matching APK/test artifacts. | Inventory the dedicated emulator and available controls; verify the supplied installed APK identity. | Source/APK linkage and pending coverage are explicit. |
| 1. Protect saved data | Investigate image-deletion ownership/retry; verify durable persistence; harden migrations and profile uniqueness. Implement confirmed fixes in bounded batches. | Validate save/delete/restart/process-death workflows on each supplied fixed build; collect consistent persistence evidence where supported. | Confirmed data defects have fixes and relevant regressions; unsupported evidence stays open. |
| 2. Finish current emulator validation | Provide controlled race/multipointer/accessibility test harnesses as needed; implement recording-error feedback and confirmed defects. | Validate the new microphone flow, cancellation/publication, gestures, RTL, accessibility, camera/scanner and broader configurations. | Case-by-case evidence distinguishes PASS, FAIL, BLOCKED and NOT_RUN. |
| 3. Complete supported UI behavior | Complete unit consumers, numeric-field fixes, localization extraction, DA recovery, exact deep-link matching and module boundaries. | Recheck changed UI flows, locale/IME behavior, exports, links and lifecycle on pinned builds. | Advertised supported behavior works; proposed behavior is not silently introduced. |
| 4. Refresh numerical, performance and audit evidence | Extend independent references; refresh controlled performance probes, source reviews and current documentation. | Supply emulator interaction/performance observations under a fixed protocol when useful. | Current evidence has exact scope; no software result becomes a physical-accuracy claim. |
| 5. Selected enhancements and migrations | Implement only separately selected designs from the optional queue. | Validate each selected feature after its implementation batch. | Each selected feature has its own contract, tests and bounded acceptance. |

Start Phase 1 implementation here after Phase 0. Antigravity can begin the Phase 2
microphone checks on a frozen permission-repair APK without waiting for all data
work. Do not let validation block unrelated implementation, and do not let an old
APK validate newer code. Finish each bounded repair loop before expanding it.

## Phase 0: checkpoints and safe parallel work

Here records HEAD, dirty/staged changes, exact affected source/resource hashes,
build inputs, APK/split hashes, version and selected test results. Preserve user
edits and existing evidence. Prepare a dedicated disposable-fixture test session;
reuse explicit device/action grants already present. No reset, storage clear,
uninstall, ARTEMIS or commit is implied.

Antigravity records serial/model/API, emulator status, dimensions/density/font,
app versus OS locale, IME, permissions and controller capabilities. Verify the
installed APK against the supplied artifact, not only versionName. The earlier
debug APK hash must not be reused as proof for the new microphone fix.

One repository writer and one controller per device. Antigravity stores captures
and reports outside the checkout and does not mutate application sources.
Reserve build/test windows: Antigravity must not rebuild/run instrumentation from
the shared checkout while implementation changes those sources or another Gradle
run uses its outputs. A pinned APK may be inspected while work here proceeds,
provided its immutable source checkpoint stays attached to every observation.
Use an explicitly prepared isolated checkout for separate builds only when needed.

Keep a case ledger with task ID, source/APK pins, device configuration, expected,
actual, status, evidence hash and limitations. A parent-owned status table tracks
implemented, host-verified, emulator-verified and unavailable coverage separately.

## Phase 1: saved-data protection

Implementation here:

1. Reproduce the known already-started image-delete ownership limitation using
   disposable files. Establish what can actually be cancelled at the API boundary;
   repair ownership/order or design a recoverable deletion policy. Do not promise
   that cancelling a coroutine revokes an operation already accepted externally.
2. Establish durable profile/settings behavior with real Room/SQLite restart and
   old-record tests. If on-device sqlite3 is absent, use a consistent supported
   snapshot or a bounded test/debug harness. Never inspect a copied live main DB
   without accounting for WAL, or infer durability from a screenshot.
3. Review destructive fallback against supported database versions; define old
   record/duplicate policy before schema changes. Add real migration recovery
   tests from available exported schemas, not only mocked DDL assertions.
4. Implement normalized profile uniqueness with concurrent-write tests, and align
   domain validation with the intended title rules. Preserve existing records.

Retain the accepted multi-store policy: report partial-write failure and permit
safe retry. Full rollback/atomicity is not part of this phase. A duplicate-name
or migration policy requiring a product choice gets a concrete proposed design,
not an invented destructive cleanup.

Antigravity validates the supplied batch with owned profiles/settings: save,
restart, process kill/re-entry, selection, deletion and retry at supported seams.
It records visible state and consistent DB evidence separately. Any fault
injection requiring source changes is handed back here; production is not patched
ad hoc during device inspection.

## Phase 2: complete emulator behavior coverage

Send [the focused Antigravity follow-up](antigravity-followup-phases.md).
Antigravity first tests the new microphone permission build: ordinary/repeated
denial, rationale Continue/Cancel, notification-only denial, Settings return with
grant unchanged/changed, Start versus Sensitivity, background/return, start/stop
and cancellation before service binding. Verify no unexpected recording replay.

Next cover genuine multipointer pinch/pan, calibration handles, reticle interaction,
asymmetric RTL physical directions, mixed text/numbers/units, TalkBack traversal
and announcements, font/window/IME combinations, camera/provider/crop return,
and prepared-offline scanner behavior. Reuse valid existing coverage only for its
original source/configuration; run pending cases or changed flows rather than
repeating successful screenshots solely to increase totals.

Test rapid edits/navigation for stale result publication with controlled supported
seams. No kernel stress harness is inherently required to observe stale results.
Host cancellation tests and on-device publication observations are distinct.
An emulator can support genuine multipointer injection if an available tool or
instrumentation harness supplies multiple pointers; physical hardware is not a
logical prerequisite. Missing tools are limitations, not fabricated PASS.

Here supplies bounded test code/harnesses and fixes confirmed issues. Complete
asynchronous recording-start/capture error feedback here, retaining cleanup and
error recovery; the permission repair covers synchronous route failures only.
Antigravity then retests changed cases on the next matching APK.

Broaden to available supported API levels and phone/tablet/landscape windows.
Do not imply every Android version or hardware behavior from one API 37 emulator.
For spoken accessibility, record utterances/semantics/audio when available; a
focus rectangle alone verifies only visual focus. Acoustic timing accuracy is not
part of this emulator phase.

## Phase 3: supported UI, units and boundaries

Keep implementation here, in small assignments:

- Integrate downstream weight/other added-unit preferences where controls already
  advertise them; preserve stored units and test value/unit round trips.
- Fix demonstrated numeric editing/cursor/reset/unit-toggle defects. A wholesale
  TextFieldState migration stays optional until its compatibility design is chosen.
- Extract remaining user-visible dialog, PDF/export and share text to core/common.
  Define export-language behavior, discover all locales, retain aliases and run
  structural/resource gates. AI reviews can propose wording but cannot supply
  native-human approval.
- Improve density-altitude rejection feedback and deeper dialog recovery without
  silently expanding the mathematical model's supported domain.
- Replace ambiguous substring URI matching with exact matching and a tested
  compatibility design. A new URI scheme is a separate product compatibility
  choice; existing documented links must not break unexpectedly.
- Introduce domain interfaces for concrete data capabilities and enforce feature
  import/dependency boundaries. DI construction tests alone do not prove boundaries.

Here also proposes draft recovery/navigation-entry lifetime contracts. Preserve
the existing original-payload scoring contract until a replacement is selected.
Implement selected draft/per-entry changes in Phase 5 or a separately approved
bounded subtask; do not turn Activity scoping into an assumed defect by itself.

Antigravity validates changed fields/screens/exports/deep links and locale/IME
behavior on matching builds. The implementation agent receives reproducible
findings, not an automatic request to rewrite all screens or translations.

## Phase 4: numerical, performance and audit closure

Here owns independent numerical fixtures, unit/tolerance declarations and the
interpretation of old benchmark failures. Extend model comparisons with traceable
reference data; never tune expected values merely to make an unsupported legacy
assertion pass. No empirical shooting accuracy claim follows from software models.

Refresh current trajectory/Sniper/WEZ performance and allocation measurements with
fixed inputs, warmup, repeated runs and environment/source pins. Separate host,
emulator and physical-device measurements. Antigravity can collect emulator
interaction observations or execute a supplied protocol; no uncontrolled single
timing observation becomes a causal performance claim.

Review changed/new production files at their exact hashes. The microphone-repair
checkpoint left 78 REVIEW routes, mainly because exact resource/source pins
changed; subsequent repairs can add more, so rediscover the current set. REVIEW
does not establish a defect. Renew only the attestation actually reviewed.
Batch final audit refresh after relevant implementation to avoid paying
for the same full-file hash review after every small edit.

Reconcile stale backlog statements, import reviewed/redacted Antigravity evidence,
and recover historical provenance only where originals establish it. Keep genuinely
missing originals unresolved. Parent generates indexes, runs documentation gates,
and publishes/checks the current source-scan pair LAST after repository writes.
Any later repair creates a new checkpoint rather than silently reusing old pins.

## Phase 5: optional queue

These require a selected behavior/design before implementation. They are not
automatic release blockers and do not belong to Antigravity for production coding.

| Optional assignment here | Antigravity follow-up |
| :--- | :--- |
| Manual timer without microphone | Granted/denied transitions and clear mode semantics. |
| Audio-focus policy | Supported interruption/return scenarios; physical audio accuracy separate. |
| Draft serialization and per-entry ViewModel lifetime | Restore/re-entry/pop/process-death cases against the chosen contract. |
| Match stage/target-to-HUD ownership and optional countdown duration wiring | Selected target/stage, reset and restored payload behavior. |
| Weather location selection, freshness and offline/error behavior | Named location, provenance, stale/offline and permission scenarios. |
| Named BLE protocol parsing plus range/atmosphere integration | Faithful fixture/emulator cases; actual peripheral compatibility stays unverified without hardware. |
| Supported live temperature-node/zero-context model | Input/publication/error behavior; empirical ammunition-temperature calibration separate. |
| RK4/Double or G7 solver changes; adaptive WEZ | Here owns numerical acceptance; Antigravity checks resulting UI responsiveness/context. |
| SI-only persistence migration | Here owns migration/old-record numerical evidence; Antigravity checks old/new record UI. |
| TextFieldState migration | Cursor/selection, incomplete input, locales, IME, reset and unit toggles. |

## Coverage of the previous 34-item backlog

The numbers below preserve the conversation's list, without making that list an
authority stronger than later source evidence.

| Previous item | Assignment | Phase / owner |
| :--- | :--- | :--- |
| 1 | Image-delete ownership/retry | 1, here; Antigravity regression. |
| 2 | Durable profile/settings persistence | 1, here test/snapshot capability; Antigravity emulator workflow. |
| 3 | Destructive fallback/migration recovery | 1, here. |
| 4 | Profile uniqueness/domain title validation | 1, here; Antigravity regression. |
| 5 | New microphone flow device validation | 2, Antigravity. |
| 6 | Asynchronous recording/capture errors | 2, here; Antigravity retest. |
| 7 | Cancellation/stale-result device races | 2, Antigravity; harness/fixes here. |
| 8 | Genuine multipointer gestures | 2, Antigravity; instrumentation support here. |
| 9 | RTL physical directions and mixed units | 2, Antigravity; fixes here. |
| 10 | Accessibility traversal/announcements | 2, Antigravity; semantics fixes here. |
| 11 | Numeric editor behavior | 2 validation / 3 fixes; Antigravity / here. |
| 12 | Camera/provider/picker/crop/file ownership | 2, Antigravity; fault injection/fixes here. |
| 13 | First-use/prepared-offline scanner | 2, Antigravity; fixes here. |
| 14 | Broader API/window configurations | 2, Antigravity. |
| 15 | Draft recovery | 3 design / 5 selected implementation here; Antigravity validation. |
| 16 | Navigation-entry ViewModel lifetime | 3 design / 5 selected implementation here; Antigravity validation. |
| 17 | Added-unit downstream consumers | 3, here; Antigravity validation. |
| 18 | Remaining user-visible literals | 3, here; Antigravity locale/export review. |
| 19 | Density-altitude feedback/recovery | 3, here; Antigravity validation. |
| 20 | Exact deep-link matching/compatibility | 3, here; Antigravity OS delivery. |
| 21 | Domain interfaces/module boundaries | 3, here. |
| 22 | Current performance/allocation probes | 4, here; supplied emulator protocol with Antigravity. |
| 23 | Independent numerical references | 4, here. |
| 24 | Changed-source audit refresh | 4 and subsequent code checkpoints, here. |
| 25 | Reconcile completed versus stale backlog | 0 triage / 4 final integration, here. |
| 26 | Recoverable historical provenance | 4, here; unresolved when originals are absent. |
| 27 | Audio-focus policy | 5 selected design/implementation here; Antigravity validation. |
| 28 | Manual-only timer | 5 selected implementation here; Antigravity validation. |
| 29 | Match/stage HUD and countdown integration | 5 selected implementation here; Antigravity validation. |
| 30 | Location-aware weather behavior | 5 selected implementation here; Antigravity validation. |
| 31 | Selected BLE protocols/integration | 5 selected implementation/fixtures here; Antigravity validation. |
| 32 | Live temperature-node context | 5 selected model/implementation here. |
| 33 | Solver/adaptive-WEZ upgrades | 5 selected numerical work here. |
| 34 | SI storage and TextFieldState migrations | 5 selected migrations here; Antigravity UI validation. |

## Repair loop and completion

Here plans and implements one bounded batch, runs named tests and supplies pinned
artifacts. Antigravity validates the batch with the focused follow-up. Here reviews
evidence, implements confirmed fixes and supplies a new checkpoint; Antigravity
retests only affected/uncovered cases. Close a task only for its demonstrated
scope. A FAIL and an unavailable prerequisite are different outcomes.

Record actual effort settings where supported. If delegation/tools are unavailable,
apply the appropriate role locally and state the limitation. No automatic human
outreach or upload. Test commands, permission/install scope and truthful evidence
requirements remain governed by the shared workflow and original validation plan.

## Phase 1 first repair checkpoint, 2026-10-20

[Image retention safety](favorites-image-retention-repair.md) is implemented with
121 passing host tests across seven suites. Favorites no longer automatically
deletes admitted form images on Save or Discard, preventing the unsafe deletion
admission race while retaining retry/publication behavior. Cache accumulation
and Android eviction remain explicit limits. Durable persistence/restart,
migration recovery and concurrent normalized title uniqueness are next; they
are not closed by the image tests. Device validation of this new batch is NOT_RUN.
## Phase 1 storage verification checkpoint, 2026-10-20

[File-backed reopen verification](persistence-reopen-verification.md) is complete
for its host scope: eight new persistence cases plus nine protection cases pass.
Real Room and typed JSON DataStore files survive orderly close/reopen with their
profile/settings metadata intact. Android process-death/startup and consistent
on-device inspection remain separate pending coverage. Next here: migration
recovery/destructive-fallback policy, then concurrent profile-name uniqueness.
## Pre-release database policy supersession, 2026-10-20

The user confirmed zero users and authorized disposal of old databases.
[The current policy](database-prerelease-policy.md) establishes schema 12 as the
first preserved baseline and permits destructive recreation only from versions
1-11. Legacy migration code is retired, exports/history retained, and unknown
newer databases are refused. Four real-file policy cases plus four existing
persistence cases pass. This supersedes the earlier demand to recover old
development records; future schema bumps still require real migration coverage
from the preserved baseline. Next data task: concurrent normalized title uniqueness.

## Phase 1 profile-name checkpoint, 2026-10-20

[Profile-name uniqueness](profile-name-uniqueness.md) and the explicit schema
12-to-13 migration are implemented and host-verified: 42 passing cases across
seven suites, successful debug assembly and Android test-source compilation.
Current selection/retry/update behavior and references remain protected; schema
12 duplicates/invalid names refuse migration unchanged. The 1-11 reset allowlist
is unchanged. This supersedes earlier pending uniqueness/migration statements.
Phase 1 implementation batches are complete for their bounded host scope;
Antigravity still owns matched-build device/process-death checks. Next here:
asynchronous microphone/capture error reporting, followed by supported UI/unit
and boundary work. Numerical/performance/source review consolidation remains later.

## Phase 2 capture-error checkpoint, 2026-10-20

[Capture-error feedback and cleanup](shot-timer-capture-error-repair.md) is
implemented with 160 passing tests across 14 suites and a successful debug build.
A separate unchanged detector suite has 10 failures out of 33; these remain open.
This supersedes the preceding pending capture-error implementation statements.
Active recording continues across Home and in-app navigation. Antigravity owns
matched-build continuity and supported failure/retry observations; host tests do
not replace live AudioRecord/AppOps evidence. Next implementation here is Phase 3:
remaining unit consumers, visible strings, density-altitude recovery, exact deep
links and module boundaries, in bounded batches. Optional enhancements remain
separate, and final numerical/performance/source consolidation remains later.


## Detector continuity checkpoint, 2026-10-20

[Explicit delivered-PCM continuity](shot-detector-continuity-repair.md) fixes the
ten detector failures recorded in the preceding checkpoint. Original assertions
remain unchanged; two omitted-gap fixtures now provide explicit metadata. Final
119/119 selected cases pass (117 functional, two observational probes), debug
assembly passes, and HIGH source/evidence review approves the bounded result.
Physical accuracy, real frame-loss recovery and device timing remain unverified.
This supersedes the preceding statement that those ten software failures remain
open. Next implementation returns to Phase 3 unit consumers and supported UI
behavior; Antigravity retains matched-build device validation ownership.


## Phase 3 first unit-consumer checkpoint, 2026-10-20

[Favorites bullet weight input](favorites-bullet-weight-units.md) now follows
grains/grams independently of distance/velocity while preserving canonical grain
storage. Focused25 plus protection114 host cases pass, debug assembly succeeds,
and HIGH source review approves the bounded repair. Full route/device validation
remains pending. Other added-unit consumers remain open: temperature, pressure,
altitude, wind speed, energy and bullet dimensions, plus other weight displays/
exports. Continue in bounded batches; do not mark APP-04 globally complete.
