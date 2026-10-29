---
type: Feature Contract
title: Shot timer
description: Describes acoustic capture, timer lifecycle, permissions, and scoring handoff.
tags: [timer, audio, recording]
sources:
  - resource: ../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/ShotTimerScreen.kt
  - resource: ../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/ShotTimerViewModel.kt
  - resource: ../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/audio/AudioCaptureManager.kt
  - resource: ../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/ShotTimerStoppedReview.kt
  - resource: ../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/ShotTimerActiveContent.kt
  - resource: ../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/components/ShotSplitTable.kt
  - resource: ../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/components/ShotTimerSetupBar.kt
  - resource: ../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/components/ShotTimerRifleCard.kt
  - resource: ../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/history/ShotTimerHistoryCards.kt
status: stable
---

# Shot timer

[History and share localization](../reports/shot-timer-history-localization.md) preserves
stored report aggregates, numeric precision and scoring transfer. Localized
History/split rendering and actual share callbacks have bounded host evidence;
native-language and matched-device acceptance remain separate.

Recording uses Float PCM with a 16-bit fallback. Capture timing, detection, and UI
updates are separate concerns; live and dry-fire detection have different signal
characteristics. Hardware hints and timestamps depend on the device, so they do
not establish measured detection accuracy. The
[DSP decision](../architecture/ADR-008-shot-timer-dsp.md) records this tradeoff.

Start and Sensitivity share a route-local permission flow. The result callback
rechecks the actual microphone grant independently of notification results.
Notification denial does not block an authorized microphone action. Android's
rationale signal selects an explanation with Continue/Cancel; an explicit denial
without a further rationale offers a user-invoked system Settings action.
Returning from Settings refreshes access and requires a new user action, without
automatically starting capture. Recreation retains request-history hints but drops
pending recording/Sensitivity intent. Notification requests are attempted at most
once per retained route state, and Sensitivity does not request notifications.

Pending timer starts wait for service binding before launching the foreground
service, then recheck microphone access and screen visibility. Backgrounding or
disposal drops pending starts. Binding/start failures produce localized feedback;
non-microphone security failures do not claim microphone denial. This covers
synchronous route failures. The later [capture-error repair](../reports/shot-timer-capture-error-repair.md) adds owned asynchronous startup/read failure cleanup and consumable localized feedback. Queued old failures cannot stop a newer capture; retry is explicit. Active recording continues across Home and route unbinding. Device failure injection remains unverified.
Manual-only fallback and audio-focus policy remain open; see APP-10 in the
[requirements register](../architecture/implementation-status.md) and the
[permission repair report](../reports/shot-timer-permission-plan.md).

The service/controller/ViewModel govern idle, countdown, recording, and finished
states. Preserve monotonic timing, fallback timestamps, listener cleanup, and
service lifetime when editing them. An unsaved result can open
[Hit Factor](hit-factor.md) with elapsed time and shot count and no session ID;
saved history may provide an ID. The receiving calculation consumes route values
without loading that ID. [Navigation](../architecture/ui-navigation.md) and APP-11
describe this handoff.

