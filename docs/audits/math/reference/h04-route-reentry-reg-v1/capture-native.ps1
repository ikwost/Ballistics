param([Parameter(Mandatory=$true)][string]$Attempt)
$ErrorActionPreference='Stop'
$packet=Join-Path $PSScriptRoot '.'
$utf8=New-Object System.Text.UTF8Encoding($false)
function NewText([string]$name,[string]$value) {
    $stream=[IO.File]::Open((Join-Path $packet $name),[IO.FileMode]::CreateNew)
    try {$bytes=$utf8.GetBytes($value);$stream.Write($bytes,0,$bytes.Length)} finally {$stream.Dispose()}
}
$xml='app/build/test-results/testDebugUnitTest/TEST-com.eli.ballisticspec.ui.navigation.HitFactorRouteReentryTest.xml'
$start=[DateTime]::UtcNow
NewText "$Attempt-start.json" (([ordered]@{utc=$start.ToString('o');command='& ./scripts/agent/run_test.ps1 -Class HitFactorRouteReentryTest -Module :app -q';initScript=$null}) | ConvertTo-Json)
if(Test-Path $xml){Copy-Item -LiteralPath $xml -Destination (Join-Path $packet "$Attempt-prior.xml") -ErrorAction Stop}
$global:LASTEXITCODE=0
$ErrorActionPreference='Continue'
$summary=(& ./scripts/agent/run_test.ps1 -Class HitFactorRouteReentryTest -Module :app -q 2>&1 | Out-String)
$code=$LASTEXITCODE
$ErrorActionPreference='Stop'
NewText "$Attempt-runner-summary.log" $summary
$end=[DateTime]::UtcNow
$fresh=$false
if(Test-Path $xml){
    $info=Get-Item $xml
    $fresh=$info.LastWriteTimeUtc -ge $start
    if($fresh){Copy-Item -LiteralPath $xml -Destination (Join-Path $packet "$Attempt-fresh.xml") -ErrorAction Stop}
}
NewText "$Attempt-end.json" (([ordered]@{utc=$end.ToString('o');nativeExit=$code;freshXml=$fresh;qualification='Runner summary, not full Gradle stdout/stderr';xmlMtimeUtc=$(if(Test-Path $xml){(Get-Item $xml).LastWriteTimeUtc.ToString('o')}else{$null})}) | ConvertTo-Json)
Write-Output $summary
Write-Output "H04_NATIVE_EXIT=$code FRESH_XML=$fresh"
exit $code
