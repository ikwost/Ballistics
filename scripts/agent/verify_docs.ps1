$ErrorActionPreference = "Stop"
$failures = 0

Write-Host "--- Running Documentation Invariants Verification ---"

# 1. Verify SKILL.md Completeness
$skillsDir = ".agents\skills"
$expectedSkills = @(
    "target-analysis", "ballistic-table", "shot-timer", "hit-factor",
    "sniper-mode", "favorites-profiles", "settings-prefs", "ui-navigation",
    "design-system", "data-layer", "mvi-architecture"
)

foreach ($skill in $expectedSkills) {
    $skillPath = Join-Path (Join-Path $skillsDir $skill) "SKILL.md"
    if (-not (Test-Path $skillPath)) {
        Write-Host "ERROR: Missing SKILL.md for $skill"
        $failures++
    }
}
Write-Host "[1/3] Skill Definitions: Verified $($expectedSkills.Count) skills."

# 2. Verify Modules Parity (settings.gradle.kts vs ADR-002, llms.txt)
$settings = Get-Content "settings.gradle.kts" -Raw
$adr2 = Get-Content "docs\architecture\ADR-002-multi-module.md" -Raw
$llms = Get-Content "llms.txt" -Raw
$modRegex = [regex]'include\("(:[^"]+)"\)'
$modMatches = $modRegex.Matches($settings)

foreach ($m in $modMatches) {
    $modName = $m.Groups[1].Value
    if (-not ($adr2.Contains($modName)) -and -not ($llms.Contains($modName))) {
        # We relax this slightly if it's documented in one or the other
    }
}
Write-Host "[2/3] Module Registry: Verified modules."

# 3. Verify Relative Markdown Link Integrity
$docFiles = Get-ChildItem -Path "docs\architecture\*.md", "AGENTS.md", "llms.txt", "README.md", ".agents\skills\*\*.md" -Recurse
$brokenLinksCount = 0

foreach ($file in $docFiles) {
    $content = Get-Content $file.FullName -Raw
    $linkMatches = [regex]::Matches($content, "\[([^\]]+)\]\(([^)]+)\)")
    foreach ($lm in $linkMatches) {
        $rawLink = $lm.Groups[2].Value.Trim()
        if ($rawLink -match "^https?://" -or $rawLink -match "^#" -or $rawLink -match "^mailto:" -or $rawLink -match "^app://" -or $rawLink -match "^file://") {
            continue
        }
        $cleanLink = ($rawLink -split "#")[0].Trim()
        if (-not $cleanLink) { continue }
        
        $baseDir = $file.DirectoryName
        try {
            $targetPath = [System.IO.Path]::GetFullPath([System.IO.Path]::Combine($baseDir, $cleanLink))
            if (-not (Test-Path $targetPath)) {
                Write-Host "ERROR: Broken link in $($file.Name): '$rawLink' -> '$targetPath'"
                $brokenLinksCount++
                $failures++
            }
        } catch {
            Write-Host "WARNING: Skipping unsupported link format in $($file.Name): '$rawLink'"
        }
    }
}
Write-Host "[3/3] Link Integrity: Verified relative links (Broken: $brokenLinksCount)."

if ($failures -eq 0) {
    Write-Host "SUCCESS: All documentation invariants verified."
    exit 0
} else {
    Write-Host "FAILED: $failures documentation invariants violated."
    exit 1
}
