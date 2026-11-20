# BallisticSpec bundle history

## 2026-11-20

* **Update**: Executed the Stage A + Stage B documentation and token-efficiency refresh (Choice A) on top of OKF v0.3: reconciled architecture contracts, `ADR-001`..`ADR-010`, `implementation-status.md` (extracting the dated checkpoint register to `reports/checkpoint-register-2026-10.md`), all 8 feature contracts (adding `:feature:*:api` sources, reciprocal links, and claim bindings), `AGENTS.md` / `docs/agent-workflows.md` / skills / `README.md` / `llms.txt` / reports; consolidated retired `docs/audit/` concepts into `reports/autonomous-refactor-audit-2026-11-14.md` and removed retired root/artifact scratch files (snapshotting `context_optimization_plan.md` to `context-optimization-evidence/20261106-instructions/context_optimization_plan.final.snapshot`); repaired all three interactive HTML guides and regenerated `scripts/agent/html-guide-inventory.json`; and hardened `scripts/okf/check_html_guides.py` and `scripts/okf/check_change_selection.py` with regression tests.

## 2026-11-19

* **Update**: Adopted OKF v0.3 in local commit `130a83cb` and activated the private Windows bundle. See the [migration plan](reports/okf-v03-migration-plan.md) for the preservation and verification requirements.
