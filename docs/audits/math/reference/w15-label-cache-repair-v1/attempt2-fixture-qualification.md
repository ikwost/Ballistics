---
type: Audit Fixture Qualification
title: W15 locale observer qualification before attempt two
description: Preserves the two first-run fixture failures and the corrected observer inputs.
tags: [audit, chart, locale]
sources:
  - resource: protocol.md
status: draft
---

# Attempt two fixture qualification

Attempt one executed ten tests, eight PASS and two fixture/observer failures, native1. The French resource actually produced the expected accented LOS, but PowerShell stdin had replaced the non-ASCII expected literal with a question mark. The Arabic literal was likewise corrupted before reaching Python. Kotlin Unicode escapes now preserve the predeclared independent expected labels exactly.

The root SideEffect's text-locale receipt did not recompose when correction was read only in a child scope. Read the actual correction state in the same root observer scope, pass its value unchanged to the production chart, and assert the actual Android locale immediately after setDefault. This adds no fake locale, map or measurement seam. Production chart/oracle/policy/tolerances remain unchanged. Both failed first-run XML assertions remain archived and are not product RED evidence. Attempt two test bytes are frozen before execution.
