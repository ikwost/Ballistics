---
type: Reference
title: Favorites initialization eligibility and image liveness RED
description: Records frozen readiness and retained-image policies with bounded native regression evidence.
tags: [favorites, regression, asynchronous, initialization]
sources:
  - resource: ../../../../../feature/favorites/impl/src/test/java/com/eli/ballisticspec/ui/favorites/ProfileInitializationSaveEligibilityTest.kt
  - resource: ../../../../../feature/favorites/impl/src/test/java/com/eli/ballisticspec/ui/favorites/ProfileImageCleanupLivenessTest.kt
  - resource: ../../../../../feature/favorites/impl/src/test/java/com/eli/ballisticspec/ui/favorites/ProfilePublicationFixture.kt
status: stable
---

# Favorites initialization eligibility and image liveness RED

This new regression phase freezes policy before native execution. Save must reject
before accepted initialization, during profile/settings hydration (including the
predispatch interval and new-profile hydration), and after reset without ready
reentry. Rejection preserves full edited UI and exact serialized draft, writes
nothing, activates nothing, cleans nothing, and never queues a later save. After
hydration an explicit save retains the existing ID and all untouched metadata.

A second Save while an authorized save is held must benignly reject, preserve
full busy state and draft, and never throw synchronously. A historical early-save
probe observes the rejected-write count without waiting indefinitely; a repaired
run must reject that save and proceeds with a separately authorized ready save.

Stored X is replaced by A's selected Y. A's first write suspends before persistence.
B reset/reentry reads the still-stored X, or has an unresolved read holding a
captured pre-A snapshot. After A resumes, cleanup must preserve B's selected X,
B's independently authorized X, and X while B hydration is unresolved. A may
persist/activate while B retains its UI/draft and independently finishes its save.

The already-started boundary completes A persistence, starts a suspended repository
delete of X, hydrates B from now-stored Y, then explicitly reselects X through the
existing image action before deletion resumes. This does not claim a fresh read
sees old X after A persistence. Repository `started` and `completed` observations
are separate: the cancellable gate models completion of the repository call,
not an actual filesystem unlink race or hardware/process-death behavior.

The [pre-execution oracle freeze](frozen-oracles.json) pins literal tests and the
original pre-execution report/index. The source snapshots stayed unchanged. Final
report additions record results without replacing that historical report pin.

Fresh archived execution is 13 tests: readiness 8 with 7 assertion failures and
1 PASS; cleanup 5 with 5 assertion failures, all native exits 1 and no errors or
skips. The ready held-save second-click control passes. Rejection tests fail on
premature default-profile persistence or changed busy state. The bounded historical
interleaving fails on the caught synchronous `IllegalStateException` from second
Save while the initializer published nonbusy state. Four primary cleanup cases
fail on actual deletion calls for X retained by B or pending B hydration. Their
full B UI/draft and A persistence/activation checks pass before the deletion-call
assertion fails. Later recovery assertions are present but not reached on RED.

The additional already-started action probe fails on actual completed repository
deletion after B selects X, while its full state/draft assertions pass. Production
gallery callers copy to a newly cached URI and camera callers allocate a new URI;
exact old-X reuse through those UI callers is not established by this action-level
probe. HIGH review must evaluate this boundary's real caller reachability and
repair feasibility under the unchanged image repository API. It is not a blocker
for a bounded readiness and before-persistence retained-X fix without that review.

The first sandbox launch exited 5 before Gradle and is excluded. The first native
readiness run reported 8/7 failures, but its XML was replaced by the following
named cleanup run before archival. That runner summary is retained separately;
the supported named readiness method filter then freshly reran 8/7 and its XML
is archived. Counts above use only the two archived fresh executions, not the
superseded XML or duplicate first readiness run. Runner text is the emitted
summary, not complete Gradle stdout/stderr.

No init script, Koin bypass, ADB, emulator, installation, ARTEMIS, commit, production
repair, live routes, proof, scan or ledger publication ran. Original RED343 and
GREEN95 artifact bytes, candidate sources, and original test/support stay exact.
DI creation, hardware/process-death, filesystem unlink, empirical accuracy and
performance remain NOT_RUN. Fresh HIGH assertion/policy review is pending.
