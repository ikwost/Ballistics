---
type: Audit Report
title: Gaussian diagnostic sources metadata preservation
description: Adds required sources to two historical diagnostic documents while preserving and validating their complete original bytes.
tags: [documentation, audit, archival]
sources:
  - resource: ../s2-wez-gaussian-diagnostics-v1/review-manifest.json
  - resource: ../wind-raw-diff-archival-v1/next-metadata-handoff.json
  - resource: review-plan.json
  - resource: ../../../../../scripts/agent/common.ps1
  - resource: ../../../../../scripts/agent/test_gaussian_metadata.ps1
status: draft
---

# Gaussian diagnostic sources metadata preservation

The continuation recovered the latest wind archive checkpoint rather than
restarting the older root handoff. Independent read-only review approved that
bounded archive and supplied the separate metadata plan in `review-plan.json`.
The original wind packet and its failed Gaussian metadata gate remain unchanged.
A fresh baseline project check reproduced exactly two missing-sources failures.

The two Gaussian documents already had frontmatter. Each current view inserts
only its fixed literal sources block immediately before the unique original
`status: draft` marker within that first frontmatter. Every preceding and
following original byte remains in the same order. This includes original body
text, line endings, trailing spaces and final bytes. No second frontmatter is
prepended. The recovery protocol cites its capture helper and original prelaunch;
the report cites its original protocol, source freeze, fresh XML and separate
cached recovery outcome.

## Original identity and exact transform

The original Gaussian source manifest remains 13,024 bytes, SHA256
`DE66F88D36D300721D346C6FBBDE7373744B04DA5E3A8C1C5DD29F5F7C38B0E7`,
with its unchanged 87-byte sidecar and all 55 original records. Exactly two
complete original Markdown payloads are retained in `original-documents.zip`
under their exact logical source paths. The recovery protocol original is
1,832 bytes, SHA256
`4633870184CE3A9B8ECF54C1050DF5C868CB2DD7E530D4A0A793C77864725845`;
the report original is 4,335 bytes, SHA256
`834D4C7950B7D235D98491A1C5DC1753E99EEBFB77F26844FB6C60710F9C6A6F`.
Their insertions occur at byte offsets 232 and 272 respectively. The new view
manifest records both original and current pins and the complete archive pin.

The separate exactly-one `GaussianMetadataViews` registration requires both
rows to validate before returning either alias. It validates strict fields and
types, duplicate JSON keys, exact-case safe paths without reparse components,
the original container/schema/55-record identity and sidecar, exactly two safe
regular ZIP entries and complete raw payloads, the first-frontmatter marker and
offset, and complete current reconstruction from the fixed literal insertion.
All other 53 original records must retain their original bytes. The two
historical owned-source records in the original manifest remain historical;
this resolver does not certify their current application implementation.

Any failure returns zero qualifications. The aliases resolve only these two
historical document identities. Existing archival families remain unchanged.
Ordinary live text hygiene, local references, project metadata and deterministic
index checks still apply to every current document. This grants no general
historical packet exemption and supplies no scientific or runtime approval.

## Verification and preservation

`baseline.json` pins 11,566 inherited Git-listed regular files outside this new
leaf. HEAD, normal/all-untracked status and full staged/unstaged binary diffs
were captured before inherited edits. `original-identity.json` and the archive
were created only after all 55 original Gaussian records matched. New gate
streams use unique system TEMP files and are copied only after the command exits.

The first baseline launcher failed before child creation because Windows did
not resolve a relative forward-slash executable. Its correction resolves the
existing executable to an absolute path; no installation occurred. The first
focused attempt failed during fixture setup and its cleanup diagnostic obscured
the original exception. The second preserved the actual missing ZIP assembly
diagnostic. Inspection also identified three additional existing source-manifest
fields omitted from the first strict schema declaration. The fixture now loads
the ZIP assembly explicitly and the declaration includes the full pinned source
schema. Both failed captures remain. The third focused run passed all 87 checks.

Focused negative cases cover registrations, fields/types, row identity/count,
offsets, source/sidecar pins, ZIP inventory/nonregular entries/payloads, repinned
live edits including altered/duplicate sources and second frontmatter, line/body/
final-byte changes, changed retained originals, duplicate JSON keys and reparse
ancestors. A bad second row returns no first-row qualification. Ordinary link
and hygiene failures are checked independently. The fresh project baseline and
final project/index gates separately exercise actual metadata and navigation.

Actual native exits and closed-stream pins are recorded in `gate-outcomes.json`.
Final preservation and review records are separate from the historical Gaussian
application evidence. No application production, test, resource, build/schema or
old native evidence is changed. No application test, benchmark, dependency
installation, commit, ARTEMIS, emulator, ADB, UI or physical-device action runs.
The original three-test Gaussian observations, cached command recovery and
scientific limitations remain unchanged. The wider nondevice queue and final
source-scan publication remain pending.
