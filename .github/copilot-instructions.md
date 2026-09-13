# GitHub Copilot & Codex Instructions for BallisticSpec

## Authoritative Documentation Pointers
For full architecture, ADB intents, and subagent specs, consult:
- **Operational Directives & Invariants**: [AGENTS.md](../AGENTS.md)
- **Module Registry & Boundaries**: [llms.txt](../llms.txt)

## Critical Non-Negotiable Invariants
- **Locale.US**: Always enforce `Locale.US` in numerical formatters (`String.format(Locale.US, "%.2f", it)`). Never use regional decimal separators.
- **MVI Architecture**: ViewModels expose immutable `StateFlow<UiState>` and consume user intents via `onAction(action)`.
- **Targeted Testing**: Run tests with `powershell.exe -ExecutionPolicy Bypass -File ./scripts/agent/run_test.ps1 -Class <ClassName> -q`. Never run unfiltered Gradle tests.
- **Strict Read-Only Docs**: Never modify `.kt` application source code during documentation tasks.
