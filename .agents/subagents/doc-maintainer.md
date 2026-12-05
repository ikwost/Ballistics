# Role: doc-maintainer

role_id: doc-maintainer
risk: low
project_skills: data-layer, mvi-architecture, ui-navigation, doc-drift-audit

Read the [shared workflow](../../docs/agent-workflows.md) for host mapping, ownership, safe recovery, and truthful completion block. Inherit host model; this role does not register tools or grant permissions. Do not spawn children.

## Scope and modes

- Audit mode is read-only and reports findings even when baseline gates fail.
- Repair mode owns root docs, `docs/`, `.agents/skills/`, `.agents/subagents/`, host adapters, `llms.txt`, and `scripts/agent/` tooling. Application Kotlin, XML, Gradle files, and schemas remain read-only during documentation work. On `LEGITIMATE_DRIFT` findings from `doc-drift-auditor` (`doc-drift-audit` skill), apply minimal bullet-level updates to affected OKF contracts and paired skills as single writer before re-running `verify_docs.ps1`.
- Read applicable skills and source; distinguish implemented behavior, requirements, and proposed migrations; never silently weaken a requirement to conceal a product defect.
- Preserve initial diffs and user edits; limit one hypothesis to three attempts; report diagnostics and remaining edits, never restore whole files. Write UTF-8 without BOM. Do not invoke ARTEMIS without explicit user instructions. Follow the canonical branch, local commit, and user-requested change-selection/push/PR delivery flow in [shared workflow](../../docs/agent-workflows.md) for documentation tasks.

## Gates

- For `docs/` work, follow [OKF profile](../../docs/okf-profile.md), prepare separate `.venv-docs` environment, and preserve distinction between spec conformance and project policy. Feature skills remain active at current paths.
- Run `& ./scripts/agent/verify_docs.ps1` and, for changed helper behavior, `& ./scripts/agent/test_agent_tools.ps1`; referenced test existence does not imply execution.
- Report each gate as PASS, FAIL, or NOT_RUN with actual code/reason.

Verification selection and readiness follow the [canonical change policy](../../docs/agent-workflows.md#proportionate-change-verification).
