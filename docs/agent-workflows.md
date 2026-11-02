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

- **Hierarchy:** User instructions and runtime permissions govern all tasks. [AGENTS.md](../AGENTS.md) defines project operations; [llms.txt](../llms.txt) indexes modules.
- **Contracts vs. Entry Points:** The [OKF bundle](index.md) holds curated feature/architecture contracts describing shipped behavior; its [project profile](okf-profile.md) separates portable OKF conformance from local publishing rules. Skills in `.agents/skills/` are operational triggers linking to `docs/`. ADRs record historical decisions, not shipped guarantees; read [implementation status](architecture/implementation-status.md) before changing contracts with open gaps. Retired root snapshots are pointers only.

## Portable roles and dependencies

- **Role Semantics:** The 7 files in `.agents/subagents/` are portable instructions, not executable registrations (metadata never grants tools, sandboxes, models, or agent registrations). The parent passes the role text, bounded assignment, permissions, and workspace to the host's delegation tool (e.g., `collaboration.spawn_agent` / `collaboration.followup_task` in Codex; never call invented registration APIs). Inherit the host model unless requested otherwise (ARTEMIS `flash`/`pro` profiles are unrelated to host models).
- **Fallback & Supplements:** If delegation is unavailable, adopt the role locally within its scope and report the limitation. Do not retry account usage failures repeatedly; preserve the diff and repair ledger. Global Android skills (e.g., `~/.gemini/config/skills/`) are optional host-catalog supplements, not prerequisites; when absent, use `android docs search`/`fetch` and official Android docs without claiming a missing supplement was read.

