# Antigravity: complete application localization

## Assignment and authority

Complete all remaining string translation and localization work in BallisticSpec:
inventory, translation quality repair, Kotlin/UI wiring, relevant tests, localized
rendering checks and a reviewable final delivery. Implement the changes directly
in the existing checkout; a proposal-only XML package is insufficient.

This is the user's new localization handoff. For this assignment it supersedes the
read-only/proposal-only restrictions of earlier Antigravity translation plans and
the earlier instruction to wait until the final device-validation handoff. It
does not authorize unrelated feature development or architecture repairs.

Repository: `C:\Users\ikwos\AndroidStudioProjects\BallisticSpec`.
Codex yields application/resource/test writer and Gradle ownership for this task.
Do not start while another writer or Gradle invocation is active. Once this
assignment is running, Codex must not modify shared sources or run Gradle until
Antigravity returns ownership. Read-only review may run concurrently.

Work through the phases below without asking the user to switch CLIs between
phases. Use high-effort planning/review and fresh medium-effort execution contexts
where the host supports them. Pass each worker only its bounded scope, current
baseline and required checks. Keep one writer and one Gradle owner at a time;
resource and UI workers must be scheduled sequentially. If delegation or effort
selection is unavailable, state the limitation and continue within the same scope.

## Read first

- [AGENTS.md](AGENTS.md), [module index](llms.txt) and
  [agent workflows](docs/agent-workflows.md).
- [Localization role](.agents/subagents/localization-specialist.md),
  [UI designer role](.agents/subagents/android-ui-designer.md),
  [test role](.agents/subagents/test-engineer.md) and
  [QA role](.agents/subagents/qa-inspector.md).
- [Design-system skill](.agents/skills/design-system/SKILL.md) and the feature
  skills/contracts for each touched subsystem. Read the
  [Sniper skill](.agents/skills/sniper-mode/SKILL.md) and
  [MVI skill](.agents/skills/mvi-architecture/SKILL.md) before weather/message work.
- [Current translation checkpoint](translation-integration-checkpoint.md),
  [implementation checkpoint](implementation-continuation-checkpoint.md) and
  [remaining implementation queue](docs/remaining-agent-work-plan.md).

Older checkpoints describe historical state. Discover current sources and hashes;
never restore an old snapshot to make the checkout match a document.

## Current starting point

At the latest accepted checkpoint, 75 discovered centralized locale files contain
1,078 keys each. Rediscover both counts at intake; they are not hardcoded targets
for future additions. All visible string resources belong in
`core/common/src/main/res/values*/strings.xml`.

The 94 HUD/weather keys and 186 Tools/WEZ/Match additions are already merged.
Their presence does not mean all callers use them. Prefer existing equivalent
keys before adding anything. The existing `match_management_title` must be
preserved unless a separately documented linguistic correction is justified.
Use these agreed substitutions when extracting callers:

| Omitted duplicate key | Existing key to use |
| --- | --- |
| `tools_illumination_off` | `shot_timer_chip_off` |
| `milling_custom` | `shot_timer_tab_custom` |
| `tools_close` | `shot_timer_close` |

Completed localization to preserve includes export/navigation/Target badges,
Shot Timer History/share/splits, Target report/turret picker, and HUD A1:
`SniperElevationWindCard.kt`, `SniperLargeTurretDialView.kt` and the presentation
helper `SniperHudText.kt`. Audit their translations and regressions as appropriate;
do not reimplement already accepted code without a demonstrated defect.

Target acceptance: 13 fresh report/picker tests; physical RTL12/grid15 retained
with source applicability. HUD A1 HIGH review accepted 20 fresh selected tests,
string validation and debug assembly. Its latest APK SHA-256 is
`E59FDE92D70B1DD1BF25F79D11FD1277853016D52949CF67B6D118590D6F645A`.
This is an intake reference, not permission to claim it matches later changes.

Optional prior evidence, if still present:

- `%TEMP%\hud-localization-high-plan-20261021`: A/B contracts and implementation
  handoff. Resource-preparation assumptions there are obsolete.
- `%TEMP%\tools-wez-localization-high-plan-20261021`: earlier Tools/WEZ contracts.
- `%TEMP%\antigravity-translation-repair-high-review-20261022`:
  `allowlist.json`, `checks.json`, `independent-reconciliation.json`, `review.md`.
- `%TEMP%\hud-a1-execution-20261022` and
  `%TEMP%\hud-a1-high-review-20261022T170844Z`: completed A1 evidence.

