---
type: Reference
title: Timer draft ownership and ordering regression evidence
description: Records real PCM service and ViewModel ownership failures, production repository ordering failures, and bounded Room controls without production repair.
tags: [timer, persistence, regression]
sources:
  - resource: ../../../../../feature/shottimer/impl/src/test/java/com/eli/ballisticspec/shottimer/service/ShotTimerDraftOwnershipTest.kt
  - resource: ../../../../../feature/shottimer/impl/src/test/java/com/eli/ballisticspec/shottimer/service/ShotTimerDraftOwnershipFixture.kt
  - resource: ../../../../../core/data/src/test/java/com/eli/ballisticspec/data/repository/OfflineFirstShotTimerDraftOrderingTest.kt
  - resource: ../../../../../core/data/src/test/java/com/eli/ballisticspec/data/repository/DeferredShotTimerDaoFixture.kt
  - resource: ../../../../../core/data/src/test/java/com/eli/ballisticspec/data/repository/OfflineFirstShotTimerDraftRoomTest.kt
  - resource: ../../../../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/service/ShotTimerService.kt
  - resource: ../../../../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/ShotTimerViewModel.kt
  - resource: ../../../../../core/data/src/main/java/com/eli/ballisticspec/data/repository/OfflineFirstShotTimerRepository.kt
  - resource: ../timer-scoring-source-record-v1/open-source-leads.json
status: stable
---

# Timer draft ownership regression evidence

The final three named classes execute 26 methods against unchanged production: 12 ownership/ordering assertion failures and 14 passing controls, with no errors or skips. This confirms bounded software manifestations of the existing ownership/ordering source lead. It is a regression-only packet under TIMER_DRAFT_OWNERSHIP_HIGH_REG_HANDOFF_V3, not production repair, full lifecycle certification, or a new HIGH design approval.

| Final class | Methods | Failure records | Pass | Native exit | Fresh suite UTC |
| :--- | ---: | ---: | ---: | ---: | :--- |
| ShotTimerDraftOwnershipTest | 16 | 8 | 8 | 1 | 2026-10-14T15:30:45.930Z |
| OfflineFirstShotTimerDraftOrderingTest | 7 | 4 | 3 | 1 | 2026-10-14T15:27:46.937Z |
| OfflineFirstShotTimerDraftRoomTest | 3 | 0 | 3 | 0 | 2026-10-14T15:28:20.656Z |

[Execution results](execution-results.json) bind all nine native attempts, five executed suites, source/oracle archives, exact named methods, original XML and per-method first failures. Every executed suite timestamp is newer than its native start. Remaining assertions after the first failed assertion are NOT_REACHED; grouped statements do not create additional executed cases. XML system-out/system-err preserve actual boundary traces. Runner `.log`/`.bin` pairs are explicitly derived UTF-8 PowerShell-rendered stream views of helper summaries/excerpts, not raw native process byte streams or complete Gradle stdout/stderr.

## Frozen basis and preparation

The original parent assignment specifies GPT 6.1 Sol at MEDIUM reasoning; runtime model introspection is unavailable. Before any new test or application output, [the fresh baseline](baseline/all-files.json) pins 9,584 tracked/nonignored untracked files, HEAD 3550f35125667b7a87838c52bb5f1c2a674834af, complete normal/all-untracked status and staged/unstaged binary diffs. All five authorized new test/fixture paths and this leaf were absent. Ignored build/cache files and `.git` are outside that file cohort. The 269-entry source/configuration ZIP preserves relevant original sources, existing tests, schemas and configuration.

The HIGH planner's 337-line status matches SHA256 3E5AF3603DF738F87A84F3E2233EB9DCD91AD9972011A69CD00D1BA3C11D7EF1; its 5,621,442-byte diff matches 80C4BCB6A0B10182C013700EF6236795E33AA37852D8177C0AA0C500C3CCEEFF. [Oracles](oracles.json), SHA256 62B4C2F7F26CDDA00E2B44C328B4ABA3609000DD533D3915BBD062E32BF96160, freeze the PCM/configuration, independent A/B timestamps/splits/par results and ownership policy before output. Each native attempt has its own pre-run full source/test/oracle ZIP and pins; old versions are retained.

