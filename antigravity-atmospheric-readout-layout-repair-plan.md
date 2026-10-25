# Antigravity: Atmospheric Readout Accessibility Repair

## Objective and implementation authorization

Repair the confirmed large-font layout defect in the Sniper atmospheric sheet, then validate the new minified artifact. This assignment explicitly permits the bounded UI source changes below; it supersedes the read-only restriction of the previous validation assignment for those paths only.

Antigravity owns this simple UI implementation, localized/RTL observations, image review, builds and device tests. Codex retains HIGH review and any deeper architecture/math repair. Use exclusive writer and Gradle ownership.

Read `AGENTS.md`, `docs/agent-workflows.md`, `.agents/subagents/android-ui-designer.md`, `.agents/skills/design-system/SKILL.md`, and `.agents/skills/sniper-mode/SKILL.md`, including their relevant contracts.

## Accepted evidence and baseline

Previous follow-up package:

- Directory: `C:\Users\ikwos\AppData\Local\Temp\minified-release-followup-20261025T004000`
- ZIP SHA-256: `96D78A45318213D973CB78C79456E2D01597B93161BCDEFFC2B7E29E2C555D0A`
- Previously tested APK SHA-256: `D68C5BAC97D21BCA6A9C2A316F8BC4C2E9B80E2D6BB9F9060FA3012D2066D9EE`

The screenshots support successful weather provenance/value updates, match import with the expected stage/target values, and completed WEZ results. Preserve these observations and their qualifications; do not rerun the entire prior validation matrix.

The pressure layout defect is visible at font scales 1.3 and 2.0. Its source places an unweighted title/badge row beside a trailing value, allowing the title to consume the available width. Temperature uses the same pattern; the adjacent density-altitude/DA-tool row also competes for width.

Source checkpoint:

- `feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/AtmosphericSensorSheet.kt`
- SHA-256: `C1BF9B0C8DAF5630F19734E99A984BAAEBE0BF5CD7C4A26019C5FA8EDDD9CDE5`

If that file changed, inspect and preserve the intervening edits before applying a patch. The user confirms that skill changes and Graphify additions belong to another session. Preserve them and do not run Graphify merely because it is present.

## Phase 1: Capture the baseline

1. Capture exact source bytes/hashes, relevant diff, HEAD, raw status, index and staged state externally.
2. Record device dimensions, density, orientation, locale, font scale and installed artifact identity.
3. Preserve all unrelated dirty edits. Do not commit, reset, restore whole files, clear caches, use `clean`, or launch ARTEMIS.

## Phase 2: Bounded UI implementation

Allowed production scope is the atmospheric pressure/temperature readout headers and adjacent density-altitude/tool layout in `AtmosphericSensorSheet.kt`. A private local presentation helper is permitted if it avoids duplicating the same repair. No shared design-system API redesign is needed.

1. Give the full pressure value and unit a width allocation independent of the title/provenance badge. A simple full-width value line beneath the heading is acceptable and avoids fragile assumptions about text length.
2. Allow the localized title and provenance badge to wrap or stack without starving either. Do not depend solely on a font-scale threshold: narrow windows and longer translations must also work.
3. Apply the same protection to the adjacent temperature heading/value pattern.
4. Separate or adapt the density-altitude label and DA Tool action so both remain readable and tappable at large fonts. An additional row is acceptable; preserve accessibility reading order.
5. Preserve existing resources, typography/spacing tokens, semantics, values, units, formatting helpers, slider ranges, callbacks, weather action and data provenance.
6. Do not hide critical values with ellipsis, tiny text, forced clipping or a one-line limit without sufficient width. Do not reduce the system's effective font scaling to make the screenshot fit.
7. Keep physical coordinate behavior unchanged under RTL. Do not change domain calculations, ViewModels, persistence, DI, serialization, Gradle, ProGuard, signing, dependency versions or schemas.
8. Avoid new strings. If an unavoidable resource change is needed, stop and report the exact requirement before expanding this source scope.

