---
type: Audit Report
title: Partial-save and global-velocity RED checkpoint
description: Freezes tests-only evidence for partial-write failure reporting, safe retry and global velocity conversion rejection before production repair.
tags: [audit, settings, profiles, evidence]
sources:
  - resource: native-archive-verification.json
  - resource: overflow-oracle-correction-review.json
  - resource: parent-review-provenance.json
  - resource: ../../../../architecture/unit-system.md
  - resource: ../../../../agent-workflows.md
status: stable
---

# Partial-save and global-velocity RED checkpoint

This packet is `COMPLETE_BOUNDED_RED_CHECKPOINT`: the latest six named selectors contain24 cases,18 genuine policy assertion failures and6 compatibility passes, with zero errors or skips. Every native runner exits1. This completes bounded RED evidence preparation; the feature remains NOT_IMPLEMENTED and there is no GREEN or repaired-policy claim. Production sources are unchanged. The historical directory name began with the nine Settings tests and was expanded before its first freeze to cover the independently relevant profile and overflow paths.

| Latest archived native selector | Cases | Policy failures | Compatibility passes |
| :--- | ---: | ---: | ---: |
| [Settings unit failure](red-attempt1-native.xml) | 9 | 7 | 2 |
| [Profile selection](selection-red-attempt1-native.xml) | 4 | 4 | 0 |
| [Profile save retry](save-red-attempt1-native.xml) | 1 | 1 | 0 |
| [Profile delete retry](delete-red-attempt1-native.xml) | 2 | 2 | 0 |
| [Settings velocity overflow](settings-overflow-red-attempt1-native.xml) | 1 | 1 | 0 |
| [Corrected global velocity control](overflow-red-attempt2-native.xml) | 7 | 3 | 4 |

The accepted policy is to report partial write failure and permit safe retry through the existing stores; rollback is not selected. Overflow/nonfinite converted velocity must reject before writes. These tests pin requested failure/retry and no-write behavior against current sequential repository coordination. They provide software failure-path evidence, not real database recovery, device lifecycle, transactional atomicity or a physical velocity calibration result. Application-contract edits remain deferred to final parent consolidation.

The [first overflow capture](overflow-red-attempt1-native.xml) is preserved unchanged:7 cases with4 failures included one invalid compatibility oracle expecting rounded `304.8` instead of the existing Float formatting `304.80002`. The [correction review](overflow-oracle-correction-review.json) records independent Python stdlib IEEE-754 binary32 proof, one exact expected-literal change, no prior capture changes and preservation checks. Only that compatibility expectation changed; the three genuine no-write-policy failures remain. The corrected rerun is fresh at `2026-10-18T20:05:45.439Z`, XML SHA256 `16D4F12AB1BC3E27547F8F45A9FB3C5B9ECC2F1F1CF673F7765E0F2091DB7AD9`. The invalid first oracle is excluded from the latest24-case total and is not a production defect.

[Archive verification](native-archive-verification.json) validates all seven native attempts, exact source ZIP inventories/payloads, native XML identities/counts/timestamps, extracted system text and closed runner-stream pins. Pre/post sources and outside-leaf inventories are unchanged within each run. Earlier archives retain the original overflow test; corrected current source differs by exactly that literal. The original Settings nine-case capture and sources remain unchanged. Wrapper exit0 records successful capture completion only; native exit1 is retained as the expected failing RED result. No DI bypass or native test rerun occurred in the documentation phase. Full Gradle streams are UNAVAILABLE through the normal runner. SYSTEMTEMP streams remain retained; live-temp reread is NOT_RUN, and `copy_matches_temp` is the original capture-process observation.

[Final preservation](final-preservation.json) checks the12570-file original baseline and12571-file expansion baseline. The generated global reference index is the sole inherited modification; no inherited file is missing. Seven new Kotlin test/fixture sources are the only additions outside this leaf relative to the original baseline, six relative to expansion. HEAD, Git index, shared indexes and staged/unstaged binary diffs remain unchanged. Every preexisting artifact in this leaf retains its bytes; older frozen packets are unchanged. Current test/index external pins are historical freeze identities; exact archived test payloads remain available after future authorized compatibility or repair changes.

[Documentation gates](documentation-gates.json) record actual documentation, project OKF and deterministic-index outcomes after referenced records exist. Shared helper and strings checks are NOT_RUN because no shared helper or resource changed. [Freeze verification](freeze-verification.json) repeats archive and preservation checks before the manifest and digest sidecar, which exclude themselves from owned records. [Parent provenance](parent-review-provenance.json) is transcribed; original mailbox bytes are UNAVAILABLE.

The [restart handoff](restart-handoff.json) requires independent review and separately authorized partial-save/velocity repair followed by GREEN protection. H04 desktop fresh-owner restore, B13 docs, U19/U24 copy and final consolidation remain. Source publication is STALE and must be LAST. Physical work is DEFERRED; science and performance are NOT_ASSESSED. A04/W11/W20 STOPPED3 remain unchanged. No commits, devices/ADB, ARTEMIS, cache deletion or resets occurred.
