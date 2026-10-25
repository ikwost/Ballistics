# Antigravity: Scientific Audit Batch 4 — Target Analysis Boundaries

## Objective and authority

Audit five remaining Target Analysis REVIEW entries as rendering, gesture-delegation, statistics-presentation, screen-orchestration and image-acquisition boundaries. Inspect where calculations actually live; do not assume these UI files implement calibration or statistical algorithms.

**Audit only: every repository file remains read-only.** No code/test/resource/config/schema/documentation changes, mapping refreshes, attestations, scan publication, rollback, commits, resets, restores, cache deletion or `clean`. Preserve all user changes, including skills and Graphify. Do not launch Graphify or ARTEMIS automatically. Production/signing work remains deferred.

Use a timestamped external evidence directory. Read:

- `AGENTS.md`, `docs/agent-workflows.md`, `.agents/subagents/ballistics-math-auditor.md`.
- `.agents/skills/target-analysis/SKILL.md`, `docs/features/target-analysis.md`.
- Applicable design-system, data-layer and MVI skills/contracts for boundaries actually followed.
- Earlier audit-only plans, particularly `antigravity-scientific-audit-batch3-plan.md`.

## Accepted checkpoint

- Batch 3 directory: `C:\Users\ikwos\AppData\Local\Temp\ballisticspec-scientific-batch3-20261025-194110`.
- ZIP length: 71,929 bytes.
- ZIP SHA-256: `a78f8bda2951a55761c618987b82fdf185a8f2b001bc87c38f2bb3631aa4f349`.
- Inventory: 210 unique REVIEW paths; **14 inspected with qualifications, 196 triage-only**. APP-05 remains partially addressed.
- Batch 3 is accepted as static software-boundary inspection, not physical acoustic certification.

Preserve all earlier packages unchanged. Do not turn qualified static inspection into blanket scientific approval.

## Phase 1: Carry-forward corrections

Create `carry-forward-corrections.md` and correct the successor summaries/ledgers:

1. Audio capture is mono only; remove stereo-fallback/downmix claims.
2. Fallback probes are conditional, at most 32: rates are deduplicated and UNPROCESSED is optional. Do not claim every run executes exactly 32 combinations.
3. BOOTTIME hardware timestamps and sample-count fallback exist. Buffer sizing alone does not guarantee two hardware bursts or prevent HAL underruns.
4. Detector discontinuity handling follows epoch, sample-rate and explicit frame-position changes; withdraw the claimed `>1.5× chunk-duration` timestamp-gap rule.
5. DC/TKEO/CFAR and state-machine observations do not prove real-world clap/rack rejection or a universal sub-50 Hz cutoff.
6. Par-tone capture continuity and owned draft-saving paths do not prove rulebook compliance or universal lifecycle/persistence success.
7. A 40 ms ticker/state separation does not establish jank prevention.
8. Permission coordinator defines the Saver for hints; screen wiring owns saveable/lifecycle/launcher integration. Qualify untested OEM behavior.
9. Treat USPSA/IPSC/AOSP attribution as unverified where precise accessed references do not support the claimed guarantee.
10. Retained `ShotDetectorContinuityTest` evidence: 20 PASS, 0.21 seconds, timestamp `2026-10-25T06:37:51.513Z`; not evidence of a fresh invocation or microphone accuracy.
11. Equal raw status and matching five-file hashes establish bounded preservation, not byte-for-byte preservation of every dirty file.

Keep previous corrections intact, including withdrawn migration/bisection concerns, corrected WEZ metadata, retained-versus-fresh distinctions, sampled DA consistency and APP-05 limitations. No separate correction cycle or test rerun is required before this batch.

## Phase 2: Pin the snapshot and five rows

Verify current existence, hashes and triage-only REVIEW membership for:

1. `feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/canvas/TargetShotImpactDrawer.kt`
2. `feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/canvas/TargetCanvasOverlay.kt`
3. `feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/TargetGroupStatsCard.kt`
4. `feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/TargetAnalysisScreen.kt`
5. `feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/util/TargetImageLaunchers.kt`

Capture source bytes/hashes, input/scan/routing hashes, HEAD, raw status, index and staged state externally. If any row moved, changed classification or was already substantively inspected, report that before changing scope. Do not silently substitute files.

If exact historical reviewed bytes cannot be identified by their recorded hash, state that baseline limitation. HEAD is not automatically the reviewed baseline. Audit current bytes as fresh static inspection, not proof of historical equivalence.

## Phase 3: Source-specific inspection

Inspect complete files and relevant callers. For each file record a branch/responsibility table with exact symbol/line context, inputs/outputs, coordinate spaces/units, guards, side effects, evidence, unexamined branches and residual questions.

### TargetShotImpactDrawer: impact rendering

- Identify actual inputs, image versus screen/display coordinates, scaling, marker radius, selection and ordering.
- Trace where physical shot positions become drawing positions; inspect sign, translation, zoom/pan and finite/bounds assumptions where owned here.
- Inspect overlapping impacts, highlighting and accessibility/visual indicators actually implemented.
- Distinguish marker rendering from physical dispersion calculation or hit-test accuracy. Do not infer measurement accuracy from visual alignment alone.

### TargetCanvasOverlay: overlay and gesture delegation

