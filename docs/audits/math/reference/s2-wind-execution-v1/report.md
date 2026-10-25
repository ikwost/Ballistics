---
type: Audit Report
title: S2 wind application reference comparison
description: Records the named native wind comparison and independent source-stable evidence review against frozen conditional references.
tags: [audit, ballistics, verification]
sources:
  - resource: ../s2-wind-preparation-v1/report.md
  - resource: ../../../../../core/domain/src/test/java/com/eli/ballisticspec/domain/util/SniperWindAcceptanceTest.kt
  - resource: ../../../../../core/domain/src/test/resources/wez-wind-reference-convergence-v2-strict-derived.json
status: draft
---

# S2 wind application reference comparison

PASS within the preregistered conditional model and engineering bounds. The exact
named unit command was `& ./scripts/agent/run_test.ps1 -Module :core:domain -Class
SniperWindAcceptanceTest -q`. Actual runner exit0 and fresh XML show one test,
zero failures/errors/skips at 2026-10-17T16:19:15.765Z. XML was absent before launch;
its SHA256 is66B4F1B3D0F45CB872C8ABF7ECE4C32C561BDB0B0D580393244E7D5B2E8B18C6.
This is fresh execution, not cached recovery evidence.

All21 frozen STRICT cases completed at100/800/1000m, with calm and4.47/30m/s winds
at clocks0/3/9. All126 Vector accepted channel results and105 public solver
accepted results PASS. Twenty-one air-relative-speed results remain diagnostic
only, without an acceptance threshold;21 explicit-overload forwarding results
equal direct solves and establish transport only. Physical lateral displacement
is never compared with angular windage.

The worst absolute public errors are4.033845e-5m drop,6.322300e-5m/s ground speed,
6.416546e-8s time,2.650583e-7 Mach and6.732109e-4J energy. Largest fractions of
the fixed acceptance tolerance are0.000920 for Vector and0.02017 for public
channels. Machine-readable per-channel maxima are in diagnostic-summary.json;
complete values and failures, if any, remain in XML and extracted system-out.
Neither oracle nor tolerance was adjusted after observing application outputs.

## Review and preservation

Fresh independent Sol6.1 High preparation review approved the test and the
compact derived fixture before execution. Its independent two-source join
verified919 retained leaves, complete pointer mapping/schema, exact types and
binary64 bits against the frozen raw reference and protocol. The test hashes
the compact155092-byte resource before parsing. No reference model was rerun.

The same independent reviewer continued with a bounded post-execution check;
that continuation is explicitly NOT a new fresh context. It independently checked
all21 rows, counts, expected-value bits, arithmetic, fixed bounds, fresh XML,
capture coherence and all30 prelaunch pins. Both review receipts are attributed
in high-post-review-relayed.txt; original mailbox byte identity is UNAVAILABLE.

Application production sources, protected existing tests, new test/resource and
the frozen preparation packet all remained unchanged through execution/review.
Full tracked/staged binary diffs and HEAD are checked before the explicit later
navigation/progress edits. navigation-before.zip preserves those prior bytes.
The preparation manifest's old reference-index pin is historical after discovery
navigation changes and resolves to that exact archive entry; the old manifest is
unchanged. No claim that the live index retains its old bytes is made.

## Actual attempts and limitations

The agent service rejected both a new Medium execution thread and a Medium
restart with its thread limit. The coordinator ran verification locally, after
disclosing that departure from the requested Medium execution arrangement.
No application code repair occurred.

Capture attempt1 failed before child creation because powershell.exe was absent
from PATH: NOT_EXECUTED, wrapper exit1. Its script/prelaunch remain unchanged;
the original traceback is in tool capture5ff85d, with repository provenance in
attempt1-launch-failure.json. Attempt2 used the installed absolute executable and
completed once, exit0. No failed native test, source change or tolerance change
is hidden by this launcher correction.

File-backed unique TEMP streams avoid daemon-inherited PIPE EOF hangs. Complete
runner stdout/stderr snapshots are retained at runner exit; full Gradle output
is suppressed by the existing run_test helper and remains UNAVAILABLE. Live TEMP
files are retained. No cache deletion, dependency installation, init-script/DI
bypass, unfiltered tests, commit, ARTEMIS, emulator or physical-device action ran.

Ordinary documentation/helper/string gates were NOT_RUN for this unchanged-tooling
verification step. The inherited verify_docs FAIL38 remains a separate pending
exact-context snapshot repair; old failure captures are unchanged. Local concept
metadata and the two required deterministic discovery indexes are checked during
packet finalization. Final source routing/matrix/source-pair publication stays
pending; the existing source pair is STALE.

This closes the bounded wind comparison, not empirical field accuracy, scalar
hold equivalence, spin/AJ calibration, WEZ wind/direction transport, unused angle
uncertainty, true-click context, physical-device verification or the remaining
nonphysical queue.

### [AGENT_HANDSHAKE_RESPONSE]

Agent: coordinator with independent ballistics-math-auditor review  
Status: COMPLETED for bounded S2 wind comparison; overall queue INCOMPLETE  
Attempts: one pre-child launcher failure; one fresh native run  
Files Touched: new execution packet, append-only progress, discovery index  
Verification: named class PASS(0), one test/all21 cases; independent checks PASS(0); ordinary docs/helper/strings NOT_RUN  
Summary: Conditional model conformance passed with unchanged frozen inputs; physical work deferred and remaining queue open.
