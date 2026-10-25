---
type: Playbook
title: 'Agent workflows and documentation ownership'
description: Explains agent workflows and documentation ownership.
tags: [documentation]
sources:
  - resource: ../AGENTS.md
status: stable
---

# Agent workflows and documentation ownership

## Authority and current behavior

The [OKF bundle](index.md) holds curated feature and architecture contracts.
Its [project profile](okf-profile.md) distinguishes portable OKF conformance
from stricter local publishing rules. Feature skills retain their trigger paths
and task-specific operating constraints, linking into the bundle.

User instructions and runtime permissions govern every task. [AGENTS.md](../AGENTS.md)
defines project operations; [llms.txt](../llms.txt) indexes modules. OKF concepts
describe shipped behavior; skills explain task operations. ADRs record decisions;
they do not turn proposed functionality into shipped behavior. Read
[implementation status](architecture/implementation-status.md) before changing a
contract with a known gap. Retired root snapshots are pointers, not specifications.

## Portable roles and dependencies

The seven files in `.agents/subagents/` are role instructions, not executable
provider configurations. Their metadata describes scope; it does not grant tools,
enforce a sandbox, select a model, or register an agent. The parent supplies the
role text, bounded assignment, actual permissions, and workspace to the available
delegation tool. In this Codex environment that is `collaboration.spawn_agent` or
`collaboration.followup_task`; use the session's actual tool catalog. Do not call
invented registration functions. Inherit the selected model unless the user asks
for an available alternative. ARTEMIS's `flash`/`pro` profiles are unrelated to the
host agent model.

