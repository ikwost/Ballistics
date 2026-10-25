---
type: Regression Report
title: U06 saved image discard holder repair
description: Records the baseline guard and twenty-one passing actual ViewModel controls.
tags: [audit, favorites, regression]
sources:
  - resource: protocol.md
  - resource: ../u06-saved-image-discard-reg-v1/execution-report.md
status: draft
---

# U06 saved image discard holder repair

The approved production change is one expression in ProfileFormOperationOwnership.discardImages: exclude the saved baseline URI alongside authorized-save retention. recordImageReplacement, captureSave, canCleanImage, finishSave, reservations and authorized saves are unchanged. No ViewModel or fixture modification was needed. U06/APP09 semantic scope only; no broader finding is closed here.

The single named native invocation, & ./scripts/agent/run_test.ps1 -Module :feature:favorites:impl -Class ProfileAsyncPublicationTest -q, completed with exit 0. Fresh native XML records 21 tests, 21 PASS, zero failures, errors or skips. All original 19 test methods/assertions remain unchanged. The prior three failures now pass: replacement/discard, removal/discard and discard/reopen never request cleanup of saved X while the record remains X and no save occurs. Two added controls pass through actual VM actions and save/active-selection use cases: saved X becomes Y or null, both repository write calls contain the expected image, the persisted fake row equals the active fake profile, X cleanup starts/completes exactly once, Y is never cleaned, and completion is successful and nonbusy with the draft cleared.

These are deterministic fake repository and cleanup-request observations. They do not establish real Room commits, physical deletion or device/UI behavior. The guard cannot revoke filesystem deletion already entered by another operation; broader reuse boundaries remain qualified. Physical work is DEFERRED. Fresh whole-holder HIGH review is PENDING. No matrix, routing, current source-pair or final approval update is claimed.

[Protocol](protocol.md) and preexecution-pins.json froze the candidate, two new controls and oracle before GREEN. native-start/end-utc.txt bound execution; native-tests.xml and separate system outputs preserve native evidence. native-runner-stdout/stderr.txt contain the runner's actual output (its success summary, not complete Gradle logs). result-summary.json lists all 21 actual outcomes. The existing absolute Windows PowerShell executable launched the unchanged named runner; scoped execution escalation was used for the previously established wrapper restriction. No alternate init script, DI bypass, dependency install, cache deletion or global configuration change occurred. One native attempt; no failed repair hypothesis.

The prior RED manifest remains SHA256 3F494FF062B2326C8F7940457233B9C7D9411B06B61DA47246A2A67AD21D660F and all 36 internal records retain their bytes. historical-aliases.json binds all six old external-at-freeze records to snapshots made before edits; old manifests were not repinned. Two old external identities stay live unchanged (VM/fixture); four changed identities resolve through snapshots (holder/test/progress/reference index). All six snapshots retain the original identities. baseline HEAD/status/index/worktree/tracked pins and preservation-checks.json preserve the large inherited user diff. Unowned tracked hashes, HEAD/index, fixture/VM, frozen prior packet and preexecution pins were checked unchanged. Existing 19 methods were compared as a complete unchanged suffix; holder compared against exactly the approved single-expression replacement. Local UTF-8/BOM, links, metadata and owned discovery-index checks are separate from full repository documentation gates, deferred to root consolidation.

### [AGENT_HANDSHAKE_RESPONSE]

Agent: test-engineer with explicit holder implementation authorization
Status: COMPLETED
Attempts: 1
Files Touched: holder; ProfileAsyncPublicationTest; new u06-saved-image-discard-repair-v1 evidence; continuation progress; reference index
Verification: named ProfileAsyncPublicationTest -> PASS (0), 21/21; local packet checks -> PASS; full docs/strings/helpers -> NOT_RUN (root consolidation); device/physical -> NOT_RUN (DEFERRED)
Summary: holder repair and positive controls GREEN; fresh HIGH whole-holder review pending.