$ErrorActionPreference = "Stop"
$failures = 0

Write-Host "--- Running Documentation Invariants Verification ---"

# 1. Verify Navigation Destinations Parity
$appNavPath = "app\src\main\java\com\eli\testai\ui\navigation\AppScreenNavigation.kt"
$agentsMdPath = "AGENTS.md"
$adr7Path = "docs\architecture\ADR-007-navigation3-type-safe-scenes-and-deep-links.md"

$appScreenNav = Get-Content $appNavPath -Raw
$agentsMd = Get-Content $agentsMdPath -Raw
$adr7 = Get-Content $adr7Path -Raw

$destRegex = [regex]'(?s)(?:data object|data class)\s+([A-Za-z0-9_]+)\b[\s\S]*?:\s*NavKey'
$destMatches = $destRegex.Matches($appScreenNav)

foreach ($m in $destMatches) {
    $destName = $m.Groups[1].Value
    if (-not ($agentsMd -match "AppDestinations\.$destName")) {
        Write-Host "ERROR: Destination $destName missing in $agentsMdPath"
        $failures++
    }
    if (-not ($adr7 -match "AppDestinations\.$destName")) {
        Write-Host "ERROR: Destination $destName missing in $adr7Path"
        $failures++
    }
}
Write-Host "[1/4] Navigation Destinations: Verified $($destMatches.Count) routes."

# 2. Verify Modules Parity (settings.gradle.kts vs ADR-002, llms.txt, and AGENTS.md)
$settings = Get-Content "settings.gradle.kts" -Raw
$adr2 = Get-Content "docs\architecture\ADR-002-modularization-and-dependency-rules.md" -Raw
$llms = Get-Content "llms.txt" -Raw
$modRegex = [regex]'include\("(:[^"]+)"\)'
$modMatches = $modRegex.Matches($settings)

foreach ($m in $modMatches) {
    $modName = $m.Groups[1].Value
    if (-not ($adr2.Contains($modName))) {
        Write-Host "ERROR: Module $modName missing in ADR-002"
        $failures++
    }
    if (-not ($llms.Contains($modName))) {
        Write-Host "ERROR: Module $modName missing in llms.txt"
        $failures++
    }
    if (-not ($agentsMd.Contains($modName))) {
        Write-Host "ERROR: Module $modName missing in AGENTS.md"
        $failures++
    }
}
Write-Host "[2/4] Module Registry: Verified $($modMatches.Count) modules across all manifests."

# 3. Verify ADR Indexing in docs/architecture/README.md and root README.md
$adrReadme = Get-Content "docs\architecture\README.md" -Raw
$rootReadme = Get-Content "README.md" -Raw
$adrFiles = Get-ChildItem "docs\architecture\ADR-*.md"

foreach ($f in $adrFiles) {
    if (-not ($adrReadme.Contains($f.Name))) {
        Write-Host "ERROR: ADR $($f.Name) is not indexed in docs\architecture\README.md"
        $failures++
    }
    if (-not ($rootReadme.Contains($f.Name))) {
        Write-Host "ERROR: ADR $($f.Name) is not indexed in root README.md"
        $failures++
    }
}
Write-Host "[3/4] ADR Indexing: Verified $($adrFiles.Count) ADRs indexed in both architecture and root README."

# 4. Verify Relative Markdown Link Integrity
$docFiles = Get-ChildItem -Path "docs\architecture\*.md", "AGENTS.md", "llms.txt", "README.md"
$brokenLinksCount = 0

foreach ($file in $docFiles) {
    $content = Get-Content $file.FullName -Raw
    $linkMatches = [regex]::Matches($content, "\[([^\]]+)\]\(([^)]+)\)")
    foreach ($lm in $linkMatches) {
        $rawLink = $lm.Groups[2].Value.Trim()
        if ($rawLink -match "^https?://" -or $rawLink -match "^#" -or $rawLink -match "^mailto:" -or $rawLink -match "^app://") {
            continue
        }
        $cleanLink = ($rawLink -split "#")[0].Trim()
        if (-not $cleanLink) { continue }
        
        $baseDir = $file.DirectoryName
        $targetPath = [System.IO.Path]::GetFullPath([System.IO.Path]::Combine($baseDir, $cleanLink))
        if (-not (Test-Path $targetPath)) {
            Write-Host "ERROR: Broken link in $($file.Name): '$rawLink' -> '$targetPath'"
            $brokenLinksCount++
            $failures++
        }
    }
}
Write-Host "[4/4] Link Integrity: Verified all relative links across $($docFiles.Count) documentation files (Broken: $brokenLinksCount)."

if ($failures -eq 0) {
    Write-Host "SUCCESS: All documentation invariants verified ($($destMatches.Count) destinations, $($modMatches.Count) modules, $($adrFiles.Count) ADRs, 0 broken links)."
    exit 0
} else {
    Write-Host "FAILED: $failures documentation invariants violated."
    exit 1
}
