---
type: Migration Phase
title: KMP phase 6 — Share appearance actions and presentation state
description: Wires shared theme and language actions through Android Settings and builds a portable presenter for a separately owned SwiftUI session.
tags: [migration, kotlin-multiplatform, presentation, settings]
sources:
  - resource: kmp-migration-plan.md
  - resource: ../../feature/settings/impl/src/main/java/com/eli/ballisticspec/ui/settings/SettingsViewModel.kt
  - resource: ../../feature/settings/impl/src/main/java/com/eli/ballisticspec/ui/settings/SettingsUiState.kt
  - resource: ../../feature/settings/impl/src/main/java/com/eli/ballisticspec/ui/settings/di/SettingsFeatureModule.kt
  - resource: ../../app/src/main/java/com/eli/ballisticspec/BallisticSpecApplication.kt
  - resource: ../../core/ui/src/main/java/com/eli/ballisticspec/core/ui/UiMessageManager.kt
  - resource: ../features/settings-prefs.md
status: draft
---

# Phase 6 — Share appearance actions and presentation state

[Master plan](kmp-migration-plan.md) · [Previous phase](kmp-migration-phase-05-navigation.md) · [Next phase](kmp-migration-phase-07-framework.md)

## Goal and archive guidance

Adopt one portable appearance action handler through the real Android settings entry. Build the narrower presenter that SwiftUI owns. `common/compose-viewmodel` lines 248–375 discusses platform-independent state and the absence of a native iOS ViewModel store. `common/compose-lifecycle` gives the lifecycle context. `common/multiplatform-upgrade-app` lines 314–357 and 420–506 demonstrates platform view ownership and native collection. `common/multiplatform-project-recommended-structure` lines 304–322 supports a native UI consuming shared logic. Keep Android's Lifecycle dependency and owner and inject a scope into the portable presenter. [ViewModel guidance](https://kotlinlang.org/docs/multiplatform/compose-viewmodel.html) · [Shared logic with native UIs](https://kotlinlang.org/docs/multiplatform/multiplatform-upgrade-app.html)

## Preconditions

The Android data adapter is verified against the original store and resolves in the app graph. Record the exact Android `SettingsViewModel` baseline for load, preference success/failure, dialog dismissal, and recreation. Use the existing scope, initial loading state and message acknowledgement in the comparison.

## Work order and files

Proposed module build file.

```text
feature/settings/presentation/build.gradle.kts
```

1. Include `:feature:settings:presentation`, register it in `llms.txt`, and create its build file with the paired KMP plugins and model/domain/localization and Coroutines dependencies. Keep every project and external API dependency explicit. Export KMP project types to Kotlin consumers through Gradle `api` only if they appear in the Kotlin public signatures. The Swift framework uses its own DTOs.
2. Under `feature/settings/presentation/src/commonMain/kotlin/com/eli/ballisticspec/feature/settings/presentation/`, add `AppearanceUiState.kt`, `AppearanceUiAction.kt`, `AppearanceUiMessage.kt`, `AppearanceActionHandler.kt`, and `AppearanceSettingsPresenter.kt`. `AppearanceActionHandler` converts the domain mutation result to a portable UI outcome and resolves failure into `UiText.Keyed(SettingsSaveFailed)`. Both Android and the portable presenter call through that handler.
3. Give the presenter a repository and a screen-owned coroutine scope. Expose an immutable `StateFlow` with loading, ready, or error and a pending message queue. Actions select a portable theme, select a language, retry a failed read, or acknowledge a message ID. Process writes in the order accepted by the screen session, run them through the same handler, and observe committed values from the store. Distinguish observation errors from writes. Retain messages by ID until acknowledgement. De-duplicate the same pending error within a single screen session. Acknowledging an old ID cannot remove a newer message. Treat cancellation as cancellation at every layer.
4. Add the model, domain, and presentation dependencies to `feature/settings/impl/build.gradle.kts` and retain the localization edge from Phase 2. In `feature/settings/impl/src/main/java/com/eli/ballisticspec/ui/settings/SettingsViewModel.kt`, add the handler as a constructor dependency. Delegate system/light/dark theme changes and the language update through it. Keep the Android-specific theme path on the existing action/update flow. `SettingsUseCases.kt` keeps its current constructors and warm-up consumer in `BallisticSpecApplication`. `di/SettingsFeatureModule.kt` binds the handler and use case explicitly in this candidate and still registers the `SettingsViewModel` through the current ViewModel binding.
5. Preserve the Android branch timing. `SelectLanguage` still initiates the write and immediately dismisses the picker; write completion updates the original stream. Route a portable failure key through `AppearanceStringResolver` to the existing Android `AppSnackbar.Settings.SaveFailed` behavior with the same severity and visible wording. Keep the `UiMessageManager` and app-wide `AppSnackbarManager` separate with the same owners and no duplicate queue subscription. The Android screen continues to observe its existing `SettingsUiState`.
6. Update `SettingsViewModelTest.kt`, `SettingsUnitFailurePolicyTest.kt`, and `SettingsGlobalVelocityFailurePolicyTest.kt` under the existing settings Android test root for the constructor dependency. Add named tests for equivalent Android failures, picker dismissal before write completion, fallback for Android-only theme with language edit, and retained dialog state. Add `AppearanceSettingsPresenterTest.kt` under the new module's `src/commonTest/kotlin` for cancellation, observer retry, committed updates, and message ordering/acknowledgement.

