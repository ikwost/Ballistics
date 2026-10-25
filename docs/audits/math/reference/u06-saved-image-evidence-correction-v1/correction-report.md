---
type: Evidence Correction
title: U06 saved image evidence correction
description: Corrects staged-index preservation wording and XML stream extraction without changing frozen evidence.
tags: [audit, favorites, evidence]
sources:
  - resource: ../u06-saved-image-discard-repair-v1/execution-report.md
  - resource: ../u06-saved-image-discard-repair-v1/preservation-checks.json
  - resource: ../u06-saved-image-discard-repair-v1/native-tests.xml
status: draft
---

# U06 saved image evidence correction

This append-only supplement corrects two metadata errors in the frozen U06 repair packet. The original manifest remains SHA256 98C1ADD40ABD302111FC8CB5378253495664AB99499B6409A19460E13EBA45D5; all 34 internal records, including its report, preservation checks and erroneous extracts, remain byte-exact. Source and tests are unchanged; no native test rerun occurred.

The original preservation-checks.json literally says index_unchanged=false. The earlier report's unqualified statement that HEAD/index were unchanged is unsupported as an index preservation claim and is superseded by this paragraph. The earlier baseline-index.diff is zero bytes; the current read-only git diff --cached --binary --full-index output is also empty. HEAD is 3550f35125667b7a87838c52bb5f1c2a674834af. These observations support semantic equality of the empty staged diff and unchanged HEAD only. Historical raw Git index identity is NOT_ESTABLISHED because no baseline raw index hash was captured. The false field is preserved; no replacement historical raw pin is invented. [Observed index evidence](observed-index-evidence.json) records this narrower claim.

The old native-system-out.txt and native-system-err.txt each contain the 21-byte text System.Xml.XmlElement, a .NET type rendering rather than stream content. Those views remain unchanged as erroneous historical artifacts. The intact [native XML](../u06-saved-image-discard-repair-v1/native-tests.xml), SHA256 71816239B7F0CBEF73682AE689D3A091D4326F366826170C5BAF46B1B37B8F8A, has empty CDATA InnerText at /testsuite/system-out and /testsuite/system-err. New [extract provenance](stream-extract-provenance.json) binds that exact source hash, XPath, extraction operation and UTF-8 without BOM representation to two derived zero-byte files, each SHA256 E3B0C44298FC1C149AFBF4C8996FB92427AE41E4649B934CA495991B7852B855. Neither XML streams nor the runner's success summary represent complete Gradle stdout/stderr. The original native-runner-stdout/stderr.txt remain the captured runner output within that scope.

The native outcome remains valid: 21 tests, 21 PASS, zero failures/errors/skips, native exit 0. The holder remains SHA256 2F4B89CC8A527DAF7A63BD33B454B56F4D576EB62E68B19A36FA2198FA65E97B; test SHA256 C96313A1AE9409E67E73E860F7222DB6EED3F2DEC499A676BA57D4E6512EE36D. Root relays that fresh HIGH /root/plan_remaining_physical_claims/u06_fresh_none_review approved the whole-holder U06 source repair. That source approval does not approve this new correction supplement, which awaits a separate HIGH check. The reviewer subsequently supplied the literal JSON row, recorded in [relayed source review](relayed-high-source-review.json) with [relay provenance](review-relay-provenance.json). Original review-message bytes are unavailable; the local transcription hash identifies this artifact only and is not an authored or cryptographically pinned original message.

[Historical aliases](historical-aliases.json) preserve the repair manifest's old progress/reference-index identities before the current append/index update. No original manifest is repinned. Current HEAD, empty staged diff, unchanged unowned tracked hashes, all old packet records, source/test pins and derived extracts are checked separately in preservation-checks.json. Local metadata/link/UTF-8/discovery-index checks are local only; full documentation gates remain parent-owned and deferred to consolidation. No source, build configuration, routing, case matrix or current source-pair edit, native invocation, physical action, installation or commit belongs to this task. Physical verification remains DEFERRED; fake repository/cleanup-request evidence does not establish real Room commits or actual filesystem deletion.

### [AGENT_HANDSHAKE_RESPONSE]

Agent: doc-maintainer with bounded evidence-correction authorization
Status: COMPLETED
Attempts: 0 native; one local correction
Files Touched: new correction supplement; continuation progress append; ordinary reference index
Verification: frozen source/native evidence -> PASS preservation; local metadata/links/UTF-8/indexes -> PASS; native rerun -> NOT_RUN (not needed/authorized); full documentation gates -> NOT_RUN (parent consolidation)
Summary: index identity claim narrowed; XML extracts corrected by new provenance-bound derivations; separate HIGH correction review pending.