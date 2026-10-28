---
type: Reference
title: BallisticSpec OKF profile
description: Defines the documentation bundle and its local validation policy.
tags: [documentation, okf]
sources:
  - resource: ../scripts/agent/verify_docs.ps1
  - resource: ../scripts/agent/documentation.psd1
  - resource: audits/math/build_source_scan.py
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

## Project documentation tooling: source reconciliation

These are local tooling rules, separate from portable OKF conformance. Editing a
frozen input can invalidate the current source-scan context. Documentation checks
do not renew source-scan freshness or scientific evidence. Preserve historical
manifest pins; publish a new current scan only within an authorized scan task.

The current math reconciliation tool is `docs/audits/math/build_source_scan.py`.
Import and default invocation write nothing; `--finalize` is refused. Explicit
`--current-worktree` publishes only `source-scan-current.md` and its JSON manifest;
`--check-current` reads and checks their coherence and frozen source/input/Git
state. The historical scan and archived generator stay unchanged. Routes identify
exact paths, source hashes, anchors and proposed roles; REVIEW is required for
unclassified code, changed hashes and unknown branches, including mapped files.
Resource exclusions use exact recorded paths and hashes for executable-formula screening only; absence of Kotlin/Java does not prove absence of math data, labels or physical bounds. These resource concerns remain a separate REVIEW handoff. Reviewed-mapping routes become MAPPED only with valid inventory IDs, nonempty
anchors, an exact unchanged source hash and a pinned whole-file branch review
attestation with explicit provenance. The attestation row must match the route's
path, hash, IDs, anchors and reason; proof bytes join frozen inputs. Mapping approval
is source routing evidence, never scientific PASS. Subset reviews remain REVIEW.
Binary resources remain REVIEW unless an exact path/raw hash reviewed-exclusion
has pinned verified nonphysical cosmetic caller-use evidence; no extension-wide
exclusion is allowed. Deleted and unreadable paths remain REVIEW. Physical resource
data and presentation handoffs remain separate from executable-formula screening.
W23 registration text derives from the current inventory.
Regex screening never proves full
calculation coverage or scientific correctness. The dynamic inventory inverse
shows missing routes explicitly. The named stdlib regression command is
`.venv-docs/Scripts/python.exe -B scripts/agent/test_math_source_scan.py`.

Publication creates two unique staging leaves, rechecks sources, inputs, HEAD,
index/stage/shared-index hashes and full status, then compares prior output
existence/hashes and rehashes each target immediately before its replacement. These are optimistic prior-hash/preflight checks under coordinated one-writer ownership, not atomic compare-and-swap or preservation against arbitrary concurrent editors. A race after the last hash check remains unsupported. Markdown replaces first and the manifest last; an interrupted
pair fails validation and is preserved for inspection. Only the exact two output
paths and owned staging leaves are removed from status comparison. A later
unrelated status change, including a new review packet, invalidates freshness;
it requires regeneration. No directory-wide status exclusion is used.

## Invocation-only harnesses

Read this section only for an assignment that explicitly uses these harnesses.

- Optional test-harness switches are `-InitScript <path>` and
  `-NoConfigurationCache`. The init script must be an existing FileSystem file
  inside the workspace; relative paths resolve from that workspace. Missing files,
  directories, provider paths, wildcard paths, outside paths and link/junction
  traversal fail before Gradle launches. A path containing spaces stays one
  argument. The runner appends `--init-script <resolved absolute path>`, then
  `--no-configuration-cache` when requested; class filtering, task and exit-code
  handling are preserved. No arbitrary Gradle argument or task interface is added.
  `-Plan` includes these exact arguments and launches no Gradle process.
