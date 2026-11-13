---
type: Feature Contract
title: Match Management
description: Describes sector and stage records, target entries, exchange, and the Sniper HUD stage handoff.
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

- **Sector, stage & DOPE card CRUD:** Hosted inside `:feature:sniper:impl`, Match Management supports creating, listing, and deleting sectors, stages (which auto-create a default DOPE card), and target entries within cards. It does not provide generic editing or full match adjudication.
- **Persistence & unit preferences:** Room persists sectors, stages, target cards, and target entries across schema baseline `12` and current version `13` (destructive fallback restricted to pre-release versions `1–11`; see [data lifetime](../architecture/data-layer.md)), independent of transient [Sniper HUD](sniper-mode.md) state. Stage/entry wind inputs follow the global wind-speed preference while preserving canonical `m/s` storage (see [Match wind inputs](../reports/match-wind-unit-preferences.md)).
- **Base64 / QR exchange:** Export generates a compressed Base64 sector payload and QR bitmap; import writes the sector, stages, cards, and entries through sequential non-atomic repository calls (malformed payload and partial-write recovery remain unverified on device).
- **Navigation & HUD handoff (`APP-12`):** Exposed via the app drawer and `app://match` / `app://matches` deep-link aliases. `onLoadStageIntoSniperHud` stores `stageEntries` in `AppScreenNavigation` (`pendingMatchStageTargets` / `pendingMatchStageRequestId`), navigates via `navigateMatchToSniperHud`, and delivers them into `SniperHudRoute` (`SniperUiAction.LoadMatchStageTargets`) to populate `rangeCardTargets` and select `activeTargetId` (`APP-12` in [implementation status](../architecture/implementation-status.md)).
