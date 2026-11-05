---
type: Implementation Plan
title: SDD verification re-audit and change plan
description: Records the documentation re-audit and proposes evidence-safe, scoped review and verification gates.
tags: [documentation, sdd, verification, planning]
sources:
  - resource: ../agent-workflows.md
  - resource: ../okf-profile.md
  - resource: ../architecture/implementation-status.md
  - resource: ../features/ballistic-table.md
  - resource: ../decision-tree-flow.html
  - resource: ../doc-skills-matrix.html
  - resource: ../interactive-guide.html
  - resource: ../../.agents/skills/design-system/SKILL.md
  - resource: ../../.agents/subagents/android-ui-designer.md
  - resource: ../../scripts/agent/render_all_previews.ps1
  - resource: ../../scripts/agent/test_preview_helpers.ps1
  - resource: ../../scripts/agent/verify_docs.ps1
  - resource: ../../scripts/okf/check_source_impact.py
  - resource: ../../.github/workflows/verify_docs.yml
  - resource: ../../artifacts/sdd-reaudit-20261105/helper-repros/results.json
  - resource: ../../artifacts/sdd-reaudit-20261105/linter-results.json
  - resource: ../../artifacts/sdd-reaudit-20261105/selector-results.json
  - resource: ../../artifacts/sdd-reaudit-20261105/astra-review.txt
  - resource: ../../artifacts/sdd-reaudit-20261105/sol-ultra-review.txt
  - resource: ../../artifacts/sdd-reaudit-20261105/validation-results.json
status: draft
---

# SDD verification re-audit and change plan

Prepared 2026-11-05. This is a proposed implementation plan, not an implemented
policy or an application correctness certification. The user requested the
re-audit, a change plan, and a fresh Astra maximum-effort plan review. Application
Kotlin, XML, Gradle configuration, schemas, Git staging and commits are outside
this planning task. Existing retired application plans remain retired.

Revision 3 incorporates the fresh Astra/max review of the first draft and the
subsequent fresh Sol 6.1/ultra review of upgraded revision 2. Exact reviewed drafts
are preserved as `plan-v1.snapshot` and `plan-v2.snapshot` in the audit package.
Sol reported no blockers; both optional refinements were incorporated.

## Re-audit scope and evidence

The initial working tree contained changes to two operational guides, the preview
helper and three HTML guides. During the read-only audit the user committed those
six files at `39698b267b8af0ef6f4735924ffe23f129a71e4e`. The audit agent did not
stage or commit them. Reproduction manifests pin the helper/guide source bytes.
Audit-created files live under `artifacts/sdd-reaudit-20261105/`.

Preserve these historical inputs, outputs and source pins. Any reproduction uses
a fresh caller-owned output location with create-new/no-overwrite semantics after
checking the recorded source identity. A changed source requires a separate new-run
record; do not rewrite an older result or silently renew its claim. The saved linter
probe verifies its recorded HTML pin and emits stdout only. Its original executed
writer version is retained as `linter-repro-v1.snapshot`, not the recommended replay.
Helper replays likewise use copied fixtures in a fresh owned leaf, never the archived
case directories as their output. Historical results remain historical evidence.

The new guidance explicitly calls for preview inspection and the helper now
fails on detected undersized nodes in its assumed schema. It also improves CLI
availability checks, module normalization and JSON parsing portability. However,
the original general SDD gaps remain: no canonical change-to-check matrix or
general feature acceptance lifecycle, manual requirement-to-test links, advisory
source-impact reporting and no application test jobs in the checked-in workflow.
Remote branch protections were not inspected.

