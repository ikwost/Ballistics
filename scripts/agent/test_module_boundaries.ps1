$ErrorActionPreference = 'Stop'
$fixture = Join-Path ([System.IO.Path]::GetTempPath()) ('boundary-fixture-' + [guid]::NewGuid().ToString('N'))
$utf8 = [System.Text.UTF8Encoding]::new($false)
$gate = Join-Path $PSScriptRoot 'verify_module_boundaries.ps1'
foreach ($feature in @('target','ballistics','favorites','settings','shottimer','hitfactor','sniper')) {
    $main = Join-Path $fixture "feature/$feature/impl/src/main/java"
    New-Item -ItemType Directory -Path $main -Force | Out-Null
    [System.IO.File]::WriteAllText((Join-Path $main 'Allowed.kt'), 'package fixture', $utf8)
}
function Assert-Gate([bool]$ShouldPass, [string]$Label) {
    $capture = & $gate -Root $fixture -SourceOnly 6>&1
    $code = $LASTEXITCODE
    if (($code -eq 0) -ne $ShouldPass) { throw "Unexpected gate result: $Label (exit $code): $capture" }
    Write-Host "PASS: $Label (native exit $code)"
}
Assert-Gate $true 'clean production sources'
$probe = Join-Path $fixture 'feature/target/impl/src/main/java/Probe.kt'
[System.IO.File]::WriteAllText($probe, 'import com.eli.ballisticspec.data.util.TargetImageFileHelper', $utf8)
Assert-Gate $false 'forbidden import is rejected'
[System.IO.File]::WriteAllText($probe, 'val helper = com.eli.ballisticspec.data.util.TargetImageFileHelper()', $utf8)
Assert-Gate $false 'fully qualified implementation reference is rejected'
[System.IO.File]::WriteAllText($probe, 'package fixture', $utf8)
$test = Join-Path $fixture 'feature/target/impl/src/test/java'
New-Item -ItemType Directory -Path $test -Force | Out-Null
[System.IO.File]::WriteAllText((Join-Path $test 'RealFixture.kt'), 'import com.eli.ballisticspec.data.repository.DefaultActiveSessionRepository', $utf8)
Assert-Gate $true 'real-data test imports stay outside the production gate'
Write-Host "PASS: four source boundary fixtures; evidence retained at $fixture"
