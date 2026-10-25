param([Parameter(Mandatory=$true)][string]$Attempt,
      [string]$Class='HitFactorRouteReentryTest',[string]$Module=':app')
$ErrorActionPreference='Stop'
$utf8=New-Object System.Text.UTF8Encoding($false)
function NewText([string]$name,[string]$value) {
    $stream=[IO.File]::Open((Join-Path $PSScriptRoot $name),[IO.FileMode]::CreateNew)
    try {$bytes=$utf8.GetBytes($value);$stream.Write($bytes,0,$bytes.Length)} finally {$stream.Dispose()}
}
$moduleDir=$Module.TrimStart(':').Replace(':','/')
$resultDir=Join-Path $moduleDir 'build/test-results/testDebugUnitTest'
$old=@(Get-ChildItem $resultDir -Filter "TEST-*.$Class.xml" -ErrorAction SilentlyContinue)
foreach($file in $old){[IO.File]::Copy($file.FullName,(Join-Path $PSScriptRoot "$Attempt-prior-$($file.Name)"),$false)}
$start=[DateTime]::UtcNow
NewText "$Attempt-start.json" (([ordered]@{utc=$start.ToString('o');class=$Class;module=$Module;command="& ./scripts/agent/run_test.ps1 -Class $Class -Module $Module -q";initScript=$null}) | ConvertTo-Json)
$global:LASTEXITCODE=0
$ErrorActionPreference='Continue'
$summary=(& ./scripts/agent/run_test.ps1 -Class $Class -Module $Module -q 2>&1 | Out-String)
$code=$LASTEXITCODE
$ErrorActionPreference='Stop'
NewText "$Attempt-runner-summary.log" $summary
$fresh=@(Get-ChildItem $resultDir -Filter "TEST-*.$Class.xml" -ErrorAction SilentlyContinue | Where-Object {$_.LastWriteTimeUtc -ge $start})
$records=@()
foreach($file in $fresh){
    [IO.File]::Copy($file.FullName,(Join-Path $PSScriptRoot "$Attempt-fresh-$($file.Name)"),$false)
    [xml]$x=[IO.File]::ReadAllText($file.FullName)
    $records+=@{file=$file.Name;mtimeUtc=$file.LastWriteTimeUtc.ToString('o');suiteTimestamp=$x.testsuite.timestamp;tests=$x.testsuite.tests;failures=$x.testsuite.failures;errors=$x.testsuite.errors;skipped=$x.testsuite.skipped}
}
NewText "$Attempt-end.json" (([ordered]@{utc=[DateTime]::UtcNow.ToString('o');nativeExit=$code;freshXml=$records;qualification='Runner summary/tail, not full Gradle stdout/stderr'}) | ConvertTo-Json -Depth 6)
Write-Output $summary
Write-Output "H04_NATIVE_EXIT=$code FRESH_XML_COUNT=$($fresh.Count)"
exit $code
