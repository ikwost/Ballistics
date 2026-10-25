---
type: Reference
title: Favorites constructor default Save compatibility
description: Records the bounded constructor readiness policy adjustment and fresh named regression evidence with retained failures.
tags: [favorites, regression, asynchronous, ownership]
sources:
  - resource: ../../../../../feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/ProfileFormOperationOwnership.kt
  - resource: ../../../../../feature/favorites/impl/src/test/java/com/eli/ballisticspec/ui/favorites/ProfileConstructorDefaultSaveCompatibilityTest.kt
  - resource: ../favorites-readiness-cleanup-remediation-v1/remediation-report.md
status: stable
---

# Favorites constructor default Save compatibility

The HIGH decision is APPROVED_BOUNDED_POLICY_ADJUSTMENT: constructor/default new-form readiness is true; accepted Init pending is false; Reset is false; owned Init completion is true. This phase changes only the initial private holder `ready` value from false to true. Initial `initialized=false`, `profileId=null` and `initializer=null` remain. Synchronous beginInitialization reset, ordered edit replay, busy handling, immutable capture, publication ownership and cleanup guards remain unchanged. The complete ViewModel and ammunition section retain their prior candidate bytes.

A separate positive constructor/default regression and its [independent oracle](positive-oracle.json) were recorded before execution. The actual fixture and save/selection use cases exercise a valid form without any Init action, generated UUID, intended tagged fields, activation, held-write busy state, draft clearing and consumable owned success. Actual RED returned native 1 with 1 FAIL: zero writes instead of one. After the one-line correction, the unchanged new test returned native 0 with 1 PASS. The sandbox AccessDenied attempt returned native 5 before Gradle and contributes no tests. [RED tested pins](positive-red-tested-pins.json) identify the prior holder; GREEN outcome records identify the corrected ViewModel and holder tested pins. The capture helper allowlist mistakenly names AddEditProfileAmmunitionSection.kt, so per-run records omit the actual BallisticAmmunitionBallisticsSection.kt. That section is bound by unchanged baseline/final SHA256 82AFEB910F188512B7AA59BADF679DFE70FE2D6671284919609F14B919614BE4, its current snapshot and preservation; no per-run section-pin claim is made. Already captured outcomes remain unchanged.

The unchanged original AddEditProfileViewModelTest freshly passes 81/81, including `saveProfile when successful sets saveSuccess state and saves entity` and `metricVelocitySaveRetainsRawValueUnitAndCanonicalCalibration`. These were established positive constructor contracts, and their preceding failures remain meaningful preserved regression evidence. No metric test, older regression source, fixture, oracle or earlier report was edited.

Fresh complete candidate execution totals 188 cases: 186 PASS, 2 FAIL, no errors/skips. Original three regressions pass 27/27; eleven compatibility classes pass 147/147; the added constructor positive passes 1/1. Full unchanged readiness is 7 PASS/1 FAIL (native 1), and full unchanged cleanup is 4 PASS/1 FAIL (native 1). These are not full GREEN results. [Matrix summary](matrix-summary.json) and per-run outcome/XML/native capture artifacts provide the exact selected cases, native exits, suite timestamps and tested pins.

The readiness failure `saveBeforeAnyAcceptedInitializationRejectsWithoutDefaultProfileEffects` is WITHDRAWN_POLICY_ORACLE. Its source, old outputs and fresh failing result remain unchanged. The chronological thirteen-case disposition is ten supported prior failures fixed, one held-save control passing, one withdrawn policy failure retained, and one started-delete failure unresolved. This supersedes the preceding report's eleven-supported-failures interpretation without rewriting that history.

The cleanup failure `alreadyStartedSuspendedDeletionCannotCompleteAfterBSelectsX` remains unresolved: a before-call guard cannot revoke a deletion already started through the unchanged repository API. Actual UI reuse of the exact old URI and an actual disk unlink race remain unproved. No cancellation, new cleanup API, deferred queue or cross-repository atomicity repair was introduced.

Seven normal named runs returned native 0 but contained historical XML suite timestamps despite current filesystem modification times. They are preserved and explicitly [excluded](excluded-reused-xml.json). Distinct fully qualified supported named selectors freshly reran each complete class, and only those fresh results count. The earlier mtime-only `fresh_xml` flags are superseded by the exclusion record; XML suite timestamps after invocation start govern actual execution evidence. No init script or Koin compileSafety bypass was used. Native captures are runner output, not complete Gradle stdout/stderr.

The [baseline preservation](baseline-preservation.json) records 7,991 pre-write file pins and [full inherited diff](baseline-full.diff). [Preservation result](preservation.json) distinguishes the one authorized holder change and generated discovery indexes from exact retained baseline bytes. Original RED343, prior new RED32, candidate packets and GREEN's 94 unchanged live artifacts plus its byte-exact historical raw-report alias remain preserved; no all-95-live claim is made. Public API, persistence schemas, resources, DI, build configuration, numerical/unit policies and routes remain unchanged.

The new packet has Reference frontmatter, all future capture filenames precede final discovery/index/documentation gates, and its final manifest excludes its own hash. Fresh whole-file HIGH review remains required for all three production sources across B13, B17, B21, U03, U04, U06, U11, U19, U20, U22 and U23, with the holder classified under U06. Source snapshots and current pins are in [the review packet](constructor-review-packet.json). No HIGH approval is claimed by this execution phase.

DI creation, emulator/ADB/UI, hardware/process-death, disk unlink, runtime/allocation and broader failed-read fallback behavior remain NOT_RUN. Empirical/scientific accuracy remains UNVERIFIED. Documentation/OKF gates validate metadata, references and indexes only. No commit, installation, reset, cache deletion, direct or unfiltered Gradle invocation, or ARTEMIS occurred.
