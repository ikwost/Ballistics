---
name: target-analysis
description: Use when changing target-photo workflows, calibration, impact marking, perspective crop, or dispersion statistics.
---

# target-analysis

Modules: :feature:target:api, :feature:target:impl
Implementation package: com.eli.ballisticspec.ui.target. API package names may differ; module ownership defines boundaries.

Read the [OKF contract](../../../docs/features/target-analysis.md) and [agent workflow](../../../docs/agent-workflows.md) before editing. The contract records current shipped behavior; open APP requirements remain in the central register.

## Action constraints

Preserve image/display coordinate conversions and current mode/dirty state. Inspect fresh UI bounds before interacting with impacts or system picker.

## Verification

Review APP-01/APP-08, then run targeted target state, coordinate, and crop tests for changed behavior; device crop inspection needs fresh evidence.

Optional supplements when installed (local OKF contracts take precedence): compose-canvas-gestures, camerax, compose-performance.
