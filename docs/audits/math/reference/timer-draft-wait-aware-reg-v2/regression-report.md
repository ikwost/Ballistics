---
type: Reference
title: Timer draft wait-aware V2 baseline execution
description: Records seam-corrected primitive DAO and publication baseline evidence without production repair.
tags: [timer, persistence, regression]
sources:
  - resource: protocol.md
  - resource: protocol-review.json
  - resource: protocol-manifest.json
  - resource: execution-results.json
status: stable
---

# Timer draft wait-aware V2 baseline execution

Independent HIGH review approved the four exact V2 source pins and 12+10
oracles before source freeze/native invocation. No production repair was made.

| Named class | Tests | Failures | Passes | Native exit |
| --- | ---: | ---: | ---: | ---: |
| ShotTimerDraftOwnershipWaitAwareV2Test | 12 | 10 | 2 | 1 |
| OfflineFirstShotTimerDraftOrderingWaitAwareV2Test | 10 | 8 | 2 | 1 |
| OfflineFirstShotTimerDraftRoomTest | 3 | 0 | 3 | 0 |

All three named classes executed once for V2. No compiler failure, timeout,
test error or skip occurred. Fresh XML was archived before each subsequent class
and all XML timestamps follow recorded UTC invocation starts. Commands, native
exit codes and source/XML pins are in [execution results](execution-results.json).
Harness logs are rendered summaries/excerpts, not complete native Gradle streams.

V2 confirms stale Reset restoration/publication, A replacing B, cross-VM stale
ownership, duplicate VM Stop writers (two rather than one), mismatched Save
parent/shot IDs and old successful Save resetting new recording B. The held-Clear
case now waits actual entered A repository completion with Clear still held and
fails its stale-publication assertion; final NULL cannot excuse that transition.
Two valid restart/snapshot/recreation controls pass.

Primitive repository ordering confirms invalid A after Clear; B plus additional A
after replacement; invalid A remaining when B fails; delayed old Clear deleting
successful B; pre-IO A surviving completed Clear; and delayed same-parent draft A
reconverting saved A into draft. Both unrelated Save(C) compatibility controls pass:
Save(C) neither skips pending draft A nor prevents delayed Clear removing A.
`[B,A]` still leaves B latest by timestamp; no latest-query overwrite is claimed.

The new primitive fake inherits the real production DAO compound default method,
with no fake transaction/rollback/ownership repair. Actual Room controls provide
separate baseline SQL/FK evidence and pass unchanged. New atomic rollback and
actual VM-to-Room integration coverage remain required in the production repair
assignment; this fake does not prove SQL atomicity or scientific accuracy.

[Preservation](preservation.json) proves all 101 source pins and 227 protected
original/V1 artifacts remain byte-for-byte unchanged after execution. Pre-run
protocol inputs (including the pending report) are archived in frozen-protocol;
final execution reporting extends that snapshot without rewriting it. The packet
index was generated before freeze and its discovery entries remain unchanged.

Hardware, microphone, AudioRecord, buzzer, OS/process lifecycle and actual
VM-to-Room are NOT_RUN. No emulator, ARTEMIS, install, commit or production write
occurred. Production repair requires a separate bounded authorized assignment.
