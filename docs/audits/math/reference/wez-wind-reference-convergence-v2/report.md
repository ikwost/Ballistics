---
type: Audit Scientific Reference
title: WEZ wind segmented reference convergence V2
description: Records all twenty-one point-mass cases meeting unchanged convergence limits under a prospectively frozen segmented precision pair.
tags: [audit, science, wind, convergence]
sources:
  - resource: protocol.json
  - resource: source-register.json
  - resource: independent_reference.py
  - resource: reference-raw.json
  - resource: comparison.json
status: draft
---

# WEZ wind segmented reference convergence V2

The new prospectively frozen numerical pair passes every original channel limit for all21 cases and both dry-zero residuals. Independent read-only process verification reproduces the two numerical artifacts exactly. Generation and verification each exit0, with empty stderr and no warnings captured. This is conditional numerical reference convergence; readiness for application acceptance remains pending HIGH review. No application output or native test was generated or compared, and the original S1 failure remains unchanged.

## New hypothesis and immutable physical contract

The [protocol](protocol.json) was frozen at2026-10-16T08:59:21.693330Z, SHA256 `F49F4EFF8D1DB1CD1E9A674CC98F61BC858C07B032F363A246039168C9940DAB`, before any new integration calculation. It retains the complete original S1 point-mass contract exactly and supersedes only its integration/reference-reuse implementation. The old [S1 manifest](../wez-wind-scientific-acceptance-v1/review-manifest.json) remains `6832337A0C354016762F60771BC9142798DE6B029798270C549D7E9C3FF5B8E5`; its original protocol remains `85458CEC13070CA15958F2E407E4B9CE11FB95FAB7FEDB8C8FDCC2651FD638CD`. Their failed speed/air-speed maximum `2.0249731846888608e-6m/s` versus `1e-6m/s`, failed cells, generated/verified exit1, warnings and local checker STOPPED3 remain historical evidence, without retrospective PASS or rerun.

The new hypothesis is that piecewise-linear Cd slope corners may benefit from explicit numerical step segmentation. That is not an assertion that corners caused the old discrepancy. Segmentation and tighter solver settings change together here; the result does not isolate either as a causal mechanism. One new scientific pair was generated and verified, with no tuning or second pair.

All model inputs remain identical:79-node G1 Cd table with linear interpolation and endpoint clamping; BC.5 with conventional SI normalization; MV800m/s; mass168gr; sight.0381m; current-model100m dry zero at15C/1013.25hPa/RH0; live15C/1013.25hPa/RH50; gravity9.80665m/s2; level look/latitude0/azimuth0 with live Omega=(7.2921159e-5,0,0). The x-forward/north,y-up,z-right/east frame and clock0/3/9 physical air vectors are unchanged, retaining Coriolis. The grid is range100/800/1000m by wind4.47/30m/s by clock0/3/9, plus one rotating calm control per range. Spin/cant/lead/separate hold corrections/AJ are not six-state physical outputs. No physical z versus total angular hold comparison occurs.

The immutable older reference module supplies verified constants/table and the atmosphere function only; neither its main nor its old compute/integration routine runs. The new numerical implementation imports no Kotlin or application algorithm. The ideal-moist/Magnus atmosphere, conventional drag model, empirical limitations and unverified wind/WEZ policies retain their prior qualifications. Old analytical controls are not rerun: root relays provisional reused-context acceptance for conditional diagnostics, not empirical or exact fixed-seed Java/Float familywise probability calibration. The inherited book-band failures remain unverified expectations, with no tuning target inferred here.

## Preregistered numerical mechanics

Both modes use DOP853 with explicit restart at each descending Mach-table knot. Normal settings are rtol1e-12/atol1e-13/maxstep.00125s; strict settings are1e-13/1e-14/.000625s. The downrange event stays active on every segment. Event roots use solve_ivp's DOP853 continuous interpolant/internal root solver, explicitly registered before execution; terminal states use y_events/t_events, never an added linear station interpolation.

The initial node is strictly lower than the initial air-relative Mach. At a terminal knot, the exact complete event state and absolute time restart the solver while the monotone node index decrements once. The code neither recomputes a potentially repeated initial node from rounded Mach nor nudges time/state or modifies Cd. Downrange event priority and an explicit no-progress/segment guard protect termination. [Raw evidence](reference-raw.json) retains each segment's accepted times/full six-state meshes, Mach/rate/domain margins, event roots/residuals, nfev/njev/nlu/status/message, all zero-root trials and final residuals. The roughly42MB artifact is intentional complete numerical evidence, not a global workspace archive.

The model is not silently assumed to have globally monotonic Mach. For air-relative u=v-w, the registered bound is `d|u|/dt <= -k*Cd_min*|u|^2 + g + 2*|Omega|*|w|`, where `k=pi*rho/(8*BC_SI)` and Cd_min is the positive minimum of the same clamped table. The cross term follows because u dot (Omega cross u)=0. Above the corresponding critical speed, this bound proves strict decrease. A terminal critical-speed event would mark the entire reference unsupported/FAIL if that domain boundary occurred before range. Every live case and every dry-zero trial remained inside the registered domain and reached range; no case was removed. Mesh diagnostics and event consistency are separately summarized in [artifact checks](artifact-checks.json).

