# Resume studio-restart: remaining work and execution handoff

Prepared 2026-10-14 from the saved session, current repository evidence, and read-only recovery. No application files were changed and no tests were executed while preparing this handoff. This is a continuation plan, not a declaration that the audit is complete.

## Copy this instruction into the next session

Continue the existing BallisticSpec application calculation audit and repairs in `C:\Users\ikwos\AndroidStudioProjects\BallisticSpec`. Follow the remaining-work plan below. Preserve the dirty worktree and all historical evidence. Do not restart completed audits or repairs. Start by verifying the current state against the referenced packets. Complete software work first; emulator testing was explicitly deferred. Produce a precise hardware-only TODO list afterward. Do not commit or run ARTEMIS without an explicit request.

The latest recovered user model preference is **GPT-6.1 Sol**, superseding the original GPT-6 Sol/Astra assignments. The recorded continuation policy uses **HIGH for planning and independent review; MEDIUM for implementation and test execution**. Use bounded delegated assignments and one writer at a time. If a requested model or delegation is unavailable, report the limitation instead of silently substituting or claiming a review happened.

## 1. Recover and protect the current state

Read these first:

- `AGENTS.md`, `llms.txt`, `docs/agent-workflows.md`.
- `docs/audits/math/inventory.md`, `docs/audits/math/report.md`.
- `docs/audit-remediation.md`, `docs/architecture/implementation-status.md`.
- `docs/audits/math/source-scan-routing.json`, `source-scan-current.md`, and `source-scan-current.manifest.json`.
- Relevant feature skills and their linked OKF contracts before editing. Timer work requires Shot Timer, Data Layer and MVI; H04 requires Hit Factor, UI Navigation, MVI and Design System.

Capture current HEAD, staged/unstaged diffs, normal/all-untracked status and hashes for assigned files. The historical audit baseline is `3550f35125667b7a87838c52bb5f1c2a674834af`; do not assume current HEAD or files still equal that baseline. Keep inherited changes intact. Verify packet manifests before relying on their contents. Existing ledgers lag some later implementation packets, so OPEN prose alone does not justify repeating a repair.

If needed, recover missing review messages from the saved session:
`C:\Users\ikwos\.codex\sessions\2026\10\01\rollout-2026-10-01T16-20-42-01a0f79f-d0f2-7240-b4cb-6a0353597ef9.jsonl`.
Session ID: `01a0f79f-d0f2-7240-b4cb-6a0353597ef9`; title: `studio-restart`. Some compacted/internal content is encrypted; do not fabricate unavailable messages.

## 2. Finish timer draft ownership and persistence repair

### Established baseline

Read `docs/audits/math/reference/timer-draft-ownership-reg-v1/regression-report.md`, `execution-results.json`, `oracles.json`, `review-manifest.json`, and archived XML.

Final frozen executions against unchanged production:

| Class | Executed | Failures | Passes |
| --- | ---: | ---: | ---: |
| ShotTimerDraftOwnershipTest | 16 | 8 | 8 |
| OfflineFirstShotTimerDraftOrderingTest | 7 | 4 | 3 |
| OfflineFirstShotTimerDraftRoomTest | 3 | 0 | 3 |

The feature fixture passes real PCM into the actual detector and exercises service/binder/coordinator/ViewModel paths in SDK34 Robolectric. It does not establish microphone, AudioRecord, buzzer or OS lifecycle accuracy.

Reproduced problems include late service/ViewModel drafts restoring after Reset, old A replacing current B, old ViewModel writes restoring a recreated ViewModel, transient stale Stopped state while Clear is held, and an old successful Save completion resetting B. Repository evidence also shows stale additional rows. In the B-then-A fixture, B remains latest by timestamp; do not describe `[B,A]` as a reproduced latest-query overwrite.

Actual Room rejects the ViewModel-shaped payload whose newly generated parent session ID differs from retained service shot session IDs: `WRITE_FAILED`. Existing Room tests are separate data-layer evidence, not a ViewModel-to-Room integration test.

### Immediate next task: freeze corrected regression protocol

The last session stopped here. Original tests sometimes await Clear or B completion while A's already-entered write is deliberately held. That completion requirement can reject a valid serialized solution. Preserve the original RED packet and its oracles; do not rewrite history.

Create a separate, reviewed, wait-aware regression protocol and execute it against the unchanged baseline before production repair:

1. Hold A after actual write entry.
2. Submit Clear or replacement B.
3. Assert synchronous UI invalidation and no stale Stopped restoration while Clear/B remains pending.
4. Release A.
5. Await all operations with bounded scheduler/barrier control.
6. Assert final draft NULL after Clear, or B-only after replacement, plus correct operation results and current owner/UI state.

