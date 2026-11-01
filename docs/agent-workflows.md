---
type: Playbook
title: 'Agent workflows and documentation ownership'
description: Explains agent workflows and documentation ownership.
tags: [documentation]
sources:
  - resource: ../AGENTS.md
status: stable
---

# Agent workflows and documentation ownership

## Authority and current behavior

The [OKF bundle](index.md) holds curated feature and architecture contracts.
Its [project profile](okf-profile.md) distinguishes portable OKF conformance
from stricter local publishing rules. Feature skills retain their trigger paths
and task-specific operating constraints, linking into the bundle.

User instructions and runtime permissions govern every task. [AGENTS.md](../AGENTS.md)
defines project operations; [llms.txt](../llms.txt) indexes modules. OKF concepts
describe shipped behavior; skills explain task operations. ADRs record decisions;
they do not turn proposed functionality into shipped behavior. Read
[implementation status](architecture/implementation-status.md) before changing a
contract with a known gap. Retired root snapshots are pointers, not specifications.

## Portable roles and dependencies

The seven files in `.agents/subagents/` are role instructions, not executable
provider configurations. Their metadata describes scope; it does not grant tools,
enforce a sandbox, select a model, or register an agent. The parent supplies the
role text, bounded assignment, actual permissions, and workspace to the available
delegation tool. In this Codex environment that is `collaboration.spawn_agent` or
`collaboration.followup_task`; use the session's actual tool catalog. Do not call
invented registration functions. Inherit the selected model unless the user asks
for an available alternative. ARTEMIS's `flash`/`pro` profiles are unrelated to the
host agent model.

