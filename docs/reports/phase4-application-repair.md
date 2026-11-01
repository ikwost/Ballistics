---
type: Implementation Report
title: Phase 4 application and presentation repair
description: Records explicit weather permission, localized turret copy and bounded UI repair verification.
tags: [implementation, localization, preview, design]
sources:
  - resource: ../../app/src/main/AndroidManifest.xml
  - resource: ../../core/common/src/main/res/values/strings.xml
  - resource: ../../core/ui/src/main/java/com/eli/ballisticspec/core/ui/components/picker/ParameterExplanation.kt
  - resource: ../../feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/AddProfileModals.kt
  - resource: ../../feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/MultiTargetRangeCardView.kt
  - resource: ../../feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/AtmosphericSensorSheet.kt
  - resource: ../../feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/TargetGroupStatsCard.kt
  - resource: ../../core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/components/BallisticSpecSegmentedControl.kt
status: stable
---

# Phase 4 application and presentation repair

## Authorization and ownership - 2026-11-01

The user authorized Phase 4 after the completed
[documentation/tooling repair](documentation-tooling-reconciliation.md).
HEAD remains `deabeeaf`; its 20-file documentation/tooling worktree was preserved.
The parent owned application integration and verification. A localization
specialist was the sole writer during resource updates; a UI specialist reviewed
source and selected images read-only. No commit, data reset, install or ARTEMIS
run forms part of this task.

## Application changes

The app now explicitly declares the normal `INTERNET` permission for online
weather. No network request, coordinate policy or permission prompt changed.

Two new turret format resources supply translated labels instead of English
prose arguments. The five presets retain their existing numerical values and
technical unit symbols. Three keys, including `action_discard`, were added to
all 75 discovered resource files, bringing structural parity to 1,196 keys.
Eleven RTL resource files isolate complete technical fields with LRI/PDI; the
first rendered masks exposed reordered units/numbers and were repaired before
acceptance. Existing resource keys remain present, and aliases remain equal.
The plan's old ammo-prose examples do not describe the current source; canonical
cartridge labels and its existing numeric mask remain unchanged. Translations
are PROVISIONAL_AI; native-human linguistic approval is NOT_RUN.

The five presentation follow-ups were handled at their actual implementation
seams:

- `AddProfileModals` uses the localized Discard action while preserving the
  existing discard actions and raw back callback.
- `MultiTargetRangeCardView` stacks each DOPE label above its value; compact
  elevation and wind values remain readable without overlap.
- `AtmosphericSensorSheet` lets status and lock action flow onto separate rows
  when necessary, preserving the complete English/German lock label.
- `TargetGroupStatsCard` uses a flowing header with a flexible group name;
  shots stay horizontal and turret controls wrap instead of squeezing them.
- Segmented labels use a single line with ellipsis. The indicator's existing
  start-relative offset is retained: explicit Arabic probes independently
  confirm index 0 on the right and index 2 on the left. A manual second mirror
  was unnecessary.

