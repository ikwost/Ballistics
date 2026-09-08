$ErrorActionPreference = "Stop"

$rootDir = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
if (-not (Test-Path (Join-Path $rootDir "settings.gradle.kts"))) {
    $rootDir = (Get-Location).Path
}

$outputFile = Join-Path $rootDir "BALLISTICSPEC_AUDIT_DOSSIER.md"

$manifest = @(
    # Part 1: System Overview & Architecture Context
    @{ Part = "Part I: Executive Overview & Architectural System Foundations"; Id = "part-1-1"; Title = "README.md - Project Overview & Tech Stack"; Path = "README.md" },
    @{ Part = "Part I: Executive Overview & Architectural System Foundations"; Id = "part-1-2"; Title = "llms.txt - System Registry & Architecture Invariants"; Path = "llms.txt" },

    # Part 2: Architecture Decision Records (ADRs)
    @{ Part = "Part II: Architecture Decision Records (ADRs)"; Id = "part-2-0"; Title = "docs/architecture/README.md - Master ADR Index & Governance"; Path = "docs/architecture/README.md" },
    @{ Part = "Part II: Architecture Decision Records (ADRs)"; Id = "part-2-1"; Title = "ADR-001: MVI Architecture & Unidirectional Data Flow"; Path = "docs/architecture/ADR-001-mvi-architecture.md" },
    @{ Part = "Part II: Architecture Decision Records (ADRs)"; Id = "part-2-2"; Title = "ADR-002: Multi-Module Architecture & Inward-Only Boundaries"; Path = "docs/architecture/ADR-002-multi-module.md" },
    @{ Part = "Part II: Architecture Decision Records (ADRs)"; Id = "part-2-3"; Title = "ADR-003: Offline-First Data Layer (Room DB v9 + Proto DataStore)"; Path = "docs/architecture/ADR-003-data-layer.md" },
    @{ Part = "Part II: Architecture Decision Records (ADRs)"; Id = "part-2-4"; Title = "ADR-004: Unit System Preferences SSOT (Atomic Triad)"; Path = "docs/architecture/ADR-004-unit-system-ssot.md" },
    @{ Part = "Part II: Architecture Decision Records (ADRs)"; Id = "part-2-5"; Title = "ADR-005: Target Canvas Normalized Coordinate Space"; Path = "docs/architecture/ADR-005-target-canvas-coordinates.md" },
    @{ Part = "Part II: Architecture Decision Records (ADRs)"; Id = "part-2-6"; Title = "ADR-006: 3DOF Numerical Ballistics Simulation Engine"; Path = "docs/architecture/ADR-006-ballistics-engine.md" },
    @{ Part = "Part II: Architecture Decision Records (ADRs)"; Id = "part-2-7"; Title = "ADR-007: Jetpack Navigation3 & NavKey Architecture"; Path = "docs/architecture/ADR-007-navigation3-architecture.md" },
    @{ Part = "Part II: Architecture Decision Records (ADRs)"; Id = "part-2-8"; Title = "ADR-008: Acoustic Shot Timer DSP Pipeline"; Path = "docs/architecture/ADR-008-shot-timer-dsp.md" },
    @{ Part = "Part II: Architecture Decision Records (ADRs)"; Id = "part-2-9"; Title = "ADR-009: Hit Factor Practical Shooting Scoring"; Path = "docs/architecture/ADR-009-hit-factor.md" },
    @{ Part = "Part II: Architecture Decision Records (ADRs)"; Id = "part-2-10"; Title = "ADR-010: Sniper Mode HUD, WEZ & Trajectory Truing"; Path = "docs/architecture/ADR-010-sniper-mode.md" },

    # Part 3: Subsystem Domain Specifications
    @{ Part = "Part III: Subsystem Domain & Technical Specifications"; Id = "part-3-1"; Title = "Target Analysis & Photo Calibration Specification"; Path = ".agents/skills/target-analysis/SKILL.md" },
    @{ Part = "Part III: Subsystem Domain & Technical Specifications"; Id = "part-3-2"; Title = "Ballistic Trajectory Table Specification"; Path = ".agents/skills/ballistic-table/SKILL.md" },
    @{ Part = "Part III: Subsystem Domain & Technical Specifications"; Id = "part-3-3"; Title = "Shot Timer & Acoustic DSP Specification"; Path = ".agents/skills/shot-timer/SKILL.md" },
    @{ Part = "Part III: Subsystem Domain & Technical Specifications"; Id = "part-3-4"; Title = "Hit Factor Practical Scoring Specification"; Path = ".agents/skills/hit-factor/SKILL.md" },
    @{ Part = "Part III: Subsystem Domain & Technical Specifications"; Id = "part-3-5"; Title = "Sniper Mode Tactical HUD & WEZ Monte Carlo Specification"; Path = ".agents/skills/sniper-mode/SKILL.md" },
    @{ Part = "Part III: Subsystem Domain & Technical Specifications"; Id = "part-3-6"; Title = "Favorites & Firearms Profiles Specification"; Path = ".agents/skills/favorites-profiles/SKILL.md" },
    @{ Part = "Part III: Subsystem Domain & Technical Specifications"; Id = "part-3-7"; Title = "Settings & Preferences Specification"; Path = ".agents/skills/settings-prefs/SKILL.md" },
    @{ Part = "Part III: Subsystem Domain & Technical Specifications"; Id = "part-3-8"; Title = "UI Navigation & Deep Link Specification"; Path = ".agents/skills/ui-navigation/SKILL.md" },
    @{ Part = "Part III: Subsystem Domain & Technical Specifications"; Id = "part-3-9"; Title = "Design System, Tokens & Canvas UI Specification"; Path = ".agents/skills/design-system/SKILL.md" },
    @{ Part = "Part III: Subsystem Domain & Technical Specifications"; Id = "part-3-10"; Title = "Data Layer & Persistence Architecture Specification"; Path = ".agents/skills/data-layer/SKILL.md" },
    @{ Part = "Part III: Subsystem Domain & Technical Specifications"; Id = "part-3-11"; Title = "MVI Architecture & Use Case Flow Specification"; Path = ".agents/skills/mvi-architecture/SKILL.md" },

    # Part 4: Operational Manual & Anti-Patterns
    @{ Part = "Part IV: Operational Manual, Testing & Trap Invariants"; Id = "part-4-1"; Title = "AGENTS.md - Machine-Readable Operational Manual & Trap Registry"; Path = "AGENTS.md" }
)

