---
type: Implementation Report
title: Independent Favorites environment unit input
description: Records represented environment drafts, canonical save protection and bounded host evidence.
tags: [favorites, units, validation]
sources:
  - resource: ../../feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/util/ProfileEnvironmentUnitEditor.kt
  - resource: ../../feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/AddProfileScreen.kt
  - resource: ../../feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/components/BallisticSniperZeroSection.kt
status: stable
---

# Independent Favorites environment unit input

## Implementation checkpoint, 2026-10-20

Zero ambient temperature and powder temperature follow the independent Celsius/
Fahrenheit preference. Station pressure follows hPa/inHg/mmHg/psi and signed
crosswind follows m/s/mph/knots/km/h. Canonical form and profile values remain
Celsius, hPa and m/s. Humidity, offsets, node tables and storage contracts are
outside this batch.

An extracted editor owns represented text, units and callback generations. Unit
changes only reformat presentation; unchanged echoes preserve exact canonical
strings. Converted edits update existing validation before publishing raw display
drafts. Invalid edits cannot save an earlier valid value. Old-unit and pre-reset
callbacks are ignored; raw trailing decimals are retained. The existing direct
canonical actions retain their decimal filters. Temperature remains -50..60 C,
powder -50..70 C, pressure300..1100 hPa and crosswind -45..45 m/s; no clamp or
supported-range expansion is introduced. Existing localized validation errors
retain their explicitly canonical units.

## Evidence

| Named class | Cases | Outcome |
| :--- | ---: | :--- |
| ProfileEnvironmentUnitEditorTest | 7 | PASS |
| ProfileEnvironmentUnitTest | 11 | PASS |
| BallisticSniperZeroUnitFieldTest | 4 | PASS |
| AddEditProfileViewModelTest | 81 | PASS |
| ProfileBulletWeightEditorTest | 8 | PASS |
| ProfileBulletWeightUnitTest | 13 | PASS |
| ProfileFormSnapshotMapperTest | 4 | PASS |
| ProfileDraftStabilityCoherenceTest | 7 | PASS |
| SaveFavoriteProfileUseCaseTest | 18 | PASS |
| PrepareProfileDraftUseCaseTest | 4 | PASS |

All157 unique cases pass, with native exits0. Actual ViewModel tests assert
canonical saved payloads, title-only preservation, invalid-Save prevention and
recovery, reactive preferences, direct-action filtering and reset/reinitialization.
Holder coverage includes canonical-before-raw publication and a reentrant reset.
Compose tests mount the actual section with the real editor under a German
default locale; complete-route, device, IME and cursor behavior remain unverified.

The inert holder scaffold ran7 cases with6 failures before implementation. The
first Compose integration ran4 with1 failure from unwired temperature suffixes;
the corrected component passed4/4. Raw reports remain archived. Repeated runs are
not additional unique cases. No resource file changed.

Fresh MEDIUM execution retained exact baselines, eight frozen source/test files,
owned patches, XML/native exits and an APK copy at
`C:\Users\ikwos\AppData\Local\Temp\profile-environment-units-20261020`.
Parent verified all8 live source pins and67 packet-file pins. Debug assembly
passed; APK SHA256
`c9fd0fface0427bcc57e74692efff860173ef9fcfba00b2c160bedee24862610`.
Independent HIGH source/evidence review passed with no blocking findings.
Durable storage, physical accuracy and
device behavior are separate from these bounded host results.
