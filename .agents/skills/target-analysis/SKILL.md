---
name: target-analysis
description: Use when changing target-photo workflows, calibration, impact marking, perspective crop, or dispersion statistics.
---

# target-analysis

- **Modules & Package:** `:feature:target:api`, `:feature:target:impl` (`com.eli.ballisticspec.ui.target`; module ownership defines boundaries).
- **Contracts:** Read [OKF contract](../../../docs/features/target-analysis.md) and [agent workflow](../../../docs/agent-workflows.md) before editing (open `APP-*` items live in the central register).
- **Action Constraints:** Preserve image/display coordinate conversions and current mode/dirty state; inspect fresh UI bounds before interacting with impacts or system picker.
- **Verification:** Review `APP-01`/`APP-08`; run targeted state, coordinate, and crop tests for changed behavior; device crop inspection requires fresh evidence.
- **Optional Supplements:** `compose-canvas-gestures`, `camerax`, `compose-performance` (local OKF contracts take precedence).

Verification selection and readiness follow the [canonical change policy](../../../docs/agent-workflows.md#proportionate-change-verification).
