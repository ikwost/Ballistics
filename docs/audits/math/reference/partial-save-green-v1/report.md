---
type: Audit Report
title: Qualified partial-save and retry checkpoint
description: Records bounded partial-write recovery repairs, source-version-qualified focused passes and two separately retained protection failures.
tags: [audit, settings, profiles, evidence]
sources:
  - resource: native-archive-verification.json
  - resource: qualified-failures.json
  - resource: parent-review-provenance.json
  - resource: pre-authority-archive.json
  - resource: historical-index-search.json
  - resource: ../partial-save-settings-red-v1/report.md
  - resource: ../favorites-constructor-compat-v1/constructor-report.md
  - resource: ../../../../agent-workflows.md
status: stable
---

# Qualified partial-save and retry checkpoint

This packet is `COMPLETE_QUALIFIED_PARTIAL_SAVE_CHECKPOINT`. Focused tests provide45 unique passing cases qualified across source versions. The22 named protection classes finish with248 cases:246 PASS,2 raw FAIL, zero errors or skips. **This is not full GREEN.** Both raw failures remain visible and have separate dispositions below; documentation or archive success does not convert either native result to PASS.

The accepted behavior reports partial write failure and allows safe retry through existing stores without rollback. Settings, Target, Shot Timer and Favorites callers handle the relevant results, including nested Save/Delete paths. The repair keeps stable form identity for retry, enables retry Save, consumes owned success before navigation callbacks, continues empty initialization and serializes pending unrelated deletions. Existing `SelectActiveProfileUseCase` NonCancellable coordination and lifetime behavior remain. The Room save adapter narrowly rethrows coroutine cancellation. Global velocity conversion preflights finite representability before writes, respects each stored velocity tag and retains existing Float formatting, including valid `304.80002`. No new physical bounds, cross-store atomic transaction or durable ownership claim is supplied.

The later delete-retry edge stores immutable observed active identity, including a separate known flag for observed null; it checks ownership before overwriting the snapshot and refreshes it after a selection error. Cancellation still propagates. This bounds sequential intervening selection/clear snapshots. It does not solve same-ID reselection, every null-to-nonnull race, global concurrent ownership or durable ownership across process death.

| Native evidence group | Cases and result | Qualification |
| :--- | :--- | :--- |
| Initial focused repair | 40 PASS | Earlier candidate source versions; original Room attempts retained separately |
| Delete edge RED | 5:3 FAIL,2 controls PASS | Regression-first edge assertions |
| Edge GREEN and impacted reruns | 12 PASS | Edge5 plus selection4/delete2/pending1 at current candidate |
| Complete protection | 248:246 PASS,2 raw FAIL | All22 classes completed; no errors/skips |

The initial40 and later12 produce52 successful focused executions with7 reruns, hence45 unique cases. For current applicability,33 unaffected initial cases are retained alongside12 current edge/impacted cases. This is **not45 cases executed at one final source snapshot**. [Per-attempt archive records](native-archive-verification.json) disclose historical/current source differences. The five delete-edge assertions are byte-exact between RED and GREEN. [Current owned source pins](implementation-source-pins-prepared4.json) bind33 files:22 modified inherited sources/tests plus11 new sources/tests. The current protection preparation separately pins827 source/build/test inputs, all matching at this freeze.

The Room cancellation run's first failure is INVALID_FIXTURE: its strict DAO mock omitted the flow constructor dependency. The second is INVALID_ORACLE: a new exception-reference identity assertion conflicted with coroutine stack recovery. The third passes the original cancellation message and verifies the DAO save interaction. All three native captures, source versions and preparation records remain retained; neither invalid attempt is counted as repaired production behavior. Capture wrapper completion is separate from actual native runner outcome.

The [qualified failure record](qualified-failures.json) retains these exact fresh native failures:

- `ProfileInitializationSaveEligibilityTest`:8 cases,1 raw failure, `saveBeforeAnyAcceptedInitializationRejectsWithoutDefaultProfileEffects`. Its disposition is WITHDRAWN_POLICY_ORACLE under the frozen [constructor compatibility decision](../favorites-constructor-compat-v1/constructor-report.md): default constructor readiness is true. The separate current positive constructor regression passes1/1. The withdrawn assertion, source and failed output remain unchanged; this classification does not recode the raw native suite as passing.
- `ProfileImageCleanupLivenessTest`:5 cases,1 raw failure, `alreadyStartedSuspendedDeletionCannotCompleteAfterBSelectsX`. This is KNOWN_OPEN_STARTED_DELETE_FAILURE / UNRESOLVED_API_LIMITATION. It is **not withdrawn and not PASS**. The unchanged before-call cleanup guards cannot revoke already-started IO through the old repository API. Actual UI reuse of that exact URI and a real disk-unlink race remain unproved. No new deletion API or concurrent/durable ownership repair is claimed.

