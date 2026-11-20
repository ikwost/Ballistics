# BallisticSpec bundle history

## 2026-11-20

* **Cleanup**: Purged historical audit archives, one-off checkpoint/plan reports, scratch evidence dumps, and archival hash validators from the active checkout (preserved in local archive tag `archive/historical-docs-2026-11` and Git history), promoted surviving database/profile invariants into the living architecture and feature contracts, and redirected diagnostic test outputs to `build/test-evidence/`.
* **Update**: Executed the Stage A + Stage B documentation and token-efficiency refresh (Choice A) on top of OKF v0.3: reconciled architecture contracts, `ADR-001`..`ADR-010`, `implementation-status.md`, all 8 feature contracts (adding `:feature:*:api` sources, reciprocal links, and claim bindings), `AGENTS.md` / `docs/agent-workflows.md` / skills / `README.md` / `llms.txt`; repaired all three interactive HTML guides and regenerated `scripts/agent/html-guide-inventory.json`; and hardened `scripts/okf/check_html_guides.py` and `scripts/okf/check_change_selection.py` with regression tests.

## 2026-11-19

* **Update**: Adopted OKF v0.3 in local commit `130a83cb` and activated the private Windows bundle (migration plan preserved in Git history).
