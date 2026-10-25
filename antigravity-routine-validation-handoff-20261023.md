# Antigravity: routine validation and evidence handoff, 2026-10-23

## Ownership and task split

The user now assigns localization work, emulator testing, image testing and other
routine work to Antigravity. Codex retains complex implementation, architectural
decisions and high-effort review. This handoff assigns the concrete routine work
below; do not expand it into a new architecture or numerical refactor.

Repository: `C:\Users\ikwos\AndroidStudioProjects\BallisticSpec`.
Codex has stopped source edits and test/build execution. A read-only architecture
review may finish concurrently. Before starting, confirm no writer or Gradle owner
is active; then hold both slots until your work is finished. Codex must not write
shared sources or run Gradle while Antigravity owns them. No user CLI switching
or further confirmation is needed between the authorized phases below.

Read [AGENTS.md](AGENTS.md), [agent workflows](docs/agent-workflows.md), the
localization/QA/test roles and relevant feature skills. Preserve the existing
dirty worktree, index, accepted localization work and prior evidence. No resets,
whole-file restores, commits, automatic ARTEMIS or cache deletion.

For this validation assignment, application Kotlin, XML, Gradle files and schemas
are read-only. Image/localization defects belong in your findings; do not silently
change the architecture under review. A later explicitly assigned repair can have
its own source baseline and writer stage.

## 1. Recover and finalize the completed module-boundary evidence

The MEDIUM implementation agent hit its usage limit after freezing source and
most evidence. Its background helper capture subsequently completed. Do not
restart the implementation or rerun passing suites merely because completion
metadata is unfinished.

Original recovery packet:
`C:\Users\ikwos\AppData\Local\Temp\module-boundaries-medium-20261023`.

Read existing `final-source-pins.json`, `final-owned/`, `owned-phase.patch`,
`preservation-proof.json`, `fresh-native-evidence.json`,
`named-test-summary.json`, `gates.json`, raw captures and per-run XML.
Inspect existing process/log state before launching anything. Do not kill an
unrelated process based only on a process name.

Verified/reported results to reconcile against raw artifacts:

| Scope | Result and qualification |
| --- | --- |
| Stage A image protections | Eight existing suites, 107 passes; run before Stage B, with image implementation/assertions unchanged afterward |
| Image adapter | Nine cases: seven passes, two explicit Windows FileProvider skips; earlier real-provider two-failure attempt preserved |
| Stage B DI/ViewModels | Six suites, 147 passes; run after production binding/dependency edits |
| Production dependency graphs | 28 real debug/release compile/runtime graphs exclude `core:data` |
| Integration-test graphs | Six real test classpaths retain the required data dependency |
| Injected dependency control | Expected exit 1, four Target production-classpath violations; invocation-only, no source mutation |
| Normal debug assembly | Exit 0, 11 executed tasks; no compiler/DI bypass |
| Documentation | Exit 0, 3,059 documents, 147 OKF concepts, zero failures |
| Full helper regression | `helper-regressions-exit.txt` is 0; `helper-regressions.txt` ends with 592 assertions PASS |

The original `gates.json` still says helpers RUNNING. Preserve the original packet
and issue corrected completion metadata in a new timestamped delivery, referring
to or copying the exact original artifacts with their hashes. Do not invent old
execution times, native outputs or fresh reruns. Report expected negative controls
separately from failing product tests; retain superseded/failed attempts.

Source preservation evidence reports 22 owned paths and 14,888 unchanged unowned
files from a 14,904-file baseline, plus unchanged raw index hash/staged diff.
Verify applicability before repeating those claims. This parent-owned handoff was
added afterward; identify it as a later coordination document, not an unexplained
mutation in the original interval.

The production change introduces a pure-string image-acquisition interface/data
adapter, switches two launcher callers, moves three unchanged lazy repository
bindings into the data module, and removes seven production data dependencies.
Three real integration-test dependencies remain. It must preserve original-URI
fallback, prefixes, nullable camera results, cancellation/occurrence ownership,
separate file/content URIs and lazy service activation.

Keep the four captured D8 generated Koin hint-method warnings and their artifact
pins. Their cause is unproven. Do not suppress them, clean caches or disable DI
validation to obtain a cleaner report. Report real startup/runtime failures if
observed; warnings alone are not proof of runtime failure.

## 2. Bind the current build and device evidence

The completed module-boundary debug APK is archived in the recovery packet.
Reported/current pin:
`AECB07117DD8AE9417F000FF3FAA67679EF9748F2ED945A28C296D568A9EC751`.
Earlier localization/deep-link APKs do not represent these later changes.

Check current source/resource pins and APK bytes before testing. If unchanged,
reuse the verified build with explicit provenance. If rebuilding is necessary,
run normal debug assembly, archive actual task outcomes and pin the new APK.
Never call UP-TO-DATE/FROM-CACHE newly executed compilation. Use named test classes
through `run_test.ps1`; no unfiltered Gradle tests or compiler/DI bypass.

