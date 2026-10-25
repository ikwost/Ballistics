---
type: Regression Protocol
title: U06 saved image discard repair protocol
description: Pins the holder-only candidate and successful-save controls before native execution.
tags: [audit, favorites, regression]
sources:
  - resource: ../u06-saved-image-discard-reg-v1/protocol.md
status: draft
---

# U06 saved image discard repair protocol

Root relayed fresh HIGH approval of the exact holder-only candidate: exclude baselineUri in discardImages final filtering. No other holder behavior, ViewModel, fixture, persistence implementation, schema, resource or build configuration changes are authorized. U06/APP09 cleanup-request semantics only; broader IDs remain qualified.

Prospective oracle: retain all 19 existing tests/assertions; three prior discard failures must pass with no baseline X cleanup request while the saved record remains X and no writes occur. Add two positive actual-ViewModel controls: successful X-to-Y replacement and successful X removal. Both must persist through the actual SaveFavoriteProfileUseCase/SelectActiveProfileUseCase into the existing fake repository, yielding exactly two repository save calls, an active persisted profile with Y/null respectively, X cleanup started/completed exactly once, no Y cleanup, saveSuccess true, isSaving false, draft cleared. Do not assign expected persisted state after SaveProfile. The unchanged fixture already exposes profiles, writes, activeProfile and cleanup counters; no fixture adaptation is necessary.

All 21 methods use actual VM actions and real use cases with deterministic fake repositories and coroutine virtual time. These establish software persistence/active-selection observations and cleanup requests, not real Room commits, file deletion or physical device behavior. The baseline guard cannot revoke an already-entered filesystem deletion; broader URI reuse remains qualified. discardDraft resets imageRecords synchronously; captured authorized saves retain their own records.

Execute only & ./scripts/agent/run_test.ps1 -Module :feature:favorites:impl -Class ProfileAsyncPublicationTest -q. Preserve native exit, UTC bounds, runner stdout/stderr and fresh test XML with system outputs. Runner output is a summary, not complete Gradle logs. Expected 21 PASS is prospective until actual XML. No DI/init/config bypass, install, clean, device or ARTEMIS operation. Frozen prior RED manifest remains unchanged; historical-aliases.json binds six prior external identities to byte-exact snapshots. New review remains pending after native GREEN.