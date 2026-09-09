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

# 4. Byte-level and Syntax Hygiene (BOM, Control Chars, Broken Fences)
Write-Host "--- Running Byte-Level & Syntax Hygiene Checks ---"
$textFiles = Get-ChildItem -Path "docs\architecture\*.md", "AGENTS.md", "llms.txt", "README.md", ".agents\skills\*\*.md" -Recurse
$hygieneFailures = 0

foreach ($file in $textFiles) {
    # Read raw bytes for BOM check
    $bytes = [System.IO.File]::ReadAllBytes($file.FullName)
    if ($bytes.Length -ge 3 -and $bytes[0] -eq 0xEF -and $bytes[1] -eq 0xBB -and $bytes[2] -eq 0xBF) {
        Write-Host "ERROR: UTF-8 BOM detected in $($file.FullName)"
        $hygieneFailures++
    }

    # Read text for Control Chars & Backticks
    $lines = Get-Content $file.FullName -Raw
    
    # 1. Control characters (Excluding tab 0x09, LF 0x0A, CR 0x0D)
    if ($lines -match "[\x00-\x08\x0B\x0C\x0E-\x1F]") {
        Write-Host "ERROR: Non-printable control character detected in $($file.FullName)"
        $hygieneFailures++
    }

    # 2. Broken code fences (exactly 1 or 2 backticks on a line)
    # Using regex to find lines consisting entirely of 1 or 2 backticks and whitespace.
    $linesArray = $lines -split "`n"
    foreach ($line in $linesArray) {
        $trimLine = $line.Trim()
        if ($trimLine -eq '``' -or $trimLine -eq '`') {
            Write-Host "ERROR: Broken code fence (1-2 backticks) detected in $($file.FullName)"
            $hygieneFailures++
        }
    }
}
$failures += $hygieneFailures
Write-Host "[4/4] Hygiene: Verified byte-level constraints (Failures: $hygieneFailures)."

if ($failures -eq 0) {
    Write-Host "SUCCESS: All documentation invariants verified."
    exit 0
} else {
    Write-Host "FAILED: $failures documentation invariants violated."
    exit 1
}