| ID | Finding and location | Evidence / implication |
| :--- | :--- | :--- |
| RA-01, high | Preview success defaults true when component evidence is absent or unusable; `render_all_previews.ps1:112` and `:115`. | Missing JSON, malformed JSON, an empty-object schema and a clickable node without bounds each exited zero and received a success badge. These are reproduced false-success cases, not inferred physical accessibility defects. |
| RA-02, high | Empty output and unscoped old outputs can satisfy the preview gate; helper `:103` and `:195`. | Empty output exited zero with no audited trees. Recursive enumeration is not bound to the selected module/current invocation. Stale/foreign artifact inclusion is established by source inspection; live rendering was not run. |
| RA-03, high | The HTML linter claims complete validation without implementing the authoritative checks; `interactive-guide.html:3399`, `:3423`, `:3451` and `:3472`. | Executing the extracted real function accepted a nonexistent source as grounded and reported full gate success. It rejected the project's valid `Requirements Register` type. A browser text area cannot establish original file-byte UTF-8 validity or checkout grounding. |
| RA-04, medium | HTML mirrors current contracts and executable examples inaccurately; `decision-tree-flow.html:1118`, `:1134`, `:1139` and `doc-skills-matrix.html:1019`. | Six sampled advertised test-class names have no tracked filename matches; the actual runner's plan-only discovery also rejected two sampled selectors (native exit 1, zero candidates). The G1/G7 table description conflicts with the shipped G1 contract at `features/ballistic-table.md:17`. Simulator traces are visibly simulated; they are not treated as actual executed evidence. Copyable commands and attributed contract excerpts still need correction. |
| RA-05, medium | Current helper tests do not establish the new accessibility guarantee; `test_preview_helpers.ps1:32` and `:43`. | Rendering mocks produce no image/tree evidence; the existing preview suite passes despite RA-01/RA-02. Synthetic direct/nested undersized-node controls correctly fail, proving only the current assumed-schema traversal. |
| RA-06, high | General review/pre-commit/pre-merge policy remains proposed, not enforced; `agent-workflows.md` and `.github/workflows/verify_docs.yml`. | No policy matrix was added by this change. Source-impact remains advisory. A passing documentation/helper job does not prove semantic contract consistency or application acceptance. |

| Audit check | Actual result | Limit |
| :--- | :--- | :--- |
| Existing documentation gate | PASS, native exit 0, including nested OKF/index validation | Structural checks; not HTML semantic parity or application tests. |
| Existing helper suite | PASS, native exit 0 | Includes 29 preview assertions, which miss RA-01/RA-02. |
| Seven synthetic preview cases | Five false-success paths reproduced; two direct/nested small-node controls correctly rejected | Offline assumed schema only; native outcomes and source pins in the helper reproduction manifest. |
| Extracted HTML linter | Both advertised guarantee mismatches reproduced; probe exit 0 | Headless function execution, not browser visual inspection. Initial inline probe failed on PowerShell quoting; the saved-script probe produced the cited evidence. |
| Live CLI schema/rendering, actual touch regions, browser visuals, device behavior | NOT_RUN | No conclusions about physical hit targets, complete accessibility, or runtime behavior. |

## Intended result and scope

Keep OKF, feature contracts, project skills and existing named-test runners.
Repair misleading verification claims first. Then introduce one canonical,
proportionate workflow whose checks depend on changed behavior and risk.

Own future edits in `docs/`, `.agents/`, `scripts/agent/`, applicable
`scripts/okf/` tests and `.github/`. Production behavior changes require a separate
implementation assignment. Only one writer runs at a time; read-only review may
run alongside it. Build/test invocations that share outputs run sequentially.
No ARTEMIS, automatic commit, repository reset, auto-stash, package installation,
special compiler harness or validation bypass is implied by this plan.

## Phase 1: Make preview evidence trustworthy

Owner: parent/doc-maintainer for the helper and guidance; test-engineer for
focused regression coverage, scheduled as a single writer.

1. Read the Android CLI skill and inspect installed help before selecting supported
   discovery/render commands. Capture a minimal real component-tree sample from
   an actually discovered preview, with target, FQN, configuration and tool version.
   Establish schema, coordinate units, density provenance and whether the exposed
   bounds represent effective touch regions or visual/layout nodes. If this cannot
   be established, report touch-size verification as NOT_RUN and narrow the claim.
