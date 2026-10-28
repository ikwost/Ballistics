---
type: Implementation Report
title: Shot Timer microphone permission recovery
description: Records the completed permission-flow repair and its scoped host verification evidence.
tags: [timer, permissions, android, implementation]
sources:
  - resource: ../../AGENTS.md
  - resource: ../agent-workflows.md
  - resource: ../features/shot-timer.md
  - resource: ../architecture/implementation-status.md
  - resource: ../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/ShotTimerScreen.kt
  - resource: https://developer.android.com/training/permissions/requesting
  - resource: https://developer.android.com/develop/ui/compose/notifications/notification-permission
status: stable
---

# Shot Timer microphone permission recovery

This completed implementation report retains its historical filename for existing
evidence links. Current behavior belongs to the [Shot Timer contract](../features/shot-timer.md);
all prior implementation plans are complete. Historical test/device qualifications
remain scoped to the checkpoint below.

## Implementation checkpoint, 2026-10-19

HIGH planning/review and separate MEDIUM implementation completed the bounded
repair. The actual production route first reproduced the notification-only bug
(one test, one assertion failure: expected StartTimer, received no action).
The final named helper runs passed with zero failures/errors:

| Class | Tests | Scope |
| :--- | ---: | :--- |
| `ShotTimerPermissionRouteTest` | 26 | Actual Compose route with fake Android result registry/context and mocked ViewModel/controller; callbacks, dialogs, Settings intent, restoration, binding and error feedback. |
| `ShotTimerPermissionCoordinatorTest` | 20 | Purpose ownership, authoritative grant decisions, request hints and once-only consumption. |
| `ShotTimerViewModelTest` | 14 | Existing compatibility suite; unchanged ViewModel, run before the final route-only binding refinements. |
| `AllLanguagesStringParityTest` | 4 | Structural resource parity. |

The [route tests](../../app/src/test/java/com/eli/ballisticspec/ui/shottimer/ShotTimerPermissionRouteTest.kt)
and [coordinator tests](../../app/src/test/java/com/eli/ballisticspec/ui/shottimer/ShotTimerPermissionCoordinatorTest.kt)
are host tests, not on-device permission or foreground-service evidence.
All selected runs returned exit 0. The strings script passed for 75 discovered
files and 766 keys; five additions per file preserve all pre-existing bytes and
four alias pairs. App test compilation consumed the merged resources. New
translations remain provisional AI text with native linguistic approval NOT_RUN.

Final behavior deliberately restores only permission-history hints, never an
in-flight action or an open sensitivity capture dialog. A fresh explicit action
recovers after recreation. Deferred starts create no foreground-service side
effect before a valid service connection, and failed bindings report failure on
an explicit Start rather than silently waiting forever.

Closed runner output, fresh JUnit XML, native exits, exact source hashes and the
RED/GREEN ledger are retained outside the checkout in system-temp directory
`BallisticSpec-mic-permission-7ddbb8d61c3b4efbbcb893983f108831`.
The ledger distinguishes the first cache-lock infrastructure failure and an
initial test-selector setup failure from the genuine behavioral RED. One early
setup run used direct named Gradle; the genuine RED and final runs used the
required helper. Helper excerpts are not full Gradle transcripts. Cache access
used the existing user Gradle directory with approval; no build configuration,
dependency, ViewModel, capture, service, persistence or timing code was changed.

Real Android permission dialogs, Settings return on a device, foreground-service
lifetime and hardware recording remain NOT_RUN for this change. The later
[capture-error checkpoint](shot-timer-capture-error-repair.md) records asynchronous
failure handling. Other limits here describe this historical capture, not a new
implementation queue. Existing frozen math/source review pins are historical
after these source/resource changes; this checkpoint does not renew their
whole-file or scientific approval.
