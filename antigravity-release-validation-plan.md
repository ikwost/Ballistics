# Antigravity: Release Configuration and Device Validation

## Objective

Validate the existing release variant and exercise its main workflows on available supported Android versions. Return concrete defects to Codex. This is validation, not authorization to publish the app or change build/security configuration.

## Confirmed starting configuration

At plan creation, `app/build.gradle.kts` declares:

- Minimum SDK 26; compile and target SDK 37.
- Release `isMinifyEnabled = false`.
- Release signing uses the debug signing configuration.

Therefore the current release variant does **not** exercise R8 shrinking and is **not production-signed**. A successful release build must not be described as R8 validation or production readiness. Reconfirm these values at intake; report any intervening changes.

## Ownership and constraints

- Read `AGENTS.md`, `docs/agent-workflows.md`, and `.agents/subagents/qa-inspector.md`. Read applicable feature skills before inspecting their workflows.
- Antigravity owns routine builds, emulator/device tests, screenshots, localization observations, and external evidence packaging for this assignment.
- Keep application sources, resources, Gradle configuration, manifests, ProGuard rules, and schemas read-only. Codex owns production repairs and any future R8/signing implementation.
- Obtain exclusive writer/Gradle ownership; preserve the dirty worktree. No commits, resets, whole-file restores, clean builds, cache deletion, ARTEMIS, uploads, or store publication.
- Store all logs, screenshots, scripts, ledgers, and packages outside the checkout. Do not edit repository documentation or regenerate the accepted source scan for this validation-only task. If repository state changes unexpectedly, report it; do not conceal it.
- Never expose signing secrets, generate a production keystore, or alter signing credentials.

## Phase 1: Establish provenance and capabilities

1. Capture HEAD, status, diff summaries, index state, and relevant source/config hashes externally. Record the previously accepted source-scan pair hashes for reference; do not execute the scanner.
2. Record JDK, Gradle wrapper, SDK tools, available devices/emulators, actual API levels, system images, ABIs, display dimensions, and locale/font scale.
3. Inspect actual release build configuration and existing ProGuard rules without editing them. Record minification/resource-shrinking/signing/debuggable settings separately; do not infer one from the build type name.
4. Inventory available SDK images before planning device runs. Prefer API 26 or 28 for the oldest-version tier, API 33 for the notification-permission tier, and the newest available supported image for the current tier. Identify API 37 preview images explicitly.
5. Use existing provisioned tools/images. Mark missing tiers NOT_RUN with reasons; do not silently substitute the same emulator for multiple API tiers or install new prerequisites automatically.

## Phase 2: Build the configured release variant

From the repository root, run sequentially under exclusive Gradle ownership:

```powershell
& .\gradlew.bat :app:assembleRelease
# Capture the native exit code immediately and separately.
```

1. Preserve complete stdout/stderr, command, start/end times, and exit code. Do not use `clean`, disable checks, suppress warnings, or change build flags to force a pass.
2. If the build fails, capture the first actionable error and relevant context, classify environment versus project failure where supported, and return the defect to Codex. Do not mutate production files.
3. Locate the actual generated artifact from build outputs/metadata rather than assuming an APK filename. Pin its length and SHA-256, version, package, minimum/target SDK, debuggable state, and certificate identity using provisioned inspection tools.
4. Record all warnings with qualified causes. Preserve existing Koin/D8 warning qualifications unless new evidence resolves them.
5. Report R8 execution as NOT_RUN when minification remains disabled. Do not temporarily enable minification or claim ProGuard-file presence proves shrinking ran.
6. An AAB build is optional only if needed to answer a specific packaging question. It does not establish installability, Play acceptance, or production signing.

## Phase 3: Install with exact artifact linkage

1. Select each target by explicit serial. Use dedicated disposable test devices where available; preserve unrelated device data.
2. Install the exact release artifact without uninstalling or clearing app storage. If signature/version incompatibility blocks installation, report it and use a separate disposable device if available; do not remove an existing installation automatically.
3. Archive actual install command/output and native exit. Capture raw device `pm path` output and SHA-256 of the installed base APK. For split packages, identify and pin the relevant installed set; do not claim monolithic byte identity incorrectly.
4. Capture build fingerprint, actual API/ABI, package metadata and timestamps. Separate host artifact hash verification from installed-device identity.

## Phase 4: Supported-version smoke matrix

Run the cases below per available API tier. Record each result separately as PASS, FAIL, BLOCKED, or NOT_RUN. A screenshot establishes an observed state; action/lifecycle claims require an action trace and subsequent observations.

