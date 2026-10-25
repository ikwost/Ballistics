---
type: Implementation Report
title: Independent HUD atmosphere unit preferences
description: Records independent atmosphere readouts and canonical draft and control preservation.
tags: [sniper, units, atmosphere, validation]
sources:
  - resource: ../../feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/AtmosphereUnitPresentation.kt
  - resource: ../../feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/AtmosphericSensorSheet.kt
  - resource: ../../feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/DensityAltitudeDialog.kt
status: stable
---

# Independent HUD atmosphere unit preferences

## Implementation checkpoint, 2026-10-20

The existing settings observer now carries independent temperature, pressure and
altitude preferences to the atmosphere sheet and density-altitude dialog. Readouts
use Celsius/Fahrenheit, hPa/inHg/mmHg/psi and metres/feet independently of distance
and wind preferences. Formatting uses Locale.US and existing converters.

The sheet still emits hPa over 600..1100 and Celsius over -20..50. The DA dialog
retains its feet draft over -2000..20000, emits metres on Apply, and retains its
Celsius draft over -40..60. Unit changes preserve drafts and do not change
canonical atmosphere, provenance, solutions or solver-call counts. Existing
nonfinite initial-value recovery remains. Unsupported DA-combination feedback
and existing English labels belong to later implementation batches.

## Bounded host evidence

| Named class | Cases | Result |
| :--- | ---: | :--- |
| SniperAtmospherePreferenceTest | 1 | PASS |
| AtmosphericUnitPreferencePresentationTest | 1 | PASS |
| DensityAltitudeUnitPreferenceTest | 2 | PASS |
| DensityAltitudeDialogTest | 3 | PASS |
| SniperViewModelTest | 33 | PASS |
| SniperAsyncPublicationTest | 20 | PASS |
| WindSpeedPreferencePresentationTest | 6 | PASS |

The seven final named suites total66 cases, zero failures/errors/skips, native
exit0. Loop assertions are not extra JUnit cases: the VM checks128 combinations
and the actual sheet checks16 combinations under a German default locale.
Three RED launches captured four failing assertions before integration. A later
fixture-only Float mismatch was corrected from304.8 to the actual canonical
1000f * 0.3048f result304.80002; the failure remains archived. A final sheet
rerun passed after removal of unused scaffold parameters.

Fresh MEDIUM execution captured exact baselines, ten final source/test hashes,
XML, logs, source-relative patches and an APK copy outside the checkout:
`C:\Users\ikwos\AppData\Local\Temp\atmosphere-units-20261020`.
Debug assembly passed, native exit0. APK SHA256:
`d609dc284ec649e8f19cbc206fe64c1bda72d0ecf3cb99a6686c45e54434448f`.

Independent HIGH source/evidence review passed: ten current source pins, all12
archived XML pins and the frozen/current APK match. Parent independently checked
the same source, XML and APK pins. No device, physical sensor, scientific
accuracy, localization or DI claim follows from these host tests. A later build
requires its own consolidated validation linkage.
