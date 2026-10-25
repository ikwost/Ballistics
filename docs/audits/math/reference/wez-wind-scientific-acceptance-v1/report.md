---
type: Audit Scientific Reference
title: WEZ and wind independent reference checkpoint
description: Records converged analytical controls and a failed point-mass reference convergence gate before application acceptance.
tags: [audit, wez, wind, science]
sources:
  - resource: protocol.json
  - resource: source-register.json
  - resource: independent_reference.py
  - resource: fixtures.json
  - resource: comparison.json
status: draft
---

# WEZ and wind independent reference checkpoint

S1 supplies independent Wilson, Gaussian target and wind-vector controls that meet their numerical agreement limits, pending independent HIGH acceptance. The point-mass group is **NOT_READY**: ground and air-relative speed differences exceed its frozen normal/strict convergence limit. Overall S1 scientific acceptance is **INCOMPLETE**; S2 application comparisons and tests are **NOT_RUN**. No application, test, resource, build, persistence, routing, matrix or current source-scan artifact changed.

## Prospective protocol and provenance

The [protocol](protocol.json) was frozen before numerical execution at SHA256 `85458CEC13070CA15958F2E407E4B9CE11FB95FAB7FEDB8C8FDCC2651FD638CD`; [source registration](source-register.json) records UTC and thirteen raw source/reference/XML pins with flat byte-exact snapshots. All six root-required hashes matched. The new interpreter checks Python3.14.7, NumPy2.5.3 and SciPy1.18.0 from the existing `.venv-math`. No dependency was installed. The older independent generator is imported only for verified pure integration/atmosphere functions; its guarded main and its old compute function are never called. The old fixture and table remain unchanged. Application snapshots establish API/context only and supply no expected numerical outputs.