The repaired delivery's `reconciliation.md` invents 61 old A/B keys and omits 61
real original keys. Do not use that table for implementation. Prefer actual
current resources/callers and the independent reconciliation. If TEMP inputs
are missing, reconstruct a current inventory from the checkout and report the
missing historical evidence; do not invent it or block ordinary implementation.

## Scope and invariants

Authorized writes: centralized translations, presentation call sites, minimal
UI message state/action changes required for localization, focused tests, and
relevant documentation. This includes a whole-application audit of existing
localized copy and live user-facing literals, not just the newly added keys.

Keep solver/math/domain behavior, physical constants, thresholds, validation
ranges, units/conversions, precision, signs, truncation, timing, service lifecycle,
database schema and import/export protocol unchanged. Do not undertake deep-link,
module-boundary, persistence or performance refactors in this assignment.

Preserve user-entered/imported/stored names, profiles and existing records. Localize
new generated defaults at creation time; never reinterpret stored text by comparing
it with an English default. Preserve wire values, enum identifiers, `BSPEC1:`,
`CIRCLE`, nominal caliber/reticle designations and brand identities. Translate
surrounding prose without renaming a technical identity.

Keep editable numbers and machine/export contracts compatible with Locale.US.
Preserve established numeric rendering policies; do not silently introduce a
different rounding or number-localization policy. Retain placeholder index,
type, precision, significant whitespace and argument meaning. CSV protocol bytes,
headers/order/CRLF and serialization are not human prose to translate unless an
existing explicit contract already says otherwise. Human-readable share/clipboard
reports, export labels and accessibility descriptions are localization targets.

Physical image coordinates, reticle axes, wind angles, turret arrows and impact
positions do not mirror for RTL. Navigation and ordinary start/end layout may
mirror. Preserve current click/count/direction field ownership; do not parse English
domain callouts or derive a direction from a count sign when a direction field exists.

No resets, whole-file restores, blanket reformatting, destructive cache cleanup,
commits, automatic ARTEMIS or modifications to frozen evidence. Preserve the large
dirty worktree. Stop one repair hypothesis after three failed attempts, retain
diagnostics and proceed with independent work.

## Phase 0: intake and ownership

1. Confirm no other writer/Gradle owner is active. Capture HEAD, full status,
   staged/unstaged diffs, untracked paths, index hash, exact owned source/resource
   hashes and byte snapshots before edits. Separate inherited changes from your
   changes. Use bounded diffs against intake, not only against Git HEAD.
2. Create a new timestamped external evidence directory under TEMP. Do not
   overwrite prior deliveries. Put raw logs, screenshots and XML reports there;
   keep permanent summaries and relevant source documentation in the checkout.
3. Discover all resource files, supported locale codes/aliases, current keys,
   language-setting mechanism, existing tests and available devices. Do not install
   SDKs, dependencies or tools automatically. Record unavailable capabilities.
4. Record baseline structural gates. A failing baseline is a finding, not permission
   to weaken the check. Use an existing app language preference when it differs
   from device locale; prove the rendered language rather than only a shell setting.

Deliver an intake ledger and small ordered work batches before implementation;
continue autonomously once the inventory is concrete.

## Phase 1: whole-app localization inventory

Audit production sources under `app`, `feature` and `core`, excluding build output,
test fixtures and vendor code. Use `rg` and targeted source reads. A regex scan is
a discovery aid; inspect constructed/model-derived strings and actual callers.

Cover Text/content descriptions, dialogs, sheets, validation/snackbar/error states,
notifications, screen/action titles, generated defaults, Canvas/drawn text, share
and clipboard reports, accessibility announcements and human-readable exports.
Include resources that already exist: placeholder parity alone cannot find a
wrong-language translation or a mistranslated physical quantity.

Create a machine-readable inventory with at least:
`path`, `symbol`, `surface`, `source_text_or_key`, `resource_key`, `arguments`,
`caller_or_render_evidence`, `status`, `batch`, `rationale`.
Use statuses such as `ALREADY_WIRED`, `NEEDS_WIRING`, `NEEDS_TRANSLATION_REPAIR`,
`INTENTIONAL_TECHNICAL`, `NOT_USER_VISIBLE`, `DEFERRED_WITH_REASON`.
Track additions, corrections, reuse and unchanged keys separately. Do not claim
full coverage from a search count or count aliases as independent native reviews.

## Phase 2: translation quality and resource repairs

Review every key in every discovered locale file for meaning and context. Process
small locale/key batches; record actual coverage and uncertain terms. English is
the source contract but may also need a documented copy correction. Preserve
physical meaning; flag questionable scientific claims instead of changing formulas.

Required known repairs:

