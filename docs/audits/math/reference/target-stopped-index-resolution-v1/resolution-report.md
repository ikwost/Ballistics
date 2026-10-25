---
type: Reference
title: Target stopped index archival resolution
description: Preserves the original stopped Target discovery index while binding its current deterministic navigation view.
tags: [audit, documentation, archival]
sources:
  - resource: resolution-manifest.json
  - resource: ../target-async-repair-v1/review-packet.json
  - resource: ../target-async-repair-v1/design-checkpoint.md
  - resource: ../../../../../scripts/agent/common.ps1
status: stable
---

# Target stopped index archival resolution

The stopped Target checkpoint remains **INCOMPLETE**. Its original 24-record
manifest and digest sidecar are unchanged. The historical record resolves as
**23 unchanged live artifacts plus one archived original index**. The old logical
index now contains the unchanged OKF renderer's current discovery text.

The original 154-byte index is retained byte for byte in
[index.original.snapshot](index.original.snapshot), SHA256
`9FCCBE4A03C05A90C8F4B28A79106BFF43E936172181E99153A88EB19F50A891`.
The current 236-byte view has SHA256
`10F6BA691B94E909C7C51AC9A4B57CE9F1848BF4B082CFE0A58D862494ABB8BE`.
The actual existing renderer was compared with that independently planned pin
before replacing the logical index, after validating the archived original.

[resolution-manifest.json](resolution-manifest.json) separately pins the old
manifest, 65-byte digest sidecar, source root, 24 original records, exact index
record, snapshot and current live view. The single `FrozenDiscoveryIndexViews`
registration is separate from the H01 and Favorites archival contracts.
It rejects malformed contracts, unsupported transforms, duplicate or unsafe paths,
case drift, reparse components, changed retained artifacts and incorrect byte pins.
No qualification is returned until every check succeeds.

Direct consumers of the old manifest must resolve its exact index record through
this supplement to obtain the historical bytes. Hashing the changed live index
against the historical pin will fail. No report or general artifact alias is granted.

Successful archival binding grants no UTF-8, Markdown, metadata or freshness
exemption. The unchanged OKF renderer and ordinary project checks still inspect
the live current view. Independent fixtures cover rebound stale content and
rebound syntax/metadata failures to preserve that distinction.

The separate hygiene repair applies the existing fence algorithm only to `.md`
(case insensitive), after the existing encoding, BOM, control and mojibake checks.
All those checks retain their original diagnostic strings for every format;
PowerShell parsing remains independently checked. Shared's frozen traceback and
all 146 recorded artifacts retain their original bytes.

[preparation.json](preparation.json) records the pre-replacement comparisons and
the initial RED capture limitation. The RED run observed seven failures across
55 assertions: six non-Markdown false fence errors and the not-yet-created
resolver. Its native exit code is retained; its initial stream redirection did
not capture Write-Host diagnostics in the saved log. Subsequent prescribed gate
captures use all PowerShell streams and UTF-8 without BOM.

The fixture snapshots and their freeze records precede their executions.
No application code, resource, Gradle configuration or native tests were changed
or executed. No fresh scientific approval follows from this documentation repair.
Current scan publication remains deferred to the parent after all other work.

## Actual verification outcomes

The all-stream UTF-8 captures and exact UTC/exit receipts are summarized in
[gate-outcomes.json](gate-outcomes.json).

| Command | Outcome |
| --- | --- |
| `test_agent_tools.ps1` | PASS, exit 0; 423 assertions, including H01/Favorites and the new archival/format/gate-independence fixtures. |
| Named OKF index determinism/no-write test | PASS, exit 0; one test. |
| `verify_docs.ps1` | FAIL, exit 1; frozen timer v1 protocol index points to missing protocol.md. |
| `verify_okf.ps1` | FAIL, exit 1; three frozen timer nested indexes have frontmatter; H04 result report has invalid lifecycle status and lacks sources. |

These five OKF diagnostics and the separate missing-link failure belong to
inherited packets outside this repair. Their bytes remain preserved for a
separate bounded assignment. The OKF wrapper stops before its ordinary index
freshness stage when project validation fails. Read-only renderer comparison
also identified the two unchanged frozen timer root indexes as stale.

The whole inherited diff whitespace check returns 1 for an unchanged pre-task
Favorites fixture line in test_agent_tools.ps1. Newly added lines contain no
trailing whitespace. No existing whitespace was repaired.

[preservation.json](preservation.json) verifies 146/146 unchanged Shared artifacts,
Target's 23 unchanged live artifacts plus the archived original index, and no
changes outside eight authorized existing paths among 10,540 baseline files.
The OKF implementation, wrapper and current scan pair are unchanged. New ordinary
indexes were generated only for this supplement, the continuation and H04 leaves,
and their shared reference directory; frozen timer indexes remain untouched.
