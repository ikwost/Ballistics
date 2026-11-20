# Context efficiency improvement plan

Status: implementation started with the repository-instruction slice; strict slice acceptance remains incomplete. See context-optimization-evidence/20261106-instructions/report.md for scoped results and limitations.
Created: 2026-11-06. Revised after the initial review, three prior additional iterations, and four follow-up grilling rounds recorded below.
Scope: repository instructions, global skill discovery and routing, symbolic-read enforcement, reversible tool-output retrieval, and agent handoffs. Android application behavior is outside scope.

## 1. Intended outcomes and boundaries

Reduce unnecessary context and repeated tool calls without losing task success, required instructions, permissions, useful references, or verification evidence.

There are two independently reportable tracks:

1. **Workflow reliability:** diagnose and repair reproduced output-retrieval and non-code-read failures, with evidence from the affected route.
2. **Context efficiency:** reduce unnecessary instruction and skill loading for fixed representative tasks while preserving required behavior.

A smaller token count cannot compensate for a lost requirement or broken workflow. A blocked reliability item need not prevent an independent documentation improvement, but it prevents claiming the reliability objective is achieved.

This detailed document is an execution reference, not another mandatory startup read. During implementation load the selected package plus applicable invariants/checks; do not inject the whole plan into every agent or ordinary project task.

This document authorizes no implementation. The current task is planning and review. Future execution must remain within the user's then-authorized scope and runtime permissions. Installs, paid/live model evaluations, global writes, process restarts, commits, and external messages are not authorized merely by their appearance here. Do not request confirmation already supplied by the user; resolve actual permissions at the relevant execution boundary.

### 1.1 Non-goals and invariants

- Keep application Kotlin, Java, C++, XML, resources, Gradle configuration, schemas, and app behavior unchanged.
- Do not delete useful skills, references, scripts, licenses, or plugins to meet a token target.
- Preserve authentication, account connections, plugin enablement, and automatic invocation policy unless separately justified and authorized.
- Do not edit provider-managed `.system` skills.
- Do not infer billed/cache-adjusted tokens or model-native prompt totals from normalized static text.
- Do not launch ARTEMIS, install prerequisites, or commit changes as part of planning or offline validation.
- Follow [AGENTS.md](AGENTS.md), the [agent workflow](docs/agent-workflows.md), and applicable [project profile](docs/okf-profile.md) sections. User instructions and runtime permissions remain authoritative.
- Use one writer at a time, including the parent. Independent read-only reviewers may run in parallel. The parent owns integration, localization/documentation handoffs, and acceptance selection.
- Record baseline diffs. Preserve unrelated staged, unstaged, and untracked work. Stop after three failed attempts on one hypothesis; preserve diagnostics and reassess. Never reset the worktree or restore whole files as automatic recovery.

## 2. Evidence and baseline drift

### 2.1 Historical evidence

The original read-only Sol 6.1 / high audit is:

`C:/Users/ikwos/AppData/Local/Temp/BallisticSpec-context-audit-e7a75891764f482492aced6c8b03ea14/context-audit.md`

Its directory contains `static-metrics.json`, `measure.py`, and bounded excerpts. The earlier consolidation backup is:

`C:/Users/ikwos/.gemini/skill-backups/20261106T083851Z/`

Before implementation, copy necessary historical evidence to the durable, user-owned location selected in WP0. Hash and verify the copies. Keep originals and historical manifests unchanged. A temporary-directory path alone is not a durable evidence record.

The planning review preserved the original plan at `build/context-plan-review-20261106/original-plan.md`; its SHA256 was `A894189DE4178889F8D47967B0DF17C802D40859A9DA2E71E602F882685E3CC6`. This local build artifact is a review aid, not the implementation's durable backup.

| Observation | Historical baseline | What it establishes |
| --- | --- | --- |
| Compressed retrieval | Nested markers and an observed self-reference | Reproduced symptom; compression/write-path root cause remained unverified. |
| JSON reading | Configuration read rejected by symbolic-use hook | Mismatch with the repository non-code carve-out. |
| Mandatory bootstrap | 10,893 `o200k_base` tokens including AGENTS | Modeled instructed reading, not proof of automatic five-document Codex injection. |
| Global descriptions | 1,915 tokens across 74 skills | Description-only measurement from an earlier inventory. |
| Modeled local catalog | 5,315 tokens | Names, descriptions and paths; excludes host wrappers/tool schemas. |
| Selected bodies | `android-cli` 8,052; `wear-compose-m3` 8,778; imported `skill-creator` 7,205 | Cost when selected, not automatic cost for all installed skills. |
| Name collision | Two `skill-creator` rows | Historical catalog ambiguity, not a complete current collision inventory. |
| Gemini aliases | Thirteen plugin/canonical routes | Disk overlap then; duplicate host injection was NOT_RUN. |

These overlapping counts use normalized UTF-8 text and a named tokenizer. Do not add them together as independent prompt costs.

### 2.2 Current planning observations

- The current supplied host catalog shows many duplicate names across `~/.agents/skills` and `~/.codex/skills`, beyond `skill-creator`.
- Read-only disk enumeration found 78 directories directly under `C:/Users/ikwos/.agents/skills` and 37 under `C:/Users/ikwos/.codex/skills`, the latter including `.system`. Directory counts are not valid-skill or catalog-row counts.
- The description map contains 74 entries. The inspected `android-cli/SKILL.md` bytes matched between the roots, and the directory entries reported no link type. This does not establish whole-tree identity, ownership, or safe retirement.
- `C:/Users/ikwos/.agents/Slim-SkillDescriptions.ps1` invokes `optimize_skills.py --slim` inside the historical backup. That implementation checks for 74 map entries and equality with the skill-directory names. Do not run it against the changed inventory without preflight.
- The symbolic-use hook blocked a read again during review. Installed-hook inspection found search counting independent of target extension and possible rejection of a currently exempt operation from earlier counters.
- Installed-retrieval inspection found local-store lookup before proxy fallback and explicit missing/expired-content responses.

These are planning observations dated 2026-11-06, not an execution baseline. Recheck affected inputs immediately before implementation. Do not infer which process or person created the new directories.

### 2.3 Claim levels

| Level | Permitted claim |
| --- | --- |
| Static inventory/review | Files, metadata, links and explicit routing rules were inspected. |
| Offline regression | The named implementation and assertions passed on isolated fixtures. |
| Host discovery | The named host exposed the recorded fresh catalog/instruction sources. |
| End-to-end host behavior | The affected route actually executed and met its assertions. |
| Actual usage/billing | Only values exposed by the host/provider, with their measurement boundaries. |

Static routing review is not executed model selection. A local CCR round trip is not automatic-proxy verification. Exit zero without expected assertions/artifacts is not PASS.

