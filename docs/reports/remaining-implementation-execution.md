---
type: Implementation Plan
title: Remaining implementation execution and consolidated handoff
description: Tracks the authorized implementation phases before one consolidated Antigravity validation assignment.
tags: [planning, implementation, validation, handoff]
sources:
  - resource: ../../AGENTS.md
  - resource: agent-delivery-phases.md
  - resource: antigravity-followup-phases.md
  - resource: favorites-bullet-weight-units.md
status: draft
---

# Remaining implementation execution and consolidated handoff

## Authorization and workflow

The user authorized the remaining implementation phases on 2026-10-20 with HIGH
planning/review and fresh MEDIUM execution agents. Work continues here; the user
does not need to switch CLIs during implementation. Prepare one consolidated
Antigravity assignment after implementation, selected verification, review and
artifact pinning. Antigravity supplies independent matched-build validation;
host results do not replace device evidence.

Keep one repository writer and one Gradle owner. Preserve the existing dirty
worktree, exact baselines and prior frozen history. No resets, commits or ARTEMIS.
When delegation is unavailable, state the actual limitation and execution owner;
never claim an unavailable effort setting. User-approved optional features are
distinct from the supported behavior below.

## Execution queue

| Order | Batch | Current status |
| :--- | :--- | :--- |
| 1 | Independent wind-speed consumers: mph, m/s, knots, km/h | HUD implementation/test/HIGH review PASS; explicit-unit Match/Favorites surfaces remain in later unit batches |
| 2 | Temperature, pressure and altitude consumers | HUD66, Favorites environment157 and node readouts144 selected cases/build/HIGH PASS; see freshness qualifications |
| 3 | Energy, bullet dimensions and remaining weight presentation/export policy | Dimensions/timer mass/energy HIGH PASS; Match wind qualified PASS with actual dialogs blocked |
| 4 | Density-altitude rejection feedback and recovery | 52 fresh host cases/build/HIGH PASS |
| 5 | Remaining user-visible resource extraction and provisional localization | Accepted localization implementation PASS; non-English copy PROVISIONAL_AI; actual Match dialog gaps retained |
| 6 | Exact deep links and module boundaries | Accepted exact deep-link allowlist HIGH GO; module-boundary isolation HIGH GO-qualified; device gaps retained |
| 7 | Numerical/performance evidence and changed-source/documentation consolidation | Completed (qualified); routine documentation reconciliation, evidence recovery and packaging completed; publication authorization transferred from Codex to Antigravity; final source scan published via --current-worktree and verified via --check-current |
| 8 | One pinned-build Antigravity assignment covering pending device cases | Completed (qualified); routine validation completed on device base APK (path and sha256sum confirmed via ADB shell); deep links reconciled via 7 targeted reruns with historical selector/timing causes noted as inferred; observed Match/photo UI states verified while clipboard chronology and camera cancellation cleanup remain REPORTED; physical BLE/acoustic/optical and native-human localization remain external NOT_RUN |
| 9 | Development phase closure, R8 minification, and atmospheric readout accessibility | Completed (qualified); release minification and resource shrinking enabled in app/build.gradle.kts and verified on device (app-release.apk SHA-256 6009477B2486F0D692A32A74781CCA2E5A532E24ED9187A09595C36BBE21C5CB, 7,326,307 bytes); atmospheric readout layout repaired in AtmosphericSensorSheet.kt and verified on device across font scales 1.0, 1.3, 2.0; runtime weather fetch confirmed live; production signing and production-release validation DEFERRED BY USER; development phase closed with all qualifications recorded |

## Current continuation checkpoint, 2026-10-21

The [remaining agent queue](remaining-agent-work-plan.md) supplies bounded files,
resource contracts, ownership and required verification for continuations.

The reviewed source checkpoint includes HUD wind/atmosphere, Favorites weight,
environment and dimensions, MV-temperature readouts and Shot Timer profile mass.
The latest reviewed debug APK is SHA256
`969dfc3e4954cf37384989775b97aecabcbd04f1822ac7c44c78cdda4f400984`.
It includes the [localized export and Target guard repair](localized-export-labels.md).
Selected readout evidence is144 PASS:126 current executions plus18 retained/cached
unchanged-source cases, as qualified in [the report](remaining-unit-readouts.md).