Flowing headers follow the existing Compose
[FlowRow API](https://developer.android.com/reference/kotlin/androidx/compose/foundation/layout/package-summary).
Domain formulas, stored units, navigation, ViewModel scopes and action contracts
remain unchanged.

## Preview evidence

The installed Android CLI discovered actual facade FQNs before rendering.
Receipts, discovery JSON, component trees, PNGs, stdout/stderr and copied build
logs live under `build/phase4-evidence/`. The
[evidence manifest](phase4-application-repair.evidence.json) records exact target,
FQN, annotation configuration, local image path, digest and bounded inspection
for each accepted case. Evidence files in `build/` are local verification
artifacts and are not a portable screenshot baseline.

| Target | Inspected cases and configurations | Bounded result |
| --- | --- | --- |
| `.?:core:designsystem@debug` | German 360 dp/font 1.3; English 320 dp/font 2; existing Arabic dark selection and explicit first/last selections at 360 dp | PASS: single-line labels and matching RTL indicator |
| `.?:feature:sniper:impl@debug` | English range card 360 dp; range card 320 dp/font 2; sensor loading/error 360 dp; German sensor 360 dp/font 1.3 | PASS: separated DOPE labels/values and complete lock/status strip |
| `.?:feature:target:impl@debug` | Five shots, multiple groups, compact 320 dp/font 2, German and Arabic | PASS: horizontal count and wrapping header controls |
| `.?:feature:favorites:impl@debug` | Discard dialog in English, German/font 1.3 and Arabic dark/RTL, 360 dp | PASS: correct readable confirm action |
| `.?:core:ui@debug` | MOA German/font 1.3, MOA Hebrew/RTL, MIL Arabic dark/RTL and Persian/RTL, 360 dp | PASS: localized active specs and preserved numeric/unit ordering |

These are 22 accepted cases across 22 final PNGs. Earlier superseded renders
remain in their run directories. One discovery build failed because wrappers
initially called file-private debug helpers; those helpers were made internal
within debug sources and the next discovery passed. An initial test compilation
failure from the new bidi test's import is retained separately.

Full-screen visual acceptance is not claimed. Existing Canvas label collisions,
large-font HUD/header clipping and lower German sensor-sheet numeric wrapping
remain outside these specific repairs. Static previews do not establish OS
permission/network delivery, device haptics, gestures, IME behavior or lifecycle
correctness. Physical/runtime checks are NOT_RUN.

## Verification

Eight successful filtered executions report 138 tests with no failures/errors,
with fresh JUnit XML preserved in the evidence manifest:

| Selected class or method | Native result / tests |
| --- | --- |
| `AllLanguagesStringParityTest` | PASS (0), 4 |
| `AppModuleRuntimeGraphTest` | PASS (0), 2; ordinary build, no invocation-only DI bypass supplied |
| `ParameterExplanationTest` | PASS (0), 6 |
| `TurretExplanationLocalizationTest` | PASS (0), 1 covering all five presets in four RTL locales and compiled isolates |
| `AddProfileContentTest` | PASS (0), 5 including the Discard action/callback contract |
| `AtmosphericUnitPreferencePresentationTest` | PASS (0), 1 |
| `ParameterExplanationDistanceWithdrawalTest` | PASS (0), 118 |
| `SniperRangeCardPresentationTest.portraitClickPaintUsesRangeId` | PASS (0), 1 |

The separate full `SniperRangeCardPresentationTest` execution is **FAIL (1)**:
its partial report contains 19 cases, five `AppNotIdleException` failures and
one skipped case. Each reported failure concerns an existing dialog's idle wait;
a captured thread stack identifies `cancelDismissesWithoutCallback` inside
Robolectric's `waitForIdle`/view-layout loop. Only the identified test worker was
stopped, allowing remaining independent checks to proceed. Its partial XML,
failure log and thread dump remain under `build/phase4-evidence/tests-2/`.
The focused paint PASS does not make the full suite green. No baseline comparison
or repair of these dialog-idling failures was performed. The default dialog
fixture uses an empty target list, so the edited DOPE pills are not composed in
those cases. Reference tracing also places the changed shared segmented control
outside the standalone matrix/dialog path. These findings narrow the affected
path; they do not establish a passing baseline.

The read-only test specialist's audit stopped at a provider usage limit after
the empty-target finding. The parent completed the remaining reference check
locally without retrying that unavailable delegation.

`verify_strings.ps1` PASS (0): 75 files / 1,196 keys, alias and argument-signature
parity. `verify_module_boundaries.ps1 -SourceOnly` PASS (0): seven features / 196
files; resolved variant graphs remain NOT_RUN by design.

| Publication/check gate | Actual result |
| --- | --- |
| `verify_docs.ps1` | PASS (0), 3,046 documents / 2,545 references; 146 OKF concepts and zero failures |
| `verify_okf.ps1 -Python ./.venv-docs/Scripts/python.exe` | PASS (0), 146 concepts / zero failures |
| `test_agent_tools.ps1` | PASS (0), 592 primary assertions plus independent suites, including 29 preview-helper checks |
| `test_math_source_scan.py` | PASS (0), 47 tests |
| Current-worktree scan publication and `--check-current` | PASS (0), 498 sources / 110 inventory IDs; 159 MAPPED, 268 REVIEW, 71 EXCLUDED |
| Debug merged manifest | PASS, one `INTERNET` declaration; source manifest explicitly owns it |
| Evidence/source pin validation on resume (2026-11-02) | PASS (0), all 170 pins still match the verified artifacts and source files |
| `git diff --check` | PASS (0), with the pre-existing helper line-ending normalization warning |

Source-scan currency is not scientific certification. No release build, physical
device/network exercise or native-human translation approval was run. Earlier
source-impact warnings and historical evidence limits remain as recorded in the
documentation checkpoint.

Serena overviews and some reference queries worked. Affected body/signature
checks are NOT_RUN due to Kotlin quick-info HTTP 500 or unrecoverable CCR
markers (Android Studio 2026.2.2, Serena 2023.3.5). Bounded native slices followed
exact symbol discovery; no hook/plugin configuration was changed.

## Completion block

```text
### [AGENT_HANDSHAKE_RESPONSE]
Agent: parent implementation/doc-maintainer with localization and read-only UI/test reviews
Status: COMPLETED (listed Phase 4 repairs; verification limitation retained)
Attempts: 4 native-test lanes; initial compile failure corrected; full range-card suite interrupted after idle failures
Files Touched: app manifest; 75 centralized resource files; targeted UI components; focused tests/debug previews; feature/design contracts and repair evidence; current source-scan pair
Verification: 22 bounded preview cases and 138 selected tests PASS; documentation/OKF/helper/math-scan/string/boundary gates PASS (0); full SniperRangeCardPresentationTest FAIL (1); physical/runtime/linguistic checks and affected symbolic bodies NOT_RUN
Summary: Phase 4 implementation complete. Full dialog-idling suite and broader baseline layout findings remain separate unresolved limits. No commit or ARTEMIS run.
```
