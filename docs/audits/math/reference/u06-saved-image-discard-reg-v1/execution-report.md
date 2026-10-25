---
type: Regression Report
title: U06 saved image discard cleanup request reproduction
description: Records three saved baseline cleanup request failures and sixteen unchanged controls.
tags: [audit, favorites, regression]
sources:
  - resource: ../../../../../feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/ProfileFormOperationOwnership.kt
  - resource: ../../../../../feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/AddEditProfileViewModel.kt
  - resource: ../../../../../feature/favorites/impl/src/test/java/com/eli/ballisticspec/ui/favorites/ProfileAsyncPublicationTest.kt
status: draft
---

# U06 saved image discard cleanup request reproduction

The named native SDK34 Robolectric class ran 19 tests: 16 existing controls PASS and all three new discard regressions FAIL. Native exit is 1. The failures are product assertions after actual ViewModel action/use-case execution, rather than permission, configuration or fixture failures. Production and fixture remain unchanged; no repair was attempted.

| New method | Reached observations before failing assertion | Outcome |
| :--- | :--- | :--- |
| discardingReplacementPreservesPersistedBaselineImage | Load X, select Y, serialized draft contains Y; saved record remains X with no profile write; Y cleanup started and completed exactly once; X also appears in cleanup started | FAIL: saved baseline submitted for cleanup |
| discardingRemovalPreservesPersistedBaselineImage | Load X, remove selection, discard; saved record remains X with no profile write; cleanup started is [X], expected empty | FAIL: saved baseline submitted for cleanup |
| discardThenReopenPreservesSavedBaselineImage | Load X, select Y, discard, actual reopen reads selected X from unchanged saved record with no profile write; X appears in cleanup started | FAIL: rehydrated saved URI was already submitted for cleanup |

Assertions after each first failing assertion were not reached. In particular the X-completed assertions are not independent passing observations. The proof is an unauthorized cleanup request at ImageFileRepository.deleteTempImage through the real CleanUpTempImageUseCase. There is no real file, Room database, pixel restoration, physical URI-reuse or device lifecycle evidence. No claim of actual file deletion or successful image recovery follows from reloading its URI string.

The [preexecution protocol](protocol.md), [source and oracle pins](preexecution-pins.json), frozen source/test/API copies and unchanged fixture precede native execution. [Fresh XML](native-tests.xml), [per-method results](result-summary.json), native-start/end UTC, native-exit and native-runner-summary preserve the run. XML system-out/system-err are also extracted without claiming complete Gradle stdout/stderr: the prescribed runner exposes only its summary/failure tail. XML timestamp freshness is recorded in result-summary.json; all 19 method names are preserved.

A preceding wrapper launch failed because powershell was absent from PATH. It never reached the runner, Gradle or tests, and produced no native exit or XML. Its four original launcher artifacts and diagnostic remain separately named launcher-not-reached-*. The blank launcher-native-exit artifact and outer tool exit 0 are not native success. The sole native test invocation then used the observed absolute WindowsPowerShell executable and the identical authorized named runner arguments. No alternate test harness, DI bypass, init script or dependency/configuration change occurred.

[Preservation checks](preservation-checks.json) retain source/test hashes and verify every original method from earlyEdits to the end of the class is text/byte-identical. Exactly three test methods were added before that block. The current test SHA256 is A8518A69481F0594DF71C0D842CB61D8D1B7777B9AFD1F7FB8F8009B4A561705. The holder remains 2F19484E4E7A4528383DEAB71FAD74A17D84BA0AA0D8931667801A9E8E19CE05 and ViewModel remains 86E09A213905FC066164714D3D09CF6C63DC74EE41F2B8B6E7F30B0C33E507BD. All baseline tracked file hashes and HEAD remain unchanged at the post-native check; owned documentation views are untracked within the existing broad docs/audits worktree addition.

Historical aliases are explicit new snapshots, without repinning old manifests: original live test D7B770C1A486CBEB5A495663781FFE83242315A2D5FD494CBF79F0AFB1D71350 resolves to historical-ProfileAsyncPublicationTest.kt; original progress 730CD2449A78769E24E0D10D395BD802A48CF8ADABDC71FC736D1F2F63FA10F7 resolves to historical-progress-checklist.md.txt; prior reference index 5C85A2CA232A1EF5E5DBC639F70A667D6C12395CA298D43CC552AAF715CA9A89 resolves to historical-reference-index.md.txt. Current aliases are not automatically registered with unrelated historical validators. Parent consolidation owns any required registration.

Local packet UTF-8/BOM, frontmatter/local links, deterministic two-index views, preservation and native evidence checks are performed here. Full verify_docs, verify_strings and helper regressions are NOT_RUN: no helpers/resources were changed and root owns batched documentation verification. Physical/device checks are DEFERRED. HIGH/root must review this RED before a separately authorized production repair. Current matrix, routing, source pair and all older frozen packets remain unchanged.
