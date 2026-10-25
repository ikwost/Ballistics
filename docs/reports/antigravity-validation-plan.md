---
type: Playbook
title: Antigravity localization and device validation handoff
description: Defines an evidence-first native-language and Android device validation assignment without authorizing application changes or device execution.
tags: [validation, localization, android, handoff]
sources:
  - resource: ../../AGENTS.md
  - resource: ../agent-workflows.md
  - resource: ../architecture/implementation-status.md
  - resource: ../audits/math/reference/final-case-matrix-v2/report.md
  - resource: ../architecture/design-system.md
  - resource: ../architecture/ui-navigation.md
  - resource: ../features/shot-timer.md
status: draft
---

# Antigravity localization and device validation handoff

This is a plan for a later, explicitly invoked Antigravity session. Creating this
file runs no device, translation review, instrumentation, network, or hardware
test. All runtime and native-language outcomes start as NOT_RUN. Application
Kotlin, XML, Gradle configuration and schemas remain read-only in this assignment.

## Copy-paste start prompt

```text
Execute docs/antigravity-validation-plan.md as an evidence-first validation task.
Read AGENTS.md, llms.txt, docs/agent-workflows.md and the linked current contracts.
Discover the capabilities actually available in this Antigravity host; do not
invent provider APIs, model settings, native reviewers or device controllers.
Use HIGH effort for planning and review, MEDIUM for bounded execution if the host
supports those controls; record the actual settings or UNAVAILABLE.
Keep application sources read-only. Draft linguistic corrections and patches
outside the checkout; applying any production correction needs a separate,
user-authorized bounded assignment. Preserve the existing dirty worktree.
Create a unique EvidenceRoot outside the checkout before any capture. Inventory
tools, source identity, available devices, APK identity and reviewer availability.
Obtain one concrete confirmation of the dedicated test target/session and allowed
device actions, reusing any explicit grants already supplied. Perform only cases
covered by those grants. Mark missing prerequisites BLOCKED or NOT_RUN.
Follow the case oracles and evidence schemas below. Do not upgrade software
tests, AI translations or screenshots into native-language, persistence, process
death, timing accuracy or hardware PASS. Return the evidence packet and report
partial coverage honestly. No automatic messaging, uploads, ARTEMIS, data clear,
uninstall, reset, commit or additional agents.
```

## Authority, ownership and baseline qualifications

Read the [shared workflow](../agent-workflows.md), [implementation register](../architecture/implementation-status.md),
[final nondevice checkpoint](../audits/math/reference/final-case-matrix-v2/report.md)
and [source publication](../audits/math/source-scan-current.md). The checkpoint
records 452 production paths and 75 locale XML files with 761 keys each; these
are qualified historical/current-checkpoint counts, never discovery constants.
Recount and pin the actual files before execution. Routing review and structural
parity establish neither physical accuracy nor fluent translations.

Use the [doc-maintainer](../../.agents/subagents/doc-maintainer.md),
[localization-specialist](../../.agents/subagents/localization-specialist.md) and
[qa-inspector](../../.agents/subagents/qa-inspector.md) scopes. Read applicable feature
skills before each case, including [design](../../.agents/skills/design-system/SKILL.md),
[navigation](../../.agents/skills/ui-navigation/SKILL.md), [timer](../../.agents/skills/shot-timer/SKILL.md),
[target](../../.agents/skills/target-analysis/SKILL.md), [sniper](../../.agents/skills/sniper-mode/SKILL.md),
[profiles](../../.agents/skills/favorites-profiles/SKILL.md), [settings](../../.agents/skills/settings-prefs/SKILL.md)
and [data](../../.agents/skills/data-layer/SKILL.md).

One repository writer, including the parent, runs at a time. Read-only reviewers
may work in parallel only when explicitly scheduled; this handoff does not start
other agents. Use one controller per device. Do not message people or send files
to external services automatically. Qualified human participation requires their
consent and an authorized channel. Stop a repair hypothesis after three failed
attempts, retain diagnostics and report the remaining question.

