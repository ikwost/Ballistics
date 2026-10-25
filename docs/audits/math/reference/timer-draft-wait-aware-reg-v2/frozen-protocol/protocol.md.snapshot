---
type: Reference
title: Timer draft wait-aware V2 baseline protocol
description: Freezes primitive DAO boundaries, completed-A held-Clear publication and unrelated Save ordering controls.
tags: [timer, persistence, regression]
sources:
  - resource: ../../../../../feature/shottimer/impl/src/test/java/com/eli/ballisticspec/shottimer/service/ShotTimerDraftOwnershipWaitAwareV2Test.kt
  - resource: ../../../../../feature/shottimer/impl/src/test/java/com/eli/ballisticspec/shottimer/service/ShotTimerDraftOwnershipWaitAwareV2Fixture.kt
  - resource: ../../../../../core/data/src/test/java/com/eli/ballisticspec/data/repository/OfflineFirstShotTimerDraftOrderingWaitAwareV2Test.kt
status: stable
---

# Timer draft wait-aware V2 baseline protocol

This independent protocol preserves the original timer-draft-ownership-reg-v1
packet and its fixture/tests. Production remains unchanged during baseline.
It also preserves the complete V1 protocol/source/XML packet. The data fake now
inherits the production DAO compound default method and gates only primitive
upsertSession. Primitive @Upsert behavior replaces shots by primary ID. The fake
supplies no transaction, rollback, locking, ownership filter or atomicity proof.

For entered A, submit Reset/Clear or replacement B and drain bounded current
scheduler work. Service/coordinator/UI must synchronously invalidate A or show
the current B owner. No stale A Stopped publication is permitted while operations
are pending. Clear/B may complete immediately or queue behind A: no test awaits
their completion before releasing A. Release A, then await actual operation
quiescence bounded to five seconds and require final NULL or B only. Repository
results must report successful valid writes/Clear; B failure must report
WRITE_FAILED and must not leave invalid A behind a skipped Reset Clear.

For transient held Clear, release entered A first, await actual repository A
completion then Clear entry, record UI
while Clear remains held, then release Clear and settle. Final NULL does not
excuse transient stale Stopped restoration. The separately controlled direct
repository pre-IO boundary retains immediate Clear completion before A release.
An older delayed Clear must not delete a successfully committed later B; B may
also queue behind Clear and complete afterward.

Three distinct pre-IO controls require unrelated Save(C) to complete while A or
Clear has not entered IO/DAO. When A later enters, A remains the valid draft and
C remains saved; when Clear later enters it removes A while retaining C. Saving
the same parent A at that boundary promotes it to saved and prevents delayed
draft A from converting it back. Thus unrelated Save must not act as a blanket
successful draft mutation watermark. These pre-IO completion requirements do
not apply to already entered writes. Successful superseded A and prior-draft
retention are not failure rollback evidence; actual Room remains authoritative.

VM Stop goes through the actual ViewModel action and real service/binder. It
requires one persistence writer and matched parent/shot IDs. Save requires the
same existing stage parent identity as every retained ShotRecord.sessionId,
preserving every shot ID/field, title and raw notes without remapping. Historical
mismatch characterization remains unchanged in the original suite. These new
oracles deliberately expect correct behavior and may fail on the baseline.

Cross-VM reset, reset during recording, cancellation-resistant writes, late
successful Save after B starts, immutable snapshot, restart preserving a valid
draft and idle VM recreation are included. The fixture clones original real
finite PCM input, detector, service, binder, coordinator, use cases and VM paths;
only hardware delegates and repository storage boundaries are controlled. Main
uses the test scheduler; real IO Jobs are pumped to bounded completion using
Thread.yield, never expected commit counts or sleeps. Initial observer Jobs and
the active recording stage are excluded from operation quiescence.

Hardware, microphone, AudioRecord, buzzer, process death, scientific detector
accuracy, actual VM-to-Room integration and DI graph correctness are NOT_RUN
by this baseline protocol. The unchanged named Room control suite supplies
separate actual SQL evidence; it does not turn captured VM payloads into Room
integration coverage. No emulator, ARTEMIS, install or commit is authorized here.