- Enumerate modes, calibration/aim/impact/selection overlays and their actual callbacks.
- Trace gesture offsets through transform helpers and determine where conversion, clamping and hit-testing live.
- Inspect mode/dirty-state preservation, stale callbacks and gesture cancellation where this file owns them.
- Separate RTL text/layout from physical image coordinates; identify evidence for unmirrored target geometry without assuming device validation.
- Mark genuine multipointer behavior NOT_RUN unless actual relevant execution evidence exists. A one-finger swipe is not pinch evidence.

### TargetGroupStatsCard: statistics presentation

- Identify each displayed statistic, source model field, physical unit, conversion and formatting rule.
- Trace empty/single/multiple-hit behavior, zero/nonfinite values, rounding and any inferred estimates.
- Follow calculators only as needed to establish where the displayed numbers originate. Do not certify standard deviation, group size or confidence formulas merely because the UI formats them.
- Inspect relevant localized labels and their caller arguments; structural parity alone does not establish physical wording or translation accuracy.

### TargetAnalysisScreen: screen orchestration

- Enumerate state-to-UI branches, actions, mode transitions, dialogs, loading/error flows and resource ownership.
- Trace capture/import/crop result publication and current-image identity, including stale result/cancellation guards in supporting owners where necessary.
- Identify which values are held locally versus provided by the ViewModel and how callbacks preserve target mode/dirty state.
- Distinguish observed restoration from guarantees about drafts, process death, navigation or persistence. Source observations are not device lifecycle proof.

### TargetImageLaunchers: acquisition authority and lifecycle

- Identify repository interface boundaries, camera/picker/scanner contracts, URI creation/permissions and launcher callbacks.
- Trace pending capture identity, duplicate/late callbacks, cancellation, error and successful publication branches.
- Inspect temporary-image ownership, leases/cleanup delegation and fallback paths; distinguish owning cleanup from proving file/descriptor cleanup on a device.
- Verify actual FileProvider authority/path relationships through read-only supporting context if needed. Do not alter permission, storage or manifest configuration.
- Do not bypass sandbox restrictions, clear storage or copy a live main database to manufacture verification evidence.

## Phase 4: Evidence and optional verification

Static inspection is the default. Supporting calculators/helpers/models may be followed and pinned as context, but do not count already-MAPPED or unassigned context files as new REVIEW progress.

- Separate static source behavior, software test results, rendered UI/gesture observations and empirical physical accuracy.
- Existing retained reports require exact report bytes/hash, timestamp, module/source and applicability. A copied report does not establish fresh execution or a native wrapper exit.
- A fresh existing named test is permitted only for a concrete recorded question. Inspect `run_test.ps1 -Plan`, then use the exact class/module/kind. No unfiltered tests, new fixtures or repository edits.
- Capture actual command, UTC start/end, native exit, unmodified stdout/stderr and JUnit reports externally. Never generate substitute PASS logs or claimed timings.
- If a tool would rewrite repository-controlled files, mark NOT_RUN. Record incidental status changes honestly without automatic restoration.
- No broad build, emulator, image or hardware campaign is required by this audit. Do not install dependencies or system images automatically.
- Scientific comparisons require an actually accessed primary reference, explicit model/units/inputs/outputs and justified tolerance. Internal consistency, a screenshot and an independently validated physical measurement are different evidence types.

No new application defect should be claimed solely because documentation is missing or a hash changed. Conversely, no source file is scientifically approved solely because a test passes or an anchor exists.

## Phase 5: Findings and ledger accounting

For each concern identify exact source/hash/symbol, trigger, expected behavior/contract, actual consequence, reachability, impact, confidence and evidence status. Separate confirmed defects, potential concerns, known limits, evidence gaps and withdrawn claims.

Retain all 210 unique master rows. If all five new rows receive their full claimed static scope, expected accounting is **19 inspected with qualifications and 191 triage-only**. Derive actual counts; partial review remains partial, and context/test files do not inflate the total.

Keep inspection scope separate from correctness outcome. Do not claim universal numerical/physical correctness, perfect accessibility, flawless lifecycle behavior or whole-file completion while branches remain unexamined.

Any routing recommendations remain external and provisional. No applied mapping/attestation or automatic rollback follows from this audit. Code or documentation maintenance can be recommended as a separate future assignment.

## Phase 6: External checkpoint delivery

Create a new timestamped directory/ZIP containing:

- Carry-forward corrections and qualified executive summary.
- Five source reviews with pinned identities, branch/caller/coordinate/ownership tables and residual questions.
- Updated 210-row master ledger and derived counts; findings/reference/verification ledgers.
- Genuine retained/fresh evidence, clearly distinguished, and external independent calculations if used.
- Baseline/final preservation comparison, with exact scope and any incidental changes.
- Proposed next batch selected from actual remaining triage-only REVIEW rows, including exact paths and selection rationale.
- File SHA-256/byte-length manifest excluding itself; separately computed ZIP path/length/SHA-256.
- Explicit writer/Gradle ownership release.

Return this checkpoint for Codex HIGH review before extending the audit. No repository documentation, code, mapping or source-scan changes are authorized.

```text
### [AGENT_HANDSHAKE_RESPONSE]
Agent: Antigravity / ballistics-math-auditor
Status: COMPLETED | INCOMPLETE | BLOCKED
Scope: five-file Target Analysis boundary audit, not physical calibration/statistical certification
Attempts: actual number
Files Touched: none in repository; external evidence directory
Verification: exact inspection / retained report / fresh named test / independent comparison -> actual outcome or NOT_RUN
Summary: corrections, inspected/partial/triage counts, findings and limits, package path/hash, preservation scope, ownership release
```
