---
type: Reference
title: Workspace local link resolution repair
description: Validates workspace absolute links without changing frozen transcripts or bypassing ordinary documentation checks.
tags: [audit, documentation, testing]
sources:
  - resource: preimplementation-oracles.json
  - resource: baseline-red.json
  - resource: targeted-green.json
status: draft
---

The documentation gate failed when a frozen recovered TXT receipt linked to an existing file using its fully qualified workspace drive path. Test-DocumentTarget joined that absolute path beneath the document directory, creating an invalid embedded colon. This repair recognizes native drive-absolute paths before joining, requires workspace containment before filesystem probes, and validates existence and anchors normally. Current-root-contained native POSIX absolute spelling is supported; other leading-slash targets retain OKF bundle-root semantics. These host-local links are compatibility behavior, not portable documentation approval.

Only Test-DocumentTarget changes. Its URL policies, file-URL rejection, repo-relative notation, bundle-root links, ordinary relative links, heading case and line anchors remain active. Drive-relative, provider, alternate-data-stream, UNC/device and malformed decoded local targets produce diagnostics. Containment precedes existence and anchor reads; reparse ancestry is refused. Local parsing failures return a bounded diagnostic, so malformed links do not terminate enumeration or hide later missing links. No TXT, transcript, archival or extension exemption is introduced. llms.txt remains discovered and checked.

The [independent test source](targeted-tests.preimplementation.snapshot) was frozen before implementation. The unchanged helper produced actual RED: 25 failures across 45 assertion executions, exit one, including the observed existing absolute target throwing. No fixture setup failure occurred. The same test bytes then pass 43 assertions, exit zero. RED includes two additional assertions recording thrown MD/TXT enumeration; GREEN reaches the ordinary three-target outcome checks. Tests cover absolute existence and anchors, outside-root/prefix-sibling containment before filesystem access, malformed paths, prior link forms, TXT/MD continuation, llms discovery, and a scratch-contained junction pointing outside the fixture workspace. Only unique scratch paths are created and removed.

The targeted script is also called by the general helper suite. The full helper gate is NOT_RUN here because the parent explicitly batches it after the remaining matrix tooling work. This packet runs targeted resolver tests and the prescribed documentation verification; application tests, benchmarks, device checks and current scan publication are NOT_RUN by scope. All frozen recovery, scanner, Target, Timer and H04 packet bytes remain unchanged. The original scanner packet's documentation FAIL and unavailable original capture timestamps remain historical evidence.

The [prior scanner HIGH receipt](scanner-high-prior-approval.json) is literal transport of the completed approval at its recorded pins, not a new scanner review. This repair grants no scientific, linguistic, hardware, universal runtime or final matrix approval. Parent owns final review and source-scan publication.
