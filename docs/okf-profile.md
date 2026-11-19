---
type: Reference
title: BallisticSpec OKF profile
description: Defines the documentation bundle and its local validation policy.
tags: [documentation, okf]
sources:
  - resource: ../scripts/agent/verify_docs.ps1
  - resource: ../scripts/agent/documentation.psd1
  - resource: ../scripts/okf/okf.py
  - id: portable-verification
    resource: ../scripts/okf/portable_bundle.py
  - resource: ../scripts/okf/upstream.json
  - id: checkout-validation
    resource: ../scripts/agent/verify_okf.ps1
  - resource: audits/math/build_source_scan.py
  - id: portable-paths
    resource: ../scripts/okf/vendor/v03/SPEC.md
status: stable
---

# BallisticSpec OKF profile

- **Bundle & Ownership:** `docs/` is the Open Knowledge Format (OKF) v0.3 authoring bundle. Use it in the full checkout to follow references to source files and agent tools. Curated [feature](features/index.md) and [architecture](architecture/index.md) concepts describe shipped behavior and cite implementation/config directly; ADRs retain decisions/rationale; open `APP-*` follow-ups live in [implementation status](architecture/implementation-status.md). Skills are operational entry points, never contract evidence; governance/historical docs may cite repo instructions or historical sources.
- **Portable Spec vs. Project Profile:**
  - **Portable Core ([pinned v0.3 spec](../scripts/okf/vendor/v03/SPEC.md)):** Concepts require `type`. Root `index.md` declares `okf_version: '0.3'` and gives the bundle a title and scope. Nested indexes omit frontmatter under this project profile. A leading `/` resolves from the bundle root. Other relative paths resolve from the declaring document. Generic OKF readers treat targets outside `docs/` as external.[^portable-paths] Project validation can resolve authorized checkout references. Dated bundle milestones are recorded in [log.md](log.md).
  - **Project Profile (Local Publishing Policy):** Additionally requires `title`, one-sentence `description`, `tags`, `sources` (grounded in existing files or historical scope descriptions; add generated/verified timestamps only with real evidence), and `status` (`stable|draft|deprecated`), plus resolving local checkout references (`sources`, body links, and `Attested Computation` `executor`/`attester`/`computation` paths) and flagging expired `stale_after` timestamps (`project.freshness.stale`). Bundle discovery skips hidden dot-entries and symlinks resolving outside the bundle root. Reported separately from portable spec diagnostics.
  - **Skill Router Budget (`verify_docs.ps1`):** Enforces the Agent Skills "Router + Reference" budget across `.agents/skills/*/SKILL.md` (`<= 500` lines and `<= 5,000` estimated tokens); detailed domain contracts belong in `docs/` concepts.
- **Validation, Attestation & Visualization CLI:** Run `& ./scripts/agent/verify_okf.ps1` from the repo root with the prepared Python 3.13+ environment and PyYAML 6.0.3 from `scripts/okf/requirements.txt`. It checks project rules, runs the pinned strict upstream validator, and validates indexes and HTML guides.[^checkout-validation] `scripts/okf/okf.py` also supports `check --profile spec|project --format json` for validation and trust summaries, `attest` for explicit receipt verification, and `visualize --bundle <dir> --out <html-path>` for a bundle graph.

## Portable OKF v0.3 releases

The [migration plan](reports/okf-v03-migration-plan.md) defines the preservation and activation requirements. A portable release is built from an immutable Git revision with a pinned policy and detached evidence. The checkout stays the authoring source.

- [Portable bundle tooling](../scripts/okf/portable_bundle.py) builds or independently verifies a candidate from its revision and policy. Keep reports and historical registrations outside the candidate. A project-source path copied into the bundle retains its Git and byte identity in the verification report.[^portable-verification]
- Run the pinned validator through `okf.py upstream-check --bundle <candidate> --strict --format json`. Run the local spec check separately. The strict validator's result is structural evidence. The portable verifier separately checks file identity and offline reference resolution.
- For a v0.3 bundle, `okf.py lookup --bundle <candidate> --concept <id>` reads the exact concept. Adding `--current` follows declared replacements. It reports when earlier verification no longer applies to the current content. The viewer includes both Markdown and provenance relationships. A claim marker jumps to the source with the matching `sources[].id`. Browser rendering uses external JavaScript dependencies.
- Keep meaningful edits, verification events and expiry separate. A citation shows where to check a claim. A `verified` event records an actual review. The receipt and independent authority for a coverage calculation remain outside the measured package.

[^portable-paths]: [OKF v0.3 reference resolution](../scripts/okf/vendor/v03/SPEC.md).
[^checkout-validation]: [Repository OKF gate](../scripts/agent/verify_okf.ps1).
[^portable-verification]: [Portable bundle producer and verifier](../scripts/okf/portable_bundle.py).

## Project documentation tooling: source reconciliation
> Scope: Read when modifying `docs/audits/math/build_source_scan.py` or math source-scan manifests; skip for feature, UI, or general documentation tasks.