**Keep the immediate-Clear completion oracle at the separately identified pre-IO boundary.** The held-entered-write adjudication does not relax every ordering test. First distinguish those boundaries and freeze their expected behavior explicitly.

### Design review before implementation

Review ownership across:

- `feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/service/ShotTimerService.kt`.
- `feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/ShotTimerViewModel.kt`.
- `feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/state/ShotTimerServiceCoordinator.kt`.
- `core/data/src/main/java/com/eli/ballisticspec/data/repository/OfflineFirstShotTimerRepository.kt`.
- Actual Save/Clear/Observe use cases, mapper and DAO transaction boundaries.

The design must resolve duplicate writers, Reset/new-stage invalidation across ViewModel lifetimes, late Save completion, observer publication fences, cancellation-resistant writes, atomic replacement/order, repository identity/lifetime, and parent/shot FK identity. Preserve public interfaces and stored meanings; no schema redesign was planned.

A recovered candidate mentioned existing constructors, `CoroutineStart.UNDISPATCHED`, a private repository-identity coordinator in core/domain, an observer fence and private repository serialization. This is **a candidate, not an approved implementation**. A per-ViewModel epoch, mutex or cancellation alone is not established sufficient.

After the design/oracles are reviewed, assign one implementation writer. Add actual ViewModel-to-Room regression coverage for the ID problem and valid successful Save. Run corrected ownership/order suites, Room controls and affected existing timer/history compatibility classes. Archive fresh XML and exact source/oracle versions, then obtain independent HIGH review of source, tests, results and remaining limits.

## 3. Reproduce and repair H04 Hit Factor route re-entry

Recovered plan: `H04_REENTRY_HIGH_REG_HANDOFF_V2`, session record ordinal 39056, UTC `2026-10-14T15:21:43.648Z`. This was regression-only; it does not approve production changes. It was not found as a standalone disk plan. Recover/persist it before execution and verify the proposed paths are still available:

- `app/src/test/java/com/eli/ballisticspec/ui/navigation/HitFactorRouteReentryTest.kt`.
- `app/src/test/java/com/eli/ballisticspec/ui/navigation/HitFactorRouteReentryFixture.kt`.
- `docs/audits/math/reference/h04-route-reentry-reg-v1/`.

Exercise actual `AppScreenNavigation`, `NavDisplay`, Koin scoping and rendered saved-history-card navigation. Do not replace the route with direct ViewModel calls or seed a fabricated retained ViewModel.

Recovered fixture constraints: use existing :app dependencies, a test-only `HitFactorReentryActivity : ComponentActivity`, `createEmptyComposeRule`, SDK34 with `w600dp-h1000dp-xhdpi`, real history/HF ViewModels and use cases, and a controlled domain ShotTimerRepository. For primary A/B, expand `session_card_<id>` and click the button inside that actual card. Other parameter tuples enter through the actual navigation `deepLinkEvents` collector; this does not prove URI payload parsing. Keep default owners/decorators/keys unchanged in regression-only work. Equivalent Koin constructor replacement may record identity; it is not a full AppModule test. Record/fail unexpected `getSessionByIdStream` usage. Restore Locale.US afterward and use bounded scheduler/looper/Compose waits, not sleeps. Trace Activity/store/ViewModel identities and actual rendered state.

Freeze these 12 cases:

1. `savedHistoryAEditThenSavedHistoryBUsesBTransfer`.
2. `sameSavedAExitAndReturnKeepsEdits`.
3. `savedAThenBThenSavedAKeepsBothEditedStates`.
4. `sameRouteRecompositionKeepsRawDraftAndScore`.
5. `configurationRecreationRetainsEditedRouteOwner`.
6. `differentSavedIdsWithIdenticalMetricsAreIndependent`.
7. `nullEmptyLiteralNullAndZeroIdsAreDistinct`.
8. `sameIdChangedCountAndTimeAreIndependent`.
9. `rawDoubleChangesThatRoundEquallyAreIndependent`.
10. `delimiterBearingIdsDoNotAliasAnotherTuple`.
11. `realDefaultDeepLinkDoesNotReuseSavedTransfer`.
12. `identicalNullIdTupleResumeKeepsEditsWithoutClaimingNewOrigin`.

Independent baseline oracles:

