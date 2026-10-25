---
type: Feature Contract
title: Match Management
description: Describes sector and stage records, target entries, exchange and the incomplete HUD handoff.
tags: [sniper, matches, persistence]
sources:
  - resource: ../../feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/match/MatchManagementScreen.kt
  - resource: ../../feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/match/MatchManagementViewModel.kt
  - resource: ../../core/data/src/main/java/com/eli/ballisticspec/data/entity/SectorEntities.kt
  - resource: ../../core/data/src/main/java/com/eli/ballisticspec/data/dao/SectorDao.kt
  - resource: ../../core/data/src/main/java/com/eli/ballisticspec/data/repository/OfflineFirstSectorRepository.kt
  - resource: ../../core/data/src/main/java/com/eli/ballisticspec/data/database/TargetDatabase.kt
  - resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/match/MatchExchangeManager.kt
  - resource: ../../app/src/main/java/com/eli/ballisticspec/ui/navigation/AppScreenNavigation.kt
status: stable
---

# Match Management

Within the Sniper implementation module, Match Management supports sector and
stage creation, listing and deletion. Creating a stage also creates a default
DOPE card. Target entries can be created and deleted within cards. These observed
operations do not imply generic editing or a complete match adjudicator.

Room persists sectors, stages, target cards and target entries. Schema 12 is
the first preserved baseline and the current database is version 13 (which adds
normalized profile-name uniqueness while allowing destructive fallback only for
pre-release versions 1–11; see [data lifetime](../architecture/data-layer.md)).
Repository/DAO relations and delete behavior govern storage, separately from
transient [Sniper HUD](sniper-mode.md) state.

Export produces a compressed Base64 sector payload and QR bitmap. Import accepts
a payload and writes the sector, stages, cards and entries through sequential
repository calls. This is not a demonstrated atomic import or interoperability
guarantee; malformed payload and partial-write recovery need acceptance evidence.

The app exposes a drawer destination and additional `app://match`/`app://matches`
resolver aliases. The seven canonical examples remain explicitly nonexhaustive.
The load-stage callback currently opens Sniper Mode but ignores supplied
`stageEntries`, so the target-entry payload is not transferred to the HUD.
APP-12 in the [requirements register](../architecture/implementation-status.md)
records this application gap. No runtime or exchange-device test was run during
this documentation repair.
