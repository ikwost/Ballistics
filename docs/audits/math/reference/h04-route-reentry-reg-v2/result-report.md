---
type: Audit Report
title: H04 observed-owner baseline regression v2
description: Actual rendered owner probe reproduces route reentry failures against unchanged production.
tags: [audit, math, testing]
sources:
  - resource: ../../../../../app/src/test/java/com/eli/ballisticspec/ui/navigation/HitFactorRouteReentryTest.kt
  - resource: ../../../../../app/src/test/java/com/eli/ballisticspec/ui/navigation/HitFactorRouteReentryFixture.kt
status: draft
---

# H04 observed-owner baseline regression v2

The frozen twelve-case v2 suite executed against unchanged production Screen SHA256 D1555685476A1A7396618E3DA992DA3A14413823519E4C0FFEAD27E477878A30. Native exit 1: eight genuine assertion failures, four passing controls, zero errors or skips. No fixture NOT_REACHED failure occurred. The count is observed rather than an expected failure-count oracle.

The actual history-card A/edit/B boundary retained savedA when savedB was expected. Distinct identity and default resolver boundaries likewise retained the prior state. Their later branch assertions were unreached after the first failure, including savedB tactical/render checks and returning each later identity. The four controls passed: same savedA return, raw draft recomposition, genuine configuration recreation with retained store, and identical null-ID tuple resume.

The owner probe uses only rendered C increment/decrement callbacks and read-only Activity store membership. Exactly one real VM changes, every peer remains unchanged, and complete prior Ready states must be restored. Actual store keys are recorded without deriving a candidate key. Fresh history semantics conditionally expand the card before exactly one enabled scoped descendant button click.

Native invocation UTC, exit, fresh XML suite time and mtime, assertions and full XML-derived system output/error are archived under baseline-01. Runner output is a summary/tail rather than complete Gradle stdout/stderr. V1's 22 files are preserved byte-for-byte. Baseline full diffs/status/HEAD and frozen v2 tests precede native execution. No application change occurred before genuine RED.
