---
type: Repair Report
title: Favorites image retention safety repair
description: Records removal of unsafe form image deletion, real-file regressions and the remaining cache ownership limits.
tags: [profiles, persistence, testing]
sources:
  - resource: ../../feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/AddEditProfileViewModel.kt
  - resource: ../../feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/ProfileFormOperationOwnership.kt
  - resource: ../../feature/favorites/impl/src/test/java/com/eli/ballisticspec/ui/favorites/ProfileImageRetentionTest.kt
  - resource: ../../feature/favorites/impl/src/test/java/com/eli/ballisticspec/ui/favorites/ProfileImageCleanupLivenessTest.kt
  - resource: ../../feature/favorites/impl/src/test/java/com/eli/ballisticspec/ui/favorites/ProfileAsyncPublicationTest.kt
  - resource: ../../core/data/src/test/java/com/eli/ballisticspec/data/repository/CleanUpTempImageUseCaseTest.kt
  - resource: remaining-implementation-execution.md
status: stable
---

# Favorites image retention safety repair

Phase 1's bounded image-cleanup repair retains image URIs admitted to the
Favorites form when saving, removing/replacing an image, discarding or resetting.
These actions no longer submit automatic file deletions. An arbitrary URI string,
a profile-photo filename prefix or absence from the current baseline does not
prove exclusive ownership. A later form or another saved profile may reuse it.

Previously the form checked ownership before calling a suspending cleanup API.
The check could not revoke an already admitted delete. Moving that check to IO
or cancelling the caller would not establish preservation of the file bytes.
This repair prevents Favorites from admitting those unsafe deletes; it does not
make the repository delete API revocable.

The two production changes remove cleanup admission from
`AddEditProfileViewModel` and its now-unused image bookkeeping from
`ProfileFormOperationOwnership`. Generation/revision ownership, initialization,
stable retry identity, busy state and success consumption remain. Sequential
partial writes still report failure and permit retry; completed writes are not
rolled back. The existing cleanup dependency remains constructor-compatible.

## Verification and evidence

Seven named host suites pass 121 tests, with zero failures, errors or skipped tests:

| Class | Passing tests |
| :--- | ---: |
| ProfileImageRetentionTest | 6 |
| ProfileAsyncPublicationTest | 21 |
| ProfileImageCleanupLivenessTest | 5 |
| ProfileRetryOwnershipPolicyTest | 2 |
| ProfileSaveRetryFailurePolicyTest | 1 |
| AddEditProfileViewModelTest | 81 |
| CleanUpTempImageUseCaseTest | 5 |

The new suite uses the actual ViewModel, cleanup use case and Android image
repository with disposable files and independently drained Main/IO queues.
It checks file bytes after replacement, removal, discard including another
profile's URI, reset/reuse after an old save, and a settings-failure retry with
stable profile identity. Its explicit repository-cleanup control still unlinks
an accepted queued file even while the form retains the URI. This demonstrates
the boundary rather than claiming cancellation protects external operations.

The corrected baseline run is six tests: five real-file policy failures and
one passing explicit-delete control. The first run also contained a scheduler
fixture failure; it is retained separately and is not a sixth product failure.
The unchanged old liveness suite reproduced its original one failure out of five;
old asynchronous-publication tests passed 21. Current cleanup-specific expectations
were explicitly superseded by the retention policy. Their original source bytes
and native results remain preserved; historical failures are not recoded as PASS.

External evidence directory:
`C:\Users\ikwos\AppData\Local\Temp\favorites-image-retention-f940f725151a4e5998c76fd592a9b5e6`.
It contains baseline sources/diffs/status, both initial runs, old test outcomes,
fresh JUnit XML and native exits, `final-source-pins.json` and
`final-test-ledger.json`. The cleanup-control XML was recovered from its completed
Gradle output after the execution agent reached its usage limit.

A fresh HIGH planner established the policy and returned preliminary source/test
review PASS with no blockers. A fresh execution spawn was unavailable due to the
thread limit; an idle previously designated MEDIUM agent executed the bounded
assignment. Its current effort setting was not introspectable. Both agents then
hit usage limits before final handoff; the parent reviewed final diffs and XML.
No completed final independent HIGH evidence review is claimed.

## Limits and next work

Unused Favorites image files can accumulate. Cache eviction by Android remains
possible; this is not durable image storage. Safe garbage collection requires a
separate positive ownership/reference design. Failed/empty copy-output cleanup,
explicit repository cleanup and other features' cleanup remain unchanged.

Room durability, migration recovery, normalized concurrent title uniqueness,
process death and device/provider behavior are not established by these host
file tests. No APK or device run was produced for this batch. Antigravity should
validate save/replace/remove/discard/reopen and retry UI on a subsequently pinned
build; ordinary screenshots do not establish file durability. Next Phase 1 work
is real persistence/restart evidence, then migration and uniqueness policy.
