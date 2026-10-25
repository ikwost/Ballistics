# Antigravity: Scientific REVIEW Inventory Audit — Read Only

## Objective

Audit the current scientific source inventory's REVIEW entries. Determine why each entry is unresolved, what its current source actually does, whether existing evidence still applies, and whether a concrete numerical or physical-presentation concern exists.

This assignment authorizes **audit only**. Do not fix code, refresh mappings, issue repository approvals, or reduce REVIEW counts. Return external findings and recommendations for Codex review.

## Current changes and no automatic rollback

The current worktree is the audit subject. An undocumented change, stale hash, missing anchor or incomplete provenance is not by itself an application defect and is never a reason to revert working code.

- Preserve current changes and investigate their actual behavior and evidence.
- If a change is sound but its documentation is stale, recommend documentation/mapping maintenance in a later assignment, not rollback.
- If correctness cannot be established, record the precise evidence gap and needed verification. Uncertainty alone does not justify rollback.
- Recommend a code repair only for a concrete, supported defect; explain its trigger and impact. Prefer a bounded forward fix. Any actual repair or rollback requires a separate implementation assignment.
- Historical code is comparison evidence, not an automatically preferred implementation. Do not force the current implementation to match old documentation.
- This audit performs no repository edits or rollbacks, including for undocumented changes.

## Scope and restrictions

- Every repository file remains read-only: production code, tests, XML resources, build configuration, schemas, skills, documentation, routing JSON, attestations and published scans.
- Do not run source-scan publication, `--finalize`, historical generators, deterministic index generation, or any command that rewrites repository audit records.
- Do not commit, reset, restore files, clear storage/caches, run `clean`, install dependencies, or launch ARTEMIS/Graphify. User-owned skill changes and Graphify additions belong to another session and must be preserved.
- Put reports, scripts, calculations, logs and evidence in a timestamped external directory under `%TEMP%`.
- No production signing, store/release work, broad localization rewrite or broad device campaign is included.
- If another session changes relevant files, freeze the audit to the captured bytes and mark affected conclusions stale; never claim applicability to unreviewed replacements.

## Required reading

1. `AGENTS.md`, `llms.txt`, and `docs/agent-workflows.md`.
2. `.agents/subagents/ballistics-math-auditor.md`.
3. `docs/architecture/implementation-status.md`.
4. `docs/audits/math/index.md`, `inventory.md`, `report.md`, and `evidence.md`.
5. `docs/audits/math/source-scan-current.manifest.json`, `source-scan-current.md`, and `source-scan-routing.json`.
6. The applicable feature skill/contract for each reviewed batch, including ballistic-table, sniper-mode, target-analysis, shot-timer and hit-factor; data/settings/design-system skills where their boundaries matter.

Read referenced historical evidence only as needed to assess applicability. Historical statements are not automatically current behavior or scientific proof.

## Starting inventory

At plan creation the published inventory reports 464 sources:

| Disposition | Count |
| --- | ---: |
| MAPPED | 175 |
| REVIEW | 210 |
| EXCLUDED | 79 |

The 210 REVIEW entries currently comprise:

| Recorded reason | Count |
| --- | ---: |
| Route source hash/anchor mismatch; fresh review required | 197 |
| Unclassified current source; manual branch review required | 12 |
| Deleted; coverage cannot be inferred | 1 |

These are starting observations, not a fixed quota or 210 bugs. Rediscover actual rows from the JSON and reconcile any difference. A hash mismatch alone proves only changed bytes; a numeric token or passing build proves neither a physical defect nor correctness.

Creating this handoff adds a repository file after the last scan freeze. Therefore do not assume the old scan is globally fresh merely because source hashes match. Record this known status change separately; do not republish the scan to remove it.

## Phase 1: Pin the audit snapshot

