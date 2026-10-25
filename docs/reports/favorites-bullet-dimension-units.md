---
type: Implementation Report
title: Independent Favorites bullet dimension input
description: Records inch and millimetre presentation with canonical validation and stability protection.
tags: [favorites, units, validation]
sources:
  - resource: ../../feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/util/ProfileBulletDimensionEditor.kt
  - resource: ../../feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/components/BallisticSniperZeroSection.kt
status: stable
---

# Independent Favorites bullet dimension input

## Implementation checkpoint, 2026-10-20

Barrel twist and bullet length now follow bulletDimensionUnit independently of
other preferences. Twist displays 1:in or 1:mm; length displays in or mm.
Canonical form strings, drafts, save payloads and stability operands remain
inches. Other geometry, offsets and existing weight/environment editors retain
their contracts.

The extracted editor retains represented drafts and unit/generation ownership.
Preference-only changes and unchanged display echoes preserve canonical strings,
dirty state and draft content. Invalid converted input reaches canonical
validation before raw publication, preventing Save from using an earlier valid
value. Resets, initialization and presets invalidate stale callbacks.

Exact decimal25.4 conversion and represented range checks admit the exact
endpoints while rejecting just-outside values before Float rounding. Twist
remains5..35 in (127..889 mm); length remains0.20..3 in (5.08..76.2 mm). Existing
direct canonical actions retain their two/three-decimal filters. Converted edits
retain additional canonical precision. Existing localized inch errors remain.

Dirty comparison remains textual: a converted numeric revert restores stability,
but clearing dirty state requires the original canonical spelling. This batch
does not replace the form's dirty-comparison policy with numeric equivalence.

## Bounded host evidence

| Named class | Cases | Outcome |
| :--- | ---: | :--- |
| ProfileBulletDimensionUnitTest | 13 | PASS |
| ProfileBulletDimensionEditorTest | 9 | PASS |
| BallisticSniperDimensionFieldTest | 4 | PASS |
| AddEditProfileViewModelTest | 81 | PASS |
| ProfileDraftStabilityCoherenceTest | 7 | PASS |
| ProfileFormSnapshotMapperTest | 4 | PASS |
| ProfileBulletWeightEditorTest | 8 | PASS |
| ProfileBulletWeightUnitTest | 13 | PASS |
| ProfileEnvironmentUnitEditorTest | 7 | PASS |
| ProfileEnvironmentUnitTest | 11 | PASS |
| SaveFavoriteProfileUseCaseTest | 18 | PASS |
| PrepareProfileDraftUseCaseTest | 4 | PASS |

The twelve final suites total179 unique PASS, zero failures/errors/skips, native
exit0. Actual VM tests inspect repository save payloads, canonical stability,
strict endpoint/outside validation, invalid-Save recovery and callback ownership.
Compose mounts the actual section and real editor under a German default locale;
full-route/device/IME/cursor/lifecycle behavior remains unverified.

RED required inert API/action/delegation scaffolding: VM12/11 failures and
holder8/8 failures. The initial component run included an ambiguous duplicate
offset selector. A corrected component RED explicitly requested millimetres while
the field still displayed inches; both raw runs remain separate. Final tests
include extra edge cases and are not claimed as frozen original RED sources.

MEDIUM execution reused an existing agent after fresh-agent creation was blocked
by the session thread limit. Evidence is outside the checkout at
`C:\Users\ikwos\AppData\Local\Temp\profile-dimension-units-20261020`:
eight final source/test pins, exact baselines, owned patches, archived XML/native
exits and98 packet-file pins. Parent verified source/packet/APK pins. Debug
assembly passed; APK SHA256
`75eaf25653f7ed104bbca842894927175bda35ef54156f64659754b040620da6`.
Fresh HIGH source/evidence review passed on 2026-10-21: all98 packet pins, eight
current source pins, four exact baselines, twelve final XML reports and the
archived/current APK matched. The retained textual dirty policy is a disclosed,
nonblocking limitation. No physical precision, DI or device claim
follows from these host results. Resources and storage schemas were unchanged.
