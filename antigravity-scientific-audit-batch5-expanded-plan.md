# Antigravity: Expanded Batch 5 — 20 Files, Audit Only

## Objective and execution model

Audit the five remaining Ballistic Table and fifteen remaining Favorites/Profile REVIEW entries in one assignment. These 20 paths were checked against the Batch 4 master ledger: all exist and are TRIAGE_ONLY.

Use four internal stages and external progress checkpoints. **Continue between stages without requesting another user approval.** Deliver one final package for Codex HIGH review. If interrupted, resume from pinned checkpoints rather than repeating completed work. A reporting or environment issue should not prevent independent review of other files.

This larger batch reduces handoffs; it does not lower the evidence standard. Numerical, conversion and concurrency-heavy files require individual branch analysis. Related presentational files may share context but each needs its own inspected-scope/evidence row.

## Scope restrictions

Every repository file remains read-only: code, tests, resources, configuration, schemas, documentation, mappings, attestations, skills and scans. No fixes, rollback, automatic hash refresh, publication, commits, resets, restores, cache deletion or `clean`.

Preserve user-owned skills/Graphify changes. Do not run Graphify or ARTEMIS automatically. Production/signing work remains deferred. All audit artifacts, scripts and calculations go into a timestamped external directory.

Read `AGENTS.md`, `docs/agent-workflows.md`, `.agents/subagents/ballistics-math-auditor.md`, the earlier audit-only plans, and applicable skills/contracts:

- ballistic-table and favorites-profiles;
- data-layer, settings-prefs, design-system and MVI where those responsibilities are followed.

Historical code/documentation is evidence, not an automatically preferred implementation. An undocumented change is not a defect or rollback reason.

## Accepted starting checkpoint

- Batch 4 directory: `C:\Users\ikwos\AppData\Local\Temp\ballisticspec-scientific-batch4-20261025-180636`.
- ZIP length: 80,543 bytes.
- ZIP SHA-256: `84cc4a8c2c4135bb0d988b4f1865d4e5ae73d8ccb0ec3d167e216eb4d00822b6`.
- Master inventory: 210 unique REVIEW paths, **19 inspected with qualifications and 191 triage-only**.

Preserve prior packages unchanged. The five Ballistic Table files are the remaining REVIEW set in that feature, not the entire subsystem or solver scientific review.

## Phase 1: Carry-forward corrections and snapshot

Correct successor reports externally, without reopening old packages:

1. Impact drawing includes PPI calculation and screen-space MPI averaging; presentation is not synonymous with no mathematics.
2. Marker size has a four-pixel minimum and fallback radius; universal caliber-accurate rendering is not established.
3. Overlay thresholds mix units: 64/120 dp are converted to pixels; loupe radius/margin are 130/24 raw pixels. Describe actual source branches rather than universal touch accuracy.
4. Scanner Back interception and acquisition-token/lease paths are static observations, not universal lifecycle/security/cleanup proof.
5. AR-15/no-riser rotation selection exists in code. Its physical correctness for every model, or universal scope CCW-to-raise behavior, is not independently established.
6. Withdraw unsupported quantitative lens-distortion estimates such as 1–3%; retain the empirical optical-calibration gap.
7. Retained TargetAnalysisViewModelTest: 27 PASS, 3.219 seconds, timestamp `2026-10-23T05:51:24.206Z`; point-in-time software evidence, not a fresh run.
8. Matching status captures establish bounded preservation, not unchanged bytes for every dirty file.

Retain all earlier corrections: synthetic logs are not execution captures, retained reports keep their own identity, DA tests have sampled consistency scope, APP-05 device/IME/cursor limitations remain open, and migration/bisection concerns are withdrawn.

Capture current source bytes/hashes, audit inputs, HEAD, raw status, index/staged state externally. Verify the 20 rows are still distinct remaining REVIEW entries. Report differences before extending prior conclusions; do not silently substitute files.

## Phase 2: Four internal review stages

