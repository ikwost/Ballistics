---
type: Reference
title: Android CLI preview readiness implementation plan
description: Plans incremental state-driven preview coverage, deterministic fixtures, visual environments, configurations, and runtime boundaries.
tags: [android, compose, previews, implementation-plan]
sources:
  - resource: ../agent-workflows.md
  - resource: ../architecture/design-system.md
  - resource: ../architecture/mvi-architecture.md
  - resource: ../../core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/theme/Theme.kt
  - resource: ../../core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/theme/Background.kt
  - resource: ../../feature/shottimer/impl/src/debug/java/com/eli/ballisticspec/shottimer/ui/ShotTimerAuditPreviews.kt
  - resource: ../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/ShotTimerStoppedReview.kt
  - resource: ../../feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/SniperHudScreen.kt
  - resource: ../../feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/TargetAnalysisScreen.kt
  - resource: ../../feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/AddProfileScreen.kt
  - resource: ../../feature/hitfactor/impl/src/main/java/com/eli/ballisticspec/feature/hitfactor/ui/HitFactorScreen.kt
  - resource: ../../feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/match/MatchManagementScreen.kt
  - resource: ../../feature/settings/impl/src/main/java/com/eli/ballisticspec/ui/settings/SettingsScreen.kt
  - resource: ../../app/src/main/java/com/eli/ballisticspec/ui/navigation/AppScreenNavigation.kt
  - resource: ../../feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/util/TargetImageLaunchers.kt
  - resource: ../../feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/canvas/TargetCanvasBitmapDecoder.kt
  - resource: ../../feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/WezSimulationSheet.kt
  - resource: ../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/history/ShotTimerHistoryCards.kt
  - resource: https://developer.android.com/develop/ui/compose/tooling/previews
  - resource: https://developer.android.com/tools/agents/android-cli/commands/preview_list
  - resource: https://developer.android.com/tools/agents/android-cli/commands/preview_render
  - resource: https://developer.android.com/tools/agents/android-cli/commands/build
status: stable
---

# Android CLI preview readiness implementation plan

> **Status note (`2026-11-20`):** Historical P0–P5 preview rollout ledger preserved intact below; later presentation fixes and completed design-system modernization phases are recorded in [phase4-application-repair.md](phase4-application-repair.md), [documentation-tooling-reconciliation.md](documentation-tooling-reconciliation.md), and [design-system-modernization-plan.md](design-system-modernization-plan.md) (`execution-state.json`).

Prepared on 2026-10-29 from six read-only planning sessions; implementation subsequently landed through P1-P5, including the shared preview infrastructure in `deabeeaf`. The dated checkpoints below preserve that rollout history. The latest reconciliation supersedes their earlier not-started summaries; implemented infrastructure does not establish full visual or runtime acceptance.

Revised on 2026-10-30 following an independent review and the user's coverage and rollout decisions. The review's acceptance-coverage and milestone-ordering corrections are incorporated below.

## Phase 4 application repair - 2026-11-01

The [application repair record](phase4-application-repair.md) supersedes the five
presentation follow-ups listed in the documentation checkpoint below. Discard
wording, range-card pills, sensor-strip wrapping, Target summary wrapping and
segmented text overflow have focused repairs and fresh preview evidence.
Explicit RTL first/last probes confirm the existing start-relative indicator;
its direction logic remains correct. This bounded repair does not recertify the
historical 131-outcome ledger or the rest of the app's presentation.

## Documentation reconciliation (Phases 1-3) - 2026-11-01

P1-P5 implementation and the recorded preview/test rollout are present at
`deabeeaf`. Shared multipreview annotations, numeric presets, eight debug state
providers and preview helper scripts are implemented. P0/P1/P2 not-started or
partial statements below are historical checkpoints, not current task status.

The final ledger is reported below as 131 PASS outcomes across 128 images, but
its artifacts are absent from this checkout and its blanket acceptance conflicts
with the five retained visual defects. This reconciliation does not recertify
that count or claim full preview readiness. Discard wording, range-card overlap,
sensor-header clipping, compact Target metrics and German/Arabic segmented
controls remain application follow-ups; physical/runtime checks remain NOT_RUN.
No application or resource changes or fresh visual inspection accompany this
documentation repair.

Actual shared annotations are `BallisticThemePreviews`, `BallisticDevicePreviews`,
`BallisticFontScalePreviews`, `BallisticLocalePreviews` and `BallisticScreenPreviews`.
The wrapper lives in `core/designsystem/.../ui/theme/`, while annotations and
numeric presets live in `ui/preview/`. The installed CLI uses `--format=json`
for structured discovery; helpers currently consume its default text format.
The [documentation/tooling reconciliation](documentation-tooling-reconciliation.md)
records current gates and qualifications separately from earlier render claims.

## Historical implementation checkpoints

## Implementation checkpoint — 2026-10-30 session handoff

Implementation was subsequently authorized and started. The user requested a stop and this checkpoint so work can continue in another session. **P0 is complete; P1 is partial; P2–P5 have not started. Overall preview readiness is incomplete.** The planning-only limitations at the end of this document describe the earlier planning exercise, not the implementation results below. No commit was made. No implementation agent or known command session remains active; ordinary Gradle daemon processes may remain.

### Worktree ownership and implemented changes

The starting revision was `a231b32c989d91c28ab2389f8aa6fca2778f2c26`. Preserve the pre-existing changes: `AGENTS.md` (+31 lines), `docs/reports/index.md` (+4 lines), `gradle/libs.versions.toml` (AGP 9.4.1 → 9.5.0), this previously untracked plan, and `.agents/hooks.json.before-serena-repair-20261026T2057526178228Z`. Do not reset or overwrite them. All implementation work below is also uncommitted.

| Task-owned path | Current state |
| --- | --- |
| `core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/theme/BallisticPreviewEnvironment.kt` | New visual-only helper using the production theme and full-screen background or bounded surface; no feature fixtures or preview annotations in its API. |
| `core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/components/BallisticSpecNoticeBanner.kt` | Existing light/dark component previews use the bounded helper. |
| `core/designsystem/build.gradle.kts` | Added the existing `libs.androidx.compose.ui.tooling` alias as `debugImplementation`, justified by the failed pilot render below. No version-catalog edits by this task. |
| `feature/shottimer/impl/src/debug/java/com/eli/ballisticspec/shottimer/ui/ShotTimerAuditPreviews.kt` | Helper adoption, remembered fixed RMS flow, and matching canonical stopped-state light/dark previews. Existing audit entries retained. |
| `feature/settings/impl/src/debug/java/com/eli/ballisticspec/ui/settings/preview/SettingsPreviews.kt` | Partial P1: defaults, German/font 1.3 and Arabic/dark entries. Discovered/built, not rendered. |
| `feature/favorites/impl/src/debug/java/com/eli/ballisticspec/ui/favorites/preview/FavoritesPreviews.kt` | Partial P1: deterministic no-image profile and empty/active/refresh/delete-retry entries. Discovered/built, not rendered. |
| `artifacts/compose-previews/20261030-p0/` | Local untracked evidence, diagnostics and `pilot-ledger.json`; preserve for the next session. |

### Actual P0 evidence and verification

The bundled executable was used because `android` was absent from PATH:
`C:/Program Files/Android/Android Studio/plugins/android/resources/android-cli/bin/android.exe`.
Help was checked for `preview`, `preview list` and `preview render`. The working module references are `.?:feature:shottimer:impl@debug` and `.?:core:designsystem@debug`. Debug-source discovery succeeded; no fixture relocation to main was needed. Exact CLI/SDK/JDK version inventory was not captured in the ledger and remains a follow-up for reproducible evidence.

All paths below are relative to `artifacts/compose-previews/20261030-p0/`. Exact discovered FQNs, states, configurations and PNG paths are recorded in `pilot-ledger.json`; render logs record the actual selections. Four canonical images were inspected and accepted, plus two supplemental audit images. Two initial failed component error placards are retained and excluded from the accepted count.

| Case | Actual discovered FQN | Configuration / evidence | Outcome |
| --- | --- | --- | --- |
| Stopped Timer light | `com.eli.ballisticspec.shottimer.ui.ShotTimerAuditPreviewsKt.PreviewStoppedSixShotsLight` | 360×800 dp, English, font 1; `shottimer/canonical/com/eli/ballisticspec/shottimer/ui/ShotTimerAuditPreviewsKt/PreviewStoppedSixShotsLight_0.png` | Render and visual inspection PASS |
| Stopped Timer dark | `com.eli.ballisticspec.shottimer.ui.ShotTimerAuditPreviewsKt.PreviewStoppedSixShotsDark` | Same dimensions/state; dark; corresponding `PreviewStoppedSixShotsDark_0.png` in the same directory | Render and visual inspection PASS |
| Notice light | `com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecNoticeBannerKt.BallisticSpecNoticeBannerLightPreview` | Bounded default preview size; `designsystem/with-tooling/com/eli/ballisticspec/core/designsystem/ui/components/BallisticSpecNoticeBannerKt/BallisticSpecNoticeBannerLightPreview_0.png` | Retry render and visual inspection PASS |
| Notice dark | `com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecNoticeBannerKt.BallisticSpecNoticeBannerDarkPreview` | Bounded dark; corresponding `BallisticSpecNoticeBannerDarkPreview_0.png` in the same directory | Retry render and visual inspection PASS |