Three normal invocations stopped before Gradle with access-denied native 5 and have no XML. Each received one authorized escalation retry. The initial feature retry was compiler-blocked by Koin missing timer use-case definitions, with no XML. Only the new fixture's module was corrected to register actual domain use-case constructors and boundary repositories; compiler validation stayed enabled. The next feature execution was 16 methods, five ownership assertions, three fixture `awaitCommits` timeouts, and eight PASS. Those timeouts awaited a released Main continuation before draining the scheduler. The [scheduler correction](fixture-scheduler-correction.json) inserts bounded `runCurrent` before completion waits without changing expectations or production. An initial literal-count precondition failed before writes and was corrected from exact source inspection.

The next feature suite was 16/8 ownership failures/8 PASS. The [attribution supplement](evidence-attribution-correction.json) then added explicit boundary payload outputs, per-ViewModel trace attribution, and complete service/restore metadata assertions. Its final feature suite remains 16/8/8. Earlier fixture timeouts remain fixture failures, never retroactive runtime RED. There were no failed PCM-ingress hypotheses, no fourth A04 attempt, no configuration/dependency change, no DI bypass and no unfiltered test run.

## Actual service, binder, coordinator and ViewModel ingress

The SDK34 Robolectric fixture replaces only AudioCaptureManager/BuzzerPlayer hardware-resource lazy delegates before service creation. It retrieves the actual ShotDetector read-only and calls its public `processChunk`. It does not emit private shot events, seed service shots/caches, replace detector/controller/DSP, or copy the calculator as a fixture oracle. There is no PCM callback on AudioCaptureManager; capture `startCapture(scope)` is mocked, and finite PCM enters at its detector boundary. OS AudioRecord, real microphone/buzzer and acoustic accuracy are NOT_RUN.

Each 256-sample chunk has 128 samples of 0.01f, then alternating +1/-1. LIVE_FIRE, OUTDOOR_FAST, sensitivity 0.80, 100 ms lockout and 48 kHz are fixed. Anchors are wholly after the 400 ms gate. The independent sample offset is floor(128 * 1e9 / 48000) = 2,666,666 ns. A anchors 600/900 ms yield 602/902 ms records and 602/300 ms splits; total/first are 902/602 and average/best/worst intershot splits are 300. B anchors 700/1100 yield 702/1102 records and 702/400 splits; total/first are 1102/702 and intershot metrics are 400. Par 800 yields A deltas -198/+102 and B -98/+302, with separate false/true late flags. UUIDs are nonblank/unique, shot numbers are 1/2, common stage IDs are checked, and A/B IDs are disjoint.

Both ShadowSystemClock and TestCoroutineScheduler advance explicitly. Only bounded `runCurrent`/barriers are used; there are no sleeps or `advanceUntilIdle` against periodic loops. Actual IO entries/completions have bounded awaits. The real Service/LocalBinder/coordinator/ViewModel and actual Observe/Save/Clear/Calculate use cases share a controlled repository that records payload entries, commits, clears, emissions and UI states. Suspended NonCancellable write gates model unreliable cancellation; the recorder applies unconditional current replacement and no prospective owner/epoch algorithm. Cancellation of a gate-holding job itself is not a separate tested policy.

Passing controls prove exact A stop snapshot/configuration/metadata and immutable shots after B starts; post-beep no-shot stopped elapsed 500 ms with no draft; pre-beep 2-second-delay abort to Idle with released resources; immediate successful Save payload and final no-draft; restart alone retaining valid A; and fresh unbound Idle ViewModel restoration of exact A splits/configuration/metrics. The queued old Stop variant captures A, without consuming/fabricating B splits, and passes. It does not reproduce every possible delayed state read. The actual ViewModel Stop/Save payload creates a new parent UUID while retaining service-stage shot IDs; this mismatch is recorded without remapping. The controlled feature repository has no Room FK enforcement and supplies no VM-to-Room end-to-end claim.

The eight final feature failures are independently named: late service and late ViewModel draft restoration after Reset; recording Reset's stop draft resurrection; late service A and late ViewModel A replacing committed B; old pending ViewModel draft restoring the new ViewModel after its Reset; transient old Stopped restoration while clear is held; and old successful Save completion resetting B. The recreated ViewModel assertion uses that actual new collector's trace, not a combined old/new trace. The held-clear case records old Stopped before clear release, then records final draft NULL=true while current UI remains Stopped(A); final NULL alone therefore does not establish correct ownership.

## Production repository and actual Room boundaries

OfflineFirstShotTimerRepository is exercised with its actual injected IO `withContext`, mapper and DAO calls. The DAO fixture implements only storage/flow boundaries, preserving declared payload IDs and current operation order. OneHeldIoDispatch holds the first actual dispatch before the repository block, allowing clear to complete first. Independent tests also hold A inside actual upsert after its preceding clear, then complete clear or B before releasing A. All four final ordering assertions fail: submitted A writes after clear; started A writes after clear; NonCancellable started A writes after clear; and B then A leaves both draft rows `[B, A]` rather than only B. The last outcome is stale additional storage; with B's later timestamp the latest-draft query still selects B, so it is not falsely described as a reproduced latest-selection overwrite.

