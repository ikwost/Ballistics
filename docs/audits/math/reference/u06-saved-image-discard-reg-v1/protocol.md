---
type: Regression Protocol
title: U06 saved image discard regression protocol
description: Freezes saved baseline retention through actual Favorites discard actions.
tags: [audit, favorites, regression]
sources:
  - resource: ../../../../../feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/ProfileFormOperationOwnership.kt
  - resource: ../../../../../feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/AddEditProfileViewModel.kt
  - resource: ../../../../../feature/favorites/impl/src/test/java/com/eli/ballisticspec/ui/favorites/ProfileAsyncPublicationTest.kt
status: draft
---

# U06 saved image discard regression protocol

HIGH /root/plan_failure_ownership and root authorize exactly three new regressions in the existing ProfileAsyncPublicationTest; production, fixture, existing assertions, public APIs, schemas, resources and build configuration remain unchanged. Current source review predicts an unauthorized cleanup request for a saved baseline: discardImages includes unreserved replaced images while its baseline comparison guards only the selected URI. This source prediction is not a runtime result.

Independent prospective software retention oracle: discarding unsaved edits must preserve an unchanged saved record's baseline image X. Selecting draft Y then discarding must request Y cleanup exactly once and never X. Removing X then discarding must request no image cleanup. Replacement/discard/reopen must read X from the unchanged saved record without any X cleanup request. Every case verifies no profile write and the unchanged saved record. X is file:///cache/profile_photo_baseline_X.jpg and Y is file:///cache/profile_photo_draft_Y.jpg; URI strings are synthetic identifiers, not real files.

All three tests use actual InitWithProfile, ImageUriSelected/RemoveImage, DiscardDraft and reopen actions through AddEditProfileViewModel. SDK34 Robolectric and StandardTestDispatcher runCurrent drain actual coroutines. The unchanged fixture wires actual GetProfileByIdUseCase and CleanUpTempImageUseCase to observable repository interfaces. PublicationImageRepository.started/completed records real deleteTempImage requests; no copied ownership algorithm, artificial callback, observer injection, real filesystem or device is involved. The repository list represents saved records, not a Room runtime. No claim of real file deletion, restored image pixels, or physical URI reuse follows.

Preserve the existing full-class ownership controls unchanged. Freeze source, tests, fixture, cleanup API and this oracle before the single named native invocation: `& ./scripts/agent/run_test.ps1 -Module :feature:favorites:impl -Class ProfileAsyncPublicationTest -q`. The runner retains only its summary/failure tail; capture that output and fresh native XML including system-out/system-err separately, without claiming complete Gradle logs. Preserve native exit and UTC bounds. Permission/configuration/fixture failures are NOT_REACHED, separately from observed product assertion failures; no failure count is preset. No DI bypass, alternate init script, dependency installs, cache deletion, device work or production repair is authorized. Root/HIGH review actual RED before any repair assignment.

The original test's historical SHA256 D7B770C1A486CBEB5A495663781FFE83242315A2D5FD494CBF79F0AFB1D71350 resolves to historical-ProfileAsyncPublicationTest.kt in this packet. Old frozen manifests remain unchanged. The fixture SHA256 D3B8850E14BEB63838F2820C85F6C998514AE4C9442D3547D2E5106E149701BB remains live and is also copied here. Baseline HEAD/status/staged and tracked worktree diffs are captured before test edits.
