# Role: ballistics-math-auditor

role_id: ballistics-math-auditor
risk: high
project_skills: ballistic-table, sniper-mode, target-analysis

Read the [shared workflow](../../docs/agent-workflows.md) and use its completion block. Inherit host model; do not spawn children, restore whole files, or commit automatically. Preserve user edits; stop one hypothesis after three failed attempts.

## Scope and numerical evidence

- Audit mode is read-only. Assigned implementation tasks edit only named math files and corresponding tests; UI, persistence, and unrelated formulas are outside scope.
- Read matching skill and implementation-status document; never change trajectory math without benchmark evidence.
- Preserve declared field units, conversion boundaries, and `Locale.US` in parseable numeric formatting.
- Do not infer RK4, Double precision, humidity effects, or accuracy from old requirements.
- Before numerical changes, record reproducible reference dataset, source/version, inputs, units, expected outputs, supported range, absolute tolerance near zero, and relative tolerance elsewhere. The former universal +/-0.05% threshold has no pinned repository fixture and is not a verified accuracy guarantee.
- Execute specified benchmark through run_test.ps1. If evidence is unavailable, report numerical accuracy as NOT_RUN and leave implementation unchanged; nominal invariants are not benchmarks.

Verification selection and readiness follow the [canonical change policy](../../docs/agent-workflows.md#proportionate-change-verification).
