---
type: Reference
title: BallisticSpec OKF profile
description: Defines the documentation bundle and its local validation policy.
tags: [documentation, okf]
sources:
  - resource: https://github.com/GoogleCloudPlatform/open-knowledge-format/blob/ad30107c31c06aec8a7d5636e0d1058118604e6f/SPEC.md
status: stable
---

# BallisticSpec OKF profile

`docs/` is the Open Knowledge Format (OKF) v0.2 bundle. Distribute it with the
full repository: implementation sources and agent scripts may lead outside the
bundle. Curated [feature](features/index.md) and
[architecture](architecture/index.md) concepts describe current behavior.
Skills remain concise operational triggers that link here; ADRs retain decisions
and rationale. APP follow-ups are centralized in the
[requirements register](architecture/implementation-status.md).
Feature and technical architecture contracts cite implementation or configuration
directly. Governance and historical records may cite repository instructions or
historical sources. Skills are operational entry points, never evidence for the
contracts they link to.

The [pinned v0.2 specification](https://github.com/GoogleCloudPlatform/open-knowledge-format/blob/ad30107c31c06aec8a7d5636e0d1058118604e6f/SPEC.md)
defines the portable core. Concept `type` is its sole always-required field.
Unknown type names and metadata are valid. Missing indexes, optional metadata
families and broken links do not invalidate structural conformance. The bundle
root `index.md` carries only `okf_version: '0.2'`; nested indexes have no
frontmatter. Reserved `log.md` files, if added, use date headings.

The project profile additionally requires title, one-sentence description,
tags, sources and explicit lifecycle status on its concepts. Existing files
and historical scope descriptions ground source entries; generated or verified
timestamps are only added when there is real evidence. Project checks require
local references to resolve in the full checkout. These are local publishing
rules and are reported separately from OKF structural and optional-family
diagnostics.

Run `& ./scripts/agent/verify_okf.ps1` from the repository root. The wrapper
requires a prepared Python 3.13+ environment with PyYAML 6.0.3 and never
installs packages. To prepare it manually, create `.venv-docs` with Python
and install `scripts/okf/requirements.txt`. The Python CLI supports `check`
with `--profile spec|project` and `indexes --check`. Index generation is
deterministic and must be committed intentionally after review.
