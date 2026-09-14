# Claude Code Guidelines for BallisticSpec

This repository is an offline-first Android application (Jetpack Compose, Material3, Navigation3, MVI).

## Single Source of Truth
Consult these authoritative files before planning or making changes:
- **Operational Directives, ADB Harness & Subagents**: [AGENTS.md](./AGENTS.md)
- **Module Architecture & API Boundaries**: [llms.txt](./llms.txt)

## Tooling & Fast Test Execution
Run commands using the universal cross-shell syntax:
- **Run Unit Tests**: `powershell.exe -ExecutionPolicy Bypass -File ./scripts/agent/run_test.ps1 -Class <ClassName> -q` (Never run unfiltered `./gradlew test`)
- **Inspect UI Hierarchy**: `powershell.exe -ExecutionPolicy Bypass -File ./scripts/agent/dump_ui.ps1 -Filter '<Keyword>'` (Dual-Engine: `android layout --flat` with ADB XML fallback)
- **Official Docs & Maven Lookup**: `android docs search '<Query>'` / `android studio version-lookup <libs...>`
- **Verify Documentation**: `powershell.exe -ExecutionPolicy Bypass -File ./scripts/agent/verify_docs.ps1`
- **On-Demand Mobile Agent (ARTEMIS)**: `powershell.exe -ExecutionPolicy Bypass -File ./scripts/agent/run_artemis.ps1 -Task '<Goal>'` (Strictly ON-DEMAND ONLY, never run automatically)
- **Git Commits**: NEVER commit automatically. Always present a summary/diff and ask for explicit user agreement before executing `git commit`.

## Specialized Subagent Personas
When assigned domain tasks, adopt the guidelines in `.agents/subagents/`:
- Documentation & ADRs: [.agents/subagents/doc-maintainer.md](./.agents/subagents/doc-maintainer.md)
- Unit Testing: [.agents/subagents/test-engineer.md](./.agents/subagents/test-engineer.md)
- Live UI / QA: [.agents/subagents/qa-inspector.md](./.agents/subagents/qa-inspector.md)
- Physics / Math: [.agents/subagents/ballistics-math-auditor.md](./.agents/subagents/ballistics-math-auditor.md)
- Localization & Strings: [.agents/subagents/localization-specialist.md](./.agents/subagents/localization-specialist.md)
- On-Demand Mobile Automation: [.agents/subagents/artemis-runner.md](./.agents/subagents/artemis-runner.md)
- Android UI/UX Design & M3: [.agents/subagents/android-ui-designer.md](./.agents/subagents/android-ui-designer.md)
