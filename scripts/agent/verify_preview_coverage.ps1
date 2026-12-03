<#
.SYNOPSIS
  Automated Quality Gate verifying Compose preview coverage.
#>
param(
    [string]$OutputDir = "build/previews"
)

Write-Host "=== BallisticSpec Preview Coverage Quality Gate ===" -ForegroundColor Cyan

# 1. Discover all production UI composables
$uiFiles = Get-ChildItem -Path "core\designsystem\src\main", "core\ui\src\main", "feature\*\impl\src\main", "app\src\main" -Filter "*.kt" -Recurse |
    Where-Object { $_.FullName -notmatch "test|androidTest|build" }

$productionComposables = @()
foreach ($file in $uiFiles) {
    $content = Get-Content $file.FullName -Raw
    $matches = [regex]::Matches($content, '(?s)@Composable\s+(?:(?:inline|internal|public)\s+)*fun\s+(?:<[^>]+>\s+)?(?:\w+\.)?([A-Z]\w+)\s*\([^)]*\)(?:\s*:\s*(?:Unit|\{))?')
    foreach ($m in $matches) {
        $funcName = $m.Groups[1].Value
        if ($funcName -notmatch 'Preview') {
            $productionComposables += [PSCustomObject]@{
                Name = $funcName
                File = $file.FullName
            }
        }
    }
}

Write-Host "Discovered $($productionComposables.Count) visual UI composables." -ForegroundColor Green

# 2. Query android preview list for all targets
$modules = @(":core:designsystem", ":core:ui", ":feature:ballistics:impl", ":feature:favorites:impl",
             ":feature:hitfactor:impl", ":feature:settings:impl", ":feature:shottimer:impl",
             ":feature:sniper:impl", ":feature:target:impl", ":app:androidApp")

$androidCmd = if (Get-Command android -ErrorAction SilentlyContinue) { "android" } else {
    "C:\Program Files\Android\Android Studio\plugins\android\resources\android-cli\bin\android.exe"
}

$registeredPreviews = @()
foreach ($mod in $modules) {
    Write-Host "Listing previews for $mod..." -ForegroundColor Gray
    $oldEap = $ErrorActionPreference
    $ErrorActionPreference = "SilentlyContinue"
    $target = if ($mod -match '^\.\?:') { $mod } else { ".?${mod}@debug" }
    $listOutput = & $androidCmd preview list $target
    $listExitCode = $LASTEXITCODE
    $ErrorActionPreference = $oldEap
    if ($listExitCode -ne 0) { throw "Preview discovery failed for $target (exit $listExitCode)." }
    foreach ($line in $listOutput) {
        if ($line -match '^[a-zA-Z0-9_\.]+\.([a-zA-Z0-9_]+)$') {
            $registeredPreviews += $matches[1]
        }
    }
}

Write-Host "Found $($registeredPreviews.Count) registered preview entry points across all modules." -ForegroundColor Green

# 3. Calculate Zero-Gap Diff
$missing = @()
foreach ($comp in $productionComposables) {
    $found = $registeredPreviews | Where-Object { $_ -match "^$($comp.Name)" }
    if (-not $found) {
        $missing += $comp
    }
}

if ($missing.Count -gt 0) {
    Write-Host "Missing direct preview match for $($missing.Count) composables:" -ForegroundColor Yellow
    $missing | Select-Object -First 20 | Format-Table -AutoSize
    Write-Host "Total missing: $($missing.Count) / $($productionComposables.Count)" -ForegroundColor Yellow
} else {
    Write-Host "SUCCESS: 100% of visual composables have registered previews!" -ForegroundColor Green
}