Paths below are relative to the repository root. Pin complete paths in the delivered ledger.

### Stage A — Ballistic Table: five files

Prefix: `feature/ballistics/impl/src/main/java/com/eli/ballisticspec/ui/ballistics/`

1. `BallisticTableViewModel.kt`
2. `BallisticTableState.kt`
3. `BallisticTableScreen.kt`
4. `BallisticTableExporter.kt`
5. `components/BallisticTableHeader.kt`

Review actual state contracts, displayed/canonical units, input validation, unit synchronization, calculation generations/cancellation and stale publication, row/range/step generation, and error recovery. Determine which computations are local versus delegated to the solver.

Inspect the screen's numeric-draft and expanded-card lifetime across result changes, table columns/labels and rendering boundaries. Discover actual export formats, values, precision, units and page/column behavior rather than assuming CSV/PDF support. `BallisticTableHeader` is navigation/share-menu chrome, not a sticky sorting header.

Do not call the solver scientifically validated because a caller supplies sensible units or a table/export renders. Pin already-MAPPED solver code only as supporting context when needed.

### Stage B — Profile state, operations and image ownership: five files

Prefix: `feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/`

6. `AddEditProfileUiState.kt`
7. `AddEditProfileViewModel.kt`
8. `ProfileFormOperationOwnership.kt`
9. `AddProfileScreen.kt`
10. `util/ProfileImageLaunchers.kt`

Trace load/edit/save/delete/active-profile operations actually present, canonical field ownership, validation, title policy delegation, cancellation and operation identity, partial failure/retry behavior, and image URI/token/lease lifetime. Follow data interfaces without assuming transactionality or rollback guarantees.

The user's accepted failure policy is to report partial-save failure and allow safe retry using existing stores; do not assume atomic cross-store rollback is required. The app has no production users and legacy database disposal was authorized. Do not revive obsolete migration-preservation requirements.

Separate form state and UI retention from durable database evidence. Source ownership/cleanup delegation does not establish observed file or descriptor cleanup. Record actual caller boundaries and limits.

### Stage C — Unit editors and ballistic fields: five files

Use the same Favorites prefix:

11. `util/ProfileBulletWeightEditor.kt`
12. `util/ProfileBulletDimensionEditor.kt`
13. `util/ProfileEnvironmentUnitEditor.kt`
14. `components/BallisticAmmunitionBallisticsSection.kt`
15. `components/BallisticDistanceSection.kt`

Inspect conversions in each direction, canonical storage units, display units/precision, finite/nonfinite handling, intermediate drafts, range enforcement, unit changes and external resets. Follow the actual grain/gram, inch/mm, distance and environment contracts rather than inferring canonical units from variable names.

Read caller validation and save gating, including incomplete/out-of-range drafts. Separate formatting and model self-consistency from independently benchmarked physical accuracy. Preserve the String-input/APP-05 limitations; do not infer perfect cursor/IME behavior.

For unit constants, use actual source values and precise primary references only where accessed. Do not invent tolerances or treat a copied implementation as an independent reference.

### Stage D — Remaining profile presentation and physical wording: five files

Use the same Favorites prefix:

16. `components/BallisticFirearmPlatformSection.kt`
17. `components/BallisticNotesSection.kt`
18. `components/BallisticOpticsMountingSection.kt`
19. `components/BallisticSectionExplanationBottomSheet.kt`
20. `components/BallisticSniperZeroSection.kt`

Inspect actual controls, callbacks, units, bounds/defaults, physical labels and explanatory claims. Determine whether each file is cosmetic, physically meaningful or mixed from its current branches and callers. A notes component may be primarily nonphysical; prove that bounded responsibility rather than assigning the label automatically.

Do not assume sight height, twist, zeroing, mounting or other physical behavior is correctly described merely because the resource exists. Check argument/unit context and reachable use. Structural resource parity does not establish physical wording or native-language correctness.

## Internal checkpoint protocol

After each five-file stage, save an external checkpoint with:

