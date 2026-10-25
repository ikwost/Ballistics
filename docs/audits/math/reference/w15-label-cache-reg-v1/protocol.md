---
type: Regression Protocol
title: W15 label cache reproduction protocol
description: Freezes actual remembered-cache observation and a current-epoch software ownership policy.
tags: [audit, chart, regression]
sources:
  - resource: ../../../../../core/ui/src/main/java/com/eli/ballisticspec/core/ui/components/chart/BallisticTrajectoryChart.kt
  - resource: ../../../../../app/src/test/java/com/eli/ballisticspec/ui/ballistics/BallisticTrajectoryChartCacheRetentionTest.kt
  - resource: ../../../../architecture/design-system.md
status: draft
---

# W15_LABEL_CACHE_REG_V1

HIGH planning receipt from /root/plan_final_reconciliation authorizes REGRESSION/REPRODUCTION ONLY for attached IDs W15,U19. Production, existing tests, resources, build configuration, historical proof and source pair remain unchanged. Locale.US is restored; SDK34 Robolectric NATIVE uses actual MaterialTheme and 400dp chart at one composition location.

Synthetic result epoch n uses s=n+1, distances0 and400s, deviations-50s and+50s in both stored physical fields, finite ordinary other values. Expected metric labels are -54s,-27s,0 cm,+27s,+54s, and 0m,100s m,200s m,300s m,400s m (without spaces before m). Imperial replacement retains exact coordinate data and changes labels to yd/in. These closed-form synthetic formatting expectations are a software oracle, not physical trajectory accuracy.

Cached runtime-android1.12.1 source verifies currentComposer.compositionData, CompositionData.compositionGroups and CompositionGroup.data/sourceInfo. Test-only recursive read inspection requires exactly one string/TextLayoutResult map with los_ key, chart ancestor source provenance, exact LOS key/layout correspondence and every current cohort label/layout. No map mutation, replacement measurer, production observer or copied cache exists. Native captureToImage of trajectory_plot precedes inspection; requested result identity must compose. Any observer failure is NOT_REACHED rather than product RED. Snapshots retain immutable key strings/count and identityHashCode only; they do not retain map/layout histories. IdentityHashCode evidence has the ordinary theoretical collision limitation.

Observation at epochs0,1,8,32,64 records real map identity, count, keys, obsolete current-result keys and provenance. All65 cohorts actually draw. A measurement test checks observation/identity only. A separate frozen SOFTWARE POLICY requires at most11 current-epoch keys (5Y+5X+1LOS requests, possible collisions) and zero obsolete-result-only keys. This chosen cache ownership policy is distinct from baseline observed behavior and numerical/scientific accuracy; no assumed failure count or growth total is prescribed.

Seven named methods cover observations, bounded policy, repeated same-result redraws, distinct equal-label results, style reset, disposal/remount without GC claim, and metric/imperial replacement. Repeated same-result control changes angular presentation only; equal-label copies change apex distance. Style changes onSurfaceVariant only. No retained heap bytes, allocation, latency, jank, GC or hardware claims follow.

Run only `& ./scripts/agent/run_test.ps1 -Class BallisticTrajectoryChartCacheRetentionTest -Module :app -q`; plan mode precedes execution. No DI bypass or alternate harness. Prerequisite block ends this attempt without unchanged retries. Preserve native exit, UTC bounds, runner summary/tail and only XML refreshed after invocation; absence of fresh XML is NOT_EXECUTED. Three failed attempts on one hypothesis stop it. HIGH must review before production repair.
