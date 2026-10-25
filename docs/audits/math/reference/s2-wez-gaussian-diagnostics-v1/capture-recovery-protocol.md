---
type: Audit Diagnostic Protocol
title: S2 runner capture recovery protocol
description: Preserves observed native results and preregisters one identical command using isolated live temporary streams.
tags: [audit, wez, capture]
sources:
  - resource: capture_recovery.py
  - resource: native-attempt1-prelaunch.json
status: draft
---

The original named command produced fresh XML with three passing tests and all 64 Gaussian rows, then its PIPE capture waited for EOF. Its runner exit is UNKNOWN and unrecovered PIPE streams are UNAVAILABLE. Only verified inner capture Python PID 23132 was terminated after exact creation-time, parent and command checks; outer capture unwound with exit 1, which is not the runner exit. Gradle and Kotlin daemons remain untouched.

One identical command is authorized to establish runner termination and recover logging. The original test, resource, source pins, protocol and helper remain unchanged. No resampling, selector changes, forced tasks, source touching or oracle adjustment is allowed. A cached command outcome does not establish another native execution. The original observed XML and this command's result remain separate evidence.

The new helper freezes the existing eleven pins plus its own bytes and this protocol before Popen. Its exact argv comes from the original prelaunch record. Exclusive unique live files are created under resolved system TEMP; Popen waits for the runner process rather than pipe EOF. After runner exit, complete available runner-stream bytes are snapshotted into new immutable packet names. Later descendant writes affect only retained live temporary files, never the packet snapshots. No automatic cleanup occurs. Full Gradle streams remain suppressed by the unchanged runner and UNAVAILABLE. XML freshness is determined against the immediate prelaunch bytes; raw XML and system text are retained, with cached XML explicitly identified.
