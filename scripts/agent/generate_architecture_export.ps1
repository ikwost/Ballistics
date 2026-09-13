$ErrorActionPreference = "Stop"

$rootDir = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
if (-not (Test-Path (Join-Path $rootDir "settings.gradle.kts"))) {
    $rootDir = (Get-Location).Path
}

$outputFile = Join-Path $rootDir "full_architecture_export.md"

# Global skills base directory
$globalSkillsDir = "C:\Users\ikwos\.gemini\config\skills"

$manifest = @(
    # High-level directives
    @{ Header = "README.md"; Path = (Join-Path $rootDir "README.md") },
    @{ Header = "llms.txt"; Path = (Join-Path $rootDir "llms.txt") },
    @{ Header = "AGENTS.md"; Path = (Join-Path $rootDir "AGENTS.md") },

    # Global skills (POSIX forward slashes)
    @{ Header = "scaffolding-standards/SKILL.md"; Path = (Join-Path $globalSkillsDir "scaffolding-standards\SKILL.md") },
    @{ Header = "android-architecture/SKILL.md"; Path = (Join-Path $globalSkillsDir "android-architecture\SKILL.md") },
    @{ Header = "android-data-layer/SKILL.md"; Path = (Join-Path $globalSkillsDir "android-data-layer\SKILL.md") },
    @{ Header = "android-viewmodel-state-manager/SKILL.md"; Path = (Join-Path $globalSkillsDir "android-viewmodel-state-manager\SKILL.md") },

    # Local feature skills (POSIX forward slashes)
    @{ Header = ".agents/skills/mvi-architecture/SKILL.md"; Path = (Join-Path $rootDir ".agents\skills\mvi-architecture\SKILL.md") },
    @{ Header = ".agents/skills/data-layer/SKILL.md"; Path = (Join-Path $rootDir ".agents\skills\data-layer\SKILL.md") },
    @{ Header = ".agents/skills/ui-navigation/SKILL.md"; Path = (Join-Path $rootDir ".agents\skills\ui-navigation\SKILL.md") },
    @{ Header = ".agents/skills/ballistic-table/SKILL.md"; Path = (Join-Path $rootDir ".agents\skills\ballistic-table\SKILL.md") },
    @{ Header = ".agents/skills/design-system/SKILL.md"; Path = (Join-Path $rootDir ".agents\skills\design-system\SKILL.md") },
    @{ Header = ".agents/skills/favorites-profiles/SKILL.md"; Path = (Join-Path $rootDir ".agents\skills\favorites-profiles\SKILL.md") },
    @{ Header = ".agents/skills/hit-factor/SKILL.md"; Path = (Join-Path $rootDir ".agents\skills\hit-factor\SKILL.md") },
    @{ Header = ".agents/skills/settings-prefs/SKILL.md"; Path = (Join-Path $rootDir ".agents\skills\settings-prefs\SKILL.md") },
    @{ Header = ".agents/skills/shot-timer/SKILL.md"; Path = (Join-Path $rootDir ".agents\skills\shot-timer\SKILL.md") },
    @{ Header = ".agents/skills/sniper-mode/SKILL.md"; Path = (Join-Path $rootDir ".agents\skills\sniper-mode\SKILL.md") },
    @{ Header = ".agents/skills/target-analysis/SKILL.md"; Path = (Join-Path $rootDir ".agents\skills\target-analysis\SKILL.md") }
)

$sb = [System.Text.StringBuilder]::new()
[void]$sb.Append("# BallisticSpec Architecture Export for External AI Audit`n")
[void]$sb.Append("This document contains the core architecture files, including global skills, local skills, and high-level directives.`n`n")

foreach ($item in $manifest) {
    if (-not (Test-Path $item.Path)) {
        throw "Required export source file not found: $($item.Path)"
    }

    $raw = [System.IO.File]::ReadAllText($item.Path, [System.Text.Encoding]::UTF8)
    $normalized = $raw.Replace("`r`n", "`n").Trim()

    [void]$sb.Append("## File: $($item.Header)`n`n")
    [void]$sb.Append('```markdown' + "`n")
    [void]$sb.Append($normalized + "`n")
    [void]$sb.Append('```' + "`n`n")
}

$finalContent = $sb.ToString().TrimEnd() + "`n"
[System.IO.File]::WriteAllText($outputFile, $finalContent, [System.Text.UTF8Encoding]::new($false))

Write-Host "SUCCESS: Generated canonical full_architecture_export.md"
Write-Host "Total Size: $([math]::Round((Get-Item $outputFile).Length / 1KB, 2)) KB"
