---
type: Reference
title: Source discovery archival context repair
description: Excludes eight exact frozen source-copy contexts from current production discovery while preserving full Git freshness.
tags: [audit, documentation, testing]
sources:
  - resource: preimplementation-oracles.json
  - resource: discovery-comparison.json
  - resource: preservation.json
status: draft
---

The scanner classified historical source copies as current production because their archived workspace paths still contain the literal src/main segments. The repair adds eight exact workspace-relative prefixes, each ending in a slash, and rejects those prefixes at the start of production_path. The previous literal src/main rule and build/.gradle exclusions remain unchanged. There is no module-root allowlist, blanket documentation exclusion, wildcard or directory-name exclusion.

The [independent test protocol](preimplementation-oracles.json) and complete test source were frozen before the implementation. The two named exclusion tests produced genuine assertion RED against the unchanged source: two tests, 48 subcase failures, zero errors, exit one. The [raw capture](baseline-red.stderr.log) preserves all failures. After the minimal change, the [full scanner suite](scanner-green.stderr.log) passes 47 tests, exit zero: all 41 prior regressions plus six frozen additions. No fixture changes occurred between RED and GREEN.

The new tests cover all eight literal contexts from cached, untracked, staged deletion and both rename endpoints; exact prefix boundaries and case; unknown real modules and unfamiliar archival contexts remaining REVIEW; archived route rejection and current-only inverse credit; and an archived Git status change still invalidating the full snapshot. Existing input/index/HEAD/source/output/staging/publication and strict binary caller-proof regressions remain intact. Tests use hermetic temporary workspaces; no production publication or application test was performed.

The [read-only discovery comparison](discovery-comparison.json) changes 766 discovered paths to exactly 446 current routes by removing exactly 320 preserved historical copies. Context counts are 9, 6, 4, 96, 7, 7, 95 and 96. No current route was lost. Every original archived source byte remains unchanged. All other scanner functions/classes and the preexisting production_path body remain structurally identical. Full Git status freshness is retained; excluded discovery is not excluded status.

The [preservation record](preservation.json) binds the prior recovery packet, its 446 routing rows, completed docgate evidence, historical generator/source scan, current scan pair and all 320 copies. Physical resource presentation remains separate REVIEW/AUDITED_OPEN; this scope fix grants no scientific, runtime, translation or performance approval. The current source-scan pair was not published. The final reconciliation matrix remains parent-owned.

Documentation verification is captured separately after valid metadata and ordinary deterministic indexes are ready. The general 573-assertion helper gate is NOT_RUN here: parent explicitly deferred it to final combined verification after all remaining Python tooling changes. Native application tests, benchmarks, device checks, installs and commits are NOT_RUN by scope.

Actual documentation outcome: FAIL, execution tool exit one after a terminating GetFullPath exception. The [diagnostic](docs-gate-diagnostic.json) identifies an absolute Markdown target inside the preserved prior recovery transcript whole-file-receipt-35935.txt. The [receipt](docs-gate.json) discloses that the original capture assignment terminated before its stream/UTC receipt could be written; exception text is transcribed, with no invented boundaries. This task leaves the frozen transcript and helper policy unchanged. The scanner repair remains 47-test GREEN; separate parent disposition is required for this documentation issue.
