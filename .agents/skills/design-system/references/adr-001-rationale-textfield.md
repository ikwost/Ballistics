# Numeric text synchronization rationale

The current String-based wrapper initializes from the formatted external value and
tracks the last canonical value emitted by typing. This lets it preserve an echoed
edit such as a trailing decimal while reconciling changed units, external values
and explicit reset keys before rendering.

Keep formatting compatible with parsing (Locale.US). Validation supplies error text
but a finite parsed value can still emit; domain validation is a separate concern.
A String API does not expose a complete selection model or prove perfect cursor safety.

The [current component contract](../SKILL.md) names the actual APIs. A TextFieldState
migration remains APP-05 in
[implementation status](../../../../docs/architecture/implementation-status.md), with
typing, cursor, incomplete-decimal, locale, unit-toggle and external-reset checks.