Before writes or device actions, preserve HEAD, staged/unstaged diffs, complete
status and hashes outside the checkout. Record the dirty tree as part of source
identity. Preserve source-scan Markdown/manifest hashes and applicable 452-path
pins, checking current discovery rather than assuming that count persists.
Record actual host/version/tools, effort setting and unavailable capabilities.
Do not install missing tools or query network services merely to complete this plan.

## Execution authorization and evidence workspace

At execution start, confirm once which dedicated device/session and disposable
fixtures are permitted, and exactly which actions are allowed. Ordinary device
inspection and fixture UI testing follow that explicit invocation and scope.
Reuse prior concrete grants without asking again. Installs/updates, instrumentation
that automatically installs APKs, force-stop/kill, permission changes, network,
sensors, BLE, camera and microphone require a concrete prior grant for the action.
If a grant is absent, retain the dependent case as BLOCKED and continue others.

Never clear app storage, uninstall, reset devices, delete user files, flash,
change radios or launch ARTEMIS automatically. Use owned disposable images and
records; record fixture identifiers and approved cleanup separately. Changing an
OS test setting also requires inclusion in the approved session; restore only
the exact session-owned setting change. Never treat elapsed time as approval.

Create a unique system-temporary EvidenceRoot outside the checkout. Store raw
captures there first, retain exact original bytes and SHA256, and make strict
UTF-8 without BOM decoded views with encoding provenance. Close captures before
hashing/ZIP creation. Keep raw private evidence protected; redact shared copies
with a recorded mapping, never overwrite originals or upload them automatically.
Record start/end UTC, command, tool/native exit and device for each invocation.

## Localization work package

Discover every `core/common/src/main/res/values*/strings.xml`, including base and
regional variants. Record directory, language/region, file SHA256, key inventory,
fallbacks and reviewer coverage. Rediscover aliases he/iw, id/in, no/nb and fil/tl;
their paired files must remain byte-identical. Separate resource parity from
linguistic approval. Every discovered locale receives a ledger row, even when
unreviewed. Identify English fallback text and technical terms intentionally kept.

Review these priority keys first, in their actual picker/sheet context:

| Key | Meaning that the translation must preserve |
| :--- | :--- |
| `exp_gun_type_influence` | Preset caliber/turret defaults, firearm baseline sight height and added riser reset to zero; no dispersion, drag or accuracy promise. |
| `exp_caliber_influence` | Preset diameter sizes target-image markers; display limits may differ from calibrated physical diameter. |
| `exp_caliber_preset_specs` | Active preset label, preset diameter in inches/mm and display-size limitation. |

The last key's argument multiset is exactly `%1$s`, `%2$.3f`, `%3$.2f`: string,
three-decimal inches and two-decimal millimeters. Indexed argument reordering is
allowed; index, type, precision and multiplicity remain exact. Preserve UTF-8,
XML/Android escaping and newline intent. Check rendered substituted strings,
including mixed Latin preset names, punctuation, signs and units.

Preserve labels and physical preset meaning for the eight supported CALIBER picks:

| Preset label/context | Inches | Display mm |
| :--- | ---: | ---: |
| 9 mm | .355 | 9.02 |
| .223 / 5.56 preset | .224 | 5.69 |
| .308 preset | .308 | 7.82 |
| 6.5 Creedmoor | .264 | 6.71 |
| .22 LR | .223 | 5.66 |
| 7.62x39 | .311 | 7.90 |
| .300 BLK | .308 | 7.82 |
| 12 GA | .729 | 18.52 |

Use actual source/UI spelling when recording labels; the table is a review map,
not permission to rename presets. Preserve existing size clamps/four-pixel floor.
Six unsupported contexts plus null/wrong-type inputs remain null; do not invent
new educational callbacks or claim the marker overlay proves physical accuracy.

Stage work to make partial coverage useful: P0 reviews the three priority keys
and their eight supported picker contexts in English and available RTL locales,
then W24/H04 and critical numeric/lifecycle regressions on one authorized target.
P1 adds reachable screens, permission/gesture cases, broader locales and a second
available device configuration. P2 completes the discovered key/locale inventory,
regional human reviews and remaining supported hardware/form-factor combinations.
These are execution priorities, not substitutes for complete coverage: every
unexecuted case and every locale lacking qualified human review stays explicit.
AI cannot self-certify native review of the checkpoint75-by761 resource matrix.