2. Represent missing, malformed, unsupported or incomplete evidence separately
   from verified compliance. No success badge without sufficient evidence.
   A required evidence check returns a nonzero gate result for incomplete evidence;
   its underlying accessibility result remains NOT_RUN. A supported, measured
   violation is FAIL. Do not silently assume density 420 or invent missing bounds.
3. Bind a run to its selected targets and newly produced artifacts. Use a unique
   owned output leaf or an exact invocation manifest; do not clean shared outputs.
   Require expected images and supported trees. A valid selection with no required
   previews needs an explicit applicability decision, not an empty successful audit.
   Separately distinguish a schema-validated static preview with zero eligible
   controls from unsupported traversal that recognizes none. Record eligible and
   evaluated counts and the applicability reason. A legitimate noninteractive
   preview need not contain a clickable control; report no applicable touch targets,
   without advertising general accessibility compliance. Unsupported traversal
   remains NOT_RUN and cannot masquerade as this legitimate case.
4. Preserve `-SkipRender` for offline/archive inspection, clearly identifying its
   source scope and freshness. It cannot certify that the current source rendered.
5. Add focused fixtures for empty/missing/malformed evidence, unsupported schema,
   unknown density, missing/invalid bounds, nested valid/invalid nodes, and
   stale/foreign-module artifacts. Include a validated noninteractive preview,
   unsupported traversal and valid supported-schema controls as separate cases.
   Verify native status and generated report labels. Adapt old empty-render mocks
   so legitimate success tests provide valid synthetic image/tree artifacts conforming
   to the separately verified schema. Keep helper regressions hermetic; live schema
   capture/verification is a separate prerequisite, not an offline-suite dependency.
6. Align the skill/role wording with the verified capability. A touch-size screen
   is one accessibility check; retain separate visual and runtime inspection.

Exit criteria VFY-01/VFY-02: reproduced false-success cases cannot advertise PASS;
supported positive/negative controls behave correctly; selected-run evidence and
archive-only evidence are distinguishable. Real CLI/schema checks are separately
reported and required before claiming current-render touch-size validation.

## Phase 2: Restore one source of truth for the HTML guides

Owner: doc-maintainer; read-only reviewer checks parity with canonical contracts.

1. Label the linter as an illustrative text/frontmatter exercise. Remove full-gate,
   original-byte encoding and grounded-source claims it cannot establish. Link the
   authoritative local validators instead of implementing a second full validator.
   Align illustrative type handling with the pinned project profile.
2. Correct sampled contract summaries, paths and test selectors using the current
   feature/architecture contracts and actual tracked test filenames. Validate all
   advertised copyable selectors, not just the six sampled by this audit; use the
   existing runner's supported routing/plan mode where appropriate. A routing plan
   is not execution evidence.
3. Retain visibly labelled simulated traces. Distinguish illustrative/estimated
   token figures from measured consumption; remove unsupported safety/exhaustiveness
   claims about excluding other contracts or all historical evidence.
4. Keep these HTML pages optional human-oriented views. Add a small checked
   inventory of referenced paths/selectors, sourced from existing registries where
   available, and a deterministic parity check for those machine-checkable values.
   Review prose claims semantically. Do not copy full contracts into another registry
   or require agents to load the HTML pages for routine changes.

Exit criteria VFY-03/VFY-04: no illustrative widget advertises authoritative PASS;
valid project types are not described as forbidden; advertised executable selectors
resolve; factual summaries agree with current contracts. A bounded browser check
verifies revised widgets and labels when HTML behavior is edited.

## Phase 3: Define the review and execution policy

Owner: parent/doc-maintainer, with test-engineer and feature-owner review.

Add one authoritative matrix and short readiness rules to `agent-workflows.md`.
Skills and roles link to it. Substantial behavior changes record acceptance criteria
and selected verification before editing. Small reversible edits reuse the existing
contract and need no new document or redundant test.

