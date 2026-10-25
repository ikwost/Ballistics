---
type: Regression Report
title: W15 real chart label cache reproduction
description: Records real remembered cache growth and a failing current-epoch ownership policy on desktop Compose.
tags: [audit, chart, regression]
sources:
  - resource: protocol.md
  - resource: attempt2-observer-qualification.md
  - resource: attempt2-native-tests.xml
  - resource: attempt2-result-summary.json
status: draft
---

# W15_LABEL_CACHE_REG_V1 result

Actual SDK34 Robolectric NATIVE test execution reached the production chart and its real remembered map. Under unchanged style in one composition, checkpoints0/1/8/32/64 retained11/15/53/183/357 keys respectively. Each sample verified current cohort strings against actual TextLayoutResult.layoutInput.text, localized LOS key/text, and chart-only keyed ancestry after native Canvas capture. These are map entry counts and retained TextLayoutResult references, not heap/allocation bytes, GC, latency, jank or device performance.

The second native suite executed7 tests:6 PASS,1 assertion FAIL,0 errors/skips, native exit1. The sole failure is the predeclared SOFTWARE ownership policy: current epoch at most11 keys and no obsolete-result-only keys. The observational test and repeated-same-result, distinct-equal-label, style-reset, disposal/remount and unit-replacement controls pass. Style reset and remount restore11 current keys. Metric-to-imperial replacement retains17 keys, including6 obsolete metric keys, while drawing actual imperial labels with unchanged coordinate data. No numerical/scientific accuracy claim or production repair follows.

The first sandbox invocation returned5 before Gradle (Access is denied), with no existing class XML: NOT_EXECUTED. Approved standard-runner retry executed7 tests and all7 failed NOT_REACHED solely because compiler sourceInfo was absent; these are observer failures, not product RED. Attempt2 uses cached CompositionGroup.key objectKey semantics and a stable test-only chart wrapper; all observer checks pass. Every original failure, source snapshot, runner tail and XML is retained. The runner output is summary/tail, not complete Gradle stdout/stderr.

Timing qualification: attempt2 was launched immediately before receiving root's instruction to await separate HIGH observer review. This sequencing error was reported immediately. Retrospective qualification is pending; it must not be called preapproved. No third invocation occurred. The frozen software policy and fixture were not changed after results. A protocol source-link correction is disclosed in the attempt2 qualification note and exact original protocol bytes remain reconstructable.

Fresh attempt2 XML mtime is after invocation start (see preservation-checks.json). Production chart SHA remains2d12e2730dd949017c44aaf58e3541417debfd78c573e7fc7b2ac8e29e639868; existing Epoch test bytes remain unchanged. No production, resource, build, DI, dependency, emulator/device/ADB, ARTEMIS or commit action occurred. Historical frozen packets and current source pair remain untouched; earlier freshness is no longer asserted after these writes. Final whole-worktree route/matrix/source-pair refresh belongs to root after remaining authorized work.

Direct HIGH /root/review_w15_observer retrospectively APPROVED observer qualification (see high-observer-retrospective-receipt.json). Stable keyed scope does not alter cache epoch lifetime. This was retrospective approval, not authorization before attempt2.

Draw-evidence correction: cached ui-test1.12.1 WindowCapture.android.kt forceRedraw returns early for Robolectric fingerprints. Thus captureToImage alone does not force or independently count Canvas draws; the frozen test comment/protocol wording overstates that mechanism. Actual changed-cohort draw qualification is causal: every successive maximum X label400s m is larger than all earlier requests, and only the real production Canvas inserts its TextLayoutResult into the actual map. Every one of65 cohorts required that unique new current label. HIGH accepts all65 as actual draw evidence. Same-result and equal-label controls establish composition/capture cache stability without independent redraw counts. Frozen historical source/protocol bytes are preserved with this explicit correction.

Documentation: verify_docs.ps1 PASS(0):873 documents,2100 references,205 explicit resources,18 referenced test files,22 modules,7 roles; OKF project82 concepts,0 failures. The first documentation attempt failed1 by capturing its own still-open log under docs; the retained diagnostic records that invocation error. Retry captured outside documentation inventory and passed without helper changes. Ordinary discovery indexes were generated before manifest freeze. No helper behavior changed, so test_agent_tools.ps1 NOT_RUN; scientific/physical tests NOT_RUN and physical/device work DEFERRED.

Regression assignment COMPLETED with genuine software-policy RED and qualified desktop observations; production repair requires root's separate grant. Two native suites and one sandbox-denied launcher invocation were attempted. Existing Epoch compatibility execution is NOT_RUN in this reproduction assignment; its bytes are preserved for later repair. Root owns subsequent queue, route/matrix/docs and final source-pair refresh.