Then review all discovered keys (checkpoint 761), plus reachable hardcoded or
DynamicString text, help, errors, accessibility descriptions, dialogs, units,
plural-like grammar and PDF/export labels. Report APP-19 unlocalized text as a
finding; extracting text into resources is a separate implementation assignment.
Check terminology consistency, grammar, register, truncation and context; do not
retune unit math or domain values to improve wording.

AI review is PROVISIONAL_AI, never NATIVE_APPROVED. A qualified human records
language/region, relevant fluency/credentials, consent, exact keys/screens reviewed
and limitations. Do not invent identities or imply one reviewer covers all locales.
Use HUMAN_NATIVE or HUMAN_QUALIFIED with the stated basis; reserve approval for
the explicitly reviewed coverage. Unreviewed locales remain NOT_RUN.

Prioritize actual Arabic, Hebrew and Persian bidi; German expansion; Slavic count
grammar; Indic/CJK fonts. Review mixed Latin names, minus signs, decimal digits,
inches/mm and fallback strings on device. U+200E is LRM, not an isolate: inspect
the actual embedding before proposing bidi changes. Keep canonical numeric editing
Locale.US-compatible; localized display does not authorize parser-policy changes.
Do not assume every field accepts comma decimals or Arabic digits.

Draft corrections as a separate Markdown/table and patch under EvidenceRoot with
source file/hash, key, old/proposed text, rationale, reviewer class and approval.
Apply reviewed fixes only after a separate user-authorized correction task with
one writer. Future resource-fix gates: `verify_strings.ps1`, named
`AllLanguagesStringParityTest`, applicable Android resource compilation and, for
the three priority keys, `ParameterExplanationPhysicalCopyTest` protection.
Do not edit English physical-copy oracles solely to hide a failing translation.

## Device identity and coverage matrix

Inventory serial/model/API, physical versus emulator, screen/window dimensions,
density, font scale, app locale versus OS locale, IME, permissions and actual
hardware capabilities. Rediscover min/target SDK and supported configurations from
current build sources. Recommend an oldest-available supported phone, modern phone
and tablet/landscape/foldable where available, with RTL and comma-decimal locales.
Missing form factors mean partial coverage; emulation does not prove hardware.

Record installed package `com.eli.ballisticspec`, activity
`com.eli.ballisticspec.MainActivity`, version code/name, exact APK/split SHA256,
public signing identity if available and a source/build linkage. Version name
alone cannot prove installed-source identity. Never extract signing secrets.
If identity cannot be established, label source applicability NEEDS_POLICY.
Observations from an APK with unknown source linkage may still be reported with
that limitation, but cannot validate the current source revision.

For every case record case ID, APK/source pins, serial, UTC boundaries, steps,
contract oracle, actual result, evidence paths/hashes and one of PASS, FAIL,
BLOCKED, NOT_RUN. Add SUPPORTED_CONTRACT, KNOWN_OPEN, NEW_DEFECT or NEEDS_POLICY
classification separately. No empty PASS; expected and actual must be explicit.
Capture fresh full context plus useful crops, filtered hierarchy and own-app
logcat when needed. Do not infer durable persistence from screenshots.

## Device case runbook

Run each applicable case under English, a comma locale and RTL where meaningful;
record actual combinations. Split subcases into ledger rows rather than awarding
one PASS to an entire family. Use approved fixtures and current visible controls.

### W24: independent 90-second HUD countdown

Start at stopped90; start, pause after a partial second, resume repeatedly and
compare action-time elapsed with an independent timestamp/video reference.
Background while running and while paused, return/wake, and verify elapsed time
includes running background time while pause fractions remain retained. Reset
returns stopped90; exhaustion returns stopped0. Exercise rapid start/pause/reset
toggles. Record initial/action/final timestamps and measurement uncertainty;
an mm:ss screenshot cannot establish exact millisecond behavior. The countdown
does not consume stage.timeLimit; that missing wiring is known scope.

### H04: timer-to-scoring ownership and restoration

