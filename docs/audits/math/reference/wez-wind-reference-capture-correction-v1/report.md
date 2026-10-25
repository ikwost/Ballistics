---
type: Audit Capture Correction
title: WEZ wind reference append-only failure capture correction
description: Preserves the executed V2 reference while testing a separate prospective aggregation correction with five stdlib regressions.
tags: [audit, science, capture, regression]
sources:
  - resource: protocol.md
  - resource: preexecution-pins.json
  - resource: reference_aggregation.py
  - resource: independent_reference_fixed.py
  - resource: stub-tests-execution.json
status: draft
---

# WEZ wind reference append-only failure capture correction

Five stdlib capture regressions pass, native0, for a separate prospective aggregation correction. The original frozen V2 generator,42MB raw reference, comparison, captures and manifest remain byte-exact. The corrected generator has **not** run numerical generation or verification; the old successful numerical captures still bind only the exact old executed code. Separate HIGH review of this supplement remains pending.

## Executed code versus prospective code

The original [V2 manifest](../wez-wind-reference-convergence-v2/review-manifest.json) remains SHA256 `1CCFA64146E3A179A852192CC459804C8AE9D420F1A433091AAC72B12D34FF6A`. Its generator remains `8910705DC62A05D5139AA2D4C25CA402C5F89A1331FAE2848994E714A0F3C6A7`, copied byte-exact to [executed snapshot](executed-v2-independent_reference.py.snapshot) before creating the prospective correction. All original numerical21-case/all-seven-channel PASS results and both dry-zero residuals remain conditional on that frozen successful domain. The original S1 failed pair and old checker STOPPED3 remain unchanged, without rerun or retrospective PASS.

The separate [fixed generator](independent_reference_fixed.py) is SHA256 `2C995794FB9212D5780ACD4FA8A803DB47003494DC18FC1FDD2E8378F654AA08`. Only aggregation extraction/helper binding, conditional failure-inventory diagnostics and its new-leaf output guard differ. [Exact diff](capture-only-generator.diff) and [provenance](provenance.json) distinguish old executed code from prospective code. Reversing only those changes reconstructs every executed source byte. ODE, solver settings, root/event mechanics, all physical inputs and limits remain untouched. The protocol.json copy retains exact scientific protocol hash `F49F4EFF8D1DB1CD1E9A674CC98F61BC858C07B032F363A246039168C9940DAB`; source-register.json is also an exact historical V2 metadata copy. Neither copy is a new numerical execution or approval.

## Failure-capture gap and bounded correction

When a zero solve throws, mode_compute retains its trials/error and returns an empty cases list. If the other mode completes21 cases, the old zip(strict=True) can raise during aggregation before raw publication. Both original zero solves and all42 live solves succeeded, so the observed V2 results are unaffected. This supplement corrects the prospective unequal/missing/invalid case-inventory publication path without modifying those old files.

The stdlib-only [aggregate_modes helper](reference_aggregation.py) generates all21 expected names in the unchanged range/control/speed/clock order. It records missing, duplicate and unexpected inventory; both zero statuses and exact inventories are required for acceptance. Missing mode cases yield explicit FAIL_MISSING_CASE rows with presence/status. Present unsupported cases retain FAIL_UNSUPPORTED_OR_UNREACHED. Valid pairs retain the identical seven-channel signed/absolute residual arithmetic, ordering and original limits. Maxima remain defined even with no valid pairs. Duplicate groups are rejected; the first duplicate supplies diagnostic residuals only, while every raw duplicate/unexpected entry remains present. No raw case/trial/error list is mutated or silently truncated.

Successful21+21 input produces exactly the entire recorded comparison, including rows, maxima, zero residuals, counts and existing metadata, with no extra success fields. Inventory diagnostics are additive only on invalid inventory. The fixed caller does not access channel fields for missing rows and retains the complete raw mode dictionaries for JSON publication. This is a bounded capture correction, not a claim of arbitrary exception recovery or a new scientific result.

