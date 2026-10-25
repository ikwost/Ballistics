# Antigravity: Validate the Newly Minified Release

## Assignment

Build and validate the release artifact after Codex enabled R8 minification and resource shrinking. Previous unminified smoke results do not validate this new artifact. Antigravity owns all builds, analyzer execution, device tests, localization/image observations, and routine evidence work. Codex owns production fixes.

Use exclusive writer/Gradle ownership. Read `AGENTS.md`, `docs/agent-workflows.md`, `.agents/subagents/qa-inspector.md`, and applicable feature skills. Preserve the dirty worktree. Keep production sources, resources, Gradle configuration, schemas and ProGuard rules read-only. No commits, resets, cache deletion, `clean`, ARTEMIS, uploads, signing-key creation or store publication.

## Implementation checkpoint

The only implementation change in this phase is in `app/build.gradle.kts`:

```diff
-            isMinifyEnabled = false
+            isMinifyEnabled = true
+            isShrinkResources = true
```

- File before SHA-256: `3671FF56F58ECA0FA0DA76FF32FC9AEF45AE0606B2BC8C4D1E2B515EEA5B6ACF`
- File after SHA-256: `DCC2D46045DA83E00857193098DC8DC148CAC1D1360CA99C57CE000751BBFE65`
- Implementation packet: `C:\Users\ikwos\AppData\Local\Temp\release-shrinking-medium-20261024T205002923502Z`
- Existing rules, dependencies, optimized default ProGuard configuration and debug signing were retained.
- Current catalog at planning: AGP 9.4.1, Kotlin 2.4.20. Discover actual versions instead of copying older package metadata.
- Production signing is a separate future assignment. This build remains debug-signed and must not be described as production-ready.
- Builds, analyzer and device validation were NOT_RUN by Codex.
- The source scan predates this configuration edit and is no longer a freshness claim for the new state. Final republication is held until parent review.

## Phase 1: Baseline and exact build

1. Capture source/config hashes, HEAD, raw status, index/staged state and actual tool versions externally. Status-line counts alone do not prove preservation.
2. Verify the implementation checkpoint hash. On differences, report them before extending checkpoint claims.
3. Build sequentially from the repository root:

```powershell
& .\gradlew.bat :app:assembleRelease
```

4. Archive complete output, timestamps and native exit separately. Confirm actual `minifyReleaseWithR8` and resource-shrinking work, distinguishing execution from UP-TO-DATE/cache reuse. Existing incremental caches are allowed; do not force a clean build.
5. Capture the actual APK location, metadata, certificate identity, length and SHA-256. Preserve mapping, merged R8 configuration, missing-rule diagnostics and shrinking reports where generated. Reports may be absent: state that honestly.
6. If R8 reports missing classes or fails, stop and send Codex the exact actionable error and generated suggestions. Do not paste suggested rules automatically, add blanket keeps/dontwarn, disable shrinking, or change dependencies to force success.

## Phase 2: Analyzer evidence

The installed R8 skill recommends `:app:analyzeReleaseR8Config` for AGP 9.3+. Run the task if available and capture its actual result:

```powershell
& .\gradlew.bat :app:analyzeReleaseR8Config
```

Preserve `app/build/reports/r8/r8-config-analyzer-release.pb` if generated. Inspect actual task outputs rather than inventing metrics.

The skill's referenced `convert_pb_to_json.py` and `analyze.py` were not found at `C:\Users\ikwos\.codex\skills\r8-analyzer\scripts` during planning. Discover a provisioned supported converter if available; otherwise mark conversion/quantitative scoring BLOCKED with that reason. Do not download/install dependencies automatically or present manual observations as generated analyzer scores. Keep external analysis outputs outside the checkout.

Existing obsolete application/Koin package rules and broad Room/navigation keeps were deliberately retained for first-artifact validation. Report analyzer findings; leave rule cleanup to a separate Codex implementation patch.

## Phase 3: Exact install and critical smoke checks

Use explicit device serials and the new artifact. Prefer available API 33 and the newest provisioned tier. Record oldest API 26/28 as NOT_RUN if images remain unavailable; do not install images automatically.

