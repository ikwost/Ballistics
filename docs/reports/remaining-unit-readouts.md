---
type: Implementation Report
title: MV temperature and saved profile mass readouts
description: Records independent display units with unchanged canonical data and qualified host evidence.
tags: [favorites, shot-timer, units, validation]
sources:
  - resource: ../../feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/components/BallisticAmmunitionBallisticsSection.kt
  - resource: ../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/components/ProfileSelectionDialog.kt
  - resource: ../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/ShotTimerViewModel.kt
status: stable
---

# MV temperature and saved profile mass readouts

## Implementation checkpoint, 2026-10-21

Read-only MV-temperature rows now follow the independent temperature preference
and the form's actual velocity tag. Formatting retains one-decimal temperature,
whole velocity and Locale.US. Celsius/FPS node storage, initial15 C then+10 C
Add sequence, manual-MV conversion, ordering, removal and dormant solver policy
remain. Manual muzzle velocity remains editable; no node editor was introduced.

Shot Timer's existing settings observation supplies the independent weight unit
through Ready state and dialogs. Dynamic saved-profile masses convert to grams
with two-decimal display; grains retain stored text. Blank, nonfinite, malformed
or out-of-range legacy text remains visible in grains. Names, nominal preset
identities and exact selection payloads remain unchanged.

Two format-only resource patterns reuse translated labels and unit symbols.
All75 discovered locale files contain769 keys with matching argument signatures
and aliases. Structural parity does not establish native-language approval.

## Selected evidence

| Named class | Cases | Result |
| :--- | ---: | :--- |
| MvTemperatureReadoutUnitsTest | 4 | PASS |
| ShotTimerProfileMassUnitsTest | 4 | PASS |
| ShotTimerViewModelTest | 15 | PASS |
| BallisticAmmunitionTemperaturePresentationTest | 4 | PASS |
| MvTemperatureNodeButtonTest | 2 | PASS |
| AddEditProfileViewModelTest | 81 | PASS |
| SaveFavoriteProfileUseCaseTest | 18 | Retained/cached PASS |
| MvTemperatureDormancyBoundaryTest | 1 | PASS |
| ShotTimerProfileFailurePolicyTest | 3 | PASS |
| BallisticAmmunitionWeightFieldTest | 4 | PASS |
| AllLanguagesStringParityTest | 4 | PASS |
| PrepareProfileDraftUseCaseTest | 4 | PASS |

The selected result totals144 PASS:126 cases executed on2026-10-21, plus18
retained/cached unchanged-source Save cases with XML timestamp
2026-10-19T22:27:52.510Z. A native-zero later invocation does not make those18
fresh. Prepare initially returned cached output; an invocation-only init script
forced only its selected Test task to execute, yielding a fresh4 PASS counted
once. No cache deletion, DI bypass or build-source change occurred.

Actual component tests cover mixed units, reactive replacements without writes,
canonical Add/remove/manual editing, German locale and exact profile selection.
The new actual VM test changes only the represented weight unit, preserving the
rest of Ready/config state with no recording or selection actions. Full-route,
device visual and native-human linguistic verification remain NOT_RUN.

RED evidence: MV4 cases with3 display failures and1 control PASS; profile mass3
with2 failures and1 legacy control PASS after inert defaulted parameter scaffolding.
A missing fixture constructor argument caused a separate retained compile failure.

MEDIUM execution reused an existing agent after fresh creation was blocked by
the session thread limit. Evidence:
`C:\Users\ikwos\AppData\Local\Temp\unit-readouts-20261021`.
Parent verified83 live source/resource pins,224 original packet pins and APK.
Original reports remain unchanged; parent-freshness-correction.md and its review
manifest qualify the original all-fresh statement. Debug assembly passed; APK
SHA256 `4ebd60bd5ef3715b29336695b972157aae68a29e3be43b0b408491e5be1d6c7c`.
Fresh HIGH source/evidence review passed with the parent freshness correction
accepted. Its independent checks found no source/resource/packet hash mismatches
or blocking implementation findings.