Do not refactor other sheet sections or pursue cosmetic cleanup. If the issue requires broader architecture changes, return a bounded report to Codex.

## Phase 3: Focused verification

1. Inspect the incremental diff before building. Confirm that state, callbacks and formatting remain unchanged.
2. Build the release variant with existing R8/resource shrinking enabled:

```powershell
& .\gradlew.bat :app:assembleRelease
```

3. Capture complete output, native exit, actual task execution/reuse, artifact length/hash, mapping and relevant warnings. Do not suppress the Koin warning or disable shrinking.
4. Install the new artifact on a provisioned target. Archive raw install output/exit, actual device `pm path` and installed APK hash. Do not reuse old binary identity claims for this source change.
5. Run the existing formatting/presentation regression: `& .\scripts\agent\run_test.ps1 -Class AtmosphericUnitPreferencePresentationTest -q`. Keep its host result separate from device readability. Do not run unfiltered tests or create tests that merely mirror the layout structure.

### Required visual and interaction matrix

| Dimension | Checks |
| --- | --- |
| Font scale | 1.0, 1.3 and 2.0 on the available phone window. |
| Language | English plus Hebrew RTL and one long-label locale such as German. Record exact locale per capture. |
| Width/orientation | Narrow portrait and landscape where available. Do not extrapolate to untested tablets/foldables. |
| Provenance | Manual and at least one long provenance badge, preferably actual OPEN-METEO after sync. Do not change production state to fake acquisition. |
| Units | Pressure in inHg and hPa; temperature in supported displayed units. Values and units must remain fully readable. |
| Interaction | Pressure and temperature sliders remain operable; DA Tool opens; weather sync control is reachable; sheet scrolls to all content. |

A practical minimum is the three font scales in English, Hebrew at 2.0, German at 2.0, and a landscape check. Expand only when a failure suggests a missing combination. Label unexecuted combinations honestly.

Capture before/after comparisons with matching device/font/locale context where possible. A merged semantic text node alone is not proof of visible readability; inspect actual screenshots for clipping, character-by-character wrapping, overlap and inaccessible controls.

## Phase 4: Evidence and delivery

Create a new timestamped external successor package, preserving previous packages unchanged. Include:

- Exact task-only patch, before/after source hashes and changed-file list.
- Actual build logs/exits and new host/device artifact pins.
- Case ledger linking device settings, font scale, locale, units, provenance and screenshots to each result.
- Evidence of slider/DA-tool/weather interaction checks.
- Baseline/final preservation comparison separating user-owned skills/Graphify edits from this task's changes.
- Remaining limitations and defects. Claim debug-build reproduction or R8 independence only if independently evidenced; the layout fix need not depend on those assertions.
- Manifest with file byte lengths and SHA-256, excluding itself; ZIP path/length/SHA-256.
- Explicit writer and Gradle ownership release.

Restore device settings, stop any capture/recording and clean up disposable test data. No production signing, native-language approval, physical-hardware validation or scientific certification is included.

## Publication hold

Do not update repository completion docs or republish the source scan in this assignment. Return the implementation/evidence for Codex HIGH review first. Final documentation and publication will follow after accepted source changes settle.

## Acceptance

- Full pressure and temperature values/units are readable at tested scales and widths.
- Labels/badges, density-altitude text and DA Tool do not collide or hide controls.
- Existing actions/formatting/calculations remain unchanged.
- Only bounded UI source changes are made; unrelated user work is preserved.
- The new minified artifact builds and targeted device evidence supports the result.

```text
### [AGENT_HANDSHAKE_RESPONSE]
Agent: Antigravity / android-ui-designer and qa-inspector
Status: COMPLETED | INCOMPLETE | BLOCKED
Attempts: actual number
Files Touched: exact task-owned paths
Verification: actual build/case -> PASS (0) | FAIL (actual code) | BLOCKED | NOT_RUN (reason)
Summary: layout change, new artifact identity, coverage/limits, package path/hash, ownership release
```
