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
Write-Host "[1/8] Skill Definitions: Verified $($expectedSkills.Count) skills."

# 2. Verify Modules Parity (settings.gradle.kts vs llms.txt)
$settings = Get-Content "settings.gradle.kts" -Raw
$llms = Get-Content "llms.txt" -Raw
$modRegex = [regex]'include\("(:[^"]+)"\)'
$modMatches = $modRegex.Matches($settings)
$unmatchedMods = 0

foreach ($m in $modMatches) {
    $modName = $m.Groups[1].Value
    if (-not ($llms.Contains($modName))) {
        Write-Host "ERROR: Module '$modName' from settings.gradle.kts missing in llms.txt!"
        $unmatchedMods++
        $failures++
    }
}
Write-Host "[2/8] Module Registry: Verified $($modMatches.Count) modules against llms.txt (Unmatched: $unmatchedMods)."

# 3. Verify Relative Markdown Link Integrity
$docPaths = @(
    "docs\architecture\*.md",
    "AGENTS.md",
    "llms.txt",
    "README.md",
    ".agents\skills\*\*.md",
    ".agents\subagents\*.md",
    "CLAUDE.md",
    ".github\copilot-instructions.md"
)
$docFiles = Get-ChildItem -Path $docPaths -Recurse -File -ErrorAction SilentlyContinue | Where-Object { $_.FullName -notmatch '[\\/]tools[\\/]' -and $_.FullName -notmatch '[\\/]\.venv[\\/]' }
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
Write-Host "[3/8] Link Integrity: Verified relative links (Broken: $brokenLinksCount)."

# 4. Byte-level and Syntax Hygiene (BOM, Control Chars, Broken Fences, Mojibake)
Write-Host "--- Running Byte-Level, Mojibake & Syntax Hygiene Checks ---"
$targetPaths = @(
    "docs\architecture\*.md",
    "AGENTS.md",
    "llms.txt",
    "README.md",
    ".agents\skills\*\*.md",
    ".agents\subagents\*.md",
    "CLAUDE.md",
    ".github\copilot-instructions.md"
)
$textFiles = Get-ChildItem -Path $targetPaths -Recurse -File -ErrorAction SilentlyContinue | Where-Object { $_.FullName -notmatch '[\\/]tools[\\/]' -and $_.FullName -notmatch '[\\/]\.venv[\\/]' }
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
Write-Host "[4/8] Hygiene & Mojibake: Verified byte-level constraints (Failures: $hygieneFailures)."

# 5. Verify ADR Test Reference Executability
Write-Host "--- Running Semantic Architectural & Code-Parity Checks ---"
$adrFiles = Get-ChildItem "docs\architecture\ADR-*.md"
$adrTestCount = 0
foreach ($adr in $adrFiles) {
    $content = Get-Content $adr.FullName -Raw
    $matches = [regex]::Matches($content, '-Class\s+"([^"]+)"')
    foreach ($m in $matches) {
        $testName = $m.Groups[1].Value
        $found = Get-ChildItem -Path @("app\src\test", "core", "feature") -Recurse -Filter "$testName.kt" -ErrorAction SilentlyContinue | Where-Object { $_.FullName -notmatch '[\\/]build[\\/]' }
        if (-not $found) {
            Write-Host "ERROR: Test class '$testName' referenced in $($adr.Name) not found in codebase!"
            $failures++
        } else {
            $adrTestCount++
        }
    }
}
Write-Host "[5/8] ADR Test Parity: Verified $adrTestCount test references."

# 6. Verify Deep Link & Intent Parity
$agentsContent = Get-Content "AGENTS.md" -Raw
$appNavContent = Get-Content "app\src\main\java\com\eli\ballisticspec\ui\navigation\AppScreenNavigation.kt" -Raw
$uriMatches = [regex]::Matches($agentsContent, 'data_uri:\s*"([^"]+)"')
$deepLinkCount = 0
foreach ($m in $uriMatches) {
    $uri = $m.Groups[1].Value
    $keyword = ($uri -replace 'app://', '').Trim()
    if ($appNavContent -notmatch "contains\(`"$keyword`"\)") {
        Write-Host "ERROR: Deep link '$uri' from AGENTS.md not handled in AppDestinations!"
        $failures++
    } else {
        $deepLinkCount++
    }
}
Write-Host "[6/8] Deep Link Parity: Verified $deepLinkCount deep links."

# 7. Verify Skill String Resource Parity
$stringsXml = Get-Content "core\common\src\main\res\values\strings.xml" -Raw
$skillFiles = Get-ChildItem ".agents\skills\*\SKILL.md"
$resCount = 0
foreach ($sf in $skillFiles) {
    $content = Get-Content $sf.FullName -Raw
    $matches = [regex]::Matches($content, '["`](err_[a-z0-9_]+)["`]')
    foreach ($m in $matches) {
        $key = $m.Groups[1].Value
        if ($stringsXml -notmatch "<string\s+name=`"$key`"") {
            Write-Host "ERROR: String resource '$key' in $($sf.Directory.Name)/SKILL.md not found in strings.xml!"
            $failures++
        } else {
            $resCount++
        }
    }
}
Write-Host "[7/8] Skill String Res Parity: Verified $resCount string resources."

# 8. Verify Subagent Specification Symmetry
$subagents = (Get-ChildItem ".agents\subagents\*.md").BaseName
$claudeContent = Get-Content "CLAUDE.md" -Raw
$copilotContent = Get-Content ".github\copilot-instructions.md" -Raw
$saCount = 0
foreach ($sa in $subagents) {
    if ($claudeContent -notmatch "$sa\.md" -or $copilotContent -notmatch "$sa\.md") {
        Write-Host "ERROR: Subagent '$sa' not registered in CLAUDE.md or copilot-instructions.md!"
        $failures++
    } else {
        $saCount++
    }
}
Write-Host "[8/8] Subagent Symmetry: Verified $saCount subagent specifications."

if ($failures -eq 0) {
    Write-Host "SUCCESS: All 8 documentation invariant & semantic audit phases verified."
    exit 0
} else {
    Write-Host "FAILED: $failures documentation invariants violated."
    exit 1
}