1. `sniper_density_altitude_readout_format` in `values-be`, `values-bg`, `values-ru`,
   `values-sr`, `values-uk`: current English fallbacks were deliberately retained.
   Supply correct local terms for density altitude. Air density, pressure/barometric
   altitude and "density of elevation" are different quantities. Check this term
   throughout the catalog for consistency; retain the exact format signature.
2. Review the six WEZ English-equal families: `wez_pass_count`,
   `wez_horizontal_pareto_tab`, `wez_vertical_pareto_tab`, `wez_silhouette_ipsc_a`,
   `wez_silhouette_ipsc_full`, `wez_silhouette_nato_e`. Translate human descriptors
   where appropriate while preserving numeric policy, IPSC/NATO and identifiers.
3. Review A/B equality families: `sniper_flight_time_format`,
   `sniper_velocity_format`, `sniper_energy_format`, `sniper_turret_clicks_short`,
   `sniper_cardinal_heading_format`, `sniper_source_da_tool`. Symbols and value-only
   templates may legitimately remain equal. `DA TOOL` contains an English word;
   do not call it universally native. Translate or justify each retained acronym.
4. Recheck earlier contamination families across the full catalog: Afrikaans/German,
   Persian/Arabic, Urdu/Arabic, Belarusian/Russian and Serbian/Russian. Shared scripts
   and some common terms do not justify copying another language's complete prose.

Keep proper Unicode checkmarks, middle dots, degree signs and apostrophes. UTF-8
without BOM is required. Preserve Android/XML escaping, positional formatting and
required byte-identical aliases `he/iw`, `id/in`, `no/nb`, `fil/tl`. Regional variants
may share appropriate wording but must not be forced equal merely for convenience.
Avoid unnecessary duplicate keys, uncontrolled bulk translation substitutions and
deleting unused resources as incidental cleanup.

Record an equality/fallback ledger per locale/key: intentional technical equality
with reason, shared-language wording, untranslated human copy, or uncertain term.
Record all AI linguistic work as `PROVISIONAL_AI`. Qualified native-human review
is `NOT_RUN` unless a real qualified reviewer actually performed it. Automated
syntax checks never count as human or complete linguistic approval.

## Phase 3: finish HUD, wind and atmosphere/weather wiring

Work in small independently reviewable batches. Relevant production files are
under `feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/`.
Inventory actual source; filenames below are starting points, not proof every
file needs an edit.

- `SniperHudScreen.kt`; components `SniperHudTopAppBar.kt`, `SniperHudLayouts.kt`,
  `ModeSegmentedSelector.kt`, `StickyTacticalHudHeader.kt`, `EngagementRangeCard.kt`,
  `SniperInputDeck.kt`, `TransonicWarningBanner.kt` and `WindRoseDial.kt`.
- Finish visible labels, accessibility, tabs, range wrappers, warning wrappers,
  profile/source prose, wind reference/lock/clock/category/speed/gust presentation.
  Preserve .308 Win, Open-Meteo/OPEN-METEO and BLE identities and all physical angles.
- Preserve accepted A1 card/dial/helper behavior; reuse its mapping rather than
  creating another direction/count policy.
- `AtmosphericSensorSheet.kt`, `SniperUiState.kt` and the existing weather-error
  mapping in `SniperViewModel.kt`: carry no-internet/timeout/generic failures using
  existing `UiText.StringResource` and resolve at the composable boundary. No Context
  in ViewModel, extra message stream or new ViewModel responsibility.
- Preserve loading/error clearing, existing dismiss/retry behavior, fixed-coordinate
  behavior, provenance fields, failure preservation and success-only recalculation.
  Do not add a missing dismiss button or new weather feature to satisfy a test.
- Preserve the completed density-altitude draft/rejection/recovery behavior and
  wind/atmosphere/energy preference handling.

Test actual rendered components and callbacks, plus actual ViewModel weather
failure/retry/success paths. A getString-only or mapper-only test is insufficient.

## Phase 4: finish Tools and WEZ wiring

Starting points in the same component directory:
`TacticalToolsBottomSheet.kt`, `TargetMillingDialog.kt`, `MovingTargetSpeedDialog.kt`,
`TrajectoryTruingDialog.kt`, `MirageWindGuideDialog.kt`, `ReticleChooserDialog.kt`,
`RangeInputBottomSheet.kt`, `MultiTargetRangeCardView.kt`, `WezSimulationSheet.kt`.