- **Boundary:** Local tooling rules (separate from portable OKF). Editing frozen inputs invalidates current source-scan freshness; doc checks never renew scan freshness or scientific evidence. Preserve historical manifest pins; publish new scans only in an authorized scan task.
- **CLI & Modes (`docs/audits/math/build_source_scan.py`):**
  - Import and default invocation write nothing; `--finalize` is refused.
  - `--current-worktree` publishes only `source-scan-current.md` and its JSON manifest (preserving historical scans and archived generators).
  - `--check-current` verifies coherence and frozen source/input/Git state.
  - Regression test: `.venv-docs/Scripts/python.exe -B scripts/agent/test_math_source_scan.py`.
- **Classification & Attestation Rules:**
  - Routes record exact paths, source hashes, anchors, and proposed roles; unclassified code, changed hashes, deleted/unreadable paths, subset reviews, and unknown branches require `REVIEW`.
  - **Reviewed-Mapping (`MAPPED`):** Requires valid inventory IDs, nonempty anchors, unchanged source hash, and a pinned whole-file branch review attestation with explicit provenance matching path, hash, IDs, anchors, and reason (proof bytes join frozen inputs). Proves source routing only, never scientific `PASS`.
  - **Resource Exclusions:** Exact recorded paths/hashes screen executable formulas only (absence of Kotlin/Java does not prove absence of math data, labels, or physical bounds, which remain separate `REVIEW` handoffs). Binary resources stay `REVIEW` unless an exact path/raw-hash reviewed exclusion has pinned nonphysical cosmetic caller-use evidence (no extension-wide exclusions).
  - **Coverage & W23:** `W23` registration text derives from the current inventory; dynamic inventory inverse exposes missing routes explicitly. Regex screening never proves full calculation coverage or scientific correctness.
- **Staging & Publication Preflight:** Creates two unique staging leaves; rechecks sources, inputs, `HEAD`, index/stage/shared-index hashes, full Git status, and prior output existence/hashes; rehashes each target immediately before replacing Markdown first and JSON manifest last (optimistic one-writer preflight, not atomic CAS against concurrent editors; interrupted pairs fail validation and stay preserved). Only the two exact output paths and owned staging leaves are excluded from status comparison (any later status change or new review packet invalidates freshness and requires regeneration; no directory-wide exclusions).

## Invocation-only harnesses
> Scope: Read only when an assignment explicitly authorizes `-InitScript`, `-NoConfigurationCache`, or the `W03` desktop/compiler harness; skip otherwise.

- **`run_test.ps1` Init-Script Switches (`-InitScript <path>`, `-NoConfigurationCache`):**
  - `<path>` must be an existing workspace FileSystem file (relative paths resolve from workspace; spaces stay one argument; missing files, directories, provider/wildcard/outside paths, and symlinks/junctions fail before Gradle starts).
  - Appends `--init-script <resolved-abs-path>` and optional `--no-configuration-cache` while preserving class filtering, task selection, and exit-code handling (adds no arbitrary Gradle args/tasks). `-Plan` prints exact arguments without launching Gradle.
- **Temporary `W03` Koin `compileSafety` Harness:** Sets Koin's `compileSafety` option only when the plugin and extension exist (logs prior/effective values; fails on absence; modifies no build/catalog/DI sources). Disables DI compile validation for that run (**DI correctness is `NOT_RUN`**) and proves no native math/UI behavior until named native tests execute. See [Koin options](https://insert-koin.io/docs/reference/koin-annotations/options/), [Koin setup](https://insert-koin.io/docs/setup/compiler-plugin/), and [Gradle configuration-cache switches](https://docs.gradle.org/current/userguide/configuration_cache_enabling.html).

### Temporary W03 nonincremental compiler harness

