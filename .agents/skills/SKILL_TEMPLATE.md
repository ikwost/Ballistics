# Project skill template

Scaffold for `.agents/skills/<name>/SKILL.md` (not an installed skill):
- **Frontmatter:** YAML `name` and `description` stating exact positive/negative trigger conditions.
- **Body Requirements:**
  - Relative links to the curated OKF contract in `docs/` and [shared workflow](../../docs/agent-workflows.md) (keep substantive contract prose in `docs/`).
  - Module ownership (`:feature:*`, `:core:*`), entry-point files, and task-specific action/verification constraints.
  - Open `APP-*` identifiers linked to `docs/architecture/implementation-status.md`.
- **Portability:** Use active host tools and optional global skills; avoid mandatory home-directory paths, invented registration APIs, copied manuals, placeholder links, or claims that structural doc checks execute application tests.