The earlier agent-thread limit cleared on continuation. A fresh MEDIUM writer
completed the [energy implementation](energy-unit-preferences.md): 78 selected
host cases, debug assembly and HIGH review PASS. Reviewed APK SHA256
`833f43b6f709a88a911b58000597bb2ed783d78eeca2d5746425fc3e84219a59`.
Match wind subsequently reached qualified HIGH source/evidence PASS; see
[its report](match-wind-unit-preferences.md). Its 28 passing host cases do not
replace actual dialog interaction: twelve diagnostic methods remain explicitly
skipped after the host harness stalled before interaction. Carry actual dialog
confirmation, recovery, stale callbacks and reopen into the final device handoff.
The Match APK is SHA256
`97f6ff8e37b908c36a795a2aeca87b556f09914e0ded51d8177042f96e1d3ac8`.

Density-altitude feedback/recovery has completed implementation and 52 fresh
selected host cases plus debug assembly; [independent HIGH review passed](density-altitude-feedback-recovery.md).
The recovery agent returned writer/Gradle ownership. Its APK is SHA256
`9ddb3823b1f882b808cb716ac2101dc1aa8e3c2890757d61336122614c3b4c83`.
Seven resource keys were added to every discovered
locale: structural parity passed for 75 files and 776 keys, resource compilation
passed, and AllLanguagesStringParityTest passed four cases. Non-English copy is
PROVISIONAL_AI; native linguistic review remains NOT_RUN. Resource additions
postdate the Match APK and require the subsequent rebuilt checkpoint.

Next, finish resource extraction/provisional localization,
exact deep links/module boundaries and
numerical/performance/source/documentation consolidation. Prepare one final
Antigravity assignment afterward; this checkpoint is not an intermediate device
handoff. Current source-scan publication remains deferred until consolidation.

The next History/Target report handoff added 15 structurally reviewed provisional
keys to all 75 discovered files, reaching 798 keys. This resource-only change
postdates the reviewed guard-repair APK; separate Kotlin integration and rebuilt
evidence follow. A fresh MEDIUM executor completed the
[History slice](shot-timer-history-localization.md). Thirty-five fresh selected
host cases, resource/build gates and HIGH review passed. Its APK is
`f24c7ed2c55ee3d5076c7d177ac14fcf6e93e38293c5f44e52696a81154fac96`.
Target report integration follows; the remaining queue continues.

Each batch requires a bounded plan, actual regression evidence, implementation,
relevant named checks and HIGH review. Record source/APK applicability and explicit
limitations. Return to the next queue item after a batch; do not treat one batch
as completion of all phases.

## Module boundaries, localization, and consolidation checkpoint, 2026-10-23

On 2026-10-23, exact deep-link allowlist routing and module-boundary decoupling
completed implementation and independent HIGH review. The exact deep-link
allowlist accepts canonical routes and supported aliases with absent or single
trailing slashes, falls back to Target on unknown cold launches, and leaves the
current route unchanged on unknown warm intents; foreign schemes and malformed
URIs are rejected.

Production feature implementations no longer import `core:data`. Sensor, BLE
and weather bindings are cleanly housed in `core:data`, and an `ImageAcquisitionRepository`
pure-string interface separates image acquisition from storage. Twenty-eight
production compile and runtime dependency graphs exclude `core:data`, six test
graphs retain required data dependencies, and injected-dependency control verified
expected exit 1. Four D8 generated Koin hint warnings remain captured and
unproven in root cause.

Localization slices across Target, History, HUD, Tools/WEZ and Match reached
accepted implementation across 75 discovered locale files. All non-English copy
remains PROVISIONAL_AI pending qualified native linguistic review. Twelve host
Match dialog diagnostics remain historically blocked, with actual clipboard export
and dialog flows carried into on-device validation.

Under user direction, routine consolidation and validation work was assigned to
Antigravity on the verified boundary debug APK (SHA256
`aecb07117dd8ae9417f000ff3faa67679ef9748f2ed945a28c296d568a9ec751`). Codex
retains complex implementation and final publication transfer. Routine gates,
evidence recovery and device checks are actively executing under exclusive
Antigravity writer ownership.

## Final evidence reconciliation and source-scan publication checkpoint, 2026-10-24

On 2026-10-24, Codex transferred final publication ownership to Antigravity under
exclusive writer and Gradle ownership following independent HIGH review
(`routine-delivery-freeze-high-review-20261024`).

### Reconciled deep-link observations and route contracts

The historical routine validation delivery recorded 46 deep-link observations:
39 true and seven false cold observations (`app://sniper` and `app://sniper/`
recorded `ShotTimer`; `app://matches/`, `app://unknown`, `app://BALLISTICS`,
`app://ballistics:8080/`, and `app://target//` recorded `Unknown`).

