---
name: target-analysis
description: Use when changing target-photo workflows, calibration, impact marking, perspective crop, or dispersion statistics.
---

# target-analysis

- **Modules & Package:** `:feature:target:api`, `:feature:target:impl` (`com.eli.ballisticspec.ui.target`; module ownership defines boundaries).
- **Contracts:** Read [OKF contract](../../../docs/features/target-analysis.md) and [agent workflow](../../../docs/agent-workflows.md) before editing (open `APP-*` items live in the central register).
- **Entry Points:** Domain `core/domain/src/commonMain/kotlin/com/eli/ballisticspec/domain/target/` (`TargetSessionState.kt`, `GroupStringingDiagnostic.kt`); UI `feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/` (`TargetAnalysisScreen.kt`, `TargetAnalysisViewModel.kt`, `TargetDomainStateHolder.kt`); previews `feature/target/impl/src/debug/java/com/eli/ballisticspec/ui/target/preview/`; models `core/model/src/commonMain/kotlin/com/eli/ballisticspec/core/model/` (`TargetDotStyles.kt`) and `core/ballistics-math/src/commonMain/kotlin/com/eli/ballisticspec/core/model/PointF.kt`; tests `core/domain/src/commonTest/`, `feature/target/impl/src/test/`, `app/androidApp/src/test/.../ui/target/`, `app/androidApp/src/androidTest/.../ui/target/`.
- **Action Constraints:** Preserve image/display coordinate conversions and current mode/dirty state; inspect fresh UI bounds before interacting with impacts or system picker.
- **Photo geometry & ports:** Shared transforms and crop corner validation live under `core/domain/src/commonMain/kotlin/com/eli/ballisticspec/domain/geometry/`; shared scanner/image ports (`DocumentScannerEngine`, `ImageFileRepository`, `ImageAcquisitionRepository`) live in `:core:hardware-ports`. Android owns the Compose adapters and bitmap warp.
- **Verification:** Review `APP-01`/`APP-08`; run targeted state, coordinate, and crop tests for changed behavior; device crop inspection requires fresh evidence. For Compose UI changes, visually inspect boundary-stress previews (3+ digit / extreme numeric values, narrow compact widths, large font scale).
- **Optional Supplements:** `compose-canvas-gestures`, `camerax`, `jetpack-compose-performance` (local OKF contracts take precedence).

Verification selection and readiness follow the [canonical change policy](../../../docs/agent-workflows.md#proportionate-change-verification).