- Sets `kotlin.incremental='false'` on each project's `extraProperties` in `gradle.beforeProject` before KGP 2.4.20 reads/memoizes it. Selected `KotlinCompile` tasks must report `incremental=false`, and separate `doFirst` diagnostics (`CREATE_NEW`, UTF-8 without BOM) prove actual task execution.
- Combines with the conditional Koin `compileSafety` bypass (**DI correctness remains `NOT_RUN`**) and retains named-class filtering. Uses normal [Kotlin cache invalidation](https://kotlinlang.org/docs/gradle-compilation-and-caches.html) without manual cache deletion, `clean` tasks, build/catalog/settings edits, or user-home init scripts. Runner excerpts are not full Gradle stdout/stderr, and mixed compilation modes limit `W03` before/after runtime performance comparisons.

## Historical artifact compatibility
> Scope: Read when modifying archival registrations in `scripts/agent/documentation.psd1` or resolving historical byte identities; skip for live documentation or code edits.

- **Universal Invariants:** Archival registrations validate exact schemas/types, manifest/sidecar bindings, safe exact-case paths without traversal or reparse points, and unchanged archived payloads before qualifying any alias. Invalid or duplicate registrations return no aliases and fail the gate. Archival resolution never waives live UTF-8/BOM hygiene, fence pairing (`.md` case-insensitively), control/mojibake checks, PowerShell syntax checks, link/resource validation, or OKF deterministic index freshness; it reruns no native tests and grants no scientific `PASS`. Future review packets must include valid OKF frontmatter and deterministic `index.md` files before freezing manifests.

| Registration / Supplement | Target Scope & Pin Identities | Resolution & Qualification Contract |
| :--- | :--- | :--- |
| `DocumentSourceContexts`<br>[source-context-resolution-v1](audits/math/reference/source-context-resolution-v1/report.md) | `U06` historical navigation snapshot, original container, digest sidecar, and container record. | Binds `U06` snapshot to its logical parent for relative-link resolution only (physical snapshot remains document/self-anchor target; linked anchors read actual targets; distinct from the 4 Target/Timer discovery-index views). |
| `NativeLogResolutions`<br>[native-log-resolution-v1](audits/math/reference/native-log-resolution-v1/resolution-report.md) (2026-10-13) | `H01` packet: 31 original files archived in ZIP with exact entry names/raw byte pins; 7 former UTF-16LE-BOM runner logs. | Exposes 7 live strict UTF-8 (no BOM) runner views preserving characters, line endings, trailing spaces, and boundaries. Resolves `H01` historical raw pins to ZIP entries (`H01` only). |
| `NativeMetadataViews`<br>[native-log-metadata-v1](audits/math/reference/native-log-metadata-v1/resolution-report.md) (2026-10-13) | `H01` report: 1 derived view (`UTF-8` frontmatter prefix + 3812 archived report bytes, SHA256 `D099F482BDECAF7E659186B535DEC745CCAFE5B436A071EFFE6CBB660F36CFB5`, preserving CRLF/spaces/blank lines). | Parent-bound byte reconstruction qualifies the exact `H01` report alias for the unchanged-live check; original ZIP, `H01` manifest, v1 manifest, and historical native exit-1 evidence remain unchanged. |
| `FavoritesMetadataViews`<br>[favorites-green-metadata-v1](audits/math/reference/favorites-green-metadata-v1/resolution-report.md) (2026-10-13) | Favorites GREEN report: 3038-byte snapshot (SHA256 `B15017E99F7679FBCFC5F97E0135C513AC7F35C476739EF32DE03555072AFA58`) + 95-record GREEN manifest (SHA256 `821854C7C796F7C76EAA4826A193AE89629F3F806C3209D156CC13EB93D46DF2`). | Resolves 95 records as 94 unchanged live artifacts + 1 derived report alias reconstructed from metadata prefix and byte-exact snapshot (does not claim all 95 live files unchanged; separate from `H01`). |
| `FrozenDiscoveryIndexViews` (Target)<br>[target-stopped-index-resolution-v1](audits/math/reference/target-stopped-index-resolution-v1/resolution-report.md) (2026-10-15) | Target stopped checkpoint (`INCOMPLETE`): 24-record manifest + sidecar; 154-byte archived index snapshot vs. 236-byte live OKF index. | Retains 23 unchanged live artifacts and resolves only the historical index record to the 154-byte archived snapshot (direct pin consumers must use the supplement). |
| `FrozenDiscoveryIndexViews` (Timer)<br>[timer-wait-aware-index-resolution-v1](audits/math/reference/timer-wait-aware-index-resolution-v1/resolution-report.md) | 3 current Timer index aliases alongside Target; 9 container/section/path/hash bindings (`V1`: 121 live + 2 snapshots; `V2`: 125 live + 1 snapshot). | Requires full collection validation before qualifying aliases; distinguishes older protocol identities from later review identities and discloses the archival navigation concept separately. |
| `H04MetadataViews`<br>[h04-route-reentry-metadata-v1](audits/math/reference/h04-route-reentry-metadata-v1/resolution-report.md) | `H04` packet: 22 original records (19 retained live artifacts, 2 historical test aliases to frozen copies, 1 archived report). | Reconstructs `H04` report from strict metadata prefix + complete original bytes (does not claim current tests are unchanged). |
| `WindRawDiffViews`<br>[wind-raw-diff-archival-v1](audits/math/reference/wind-raw-diff-archival-v1/report.md) | Wind packet: 2 historical Git diff streams in pinned ZIP + original wind manifest/sidecar; prior `FAIL46` doc / `FAIL1` helper evidence. | Replaces 2 live TXT diff captures with fixed ASCII pointer templates; verifies manifest, sidecar, ZIP payload pins, and pointer templates without extracting raw bytes from pointer text. |
| `GaussianMetadataViews`<br>[gaussian-sources-metadata-v1](audits/math/reference/gaussian-sources-metadata-v1/report.md) | Gaussian packet: 55-record container + sidecar; 2 diagnostic docs archived in pinned ZIP + 53 retained originals. | Inserts fixed `sources` blocks at exact offsets into existing first frontmatter of both diagnostic docs; both rows must reconstruct byte-for-byte before either identity is qualified. |
