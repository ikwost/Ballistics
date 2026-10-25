# Antigravity: Final Evidence Reconciliation and Source-Scan Publication

## Authorization and outcome

Codex authorizes Antigravity to reconcile the routine-validation evidence and publish the current-worktree source scan under exclusive writer and Gradle ownership. This authorizes a qualified current-state publication, not universal device, scientific, or release approval.

Read `AGENTS.md` and `docs/agent-workflows.md` before starting. Apply the documentation-maintainer role at `.agents/subagents/doc-maintainer.md`. Localization, emulator testing, image testing, and routine verification remain Antigravity-owned. Complex production repairs return to Codex.

## Inputs

- HIGH review: `C:\Users\ikwos\AppData\Local\Temp\routine-delivery-freeze-high-review-20261024\review.md`
- Explicit authorization: `C:\Users\ikwos\AppData\Local\Temp\routine-delivery-freeze-high-review-20261024\authorization.txt`
- Reviewed routine package: `C:\Users\ikwos\AppData\Local\Temp\antigravity-routine-validation-20261023`
- Frozen original ZIP: `C:\Users\ikwos\AppData\Local\Temp\antigravity-routine-validation-20261023.zip`
- Original ZIP SHA-256: `7A17EEE2D68F9F0FEEAA0C0C0C230E7219C2846A84F5FD77E618BDB0729AE1FE`

Preserve these original artifacts unchanged. Create a timestamped successor directory and ZIP outside the checkout.

## Phase 1: Establish ownership and baseline

1. Confirm exclusive writer and Gradle ownership; do not overlap with another agent.
2. Capture HEAD, status, existing diffs, index/stage state, and relevant source hashes externally. Preserve all pre-existing dirty files.
3. Check the review's pinned inputs against the actual worktree and package. Report differences before extending prior conclusions.
4. Keep application Kotlin, XML resources, Gradle configuration, and schemas read-only. Do not commit, reset, restore whole files, clear caches, or launch ARTEMIS.

## Phase 2: Reconcile contradictory deep-link results

The reviewed ledger contains 46 observations: 39 passing and seven false. Its blanket PASS summary is inconsistent with the rows.

| Cold-launch input | Recorded actual route |
| --- | --- |
| `app://sniper` | ShotTimer |
| `app://sniper/` | ShotTimer |
| `app://matches/` | Unknown |
| `app://unknown` | Unknown |
| `app://BALLISTICS` | Unknown |
| `app://ballistics:8080/` | Unknown |
| `app://target//` | Unknown |

1. Read the actual route contract and distinguish cold-launch fallback from warm-delivery behavior. An Unknown observation alone does not establish a resolver defect or successful rejection.
2. Reconcile each row from actual action and observation evidence. Use targeted emulator reruns if necessary; no whole-suite rerun is required solely to remove qualifications.
3. Preserve original observations. Record reruns as separate entries with timestamps, device identity, launch command, initial state, APK linkage, observed destination, and evidence paths.
4. Correct totals and summaries. Unresolved contradictions remain FAIL/UNRESOLVED; do not relabel them PASS without evidence.
5. If a concrete production defect requires source edits, stop before final publication and return a bounded defect report to Codex with reproduction steps and evidence. Do not implement the repair under this assignment.

## Phase 3: Correct evidence scope and provenance

1. Separate fresh execution, retained verified results, reported observations, and unverified claims.
2. Qualify claims lacking native execution logs, action evidence, clipboard payload evidence, or installed-APK provenance as REPORTED, NOT_PROVEN, or NOT_RUN as appropriate.
3. Replace placeholder installed paths only with actual captured values. Source hash equality does not prove installed-APK identity or scientific correctness.
4. Preserve historical failures, skipped tests, unresolved numerical REVIEW routes, PROVISIONAL_AI translation status, native-human NOT_RUN status, and physical-hardware limitations.
5. Do not claim screenshots prove unrecorded actions, audio output, durable database inspection, or complete lifecycle coverage.

## Phase 4: Complete repository documentation and gates

1. Update only task-relevant documentation, queues, ledgers, review/routing records, and deterministic indexes. Include this handoff's final disposition in the documentation inventory as applicable.
2. Keep unsupported numerical routes REVIEW. Do not invent inventory IDs, mapping approvals, whole-file attestations, or scientific PASS claims.
3. Run applicable documentation verification before publication. If helper scripts change, run their regression gate. Run targeted tests only when justified by an actual change or unresolved concern; never run unfiltered Gradle tests.
4. Capture exact commands, native exits, outputs, and limitations externally. Report baseline gate failures honestly.
5. Finish every repository edit and generated index update before Phase 5. No completion note or repository ledger update may be deferred until after publication.

## Phase 5: Publish and check the final source scan

From the repository root, use the prepared interpreter:

```powershell
& .\.venv-docs\Scripts\python.exe -B .\docs\audits\math\build_source_scan.py --current-worktree
# Capture this command's native exit code before continuing.
& .\.venv-docs\Scripts\python.exe -B .\docs\audits\math\build_source_scan.py --check-current
# Capture this command's native exit code separately.
```

Proceed to the check only if publication succeeds. If the interpreter is unavailable, report the missing prerequisite; do not install dependencies automatically.

- Do not use `--finalize` or a historical generator.
- These commands must be the final repository mutation/check pair.
- Afterward, perform only read-only verification and external packaging.
- Any subsequent repository edit or unrelated status change invalidates freshness: finish those changes, then republish and recheck.
- Preserve failed or interrupted outputs for diagnosis. Do not conceal publication/check failures.

Honest REVIEW/UNRESOLVED qualifications may accompany publication if no production repair is required.

## Phase 6: Deliver and release ownership

Create a successor evidence package outside the checkout containing:

- Corrected summary, per-case ledger, and reconciliation of original versus rerun results.
- Raw evidence supporting new claims, with exact timestamps and commands.
- Fresh versus retained test/gate accounting and native exit codes.
- Final source/config/resource/test/review/Git/index pins, including the published scan pair.
- Qualified build and installed-device provenance.
- File manifest with SHA-256 and byte lengths; exclude the manifest itself from its inventory.
- ZIP path, length, and independently computed SHA-256.
- Remaining limitations and explicit writer/Gradle ownership release.

Restore any device locale/font-scale changes and dispose of test data before the final freeze. Do not modify the checkout while packaging.

## Completion criteria

- Original evidence is preserved and the successor package is independently identifiable.
- All seven contradictory observations have evidence-backed dispositions or explicit FAIL/UNRESOLVED status.
- Summaries agree with case rows; unsupported claims are qualified.
- Production sources remain unchanged, or the task stops and returns a concrete defect to Codex.
- Applicable documentation gates have truthful recorded outcomes.
- Publication and freshness check both exit 0, with no subsequent repository changes.
- External package hashes and ownership release are delivered.

Return the repository completion block with actual values:

```text
### [AGENT_HANDSHAKE_RESPONSE]
Agent: Antigravity / doc-maintainer
Status: COMPLETED | INCOMPLETE | BLOCKED
Attempts: actual number
Files Touched: task-owned paths, or none
Verification: command -> PASS (0) | FAIL (actual code) | NOT_RUN (reason)
Summary: result, retained limitations, remaining work, evidence path, ownership release
```
