---
type: Reference
title: Timer draft wait-aware baseline execution
description: Reports frozen baseline failures, passing unchanged Room controls and fixture limits before production repair.
tags: [timer, persistence, regression]
sources:
  - resource: protocol.md
  - resource: protocol-review.json
  - resource: protocol-manifest.json
  - resource: execution-results.json
status: stable
---

# Timer draft wait-aware baseline execution

Independent HIGH review approved scheduling/oracles before source freeze and
native invocation. No production files or original timer packet/tests were edited.

| Named class | Tests | Failures | Passes | Native exit |
| --- | ---: | ---: | ---: | ---: |
| ShotTimerDraftOwnershipWaitAwareTest | 12 | 10 | 2 | 1 |
| OfflineFirstShotTimerDraftOrderingWaitAwareTest | 7 | 7 | 0 | 1 |
| OfflineFirstShotTimerDraftRoomTest | 3 | 0 | 3 | 0 |

Fresh XML was archived immediately before subsequent class invocation.
[Execution records](execution-results.json) bind exact commands, UTC starts/ends,
test names/failures, fresh XML timestamps and SHA256 pins. No compiler failure
occurred. Initial feature native5 AccessDenied was NOT_EXECUTED; one escalated
retry executed all twelve tests. No additional runtime retry was performed.
Harness logs contain rendered summaries/excerpts, not complete Gradle streams.

The ownership baseline reproduces Reset/publication/restoration, old A replacing
B, duplicate VM Stop writers, Save parent/shot ID mismatch and late Save resetting
B. Two valid restart/snapshot controls pass. Ordering reproduces invalid A after
Clear, additional A alongside B, failed B not eliminating invalid A, an old Clear
deleting B and pre-IO A surviving completed Clear. `[B,A]` preserves B as latest
by timestamp; it is not evidence that the latest-query result was overwritten.

V1 has two evidence limitations identified before production repair. Its data fake
overrides the DAO compound method, so it bypasses a future default-method atomic
replacement repair and cannot adjudicate that repair. Its held-Clear feature test
releases A then waits Clear entry, but on concurrent baseline Clear that entry can
precede A completion; it does not guarantee the stale-A publication inspection
occurs after A commits while Clear is held. Final NULL failure is ordering evidence,
not alone proof of transient restoration. A separately frozen V2 will improve
these seams; V1 source/XML/oracle records remain historical and unchanged.

Original actual Room controls characterize baseline FK rejection and non-atomic
replacement failure; they remain separate from actual VM-to-Room integration and
from future atomic rollback oracles. Hardware/scientific accuracy and actual
VM-to-Room are NOT_RUN. No emulator, ARTEMIS, dependency install or commit ran.