Timer configuration ignores nonfinite sensitivity and negative lockout/par setter
values. Restored saved-state JSON maps a negative lockout to the existing 100 ms
default and a negative par to no par, while retaining valid fields. A restored
draft uses that normalized par for its aggregate late flag; individual stored
shot late/delta fields are not rewritten. Echo lockout sample counts use Long
arithmetic, including the dry-fire half-window. The bounded [A08 regression
checkpoint](../audits/math/report.md#a08-timer-configuration-and-echo-lockout-checkpoint-2026-10-06--bounded-pass)
records these tests and the separate direct-input, dialog, hardware, and A04
timing limits.

When a stopped stage has shots, the service saves one ordered snapshot and uses
the same split calculator as the live timer for its draft totals. The first-shot
draw time is retained as first-shot/total time but is not an intershot split: a
one-shot draft has zero average, best and worst splits. A post-beep stop with no
shots retains its elapsed stopped time and saves no draft. The bounded [A07
service regression](../audits/math/report.md#a07-service-draft-split-aggregation-checkpoint-2026-10-06)
uses a captured repository payload; existing saved aggregates are not rewritten.

## Timer presentation and saved history

Empty split copy follows the timer state: idle invites starting a drill,
countdown/beep asks the user to get ready, recording indicates listening, and
an empty stopped drill reports that no shots were detected during that drill.
These localized messages describe the current state without changing capture,
timing or drill transitions.

The horizontal [setup bar](../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/components/ShotTimerSetupBar.kt)
keeps its existing chip order and actions. A decorative directional chevron
appears when the chips overflow, points toward further settings, and points back
when the end is reached. It follows RTL direction; the scroll container retains
its accessibility scroll actions. The cue is absent when all chips fit.
The selected rifle name and caliber detail can wrap, with the detail using
body-medium typography rather than a single truncated line.

[Saved history cards](../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/history/ShotTimerHistoryCards.kt)
show localized View Details/Hide text and a chevron, and label the card's
accessibility click action accordingly. Expansion uses saveable state keyed by
session ID inside the existing keyed lazy list, retaining expansion across saved
UI state restoration and lazy-item disposal. This is presentation state;
stored sessions, report aggregates, sharing, deletion and Hit Factor transfer
remain unchanged.

## Stopped results review

The [stopped-only review](../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/ShotTimerStoppedReview.kt)
measures its full summary and collapses it to total time, shot count and par
status with Material3 exit-until-collapsed scrolling. Displayed total and par
status use stopped elapsed time, including an empty stop. Header drags and the
single review list share scrolling; profile, setup, cadence chart and shot rows
remain reachable above fixed controls. In a sufficiently wide landscape window,
when measured content fits, two panes place summary and controls beside the
review list; dragging the summary still scrolls the review.

When the expanded summary cannot leave a 48 dp review viewport above controls,
the review starts compact and moves supplemental metrics into the list.
Single-pane landscape with less than 480 dp of available review height also
starts compact. When that compact summary can remain pinned, cadence, headings
and shots precede supplemental metrics, profile and setup in the same keyed
list, making results visible sooner. If even the compact summary cannot leave
the minimum viewport, the summary scrolls in the list too and the existing
detail-first order remains. Compact summary metrics pair labels and values
inline and wrap as space requires. Wide two-pane ordering is unchanged.

Shared [split headings and rows](../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/components/ShotSplitTable.kt)
retain aligned columns at ordinary phone and wider widths, giving split and
total values more space than the shot number. Below 280 dp of available row
width or above 1.3 font scale, rows pair each localized field label with its
value and omit the detached column headings. Badges use theme label typography
and can wrap alongside the split value. These are presentation thresholds;
timing, par classification and aggregates retain their existing calculations.

Entering the stopped branch starts at the beginning, expanded when space permits.
Dialogs, ordinary recomposition and saved UI state restoration retain review
position; leaving the branch for reset or a new run gives the next stopped
review fresh state. The [screen integration](../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/ShotTimerActiveContent.kt)
preserves scoring handoff and calculation behavior.

[Host composition tests](../../app/src/test/java/com/eli/ballisticspec/ui/shottimer/ShotTimerStoppedReviewTest.kt)
and [native rendering tests](../../app/src/androidTest/java/com/eli/ballisticspec/ui/shottimer/ShotTimerStoppedReviewDeviceTest.kt)
use synthetic stopped data. They scope layout, gestures and review state;
they do not establish acoustic timing accuracy or persistence behavior.
For the 2026-10-29 presentation change, focused host stopped-review tests passed
13 cases, including initial shot visibility in short landscape and unchanged
constrained-height RTL/large-text reachability. Focused
[setup overflow tests](../../app/src/test/java/com/eli/ballisticspec/ui/shottimer/ShotTimerSetupOverflowTest.kt)
passed three cases covering narrow LTR/RTL last-chip actions and wide no-overflow
layout. The focused
[history suite](../../app/src/test/java/com/eli/ballisticspec/ui/ShotTimerHistoryLocalizationTest.kt)
passed eight cases, including expansion restoration, lazy-item disposal and
localized click labels; the focused split-localization suite also passed.
Native device/instrumentation and acoustic checks were not run for this change;
these host results do not renew earlier device or native-language acceptance.

## Exact par and direct-input guards, 2026-10-12

The [A08 direct-input checkpoint](../audits/math/report.md#a08-direct-input-and-exact-par-dialog-checkpoint-2026-10-12) records exact decimal par editing. Initialization retains every millisecond, including 1501 ->1.501 and Long.MAX_VALUE ->9223372036854775.807 seconds. Parsing trims/replaces comma locally, validates untruncated decimal milliseconds in [1,Long.MAX_VALUE], then truncates down. Invalid nonblank input disables Apply; its callback independently reparses current raw state and emits/dismisses nothing when invalid. Blank Apply and Disable select no par; raw edits, presets and recovery remain.

Invalid service sensitivity/negative lockout/negative par rejects the whole invocation before replacing the current stage. Invalid monitoring does not alter sensitivity or capture. Detector setters retain valid state for nonfinite sensitivity/negative lockout and still accept all finite sensitivity/nonnegative Int values. Existing volatile fields, capture cleanup, monotonic par subtraction, direct par=0 behavior, DSP and timing loops remain unchanged; no new deadline/watchdog is added.

Frozen boundary53 and named compatibility31 software tests pass. The real collector preserves 300 ms grace/301 ms overtime; explicit software clock checks a bounded MAX par and existing strict >180s inactivity separately. These are software controls, not physical timing/accuracy evidence. A04 remains STOPPED3/inactive; delay/target-shot/inactivity policies remain separate OPEN. Runtime/allocation, device capture/foreground/notification and IME/cursor/lifecycle parity are NOT_RUN/TODO after software. Full A08 closure and combined HIGH review remain pending.


## A08 decimal expansion guard supplement, 2026-10-12

The earlier combined HIGH review of immutable packet CAF14140CE452DFBE4DC903B62343AD1DE570DA21F8EB5DE22333B5743079EC7 failed on one parser-cost issue: movePointRight(3) preceded the MAX rejection and could expand a short positive-exponent coefficient. This [frozen supplement](../audits/math/reference/a08-decimal-v1-freeze.json) changes only the private parser's three-line span: parse seconds, compare exact [0.001, BigDecimal.valueOf(Long.MAX_VALUE,3)] seconds, then convert accepted values and retain down-truncation. It adds no cap, public seam, units/schema change or deadline policy. UI raw text, callbacks, confirmation checks, initialization/formatting and exception handling remain exact outside that span; service/detector sources and all three original boundary classes are untouched.

The new reflective actual-private-parser class10 passes before and after; baseline is compatibility PASS, never behavioral RED. Fixed safe 1e1000/1e-1000, scientific MIN/fraction/MAX and adjacent untruncated bounds preserve rejection/acceptance. The unchanged real dialog class20 passes postpatch, giving30 final selected PASS/two final native exits0, no errors/skips. Fresh XML and environment/probe output are archived. Safe 1e1000 has parsed precision1/scale-1000 versus legacy movePointRight precision1004/scale0; the exact seconds precheck rejects it before that expansion. [Source proof](../audits/math/reference/a08-decimal-v1-source-proof.json) establishes the branch order and outside bytes, not a latency or universal complexity claim. Android's [movePointRight contract](https://developer.android.com/reference/java/math/BigDecimal#movePointRight(int)) and [OpenJDK21 implementation](https://raw.githubusercontent.com/openjdk/jdk/jdk-21%2B35/src/java.base/share/classes/java/math/BigDecimal.java) explain negative-scale normalization.

This explicitly supersedes earlier O(input length) decimal-processing claims: strict linear arbitrary-precision parse/compare cost is not established. The repair avoids out-of-range conversion coefficient expansion; measured latency/distributions, thread allocations and runtime OOM are NOT_RUN. No giant exponents were executed. One sandbox Access-denied exit5/no fresh XML is NOT_EXECUTED; one CRLF/LF literal precondition failed before writing, and an early overlapping run is NOT_VERIFIED/unusable repaired evidence. All are retained in [preparation diagnostics](../audits/math/reference/a08-decimal-v1-preparation-diagnostics.json); unchanged green2 ran after the completed patch.

Original A08 genuine RED53/36 failures/17 controls, GREEN53+compatibility31=84 PASS/nine exits0 remain historical, without rerunning untouched service/DSP suites. Earlier14 launches/two NOT_EXECUTED and nine compiler-blocked records are not numerical RED;143 actual doFirst incremental=false records and156 selected across13 graphs remain separate historical counts. New selected/doFirst diagnostics are separately pinned; invocation-only conditional Koin bypass leaves DI correctness NOT_RUN. Near-zero106 PASS/HIGH7988184B, original99/current102 matrices and all old history/prefixes remain exact. A04 STOPPED3/inactive, A06 timing policies, B10 apex-origin and final current-source reconciliation stay OPEN/NOT_RUN. Physical capture/foreground/notification/IME/cursor/lifecycle, field accuracy and allocation parity remain NOT_RUN/device TODO after software; no emulator/ADB/ARTEMIS/install/reset/cache deletion/shared process kill/commit occurred. Fresh HIGH review must close this performance guard before A08 completion; this append makes no retrospective approval claim.


## Completed source reconciliation qualifications, 2026-10-13

The [completed timer/scoring source registration](../audits/math/report.md#timer-and-scoring-completed-source-review-registration-2026-10-13) attests routing of40 entire timer/scoring files; its [full case reviews](../audits/math/reference/timer-scoring-source-record-v1/case-initial-reviews.json) preserve acoustic/calibration/runtime limitations. A04 active crossing-chunk and dry-index0 bias remains KNOWN_FAIL/STOPPED3 with prototype inactive and no retry. RMS sensitivity display is separate from detector CFAR/TKEO classification. Protected A07 shared draft aggregation and A08 exact seconds precheck/original84+stable30 history remain; no fresh numerical/device recertification.

The [A06 final source analysis](../audits/math/reference/timer-scoring-source-record-v1/open-source-leads.json) withdraws an unsupported extreme-delay immediate-skip claim: wrapped deadline addition/subtraction recovers delay-elapsed while elapsed is in range, so NOT_DEFECT_MODULAR_SUBTRACTION. Extreme-delay support, target/inactivity/Steel clock policies, audible-reference timing, stale async service/ViewModel draft ownership and foreground/notification/device behavior remain separate OPEN/NOT_RUN. Historical pending-doc chronology is retained. No source repair or stage-policy change.


## Delivered PCM continuity checkpoint, 2026-10-20

The [continuity repair](../reports/shot-detector-continuity-repair.md) supersedes the active
A04 gate/chunk and dry-index-zero software failures described above. Capture now
supplies epoch identity and delivered-frame positions. Explicit gaps, overlaps,
rate changes and restarts clear narrow signal history while preserving echo
suppression and calibration. Four-argument calls mean adjacent delivered PCM;
timestamps alone do not declare continuity. Blanked armed PCM advances DSP, old
pending candidates are cancelled when a gate moves beyond their onset, and dry
boundary detection uses the stored previous sample timestamp. Disarmed ingestion
clears stale history. All original 33 detector tests pass with their assertions
unchanged; two sparse fixtures now declare omitted frames explicitly. Final
selection is 117 functional tests plus two observational probes, all PASS, with
HIGH source/evidence approval. The stopped prototype and original evidence stay
historical. Hardware gaps, acoustic accuracy, concurrent atomic pause/emission
and real-device timing remain unverified; source routing is not scientific PASS.

## Saved profile mass readout checkpoint, 2026-10-21

[Saved-profile mass](../reports/remaining-unit-readouts.md) follows independent grains/
grams settings through the existing Ready-state observation. Invalid legacy text
retains its grain representation; profile names, nominal presets, selection and
recording behavior remain. Selected host/component results, resource gates,
assembly and HIGH review pass within the report's freshness qualifications.
