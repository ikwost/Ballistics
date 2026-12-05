---
type: Playbook
title: 'Agent workflows and documentation ownership'
description: Explains agent workflows and documentation ownership.
tags: [documentation]
sources:
  - id: repository-policy
    resource: ../AGENTS.md
  - id: change-selection
    resource: ../scripts/okf/check_change_selection.py
  - id: ci-review-report
    resource: ../.github/workflows/verify_docs.yml
status: stable
---

# Agent workflows and documentation ownership

## Authority and current behavior

- **Hierarchy:** User instructions and runtime permissions govern all tasks. [AGENTS.md](../AGENTS.md) defines project operations.[^repository-policy] [llms.txt](../llms.txt) indexes modules.
- **Contracts vs. Entry Points:** The [OKF bundle](index.md) holds curated feature/architecture contracts describing shipped behavior; its [project profile](okf-profile.md) separates portable OKF conformance from local publishing rules. Skills in `.agents/skills/` are operational triggers linking to `docs/`. ADRs record historical decisions, not shipped guarantees; read [implementation status](architecture/implementation-status.md) before changing contracts with open gaps. Retired root snapshots are pointers only.

## Portable roles and dependencies

- **Role Semantics:** The 7 files in `.agents/subagents/` are portable instructions, not executable registrations (metadata never grants tools, sandboxes, models, or agent registrations). The parent passes the role text, bounded assignment, permissions, and workspace to the host's delegation tool (e.g., `collaboration.spawn_agent` / `collaboration.followup_task` in Codex; never call invented registration APIs). Inherit the host model unless requested otherwise (ARTEMIS `flash`/`pro` profiles are unrelated to host models).
- **Fallback & Supplements:** If delegation is unavailable, adopt the role locally within its scope and report the limitation. Do not retry account usage failures repeatedly; preserve the diff and repair ledger. Global Android skills (e.g., `~/.gemini/config/skills/`) are optional host-catalog supplements, not prerequisites; when absent, use `android docs search`/`fetch` and official Android docs without claiming a missing supplement was read.

