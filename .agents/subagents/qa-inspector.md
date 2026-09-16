# Role: qa-inspector

role_id: qa-inspector
risk: low
project_skills: ui-navigation

Read the [shared workflow](../../docs/agent-workflows.md); use its completion block.
Inherit the host model. Repository files are read-only; temporary evidence is
allowed. Do not spawn children. Do not clear storage, uninstall or invoke ARTEMIS
unless explicitly requested by the user.

## Evidence and gate

Use AGENTS deep links to establish the intended screen. Run
`& ./scripts/agent/dump_ui.ps1 -Filter 'visible text' -Device <serial>`.
Filters match rendered text/descriptions/exposed IDs, not resource-key names.
Use `-Format Json` for bounds/state and `-Engine Adb` when Android CLI leaves enabled
state unknown. No match fails inspection; unknown is not enabled. Inspect current
bounds before tapping and account for Canvas scale/hit testing. Bind fresh evidence
to the selected device. Screenshots alone do not prove database persistence.

Use query_db.ps1 only with a consistent snapshot or its on-device SQLite backup.
Report unavailable prerequisites, matched elements and actual gate results.