## Actual convergence and reproducibility

| Channel | Maximum normal/strict absolute difference | Unchanged absolute limit | Result |
| --- | ---: | ---: | --- |
| Signed drop | 6.021778631293273e-10m | 1e-6m | PASS |
| Physical lateral | 1.4503811485155893e-9m | 1e-6m | PASS |
| Ground speed | 2.858729430954554e-8m/s | 1e-6m/s | PASS |
| Air-relative speed | 2.858729430954554e-8m/s | 1e-6m/s | PASS |
| Event time | 6.583089628975358e-11s | 1e-8s | PASS |
| Physical Mach | 8.389422490040488e-11 | 1e-8 | PASS |
| Ground kinetic energy | 1.2618534128705505e-7J | 1e-4J | PASS |

Normal dry-zero residual is `-1.0221508426992709e-13m`; strict is `1.3812965646910506e-14m`, each below the unchanged1e-9m limit. The full21 by7 signed and absolute comparisons and exact original limits appear in [comparison](comparison.json). All42 live solves reached the requested range. The cohort includes every old failed calm800/calm1000/30m/s-clock3-at1000 case, without a case selection change. Neither the future application engineering bounds nor any probability, wind, Cd, zero or physical-model parameter was relaxed.

[Generation](generate-execution.json) ran the exact pinned script under the existing `.venv-math`, Python3.14.7/NumPy2.5.3/SciPy1.18.0, from09:00:53.387563Z to09:01:21.908310Z, native0. [Read-only verification](verify-execution.json) ran09:01:55.534129Z to09:02:24.212534Z, native0. Both record command argv/cwd, script/protocol/source pins and complete separate Python OS stdout/stderr hashes. Script SHA256 is `8910705DC62A05D5139AA2D4C25CA402C5F89A1331FAE2848994E714A0F3C6A7`. Each stderr is the empty byte stream. Verification uses a new process with the same frozen method/inputs and exact JSON artifact equality; it establishes reproduction, not a second independent physical theory or an error bound. Numerical convergence is a separate result of the normal/strict pair.

## Canonical primary URL correction

The canonical primary [JBM G1 Cd/Mach TXT](https://jbmballistics.com/downloads/mcg1.txt) was retrieved as79 web-text lines. The [JBM download index](https://jbmballistics.com/downloads.html) identifies the G1 table's columns and BRL provenance. Existing raw local G1 bytes remain SHA256 `0E40F44240ABC62427065D5BF2DB67FE4522A093E8A9A6C839F2ACC930074635`; no new byte-pinned web download is claimed. The old S1 register's `/ballistics/downloads/text/mcg1.txt` address is historical incorrect/404 metadata relayed by root; it is corrected prospectively in this new protocol/report without modifying or repinning that frozen register. No primary-source prose is quoted verbatim.

## Preservation and review limits

[Source registration](source-register.json) freezes15 current relevant inputs/held shared views and86 old S1/A05 repair packet files, with HEAD/raw-index/status. It reuses old artifacts without duplicating the global11,126-path baseline. [Preservation](preservation.json) records actual current-source/protected-packet checks and exact status equality excluding only this new leaf. Old A05 and other review material are preserved for ownership verification only; no W15/U06/A05 reviewer rows or unrelated proof payloads are mixed into this scientific packet. Application/test/old scientific sources and shared indexes/progress remain read-only.

`local-validation.json` separately records this new leaf's strict UTF-8/no-BOM, JSON/frontmatter/local-reference and deterministic leaf-index checks after referenced files exist. This is a distinct bounded checker; the old S1 checker remains STOPPED3 and was not called a fourth time. Ordinary repository docs/helpers/strings gates, routing/matrix/current source-pair publication and all application/native/analytical/device tests remain NOT_RUN. Import/default/verify write no numerical artifacts; explicit generation/captures use unique exclusive new-leaf files, with no cleanup or overwrite fallback.

This reused Sol6.1 MEDIUM execution satisfies the new numerical pair's declared limits only. Separate HIGH method/source/assumption review is pending, and the required fresh-context review remains unavailable/open under the reported service cap. No S2 application acceptance, empirical field accuracy, universal WEZ/wind/Didion/gust calibration, physical/device parity, performance or release claim follows. No dependency install, build, emulator/ADB/ARTEMIS, cache deletion, process kill or commit occurred. Writer release and a final manifest complete this bounded evidence task, with no other task started.

### [AGENT_HANDSHAKE_RESPONSE]

Agent: ballistics-math-auditor, precision-v2 executor (explicitly reused MEDIUM context)
Status: COMPLETED (bounded numerical execution; HIGH readiness review pending)
Attempts: one generation of the new normal/strict pair; one read-only exact reproduction process; no tuning
Files Touched: new wez-wind-reference-convergence-v2 packet only
Verification: generation PASS0; verification PASS0;21cases by7channels and both zero residuals PASS unchanged limits; preservation/local metadata/index outcomes recorded separately; application/native/device NOT_RUN
Summary: new conditional numerical convergence PASS; original S1 FAIL and STOPPED3 intact; no app defect or prior-failure cause inferred; separate HIGH/fresh-context requirements remain open.
