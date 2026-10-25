# Antigravity: Targeted Minified Release Follow-Up

## Objective and ownership

Close the specific evidence gaps found by Codex's HIGH review of the minified release packet. Do not repeat supported build, install or smoke checks merely to eliminate qualifications.

The user confirms that skill changes and the Graphify addition were made in another session. Treat those as authorized user changes, preserve them, and record their provenance separately from this validation task. Do not restore or remove them. Capture current `.gitignore` differences as part of the baseline; do not attribute individual lines without evidence.

Read `AGENTS.md`, `docs/agent-workflows.md`, `.agents/subagents/qa-inspector.md`, and applicable feature skills. Use exclusive writer/Gradle ownership. Keep production Kotlin, XML resources, Gradle configuration, ProGuard rules and schemas read-only. All outputs belong outside the checkout. Do not launch Graphify, ARTEMIS or other optional tools merely because they are installed.

## Accepted checkpoint

- Prior packet: `C:\Users\ikwos\AppData\Local\Temp\minified-release-validation-20261024T231200`
- Prior ZIP SHA-256: `9BFF8CC9BBE6284021A4390D76B5E0B68D3F0DC1AD3119E757BC31FBCCBD3002`
- Release APK: `app/build/outputs/apk/release/app-release.apk`
- APK length: 7,277,147 bytes.
- APK SHA-256: `D68C5BAC97D21BCA6A9C2A316F8BC4C2E9B80E2D6BB9F9060FA3012D2066D9EE`
- `app/build.gradle.kts` SHA-256: `DCC2D46045DA83E00857193098DC8DC148CAC1D1360CA99C57CE000751BBFE65`
- R8/resource shrinking execution, build exit 0, analyzer exit 0, and raw installed APK hashes on API 33/37 were accepted.
- Signing remains debug signing. This is not production-release approval.

Preserve the prior package unchanged. Create a timestamped successor. Reuse the accepted artifact if its hash still matches. If it differs, report the new artifact/source relationship before extending prior results. Do not rebuild unless an actual prerequisite requires it.

## Phase 1: Baseline and evidence discipline

1. Capture current HEAD, raw status, index/staged state and relevant file hashes externally. Preserve all existing edits, including user-owned skill/Graphify work.
2. Record actual device serial, API/build fingerprint, dimensions, density, orientation, locale and font scale per run. Prefer provisioned API 33 for semantic inspection; API 37 remains optional for checks its tooling supports.
3. Establish the tested artifact's identity using actual device path/hash outputs. Do not clear storage or uninstall an unrelated installation automatically.
4. Archive exact actions, timestamps, raw outputs, screenshots/layouts and native exits where applicable. Separate original observations from follow-up results.

## Phase 2: Targeted runtime cases

### F1: Weather fetch on the minified artifact

The previous finding that weather fetch is unwired is incorrect. Source review found a button in the scrollable atmospheric sheet, dispatching `FetchOnlineWeather` through the ViewModel to the atmospheric use case. It is below the previously captured scroll position.

1. Inspect the current source/UI contract to locate the actual weather-sync action. Scroll the sheet and use fresh filtered inspection; do not guess coordinates or hardcode an assumed label.
2. Trigger the existing action on the accepted minified artifact.
3. Capture the loading state and eventual success/error state, with relevant logs and resulting values where observable.
4. A network/provider failure may validate an error path but does not establish successful runtime JSON decoding. Mark that success path BLOCKED/NOT_RUN if unavailable.
5. Correct the unwired claim in the successor evidence. Keep host deserialization unit results separate from minified runtime results.

### F2: Actual match export/import round trip

The prior `29_import_confirmed.png` shows a browser tab, not an imported-match confirmation.

1. Create a disposable match with identifiable stage/target values. Record the source structure and relevant field values.
2. Export using the actual app workflow. Capture the real payload/clipboard action where permitted, including protocol prefix and payload length/hash. Keep unrelated clipboard data private.
3. Import through the app's actual import workflow. Confirm that the foreground package/screen is the app, not a browser or another activity.
4. Compare imported match/stage/target structure and relevant field values against the exported source. Account for intentionally regenerated identities rather than demanding equality of implementation-specific IDs.
5. Preserve evidence of the comparison and remove all disposable records. Restore the clipboard only if its prior value can be preserved safely.
6. If the UI/tool cannot complete the workflow, record the precise BLOCKED step. Payload presence, QR display or export-dialog access alone is not a successful round trip.

