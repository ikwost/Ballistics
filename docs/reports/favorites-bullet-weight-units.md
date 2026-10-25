---
type: Implementation Report
title: Favorites bullet weight preference integration
description: Records grams editing over canonical grain storage and the remaining added-unit consumer backlog.
tags: [favorites, units, editing, validation]
sources:
  - resource: ../../feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/util/ProfileBulletWeightEditor.kt
  - resource: ../../feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/AddEditProfileViewModel.kt
  - resource: ../../feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/AddProfileScreen.kt
  - resource: ../../feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/components/BallisticAmmunitionBallisticsSection.kt
status: stable
---

# Favorites bullet weight preference integration

## Implemented scope, 2026-10-20

The Favorites ammunition editor now observes the independent grains/grams
preference. Stored bulletGrain, form drafts, ProfileInput, saved profiles and
solver inputs remain grains. No domain model, database, serializer, Settings
write policy or solver was changed.

A feature-owned editor holds the represented text, unit and reset generation.
The ViewModel delegates presentation to it while retaining its existing grain
validation, dirty-state, stability and Save paths. Existing canonical GrainChanged
callers retain their one-decimal input filter; converted grams bypass that filter.
Callbacks carry their represented unit and generation, and stale callbacks are
ignored. Init, reset and preset selection invalidate raw callbacks even when
canonical mass is unchanged.

The conversion uses 1 grain = 0.06479891 grams. Examples: 62 grains displays
4.01753242 g; 175 grains displays 11.33980925 g; editing 10 g commits approximately
154.3235835294143 grains. Display-only formatting rounds to at most ten decimal
places and strips trailing zeros. Live raw edits are retained, including a
trailing decimal; converted canonical text uses DECIMAL64 division after finite
Double parsing. This is finite presentation arithmetic, not arbitrary-precision
mass storage or a physical calibration guarantee.

Setting-only changes reformat display without invoking a mass edit. An unchanged
display echo is a no-op: showing 62 grains in grams and saving a title change
preserves the exact original storage text "62". Blank weight remains accepted.
Incomplete or invalid input replaces the canonical input before raw text is
published, so Save cannot use an earlier valid mass. Reentrant reset/unit changes
own their new state and cannot be overwritten by the pending edit.

The existing generic Bullet Weight label is reused with g/gr suffixes. The
localized canonical 1-to-1000-grain error remains truthful; grams mode adds the
equivalent numeric range 0.06479891-64.79891 g. Existing explanatory grain copy
defines a physical unit and remains unchanged. No locale resource was modified.
Named ammunition presets retain their nominal load descriptions.

## Verification

| Final named suite | Tests | Result |
| :--- | ---: | :--- |
| ProfileBulletWeightEditorTest | 8 | PASS |
| ProfileBulletWeightUnitTest | 13 | PASS |
| BallisticAmmunitionWeightFieldTest | 4 | PASS |
| AddEditProfileViewModelTest | 81 | PASS |
| ProfileFormSnapshotMapperTest | 4 | PASS |
| ProfileDraftStabilityCoherenceTest | 7 | PASS |
| SaveFavoriteProfileUseCaseTest | 18 | PASS |
| PrepareProfileDraftUseCaseTest | 4 | PASS |

All 139 final cases pass with zero failures/errors/skips; all native exits are 0.
Focused evidence is 25 cases; unchanged protection contributes 114. Public
ViewModel tests cover initialization, save payload, unchanged storage text,
blank/incomplete/range recovery, trailing decimals, presets/reset, metric-toggle
independence and restored canonical drafts. Helper tests cover reactive units,
rapid edits without scheduler drains, stale callbacks, same-value reset,
canonical-before-raw publication and reentrant reset.

The Compose fixture mounts the actual ammunition section and real editor with a
fake canonical source. It verifies inline unit/value, edits, errors and external
updates. It does not mount the complete AddProfileScreen/ViewModel route; that
wiring is source-reviewed. Device IME/cursor/accessibility/lifecycle and native
linguistic approval remain NOT_RUN.

Behavioral RED reports are preserved: public ViewModel 13 tests/10 failures,
helper 6/6, and corrected Compose 4/1. The first Compose 4/2 report used incorrect
separate-unit-node selectors and is fixture evidence. Corrected inline transformed
text selectors establish the genuine grams-suffix failure with three controls. A later 8/2 helper report
records publication ordering and reset display-format expectations before the
final correction. Earlier GREEN reports are retained, not counted twice.

Debug assembly PASS, native exit 0. APK: app/build/outputs/apk/debug/app-debug.apk,
33,420,799 bytes, SHA256
`537daa6d1cf2810ab95a5a389b6f664f5f061dbeb6100439f06464b93b4b3c64`.
External evidence:
`C:\Users\ikwos\AppData\Local\Temp\favorites-weight-20261020`.
It contains exact baselines, eight frozen source/test files, XML hashes/counts,
native exits and the build checkpoint. HIGH planning and source review were
performed by a fresh agent. Fresh MEDIUM delegation hit the thread limit, so the
parent executed locally without claiming a MEDIUM runtime setting. Final evidence
review is recorded separately. No device mutation, ARTEMIS, reset or commit occurred.

## Remaining unit consumers and handoff

This batch closes the Favorites weight-input gap only. The source trace identifies
these separately scoped consumers; it is not fresh runtime validation of them:

| Preference | Remaining integration |
| :--- | :--- |
| Bullet weight | Other explicit grain displays and exports require their own policy; preset load names stay nominal. |
| Temperature | Favorites zero/node fields use Celsius; Sniper DA follows distance-derived metric state. |
| Pressure | Favorites uses hPa; the atmosphere sheet shows hPa/inHg together; mmHg/psi preferences are not consumed. |
| Altitude | DA display follows distance-derived metric state. |
| Wind speed | mph/m/s follow distance-derived metric state; knots/km/h are not consumed. |
| Energy | Table/PNG follow table units; Sniper cards use ft-lb. |
| Bullet dimensions | Favorites twist and length use inches. |

No new distance/velocity defect was established in the traced repaired paths.
Live temperature-node/powder context, duplicate physical-versus-signed zero-offset
precedence, SI storage, TextFieldState migration and scientific calibration remain
separate work. CSV source-unit contracts are unchanged. APP-04 remains open for
the broader consumer matrix.

Antigravity should verify this exact build's Settings grains/grams selection,
Favorites typing/clear/trailing decimal, preset/reset, unit switch and unchanged
save/reopen behavior. Keep evidence outside the checkout and application sources
read-only. Explicitly distinguish visible values from durable database evidence.
