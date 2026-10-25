---
type: Reference
title: W20 historical native regression preparation
description: Preserves the superseded W20 native regression preparation record and its exact archived source.
tags: [audit, historical, w20]
sources:
  - resource: w20-native-plan-v1.original.snapshot
status: deprecated
---

## Historical preparation record and supersession

This deprecated concept preserves the original preparation record verbatim below.
Its preparation-only statements describe that earlier stage and are not current
execution or authorization claims. Subsequent source and native execution evidence
is recorded in [the source review packet](w20-source-review-packet-v2.json), and
the six reviewed documentation appends are recorded in
[the documentation review packet](w20-documentation-review-packet-v2.json).
This metadata wrapper supersedes the bare historical Markdown live path; the
[archived source](w20-native-plan-v1.original.snapshot) retains its exact bytes,
SHA256 94A27BD099EA676593667D89B3036DF8AF4E042F79FB3DE953FA5FD8F184BEBE.
The complete original body follows unchanged.

# W20 frozen native regression preparation

Production remains byte-exact to the original snapshot, SHA256 E395EB7689AAD87500CCAB0AB9658B27EE4A019668A488CD2BC61391776B651A. Candidate SHA256 2286A1CF236968901EE745CF28EA9D8DC0B407A91A2EA00D3BE01273FB316A6B has five unified hunks, comprising six conceptual operations. Exact changed bytes and independently equal untouched segments are recorded in w20-strict-diff-prep-v1.json. No inverse script was executed.

The new actual public-view fixture is app/src/test/java/com/eli/ballisticspec/ui/sniper/TurretCapacityWithdrawalTest.kt, frozen SHA256 80D1F0A2E327E0275F6D7A646C110721C116727B48ABCD76B23F76DC622ABFAD. Six tests: three no-REV increment cases, elevation annulus, windage annulus, and existing presentation/toggle/reset compatibility. Expectations derive from absent revolution-capacity metadata and retained drawing/interaction contracts, not from candidate output.

The controlled 480dp host preserves existing 88dp knob geometry. Actual direction/count/CLK semantics bounds locate the center; radius33..46dp includes rim/grooves and excludes center primary direction text. Pure primary blue (>0.8 blue, <0.2 red/green) must be absent. Neutral nonblack pixels (>0.2 red, channel differences <0.02) must independently be present, preventing a blank rendering pass. Each knob has its own test to preserve genuine baseline evidence even when the other assertion fails. No production test tags or new APIs are added.

The existing invocation-only nonincremental/Koin bypass harness is cloned with new CREATE_NEW evidence names in w20-native-red-v1.init.gradle. DI validation remains NOT_RUN. Named runner plan passed without launching Gradle:

```powershell
& ./scripts/agent/run_test.ps1 -Class TurretCapacityWithdrawalTest -Module :app -InitScript docs/audits/math/reference/w20-native-red-v1.init.gradle -NoConfigurationCache -q
```

Execution is withheld until actual HIGH preparation review. No test output has been observed; no source application is authorized yet. Preserve test/oracle bytes after output. Unrelated WindRoseDialTest.kt and ReticleStageOverlayWithdrawalTest.kt visibly lack earlier sections but match baseline pins; report any resulting compilation blocker without repairing them.

Native software paint and control evidence does not establish physical optic revolutions, device/GPU/IME/lifecycle behavior, localization quality or measured runtime/allocation. No emulator/ADB/ARTEMIS/commit/cache deletion is scheduled.
