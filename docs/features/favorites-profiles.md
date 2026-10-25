---
type: Feature Contract
title: Favorites and profiles
description: Describes saved firearm profiles, active selection, and input limits.
tags: [profiles, favorites, persistence]
sources:
  - resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/SaveFavoriteProfileUseCase.kt
  - resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/validation/ValidateProfileInputUseCase.kt
  - resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/SelectActiveProfileUseCase.kt
  - resource: ../../feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/AddEditProfileViewModel.kt
  - resource: ../../feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/components/MvTemperatureNodeDefaults.kt
  - resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/CalculateSniperSolutionUseCase.kt
  - resource: ../../core/domain/src/main/java/com/eli/ballisticspec/domain/util/SniperBallisticsSolver.kt
  - resource: ../../core/model/src/main/java/com/eli/ballisticspec/core/model/ShootingProfile.kt
  - resource: ../../core/model/src/main/java/com/eli/ballisticspec/core/model/SniperModels.kt
  - resource: ../../core/model/src/main/java/com/eli/ballisticspec/core/model/AdvancedProfileModels.kt
status: stable
---

# Favorites and profiles

Favorites saves firearm/ammunition profiles and selects an active configuration.
Saving and selection use existing use cases. Dirty forms require discard
confirmation. Active calibration, a saved profile, and a saved target summary are
different state. See [data lifetime](../architecture/data-layer.md).

Profile names now use the [normalized uniqueness contract](../reports/profile-name-uniqueness.md).
Save checks at most 50 raw UTF-16 code units before trimming. Supported DAO writes
recompute an NFC/ROOT-lowercase/NFC key, and a unique index on that stored key
backs the transaction check. Sessions use NULL keys and may share titles. Same-ID
sequential edits/retries remain updates; conflicting writes report DuplicateTitle
without changing the prior active selection. The UI retains its 50-unit entry cap.
Notes are limited to 300 characters; blank bullet-grain input is accepted.
Parsed numeric emissions still require domain validation before persistence.

