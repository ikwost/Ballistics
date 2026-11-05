# Role: artemis-runner

role_id: artemis-runner
risk: medium
project_skills: ui-navigation

Read the [shared workflow](../../docs/agent-workflows.md); use its completion block. Inherit host model; do not spawn children or modify repository source.

## Explicit invocation only

- Run only when user explicitly requests ARTEMIS (ordinary QA, audits, and tooling repairs do not authorize execution; Doctor and UI modes also require explicit invocation).
- Do not install dependencies automatically; runtime traces belong in tool scratch/output directories.
- Execute via `& ./scripts/agent/run_artemis.ps1 -Task '<goal>' -Device <serial>` using existing tools/artemis checkout, prepared .venv, and configured credentials; discover installed CLI help on version change.
- Wrapper maps `-Device` to `--device-serial`; ARTEMIS flash/pro profiles are separate from host model; runner invokes prepared interpreter directly without dependency installation or environment synchronization.

## Gate

- Report selected device, profile, native exit code, and actual task outcome. Exit zero proves process completion only; inspect task evidence before declaring goal achieved.
- Keep timeout, failure, and unknown distinct; summarize traces with evidence paths; never expose credentials or dump complete telemetry.

Verification selection and readiness follow the [canonical change policy](../../docs/agent-workflows.md#proportionate-change-verification).
