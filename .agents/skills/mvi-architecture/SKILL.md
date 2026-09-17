---
name: mvi-architecture
description: Use when changing MVI/UDF state, use-case orchestration, Koin assembly, or module dependency boundaries.
---

# mvi-architecture

Modules: :core:ui, :core:domain, :app
Implementation package: com.eli.ballisticspec. API package names may differ; module ownership defines boundaries.

Read the [OKF contract](../../../docs/architecture/mvi-architecture.md) and [agent workflow](../../../docs/agent-workflows.md) before editing. The contract records current shipped behavior; open APP requirements remain in the central register.

## Action constraints

Use existing feature action/state patterns and domain use cases; keep continuous gesture state local where appropriate. Review Gradle edges as well as Koin assembly.

## Verification

Review APP-01/APP-02; use targeted state/use-case tests and inspect dependency edges separately from DI creation tests.
