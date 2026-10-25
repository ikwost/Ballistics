---
type: Reference
title: Target async repair stopped design checkpoint
description: Preserves an untested production candidate and the configuration compatibility blocker before structural regression work.
tags: [target, audit, asynchronous]
sources:
  - resource: stopped-candidate.diff
status: draft
---

# Target async repair stopped design checkpoint

Status: INCOMPLETE. Sole writer released after preserving the candidate; this is not a GREEN repair or final approval.

The baseline was captured before edits in baseline-status.txt, baseline-diff.patch, baseline-pins.json and baseline-source/. The authoritative RED packet SHA256 is 04B8D309870D46C286916A7F1607245BC65D0AAE768FD5B8DF755BCDF0781493; all 130 artifact pins matched. The initial six production source hashes matched the transported HIGH handoff. Current frozen tests and fixtures were copied without editing.

Four production files were changed: TargetAnalysisViewModel.kt, TargetDomainStateHolder.kt, util/TargetImageLaunchers.kt and new TargetImageOperationOwnership.kt, all in :feature:target:impl. The stopped candidate and its source pins are archived separately. Baseline comparison found only the three existing production file changes; the new holder is separately pinned. No other baseline file changed.

The candidate introduces a ViewModel-owned identity coordinator, composition leases and internal actions through the unchanged onAction signature. Public source occurrences, Clear, import, scanner start/discard and acquisition revoke older publication. Crop/import tokens are captured before coroutine entry; both result branches are checked with their effect bundles. Byte-copy URI promotion uses a narrow holder method preserving geometry. Already-entered saves are unchanged.

The launcher candidate uses immutable request slots for the tested single-outstanding-contract boundary and retains managed result registration. HIGH initially approved that bounded design, then identified a concrete configuration compatibility blocker: local remembered slots and lease vanish on Activity recreation while the managed saved registration key survives. Unconditional disposal invalidates ownership, and null-slot guards suppress a legitimate restored gallery/scanner/permission result. Retaining rememberLauncherForActivityResult alone does not preserve baseline restored-result behavior. This known software loss cannot be qualified as physical NOT_RUN. A fresh bounded structural regression/design phase is required before accepting this code.

Two outstanding results of the same arm/contract returning out of order remain OPEN and unexecuted; slots do not prove association. No new launch restriction or registry migration is authorized. Main-thread handling of SDK callbacks and public actions also needs explicit review: synchronized check-plus-bundle prevents ownership races but does not itself marshal arbitrary callers to Main. Cache promotion alone explicitly marshals Main.

Verification: authoritative packet pin check PASS (130/130); baseline preservation comparison PASS for untouched existing files. Native named tests NOT_RUN (stopped for structural compatibility blocker). Documentation and OKF gates NOT_RUN (incomplete design checkpoint). Hardware, providers, scanner SDK/download, process-death/config ownership, physical calibration, performance, DI and scientific accuracy remain NOT_RUN. No tests/oracles, Gradle, resources, routes, audit ledger, schemas, unrelated source, cleanup policy or commit changed. No ADB, emulator, ARTEMIS, install, deletion, process kill or direct Gradle test ran.

Next: parent schedules fresh structural REG and HIGH design review, with explicit writer ownership. Preserve candidate diffs; no whole-file automatic restore was performed.
