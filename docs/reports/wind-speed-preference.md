---
type: Implementation Report
title: Independent Sniper HUD wind speed preference
description: Records the four-unit HUD readouts, preserved canonical callbacks and bounded regression evidence.
tags: [sniper, units, wind, validation]
sources:
  - resource: ../../feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/SniperUiState.kt
  - resource: ../../feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/SniperViewModel.kt
  - resource: ../../feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/WindRoseDial.kt
status: stable
---

# Independent Sniper HUD wind speed preference

## Implemented behavior, 2026-10-20

Both Sniper HUD layouts now use the independent windSpeedUnit preference for the
wind dial's average/gust header and slider footer: mph, m/s, knots or km/h.
Distance units no longer choose wind display units. The existing settings
observer publishes the enum without invoking another solver calculation.

WindBracket, target/card data, slider progress and callbacks remain canonical
m/s. The slider retains 0..20 m/s and its existing gust multiplier of 1.5; the
separate mirage action retains 1.4. Both labels use the actual stored gust, even
when it is lower than average. A missing speed callback still hides the footer.
Wind direction, physical RTL geometry, reference mode and lock behavior are
unchanged. BLE/weather activation and other explicit m/s consumers are separate.

Conversions reuse the existing unit utilities; formatting uses Locale.US. The
4.5/6.3 m/s fixture displays 10.1/14.1 mph, 4.5/6.3 m/s, 8.7/12.2 kn or
16.2/22.7 km/h. Existing English labels remain for the later resource-extraction
phase; no resource or localization file was changed by this batch.

## Evidence

| Named class | Tests | Outcome |
| :--- | ---: | :--- |
| SniperWindSpeedPreferenceTest | 2 | PASS |
| WindSpeedPreferencePresentationTest | 6 | PASS |
| WindStoredGustPresentationTest | 19 | PASS |
| WindRoseDialTest | 31 | PASS |
| WindClockBoundaryTest | 10 | PASS |
| SniperViewModelTest | 33 | PASS |
| SniperAsyncPublicationTest | 20 | PASS |

All 121 cases have zero failures/errors/skips and native exit 0. The new VM class
ran RED 2/1; the new Compose class ran RED 6/5 before display integration. Enum/
state signature plumbing was additive RED scaffolding, not untouched-source
evidence. Legacy fixtures explicitly select mph/m/s and retain their assertions.
Compose cases loop through four units and mixed distance preferences in actual
portrait WIND/ENV and landscape branches, with German default locale, live
preference replacement, canonical slider actions and stored-gust controls. Loop
assertions are not counted as additional JUnit cases. No device run occurred.

Debug assembly PASS, exit 0. APK: app/build/outputs/apk/debug/app-debug.apk,
33,420,799 bytes, SHA256
`5d2b760c3cd373601afb26db12071e42156f5ac4b196e6d707defb190a198951`.
Evidence: `C:\Users\ikwos\AppData\Local\Temp\wind-units-20261020`, including
exact baselines, source-relative patches, nine frozen source/test files, archived
XML/logs, manifests and an APK copy. HIGH planning and fresh MEDIUM execution
were used; final HIGH source/evidence review is recorded separately. Parent
independently verified current source, XML and build pins.

This is a presentation/preference repair, not physical wind measurement or solver
calibration. Antigravity device checks are deferred to the consolidated handoff
after the [remaining implementation queue](remaining-implementation-execution.md).