| Host | Supported repository workflow | Optional native configuration |
| :--- | :--- | :--- |
| Antigravity | Read AGENTS + GEMINI and delegate via `invoke_subagent` (or pass role instructions explicitly) | `.agents/agents/` native Markdown definitions (e.g., read-only `doc-drift-auditor`) |
| Codex | Read AGENTS and pass the selected role to the available delegation tool | `.codex/agents/` TOML; see [Codex subagents](https://developers.openai.com/codex/subagents) |
| Claude Code | Read CLAUDE and pass the selected role to its available agent tool | `.claude/agents/` Markdown with frontmatter; see [Claude subagents](https://code.claude.com/docs/en/subagents) |
| Copilot | Read the Copilot adapter and adopt the role or delegate if supported | `.github/agents/` agent files; see [Copilot agents](https://docs.github.com/en/copilot/how-tos/copilot-cli/customize-copilot/create-custom-agents-for-cli) |

## Ownership, handoffs, and recovery

- **Concurrency:** Run **one writer at a time** (including parent); read-only reviewers may run in parallel. Record initial status/diffs on potentially dirty workspaces. Children never spawn unscheduled writers.
- **Role Boundaries:**
  - `doc-drift-auditor` -> `doc-maintainer`: The read-only native auditor (`doc-drift-audit` skill) compares Stage A prefilter candidates and Tier-1 patch slices against active OKF contracts and paired skills, returning `NO_UPDATE_NEEDED`, `CONTRACT_VIOLATION` (stop), `AMBIGUOUS_INTENT` (ask user), or `LEGITIMATE_DRIFT` (parent hands minimal patch guidance to `doc-maintainer`).
  - `doc-maintainer`: Owns root docs, `docs/`, `.agents/skills/`, `.agents/subagents/`, adapters, and `scripts/agent/`. Keep application Kotlin, XML, Gradle files, and schemas read-only during doc tasks.
  - `android-ui-designer` -> `localization-specialist`: UI designer hands new string keys/args to the parent, which schedules `localization-specialist` to update centralized strings before resuming UI integration.
  - `test-engineer`: Owns tests; production code edits require an explicit implementation assignment (never implied by a doc repair).
- **Failure & Mode Discipline:** Stop a repair hypothesis after 3 failed attempts and report remaining diffs/diagnostics. Preserve user edits; NEVER restore whole files or reset the worktree automatically. Audit mode is read-only and reports actual gate failures; repair mode edits only authorized scope and never hides baseline/environment failures. Never run ARTEMIS without explicit user agreement. Deliver code and documentation task changes on a dedicated branch off `origin/master` and commit task-owned paths locally once local checks pass; update/validate `.github/change-selection.json`, `git push -u origin <branch>`, and open a Pull Request against `master` **only when explicitly requested by the user** (never commit or force-push directly to `master`).

## Commands and prerequisites

Run from repo root: in PowerShell 5.1/7 use `& ./scripts/agent/<script>.ps1` (no nested PowerShell); in Bash use `pwsh -NoProfile -File ./scripts/agent/<script>.ps1`; in non-PowerShell Windows shells use `powershell.exe -NoProfile -ExecutionPolicy Bypass -File <script>`.

- **Docs & OKF:** `& ./scripts/agent/verify_docs.ps1`; `& ./scripts/agent/verify_okf.ps1` (pass `-Python` for Python 3.13+ when `.venv-docs` is absent; helpers never install dependencies—install `scripts/okf/requirements.txt` manually). Check index freshness via `python -B scripts/okf/okf.py indexes --bundle docs --check` (omit `--check` to generate and review).
- **Local Verification & Hooks:** `& ./scripts/agent/setup_hooks.ps1` installs path-aware two-tier Git hooks: `pre-commit` runs `& ./scripts/agent/verify_local.ps1 -Mode fast`, and `pre-push` blocks `master`, verifies `origin/master` freshness, runs `& ./scripts/agent/verify_local.ps1 -Mode prepush -ForPush`, and replays stdin to `git-lfs` (if `git lfs update --force` overwrites `pre-push`, re-run `setup_hooks.ps1`). `& ./scripts/agent/verify_local.ps1 -Mode prepush -Plan` shows planned checks and Gradle tasks.
- **Tooling, iOS Static & Module Boundaries:** `& ./scripts/agent/test_agent_tools.ps1` runs without Gradle (including `test_verify_ios_static.py`). On Windows, run `python -B scripts/agent/verify_ios_static.py` for Swift packaging/lexer/bridge/`DependencyClients`/localization/`format()`/deep-link/Kotlin-enum switch parity (plus `--outline` / `--section`). `& ./scripts/agent/verify_module_boundaries.ps1 -SourceOnly` checks source imports; omit `-SourceOnly` to resolve conventional and KMP Android consumer graphs (on macOS, `-RequireAppleGraphs` additionally requires both declared iOS target graphs).
- **Previews:** `& ./scripts/agent/verify_preview_coverage.ps1` (advisory name-matching heuristic; exit 0 is not visual coverage) and `& ./scripts/agent/render_all_previews.ps1` (writes HTML gallery under `build/previews`; supports `-TargetModule :feature:sniper:impl` and `-SkipRender`). Both require Android CLI + debug build refs (e.g., `.?:feature:sniper:impl@debug`), fail on CLI discovery errors, and require visual PNG inspection plus separate runtime checks.
- **Tests (`run_test.ps1`):**
  - Unit: `& ./scripts/agent/run_test.ps1 -Class <ClassName>`. Conventional modules use `testDebugUnitTest`. Declared KMP modules with Android host tests use `testAndroidHostTest` for common and host suites.
  - Instrumentation requires an authorized device and SDK. Use `-Kind instrumentation -Module :app:androidApp` with a fully qualified class and optional `#method`. Pass `-Device` or set `ANDROID_SERIAL` when more than one device is attached.
  - On macOS, use `-Kind apple -Device <SimulatorUDID>` with a common or iOS simulator test in a declared KMP module.
  - Select a named capitalized test class. Use the package and module to disambiguate, and use `.method` or `.*` for a method filter. `-Plan` and `-Classes ... -Plan` show routing without running Gradle. See [invocation-only harnesses](okf-profile.md#invocation-only-harnesses) for conditional compiler/test flags.
  - Executing the runner requires fresh matching JUnit XML and at least one executed case. Gradle output stays visible when older calls pass `-q`. Use `-EvidenceDirectory` to collect the command, log, and reports under a chosen workspace path. `-ExpectedCase` checks specific fully qualified test methods.
  - Android CI and nightly Gradle batches require fresh JUnit XML with executed cases for each expected test task. Nightly discovers test-bearing modules from their Android host source sets. Both workflows upload reports after success or failure.
- **Localization:** `& ./scripts/agent/verify_strings.ps1` (verifies argument types) plus `AllLanguagesStringParityTest` (verifies counts/keys) when app strings change.
- **UI, Tap & DB (`adb` on `PATH`; pass `-Device` or `ANDROID_SERIAL` when multiple devices exist—helpers never auto-pick an emulator, install SDKs, clear data, or launch ARTEMIS):**
  - `dump_ui.ps1 -Filter 'visible text' -Device <serial>`: Regex over rendered text, `contentDescription`, and exposed resource ID (resource keys are not automatic selectors). Use `-Format Json` for bounds/state and `-Engine Adb` when Android CLI omits enabled state (`unknown` is not `enabled`).
  - `tap_and_capture.ps1`: Requires 1 matched enabled element (missing state triggers ADB check) or explicit inspected coordinates; preserves existing output files and resolves relative paths from caller's cwd.
  - `query_db.ps1`: Reads a consistent on-device `sqlite3` backup or approved `-Snapshot` (copying a live main DB file is unsupported).
- **ARTEMIS (on-demand only):** Uses `tools/artemis/.venv` directly and fails with setup instructions if missing (never runs `uv`, installs packages, or downloads Python).

### Bounded Context, CLI & Evidence Hygiene

- **Canonical CLI, Polling, Reads & Gates:** Windows CLI/output scoping, zero-polling async discipline, ranged ledger/spilled-output reads, non-redundant gate invocations, and `build/agent-evidence/` capture paths are specified in [AGENTS.md §5](../AGENTS.md#5-operations-and-delegation).
- **Exploration & Swarm Thresholds:** Delegate `>15`-file or multi-stage discovery to a read-only `research` subagent (keeping coordinator context `<120K` tokens); keep scratch plans `<15KB`; reserve `swarm_monitor` for `>=4`-worker or long migration swarms (skip for `<=3`-worker short tasks).

## Verification and reporting

- **`verify_docs.ps1` Scope:** Validates local references, UTF-8/BOM hygiene, fence pairing, skill/role/module registries, `R.string.*` / `resource_ref:` keys, quoted `-Class` test files in `docs/architecture/ADR-*`, OKF project conformance, deterministic index freshness, and `AGENTS.md` app/activity/FileProvider/deep-link registry parity against Gradle, manifest, XML, and source resolvers ( across root docs, `docs/`, `.agents/`, and adapters, excluding build outputs and third-party checkouts). Does NOT execute tests, check remote URLs, enforce Kotlin architecture, exercise OS intent delivery, or certify numerical accuracy.
- **PR impact disposition:** `scripts/okf/check_change_selection.py` checks the full base-to-candidate path set against `.github/change-selection.json` and collects declared source relationships from both revisions. A changed source can require `contract-review` even when the candidate removes its citation. A material change to a concept's citation or claim attribution can also require `contract-review` on that concept.[^change-selection] Missing bases and incomplete citation indexes return `2` (unknown scope). Unclassified paths, incomplete selections, or a moved comparison base fail. The selection report records path coverage and check selection. The author updates affected claims or explains why they still hold. Independent review, check execution, and owner exceptions require separate evidence. The older source-impact reporter remains advisory when called alone.

## Proportionate change verification

This is the canonical review, pre-commit, merge and release policy. Skills and roles link here. A typo or other small reversible edit reuses its existing contract and needs no new specification or redundant test. For substantial behavior/tooling changes, record criterion links, affected consumers, selected checks and their local/merge/release deadlines before execution; review that selection against acceptance. Use the small [change record template](../.github/change-record-template.md) when useful, not a second contract or a ledger per commit.

| Change | Local checks before normal commit | Review and additional deadline |
| :--- | :--- | :--- |
| Docs, skills, roles | `verify_docs.ps1` (already includes OKF/index checks) | Review accuracy and changed claims; HTML views remain optional. |
| Agent/OKF tooling | Docs gate, helper suite where affected, focused meaningful regressions | Native failure/report behavior, supported hosts, inputs and error paths. |
| Strings | `verify_strings.ps1` and named parity test with dynamically discovered locales | Relevant layout scenarios; linguistic quality is a separate claim. |
| Business logic or shared values | Named domain/ViewModel tests plus affected consumers | Failure/compatibility/value and unit round trips; inspect selection. |
| Numerical algorithms/canonical conversions | Relevant reference and boundary fixtures with declared units and preselected tolerances | Independent domain review for high-risk changes; display-only formatting does not imply solver scope. |
| Persistence/schema | Affected real baseline migration and record recovery tests | Required recovery/device scenarios; mocked DDL alone is insufficient. |
| Module dependencies, DI, boundaries | Applicable source-boundary and DI checks | Resolved graph checks before merge for dependency changes; avoid repeating the source-only check if already included. |
| Compose/platform behavior | Relevant named UI tests; discovered, rendered and inspected previews when visual behavior changes | Representative OS/IME/permission/service/navigation scenarios assigned a merge or release deadline before execution and reviewed against acceptance. |

Review challenges acceptance coverage, test selection, meaningful assertions, changed/deleted tests and fixtures, compatibility, numerical tolerances and contract weakening. Tests that only mirror implementation do not establish intended behavior. Separate domain review is required for high-risk changes. Review and execution are distinct evidence.

### Candidate and readiness rules

- WIP/checkpoint commits may preserve incomplete work. **Local checks complete** means the selected local checks passed for the stated inputs. **Merge-ready** additionally requires independent review and all merge requirements. **Release-ready** requires closure of outstanding release checks or authorized release exceptions in the same record. For code or documentation change tasks, create a dedicated task branch off `origin/master` (`feat/*`, `fix/*`, `docs/*`, `refactor/*`, `chore/*`) and commit task-owned paths locally once local checks pass. Push via `git push -u origin <branch>` and open a Pull Request against `master` (`gh pr create` when available, or provide `https://github.com/ikwost/Ballistics/pull/new/<branch>`) **only when explicitly requested by the user**; before pushing, update `.github/change-selection.json` (`comparison_base` set to `git rev-parse origin/master` and `groups` covering all changed paths) and validate with `check_change_selection.py`.
- **Optional local `dev` batching workflow:** When batching multiple features before hitting CI, branch `feat/<slug>` off a local `dev` branch, verify each feature delta with `& ./scripts/agent/verify_local.ps1 -Mode prepush -BaseRef dev`, fast-forward merge (`git merge --ff-only`) into `dev`, and delete `feat/<slug>`. Optional off-machine backup via `git push origin dev:refs/heads/backup/dev --force-with-lease` (no open PR) uses zero Actions minutes. Update `.github/change-selection.json` once on `dev` right before pushing `dev` for an on-demand PR against `master`, then sync `dev` after merge (`git fetch origin; git checkout dev; git reset --hard origin/master`).
- Select from the full base-to-candidate diff, including earlier commits, renames, deletions and shared consumers; an unavailable base means unknown scope. Review path-based selection and no-behavior-change declarations. Unrelated historical gaps are not automatically new obligations.
- Record Git comparison base, branch head, target head and actually tested integration candidate for a merge claim. A branch-head run does not prove its integration result. Target movement or rebase requires regenerating/revalidating the integration claim. Reuse a check only when its relevant tested inputs still match.
- Record staged, unstaged and relevant untracked inputs. Evidence that consumed unstaged/untracked source, fixtures or generated inputs is worktree-only and cannot certify a staged candidate. Do not auto-stash/reset; resolve the mismatch or retain the narrower claim. A local commit claim records the staged-tree identity when that candidate exists. Do not invent a final commit hash in a record committed by that same commit; runtime evidence records actual identities.
- PASS means the intended check succeeded for its stated inputs. Zero matching tests, a missing report, cancelled/omitted execution or a successful wrapper alone cannot establish PASS. Attributable cached/UP-TO-DATE evidence retains its original scope. Preserve decisive reports/logs before later runs overwrite them.
- Preserve initial failures, environment and retry reasons. Separate regression, established baseline issue and environment failure; a passing retry does not erase an unexplained failure. A compiler/validation bypass cannot prove the bypassed property. Supported ordinary runner flags remain usable within authorization. Stop one repair hypothesis after three failed attempts.
- Required absent/skipped/cancelled/stale/failing/NOT_RUN checks hold readiness. Only a user/designated owner can grant a scoped exception naming candidate/scope, missing evidence, risk and expiry/resolution. Retain the actual FAIL/NOT_RUN; implementers cannot self-waive. A machine-valid disposition is not that authorization.
- Initially reviewed release-only requirements remain visible outstanding at merge. Reclassifying an unmet merge requirement after failure/absence is a merge exception, not routine scheduling. Routine justified non-applicability is normal selection. Release closure retains actual outcomes in this same record.
- Changes to relevant source, fixtures, tests, config or tooling invalidate affected evidence and review conclusions. Reuse unrelated valid results. Keep records to criterion links, selection/deadlines, review decision and command/outcome/candidate/environment/artifact links.

### Compose UI preview verification
> Scope: Read when developing or fixing Compose UI. Determine required previews, runtime checks, and deadlines using [proportionate change verification](#proportionate-change-verification). Skip for non-UI or documentation-only tasks.

1. **Resolve CLI:** Read the `android-cli` skill. Resolve `android` from `PATH` or invoke `& 'C:\Program Files\Android\Android Studio\plugins\android\resources\android-cli\bin\android.exe'`. Check `preview --help` for installed flags.
2. **Discover & Render:** Run `android preview list <target>`, then `android preview render <target> --fqn=<discovered-name> --output=<evidence-directory>` using actual module/build references and discovered FQNs (never guess).
3. **Inspect & Cover:** Visually inspect rendered PNGs across relevant states (compact/expanded widths, light/dark themes, font scaling, long localized text); pass `--component-tree` to diagnose bounds/semantics. Add or adapt focused previews when coverage is missing (keep app source read-only in doc tasks).
4. **Report & Complement:** Perform the selected device/emulator checks and tests for runtime behavior (interactions, navigation, IME/insets, permissions, hardware) by the deadlines set under the canonical policy above. Report static-preview and runtime outcomes separately, retaining target, preview FQNs, configurations, evidence paths, and `PASS`/`FAIL`/`NOT_RUN` with failure diagnostics. Never claim visual pass on command exit alone; missing or failing required checks hold readiness under that policy.

### Preview evidence limits

`render_all_previews.ps1` creates a fresh `run-<guid>` leaf and separate target/FQN render directories. It reconciles raw images and trees in both directions, retaining expected and observed identities; an orphan prevents a complete current-render claim. Recognized prior helper manifests are separate from raw component trees during archive inspection. It checks PNG signatures and an observed Android CLI component-tree layout shape captured in the pilot; it does not decode/visually inspect the image. Missing/empty/malformed/unsupported trees, semantic representations, density or bounds produce layout NOT_RUN and a nonzero required-evidence gate. Supported undersized layout nodes produce layout FAIL. A validated static tree with zero eligible role/action controls is NOT_APPLICABLE, with counts and reason. Render success is reported separately from layout evidence.

The 48dp screen converts metadata density to layout pixels without a fallback density. It is a layout diagnostic, not proof of effective physical touch regions, semantic completeness, runtime interaction or general accessibility. Those remain separate visual/device checks. A layout FAIL triggers review against acceptance, including effective runtime touch regions when relevant; it does not mandate modifying a valid Material3 component. Record a reviewed applicability/disposition or scoped owner exception with its evidence, retaining the screen's FAIL and physicalAccessibility NOT_RUN. Runtime evidence has its own outcome and cannot relabel the archived screen. `-SkipRender` inspects only the caller-selected archive scope and always records ARCHIVE_ONLY; it cannot certify current-source rendering. Each report preserves scope and a separate physicalAccessibility NOT_RUN field. An unavailable CLI is NOT_RUN evidence and a failing required gate, never silent success.

### Bounded CI and selection record

PR CI runs the selection validator against the event comparison base and candidate checkout, without `continue-on-error`. The record groups paths with rationale, selected checks and deadline; update/review it for each change. The validator includes uncited changes and application/build/manifest inputs consumed by documentation validation. It requires explicit application test selection for such inputs; it does not execute those application tests or replace their gates. Review the selected classes/scenarios manually. Existing docs/helpers/OKF jobs execute their own gates; source-impact cannot prove complete behavioral impact.

Git-candidate selection reads each revision's citations from that revision and reads the disposition from the selected candidate tree. Explicit WORKTREE mode uses the checkout for the candidate side and requires the current HEAD identity. CI runs full docs, string-parity, iOS static checks (`verify_ios_static.py`), production source-boundary (`-SourceOnly`), and helper checks on Linux (`verify-linux`), runs cross-OS OKF/docs/strings/iOS-static/helper checks on Windows (`verify-windows-tooling`) on `master` pushes and non-draft tooling/workflow PRs, aggregates required PR status in `docs-gate`, and retains the selection summary/artifacts plus a non-blocking advisory behavioral doc-drift prefilter summary (`doc_drift_prefilter.py`, `continue-on-error: true`, excluding historical ADRs; returning `exit 2` only on unavailable Git or OKF index state).[^ci-review-report] Additionally, the path-scoped Linux Android CI workflow ([android_ci.yml](../.github/workflows/android_ci.yml), `android-gate`) runs `verify_module_boundaries.ps1`, debug Kotlin/AAPT2/unit-test compilation, and Tier-1 JVM + guardrail unit tests (excluding quarantined benchmarks/probes via `-PciExcludeQuarantined=true`) on Android/shared/Gradle changes, skipping Draft PRs until `ready_for_review` while fast-passing doc/iOS-Swift-only PRs, and [release_nightly.yml](../.github/workflows/release_nightly.yml) runs `lint-and-r8` (`:app:androidApp:lintDebug` against `app/androidApp/lint-baseline.xml` plus zero-secret `:app:androidApp:assembleRelease` R8 smoke verification, skipping Draft PRs until `ready_for_review`) and tag/manual `full-unit-suite`. The summary distinguishes base and candidate sources so reviewers can follow removed citations to their previous evidence. Remote required-status settings and runs require separate inspection. Two-tier local hooks (`setup_hooks.ps1` -> `pre-commit` + `pre-push`) enforce path-aware local checks before push. A scoped owner disposition handles unknown or new inputs.

[^repository-policy]: [Machine-readable repository policy](../AGENTS.md).
[^change-selection]: [Two-revision change selection](../scripts/okf/check_change_selection.py).
[^ci-review-report]: [Documentation verification workflow](../.github/workflows/verify_docs.yml).

Return this block with actual values (a completed audit may report a failing gate):

```text
### [AGENT_HANDSHAKE_RESPONSE]
Agent: role name
Status: COMPLETED | INCOMPLETE | BLOCKED
Attempts: actual number (0 when not attempted)
Files Touched: task-owned paths, or none
Verification: command -> PASS (0) | FAIL (actual code) | NOT_RUN (reason)
Summary: result, branch/PR link, baseline failures, remaining work and evidence path
```