The source register distinguishes pinned local evidence from live URL consultation. [AB Analytics Build068](https://appliedballisticsllc.com/wp-content/uploads/2019/11/Applied-Ballistics-Analytics-User-Manual.pdf), printed pp18-20, describes both approximately 95-percent uncertainty in prose and one-sigma precision in its table. A specific external dataset therefore needs explicit convention conversion. This manual does not identify the exact book edition, page, table and configuration supporting the inherited probability bands. Existing fields named SD already represent standard deviations; this packet authorizes no global division by two. The PDF text and p19 screenshot were requested through the web tool; no new byte-pinned PDF download is claimed.

The [NWS glossary](https://forecast.weather.gov/glossary.php?word=wind) distinguishes observation averaging, instantaneous gust and wind-FROM direction. It supplies no universal gust/average multiplier. Its live consultation is separately qualified from the existing pinned G1 table and reused NIST/NASA/Sierra provenance. No primary source is quoted verbatim here.

## Analytical controls

Wilson uses n1000/z1.96 and k0/1/500/999/1000. Decimal60 center/half-width calculations agree with independently formed binary64 score-quadratic roots within `1.2878587085651816e-14` probability, below `1e-12`. Existing NIST controls and their historical tests remain protected; this is not new primary-source discovery or new app execution.

The ideal isotropic Gaussian controls use rifle precision3.02MOA, EXTREME_SPREAD_5_SHOT divisor3.02, range1000m, Mach2/Sg2, RETICLE_HOLD, aspect0 and every other SD explicitly zero. Custom TargetDimensions are supported: IPSC_A_ZONE uses the supplied rectangular bounds and CIRCULAR_GONG uses the supplied ellipse axes. No preset factory silently replaces them. Binary32 representation yields per-axis sigma `0.2908880114555359m`; dimensions are `58.1776008605957cm` or `116.3552017211914cm`. Ideal and represented probabilities are both retained in [fixtures](fixtures.json), along with rounded intermediate bit patterns. Erf/expm1 agree with independent quadrature within `2.7755575615628914e-16` for the ideal controls, below `1e-12`.

| Shape | Ideal probability | Frozen future inclusive hits/1000 |
| --- | ---: | ---: |
| Square, half extent1sigma | .4660649426743921 | 398..534 |
| Square, half extent2sigma | .9110697462219212 | 870..947 |
| Circle, radius1sigma | .39346934028736663 | 327..461 |
| Circle, radius2sigma | .8646647167633873 | 816..909 |

The future acceptance family is four shapes times sixteen fixed seeds0..15, n1000 each, family alpha.001 and each tail alpha/(2*64). Exact discrete binomial quantiles use the represented probability envelope of plus/minus1e-6; recorded outside-tail probabilities satisfy that allocation. No seeds were tried against the app and no retries to fit are allowed. All-zero-noise 1000/1000 and repeatability remain future deterministic wiring controls. These bands condition the present ES conversion and ideal Gaussian assumptions; they do not calibrate that divisor, approximate Java Gaussian/Float populations, mechanical gun accuracy or field hit probability.

Quadrature requested epsabs/epsrel1e-14 on the finite Gaussian integral and emitted a roundoff warning. The complete warning remains in the retained stderr, with its returned error estimates and the actual cross-method discrepancies. The warning is not suppressed and does not invalidate the separately evaluated analytic identities; independent HIGH review must assess its qualification. No requested tolerance was loosened.

For independent normal speed U=10m/s, speedSD1m/s and angleSD10degrees, C=U_sample*sin(theta_sample), theta=clock*pi/6. The exact characteristic-function moments and Gaussian quadrature agree within `1.4210854715202004e-14`, below `1e-10`. Clock0 mean0/variance2.9847908546318394; clock3 mean9.848845320868696/variance1.0154549909709516; clock9 has the negative mean and same variance. Full-crosswind angle variance remains nonzero at second order. This reference does not approve the current validated-but-unused angle-SD feature.

## Point-mass reference failure

The new G1/BC.5/MV800m/s/mass168gr/sight.0381m group contains eighteen range100/800/1000m by speed4.47/30m/s by clock0/3/9 cases plus three independently integrated calm controls. Both normal and strict modes use the frozen DOP853/root/event settings, six-state raw event arrays and root trials. The dry zero is explicitly T15C/P1013.25hPa/RH0: rho `1.2249781262066513kg/m3`, sound `340.29745594604435m/s`. The immutable older compute used fixed rho1.225/sound340.29. This source-qualified prospective context change matches the current named dry-zero adapter; it was fixed before reference execution and was not fitted to app outputs. The live atmosphere is T15C/P1013.25hPa/RH50: rho `1.2210819742834165kg/m3`, sound `340.7541614011652m/s`. The normal bore root is `0.0011876181886087494rad`.

The frame is x forward/north, y up, z right/east; wind FROM clock maps to physical air velocity `(-U*cos(theta),0,-U*sin(theta))`. Latitude0/heading0 retains Omega=(7.2921159e-5,0,0) and nonzero Coriolis components. Calm controls support incremental rotating-frame wind displacement; they do not remove rotation from the model. Ground speed and energy use ground velocity; physical Mach uses air-relative velocity. Spin, cant, moving lead, separate Coriolis hold corrections and AJ are excluded from six-state physical-channel comparisons. Physical z must never be compared directly with total angular hold. Gust nominal-trajectory lag remains a separate application policy.

| Channel | Maximum normal/strict difference | Frozen limit | Outcome |
| --- | ---: | ---: | --- |
| Signed drop | 2.8609536073531672e-8m | 1e-6m | PASS |
| Physical lateral | 4.317931256991869e-8m | 1e-6m | PASS |
| Ground speed | 2.0249731846888608e-6m/s | 1e-6m/s | FAIL |
| Air-relative speed | 2.0249731846888608e-6m/s | 1e-6m/s | FAIL |
| Event time | 4.152552302016943e-9s | 1e-8s | PASS |
| Physical Mach | 5.942621950083549e-9 | 1e-8 | PASS |
| Energy | 7.635737460987002e-6J | 1e-4J | PASS |

Ground-speed failures occur at calm800m (`1.254315748155932e-6m/s`), calm1000m (maximum above), and30m/s clock3 at1000m (`1.2102392474844237e-6m/s`). Full per-case signed and absolute residuals appear in [convergence residuals](convergence-residuals.json). No cause, physical defect or app error is inferred from this integrator-convergence failure. The predeclared engineering S2 bounds remain frozen and unused. A separately preregistered higher-accuracy reference protocol could be considered after review; this packet does not retune the solver, bounds or inputs.

## Actual execution and historical failures

There were three independent-script executions on the same frozen numerical hypothesis; no fourth was run. The first assertion failed before publishing fixtures: [first execution](generate-execution.json) and its [PowerShell merged error rendering](generate-stdout-stderr.txt) are retained. That first stream is not claimed as byte-complete separated child stdout/stderr. A capture-only correction then retained every computed array and a failing comparison before exit1; it changed no integration setting, source pin, input or tolerance. The later wrapper captures complete separated child byte streams.

The [retained generation](generate-retained-execution.json) exited1 with explicit convergence FAIL. The [read-only verification](verify-retained-execution.json) recomputed the frozen references, matched both JSON artifacts exactly after JSON tuple normalization, emitted the same warning and exited1 because the same acceptance gate fails. Reproducibility therefore passes while overall numerical acceptance fails. Import/default and verify write no fixture files; generation uses exclusive creation confined to this packet. The execution wrapper explicitly creates its new logs. No old generator main, application/native class, Gradle, device, emulator, ADB, ARTEMIS, install or commit ran.

The immutable BryanLitzWezBenchmarkTest history remains five tests/two failures/zero errors at2026-10-07T06:54:40.553Z:28.7% versus50..75%,7.5000005% versus15..35%. Prerepair values were33.399998%/9.5%. These are **FAIL against UNVERIFIED expected bands**, without exact book/configuration provenance, not established formula defects, PASS results or tuning targets. Nonzero inherited downrange/angle/cant/BC/temperature/pressure/inclination/azimuth SD defaults remain disclosed. Source and archived XML snapshots are unchanged.

## Preservation, review and remaining work

The [baseline](baseline-pins.json) covers11,126 existing tracked/nonignored untracked paths plus ignored test-result XML, with fresh HEAD/status/staged and unstaged binary diffs. [Parent navigation changes](parent-change-register.json) separately archive exact prephase progress/reference-index bytes before the root-authorized append and deterministic indexes. These two live views are intentionally changed; their old identities resolve to the explicit snapshots, not to unchanged-live claims. [Initial preservation and local checks](preservation-local-checks.json) disclose actual file, HEAD, staged diff, worktree diff, status and raw Git-index outcomes independently: preservation PASS, local-format FAIL because its own two output files did not yet exist during the link check. A preceding premature check started before navigation rendering finished and failed with missing parent-change-register.json; it wrote no artifacts. [Last local check](preservation-local-checks-final.json) also records preservation PASS and local-format FAIL because the newly named outcome file was itself linked before being written. This local-check hypothesis is **STOPPED3** after three failed invocations; no fourth was run. The generated files now exist, but that fact is not a retroactive PASS or a new gate execution. Later ordinary repository gates and HIGH review remain separate required checks. No scientific calculation or tolerance changed. Raw-index equality is established only for this S1 baseline interval; it does not establish U06 historical raw-index identity.

Ancestor writes waited for root's U06 evidence-correction approval signal. The appended U06 statement is a root-relayed HIGH correction receipt, not a new source/native review by this executor: raw historical Git-index identity stays NOT_ESTABLISHED and native21/21 PASS remains historical with no rerun. Broad documentation/helper/string gates are parent-owned batched work and **NOT_RUN** here; local metadata, links, strict UTF-8/no-BOM and deterministic selected indexes are checked separately. No scientific approval follows from those gates.

Independent HIGH source/assumption/fixture review is pending at freeze. Root reports fresh-thread creation is unavailable because of a service cap; any reused-context HIGH review must retain that provenance, and the fresh-review requirement remains open. Analytical controls are pending that review; point-mass remains NOT_READY. S2 literal app acceptance, nominal wind/direction use-case transport, unused angle SD, true-click context,60/40 wind weighting, ES divisors, transonic heuristic and W04/B16 universality remain separate OPEN/NOT_RUN work. W13's1.5 slider and W23's1.4 mirage gust multipliers are calculated estimates without universal calibration; independent manual average/gust pairs and metric footer policy are preserved. Mirage cues/ranges/calm sight-line remain unverified, and6.7m/s is the highest card's representative, not a13+mph ceiling. Empirical gust calibration needs height/averaging window/terrain/time observations that are unavailable. Physical/device checks remain DEFERRED.

### [AGENT_HANDSHAKE_RESPONSE]

Agent: ballistics-math-auditor, S1 reference executor
Status: COMPLETED (bounded evidence execution; scientific acceptance INCOMPLETE)
Attempts: 3 independent-script invocations on the frozen numerical hypothesis
Files Touched: new wez-wind-scientific-acceptance-v1 packet; root-authorized progress append and deterministic reference index
Verification: generation -> FAIL (1); read-only reference verification -> FAIL (1), exact artifact reproduction PASS; analytical agreement -> PASS; preservation -> PASS (0 scientific meaning); local format checker -> FAIL (1), STOPPED3 sequencing; selected deterministic index rendering -> PASS; native/app/device -> NOT_RUN
Summary: analytical controls converged pending HIGH acceptance; point-mass speed convergence FAIL, NOT_READY; no app output or tolerance tuning; fresh independent review and S2 remain pending.