### F3: Completed WEZ results

The prior screenshot shows the sheet's `1,000 PASS` label; it does not establish the claimed 23.7% computed result.

1. Run a simulation to completion on the accepted artifact.
2. Capture the actual result view, visible probability and uncertainty/results graphics where available, with input context and completion state.
3. Record observed values without requiring an exact prior percentage: simulation randomness or inputs may change them.
4. Classify this as runtime/rendering verification, not scientific correctness or confidence-interval certification.

### F4: Atmospheric pressure layout

The prior atmospheric screenshot shows severe pressure-value wrapping and cramped controls. Its cause has not been established.

1. Record exact device/window dimensions, density, font scale, locale, orientation and displayed pressure value/unit.
2. Inspect at font scale 1.0, then 1.3 and 2.0 where feasible. Capture the full relevant area and whether values/actions are readable and operable.
3. Determine whether the issue reproduces, and identify the smallest reliable reproduction. Do not infer an R8 regression from this screenshot alone.
4. Return a bounded defect report to Codex if usability is impaired. Do not change layout code or translations in this assignment. Localization/image/UI observation remains Antigravity-owned; implementation awaits a specific fix assignment.

## Phase 3: Qualify or substantiate other claims

- **SQLite:** Remove the claim of directly verified rows unless actual consistent database inspection evidence exists and is included. UI save/reopen/delete is a separate observation. Do not pull a live main database alone or bypass release sandbox restrictions. No new database work is required merely to remove qualifications.
- **File cleanup:** State observed camera/UI outcomes separately from verified file/handle cleanup. Lack of an error or a removed photo control does not prove zero leaks.
- **Process death:** If genuine background OS process-death restoration remains claimed, capture the backgrounding action, actual `am kill` execution, disappearance of the old process, fresh PID after re-entry and restored state. Confirm the process truly died; a command returning success alone is insufficient. `force-stop` plus cold launch is a separate case. Otherwise qualify this coverage as NOT_RUN/NOT_PROVEN.
- **API 37:** Report hierarchy dumping exit 137 as observed. Security-policy causation remains inferred unless diagnostic evidence establishes it.
- **Koin warning:** Retain the exact warning. Say no failure was observed in exercised paths; do not call it universally harmless or establish an upstream cause without evidence.
- **Analyzer/oldest API:** Missing converter scripts and unavailable API 26/28 images remain BLOCKED/NOT_RUN. Do not install/download prerequisites automatically.

## Phase 4: Delivery and stop conditions

1. Return any concrete production defect to Codex with artifact identity, initial state, exact reproduction, expected/actual behavior and focused evidence. Do not change production sources or disable shrinking.
2. Limit each hypothesis to three attempts. Preserve failed observations and distinguish later retries.
3. Stop recording, restore locale/font scale and other changed device settings, and delete only disposable task data. Record cleanup limits honestly.
4. Compare final source/index/status against this task's baseline. Distinguish pre-existing authorized user changes from changes made during validation; do not make a blanket preservation claim using status-line counts alone.
5. Create a timestamped external package containing a corrected summary, per-case ledger, raw evidence, actual baseline/final pins, defect report, file SHA-256/length manifest excluding itself, and ZIP path/length/SHA-256.
6. Explicitly release writer and Gradle ownership.

## Publication hold and acceptance

Do not edit repository documentation or publish the source scan in this assignment. Final documentation and scan republication follow Codex HIGH review and any required production fixes.

Completion requires truthful disposition of F1–F4 and the claim qualifications. BLOCKED/NOT_RUN results are acceptable when supported by precise limitations; unsupported PASS is not. Preserve PROVISIONAL_AI, native-human NOT_RUN, physical-hardware limitations and scientific REVIEW status.

```text
### [AGENT_HANDSHAKE_RESPONSE]
Agent: Antigravity / qa-inspector
Status: COMPLETED | INCOMPLETE | BLOCKED
Attempts: actual number
Files Touched: none in repository; external evidence paths
Verification: F1/F2/F3/F4 and other actual checks -> PASS | FAIL | BLOCKED | NOT_RUN (reason)
Summary: observed results, qualifications, Codex defects if any, package path/hash, ownership release
```