Use approved saved sessions A/B, for example A=12.34 seconds/6 shots and B=2.50/4,
or record actual existing values without mutating them. Open A in scoring, edit
score fields, return to history, then open B. New route payload replaces A edits;
initial scoring defaults to Minor with A-counts matching B; four Minor As at
2.50 seconds yield HF8. Back/history A reopens original A payload/defaults.
Repeat with unsaved null-ID timer results carrying different payloads.

Separate rotation, task reuse, genuine background OS process death, cold launch
and external deep-link delivery into distinct rows. Record old/new PID and the
actual OS-death method; rotation, Don't keep activities and force-stop are not
OS process-death evidence. A force-stop case requires its grant and its own name.
If Android restores the HF route, its original route payload is the oracle;
broader unsaved-draft recovery remains APP-01/APP-16 OPEN. Missing restoration
must be classified against that open policy, not a new invented guarantee.
Saved history/profiles must not silently vanish. Test all seven canonical links.

### PERSIST: profile, settings and partial completion

Select/save/delete disposable profiles and edit settings. Verify error display,
retry with immutable UUID, no duplicated rows, navigation and correct value/unit
pair. Exercise delayed ownership by navigating/changing selection before a pending
operation completes. Use consistent DB evidence where persistence matters.
Accepted cross-repository writes are sequential; rollback/full atomicity and
durable/global ownership are not promised. Fault injection uses only an existing
authorized seam; otherwise BLOCKED. Do not modify production to manufacture one.
Already-started image deletion remains OPEN: historical protection is246 PASS/2
raw FAIL across248, with a separate withdrawn constructor oracle. Use disposable
owned images only; never race deletion against personal photos.

### ASYNC: current-input publication and image ownership

Rapidly edit calculation, WEZ, truing and range-card inputs, navigate/back and
recreate. Final visible result must match the latest supported inputs, with no
stale publication. Record responsiveness observations without claiming all
coroutines cancelled. For target fixtures A then B, delayed crop result, cancel
and clear, verify obsolete results do not replace the current owner/image.
Unreachable timing seams are BLOCKED, not simulated PASS.

### NUM: editing, IME, locale and par dialog

For each relevant numeric field test empty, minus, trailing dot, middle edit,
selection, paste, unit toggle, reset, IME dismissal and recovery from invalid or
nonfinite input using supported UI paths. Compare English/comma/RTL and record
field-specific policy. Preserve physical value/unit synchronization; cursor and
selection behavior must be observed, not inferred from String API tests.
Par1501 ms initializes as1.501 s; blank Apply/Disable selects no par; invalid
nonblank input disables Apply and cannot dismiss/emit. Test comma and correction
recovery, recording actual behavior. Do not run giant exponent stress payloads.

### RTL: physical directions versus interface navigation

Use an asymmetric target fixture marked N/E and physical left/right. Compare
English/Arabic/Hebrew/Persian target shots, wind and full/compact turrets: LEFT/
RIGHT and CW/CCW must preserve physical meaning. Photo clockwise/counterclockwise
uses explicitly flipped RotateRight where implemented; navigation Undo may be
AutoMirrored. Do not mirror physical Canvas coordinates to fix interface RTL.
Check wind dial12/3/6/9 against the pinned source fixture's coordinate frame;
do not invent one global angle convention. If available use approved +/-7-click
prescription fixtures; tapping the turret confirms correction and does not
increment a synthetic dial. Record exact instruction and resulting image/state.

### GESTURE: target and reticle interaction

Use genuine multipointer pinch plus pan, zoom limits/reset, sidebar actions,
resize/rotation, dialog interruptions, reference handles, loupe and grid. Preserve
bitmap versus dp versus display coordinates and existing calibration. Single-finger
ADB swipes are not pinch evidence: require a supported multipointer tool or
qualified manual operator, otherwise BLOCKED. Inspect current touch bounds and
Canvas scale. The reticle catalog is FFP-only; do not invent an SFP control or
claim optical accuracy from gesture success.

### A11Y: language, access and layout

Check TalkBack meaning, focus/order, announcements/errors, font1.3/2.0, small and
landscape windows and long translations within actually supported configurations.
Inspect clipped actions, dialog scrolling, keyboard overlap and reachable dismiss/
confirm controls. Record actual font/window/IME and screenshots; do not claim
every device format or accessibility service from one emulator run.

