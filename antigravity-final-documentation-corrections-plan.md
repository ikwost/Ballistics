# Antigravity: Final Documentation Corrections

## Objective and authorization

Correct the evidence wording remaining after Codex's qualified acceptance, then republish and check the current-worktree source scan. No additional feature implementation or emulator reruns are required by this assignment.

Use exclusive writer and Gradle ownership. Read `AGENTS.md`, `docs/agent-workflows.md`, and `.agents/subagents/doc-maintainer.md` before starting.

## Inputs

- Previous handoff: `C:\Users\ikwos\AppData\Local\Temp\antigravity-final-reconciliation-handoff-20261024.md`
- Previous evidence directory: `C:\Users\ikwos\AppData\Local\Temp\antigravity-final-reconciliation-20261024`
- Previous ZIP: `C:\Users\ikwos\AppData\Local\Temp\antigravity-final-reconciliation-20261024.zip`
- Previous ZIP SHA-256: `BF1D796909484871B282CC272DA3E1196FFAF23FD09FDD2CB155DBF6A1639C7F`
- Previous assignment: `antigravity-final-reconciliation-publication-plan.md`

Preserve all original packages unchanged. Produce a timestamped successor outside the checkout.

## Phase 1: Capture the baseline

1. Confirm ownership and capture existing status/diffs and relevant hashes externally.
2. Preserve the dirty worktree and all unrelated edits.
3. Keep application Kotlin, XML resources, Gradle configuration, and schemas read-only. Do not commit, reset, restore whole files, clear caches, or launch ARTEMIS.

## Phase 2: Correct claims

Inspect `docs/remaining-implementation-execution.md`, `docs/remaining-agent-work-plan.md`, and other current summaries that repeat these claims. Use the following evidence boundaries consistently in repository documentation and successor package summaries:

| Claim | Required wording/disposition |
| --- | --- |
| Clipboard export/paste chronology | REPORTED where raw action or payload evidence is incomplete. Preserve separately supported observations. |
| Camera/FileProvider cancellation cleanup | REPORTED where chronology or cleanup proof is incomplete. Do not extend a screenshot into complete workflow verification. |
| Installed-device APK identity | REPORTED unless actual device `pm path` and `sha256sum` outputs support the identity claim. Host APK hash verification remains separate. |
| Historical deep-link selector/timing causes | Inferred unless original script/trace evidence proves the cause. Successful reruns establish observed destinations, not the historical cause. |
| “No production code defect exists” | Replace with “No production defect identified in these reruns.” |

Preserve the seven successful deep-link rerun observations, the original failed observations, and fresh-versus-retained evidence distinctions. Do not rerun emulator cases solely to remove qualifications.

Retain PROVISIONAL_AI translation status, native-human NOT_RUN, physical-hardware limitations, skipped tests, historical failures, and unsupported numerical REVIEW routes. Do not claim scientific or release approval.

If a concrete production defect appears, stop before publication and return a bounded defect report to Codex. Source repairs are outside this assignment.

## Phase 3: Finish documentation and verification

1. Complete affected documentation, ledgers, and deterministic index updates. Record this plan's disposition where applicable.
2. Run `& .\scripts\agent\verify_docs.ps1` and any other gates actually required by changed documentation tooling. Run helper regressions only if helpers change.
3. Capture commands, raw outputs, native exit codes, and limitations externally. Report failures honestly.
4. Do not run unrelated tests or builds. Do not install missing prerequisites automatically.
5. Finish every repository edit before Phase 4, including completion notes and index generation.

## Phase 4: Republish and check

From the repository root:

```powershell
& .\.venv-docs\Scripts\python.exe -B .\docs\audits\math\build_source_scan.py --current-worktree
# Capture the native exit code separately. Continue only on success.
& .\.venv-docs\Scripts\python.exe -B .\docs\audits\math\build_source_scan.py --check-current
# Capture this native exit code separately.
```

- Use the prepared interpreter; report an unavailable prerequisite rather than installing it automatically.
- Do not use `--finalize` or historical generators.
- These must be the final repository mutation/check pair.
- Any subsequent repository edit or unrelated status change requires republishing and rechecking.
- Afterward, perform only read-only verification and external packaging.

## Phase 5: Package and release

Deliver a new versioned external directory and ZIP containing:

- Corrected handoff and summary with the qualifications above.
- Exact changed-file list and final source/documentation/Git/index pins.
- Verification logs and individual native exit codes.
- Final published Markdown and manifest hashes.
- File manifest with SHA-256 and byte lengths, excluding itself.
- ZIP path, byte length, and SHA-256.
- Explicit writer and Gradle ownership release.

Do not modify the checkout while packaging. No additional emulator, localization, image, or production work is needed unless a concrete new issue justifies a separate assignment.

## Acceptance criteria

- Current summaries consistently distinguish observed, reported, inferred, and unverified claims.
- Original packages and failed observations remain preserved.
- Production sources remain unchanged.
- Applicable documentation verification has truthful outcomes.
- Publication and freshness check both exit 0, with no later repository changes.
- Successor evidence package and ownership release are delivered.

Return actual values in the repository completion block:

```text
### [AGENT_HANDSHAKE_RESPONSE]
Agent: Antigravity / doc-maintainer
Status: COMPLETED | INCOMPLETE | BLOCKED
Attempts: actual number
Files Touched: task-owned paths, or none
Verification: command -> PASS (0) | FAIL (actual code) | NOT_RUN (reason)
Summary: corrected claims, retained qualifications, remaining work, evidence path, ownership release
```
