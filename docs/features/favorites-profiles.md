---
type: Feature Contract
title: Favorites and profiles
description: Describes saved firearm profiles, active selection, and input limits.
tags: [profiles, favorites, persistence]
sources:
  - resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/SaveFavoriteProfileUseCase.kt
  - resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/validation/ValidateProfileInputUseCase.kt
  - resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/SelectActiveProfileUseCase.kt
  - resource: ../../feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/AddEditProfileViewModel.kt
status: stable
---

# Favorites and profiles

Favorites saves firearm/ammunition profiles and selects an active configuration.
Saving and selection use existing use cases. Dirty forms require discard
confirmation. Active calibration, a saved profile, and a saved target summary are
different state. See [data lifetime](../architecture/data-layer.md).

`SaveFavoriteProfileUseCase` trims a title, checks existing titles without case,
then writes separately. Room has no normalized unique-title index. The UI limits
title entry to 50 characters while domain validation rejects blank titles only.
Notes are limited to 300 characters; blank bullet-grain input is accepted.
Parsed numeric emissions still require domain validation before persistence.

Saved fields retain their declared units: yards for distance/zero, inches for
geometry, grains for bullet weight, and legacy velocity text interpreted with
`velocityUnitName`. Use conversion accessors rather than assuming SI storage.
[Unit preferences](../architecture/unit-system.md) and
[settings](settings-prefs.md) explain selection synchronization. APP-02, APP-03,
and APP-09 in the [requirements register](../architecture/implementation-status.md)
track failure recovery, SI migration, and database uniqueness.