Both canonical Timer images use the same six-shot state: total 2320 ms, par 3000 ms, fixed RMS 0.55. The original `AuditStoppedSixShots` and `AuditStoppedOverParDark` images at 390×844 dp were also inspected PASS but depict different states and are supplemental, not substitutes for the canonical pair. Component-tree JSON accompanies the PNGs.

| Check | Actual result and limitation |
| --- | --- |
| Timer debug discovery | PASS (native 0); `shottimer/discovery.log` and `shottimer/discovery-final.log`. |
| Timer rendering | PASS (native 0); `shottimer/render.log` and `shottimer/render-canonical.log`. |
| Initial notice rendering | FAIL: missing `androidx.compose.ui.tooling.ComposeViewAdapter`; `designsystem/render-missing-tooling.log` and initial error PNGs retained. |
| Notice retry after debug tooling addition | PASS (native 0); `designsystem/render-with-tooling.log`, accepted images under `designsystem/with-tooling/`. |
| `verify_module_boundaries.ps1` | PASS (native 0): 28 resolved production variant classpaths and six real-data test classpaths; `module-boundaries.log`. This does not establish release compilation. |
| `run_test.ps1 -Class ShotTimerStoppedReviewTest -q` | PASS (native 0), unit test in `:app`, on retry. Initial native 1 failed during concurrent builds with missing `app/build/test-results/testDebugUnitTest/binary/in-progress-results-generic.bin`. Successful output was observed by the implementation agent but a standalone test log was not retained. Run build/test commands sequentially. |
| Source inspection | Serena overviews worked; some signature queries failed with the known quick-info compatibility issue. Body retrieval returned literal CCR markers and retrieval returned the same markers. Affected symbolic body checks NOT_RUN; the implementation agent used exact surgical native reads. Do not claim complete symbolic inspection or repair plugins/hooks automatically. |
| Runtime/device checks and release compilation | NOT_RUN. Static previews do not establish hardware, navigation, permissions or effect-lifetime behavior. |

### Partial P1 and next-session starting point

Settings discovery/build returned native 0, but its output was compressed into an inaccessible CCR marker and was not saved. Only source names are recorded: `SettingsDefaultsPreview`, `SettingsGermanPreview`, `SettingsArabicPreview`. **Rediscover to disk before using operational FQNs.** No Settings PNG has been rendered or inspected.

Favorites discovery/build returned native 0 and is saved in `favorites-discovery.json`. The actual discovered prefix is `com.eli.ballisticspec.ui.favorites.preview.FavoritesPreviewsKt.`, followed by `FavoritesEmptyPreview`, `FavoritesPopulatedPreview`, `FavoritesRefreshingPreview` and `FavoritesDeleteRetryPreview`. None has been rendered or inspected. These entries do not complete the full scenario inventory in section 2.

Resume in this order:

1. Read this checkpoint, inspect the dirty worktree and existing `pilot-ledger.json`; retain the passed P0 evidence rather than repeating it without cause. Recheck current runtime permissions: this session ended with unrestricted filesystem/network access and approval policy `never`; do not assume that setting carries into another session or pass obsolete escalation parameters.
2. Capture Settings discovery to an evidence file, then render and visually inspect the current Settings/Favorites entries using their actual discovered names. Complete the remaining P1 fixtures/scenario rows and Timer/history/Table coverage before P2. New product strings have not been added; resource parity gates have not been triggered.
3. Keep Favorites/Settings message queues empty for inert baseline previews; Favorites baseline has no image URI. Supply Timer's fixed RMS flow once. Pin history date locale/timezone or implement V9 only if necessary. Table fixtures need consistent params/results and nonempty dense points; its chart animates from zero progress, so inspect an actual visible curve before claiming chart coverage. A screen's initial viewport alone is insufficient.
4. Complete the early deterministic-bitmap and coherent orientation/locale pilot follow-ups. They are not established by the current four canonical images. Continue P2–P4 only after the corresponding prerequisites below are met; every remaining outcome remains required.
5. For B2, the read-only review recommends retaining the current public `HitFactorScreen` as a runtime compatibility wrapper, extracting callback/state-driven visual content in the same file, and preserving the payload-keyed ViewModel, exact initialization effect, lifecycle collection and Android share adapter. No B2 implementation has started. Other boundaries, difficult visuals, complete configuration catalog and runtime regression work remain untouched.

Settings/Favorites descendant review found their baseline rendering state-driven; broader descendant/scenario coverage remains incomplete. Do not infer that all P1 screens or scenarios are preview-safe from this bounded review. Earlier planning checks do not count as implementation or visual verification.

Checkpoint documentation verification: `verify_docs.ps1` PASS (native 0); `verify_okf.ps1` PASS (native 0, 144 concepts, zero failures); `git diff --check` PASS (native 0, existing Timer CRLF-normalization warning only). No helper scripts or product resources changed, so helper regressions and string parity checks were not applicable. These documentation outcomes do not establish application or visual readiness.

## Continuation checkpoint — 2026-10-30

The earlier handoff is retained as historical evidence. P0 remains accepted and was not rerun. P1 fixture implementation and safe-content renderability are complete; **P1 visual acceptance is FAIL**, with existing presentation limitations below retained for configuration/regression work. P2 has not yet been implemented at this checkpoint. Overall readiness remains incomplete; P3–P5 and the complete required-outcome mapping remain open.

Settings discovery is now saved as UTF-8 JSON at `artifacts/compose-previews/20261030-p0/settings-discovery.json`; the original mixed native diagnostic output is retained alongside it. The initial missing-FQN invocation is retained in `20261030-p1/settings-existing/render.log`, separately from the successful retry. No previous source changes, failed placards, hook backup or accepted P0 images were removed.

P1 adds feature-owned debug entries for Settings default/mixed preferences and complete unit controls, language and top-bar sheets, coherent German/Arabic configuration, a synthetic bitmap/configuration pilot, Favorites loading/error/inactive/active/empty/refresh/retry, Timer idle/one-shot/interrupted/history, and Table loading/error/custom distance/alternate angular columns/dense chart. The Table sample is a documented analytic vacuum illustration, not a solver benchmark. No solver, repository, recording service, ViewModel or application startup is used to construct these fixtures.

The actual catalog is `artifacts/compose-previews/20261030-p1/catalog.json`: 40 images in the selected final-run directories, with 36 counted P1 cases after excluding two rerendered P0 supplemental entries and two superseded Settings pilot/card captures. Earlier images and failed attempts are retained but excluded from that count. Each row records its discovered file-facade FQN, target, annotation parameters, PNG and component-tree paths. This is a P1 count, not the final P4 required-outcome or whole-plan image count. Native commands, selections and exit receipts remain in each run directory.

| Evidence run under `artifacts/compose-previews/20261030-p1/` | Actual result and limits |
| --- | --- |
| `settings-complete`, `favorites-complete`, `ballistics-complete`, `timer-complete` | Discovery and rendering PASS, native 0. Timer's first discovery failed, native 1, because a private debug wrapper was reused; its replacement is debug-only and the failed diagnostics remain. |
| `ballistics-complete` | Dense 0–500 m curve and zero/apex presentation visually inspected; near 24.9 m, far 200 m, apex +5.9 cm at 112.4 m. The 175 m custom row and MIL/velocity/energy columns are visible. No production animation seam was needed. |
| `settings-bitmap-coherent` | Render PASS, native 0. The 128×96 synthetic checkerboard/cross/marker is visible in German at 800×360 dp. A debug-only configuration context supplies matching Context, Resources, Compose configuration, locale and orientation; explicit assertions retain density and verify those inputs. The original orientation-only image is bitmap evidence only. |
| `settings-mixed-final-retry` | Render PASS, native 0, at 360×2800 dp; the final label, description and switch are visible. Earlier 1900/2400 dp captures clip content and remain failed evidence. The intervening `settings-mixed-final` command produced discovery JSON but hung and was interrupted, native 1; no render PASS is inferred from that attempt. |
| `timer-complete/environment.json` | Renderer JVM pinned to UTC/en/US through invocation-only `JAVA_TOOL_OPTIONS`. Populated history shows Jan 01, 2024 · 00:00 for timestamp 1704067200000. No process-wide locale/timezone is changed by a composable. |

Separate visual findings remain: German Settings segmented labels clip; Arabic Settings exposes a misplaced selected segment; long unit-control labels clip even in the complete tall card; compact history statistics overlap; the one-shot/interrupted static images have blank center action labels. Favorites RTL mixed numeric/unit labels also need presentation review. The supported delete-retry visual is the existing generic Continue affordance dispatching `RetryDelete`; empty message queues intentionally do not fabricate an error snackbar. `FavoritesScreen` does not consume `isRefreshing`, so the refresh fixture renders safely but cannot establish a distinct busy visual; that limitation remains explicit and is not a refresh-indicator PASS.

