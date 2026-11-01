# Hermetic preview-helper regressions: no Android build, renderer or device.
$ErrorActionPreference = 'Stop'
$renderScript = Join-Path $PSScriptRoot 'render_all_previews.ps1'
$coverageScript = Join-Path $PSScriptRoot 'verify_preview_coverage.ps1'
$scratch = Join-Path ([System.IO.Path]::GetTempPath()) ('ballisticspec_preview_tests_' + [guid]::NewGuid().ToString('N'))
$checks = 0
$priorNativeExit = $global:LASTEXITCODE
if (Get-Variable BallisticSpecPreviewFixture -Scope Global -ErrorAction SilentlyContinue) { throw 'Preview fixture already active' }
$global:BallisticSpecPreviewFixture = @{
    Calls = [System.Collections.Generic.List[object]]::new()
    FailCommand = ''
}
function Assert-PreviewCheck([bool]$Condition, [string]$Name) {
    $script:checks++
    if (-not $Condition) { throw "FAIL: $Name" }
}
function android {
    # Native argument binding flattens the render helper's batch array.
    $invocationArgs = @($args | ForEach-Object { $_ })
    $global:BallisticSpecPreviewFixture.Calls.Add($invocationArgs)
    $global:LASTEXITCODE = 0
    if ($invocationArgs[1] -eq $global:BallisticSpecPreviewFixture.FailCommand) { $global:LASTEXITCODE = 7; return }
    if ($invocationArgs[1] -eq 'list') { 'fixture.CoveredPreview' }
}
$null = New-Item -ItemType Directory -Path $scratch
Push-Location $scratch
try {
    foreach ($dir in @('core/designsystem/src/main', 'core/ui/src/main', 'feature/sample/impl/src/main', 'app/src/main')) {
        $null = New-Item -ItemType Directory -Path $dir -Force
    }
    [System.IO.File]::WriteAllText((Join-Path $scratch 'core/ui/src/main/Fixture.kt'), '@Composable fun Covered() {}', [System.Text.UTF8Encoding]::new($false))
    foreach ($module in @(':feature:shottimer:impl', '.?:feature:shottimer:impl@debug')) {
        $global:BallisticSpecPreviewFixture.Calls.Clear()
        & $renderScript -TargetModule $module -OutputDir 'images' 6>$null
        Assert-PreviewCheck ($global:BallisticSpecPreviewFixture.Calls.Count -eq 2) 'Render discovers then renders'
        Assert-PreviewCheck ($global:BallisticSpecPreviewFixture.Calls[0][2] -ceq '.?:feature:shottimer:impl@debug') 'Discovery normalizes target exactly once'
        Assert-PreviewCheck ($global:BallisticSpecPreviewFixture.Calls[1][2] -ceq '.?:feature:shottimer:impl@debug') 'Render uses normalized target'
        Assert-PreviewCheck ($global:BallisticSpecPreviewFixture.Calls[1] -contains '--fqn=fixture.CoveredPreview') 'Render uses discovered FQN'
        Assert-PreviewCheck ($global:BallisticSpecPreviewFixture.Calls[1] -contains '--component-tree') 'Render requests component evidence'
    }
    $global:BallisticSpecPreviewFixture.Calls.Clear()
    $unicodeName = 'caf' + [char]0xE9 + '.png'
    [System.IO.File]::WriteAllBytes((Join-Path $scratch "images/$unicodeName"), [byte[]]@())
    & $renderScript -SkipRender -OutputDir 'images' 6>$null
    $htmlPath = Join-Path $scratch 'images/index.html'
    $htmlBytes = [System.IO.File]::ReadAllBytes($htmlPath)
    $htmlText = [System.Text.UTF8Encoding]::new($false, $true).GetString($htmlBytes)
    Assert-PreviewCheck (-not ($htmlBytes[0] -eq 239 -and $htmlBytes[1] -eq 187 -and $htmlBytes[2] -eq 191)) 'HTML has no UTF-8 BOM'
    Assert-PreviewCheck ($htmlText.Contains($unicodeName)) 'HTML preserves Unicode filenames'
    Assert-PreviewCheck ($global:BallisticSpecPreviewFixture.Calls.Count -eq 0) 'SkipRender never invokes CLI'

    & $coverageScript 6>$null
    Assert-PreviewCheck ($global:BallisticSpecPreviewFixture.Calls.Count -eq 10) 'Coverage lists all ten module targets'
    foreach ($call in $global:BallisticSpecPreviewFixture.Calls) {
        Assert-PreviewCheck ($call[2] -cmatch '^\.\?:.+@debug$') 'Coverage passes complete debug build reference'
    }
    foreach ($failureKind in @('list', 'render')) {
        $global:BallisticSpecPreviewFixture.FailCommand = $failureKind
        $failed = $false
        try { & $renderScript -TargetModule ':core:ui' -OutputDir "failed-$failureKind" 6>$null }
        catch { $failed = $_.Exception.Message -match 'exit 7' }
        Assert-PreviewCheck $failed "Render reports $failureKind failure"
        Assert-PreviewCheck (-not (Test-Path "failed-$failureKind/index.html")) 'Failed run creates no success styleguide'
    }
    $global:BallisticSpecPreviewFixture.FailCommand = 'list'
    $failed = $false
    try { & $coverageScript 6>$null }
    catch { $failed = $_.Exception.Message -match 'exit 7' }
    Assert-PreviewCheck $failed 'Coverage reports discovery failure'
    Write-Host "PASS: $checks preview helper assertions; mocked CLI, no build/device."
} finally {
    Pop-Location
    $global:LASTEXITCODE = $priorNativeExit
    Remove-Variable BallisticSpecPreviewFixture -Scope Global
    $resolvedScratch = [System.IO.Path]::GetFullPath($scratch)
    $tempRoot = [System.IO.Path]::GetFullPath([System.IO.Path]::GetTempPath()).TrimEnd('\') + '\'
    if (-not $resolvedScratch.StartsWith($tempRoot, [System.StringComparison]::OrdinalIgnoreCase) -or
        [System.IO.Path]::GetFileName($resolvedScratch) -notmatch '^ballisticspec_preview_tests_[a-f0-9]{32}$') {
        throw 'Unsafe preview fixture cleanup path'
    }
    Remove-Item -LiteralPath $resolvedScratch -Recurse -Force
}
