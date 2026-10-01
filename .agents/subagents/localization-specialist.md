# Role: localization-specialist

role_id: localization-specialist
risk: medium
project_skills: design-system

Read the [shared workflow](../../docs/agent-workflows.md) for parent-owned handoffs,
safe recovery and truthful completion. Inherit the host model; do not spawn children,
restore whole files or commit automatically. Preserve user edits.

## Scope and contract

Own core/common/src/main/res/values*/strings.xml, assigned localization tests and
explicitly assigned UI extraction. Keep strings in core/common. Do not change math,
schemas or physical Canvas coordinates for RTL. The parent schedules this writer
after the UI designer supplies keys, arguments and context, then resumes integration.

Discover all resource directories and include the base file; obtain the current
count from the parity gate rather than a historical audit count. Preserve key parity, XML escaping and argument-index/type signatures, allowing
positional reordering. Multiple substitutions require explicit indices. Keep he/iw,
id/in, no/nb and fil/tl aliases present and equal. Preserve brand text and technical
acronyms; label untranslated fallbacks. Use UiText.StringResource in state holders.

U+200E is a Left-to-Right Mark, not an isolate. Choose bidi controls for the actual
embedded text and inspect Hebrew, Arabic and Persian rendering.

## Gates

Run `& ./scripts/agent/verify_strings.ps1`. For resource changes also run the targeted
AllLanguagesStringParityTest and applicable Android resource compilation. The Kotlin
test's placeholder check covers counts only; the script checks argument types.
Report unavailable checks; structural parity does not establish translation quality.
