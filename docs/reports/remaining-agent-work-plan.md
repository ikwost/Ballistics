---
type: Implementation Plan
title: Remaining agent implementation queue
description: Gives bounded implementation handoffs and the order before one consolidated Antigravity validation.
tags: [planning, localization, architecture, validation]
sources:
  - resource: remaining-implementation-execution.md
  - resource: ../agent-workflows.md
status: draft
---

# Remaining agent implementation queue

## Execution rules

Use HIGH planning/review and fresh MEDIUM execution where the session permits.
If fresh creation hits the thread limit, reuse an available MEDIUM executor with
a bounded assignment and disclose that limitation. Only one repository writer
and Gradle owner at a time; reviewers and external-only preparation may overlap.
Freeze inherited diffs and affected bytes, use UTF-8 without BOM, and retain
actual failed diagnostics. No resets, whole-file recovery or automatic commits.

Complete implementation here before a single matched-build Antigravity handoff.
The user does not need to switch CLIs between phases. Every continuation receives
the current source checkpoint, exact remaining work, exclusions, gates and ownership.

## 1. Close density-altitude recovery

[Implementation and 52 fresh selected host cases passed](density-altitude-feedback-recovery.md).
Independent HIGH source/evidence review also passed. Preserve
the formula/domain, humidity-snapshot CAS retries, feedback-only rejection,
once-per-open drafts, per-input invalid-initial recovery and success-only dismissal.
The report and implementation ledger record that accepted checkpoint; resource
extraction is next.

## 2. Extract remaining visible strings in bounded slices

Parent schedules translation preparation, applies reviewed resources under exclusive
writer ownership, runs resource gates, then hands Kotlin integration to MEDIUM.
Discover resource files each time; preserve indexed signatures and exact aliases
he/iw, id/in, no/nb, fil/tl. Non-English translation is PROVISIONAL_AI and native
review stays NOT_RUN. Resource parity alone is not visual or linguistic acceptance.

### 2.1 PNG, navigation labels and Target badges

Resource preparation and parent application are complete: seven keys in all 75
discovered files; verify_strings passed 783-key signatures/aliases, resource
compilation passed and AllLanguagesStringParityTest passed four cases. Evidence
is under TEMP/export-labels-localization-20261021. Kotlin integration, native
rendering and the guard repair passed HIGH review; see [the report](localized-export-labels.md).
Initial evidence has 47 fresh cases; the separately pinned repair has 32 fresh
cases. Reviewed repair APK: 969dfc3e4954cf37384989775b97aecabcbd04f1822ac7c44c78cdda4f400984.

Five Kotlin paths:

- `feature/ballistics/impl/src/main/java/com/eli/ballisticspec/ui/ballistics/BallisticTableExporter.kt`
- `app/src/main/java/com/eli/ballisticspec/ui/components/navigation/AppNavigationDrawer.kt`
- `feature/ballistics/impl/src/main/java/com/eli/ballisticspec/ui/ballistics/components/BallisticTableHeader.kt`
- `feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/canvas/TargetShotImpactDrawer.kt`
- `feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/canvas/TargetCanvasOverlay.kt`

Exact new resource contract:

| Key | English source | Indexed arguments |
| :--- | :--- | :--- |
| menu_sniper_mode | Sniper Mode | none |
| drawer_footer_format | v%1$s · Test AI Ballistics | version string |
| export_preset_format | Preset: %1$s | nominal preset name |
| export_system_format | System: %1$s | localized unit-system label |
| export_zero_velocity_format | Zero: %1$s  ·  V0: %2$s \| BC: %3$s | formatted distance, velocity, three-decimal BC |
| export_sight_riser_format | Sight Ht: %1$s  ·  Riser: %2$s | formatted sight/riser values including inch marks/sign |
| export_value_unavailable | N/A | none; unavailable, not numeric zero |

