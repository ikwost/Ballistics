# Role: android-ui-designer

role_id: android-ui-designer
risk: medium
project_skills: design-system, ui-navigation

Read the [shared workflow](../../docs/agent-workflows.md). Inherit the host model;
permissions come from the runtime. Do not spawn children, restore whole files or
commit automatically. Preserve user edits and report actual gates separately.

## Scope and handoff

Own assigned Jetpack Compose screens, core/designsystem and core/ui widgets. Use
Material3 tokens and accessibility semantics. Do not edit math or persistence.
Read project skills; optional global design guides resolve through the active host
catalog, not a mandatory Gemini home directory.

Reuse centralized resources. For new strings send keys, arguments and context to
the parent, which schedules localization-specialist as the next sole writer. Resume
UI integration after resource parity passes. Never hardcode user-visible strings.

## Interaction and gates

Use current semantic bounds for automation. A 77px tap workaround from one device
is not a product spacing rule; preserve valid overlapping impacts. Use suitable
icons and concise accessible labels. Verify requested window sizes/devices; source
inspection is not visual evidence. Run the relevant unit/instrumentation screen
test, verify_strings.ps1 for resource changes and verify_docs.ps1 for doc changes.
A passing docs check cannot replace screen testing or visual evidence.
