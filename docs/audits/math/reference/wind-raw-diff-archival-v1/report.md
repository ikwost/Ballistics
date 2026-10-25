---
type: Audit Report
title: Wind raw-diff archival pointers
description: Preserves two historical raw Git diffs in a pinned archive while validating separate ASCII live pointers.
tags: [documentation, audit, archival]
sources:
  - resource: ../s2-wind-execution-v1/review-manifest.json
  - resource: ../source-context-resolution-v1/ROOT_RAW_DIFF_ARCHIVAL_PLAN.txt
  - resource: ../../../../../scripts/agent/common.ps1
  - resource: ../../../../../scripts/agent/test_wind_raw_diff_archival.ps1
status: draft
---

# Wind raw-diff archival pointers

Two ROOT-generated historical raw diff captures included copied removed-line
relative links and historical mojibake. The previous source-context packet's
final documentation result remains FAIL46 (44 copied links and two hygiene
findings); its full helper result remains FAIL1 across575 assertions. Those
failed captures and its frozen handoff JSON remain unchanged. The JSON's
escaped-view proposal is superseded by the root-relayed fresh HIGH approval
for short ASCII pointers, saved here with attribution; original mailbox byte
identity is unavailable.

## Exact raw identity and derived views

The original wind manifest remains9868 bytes, SHA256
`B865F7CF1B813905294565B312ED9A08974D43C306D92D346308DAEAE764D429`,
with its unchanged87-byte sidecar and46 original records. Exactly two live
TXT paths now contain explicitly DERIVED ARCHIVAL POINTER views. Each original
raw capture is5736699 bytes, SHA256
`8692E27CEFCA8E5F540E54112A3564B70445B30C0DB4B4A336162C6E9266C86F`.
Both complete streams, including every original line ending, trailing space and final byte,
are retained under their exact logical path names in `raw-diffs.zip`.
Raw identity comes exclusively from verified ZIP payload bytes. No raw bytes
are reconstructed from pointer text; the pointers are not normalized diffs.
Because both payloads are identical, exchanging identical bytes between their
correct entries is unobservable. Tests instead change entry identities,
inventory and payload bytes.

The separate exactly-one `WindRawDiffViews` supplement registration validates
both rows before returning either historical raw alias. It checks strict
fields and types, the original source identity/schema/46 unique records and
exact two matching records, sidecar binding, archive pin, exactly two unique
safe regular entries and their complete payload lengths/hashes, and each
live pin plus its exact fixed ASCII template. It never extracts the ZIP.
Any invalid row clears both aliases. This does not extend H01 normalization,
U06 source contexts or Target/Timer discovery-index qualifications. Other
historical source records are schema/path checked without claiming every old
record is unchanged current-live evidence.

Every current text file retains ordinary UTF-8/BOM/control/mojibake and link
checks. No TXT, diff extension, directory or capture class is excluded. The
raw copied links are inside ZIP payloads; pointer text has no copied Markdown
links. The focused suite tests ordinary links and hygiene outside the pointers
and tampered pointer text too.

## Preservation and verification

`baseline-captures.json` binds new HEAD, full status and full staged/unstaged
Git diffs. Raw baseline diff captures use `.diff`; active gate output stages
in system TEMP and is copied only after exit. `baseline-pins.json` records
inherited application/source/test/resource and frozen packet identities.
`preservation.json` records final comparisons with explicit task exceptions.
No application source, application test, resource, native evidence or progress checklist
is edited. No commit, install, dependency preparation, ARTEMIS, ADB, device,
emulator, UI, native test or mathematical acceptance rerun occurs.

`historical-source-context-aliases.json` verifies each changed external source
pin from the prior68-record source-context packet against its exact existing
`authored-files.zip` entry. Unchanged records remain live. The old packet and
its manifest/sidecar are unchanged; its old source versions are historical,
not claimed current. Prior wind navigation aliases remain bound to their
existing archives; the new navigation baseline is separately archived here.

The first focused run failed a test fixture assumption that the raw diff contained
CR bytes; the originals use LF. The corrected fixture changes an existing LF
into CR and tests exact byte retention. This failure is retained separately;
no original payload changed. The second focused run reached a file-symlink
fixture whose host privilege was unavailable. An unprivileged directory
junction ancestor now exercises the same reparse guard; no elevation or machine
configuration change occurred. Both are fixture/setup failures, not validator
behavior failures. A handoff parsing assertion initially included
adjacent record-count text in the prior source-context digest; the original
64-hex hash and unchanged sidecar were confirmed before alias verification.

The new review manifest pins internal packet evidence, including exact authored
source versions in `authored-files.zip` and navigation before/after ZIPs. Global
reference navigation and the parent progress checklist are publication-time
observations only, not required-current records in this new packet. Later
navigation additions therefore do not invalidate this packet. Existing frozen
manifest and alias contracts are unchanged.

Actual focused/helper/docs results and complete closed-process captures are
recorded in `gate-outcomes.json`. Embedded OKF project and deterministic-index
results are reported separately. Strings verification is NOT_RUN because no
resources changed. All native/math/UI work is NOT_RUN by task scope. Fresh
independent HIGH review remains pending.

### [AGENT_HANDSHAKE_RESPONSE]

Agent: doc-maintainer
Status: COMPLETED pending independent HIGH review
Attempts: actual gate attempts in gate-outcomes.json
Files Touched: separate validator, registry/wiring, focused test/aggregation, workflow, supplement, exact two pointer paths and deterministic indexes
Verification: gate-outcomes.json records actual PASS/FAIL/NOT_RUN outcomes
Summary: exact historical raw ZIP identity with separately verified live pointers
