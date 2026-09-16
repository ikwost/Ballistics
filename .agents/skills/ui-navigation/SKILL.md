---
name: ui-navigation
description: Use when changing the app drawer, deep links, Navigation3 destinations/transitions, or back behavior.
---

# ui-navigation

Modules: :app, :core:navigation, :core:designsystem

Implementation package: com.eli.ballisticspec.ui.navigation. API package names may differ; module ownership defines boundaries.

Read the [agent workflow](../../../docs/agent-workflows.md) for commands and optional
platform references. Use available host skills only when relevant; none of the
Gemini-specific global skill paths is required.

## Navigation contract

AppScreenNavigation hosts Navigation3 with NavDisplay, entryProvider and a saved
back stack. AppDestinations keys are Serializable NavKey implementations. Feature
API modules expose route contracts; the app assembles implementations. Use existing
BallisticMotion transitions and inspect current predictive-back behavior before edits.

AGENTS lists the seven supported canonical deep links. AppDestinations resolves the
incoming intent with a TargetAnalysis fallback. MainActivityViewModelTest exercises
null/blank/unknown input and canonical destinations; documentation verification checks
source references only, not activity delivery or warm-start behavior.

## Handoffs and UI

Hit Factor is an existing exception to an ID-only preference: its key carries time,
shot count and optional session ID so an unsaved timer result can be transferred.
Do not force persistence without defining the revised workflow. See APP-11 in
[implementation status](../../../docs/architecture/implementation-status.md).

Drawer controls and photo submenus use rendered labels/content descriptions. Resource
keys do not automatically become accessibility selectors. Use dump_ui.ps1 with the
actual visible text and selected device. System picker interactions require fresh
inspection. Back behavior must respect current dirty-form confirmation and modal state.

## References

- [Navigation rationale](references/adr-007-rationale.md)
- [App host and keys](../../../app/src/main/java/com/eli/ballisticspec/ui/navigation/AppScreenNavigation.kt)
- [Operational registry](../../../AGENTS.md)