- A: saved ID `savedA`, 12340 ms, six shots; transferred time 12.34 s; Minor A6 gives 30 points and HF `30/12.34`. Edit using rendered controls to raw time `7.00`, C+1, Major: 34 points and HF `34/7`, retaining initial A transfer metadata.
- B: `savedB`, 2500 ms, four shots; fresh Minor A4, other hits/penalties zero; time 2.50 s, 20 points, HF exactly 8; raw `2.50`, correct original timer/count/ID, collapsed tactical state. C-to-A gain 0.25 s, miss makeup 1.875 s and Major/Minor difference zero.
- Exact equality for metadata/integers and exact 2.5/HF8; absolute tolerance `1e-12` for nonterminating division results. Rendered outputs include `8.0000`, `20 / 20 pts` and `2.50s` through actual resources.
- Preserve incomplete raw draft `7.` across same-route recomposition.
- Distinguish null, empty, literal `null`, literal `0`, delimiter-bearing IDs and emoji IDs. Distinguish 12.34 from `Math.nextUp(12.34)` despite equal rendered rounding.
- Actual in-process `handleNewIntent(app://hitfactor)` resolves default time5/count0/null and points/HF0; this is resolver integration, not external Android intent delivery.
- Identical null-ID tuples resume edits. Indistinguishable new origins remain an APP-16 limitation unless the interface is explicitly redesigned.

Run regression-only first. Separate fixture/compiler failures from reproduced product failures. Then review route-owner identity and ViewModel lifetime design, implement only confirmed defects, rerun named regression/compatibility classes, and obtain independent review. Preserve existing timer/history payload contracts.

Recovered conditional repair candidate is local to `HitFactorScreen.kt` and, if needed, an internal key helper using collision-safe nullable ID/raw Double bits/count identity. Preserve the Ready guard, injected ViewModel behavior, A-to-B-to-A edits, Long-share code and public signatures. Do not expand this task into global navigation decorators, backstack policy, repository loading, origin identifiers or process-death redesign. This candidate needs fresh HIGH review after actual RED evidence.

## 4. Record and reconcile already completed repairs

The saved session was recovering review receipts for Favorites, Sniper and Hit Factor share. Finish this before closing the audit. Review existing packets rather than repeating their implementation:

- `favorites-math-repair-v1/`, `favorites-math-repair-green-v1/`.
- `favorites-init-cleanup-red-v1/`, `favorites-readiness-cleanup-remediation-v1/`, `favorites-constructor-compat-v1/`.
- `sniper-range-wind-red-v1/`, `sniper-range-wind-repair-v1/`.
- `hitfactor-share-long-v1/`.
- `target-async-red-v1/`, `target-async-repair-v1/`.
- `target-image-lifecycle-red-v1/`, `target-image-binding-red-v1/`, `target-image-binding-repair-v1/`.
- `shared-unit-regression-v1/`, `shared-unit-repair-v1/`.
- `resource-presentation-repair-v1/` and its `resume-completion-v1.json`.

For each, reconcile exact source scope, RED/GREEN XML, independent review receipt, preservation proof and unresolved findings. Record recovered receipts with explicit provenance. Missing approval remains pending review; a completion filename does not prove review PASS.

Favorites' original review included an unresolved deletion issue; inspect the later cleanup/readiness evidence before deciding whether it is now closed. The resource completion records implementation complete pending fresh HIGH review at that checkpoint, with seven semantic tests passing, four parity tests passing, and structural string parity passing. Check for later review messages before duplicating that review. Native-speaker translation quality remains separate.

Assign parent-owned documentation/localization handoffs. Update report, remediation ledger, implementation-status and applicable OKF concepts with bounded claims. Preserve historical prefixes/packets and distinguish later closure from earlier failures.

## 5. Resolve documentation gates without destroying evidence

The timer packet recorded inherited gate failures:

- Unclosed text fence in `shared-unit-regression-v1/current-freshness-runner.txt`.
- Stale generated `target-async-repair-v1/index.md`.
- Current scan snapshot mismatch: `filtered_status_sha256`.

The saved session had a documentation reviewer preparing corrections. Recover that work first and verify whether the current tree still fails; do not assume historical failures remain current. Archive original bytes and bind derived views explicitly before changing hash-pinned historical artifacts. Existing native-log/Favorites metadata supplements document applicable precedent, not blanket permission to rewrite logs.

Give documentation tooling its own bounded writer assignment; application Kotlin/XML/Gradle/schema files stay read-only in that assignment. Generate deterministic discovery indexes before freezing new packet manifests. Run docs/OKF gates, and helper tests if helpers change. Record baseline and final outcomes independently from application test results.

## 6. Final calculation coverage and performance reconciliation

