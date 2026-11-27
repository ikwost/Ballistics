---
type: Migration Phase
title: KMP phase 2 — Share string identity and retain Android resources
description: Adds a portable settings text contract with exhaustive Android resolution and specified native localization coverage.
tags: [migration, kotlin-multiplatform, localization, android]
sources:
  - resource: kmp-migration-plan.md
  - resource: ../../core/common/src/main/res/values/strings.xml
  - resource: ../../core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/util/UiText.kt
  - resource: ../../core/ui/src/main/java/com/eli/ballisticspec/core/ui/util/AppLanguageManager.kt
  - resource: ../../app/src/test/java/com/eli/ballisticspec/util/AllLanguagesStringParityTest.kt
  - resource: ../../scripts/agent/verify_strings.ps1
status: draft
---

# Phase 2 — Share string identity and retain Android resources

[Master plan](kmp-migration-plan.md) · [Previous phase](kmp-migration-phase-01-model.md) · [Next phase](kmp-migration-phase-03-domain.md)

## Goal and archive guidance

Move localization decisions out of shared state by introducing stable string keys with platform-specific rendering. `common/compose-localize-strings` lines 13–65 describes locale directories, default resources, and missing-script fallback. `common/compose-regional-format` lines 8–20 and 66–72 separates regional presentation and its tests. `common/compose-rtl` lines 7–53 and 271–295 covers mirroring, input, and accessibility semantics. `common/compose-localization-tests` lines 24–34 and 55–80 gives simulator launch and fallback cases. `common/compose-multiplatform-resources-setup` and `common/compose-multiplatform-resources-usage` explain Compose resource generation. This plan applies the resource principles through native adapters. [Localizing strings](https://kotlinlang.org/docs/multiplatform/compose-localize-strings.html) · [Localization tests](https://kotlinlang.org/docs/multiplatform/compose-localization-tests.html) · [Apple string catalogs](https://developer.apple.com/documentation/xcode/localizing-and-varying-text-with-a-string-catalog)

## Preconditions and unchanged inputs

Phase 1 proves language enum compatibility and portable test routing. Baseline Android files are `core/common/src/main/res/values*/strings.xml`, the existing test `app/src/test/java/com/eli/ballisticspec/util/AllLanguagesStringParityTest.kt`, and `scripts/agent/verify_strings.ps1`. There are 75 checked-out files including the default and 74 qualified directories. Discover them on each candidate. The aliases and argument signatures remain enforced across the full Android corpus.

## Work order and files

Proposed production paths.

```text
core/localization/build.gradle.kts
core/localization/src/commonMain/kotlin/com/eli/ballisticspec/core/localization/StringKey.kt
core/localization/src/commonMain/kotlin/com/eli/ballisticspec/core/localization/UiText.kt
feature/settings/impl/src/main/java/com/eli/ballisticspec/ui/settings/localization/AppearanceStringResolver.kt
```

1. Add `:core:localization` to `settings.gradle.kts` and `llms.txt` and create its build script with the paired KMP plugins and Android library and Apple target settings qualified in Phase 1. Use `kotlin.test` for common tests. The module only needs Kotlin dependencies.
2. Define explicit stable codes in `StringKey.kt`. A `UiText.Keyed` value is an unresolved message. The initial set has arity zero. Future parameterized keys require a typed message or argument contract, per-platform resolution, and position/type fixtures. Raw resource IDs, `Context`, and formatting with a default process locale stay in platform code.
3. Add `AppearanceStringResolver.kt` and the localization module dependency to the Android settings implementation. Map each common key exhaustively to the existing typed Android `R.string` ID. Keep the resolution at the Android UI boundary, so Compose or the current snackbar can use its correctly configured resource context. Retain the existing design-system `UiText`, `AppLanguageManager`, and Android `UiMessageManager`. Phase 6 connects portable failure key mapping through the existing queue.
4. Add `StringKeyContractTest.kt` under `core/localization/src/commonTest/kotlin/com/eli/ballisticspec/core/localization/` and `AppearanceStringResolverTest.kt` under `feature/settings/impl/src/test/java/com/eli/ballisticspec/ui/settings/localization/`. Exercise stable and unique codes, the full common key set, exact resource IDs, and real Android lookup of the keys from the base and selected locale contexts. Run the Android host suite with real Android resources via its existing Robolectric settings.
5. Record the Swift catalog contract now and implement it in Phase 8. For the smoke UI, provide the base `en` keys and translated `fr`, `he`, `zh-Hans`, and `zh-Hant` variants. Make the locale selection capability explicit. Preserve a meaningful stored value when a translation is absent, and render using the qualified fallback. Native host labels have native catalog keys of their own.

| Common identity | Android resource and argument contract | Swift catalog identity |
| --- | --- | --- |
| `SettingsTitle`, stable code `settings_title` | `R.string.settings_title`, zero arguments | `settings_title` |
| `SettingsLoadFailed`, stable code `err_settings_load_failed` | `R.string.err_settings_load_failed`, zero arguments | `err_settings_load_failed` |
| `SettingsSaveFailed`, stable code `err_settings_save_failed` | `R.string.err_settings_save_failed`, zero arguments | `err_settings_save_failed` |

## Locale and formatting invariants

- Preserve Android platform-resource lookup, selected locale application, layout direction, existing Android language search, and language alias behavior. Use the verified `AppLanguage` model at the adapter boundary and preserve full script and region information where present. Android's existing locale comparison helper is specific to its current platform fallback.
- Distinguish runtime string selection from regional number/date formatting and invariant input/serialization. Existing `Locale.US` parsing and decimal-editing rules stay with their Android call sites. iOS may localize display formatting where the native settings host presents a value, using its explicitly selected `Locale`.
- Verify Android aliases dynamically and preserve resource fallback. For the native resolver define canonicalization and fallback explicitly. Try the selected full tag, then supported script/language variants, then the catalog's development language. Test the declared `zh` fallback and `zh-Hant` versus `zh-Hans` so a region-only tag cannot silently pick the wrong script. A missing key follows the same fallback order. Apply the resolved layout direction and exercise RTL reading order and mixed scripts separately from value formatting.

## Gate and rollback

Run the [mandatory Android gate](kmp-migration-plan.md#mandatory-android-gate-for-every-phase), the resolved graph on the new edges, and the named tests below. Confirm the Android resource corpus has no diff and both locale checks pass. Retain test counts in the reports. Add the Swift catalog fallback tests to the Phase 8 acceptance list.

```powershell
& .\scripts\agent\run_test.ps1 -Module :app -Class 'com.eli.ballisticspec.util.AppLanguageManagerTest' -q
& .\scripts\agent\run_test.ps1 -Module :app -Class 'com.eli.ballisticspec.ui.NavigationLabelsLocalizationTest' -q
& .\scripts\agent\run_test.ps1 -Module :core:localization -Class 'com.eli.ballisticspec.core.localization.StringKeyContractTest' -q
& .\scripts\agent\run_test.ps1 -Module :feature:settings:impl -Class 'com.eli.ballisticspec.ui.settings.localization.AppearanceStringResolverTest' -q
git diff --exit-code origin/master -- core/common/src/main/res
```

```bash
./gradlew :core:localization:compileKotlinIosArm64 :core:localization:compileKotlinIosSimulatorArm64 --console=plain
./gradlew :core:localization:iosSimulatorArm64Test --tests 'com.eli.ballisticspec.core.localization.StringKeyContractTest' --console=plain
```

The phase exits with a tested complete map and unchanged Android resource identities. Revert the resolver, dependency, and common key module as one change when needed. The existing resource owners do not depend on the new map.