Archive real install output/exits and raw device `pm path` and installed APK `sha256sum` output per device. Do not replace those captures with a JSON assertion. Separate host and installed identity. Do not uninstall or clear unrelated data to bypass install failures.

Prioritize minification-sensitive boundaries:

| Boundary | Required observation |
| --- | --- |
| Startup / Koin | Cold startup without crash; resolve every feature destination and representative actions; capture relevant crash/logcat evidence. |
| Navigation serialization | Canonical routes, aliases and invalid cold/warm behavior; saved navigation and restart behavior, qualified to what is actually observed. |
| Settings serialization | Change a unit preference, restart, and verify restoration. Restore original settings. |
| Room / profiles | Create disposable profile, save, reopen after restart, delete. Distinguish UI retention from direct database inspection. |
| Match serialization | Create disposable match/stage/target, test invalid numeric recovery, export, paste actual payload, import and compare relevant structure/fields. Preserve raw payload or exact byte/hash evidence externally, then clean up. Opening an export dialog alone is insufficient. |
| Weather decoding | Exercise real JSON decoding if network permits. Capture actual success/error path; a network failure or an opened weather dialog does not prove decoding. |
| Ballistic input | Sequential 2800. draft entry, metric/imperial round trip, preset recovery and coherent recomputation. |
| WEZ | Complete a simulation and inspect results, without claiming scientific correctness. Opening the tools sheet alone is insufficient. |
| Shot timer | Start/stop; notification denial on API 33+; microphone denial/rationale/settings recovery and sensitivity lifecycle where feasible. Recording intentionally continues across Home/navigation until explicit stop/failure. |
| Images / resources | Camera cancel/capture/removal and profile-photo save/reopen/delete; representative localized/RTL and large-font screens. Do not claim file/handle cleanup without supporting evidence. |
| Lifecycle | Genuine background OS process kill with before/after PID and re-entry observations where possible. `force-stop` plus cold restart is a separate case, not equivalent evidence. |

Record PASS/FAIL/BLOCKED/NOT_RUN per case and API. Broad coverage on one API does not establish the same coverage on another. Preserve original failures and record retries separately. Use current filtered inspection for actions; never guess coordinates or present one-finger input as pinch.

Do not claim native linguistic review, physical hardware validation, complete accessibility coverage, or numerical accuracy from these checks. Add long-label/TalkBack checks only with clear evidence boundaries; audible TTS and visual focus are separate.

## Phase 4: Triage and external delivery

- Return production/configuration failures to Codex with artifact identity, exact reproduction, expected/actual behavior and focused logs. No production repair is authorized here.
- Limit one hypothesis to three attempts. Do not repeat supported cases merely to eliminate honest qualifications.
- Restore device locale/font scale, stop audio, and delete only disposable test data. Record cleanup limits.
- Compare baseline versus final source hashes, index and raw Git state read-only. Explain differences; never restore files automatically.
- Create a timestamped external directory/ZIP with summary, baseline/final pins, build/analyzer ledger, per-device case ledger, raw logs, screenshots/layouts, defect report, and a byte-length/SHA-256 manifest excluding itself. Pin the ZIP separately.
- Release writer and Gradle ownership explicitly.

## Final publication hold

Do not update repository docs or publish the source scan in this validation assignment. Return results for Codex HIGH review first. After any required production repairs and final documentation writes, Antigravity will receive a separate final publication assignment. Preserve REVIEW routes, historical failures/skips, PROVISIONAL_AI and human/hardware NOT_RUN qualifications.

```text
### [AGENT_HANDSHAKE_RESPONSE]
Agent: Antigravity / qa-inspector
Status: COMPLETED | INCOMPLETE | BLOCKED
Attempts: actual number
Files Touched: none in repository; external evidence paths
Verification: actual build/task/case -> PASS (0) | FAIL (actual code) | BLOCKED | NOT_RUN (reason)
Summary: optimized artifact identity, execution/coverage limits, defects, package path/hash, ownership release
```