- A temporary W03 desktop harness uses the existing Koin plugin's documented
  `compileSafety` option only when that plugin and its extension are present;
  it logs the prior and effective value and fails on absence. This disables DI
  compile validation for that invocation: **DI correctness is NOT_RUN**. It does
  not establish native target math/UI evidence until the named native tests
  actually execute. Build/catalog/DI sources remain unchanged, and no plugin is
  applied by the harness. See [Koin options](https://insert-koin.io/docs/reference/koin-annotations/options/),
  [Koin setup](https://insert-koin.io/docs/setup/compiler-plugin/) and
  [Gradle configuration-cache switches](https://docs.gradle.org/current/userguide/configuration_cache_enabling.html).

### Temporary W03 nonincremental compiler harness

The reviewed invocation-only init script sets each project's extraProperties `kotlin.incremental='false'` in `gradle.beforeProject`, before plugins read/memoize the property. This route was verified against cached KGP2.4.20 source. Selected KotlinCompile tasks must report actual incremental=false; separate doFirst diagnostics prove executed compiler tasks. A selected task without doFirst evidence is not an executed compiler task. Each diagnostic leaf uses CREATE_NEW and explicit UTF-8 without BOM. The existing InitScript/NoConfigurationCache switches retain named-class filtering and fixed task rules.

Normal incremental-cache invalidation after a nonincremental build is documented by [Kotlin compilation and caches](https://kotlinlang.org/docs/gradle-compilation-and-caches.html). No manual cache deletion, clean task, build/catalog/settings edit or user-home init script is part of this harness. Native calls additionally use the previously documented conditional Koin compileSafety bypass; DI correctness remains NOT_RUN. Runner status/failure excerpts are not complete Gradle stdout/stderr. W03 before/after runtime probes used different compilation modes, an additional limitation on causal performance comparisons.

## Historical artifact compatibility

Read the applicable supplement when changing archival registrations or resolving
historical byte identities. These contracts do not exempt live documents from
normal validation.

The separate exactly-one `DocumentSourceContexts` registration binds the U06
historical navigation snapshot to its original logical parent for relative-link
resolution only. Its supplement pins the unchanged snapshot, original container,
digest sidecar and matching container record. Invalid registration reports a gate
error and supplies no context. The physical snapshot remains the document and
self-anchor target; linked anchors read their actual target. TXT and llms links,
ordinary inventory, text hygiene, resources and all other reference checks remain
active. This is neither a historical target-identity claim nor an extension of
the four existing Target/Timer discovery-index views. See the
[source-context supplement](audits/math/reference/source-context-resolution-v1/report.md).

### H01 native capture archival supplement (2026-10-13)

Seven H01 runner captures originally used UTF-16LE with a BOM and failed the
ordinary documentation encoding gate. The original H01 packet manifest and
execution report remain unchanged. The
[resolution supplement](audits/math/reference/native-log-resolution-v1/resolution-report.md)
archives all 31 original files with their exact entry names and raw byte pins.
Its seven live runner views are strict UTF-8 conversions without BOM; every
character, line ending, trailing space and capture boundary is preserved. Historical
raw pins resolve through the supplement to ZIP entries, rather than to converted
live bytes. This is an archival correction and does not rerun native tests.

Documentation verification validates the exact registered supplement manifest,
archive inventory, original source manifest, raw pins, unchanged original files
and reconstructed live views. It rejects changed pins, duplicate aliases,
unexpected entries, traversal and reparse paths. Every live text file continues
through ordinary UTF-8/BOM hygiene. This resolver covers H01 only; it does not
resolve other historical packets or missing raw references. Earlier resource and
Favorites audit pins remain qualified as historical capture pins.

### H01 historical metadata-view supplement (2026-10-13)

The [metadata-view supplement](audits/math/reference/native-log-metadata-v1/resolution-report.md) registers exactly one derived historical report view separately from the seven normalized log views. Its strict UTF-8 prefix is followed by all 3812 archived report bytes, SHA256 D099F482BDECAF7E659186B535DEC745CCAFE5B436A071EFFE6CBB660F36CFB5, preserving CRLF, trailing spaces and final blank lines. The original ZIP, H01 manifest, v1 manifest, logs and historical outputs remain unchanged.

Only successful parent-bound byte reconstruction qualifies the exact report alias for the parent unchanged-live check; absent, duplicate or invalid metadata registration retains failure. Ordinary text hygiene and OKF metadata rules still apply. Fresh gates are recorded in the new packet; earlier native exit-1 metadata/index failures remain historical evidence. No native tests were rerun and no scientific correctness claim follows from metadata or reconstruction.

### Favorites GREEN historical metadata-view supplement (2026-10-13)

The [Favorites metadata-view supplement](audits/math/reference/favorites-green-metadata-v1/resolution-report.md) separately registers the original GREEN report's raw snapshot and metadata prefix. The original 3038-byte report has SHA256 B15017E99F7679FBCFC5F97E0135C513AC7F35C476739EF32DE03555072AFA58; its GREEN source manifest remains SHA256 821854C7C796F7C76EAA4826A193AE89629F3F806C3209D156CC13EB93D46DF2. Historical raw identities resolve as 94 unchanged live artifacts plus one explicitly derived report alias through the byte-exact snapshot. All 95 live files are not claimed unchanged. This is historical metadata repair, not new test execution, candidate approval or scientific verification. H01 retains its separate exactly-one metadata contract and existing archival views.

The separate validator requires exactly one registered Favorites view, the bound 95-record original source manifest, exact old report record and byte reconstruction; invalid registration or reconstruction grants no qualification. Duplicate/case-drift/traversal/reparse paths, unsupported contracts, invalid UTF-8/BOM, changed pins and unexpected counts remain failures. Ordinary live hygiene, links and OKF checks remain active. Future review packets must give report Markdown valid project frontmatter and create deterministic discovery indexes before freezing their manifests, rather than adding metadata retrospectively.

### Target stopped discovery-index archival supplement (2026-10-15)

The [Target stopped index supplement](audits/math/reference/target-stopped-index-resolution-v1/resolution-report.md) preserves the original 154-byte index as a separately pinned raw snapshot. Its original 24-record manifest and digest sidecar remain unchanged: 23 live artifacts retain their old bytes, and only the exact historical index record resolves to the archived original. The current 236-byte logical index is the unchanged OKF renderer's navigation view; the stopped checkpoint remains INCOMPLETE. Direct historical-pin consumers must use the supplement rather than hash the changed live index.

The distinct exactly-one `FrozenDiscoveryIndexViews` registration validates strict fields/types, manifest/sidecar bindings, safe exact-case paths without reparse components, the archived original, the separately pinned live view and every retained artifact. It returns no qualification on any failure. It grants no hygiene, metadata or freshness exemption and does not share H01/Favorites qualification. All live files retain ordinary checks. Markdown fence parsing applies only to `.md` case insensitively; encoding, BOM, control and mojibake diagnostics apply to every inspected format, and PowerShell parser checks remain independent.


### Timer and H04 context-bound archival extensions

The [Timer supplement](audits/math/reference/timer-wait-aware-index-resolution-v1/resolution-report.md) adds three exact current index aliases alongside Target, with full collection validation before qualification. Nine container/section/path/hash bindings distinguish older protocol identities from later review identities. V1 retains 121 live records plus two snapshots; V2 retains 125 plus one. Its new archival navigation concept is disclosed separately.

The separate [H04 supplement](audits/math/reference/h04-route-reentry-metadata-v1/resolution-report.md) reconstructs the report from a strict metadata prefix and its complete original bytes. The 22 original records resolve as 19 retained live artifacts, two historical test aliases to existing frozen copies, and one archived report. Current tests are not claimed unchanged. All current metadata, links, hygiene and deterministic freshness checks remain active; original manifests and recorded native outcomes remain historical.


### Wind raw-diff archival pointers

The [wind raw-diff supplement](audits/math/reference/wind-raw-diff-archival-v1/report.md)
archives exactly two complete historical Git diff streams and replaces their
live TXT captures with fixed, explicitly derived ASCII pointers. Its separate
`WindRawDiffViews` registration verifies the original wind manifest/sidecar,
both source records, complete ZIP pin/inventory/payloads and both exact pointer
templates before returning either raw alias. It never extracts or reconstructs
raw bytes from pointer text. Invalid collection state yields no aliases.
All ordinary live text hygiene and reference checks remain active. The prior
FAIL46 documentation and FAIL1 helper outcomes remain historical evidence;
this archival correction reruns no native tests and grants no scientific claim.

### Gaussian sources-metadata preservation

The separate [Gaussian metadata supplement](audits/math/reference/gaussian-sources-metadata-v1/report.md)
preserves the complete original bytes of exactly two diagnostic documents in a
pinned ZIP and inserts fixed sources blocks into their existing first frontmatter.
Its exactly-one `GaussianMetadataViews` registration binds the unchanged original
55-record container and sidecar, exact raw archive entries, insertion offsets,
complete current reconstructions and all 53 retained originals. Both rows must
pass before either historical identity is qualified. Invalid registration or
reconstruction returns no aliases. Existing archival families and all ordinary
live hygiene, reference, metadata and deterministic-index gates remain active.
This metadata correction reruns no native tests and grants no scientific claim.
