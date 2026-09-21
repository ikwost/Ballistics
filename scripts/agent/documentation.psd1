@{
    Roots = @('docs', '.agents', '.github', '.codex', '.claude')
    OkfBundleRoot = 'docs'
    Extensions = @('.md', '.txt', '.rst', '.adoc')
    ExcludedDirectories = @('.git', 'build', '.gradle', '.venv', 'node_modules', 'tools', 'bmad-method-audit')
    Skills = @('ballistic-table', 'data-layer', 'design-system', 'favorites-profiles',
        'hit-factor', 'mvi-architecture', 'settings-prefs', 'shot-timer',
        'sniper-mode', 'target-analysis', 'ui-navigation')
    Roles = @('doc-maintainer', 'test-engineer', 'qa-inspector', 'ballistics-math-auditor',
        'localization-specialist', 'artemis-runner', 'android-ui-designer')
    Templates = @('.agents/skills/SKILL_TEMPLATE.md')
}