1. Capture UTC timestamp, HEAD, full raw Git status, index/staged state, scan/manifest/routing hashes, and actual source/config/resource hashes externally.
2. Parse the manifest with a script and emit only selected fields. Do not dump the entire JSON or its encoded Git status into chat/log summaries.
3. Compare source and frozen input pins read-only. Distinguish source changes from unrelated status-only changes.
4. Export all REVIEW rows with exact path, current hash/read status, reason, prior route role/decision/IDs/anchors, prior reviewed hash, and evidence references.
5. Preserve a pinned copy or exact hash of each input used. Use explicit UTF-8 without BOM for new external text.

## Phase 2: Exhaustive triage of every REVIEW entry

Assign one primary audit classification per row while preserving the original disposition:

- `NONPHYSICAL_CHANGE`: evidence supports a presentation/wiring change with no changed physical formula, conversion, bound or physical statement in the reviewed scope.
- `PHYSICAL_OR_NUMERICAL_CHANGE`: current source changes a calculation, conversion, constant, model, bound, physical data or meaningful physical presentation.
- `EVIDENCE_GAP`: insufficient baseline, references, branch coverage or benchmark evidence to conclude.
- `UNCLASSIFIED_SOURCE`: current file needs an initial responsibility/branch review.
- `DELETED_OR_MOVED`: old path is gone; investigate replacement and caller coverage without assuming deletion removed the behavior.
- `MIXED`: both physical and nonphysical responsibilities require separate analysis.

Record classification confidence and evidence limits. A proposed routing decision is a recommendation, not an approval or repository change.

For each file:

1. Compare against the exact earlier reviewed source if those bytes are available. HEAD is not automatically the reviewed baseline. If the baseline cannot be reconstructed, say so.
2. Identify whether the source hash differs, anchors differ, or both. Relocated anchors do not establish semantic equivalence.
3. Read the current file's relevant branches and callers, not only changed lines. Any proposed whole-file review requires actual whole-file inspection; otherwise label it partial and retain the gap.
4. Trace units, data provenance and reachable use. Separate live calculations, physical labels/resources, persistence/configuration, tests, cosmetic presentation and dead/optional paths.
5. Retain known open findings and historical failures. Do not relabel them fixed based on a newer build or unrelated UI validation.
6. Reconcile the deleted entry: caller references, potential rename/replacement and remaining coverage. Missing source is not an exclusion proof.

Finish the full classification ledger before claiming completion. Sampling may support a limited progress report but not a completed 210-entry audit.

## Phase 3: Risk-ordered substantive review

Prioritize, without skipping lower-risk inventory rows:

1. Trajectory/drag/integration, sniper solutions, WEZ distributions and confidence/results calculations.
2. Units, canonical/display conversion boundaries, wind angles/directions, atmosphere/density altitude, truing and physical defaults/constants.
3. Target calibration/geometry/statistics, reticle subtensions/coordinates and RTL physical invariance.
4. Shot timing/audio sample-time math, countdown/time conversions and hit-factor scoring.
5. Profiles/settings/presets/import-export and physical-value preservation across storage or serialization.
6. Numeric editing, validation bounds, physical education/report/resource wording and value formatting.
7. Cosmetic UI/navigation/DI or infrastructure changes, verifying that they do not conceal physical responsibilities before proposing a nonmath classification.

For substantive mathematical paths inspect:

- Explicit input/output units, coordinate/sign conventions and conversion direction.
- Finite-value handling, supported ranges, zero/negative boundaries, overflow/precision and rounding.
- Formula/model assumptions and stated limitations; distinguish conformance to an existing simplified model from empirical physical accuracy.
- Validity of resource constants, units, defaults and physical claims. Formula-screen exclusions do not approve those aspects.
- Relevant branch/caller coverage and effect of cancellation or stale publication where it affects numerical results.

Do not invent accuracy guarantees, including an unsupported universal percentage tolerance. Do not treat deterministic agreement with the same implementation copied elsewhere as an independent benchmark.

## Phase 4: Evidence and optional read-only verification

Static review is the default. Existing named tests may run only where they answer a specific recorded audit question and the command will not alter tracked source/audit records. Use `run_test.ps1 -Plan` first, then an exact named class; never run unfiltered tests. No tests or fixtures may be added/edited in the repository.

