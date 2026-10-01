# Documentation evidence and drift-control plan

## Historical handoff status

This plan records the earlier evidence-improvement assignment and its starting
inventory. The [2026-10-01 audit](docs/documentation-audit-2026-10-01.md) supersedes
its current-behavior inventory and execution status. Historical APP examples and
proposed work below must be reconciled with the current requirements register.

## Purpose and starting point

This is an execution handoff for improving the trustworthiness of BallisticSpec's
documentation after its OKF migration. It is a plan, not a record that the work or
the tests below have been completed.

- Starting point when written: clean local `master` at `6df38e4`; no Git remote is
  configured. Recheck `git status` and the current revision before doing any work.
- The OKF bundle is `docs/`. Its pinned v0.2 interpretation and local policy are
  in [the OKF profile](docs/okf-profile.md). Check the [current canonical OKF
  specification](https://github.com/GoogleCloudPlatform/open-knowledge-format/blob/main/SPEC.md)
  before changing OKF semantics. Treat a specification change as a separate
  migration decision.
- The [requirements register](docs/architecture/implementation-status.md) records
  APP-01 through APP-11 as open application work. Improving their documentation
  does not implement them.
- Code and configuration are authoritative for implemented behavior; the OKF
  bundle explains curated knowledge and relationships. A test file's existence
  is not a test result. Do not fabricate device, numerical, CI, or verification
  evidence.

### Scope and operating constraints

The documentation assignment may edit Markdown, OKF metadata, and narrowly
scoped documentation tooling. Keep production Kotlin, Gradle, manifests, XML,
schemas, and application resources read-only. New Kotlin tests and application
fixes belong to separately authorized test-engineering/implementation tasks.
Follow [AGENTS.md](AGENTS.md) and [agent workflows](docs/agent-workflows.md): one
writer, targeted tests, no automatic ARTEMIS, no unfiltered Gradle test suite,
and no commit without explicit user approval. Preserve any intervening user work.

## Phase 0 — Baseline and claim inventory (small; read-only)

1. Record branch, revision, dirty files, and the latest source/configuration
   revision relevant to the reviewed claims. Do not assume the historical
   `7290a9d` review note is the current source revision.
2. Read `README.md`, `docs/architecture/implementation-status.md`, relevant
   feature contracts and ADRs, `.agents/skills/*/SKILL.md`, plus the cited code.
3. Build a private working list of each claim classified as code-observed,
   test-observed, device-observed, externally benchmarked, or unverified.
4. Run the existing documentation gates once and record their actual baseline
   results. A baseline failure is a finding, not permission to hide it.

**Exit:** a reviewable claim list and baseline result; no file modifications.

## Phase 1 — Correct claims and provenance (priority 1; medium)

| File operation | Exact target | Required work |
| --- | --- | --- |
| Modify | `README.md` | Verify the claims near lines 14, 36, 44, and 56 against code. Remove or qualify unsupported “sub-pixel,” automatic-rectification, “exact turret,” and continuous screen-off/pocket/belt language. Keep the existing limitations on table accuracy and timer measurement. |
| Modify | `docs/architecture/implementation-status.md` | Give APP-01–APP-11 direct implementation/configuration provenance in frontmatter, instead of relying on its current sole `AGENTS.md` source. Keep human-readable direct code links in the body. Recheck that each row separates shipped behavior, known gap, and proposed work. |
| Inspect; modify only on contradiction | `docs/features/*.md`, `docs/architecture/ADR-*.md`, `.agents/skills/*/SKILL.md` | Search for repetitions of corrected README claims. Preserve already accurate qualifications; edit only actual contradictions. |

Suggested wording direction, subject to code review:

- Describe calibrated canvas coordinates without a measured pixel-precision claim.
- Distinguish ML Kit scanning from the separate manual quadrilateral crop path
  and its missing degenerate-quad guards (APP-08).
- Describe calculated/rounded turret-click recommendations without an accuracy
  guarantee.
- Describe the service and wake-lock mechanisms, while saying that screen-off
  behavior depends on Android/device/permissions until device evidence exists.

Do not add `verified`, `generated`, or freshness timestamps solely because text
was edited. Add them only with the evidence required by the OKF profile.

**Exit:** no disagreement among README, feature contracts, ADRs, skills, and
current code; every changed claim has a traceable basis.

## Phase 2 — Evidence ledger for every APP row (priority 1; medium)

Modify **only** `docs/architecture/implementation-status.md` for the ledger.
Do not create a second requirements register. Add a concise table for all 11 APP
IDs with these columns:

1. APP ID and current source revision.
2. Existing test class or other evidence, with a link where useful.
3. Last actual outcome: `PASS`, `FAIL`, `NOT RUN`, or `NO TEST FOUND`; for a run,
   include date, revision, and environment.
4. Missing acceptance case and whether it requires a device, external reference,
   or application implementation.

Confirmed starting inventory (these tests were *found*, not run for this plan):

| Area | Existing tests | Missing acceptance evidence |
| --- | --- | --- |
| APP-01 | `DefaultActiveSessionRepositoryTest`, `TargetDomainStateHolderTest`, `TargetAnalysisViewModelTest`, `SaveTargetSessionUseCaseTest` | Process death, retained/recreated ViewModel, save/navigation/reset as one workflow. |
| APP-06 | `BallisticTrajectoryMathTest`, `CalculateBallisticTrajectoryUseCaseTest`, `ResolveBallisticTrajectoryParamsUseCaseTest` | Pinned external reference cases, inputs/units/tolerances, impossible-zero and supported-range boundaries. |
| APP-07 | `SniperBallisticsSolverTest`, `MonteCarloWezSimulatorTest` | Reference-backed accuracy, humidity differential, adaptive convergence/confidence behavior. |
| APP-08 | `TargetScannerManagerTest`, `PerspectiveWarpUtilTest`, `CropTargetDocumentUseCaseTest` | Tiny, collinear, crossing, reordered, and singular quads at crop execution; failure UI. |
| APP-10 | `ShotTimerViewModelTest`, `ShotDetectorTest`, `ShotTimerConfigManagerTest` | Permission combinations, permanent denial, Settings return, service/device lifecycle. |
| APP-11 | `HitFactorScoreTest`, `HitFactorViewModelTest`, timer/history ViewModel tests, `MainActivityViewModelTest` | Saved/unsaved handoff, missing/deleted ID, near-zero time boundary. |

For APP-02–APP-05 and APP-09, inspect the test tree and record exact classes or
`NO TEST FOUND`; do not guess coverage from names. `MainActivityViewModelTest`
checks resolver behavior, not Android intent delivery. The existing FileProvider
helper test mocks URI creation, not a real camera app or URI grant.

**Exit:** all 11 rows distinguish test existence from executed evidence, and
each missing behavior has an explicit acceptance case.

## Phase 3 — Run targeted checks and specify separate test work (priority 1)

Run documentation/tooling gates from the repository root:

```powershell
& ./scripts/agent/verify_docs.ps1
& ./scripts/agent/test_agent_tools.ps1
& ./scripts/agent/verify_okf.ps1
python -B -m unittest discover -s scripts/okf -p 'test_*.py'
```

The prepared Python environment and PyYAML requirements are documented in the
OKF profile. Do not silently install dependencies. Use the targeted Gradle runner
for relevant JVM classes; preview task selection with `-Plan` if needed:

```powershell
& ./scripts/agent/run_test.ps1 -Class com.eli.ballisticspec.domain.util.BallisticTrajectoryMathTest -q
& ./scripts/agent/run_test.ps1 -Class com.eli.ballisticspec.domain.util.SniperBallisticsSolverTest -q
& ./scripts/agent/run_test.ps1 -Class com.eli.ballisticspec.data.scanner.PerspectiveWarpUtilTest -q
& ./scripts/agent/run_test.ps1 -Class com.eli.ballisticspec.MainActivityViewModelTest -q
```

Record actual results; these commands are examples, not a claim that the tests
passed. Add other targeted classes only where they answer a listed acceptance
case. Do not run unfiltered `gradlew test`.

Prepare separately scoped test-engineering tasks for:

- Android Activity delivery of all seven documented deep links, including
  manifest matching and cold/warm launch behavior.
- A real FileProvider URI, grants, external-camera return, and PhotoPicker return.
- Timer microphone/notification permission combinations, permanent denial,
  Settings return, recording lifecycle, and screen-off behavior on a dedicated
  device or emulator.
- APP-01 process recreation and APP-08 invalid crop/failure UI.
- APP-06/07 numerical benchmarks built from traceable external reference data,
  with pinned inputs, units, tolerances selected before comparison, and seed
  handling where applicable.

Use a dedicated test device or emulator. Do not clear a user's app data. If a
device or reliable benchmark reference is unavailable, record `NOT RUN` and keep
the corresponding documentation claim qualified. The documentation phase must
not add Kotlin tests or production fixes to force a pass.

**Exit:** run results have revision/environment details, and all unverified
device/numerical cases are explicit follow-up tasks.

## Phase 4 — Source-change review warning (priority 2; medium)

After Phase 1 provenance is stable, add the smallest useful **nonblocking**
source-impact report:

| File operation | Exact target | Purpose |
| --- | --- | --- |
| Add | `scripts/okf/check_source_impact.py` | Resolve each local `sources[].resource` relative to its concept; compare it with changed Git paths; report concepts whose sources changed without a concept edit. Do not rewrite docs or mark them verified. |
| Modify | `scripts/okf/test_okf.py` | Cover unchanged/changed sources, rename/deletion, external URLs, and paths outside `docs/`. |
| Modify | `.github/workflows/verify_docs.yml` | On pull requests with an available base revision, run the report as a warning. Keep OKF structural checks blocking. |
| Modify | `docs/agent-workflows.md` | Explain the warning's scope: a source edit prompts review but does not prove a concept false. |

The checker should accept an explicit base revision and should not require
network access itself. If robust changed-file comparison needs substantial CI
machinery, stop this phase and document a manual review procedure instead.
Report the deviation rather than adding heavy infrastructure.

**Exit:** deterministic fixture tests pass, the warning identifies impacted
concepts without false verification claims, and existing CI checks still pass.

## Final acceptance checklist

- [ ] Each README/device/performance claim is code-supported, test-supported,
  or explicitly qualified.
- [ ] APP-01–APP-11 each have current direct provenance and truthful evidence
  status; a test's existence is never a recorded pass.
- [ ] No static gate is represented as device, numerical, remote-link, or hosted-CI
  verification.
- [ ] OKF checks and index freshness pass; the bundle retains current normative
  compliance and the repository profile's stricter rules.
- [ ] Documentation/helper tests and `git diff --check` pass, or every failure is
  reported with its cause and scope.
- [ ] No production Kotlin, Gradle, manifest, XML, schema, or resource file changed
  under this documentation assignment.
- [ ] Final report lists every file created/modified/deleted; actual commands and
  results; unresolved environment limitations; and deviations from this plan.
- [ ] No commit is made without explicit user approval.

## Standalone execution prompt

```text
Work in C:\Users\ikwos\AndroidStudioProjects\BallisticSpec. Execute
DOCUMENTATION_EVIDENCE_IMPROVEMENT_PLAN.md as a documentation and
documentation-tooling task. Inspect branch/revision/status first and preserve
intervening work. Read AGENTS.md, llms.txt, docs/okf-profile.md,
docs/agent-workflows.md, docs/architecture/implementation-status.md, and the
current canonical GoogleCloudPlatform/open-knowledge-format SPEC.md.

Complete Phases 0–3 in order. Correct unsupported claims, add direct provenance
and a truthful APP-01–APP-11 evidence ledger, run the listed static gates and
relevant targeted JVM tests, and report device/numerical gaps. Then attempt the
small nonblocking source-change warning in Phase 4 within its stated complexity
limit. Do not change production Kotlin, Gradle, manifests, XML, schemas, or
resources. Do not add Kotlin tests as part of this documentation task. Do not
invoke ARTEMIS, clear user data, run unfiltered Gradle tests, install dependencies
silently, or commit without explicit user approval.

Return a table of files created/modified/deleted, claim corrections, APP-by-APP
evidence status, exact commands and outcomes, unverified device/numerical/CI
cases, any plan deviation, and separate test-engineering follow-ups. Never
invent a pass or a verification timestamp.
```
