---
type: Implementation Report
title: Documentation and preview tooling reconciliation
description: Records the bounded documentation repair, preview helper regressions and current verification outcomes.
tags: [documentation, architecture, tooling, preview]
sources:
  - resource: ../../AGENTS.md
  - resource: ../agent-workflows.md
  - resource: ../../scripts/agent/render_all_previews.ps1
  - resource: ../../scripts/agent/verify_preview_coverage.ps1
  - resource: ../../scripts/agent/test_preview_helpers.ps1
  - resource: ../audits/math/build_source_scan.py
status: stable
---

# Documentation and preview tooling reconciliation

## Scope and baseline - 2026-11-01

Executed Phases 1-3 of the external documentation/architecture improvement plan
against clean HEAD `deabeeaf`. Application Kotlin, XML, Gradle configuration and
schemas remain unchanged. Phase 4 requires separate application implementation
authorization and was not executed. No commit or ARTEMIS run was requested.
The parent was the sole writer; one read-only doc-maintainer reviewed source
contracts and the source-only module boundary gate.

Baseline `verify_docs.ps1` PASS (0): 3,044 documents, 2,533 references,
144 OKF concepts and zero failures. Baseline `verify_strings.ps1` PASS (0):
75 files, 1,193 keys with matching argument signatures and required aliases.

## Reconciled contracts and plan corrections

ADR-002 now distinguishes historical production data edges from APP-17's
enforced domain boundary and three retained test-only data dependencies.
Skills now preserve shared image URIs, use focused ViewModel helpers and identify
PNG/CSV exports. Architecture contracts describe route/platform responsibilities,
state-driven preview content, current education resources and shared previews.
Sniper retains its previous valid solution, jump and card solutions during a
pending solve; only WEZ is cleared immediately, with neutral outputs on failure.

The source review corrected plan assumptions before publication:

- Koin BOM is 4.2.2 in the checked-in catalog. README versions and SDK/JVM/signing
  details follow current configuration, not the plan's older Koin value.
- Shared annotations are `BallisticThemePreviews`, `BallisticDevicePreviews`,
  `BallisticFontScalePreviews`, `BallisticLocalePreviews` and
  `BallisticScreenPreviews`; the wrapper lives under `ui/theme/`.
- The exporter lives under `ui/ballistics/`. Form/preset and Sniper action
  collaborators are focused helper files, not dedicated collaborator classes.
- Sniper recalculation does not set `isCalculating = true`. Its screen also
  accepts a truing validator; content signatures are not universally state-only.
- The preview-readiness report's old checkpoints are historical. Its final
  blanket PASS conflicts with five recorded visual defects, and its cited render
  artifacts are absent from this checkout. This task does not recertify them.
- The optional ammo-localization examples in the plan are stale: current ammo
  specs use numeric format arguments and model labels. Turret prose remains a
  localization follow-up; neither application path changed here.
- The validator accepts `draft`, `stable` and `deprecated` lifecycle statuses.
  The plan's proposed `implemented` status failed OKF validation and was changed
  to `stable`; this describes documentation lifecycle, not visual certification.

## Preview helpers

Both helpers normalize bare modules to `.?:module@debug` and retain complete
`.?:` references. They stop on native CLI failure. The gallery writes explicit
UTF-8 without BOM. Installed CLI help was inspected for `preview`, `list` and
`render`; it supports `--format=json`, not the plan's proposed `--output=json`
discovery flag. Helpers consume the default text output.

`test_preview_helpers.ps1` exercises discovered FQNs, bare and normalized targets,
component-tree arguments, Unicode filenames, BOM absence, SkipRender, all ten
coverage module targets and discovery/render failure propagation. It uses a
mocked CLI and isolated temporary trees and is included in `test_agent_tools.ps1`.
Coverage remains an advisory name-matching heuristic: missing matches are
reported without a nonzero exit. Successful discovery/reporting is not visual
acceptance or a complete required-outcome inventory. No fresh app rendering is required for these
documentation/tooling-only changes.

## Verification

| Gate | Actual outcome |
| --- | --- |
| `test_preview_helpers.ps1` | PASS (0), 29 focused mocked-CLI assertions |
| `test_agent_tools.ps1` | PASS (0), 592 primary assertions plus independent child suites, including the 29 preview checks |
| `test_math_source_scan.py` | PASS (0), 47 tests |
| `verify_module_boundaries.ps1 -SourceOnly` | PASS (0), seven features and 196 source files; read-only reviewer execution |
| `verify_strings.ps1` | PASS (0), 75 files / 1,193 keys with matching signatures and aliases |
| `check_source_impact.py --bundle docs --base 1d8f5797` | PASS (0), advisory warnings for 40 concepts across the historical comparison; not a claim that all changed contracts are reconciled |
| Installed CLI `preview`, `list`, `render` help | PASS (0); sandbox execution initially denied, then succeeded with approved escalation |
| `verify_okf.ps1 -Python ./.venv-docs/Scripts/python.exe` | PASS (0), 145 concepts and zero failures after correcting the lifecycle statuses |
| `build_source_scan.py --current-worktree` and `--check-current` | PASS (0), 498 sources / 110 inventory IDs; 159 MAPPED, 268 REVIEW, 71 EXCLUDED |
| `verify_docs.ps1` | PASS (0), 3,045 documents / 2,539 references, 145 OKF concepts and zero failures |
| `git diff --check` | PASS (0); Git emits an informational line-ending normalization warning for `test_agent_tools.ps1` |
| Generated OKF indexes | PASS (0), regenerated architecture and reports indexes |
| `AllLanguagesStringParityTest` and `AppModuleRuntimeGraphTest` | NOT_RUN, Phase 4 not executed; no application/resource changes |
| Compose visual verification | NOT_RUN, documentation/tooling-only task; target, preview FQNs, configurations and fresh image evidence: none |

The source-impact command's historical comparison is advisory and does not
certify uncommitted contract edits. It grants no reason to rewrite frozen audit
reports or expand this task into unrelated implementation work.

Symbolic review of `BallisticPreviewEnvironment` is NOT_RUN: Serena's Kotlin
quick-info query returned plugin HTTP 500. Filename discovery succeeded; no
plugin or hook configuration was changed. Exhaustive feature event-flow counting
was NOT_RUN, so the MVI contract names the confirmed app navigation SharedFlow
without asserting an unverified total.

Application tests, resolved Gradle dependency graphs, physical/runtime checks and
fresh Compose visual verification are NOT_RUN (outside this documentation/tooling
scope). Existing preview defects remain application follow-ups. Source-scan
currency establishes captured worktree agreement, not numerical correctness.

## Completion block

```text
### [AGENT_HANDSHAKE_RESPONSE]
Agent: doc-maintainer (parent writer, read-only source reviewer)
Status: COMPLETED
Attempts: 3 preview fixture runs; 2 OKF runs to resolve lifecycle validation
Files Touched: AGENTS.md; README.md; .agents/skills/data-layer, design-system, mvi-architecture; docs/agent-workflows.md; docs/architecture contracts and index; docs/features/sniper-mode.md; docs/reports preview/reconciliation records and index; docs/audits/math/source-scan-current pair; scripts/agent preview helpers, their regression and test_agent_tools.ps1
Verification: documentation, OKF, helpers, math scan/tests, source boundaries and string structure PASS (0); source impact PASS (0) with advisory warnings; application/visual/affected symbolic checks NOT_RUN as qualified above
Summary: Phases 1-3 complete. Phase 4 application follow-ups remain outside scope. No commit, ARTEMIS run or scientific correctness certification.
```
