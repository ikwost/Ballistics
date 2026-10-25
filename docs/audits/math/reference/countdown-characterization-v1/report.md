---
type: Audit Report
title: W24 countdown characterization baseline
description: Freezes sixteen pre-implementation countdown and header characterization passes while preserving accepted elapsed-time policy as future work.
tags: [audit, countdown, baseline, evidence]
sources:
  - resource: native-archive-verification.json
  - resource: vm-attempt1-native.xml
  - resource: header-attempt1-native.xml
  - resource: historical-tests.zip
  - resource: policy-decisions.json
  - resource: parent-review-provenance.json
  - resource: ../../../../agent-workflows.md
status: stable
---

# W24 countdown characterization baseline

This packet is `COMPLETE_BOUNDED_COUNTDOWN_BASELINE`: 16 baseline cases pass through the normal named runners, with zero failures, errors or skips. These characterize the existing countdown and header. They are not GREEN evidence for the accepted elapsed-time policy, and no production implementation occurred in this phase.

| Archived native result | Cases | Runner exit | Suite timestamp UTC |
| :--- | ---: | ---: | :--- |
| [ViewModel baseline](vm-attempt1-native.xml) | 8 PASS | 0 | 2026-10-18T15:41:48.314Z |
| [Header baseline](header-attempt1-native.xml) | 8 PASS | 0 | 2026-10-18T15:42:12.646Z |

The [ViewModel execution](vm-attempt1-execution.json) records 90 distinct one-second ticks, zero completion and no negative/reloaded zero restart, reset/restart isolation, cancelled pending writes after clear, and pause/reset before launch dispatch. The existing pause discards its elapsed fraction: after pausing at 1,750 ms with 89 displayed, resume waits a new full second. Holding one actual delayed continuation while virtual time reaches 5,100 ms produces 89 when released, rather than the elapsed policy's 85. These old-behavior assertions are a historical baseline and must not be treated as the future policy oracle.

The [header execution](header-attempt1-execution.json) uses the actual Compose header under desktop Robolectric SDK 34, native graphics and 400 by 1,400 dp qualifiers. Public `TextLayoutResult` semantics check actual text and style color, with actual start/pause/reset callbacks. Null defaults to `01:30`; 90/60 seconds display `01:30`/`01:00`. Running 0/15 are urgent; stopped 0/15 and running 16/60/90 use the primary color. This is bounded software text/style/callback evidence, not device or background-lifecycle testing.

The [archive verification](native-archive-verification.json) checks the exact two source ZIP inventories and payloads, source pre/post/live pins at this freeze, native XML identities and timestamps, extracted system text, runner exits and retained closed stream copies. [Historical test payloads](historical-tests.zip) retain both exact test sources. The external test pins are freeze-time historical identities. A separately authorized elapsed phase may archive/remove the old VM characterization and replace its old-policy expectations; the header characterization stays unchanged. This report deliberately cites immutable archives instead of linking the live old VM test.

The original [pre-run handoff](native-handoff.json), [source observations](source-findings.json) and [cached API review](cached-api-review.json) remain unchanged historical preparation records. Their NOT_RUN labels describe preparation time and are superseded only for the two actual captures recorded here. Native live streams were written in unique retained SYSTEMTEMP directories and copied after process exit. Closed-copy hashes are rechecked here; live-temp reread is NOT_RUN, and original `copy_matches_temp` values are capture-process observations only. Full Gradle streams remain UNAVAILABLE through the normal runner. No init-script/DI bypass was used.

Both [user policy decisions](policy-decisions.json) are now accepted: elapsed running time includes background/delayed wakes, paused remaining milliseconds are preserved, displayed seconds use ceiling, and the monotonic deadline is captured at action time. Future partial saves should report failure and allow safe retry through existing stores; rollback is not selected. [Parent provenance](parent-review-provenance.json) records the retained handoff; original mailbox bytes are UNAVAILABLE. Older frozen unanswered-policy notes remain historical. Immediate next work is separately reviewed regression-first elapsed countdown implementation. W18 stopwatch, stage time-limit wiring and lifetime contracts remain unchanged.

[Final preservation](final-preservation.json) permits only the generated global reference index among 12,184 inherited regular files: 12,183 unchanged, zero missing; the only additions outside this leaf are the two owned test files. HEAD, Git index, shared indexes and staged/unstaged binary diffs remain unchanged. All preexisting owned artifacts retain their original bytes. The current discovery index and both current test identities are external freeze pins, with exact test payloads archived.

[Documentation gates](documentation-gates.json) record actual documentation/OKF/index results after all referenced records exist. Shared helper regressions and strings checks are NOT_RUN because no shared helper or resource changed; no application tests were rerun in this documentation phase. [Freeze verification](freeze-verification.json) checks the inherited/owned/archive boundaries before the final manifest and sidecar.

The [restart handoff](restart-handoff.json) retains APP02/U07 plus velocity overflow, H04 fresh-owner restore, B13 docs, U19/U24 copy and final consolidation. Source publication remains STALE and must be LAST after remaining software writes. Physical work is DEFERRED; science and performance are NOT_ASSESSED. A04/W11/W20 dispositions remain unchanged. No commit, install, ARTEMIS, device/ADB action, cache deletion or reset occurred.