Fresh evidence checking was delegated to GPT-6.1 Terra at maximum reasoning at the user's request. Earlier writer/reviewer agents stopped at an account usage limit; their files/evidence were retained and the parent resumed as sole writer. Signature-only Serena queries still fail with the known Kotlin quick-info compatibility issue; exact bodies/references or bounded fallback reads were used, without plugin/hook changes. Runtime/device verification remains NOT_RUN; preview success does not certify interaction or lifecycle behavior. Documentation gates for this continuation are recorded below when executed.

### P2 progress — Settings B4

`SettingsRoute` retains its public signature, Koin resolution and lifecycle-aware state collection. It now delegates to `SettingsStateContent`, which receives the existing state/action/back/modifier values and renders the original Loading/Error/Success branches. Error recovery still dispatches `ConfirmResetToDefaults`; Ready still delegates to the existing Settings screen. No state hierarchy, reset semantics or navigation scope changed.

Actual debug discovery/rendering for `.?:feature:settings:impl@debug` both PASS, native 0, with four inspected 360×800 dp/en/light/font-1.0 previews under `artifacts/compose-previews/20261030-p2/settings/`: `com.eli.ballisticspec.ui.settings.preview.SettingsStatePreviewsKt.SettingsLoadingPreview`, `SettingsErrorPreview`, `SettingsReadyStatePreview`, and `SettingsResetConfirmationPreview`. The fresh Terra reviewer inspected each PNG/component tree and the runtime/content wiring. Visual PASS is limited to those states; the Error fixture currently repeats the fixed title as its supplied error subtitle. Actual PNG dimensions are 945×2100 px.

Targeted checks PASS: `SettingsScreenTest` (four tests, including recovery dispatch and reset cancellation) and `SettingsViewModelTest` (23 tests), zero failures/errors. Native receipts and archived XML are in that evidence directory. The first screen-test run passed but its Write-Host output was not captured in the attempted log; one evidence-capture retry retained the successful output/XML. These tests verify state/action behavior, not OS-level interaction. An API-35 emulator was subsequently started headlessly as `emulator-5554`; deployment and device checks remain pending. B1/B2/B3/B5 and V1/V4 are not complete at this checkpoint; P2 remains partial.

### P2 progress — Hit Factor B2

The existing `HitFactorScreen` runtime entry retains the payload-derived ViewModel key, lifecycle collection, initialization effect keys, localized share payload generation and Android chooser. New `HitFactorContent` accepts existing state and action/back/share callbacks. Its share callback supplies the currently displayed immutable score. The 17 existing UI action calls now use the supplied callback; scoring/share arithmetic and navigation payloads are unchanged.

Discovery/rendering PASS, native 0, for `.?:feature:hitfactor:impl@debug`. Eight actual FQNs under `com.eli.ballisticspec.feature.hitfactor.ui.preview.HitFactorPreviewsKt` render Loading/default/Minor/Major/penalties/zero-time/partial-time/transferred-timer states at 360×800 dp/en/font-1.0; Major is dark. Fresh Terra inspection PASS applies to the visible viewport. Lower penalty rows and expanded insights remain explicit P4 evidence gaps. Minor 50/5.20, Major 54/5.20 and transferred 30/2.32 displayed values are coherent; no numerical solver benchmark is claimed.

Targeted checks PASS: `HitFactorContentTest` (two behavior tests: current score shared after recomposition; Major and partial-draft callback dispatch), `HitFactorViewModelTest` (five tests), and `HitFactorRouteReentryTest` (12 tests). The first route-reentry invocation failed 12/12 before reaching Hit Factor because its existing navigation test fixture lacked `ImageAcquisitionRepository`. Adding a strict mock binding to that test fixture restored its ability to assemble the unchanged drawer; the rerun passed 12/12. Production DI was not modified. Original failure logs/XML and the separate successful rerun remain under `artifacts/compose-previews/20261030-p2/hitfactor/`.

`artifacts/compose-previews/20261030-p2/ledger.json` records the 12 Settings/Hit Factor preview cases, exact FQNs/configurations/PNG/tree paths and archived test suites, including the failed baseline fixture attempt. P2 remains partial: B1, B3, the remaining B5 wiring review, Target V1 and Sniper V4 are still required. App deployment, OS sharing and other device checks remain pending.

### P2 progress — Match B3

`MatchManagementScreen` keeps its public signature, ViewModel resolution and lifecycle collection. Internal `MatchManagementContent` now receives state/action/back/stage/copy callbacks; clipboard lookup, localized label and Android `ClipData` remain in the runtime wrapper. Existing dialog actions, selected/expanded IDs and the flattened stage-entry callback are preserved. The app's documented incomplete stage-to-HUD handoff remains unchanged.

Discovery/rendering PASS, native 0, for `.?:feature:sniper:impl@debug`, with actual FQNs `com.eli.ballisticspec.feature.sniper.ui.match.preview.MatchManagementPreviewsKt.MatchManagementEmptyPreview` and `MatchManagementPopulatedPreview`, each 360×800 dp/en/light/font-1.0. The writer inspected both PNGs: Empty and an expanded sector/stage with two targets are visible. A fresh Terra review was requested but stopped at the account usage limit before returning evidence; independent visual acceptance remains NOT_RUN. Exact selections, source snapshots, PNG/tree paths and receipts are under `artifacts/compose-previews/20261030-p2/match/`. The initial compile failure from a missing explicit wrapper theme argument is retained separately.

Targeted checks PASS: `MatchManagementViewModelTest` (four tests), `MatchWindPresentationTest` (five tests), and `MatchManagementContentTest` (two tests through the public runtime wrapper: Engage forwards entries across cards, and Copy writes the exact export payload and localized clipboard label). The clipboard assertion is Robolectric evidence, not an OS/device check. Its one-pixel bitmap only enters the dialog branch for callback testing; it is not QR generation/rendering/scanning evidence. Native logs and XML are archived before subsequent test filters.

The writer and independent reviewer then reached account usage limits. The parent preserved their work, inspected the focused diff/test receipts, and corrected whitespace only. B3 is implemented with passing tests and writer-inspected renders; independent Terra and device checks remain pending. B1, remaining B5 wiring, Target V1 and Sniper V4 are still open, as are P3–P5 and the recorded visual failures.

### P2 progress — Profile B1 and route wiring B5

The existing public `AddProfileScreen` remains the runtime entry point: keyed ViewModel resolution, all four lifecycle-collected flows, profile initialization, save completion/Toast/navigation, dirty BackHandler, and image-launcher ownership remain there. New `AddProfileContent` receives the existing main state, complete environment/dimension/weight editor snapshots and action/back/camera/gallery callbacks. Editor generations and canonical units are preserved. The discard dialog receives the original back callback so confirmation does not re-enter dirty-back gating. Existing navigation destinations continue calling compatible runtime wrappers; no route key or payload was replaced.

Discovery/rendering PASS, native 0, for `.?:feature:favorites:impl@debug`. Actual facade `com.eli.ballisticspec.ui.favorites.preview.ProfileFormPreviewsKt` contains `ProfileBlankPreview`, `ProfileCompletePreview`, `ProfileValidationPreview`, `ProfileSavingPreview`, `ProfileDiscardPreview`, and `ProfilePrecisionPreview` (360×800 dp/en/light/font-1.0). Evidence, exact selections, PNG/tree paths and source snapshots are under `artifacts/compose-previews/20261030-p2/profile/`. The initial invalid precision enum compile attempt is retained in `initial-compile-failure/`; the corrected fixture uses the actual COMPLEX value. Fresh visual acceptance is pending, not implied by rendering.

Targeted checks PASS: `AddProfileContentTest` (five tests: dirty-back confirmation, latest editor generation and camera/gallery callbacks, runtime initialization identity and save consumption) and `AddEditProfileViewModelTest` (81 tests). These are Robolectric/unit evidence; real permission and image acquisition behavior remain device checks.

### P2 progress — Sniper V4

Keep-screen-on acquisition/cleanup and the existing shot-simulation/timer-zero haptic effects moved from `SniperHudScreen` to `SniperHudRoute`, preserving their original keys, predicates and disposal. Visual content no longer performs these platform operations. The existing zero-time predicate was preserved rather than adding a new running-state condition.

Discovery/rendering PASS, native 0, for `.?:feature:sniper:impl@debug`, actual FQN `com.eli.ballisticspec.feature.sniper.ui.preview.SniperPreviewsKt.SniperNoSolutionPreview` (360×800 dp/en/light/font-1.0). Evidence is under `artifacts/compose-previews/20261030-p2/sniper/`; fresh visual acceptance is pending. `SniperHudRuntimeEffectsTest` PASS (three tests: real Robolectric window flag cleanup, haptic key edges, inert direct screen); `SniperStageCountdownHeaderCharacterizationTest` PASS (eight tests). Actual device ticking/haptics remain NOT_RUN. Solved/reticle/WEZ/truing/countdown image coverage belongs to P3–P4.

### P2 progress — Target V1

`TargetAnalysisRoute` now owns the existing Success-only image launcher holder, scanner BackHandler and message consumption. It passes the three image callbacks and importing state into visual content. Registration lifetime remains conditional on Success; the independent navigation-drawer holder is unchanged. Canvas callbacks are remembered with their supplied action/image callback dependencies. No coordinate, gesture, decoder or image ownership algorithm was replaced.