| Change | Local checks before a normal commit | Review / additional deadline |
| :--- | :--- | :--- |
| Docs/skills/roles | Existing documentation gate, including nested OKF/index checks | Contract accuracy and changed claims; avoid duplicate OKF invocation. |
| Agent helpers | Documentation and existing helper gates plus focused meaningful regressions | Error paths, supported hosts, and native outcomes. |
| Strings | Signature validation and parity using dynamically discovered locales | Relevant layout cases; linguistic quality is a separate claim. |
| Business logic/shared values | Named domain/ViewModel tests plus affected consumers | Failure, compatibility and value/unit round trips. |
| Numerical algorithms/canonical conversions | Relevant reference and boundary fixtures with declared units and preselected tolerances | Independent domain review for high-risk changes; do not treat display-only formatting as a solver change. |
| Persistence/schema | Affected real baseline migration and record recovery tests | Required recovery/device scenarios; mocked DDL alone is insufficient. |
| Source boundaries/module dependencies/DI | Applicable source-boundary and DI checks | Resolved graph checks for dependency changes before merge; no duplicate source gate when the full invocation already covers it. |
| Compose/platform behavior | Relevant named UI tests and discovered/rendered/inspected previews when visual behavior changes | Representative OS/IME/permission/service/navigation scenarios assigned an explicit merge or release deadline before execution and reviewed against acceptance. |

Review must challenge acceptance coverage, test selection and assertion quality,
compatibility, changed/deleted tests and fixtures, numerical tolerances, and contract
weakening. High-risk changes require separate domain review. Passing tests alone
do not satisfy review; review alone does not establish executed verification.

Keep these readiness rules explicit:

- Checkpoint/WIP commits may preserve unfinished work. Use **local checks complete**
  for the local milestone and **merge-ready** only for the full required checks plus
  review for the merge milestone. Declare and review applicability and deadlines
  before execution. Initially reviewed release-only requirements remain visible as
  outstanding release evidence when declaring merge readiness. Reclassifying an
  unmet merge requirement after failure/absence is a merge exception, not ordinary
  release scheduling. Routine justified non-applicability remains normal selection.
  Release readiness requires completing its outstanding release requirements or
  recording an authorized release exception in the same change record, retaining
  each check's actual outcome; no separate release ledger is required.
  Actual commit execution still requires the user's explicit agreement.
- Select merge checks from the full base-to-candidate change, including earlier
  commits, renames, deletions and shared consumers. An unavailable base is unknown
  scope. Review path-based selection and no-behavior-change declarations.
- Local evidence cannot certify a staged candidate when relevant unstaged or
  untracked source, fixtures or generated inputs contributed to the result. Do not
  auto-stash/reset. Resolve the mismatch or retain the narrower worktree-only claim.
  Record the staged-tree identity for a local commit claim, and the comparison base,
  branch head, target-branch head and actually tested integration candidate for merge
  claims. Do not equate a branch-head test with testing its integration result.
  Target-branch movement or rebase requires regenerating/revalidating that integration
  claim; reuse individual checks only where their relevant tested inputs still match.
  Use existing Git identities, not a new fingerprinting framework.
- PASS means the intended check succeeded for the stated inputs. Attributable
  cached/UP-TO-DATE evidence may be reused with its original scope; a zero-match
  filter, missing report or successful wrapper alone cannot establish PASS.
- Preserve initial failures and retry reasons. Distinguish a regression, an
  established baseline problem and an environment failure. No passing retry erases
  an unexplained failure, and a compile/validation bypass cannot prove its bypassed
  property. Ordinary supported runner flags do not require extra permission.
- Required absent, skipped, cancelled, stale, failing or NOT_RUN checks hold merge
  readiness. A user/designated-owner exception must name candidate/scope, missing
  evidence, risk and expiry/resolution condition; retain original FAIL/NOT_RUN.
  An implementer cannot self-waive. Existing unrelated historical gaps are not
  automatically new obligations or reopened implementation work.
- Changes to relevant source, tests, fixtures, configuration or tooling invalidate
  affected evidence and review conclusions. Reuse unrelated valid results.