## Actual stdlib tests and publication controls

[Preexecution pins](preexecution-pins.json) froze helper, prospective generator, tests and protocol before the sole test invocation. [Execution](stub-tests-execution.json) ran the existing `.venv-math/Scripts/python.exe -B test_reference_aggregation.py` from2026-10-16T09:07:40.078870Z to09:07:40.643000Z, native0. Complete [stdout](stub-tests-stdout.txt) and [stderr](stub-tests-stderr.txt) are retained; stderr is the ordinary unittest five-test OK report, not an integration warning or failure. No tests were rerun after the usage pause because source/oracles stayed unchanged.

| Stdlib scenario | Expected publication | Actual test |
| --- | --- | --- |
| Failed normal zero/empty versus completed strict21 | FAIL,21 explicit missing rows, normal trials/error retained | PASS |
| Both failed zeros/empty | FAIL,21 missing rows, both errors/trials retained | PASS |
| Normal20 versus strict21 | FAIL, one explicit missing row plus20 unchanged residual rows | PASS |
| Canonical21+21 from recorded values | Entire successful comparison exactly equals frozen V2 comparison | PASS |
| Duplicate and unexpected normal entries | FAIL inventory, all23 raw entries retained, canonical diagnostic rows unchanged | PASS |

Each test serializes a complete raw-plus-comparison JSON publication and checks round-trip equality and before/after raw-input hashes, rather than only a helper return value. Failure trials/errors use explicit small stubs. Canonical successful values are read from immutable JSON, not recomputed by a model. The four FAIL labels in stdout are the expected rejected synthetic publications; all five unit tests pass. The test imports only the stdlib and aggregation helper, never the scientific generator/SciPy/ODE. The original numerical data/code/manifest hashes are checked before and after the test.

## Preservation, local checks and review limits

[Baseline](baseline.json) pins all22 original V2 files and reuses the prior current/protected scientific inputs without another global workspace archive. [Preservation](preservation.json) checks those records, exact historical metadata copies, frozen test inputs and worktree status excluding only this supplement. Application/test/S1/A05/shared views remain read-only; all old original numerical captures and fixture hashes retain their identities. Root reports no writes during the pause. Mailbox review receipts and future S2 plans remain held for a separate recording assignment and are not mixed into this packet.

`local-validation.json` records this leaf's UTF-8/no-BOM, JSON/frontmatter/local-link, static code-binding/inverse and deterministic leaf-index checks after referenced artifacts exist. No fourth old S1 checker invocation or broad repository gate occurred. Manifest publication is last and excludes itself and its digest sidecar. Ordinary repository gates, source routing/matrix/pair consolidation and HIGH supplement review remain separate.

Original V2 numerical convergence remains conditional evidence from original executed8910705 code; fixed2C995794 numerical execution is **NOT_RUN**. The original S1 failure stays intact. No application acceptance, model settings change, field/empirical accuracy, fixed-seed probability calibration, physical/device or universal capture guarantee follows. This explicitly reused MEDIUM context is disclosed; the required fresh-context review remains open. No DOP853 run, application/native test, dependency install, device/emulator/ADB/ARTEMIS, shared-file edit or commit ran in this correction task.

### [AGENT_HANDSHAKE_RESPONSE]

Agent: capture-correction executor, explicitly reused Sol6.1 MEDIUM
Status: COMPLETED (bounded capture correction; HIGH supplement review pending)
Attempts: one stdlib test process, five tests
Files Touched: new wez-wind-reference-capture-correction-v1 leaf only
Verification: stdlib5/5 PASS/native0; successful old comparison exact equality PASS; raw input preservation PASS; original scientific files and local checks recorded separately; fixed numerical/application/native/device execution NOT_RUN
Summary: append-only prospective failure publication correction; original V2 successful numerical evidence unchanged and bound to old code; old S1 failure preserved; writer released after final manifest.