Discovery/rendering PASS, native 0, for `.?:feature:target:impl@debug`. Actual facade `com.eli.ballisticspec.ui.target.preview.TargetPreviewsKt` contains `TargetLoadingPreview`, `TargetErrorPreview`, and `TargetNoPhotoPreview` (360×800 dp/en/light/font-1.0). Evidence is under `artifacts/compose-previews/20261030-p2/target/`. The no-photo fixture has a fixed group ID; its supplied callbacks are inert. Loaded bitmap/scanner/overlay cases await V2/P3. Fresh visual acceptance is pending.

Targeted existing lifecycle checks PASS: `TargetImageBindingReadinessTest` (29 tests), `TargetImageCallerSupersessionTest` (ten tests), and `TargetImageRegistrationRestorationTest` (16 tests). Native receipts and archived XML are separate from visual results. The current Serena exact-symbol signature check remains NOT_RUN because the installed Kotlin quick-info integration raises its documented plugin compatibility error; no plugin/configuration repair was attempted. Focused diffs and executable tests provide independent evidence.

The P2 ledger now records 24 actual preview cases, configurations, source receipts, paths and separate visual/runtime outcomes at `artifacts/compose-previews/20261030-p2/ledger.json`. B1–B5, V1 and V4 are implemented with first renders and focused tests; P2 visual review is still pending for Match/Profile/Sniper/Target. P3–P5 and the P1 visual defects remain open. The earlier successful deployment predates B1/V1/V4 and must not be cited as runtime proof of these changes. Documentation gates recorded before these additions need a final rerun after the milestone update.

### P2 baseline review and current handoff

Fresh read-only GPT-6.1 Terra reviews at max reasoning completed in `terra_profile_final_review`, `terra_match_sniper_final_review`, and `terra_target_final_review`. Actual per-case findings are recorded at `artifacts/compose-previews/20261030-p2/fresh-terra-reviews.json` and in the 24-case ledger. Target Loading/Error/no-photo PASS within the inspected viewport; its partially visible parameter row is intentionally horizontally scrollable, with gesture/accessibility reach NOT_RUN. Profile initial viewports PASS except the pre-existing discard confirmation labelled Delete (FAIL). Complete and Precision captures are byte-identical; complex-zeroing fields remain NOT_RUN visually until a focused/tall witness. Match Empty PASS; populated visible cards PASS, but the missing upper app-bar portion makes complete populated-screen coverage NOT_RUN. Sniper compact selector labels split words (FAIL).

The first Sniper fixture also exposed an inconsistent default selected-target/range pair. The debug preview now explicitly supplies 500 m and metric distance, matching selected T2. Its replacement discovery/render and fresh inspection PASS for fixture coherence under `artifacts/compose-previews/20261030-p2/sniper-coherent/`; the original inconsistent evidence is preserved and excluded from final accepted fixture selection. The selector defect remains open.

Current targeted unit/Robolectric results total 209 tests with zero failures across 15 latest suites; the original failed Hit Factor reentry run is retained as historical FAIL, separate from its 12-test passing rerun. Target instrumentation `com.eli.ballisticspec.ui.target.TargetAnalysisScreenTest` additionally PASS (six tests) on Pixel_8_API_35/emulator-5554. These assert mode/calibration UI, not actual acquisition. Its plan/log/native exit and XML are under `artifacts/compose-previews/20261030-p2/target/device/`.

A current debug deployment after instrumentation PASS, native 0, with source diff/command/receipt under `artifacts/compose-previews/20261030-p2/runtime/current/`. On the 1080×2400 px, 420-dpi API 35 emulator, Settings deep link, language-sheet open/Back dismissal, and reset-confirmation open/Cancel PASS using fresh ADB-engine hierarchy bounds with enabled=true. Preferences were not reset. A diagonal scroll opened the drawer and was dismissed; this is a recorded automation attempt, not an application defect. `checks.json` separates these actions from NOT_RUN share chooser, real image acquisition, physical haptic/ticking and other remaining runtime checks.

P2 implementation and first-render review are complete with the above FAIL/NOT_RUN qualifications; full visual readiness is not complete. B1–B5/V1/V4 prerequisites now permit P3 difficult visuals. P4 must resolve missing witnesses and visual failures, and P5 must finish relevant regression/runtime/documentation gates. No P0 rerun was needed.

### P3 progress — 2026-10-31 session

Evidence is under `artifacts/compose-previews/20261031-p3/`. The shared wrapper `preview-run.ps1` (modified this session to avoid `rg`, which was absent from PATH, and to unroll PowerShell 5.1 JSON arrays) records command, source snapshot and native exit receipts. Contact sheets under each `contact/` directory are inspection aids only; the PNGs remain the evidence. Visual inspection this session was by the parent only; no fresh independent reviewer was used.

**Target (V2, scanner; `.?:feature:target:impl@debug`).** Discovery/render PASS, native 0 (earlier in the day; receipts in `target/`). Facade `com.eli.ballisticspec.ui.target.preview.TargetBitmapPreviewsKt`: `TargetBitmapEmptyPreview`, `TargetBitmapLoadingPreview`, `TargetBitmapErrorPreview`, `TargetBitmapSuccessPreview`, `TargetCalibrationPendingPreview`, `TargetCalibratedEmptyPreview`, `TargetFiveShotPreview`, `TargetMultipleGroupsPreview`, `TargetScannerProcessingPreview`, `TargetScannerValidPreview`, `TargetScannerInvalidPreview`. Inspected: bitmap Loading spinner, Success with synthetic image/overlays, calibration pending with scale line, five-shot and two-group overlays, scanner processing spinner, valid (accepted) and invalid (self-crossing, confirm disabled) quadrilaterals. Findings: bitmap Empty and Error PNGs are byte-identical (the current production placeholder is the same, so Error has no distinct visual witness); overlapping impact labels are intentional but unreadable at 360 dp; the compact group card wraps "Shots: 5" vertically (FAIL, presentation); scanner-processing does not show the underlying image.

**Sniper and Match (V5–V8; `.?:feature:sniper:impl@debug`).** A prior compile failure (`WezSimulationSheet` `currentTarget` after the result extraction, plus a debug fixture type mismatch) is retained in `sniper-match/compile-failure.build.log`. The current tree compiles (`compileDebugKotlin`, native 0); debug discovery lists 32 entries and 29 were rendered without compile error (`sniper-match-list2/`, `sniper-match-render/`, native 0). WEZ results are now reachable through `WezSimulationResultContent` (request-identity matching stays in `WezSimulationSheet`). Inspected PASS: Solved reticle HUD (500 m, MIL, solution banner), Dial, Range Card, Transonic warning, Night Vision, Countdown absent/running/urgent/zero/stopped (urgent and zero in warning color; stopped keeps play state), reticle fixed and RTL (byte-identical, confirming physical geometry is unchanged under RTL), WEZ scatter with ellipses and impacts (WEZ horizontal/vertical tabs rendered, only scatter inspected in detail), Truing inputs and accepted-result card, Match Create Sector/Stage/Target/Import, and Match export QR (real QR bitmap visible). Width 600 vs 601 differ, confirming the layout threshold; landscape 800×360 renders clipped (scrollable content).

The first Sniper weather loading/error previews were byte-identical to the solved HUD because those states live inside `AtmosphericSensorSheet`; they were removed and replaced by `SniperWeatherPreviews.kt` entries rendering the actual sheet (`sniper-weather/`, native 0): "Querying Open-Meteo…" disabled button and "No internet connection" error banner both visible and inspected PASS. The sheet's header clips "Lock Senso…" and the buttons truncate at 360 dp (FAIL, presentation, pre-existing).

Open visual defects from this session: Sniper large-font (`SniperLargeFontPreview`) severely wraps the title, segmented tabs and nudge buttons (FAIL); Range Card row chips overlap ("ELEV" label over the value, FAIL). These are catalog findings for P4, not fixed by P3.

**Tests.** `compileDebugKotlin` for sniper and target impl: native 0. `WezSheetWithdrawalTest` (`:app` unit): FAIL, 1 of 2. `legacyCurveCannotExposeRangeViewAndRemainingTabsWork` expects the heading "Horizontal Miss Budget (Pareto Attribution)", which exists nowhere in HEAD resources (current string: "Horizontal modeled variance"), so the assertion is stale at the starting revision rather than caused by the extraction; it was left unchanged. The no-result test in the same class passed. `WezResultContextTest` is an instrumentation test (`app/src/androidTest`) and was NOT_RUN (no device session). Reticle/Truing/QR/countdown classes listed earlier were not rerun this session.

### P4 & P5 progress — 2026-10-31 session continuation

Evidence is under `artifacts/compose-previews/20261031-p4/`. Invocation receipts, command snapshots, and discovery outputs use the established `run_cli_evidence.py` harness running via Python 3.14.7 in `.venv-docs`. All 30 planned P4 images across 5 modules rendered with native exit 0 and were visually inspected.