## Guardrails and coverage

- Retain Android `SavedStateHandle.serializedState` and `dialog_state`, the four Android dialog kinds and current one-shot acknowledgement path. Do not rescope the Android ViewModel to a different owner or change the `WhileSubscribed(5_000)` and loading/catch path during this phase.
- Keep full reset, unit synchronization, other Android settings actions and all existing feature ViewModels in their existing owners. Keep preview sources and tool dependencies on the Android library's existing debug variant.
- Exercise a buffered or detached consumer that sees the latest state, then acknowledges the oldest pending message. Verify a late callback from a canceled session cannot affect a replacement session. Retain all previously assigned Android tests and their original pass/fail semantics.

## Gate and rollback

Run the [mandatory Android gate](kmp-migration-plan.md#mandatory-android-gate-for-every-phase), resolved boundaries, the named tests below, and matching baseline/candidate visual and device evidence. For previews use repository discovery to obtain the current FQNs for `:feature:settings:impl` and render exactly those targets. Inspect compact and expanded widths, theme, text scaling, long labels and RTL separately from runtime locale, window recreation and interactions. [Android preview workflow](../agent-workflows.md#compose-ui-preview-verification)

```powershell
& .\scripts\agent\run_test.ps1 -Module :feature:settings:presentation -Class 'com.eli.ballisticspec.feature.settings.presentation.AppearanceSettingsPresenterTest' -q
& .\scripts\agent\run_test.ps1 -Module :feature:settings:impl -Class 'com.eli.ballisticspec.ui.settings.SettingsViewModelTest' -q
& .\scripts\agent\run_test.ps1 -Module :feature:settings:impl -Class 'com.eli.ballisticspec.ui.settings.SettingsUnitFailurePolicyTest' -q
& .\scripts\agent\run_test.ps1 -Module :feature:settings:impl -Class 'com.eli.ballisticspec.ui.settings.SettingsGlobalVelocityFailurePolicyTest' -q
& .\scripts\agent\run_test.ps1 -Module :feature:settings:impl -Class 'com.eli.ballisticspec.ui.settings.SettingsScreenTest' -q
& .\scripts\agent\run_test.ps1 -Kind instrumentation -Module :app -Class 'com.eli.ballisticspec.ui.settings.components.LanguagePickerBottomSheetTest' -q
& .\scripts\agent\run_test.ps1 -Kind instrumentation -Module :app -Class 'com.eli.ballisticspec.ui.settings.components.SettingsAppearanceCardTest' -q
```

```bash
./gradlew :feature:settings:presentation:compileKotlinIosArm64 :feature:settings:presentation:compileKotlinIosSimulatorArm64 --console=plain
./gradlew :feature:settings:presentation:iosSimulatorArm64Test --tests 'com.eli.ballisticspec.feature.settings.presentation.AppearanceSettingsPresenterTest' --console=plain
```

Exit with green Android settings, DI, visual and runtime evidence and named presenter results from both target families. Roll back the Android constructor and two action paths along with the adapters and their fixtures. The earlier Android-compatible data bridge remains independently revertible.
