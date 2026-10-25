---
type: Implementation Plan
title: Independent energy display implementation
description: Defines a bounded display-only energy preference repair and its regression evidence.
tags: [units, ballistics, sniper, implementation]
sources:
  - resource: remaining-implementation-execution.md
  - resource: ../architecture/unit-system.md
status: stable
---

# Independent energy display implementation

## Authorized scope

HIGH planning on2026-10-21 approved a MEDIUM implementation assignment. Keep one
writer and Gradle owner. Capture exact affected baselines and inherited status/diff
outside the checkout, under the task's TEMP evidence directory. Preserve user
edits; no resets, commits, ARTEMIS or device actions. Read AGENTS, llms, workflow,
the ballistic-table/sniper/settings/design/MVI skills and their OKF contracts.
Parent owns documentation, localization and final source-scan publication.

## Production change

1. Add energyUnit to BallisticTableUiState.Success. Add the independent settings
   energy stream to the VM's existing combine. Keep it out of physical trajectory
   parameters and the coordinator. Energy-only changes must not invoke the solver.
2. Pass the enum through BallisticTableScreen to BallisticDataGrid header/value
   and ModelMappers.displayEnergy. Local table unit overrides remain independent
   of the global energy preference.
3. Use the same enum for PNG export energy headers and cells. Preserve the CSV
   ENERGY_J schema and canonical joule values byte-for-byte. No PDF exists here.
4. Add energyUnit to SniperUiState and its existing settings collector; forward it
   through both HUD layout call sites to both elevation-card branches. Preserve
   canonical solution/atmosphere/provenance and solver scheduling.
5. Reuse existing EnergyUnit symbols, conversions and col_energy_header_format.
   No new resource prose is needed. Preserve historical table nearest-integer
   rounding and HUD truncation; do not silently standardize quantization.

## Evidence and completion

Capture genuine behavioral RED for metric distance with foot-pounds and imperial
distance with joules before integration. Disclose and freeze any inert enum/API
scaffolding; compiler failures are fixture/setup evidence, not behavioral RED.

Test actual grid and both HUD branches across the distance/energy matrix and
reactive updates. Actual table VM tests must establish an initial solve, change
only energy and assert unchanged parameters/result with no additional solves;
repeat after settling a local table override. Actual Sniper VM coverage must
assert the same independence. Test actual PNG Canvas draw output for header and
cell values, not merely nonempty image bytes or a copied formatter. Retain the
exact CSV fixture, RFC4180 line endings and Locale.US behavior.

Run named new classes through run_test.ps1 -Plan before execution. Protection:
BallisticTableViewModelTest, BallisticTableExporterTest and relevant existing HUD
preference classes. Never run unfiltered tests. Use the existing JDK21/Gradle
cache; request escalation only as necessary. Archive XML before output reuse and
record internal XML timestamps, cache qualifications and native exits separately.
An invocation-only ignored-workspace init script may force a selected Test task
to execute without changing DI, sources, configuration or deleting caches.

Assemble debug and freeze owned sources, baseline-relative patch, selected XML,
native exits and APK pins externally. Return writer ownership before HIGH review.
Keep Match wind, DA feedback, broader extraction and application boundaries out
of this batch. Continue those phases here before one consolidated AG handoff.

## Completion checkpoint

Implemented and HIGH-reviewed on 2026-10-21. The
[implementation report](energy-unit-preferences.md) records 78 selected host PASS,
debug assembly, source/APK pins and bounded compatibility conclusions. Device
verification remains separate; proceed to Match wind and later queue items.