$gitHash = "unknown"
try {
    $gitHash = (git rev-parse --short HEAD 2>$null).Trim()
} catch {}

$timestamp = (Get-Date).ToString("yyyy-MM-dd HH:mm:ss zzz")
$totalDocs = $manifest.Count

$sb = [System.Text.StringBuilder]::new()

# Header
[void]$sb.AppendLine("# BallisticSpec - Comprehensive System & Architecture Audit Dossier`n")
[void]$sb.AppendLine("> **Single-File Consolidated Architecture & Specification Audit Document**")
[void]$sb.AppendLine("> ")
[void]$sb.AppendLine("> - **Application**: ``BallisticSpec`` (``com.eli.testai``)")
[void]$sb.AppendLine("> - **Generated At**: $timestamp")
[void]$sb.AppendLine("> - **Git Revision**: ``$gitHash``")
[void]$sb.AppendLine("> - **Total Included Documents**: $totalDocs authoritative files")
[void]$sb.AppendLine("> - **Target Platform**: Android (SDK 35), Jetpack Compose, Material 3, Navigation 3, Room v9, Proto DataStore, Koin DI`n")
[void]$sb.AppendLine("---`n")

# Table of Contents
[void]$sb.AppendLine("## Master Table of Contents`n")

$currentPart = ""
foreach ($item in $manifest) {
    if ($item.Part -ne $currentPart) {
        $currentPart = $item.Part
        [void]$sb.AppendLine("### $currentPart`n")
    }
    $tocLine = "- [{0}](#{1}) (``{2}``)" -f $item.Title, $item.Id, $item.Path
    [void]$sb.AppendLine($tocLine)
}
[void]$sb.AppendLine("`n---`n")

# Document Bodies
$currentPart = ""
$index = 1
foreach ($item in $manifest) {
    $fullPath = Join-Path $rootDir ($item.Path.Replace("/", [System.IO.Path]::DirectorySeparatorChar))
    if (-not (Test-Path $fullPath)) {
        Write-Error "Required documentation file not found: $fullPath"
        continue
    }

    $rawContent = [System.IO.File]::ReadAllText($fullPath, [System.Text.Encoding]::UTF8)
    $fileInfo = Get-Item $fullPath
    $fileSizeKB = [math]::Round($fileInfo.Length / 1KB, 2)
    $modDate = $fileInfo.LastWriteTime.ToString("yyyy-MM-dd HH:mm:ss")

    if ($item.Part -ne $currentPart) {
        $currentPart = $item.Part
        [void]$sb.AppendLine("# $currentPart`n")
    }

    [void]$sb.AppendLine("<a id=""$($item.Id)""></a>")
    $secHeader = "## Section {0}: {1}" -f $index, $item.Title
    [void]$sb.AppendLine($secHeader)
    [void]$sb.AppendLine()
    $metaLine1 = "> **Source Path**: ``{0}``  " -f $item.Path
    $metaLine2 = "> **File Size**: {0} KB | **Last Modified**: {1}" -f $fileSizeKB, $modDate
    [void]$sb.AppendLine($metaLine1)
    [void]$sb.AppendLine($metaLine2)
    [void]$sb.AppendLine()
    [void]$sb.AppendLine("---`n")
    [void]$sb.AppendLine($rawContent.Trim())
    [void]$sb.AppendLine("`n---`n")

    $index++
}

[System.IO.File]::WriteAllText($outputFile, $sb.ToString(), [System.Text.UTF8Encoding]::new($false))

Write-Host "SUCCESS: Generated unified audit dossier at: $outputFile"
Write-Host "Total Size: $([math]::Round((Get-Item $outputFile).Length / 1KB, 2)) KB"
