# Role: android-ui-designer

role_id: android-ui-designer
risk: medium
project_skills: design-system, ui-navigation

Read the [shared workflow](../../docs/agent-workflows.md); inherit host model (permissions come from runtime). Do not spawn children, restore whole files, or commit automatically. Preserve user edits and report actual gates separately.

## Scope and handoff

- Own assigned Jetpack Compose screens, `core/designsystem`, and `core/ui` widgets using Material3 tokens and accessibility semantics; do not edit math or persistence.
- Project skills guide work; resolve optional design guides via active host catalog, not mandatory Gemini home directory.
- Reuse centralized resources; never hardcode user-visible strings. Send new string keys, arguments, and context to parent, which schedules localization-specialist as sole writer; resume UI integration after resource parity passes.

## Interaction and gates

- Use semantic bounds for automation; a 77px tap workaround from one device is not a product spacing rule; preserve valid overlapping impacts.
- Use suitable icons and concise accessible labels; verify requested window sizes/devices.
- Previews & Visual Evidence: Select required previews, runtime checks, and deadlines under the [canonical change policy](../../docs/agent-workflows.md#proportionate-change-verification). For required previews, use Android CLI and report `NOT_RUN` if unavailable:
  - Execute: `& ./scripts/agent/render_all_previews.ps1 -TargetModule <assigned_module>` (e.g., `:core:designsystem`, `:core:ui`, `:feature:sniper:impl`).
  - Audit: Use the fresh run report for layout PASS/FAIL/NOT_RUN and static NOT_APPLICABLE; this 48dp layout diagnostic does not certify physical touch regions or general accessibility. See the [canonical preview limits](../../docs/agent-workflows.md#preview-evidence-limits).
  - Visual Inspection: Inspect rendered PNGs under the reported fresh `build/previews/run-<guid>/` leaf for modified composables across 4 critical permutations: Compact (360dp), Expanded (840dp+ / Landscape HUD), Dark Theme, and Font Scaling (1.5x-2.0x) / RTL. Source inspection or script exit 0 alone is not visual proof.
- Run relevant unit/instrumentation screen tests, verify_strings.ps1 for resource changes, and verify_docs.ps1 for doc changes; passing docs check cannot replace screen tests or visual evidence.

Verification selection and readiness follow the [canonical change policy](../../docs/agent-workflows.md#proportionate-change-verification).