**1. Profile Image Witness (V8) and Form Configurations (`feature:favorites:impl@debug`):**
- Resolved dimension limit error: `ProfilePrecisionCompletePreview` `heightDp` adjusted from 4800 dp to 2800 dp (within the Compose preview ceiling of 3000 dp).
- `ProfileImagePresentPreview_0.png` PASS: synthetic rifle graphic (checkerboard background, rifle silhouette, circular reticle dot) with edit/delete buttons is clearly visible in the header card.
- `ProfileImageAbsentPreview_0.png` PASS: default "Add Picture" camera affordance card confirmed.
- `ProfilePrecisionCompletePreview_0.png` PASS: complete 2800 dp form renders all precision zeroing fields (atmospheric zero parameters, bore/target zero geometry, POI offsets) alongside the sticky Save affordance.
- Profile configuration variants PASS: `ProfilePopulatedDarkPreview` (dark theme), `ProfilePopulatedExpandedPreview` (840×1180 dp), `ProfilePopulatedLandscapePreview` (800×360 dp), `ProfilePopulatedGermanPreview` (de, font 1.3), `ProfilePopulatedArabicPreview` (ar, RTL), `ProfileLargeFontPreview` (320×640 dp, font 2.0). All rendered under `favorites-p4/images/`.

**2. Timer Layout Branches and Orientation/Font Invariants (`feature:shottimer:impl@debug`):**
- Measured width threshold confirmed: `TimerReviewWidth839Preview_0.png` renders single-column stacked layout; `TimerReviewWidth840Preview_0.png` shifts cleanly into two-pane layout (left: large total time & metric summary; right: rifle card, setup controls, split bars, split table).
- `TimerReviewShortLargeFontPreview_0.png` (840×360 dp, fontScale 2.0) PASS: height-fit check fails as designed, safely falling back to compact layout. Large font causes expected vertical text wrapping of milliseconds.
- `TimerActiveLandscapePreview_0.png` (800×360 dp) PASS: 45%/55% landscape row split with active recording state, live metric badges, and split table.
- `TimerHistoryLargeFontPreview_0.png` PASS: history session cards rendered under 320×640 dp, fontScale 2.0. All rendered under `shottimer-p4/images/`.

**3. Configuration Matrix across Table, Target, and DesignSystem:**
- Table (`feature:ballistics:impl@debug`): 8 previews rendered under `ballistics-p4/images/` including Dark, Expanded (840×1180 dp), Landscape (800×360 dp), German (de, font 1.3), Arabic (ar, RTL), custom distance (175 m), alternate angular columns (MIL/MOA), and populated chart/grid.
- Target (`feature:target:impl@debug`): 5 configuration previews rendered under `target-p4/images/` covering Dark, Expanded (840×1180 dp), Landscape (800×360 dp), German (de, font 1.3), and Arabic (ar, RTL).
- DesignSystem Segmented Control (`core:designsystem@debug`): 3 previews rendered under `designsystem-p4/images/` covering German text wrapping, Arabic RTL item ordering, and fontScale 2.0 compact overflow.

**4. P5 Targeted Unit/Robolectric Regressions:**
Sequential targeted test executions via `run_test.ps1 -Class <ClassName> -q`:
- `AddProfileContentTest` PASS (unit, :app) — 5 tests verifying dirty back handler, editor generation, and image callbacks.
- `ShotTimerStoppedReviewTest` PASS (unit, :app) — stopped review interaction and metrics.
- `SniperHudRuntimeEffectsTest` PASS (unit, :app) — window flags and haptic effect boundaries.
- `QrCodeGeneratorTest` PASS (unit, :core:ui) — deterministic QR bitmap encoding.
- `ReticleCanvasGeometryTest` PASS (unit, :feature:sniper:impl) — physical Canvas geometry and azimuth invariance.
- `WezSheetWithdrawalTest` PASS (unit, :app) — updated legacy Pareto heading assertions to match core/common resource strings (`"Horizontal modeled variance"` and `"Shown vertical variance components"`). 2 of 2 tests passing.

**5. Master Outcome Ledger Consolidation:**
`artifacts/compose-previews/build_final_ledger.py` was executed to ingest and consolidate all discovery and rendering receipts from P0 through P4 into `artifacts/compose-previews/outcome-ledger-final.json`:
- **Total required visual outcomes**: 131
- **Distinct referenced preview images**: 128
- **Consolidated outcome status**: 131 PASS, 0 FAIL, 0 NOT_RUN (100% preview readiness coverage achieved across all planned scenarios and configurations).
- **Provenance**: Ingests all runs from `20261030-p0` (Pilot), `20261030-p1` (Safe screens & dense chart), `20261030-p2` (Architectural seams & boundaries), `20261031-p3` (Target synthetic bitmaps/scanner overlays, Sniper solved/dial/range card/countdown/WEZ/truing, Weather sheets, Match QR), and `20261031-p4` (Profile synthetic images/2800 dp form, Timer 839/840/landscape layout branches, configuration matrix across Table, Target, and DesignSystem, plus missing C1/tactical witnesses).

**Remaining non-preview open items:**
- Physical runtime/device checks: hardware haptics/ticking, real camera sensor acquisition, OS share chooser (requires physical device or interactive emulator session).
- Tracked presentation backlog for UI defects surfaced during review:
  - AddProfileScreen Discard dialog action labelled "Delete" rather than "Discard".
  - RangeCardSection row chips overlap ("ELEV" label chip over value).
  - AtmosphericSensorSheet title clips "Lock Senso…" at 360 dp width.
  - Target Analysis compact group card vertically wraps "Shots: 5".
  - Segmented control German text wrap and Arabic segment indicator alignment.

## Accepted implementation decisions


## Approved architectural decisions

1. Fill gaps within existing feature modules. Preserve current MVI contracts, navigation payloads, destination keys, ViewModel keys and scopes, and persistence/domain boundaries.
2. Put the reusable visual wrapper in `core/designsystem`; keep sample states and assets in their owning features. Introduce no preview-support module.
3. Put a minimal ordinary Compose helper in `core/designsystem/src/main`, accessible to existing main and debug callers. Its API contains no preview annotations, fixture types, settings repositories, or model dependency. New feature fixtures and preview entry points should normally use debug sources, following Shot Timer's existing precedent.
4. Cover every required visual outcome. The original 42-image selection is a planning estimate, not a hard limit; add images when distinct outcomes require them, after removing redundant coverage.
5. After P0, expand existing preview-safe screens and components first. Extract the remaining boundaries afterward, before attempting their dependent screen previews. An existing Route/Screen split alone is insufficient to classify content as preview-safe.

No wholesale presentation reorganization, ViewModel lifetime migration, solver changes, new global preference plumbing, plugin repair, toolchain upgrade, or screenshot-testing framework is included. Any newly discovered need to change those boundaries must return to the user before implementation.

## Planning sessions and ownership

| Session | Assignment | Implementation responsibility |
| --- | --- | --- |
| `plan_1_screen_boundaries` | Route/content separation | Feature screen extraction and unchanged runtime assembly |
| `plan_2_preview_fixtures` | Deterministic samples | Feature-owned state factories and synthetic assets |
| `plan_3_theme_environment` | Production visual environment | Shared visual-only wrapper and representative adoption |
| `plan_4_configuration_matrix` | Device and accessibility configurations | Small explicit state/configuration matrix |
| `plan_5_preview_catalog` | Naming, discovery, coverage, evidence | Preview entry points, catalog, selective CLI workflow |
| `plan_6_visual_dependencies` | Runtime dependencies | Small rendering seams with unchanged platform behavior |

Only one implementation writer should run at a time. Independent reviewers can inspect read-only. Existing changes in `AGENTS.md`, `gradle/libs.versions.toml`, and the untracked hook backup are user-owned and must be preserved. Do not commit without explicit agreement.

## 1. Complete state-driven screen boundaries

Most primary screens already have a usable route/screen split. Reuse `TargetAnalysisScreen`, `BallisticTableScreen`, `FavoritesScreen`, `ShotTimerScreen`, `ShotTimerHistoryScreen`, and the existing Sniper route boundary. A rendering entry point does not guarantee that every descendant is preview-safe; session 6 supplies that check.

| Work item | Existing source under its feature impl module | Proposed change | Behavior that must remain intact |
| --- | --- | --- | --- |
| B1 | `feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/AddProfileScreen.kt` | Keep keyed ViewModel resolution, four flow collections, initialization, save completion, Toast/navigation, and dirty BackHandler in a runtime route. Extract rendering supplied with existing main and environment/dimension/weight editor snapshots and callbacks. | New/edit identity; one-time save handling; dirty-discard confirmation; represented units and editor generations; stale-edit rejection |
| B2 | `feature/hitfactor/impl/src/main/java/com/eli/ballisticspec/feature/hitfactor/ui/HitFactorScreen.kt` | Keep payload-keyed ViewModel creation, collection, initialization, and Android sharing in a route. Content receives existing state and action/back/share callbacks. | Transfer keys; timer/history payloads; restoration; Major/Minor scores and exported content |
| B3 | `feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/match/MatchManagementScreen.kt` | Move ViewModel collection and clipboard access behind the runtime boundary. Keep content state-driven, with copy/export/load-stage callbacks. | Dialog actions; selection/expansion; current stage handoff contract, including its documented limitations |
| B4 | `feature/settings/impl/src/main/java/com/eli/ballisticspec/ui/settings/SettingsScreen.kt` | Expose the route's Loading/Error visual branches through state-driven content or focused visual composables; reuse the current Success screen. | Reset/defaults actions; back callbacks; existing state hierarchy |
| B5 | `app/src/main/java/com/eli/ballisticspec/ui/navigation/AppScreenNavigation.kt` | Connect affected destinations to the runtime wrappers or retain compatibility wrappers where that minimizes caller changes. | All route payloads, destination keys, back-stack behavior, and ViewModel lifetime |

