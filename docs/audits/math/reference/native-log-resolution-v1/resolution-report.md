---
type: Reference
title: H01 native log archival resolution
description: Records exact historical H01 capture bytes and their strictly reconstructed UTF-8 views.
tags: [documentation, evidence]
sources:
  - resource: resolution-manifest.json
  - resource: ../hitfactor-share-long-v1/packet-manifest.json
status: stable
---

# H01 native log archival resolution

This supplement resolves seven historical UTF-16LE BOM captures without changing ordinary text hygiene. It preserves all 31 original H01 files as exact entries in [original-h01.zip](original-h01.zip). The old packet manifest and execution report remain byte-identical. The 30 old artifact pins plus the source manifest pin resolve to archive bytes through [resolution-manifest.json](resolution-manifest.json); the seven live views carry new, separate UTF-8 pins.

Conversion removes exactly the two FFFE BOM bytes, decodes with strict UTF-16LE, and encodes with strict UTF-8 without BOM. It preserves every character, CRLF, trailing space, ANSI character if present, and capture wrapping. No native test, Gradle task, ADB command, emulator, ARTEMIS session, source scan publication, install or commit ran.

The exact supplement manifest SHA-256 is registered in the documentation registry. Validation checks archive hash, exact 31-entry inventory, each raw size/hash, original manifest pin and inventory, exact seven original/live aliases, strict reconstructed views, and the other 24 unchanged live originals. It rejects traversal, reparses, duplicate/case aliases, extra/missing entries, changed pins and invalid encoding. Every live text file still passes ordinary BOM and UTF-8 hygiene.

Baseline: 8,019 files pinned; 8,008 unchanged; exactly seven authorized live views and four authorized helper/registry files differ. The workflow receives the separate chronological explanation. Application source, resources, Favorites tests and all other evidence retain baseline bytes. See [preservation.json](preservation.json) and [baseline-pins.json](baseline-pins.json).

Regression RED: helper exit 1 because the new resolver capability did not exist (not an existing parser defect). The pre-existing documentation BOM failure was established in the parent audit; it was not rerun here before conversion. Frozen mutation oracles cover archive/raw/live/source/manifest corruption, changed line endings, malformed UTF-16, missing/duplicate/extra entries, traversal and duplicate aliases. Fixture pin metadata was completed for explicit original-size/hash checks; a multi-artifact fixture then exposed PS 5.1 array wrapping, corrected without weakening the oracle. Additional exact-case, unchanged-file and reparse cases pass. [RED output](helper-red.txt), [GREEN output](helper-green.txt).

Helper gate: PASS (0), 105 assertions. Documentation local hygiene/references: PASS. Full verify_docs and OKF wrapper: FAIL (1), immutable historical H01 execution-report.md lacks YAML frontmatter. This baseline defect remains outside this archival resolution scope. Index freshness: FAIL (1), parent reference index and new supplement index are stale/missing. Narrow index handoff is pending parent authorization. See the captured gate outputs.

Scope remains H01 only. Other 166 historical packets and 57 missing raw references are not reconciled by this change. Historical resource/Favorites raw seven-file pins remain historical capture pins, now separately qualified. Pending H01/source-41 review, resource 7+4 review, performance six-group review and the 110-row matrix remain separate parent handoffs. Existing saved-math source-39 GREEN and HIGH review, resource semantic/parity results, and new Favorites RED results are unchanged.

| Original archive entry | Original bytes / SHA-256 | Live UTF-8 bytes / SHA-256 |
| --- | --- | --- |
| compat-HitFactorScoreTest-runner.txt | 94 / 67D6FAD1E8706997A6C0549A6E6A600218ECF1140C1E222AC10E33BEAE8E6B85 | 46 / 832A117F279F592EDE3D864A26F3C5D8EB8DBCC467F4C9A20CAFBF73E291F562 |
| compat-HitFactorTimeBoundaryTest-runner.txt | 132 / AAD7134E6D6E9FB243FAC530AA3DD38C4AB3254044B0371C731E835CE217D589 | 65 / 370DA159070E38CEDD7CD296446DE08A79DEDB5AC3EC30EEE038A896EB4264B0 |
| compat-HitFactorUseCasesTest-runner.txt | 102 / 2F1B492F0A0547EB6648D344E46271766D97FB7EFFE8AF230C2312E063BB611D | 50 / 50C7B2CE3CCBC8CE7891AC9BBCFE258C90AA1D3BF2B2562B83EE9CE938E15329 |
| compat-HitFactorViewModelTest-runner.txt | 126 / 7B1B524C9ACD2A1EF869D9DE5414DC33723BD4CDF3A816D3210228E28BF261D6 | 62 / E9EF799D7E6C8BD0005B1D748092E0CCB9A8FD317D3BF1F20FB2C32E55774E66 |
| green-runner.txt | 142 / 914ECD8B4D18D18574100675EBC42BE21AB75670C16467344907166FA5B33C7B | 70 / 547D00F796B46ECE299DDDCAFBF2BFAD7DF1B5833E6336BB8C8702C750DDEE01 |
| red-normal-elevated-runner.txt | 2054 / BFD4D0CD98DD13C6D2F9E053ED719A7F4F5950C5226C6B0A5FE5F58EF11325F4 | 1026 / 7822EDCAFE5F7AC8E43DC96112BA686C4861CF31D4E32F2C538C04AF49604006 |
| red-normal-runner.txt | 858 / 2B0C084DA1C15FCCAD8A31893BE129BE70405222E0312504BA088289DC11343E | 428 / B78552B9923E666719AB8365E095A8C3F831711B18E33557E1F9C89CD2621803 |