Under targeted reruns on `emulator-5554` (API 37) running the verified base APK
(`aecb07117dd8ae9417f000ff3faa67679ef9748f2ed945a28c296d568a9ec751`), all seven
discrepancies were reconciled with captured window hierarchy layouts and screenshots:
- `app://sniper` and `app://sniper/` resolve to `AppDestinations.SniperMode`
  (Sniper Tactical HUD). Successful reruns establish the observed destination;
  the historical observation of `ShotTimer` is inferred to have resulted from
  a test script heuristic regex ambiguity that matched the button text "Start Stage Timer"
  before checking Sniper elevation/windage tokens.
- `app://matches/` resolves to `AppDestinations.MatchManagement` (Match Management).
  Successful reruns establish the observed destination; the historical `Unknown`
  observation is inferred to have resulted from an initial cold-launch inspection
  timing race where UI hierarchy was captured before `MainActivity` finished rendering on
  Android 17 preview.
- `app://unknown`, `app://BALLISTICS`, `app://ballistics:8080/`, and `app://target//`
  fall back to `AppDestinations.TargetAnalysis` (Target Analysis screen). Successful
  reruns confirm the fallback contract in `AppScreenNavigation.kt` (`fromIntentOrNull(intent) ?: TargetAnalysis`);
  the historical `Unknown` observations are inferred to have resulted from premature layout capture.
- Cold versus warm delivery: Unrecognized cold intents fall back to `TargetAnalysis`;
  unrecognized warm intents (`handleNewIntent`) leave the active route unchanged (`?: return`).
  Alias coverage breadth is qualified as non-exhaustive (11 tested tokens vs 12 route targets in spec).
  No production defect identified in these reruns; resolver sources remain bit-for-bit unchanged.

### Match and device workflow verification

On-device workflows verified with captured UI hierarchies and screenshots:
- Match Management: Observed UI states verify first match creation, Match QR code dialog presentation,
  Import Match dialog with populated code and clipboard prompt, and clean deletion.
  Clipboard copy/paste chronology and payload byte decompression remain REPORTED where raw action
  or payload byte traces are incomplete.
- Target Photo & Camera: Observed UI states verify camera launch, virtual camera capture
  (`camera_target_*.jpg`), image control appearance, and perspective crop readiness.
  Cancellation cleanup and direct FileProvider forwarding remain REPORTED where raw action
  or cleanup proof is incomplete.
- Favorites Profile Photo: Observed UI states verify photo selection, profile save,
  photo thumbnail display in header, and profile deletion.
- Device APK Provenance: Installed base APK identity is supported by actual device `pm path`
  (`/data/app/~~.../base.apk`) and `sha256sum` (`aecb07117dd8ae9417f000ff3faa67679ef9748f2ed945a28c296d568a9ec751`)
  outputs on `emulator-5554`; host APK hash verification remains separate.
- Qualifications: Observed UI states verify screen presentation and user interaction
  flows. They do not claim physical BLE connection, live acoustic shot detection,
  optical accuracy calibration, or durable DB inspection without direct log evidence.

### Numerical and presentation regressions

- Density-altitude recovery (W10/W16): Preserves historical test matrices and REDs.
  Identifies DensityAltitudeCoordinator execution, ViewModel delegation, humidity
  CAS retry, typed rejection feedback, open-dialog draft retention, and success-only
  dismissal across 52 fresh host test cases, remaining distinct from device/empirical claims.
- Readouts: 144 unit readout cases remain 126 fresh + 18 retained.
- Translation: 75 discovered locale resource XMLs maintain structural parity (1,081 keys);
  non-English translations remain PROVISIONAL_AI pending qualified native linguistic review.
- D8 compiler hints: Four Koin factory hint warnings remain captured with root-cause NOT_PROVEN.

### Final documentation corrections, 2026-10-24

Following qualified acceptance review from Codex (`antigravity-final-documentation-corrections-plan.md`),
all documentation claims were reconciled against exact evidentiary standards:
- Clipboard export/paste chronology and payload integrity are classified as REPORTED.
- Camera and FileProvider cancellation cleanup is classified as REPORTED where chronology or cleanup proof is incomplete; screenshots confirm observed UI states, not complete lifecycle trace.
- Installed-device APK identity is supported by captured device `pm path` and `sha256sum` outputs, distinct from host APK hash verification.
- Historical deep-link selector/timing failure causes are explicitly identified as inferred; successful reruns establish observed destinations on `emulator-5554`.
- The phrase "No production code defect exists" is replaced across documentation with "No production defect identified in these reruns."
- The current worktree source scan was republished and checked cleanly via `build_source_scan.py --current-worktree` and `--check-current`.

### Final publication and evidence package