| Host | Supported repository workflow | Optional native configuration |
| :--- | :--- | :--- |
| Codex | Read AGENTS and pass the selected role to the available delegation tool | `.codex/agents/` TOML; see [Codex subagents](https://developers.openai.com/codex/subagents) |
| Claude Code | Read CLAUDE and pass the selected role to its available agent tool | `.claude/agents/` Markdown with frontmatter; see [Claude subagents](https://code.claude.com/docs/en/subagents) |
| Copilot | Read the Copilot adapter and adopt the role or delegate if supported | `.github/agents/` agent files; see [Copilot agents](https://docs.github.com/en/copilot/how-tos/copilot-cli/customize-copilot/create-custom-agents-for-cli) |

## Ownership, handoffs, and recovery

- **Concurrency:** Run **one writer at a time** (including parent); read-only reviewers may run in parallel. Record initial status/diffs on potentially dirty workspaces. Children never spawn unscheduled writers.
- **Role Boundaries:**
  - `doc-maintainer`: Owns root docs, `docs/`, `.agents/skills/`, `.agents/subagents/`, adapters, and `scripts/agent/`. Keep application Kotlin, XML, Gradle files, and schemas read-only during doc tasks.
  - `android-ui-designer` -> `localization-specialist`: UI designer hands new string keys/args to the parent, which schedules `localization-specialist` to update centralized strings before resuming UI integration.
  - `test-engineer`: Owns tests; production code edits require an explicit implementation assignment (never implied by a doc repair).
- **Failure & Mode Discipline:** Stop a repair hypothesis after 3 failed attempts and report remaining diffs/diagnostics. Preserve user edits; NEVER restore whole files or reset the worktree automatically. Audit mode is read-only and reports actual gate failures; repair mode edits only authorized scope and never hides baseline/environment failures. Never run `git commit` or ARTEMIS without explicit user agreement.

## Commands and prerequisites

Run from repo root: in PowerShell 5.1/7 use `& ./scripts/agent/<script>.ps1` (no nested PowerShell); in Bash use `pwsh -NoProfile -File ./scripts/agent/<script>.ps1`; in non-PowerShell Windows shells use `powershell.exe -NoProfile -ExecutionPolicy Bypass -File <script>`.

- **Docs & OKF:** `& ./scripts/agent/verify_docs.ps1`; `& ./scripts/agent/verify_okf.ps1` (pass `-Python` for Python 3.13+ when `.venv-docs` is absent; install `scripts/okf/requirements.txt` manually). Check index freshness via `python -B scripts/okf/okf.py indexes --bundle docs --check` (omit `--check` to generate and review).
- **Tooling & Module Boundaries:** `& ./scripts/agent/test_agent_tools.ps1` (offline/no Gradle); `& ./scripts/agent/verify_module_boundaries.ps1 -SourceOnly` (leaves resolved variant graphs `NOT_RUN`; omit `-SourceOnly` for full Gradle graph audit).
- **Previews:** `& ./scripts/agent/verify_preview_coverage.ps1` (advisory name-matching heuristic; exit 0 is not visual coverage) and `& ./scripts/agent/render_all_previews.ps1` (writes HTML gallery under `build/previews`; supports `-TargetModule :feature:sniper:impl` and `-SkipRender`). Both require Android CLI + debug build refs (e.g., `.?:feature:sniper:impl@debug`), fail on CLI discovery errors, and require visual PNG inspection plus separate runtime checks.
- **Tests (`run_test.ps1`):**
  - Unit: `& ./scripts/agent/run_test.ps1 -Class <ClassName> -q`.
  - Instrumentation (requires connected authorized device + SDK): add `-Kind instrumentation -Module :app` with a fully qualified class name.
  - Selectors: Requires a named capitalized test class (wildcard-only/all-class selectors are rejected). With explicit `-Module`, unit filters allow class wildcards or `.method`/`.*` (exact class required for discovery); instrumentation allows optional `#method`. Use `-Plan` to print routing without launching Gradle. See [invocation-only harnesses](okf-profile.md#invocation-only-harnesses) for conditional compiler/test flags.
- **Localization:** `& ./scripts/agent/verify_strings.ps1` (verifies argument types) plus `AllLanguagesStringParityTest` (verifies counts/keys) when app strings change.
- **UI, Tap & DB (`adb` on `PATH`; pass `-Device` or `ANDROID_SERIAL` when multiple devices exist—helpers never auto-pick an emulator, install SDKs, clear data, or launch ARTEMIS):**
  - `dump_ui.ps1 -Filter 'visible text' -Device <serial>`: Regex over rendered text, `contentDescription`, and exposed resource ID (resource keys are not automatic selectors). Use `-Format Json` for bounds/state and `-Engine Adb` when Android CLI omits enabled state (`unknown` is not `enabled`).
  - `tap_and_capture.ps1`: Requires 1 matched enabled element (missing state triggers ADB check) or explicit inspected coordinates; preserves existing output files and resolves relative paths from caller's cwd.
  - `query_db.ps1`: Reads a consistent on-device `sqlite3` backup or approved `-Snapshot` (copying a live main DB file is unsupported).
- **ARTEMIS (on-demand only):** Uses `tools/artemis/.venv` directly and fails with setup instructions if missing (never runs `uv`, installs packages, or downloads Python).

## Verification and reporting

- **Specialized Profile Rules:** Follow [source reconciliation](okf-profile.md#project-documentation-tooling-source-reconciliation) for math source-scan work and [historical artifact compatibility](okf-profile.md#historical-artifact-compatibility) for archived pin resolution (neither waives live checks; skip for unrelated tasks).
- **`verify_docs.ps1` Scope:** Validates local references, UTF-8/BOM hygiene, fence pairing, skill/role/module registries, `R.string.*` / `resource_ref:` keys, quoted `-Class` test files in `docs/architecture/ADR-*`, OKF project conformance, deterministic index freshness, and `AGENTS.md` app/activity/FileProvider/deep-link registry parity against Gradle, manifest, XML, and source resolvers ( across root docs, `docs/`, `.agents/`, and adapters, excluding build outputs and third-party checkouts). Does NOT execute tests, check remote URLs, enforce Kotlin architecture, exercise OS intent delivery, or certify numerical accuracy.
- **PR Source-Impact Check:** Nonblocking CI warning flags OKF concepts whose cited `sources` changed without a concept edit (prompts human review). Unavailable Git base comparisons return exit `2` (never a false no-impact pass).

Return this block with actual values (a completed audit may report a failing gate):

```text
### [AGENT_HANDSHAKE_RESPONSE]
Agent: role name
Status: COMPLETED | INCOMPLETE | BLOCKED
Attempts: actual number (0 when not attempted)
Files Touched: task-owned paths, or none
Verification: command -> PASS (0) | FAIL (actual code) | NOT_RUN (reason)
Summary: result, baseline failures, remaining work and evidence path
```
