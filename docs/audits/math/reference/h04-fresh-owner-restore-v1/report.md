---
type: Reference
title: H04 fresh owner restoration test preparation
description: Records standalone saved navigation state tests prepared for review before native execution.
tags: [audit, navigation, testing]
sources:
  - resource: source-manifest.json
  - resource: test-plan.json
status: draft
---

# H04 fresh owner restoration preparation

Native verification is NOT_RUN. This packet prepares two new Robolectric tests for HIGH review. Production, resources, build files, existing tests and historical packets are read-only. The test class is `com.eli.ballisticspec.ui.navigation.HitFactorLifetimeBoundaryTest`.

The dedicated Activity renders actual `AppScreenNavigation` and `NavDisplay`. Its composition checks that lifecycle, saved-state and ViewModel owners are the actual controller Activity, with the Android Compose saveable registry present. Navigation saves through actual Activity `saveInstanceState`, followed by Parcel marshalling, unmarshalling and classloader-aware Bundle decoding. The old controller is paused, stopped and destroyed without recreation or nonconfiguration retention. Assertions require DESTROYED lifecycle, `isChangingConfigurations == false` and an empty old ViewModelStore. Its Koin context is stopped before a new context, Target fixture, nonreplaying route stream, controller and Activity are created. Only `setup(restoredBundle)` supplies restored state.

Both first restored-owner oracles are passive: the new phase must have exactly one factory-recorded HitFactor ViewModel, Ready state and exactly one identity membership in the new Activity store. They reconstruct no key and dispatch no callback, action or route. The saved case asserts original B metadata, raw time, Minor scoring, untouched counters, points, hit factor, tactical values and rendered output before back navigation. Actual back then reaches restored history; its real A card descendant opens original A with a separately constructed owner and original values. The null-ID case asserts original transient payload and rendered scoring. ID lookup records and immediately throws if invoked.

The real history repository emits immutable original A (12.34 seconds, six shots) and B (2.50 seconds, four shots). Before destruction, both scoring owners are edited through rendered time, C-zone and power-factor controls. A first-only null-ID route event supplies the transient case; restoration emits nothing. Production-equivalent Koin factories instantiate real HitFactor and history ViewModels; unrelated table behavior is inert. This is a controlled Activity-owner lifetime test, with no full application DI, OS intent delivery or OS process-death claim.

The exact named-class `run_test.ps1 -Module :app -Class HitFactorLifetimeBoundaryTest -Plan` gate passed (exit 0); routing selects `:app:testDebugUnitTest` and `--tests HitFactorLifetimeBoundaryTest`. The native capture script passed PowerShell parser validation. Its execution is reserved to the parent after HIGH review. It invokes that exact class with no init script or DI bypass, retains closed-stream TEMP stdout/stderr, copies fresh target XML only when its write time follows native start, records the native process exit code, and captures pre/post HEAD, index, shared indexes, full status, source pins and inherited-content checks. Each attempt creates a unique evidence directory and refuses replacement.

`source-snapshot.zip` contains the 13 exact source/build entries listed in `source-manifest.json`. Archive inventory and every uncompressed entry hash were independently checked against live file hashes. A first ZIP preparation failed because Windows PowerShell had not loaded the compression assembly. Its invalid manifest is preserved as `source-manifest-invalid-attempt1.json`; after explicitly loading both compression assemblies, the new complete ZIP and current manifest passed verification. No native attempt occurred.

The baseline records 14,589 inherited files with raw byte hashes, HEAD, index/shared-index pins, full status and textual Git diff captures. `prepared-preservation.json` records the post-preparation inherited check. Git diff captures are textual views; file identity is established by raw file hashes. Historical test and partial-save outcomes remain untouched and are not rerun or requalified by this preparation.

## Verification

- Named-class routing plan: PASS (0).
- Capture script parser: PASS.
- Source archive inventory and 13 raw payload hashes: PASS.
- Native compile and two test methods: NOT_RUN, awaiting parent-owned reviewed execution.
- Device, full DI and OS process death: NOT_RUN and outside this fixture claim.
- Documentation and helper regression gates: NOT_RUN during this bounded test preparation.

## Parent execution handoff

After HIGH review, invoke the packet's `capture-native.ps1 -Attempt native-01` through the parent's native escalation route. Do not interpret the preparation gates as test success. Inspect exact native exit, fresh target XML, failures and pre/post pins before qualifying any result. Preserve failed attempt evidence and stop a hypothesis after three failed attempts. No application repair, source publication, commit or ARTEMIS invocation is authorized here.
