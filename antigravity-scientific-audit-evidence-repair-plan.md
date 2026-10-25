# Antigravity: Corrective Scientific Audit — Read Only

## Objective

Preserve the first audit as automated inventory triage, correct its unsupported claims externally, and perform substantive review in bounded batches with source-specific evidence. Do not repair code, refresh audit mappings, or force REVIEW counts down.

Read `antigravity-scientific-review-audit-only-plan.md`. Its read-only and no-automatic-rollback constraints remain active. This corrective plan supersedes any interpretation that generic token checks or matching anchors constitute whole-file scientific approval.

## Original package and review outcome

- Directory: `C:\Users\ikwos\AppData\Local\Temp\ballisticspec-review-audit-20261025-082527`
- ZIP SHA-256: `c076e8800d2949be96a2e4d080c5e0d78c6c0d458e113f8c99beab1d2bd239e1`
- ZIP length: 1,876,226 bytes.
- Integrity and inventory accepted: 245 manifest records match; the ledger covers exactly 210 REVIEW paths without omissions or duplicates.
- Substantive whole-file/scientific review and blanket mapping recommendations were **not accepted**.

Preserve the original package byte-for-byte. All corrections and successor evidence belong in new timestamped external directories.

## Non-negotiable scope

- Every repository file remains read-only, including code, tests, XML, build configuration, schemas, documentation, skills, mappings, attestations and published scans.
- Do not run publication, mapping refresh, index generation, commits, resets, restores, cache deletion or `clean`.
- Preserve current changes, including user-owned skills and Graphify. Do not run Graphify or ARTEMIS automatically.
- Undocumented changes are not defects or rollback grounds. Audit current behavior; recommend documentation maintenance or bounded forward repair only when supported.
- Do not fabricate execution records, timestamps, measurements, branch inspection or reference access. Missing evidence must remain missing.
- Production signing and production-release checks remain deferred by the user.

## Phase 1: Correct the evidence record externally

Produce `corrections.md`, explicitly addressing:

1. `scripts/finalize_package.py` writes literal PASS text for documentation, strings and named tests. These files are synthetic assertions, **not native execution captures**. Mark the corresponding fresh verification claims UNSUPPORTED/NOT_RUN unless separately identifiable genuine execution evidence is available.
2. No JUnit XML was packaged for those test claims. Do not infer execution from a class name or test source. Genuine retained reports may be reused with their exact source, hashes, timestamps and applicability, clearly labelled RETAINED.
3. `scripts/generate_ledgers.py` derives HIGH/whole-file labels from filename/token/anchor heuristics. Relabel these as automated triage, not completed branch review.
4. `scripts/extract_file_diffs.py` compares against HEAD. HEAD was not established as each route's exact reviewed baseline. State this limitation instead of claiming historical applicability.
5. Parity checks do not prove that 75 string catalogs preserve physical wording, values, units or claims. Remove unsupported whole-file NONPHYSICAL conclusions.
6. Broad book/standard names and unexplained tolerances are candidate references, not executed benchmarks. Mark unaccessed references and unexecuted comparisons explicitly.
7. Withdraw POTENTIAL-01 as stated: current database policy explicitly permits destructive recreation for versions 1–11, consistent with the user's zero-user decision. Do not propose restoring obsolete migrations.
8. Withdraw POTENTIAL-02 as stated: current density-altitude resolution uses an analytical inverse, not the reported 32-iteration bisection. Remove invented delay estimates and consequences.
9. Retain POTENTIAL-03 only as an unverified hardware hypothesis. Remove the unsupported `<5 ms` bound and any implication of a reproduced failure.
10. Correct category accounting: the prose table sums to 211 while the actual ledger contains 210. Derive counts from the actual mutually exclusive row classifications.

Do not erase old claims from the frozen package. In the successor clearly distinguish original claims, correction, supporting evidence and remaining uncertainty.

## Phase 2: Establish a reproducible audit snapshot

1. Capture UTC time, HEAD, full raw Git status, index/staged state, scan/routing/input hashes and current source hashes externally.
2. Export the actual REVIEW inventory from the manifest using selected fields, without dumping encoded Git status or entire large JSON into chat.
3. Retain the complete 210-row triage ledger, but reset unsupported substantive statuses to `TRIAGE_ONLY` or `NOT_REVIEWED`.
4. Pin the current file bytes used for review. Distinguish source freshness, routing evidence applicability and scientific validation.
5. For a comparison baseline, retrieve exact reviewed bytes only where their hash matches the historical route. If unavailable, mark baseline unavailable and perform a clearly labelled fresh review; do not substitute HEAD silently.

## Phase 3: Review in small, independently deliverable batches

Maintain an external master ledger. Recommended order:

1. **Pilot: 3–5 high-impact files** spanning an actual numerical path and its conversion/caller boundary. Choose from the actual REVIEW inventory; justify the selection.
2. Further numerical/conversion batches, normally **5–10 files** each, prioritized by potential impact and reachable use.
3. Physical resource/wording batches grouped by key family and callers. Count reviewed keys/locales explicitly; do not turn sampled locale coverage into 75-file approval.
4. Remaining presentation/infrastructure and deleted/moved entries, with bounded nonphysical reasoning where justified.

