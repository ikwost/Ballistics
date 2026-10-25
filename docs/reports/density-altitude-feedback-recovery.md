---
type: Implementation Report
title: Density-altitude feedback and recovery
description: Records typed rejection feedback, open-dialog draft retention and qualified host verification.
tags: [sniper, validation, localization]
sources:
  - resource: ../../feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/DensityAltitudeCoordinator.kt
  - resource: ../../feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/DensityAltitudeDialog.kt
status: stable
---

# Density-altitude feedback and recovery

## Implementation checkpoint, 2026-10-21

Unsupported DA/temperature combinations now report an error while retaining the
dialog and environment. Invalid numeric input and invalid current humidity have
separate typed feedback. The humidity message does not instruct users to operate
a control that the dialog does not provide. Editing a slider clears the rejection;
dismissal, reopening and successful application clear it too.

Open-dialog drafts survive external atmosphere and unit updates. Reopening starts
from the latest atmosphere. Nonfinite initial inputs use the existing fallback
values but remain ineligible for Apply until each affected slider is edited.
Canonical slider bounds, units and finite initial clamping remain unchanged.

The extracted coordinator resolves against a humidity snapshot and commits either
success or rejection with compare-and-set, retrying contention. A rejection changes
feedback only. A committed success closes the dialog, preserves humidity provenance,
marks pressure/temperature as calculated and requests one recalculation. The
existing inverse formula, constants, physical domain and Float endpoint allowance
are preserved; this is not an empirical atmospheric accuracy claim.

## Host evidence and limitations

| Named class | Fresh passing cases |
| :--- | ---: |
| DensityAltitudeCoordinatorTest | 5 |
| SniperDensityAltitudeFeedbackTest | 3 |
| DensityAltitudeFeedbackPresentationTest | 4 |
| DensityAltitudeDialogTest | 3 |
| DensityAltitudeUnitPreferenceTest | 2 |
| SniperViewModelTest | 33 |
| SniperAtmospherePreferenceTest | 1 |
| SniperEnergyPreferenceTest | 1 |

All 52 cases passed with zero failures, errors or skips. Selected Test execution
events, internal XML timestamps and native exits distinguish fresh execution from
cache reuse; only the selected Test tasks had cache/up-to-date reuse disabled.
Compiler and DI validation remained enabled. Debug assembly passed.

Actual SniperHudScreen and the real ViewModel/action wiring exercise rejection,
slider editing, retry and success-only dismissal with default and French-qualified
resources. These are native Robolectric host tests, not OS navigation delivery or
physical-device acceptance. Coordinator tests force stale rejection-to-success and
success-to-rejection retries while preserving concurrent unrelated state.

Original behavioral RED is three ViewModel failures and two dialog-session
failures. Later failures from a humidity fixture clamped by the forward model,
a degree-symbol test encoding error and globally indexed HUD sliders are retained
as fixture failures, not additional product RED. The corrected UI fixture scopes
sliders to the actual dialog and uses an explicit viewport.

The first implementation agent stopped at an account usage limit. A fresh MEDIUM
recovery agent preserved that state and completed the missing integration tests
and gates. Its 14,877-file recovery baseline changed only the presentation test;
comparison to the original 83 pinned files identified four expected existing
production edits and 79 unchanged files, including SniperViewModelTest. The new
coordinator and tests are separately pinned.

Evidence:
`C:\Users\ikwos\AppData\Local\Temp\da-feedback-20261021\recovery-fresh-medium`.
Packet manifest SHA256:
`6ab912cd8d3f0ff19dd388d3c255513e49deb4c7121cb6ff4c37c8f24df73107`.
Debug APK SHA256:
`9ddb3823b1f882b808cb716ac2101dc1aa8e3c2890757d61336122614c3b4c83`.
Independent HIGH source/evidence review passed: 210 packet hashes/lengths, eight
owned pins, 79 protected original rows, 826 recovery source/config/resource pins,
all eight XML/event/exit records and both APK copies were independently checked.
Only the declared presentation test changed within the checked recovery baseline.
The inverse expression sequence and resource evidence were also verified.

## Resource handoff

Seven DA keys were added to all 75 discovered resource files. Structural parity
passed with 776 keys, Android resource compilation passed, and
AllLanguagesStringParityTest passed four cases. Exact before/after resource pins,
translation ledger and archived XML are under
`C:\Users\ikwos\AppData\Local\Temp\da-localization-20261021`.
Translations remain PROVISIONAL_AI; native-language approval is NOT_RUN.
Device lifecycle, visual RTL and human/hardware evidence remain for their separate
validation assignments. Final source-scan consolidation is deferred.
