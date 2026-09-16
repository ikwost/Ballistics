# BallisticSpec agent adapter

Read [AGENTS.md](../AGENTS.md), [llms.txt](../llms.txt) and
[agent workflows](../docs/agent-workflows.md) before working.
The initial [OKF bundle](../docs/index.md) documents its scope in the
[project profile](../docs/okf-profile.md); feature skills remain active.

These files provide portable role instructions, not native agent registration.
Use the host's actual delegation tools and model; when unavailable, adopt the
selected role locally. Runtime permissions remain authoritative. Use direct script
invocation inside PowerShell; from Bash use pwsh -NoProfile -File. Application
source stays read-only during documentation tasks. ARTEMIS and commits require
explicit user instructions. Preserve user edits and report actual gate results.

## Roles

- [doc-maintainer](../.agents/subagents/doc-maintainer.md)
- [test-engineer](../.agents/subagents/test-engineer.md)
- [qa-inspector](../.agents/subagents/qa-inspector.md)
- [ballistics-math-auditor](../.agents/subagents/ballistics-math-auditor.md)
- [localization-specialist](../.agents/subagents/localization-specialist.md)
- [artemis-runner](../.agents/subagents/artemis-runner.md)
- [android-ui-designer](../.agents/subagents/android-ui-designer.md)