### HW-AUDIO: permission and recording lifecycle

With the concrete microphone/notification grant, test first denial, permanent
denial, notification-only result, Settings return, start/stop, background, lock
and return. Record recording/service indicator and cleanup after stop/back/error.
APP-10 permission UX gaps are KNOWN_OPEN. Use a normal bench clip only if approved;
no automatic loud sounds, firearms or live fire. Acoustic latency/detection
accuracy needs a separately scoped lab protocol; software timing is insufficient.

### HW-CAMERA: capture, crop and file ownership

With authorization and nonpersonal fixtures test denial, cancel, capture, rotate,
background/return, gallery/crop and cache ownership. Record what file was owned,
whether stale output was ignored, and the accepted image/calibration state.
A camera preview does not establish calibration accuracy. Missing first-use
scanner/download prerequisites are BLOCKED; do not enable network automatically.

### HW-SENSOR / HW-BLE / HW-WEATHER

Inventory sensor availability and listener cleanup; a known-reference bench
comparison requires its explicit grant and separate accuracy oracle. BLE needs a
named approved peripheral/protocol fixture. APP-14 has no range parser and HUD
ignores incoming atmosphere: classify against current contract, not implied LRF
support. Weather uses fixed Jerusalem coordinates (APP-15), not local range
weather/GPS. Network/offline/error checks require the approved network scope.
Never silently enable radios, location or network. Missing hardware is BLOCKED.

## Future command examples and capture rules

These are execution recipes, not commands run when writing this plan. Discover
the actual tools and serial first; every subsequent ADB invocation uses `-s`.
The AGENTS quick-start `am start -S` force-stops: use the no-`-S` launch below for
ordinary launch/re-entry. Name separate system Back versus drawer gesture cases.

```powershell
adb devices -l
$Device = '<explicit approved serial>'
$EvidenceRoot = '<unique existing system-temp evidence directory>'
adb -s $Device shell am start -n com.eli.ballisticspec/.MainActivity -d 'app://target'
adb -s $Device shell am start -n com.eli.ballisticspec/.MainActivity -d 'app://ballistics'
adb -s $Device shell am start -n com.eli.ballisticspec/.MainActivity -d 'app://timer'
adb -s $Device shell am start -n com.eli.ballisticspec/.MainActivity -d 'app://hitfactor'
adb -s $Device shell am start -n com.eli.ballisticspec/.MainActivity -d 'app://sniper'
adb -s $Device shell am start -n com.eli.ballisticspec/.MainActivity -d 'app://favorites'
adb -s $Device shell am start -n com.eli.ballisticspec/.MainActivity -d 'app://settings'
& ./scripts/agent/dump_ui.ps1 -Filter '<actual visible text>' -Device $Device -Format Json
& ./scripts/agent/dump_ui.ps1 -Filter '<actual visible text>' -Device $Device -Format Json -Engine Adb
& ./scripts/agent/tap_and_capture.ps1 -Filter '<exact inspected visible text>' -Device $Device -Output (Join-Path $EvidenceRoot 'CASE-step.png')
```

Use an exact fresh unique match and known enabled state; unknown is not enabled.
If needed inspect ADB hierarchy, then tap current matched bounds. Resource keys
are not UI selectors; never guess tap coordinates. Keep unfiltered hierarchies
in protected raw evidence, not conversational dumps. Do not reuse stale captures.

After explicit instrumentation/install authorization, first inspect each `-Plan`,
then run that same named command without `-Plan`. Set `ANDROID_SERIAL` to the
approved serial for Gradle's device selection; record it and check the runner's
actual capabilities before execution. Verify the actual instrumentation target
serial in execution evidence and ensure only the authorized target is selected;
the runner has no `-Device` parameter. No broad Gradle tests.

