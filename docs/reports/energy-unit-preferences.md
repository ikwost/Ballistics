---
type: Implementation Report
title: Independent energy unit presentation
description: Records table, HUD and PNG energy preference consumption with canonical solver and CSV protection.
tags: [ballistics, sniper, units, validation]
sources:
  - resource: ../../core/ui/src/main/java/com/eli/ballisticspec/core/ui/mapper/ModelMappers.kt
  - resource: ../../feature/ballistics/impl/src/main/java/com/eli/ballisticspec/ui/ballistics/BallisticTableViewModel.kt
  - resource: ../../feature/ballistics/impl/src/main/java/com/eli/ballisticspec/ui/ballistics/BallisticTableExporter.kt
  - resource: ../../feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/SniperElevationWindCard.kt
status: stable
---

# Independent energy unit presentation

## Implementation checkpoint, 2026-10-21

Table/grid, PNG export and both Sniper HUD layouts now follow the independent
joule/foot-pound preference. Energy remains presentation state outside physical
trajectory parameters. An energy-only update preserves parameters and results
without another calculation. The table's local unit override remains independent
of the global energy setting. Sniper uses its existing settings collector.

Canonical energy and the CSV ENERGY_J schema retain their contracts. The exact
CSV byte fixture passes before and after integration; the CSV implementation tail
also matches its baseline bytes. No PDF implementation exists in this exporter.

Historical quantization remains: table/PNG round to the nearest whole unit, while
HUD truncates. For example, 1000.75 J displays 1001 in the table and 1000 in the HUD.
Readouts consistently reuse EnergyUnit.symbol: foot-pounds now display ft·lb,
replacing the earlier ft-lbs/ft-lb spellings. No resource key changed.

## Selected host evidence

| Named class | Cases | Result |
| :--- | ---: | :--- |
| BallisticEnergyExportTest | 4 | PASS |
| BallisticEnergyPreferenceTest | 1 | PASS |
| BallisticEnergyPresentationTest | 3 | PASS |
| BallisticTableExporterTest | 7 | PASS |
| BallisticTableScreenTest | 9 | PASS |
| BallisticTableViewModelTest | 34 | PASS |
| DensityAltitudeUnitPreferenceTest | 2 | PASS |
| SniperAtmospherePreferenceTest | 1 | PASS |
| SniperEnergyHudIntegrationTest | 4 | PASS |
| SniperEnergyPreferenceTest | 1 | PASS |
| SniperEnergyPresentationTest | 4 | PASS |
| SniperWindSpeedPreferenceTest | 2 | PASS |
| WindSpeedPreferencePresentationTest | 6 | PASS |

The thirteen final named suites total 78 cases with zero failures/errors/skips.
Each has a selected Test execution event, internal XML execution timestamp and
native exit 0. An invocation-only ignored-workspace init script disables cache/
up-to-date reuse for the selected Test task; compiler and DI settings remain.

Actual grid/screen and portrait/landscape HUD tests cover independent mixed units.
Both actual VMs verify unchanged physical state and calculation counts on energy
updates. PNG checks capture actual exporter Canvas drawText calls under Robolectric;
they establish drawn header/cell text, not device pixels or share-sheet behavior.

Behavioral RED totals 12 cases with 11 failures and 1 passing CSV control after
explicitly frozen inert API scaffolding. Setup/import/module/selector failures
remain separate. The final table fixture explicitly establishes coarse METRIC
settings and a settled local IMPERIAL override; that refinement and added screen/
HUD integration are GREEN-only coverage, not claimed as original RED tests.

Fresh MEDIUM execution retained exact baselines, 16 owned source/test pins,
baseline-relative patches, XML/exits, an APK copy and 215 packet-file pins at
`C:\Users\ikwos\AppData\Local\Temp\energy-units-20261021`.
Parent verified source/packet/APK pins. Assembly passed, native exit 0. APK SHA256
`833f43b6f709a88a911b58000597bb2ed783d78eeca2d5746425fc3e84219a59`.
HIGH source/evidence review passed, including bounded conversion/quantization
compatibility under the math-auditor role. Its independent checks matched all
215 packet pins, 16 current source pins, ten baselines and both APK copies. All
thirteen XML execution timestamps follow their forced Test execution events.
Device, sharing, physical accuracy and final source-scan
consolidation remain outside this checkpoint.