Preserve Test AI Ballistics branding, V0/BC and nominal ammunition names. Keep
current footer version sourcing. Preserve intentional format whitespace with
[Android resource quoting](https://developer.android.com/guide/topics/resources/string-resource#escaping_quotes).
Reuse existing poa_group_format and es_group_format for Target labels. Resolve
them at the composable TargetCanvasOverlay caller and pass strings into the
non-composable DrawScope helper. Do not capture stale locale state or change
physical coordinates, visibility, anchoring, shot numbering or dragging.

Invoke the actual PNG exporter with German, Hebrew, Arabic and Persian resources;
inspect drawn labels, mixed technical tokens, unavailable near-zero output,
text width and RTL shaping. Render the actual drawer/header and Target overlay.
Tests must exercise callbacks and locale changes, not merely inventory keys.
Preserve the exact CSV byte contract, precision, enum order, explicit-unit header,
UTF-8 without BOM, CRLF and Locale.US. There is no PDF exporter in this file.

Selected existing gates: BallisticTableExporterTest,
TargetPhysicalDirectionRtlTest, TargetPhysicalGridRenderingTest,
AllLanguagesStringParityTest, verify_strings.ps1, resource compilation and debug
assembly. Proposed meaningful additions: BallisticTableLocalizedPngExportTest,
NavigationLabelsLocalizationTest and TargetLocalizedBadgeRenderingTest.

### 2.2 Shot Timer UI and share report

The ten History keys and five Target report keys passed independent HIGH
preparation review and were applied together to all 75 discovered resource files.
Structural parity passed with 798 keys; resource compilation and four host parity
cases passed. Their results are
recorded externally at TEMP/report-resources-application-20261021. These additions
postdate the reviewed guard-repair APK. Kotlin integration remains separate.

[History integration and HIGH review passed](shot-timer-history-localization.md):
35 fresh selected host cases, resource/build gates and preserved scoring handoff.
Own ShotTimerHistoryScreen.kt and ShotSplitTable.kt under the Shot Timer feature.
Inventory report headings, drill/firearm prefixes, total/shots, first/best/average
split, par/breakdown, late/grace markers, shot-line format, chooser title and
share/delete accessibility. Reuse existing equivalent resources. Replace exposed
session_card identifiers with meaningful accessibility or move identifiers to
test tags. Preserve user titles, detector/timing/storage and scoring payloads.
Require actual report-generation and localized History/ShotSplit rendering tests;
ShotTimerHistoryViewModelTest alone does not cover these outputs.

Adapt only the machine-card selectors in HitFactorRouteReentryFixture and
HitFactorLifetimeBoundaryFixture from content description to test tag. Preserve
all real History descendant actions and payload/lifetime assertions. Run
HitFactorRouteReentryTest and HitFactorLifetimeBoundaryTest as protection gates.

### 2.3 Target report and turret education

Own TargetGroupStatsCard.kt. Include buildAdjustmentsReport, copy output and
turret explanatory text, not just direct Text literals. Reuse direction and
metric resources. Preserve click signs, zero, optional mean radius, technical
numbers/units, user group names and all physical calculations. Test real report
output in non-English configurations and retain physical RTL protections.

### 2.4 HUD, atmosphere and weather errors

Inventory SniperHudScreen, SniperHudTopAppBar, SniperHudLayouts,
ModeSegmentedSelector, EngagementRangeCard, SniperElevationWindCard,
SniperLargeTurretDialView, StickyTacticalHudHeader, SniperInputDeck,
TransonicWarningBanner, WindRoseDial and AtmosphericSensorSheet.
Translate surrounding default-profile/source prose; preserve nominal .308 Win,
OPEN-METEO and BLE identities. Render localized dial direction/count presentation
from existing fields; preserve domain English callout compatibility fields.

Carry no-connection, timeout and generic weather failure through UiText state
to the sheet. Preserve retry/dismiss behavior, with actual VM mapping and translated
UI tests. Do not add a weather feature. Retain the selected atmosphere, wind and
energy preference/presentation tests for all touched surfaces.

### 2.5 Tools and WEZ

Inventory TacticalToolsBottomSheet, TargetMillingDialog, MovingTargetSpeedDialog,
TrajectoryTruingDialog, MirageWindGuideDialog, ReticleChooserDialog,
RangeInputBottomSheet, MultiTargetRangeCardView and WezSimulationSheet.
Include drawn/model-derived output. Preserve examples, physical values, nominal
reticle names, solver/truing/stopwatch behavior and withdrawn-feature boundaries.
Reuse completed DA resources. Undrawn WEZ Pareto labels and compatibility aliases
are not translation targets. Add actual localized component checks and retain
the existing selected milling, moving-target, truing and WEZ regressions.

### 2.6 Match

Inventory MatchManagementScreen/ViewModel and relevant message state: list/empty
states, generated names, summaries, dialogs, validation/accessibility, QR clipboard
label, default DOPE name and import/export messages. Preserve user names,
BSPEC1 protocol bytes, CIRCLE machine shape, canonical units and MatchWindDraft
ownership/validators. Retain Match wind/presentation/ViewModel regressions.
[Twelve actual-dialog diagnostics remain SKIPPED/BLOCKED](match-wind-unit-preferences.md);
carry actual confirmation/recovery/stale callbacks/reopen into final device tests.

## 3. Exact deep links and production module boundaries

HIGH planning precedes two separate MEDIUM assignments. Replace substring route
matching with an explicit app URI allowlist while preserving canonical routes,
exact supported aliases, unknown-launch fallback and ignored unknown new intents.
Specify root path, query/fragment, authority, port, userinfo and case policies and
test malformed/foreign/ambiguous input. Keep links navigation-only. Update the
documentation verifier and its regression tests if resolver discovery changes.

Remove production feature imports of data implementations. Move Sniper sensor,
BLE and weather bindings to the data module without changing activation or scope.
Introduce a domain image-acquisition boundary delegating existing fallback/cache/
camera semantics; preserve file/content URI ownership and FileProvider behavior.
Remove proven-unused production Gradle edges. Ballistics, Target and Favorites tests
currently use real data implementations: retain explicit test-only edges or relocate their
integration fixtures to app; do not replace real persistence evidence with fakes.
Require import/dependency boundary checks, actual runtime DI resolution and debug
assembly in addition to relevant feature regressions.

## 4. Final consolidation

Review changed numerical/presentation paths against existing physical fixtures;
qualify performance and scientific evidence precisely. Consolidate docs, regression
ledgers, source pins and APK linkage. Do not reconstruct missing historical proof
or relabel host evidence as device/physical validation. Run documentation and any
changed helper gates. Publish/check the current source scan last, after all other
repository writes; it remains intentionally stale during implementation.

## 5. One final Antigravity assignment

Pin the final APK/source checkpoint and provide a read-only device runbook covering
the changed flows, actual Match dialogs, lifecycle, localized rendering, gestures
and accessible behavior. Keep host, device and hardware results separate. Native
human linguistic approval and physical BLE/acoustic/optical calibration remain
external requirements; agents cannot manufacture that evidence.

## 6. Current consolidation and successor ownership checkpoint, 2026-10-23

On 2026-10-23, sections 1 through 3 reached completion: density-altitude recovery,
localized resource slices across 75 discovered files (PROVISIONAL_AI), exact
deep-link allowlisting, and module-boundary decoupling with pure-string image
acquisition completed implementation and independent HIGH review. The accepted
debug APK is SHA256 `aecb07117dd8ae9417f000ff3faa67679ef9748f2ed945a28c296d568a9ec751`.

The latest user directive supersedes earlier language requiring all routine
phases to execute within Codex prior to handoff. Under this split:
- Antigravity owns routine validation, helper/boundary evidence finalization,
  device deep links, on-device FileProvider image workflows, Match dialog/clipboard
  verification, localization/font checks, routine formatting and gates, and
  external evidence packaging.
- Codex retains complex architectural and mathematical decisions, high-effort
  reviews, and final publication ownership.
- The parent will explicitly hand over publication ownership to Antigravity
  following review of initial findings. Once handed over, Antigravity executes
  `docs/audits/math/build_source_scan.py --current-worktree` followed by
  `--check-current` as the last repository writes.

## 7. Final evidence reconciliation and publication disposition, 2026-10-24

Following the HIGH review of the routine validation delivery (`routine-delivery-freeze-high-review-20261024`),
Codex transferred final publication ownership to Antigravity under exclusive writer and
Gradle ownership.

Antigravity completed the required evidence reconciliation and publication tasks:
1. Reconciled the seven contradictory deep-link observations from the routine delivery
   via targeted emulator reruns on `emulator-5554` (API 37) under base APK
   `aecb07117dd8ae9417f000ff3faa67679ef9748f2ed945a28c296d568a9ec751`. Reruns establish
   the observed destinations (`app://sniper`, `app://sniper/` -> `SniperMode`;
   `app://matches/` -> `MatchManagement`; `app://unknown`, `app://BALLISTICS`,
   `app://ballistics:8080/`, `app://target//` -> fallback `TargetAnalysis`), while historical
   selector and cold-start inspection timing causes are explicitly noted as inferred.
   No production defect identified in these reruns.
2. Corrected summary totals and assembled `reconciliation_ledger.json` preserving original
   observations alongside fresh rerun evidence and layout dumps.
3. Qualified device evidence scope: observed Match QR/clipboard, target camera, and Favorites
   photo UI states verified on device; clipboard export/paste chronology and camera cancellation
   cleanup remain REPORTED where raw action or cleanup proof is incomplete; installed base APK
   identity is supported by actual device pm path and sha256sum outputs, distinct from host APK
   hash checks; preserved physical BLE, live acoustic detection, and optical calibration as
   external NOT_RUN; non-English translations remain PROVISIONAL_AI; historical D8 hint warnings
   retain root-cause NOT_PROVEN.
4. Validated repository documentation and ran documentation gates.
5. Published and verified the current worktree source scan via `build_source_scan.py --current-worktree`
   and `--check-current` as the final repository mutations.
6. Assembled and delivered the successor evidence package outside the checkout at
   `C:\Users\ikwos\AppData\Local\Temp\antigravity-final-reconciliation-20261024.zip` with
   manifest, hashes, and explicit release of writer and Gradle ownership.
7. Completed final documentation corrections per `antigravity-final-documentation-corrections-plan.md`:
   consistently distinguished observed, reported, inferred, and unverified claims, and republished
   the final source scan.

## 8. Development phase closure and release validation disposition, 2026-10-25

Following the R8 minification enablement, atmospheric readout accessibility repair,
and user direction explicitly deferring production signing, the development phase
reached closure under `antigravity-development-phase-closure-plan.md`:

1. **R8 Minification and Shrinking Verified**: Release minification and resource shrinking
   are enabled in `app/build.gradle.kts` (SHA-256 `DCC2D46045DA83E00857193098DC8DC148CAC1D1360CA99C57CE000751BBFE65`).
   The resulting minified release APK (`app-release.apk`, length 7,326,307 bytes,
   SHA-256 `6009477B2486F0D692A32A74781CCA2E5A532E24ED9187A09595C36BBE21C5CB`) was
   verified on device (`emulator-5554`) via `pm path` and `sha256sum`.
   ProGuard/R8 mapping SHA-256 is `766DB73BCC638119897EBF8B0432B0BFACD3C0086E1F2599DF3DE2089FB2D7A1`.
2. **Production Signing Deferred**: Production keystore creation, signing configuration,
   and production-release validation are DEFERRED BY USER. The release APK remains debug-signed.
   This deferral is a user decision, not an implementation failure.
3. **Atmospheric Readout Accessibility Repaired**: In `AtmosphericSensorSheet.kt` (SHA-256
   `04F064DB83694BD4BEA6DDBBE2DBAE607EC3562DB5849270E892E60A4C112808`), unweighted row
   collisions under font scale >= 1.3 were resolved by placing titles and badges in a
   dedicated responsive `FlowRow` header and giving numeric readouts a dedicated full-width line.
   Density Altitude and DA Tool button wrap cleanly. Verified on device at font scales 1.0, 1.3,
   and 2.0 in English and German.
4. **Runtime Weather Verified**: The previous unwired-weather claim was corrected through
   successful runtime observation of Open-Meteo weather fetch in Sniper Mode on device.
5. **Retained Evidence Pinned**: Unit test report `TEST-com.eli.ballisticspec.ui.sniper.AtmosphericUnitPreferencePresentationTest.xml`
   (553 bytes, SHA-256 `87EC6BD86B2571375F2A8ABC902820913029A39D19F3BA3E47F68EC5555D79D2`)
   is retained and archived with its original execution timestamp (`2026-10-24T23:27:22.497Z`);
   it is not described as a fresh test run.
6. **Mandatory Defect Status**: No other confirmed mandatory implementation defect remains
   in this development phase.
7. **Known Presentation and Platform Limitations**:
   - Out-of-scope large-font button-label truncation is an acknowledged presentation limitation;
     no universal accessibility claim is made.
   - Oldest API 26/28 coverage remains NOT_RUN; API 37 semantic inspection has tooling limitations.
     Exit 137 is an empirical observation, not proof of a security policy.
   - Quantitative analyzer conversion is BLOCKED by unavailable scripts, though HTML/PB reports and R8 execution are pinned.
   - Koin duplicate-hint warnings remain qualified with root cause NOT_PROVEN (no failures observed in exercised paths).
   - SQLite transaction and file-handle cleanup claims remain qualified where raw evidence is absent.
   - Non-English copy across 75 discovered locale files remains PROVISIONAL_AI; native-human review is NOT_RUN.
   - Physical BLE, acoustic detection, and optical calibration remain NOT_RUN/BLOCKED.
   - Numerical REVIEW routes and historical skips remain intact. This marks development closure, not scientific certification.
8. **Final Source Scan Published and Checked**: Following all documentation updates, the current worktree
   source scan was published via `build_source_scan.py --current-worktree` and verified via
   `build_source_scan.py --check-current`.
9. **Successor Evidence Package**: Complete evidence package delivered outside the checkout with
   full manifest and hashes; writer and Gradle ownership released.
