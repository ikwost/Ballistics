---
type: Reference
title: Favorites readiness and captured image cleanup remediation
description: Records bounded readiness and cleanup changes with full frozen regression outcomes and retained limits.
tags: [favorites, regression, asynchronous, ownership]
sources:
  - resource: ../../../../../feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/ProfileFormOperationOwnership.kt
  - resource: ../../../../../feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/AddEditProfileViewModel.kt
  - resource: ../favorites-init-cleanup-red-v1/frozen-oracles.json
status: stable
---

# Favorites readiness and captured image cleanup remediation

This bounded candidate adds private accepted-initialization readiness to the form
operation holder. Readiness starts false, resets false, and becomes true only
after owned hydration and ordered edit replay completes. The initializer remains
pending throughout reads and replay. Save capture now benignly rejects absent
readiness, a pending initializer, or a current busy attempt before any reservation
or launch. Existing UI eligibility and validation remain in place. Rejected Save
does not change revision, UI, draft, persistence, activation, cleanup or success,
and never queues automatic saving. Accepted initialization preserves the current
generation's busy ownership; Reset does not inherit an old generation's busy flag.

Each captured cleanup record is checked immediately before calling deletion:
reservation must still belong to that attempt, record and attempt generations
must be current, readiness must be accepted with no initializer pending, and the
URI must be absent from both current selection and every authorized save's
selection. Stale-generation cleanup is conservatively skipped even when the
visible selection is null. Skipped records are not marked cleaned; existing
finally ownership releases reservations. Old authorized saves still persist and
activate while publication ownership protects newer forms and their busy flag.
This may retain orphan files. No deferred cleanup queue or global reference count
was added, and cross-repository atomicity remains OPEN.

Fresh frozen readiness execution passes 8/8 with native exit 0. Fresh full cleanup
execution passes four previously failing cases and retains one failure, native
exit 1: `alreadyStartedSuspendedDeletionCannotCompleteAfterBSelectsX`. Thus all
eleven supported readiness/before-delete RED failures are fixed and the existing
held-save control still passes; the complete thirteen-case suite is 12 PASS,
1 FAIL, never all GREEN. Once a deletion call has started, the unchanged repository
API cannot revoke it or conditionally unlink. No cooperative fake cancellation,
save cancellation or oracle changes were used. Gallery callers normally copy and
camera callers allocate fresh URIs; exact old-X caller reuse remains unproved.
The retained action-level failure does not establish an actual disk unlink race.

The original three regression classes freshly pass 27/27. Eleven compatibility
classes freshly execute 147 cases with 145 PASS and two failures in the unchanged
81-case AddEditProfileViewModelTest. Its successful-save and metric-velocity-save
fixtures call Save before any Init, contradicting the newly frozen readiness
policy; expected persisted records are now absent. The exact methods are
`saveProfile when successful sets saveSuccess state and saves entity` (expected
one stored entity, now zero) and
`metricVelocitySaveRetainsRawValueUnitAndCanonicalCalibration` (expected one
stored entity retaining 800 m/s and active calibration, now no entity). These
tests and all original test/support sources remain unchanged. Before-ANY-Init
save may be an established ViewModel capability; preserving that capability
versus the new frozen policy requires a fresh HIGH decision. These failures are
not dismissed as harmless. AddProfileScreen normally dispatches InitWithProfile
from LaunchedEffect(profileId) before the user clicks its Save action; source
ordering does not prove a runtime absence of pre-effect dispatch. Pending Init
and post-Reset rejection are distinct boundaries. No production relaxation or
test correction has been applied. Total current execution is 187 cases: 184 PASS,
3 FAIL, no errors/skips. An initial sandbox AccessDenied launch returned 5 before
Gradle and contributes no tests. Two Velocity selectors returned historical XML
despite native exit 0; they are retained and excluded. A distinct supported named
class wildcard freshly executed all fourteen methods. Every counted XML is archived immediately after
its named run and has a timestamp after that invocation's start.

Only AddEditProfileViewModel and ProfileFormOperationOwnership production bytes
changed. The complete temperature section stays exact. Public API, UiState,
schemas, resources, DI, build configuration, navigation and numerical/unit/Sg
policies remain unchanged. No test, oracle, historical packet, route, proof, scan
or ledger was changed. Original RED343 pins and new frozen RED artifacts remain
exact. GREEN95 retains 94 unchanged live artifacts plus one explicit historical
report metadata alias whose original raw snapshot is byte-exact; no all-95-live
unchanged claim is made. The baseline pins current metadata and inherited edits.

This report has valid Reference frontmatter and discovery indexes are generated
before the remediation manifest freezes. Fresh HIGH whole-file review of the VM,
holder and unchanged temperature section is pending across B13, B17, B21, U03,
U04, U06, U11, U19, U20, U22 and U23, with holder classification under U06.
DI creation, ADB/emulator/UI, hardware/process-death, disk unlink, runtime and
allocation remain NOT_RUN; empirical/scientific accuracy remains UNVERIFIED.
Failed-read fallback behavior outside the approved tests is NOT_RUN and no broad
recovery claim follows. APP-02 atomicity and B13 live ambient/powder/zero-context
consumption remain OPEN.
