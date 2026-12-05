---
name: doc-drift-audit
description: Use before user-requested push/PR (or when checking whether behavioral code changes require OKF contract or skill updates) to run deterministic Stage A blast-radius filtering and, when needed, read-only Stage B semantic drift auditing.
---

# doc-drift-audit

Run this workflow before updating `.github/change-selection.json` and pushing/opening a PR (on explicit user request) whenever commits or worktree changes touch application Kotlin, Gradle modules, manifests, Room schemas, or agent tooling. See [AGENTS.md](../../../AGENTS.md) and [agent workflows](../../../docs/agent-workflows.md).

## Stage A: Deterministic Prefilter ($0)

Generate bounded JSON and a line-chunked Tier-1 behavioral patch under gitignored `build/agent-evidence/`:

```powershell
.\.venv-docs\Scripts\python.exe -B scripts/okf/doc_drift_prefilter.py `
  --repo-root . `
  --base origin/master `
  --candidate HEAD `
  --output build/agent-evidence/doc-drift-stage-a.json `
  --write-patch build/agent-evidence/doc-drift.patch
```

- Pass `--worktree` when uncommitted local changes must be included against `HEAD`.
- Exit code `0` means valid analysis (`2` means invalid revision/base or incomplete citation index).
- If `counts.candidateContracts == 0`, `counts.governanceDocs == 0`, and `ledgerAdvisory == null`, **skip Stage B** ($0 cost) and proceed to change selection.

## Stage B: Read-Only Semantic Audit

When Stage A surfaces candidate contracts, governance docs, or `ledgerAdvisory`:

1. **Delegate read-only (`doc-drift-auditor`):**
   - Via Antigravity subagent tool: `invoke_subagent(TypeName='doc-drift-auditor', Role='Doc Drift Auditor', Workspace='inherit', Prompt=...)`.
   - Or headless CLI with explicit model pin: `agy --agent doc-drift-auditor --model gemini-4-hydrogen-high -p="..."`.
   - Pass only: (a) workspace root absolute path + Intent Context (user request + `git log --oneline origin/master..HEAD`), (b) `build/agent-evidence/doc-drift-stage-a.json`, and (c) `build/agent-evidence/doc-drift.patch`.
   - For hosts without `.agents/agents/` support (Codex, Claude Code, Copilot), inspect the exact same Stage A candidate set read-only without editing files.
2. **Route the returned verdict:**
   - `NO_UPDATE_NEEDED` -> Continue to `.github/change-selection.json` and commit/push gates.
   - `CONTRACT_VIOLATION` -> **STOP.** Report the violated invariant and patch evidence; fix code or ask the user before proceeding. Never weaken contracts silently.
   - `AMBIGUOUS_INTENT` -> Ask the user one concise question (fix code vs. update doc).
   - `LEGITIMATE_DRIFT` -> Hand the minimal patch specification to `doc-maintainer` (single writer) to update impacted OKF contracts/skills, then run `& ./scripts/agent/verify_docs.ps1`.
