---
type: Audit Diagnostic Report
title: S2 mechanical Gaussian application diagnostics
description: Records three observed passing native tests and sixty-four fixed Gaussian cells, with separate recovered cached command outcome.
tags: [audit, wez, gaussian, diagnostics]
sources:
  - resource: protocol.md
  - resource: preexecution-pins.json
  - resource: native-attempt1-native.xml
  - resource: native-attempt2-execution.json
status: draft
---

# S2 mechanical Gaussian application diagnostics

The original fresh native XML records **3 tests, 0 failures, 0 errors, 0 skips**, all 64 shape/seed observations, four repeat controls and four zero-noise controls. The original runner exit is **UNKNOWN** because its PIPE capture waited for EOF after tests completed. A separately authorized identical recovery command returned **runner exit 0**, retaining the same XML bytes; it establishes no new native execution. These two outcomes remain separate.

The test consumes the byte-exact frozen S1 fixture (49,909 bytes, SHA256 F62B1AF66C83A26C21D891E96D656DD93805636E86488A4588377A5BEE16CA05), verifies its classloader-resource hash and Gaussian inventory, and uses the four literal represented dimensions and inclusive bands. All 16 seeds for each shape are collected before aggregate assertions. Hit counts, n=1000, complete finite 2000-coordinate arrays, deterministic full-array repetition and zero-noise centering are checked directly. The simulator is called with the mechanical nominal stub and all other uncertainties explicitly zero; no solver or use-case result manufactures the nominal context. See [the frozen protocol](protocol.md), [source freeze](preexecution-pins.json) and [actual original XML](native-attempt1-native.xml).

Original execution began at 13:56:23 UTC; XML timestamp is 13:56:47.689 UTC and its modification time precedes the 14:07:41 observation. The preserved observation and original prelaunch establish freshness independently of capture completion. [Observed XML provenance](wait-observed-native.json) and [owner diagnosis](capture-owner-diagnostic.json) retain that separation. The original helper's PIPE streams are UNAVAILABLE; no reconstructed runner output or inferred exit is supplied. Bounded thread diagnostics identified idle Kotlin and Gradle daemons; those processes were never terminated or changed.

Root authorized termination only of inner capture Python PID23132 after checking its exact creation time, parent and S2 command. Outer capture then unwound with launcher exit1, which is not the runner exit. [The recovery protocol](capture-recovery-protocol.md) froze one identical named command and file-backed capture. At 14:12:10–14:12:12 UTC that command returned0, with all thirteen pre/post pins unchanged. XML SHA256 remained 7CF714762B52DFE33A416D5F9E4C545EFA61C2BAE0A5E7EF7FFC5A6686AFCE86. [Recovery execution](native-attempt2-execution.json) explicitly records no new native execution established. Runner stream snapshots contain bytes available at runner exit; inherited descendant handles can write only to retained unique live TEMP files outside this frozen packet. Complete Gradle streams are suppressed by the unchanged runner and UNAVAILABLE. No further native runs occurred.

The executor is reused Sol6.1 MEDIUM after root reported fresh-executor service capacity limits. Separate fresh HIGH review remains required for this application test packet; reference readiness does not approve application acceptance. Historical/reference review receipts remain outside this packet for later authorized recording.

These results support bounded conditional ideal-IID Gaussian sanity diagnostics and fixed-seed deterministic wiring. They do not establish empirical ES-to-sigma accuracy, exact fixed Java/Float PRNG familywise coverage, field WEZ, physical accuracy or release readiness. Missing use-case wind/direction transport, unused angle SD and true-click context remain OPEN. No application production, build/dependency, old scientific/A05 packet or shared index/progress change was authorized. Original S1 point-mass failure and corrected-generator numerical NOT_RUN remain unchanged; no scientific model was rerun.

[Extracted observations](observations.json), [result summary](result-summary.json) and [scoped preservation](preservation.json) are produced from retained evidence without rerunning tests. Local metadata checks apply only to this new leaf; broad repository gates remain NOT_RUN pending the parent-owned batch.