The [U06 save foundation](../audits/math/report.md#u06-profile-save-and-temperature-node-unit-checkpoint-2026-10-07--bounded-pass)
now validates raw tagged distances rather than rounded display text and passes
the existing advanced inputs through their domain validator. Invalid advanced
values, nonfinite/out-of-range latitude and nonfinite/negative riser reject before
save/activation. They use the existing generic failed-save message through
`DatabaseError`, since the public error contract has no advanced-validation case.
That compatibility category does not indicate a database write occurred.

Metric velocity save preserves its raw text with the m/s tag. Editing also keeps
the existing drag model, powder sensitivity, true-click ratio and default reticle
metadata absent from `ProfileInput`; new-profile defaults remain unchanged.
Uneditable zero latitude reloads from the existing profile during normal edit and
saved-draft restoration. The [corrective zero-init repair](../audits/math/report.md#u06-advanced-zero-initialization-checkpoint-2026-10-07---bounded-pass) now preserves ten existing advanced zero fields in both initialization paths, validates the nine numeric strings with existing validators and tracks reversible edits against a private stored baseline. Unsupported legacy values stay visible and block writes until corrected. Title-only saves and restored title drafts retain the persisted zero baseline. Unsaved advanced-zero edits remain absent from the serialized draft; desktop recreation checks do not establish hardware process-death preservation. Public snapshots/drafts and new-profile defaults remain unchanged.

Temperature-table nodes retain Celsius/FPS storage. The actual Add-node button
converts metric velocity to FPS and preserves imperial velocity. Unparseable text
still falls back to 2800 FPS; node range/nonfinite/duplicate/interpolation validation
and live use of enabled nodes remain open pending the temperature-context contract.
No empirical chronograph calibration follows from these unit tests. Title checking
and save/activation across repositories remain separate non-atomic operations.

Saved fields retain their declared units: the legacy `distanceYards` and
`zeroDistanceYards` numeric fields hold yards or metres according to
`distanceUnitName`, geometry remains inches, bullet weight remains grains, and
legacy velocity text is interpreted with `velocityUnitName`. Blank bullet-grain
text is valid at the form boundary; the truing use case retains its 168-grain
blank-only fallback, while the normal Sniper forward adapter has a separate
default. Use conversion accessors rather than assuming SI storage.
[Unit preferences](../architecture/unit-system.md) and
[settings](settings-prefs.md) explain selection synchronization. APP-02, APP-03,
and APP-09 in the [requirements register](../architecture/implementation-status.md)
track failure recovery, SI migration, and database uniqueness.


## Velocity unit formatting boundary, 2026-10-09

[U04 checkpoint](../audits/math/report.md#u04-bounded-velocity-string-and-form-unit-checkpoint-2026-10-09) records the current form contract: manual velocity-unit and local ToggleMetricSystem actions use the two existing named-unit String helpers. Converted numeric values must be finite and within exact Int bounds before existing integer display rounding. On a parsed numeric conversion failure the raw velocity, source unit tag and existing validation error are retained. The whole-form action still changes the other existing unit preferences; it does not force a failed velocity conversion into the new unit. Malformed/unparseable and blank preserve the old empty/new-tag behavior.

Existing FPS nearest rounding and m/s near-ten strict < 2.5 policy are retained, including finite negative/zero helper compatibility. Domain velocity ranges and Save validation remain separate and unchanged. Actual stored-legacy-profile tests cover both directions/actions, blocked writes and valid recovery; they are not typed UI NaN or ongoing global settings-flow tests. PrepareDraft source/test, metadata, persistence/public schema and other profile fields remain unchanged. These lossy integer strings are not a canonical float round-trip or physical calibration guarantee; broader draft/atomicity and device lifecycle gaps remain.


## B13 temperature-node validation supersession, 2026-10-12

The [B13 checkpoint](../audits/math/report.md#b13-dormant-temperature-interpolation-and-profile-guards-2026-10-12) supersedes the earlier paragraph that left node nonfinite/duplicate/interpolation validation open. Stored nodes retain Celsius/FPS units. Implemented guards require finite node temperatures and positive finite velocities, and reject duplicate represented temperatures, including +0/-0. The Favorites Add path validates the proposed table before accepting it; draft persistence validates before JSON encoding and preserves the prior valid draft on invalid legacy data; direct Save validates before writes or activation regardless of the enabled flag. Invalid legacy nodes remain visible, and removal permits recovery. Valid inactive unsorted tables retain their raw order and values.

The dormant interpolator validates every node, finite query and FPS-per-Fahrenheit sensitivity, and positive finite fallback. It sorts a copy, snaps only at exact represented-temperature equality, and computes differences, affine ratios and results in Double before a final positive finite Float output check. Empty tables use a 15 C baseline, single nodes their own temperature, and multiple nodes enclosing/end-pair interpolation or extrapolation. Finite negative sensitivity remains supported. No empirical operating range, clamping or silent invalid-data replacement is implied.

Live node consumption and the full zero-temperature/context handoff remain OPEN, as do node-specific feedback and empirical thermal/chronograph calibration. Stored zero powder temperature is not transported through `ZeroConditions`; the live solver instead adds an ambient-temperature-derived velocity shift to the tagged manual profile MV and clamps the result to 100-2000 m/s. Stored Celsius/FPS nodes lack temperature kind, calibration identity and reference-MV context. No physical ammunition-temperature model is implemented. No public API, persistence schema, UI state or resource was added; no new title/name error or node-specific validator error is claimed. Runtime/allocation, DI correctness under the invocation-only Koin bypass, device/hardware/lifecycle behavior and empirical accuracy remain NOT_RUN.

The checkpoint preserves original failed fixtures and original RED outputs; the first ViewModel GREEN attempt remains historical FAIL81/2 from two source-derived recovery-counter fixture errors. The approved two-counter correction and final 81/81 ViewModel PASS combine with 78 prior PASS as 159 selected PASS, not 159 newly executed tests. Current 102-case coverage reconciliation is NOT_RUN. Historical W20 source38 live+archive and documentation66 live+archive records remain historical, without claiming all old pins match current live documentation.


## Restored draft stability and asynchronous source findings, 2026-10-13

The completed [HIGH source review](../audits/math/report.md#favoritessettings-completed-source-review-registration-2026-10-13) found a confirmed displayed-input/result mismatch when restoring an existing-profile draft: twist/length strings prefer draft values, while initial stability calculation prefers persisted geometry. Save uses the draft fields. A relevant later field edit recalculates from displayed values. This is source-confirmed input incoherence; runtime reproduction and the independent twist-squared/length regression remain NOT_RUN, and empirical Miller accuracy remains UNVERIFIED.

Two [retained scheduling leads](../audits/math/reference/favorites-settings-record-v1/open-source-leads.json) remain runtime-unverified: old suspended initialization can replace a current edited/reset same-key form, and old authorized save completion can clear a newer draft and publish success consumed by the current form. Delayed repository/Flow regressions are pending; no production repair is claimed. APP-02 non-atomic store synchronization and B13 live ambient/powder-node/zero-context limits remain separate. Source routing approval does not close these findings.


## Final nondevice integration checkpoint, 2026-10-19

The [qualified partial-save checkpoint](../audits/math/reference/partial-save-green-v1/report.md)
records accepted sequential partial completion with reported failure and safe
retry through existing stores. Relevant Settings, Target, Shot Timer and
Favorites callers handle results, including nested Save/Delete paths. Global
velocity conversion preflights representability before writes and preserves
stored velocity tags and existing valid Float formatting. This does not make
cross-store updates atomic or restore completed earlier writes.

Focused evidence is45 unique passing cases across source versions,52 successful
executions; protection is248 cases with246 PASS and2 raw FAIL, full_green=false.
Stable retry identity, owned-success consumption and observed active-identity
snapshots have bounded desktop coverage. The withdrawn before-Init oracle is
separate from the OPEN already-started image-delete API limitation. Same-ID
reselection, wider races, durable recovery and physical deletion are not proven.

## Favorites image retention supersession, 2026-10-20

The [image safety repair](../reports/favorites-image-retention-repair.md) supersedes the
older OPEN Favorites cleanup-admission finding above. Save and Discard no longer
submit destructive cleanup for form image URIs; Reset retains them as well.
Arbitrary URI strings do not establish exclusive temporary-file ownership.
Seven named host suites pass 121 tests, including six real-file cases and an
explicit-delete boundary control. This prevents the Favorites admission race;
it does not revoke already accepted repository deletes. Unused cache files may
accumulate and Android can still evict cached photos. Durable storage and safe
garbage collection remain separate work. Original failed results remain historical.
## File-backed storage reopen checkpoint, 2026-10-20

[Storage verification](../reports/persistence-reopen-verification.md) adds eight real-file
host persistence cases; four named suites pass 17 unique tests including existing
protection. Native Room close/reopen preserves complete tagged profile records,
selection, edits and deletion fallback. Independently closed/recreated typed JSON
DataStore scopes preserve settings through the actual repository/serializer.
The public Context constructor is unchanged; an internal DataStore constructor
provides testability. Android process death, production delegate lifecycle,
SharedPreferences migration, old Room migrations and photo bytes remain unverified.
This is bounded host storage evidence, not cross-store atomicity or device closure.

## Independent bullet weight display checkpoint, 2026-10-20

The [Favorites weight editor](../reports/favorites-bullet-weight-units.md) follows the
grains/grams preference independently of distance/velocity. It retains raw display
text and callback ownership separately from canonical grain storage. Actual gram
edits use existing validation/stability/save paths; untouched display or a unit
switch never rewrites stored mass. Blank input remains accepted; invalid input
cannot save an earlier valid value. All139 selected host cases pass, including
actual section/editor Compose coverage and unchanged profile/draft protections.
Full-route device/IME/cursor behavior remains unverified. Other unit dimensions,
read-only displays and export policies remain separately scoped.

## Independent environment input checkpoint, 2026-10-20

[Zero atmosphere and powder-temperature fields](../reports/favorites-environment-unit-preferences.md)
follow independent temperature, pressure and wind preferences. Canonical Celsius,
hPa and m/s storage, existing validation and save paths remain; represented drafts
and generation guards protect incomplete and stale edits. Fresh157 selected host
cases, assembly and HIGH review pass. Complete-route/device behavior, node-table
presentation and bullet dimensions remain separately scoped.

## Independent bullet dimension checkpoint, 2026-10-21

[Twist and bullet length](../reports/favorites-bullet-dimension-units.md) now display
independent inch/mm preferences. Canonical inch values and stability operands
remain; exact decimal conversion protects endpoints and invalid-Save boundaries.
The179 selected host cases, assembly and fresh HIGH review pass. Dirty comparison
retains its textual policy; device and full-route behavior remain unverified.

## Node readout unit checkpoint, 2026-10-21

[Read-only MV-temperature rows](../reports/remaining-unit-readouts.md) follow the selected
temperature unit and actual form velocity tag. Celsius/FPS nodes and the existing
Add/remove/default/dormancy policy remain. The selected144 host PASS include126
current and18 retained/cached unchanged-source cases; resource gates, assembly
and HIGH review pass. No live temperature model or node editor is introduced.
