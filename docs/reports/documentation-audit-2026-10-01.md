---
type: Report
title: Documentation and project skills audit, 2026-10-01
description: Records coverage, evidence, repairs and verification for the phased documentation audit.
tags: [documentation, audit]
sources:
  - resource: ../../AGENTS.md
  - resource: ../agent-workflows.md
  - resource: ../okf-profile.md
status: stable
---

# Documentation and project skills audit, 2026-10-01

## Progress checklist

- [x] Phase 1: Read governance and record baseline.
- [x] Phase 1: Inventory and coverage checklist.
- [x] Phase 2: Read all in-scope artifacts and trace behavioral claims.
- [x] Phase 2: Run documentation, helper and string gates.
- [x] Phase 3: Fresh GPT-6 Astra High read-only review and finding consolidation.
- [x] Phase 4: Repair confirmed errors within authorized scope; parent diff review passed.
- [x] Phase 6: Final verification, dispositions and completion handshake.

The request specifies no Phase 5. This checklist preserves its phase numbering.

## Baseline and preservation

Commit: `9168d40418ae7f7da5893455d6d7eb831a9a84c1`.
Initial working tree: one modified application file,
`feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/TurretZeroedBanner.kt`.
Its complete initial diff removes the imports `androidx.compose.ui.graphics.Brush`
and `androidx.compose.ui.graphics.Color`; there are no staged changes or other
initial changes. This edit is user-owned and must remain intact.

Application Kotlin, XML, Gradle configuration and schemas are read-only.
No commits, dependency installations or ARTEMIS runs are authorized.
Coordinator model/speed cannot be changed by task tools; delegated audit/repair
work requests GPT-6.1 Sol High and independent review requests GPT-6 Astra High.

## Coverage and exclusions

Baseline inventory: 60 documentation artifacts. A per-file checklist follows; every inventoried document was read by the assigned auditor or coordinator.

