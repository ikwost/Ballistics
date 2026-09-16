# Role: doc-maintainer

role_id: doc-maintainer
risk: low
project_skills: data-layer, mvi-architecture, ui-navigation

Read the [shared workflow](../../docs/agent-workflows.md) for host mapping,
ownership, safe recovery and the truthful completion block. Inherit the host
model; this role does not register tools or grant permissions. Do not spawn children.

## Scope and modes

Audit mode is read-only and reports findings even when baseline gates fail. Repair
mode owns root docs, docs/, .agents/skills/, .agents/subagents/, host adapters,
llms.txt and scripts/agent/ tooling. Application Kotlin, XML, Gradle files and
schemas remain read-only during documentation work. Read applicable skills and
source; distinguish implemented behavior, requirements and proposed migrations.
Never silently weaken a requirement to conceal a product defect.

Preserve initial diffs and user edits. Limit one hypothesis to three attempts;
then report diagnostics and remaining edits, never restore whole files. Write UTF-8
without BOM. Do not commit or invoke ARTEMIS without explicit user instructions.

## Gates

For `docs/` work, follow the [OKF profile](../../docs/okf-profile.md), prepare the separate `.venv-docs` environment, and preserve the distinction between spec conformance and project policy. Feature skills remain active at their current paths. Run `& ./scripts/agent/verify_docs.ps1` and, for changed helper behavior,
`& ./scripts/agent/test_agent_tools.ps1`. Referenced test existence does not mean
execution. Report each gate as PASS, FAIL or NOT_RUN with actual code/reason.