If a helper/build step would modify repository-controlled files, do not run it; report the verification NOT_RUN. Capture actual incidental status changes instead of claiming an untouched worktree. Emulator/physical testing is not required by this audit.

For each independent numerical reference record:

- Primary source title/URL/version/date, or exact pinned reference dataset.
- Inputs, units, model assumptions, expected outputs and supported range.
- Absolute tolerance near zero and justified relative tolerance elsewhere.
- Executed command/tool/version, actual outputs, errors and result.

Use authoritative primary references for scientific assertions, and distinguish inference from direct source support. External independent calculations are permitted, but must not import an implementation and call its own output the expected answer. If no defensible reference exists, numerical accuracy remains NOT_RUN/EVIDENCE_GAP.

Retained tests are retained evidence, not fresh runs. Build/device PASS does not establish scientific PASS. Record static review, behavioral tests and scientific benchmarking as separate dimensions.

## Phase 5: Findings and recommendations

Each finding must include:

- Stable external finding ID, exact file/hash/symbol and line context.
- Concrete trigger/input, expected behavior with supporting reference, and observed/static consequence.
- Reachability, user impact, severity and confidence, each justified separately.
- Evidence files and execution status: `CONFIRMED_STATIC`, `REPRODUCED`, `POTENTIAL`, `EVIDENCE_GAP`, or `NOT_RUN` as applicable.
- Whether it is new, previously documented, contradicted by evidence, or not assessed.
- Recommended next action and owner: Codex implementation, Antigravity verification/evidence work, or qualified scientific/native/hardware reviewer.

A stale mapping is an audit gap, not automatically an application defect. Keep the list of confirmed defects separate from mapping-refresh candidates and unverified leads. Do not turn all REVIEW rows into findings of equal severity.

Stop a single hypothesis after three failed attempts and retain diagnostics. Continue independent inventory work rather than altering code or concealing an unresolved result.

## Deliverables

Create a timestamped external package containing:

- `summary.md`: exact scope/counts, examined versus unexamined rows, concrete findings, limits and prioritized next actions.
- `review-ledger.csv`: one row per discovered REVIEW entry, original disposition, hash/baseline, classification, inspected scope, evidence and recommended owner/action.
- `findings.md` and structured findings ledger separating defects, potential concerns and evidence gaps.
- `mapping-recommendations.csv`: proposed routing/anchor/evidence maintenance only; no applied approvals.
- `reference-ledger.csv`: primary references, datasets, assumptions and tolerances.
- `verification-ledger.csv`: fresh/retained/NOT_RUN test or reference results with raw evidence paths.
- `baseline/` and `final/`: source/input/Git/index pins plus preservation comparison.
- Supporting external scripts, calculations and raw logs, with instructions for reproduction.
- SHA-256/byte-length manifest excluding itself, and separately computed ZIP path/length/hash.

Do not put reports into the repository. If full review cannot be completed, deliver a truthful partial result with exact remaining rows and reasons; do not claim all entries were audited.

## Acceptance and handoff

Success means every discovered REVIEW row has a traceable audit disposition and honest evidence limits, the repository is preserved, and findings are actionable. It does **not** mean all rows become approved, REVIEW reaches zero, or scientific correctness is certified.

Return the package to Codex for HIGH review. Any later code fixes, mapping edits, attestations, documentation integration or scan publication require a separate assignment. Production/signing work remains deferred by the user.

```text
### [AGENT_HANDSHAKE_RESPONSE]
Agent: Antigravity / ballistics-math-auditor
Status: COMPLETED | INCOMPLETE | BLOCKED
Attempts: actual number
Files Touched: none in repository; external evidence directory
Verification: static review / exact named test / independent reference -> actual outcome or NOT_RUN (reason)
Summary: rows discovered/reviewed/remaining, confirmed findings versus evidence gaps, package path/hash, preservation result, ownership release
```