- Keep only criterion links, selection rationale/deadlines, review decision and
  command/outcome/candidate/environment/artifact links in the change record. Preserve
  detailed logs before later runs overwrite them; avoid another ledger per commit.

Exit criteria VFY-05/VFY-06: one canonical policy, reviewed selection/deadlines for a
pilot, and explicit consequences for missing or mismatched evidence. No runtime
permission or implementation obligation is created by merely documenting a proposal.

## Phase 4: Pilot, then enforce the proven selection

Owner: parent and test-engineer; repository administrator for remote settings.

1. Pilot the policy on the next separately authorized meaningful change. Use that
   change's existing record. Check typo-only work, shared conversion impact, staged
   mismatch, missing migration coverage, empty filters, flaky retry, absent device,
   review amendments, target-branch movement and rebase as policy/fixture scenarios
   where appropriate.
2. Resolve selection ambiguity before adding CI routing. Preserve the named-class
   runner and prohibition on unfiltered Gradle tests. Do not run every benchmark,
   every device or the entire documentation bundle for each unrelated application edit.
3. Add required CI checks for the selected final candidate and reviewed impact
   disposition. Retain the source-impact check's honest limitation: changed cited
   paths are a review signal, not proof of semantic conformance. Unclassified changes
   or unavailable bases require disposition; any concept edit alone is insufficient.
   Do not turn an incomplete citation inventory into a blanket merge blocker without
   first defining and testing a usable reviewed disposition path.
   Include selector fixtures for an irrelevant concept edit accompanying a source
   change, an uncited changed path, and an application/build/manifest input consumed
   by documentation validators. Test selection cannot depend only on current advisory
   findings or on whether a Markdown file changed.
4. Verify required-status/branch-protection configuration before claiming enforcement.
   Hooks remain optional early feedback and never the sole merge authority. Required
   jobs must distinguish validated applicability from cancellation, omission or empty
   execution. Missing prerequisites cannot silently become a successful required job.
5. Retain decisive acceptance artifacts durably, with candidate/configuration/command
   provenance. Pilot with links to existing artifacts rather than a new hashing system.
   Record measured command time and context consumed if optimizing cost; do not promise
   token savings from illustrative estimates.

Exit criteria VFY-07/VFY-08: a bounded pilot exercises readiness consequences; CI
selection handles full-change impact and unknown scope; remote enforcement and
artifact availability have actual evidence or remain explicitly pending.

## Validation and completion

Implementation is not authorized by this plan alone. For future doc/helper edits,
run the existing documentation gate and helper gate as required, plus focused new
regressions. Use the documented Android CLI workflow for any live preview checks;
inspect PNGs and preserve schema/configuration evidence. Do not infer device
correctness, linguistic quality or field accuracy from these gates.

The deliverable includes this draft, its deterministic reports-index entry and the
small self-contained `artifacts/sdd-reaudit-20261105/` evidence/reproduction/review
package, including every locally cited source and reproduction input. The package
is the proposed repository-resident durable location; it must travel with this plan
if publication/commit is later authorized. Local presence alone does not prove
durability. Validate references and required package contents in a clean checkout
of the eventual publication candidate before claiming portable publication; that
clean-checkout check remains NOT_RUN during this unstaged planning task. No staging
or commit is needed to deliver the draft and its evidence in the current workspace.

Fresh Astra/max review completed against version 1: one publication blocker, three
policy clarifications and two optional refinements were accepted in revision 2.
Fresh Sol 6.1/ultra review of revision 2 found no blockers and two optional
refinements, accepted in revision 3. Condensed finding/disposition records are in
`astra-review.txt` and `sol-ultra-review.txt`; reviewed line numbers resolve against
their preserved draft snapshots. Final documentation validation and the audit's
other execution outcomes are recorded in `validation-results.json`. Review completion is not implementation
approval or proof of future execution gates; clean-checkout publication and live
checks remain NOT_RUN.
