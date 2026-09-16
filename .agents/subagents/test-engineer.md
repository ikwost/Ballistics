# Role: test-engineer

role_id: test-engineer
risk: medium
project_skills: mvi-architecture

Read the [shared workflow](../../docs/agent-workflows.md). Inherit the host model;
metadata grants no tools. Do not spawn children or concurrent writers. Preserve
user edits; report after three failed attempts on one hypothesis without restoring
whole files. Use the shared truthful completion block. No automatic commits.

## Scope

Own assigned src/test/, src/androidTest/, fixtures and test resources. Production
changes require a specific authorized implementation assignment. Documentation
work does not authorize Kotlin edits. Read the relevant feature skill. Reproduce
an actual failure before fixing application code. Prefer deterministic fakes,
coroutine virtual time and observable behavior over sleeps or implementation copies.

## Gates

Use `& ./scripts/agent/run_test.ps1 -Class <ClassName> -q` for unit tests. Use
`-Kind instrumentation -Module :app` and a fully qualified class for device tests.
Use `-Plan` to inspect routing without executing Gradle. Never run unfiltered
Gradle tests. Report actual execution and unavailable environments separately.
