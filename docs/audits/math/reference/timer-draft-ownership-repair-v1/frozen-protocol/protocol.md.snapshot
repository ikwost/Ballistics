---
type: Reference
title: Timer ownership repair integration and atomic Room protocol
description: Freezes actual service and ViewModel to Room ownership, same-parent Save and SQL rollback oracles.
tags: [timer, persistence, regression]
sources:
  - resource: ../../../../../app/src/test/java/com/eli/ballisticspec/shottimer/service/ShotTimerDraftRoomIntegrationTest.kt
  - resource: ../../../../../app/src/test/java/com/eli/ballisticspec/shottimer/service/ShotTimerDraftOwnershipRoomIntegrationFixture.kt
  - resource: ../../../../../core/data/src/test/java/com/eli/ballisticspec/data/repository/OfflineFirstShotTimerAtomicDraftRoomTest.kt
status: stable
---

# Timer ownership repair integration and atomic Room protocol

The app fixture copies the frozen V2 finite PCM/service/binder/coordinator/VM
path and binds the actual OfflineFirstShotTimerRepository backed by in-memory
Room. The test-only repository wrapper records immutable entry payloads and
forwards real storage results and flows unchanged. Hardware delegates remain
mocked. No Room transaction or FK acceptance is fabricated by the wrapper.

Actual VM Stop must produce one matched parent/shot draft that round-trips every
shot field. Actual Save promotes that same stage parent, preserving shot IDs and
fields, title, raw notes, measured totals/splits, and leaves no draft. Restart B
must not mutate saved A. Repeated actual VM Stop must retain one writer. Reset
Clear admitted before ViewModel destruction must still complete and remove A.

Separate actual Room controls require a valid replacement with a nonexistent
profile FK to fail WRITE_FAILED while preserving exact prior draft bytes/fields:
this tests SQL transaction rollback after valid identity admission. Malformed
multiple shot parents must be rejected without losing the prior valid draft or
creating a saved row. Matched parent promotion and later Clear must retain every
saved shot field. These independent correct-behavior oracles are expected RED on
unchanged production for reproduced defects; compiler/infrastructure failures
are NOT_EXECUTED. Original Room loss characterization remains historical.

Freeze sources/oracles and obtain independent HIGH review before baseline. Then
make only approved ownership/order/identity/atomicity production changes. Keep
original and V1/V2 suites/evidence unchanged. Run unchanged V2 suites, these
integration/atomic classes and named compatibility classes through the harness.
New atomic Room expectations supersede only the original failure-loss
characterization for current behavior, without rewriting its evidence.

Hardware, scientific detector accuracy, AudioRecord, microphone/buzzer,
OS lifecycle/process death, external intents and DI runtime graph are NOT_RUN.
No emulator, ARTEMIS, install, commit, reset or cache deletion is included.