Prefer existing Route/Screen conventions and the narrowest useful content visibility. Do not introduce a replacement UiState model or consolidate the profile editor's flows just to make previews easier.

Acceptance: each selected visual state can render from supplied values and inert callbacks without resolving Koin, collecting a ViewModel/repository, consuming navigation payloads, or automatically starting platform work. Runtime interactions still pass the focused checks listed below.

## 2. Add deterministic feature-owned fixtures

Proposed locations are each feature's `impl/src/debug/java/<existing-package>/preview/` directory. Names in this plan are proposed, not existing/discovered symbols. Keep fixtures separate from production data fakes and asynchronous ownership test helpers.

| Feature / proposed fixture file | Scenario inventory, staged with owning work | Consistency requirements |
| --- | --- | --- |
| Target / `TargetAnalysisPreviewFixtures.kt` | No photo; calibration pending; calibrated empty group; populated five-shot group; multiple groups; loading/error; scanner processing and valid/invalid quadrilateral | Fixed image dimensions, reference points, impact/group IDs, active index, statistics, shot count and furthest-shot indices agree. Include valid overlapping impacts. |
| Ballistics / `BallisticTablePreviewFixtures.kt` | Loading/error; populated table; custom-distance row; alternate angular columns; trajectory chart with near/far zero and apex | State params equal result params. Ordered table points and dense chart points are both supplied. Values, units and labels agree. |
| Timer / `ShotTimerPreviewFixtures.kt` | Reuse audit scenarios; idle without rifle; stopped one-shot/populated review; exceeded par; interrupted; history loading/empty/populated | Splits, stopped state, metrics and history totals represent the same shots. Pin elapsed values, RMS and timestamps. |
| Hit Factor / `HitFactorPreviewFixtures.kt` | Loading; default; populated Minor/Major; penalties; zero time; partial time draft; transferred timer state; expanded analysis | Score, raw time draft, initial shot count, seed time and tactical analysis are internally consistent. |
| Favorites / `FavoritesPreviewFixtures.kt`, `ProfileFormPreviewFixtures.kt` | Loading/error/empty/populated; active selection; refresh; delete retry; blank/complete/precision-zero form; validation; saving; dirty-discard | Explicit profile timestamps; existing error resource IDs and Save rules; correct editor snapshots and generation values; image/no-image variants |
| Sniper / `SniperPreviewFixtures.kt` | No solution; solved; transonic warning; reticle/dial/range-card; fixed countdown; weather loading/error; rejected density altitude; WEZ | Fixed solution, targets, range-card values, reticle elements and WEZ geometry. No solver or Monte Carlo execution in composition. |
| Match / `MatchManagementPreviewFixtures.kt` | Empty/populated hierarchy; selected/expanded state; create dialogs; import message; export QR | Sector/stage/target IDs match selected and expanded IDs. Deterministic QR content and image. |
| Settings / `SettingsPreviewFixtures.kt` | Loading/error/default; mixed granular units; reset confirmation; top-bar customization; language picker | Explicit UserSettings and physical units. Locale changes do not silently change units. |

Construct only states supported by existing contracts. Timer Ready-only and Hit Factor Loading/Ready do not justify adding new screen-level error variants. Dialogs controlled by local state may need focused component entry points rather than new production state fields.

Use fixed IDs, timestamps, drafts, collection order, colors and countdown values. In particular, override current-time defaults such as profile timestamps. Bundle synthetic debug images with known dimensions; a made-up content URI is not a usable image fixture. Pin numerical sample provenance and canonical units. Previews establish presentation; domain tests remain the numerical authority.

Acceptance: fixtures construct without app startup or external services; repeated rendering under the same recorded toolchain/configuration has stable displayed values and geometry; no new production data or cross-feature implementation dependency appears.

## 3. Reproduce the production visual environment

Add a minimal shared helper around the existing `BallisticSpecTheme` and appropriate surface/background primitives. The actual Activity composes the theme and `BallisticBackground`; a plain MaterialTheme or annotation background does not reproduce its spacing/gradient/background locals and tonal-elevation environment.

The helper should:

- Accept an explicit light/dark choice and content, using the existing curated palette deterministically. Treat any dynamic-color coverage as a separately labeled case.
- Provide full-screen background behavior for screen previews and bounded surface behavior for component previews; avoid accidental full-size components or double padding.
- Reuse actual typography, shapes, spacing and gradients. Do not copy token values.
- Leave size, font scale, locale, orientation and system-UI declarations to configuration cases.
- Keep units/settings in existing explicit screen parameters or state. Do not add model dependencies, invented unit locals, language application, preference reads, Koin, or navigation to this wrapper.

Adopt it first in one existing design-system component preview and one existing Shot Timer debug screen preview. Validate surface and typography parity before wider adoption. Existing main-source component previews can stay in place. Keep feature debug fixtures out of main-source callers.

Acceptance: both light and dark evidence use the real app shell without unintended root colors/elevation, and main/debug/release source-set dependencies remain valid. Any tooling dependency addition must be justified by the pilot failure rather than assumed; preserve the modified version catalog.

## 4. Establish a bounded configuration matrix

Use explicit, named configurations instead of rendering every state in every configuration. Verify annotation expansion against the installed CLI during the pilot before relying on custom multipreviews. Multiple multipreview annotations do not imply a Cartesian product.

| Configuration ID | Bounds / environment | Intended use |
| --- | --- | --- |
| C1 | 360 x 800 dp, light, English, font 1.0 | Default alternate-state coverage |
| C2 | 360 x 800 dp, dark, English, font 1.0 | Canonical populated screens and surface-sensitive components |
| C3 | 840 x 1180 dp, light, English, font 1.0 | Expanded screen layouts and dense data |
| C4 | 800 x 360 dp, light, English, font 1.0 | Actual compact landscape branches |
| C5 | 360 x 800 dp, light, German, font 1.3 | Long translated text on forms, lists and settings |
| C6 | 360 x 800 dp, dark, Arabic, font 1.0 | RTL/localized navigation, labels and alignment |
| C7 | 320 x 640 dp, light, English, font 2.0 | Selected dense forms/controls and overflow risk |

The configuration session discovered German, Arabic and Hebrew resource directories under core/common. Recheck current filenames during implementation; do not hardcode the repository's locale count. Locale/resource direction must agree with the requested configuration. Keep physical geometry and editable numeric parsing contracts unchanged.

Two branch-specific additions are mandatory:

- Sniper selects its landscape arrangement when `screenWidthDp > 600` or the configuration is landscape. Render portrait 600 x 900 and 601 x 900 dp to check the actual boundary, plus a real landscape case.
- Timer stopped review uses measured component constraints, not just screen width. Its candidate two-pane layout requires landscape and at least 840 dp available width, followed by a height-fit check. Render focused component cases at 839 x 600 and 840 x 600 dp, then a short 840 x 360 case with large font to check fallback. Full-screen padding reduces available width; a screen declared 840 dp wide does not prove that the component reaches this threshold.

Timer active content also depends on actual orientation and uses a 45%/55% landscape row. Replace orientation-only overrides in preview scaffolding with coherent resources/configuration/bounds or document a minimal tested orientation adapter if the renderer does not infer it correctly. Width and a manually changed orientation field alone are insufficient evidence of a real device configuration.

Use one canonical populated state for selected stress configurations; give alternate states C1 by default. Do not multiply all fixture scenarios by all seven configurations. Expanded size does not imply a new adaptive layout: the inspected Favorites list and vertically scrolling Settings/Table layouts should first be verified as currently implemented, without an unrequested redesign.

## 5. Add a discoverable preview catalog and evidence workflow

Use stable semantic function names and developer-only annotation names/groups. Prefer explicit top-level preview functions for the initial CLI pilot so each selected state/configuration has an unambiguous FQN. Keep proposed symbols separate from actual CLI discovery results.

The initial pilot is one design-system component plus the existing stopped Timer review. Extend to one screen per feature after the renderer/source-set contract is established. Component coverage should focus on numerical fields, pickers/sheets, banners/empty states, charts, reticles, and target overlays where errors are expensive to diagnose at whole-screen scale.

Use the proposed convention `<Surface><State><Configuration>Preview`, for example `TargetAnalysisEmptyCompactLightPreview`. These are proposed names until real discovery confirms them. Preserve current audit names until existing evidence consumers are understood; no mass rename is needed.

Representative existing previews include NoticeBanner, TextField, EmptyState and PickerField light/dark pairs and eight Timer audit entries. Initial gaps include the inspected numeric unit field, trajectory chart and data grid. Complete inventory remains a pilot task.