- [x] .agents/skills/ballistic-table/SKILL.md — Sol contract audit
- [x] .agents/skills/data-layer/SKILL.md — Sol contract audit
- [x] .agents/skills/design-system/SKILL.md — Sol contract audit
- [x] .agents/skills/favorites-profiles/SKILL.md — Sol contract audit
- [x] .agents/skills/hit-factor/SKILL.md — Sol contract audit
- [x] .agents/skills/mvi-architecture/SKILL.md — Sol contract audit
- [x] .agents/skills/settings-prefs/SKILL.md — Sol contract audit
- [x] .agents/skills/shot-timer/SKILL.md — Sol contract audit
- [x] .agents/skills/SKILL_TEMPLATE.md — Sol contract audit
- [x] .agents/skills/sniper-mode/SKILL.md — Sol contract audit
- [x] .agents/skills/target-analysis/SKILL.md — Sol contract audit
- [x] .agents/skills/ui-navigation/SKILL.md — Sol contract audit
- [x] .agents/subagents/android-ui-designer.md — coordinator; read
- [x] .agents/subagents/artemis-runner.md — coordinator; read
- [x] .agents/subagents/ballistics-math-auditor.md — coordinator; read
- [x] .agents/subagents/doc-maintainer.md — coordinator; read
- [x] .agents/subagents/localization-specialist.md — coordinator; read
- [x] .agents/subagents/qa-inspector.md — coordinator; read
- [x] .agents/subagents/test-engineer.md — coordinator; read
- [x] .github/copilot-instructions.md — coordinator; read
- [x] AGENTS.md — coordinator; read
- [x] CLAUDE.md — coordinator; read
- [x] constraints_dump.txt — coordinator; read
- [x] constraints_dump_utf8.txt — coordinator; read
- [x] docs/agent-workflows.md — Sol contract audit
- [x] docs/architecture/ADR-001-mvi-architecture.md — Sol contract audit
- [x] docs/architecture/ADR-002-multi-module.md — Sol contract audit
- [x] docs/architecture/ADR-003-data-layer.md — Sol contract audit
- [x] docs/architecture/ADR-004-unit-system-ssot.md — Sol contract audit
- [x] docs/architecture/ADR-005-target-canvas-coordinates.md — Sol contract audit
- [x] docs/architecture/ADR-006-ballistics-engine.md — Sol contract audit
- [x] docs/architecture/ADR-007-navigation3-architecture.md — Sol contract audit
- [x] docs/architecture/ADR-008-shot-timer-dsp.md — Sol contract audit
- [x] docs/architecture/ADR-009-hit-factor.md — Sol contract audit
- [x] docs/architecture/ADR-010-sniper-mode.md — Sol contract audit
- [x] docs/architecture/data-layer.md — Sol contract audit
- [x] docs/architecture/design-system.md — Sol contract audit
- [x] docs/architecture/implementation-status.md — Sol contract audit
- [x] docs/architecture/index.md — Sol contract audit
- [x] docs/architecture/mvi-architecture.md — Sol contract audit
- [x] docs/architecture/README.md — Sol contract audit
- [x] docs/architecture/ui-navigation.md — Sol contract audit
- [x] docs/architecture/unit-system.md — Sol contract audit
- [x] docs/reports/audit-remediation.md — Sol contract audit
- [x] docs/features/ballistic-table.md — Sol contract audit
- [x] docs/features/favorites-profiles.md — Sol contract audit
- [x] docs/features/hit-factor.md — Sol contract audit
- [x] docs/features/index.md — Sol contract audit
- [x] docs/features/settings-prefs.md — Sol contract audit
- [x] docs/features/shot-timer.md — Sol contract audit
- [x] docs/features/sniper-mode.md — Sol contract audit
- [x] docs/features/target-analysis.md — Sol contract audit
- [x] docs/index.md — Sol contract audit
- [x] docs/okf-profile.md — Sol contract audit
- [x] docs_dump.txt — coordinator; read
- [x] DOCUMENTATION_EVIDENCE_IMPROVEMENT_PLAN.md — Sol contract audit
- [x] hard_constraints_full.md — Sol contract audit
- [x] llms.txt — coordinator; read
- [x] README.md — Sol contract audit
- [x] refs_dump.txt — coordinator; read
- [x] scripts/agent/common.ps1 — coordinator; source and gate review
- [x] scripts/agent/documentation.psd1 — coordinator; source and gate review
- [x] scripts/agent/dump_ui.ps1 — coordinator; source and gate review
- [x] scripts/agent/generate_audit_dossier.ps1 — coordinator; source and gate review
- [x] scripts/agent/query_db.ps1 — coordinator; source and gate review
- [x] scripts/agent/run_artemis.ps1 — coordinator; source and gate review
- [x] scripts/agent/run_test.ps1 — coordinator; source and gate review
- [x] scripts/agent/setup_hooks.ps1 — coordinator; source and gate review
- [x] scripts/agent/tap_and_capture.ps1 — coordinator; source and gate review
- [x] scripts/agent/test_agent_tools.ps1 — coordinator; source and gate review
- [x] scripts/agent/verify_docs.ps1 — coordinator; source and gate review
- [x] scripts/agent/verify_okf.ps1 — coordinator; source and gate review
- [x] scripts/agent/verify_strings.ps1 — coordinator; source and gate review
- [x] .github/workflows/verify_docs.yml — coordinator; command/history review
- [x] scripts/okf/okf.py — coordinator; validator/index behavior
- [x] scripts/okf/check_source_impact.py — coordinator; source-impact behavior
- [x] scripts/okf/test_okf.py — coordinator; fixture coverage
- [x] scripts/okf/requirements.txt and upstream.json — coordinator; dependency/provenance

Scope includes root documentation, all maintained documents under `docs/`, project skills and role
definitions under `.agents/`, host adapters, and agent helpers. Third-party
checkouts (including tools/artemis and .agents/bmad-method-audit), vendored
implementation content, generated build output and virtual environments are
excluded from behavioral contract coverage. Root extract.py and rename_phase1.ps1
are outside maintained documentation/helper scope.
The OKF vendor pin/license hashes were checked separately and preserved. The new
match contract and this report are repair artifacts beyond the original 60-file
coverage count. Also excluded: .agents/bmad-method-audit and the root one-off
migration utilities extract.py/rename_phase1.ps1, which are not maintained agent helpers.

