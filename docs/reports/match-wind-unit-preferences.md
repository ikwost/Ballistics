---
type: Implementation Report
title: Match wind unit presentation
description: Records qualified Match wind implementation evidence and the remaining actual-dialog validation gap.
tags: [sniper, units, validation]
sources:
  - resource: ../features/match-management.md
status: stable
---

# Match wind unit presentation

## Qualified checkpoint, 2026-10-21

Match rows and target-entry drafts consume the independent wind-speed preference.
Canonical actions and repository payloads remain metres per second. Blank wind
stays absent; explicit zero stays zero. Unit changes preserve accepted canonical
values and invalid drafts. Finite Double bounds are checked before Float narrowing.
Unit/session ownership guards reject stale callbacks after replacement or dismissal.
Settings changes perform no repository writes. No Match-to-HUD feature was added.

MEDIUM implementation and HIGH source/evidence review passed within this scope.
There are 28 unique passing host cases and 12 explicitly skipped diagnostic
methods. Actual rows and screen forwarding cover all four wind units and both
distance modes. Helper confirmation through the actual ViewModel verifies exact
repository payloads; it does not establish actual dialog interaction.

## Remaining dialog evidence

Actual CreateTargetDialog verification is BLOCKED in the host harness: setContent
stalls before interaction. Thread diagnostics show the paused-looper/choreographer
idling path but establish neither its cause nor a production defect. Three bounded
animation-control hypotheses were stopped. The twelve ignored diagnostic methods
are not passing acceptance tests. Actual confirmation, invalid-input recovery,
stale UI callbacks and reopen behavior remain for the consolidated matched-build
Antigravity assignment or a separately bounded harness investigation.

An earlier pristine-baseline attribution was withdrawn because its scaffolding
was not byte-frozen. Seven accidental non-ASCII changes during implementation were
restored exactly from binary baselines; the final unowned tracked diff matched its
frozen starting value. These diagnostics are retained separately from passing tests.

## Frozen evidence

Evidence directory:
`C:\Users\ikwos\AppData\Local\Temp\match-wind-units-20261021`.
HIGH review independently verified 165 packet files, eight live source pins,
three baselines, internal XML timestamps, Test execution events, native exits and
APK linkage. Debug assembly passed. APK SHA256:
`97f6ff8e37b908c36a795a2aeca87b556f09914e0ded51d8177042f96e1d3ac8`.
Packet manifest SHA256:
`6f31fbdb17cf0fa6bbac819c870b5fdccc275eb30a8483b5a459a5dcb040ea8a`.

This APK predates the subsequent density-altitude resource additions. Full device
acceptance and final source-scan consolidation are not claimed by this checkpoint.
