param(
    [string]$Root = [System.IO.Path]::GetFullPath((Join-Path $PSScriptRoot '../..')),
    [switch]$SourceOnly,
    [switch]$RequireAppleGraphs
)
$ErrorActionPreference = 'Stop'
$mac = [bool](Get-Variable -Name IsMacOS -ValueOnly -ErrorAction SilentlyContinue)
if ($RequireAppleGraphs -and ($SourceOnly -or -not $mac)) {
    Write-Host 'FAIL: -RequireAppleGraphs needs resolved graphs on a macOS host'
    exit 1
}
$features = @('target','ballistics','favorites','settings','shottimer','hitfactor','sniper')
$problems = [System.Collections.Generic.List[string]]::new()
$filesChecked = 0
foreach ($feature in $features) {
    $main = Join-Path $Root "feature/$feature/impl/src/main"
    if (-not (Test-Path -LiteralPath $main -PathType Container)) {
        $problems.Add("Missing production source directory: $main")
        continue
    }
    $files = @(Get-ChildItem -LiteralPath $main -Recurse -File | Where-Object { $_.Extension -in @('.kt','.java') })
    if ($files.Count -eq 0) { $problems.Add("No production Kotlin/Java sources: $main") }
    foreach ($file in $files) {
        $filesChecked++
        # Also rejects fully qualified references and reflection strings, not just imports.
        foreach ($match in @(Select-String -LiteralPath $file.FullName -Pattern '\bcom\.eli\.ballisticspec\.data(?:\.|\b)')) {
            $problems.Add("$($file.FullName):$($match.LineNumber): forbidden data implementation reference")
        }
    }
}
if ($problems.Count -gt 0) {
    $problems | ForEach-Object { Write-Host "FAIL: $_" }
    exit 1
}
Write-Host "PASS: seven feature production source boundaries ($filesChecked Kotlin/Java files)"
if ($SourceOnly) {
    Write-Host 'NOT_RUN: resolved variant graphs (-SourceOnly selected)'
    Write-Host 'NOT_RUN: Apple graphs (-SourceOnly selected)'
    exit 0
}
. (Join-Path $PSScriptRoot 'common.ps1')
$init = Join-Path $PSScriptRoot 'module_boundaries.init.gradle'
$argsForGradle = @('verifyFeatureModuleBoundaries','--init-script',$init,'--no-configuration-cache','--console=plain')
if ($RequireAppleGraphs) { $argsForGradle += '-PrequireAppleGraphs=true' }
$launch = Get-AgentGradleInvocation $Root $argsForGradle
Push-Location $Root
try {
    $ErrorActionPreference = 'Continue'
    & $launch.Executable @($launch.Arguments)
    $code = $LASTEXITCODE
} finally { Pop-Location; $ErrorActionPreference = 'Stop' }
if ($null -eq $code) { throw 'Gradle did not return an exit code' }
exit $code