Build a final matrix from the current inventory, report, source routes and all later packets. The shared registration checkpoint expanded the inventory to 110 cases; verify the current count dynamically. Every case needs an initial audit record and one explicit final disposition: bounded repaired/reviewed, documented unresolved defect, policy/interface decision, or unverified evidence requirement.

Reconcile all changed production branches with exact current hashes, valid inventory IDs and whole-file review attestations. Scan freshness proves source routing only, never scientific correctness. Inspect current scan hardening evidence before changing scanner code or rerunning already completed tooling work.

Do not reopen protected stopped hypotheses automatically:

- A04 active crossing-chunk/dry-index0 detector timing: KNOWN_FAIL/STOPPED3, inactive prototype; no fourth hypothesis or full ShotDetectorTest run.
- W11 IME and W20 inverse-native STOPPED3 constraints.
- A06 immediate-skip modular overflow claim was withdrawn as NOT_DEFECT; keep extreme-delay/lifecycle policy limits distinct.
- Preserve A07 first-shot exclusion and A08 original84 plus stable30 historical evidence.
- Preserve unresolved scientific/model assumptions and known legacy failures; passing new boundary tests do not retroactively validate them.

Complete/recover final performance review covering trajectory, sniper, WEZ, target group scaling, DSP/audio chunks and perspective warp. Report distributions and allocations where actually measured, with environment/source pins. Existing `final-table-performance-v1-current-only-summary.json` is a current-only distribution, not a before/after speedup proof. Do not invent missing allocations, empirical accuracy or causal performance comparisons. Rerun only where new changes or unresolved evidence justify it.

## 7. Required commands and evidence

Run only named classes through the repository harness. Confirm routing with `-Plan` when needed:

```powershell
& ./scripts/agent/run_test.ps1 -Class ShotTimerDraftOwnershipTest -q
& ./scripts/agent/run_test.ps1 -Class OfflineFirstShotTimerDraftOrderingTest -q
& ./scripts/agent/run_test.ps1 -Class OfflineFirstShotTimerDraftRoomTest -q
# Run the H04 class after the reviewed fixture exists:
& ./scripts/agent/run_test.ps1 -Class HitFactorRouteReentryTest -Module :app -q
& ./scripts/agent/verify_docs.ps1
& ./scripts/agent/verify_okf.ps1
& ./scripts/agent/verify_strings.ps1
# When resources change:
& ./scripts/agent/run_test.ps1 -Class AllLanguagesStringParityTest -Module :app -q
# When agent helpers change:
& ./scripts/agent/test_agent_tools.ps1
```

Use a prepared `.venv-docs` or explicit supported Python for OKF; helpers must not install dependencies. Follow current documented scanner invocation for publication/checking. Create all other deliverables and indexes first, then publish the current scan near the end and immediately validate it; unrelated later status changes can stale it again.

Save exact commands, native exits, UTC starts and fresh XML, test counts, failures/errors/skips, source/oracle hashes, and review dispositions. Helper summary logs are not necessarily full native stdout/stderr. Compiler or infrastructure failure is NOT_EXECUTED, not a mathematical RED. Use UTF-8 without BOM for new text. Stop after three failed attempts on the same hypothesis.

## 8. Finish with explicit deferred hardware work and acceptance criteria

Do not start an emulator. Prepare a hardware-only checklist with affected case IDs, test steps, expected result and why software cannot establish it. Include real microphone/sample-clock accuracy and discontinuities, acoustic classification, buzzer timing, service/foreground/notification lifecycle, background/process death, external intent delivery and navigation, camera/EXIF/crop behavior where still unverified, IME/bidi/gestures/rendering, and physical/optical/field calibration. Trim this list to the actual remaining evidence gaps; no unrelated feature expansion.

Software completion requires:

- Reviewed timer ownership/FK repair with corrected baseline regressions and fresh passing targeted gates.
- H04 actual-route regressions, confirmed repair if needed, compatibility results and independent review.
- All completed repair receipts recorded with accurate scope and unresolved limitations.
- Current per-case coverage/disposition matrix, performance evidence reconciliation and fresh source routing check.
- Documentation/OKF/localization/tooling gates recorded truthfully, with any remaining failure explained.
- A final hardware-only TODO list and explicit known failures/STOPPED/unverified limits.
- No automatic commit, reset, clean/cache deletion, whole-file restore, install or ARTEMIS run.

The next session should begin with timer protocol/design recovery, while a read-only reviewer recovers H04 and completed-repair receipts. Only one writer may proceed at any moment.
