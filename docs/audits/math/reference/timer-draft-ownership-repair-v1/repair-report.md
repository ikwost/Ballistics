---
type: Reference
title: Timer draft ownership and Room repair evidence
description: Records bounded timer ownership, persistence order, parent identity and actual SQL atomic replacement evidence.
tags: [timer, persistence, repair]
sources:
  - resource: protocol.md
  - resource: current-results.json
  - resource: repair-report-alias.json
status: stable
---

# Timer draft ownership and Room repair evidence

Targeted software verification passes; independent final HIGH source/results review is pending at this writer checkpoint. Current sources, fresh XML, native exits, UTC starts and limits are bound in [current results](current-results.json). Original/V1/V2 tests and evidence remain unchanged; the original report stub is preserved through the [explicit report alias](repair-report-alias.json). Original protocol source pins describe the pre-repair baseline, not current production bytes.

The seven-path implementation uses weak referential repository ownership, synchronous validated Start/Reset fences, one immutable service Stop writer, repeated-Stop suppression, Reset suppression, shared serialized admitted persistence that settles across coroutine lifetime cancellation, and observer authorization immediately before restoration. Save copies authoritative controller splits (or unbound retained state), computes matching metrics and retains the existing shot parent without rewriting shot IDs; an old successful Save cannot clear/reset a newer owner. Repository admission precedes IO locking, successful draft order is separate from unrelated saved sessions, same-parent promotion stamps are bounded to pending drafts, and draft replacement Clear is inside the existing DAO transaction. No schema/interface/constructor/Gradle/resource/DI redesign occurred.

The initial current-owner publication supplement reproduced a genuine failure: draft emitted before successful return left an existing unbound VM Idle. The paired Reset control passed (2 tests,1 failure,0 errors/skips,native1). A private domain revision stream now causes latest-draft re-evaluation only after owner-current successful eligibility; the atomic final restoration guard remains. Both unchanged supplementary publication cases pass. The Save snapshot supplement first encountered a test quiescence timeout after Save/Clear completed: persistent rebind collectors were counted as operations, so its first payload oracle was NOT_REACHED. Reviewed test-only drain/cleanup correction preserves the exact payload assertions and passes both cases. It proves controlled controller capture/fallback, not actual B service ownership or SQL.

The actual service/VM-to-Room pre-repair integration baseline had three behavioral first failures (two Stop writers, four repeated-Stop writers, Save parent mismatch despite SQL Success) and one cold pre-Clear quiescence timeout, NOT_REACHED. The approved unchanged Clear-method rerun reached the final NULL assertion and failed with old A retained. Its cold-timeout root cause remains unproven. No empty saved relation was asserted: that earlier concern remains source inference. The atomic Room baseline had two failures (profile-FK replacement loses prior; malformed mixed parents lose prior) and one matched promotion PASS. Historical baseline XML remains intact. The unchanged current atomic cases prove rollback/preservation and valid promotion in the real Room harness.

| Named run | Tests | Failures | Errors | Skips | Native exit |
| :--- | ---: | ---: | ---: | ---: | ---: |
| publication-green-1 | 2 | 0 | 0 | 0 | 0 |
| save-snapshot-green-2 | 2 | 0 | 0 | 0 | 0 |
| ownership-v2-green-1 | 12 | 0 | 0 | 0 | 0 |
| ordering-v2-green-1 | 10 | 0 | 0 | 0 | 0 |
| app-room-green-1 | 4 | 0 | 0 | 0 | 0 |
| atomic-room-green-1 | 3 | 0 | 0 | 0 | 0 |
| compat-repository-1 | 5 | 0 | 0 | 0 | 0 |
| compat-viewmodel-1 | 14 | 0 | 0 | 0 | 0 |
| compat-history-1 | 3 | 0 | 0 | 0 | 0 |
| compat-service-stats-1 | 5 | 0 | 0 | 0 | 0 |
| compat-service-input-1 | 26 | 0 | 0 | 0 | 0 |
| compat-splits-1 | 3 | 0 | 0 | 0 | 0 |

Final selected total: 89 passing tests across 12 named native invocations. The two compatibility expectation edits were independently reviewed before invocation; the repository compound DAO mock does not substitute for actual SQL proof. Per-run source snapshots cover the repair and frozen regression inputs. History and service-statistics compatibility sources were omitted from individual pre-run archives; their current hashes independently match exact records in the older original regression baseline/all-files.json (2026-10-14T15:15:35.242501+00:00, manifest SHA579812C76F5CEF581DD0441565C9166ACA0F42FB7F3EC2673FAC5B09FC2950DD). The post-run supplement records those earlier pins and their actual provenance; no per-run capture is backdated. Harness logs are rendered summaries/excerpts, not complete Gradle output. One blocked sandbox launch executed no tests; the same named harness was rerun with required escalation. Earlier path-length/shell-discovery preparation failures were pre-native and are recorded separately.

No prior-P restoration claim is made for a superseded already-entered successful A. A committed valid draft survives starting B; current-owner accepted drafts restore across VM recreation. Hardware acoustic/sample-clock accuracy, OS foreground/notification/background/process-death behavior and DI assembly remain NOT_RUN. No emulator/ADB/ARTEMIS/install/commit/reset/cache deletion/process kill occurred. A04/W11/W20 STOPPED3 remain protected; A07/A08 mathematical/DSP and historical qualifications remain unchanged. Documentation/OKF gates and broader report/ledger/source-routing updates are parent-owned follow-up; they do not derive PASS from these application tests.