[Parent provenance](parent-review-provenance.json) records the HIGH review's approval of those separate qualifications; original mailbox bytes are UNAVAILABLE. User policy now uses HIGH planning/review and MEDIUM execution for feature tasks; this documentation phase uses the retained doc-maintainer context under thread limits. Reported source review and software protection do not establish science, hardware or performance acceptance.

[Native/archive verification](native-archive-verification.json) checks all41 retained captures: exact ZIP inventories and source payloads, native XML identities/counts/timestamps, extracted system text, native exits, pre/post source equality, per-run outside-leaf inventories and closed runner-stream pins. Source archives retain the exact historical versions rather than claiming every old capture tested current sources. Full Gradle streams are UNAVAILABLE through the normal runner. SYSTEMTEMP directories are retained; live-temp reread is NOT_RUN, and `copy_matches_temp` remains the capture-process observation. No native test, shared helper test or strings test was rerun during documentation work; no shared helper or resource changed.

The frozen [RED packet](../partial-save-settings-red-v1/report.md) remains immutable, manifest SHA256 `BB450B791FE3368E8781BEDE6B994CF0CE644BB1E2C214503401AC3DA062742E`,389 records including381 owned and8 historical external identities. Its original18 genuine policy failures, compatibility controls and corrected invalid Float oracle remain preserved. Current test changes do not rewrite old external freeze identities. The implementation's prior preservation records separately retain390 RED artifact/test pins. Earlier GREEN captures and helpers also remain byte-exact; only new records were added in this documentation phase.

Before any index or authority mutation, the [pre-authority physical archive](pre-authority-archive.json) captured590 exact files: current matrix JSON/Markdown, all249 matrix inputs, routing, current source pair, both matrix tools, both v1 review manifests, their pinned chronological documents/indexes and approval receipt, plus existing archival resolution contracts and raw archives. All249 matrix input pins matched at capture. Every ZIP entry has an exact repository path, size and hash; the archive was reread and verified. This preserves physical current bytes independently of logical original raw identities.

The old matrix still has110 case IDs and446 routes, while the parent preflight records current production discovery at452 files. Its source continuity includes31 changed sources and is historical, not current-source certification. The pre-authority archive records the matrix-v1 original global-index raw snapshot as an exact candidate with origin pins. The later publication's4362-byte index raw identity is UNRESOLVED: a [bounded search](historical-index-search.json) checked12971 tracked/untracked nonignored regular files outside this leaf, zero matching-size physical files,129 ZIPs and8 entries with the exact logical index path, without a matching raw payload. The current index bytes and historical expected hash remain separately preserved. Existing resolver contracts stay contextual; no false equal-raw hash, reconstructed guess, new resolver exemption or historical manifest repin is introduced.

[Final preservation](final-preservation.json) checks all12960 inherited files:22 authorized implementation source/test changes and the generated global reference index are the only inherited modifications, with zero missing files;11 new source/test files are the only additions outside this leaf. HEAD, Git index, shared indexes and staged diff remain unchanged. The authorized implementation's unstaged diff differs from the original baseline; the documentation phase preserves it exactly. Every preexisting GREEN artifact retains its bytes. External current source/index pins are historical freeze identities, with exact source payloads archived for future authorized changes.

[Documentation gates](documentation-gates.json) record actual documentation, project OKF and deterministic-index exits after referenced records exist. Their output files are created only after subprocess exit. [Freeze verification](freeze-verification.json) repeats archive/preservation checks before the manifest and digest sidecar, which exclude themselves from owned records. Feature authority documents remain deferred to final parent consolidation.

The [restart handoff](restart-handoff.json) retains H04's approved tests-only HIGH plan, B13 docs, U19/U24 educational copy across75 locale files and final v2 routing/matrix/source-pair reconciliation. Source publication remains STALE and must be LAST after software/documentation writes. Physical work is DEFERRED; science and performance are NOT_ASSESSED. A04/W11/W20 STOPPED3 remain unchanged. No commits, devices/ADB, ARTEMIS, cache deletion or publication occurred. Parent ownership resumes after the immutable freeze.