| Host | Supported repository workflow | Optional native configuration |
| :--- | :--- | :--- |
| Codex | Read AGENTS and pass the selected role to the available delegation tool | `.codex/agents/` TOML; see [Codex subagents](https://developers.openai.com/codex/subagents) |
| Claude Code | Read CLAUDE and pass the selected role to its available agent tool | `.claude/agents/` Markdown with frontmatter; see [Claude subagents](https://code.claude.com/docs/en/subagents) |
| Copilot | Read the Copilot adapter and adopt the role or delegate if supported | `.github/agents/` agent files; see [Copilot agents](https://docs.github.com/en/copilot/how-tos/copilot-cli/customize-copilot/create-custom-agents-for-cli) |

Native configurations are not installed by this repository. If delegation is
unavailable, apply the role locally within its scope and report that limitation.
Do not retry account usage failures repeatedly; preserve the diff and repair ledger.

Project skills under `.agents/skills/` retain triggers and operational constraints;
read their linked [OKF contracts](index.md) for current behavior and evidence.
Global Android skills are optional supplements discovered through the active host's
skill catalog.
Gemini's `~/.gemini/config/skills/` is one optional installation, not a prerequisite.
When a supplement is absent, use available `android docs search`/`fetch`, then
official Android documentation. Do not claim a missing supplement was consulted.

## Ownership, handoffs, and recovery

- **One writer at a time**, including the parent. Read-only reviewers may run in
  parallel. Capture initial status and diffs; inherited workspaces may be dirty.
- `doc-maintainer` owns docs, project skills, role definitions, adapters and agent
  helper scripts. Application Kotlin, XML, Gradle files and schemas remain read-only
  during documentation work.
- The UI designer hands new resource keys and arguments to the parent. The parent
  schedules `localization-specialist` to update centralized resources, then resumes
  UI integration. Children do not spawn unscheduled writers.
- A testing specialist owns tests; production fixes require a specific authorized
  implementation assignment. A documentation repair does not imply that assignment.
- Limit one repair hypothesis to three attempts. On repeated failure, report the
  remaining diff and diagnostics. Preserve user edits; never restore whole files
  or reset the worktree as automatic recovery.
- Audit mode reports findings and actual gate failures without changing files.
  Repair mode changes only its authorized scope. Baseline failures and unavailable
  environments must be reported rather than hidden to obtain a passing status.
- Do not commit without explicit user agreement. ARTEMIS remains explicitly on demand.

## Commands and prerequisites

Run from the repository root. Within PowerShell 5.1 or PowerShell 7, invoke scripts
directly with `& ./scripts/agent/<script>.ps1`; do not start nested PowerShell.
From Bash on Linux/macOS use `pwsh -NoProfile -File ./scripts/agent/<script>.ps1`.
From a Windows shell without PowerShell semantics, use
`powershell.exe -NoProfile -ExecutionPolicy Bypass -File <script>`.

- Documentation: `& ./scripts/agent/verify_docs.ps1`.
- OKF alone: `& ./scripts/agent/verify_okf.ps1`; supply `-Python` for an
  explicitly prepared Python 3.13+ interpreter when `.venv-docs` is absent.
  Install `scripts/okf/requirements.txt` manually; helpers never install it.
  `python -B scripts/okf/okf.py indexes --bundle docs --check` checks freshness
  without writing. Generation omits `--check` and needs review.
- Tooling regressions: `& ./scripts/agent/test_agent_tools.ps1` (no device/Gradle).
- Production dependency source checks:
  `& ./scripts/agent/verify_module_boundaries.ps1 -SourceOnly`. This leaves
  resolved variant graphs NOT_RUN; omit the switch for the Gradle graph audit.
- Preview discovery heuristic: `& ./scripts/agent/verify_preview_coverage.ps1`.
  It matches composable and preview names; it does not prove visual coverage.
  `& ./scripts/agent/render_all_previews.ps1` renders previews and writes the
  HTML gallery under `build/previews`; `-TargetModule :feature:sniper:impl`
  selects one module and `-SkipRender` rebuilds only the existing gallery.
  Both helpers use installed Android CLI/build prerequisites and pass debug
  references such as `.?:feature:sniper:impl@debug`, and fail on native CLI
  discovery errors. Missing name matches are advisory and do not make coverage
  exit nonzero; exit 0 does not certify complete coverage. Inspect actual PNGs
  and keep runtime checks separate.
- Unit tests: `& ./scripts/agent/run_test.ps1 -Class <ClassName> -q`.
- Instrumentation: add `-Kind instrumentation -Module :app` and use the fully
  qualified test class. A connected authorized test device and Android SDK are needed.
- Select a named, capitalized test class; wildcard-only/all-class selectors are
  rejected even when a package or method is supplied. With explicit `-Module`, unit
  filters may append a class wildcard or `.method`/`.*`; instrumentation uses a
  fully qualified class and optional `#method`. Discovery requires an exact class.
- `run_test.ps1 -Plan` prints the selected module/task/arguments without running Gradle.
- For authorized invocation-only compiler/test harnesses, follow the
  [conditional harness rules](okf-profile.md#invocation-only-harnesses).
- Localization: `& ./scripts/agent/verify_strings.ps1`, plus the targeted
  `AllLanguagesStringParityTest` when application resources are changed. The Kotlin
  test's placeholder check covers counts only; the script verifies argument types.
- UI: `& ./scripts/agent/dump_ui.ps1 -Filter 'visible text' -Device <serial>`.
  Filter is a regular expression over rendered text, content description and exposed
  resource ID. A resource key is not automatically an accessibility selector.
  Use `-Format Json` for structured evidence, `-Engine Adb` when enabled-state
  evidence is absent from Android CLI output. Unknown is not equivalent to enabled.
- Screenshot/tap: `tap_and_capture.ps1` requires exactly one matched element or
  explicit coordinates from current inspection. Matched controls require confirmed
  enabled state; missing state triggers ADB inspection. Existing output files are
  preserved, and relative output paths use the caller's PowerShell directory.
- Database: `query_db.ps1` reads a consistent on-device SQLite backup when the
  device provides `sqlite3`; otherwise supply a consistent `-Snapshot` produced by
  an approved backup procedure. Copying only a live main DB file is unsupported.

ADB helpers require `adb` on PATH. Multiple devices require `-Device` or
`ANDROID_SERIAL`; helpers never select a preferred emulator silently. UI and DB
inspection create only temporary evidence files. These scripts do not install SDKs,
clear application data, or launch ARTEMIS as a fallback.

ARTEMIS, when explicitly requested, uses the already provisioned interpreter in
tools/artemis/.venv directly. Missing environments fail with setup guidance. The
runner does not invoke uv synchronization, install packages or download Python.

## Verification and reporting

For source-reconciliation changes, follow the [project documentation tooling
rules](okf-profile.md#project-documentation-tooling-source-reconciliation).
For archived artifacts or historical pin resolution, follow [historical artifact
compatibility](okf-profile.md#historical-artifact-compatibility). These qualifications
never waive ordinary live checks. Unrelated feature tasks do not need those
specialized sections.

Documentation verification checks local references, UTF-8 hygiene, fence pairing,
registry membership, documented resource references and test files named by
quoted `-Class` references in `docs/architecture/ADR-*`.
It also runs the OKF project profile and checks deterministic index freshness.
The app-registry check compares AGENTS application/activity/provider details,
FileProvider aliases, and documented deep-link destinations with Gradle,
manifest, resource XML, and the source resolver. It does not exercise Android
intent delivery.
It does not execute those tests, validate remote URLs, enforce Kotlin architecture,
or certify numerical accuracy. The inventory includes root docs, docs/, .agents/,
and repository adapters; third-party checkouts and build output are excluded.
On pull requests, a nonblocking source-impact warning identifies OKF concepts
whose cited source files changed without an accompanying concept edit; a source
edit prompts human review but does not by itself prove a concept false. CI
checkout retains history for the PR-base comparison. An unavailable Git comparison
returns an explicit failure (exit 2), never a successful no-impact result; the CI
warning step remains nonblocking.

Each role returns this concise block with actual values; add a ledger/evidence link
when more detail is needed. A completed audit may contain a failed verification gate.

```text
### [AGENT_HANDSHAKE_RESPONSE]
Agent: role name
Status: COMPLETED | INCOMPLETE | BLOCKED
Attempts: actual number (0 when not attempted)
Files Touched: task-owned paths, or none
Verification: command -> PASS (0) | FAIL (actual code) | NOT_RUN (reason)
Summary: result, baseline failures, remaining work and evidence path
```
