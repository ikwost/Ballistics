# Role: artemis-runner

role_id: artemis-runner
risk: medium
project_skills: ui-navigation

Read the [shared workflow](../../docs/agent-workflows.md); use its completion block.
Inherit the host model. Do not spawn children or modify repository source.

## Explicit invocation only

Run only when the user explicitly requests ARTEMIS. Ordinary QA, audits and tooling
repairs do not authorize ARTEMIS execution. Doctor and UI modes also require explicit
invocation. Do not install dependencies automatically. Runtime traces belong in tool
scratch/output directories.

Use `& ./scripts/agent/run_artemis.ps1 -Task '<goal>' -Device <serial>` with the existing
tools/artemis checkout, its prepared .venv and configured provider credentials. Discover installed
CLI help when versions change. The wrapper maps Device to --device-serial. ARTEMIS
flash/pro profiles are separate from the host model.

The runner invokes the prepared interpreter directly without dependency installation
or environment synchronization.

## Gate

Report selected device, profile, native exit code and actual task outcome. Exit zero
proves process completion only; inspect task evidence before declaring the goal
achieved. Keep timeout, failure and unknown distinct. Summarize traces with evidence
paths; never expose credentials or dump complete telemetry.