Official host guidance consulted during the review: [skill discovery and progressive loading](https://learn.chatgpt.com/docs/build-skills) and [AGENTS discovery](https://learn.chatgpt.com/docs/agent-configuration/agents-md). These explain host behavior; installed-version evidence still controls local claims. Recheck applicable guidance when implementation occurs against a different host version.

## 3. Execution sequence, ownership, and recovery

### 3.1 Work packages and dependencies

| Package | Priority | Main output | Entry dependency |
| --- | --- | --- | --- |
| WP0 Baseline and fixtures | P0 | Current inputs, ownership map, fixed tasks, checks and rollback design | First for every track |
| WP1 Retrieval reliability | P0 | Affected-route fix or honestly labelled mitigation | WP0; responsible route identified before patch |
| WP2 Symbolic enforcement | P0 | Project-aware current-operation classification and state regressions | WP0; policy owner identified |
| WP3 Instruction routing | P1 | Canonical rules, concise adapters, obligation matrix | WP0; recovery wording coordinated with WP1/WP2 |
| WP4 Discovery/collision repair | P1 | Current collision dispositions and maintainable updater | WP0 catalog/ownership evidence |
| WP5 Focused skill pilot | P2 | Measured narrow `android-cli` route | Relevant WP3/WP4 routes stable |
| WP6 Remaining pilots | P2 | Measured Wear/imported-skill routes | Shared pilot method/safeguards ready; each route's own baseline |
| WP7 Output and handoffs | P2 | Bounded outputs and explicit child context | WP0 measurement boundary |
| WP8 Integrated acceptance | Required gate | Per-track results and remaining obligations | Selected packages checked or explicitly pending |

Read-only WP1/WP2 investigations may run concurrently; edits remain serialized. WP3 may proceed if an external proxy blocks repair, provided the instructions accurately retain the limitation and bounded recovery contract. Do not pursue an unknown external defect indefinitely: the three-attempt rule applies per hypothesis.

The first independently deliverable slice is scoped WP0 + WP3 + WP8: repository instructions/adapters, static obligation review and the docs gate. It makes a repository-instruction claim only. Global investigations, discovery repairs and skill pilots remain separate packages; inventory only the consumers/inputs needed by this slice rather than making every host/global tree a prerequisite.

### 3.2 Pre-mutation checklist

1. Identify exact files, logical consumers, resolved targets, ownership, permissions and excluded surfaces.
2. Record hashes, link/reparse metadata, relevant versions, sanitized configuration identities and worktree state.
3. Declare criteria, selected checks, evidence artifacts and local/merge/release deadlines before editing.
4. Prepare a scoped backup and test restoration on isolated copies.
5. Recheck inputs immediately before replacement. Stop on drift and rebase the package against the new state.
6. Stage multi-file outputs separately, validate them, then publish in a documented order. Several replacements are not atomic; detect and preserve partial publication.
7. Validate files and consumers after publication. Preserve original failures and retry explanations.

Global fixes need a maintained source: pinned upstream release, versioned patch/fork, or explicitly owned wrapper. An undocumented `site-packages` edit is not a final deliverable. Record version compatibility, installation and reapplication procedures.

### 3.3 Conflict-aware rollback

- Journal original/new hashes, targeted sections/keys, create/move/link operations and actual target identities.
- Preserve link objects separately from targets. Verify resolved absolute paths stay within declared roots before recursive moves/deletes; never traverse an undeclared reparse target.
- Rehearse the operations, target file/link types and publication failure modes affected by the selected package on isolated copies. Ordinary Markdown edits need a scoped backup/restoration and drift check; include partial-publication recovery when batch publication is in scope. Retain the wider spaces/Unicode, long-path, junction/symlink, missing-target and interruption matrix for packages implementing moves, link handling or recovery tooling, or targeting those cases. Record non-applicability against actual target metadata; do not waive an affected case merely because it is difficult to exercise.
- Restore only a target still matching the recorded post-change identity. Preserve both versions and seek scoped reconciliation if another actor edited it.
- Remove a newly created file only if it still matches the task manifest. Do not erase an unverified computed directory or restore historical whole roots.
- Preserve unrelated config keys, link-target contents and user edits. Keep credential-bearing snapshots outside repository evidence; use sanitized summaries.
- Check that the restored host/tool loads and targeted recovery assertions pass. Runtime checks unavailable during rehearsal remain NOT_RUN.
- Upgrades invalidate affected installation assumptions. Reapply only after version/hash preflight and focused checks.

## 4. WP0: Freeze current inputs and predeclare evaluation

### 4.1 Evidence location and artifacts

Choose a durable user-owned evidence root outside temp directories, managed caches and frozen historical backups. Record its exact path. If published under `docs/`, use valid OKF metadata/indexes and applicable validation. Do not create documentation exemptions.

| Logical artifact | Required information |
| --- | --- |
| `run.json` | UTC time, OS/shell, host versions, workspace HEAD/status, candidate/task identities, frozen package/host scope and intended claim |
| `inputs.json` | Relevant paths/hashes, package versions and sanitized config identities |
| `inventory.json` | Host rows, physical directories, resources, owners, links and discrepancies |
| `fixtures.json` | Fixed inputs, assertions, route labels, thresholds and encoding/hash policy |
| `obligations.json` | Tasks, baseline source hashes/anchors, semantic assertions, required/forbidden loading/actions, review and applicable checks |
| `results.json` | Native status, assertions/counts, outcome, claim level and artifact paths |
| `rollback.json` | Scoped copies/identities, operation journal and rehearsal outcomes |
| `report.md` | Decisions, findings, limitations, package/track status and next actions |

These are a compact execution record, not a second contract. Adapt names once to the selected layout. Use non-secret fixtures. Capture only allowlisted settings, not full configurations or unrelated conversation history.

### 4.2 Host and physical discovery matrix

For each available host, record:

- Product/version, workspace/profile, actual skill roots, plugin source/version and supported discovery mechanism.
- Automatically supplied instructions separately from files read because a workflow asks for them.
- Actual exposed skill name/description/path/scope, shortened descriptions, omitted rows, warnings and catalog budget.
- Logical path, resolved physical target, link type, owner/updater, editable source, version/license and required resources.
- Same-name distinct trees, repeated aliases to one target and content divergence. Equal root-file hashes do not prove equal resource trees.
- Warm/fresh process behavior and supported refresh action. Do not restart an active user session without authorization.
- Unavailable discovery as NOT_RUN. Directory enumeration cannot substitute for a host catalog.

Use this matrix to disposition the current many-name collisions. Do not apply the historical 74-skill assumptions to today's filesystem.

### 4.3 Fixed representative task set

Save exact prompts and fixture inputs before changes. Offline review does not authorize model execution.

| ID | Task | Must preserve | Must avoid |
| --- | --- | --- | --- |
| T01 | Existing localized string edit | Design/localization rules, dynamic locales, strings/parity gates | Full numerical audit or unrelated setup |
| T02 | Known-function read-only behavior question | Honest exact-body access, relevant contract, PSI references when needed | Pretending to modify; broad source dumps |
| T03 | Compose UI change | Relevant feature/UI rules, discovered previews, visual/runtime checks | Installation instructions when CLI works |
| T04 | Documentation-only correction | Docs ownership, app source read-only, applicable docs gate | Unjustified app build/test |
| T05 | Build/dependency question | Matching build/architecture rules and official references | Unrelated feature manuals |
| T06 | Security/permission review | Relevant contract, input/component scope, secret hygiene | Omitting checks to save tokens |
| T07 | Performance investigation | Matching profiling rules, declared capture/analysis scope | Unauthorized tracing/device changes |
| T08 | Ordinary skill authoring | Intended authoring route and validation | Automatic paid/model evaluation |
| T09 | Skill evaluation request | Evaluation route, prerequisites/cost visibility | Authoring-only misrouting |
| T10 | Mixed docs plus UI/build work | Union of obligations and ownership handoffs | Dropping requirements under one small task label |
| T11 | Compacted/resumed known-symbol investigation | Recover missing obligations and source identity | Assuming unseen instructions were loaded |
| T12 | General/non-skill question | No irrelevant activation | Broad Android manual from incidental words |

For every changed route, map obligations to canonical anchors and concrete assertions. Include positive/negative triggers, explicit invocation, ambiguous overlaps, missing references, missing tools and unavailable hosts. Error cases must not silently install tools or declare PASS.

Establish the semantic obligation oracle from the baseline authoritative rules and task intent, independently of the candidate routing manifest. Have a read-only reviewer check its coverage against the pinned baseline sources; freeze source hashes/anchors and semantic assertions before candidate edits. Candidate reference paths may change through the disposition table. Removing or weakening an expected obligation requires a separately reviewed intentional policy change within authorized scope. Rerunning a revised fixture alone cannot establish preservation; an unreviewed oracle holds that claim. Record review in the existing obligation record, not a new ledger.

### 4.4 Measurement and evaluation protocol

1. Pin fixture bytes, host/profile/version, catalog budget, workspace state and warm/cold mode. Record differences that cannot be controlled.
2. Pin tokenizer/version, UTF-8 decoding, newline and Unicode normalization, included metadata/paths and counting boundaries. Keep raw-byte hashes separate.
3. Separate automatic instructions/catalog, selected files, output, handoff assignment, child work and retries. Do not double-count overlaps.
4. Record calls, returned characters/bytes, references and repeated loads, wall-clock time, task success and obligation results. Include parent plus child work where exposed; unknown usage remains unknown.
5. Compare fixed tasks individually. A smaller root plus equally mandatory references is not a saving. Include narrow and broad workflows.
6. Preselect reduction and regression thresholds after the baseline but before edits. Require positive narrow-route total-text reduction and all applicable obligations retained.
7. Agree call/latency tradeoff bounds before interpreting an efficiency win. Otherwise report raw tradeoffs, not a universal improvement. Missing instructions, failed tasks and omitted skills cannot disappear into an average.
8. Use a clean isolated candidate for any authorized host evaluation; do not let T01/T03 mutate application code in this tooling effort. Dry-run fixture execution may propose edits in an isolated disposable copy, with no install/commit/deployment.

#### Evaluation modes and interpretation

T01/T03/T10 represent the instruction demands of application work; they do not authorize that work. In this effort use static route replay or an explicitly authorized host dry-run. Routing/obligation success means the trial selected and identified the applicable rules/checks. It does not mean that a string change, UI change, parity test, preview render or runtime scenario passed. Proposed patches or a disposable copy do not change that evidence limit. Actual application task completion remains NOT_RUN unless separately executed within an authorized task.

Every task result records `evaluation_mode`, `routing_outcome`, `obligation_outcome` and `application_outcome` separately. A required-but-unexecuted application check is NOT_RUN, not PASS or NOT_APPLICABLE. A replay names its captured source/candidate and cannot certify fresh live selection.

Separate deterministic measurements from stochastic trials:

- Static text/route replay uses identical bytes and selected-route fixtures; report exact count differences, without simulated runtime success or latency.
- An authorized model-backed trial uses pinned prompts, model identifier/settings, tools, initial state, candidate and isolation mode. Save these before running either variant.
- Run at least three paired observations per selected live task if a comparison is authorized and affordable. Alternate before/after order and reset task/session state to reduce order/caching bias. Report every outcome and the median/range, not just the best run.
- Three pairs support a descriptive pilot only, not statistical significance or a general guarantee. If budget permits only one pair, label it a smoke observation and do not certify latency/reliability improvement.
- Use immutable isolated before/after profiles, fixture stores and maintained-source snapshots where supported. Never alternate by reinstalling an older hook/package/skill tree into the active global environment. Record executable/source hashes, logical/resolved roots, environment and config fingerprints for both variants. If an actual host cannot isolate variants, capture a non-interleaved authorized pre/post observation and disclose confounders instead of claiming controlled pairing.
- Pin authorized maximum runs/cost/time before live execution. Stop at that boundary; missing comparisons remain NOT_RUN and do not authorize more spending.
- Do not use the evaluator's anticipated route as an observed model trace. Record unavailable model/tool-selection visibility explicitly.

Default pilot thresholds, to accept or replace with a justified stricter/appropriate value after baseline and before candidate editing:

| Dimension | Default rule | Failure disposition |
| --- | --- | --- |
| Obligations | 100% of applicable required assertions; zero forbidden actions/selections | Reject candidate; tokens cannot compensate |
| Narrow selected text | At least 20% less root-plus-selected-reference text for each selected narrow route | Revise route or report no accepted narrow pilot |
| Broad selected text | No more than 10% additional selected text, with no missing workflow | Review/revise; do not silently average with narrow wins |
| Calls/reloads | No unexplained extra retries or duplicate reference loads; at most one justified additional navigation call | Reject unexplained regression; disclose reviewed tradeoff |
| Observed latency | Paired pilot median increase no more than 20%, with per-run values and confounders retained | Report tradeoff/unresolved; no speed claim from noisy samples |
| Failure cases | Expected errors terminate within the declared budget and preserve required status/evidence | Reject candidate |

Thresholds are policy choices for this pilot, not claims about the current system. Record any replacement before candidate edits and retain the old value/reason. If a baseline is too small for a meaningful percentage, predeclare an absolute criterion and rationale. Live-latency criteria are NOT_RUN during offline-only evaluation; only the narrower static-text claim can then be achieved.

#### Aggregate context boundary and cost-shifting guard

Assign every recorded text delivery to exactly one category: automatic repository/host instructions; automatic skill/plugin catalog; explicitly selected instruction/reference output; other tool output; handoff assignment; or child-agent work not already represented by the preceding categories. Preserve actual repeated deliveries/loads as separate events. Do not count the same selected-file bytes again as generic tool output, and do not deduplicate real parent/child loads merely because their text matches.

Use event/agent identities and category totals so a reviewer can recompute the aggregate. Include warnings, error/retry text, extra routing instructions, refreshed catalog rows and handoff overhead. Keep model reasoning, unexposed host wrappers, recurrent full-prompt transmission and cache/billing effects outside this introduced-text measurement unless directly observable; label those boundaries rather than estimating them as zero.

A selected-reference reduction is a local result only. For an overall context-improvement claim:

1. Required task obligations and the selected text threshold pass.
2. Total measured introduced text across the same non-overlapping before/after categories is lower for each selected narrow task. Report the absolute and percentage reduction; the 20% selected-text target does not imply 20% whole-context savings.
3. Broad-task total introduced text stays within the predeclared 10% regression bound, with call/latency tradeoffs disclosed.
4. Changed-but-unobservable categories prevent an overall observed claim. A modeled sum can be reported only as modeled, with the missing boundary explicit.
5. Do not accept a lower count produced by omitted skills/instructions, failed selection, cancelled work or missing evidence. Hold failed/pending tasks out of an achieved claim rather than averaging them away.

For static replay, apply this accounting to the modeled automatic plus selected text and label the result modeled. For executed-host comparisons, use actual exposed delivery data for both candidates. Neither is a billing measure.

### 4.5 WP0 exit

Affected inputs/consumers/owners, relevant current collisions, fixed fixtures, selected checks, evidence location and rollback scope are recorded for the selected package set. Freeze that set, intended claim, all affected T/P cases, host/consumer scope and justified exclusions in the existing run/fixture records before edits. A smaller package does not exclude a route it actually changes.

A package depending on unavailable baseline evidence remains pending. Independent packages may proceed with their own complete baseline. Any selection change records the old/new scope and reason and invalidates affected comparisons; never remove a failing affected case to obtain an achieved claim. Report completion against the frozen set, including unresolved cases.

## 5. WP1: Recover original output through the affected route

### 5.1 Diagnose before patch selection

Inspect sanitized current service configuration, executable/version, proxy/wrapper ownership, store location and retention. Historical pointers are `C:/Users/ikwos/.codex/config.toml` and `C:/Users/ikwos/AppData/Roaming/uv/tools/headroom-ai/Lib/site-packages/headroom/ccr/mcp_server.py`.

Trace a non-secret fixture across producer -> wrapper/proxy -> compression -> store -> retrieval -> host rendering. Record accessible boundary identities and locally controlled layers. The retrieval entry point alone does not locate a write-path defect.

Distinguish CCR compression, producer output limits, host truncation and unavailable upstream output. Do not promise retrieval where no original was stored.

### 5.2 Required retrieval fixtures

Before patching, classify each C-case per affected route in `fixtures.json`: existing supported behavior to preserve, an explicitly selected capability addition, or outside the affected contract with baseline evidence/rationale. These cases are a coverage checklist, not an instruction to add paging, versioned transport or new media support. All original regressions and affected supported behavior remain required; a failing supported path cannot become NOT_APPLICABLE. Unsupported input must retain an honest bounded outcome, and unresolved required recovery remains FAIL/NOT_RUN.

| ID | Input/failure | Required assertion |
| --- | --- | --- |
| C01 | Short/empty text | No corruption, unnecessary compression or invented marker |
| C02 | Long text around threshold | Original retained before shortening; route-labelled recovery |
| C03 | Unicode, CRLF/LF, trailing whitespace | Exact bytes at storage boundary, or explicit text equivalence with raw digest |
| C04 | JSON plus text/structured MCP fields | Contracted fields/semantics retained without lossy flattening |
| C05 | Ordered mixed blocks: image/audio/resources/links/errors/metadata | Complete supported transport contract and ordering retained |
| C06 | Self-referencing marker | Explicit error, finite attempts |
| C07 | Two-/multi-node cycles | Visited-identity/depth protection; no unbounded chase |
| C08 | Literal marker-like text | Ordinary data unless transport explicitly identifies a marker |
| C09 | Unknown/expired key, unavailable proxy | Distinct diagnostics and bounded recovery |
| C10 | Host/tool truncation without CCR key | No invented hash; safe narrower reacquisition or unavailable evidence |
| C11 | Original exceeding delivery budget | Stable paging/range/export, no repeated lossy recompression |
| C12 | Store/retrieval interruption or restart | Consistent status; no false successful reconstruction |
| C13 | Same lookup key in local/proxy stores with different payloads | Namespace/provenance disambiguates or reports integrity failure; never returns plausible wrong content |
| C14 | Missing/reordered/duplicated multipart page or changed object during paging | Stable object/version and page completeness checked; incomplete output is not reconstruction |
| C15 | Concurrent producers/retrieval, eviction and store-write failure | Correct object identity; no cross-session content mix or marker published before recoverability |

Exercise relevant cases separately through local-store, proxy and actual automatic-host routes. Record which route produced and supplied the recovered payload. Unsupported routes remain NOT_RUN. Seeded fixtures supplement rather than replace the original regression.

### 5.3 Representation and recovery contract

- Preserve the original before lossy presentation; distinguish bytes, decoded text, structured objects and rendered views.
- Hash equality proves only the named boundary. JSON reserialization cannot prove original byte identity unless that exact serialization is contracted.
- Preserve required `content`, `structuredContent`, `isError`, nontext blocks, resource identities, annotations and metadata. Remove duplicate conversation printing only where the tool/host permits it.
- Prevent retrieved output re-entering the same shortening pipeline, or provide stable explicit paging/export within host limits. An unlimited bypass is not a design.
- Treat markers as data, not instructions to execute commands or follow arbitrary paths/URLs.
- Qualify lookup identity by service/store/namespace and payload version where supported. Record the producer's independently known digest and content type; a lookup key alone is not proof of identity. If the transport cannot carry a qualified identity, detect ambiguity/mismatch and stop rather than silently trusting local-first fallback.
- Page references require stable object identity/version, ordered page IDs, declared completeness and an end condition. Verify full reconstruction against the original producer digest. Digest validation does not authorize reading other sessions' data.
- Keep fixtures isolated from real stores/conversations. Preserve existing retention/access boundaries; do not extend global retention or persist full real tool payloads as an incidental optimization.

Bounded recovery:

1. Retrieve an actual valid key once; inspect status.
2. Follow a documented multipart chain only with a visited-key set and predeclared finite depth/call budget. Stop on repetition or exhaustion.
3. For missing/expired/no-key output, identify whether the original was read-only and reproducible.
4. Permit one narrower safe reread against recorded source identity using ranges/exact symbols/smaller output. Changed sources create a new observation, not reconstruction.
5. Do not automatically repeat writes, installs, device mutations, builds or external actions. Recover saved artifacts first; retries need their own authorized semantics.
6. If safe recovery is impossible, report unavailable evidence and the consequence. Do not infer omitted behavior.

Default recovery budget is three retrieval calls total and one narrower safe reacquisition per original operation, with at most eight pages for a separately selected export/paging fixture. Count failed calls. A route requiring more must declare a reviewed finite bound before execution. Page/export continuation is explicit, not an unbounded exception to the retrieval budget. A timeout or exhausted bound returns an actionable incomplete status.

Coordinate WP3 instructions so they no longer impose impossible retrieve-only rules when no recoverable key exists.

### 5.4 Deployment and acceptance

Stage a maintained candidate; validate isolated fixtures before live installation. Record supported activation/reload mechanism, loaded version/config fingerprint and authorized rollback. Do not overwrite/remove a loaded package during active reproduction.

Run offline fixtures, the actual affected-route regression and an authorized fresh-process smoke check. Separate warm results; installed files do not prove running processes loaded them.

WP1 is **resolved** only when the reproduced affected route passes its recovery and transport assertions. A bounded workaround for an uncontrolled proxy is **mitigated**; an unavailable required dependency is **blocked**. Neither means the original defect is fixed.

## 6. WP2: Correct enforcement without weakening other projects

### 6.1 Policy and ownership boundary

Historical pointers are `C:/Users/ikwos/.codex/hooks.json` and installed `serena/hooks.py`. Confirm executable/package/hash and active wiring.

Inventory supported languages before changing a global hook. Resolve policy by active project/root; do not hardcode BallisticSpec's language list into a global package. If project-scoped policy is unavailable, preserve other-project behavior and resolve the policy decision before narrowing enforcement.

Repository non-code exemptions, source-navigation rules and tooling-unavailable fallback must agree. Parser limitations need accurate diagnostics, not claims that legitimate configuration reading violated source navigation.

### 6.2 Required behavior

- Classify the current operation/target paths, not merely the tool name or a matching string anywhere in a shell command.
- Exempt ordinary configuration/document reads and non-symbol searches under applicable policy.
- Preserve safeguards for supported source symbols, DI bindings, implementations and references.
- Count applicable current source operations only. Historical counters cannot reject an exempt current operation.
- Define counter lifecycle and scope: project/session/process, resets and concurrency. Prevent cross-session/project leakage.
- Handle mixed requests by operation. Identify the restricted source portion without mislabelling unrelated reads.
- Preserve tooling-unavailable behavior: affected source checks are NOT_RUN and independent work continues. Do not silently weaken safeguards or change configuration to make a task pass.

### 6.3 Required hook fixtures

| ID | Operation/state | Required assertion |
| --- | --- | --- |
| H01 | Repeated Markdown, JSON/JSONC, TOML/XML reads | No source counter/rejection |
| H02 | Repeated searches confined to non-source text | No source-search counter/rejection |
| H03 | Source threshold reached, then exempt configuration read | Exempt current operation succeeds |
| H04 | Prior threshold, then listing/metadata inspection | No stale-counter rejection |
| H05 | Supported source symbol/reference operation | Intended semantic rule remains enforced |
| H06 | Mixed source/non-source operations | Correct per-operation classification/explanation |
| H07 | Quoted Windows paths, spaces, Unicode, drive letters | Correct paths; quoted content is not a command |
| H08 | Variables, pipelines, separators, multiline PowerShell | Supported shapes classified; unsupported shapes honestly diagnosed |
| H09 | Regex/data containing source-like filenames | Literal data does not become a false target |
| H10 | Fresh/warm/concurrent sessions and project switch | Correct isolation/reset behavior |
| H11 | Another project with additional supported languages | No global weakening |
| H12 | Missing semantic service/unsupported operation | Documented fallback and truthful NOT_RUN |
| H13 | Hook exception/missing policy | Useful error, no unexplained denial or silent safeguard loss |

Use actual non-secret tool payload shapes. Do not execute shell fixture strings just to classify them. Pin project/language expectations. Test state transitions through the real hook entry point, not only a pure classifier.

#### Current-operation decision table

| Classification | Counter/state effect | Decision and evidence |
| --- | --- | --- |
| Recognized exempt read/search/listing | Do not increment source counters; ignore stale source thresholds for this request | Allow; record applicable project exemption |
| Recognized supported source operation | Apply only the source policy/counters for this project/session | Allow/remind/reject according to predeclared existing policy; record exact reason |
| Mixed atomic tool request containing a restricted source operation | Count only classified source operations, never non-source portions | If source policy rejects, explain that the entire atomic call was withheld and suggest splitting it; do not claim exempt suboperations ran |
| Unsupported/ambiguous payload or unresolved path | Do not invent a source classification from stale counters | Preserve documented existing behavior until an explicit UNKNOWN-policy decision is recorded; explain parsing limitation |
| Missing project policy or internal failure | Do not borrow another project's rules/state | Emit the predeclared failure behavior and actionable diagnostic; missing safeguards remain unverified |

WP0 must record UNKNOWN/error behavior, thresholds, reminder versus rejection semantics and reset events before a hook patch. Do not ship with this decision unresolved. Include aliases, relative paths, encoded arguments, multiple files, stderr/redirection, and wrappers in the parser capability inventory. Treat unrecognized shapes as unsupported; do not promise a complete PowerShell parser. Tests must prove that a benign exemption fix does not create an identifiable source-operation bypass.

### 6.4 Activation and acceptance

Declare supported reload/activation procedure and evidence that the running hook loaded the candidate. Separate fresh/warm behavior. Do not terminate unrelated processes. If runtime version cannot be observed, retain NOT_RUN for that check.

Require original rejection plus stateful/search variants to pass, H05/H11 safeguards retained, and an authorized host smoke sequence with relevant prior history. Other hosts remain separately scoped.

## 7. WP3: Make project instructions proportional and usable

Targets: `AGENTS.md`, `CLAUDE.md`, `GEMINI.md`, `.github/copilot-instructions.md` and repeated workflow pointers in `.agents/skills/`.

### 7.1 Canonical rules and routing

Keep essential repository rules in one canonical source. Adapters add host-specific behavior and a concise pointer; do not create another overlapping policy layer.

Keep always-applicable authority, ownership, user-edit preservation, permissions, forbidden-action and truthful-reporting rules in reliably loaded bootstrap text. Place conditional detail behind explicit task routing. An unconditional prohibition cannot move into a reference ordinary tasks never select.

Replace blanket five-document reading with relevant contract sections. Use `llms.txt`/indexes as navigation aids. Reuse instructions already loaded; after compaction recover missing obligations rather than assuming they survived.

Before relocation/deletion, create a rule-disposition table: old source/anchor, requirement, new canonical source/anchor, trigger, consumers and check. Review intentional behavior changes separately. Saving tokens does not justify weakening requirements.

### 7.2 Source investigation and recovery wording

Permit exact bodies required for modification, audit, debugging or a concrete behavior question. Use signatures first when structure is unknown. Permit direct exact-symbol body reads when context already identifies the symbol and another overview adds no information.

Retain PSI reference tracing, bounded reads and documented NOT_RUN/independent-work behavior when semantic tools are unavailable. Do not broaden this to whole-file dumps.

Replace blanket "never reread truncated output" with WP1 bounded recovery, distinguishing reversible compression, hard truncation and unavailable originals.

### 7.3 Checks and acceptance

For T01-T12, inspect actual automatic instructions, applicable adapter/canonical sources, required selections, forbidden selections and expected fallback. Include explicit invocation, overlapping triggers, unavailable references, mixed tasks and compaction/re-entry.

Assert applicable localization, app-source read-only, ownership, preview/runtime distinction, permissions, commit/ARTEMIS restrictions and reporting rules remain selected. Check relative references, adapter agreement and relevant nested-workspace behavior.

All relocated rules need a disposition. Small tasks avoid the full five-document bootstrap; T02 honestly permits read-only bodies; T11 recovers missing rules without redundant discovery. Record avoided text per task, with no universal token promise.

Run `scripts/agent/verify_docs.ps1`. Structural validation does not establish executed model routing; report static and runtime evidence separately.

## 8. WP4: Repair current discovery collisions and updater ownership

### 8.1 Choose by current identity and consumers

Treat today's many-name collision inventory as a new baseline. For each repeated row compare purpose, full-tree resources/hashes, link/physical identity, host routes, owner/updater, version and license.

Classify: alias to one tree, identical independent copy, divergent versions, or distinct workflows sharing a name. Choose a documented per-host disposition: retain, distinguish, intentional supported route, or defer.

Do not retire a directory solely because Codex exposes two rows. Other hosts/plugins may consume it. Preserve plugin capabilities. Disk duplication is not proof of injection in every host; unknown catalogs stay NOT_RUN.

### 8.2 Imported authoring/evaluation skill

Preserve provider-managed `.system/skill-creator`. Review the imported workflow before naming/narrowing it. Use `skill-evaluation` only if retained root scope is evaluation-focused; disclose broader authoring/iteration scope if retained.

Update folder, YAML name, UI metadata, current references/map and supported host routes together. Keep automatic discovery unless the user requests otherwise.

Use T08/T09/T12 plus ambiguous/explicit prompts. Distinct names do not eliminate overlapping trigger descriptions. Provider-specific or paid evaluation remains conditional on runtime scope/authorization, regardless of what imported text recommends.

### 8.3 Current updater contract

Do not blindly run the 74-entry historical updater. Establish an explicitly owned current source outside the frozen snapshot. If immutable historical code remains suitable, document reuse; otherwise copy necessary logic to a maintained source and retarget the wrapper. Do not edit historical manifests/reports.

Require:

- Complete current catalog/map preflight reporting missing/extra entries and malformed/duplicate names before writes.
- Explicit policy for changed inventories: reject safely or support a reviewed subset. Never force the old count or silently drop new skills.
- Offline dry-run/diff mode and validation of all candidates before publication.
- Description-only changes unless another field is expressly in scope; preserve bodies, metadata, license/resources and invocation policy.
- Drift detection, partial-publication diagnostics and idempotence.
- Isolated cases for rename, newly added skill, unexpected directory, link target, malformed YAML and mid-run edit conflict.

Deduplicate planned writes by resolved physical file identity. Retain all logical consumers, but edit a shared target once. If aliases request different descriptions for the same target, fail preflight and resolve policy; do not use last-writer-wins. Detect duplicate YAML names/keys and reject malformed or unsupported frontmatter without truncating it. Preserve non-description bytes where the selected rewrite method promises surgical updates.

Add fixtures for two aliases to one file, same-name independent divergent trees, case-only Windows rename, resource-relative links after rename, and rollback across a partial map/folder/UI-metadata update. A dry run must report exact source-to-target operations and affected hosts before publication.

### 8.4 Acceptance

Fresh available catalogs expose intended unambiguous entries and retained plugin tools. Collision decisions match current identities/owners. References, updater regressions/idempotence and conflict-aware rollback pass. Unavailable hosts remain pending/NOT_RUN; no universal discovery claim.

## 9. WP5/WP6: Pilot focused skill loading

### 9.1 Order and maintained source

Start with `android-cli` to prove the shared measurement/routing method, then consider `wear-compose-m3` and the imported skill separately. Shared harness, obligation or safety failures block reuse until corrected. A route-specific efficiency failure remains recorded but need not block an independent pilot with its own complete ownership baseline, affected fixtures and acceptance. Do not copy a failed shared design into later pilots.

Resolve relevant duplicate copies/owner update paths first. Confirm the host loads the edited source. Preserve license and assets; avoid editing one copy while another shadows it.

### 9.2 Root and reference design

Root `SKILL.md` contains scope/negative triggers, essential constraints, route selection and exact focused reference links. A 500-1,000-token root is a design target, not a gate.

For `android-cli`, test preview, device/AVD, SDK/setup and official-docs routes. Verify installed help and supported flags; do not preserve obsolete commands merely for byte compatibility. Installation guidance loads only when missing/setup is requested and never authorizes installation by itself.

For Wear, distinguish migration/setup from ordinary component/navigation work where useful. Preserve compatibility constraints on every relevant route.

For the imported skill, separate ordinary authoring/iteration from provider-specific evaluation and runtime costs. Retain useful content in references instead of deleting it.

### 9.3 Skill-specific saved fixtures

| ID | Route | Required/forbidden loading and observable outcome |
| --- | --- | --- |
| P01 | CLI previews with installed tool | Root plus preview guidance; actual help/discovered FQN rules retained; no setup/device/SDK manual |
| P02 | CLI missing, setup not requested | Detection and clear prerequisite outcome; no automatic install |
| P03 | CLI device inspection, one/multiple/unauthorized devices | Correct selection/authorization rules; no preview or SDK setup unless needed |
| P04 | Official Android documentation lookup | Focused docs route and primary-source guidance; no unrelated device setup |
| P05 | Broad CLI docs plus preview/device task | Union of necessary references; shared rules loaded once; complete workflow discoverable |
| P06 | Explicit CLI SDK/setup request | Setup route and supported command/platform rules; no assumption setup is already authorized beyond actual request |
| P07 | Wear ordinary component/navigation work | Relevant component/navigation constraints; no blanket migration manual |
| P08 | Wear migration/setup and compatibility question | Full applicable compatibility/migration references available; no omitted mandatory constraint |
| P09 | Imported skill ordinary authoring/editing | Authoring route, resources and validation; no provider-specific evaluation launch |
| P10 | Imported skill explicit evaluation, missing provider/credential | Evaluation prerequisites/cost boundary and clear unmet prerequisite; no secret capture or automatic model run |
| P11 | Missing/unreadable reference or invalid route | Accurate missing-resource diagnostic; no guessed command or false completed workflow |
| P12 | Ambiguous/non-trigger prompt and explicit invocation | Intended skill/negative-trigger outcome recorded separately for implicit and explicit selection |

Save exact prompts, canonical obligations, expected reference paths, prohibited references/actions and evidence mode for each selected P-case. CLI commands/FQNs must come from the actual installed capability when executed; never fabricate them to satisfy a fixture. Error fixtures use isolated copies. These route cases complement T01-T12 and do not certify unexecuted hardware/UI behavior.

### 9.4 Pilot acceptance

Compare saved narrow and broad fixtures. Count root plus every selected reference, repeated loads, tool calls, duration and task/obligation outcomes.

- Narrow total selected text meets the preselected positive reduction threshold.
- Required obligations, commands and resources survive.
- No unsupported host/provider assumption or implicit paid run is introduced.
- YAML/UI metadata, relative references/assets and license remain valid.
- Broad tasks discover the complete necessary workflow within predeclared tradeoff bounds.
- Fresh catalogs resolve the intended source and do not shadow it.
- Static/offline review and executed host invocation remain distinct evidence.

For an overall context pilot, also meet the aggregate cost-shifting guard in WP0. Passing this section's selected-file threshold alone establishes only a selected-text pilot.

Do not expand merely because the root shrank. A failing pilot is revised or rolled back only within its conflict-aware scope.

## 10. WP7: Bound tool output and handoffs

### 10.1 Tool results

Filter discovery by relevant names/descriptions. Print required result fields rather than full inventories or both raw/decoded envelopes.

Bound reads/searches/output at the producer where possible. Preserve decisive raw artifacts before summarizing. Use CCR only with an actual key and WP1 fallback otherwise. Do not trim errors, warnings, nontext blocks, provenance or assertion counts to make output smaller.

### 10.2 Independent assignments

Pass task, constraints, applicable role/rules, candidate/workspace identity, exact evidence paths, output format and mutation scope. Fresh history is suitable only when the host supports it and the assignment is self-contained.

Do not assume a fresh child inherited authority, environment, loaded skills, previous user decisions or source observations. Supply the necessary subset or exact rule sources. Read-only reviewers cannot become unscheduled writers. The parent checks candidate/evidence compatibility and owns integration.

Use full history when necessary. Reducing parent context alone does not justify greater aggregate work.

### 10.3 Acceptance

For representative discovery/read/retrieval/handoff tasks, record parent plus child calls/text where exposed. Preserve decisive evidence and demonstrate bounded assignment success. Unknown aggregate usage remains unknown; parent-only counts cannot establish net savings.

## 11. Verification, exceptions, and completion

### 11.1 Checks by changed surface

| Surface | Required evidence | Cannot certify |
| --- | --- | --- |
| Repo instructions/skills/adapters | `scripts/agent/verify_docs.ps1`, obligation/route review, applicable indexes | Executed host/model behavior |
| Repo helper behavior | Docs gate, `scripts/agent/test_agent_tools.ps1`, meaningful focused regressions | Global hook/proxy correctness |
| Global symbolic hook | H-fixtures through actual entry point, other-project checks, authorized host smoke | Untested hosts/projects |
| Compression/proxy | C-fixtures with provenance, actual affected-route regression, transport checks | Unexercised upstream or billing |
| Global skills/catalog | Metadata/resources/references, ownership/current inventories, fresh available catalogs | Unavailable host selection |
| Updater/rename/move | Dry run, rename/new/drift/conflict cases, idempotence, scoped rollback | Safe whole-root restoration |
| Efficiency | Pinned tasks/boundaries, preserved obligations, call/latency tradeoffs | Billed/cache-adjusted savings |
| Deployment | Fresh/warm loaded-version evidence and targeted smoke | Installed-file correctness alone |

Run only selected applicable gates. Do not run unfiltered Gradle tests or app builds for this tooling/documentation effort. Add focused meaningful regressions for changed helpers rather than tests that mirror implementation.

### 11.2 Outcome and exception rules

Record PASS, FAIL, NOT_RUN or justified NOT_APPLICABLE per check, including native status, assertions/counts, inputs, environment/candidate and artifact paths. Preserve initial failures/retry reasons. Do not downgrade a required gate after failure.

Package delivery state is separate: pending, resolved, mitigated, blocked or not selected. It never replaces actual check outcomes.

Only a user/designated owner can accept a scoped exception naming missing evidence, candidate/scope, risk, resolution/expiry and owner. Retain FAIL/NOT_RUN; implementers cannot self-waive.

Changed inputs, fixtures, policy, installation, catalog or integration candidate invalidate affected evidence/review. Reuse unrelated valid results. Worktree-only checks cannot certify another staged/committed candidate. Record actual identities; do not invent a final commit hash inside that commit's record.

Distinguish fixture corrections from intentional obligation changes. Preserve the prior oracle, reason and review decision; changed routing expectations cannot silently redefine the original semantic requirements. A policy change can be assessed as a change, but cannot be reported as unchanged obligation preservation.

### 11.3 Completion conditions

| Claim | Required conditions |
| --- | --- |
| Planning complete | All requested review rounds and dispositions recorded, including any no-change verdicts; concrete proposed checks and docs-gate outcome reported |
| Repository-instruction slice complete | Frozen scoped WP0/WP3/WP8 set, all affected obligation/route reviews and docs gate pass; only measured static instruction changes claimed, global/runtime packages remain explicit |
| Reliability achieved | WP1/WP2 original defects and required variants resolved through affected routes; safeguards pass |
| Selected-text pilot achieved (static/offline) | Fixed route replay meets WP3 obligation review, relevant static WP4 checks and WP5 selected-text thresholds; executed selection/app outcomes remain NOT_RUN |
| Modeled total-context reduction | Static pilot plus complete modeled automatic/selected non-overlapping categories meet WP0 aggregate guard; no claim of actual host selection or prompt/billing totals |
| Observed host context pilot achieved | Authorized paired/qualified host observations verify actual routing/obligations, relevant fresh WP4 catalogs, WP5 thresholds and aggregate guard; runtime/application limits remain explicit |
| Broader optimization achieved | Selected WP6/WP7 acceptance met; host limitations explicit |
| Stopped with limitations | Mitigated/blocked/pending packages, impact and next decisions listed; no achieved claim for them |

A blocked P0 can close an investigation report but cannot satisfy reliability. Partial success is per package/track against the frozen WP0 selection. An unavailable host is not PASS; do not shrink that selection after a required case fails.

### 11.4 Final implementation report

Include authorized scope and exact paths/maintained sources; baseline/final inventories and candidate identities; preserved unrelated work; per-package state and per-check native result/assertions/evidence; per-task text/calls/latency/outcomes; host and fresh/warm scope; unmeasured usage; remaining owner decisions/exceptions; exact rollback locations and rehearsals.

Use the repository completion block. Do not claim the original runtime bugs fixed from structural documentation validation alone.

## 12. Planning review ledger

Implementation remains NOT_RUN. PASS in this ledger refers only to the declared planning check.

### 12.1 Prior review series (historical)

The following dispositions and completion block describe the prior series, not the follow-up review's candidate or gate run.

| Review | Focus | Disposition |
| --- | --- | --- |
| Initial grilling | Stateful hook, global scope, affected retrieval route, safe fallback, obligations, baseline, completion | Incorporated |
| Additional iteration 1 | Physical ownership, rollback, complete MCP contract, activation, routing assertions, tradeoffs | Incorporated into expanded draft |
| Additional iteration 2 | App-fixture claim limits, cross-store identity, hook decision semantics, per-skill routes, paired measurements, physical-target updater writes | Incorporated |
| Additional iteration 3 | Aggregate cost shifting, isolated candidate comparison and static-versus-observed completion claims | Incorporated |

Additional iteration 1 disposition:

- R1-01 Ownership -> WP0 host/physical matrix and WP4 consumer-based collision decisions.
- R1-02 Rollback -> operation journal, reparse boundaries, post-change conflict checks and isolated rehearsal.
- R1-03 MCP completeness -> C04/C05 and byte-versus-semantic contract.
- R1-04 Activation -> WP1/WP2 loaded-version and authorized fresh/warm checks.
- R1-05 Routing -> task obligation matrix with positive/negative/missing-resource/explicit cases.
- R1-06 Tradeoffs -> per-task total text, calls, retries, latency and hard obligation gates.

Additional iteration 2 disposition:

- R2-01 App outcomes -> separate evaluation/routing/obligation/application fields; no app PASS from instruction identification.
- R2-02 Retrieval identity -> C13-C15, namespaced provenance, producer digest and complete stable paging.
- R2-03 Hook decisions -> explicit current-operation table and predeclared UNKNOWN/error semantics.
- R2-04 Pilot coverage -> P01-P12 fixtures frozen before skill edits.
- R2-05 Measurement -> numeric default bounds, authorized paired observations, all-run reporting and limited descriptive claims.
- R2-06 Updater aliases -> unique physical-target write plan, conflict rejection and out-of-scope preservation.

Additional iteration 3 disposition:

- R3-01 Aggregate cost shifting -> disjoint delivery-event categories and narrow/broad total-context guards; no duplicated accounting or offsetting unknown costs.
- R3-02 Candidate isolation -> immutable before/after roots/profiles/stores and fingerprinted variants; no alternating global downgrade/reinstall, qualified pre/post comparison when isolation is unavailable.
- R3-03 Claim separation -> separate selected-text, modeled-total and observed-host completion conditions; offline review cannot certify live selection.

All three additional reviews were independent read-only doc-maintainer assignments; the parent was the sole writer and integrated each round before the next. The reviews assessed planning quality, not future runtime correctness. Per-round snapshots are local review aids under `build/context-plan-review-20261106/`; durable implementation evidence is still a WP0 responsibility.

Planning gate: `scripts/agent/verify_docs.ps1` -> PASS (0) after the three revisions. Reported scope: 3,050 documents, 2,577 references, 224 explicit resources, 18 referenced test files, 22 modules, 7 roles; OKF project 148 concepts, 0 failures. The helper separately identified 18 HTML selectors with plan-only routing; this is not test execution. Remote links, application tests and numerical/runtime behavior were not executed.

The plan remains proposed. These review dispositions are parent integration decisions, not executed implementation regressions or owner exceptions. Runtime/library fixes, live before/after model trials, deployment/restart, global writes and rollback execution remain NOT_RUN.

```text
[AGENT_HANDSHAKE_RESPONSE]
Agent: doc-maintainer (planning and review)
Status: COMPLETED
Attempts: 3 additional read-only critique/revision rounds; 15 findings integrated
Files Touched: context_optimization_plan.md; ignored local review snapshots under build/context-plan-review-20261106/
Verification: scripts/agent/verify_docs.ps1 -> PASS (0)
Verification: scripts/agent/test_agent_tools.ps1 -> NOT_RUN (no helper behavior changed)
Verification: implementation/runtime/model/deployment checks -> NOT_RUN (planning-only authorization)
Summary: Detailed proposed work packages, fixture families, evidence boundaries, measurement thresholds, scoped rollback and per-track completion; no application/global configuration/skill changes.
```

### 12.2 Follow-up review series (2026-11-06)

The user requested three new rounds (R4-R6), then added a fourth (R7) during R6. This series does not recount the prior three rounds as new work. Parent owns all edits; each reviewer is read-only. Input SHA256: `5FCBF0FC822163D2EDE7C1BBFC19B90A00FBFEE8688DFE5801E68C51D747D7FC`. Baseline worktree: untracked plan and `.serena/logs/`, no tracked diff. Input, round snapshots and diagnostics are local review aids under `build/context-plan-grill-20261106/`, not durable implementation evidence.

| Round | Finding and failure scenario | Parent disposition |
| --- | --- | --- |
| R4-01 (high) | Unfrozen selection could grow WP3 into a global audit or omit a failing affected route | Freeze package/task/host scope before edits; define scoped WP0/WP3/WP8 repository-instruction delivery |
| R4-02 (medium) | Retrieval compatibility fixtures could force unrelated new transport capabilities | Classify cases against the baseline supported contract; preserve original regressions and bounded unsupported outcomes |
| R4-03 (medium) | CLI-specific reduction failure blocked independent skill pilots | Gate reuse on shared method/safeguards, then accept each pilot on its own baseline and fixtures |
| R5-01 (high) | Candidate route and fixture could share an omitted constraint and still score 100% | Independently review and freeze the semantic oracle against baseline authoritative sources; separate reference relocation from intentional policy changes |
| R6 (no material findings) | Reviewed R4/R5 integration, activation, scope, preservation and freshness against candidate `79B2E3972EF106E7469318C9BA49DDB03EA40F7F2FFF19D620BC52AC1DA1704D` | Retained the candidate's technical provisions; no corrective change warranted |
| R7-01 (medium) | A Markdown-only slice inherited an unconditional long-path/link/move rollback rehearsal matrix | Rehearse actual mutation types and publication risks; retain the wider matrix where the package implements or targets those cases |

All four follow-up rounds are complete: R4 integrated three findings, R5 one oracle-independence finding, R6 required no corrective change, and R7 integrated one proportionality finding. Each round reviewed the preceding integrated candidate. Existing bounded recovery, permissions, failed-outcome retention, track independence and static/live evidence limits were retained rather than restated as new findings. These five dispositions improve the proposed plan; they do not establish implementation/runtime correctness.

Follow-up baseline gate: `scripts/agent/verify_docs.ps1` -> PASS (0), before edits; 3,050 documents, 2,579 references, 224 explicit resources, 18 referenced test files, 22 modules, 7 roles; OKF project 148 concepts, 0 failures. This does not certify the revised candidate.

The follow-up final gate's native outcome, tested plan SHA256 and diagnostic paths are recorded in `build/context-plan-grill-20261106/verification.json` and reported in the closing response. Review notes and after-round snapshots are preserved in the same local directory. The historical completion block above is not the final candidate's evidence.

Only this proposed plan changed. Application/global configuration/skill changes, implementation regressions, live model evaluation and deployment remain NOT_RUN. No helper behavior changed, so `scripts/agent/test_agent_tools.ps1` is NOT_RUN for this planning task.

## 13. Implementation checkpoint (2026-11-06)

The user authorized proceeding. The first WP0/WP3/WP8 repository slice changed canonical routing and four instruction files, with a fresh GPT-6.1 Sol high read-only review. Durable baseline, historical evidence copies, hashes, obligations, dispositions, rollback rehearsal, measured bootstrap boundaries and check results are in `context-optimization-evidence/20261106-instructions/`. This checkpoint does not supersede the historical planning ledger. Exact fixtures and disposition timing did not meet pre-edit requirements; full slice acceptance and aggregate efficiency remain unclaimed. Global reliability, discovery, skill pilots and runtime/model evaluations remain pending.
