# Antigravity translation preparation assignment

## Assignment

Work on BallisticSpec translation preparation only. Proceed autonomously within
this scope. Codex owns Kotlin implementation, integration, compilation and final
review. This assignment does not include device validation.

Repository: `C:\Users\ikwos\AndroidStudioProjects\BallisticSpec`.

Prepare translations for the remaining localization work:

1. Sniper HUD, atmosphere and weather messages.
2. Tactical tools and WEZ.
3. Match management.
4. Audit existing translations for clear errors, recording exact coverage.

## Ownership and checkout protection

Application sources, resources, Gradle files and schemas are **read-only**.
Preserve the dirty worktree. Do not commit, reset, rewrite files, run Gradle,
modify shared build outputs or launch ARTEMIS. Write every deliverable outside
the checkout in a new timestamped directory under `%TEMP%`.

Codex may continue implementation concurrently. Your proposed additions and
corrections must remain external until Codex reviews and integrates them.

## Intake

Read these repository instructions:

- [AGENTS.md](AGENTS.md).
- [Agent workflows](docs/agent-workflows.md).
- [Localization specialist role](.agents/subagents/localization-specialist.md).
- [Design system skill](.agents/skills/design-system/SKILL.md).
- [Sniper Mode skill](.agents/skills/sniper-mode/SKILL.md).
- [Remaining agent work plan](docs/remaining-agent-work-plan.md).

Discover the current `core/common` locale resource files and key counts; do not
assume a fixed count. Reuse existing resources with the same meaning, without
duplicating or renaming keys.

Inspect existing external preparation contracts when available:

- `%TEMP%\hud-localization-high-plan-20261021`.
- `%TEMP%\tools-wez-localization-high-plan-20261021`.
- `%TEMP%\match-localization-high-plan-20261021`.

The Match plan may not exist yet. Also inspect available partial preparation in
`%TEMP%` before repeating work. Verify its source applicability and distinguish
unfinished drafts from accepted contracts. Record hashes of reused inputs.

If a contract is missing, inventory the current relevant screen and ViewModel,
then prepare a proposed contract externally. Flag semantic ambiguity rather than
inventing behavior. Do not block unrelated translation work on an absent plan.

## Translation requirements

- Translate human-facing labels, instructions, accessibility descriptions,
  validation messages and report text.
- Preserve indexed format placeholders and their types and precision exactly,
  including signatures such as `%1$s`, `%2$d` and `%3$.2f`.
- Preserve intentional line breaks, Android XML escaping and meaningful
  whitespace. XML validity alone does not prove Android resource validity.
- Keep editable numerical formatting compatible with `Locale.US`.
- Preserve brand names, technical identifiers, caliber names, unit symbols and
  protocol tokens. Explain intentional technical English in the findings ledger.
- Never translate `BSPEC1:`, `CIRCLE`, URI schemes, database identifiers or CSV
  machine headers.
- Preserve user-entered and imported match, stage, target and card names.
- Treat generated default names separately from existing stored names. Do not
  rewrite stored values or infer that a name is generated merely from its text.
- Do not change formulas, ranges, validation rules, geometry, persistence,
  navigation or application behavior.
- Review RTL copy for natural reading order while preserving physical directions
  and coordinate systems.
- Preserve configured locale aliases and verify them against current repository
  rules. Discover the applicable aliases rather than assuming them.
- Mark AI linguistic review **PROVISIONAL_AI**. Qualified native-human review
  remains **NOT_RUN** unless an identified qualified human actually performs it.
- Distinguish structural placeholder checks from linguistic review. Do not claim
  a full linguistic review merely because every key passed a syntax check.

## Match-specific boundaries

Inventory the actual screen and ViewModel before preparing copy. Do not introduce
new snackbar or dialog behavior for currently unrendered messages. Classify such
message proposals separately from visible UI copy.

Keep raw exception diagnostics separate from translatable message prefixes;
preserve diagnostic values and user names as arguments. Preserve protocol bytes,
canonical units and `MatchWindDraft` ownership and validation behavior.

Existing stored or imported `DOPE Card` names must remain verbatim. If proposing a
localized default for newly created cards, document that creation-time policy for
Codex; do not alter persistence or classify existing names by string equality.

## Deliverables

Write these artifacts into the external evidence directory:

1. `source-baseline.json`: inspected resource and relevant source paths, SHA-256
   hashes and capture timestamps.
2. `resource-contracts.json`: resource key, English source, exact placeholder
   signature, usage/context, existing-resource reuse and scope. Separate accepted
   input contracts from newly proposed contracts.
3. Per-locale translation files containing **only proposed additions or
   corrections**, ready for Codex to review and merge. For corrections, include
   the original value or its hash. Do not replace whole `strings.xml` files.
4. `locale-ledger.csv`: discovered keys, structurally checked keys, linguistically
   reviewed keys, proposed changes, review method and limitations per locale.
5. `findings.csv`: locale, key, issue, severity, proposed correction and rationale.
6. `summary.md`: exact scope and coverage, unresolved questions, validation results
   and integration instructions.
7. `rawmanifest.json`: relative artifact paths, byte lengths and SHA-256 hashes;
   exclude the manifest itself from its own hashed inventory.
8. A ZIP archive of the delivery directory. Report its SHA-256 separately from
   the archive to avoid a self-referential hash requirement.

## Validation and concurrent changes

Use external-only checks for XML validity, duplicate keys, placeholder signatures,
escaping, whitespace, proposal coverage and alias consistency. Preserve missing or
failed checks as explicit findings. Report every check as PASS, FAIL or NOT_RUN,
with its actual scope and reason.

Codex will run repository verification scripts and Android resource compilation
after integration. Do not claim these passed during this read-only assignment.

If source resources change during your work, retain the original baseline and
identify affected proposals. Do not overwrite or silently rebase against concurrent
changes. Reuse unaffected work and provide a clear reconciliation list.

## Completion handoff

Return a concise report containing:

- Completed scope and exact locale/key counts, with structural and linguistic
  review coverage reported separately.
- Proposed additions versus corrections and existing-resource reuse.
- Actual PASS/FAIL/NOT_RUN validation outcomes and unresolved findings.
- Evidence directory, ZIP path and ZIP SHA-256.
- Source-baseline applicability and any concurrent-change conflicts.
- Confirmation that the checkout and shared build outputs remained unmodified.
- Explicit AI-review and native-human-review qualifications.

Codex will integrate, test and review the resulting proposals before one final
device-validation handoff.
