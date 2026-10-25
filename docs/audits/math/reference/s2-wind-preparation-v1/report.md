---
type: Audit Report
title: S2 wind acceptance preparation
description: Freezes the bounded wind test and literal STRICT fixture before independent review and native execution.
tags: [audit, ballistics, preparation]
sources:
  - resource: ../nondevice-review-checkpoint-v2/future-wind-hold-plan-relayed.txt
  - resource: ../nondevice-review-checkpoint-v2/future-wind-hold-supplements-relayed.txt
  - resource: ../../../../../core/domain/src/test/java/com/eli/ballisticspec/domain/util/SniperWindAcceptanceTest.kt
  - resource: ../../../../../core/domain/src/test/resources/wez-wind-reference-convergence-v2-strict-derived.json
status: draft
---

# S2 wind acceptance preparation

PREPARATION ONLY. The new test/resource are concrete preregistration artifacts;
compilation, native execution, application numerical results, the independent
bit-for-bit source join and fresh HIGH code review are NOT_RUN. No production
code or existing test changed. No accuracy or application PASS is claimed.

Preparation resumed on 2026-10-17 after the usage interruption. No task-owned
packet, resource or test existed on resumption. Baseline full tracked/index
diffs, status, HEAD and five target source pins were captured before authoring.
The source hashes match the saved planning observations. Inherited dirty work
was preserved. No commit, install, ARTEMIS, ADB, device, emulator, cache deletion
or native test invocation occurred.

## Fixed scope

All21 STRICT rows retain source order: ranges100/800/1000, each calm control
followed by wind4.47/30 m/s at clocks0/3/9. The literal compact resource is
155092 bytes, SHA256
`8434233630CAB71EEDBFE99E6A03E24182176926A47EF3D98B337FDF989FA155`.
It is a DERIVED selected semantic view, not a byte-identical whole-file copy.
Python serialization preserves binary64 leaf values and integer/float/null/
string types, but not original decimal spellings. Every retained data leaf has
an explicit source identifier and JSON pointer. Calm clock remains null in the
oracle; the explicit public application input uses clock0.

The stdlib-only extractor verifies raw/protocol/register/generator/comparison
hashes and manifest registration before parsing. It rejects duplicate keys and
nonfinite values, selects allowlisted fields, and exclusively creates its output.
It imports neither the generator nor application code. No reference model was
rerun. Full meshes and root trials remain in unchanged original sources.

Raw source:42015442 bytes, SHA256
`59321B374ED95FA71FA0BDAEC6529DE89CABE33E60EE7EFD4CD07513924808B0`.
Original manifest:
`1CCFA64146E3A179A852192CC459804C8AE9D420F1A433091AAC72B12D34FF6A`.
Protocol:
`F49F4EFF8D1DB1CD1E9A674CC98F61BC858C07B032F363A246039168C9940DAB`.
The full other provenance pins and original source paths are in resource metadata.

Six engine acceptance channels use max(absolute, relative*abs(reference)):
drop(.002m,2e-5), lateral(.002m,2e-5), ground speed(.02m/s,2e-5),
time(.00002s,1e-5), Mach(.0001,2e-5), energy(.15J,4e-5).
Air-relative speed is diagnostic ONLY with no acceptance tolerance. The public
solver exposes five corresponding channels, excluding physical lateral and
independent airspeed. No physical-z/total-angular-windage comparison is made.

The engine driver resets the exact reference initial six-state vector, uses
literal Double wind/atmosphere/Omega, G1 BC.5 and cdf/dsf1, with fixed dt.0005s,
20000 steps/10 seconds and positive finite forward progress. It linearly
interpolates all six state channels and time at the target station. G1 ignores
the area parameter; the explicit zero area is no physical-area inference.
Ground norm drives speed/energy; air-relative norm drives Mach. The public
path has its separately explicit dry-zero/live-moist Float context and all
physical target inputs. Direct/explicit-overload use-case equality across21
rows is transport evidence only; the profile overload is outside this scope.

Runtime hashes the compact resource before parsing and validates exact21
inventory and fixed tolerance declarations. Every row prints expected/actual,
signed/absolute error, tolerance/status for seven engine and five public
channels, plus forwarding status; runtime errors print missing-channel NaNs.
Aggregate physical assertions follow all21 row diagnostics. No expectations
come from application outputs and no bounds were tuned.

## Preparation checks and limits

`preparation-checks.json` records actual local Python AST, strict JSON hygiene,
round-trip type/float-bit, pointer-map leaf coverage, source-pin and preservation
checks. These are author structural checks, not the required independent source
join or Kotlin compilation. The first extractor attempt exited1 before output
publication because its status assertion incorrectly expected CONVERGED;
inspection showed the frozen literal PASS. The assertion was corrected, then
one extraction succeeded. Added explicit inventory input checks were exercised
through an output-suppressed in-memory extraction; no oracle changed.

The authored test and resource are archived byte-for-byte before manifest freeze.
Future compile/driver corrections must be separately disclosed and re-pinned;
do not silently rewrite the oracle or fixed bounds. Original sources/checkpoint
remain immutable. Discovery indexes use the existing deterministic renderer;
the old reference navigation is archived in a ZIP before its navigation update.

`ROOT_RELAYED_HIGH_PLAN.txt` is a root-transcribed prospective, unrelated
documentation repair handoff. It performs no helper repair and is not the
original reviewer byte artifact. The inherited docs gate FAIL38 for the old
u06 contextual snapshot links was not rerun or repaired. Ordinary metadata and
discovery rules remain active.

## Required handoff

Fresh HIGH must independently load frozen source/derived bytes, reject missing/
extra fields and wrong pointers, and compare every leaf's exact type and each
float via binary64 bit equality, including all21 indices/order. It must not
import the extractor or execute a numerical model. HIGH must separately review
the application mappings, interpolation driver, fixed bounds and full explicit
forwarding inputs. Only after approval may a fresh named-class native run begin,
with pre/post source/test/resource pins, complete file-backed runner captures
and fresh named-class XML. On RED preserve all outputs and stop for disposition;
do not tune tolerances or repair production. Existing Gaussian/native results
were not repeated. WEZ nominal wind/direction, angleSD, true-click policy,
empirical scalar wind/AJ/spin calibration and physical-device parity remain
separate OPEN/NOT_RUN work.

### [AGENT_HANDSHAKE_RESPONSE]

Agent: test-engineer / bounded math preparation
Status: COMPLETED (preparation only)
Attempts: two extractor publication attempts; zero native attempts
Files Touched: new test/resource and task-owned packet; reference navigation index
Verification: local preparation checks PASS; native/compilation/independent HIGH join NOT_RUN
Summary: fixed preregistration complete, fresh HIGH review and execution pending
