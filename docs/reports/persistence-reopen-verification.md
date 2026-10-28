---
type: Verification Report
title: Profile and settings file-backed reopen verification
description: Records bounded Room and typed JSON DataStore persistence evidence across host close and reopen.
tags: [persistence, profiles, settings, testing]
sources:
  - resource: ../../core/data/src/main/java/com/eli/ballisticspec/data/repository/OfflineFirstUserSettingsRepository.kt
  - resource: ../../core/data/src/test/java/com/eli/ballisticspec/data/repository/OfflineFirstTargetPersistenceTest.kt
  - resource: ../../core/data/src/test/java/com/eli/ballisticspec/data/repository/OfflineFirstUserSettingsPersistenceTest.kt
  - resource: ../../core/data/src/test/java/com/eli/ballisticspec/data/repository/OfflineFirstUserSettingsRepositoryTest.kt
  - resource: ../../core/data/src/test/java/com/eli/ballisticspec/data/repository/DefaultActiveSessionRepositoryTest.kt
  - resource: remaining-implementation-execution.md
status: stable
---

# Profile and settings file-backed reopen verification

The second bounded Phase 1 task establishes storage close/reopen behavior with
real file-backed Room and typed JSON DataStore in one host process. It does not
establish Android process-death restoration or migration recovery.

Four Room cases use Robolectric SDK 34 native SQLite and the actual
`OfflineFirstTargetRepository`. Each closes the database before independently
opening the same disposable file, retaining Room's default journal configuration.
Assertions cover complete imperial/metric profiles, raw unit tags and velocity
strings, advanced metadata and temperature nodes, same-ID edits, intermediate
and final active-profile selection, clearing selection and timestamp-ordered
fallback after active deletion. A fresh active-session repository resets its
in-memory calibration while the saved active profile remains in Room. Image URI
string preservation is metadata evidence, not photo-byte durability.

Four settings cases use the actual repository, production serializer and
corruption-handler configuration with factory-created stores. Each owns a scope
and cancels/joins it before opening the same JSON file again; shutdown also
completes on cancellation. Assertions cover all settings fields, ordered actions,
mixed granular units, preserving unrelated fields during an update, locale-dependent
reset defaults, and a literal sparse JSON fixture with the legacy ENGLISH alias.
The locale is restored after the test. Sparse JSON compatibility is not
SharedPreferences migration or Room migration evidence.

The sole production change is an internal DataStore constructor seam in
`OfflineFirstUserSettingsRepository`. Its public `(Context, CoroutineDispatcher)`
constructor, parameter names and existing Context delegate configuration remain.
The serializer, migrations, corruption policy, DI and schema are unchanged.
This is a testability change, not a claimed product bug fix.

## Results and provenance

| Named host suite | Unique passing cases |
| :--- | ---: |
| OfflineFirstTargetPersistenceTest | 4 |
| OfflineFirstUserSettingsPersistenceTest | 4 |
| OfflineFirstUserSettingsRepositoryTest | 5 |
| DefaultActiveSessionRepositoryTest | 4 |
| Total | 17 |

All four archived XML reports have zero failures, errors and skips. These are
8 new persistence cases and 9 existing protection cases. Named helper plans
preceded execution; no unfiltered test task, dependency installation or DI bypass
was used. A repeat Room invocation recovered the missing XML archive and retained
the prior timestamp; it is not counted as four additional test executions.

Initial Room fixtures failed to open native SQLite files. A Java sibling-file
probe succeeded; the retained failing path was 271 characters. Short method and
unique database names reduced final paths to 201-204 characters; the same native
backend, default journal and persistence assertions then passed. Initial settings
tests ran as plain JVM tests with Android API stub 0, selecting the dependency's
pre-26 rename path. Cached dependency source established this mismatch. Moving
the fixture to Robolectric API 34 selected the supported API path and passed.
These fixture failures remain archived and are not reported as app repairs.

External evidence:
`C:\Users\ikwos\AppData\Local\Temp\persistence-reopen-jpfaqslt`.
It includes exact baselines, failed attempts and diagnostics, cached dependency
source provenance, `execution-ledger.json`, `final-outcomes.json`, four XML
reports and `final-source-pins.json`. Early escalated commands could not write
some TEMP captures; the executor recovered the reports using ordinary tools.
Full raw Gradle streams are unavailable. Native helper/tool outcomes are recorded
separately from the exact XML results.

A fresh HIGH planner defined the bounded task. A fresh MEDIUM execution spawn
was blocked by the thread limit, so a previously designated MEDIUM agent executed
it; its current effort setting was not introspectable. The HIGH reviewer completed
final source review and independently verified three source hashes and four XML
hashes: PASS, no remaining findings. The writer's baseline/status reconciliation
records only the three authorized application/test paths changed in this batch.

## Remaining work and device handoff

On-device abrupt process death, app startup recovery, the production Context
DataStore delegate's lifecycle and SharedPreferences migration remain NOT_RUN.
This does not provide cross-store atomicity, power-loss durability, concurrent
name uniqueness, old-version migration recovery or persistent photo bytes.
No new APK, installation or device interaction occurred in this batch.

Antigravity should use a subsequently supplied pinned build and disposable records
to verify save/re-entry, genuine background process kill/re-entry, selection,
settings retention, edits and deletion fallback. Record installed APK identity,
PID change and observed UI separately from consistent database evidence. A
missing on-device sqlite3 still requires a supported consistent snapshot or
bounded instrumentation harness; never copy only a live main database file.

Next implementation tasks are migration recovery/destructive-fallback policy
and concurrent normalized profile-name uniqueness. Device closure remains a
separate verification tier from the completed host storage checks.