| Host | Supported repository workflow | Optional native configuration |
| :--- | :--- | :--- |
| Codex | Read AGENTS and pass the selected role to the available delegation tool | `.codex/agents/` TOML; see [Codex subagents](https://developers.openai.com/codex/subagents) |
| Claude Code | Read CLAUDE and pass the selected role to its available agent tool | `.claude/agents/` Markdown with frontmatter; see [Claude subagents](https://code.claude.com/docs/en/subagents) |
| Copilot | Read the Copilot adapter and adopt the role or delegate if supported | `.github/agents/` agent files; see [Copilot agents](https://docs.github.com/en/copilot/how-tos/copilot-cli/customize-copilot/create-custom-agents-for-cli) |

Native configurations are not installed by this repository. If delegation is
unavailable, apply the role locally within its scope and report that limitation.
Do not retry account usage failures repeatedly; preserve the diff and repair ledger.

Project skills under `.agents/skills/` retain triggers and operational constraints;
read their linked [OKF contracts](index.md) for current behavior and evidence.
Global Android skills are optional supplements discovered through the active host's
skill catalog.
Gemini's `~/.gemini/config/skills/` is one optional installation, not a prerequisite.
When a supplement is absent, use available `android docs search`/`fetch`, then
official Android documentation. Do not claim a missing supplement was consulted.

## Ownership, handoffs, and recovery

- **One writer at a time**, including the parent. Read-only reviewers may run in
  parallel. Capture initial status and diffs; inherited workspaces may be dirty.
- `doc-maintainer` owns docs, project skills, role definitions, adapters and agent
  helper scripts. Application Kotlin, XML, Gradle files and schemas remain read-only
  during documentation work.
- The UI designer hands new resource keys and arguments to the parent. The parent
  schedules `localization-specialist` to update centralized resources, then resumes
  UI integration. Children do not spawn unscheduled writers.
- A testing specialist owns tests; production fixes require a specific authorized
  implementation assignment. A documentation repair does not imply that assignment.
- Limit one repair hypothesis to three attempts. On repeated failure, report the
  remaining diff and diagnostics. Preserve user edits; never restore whole files
  or reset the worktree as automatic recovery.
- Audit mode reports findings and actual gate failures without changing files.
  Repair mode changes only its authorized scope. Baseline failures and unavailable
  environments must be reported rather than hidden to obtain a passing status.
- Do not commit without explicit user agreement. ARTEMIS remains explicitly on demand.

## Commands and prerequisites

Run from the repository root. Within PowerShell 5.1 or PowerShell 7, invoke scripts
directly with `& ./scripts/agent/<script>.ps1`; do not start nested PowerShell.
From Bash on Linux/macOS use `pwsh -NoProfile -File ./scripts/agent/<script>.ps1`.
From a Windows shell without PowerShell semantics, use
`powershell.exe -NoProfile -ExecutionPolicy Bypass -File <script>`.

- Documentation: `& ./scripts/agent/verify_docs.ps1`.
- OKF alone: `& ./scripts/agent/verify_okf.ps1`; supply `-Python` for an
  explicitly prepared Python 3.13+ interpreter when `.venv-docs` is absent.
  Install `scripts/okf/requirements.txt` manually; helpers never install it.
  `python -B scripts/okf/okf.py indexes --bundle docs --check` checks freshness
  without writing. Generation omits `--check` and needs review.
- Tooling regressions: `& ./scripts/agent/test_agent_tools.ps1` (no device/Gradle).
- Unit tests: `& ./scripts/agent/run_test.ps1 -Class <ClassName> -q`.
- Instrumentation: add `-Kind instrumentation -Module :app` and use the fully
  qualified test class. A connected authorized test device and Android SDK are needed.
- Select a named, capitalized test class; wildcard-only/all-class selectors are
  rejected even when a package or method is supplied. With explicit `-Module`, unit
  filters may append a class wildcard or `.method`/`.*`; instrumentation uses a
  fully qualified class and optional `#method`. Discovery requires an exact class.
- `run_test.ps1 -Plan` prints the selected module/task/arguments without running Gradle.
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

- Localization: `& ./scripts/agent/verify_strings.ps1`, plus the targeted
  `AllLanguagesStringParityTest` when application resources are changed. The Kotlin
  test's placeholder check covers counts only; the script verifies argument types.
- UI: `& ./scripts/agent/dump_ui.ps1 -Filter 'visible text' -Device <serial>`.
  Filter is a regular expression over rendered text, content description and exposed
  resource ID. A resource key is not automatically an accessibility selector.
  Use `-Format Json` for structured evidence, `-Engine Adb` when enabled-state
  evidence is absent from Android CLI output. Unknown is not equivalent to enabled.
- Screenshot/tap: `tap_and_capture.ps1` requires exactly one matched element or
  explicit coordinates from current inspection. Matched controls require confirmed
  enabled state; missing state triggers ADB inspection. Existing output files are
  preserved, and relative output paths use the caller's PowerShell directory.
- Database: `query_db.ps1` reads a consistent on-device SQLite backup when the
  device provides `sqlite3`; otherwise supply a consistent `-Snapshot` produced by
  an approved backup procedure. Copying only a live main DB file is unsupported.

ADB helpers require `adb` on PATH. Multiple devices require `-Device` or
`ANDROID_SERIAL`; helpers never select a preferred emulator silently. UI and DB
inspection create only temporary evidence files. These scripts do not install SDKs,
clear application data, or launch ARTEMIS as a fallback.

ARTEMIS, when explicitly requested, uses the already provisioned interpreter in
tools/artemis/.venv directly. Missing environments fail with setup guidance. The
runner does not invoke uv synchronization, install packages or download Python.

## Verification and reporting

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

Documentation verification checks local references, UTF-8 hygiene, fence pairing,
registry membership, documented resource references and referenced test existence.
It also runs the OKF project profile and checks deterministic index freshness.
The app-registry check compares AGENTS application/activity/provider details,
FileProvider aliases, and documented deep-link destinations with Gradle,
manifest, resource XML, and the source resolver. It does not exercise Android
intent delivery.
It does not execute those tests, validate remote URLs, enforce Kotlin architecture,
or certify numerical accuracy. The inventory includes root docs, docs/, .agents/,
and repository adapters; third-party checkouts and build output are excluded.
On pull requests, a nonblocking source-impact warning identifies OKF concepts
whose cited source files changed without an accompanying concept edit; a source
edit prompts human review but does not by itself prove a concept false. CI
checkout retains history for the PR-base comparison. An unavailable Git comparison
returns an explicit failure (exit 2), never a successful no-impact result; the CI
warning step remains nonblocking.

Each role returns this concise block with actual values; add a ledger/evidence link
when more detail is needed. A completed audit may contain a failed verification gate.

```text
### [AGENT_HANDSHAKE_RESPONSE]
Agent: role name
Status: COMPLETED | INCOMPLETE | BLOCKED
Attempts: actual number (0 when not attempted)
Files Touched: task-owned paths, or none
Verification: command -> PASS (0) | FAIL (actual code) | NOT_RUN (reason)
Summary: result, baseline failures, remaining work and evidence path
```

### Temporary W03 nonincremental compiler harness

The reviewed invocation-only init script sets each project's extraProperties `kotlin.incremental='false'` in `gradle.beforeProject`, before plugins read/memoize the property. This route was verified against cached KGP2.4.20 source. Selected KotlinCompile tasks must report actual incremental=false; separate doFirst diagnostics prove executed compiler tasks. A selected task without doFirst evidence is not an executed compiler task. Each diagnostic leaf uses CREATE_NEW and explicit UTF-8 without BOM. The existing InitScript/NoConfigurationCache switches retain named-class filtering and fixed task rules.

Normal incremental-cache invalidation after a nonincremental build is documented by [Kotlin compilation and caches](https://kotlinlang.org/docs/gradle-compilation-and-caches.html). No manual cache deletion, clean task, build/catalog/settings edit or user-home init script is part of this harness. Native calls additionally use the previously documented conditional Koin compileSafety bypass; DI correctness remains NOT_RUN. Runner status/failure excerpts are not complete Gradle stdout/stderr. W03 before/after runtime probes used different compilation modes, an additional limitation on causal performance comparisons.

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
