---
type: Verification Report
title: Shot Timer history and share localization
description: Records localized History and split-table presentation with preserved report and scoring behavior.
tags: [timer, localization, verification]
sources:
  - resource: ../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/history/ShotTimerHistoryScreen.kt
  - resource: ../../feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/components/ShotSplitTable.kt
  - resource: ../../app/src/test/java/com/eli/ballisticspec/ui/ShotTimerHistoryLocalizationTest.kt
  - resource: ../../app/src/test/java/com/eli/ballisticspec/ui/ShotSplitTableLocalizationTest.kt
status: stable
---

# Shot Timer history and share localization

History shares its report through the existing nested ACTION_SEND text/plain
intent with localized headings, chooser title and shot labels. Report order,
newlines, optional conditions, user titles/profile names, stored aggregates and
Locale.US numerical precision remain. History and the split table localize the
first-shot, grace and overtime presentation without changing timing or scoring.
Machine session identifiers moved to test tags; share/delete accessibility uses
the existing meaningful resources. The two Hit Factor fixture changes only
adapt the machine-card selector; real History actions and payload checks remain.

Independent HIGH source/evidence review passed on 2026-10-21. External packet
TEMP/history-ui-localization-20261021 has manifest SHA256
`2caec1d7c9a3a3ae2cff08854b2b5bd6c542c65e5943d1a576d6b4e2d622700a`;
all73 records and six current source pins matched during review. APK SHA256:
`f24c7ed2c55ee3d5076c7d177ac14fcf6e93e38293c5f44e52696a81154fac96`.

Thirty-five fresh selected host cases passed without failures, errors or skips:
History7, split-table7, History ViewModel3, Hit Factor route12/lifetime2 and
resource parity4. All six named invocations exited0 with forced Test execution,
native doFirst events and internal XML timestamps. Actual share tests inspect
the complete nested report in German, Hebrew, Arabic and Persian, plus empty,
one-shot, delete and scoring-transfer cases. The split tests cover the existing
300ms grace/301ms overtime boundary, flags, equal splits, empty and lazy scrolling.
Against original production, the final History assertions failed7 and split
assertions failed5 with2 passing controls. Earlier lock/test-compilation attempts
are NOT_EXECUTED behavioral evidence. Resource compilation/debug assembly exited0;
structural parity passed for75 discovered files/798 keys. Unowned preservation
matched14879 baseline files; four existing files and two new tests were owned.

Non-English text remains PROVISIONAL_AI; native linguistic review is NOT_RUN.
Native Robolectric rendering/callback evidence does not establish device bidi,
accessibility, capture/foreground/notification or physical timing acceptance.
Recording intentionally continues across Home and in-app navigation until STOP
or failure. The detector/service/storage implementation was unchanged. Final
matched-build device validation remains in the consolidated handoff.