## Findings ledger

All twelve finding cores were independently confirmed by GPT-6 Astra High. Locations refer to the baseline; F07 setup criticism was rejected and F11/F12 correction scopes were narrowed.

Phase 2 contract audit: GPT-6.1 Sol, High, read-only; all assigned documents/skills read. Direct source windows validated process-local calibration, mixed persistence units, sequential writes, ignored selection results, numeric emission/validation boundaries, crop boolean handling, timer permission-map behavior, optional-ID scoring routes, 22 modules and audio/service mechanisms. Source inspection is not device or numerical verification.

Phase 3: fresh GPT-6 Astra High read-only review completed. The reviewer independently checked all F01-F12 against source and verified 60 original documentation artifacts with no missing checklist entries. No reviewer substitution occurred.

| ID | Severity | Location and evidence | Impact and proposed correction | Disposition |
| :--- | :--- | :--- | :--- | :--- |
| F01 | High | Settings feature contract lines 16, 30-34; unit-system lines 22-33; README line 71; APP-04. UserSettings.kt lines 130-145, 257-263 and UpdateUnitPreferencesUseCase.kt lines 54-61 expose additional preferences. | Four-only and missing weight-unit claims misdirect implementation work. Document eleven physical preferences and distinguish original four cross-store actions from added direct settings actions. Grains/grams controls exist but downstream consumers/conversions remain application work; storage remains grains. | Repaired; verification and parent review below |
| F02 | High | Ballistic feature contract lines 15-17, 28-30; README line 47; APP-06 and ADR-006. BallisticTrajectoryMath.kt lines 114-119, 321-333 use vector-engine G1 lookup and bore-zero solve. | Fixed-drag/no-RK4 claims conceal current hybrid behavior. Document the Float/Euler trajectory loop, G1 drag lookup and Double/RK4 zero solver without asserting universal accuracy. | Repaired; verification and parent review below |
| F03 | High | Sniper feature contract lines 52-59; README line 64; APP-07. SniperBallisticsSolver.kt lines 112, 152, 242; MonteCarloWezSimulator.kt lines 206-215, 321. | Humidity and confidence reporting claims are outdated. Document partial moist-atmosphere support and Wilson95 interval; retain dry-density drag and adaptive-convergence gaps. | Repaired; verification and parent review below |
| F04 | Medium | Implementation-status evidence ledger lines 77-78 assigns route tests to APP-02 (unit synchronization) and camera tests to APP-03 (storage migration). | Misattributes acceptance evidence. Remap to actual unit/persistence tests; preserve separate route/provider device follow-ups and historical outcomes. | Repaired; verification and parent review below |
| F05 | Medium | scripts/agent/common.ps1 lines 274-295 accepts wildcard-only selectors. Reproduced run_test.ps1 -Module :app -Class '*' -Plan, returning --tests '*'. | Bypasses the ban on unfiltered Gradle tests. Reject selectors without a concrete class and add hermetic rejection coverage. | Repaired; verification and parent review below |
| F06 | Medium | .github/workflows/verify_docs.yml checkout has default depth; source-impact compares PR base. scripts/okf/check_source_impact.py lines 29-38 returns empty on Git failure. Missing-base CLI reproduction reports no impacts and exits 0. | Missing history masquerades as successful impact inspection. Supply checkout history and return an explicit error for failed comparison, retaining nonblocking CI policy. | Repaired; verification and parent review below |
| F07 | Low | localization-specialist.md line 18 says 45 baseline files without date; current verification discovers 65. | Discover resource counts dynamically. The setup criticism is rejected: existing workflow already requires manual preparation and no automatic installs. | Repaired; verification and parent review below |
| F08 | Low | README assembly command invokes ./gradlew from Bash; git ls-files -s shows mode 100644. common.ps1 explicitly launches sh on Unix for that reason. | Fresh Unix checkout may fail with permission denied. Document sh ./gradlew for assembly. | Repaired; verification and parent review below |
| F09 | Medium | README line 64 lists transonic 0.9 <= Mach < 1.2; solver lines 317-321 classifies 0.8 <= Mach <= 1.2. | Incorrect threshold documentation. Align with current classification while separating code observation from numerical validation. | Repaired; verification and parent review below |
| F10 | Medium | Sniper feature contract lines 38-39 claims station-pressure inversion from DA and temperature; DensityAltitudeDialog.kt lines 54-55 and SniperViewModel.kt lines 597-603 calculate pressure from DA alone. | Overstates temperature compensation. Describe the actual formula and separately retain the physical modeling follow-up. | Repaired; verification and parent review below |
| F11 | Medium | Sniper contract lines 35-37 conflates five provenance enum labels with delivered input paths. SniperViewModel.kt lines 168-172 requires BLE range, while AndroidBlePeripheralDataSource requests only pressure, parses pressure/temperature/humidity/wind-speed, and has no range parser; online weather uses fixed coordinates at lines 740-741. | Overstates operational environmental sources. Describe implemented sensor/weather paths and BLE limitations; record separate end-to-end follow-ups. | Repaired; verification and parent review below |
| F12 | Medium | MatchManagementScreen/ViewModel, SectorEntities, SectorDao and Room migrations implement sector/stage creation, listing/deletion, default DOPE card, import/export and persistence; navigation lines 371-379 ignores stageEntries on HUD handoff. Existing contracts omit this area. | Missing shipped coverage and incomplete handoff. Add bounded sector/stage documentation and record the application handoff defect without application edits. | Repaired; verification and parent review below |

