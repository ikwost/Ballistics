---
type: Audit Report
title: Historical snapshot relative-link source context
description: Registers one frozen U06 snapshot's original link parent while retaining ordinary document and hygiene checks.
tags: [documentation, audit, archival]
sources:
  - resource: ../u06-saved-image-discard-reg-v1/execution-report.md
  - resource: ../s2-wind-preparation-v1/ROOT_RELAYED_HIGH_PLAN.txt
  - resource: ../../../../../scripts/agent/common.ps1
  - resource: ../../../../../scripts/agent/verify_docs.ps1
  - resource: ../../../../../scripts/agent/test_document_source_contexts.ps1
status: draft
---

# Historical snapshot relative-link source context

The frozen U06 historical reference index retains38 relative links authored at
the original `docs/audits/math/reference/index.md` parent. The ordinary checker
previously resolved them at the snapshot's later storage leaf and reported38
missing targets. A separate exactly-one `DocumentSourceContexts` registration
now validates the supplement and supplies only that original parent. All38
ordinary resolver calls remain active. Historical FAIL38 observations remain
unchanged evidence; this supplement contains fresh gate results separately.

The physical TXT remains the document for diagnostics, text hygiene and
self-anchors. Linked anchors inspect their actual linked files. URL, repo,
bundle-root and native absolute-path semantics retain their existing behavior.
Unregistered Markdown, TXT, llms and old archival files acquire no context.
The current logical index is never substituted as the self-anchor document.

## Exact registration and boundaries

`source-context-manifest.json` binds the original logical path, unchanged4686-byte
snapshot SHA256 `5C85A2CA232A1EF5E5DBC639F70A667D6C12395CA298D43CC552AAF715CA9A89`,
13286-byte original container SHA256
`3F494FF062B2326C8F7940457233B9C7D9411B06B61DA47246A2A67AD21D660F`,
87-byte sidecar SHA256
`565EA1EE44C6C60A703F3D1BC28F6FEA976189FA1B66905AD4CB3E23A9E173C9`,
and exactly one matching container record. No new raw snapshot copy was made.
The unchanged source report identifies the original navigation capture.

The validator requires strict fields/types, safe exact-case paths, no traversal
or reparse ancestry, a matching registered supplement hash, all source byte pins,
digest-sidecar binding, the exact original container schema/contract and unique
records. Any invalid registration reports a gate error and returns an empty
qualification. Every other source-container entry is schema-checked without
asserting its historical bytes equal a current live file. Legitimate later
application fixes and archival aliases remain separate evidence.

Ordinary inventory, resource/reference checks, UTF-8, BOM, control characters,
mojibake, fence parsing, helper syntax, OKF metadata and deterministic indexes
remain active. The four Target/Timer discovery-index registrations and all
other historical qualification contracts are unchanged. This is relative-link
context only, never certification of historical target bytes, numerical
correctness or native application behavior.

## Verification and preservation

The focused suite exercises83 assertions: valid context and missing targets,
all38 live references, physical self-anchors versus current logical headings,
actual linked anchors, unregistered TXT/llms/Markdown, duplicate/missing entries,
schema/type/path/hash/size/sidecar tampering, unsafe case/traversal/absolute/
provider paths, reparse ancestors, malformed duplicate-key JSON and fail-closed
qualification. Repinned control-character content still fails ordinary hygiene;
BOM and invalid UTF-8 are rejected and remain hygiene failures. Existing
local-link and full helper suites supply the unchanged old archival/resolver
checks. Actual commands, complete file-backed stdout/stderr and exit codes are
saved as gate captures and summarized in `gate-outcomes.json`.

The first capture launcher could not find PowerShell on PATH and executed no
gate. It now resolves the existing system executable explicitly. The first
executed focused suite failed one test-fixture array-expression assertion for an
absolute target; the resolver was correct. Correcting that fixture expression
produced83/83 PASS. Both failure histories are retained; no product change or
native test rerun followed. No dependencies were installed.

The first full documentation attempt exited1 when ordinary text hygiene tried
to read the still-open stderr capture inside the document inventory. The first
full helper attempt likewise reached572 assertions but its dossier check could
not hash its own open stderr capture and consequently produced no dossier. Active
captures now stage outside registered document roots and are archived only
after process exit. The failed complete capture remains in this packet; no
document extension or hygiene check was excluded to accommodate logging.

Final corrected-placement results are focused83/83 PASS and ordinary links43/43
PASS; the full helper suite FAIL1 across575 assertions because its generated
dossier retains historical mojibake. The final documentation gate exits1 with46
errors: two hygiene findings plus44 extracted missing references, all from the
two frozen wind execution files named in `wind-diff-archival-handoff.json`.
The38 U06 snapshot-relative failures are resolved. OKF was NOT_RUN by the full
gate because ordinary checks exited early. These are actual gate outcomes,
not a universal documentation PASS. No third helper or documentation run occurred.

Those frozen raw Git diff captures include removed historical mojibake and
relative references from multiple original source documents. Their bytes and
original manifest remain untouched. The next append-only archival/escaped-view
repair is parent-owned and outside this packet. A targeted dossier generation
exited0 with zero extracted links and a mojibake hygiene finding; a faster
per-source inspection isolated the exact two inputs. An inefficient whole-dossier
provenance scan was interrupted through its own session before publishing any
output. The final author preservation/metadata checks cover the completed report;
these evidence-only additions after the executed gates change no helper behavior,
registration, title, description or navigation entry.

New baseline HEAD, full status and full worktree/index diffs are archived with
input byte pins. The application/source/test/resource cohort and every file in
the frozen U06 and wind packets retain their baseline bytes. Task-owned helper
edits, workflow text and the reference navigation update are explicit exceptions.
The main progress checklist remains parent-owned and untouched. Full preservation
results and authored diffs are in this packet.

The changed reference navigation is archived before rendering its new entry.
`historical-navigation-aliases.json` binds the wind preparation index pin to its
existing native packet ZIP entry, and the later wind execution index pin to this
packet's navigation-before ZIP entry. It verifies those exact archived bytes;
neither old manifest claims an unchanged current reference index. The wind
execution progress-checklist pin remains current and unchanged by this repair.
This explicit alias reconciliation does not mutate old manifest/sidecar bytes
or grant a general reference-check exemption.

The prior native wind packet and its reported21-case results remain frozen and
were not rerun. Root-supplied prospective UI plan correction is retained in
`ROOT_NEXT_UI_PLAN_CORRECTION.txt`; it causes no UI work here. No source scanner,
case matrix, application test, ARTEMIS, device, emulator, install or commit ran.
Fresh independent HIGH review of this documentation repair remains pending.

### [AGENT_HANDSHAKE_RESPONSE]

Agent: doc-maintainer
Status: COMPLETED (bounded repair; independent HIGH pending)
Attempts: launcher NOT_EXECUTED; focused fixture failure then PASS; initial helper/docs capture I/O failures; final outcomes in gate-outcomes.json
Files Touched: three documentation helpers/registry, focused suite/aggregation, workflow, supplement and reference index
Verification: actual focused/helper/docs outcomes in gate-outcomes.json; no application/native execution
Summary: one source-context mapping preserves all38 link checks and historical bytes