- Completed file hashes and individual review scope.
- Branch/caller evidence, findings and unresolved questions.
- Updated master-ledger counts and next-stage queue.
- Relevant reference/test provenance and a preservation/status observation.

Continue automatically to the next stage. No intermediate user response is required. If a source changes, mark the affected review stale and continue independent pinned work. If a hypothesis fails three times, stop that hypothesis and retain diagnostics; do not stall unrelated rows.

If session limits prevent completion, deliver the exact partial checkpoint and remaining queue. Never mark unfinished files whole-file reviewed to satisfy the 20-file target.

## Evidence standard for every file

Each row requires exact source path/hash/size; actual inspected symbols/branches and caller context; physical/nonphysical responsibilities; units/guards/side effects where relevant; evidence references; limitations and recommended action.

- Whole-file status requires actual complete responsibility/branch inspection. Otherwise mark PARTIAL_REVIEW.
- Exact historical reviewed bytes must match their historical hash. If unavailable, label the work fresh static inspection, not historical equivalence.
- Shared context is encouraged, but filename/token heuristics, matching anchors, compilation and key parity cannot substitute for inspection.
- Distinguish a concrete defect, potential concern, known limitation and absent evidence. State trigger, consequence, reachability, impact and confidence separately.
- No universal accuracy, race-free, persistence, security, hardware or accessibility guarantees from static review alone.
- Standards/books are candidate references unless precise accessed material supports the conclusion. Independent calculations need declared inputs/outputs/units and justified tolerances.

## Optional verification

No broad build, device, localization or hardware campaign is required. Existing named tests may run only to answer a specific recorded question, without editing tests/fixtures/configuration or repository-controlled outputs.

Inspect `run_test.ps1 -Plan` and use the exact discovered class/module/kind; never unfiltered tests. For fresh execution archive actual command, UTC start/end, native exit, unmodified stdout/stderr and JUnit bytes. Never generate substitute PASS logs. Copied XML remains retained evidence with its own source/hash/timestamp and applicability limits.

If tools would rewrite repository-controlled files or prerequisites are missing, record NOT_RUN. Do not install dependencies or clear caches. Record incidental status changes honestly without automatic restores. Passing tests establish their tested scope, not full scientific correctness.

## Accounting and final delivery

Preserve all 210 unique master rows. If all 20 assigned rows receive the intended inspection, accounting becomes **39 inspected with qualifications and 171 triage-only**. Derive actual totals; keep partial and stale inspections visible. Supporting code, test files and already-MAPPED sources do not increase the reviewed REVIEW count.

Deliver one timestamped external directory/ZIP containing:

- Carry-forward corrections and qualified executive summary.
- Four internal stage checkpoints and all 20 individual source/evidence rows.
- Detailed per-file review for numerical/concurrency-heavy files; grouped context for related presentation files with individual scope/results.
- Updated master/findings/reference/verification ledgers and exact remaining queue.
- Genuine retained/fresh evidence, external calculations and reproduction instructions where used.
- Baseline/final source/input/Git/index comparison with a precise preservation claim.
- Next larger batch proposal selected from actual remaining triage-only REVIEW rows.
- File SHA-256/byte-length manifest excluding itself; separate ZIP path/length/SHA-256.
- Explicit writer and Gradle ownership release.

Return the complete or truthful partial batch to Codex HIGH review. No code fix, rollback, mapping/attestation refresh, repository-documentation integration or scan publication is authorized.

```text
### [AGENT_HANDSHAKE_RESPONSE]
Agent: Antigravity / ballistics-math-auditor
Status: COMPLETED | INCOMPLETE | BLOCKED
Scope: expanded 20-file Ballistic Table/Favorites boundary audit, not full scientific certification
Attempts: actual number
Files Touched: none in repository; external evidence directory
Verification: exact inspection / retained report / fresh named test / independent comparison -> actual outcome or NOT_RUN
Summary: stages completed, inspected/partial/stale/triage counts, findings and limits, package path/hash, preservation scope, ownership release
```
