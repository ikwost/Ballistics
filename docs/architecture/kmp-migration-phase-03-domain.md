---
type: Migration Phase
title: KMP phase 3 — Define the portable preferences domain
description: Separates shared appearance commands and their atomic mutation contract from Android reset, navigation, and persistence logic.
tags: [migration, kotlin-multiplatform, domain, settings]
sources:
  - resource: kmp-migration-plan.md
  - resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/repository/UserSettingsRepository.kt
  - resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/UpdateUserSettingsUseCase.kt
  - resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/ResetUserSettingsUseCase.kt
  - resource: ../features/settings-prefs.md
status: draft
---

# Phase 3 — Define the portable preferences domain

[Master plan](kmp-migration-plan.md) · [Previous phase](kmp-migration-phase-02-localization.md) · [Next phase](kmp-migration-phase-04-data.md)

## Goal and archive guidance

Give Android and iOS the same mutating behavior for two settings fields. `common/multiplatform-connect-to-apis` lines 93–138 and 177–231 specifies interfaces and platform injection. `common/multiplatform-expect-actual` lines 11–35 and 231–250 describes common contracts and dependency injection. `common/multiplatform-add-dependencies` lines 136–189 and 288–325 describes dependency resolution across declared targets. [Common interfaces and platform services](https://kotlinlang.org/docs/multiplatform/multiplatform-connect-to-apis.html) · [Dependency variants](https://kotlinlang.org/docs/multiplatform/multiplatform-add-dependencies.html)

## Preconditions

Both target families compile the same appearance model. Android's `UserSettingsRepository` remains the single interface to its full record. `ObserveUserSettingsUseCase`, `UpdateUserSettingsUseCase`, and `ResetUserSettingsUseCase` keep their original names, constructors, and DI bindings. In particular, reset coordinates Android behavior beyond appearance and language. The portable domain has two field updates and no full-record reset.

## Work order and files

Proposed module build file.

```text
core/preferences-domain/build.gradle.kts
```

1. Include `:core:preferences-domain` and register it in `llms.txt`. Add the module build file with the Phase 1 paired plugins, JVM 21 and both iOS targets. Declare `api(project(":core:preferences-model"))` and Coroutines Core as `api` since the public port exposes the shared model and `Flow`. Use `kotlin.test` and resolved Coroutines Test in `commonTest`.
2. In `core/preferences-domain/src/commonMain/kotlin/com/eli/ballisticspec/core/preferences/domain/`, add `AppearancePreferencesRepository.kt`, `AppearancePreferenceChange.kt`, and `SetAppearancePreferenceUseCase.kt`. The repository exposes `Flow<AppearancePreferences>` and a suspending `apply(change: AppearancePreferenceChange)`. A change carries exactly one field, either a portable theme choice or an `AppLanguage`.
3. Implement the use case as the common mutation outcome policy. A completed write yields `Applied`. A repository exception yields `Failed`, with no raw error string sent to UI. Rethrow `CancellationException` and let fatal exceptions propagate. On success, presentation observes the repository value as the committed source. Avoid a separate optimistic mutable data store in either screen.
4. Add `SetAppearancePreferenceUseCaseTest.kt` under `src/commonTest/kotlin` in the same package. Use a hand-written repository fake with controllable read/write failure and suspension. Verify the exact field change and committed value, failure outcome without a committed update, cancellation propagation, exactly-once command dispatch, and independent field changes that can coexist. The phase verifies the port contract. Phase 4 exercises atomicity using the real writers.

## Guardrails

| Boundary | Required behavior |
| --- | --- |
| Android full record | Keep locale-sensitive defaults, existing `UserSettings` and use-case callers, full reset and synchronization semantics, and the original Android flow. |
| Android-only theme | `PlatformSpecific` is read-only in the common projection. Updating language leaves any Android-specific theme untouched. A deliberate selection of system/light/dark replaces the previous theme. |
| Language | Keep `SYSTEM` distinct from an unsupported presentation locale. Store stable identifiers and let each host decide what it can render. Android retains the existing alias and application rules. |
| Concurrent updates | The port requires each change to merge against the store's current record inside one write transaction. The projection cannot be used to rebuild a full persisted object. |
| Side effects | Constructor and DI resolution are passive. Collecting the repository flow observes storage. The port has no hardware, network, or UI dependency. |

## Gate and rollback

Run the [mandatory Android gate](kmp-migration-plan.md#mandatory-android-gate-for-every-phase), resolved graph, and these tests. The new domain module may have no app consumer before Phase 4, so its tests and Apple builds are independent gates.

```powershell
& .\scripts\agent\run_test.ps1 -Module :core:domain -Class 'com.eli.ballisticspec.domain.usecase.ObserveUserSettingsUseCaseTest' -q
& .\scripts\agent\run_test.ps1 -Module :core:domain -Class 'com.eli.ballisticspec.domain.usecase.UpdateUserSettingsUseCaseTest' -q
& .\scripts\agent\run_test.ps1 -Module :core:domain -Class 'com.eli.ballisticspec.domain.usecase.ResetUserSettingsUseCaseTest' -q
& .\scripts\agent\run_test.ps1 -Module :core:preferences-domain -Class 'com.eli.ballisticspec.core.preferences.domain.SetAppearancePreferenceUseCaseTest' -q
```

```bash
./gradlew :core:preferences-domain:compileKotlinIosArm64 :core:preferences-domain:compileKotlinIosSimulatorArm64 --console=plain
./gradlew :core:preferences-domain:iosSimulatorArm64Test --tests 'com.eli.ballisticspec.core.preferences.domain.SetAppearancePreferenceUseCaseTest' --console=plain
```

Exit when both target families pass the named portable tests and no existing Android use case changes behavior. Roll back the new Gradle module, tests, and inventory entry together. The old domain bindings are independently buildable.