Three controls pass: complete mapped-field equality and real mapper shot sorting over a deliberately reversed DAO relation; ordinary clear retaining a saved session; and WRITE_FAILED after upsert throws after prior clear, with observed prior-draft loss. The failure control characterizes non-atomic clear/replacement and does not promise atomicity or change the error contract.

Existing Room runtime/compiler, generated TargetDatabase, Robolectric and Android test-core dependencies support the conditional in-memory SDK34 suite without installs or schema changes. All three actual SQLite cases pass: matching IDs round-trip and clear preserves saved rows; mismatched replacement returns WRITE_FAILED while the prior clear stays committed and the replacement transaction rolls back; mismatched new parent/service-stage shot IDs cannot be reported saved and create no saved row. The mismatched DTO mirrors the actual feature payload shape, but this is a separate data-layer test, not ViewModel-to-Room integration. Profiles/target FKs are null, and no ID is remapped.

## Preservation, gate scope and remaining work

Only the five new tests/fixtures, this new evidence leaf, and its generated leaf/shared reference discovery indexes are writable. [Preservation](preservation.json) verifies the exact fresh cohort, original archives, HEAD and status outside those paths. Existing tests, production/configuration/schema/resources, ledgers/routes/current scan pair and all historical packets remain byte exact in that cohort. No universal claim is made for uncaptured ignored files.

Documentation and OKF checks are recorded separately with native exits. Inherited Shared REG text-fence failures and the frozen Target checkpoint's stale generated index remain preserved; neither is repaired by this task. The current scan pair is intentionally stale and checked read-only. Helpers and resource parity are NOT_RUN because no helper/resource source changed. A07 first-shot exclusion, A08 protected original 84 plus stable 30 history, A04 STOPPED3/inactive and A06 modular-overflow claim withdrawal remain untouched.

Hardware/emulator/ADB, ARTEMIS, installs, process kills, cache deletion, reset/whole-file restore, commits, empirical accuracy, runtime/allocation and complete device lifecycle are NOT_RUN. Attachments remain Service A02/A03/A04/A05/A06/A07/A08/U19, ViewModel A06/A07/A08, Coordinator A02/A06/A07/A08 and feature use cases A07. Fresh HIGH review must evaluate these bounded regressions and design a shared ownership/lifetime solution before any separately authorized production change; per-ViewModel epochs, entry epochs, mutexes or cancellation alone are not approved fixes here.


## Final native gates and freeze

The first documentation invocation returned exit 1 for the inherited Shared REG text fence and a not-yet-created referenced preservation proof. That capture remains unchanged. After creating the exact proof, one correction invocation returned exit 1 solely for `shared-unit-regression-v1/current-freshness-runner.txt: Unclosed fenced code block`. The separate OKF invocation returned exit 1 with `OKF project: 56 concepts, 0 failures`, then the inherited frozen `target-async-repair-v1/index.md` stale-index failure. Own leaf/shared reference indexes are deterministic. No historical capture/index is rewritten to conceal these failures.

The read-only current-pair check returned exit 1 with `Git snapshot changed: filtered_status_sha256`; its existing files are byte preserved. Complete derived all-stream gate captures and native UTC/exit records are in [final docs output](docs-gate-final.log), [OKF output](okf-gate.log) and [current check](current-check.log). Native test results remain independent of those documentation outcomes.

The preceding shared reference index was reconstructed after generation by removing only the newly added Timer directory line. Its exact bytes match the fresh pre-write baseline SHA256 0CA0B386094AC36A41B436C23FC37B09929E8F91AFFEBD5F9AFA4FA52AA586C0. [The reconstruction record](baseline/reference-index-reconstruction.json) explicitly identifies that provenance; it is not falsely called a contemporaneous raw capture.

The final manifest excludes only itself and its derived digest. Every other leaf artifact is registered with raw size and SHA256, including all old native attempts, pre-run source/test/oracle archives and first failing documentation capture. Final read-only checks compare live final sources, original captured byte cohort, every ZIP entry, log/bin views, freshness, method sets and manifest membership. Writer release and packet freeze authorize review only. Production ownership, cancellation/lifetime and SQL transaction design remain for fresh HIGH review; no repair or whole-file scientific approval is created here.
