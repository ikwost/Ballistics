---
type: Report
title: Numeric editor recovery across calculation publications
description: Records bounded fixes for editor remounting and pending numeric drafts with separate unit-toggle controls.
tags: [validation, text-input, units, ballistics]
sources:
  - resource: ../../core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/components/BallisticUnitTextField.kt
  - resource: ../../feature/ballistics/impl/src/main/java/com/eli/ballisticspec/ui/ballistics/BallisticTableScreen.kt
  - resource: ../../app/src/test/java/com/eli/ballisticspec/ui/ballistics/BallisticNumericEditingRegressionTest.kt
  - resource: ../architecture/design-system.md
  - resource: ../features/ballistic-table.md
  - resource: ../agent-workflows.md
status: stable
---

# Numeric editor recovery across calculation publications

## Reported symptoms and established scope

The external AG-2 packet recorded 13 PASS, two FAIL and two BLOCKED cases on
emulator-5554, installed APK SHA256
`440D684FB4689185AA701C19A2707FF1620349B5F0A6A0A82F8AEC3ECDBEEEAD`.
The archive SHA256 was
`E3EB09A8AB8FE4F486AC87D35B25B98B85B5345EC3D5F9F48DCDD5D1370DBE25`;
all 32 indexed entries matched. Its numeric cases reported typing 2800. but
ending at 2 fps, then seeing 1 m/s after a local Metric toggle.

Those captures do not independently establish the delivered input sequence:
the trailing-decimal capture has Advanced Parameters collapsed, and the capture
labelled valid input shows an empty required field. Two fps also rounds to 1 m/s
under existing formatting, so the metric symptom alone does not establish a
separate conversion defect. The original packet remains unchanged.

HIGH read-only planning identified two source leads. A separate MEDIUM agent
reproduced and repaired them; the parent reviewed source changes and captured
evidence. A further review-agent turn was unavailable due to the thread limit.

## Reproduced mechanisms and repair

1. Success and Error previously rendered the parameter card at different
   composition callsites. Changing calculation outcome removed its remembered
   expansion, focused field and raw draft. Both outcome directions failed the
   controlled real-screen test after the first numeric edit. They now share one
   parameter-card callsite and scroll container. Success-only results remain
   result-owned; Error still shows its feedback and custom-distance removal.
2. The shared numeric field previously compared every incoming canonical value
   with its last emission. A local edit could trigger recomposition while its
   parent still supplied the unchanged previous value, overwriting pending text.
   It now tracks the last observed incoming value separately. Unchanged props
   leave the draft intact; acknowledgment of the latest emission retains a
   trailing decimal. Changed external values, unit changes and explicit resets
   remain authoritative.

The String API, filtering, parsing, finite-conversion guards and validation
emission policy are unchanged. There is no new regex, debounce, out-of-range
suppression, unit multiplier, solver change or TextFieldState migration.
Loading retains its initial-screen behavior; draft survival through Loading is
not established. Unversioned changed external values remain authoritative: this
repair does not identify arbitrary old callback origins from a Float alone.

## Verification and chronology

The corrected regression class executed seven tests before the repair: four
genuine failures and three passing controls, native exit 1. After repair the same
class passed seven of seven, native exit 0. It exercises actual screen/field
composition with controlled publications, not a real ViewModel/solver timing run.

| Named class | Final tests | Result |
| :--- | ---: | :--- |
| BallisticNumericEditingRegressionTest | 7 | PASS, exit 0 |
| BallisticUnitTextFieldBoundaryTest | 12 | PASS, exit 0; also 12 PASS before the repair |
| BallisticTableScreenTest | 9 | PASS, exit 0 |
| BallisticTableViewModelTest | 34 | PASS, exit 0 |
| Total | 62 | Zero failures/errors/skips |

The new regression includes sequential 2 ->28 ->280 ->2800. input, focus/editor
continuity across Success/Error, unchanged pending canonical props, latest echo,
and synchronous/external-replacement controls. With valid 2800 fps established,
canonical velocity is approximately 853.44 m/s, Metric displays 853 under the
existing whole-number formatter, and Imperial returns to 2800. That is bounded
field/setup wiring evidence, not a complete device/real-ViewModel reproduction
of the original report's toggle sequence.

An initial execution was blocked before Gradle; a subsequent result-fixture
constructor compile failure was not behavioral RED. A first executed seven-test
diagnostic had five failures, including an invalid earlier-echo expectation after
both edits had already been acknowledged synchronously. That final change was
an ordinary authoritative external replacement; the oracle was corrected before
the genuine four-failure baseline and was not used to justify a production fix.
These raw stages remain separate in the external evidence.

Named tests used run_test.ps1 after -Plan. The existing user Gradle cache was
used with approved access; no build configuration/dependency or DI bypass was
added. A whitespace/comment-only helper cleanup followed the new regression run;
later compatibility runs and the APK build consumed the final sources.
assembleDebug passed, native exit 0. No resources, schema, ViewModel, trajectory
coordinator, conversion utility or numerical solver source changed.

## Antigravity targeted retest handoff

Use the new local APK `app/build/outputs/apk/debug/app-debug.apk`, 28,686,538 bytes,
SHA256 `F8EE0D56ECE4091B0F940439ABDCFC9C611B507B22BC7B46976BD3748DF3690B`.
The old 440D APK does not contain these editor fixes. Installation/device execution
was not performed here.

After matching the new installed APK, reopen the expanded Muzzle Velocity field:

1. Capture the focused field and cleared raw text. Type 2800. character by
   character, observing each value and whether the editor remains expanded/focused
   when a calculation fails or recovers. Test whole-string replacement separately.
2. Dismiss the IME and capture the actual raw numeric value. Establish valid
   2800 fps immediately before toggling; do not infer it from a prior typing command.
3. Switch to Metric: expect approximately 853 m/s on screen, then return to
   Imperial: expect 2800 fps. Record current units, value and visible validation.
4. Check empty/incomplete editing, explicit preset reset and recovery from an
   invalid intermediate value. Preserve physical values and existing range rules.

Retest only affected/pending cases and record exact actions/timestamps. Device
timing, real IME/cursor behavior and the original two AG-2 cases remain pending
on this APK until matched evidence is returned. DB backup, pinch, TTS, camera
geometry and broader configuration gaps are separate work.

Closed logs, native exits, corrected RED/GREEN sources and fresh JUnit XML are in
external system-temp directory
`BallisticSpec-ag2-numeric-3487ecd8f4204a2f929ee8161a3a991f`.
Its numeric-repair-evidence.json pins the three owned source/test files and APK;
numeric-repair-ledger.txt records execution qualifications. Helper output is not
a full Gradle transcript. Existing whole-file audit hashes remain historical;
the current source snapshot must expose changed files as REVIEW until renewed.
