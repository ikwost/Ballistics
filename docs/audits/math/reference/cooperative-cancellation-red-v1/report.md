---
type: Reference
title: Cooperative cancellation bounded RED checkpoint
description: Freezes actual-work cancellation defect reproductions and unchanged uncancelled compatibility observations before production repair.
tags: [audit, cancellation, evidence]
sources:
  - resource: evidence-verification.json
  - resource: red-pair-attempt2-execution.json
  - resource: fixture-extraction.json
  - resource: ../sniper-modal-incline-v1/next-cancellation-plan.json
  - resource: ../../../../agent-workflows.md
status: stable
---

# Cooperative cancellation bounded RED checkpoint

This packet is `COMPLETE_BOUNDED_CANCELLATION_RED`: 14 unique actual-work defect
reproductions and two uncancelled compatibility passes across 16 final cases.
Expected RED is defect evidence, not product GREEN. No production repair has been
made in this checkpoint; GREEN execution and independent post-repair review remain
required. [Verified evidence](evidence-verification.json) binds six native captures
to their exact archived sources and pre/post pins. Native runner exits and fresh
XML are authoritative; capture-helper exit zero means archival completion only.

| Capture | Fresh native result | Meaning |
| :--- | :--- | :--- |
| Initial compatibility capture | 1 test, 0 failures; runner 0 | Original uncancelled payload captured once |
| Original Sniper RED | 13 tests, 12 failures; runner 1 | Eight genuine assertion RED; four forward-2 OutOfMemory failures invalid as RED; compatibility PASS |
| Original WEZ RED | 3 tests, 2 failures; runner 1 | Two genuine actual-work RED; compatibility PASS |
| Representative forward-2 primary retry | 1 test, 1 failure; runner 1 | Genuine RED without OutOfMemory |
| Final Sniper RED | 13 tests, 12 failures, 0 errors/skips; runner 1 | All 12 marker-32 assertions fail strict zero further RK4 work; compatibility PASS |
| Final WEZ RED | 3 tests, 2 failures, 0 errors/skips; runner 1 | Both strict actual-work assertions fail; compatibility PASS |

Original failures remain preserved. The final pair replaces neither their bytes
nor their historical meaning. See [original pair](red-pair-execution.json),
[representative retry](sniper-forward2-primary-red-attempt2-execution.json), and
[final pair](red-pair-attempt2-execution.json).

The final Sniper markers reach exactly 32 real phase-local RK4 steps on raw and
profile routes, and both truing modes at baseline and second forward solve, each
in ZERO and PRIMARY. Actual excess work ranges from 1,129 to 27,668 RK4 calls.
The representative forward-2 PRIMARY case records 38,562 real calls and 2,862
after cancellation. WEZ cancellation after real prepare still permits 1,000 real
contains calls; cancellation after real contains 32 permits another 968. A
cancelled Job and absence of a returned result alone do not prove CPU work ceased.

The memory correction changes only the MockK import and prospective
`excludeRecords(current = false)` rules for the 17-argument RK4 call and drag
coefficient verification logs. Answers, `callOriginal`, manual counters, physical
phase signatures, strict oracles and frozen inputs remain intact. Cached primary
API sources and the limited correction are retained in the
[memory preflight](memory-hypothesis2-preflight.json) and
[final readiness](memory-hypothesis2-final-readiness.json). Their earlier pins
refer to archived contexts; later helper revisions are not asserted byte-identical.

The [fixture extraction](fixture-extraction.json) removes one ASCII marker and
terminal line ending from exactly one native output payload, without JSON
reserialization. The 229,834-byte fixture has SHA256
`804D346619C1537FB87604EEC7F71D0898997EFB4BFFFDB90D4D6A9AB0DDBD31`.
It retains 26 Sniper/truing/vector entries, 40 stored Sniper fields, 16 WEZ
entries and 16 stored WEZ result fields, including six actual 1,000-round WEZ results with 2,000 packed raw-bit
coordinates each, hit-ratio text and the explicit empty distance curve. Final
tests consume this fixture and never regenerate it. The temporary capture test
was archived in [its snapshot](capture-only-test.kt.snapshot) and source ZIP,
then removed. These are compatibility observations for literal inputs, seeds and
platform, not scientific accuracy, physical calibration or performance evidence.

The [parent review provenance](parent-review-provenance.json) retains the supplied
independent review summary. Original reviewer mailbox bytes are UNAVAILABLE;
summary attribution does not assert transport byte identity. The approved next
step is the bounded six-file production plan in
[restart handoff](restart-handoff.json): shared cancellable internal paths,
captured coroutine-context checks across every active solve and WEZ sample,
and no-op public synchronous entry points. Preserve all numerical operations,
public APIs, random draws, validation, fixture bytes and dormant/withdrawn paths.
Approval of that plan is not implementation completion.

The [first documentation gate](verify-docs-execution.json) exited 1 because
an existing empty capture stream retained a conflicting writer handle. The
[parent's retained stop summary](parent-daemon-stop-provenance.json) records an
approved normal Gradle daemon stop, native exit 0, followed by a successful exact
.NET byte read. No arbitrary process termination or cache deletion occurred.
Original tool-message bytes are UNAVAILABLE. The first failed gate and its
streams remain intact. The uniquely named
[final documentation retry](verify-docs-attempt2-execution.json) records the
subsequent result. The earlier [OKF gate](verify-okf-execution.json) passed with
exit 0; normal documentation verification also includes OKF. The retry record
exists before gate execution and is populated only after closed subprocess
captures return. Documentation
gates do not run application tests or certify calculations. Documentation-phase
native application tests, helper regressions and strings checks are NOT_RUN:
application work is read-only, no shared helper behavior changed, and no user
resources changed. Earlier helper count 577 is historical only. Numerical and
performance accuracy are NOT_ASSESSED; physical validation is DEFERRED.

[Final preservation](final-preservation.json) compares all 11,787 inherited
regular files, allowing only the generated global reference index change and
requiring zero added/missing inherited paths. The two new tests, fixture and this
leaf are explicitly outside that baseline. Original global index bytes remain in
the [baseline snapshot](baseline-reference-index.md.snapshot). HEAD, index,
shared indexes and staged diff are preserved. The actual unstaged diff is
recorded separately; untracked artifacts are covered by inventory and pins.
The [freeze verification](freeze-verification.json) repeats the inherited and
Git-state comparisons after the gate retry. The manifest and digest sidecar
freeze this leaf and current external tests,
fixture and generated reference index. Source-scan publication remains STALE and
must occur LAST after the remaining queue. No commit, installation, ARTEMIS,
device action, reset or cache deletion occurred in the documentation phase.

Prior A04/W11/W20 STOPPED3 boundaries remain unchanged, retaining W20's original
PREP failure separately from current withdrawal evidence. The
[prior task handoffs](../nondevice-review-checkpoint-v2/remaining-task-handoffs.md)
retain the exact history. Countdown and partial-save policy questions remain
unanswered; H04 owner restore, B13 documentation, U19/U24 educational copy, final
consolidation and publication remain pending as enumerated in the restart handoff.
