---
name: data-layer
description: Use when changing persistence, Room entities, typed JSON DataStore, repositories, or active-session lifetime.
---

# data-layer

Modules: :core:data, :core:domain, :core:model
Implementation package: com.eli.ballisticspec.data. API package names may differ; module ownership defines boundaries.

Read the [OKF contract](../../../docs/architecture/data-layer.md) and [agent workflow](../../../docs/agent-workflows.md) before editing. The contract records current shipped behavior; open APP requirements remain in the central register.

## Action constraints

Keep repository interfaces in core/domain and implementations in core/data. Preserve declared stored units and use consistent DB snapshots.

## Verification

Review APP-01 through APP-03; migration or draft changes need compatibility, recovery, and failure-path tests.
