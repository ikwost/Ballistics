---
type: Audit Report
title: W24 elapsed countdown checkpoint
description: Records regression-first elapsed countdown implementation with bounded native protection and immutable source archives.
tags: [audit, countdown, evidence]
sources:
  - resource: native-archive-verification.json
  - resource: prepared-review.json
  - resource: parent-review-provenance.json
  - resource: ../countdown-characterization-v1/report.md
  - resource: ../../../../agent-workflows.md
status: stable
---

# W24 elapsed countdown checkpoint

This checkpoint is `COMPLETE_BOUNDED_ELAPSED_COUNTDOWN`. The independent HUD countdown now uses an injected monotonic clock backed by Android `SystemClock.elapsedRealtime`, an action-time deadline captured before coroutine launch, and a bounded state holder. Running time includes delayed/background wakes; pausing preserves exact remaining milliseconds. Displayed seconds use ceiling, and delays align with the next displayed-second boundary. Reset returns stopped90; starting at zero retains stopped0. Generation and cancellation guards prevent stale writes. W18 stopwatch, header rendering and stored stage time-limit wiring remain unchanged.

| Archived named result | Cases | Runner exit |
| :--- | ---: | ---: |
| [Elapsed RED](red-attempt1-native.xml) | 11: 5 failures, 6 compatibility passes | 1 |
| [Elapsed GREEN](green-attempt1-native.xml) | 14 PASS | 0 |
| [Header protection](header-protection-attempt1-native.xml) | 8 PASS | 0 |
| [Existing ViewModel protection](existing-vm-protection-attempt1-native.xml) | 33 PASS | 0 |
| [Actual runtime graph protection](graph-protection-attempt1-native.xml) | 1 PASS | 0 |

The RED used the minimal unused clock seam while retaining the old decrement loop. All eleven original RED test methods are byte-exact in GREEN; three GREEN-only cases add repeated fractional runs and stale/repeated-action protection, as checked by the [prepared review](prepared-review.json). The four GREEN named runs total56 passes with zero failures, errors or skips and no DI bypass. Each saved execution reports fresh XML, unchanged pre/post source pins and unchanged outside-leaf inventories. These are desktop software timing/state/graph regressions; actual device background/lifecycle delivery is NOT_RUN.

The [archive verification](native-archive-verification.json) independently validates all five exact source ZIP inventories and payloads, native XML identities/counts/timestamps, extracted system text and closed runner-stream pins. GREEN source payloads equal current freeze bytes. RED pins describe historical source bytes. SYSTEMTEMP streams were copied after process exit and retained; live-temp reread is NOT_RUN, and original `copy_matches_temp` values remain capture-process observations. Full Gradle streams are UNAVAILABLE through the normal runner. No application tests were rerun during documentation work.

The [frozen tick baseline](../countdown-characterization-v1/report.md) remains unchanged, including its136 owned records and manifest SHA256 `47BE44E878AB4DFAA13E317454936726296812C5164097734526EF42D572DB16`. Its three external pins are historical freeze identities. The removed old-policy VM characterization remains byte-exact in that packet's historical test ZIP; its live absence is authorized replacement, not evidence loss. The header test remains unchanged. Current sources are preserved in GREEN ZIPs for later authorized test/source supersession.

[Parent provenance](parent-review-provenance.json) records the accepted user elapsed/background/pause policy and parent-transcribed independent source review PASS without blockers. Original reviewer mailbox bytes are UNAVAILABLE; this report does not reconstruct them. The current feature-contract append is deferred to final parent consolidation: its older tick paragraph is historical and superseded by this checkpoint.

[Final preservation](final-preservation.json) compares the12324-file implementation baseline: four inherited source/test files modified, one old-policy test removed, three new production/test files added, and only the generated global reference index additionally modified. Every other inherited file retains its bytes. HEAD, Git index, shared indexes and staged diff remain unchanged. The implementation's authorized unstaged production/test diff differs from the old baseline; the documentation phase preserves that diff exactly. All preexisting records in this leaf retain their bytes. No other user file changed.

[Documentation gates](documentation-gates.json) record actual documentation, project OKF and deterministic-index checks after all referenced records exist. Shared helper and strings checks are NOT_RUN because no shared helper or resource changed. [Freeze verification](freeze-verification.json) repeats preservation and native/archive checks before the manifest and digest sidecar; those two files exclude themselves from owned records. External source/index pins are historical freeze identities and may be superseded by future authorized work.

The [restart handoff](restart-handoff.json) retains APP02/U07 safe retry plus global velocity overflow, H04 desktop fresh-owner restore, B13 docs, U19/U24 copy and final consolidation. Source publication remains STALE and must be LAST. Physical work is DEFERRED; science and performance are NOT_ASSESSED. A04/W11/W20 STOPPED3 remain unchanged. No commits, devices/ADB, ARTEMIS, cache deletion or resets occurred.
