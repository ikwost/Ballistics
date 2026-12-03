---
type: Feature Contract
title: Match Management
description: Describes sector and stage records, target entries, exchange, and the Sniper HUD stage handoff.
tags: [sniper, matches, persistence]
sources:
  - id: match-nav-contract
    resource: ../../feature/sniper/api/src/main/java/com/eli/ballisticspec/feature/sniper/api/SniperNavigationContract.kt
  - resource: ../../feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/match/MatchManagementScreen.kt
  - resource: ../../feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/match/MatchManagementViewModel.kt
  - resource: ../../core/database/src/commonMain/kotlin/com/eli/ballisticspec/data/entity/SectorEntities.kt
  - resource: ../../core/database/src/commonMain/kotlin/com/eli/ballisticspec/data/dao/SectorDao.kt
  - resource: ../../core/database/src/commonMain/kotlin/com/eli/ballisticspec/data/repository/OfflineFirstSectorRepository.kt
  - resource: ../../core/database/src/commonMain/kotlin/com/eli/ballisticspec/data/database/TargetDatabase.kt
  - id: match-exchange
    resource: ../../core/domain/src/commonMain/kotlin/com/eli/ballisticspec/domain/match/MatchExchangeManager.kt
  - resource: ../../core/domain/src/commonMain/kotlin/com/eli/ballisticspec/domain/match/MatchWindDraftState.kt
  - id: match-handoff
    resource: ../../app/androidApp/src/main/java/com/eli/ballisticspec/ui/navigation/AppScreenNavigation.kt
status: stable
---

# Match Management

- **Sector, stage & DOPE card CRUD:** Hosted inside `:feature:sniper:impl` alongside [Sniper Mode](sniper-mode.md) ([MVI architecture](../architecture/mvi-architecture.md)), Match Management supports creating, listing, and deleting sectors, stages (which auto-create a default DOPE card), and target entries within cards. It does not provide generic editing or full match adjudication.
- **Persistence & unit preferences:** Room persists sectors, stages, target cards, and target entries across schema baseline `12` and current version `14` (destructive fallback restricted to pre-release versions `1–11`; see [data lifetime](../architecture/data-layer.md)), independent of transient [Sniper HUD](sniper-mode.md) state. Stage/entry wind inputs delegate pure parsing, strict canonical `0..50 m/s` validation, and Locale.US formatting to `MatchWindDraftState` (`:core:domain` `commonMain`, wrapped locally by `MatchWindDraft`), following the global wind-speed preference while preserving canonical `m/s` storage ([unit system](../architecture/unit-system.md), [design system](../architecture/design-system.md)).
- **Base64 / QR exchange:** Export generates a portable Base64 + bounded GZIP compressed `BSPEC1:` sector payload (`MatchExchangeManager` / `MatchExchangeGzipCodec`) and QR bitmap; import writes the sector, stages, cards, and entries through sequential non-atomic repository calls (malformed payload and partial-write recovery remain unverified on device).[^match-exchange]
- **Navigation & HUD handoff (`APP-12`):** Exposed via the app drawer and `app://match` / `app://matches` deep-link aliases ([UI navigation](../architecture/ui-navigation.md)).[^match-nav-contract] `onLoadStageIntoSniperHud` stores `stageEntries` in `AppScreenNavigation` (`pendingMatchStageTargets` / `pendingMatchStageRequestId`), navigates via `navigateMatchToSniperHud`, and delivers them into `SniperHudRoute` (`SniperUiAction.LoadMatchStageTargets`) to populate `rangeCardTargets` and select `activeTargetId` (`APP-12` in [implementation status](../architecture/implementation-status.md)).[^match-handoff]

[^match-nav-contract]: [SniperNavigationContract](../../feature/sniper/api/src/main/java/com/eli/ballisticspec/feature/sniper/api/SniperNavigationContract.kt).
[^match-exchange]: [MatchExchangeManager](../../core/domain/src/commonMain/kotlin/com/eli/ballisticspec/domain/match/MatchExchangeManager.kt).
[^match-handoff]: [AppScreenNavigation](../../app/androidApp/src/main/java/com/eli/ballisticspec/ui/navigation/AppScreenNavigation.kt).
