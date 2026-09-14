# GitHub Copilot & Codex Instructions for BallisticSpec

## Authoritative Documentation Pointers
For full architecture, ADB intents, and subagent specs, consult:
- **Operational Directives & Invariants**: [AGENTS.md](../AGENTS.md)
- **Module Registry & Boundaries**: [llms.txt](../llms.txt)

## Critical Non-Negotiable Invariants
- **Locale.US**: Always enforce `Locale.US` in numerical formatters (`String.format(Locale.US, "%.2f", it)`). Never use regional decimal separators.
- **MVI Architecture**: ViewModels expose immutable `StateFlow<UiState>` and consume user intents via `onAction(action)`.
- **Targeted Testing**: Run tests with `powershell.exe -ExecutionPolicy Bypass -File ./scripts/agent/run_test.ps1 -Class <ClassName> -q`. Never run unfiltered Gradle tests.
- **Official Tooling & Docs**: Use `android docs search '<Query>'` for official guidance, and `dump_ui.ps1` (leveraging `android layout --flat`) for UI hierarchy inspection.
- **Strict Read-Only Docs**: Never modify `.kt` application source code during documentation tasks.
- **On-Demand ARTEMIS Only**: Never invoke ARTEMIS mobile automation automatically. Only run `run_artemis.ps1` when explicitly requested by user prompt.
- **Explicit Commit Consent**: Never run `git commit` automatically. Always present the diff/summary and explicitly ask for user agreement before committing.

## Specialized Subagent Personas
When assigned domain tasks, adopt the guidelines in `.agents/subagents/`:
- **Documentation & ADRs**: [.agents/subagents/doc-maintainer.md](../.agents/subagents/doc-maintainer.md)
- **Unit Testing**: [.agents/subagents/test-engineer.md](../.agents/subagents/test-engineer.md)
- **Live UI / QA**: [.agents/subagents/qa-inspector.md](../.agents/subagents/qa-inspector.md)
- **Physics / Math**: [.agents/subagents/ballistics-math-auditor.md](../.agents/subagents/ballistics-math-auditor.md)
- **Localization & Strings**: [.agents/subagents/localization-specialist.md](../.agents/subagents/localization-specialist.md)
- **On-Demand Mobile Automation**: [.agents/subagents/artemis-runner.md](../.agents/subagents/artemis-runner.md)
- **Android UI/UX Design & M3**: [.agents/subagents/android-ui-designer.md](../.agents/subagents/android-ui-designer.md)
