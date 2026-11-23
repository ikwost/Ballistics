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

A portable release is built from an immutable Git revision with a pinned policy and detached evidence. The checkout stays the authoring source.

- [Portable bundle tooling](../scripts/okf/portable_bundle.py) builds or independently verifies a candidate from its revision and policy. Keep reports and historical registrations outside the candidate. A project-source path copied into the bundle retains its Git and byte identity in the verification report.[^portable-verification]
- Run the pinned validator through `okf.py upstream-check --bundle <candidate> --strict --format json`. Run the local spec check separately. The strict validator's result is structural evidence. The portable verifier separately checks file identity and offline reference resolution.
- For a v0.3 bundle, `okf.py lookup --bundle <candidate> --concept <id>` reads the exact concept. Adding `--current` follows declared replacements. It reports when earlier verification no longer applies to the current content. The viewer includes both Markdown and provenance relationships. A claim marker jumps to the source with the matching `sources[].id`. Browser rendering uses external JavaScript dependencies.
- Keep meaningful edits, verification events and expiry separate. A citation shows where to check a claim. A `verified` event records an actual review. The receipt and independent authority for a coverage calculation remain outside the measured package.

[^portable-paths]: [OKF v0.3 reference resolution](../scripts/okf/vendor/v03/SPEC.md).
[^checkout-validation]: [Repository OKF gate](../scripts/agent/verify_okf.ps1).
[^portable-verification]: [Portable bundle producer and verifier](../scripts/okf/portable_bundle.py).

## Invocation-only harnesses
> Scope: Read only when an assignment explicitly authorizes `-InitScript`, `-NoConfigurationCache`, or the `W03` desktop/compiler harness; skip otherwise.

- **`run_test.ps1` Init-Script Switches (`-InitScript <path>`, `-NoConfigurationCache`):**
  - `<path>` must be an existing workspace FileSystem file (relative paths resolve from workspace; spaces stay one argument; missing files, directories, provider/wildcard/outside paths, and symlinks/junctions fail before Gradle starts).
  - Appends `--init-script <resolved-abs-path>` and optional `--no-configuration-cache` while preserving class filtering, task selection, and exit-code handling (adds no arbitrary Gradle args/tasks). `-Plan` prints exact arguments without launching Gradle.
- **Temporary `W03` Koin `compileSafety` Harness:** Sets Koin's `compileSafety` option only when the plugin and extension exist (logs prior/effective values; fails on absence; modifies no build/catalog/DI sources). Disables DI compile validation for that run (**DI correctness is `NOT_RUN`**) and proves no native math/UI behavior until named native tests execute. See [Koin options](https://insert-koin.io/docs/reference/koin-annotations/options/), [Koin setup](https://insert-koin.io/docs/setup/compiler-plugin/), and [Gradle configuration-cache switches](https://docs.gradle.org/current/userguide/configuration_cache_enabling.html).

### Temporary W03 nonincremental compiler harness

- Sets `kotlin.incremental='false'` on each project's `extraProperties` in `gradle.beforeProject` before KGP 2.4.20 reads/memoizes it. Selected `KotlinCompile` tasks must report `incremental=false`, and separate `doFirst` diagnostics (`CREATE_NEW`, UTF-8 without BOM) prove actual task execution.
- Combines with the conditional Koin `compileSafety` bypass (**DI correctness remains `NOT_RUN`**) and retains named-class filtering. Uses normal [Kotlin cache invalidation](https://kotlinlang.org/docs/gradle-compilation-and-caches.html) without manual cache deletion, `clean` tasks, build/catalog/settings edits, or user-home init scripts. Runner excerpts are not full Gradle stdout/stderr, and mixed compilation modes limit `W03` before/after runtime performance comparisons.