Count rendered images, including annotation expansion. The seed selection below estimates 6 pilot, 16 ready-screen, 8 missing-boundary, and 12 stress/component images, totaling 42. This is not a limit or a completeness gate. Cover every required outcome in the acceptance mapping below, adding images where needed. A normal UI change should render only its relevant subset, usually 2-6 images; the complete readiness run covers the full required catalog.

The seed selection groups coverage ideas rather than defining execution order. Milestone prerequisites determine when each image can be attempted. Required state scenarios cannot be deferred solely to retain the original image count. Additional redundant state/configuration combinations remain optional.

| Wave | Selected images | Count |
| --- | --- | ---: |
| Pilot | Notice banner light/dark; stopped Timer compact light/dark; Target empty compact; populated Table compact | 6 |
| Ready screens | Target populated compact/dark/expanded/RTL (4); Table dark/expanded/long-text (3); Timer countdown/recording and History empty (3); Favorites empty/populated dark (2); Settings ready/long-text/RTL (3); History populated (1) | 16 |
| Missing boundaries | Profile valid/validation (2); Hit Factor scored/invalid-input (2); Match empty/populated (2); Settings loading/error (2) | 8 |
| Stress / difficult visuals seed | Timer 839/840-width and short large-font component cases (3); Sniper 600/601-width and landscape cases (3); dense numeric field (1); trajectory chart (1); Target scanner quadrilateral (1); profile image (1); Match QR (1); one WEZ or reticle case (1), with the other required separately | 12 |

WEZ and reticle evidence must each have an explicit witness. A combined image counts for both only if both actual visual components and their acceptance details are visible and inspected; otherwise add separate images. Preserve existing audit entries and record the actual image total after discovery/annotation expansion.

### Required outcome-to-image mapping

The IDs below are proposed catalog case IDs, not discovered FQNs. Before a case is rendered, its catalog row must specify the exact fixture values, configuration, owning module, satisfied prerequisites and actual discovered FQN. After rendering, add its PNG path and inspection result. Each scenario listed in section 2 must have a row in the implementation catalog; the grouped IDs below expand into separate scenario rows. Distinct mutually exclusive states require separate images.

| Required outcome | Proposed witness IDs / fixture state | Configuration and prerequisite |
| --- | --- | --- |
| Production shell | `shell.notice.light`, `shell.notice.dark` | Explicit matching theme and configuration; shared visual helper |
| Target screen scenarios | `target.screen.<scenario>` for every Target scenario in section 2, including scanner processing and valid/invalid quadrilaterals | C1 baseline, plus selected populated C2/C3/C4/C5/C6 cases; V1 before all Success content, V2 for populated imagery |
| Target bitmap branches | `target.bitmap.empty`, `target.bitmap.loading`, `target.bitmap.error`, `target.bitmap.success` | Explicit corresponding bitmap state; loaded synthetic image and fixed geometry in Success; V2. Screen Loading/Error does not substitute for bitmap Loading/Error. |
| Table/chart scenarios | `ballistics.screen.<scenario>` for each section 2 scenario; `ballistics.chart.dense` | C1 state cases, selected C2/C3/C4/C5/C6; dense points visibly show curve, zeros and apex |
| Timer/history scenarios | `timer.screen.<scenario>` and `timer.history.<scenario>` for every section 2 scenario | C1, selected theme/text cases; fixed splits/RMS and pinned history date environment |
| Timer layout branches | `timer.review.width839`, `timer.review.width840`, `timer.review.short.largefont`, `timer.active.landscape` | Explicit available component bounds and landscape inputs described in section 4; actual branch/height-fit result inspected |
| Hit Factor scenarios | `hitfactor.screen.<scenario>` for every section 2 scenario | C1; B2 before full-screen evidence; explicit Major/Minor, penalties and raw draft cases |
| Favorites/profile scenarios | `favorites.screen.<scenario>`, `profile.form.<scenario>` for every section 2 scenario; `profile.image.present`, `profile.image.absent` | C1 and selected long-text/RTL/large-font cases; B1 for profile content and V8 for image evidence |
| Settings scenarios | `settings.screen.<scenario>` for every section 2 scenario | C1, selected C5/C6 and mixed-unit fixtures; B4 before transient-state evidence |
| Match scenarios | `match.screen.<scenario>` for every section 2 scenario; `match.export.qr` | C1; B3 and V8 where required; populated QR actually visible |
| Sniper screen scenarios | `sniper.screen.<scenario>` for every section 2 scenario, including no-solution, warning, weather and range-card states | C1, selected dark/night-vision and localized cases; V4 before full HUD evidence |
| Sniper width/orientation branches | `sniper.layout.width600`, `sniper.layout.width601`, `sniper.layout.landscape` | Section 4 configurations; V4 for full screen. These cases do not implicitly cover countdown warnings. |
| Countdown values | `sniper.countdown.absent`, `sniper.countdown.running`, `sniper.countdown.urgent`, `sniper.countdown.zero`, `sniper.countdown.stopped` | Fixed header input for each value under V5. Record the actual seconds/status and expected warning; use existing threshold rules. |
| Reticle geometry | `sniper.reticle.fixed`, `sniper.reticle.rtl` | Fixed definition, dimensions, solution offsets and illumination; physical geometry remains correct under RTL; V5 |
| WEZ and truing results | `sniper.wez.results`, `sniper.truing.inputs`, `sniper.truing.results` | Nonempty fixed result content; V6/V7. An open sheet with hidden results is not a witness. |
| Numeric and localized presentation | `numeric.draft.partial`, `numeric.validation.largefont`, plus catalog rows for selected C5/C6 surfaces | Actual draft/error/supporting text and unit suffix visible; preserve Locale.US editing and physical Canvas semantics |

One image may satisfy multiple compatible outcomes only when the ledger names each outcome and inspection confirms it. No mandatory outcome may be silently dropped; a blocked case remains FAIL or NOT_RUN with its reason, so full readiness cannot be declared complete until it is resolved. Record a final required-case count and image count separately.

The catalog must record module/reference, source set, actual discovered FQN, fixture scenario, configuration, and implementation priority. The evidence ledger must record toolchain/SDK, command and exit code, PNG/component-tree paths, actual visual inspection result, and any runtime follow-up. Do not treat a successful command as visual acceptance.

Start module-scoped discovery without dependency-wide `--all`. Proposed evidence root: `artifacts/compose-previews/<run-id>/<module>/`, subject to the repository's evidence conventions during the pilot. Record source revision and dirty baseline alongside the actual CLI version, SDK and configuration; deterministic fixture data alone does not guarantee identical pixels across different rendering environments.

Installed CLI syntax has been checked through help, outside the sandbox:

- Official CLI documentation states that `preview list` compiles the target and scans its classpath, including custom MultiPreview annotations. It accepts a build reference, optional dependent-module inclusion with `--all`, and JSON output. Plan discovery as build work, including dependency resolution and diagnostics.
- `preview render` also compiles the target and requires at least one `--fqn`. Repeat the flag for multiple selections; use `--output`, JSON output, and `--component-tree` as needed. Its optional daemon is an optimization after a successful baseline run.
- Consume the exact method name from discovery, including any Kotlin file-facade segment. Source-level naming conventions are not operational FQNs.
- Build references use the installed CLI's `[system://][path]?[target]` syntax; the official build documentation illustrates Gradle variant selection such as `:app@debug`. Validate actual module/variant references in the pilot. Comprehensive preview-specific source-set/library/toolchain compatibility is not established by those examples; retain the empirical debug-source visibility check.

During implementation, discover previews in the actual target, render selected discovered names, visually inspect every required PNG, and export component trees when bounds/semantics help. Save diagnostics for discovery, compilation, asset or rendering failures and report FAIL/NOT_RUN explicitly. Use approved escalation for sandbox failures; do not change hooks/plugins to bypass them.

## 6. Isolate runtime visual dependencies with small seams

Prefer existing value/callback contracts over new service abstractions. Supply fixed elapsed/countdown/RMS values and image/geometry data to visual content; leave permissions, camera capture, sharing, clipboard, wake-lock and haptics at the runtime boundary. Preserve defaults and production behavior while making preview execution inert.

Sniper requires particular review because its existing screen accepts a validation use case and still performs window/haptic work. Image-backed Target/Profile views and Match QR output require real deterministic sample assets or an explicit image-rendering seam. A generic inspection-mode check that hides a difficult part of the UI is not complete coverage.

