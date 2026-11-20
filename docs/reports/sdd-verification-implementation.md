---
type: Implementation Report
title: SDD verification tooling implementation
description: Records the bounded documentation and tooling pilot, independent Astra/max recheck approval, and evidence limits.
tags: [documentation, verification, tooling]
sources:
  - resource: ../agent-workflows.md
  - resource: sdd-verification-change-plan.md
  - resource: ../../scripts/agent/render_all_previews.ps1
  - resource: ../../scripts/agent/test_preview_helpers.ps1
  - resource: ../../scripts/okf/check_change_selection.py
  - resource: ../../scripts/okf/test_change_selection.py
  - resource: ../../scripts/okf/check_html_guides.py
  - resource: ../../scripts/agent/test_html_selectors.ps1
  - resource: ../../artifacts/sdd-implementation-20261105/review-r1/astra-findings.json
  - resource: ../../artifacts/sdd-implementation-20261105/review-r2/astra-approval.json
  - resource: ../../.github/change-selection.json
  - resource: ../../.github/workflows/verify_docs.yml
status: draft
---

# SDD verification tooling implementation

The user authorized implementing reviewed revision 3 after its planning-only task. This report records that later tooling change; the original plan, snapshots and `artifacts/sdd-reaudit-20261105/` remain historical and unchanged. Application Kotlin, XML, Gradle and schemas remain read-only. This authorized policy/helper change is the bounded pilot, without inventing a live application change.

## Selection and acceptance