The vendored OKF parser and license hashes match scripts/okf/upstream.json.
The pinned [OKF specification](https://github.com/GoogleCloudPlatform/open-knowledge-format/blob/ad30107c31c06aec8a7d5636e0d1058118604e6f/SPEC.md)
supports the profile's distinction between core conformance and optional metadata.
The [checkout documentation](https://github.com/actions/checkout#checkout-v4)
confirms that its default fetch depth is one commit and that fetch-depth 0 provides history.

## Verification

Baseline (original documents, report temporarily isolated):

- verify_docs.ps1: PASS (0); 60 documents, 307 references, 18 referenced test files, 27 OKF concepts.
- test_agent_tools.ps1: PASS (0); 57 hermetic assertions.
- verify_strings.ps1: PASS (0); 65 resource files, 742 keys.

Initial run with the new report: FAIL (1), stale root index introduced by adding the report. Root/features indexes were regenerated with the prepared interpreter during repairs. Final gate results are recorded below when available.

## Completion

COMPLETED: Scoped audit, independent review, repairs, final diff inspection and report verification are complete. Application gaps remain independently open.

## Source evidence lookup

Locations in the findings table refer to the pre-repair baseline. Full source paths
are linked from the repaired concepts and central register. Key lookup entries:

- [Unit model](../../core/model/src/main/java/com/eli/ballisticspec/core/model/UserSettings.kt), [unit gateway](../../core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/UpdateUnitPreferencesUseCase.kt), [settings actions](../../feature/settings/impl/src/main/java/com/eli/ballisticspec/ui/settings/SettingsViewModel.kt).
- [Trajectory table](../../core/domain/src/main/java/com/eli/ballisticspec/domain/util/BallisticTrajectoryMath.kt), [vector engine](../../core/domain/src/main/java/com/eli/ballisticspec/domain/util/VectorBallisticsEngine.kt), [sniper solver](../../core/domain/src/main/java/com/eli/ballisticspec/domain/util/SniperBallisticsSolver.kt), [WEZ simulator](../../core/domain/src/main/java/com/eli/ballisticspec/domain/util/MonteCarloWezSimulator.kt).
- [Sniper state/actions](../../feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/SniperViewModel.kt), [DA dialog](../../feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/DensityAltitudeDialog.kt), [BLE adapter](../../core/data/src/main/java/com/eli/ballisticspec/data/ble/AndroidBlePeripheralDataSource.kt), [weather adapter](../../core/data/src/main/java/com/eli/ballisticspec/data/weather/OpenMeteoWeatherDataSource.kt), [phone sensors](../../core/data/src/main/java/com/eli/ballisticspec/data/sensor/AndroidDeviceSensorDataSource.kt).
- [Match Management contract](../features/match-management.md) links its screen, ViewModel, repository, DAO/entities, exchange manager and app navigation.
- [Test runner selector](../../scripts/agent/common.ps1), [helper regressions](../../scripts/agent/test_agent_tools.ps1), [source-impact comparison](../../scripts/okf/check_source_impact.py), [Python regressions](../../scripts/okf/test_okf.py), [CI checkout](../../.github/workflows/verify_docs.yml).

## Repair scope and remaining work

All F01-F12 received scoped documentation or documentation-tooling repairs; none
implements an application requirement. ADR annotations preserve accepted historical
decisions. The old evidence-improvement plan is labeled a superseded historical
handoff; historical pass dates/revisions are retained rather than refreshed.

APP-01 through APP-11 remain qualified in the single requirements register.
APP-04 now distinguishes implemented preferences from unconnected downstream
consumers. APP-06 retains main-loop/G7/failure/benchmark work; APP-07 retains live
moist-density integration and adaptive/interval calibration evidence. APP-12 through
APP-15 capture stage payload, physical DA inversion, BLE integration and weather
location/acquisition gaps. Current application JVM/instrumentation tests, devices,
numerical benchmarks, exhaustive remote URL validation, hosted CI and ARTEMIS
are NOT_RUN. The coordinator did consult the pinned OKF specification and official
checkout documentation linked above; those targeted fetches are not a remote-link
validation sweep.

One protected-path write failed because the runtime filesystem profile marks
.agents read-only. The concrete two-skill/role edit was then approved and succeeded.
This prerequisite was not a failed repair hypothesis. No dependencies were installed,
no commit was created, vendored files were preserved, and no application file was
edited. The user's TurretZeroedBanner.kt import removals remain intact.

The coordinator model/speed cannot be changed through task tools. Repair/audit
work used the requested GPT-6.1 Sol High agent; the independent review used the
requested GPT-6 Astra High agent. The parent inspected the final scoped diff; Phase 6 verification is recorded below.

## Files changed in this assignment

Created:

- `docs/reports/documentation-audit-2026-10-01.md` (parent baseline/audit report, completed by repair writer)
- `docs/features/match-management.md`

Modified:

- `.agents/skills/settings-prefs/SKILL.md`
- `.agents/skills/sniper-mode/SKILL.md`
- `.agents/subagents/localization-specialist.md`
- `.github/workflows/verify_docs.yml`
- `DOCUMENTATION_EVIDENCE_IMPROVEMENT_PLAN.md`
- `README.md`
- `llms.txt`
- `docs/agent-workflows.md`
- `docs/architecture/ADR-004-unit-system-ssot.md`
- `docs/architecture/ADR-006-ballistics-engine.md`
- `docs/architecture/ADR-010-sniper-mode.md`
- `docs/architecture/data-layer.md`
- `docs/architecture/implementation-status.md`
- `docs/architecture/ui-navigation.md`
- `docs/architecture/unit-system.md`
- `docs/features/ballistic-table.md`
- `docs/features/index.md` (generated)
- `docs/features/settings-prefs.md`
- `docs/features/sniper-mode.md`
- `docs/index.md` (generated)
- `scripts/agent/common.ps1`
- `scripts/agent/test_agent_tools.ps1`
- `scripts/okf/check_source_impact.py`
- `scripts/okf/test_okf.py`

Deleted: none. The user-owned `TurretZeroedBanner.kt` diff is excluded from this
assignment's changed-file list and remains the original two import removals.

## Phase 4 verification results

Run on Windows/PowerShell, 2026-10-01, source baseline
`9168d40418ae7f7da5893455d6d7eb831a9a84c1` plus the documentation/tooling diff.
Prepared Python: 3.14.7; PyYAML: 6.0.3. No setup/install command was run.

| Command | Actual outcome and scope |
| :--- | :--- |
| `& ./.venv-docs/Scripts/python.exe -B scripts/okf/okf.py indexes --bundle docs` | PASS (0); root/features indexes regenerated and inspected. |
| `& ./scripts/agent/verify_docs.ps1` | PASS (0); 62 documents, 365 references, 18 referenced test files, 29 OKF concepts. Static references/structure/index freshness; no application tests. |
| `& ./scripts/agent/test_agent_tools.ps1` | PASS (0); 69 hermetic assertions, fake devices and isolated Git repositories, no commits or Gradle execution. |
| `& ./scripts/agent/verify_strings.ps1` | PASS (0); 65 files, 742 keys and signatures/aliases. No resources changed or translation-quality certification. |
| Prepared Python `-B -m unittest test_okf.OKFTests test_okf.SourceImpactFailureTests`, cwd `scripts/okf` | PASS (0); 17 tests. First relative-interpreter invocation failed (1) because cwd was scripts/okf; absolute interpreter rerun passed. |
| Prepared Python `-B` with skill-creator `scripts/quick_validate.py` for each changed skill | PASS (0); settings-prefs and sniper-mode structurally valid. Discriminating triggers inspected separately. |
| `git diff --check` | PASS (0). |
| Full Python `SourceImpactTests` | NOT_RUN; existing fixtures create isolated commits, excluded by the no-commit instruction. New failure regressions and OKFTests were run instead. |
| Application JVM/instrumentation, device, numerical, hosted CI, ARTEMIS | NOT_RUN; outside this documentation repair. Historical outcomes remain separately dated. |

Repair hypotheses were implemented once and passed their selected regressions.
The protected-path write denial was a prerequisite failure resolved by approved
escalation; the Python invocation path was corrected once. No hypothesis reached
the three-failure stopping threshold. After changed-file/report formatting updates, verify_docs.ps1 was rerun and
passed with the counts above. Final parent Phase 6 diff inspection passed; no static result certifies runtime or mathematical
behavior.

## Phase 6 delivery review

The parent reviewed the final diff and both created documents. The application
path inventory contains only the original TurretZeroedBanner.kt change, with zero
added lines and the same two removed imports; application Kotlin/XML/Gradle/schema
files received no task-owned edits. No scoped documentation finding remains
unresolved. F07's rejected setup criticism is retained in the ledger rather than
silently treated as a confirmed error. Application implementation and acceptance
work remains in APP-01 through APP-15.

Final report gate: `& ./scripts/agent/verify_docs.ps1` -> PASS (0); 62 documents, 365 references, 29 concepts.
Final whitespace gate: `git diff --check` -> PASS (0).

Reproducible local Python commands (existing environment, no installation):

```powershell
# Run from scripts/okf; the interpreter is the existing repository environment.
& C:/Users/ikwos/AndroidStudioProjects/BallisticSpec/.venv-docs/Scripts/python.exe -B -m unittest test_okf.OKFTests test_okf.SourceImpactFailureTests
# Run from the repository root, once for each changed skill.
& ./.venv-docs/Scripts/python.exe -B C:/Users/ikwos/.codex/skills/.system/skill-creator/scripts/quick_validate.py .agents/skills/settings-prefs
& ./.venv-docs/Scripts/python.exe -B C:/Users/ikwos/.codex/skills/.system/skill-creator/scripts/quick_validate.py .agents/skills/sniper-mode
```

### [AGENT_HANDSHAKE_RESPONSE]

```text
Agent: documentation coordinator with Sol auditor/repair writer and fresh Astra reviewer
Status: COMPLETED
Attempts: 1 repair pass; 1 prerequisite escalation and 1 interpreter-path correction
Files Touched: 26 task-owned paths listed above; user-owned application edit preserved
Verification: verify_docs.ps1, test_agent_tools.ps1, verify_strings.ps1, changed-skill validation, selected Python tests and git diff --check -> PASS (0); application/device/benchmarks/hosted CI -> NOT_RUN
Summary: F01-F12 repaired and reviewed; final report verification passed; APP-01 through APP-15 remain separately scoped.
```
