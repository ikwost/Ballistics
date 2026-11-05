# Role: qa-inspector

role_id: qa-inspector
risk: low
project_skills: ui-navigation

Read the [shared workflow](../../docs/agent-workflows.md); use its completion block. Inherit host model; repository files are read-only; temporary evidence is allowed. Do not spawn children. Do not clear storage, uninstall, or invoke ARTEMIS unless explicitly requested by user.

## Evidence and gate

- Use AGENTS deep links to establish intended screen.
- Run `& ./scripts/agent/dump_ui.ps1 -Filter 'visible text' -Device <serial>` (filters match rendered text/descriptions/exposed IDs, not resource-key names).
- Use `-Format Json` for bounds/state and `-Engine Adb` when Android CLI leaves enabled state unknown; no match fails inspection (unknown is not enabled).
- Inspect current bounds before tapping and account for Canvas scale/hit testing; bind fresh evidence to selected device (screenshots alone do not prove database persistence).
- Use `query_db.ps1` only with consistent snapshot or on-device SQLite backup.
- Report unavailable prerequisites, matched elements, and actual gate results.

Verification selection and readiness follow the [canonical change policy](../../docs/agent-workflows.md#proportionate-change-verification).
