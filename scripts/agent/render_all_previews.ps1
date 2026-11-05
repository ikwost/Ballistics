<#
.SYNOPSIS
  Renders all previews via Android CLI daemon and generates the Living HTML Styleguide
  with deep recursive Touch-Target (48dp minimum) accessibility validation.
#>
param(
    [string]$OutputDir = "build/previews",
    [string]$TargetModule = $null,
    [switch]$SkipRender = $false
)

$ErrorActionPreference = "Continue"
if (-not (Test-Path $OutputDir)) { New-Item -ItemType Directory -Path $OutputDir -Force | Out-Null }

$modules = if ($TargetModule) {
    $modTrimmed = $TargetModule.Trim()
    if (-not $modTrimmed.StartsWith(":") -and -not $modTrimmed.StartsWith(".?:")) {
        $modTrimmed = ":$modTrimmed"
    }
    @($modTrimmed)
} else {
    @(":core:designsystem", ":core:ui", ":feature:ballistics:impl", ":feature:favorites:impl",
      ":feature:hitfactor:impl", ":feature:settings:impl", ":feature:shottimer:impl",
      ":feature:sniper:impl", ":feature:target:impl", ":app")
}

$androidCmd = if (Get-Command android -ErrorAction SilentlyContinue) { "android" } else {
    $fallback = "C:\Program Files\Android\Android Studio\plugins\android\resources\android-cli\bin\android.exe"
    if (Test-Path -LiteralPath $fallback) { $fallback } else { $null }
}

if (-not $SkipRender) {
    if (-not $androidCmd) {
        throw "Android CLI executable not found on PATH or at standard Android Studio location. Ensure Android CLI is installed or pass -SkipRender."
    }
    Write-Host "=== Rendering Previews via Android CLI ===" -ForegroundColor Cyan
    foreach ($mod in $modules) {
        Write-Host "Discovering previews for $mod..." -ForegroundColor Yellow
        $target = if ($mod -match '^\.\?:') { $mod } else { ".?${mod}@debug" }
        $previews = & $androidCmd preview list $target
        if ($LASTEXITCODE -ne 0) { throw "Preview discovery failed for $target (exit $LASTEXITCODE)." }
        $fqns = @()
        foreach ($line in $previews) {
            if ($line -match '^[a-zA-Z0-9_\.]+\.[a-zA-Z0-9_]+$') {
                $fqns += $line.Trim()
            }
        }
        if ($fqns.Count -gt 0) {
            Write-Host "Rendering $($fqns.Count) previews in $mod in batch..." -ForegroundColor Yellow
            $batchArgs = @("preview", "render", $target, "--output=$OutputDir", "--component-tree", "--daemon")
            foreach ($fqn in $fqns) {
                $batchArgs += "--fqn=$fqn"
            }
            & $androidCmd $batchArgs
            if ($LASTEXITCODE -ne 0) { throw "Preview rendering failed for $target (exit $LASTEXITCODE)." }
        } else {
            Write-Host "No previews discovered in $mod." -ForegroundColor Gray
        }
    }
}

Write-Host "=== Executing Deep Component-Tree Accessibility Audit ===" -ForegroundColor Cyan

function Test-ComponentTreeA11y {
    param($node, [double]$minPx, [System.Collections.Generic.List[object]]$failures)
    
    if (-not $node) { return }
    $semantics = $node.semantics
    if ($semantics) {
        $actions = if ($semantics.actions) { [string]$semantics.actions } else { "" }
        $role = if ($semantics.role) { [string]$semantics.role } else { "" }
        $isClick = $false
        if ($actions -and ($actions -match "OnClick")) { $isClick = $true }
        if ($role -and ($role -match "Button|RadioButton|Switch|Checkbox")) { $isClick = $true }
        if ($isClick) {
            $bounds = $node.bounds
            if ($bounds -and $bounds.width -ne $null -and $bounds.height -ne $null) {
                $w = [double]$bounds.width
                $h = [double]$bounds.height
                if ($w -lt $minPx -or $h -lt $minPx) {
                    $src = $node.sourceLocation
                    $failures.Add([PSCustomObject]@{
                        Name = [string]$node.name
                        File = if ($src -and $src.fileName) { [string]$src.fileName } else { "" }
                        Line = if ($src -and $src.lineNumber) { [int]$src.lineNumber } else { 0 }
                        WidthPx = $w
                        HeightPx = $h
                        RequiredMinPx = $minPx
                    })
                }
            }
        }
    }
    
    $children = $node.children
    if ($children) {
        foreach ($child in $children) {
            Test-ComponentTreeA11y -node $child -minPx $minPx -failures $failures
        }
    }
}

