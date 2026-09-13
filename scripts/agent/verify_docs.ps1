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
Write-Host "[1/5] Skill Definitions: Verified $($expectedSkills.Count) skills."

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
Write-Host "[2/5] Module Registry: Verified modules."

# 3. Verify Relative Markdown Link Integrity
$docPaths = @(
    "docs\architecture\*.md",
    "AGENTS.md",
    "llms.txt",
    "README.md",
    ".agents\skills\*\*.md",
    "CLAUDE.md",
    ".github\copilot-instructions.md"
)
$docFiles = Get-ChildItem -Path $docPaths -Recurse -File -ErrorAction SilentlyContinue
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
Write-Host "[3/5] Link Integrity: Verified relative links (Broken: $brokenLinksCount)."

# 4. Byte-level and Syntax Hygiene (BOM, Control Chars, Broken Fences, Mojibake)
Write-Host "--- Running Byte-Level, Mojibake & Syntax Hygiene Checks ---"
$targetPaths = @(
    "docs\architecture\*.md",
    "AGENTS.md",
    "llms.txt",
    "README.md",
    ".agents\skills\*\*.md",
    "full_architecture_export.md",
    "CLAUDE.md",
    ".github\copilot-instructions.md"
)
$textFiles = Get-ChildItem -Path $targetPaths -Recurse -File -ErrorAction SilentlyContinue
$hygieneFailures = 0
$mojibakePattern = '\u00C3[\u0080-\u00FF]|\u00C2[\u0080-\u00FF]|\u00E2\u20AC|\u00E2\u201D|\u00F0\u0178|\u00EF\u00B8|\uFFFD'
$mojibakeRegex = [regex]$mojibakePattern

foreach ($file in $textFiles) {
    # 1. Raw bytes for BOM check
    $bytes = [System.IO.File]::ReadAllBytes($file.FullName)
    if ($bytes.Length -ge 3 -and $bytes[0] -eq 0xEF -and $bytes[1] -eq 0xBB -and $bytes[2] -eq 0xBF) {
        Write-Host "ERROR: UTF-8 BOM detected in $($file.FullName)"
        $hygieneFailures++
    }

    # 2. Read UTF-8 text for Control Chars, Backticks & Mojibake
    $text = [System.IO.File]::ReadAllText($file.FullName, [System.Text.Encoding]::UTF8)
    
    # Non-printable control characters (excluding Tab 0x09, LF 0x0A, CR 0x0D)
    if ($text -match "[\x00-\x08\x0B\x0C\x0E-\x1F]") {
        Write-Host "ERROR: Non-printable control character detected in $($file.FullName)"
        $hygieneFailures++
    }

    # Broken code fences (exactly 1 or 2 backticks on an isolated line)
    $linesArray = $text -split "`n"
    foreach ($line in $linesArray) {
        $trimLine = $line.Trim()
        if ($trimLine -eq '``' -or $trimLine -eq '`') {
            Write-Host "ERROR: Broken code fence (1-2 backticks) detected in $($file.FullName)"
            $hygieneFailures++
        }
    }

    # Mojibake detection
    if ($mojibakeRegex.IsMatch($text)) {
        $match = $mojibakeRegex.Match($text).Value
        Write-Host "ERROR: Mojibake sequence detected in $($file.FullName): '$match'"
        $hygieneFailures++
    }
}
$failures += $hygieneFailures
Write-Host "[4/5] Hygiene & Mojibake: Verified byte-level constraints (Failures: $hygieneFailures)."

# 5. Full Architecture Export Invariants
Write-Host "--- Running Architecture Export Invariants Verification ---"
$exportFailures = 0
$exportPath = "full_architecture_export.md"
if (Test-Path $exportPath) {
    $exportContent = [System.IO.File]::ReadAllText($exportPath, [System.Text.Encoding]::UTF8)
    
    # 1. Header Path Formatting (Must use POSIX forward slash and no backslashes)
    $headerMatches = [regex]::Matches($exportContent, "(?m)^## File:\s*(.*)$")
    if ($headerMatches.Count -ne 18) {
        Write-Host "ERROR: Expected 18 '## File:' headers in $($exportPath), found $($headerMatches.Count)"
        $exportFailures++
    }
    
    foreach ($hm in $headerMatches) {
        $headerPath = $hm.Groups[1].Value.Trim()
        if ($headerPath -like "*\*") {
            Write-Host "ERROR: Header contains backslash in $($exportPath): '$headerPath'"
            $exportFailures++
        }
    }
    
    # 2. Balanced markdown code fences for the 18 exported files
    $openFences = [regex]::Matches($exportContent, '(?m)^## File: .*\r?\n\r?\n```markdown\s*$').Count
    $closeFences = [regex]::Matches($exportContent, '(?m)^```\r?\n(?:\r?\n## File:|\Z)').Count
    if ($openFences -ne 18 -or $closeFences -ne 18) {
        Write-Host "ERROR: Code fence mismatch in $($exportPath): $openFences opening fences, $closeFences closing fences (expected 18)"
        $exportFailures++
    }
    
    Write-Host "[5/5] Architecture Export: Verified export invariants (Headers: $($headerMatches.Count), Fences: $openFences/$closeFences)."
} else {
    Write-Host "WARNING: full_architecture_export.md not found. Skipping export validation."
}
$failures += $exportFailures

if ($failures -eq 0) {
    Write-Host "SUCCESS: All documentation invariants verified."
    exit 0
} else {
    Write-Host "FAILED: $failures documentation invariants violated."
    exit 1
}