Use the [canonical matrix and readiness rules](../agent-workflows.md#proportionate-change-verification). The implementation selection is `.github/change-selection.json`; its author declaration is not independent approval. Base and initial head: `39698b267b8af0ef6f4735924ffe23f129a71e4e`. Existing dirty inputs were the reports index, proposed plan and audit package. Candidate scope is the current unstaged worktree, including untracked tooling/evidence. No staged candidate, tested merge integration or release candidate exists; no Git staging or commit was performed.

| Acceptance | Selected evidence and deadline | Scope |
| :--- | :--- | :--- |
| VFY-01/02: fail-safe preview evidence | Focused hermetic helper regressions, local | Valid, nested, static, malformed/missing/unsupported metadata, density/bounds, native failures and empty/stale/foreign artifacts; separate render/layout/physical outcomes. |
| Live observed schema and minimal image | Installed CLI discovery/render/help plus inspected PNG, local diagnostic | One discovered ButtonDarkPreview, metadata density and recursive layout shape. Layout undersize is a diagnostic FAIL; physical accessibility is NOT_RUN. No app repair follows from this finding. |
| VFY-03/04: honest HTML exercise and canonical paths/selectors | Real inline-script Node probe, inventory parity and actual runner Plan for all advertised selectors, local; browser check, merge | Node execution is not browser visual/interaction evidence. Prose still requires semantic review. |
| VFY-05/06: one readiness policy | Canonical matrix, linked skills/roles, selection fixtures and independent review, merge | Missing evidence, retries, staged mismatch, consumers, base/target movement and owner exceptions retain their actual outcomes. |
| VFY-07/08: bounded CI disposition | Full-diff path/citation fixtures and this worktree pilot, local; actual remote job/status inspection, merge | Required-status protections, remote CI execution and durable publication are NOT_RUN. No remote configuration was changed. |
| Structural/tooling compatibility | `verify_docs.ps1`, `test_agent_tools.ps1`, relevant OKF Python tests, local | No application tests, unfiltered Gradle, ARTEMIS or package installation. |

## Implemented behavior and limits

Preview reports use unique output leaves, per-target/FQN render directories and a captured observed layout adapter. Images and trees are reconciled in both directions, with expected/observed identities and explicit orphan failures. Valid static trees report NOT_APPLICABLE with zero eligible controls; unsupported semantic shapes, unknown traversal and missing measurements report NOT_RUN with a nonzero evidence gate. Render success remains usable independently. The 48dp layout screen does not establish effective touch regions or general accessibility; retained layout FAIL may require reviewed applicability/runtime evidence or a scoped owner disposition under the canonical policy.

The optional HTML views label simulated traces and estimated context figures. Their text exercise cannot claim original-byte encoding, grounded paths, YAML validity or full validation. The small checked path/selector inventory points to existing contracts and tracked test filenames; it does not duplicate those contracts. All advertised selectors resolve via `run_test.ps1 -Plan`, which executes no tests.

PR workflow selection enforcement now checks all base-to-candidate paths, declared consumers even when a concept also changed, uncited paths and application/build/manifest inputs consumed by docs validation. Git-candidate mode consumes its disposition and concepts from that candidate's Git tree. WORKTREE mode is explicit and restricted to the current HEAD candidate. Missing/unknown scope fails. Explicit rationale/check/deadline groups provide a usable disposition path. Application selections still need substantive named-test/scenario or reasoned no-behavior-change review. Machine-valid records cannot prove semantic conformance, check execution, reviewer identity or owner authorization. The existing advisory source-impact command remains advisory when used alone. Hooks remain optional.

## Independent review and bounded revision

Fresh Astra/max review requested changes for four reproduced defects: orphan trees could be ignored, unsupported nested semantics could be labelled static, Git-candidate selection consumed mutable checkout concepts/dispositions, and alternate-root selector inventory used this checkout's runner. All four findings were accepted and corrected. The alternate-root checker now uses the supplied checkout's runner and working directory, including relative roots. Targeted regressions cover partial multi-preview output, semantic shape/type rejection, dirty concept/disposition inputs, different candidates, valid immutable/worktree modes and the alternate runner's exit 42.

`artifacts/sdd-implementation-20261105/review-r1/` preserves the before-fix sources and validation summary, available original reviewer fixtures, findings/dispositions and new execution evidence. The candidate-provenance fixture was ephemeral and absent from the available review directory; its original result is preserved as reviewer-reported, without invented raw execution. New regressions use immutable Git-blob fixtures without staging or committing.

Fresh independent Astra/max recheck **approved the corrected implementation within the reviewed scope**, closing all four findings with no new blockers. Its original semantic/partial-output probes now fail closed, valid static output remains NOT_APPLICABLE, absolute/relative alternate roots propagate exit 42 and restore cwd, and five candidate-input regressions passed independently. `artifacts/sdd-implementation-20261105/review-r2/` records that approval and minimal copied recheck evidence. Available text copies use UTF-8 without BOM, preserving decoded characters and line endings; the capture manifest distinguishes unchanged bytes from transcodes. The original REQUEST_CHANGES evidence remains historical. This is independent model review, not an owner exception, human approval or a merge/release readiness claim.

## Evidence and readiness

Implementation-owned artifacts live in `artifacts/sdd-implementation-20261105/`; original failures and subsequent results are retained there. `validation-results.json` points to current final native outcomes and residual NOT_RUN checks in `review-r2/`; its worktree selection snapshot records actual Git scope and path disposition. Detailed command logs are linked from that summary.

The live CLI produced an actual PNG/tree, and the image was inspected: Save Profile and Cancel are visible without obvious cropping in this single configuration. Its layout screen reports undersized visual/layout nodes; no effective physical hit-region conclusion follows. The browser host was unavailable, so browser behavior/visuals remain NOT_RUN. Independent approval covers the bounded verification implementation and focused rechecks. This report does not claim merge-ready or release-ready; remote CI/status protections, integration identity, actual device/linguistic/scientific correctness and clean-checkout durable publication remain NOT_RUN. No exception has been self-authorized.

Policy fixture review covers these consequences without pretending application execution: typo-only edits select proportional docs review; shared app values require affected-consumer/application selection; worktree inputs cannot certify a staged candidate; missing migration/device evidence holds its assigned milestone; zero-match filters cannot pass; flaky retries preserve their first failure; review amendments invalidate affected evidence; target movement/rebase invalidates the integration claim. A release milestone closes its own outstanding requirements or records an authorized exception while retaining FAIL/NOT_RUN.