All repository documentation, queues, ledgers, and index files were frozen before
publication. The final worktree source scan was published using
`build_source_scan.py --current-worktree` and verified with `--check-current` under
Python 3.13 (`.venv-docs`). The successor evidence package is frozen outside the checkout
at `C:\Users\ikwos\AppData\Local\Temp\antigravity-final-reconciliation-20261024.zip`.

## Development phase closure and release validation checkpoint, 2026-10-25

On 2026-10-25, the development-phase documentation, R8 minification verification,
and current-worktree source scan were finalized under the authorized closure plan
(`antigravity-development-phase-closure-plan.md`).

### Release minification and resource shrinking

Release minification (`isMinifyEnabled = true`) and resource shrinking
(`isShrinkResources = true`) were enabled in `app/build.gradle.kts` (SHA-256
`DCC2D46045DA83E00857193098DC8DC148CAC1D1360CA99C57CE000751BBFE65`) with
keep rules maintained in `app/proguard-rules.pro`. The repaired minified release APK
was built, verified, and exercised on device:
- Host path: `app/build/outputs/apk/release/app-release.apk`
- File length: 7,326,307 bytes
- Host SHA-256: `6009477B2486F0D692A32A74781CCA2E5A532E24ED9187A09595C36BBE21C5CB`
- Device package path: `/data/app/~~lxNbsdc1wEqsT7TPZ-ob-g==/com.eli.ballisticspec-UZb3CYJPZ65AsLp4w40Syw==/base.apk`
- Device installed SHA-256: `6009477B2486F0D692A32A74781CCA2E5A532E24ED9187A09595C36BBE21C5CB` (byte-for-byte match via device sha256sum)
- ProGuard/R8 mapping SHA-256: `766DB73BCC638119897EBF8B0432B0BFACD3C0086E1F2599DF3DE2089FB2D7A1`
- Signing status: The release APK remains debug-signed; production signing and production-release validation were explicitly DEFERRED BY USER, not an implementation failure. No release keystore was generated or used.

### Atmospheric readout accessibility repair

The large-font layout defect in the Sniper Mode atmospheric bottom sheet (`AtmosphericSensorSheet.kt`,
SHA-256 `04F064DB83694BD4BEA6DDBBE2DBAE607EC3562DB5849270E892E60A4C112808`) was repaired:
- Root cause: An unweighted single-row layout placed the title and DataProvenanceBadge beside the trailing readout. At font scales >= 1.3 or long translations, the left-hand elements pushed the numeric readout into a narrow column (131px width) or off-screen, while Density Altitude collided with the adjacent DA Tool button.
- Repair implementation: Refactored Station Pressure and Temperature to place title and badge in a dedicated responsive `FlowRow` header, allocating the full card width (`Modifier.fillMaxWidth()`) on a dedicated row beneath for numeric value and unit. Migrated Density Altitude and DA Tool to a responsive `FlowRow(SpaceBetween)`, wrapping the button cleanly to the second row when constrained without colliding.
- Empirical device validation: Verified across font scales 1.0, 1.3, and 2.0 in English and German (`de`) at 411x914 dp. Readouts remain fully legible (978px wide, single clean line), DA Tool button maintains >= 48dp touch target, and numeric sliders/callbacks remain canonical.
- Presentation boundary: Remaining out-of-scope button-label truncation at 2.0 font scale on long translated strings is an acknowledged presentation limitation; no claim of universal accessibility across all screens is made.

### Runtime weather observation

The previous unwired-weather claim was corrected through successful runtime observation on device.
The Open-Meteo weather data source successfully fetched live atmospheric data in Sniper Mode
on device (`emulator-5554`), updating station pressure, temperature, and relative humidity
with valid live provenance.

### Retained test and evidence provenance

- Retained unit test report: `C:\Users\ikwos\AppData\Local\Temp\antigravity-development-phase-closure-20261025T080100\retained_test_evidence\TEST-com.eli.ballisticspec.ui.sniper.AtmosphericUnitPreferencePresentationTest.xml`
  (553 bytes, SHA-256 `87EC6BD86B2571375F2A8ABC902820913029A39D19F3BA3E47F68EC5555D79D2`,
  execution timestamp `2026-10-24T23:27:22.497Z`, 1 test, 0 failures, 0 errors)
  is retained and archived as historical execution evidence; it is not a fresh test run.
- Separation of evidence types: Host JVM test execution, minified release runtime inspection,
  ADB UI hierarchy dumps, and visual screenshots are kept distinct. Observed match UI field
  equality is not extended into equality of uninspected hidden fields, nor is WEZ rendering
  extended into empirical ballistic certification.