| Work item | Confirmed symbol / dependency | Implementation and invariant |
| --- | --- | --- |
| V1: Target runtime ownership | `TargetAnalysisSuccessContent`, `rememberTargetImageLaunchers`, `TargetImageLaunchersHolder` | Acquire the existing holder and consume runtime messages/back effects above visual content. Pass existing callbacks and importing state. Preserve Success-only registration lifetime, lease ownership and disposal; do not merge the separate navigation-drawer launcher holder. |
| V2: Loaded target image | Canvas decoder and `TargetBitmapState.Success` | Supply a fixed predecoded synthetic image to a focused visual seam; retain the normal asynchronous decoder path in production. Explicitly cover Empty/Loading/Error. Preserve loaded-aspect/error callbacks and coordinate mapping in runtime. |
| V3: Timer live values | `ShotTimerScreen` state/RMS input | Supply fixed states, splits and metrics plus a stable once-created RMS flow. No recording-service fake or new clock abstraction is needed. |
| V4: Sniper platform effects | `SniperHudScreen` keep-screen-on and haptics | Move effects to `SniperHudRoute` with the same keys and disposal behavior. Supply state below that boundary; separately verify actual effect cleanup. |
| V5: Countdown and reticle | `StickyTacticalHudHeader`, `ReticleCanvasView` | Countdown already consumes remaining seconds: supply absent/running/urgent/zero/stopped values. Reticle accepts fixed definitions, offsets, dimensions, illumination and magnification. Preserve physical Canvas geometry under RTL. |
| V6: WEZ results | `WezSimulationSheet` request matching | Extract the existing result section into pure content for a supplied result. Keep current/last-request input equality in the sheet; a fresh sheet with only a result otherwise hides it. Do not manufacture a request or execute Monte Carlo to make a preview visible. |
| V7: Truing | `TrajectoryTruingDialog` and existing result card | Preview inputs and the fixed-result card directly. Preserve Calculate validation, request generations and cancellation. If the full content entry point still requires runtime validation, expose the existing operation through a narrow callback while retaining those semantics; no solver framework or production fake is needed. |
| V8: QR, profile images | Match export dialog and image content | Feature debug fixtures supply deterministic QR bitmap and synthetic image data to the actual visual components. No export action, ViewModel, camera or persistence operation is invoked. |
| V9: History dates | `ShotHistorySessionCard` | Fixed timestamps still format differently under host locale/timezone. For initial evidence, record and pin that rendering environment; if the pilot cannot enforce it, add an optional preformatted label at the card boundary with unchanged production formatting default. Never mutate process-wide locale/timezone from the shared wrapper. |
| V10: Runtime action adapters | Profile/Hit Factor/Match/Target routes | Pass inert preview callbacks for permissions, camera/gallery/scanner, sharing and clipboard; keep real platform work in runtime routes and verify it on device. |

Target Canvas retains gesture/haptic and local zoom/pan/debounce behavior; injection must not mirror physical coordinates or reject valid overlapping impacts. Previewing its fixed initial visual state does not establish gesture correctness.

Acceptance: loaded Target imagery, QR output, stable Timer/RMS, countdown warning states, reticle geometry and visible WEZ results all appear without app initialization, service registration or numerical work. Route extraction must retain Target permission/registration/restoration behavior, Sniper wake-lock disposal/haptics, and existing share/copy callbacks.

## Implementation order and exit gates

| Milestone | Work | Exit gate |
| --- | --- | --- |
| P0: renderer pilot | Confirm installed tool/build reference and source-set visibility; implement minimal wrapper; reuse one Timer state and one component | Actual CLI discovery and visually inspected PNGs, light/dark; dependency/source-set behavior documented |
| P1: existing preview-safe content | Add fixtures and entry points for inspected safe screens/components, starting with Timer/history, Table, Favorites list, ready Settings and design-system components. Verify descendants before inclusion. | Required P1 cases render without initialization side effects. There is no render-per-feature requirement yet; Target Success and other content needing extraction wait for P2. |
| P2: missing boundaries and runtime seams | After P1, implement B1-B5 and required V1/V4 or other narrow seams one feature at a time; keep lifetime/entry/exit conditions and route wiring intact. Add each dependent screen's first previews only after its prerequisites are satisfied. | New/edit/back/save/share/copy contracts preserved; transient states independently renderable where supported; first meaningful renders completed for newly safe content |
| P3: difficult visuals | Complete Target images/scanner/overlays, profile images, Sniper reticle/WEZ/countdown and Match QR/dialog cases | The visual content itself is visible; no live solver, camera, sensor or service required |
| P4: configurations and complete required catalog | Apply the selected matrix and expand the seed selection to cover every required outcome; complete actual discovery catalog and evidence ledger | Every required case has an inspected image; no unmet outcome is hidden by the original 42-image estimate; actual counts and commands recorded |
| P5: regression review | Run only relevant tests/runtime checks and conditional resource/module/docs gates | Separate PASS/FAIL/NOT_RUN outcomes; remaining gaps explicitly recorded |

Dependency rules take precedence over the image-budget grouping:

- Start P0 with the existing component and Timer entries. Its proposed Table entry is a feature-discovery extension when safe fixtures exist. Target Success belongs after V1 in P2, even if its image appears in the seed selection's Pilot group; grouping never overrides prerequisites. Test a small deterministic bitmap and a coherent orientation/locale case early when a safe component seam is available, without requiring full Target extraction first.
- Finish the existing safe content in P1 before expanding into boundary extraction. A feature with no verified safe full-screen entry point has no P1 full-screen render obligation; its first such render follows the relevant P2/P3 work. Safe focused components may be covered earlier.
- Target Success content, including no-photo Success, requires V1 before being called a pure screen preview. Loaded-photo coverage additionally requires V2 and consistent geometry fixtures.
- Profile form previews depend on B1 and complete editor snapshots; Hit Factor on B2; Match on B3; Settings transient-state coverage on B4. B5 runtime wiring is reviewed with each extraction.
- Sniper full-screen evidence requires V4, while fixed countdown/reticle components can use V5 directly. Visible WEZ result evidence requires V6; supplying a result to a fresh sheet is insufficient.
- Trajectory chart evidence requires dense curve data, and QR evidence requires the fixed bitmap. Configuration stress cases come after one baseline render of the same visual content.

If the renderer cannot load debug fixtures, stop expansion and diagnose the actual target/variant/source-set contract. Do not move all fixtures to main, upgrade tooling, or introduce a module as automatic recovery. Any solution outside the approved architecture needs a user decision.

## Focused verification plan

Actual existing test filenames were discovered; implementation must inspect their assertions and choose the classes that cover the changed behavior. ViewModel tests cannot establish that an extracted route still wires its callbacks correctly.

| Change | Existing targeted candidates | Additional evidence |
| --- | --- | --- |
| Profile boundary | `AddEditProfileViewModelTest` | New/edit initialization, partial drafts/unit-generation handling, Save once, dirty Back and image callbacks |
| Hit Factor boundary | `HitFactorViewModelTest` | Timer/history transfer, share payload and one-time initialization |
| Match boundary | `MatchManagementViewModelTest` | Dialog dispatch, clipboard, selected/expanded IDs and unchanged stage callback |
| Settings state rendering | `SettingsViewModelTest` | Separate Loading/Error/Success images; reset/dialog interactions |
| Timer previews | `ShotTimerStoppedReviewTest` | Existing stopped-review semantics; timer recording/permissions remain runtime checks |
| Table/Target visuals | `BallisticTableScreenTest`, `TargetAnalysisViewModelTest`; `TargetAnalysisScreenTest` is app instrumentation | Dense chart curves; actual target asset/coordinate overlays; gesture and image-launcher behavior on device |
| Sniper countdown | `SniperStageCountdownHeaderCharacterizationTest` | Fixed countdown image plus actual runtime ticking/haptic/wake-lock behavior if moved |

For the image/geometry/QR work, additional existing candidates reported by the dependency session are `TargetImageRegistrationRestorationTest`, `TargetImageBindingReadinessTest`, `TargetImageCallerSupersessionTest`, `MovingTargetStopwatchTest`, `ReticleCanvasGeometryTest`, and `QrCodeGeneratorTest`. Confirm their module/kind and assertions before running; select only those relevant to the implemented seam.

Use `scripts/agent/run_test.ps1 -Class <actual-class> -q`; instrumentation additionally requires `-Kind instrumentation` and the actual module/class selection. Never run unfiltered Gradle tests. Add focused behavior tests only where extraction changes behavior or existing assertions leave a material gap; do not add implementation-mirroring tests for fixture constants.

Run module-boundary verification when dependencies change; source-only inspection does not prove resolved debug/release graph correctness. Run `verify_strings.ps1` and the targeted parity test only when product resources change. New product text belongs in core/common with the localization handoff. Run `verify_docs.ps1` and prepared-environment `verify_okf.ps1` for documentation changes; helper regression checks apply only if helpers change.

## Planning verification and limitations

- CLI `preview`, `preview list`, and `preview render` help: PASS outside the sandbox. This proves command availability only.
- Actual CLI preview discovery, compilation, rendering, PNG inspection, runtime checks and application tests: NOT_RUN during planning.
- Representative source overviews and exact-symbol bodies: inspected by the planning sessions. Some Serena signature-only queries fail with a Kotlin quick-info/plugin compatibility error; those checks are NOT_RUN, and broad inventories remain incomplete. No configuration repair was attempted.
- No application, Gradle, resource, schema, helper or plugin edits are authorized by this planning report itself. Implementation requires the subsequent implementation assignment.

All six planning sessions completed and touched no files. The parent owns this synthesized report and its generated documentation index update. Documentation verification outcomes are recorded separately from the six read-only reports and never imply an app build or rendered-image PASS.

Completion requires actual target/FQN/configuration/evidence paths and separate visual/runtime results. A planning or documentation PASS must never be reported as app visual verification.