Cover real labels, instructions, validation, drawn text and model-derived visible
output. Reuse existing density-altitude strings and equivalent keys. Undrawn Pareto
labels, dormant compatibility aliases and machine identifiers need classification,
not artificial UI exposure. Preserve examples/physical values, stopwatches, truing
and solver behavior, seeds, calculations, confidence policies and withdrawn-feature
boundaries. Do not rename nominal reticle models. Exercise real dialogs/controls
and retain the relevant milling, moving-target, truing and WEZ regression checks.

## Phase 5: finish Match localization

Starting points under the Sniper `ui/match/` directory:
`MatchManagementScreen.kt`, `MatchManagementUiState.kt`,
`MatchManagementViewModel.kt`, with existing wind-draft helpers/tests.

Cover empty/list states, summaries, add/edit/delete/import/export dialogs,
validation/accessibility, clipboard labels and newly generated Stage/Target/DOPE
defaults. Preserve existing `match_management_title` and reuse common Cancel/Close
and direction/validation resources where semantics match.

Localize defaults at creation via a presentation-resolved argument if needed.
Preserve user edits across recomposition, existing/imported names, the target-letter
algorithm and persisted data. A previously saved literal "DOPE Card" is still stored
data; do not translate it by equality or migrate the database for localization.

Current VM error/success string fields may have no rendered consumer. Inventory
actual usage. They may receive minimal typed localization readiness if justified,
but do not invent a snackbar/new feature and claim visible coverage. Preserve
diagnostic argument semantics, including `e.message.toString()` versus an empty
string for null if the current contract distinguishes them.

Preserve BSPEC1 encoding/compression/QR size, CIRCLE, canonical ranges, sequential
repository writes, MatchWindDraft ownership and validator/callback behavior. The
existing HUD stage handoff gap is unrelated and must not be implemented here.
Actual Match dialog confirmation, invalid-value recovery, stale callbacks and
reopen behavior require real interaction evidence; prior host dialog skips are
not passing tests.

## Phase 6: app-wide completeness sweep

Return to the Phase 1 inventory after the priority batches. Finish remaining
localization in Target, Ballistic Table, Favorites, Settings, Shot Timer/History,
Hit Factor, navigation and shared components where actual live gaps were found.
Preserve their accepted lifecycle, permission, editing, export and scoring repairs.
In particular, Shot Timer recording intentionally continues across Home and in-app
navigation until explicit STOP/failure; localization must not change that behavior.

Classify every discovered literal and unresolved translation. Audit argument
context and real resource usage, not just English-equality percentages. Do not
translate debug/log text, protocol values, user content or technical-only output
to make the literal count reach zero. Do not silently omit hard-to-test surfaces.

## Phase 7: verification and localized rendering

Run checks per bounded batch, then final integration gates. Never run unfiltered
Gradle tests. Discover existing classes before invoking them; proposed new names
are not evidence that tests already exist.

Required command patterns, from the repository root in PowerShell:

```powershell
& ./scripts/agent/verify_strings.ps1
& ./scripts/agent/run_test.ps1 -Class AllLanguagesStringParityTest -Plan
& ./scripts/agent/run_test.ps1 -Class AllLanguagesStringParityTest -q
& ./gradlew.bat :core:common:compileDebugLibraryResources
& ./gradlew.bat :app:assembleDebug
& ./scripts/agent/verify_docs.ps1
```

For each actual selected test class, inspect its plan first and run through
`run_test.ps1 -Module <actual module> -Class <actual class> -q`.
Instrumentation additionally requires `-Kind instrumentation` and a fully qualified
class plus an explicitly selected authorized device. Select focused protections
for every touched behavior; do not repeatedly rerun unrelated suites.

Existing examples to discover and select as applicable include
`SniperCardLocalizationTest`, `SniperTurretLocalizationTest`,
`SniperEnergyPresentationTest`, `SniperEnergyHudIntegrationTest`,
`SniperEnergyPreferenceTest`, `SniperWindSpeedPreferenceTest`,
`SniperAtmospherePreferenceTest`, `SniperDensityAltitudeFeedbackTest`,
`TargetReportLocalizationTest`, `TargetTurretPickerLocalizationTest`,
`TargetPhysicalDirectionRtlTest`, `TargetPhysicalGridRenderingTest`,
`ShotTimerHistoryLocalizationTest`, `ShotSplitTableLocalizationTest` and
`MatchManagementViewModelTest`. Find actual milling/truing/WEZ and other affected
classes from the checkout. Keep all existing semantic/numeric assertions; change
only selectors that necessarily depend on newly localized visible text.

New tests must exercise actual localized components, real callbacks and actual
state flow. Include independently specified non-English expected wording,
German plus Hebrew and representative Arabic/Persian as appropriate, runtime
language changes, long translations, incomplete numeric edits/unit toggles when
touched, and unchanged technical numbers/directions. Capture an actual failure
before fixing a demonstrated wiring defect; do not force every pure copy edit
through an artificial red test or duplicate implementation in test code.