### Scope qualifications and status dispositions

- Production signing and release checks: DEFERRED BY USER.
- Development phase closure: All confirmed mandatory implementation defects from these reviews are closed. No other confirmed mandatory implementation defect remains in this development phase.
- Operating system coverage: Oldest API 26/28 testing remains NOT_RUN; API 37 semantic inspection has tooling limitations. The observed `exit 137` is an empirical process termination observation, not proof of an OS security policy.
- Quantitative APK analyzer: Quantitative conversion is BLOCKED by unavailable analyzer helper scripts, though APK size reduction (7.3 MB minified release vs 30+ MB unminified debug), analyzer HTML/PB reports, and R8 execution are pinned.
- Koin duplicate hints: Four D8 Koin duplicate-hint warnings remain qualified: no observed runtime failures in exercised code paths; universal harmlessness and root cause remain NOT_PROVEN.
- SQLite and file cleanup: Direct SQLite transaction rollback and file-descriptor cleanup claims remain qualified where raw empirical traces are absent.
- Localization: Non-English copy across 75 discovered locale files remains PROVISIONAL_AI; native-human linguistic review remains NOT_RUN.
- Physical hardware: Physical BLE peripherals, acoustic shot detection, and optical calibration remain NOT_RUN/BLOCKED without physical hardware.
- Numerical audits: Math review routes, historical test skips, and bounded domain approximations remain intact. This phase represents development closure, not scientific or production-release approval.

## Protected completed checkpoints

[Favorites grams input](favorites-bullet-weight-units.md): 139 selected host cases,
debug assembly and HIGH source/evidence review passed. Storage remains grains.
[Detector continuity](shot-detector-continuity-repair.md): ten represented failures
fixed; 117 functional cases and two observational probes passed with HIGH review.
[Capture errors](shot-timer-capture-error-repair.md), permission repair,
[profile names](profile-name-uniqueness.md), file-backed reopen evidence and
pre-release database policy retain their separate scopes and historical evidence.

The latest starting APK is SHA256
`537daa6d1cf2810ab95a5a389b6f664f5f061dbeb6100439f06464b93b4b3c64`.
It is a starting checkpoint, not evidence for future changes.

## Explicit exclusions and unavailable evidence

No automatic SI-storage or TextFieldState migration, manual timer, audio-focus
policy, match/HUD expansion, weather/location feature, new BLE protocol or solver
upgrade is implied. Preserve stopped hypotheses and historical provenance gaps;
missing originals cannot be reconstructed as verified evidence. Native-human
translation approval and physical acoustic/optical/BLE calibration require
qualified people or hardware and stay outside agent-only completion claims.


## Wind HUD implementation checkpoint

[The first batch](wind-speed-preference.md) has fresh121/121 host PASS and a pinned
debug APK. Fresh MEDIUM execution returned writer ownership; HIGH source/evidence review passed.
The next unit batch follows. Do not send this intermediate build to Antigravity as a
manual mid-task handoff. Existing external validation packets remain historical.

## Atmosphere HUD implementation checkpoint

[The second batch](atmosphere-unit-preferences.md) has66/66 selected host PASS
and debug assembly PASS. Fresh MEDIUM execution returned writer ownership;
HIGH source/evidence review passed. Favorites environmental fields and
remaining dimensional/output consumers follow before the consolidated handoff.

## Favorites environment implementation checkpoint

[Four environment fields](favorites-environment-unit-preferences.md) now consume
independent temperature, pressure and wind units while keeping canonical storage.
Fresh MEDIUM execution passed157 unique selected host cases and debug assembly;
HIGH review passed. Bullet dimensions, node presentation, remaining output
consumers and later queue items continue here.

## Favorites dimension implementation checkpoint

[Twist and bullet length](favorites-bullet-dimension-units.md) now consume the
independent inch/mm preference. MEDIUM execution passed179 unique selected host
cases and debug assembly; fresh HIGH review passed on 2026-10-21. This batch reused a MEDIUM agent
because fresh creation was blocked by the session thread limit. Node presentation,
energy, remaining outputs and later queue items continue here.

## Read-only unit consumers checkpoint

[MV-temperature rows and timer profile mass](remaining-unit-readouts.md) now
consume their selected units while keeping canonical nodes and selection payloads.
MEDIUM execution passed144 selected cases (126 current executions and18 retained
cached unchanged-source cases), resource gates and debug assembly. Fresh HIGH
review passed. Fresh execution-agent creation was blocked, so an existing
MEDIUM agent handled this bounded assignment. Energy and the later queue continue.