```powershell
$env:ANDROID_SERIAL = $Device
& ./scripts/agent/run_test.ps1 -Kind instrumentation -Module :app -Class com.eli.ballisticspec.ui.settings.components.LanguagePickerBottomSheetTest -Plan
& ./scripts/agent/run_test.ps1 -Kind instrumentation -Module :app -Class com.eli.ballisticspec.ui.target.components.TargetCanvasActionSidebarTest -Plan
& ./scripts/agent/run_test.ps1 -Kind instrumentation -Module :app -Class com.eli.ballisticspec.core.ui.components.picker.BallisticWheelPickerTest -Plan
& ./scripts/agent/run_test.ps1 -Kind instrumentation -Module :app -Class com.eli.ballisticspec.ui.sniper.WezResultContextTest -Plan
& ./scripts/agent/verify_strings.ps1
& ./scripts/agent/run_test.ps1 -Class AllLanguagesStringParityTest -q -Plan
& ./scripts/agent/run_test.ps1 -Class ParameterExplanationPhysicalCopyTest -q -Plan
```

Component tests do not provide full-app/hardware coverage. H04 Robolectric and
PhysicalCopy unit tests are not instrumentation. Archive fresh XML before another
run overwrites it; report discovered selected counts, errors/skips and actual exit.
Runner status/excerpts are not a complete Gradle transcript. Preserve exact raw
capture bytes in ZIP with strict decoded views; cached reports are not new runs.
Invoke PowerShell helpers directly with `&`; never launch nested PowerShell.

For DB evidence, discover actual schema names before a read-only query:
`& ./scripts/agent/query_db.ps1 -Device $Device -Query '<schema-derived SELECT>'`.
The helper needs on-device sqlite3 for a consistent backup, or an approved
consistent `-Snapshot`. Never copy a live SQLite main file without WAL and call
it consistent. No DB writes; missing backup prerequisite means BLOCKED evidence.

## Evidence files and acceptance

Produce the following under EvidenceRoot; CSV/JSON must retain explicit statuses:

| File | Required content/columns |
| :--- | :--- |
| `baseline.json` | run ID, UTC, HEAD, dirty status/diff pins, source-scan pair pins, source/build/APK linkage, tool/effort identity, authorization scope. |
| `capabilities.csv` | device, model, API, physical/emulated, window, density, font, app/OS locale, IME, permission/hardware/tool capability, available, limitation. |
| `locale-ledger.csv` | locale/region, file/SHA256, discovered keys, reviewed keys/screens, reviewer class/credentials/consent, fallback, status, evidence, limitations. |
| `key-findings.csv` | locale, key/callsite, source hash, context, original/proposed text, placeholders, severity, rationale, reviewer class, disposition, evidence. |
| `device-cases.csv` | run/case/subcase, source/APK pins, serial/config, start/end UTC, steps, expected, actual, status, classification, evidence/raw hashes, limitation. |
| `defects.md` | severity/priority, classification, exact repro, expected/actual, source/config, evidence pins, known-open linkage, proposed bounded fix. |
| `summary.md` | executed coverage by locale/device, outcomes, unreviewed inventory, known limits, approvals still absent and next bounded assignments. |
| `rawmanifest.json` | each raw path/SHA256/bytes/encoding, decoded view linkage, command/run/device, UTC, exit, reviewer class and redaction mapping. |

Example template row only: case=H04-OSDEATH, device=UNASSIGNED,
expected=original restored route payload, actual=not attempted,
status=NOT_RUN, classification=SUPPORTED_CONTRACT, evidence=none,
limitation=dedicated session and OS-death method not established.
Do not include the template in executed totals.

Close/hash captures, verify manifest against files, package a pinned ZIP and give
the parent the Markdown summary plus CSV/JSON ledgers and ZIP hash. Distinguish
native human approval, AI suggestions, component software checks and physical
observations. No universal fluency, timing, optical or scientific claim follows.
Future import to docs is parent-owned: review/redact, add valid metadata, generate
indexes, run applicable gates, then publish/check the source pair LAST after every
repository write. This plan does not republish that pair.

Completion block for the executing session must use actual PASS/FAIL/NOT_RUN
(and BLOCKED case rows with reasons): scope, files changed, preservation, docs
gate, strings/parity/resource compile if fixes are separately authorized, named
tests/counts/exits, locale human coverage, per-device/runtime coverage, remaining
limitations, evidence packet/hash and handoff owner. At plan creation, all
translation-human, device, instrumentation and hardware checks are NOT_RUN.
