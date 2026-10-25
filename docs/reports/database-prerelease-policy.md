---
type: Database Policy
title: Pre-release database reset and preservation policy
description: Defines disposable development database versions and the first preserved schema baseline with real-file verification.
tags: [persistence, database, testing]
sources:
  - resource: ../../core/data/src/main/java/com/eli/ballisticspec/data/database/TargetDatabase.kt
  - resource: ../../core/data/src/test/java/com/eli/ballisticspec/data/database/TargetDatabaseMigrationTest.kt
  - resource: ../../core/data/src/test/java/com/eli/ballisticspec/data/repository/OfflineFirstTargetPersistenceTest.kt
  - resource: ../architecture/data-layer.md
  - resource: persistence-reopen-verification.md
status: stable
---

# Pre-release database policy

This report records the earlier schema-12 policy checkpoint. Current schema 13
adds the [explicit profile-name migration](profile-name-uniqueness.md); the fixed
1-11 reset allowlist and preserved baseline 12 remain unchanged. The older test
counts and 13-to-12 refusal below describe that archived checkpoint.

The user confirmed that the app is new with zero users and authorized disposal
of old databases. Schema 12 is the first preserved baseline. Source versions
1-11 may be destructively recreated, including unrelated tables in that database.
This is a deliberate pre-release reset policy, not historical record recovery.

The production builder uses a fixed `fallbackToDestructiveMigrationFrom` allowlist
of 1 through 11, with `dropAllTables = true`. The obsolete migration chain 3-to-12
is removed. Schema version 12, entities, exports, application database filename,
application Context, singleton lifetime and foreign-key callback are unchanged.
An internal named-file factory is shared by the singleton and tests, so tests
exercise the actual production construction policy.

There is no blanket fallback. Schema 12 and every later source version are absent
from the reset allowlist. Opening an unsupported newer database fails instead of
silently deleting its records. Every future version bump must add a deliberate
migration and real baseline-to-next recovery coverage. The allowlist must not
expand automatically with the current version.

## Actual verification

The old five mocked-DDL tests were explicitly retired with their migration code;
exact originals remain in the external baseline archive. Four replacement tests
in the same named class use real disposable file-backed Room/SQLite under
Robolectric API 34, NATIVE mode, short paths and the production factory:

- Current version 12: saved profile, active selection, raw tagged velocity and
  distance survive close/reopen.
- Development version 1: synthetic legacy and unrelated sentinel tables are
  dropped; current tables work and a new record survives reopening.
- Development version 11: the same recreation and subsequent storage checks pass.
- Newer version 13: opening as version 12 fails for the missing downgrade path;
  raw reopening confirms version 13, saved record values and sentinel data remain.

The version-13 test first failed against the old blanket fallback: the database
opened destructively instead of refusing. That exact source and native XML are
preserved. The final policy suite passes 4 tests; the unchanged existing
`OfflineFirstTargetPersistenceTest` passes another 4, with zero failures, errors
or skipped tests. Named helper plans preceded execution. No broad test invocation,
dependency installation, DI bypass, device reset or application-data clear occurred.
All preexisting exported schema hashes remain identical.

The synthetic legacy fixtures test the declared disposal policy, not the fidelity
of historical schema exports. The 13-to-12 test is a downgrade refusal; it does
not execute a future 12-to-13 upgrade. Device/process-death behavior and empirical
or scientific claims are outside these host tests. Settings files and cached
photo files are not part of this Room reset policy.

External evidence directory:
`C:\Users\ikwos\AppData\Local\Temp\db-policy-16029023e0d24a9ebcf885b018b5b51d`.
It contains exact source/test/document baselines, schema pins, the genuine baseline
refusal failure, final XML, native exits in `test-ledger.json` and final source
hashes in `final-source-pins.json`. Full raw Gradle streams are unavailable through
the named runner. Historical evidence and exports were preserved.

A fresh HIGH planning agent defined and reviewed this policy. Fresh MEDIUM
execution delegation was unavailable due to the thread limit, so the parent
executed locally without reusing an older agent or claiming a MEDIUM runtime
setting. Final HIGH source/evidence review passed with no findings: both final source
hashes, all three XML hashes and all five unchanged schema pins were checked.
Documentation review is separate.

This closes the current pre-release fallback-policy task. Historical development
record recovery is no longer a required backlog item. Concurrent normalized
profile-name uniqueness is the next data task; real migrations become necessary
when a later schema is introduced from the preserved baseline.