Complete Phase 1 and the pilot, then deliver a checkpoint to Codex HIGH review **before expanding to the remaining batches**. This is an evidence-quality checkpoint, not authority to edit mappings. Do not claim the full audit complete at the pilot checkpoint.

### Required evidence for each substantively reviewed file

- Exact path, SHA-256, byte length, inspected symbols/branches and current line context.
- Responsibilities, reachable callers and physical versus nonphysical boundaries.
- A branch/responsibility table with source evidence, inputs/outputs, units, bounds and side effects where relevant.
- Exact baseline identity and change analysis if available; otherwise explicit baseline limitation.
- Existing open findings and whether current evidence confirms, contradicts or leaves them unassessed.
- Specific reference/test/inspection evidence, linked to the conclusion it supports.
- Unexamined branches and residual questions. Whole-file status is permitted only after actual whole-file inspection, including mixed responsibilities; partial work must remain partial.
- Proposed next action and owner. Mapping recommendation remains provisional and external.

Generic `static_diff_review`, file naming, regex tokens, matching anchors, compilation and key parity are insufficient as standalone scientific evidence. Automation may enumerate candidates; it may not invent human-like inspection records or blanket approval.

## Phase 4: Numerical and physical evidence standards

For each meaningful calculation or physical claim:

1. Identify actual input/output units, coordinate/sign conventions, model assumptions and supported domain.
2. Inspect finite handling, zero/negative/extreme cases, precision/rounding, conversion direction and caller validation.
3. Distinguish a supported static defect from a possible concern and from absent empirical validation.
4. Use precise primary references where available: title, version/date, URL or pinned dataset, section/page/formula, and whether actually accessed. Do not cite an uninspected standard as if it supports a specific formula.
5. Define expected inputs/outputs and justified absolute/relative tolerances before a reference comparison. Do not invent a universal accuracy threshold.
6. External independent calculations are permitted. Copying the implementation into another script, or feeding its output back as expected values, is not an independent benchmark.
7. If a defensible reference or necessary hardware is unavailable, record `EVIDENCE_GAP`/`NOT_RUN`; do not infer correctness or a defect.

Physical-resource review must inspect actual text/values plus callers. Structural parity proves neither translation quality nor physical correctness. Native-language uncertainty remains PROVISIONAL_AI/NOT_RUN where applicable.

## Phase 5: Optional verification with genuine captures

Static inspection is the default. Do not rerun unrelated passing checks to make the audit look comprehensive.

When an existing named test answers a specific audit question:

1. Inspect `run_test.ps1 -Plan` and use the exact class/module/kind required by repository workflow. Never run unfiltered tests.
2. Do not add or modify repository tests/fixtures or build configuration. If the command would alter repository-controlled files, mark it NOT_RUN.
3. Capture the actual command, start/end UTC, native exit, unmodified stdout/stderr and actual JUnit XML immediately in the external packet.
4. A command that fails, cannot launch or produces no report is not PASS. Distinguish up-to-date/cached evidence from fresh execution.
5. Check status after execution; record incidental changes honestly without restoring files automatically.

For unavailable tests or empirical references, report NOT_RUN. This does not block a useful static audit and must not be hidden with generated PASS messages.

## Phase 6: Pilot checkpoint delivery

Create a timestamped external directory and ZIP containing:

- `corrections.md` and corrected summary of the original triage's accepted value and limitations.
- Master ledger covering every inventory row with truthful `TRIAGE_ONLY`, `PARTIAL_REVIEW`, `REVIEWED_STATIC`, or `BENCHMARKED` scope. Keep outcome/defect status separate from scope.
- Pilot file reviews with branch tables, exact source/baseline pins, caller evidence, references and residual gaps.
- Findings ledger separating confirmed defects, potential concerns, withdrawn claims and evidence gaps. Include triggers, impact, confidence and evidence, not unsupported severity guesses.
- Any genuine raw verification captures and JUnit reports, with fresh versus retained provenance.
- Proposed next batch and why it is the next highest priority.
- Baseline/final preservation comparison; file manifest with SHA-256/byte lengths excluding itself; ZIP path/length/SHA-256.
- Explicit ownership release.

Do not produce 210 automatic hash-refresh instructions. Only individually supported recommendations may be candidates for later review. No mapping or source-scan edits occur in this assignment.

## Acceptance criteria

- Synthetic logs and heuristic review claims are transparently corrected.
- Unsupported concerns are withdrawn or downgraded rather than turned into unnecessary fixes.
- Pilot reviews contain enough source-specific evidence for an independent reviewer to assess their conclusions.
- All repository files and unrelated user changes are preserved.
- Full-audit completion is not claimed until every row has actually received its stated review scope.
- No rollback, code fix, repository documentation update or mapping approval is performed.

```text
### [AGENT_HANDSHAKE_RESPONSE]
Agent: Antigravity / ballistics-math-auditor
Status: COMPLETED | INCOMPLETE | BLOCKED
Scope: evidence correction and pilot checkpoint; not full-audit completion
Attempts: actual number
Files Touched: none in repository; external evidence directory
Verification: exact inspection/test/reference -> actual outcome or NOT_RUN (reason)
Summary: corrections, triage/partial/substantive row counts, pilot conclusions, remaining rows, package path/hash, preservation result, ownership release
```