Select an explicit authorized emulator/device. Record serial, API, build metadata,
locale, font scale and package version. Prove installed base APK bytes match the
chosen host APK. Inspect fresh UI bounds before actions and use unique evidence
filenames. Restore settings afterward; do not clear application data or overwrite
existing user records without a separate justified need.

## 3. Image and camera/provider validation

Run all remaining image tests and emulator image workflows here. The two host
adapter skips arise from AndroidX FileProvider's POSIX path handling on Windows;
a static provider seam is not a real Android provider integration pass.

On Android, validate the unchanged FileProvider configuration and the real
acquisition interface/adapter through Target and Favorites workflows:

- Camera launch/output URI permission, cancellation and clean return. A virtual
  camera is workflow evidence, not optical accuracy evidence.
- Gallery/picker acquisition, real cached-image bytes and correct target/profile
  prefixes; preserve original URI behavior when copying cannot succeed.
- Distinct private file URI and shareable capture content URI, actual provider
  authority/root behavior, nullable failure handling and no stale-image publication.
- Rapid repeated launch, route departure/re-entry and stale result/cancellation
  scenarios, using supported UI actions and the existing occurrence/lease policy.
- Profile image retention/cleanup across save/cancel/delete and shared references;
  create uniquely named disposable records and remove only those records afterward.

Keep host adapter tests, real file-byte tests, mocked/static provider forwarding
tests and on-device cases in separate ledger tiers. Missing hardware or an
unavailable scenario is BLOCKED/NOT_RUN, not PASS. If no suitable device exists,
finish independent evidence packaging and list exact outstanding cases.

## 4. Emulator navigation and localization carry-forward

Use the final chosen build for these routine cases; do not switch between APKs
without recording and rechecking their hashes.

- Exact deep links: seven canonical routes plus supported aliases, with absent or
  single root slash; exercise cold and warm delivery. Unknown cold intents fall
  back to Target; unknown warm intents leave the current route unchanged. Reject
  foreign schemes, case/whitespace changes, userinfo/ports, encoded/extra paths,
  queries/fragments including empty suffixes. Extras remain navigation-untrusted.
- Actual Match creation/confirmation/invalid-value recovery/reopen and stale wind
  callbacks. Prior host dialogs remain BLOCKED; direct VM dispatch is not dialog
  interaction. Exercise the actual export copy action and clipboard/paste result,
  not only direct ClipboardManager calls. Preserve BSPEC1 bytes and user names.
- Remaining localized weather, Tools and WEZ interactions using the actual controls
  and result views. Keep the already accepted component tests and source changes.
- Large-font narrow/expanded/landscape and Hebrew/Arabic/Persian configurations,
  including intact MIL/MOA units, separated secondary metrics, readable controls,
  unmirrored physical reticle/wind/turret geometry and language switching.
- Distinguish actual reticle illumination OFF/RED/GREEN cycling from the separate
  night-vision toggle; one is not evidence of the other's callback.

Do not demand nonexistent UI features to manufacture a test. Record actual
supported behavior and known contract gaps. Shot Timer foreground recording
intentionally continues across Home and in-app navigation until explicit STOP
or failure; do not classify that continuity as a cleanup regression.

All translation work remains PROVISIONAL_AI unless a real qualified native human
reviewed it. Native-human approval, physical BLE/rangefinder, live acoustic and
optical calibration remain distinct unavailable/external requirements.

## 5. Routine gates and final delivery

Run routine validation/formatting and packaging here, not in Codex. Reuse existing
passing results when exact source/input applicability is established; rerun only
missing or invalidated focused checks. Run documentation validation for this new
handoff and any authorized documentation edits. Report actual command/native exit,
counts, timestamps and supporting artifacts. Do not publish the final math source
scan yet: complex consolidation and the final freeze remain Codex-owned.

Create a new external versioned directory/ZIP containing corrected completion and
gate ledgers, source/resource/APK/device pins, exact archived XML/logs/task events,
scoped source attribution, case records/screenshots, warnings, limitations and a
verified path/length/SHA-256 manifest. Use UTF-8 without BOM for new text artifacts.
Keep prior raw evidence unchanged. Separate fresh, retained, expected rejection,
skipped, blocked and historically NOT_PROVEN results.

Return package location/hash, completed cases, unresolved defects/limitations and
explicit release of writer/Gradle ownership. Codex will review the architectural
result and handle remaining complex consolidation. Do not label the whole app
fully validated when native/hardware/device coverage remains qualified.

## Ready-to-send instruction

> Follow `antigravity-routine-validation-handoff-20261023.md`. Own the routine
> localization, emulator, image-test and evidence-finalization work described there.
> Preserve the frozen module-boundary source and old packages. Reuse verified
> passing runs rather than repeating them, complete or qualify real device cases,
> and return a new evidence package with writer/Gradle ownership released. Report
> architectural production defects to Codex instead of silently refactoring them.