$pngFiles = Get-ChildItem -Path $OutputDir -Filter "*.png" -Recurse

$cardsHtml = ""
$totalAudited = 0
$totalViolations = 0

foreach ($png in $pngFiles) {
    $relPath = $png.FullName.Substring((Resolve-Path $OutputDir).Path.Length + 1).Replace('\', '/')
    $jsonPath = $png.FullName.Replace('.png', '.json')
    $touchPass = $true
    $a11yFailures = [System.Collections.Generic.List[object]]::new()
    
    if (Test-Path $jsonPath) {
        try {
            $rawJson = Get-Content $jsonPath -Raw -Encoding UTF8
            $json = $rawJson | ConvertFrom-Json
            $densityDpi = if ($json.densityDpi) { [double]$json.densityDpi } else { 420.0 }
            $minPx = [Math]::Round(48.0 * ($densityDpi / 160.0))
            
            $components = $json.components
            if ($components) {
                foreach ($comp in $components) {
                    Test-ComponentTreeA11y -node $comp -minPx $minPx -failures $a11yFailures
                }
            }
            $totalAudited++
            if ($a11yFailures.Count -gt 0) {
                $touchPass = $false
                $totalViolations += $a11yFailures.Count
            }
        } catch {
            Write-Host "Warning: Failed to parse a11y JSON for $jsonPath : $($_.Exception.Message)" -ForegroundColor DarkGray
        }
    }
    
    $badge = if ($touchPass) {
        "<span class='badge pass'>A11y 48dp OK</span>"
    } else {
        "<span class='badge fail'>Touch &lt; 48dp ($($a11yFailures.Count) nodes)</span>"
    }
    
    $cardsHtml += @"
    <div class="preview-card">
      <img src="$relPath" alt="$($png.BaseName)" loading="lazy" />
      <div class="card-meta">
        <h4>$($png.BaseName)</h4>
        $badge
      </div>
    </div>
"@
}

$html = @"
<!DOCTYPE html>
<html>
<head>
  <meta charset="utf-8">
  <title>BallisticSpec Living Preview Styleguide</title>
  <style>
    body { font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif; background: #121212; color: #fff; margin: 0; padding: 24px; }
    h1 { color: #80cbc4; margin-bottom: 4px; }
    .subtitle { color: #aaa; margin-bottom: 24px; font-size: 14px; }
    .metrics-bar { display: flex; gap: 16px; margin-bottom: 24px; }
    .metric-pill { background: #1e1e1e; border: 1px solid #333; padding: 8px 16px; border-radius: 8px; font-size: 13px; }
    .grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(320px, 1fr)); gap: 20px; }
    .preview-card { background: #1e1e1e; border-radius: 12px; overflow: hidden; border: 1px solid #333; }
    .preview-card img { width: 100%; height: auto; display: block; background: #2a2a2a; }
    .card-meta { padding: 12px 16px; }
    .badge { font-size: 11px; padding: 4px 8px; border-radius: 4px; font-weight: bold; }
    .badge.pass { background: #1b5e20; color: #a5d6a7; }
    .badge.fail { background: #b71c1c; color: #ef9a9a; }
  </style>
</head>
<body>
  <h1>🎯 BallisticSpec Living Preview Styleguide</h1>
  <div class="subtitle">Generated via Android CLI Headless Engine with Automated A11y Verification</div>
  <div class="metrics-bar">
    <div class="metric-pill">Total Previews: <strong>$($pngFiles.Count)</strong></div>
    <div class="metric-pill">Audited Trees: <strong>$totalAudited</strong></div>
    <div class="metric-pill">A11y Violations: <strong>$totalViolations</strong></div>
  </div>
  <div class="grid">
    $cardsHtml
  </div>
</body>
</html>
"@

$utf8NoBom = [System.Text.UTF8Encoding]::new($false)
[System.IO.File]::WriteAllText((Join-Path (Resolve-Path $OutputDir).Path 'index.html'), $html, $utf8NoBom)
Write-Host "Living Styleguide generated at: $OutputDir\index.html" -ForegroundColor Green
Write-Host "Audit Summary: $totalAudited trees audited, $totalViolations a11y violation(s) found." -ForegroundColor $(if ($totalViolations -gt 0) { "Red" } else { "Cyan" })
if ($totalViolations -gt 0) {
    throw "Accessibility Gate FAILED: $totalViolations touch target(s) smaller than 48dp found in preview component trees."
}