| Area | Checks |
| --- | --- |
| Startup and navigation | Cold launch; all canonical deep links; supported aliases; warm delivery; representative invalid URI cold fallback and warm ignore. Use route-specific selectors and wait for a rendered destination. |
| Ballistic table | Enter 2800 fps character by character, retain trailing decimal draft, switch metric and back, verify approximately 853 m/s then 2800 fps; recover via preset. These are regression checks, not solver certification. |
| Sniper HUD | Render a calculation; switch targets; open reticle, weather/tools and WEZ surfaces; complete one WEZ run and check coherent displayed state without claiming scientific accuracy. |
| Match management | Create disposable match/stage/target; test invalid numeric recovery; export; paste into import and validate payload round trip where capture permits; delete all created test data. |
| Shot timer | Microphone allow/deny/rationale/settings recovery; notification denial on API 33+ must not block audio. Start/stop and sensitivity lifecycle. Existing active recording intentionally continues across Home and in-app navigation until explicit stop/failure. Never classify that continuity alone as a defect. |
| Hit factor | Enter a known scoring example, verify display, rotate and return. Distinguish restored route payload from unsaved-draft persistence. |
| Profiles and settings | Save/reopen/delete disposable profile; change units and verify synchronized presentation; check state after restart. Do not equate UI retention with direct on-disk database inspection. |
| Images | Camera cancel, capture, target controls/removal, profile photo save/reopen/delete. Record actual file cleanup evidence where accessible; otherwise qualify cleanup as unverified. |
| Accessibility and layout | Representative English, Hebrew RTL and one long-label locale; font scales 1.3 and 2.0; portrait/landscape. Confirm physical reticle/wind axes remain unmirrored. TalkBack visual focus and audible speech are separate checks. |
| Lifecycle | Rotation, Home/return, cold restart; one genuine background process kill with before/after PIDs. Separate supported saved-state behavior from unverified unsaved drafts. |

Use filtered UI inspection and coordinates derived from current evidence. Never guess coordinates or present one-finger input as a multipointer pinch. Mark unavailable camera/scanner/services/audio/peripherals explicitly. Stop recording and restore device settings at completion.

Prioritize startup, navigation, table editing, timer permissions, and persistence in the oldest available tier. If time or tooling limits prevent the full matrix, report exact unexecuted cases rather than extrapolating from the newest API.

## Phase 5: Triage and implementation handoff

For each failure provide:

- Case ID, API/device, artifact hash and initial state.
- Exact actions, expected contract, observed behavior, reproduction count, and timestamps.
- Focused logcat/stack trace, screenshots/layouts, and relevant configuration/source pointers.
- Severity based on actual user impact and distinction between app failure, test classification error, and environment limitation.

Return concrete source/configuration defects to Codex. Do not apply fixes. Preserve failed observations even if a later targeted retry passes. Limit a single hypothesis to three attempts.

Create separate follow-up recommendations for enabling R8 and configuring production signing. These are known configuration tasks, not failures of the current unminified debug-signed release build. Do not assert that release validation is complete for a future configuration that has not been built and tested.

## Phase 6: External delivery and release ownership

Create a timestamped external package containing:

- `summary.md`: qualified outcome, build configuration, tested API matrix, defects and outstanding release prerequisites.
- `baseline.json`: source/config/Git pins and tool/device metadata.
- `build-ledger.csv`: actual build commands, timestamps, exits and artifact pins.
- `device-cases.csv`: individual cases, device/API, result and evidence references.
- Raw build/install/device-path/device-hash logs, relevant logcats, screenshots and layouts.
- `defects.md`: bounded Codex implementation requests, or no defects identified in the executed cases.
- A file manifest of SHA-256 and byte lengths, excluding itself, plus external ZIP path/length/SHA-256.
- Read-only final comparison of baseline source/index/status; explain differences without restoring files or republishing the scan.
- Explicit writer and Gradle ownership release.

Do not claim native linguistic approval, physical BLE/acoustic/optical validation, scientific correctness, R8 coverage, production signing, or release approval beyond actual evidence.

## Completion block

```text
### [AGENT_HANDSHAKE_RESPONSE]
Agent: Antigravity / qa-inspector
Status: COMPLETED | INCOMPLETE | BLOCKED
Attempts: actual number
Files Touched: none in repository; external evidence paths
Verification: actual command/case -> PASS (0) | FAIL (actual code) | BLOCKED | NOT_RUN (reason)
Summary: configured release build result, API coverage, R8/signing limitations, defects, package path/hash, ownership release
```

Completion means the assigned validation has truthful accounting. It does not require inventing coverage for unavailable devices or changing the production configuration.