Archive JUnit XML immediately after each suite, native exit, exact filter/module,
source pins, task outcomes and timestamps. `UP-TO-DATE`/`FROM-CACHE` is retained
evidence, not fresh execution. If freshness is needed, use the documented isolated
workspace force-only Test harness with unique external CREATE_NEW event/output
paths. Keep compiler/DI options unchanged. Do not weaken tests for a green result.
If resource compilation is up-to-date and fresh compilation is claimed, explicitly
rerun only the applicable resource task. Build a normal final debug APK with no
compiler/DI bypass and pin its bytes. Preserve failed attempts separately.

For localized device/emulator checks, pin installed APK to the final built APK;
record device/API, actual effective language, direction and font scale. Inspect
fresh UI bounds before actions; use the repository UI helpers with explicit device
selection and new evidence filenames. Restore locale/font/accessibility settings
after testing. Do not silently clear user app data or overwrite existing records.

Cover the changed HUD, weather states, Tools, WEZ, Match dialogs and representative
already-completed reports. Inspect Hebrew/Arabic/Persian mixed RTL/LTR text, unchanged
physical dials/axes, German/other long labels, font scales 1.3/2.0, accessibility
names/focus order, language switching and visible share/clipboard output. Observe
spoken TalkBack output only if it can actually be heard/recorded; a focus rectangle
does not establish speech. A missing device or unavailable scenario is NOT_RUN or
BLOCKED with a reason, not a reason to stop independent translation work.

## Phase 8: review, documentation and final delivery

Perform a separate high-effort review of each completed batch's scoped diff,
translation semantics and evidence. If no independent reviewer is available,
disclose that limitation and provide a clearly identified self-review. Review
does not turn AI translations into native-human approval.

Update relevant permanent localization/feature documentation and the completion
queue. Keep historical evidence and chronology intact. The final whole-worktree
source scan and non-localization numerical/architecture consolidation remain
Codex-owned; do not publish/finalize the source scan during this handoff.

Return one new external versioned package and ZIP with SHA-256, containing:

- `summary.md`: completed phases, actual gates, unresolved defects/fallbacks and
  ownership released; distinguish implementation completion from native approval.
- `inventory.csv`: final disposition of every discovered localization surface.
- `locale-ledger.csv`: all discovered locales, current key counts, actual AI review
  coverage, qualified human coverage/status and remaining uncertainties.
- `key-findings.csv` and `fallback-ledger.csv`: exact locale/key, before/after,
  reason, technical equality/uncertainty and unresolved items.
- `resource-contracts.json`: exact additions/corrections/reuse, format signatures,
  argument meanings and callers; reconcile against the real intake without invented
  keys or counting corrections as additions.
- `test-ledger.csv` and `device-cases.csv`: host/instrumentation/device tiers,
  fresh/retained classification, actual timestamps, filters, native exits, counts,
  PASS/FAIL/BLOCKED/NOT_RUN and supporting artifacts.
- Intake/final source and resource pins, scoped task-relative diffs, exact final
  owned source snapshots, unrelated-file/index preservation proof, raw logs,
  archived XML, screenshots and APK/source/device linkage.
- `rawmanifest.json`: actual artifact paths, lengths and SHA-256s. Verify every
  entry and ZIP payload; state whether the manifest itself is excluded to avoid
  recursive self-hashing. Never count directories as evidence files.

Do not label all localization finished while live user-facing literals or
untranslated human prose remain silently undisclosed. Report a qualified result
when AI copy is complete but human review/device coverage is unavailable. Clearly
separate discovered keys, reviewed keys, rendered surfaces and executed tests.

Final response to the user/Codex must give: package location and hash, changed
file/key counts, completed phases, actual tests/build/device outcomes, remaining
localization issues and ownership release. Codex will review the delivered source
changes and continue the separate architecture/numerical/final-validation work.

## Ready-to-send instruction

> Follow `antigravity-complete-localization-plan.md` in the current BallisticSpec
> checkout. You own the complete remaining localization task, including direct
> Kotlin/UI wiring, all-locale translation repair, focused tests, localized rendering
> checks and the final evidence package. Earlier proposal-only/read-only translation
> restrictions are superseded for this assignment. Preserve existing dirty work,
> completed repairs and all numerical/protocol/lifecycle behavior. Run one writer
> and one Gradle owner at a time; do not stop after preparing XML proposals. Report
> actual limitations and release ownership when the task is complete.
