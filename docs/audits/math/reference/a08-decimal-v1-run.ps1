param([string]$Stage,[string]$Class,[string]$Module,[string]$XmlClass)
$ErrorActionPreference='Continue'
$prefix='a08-decimal-v1-'+$Stage
$ref=Join-Path $PWD 'docs/audits/math/reference'
$utf8=New-Object System.Text.UTF8Encoding($false)
function Write-NewBytes([string]$path,[byte[]]$bytes) {
    $stream=[IO.File]::Open($path,[IO.FileMode]::CreateNew)
    try {$stream.Write($bytes,0,$bytes.Length)} finally {$stream.Dispose()}
}
$started=[DateTime]::UtcNow
$output=& ./scripts/agent/run_test.ps1 -Class $Class -Module $Module -InitScript "docs/audits/math/reference/$prefix.init.gradle" -NoConfigurationCache -q 2>&1
$code=$LASTEXITCODE
Write-NewBytes (Join-Path $ref "$prefix.log") $utf8.GetBytes(($output -join "`n"))
$moduleDir=$Module.TrimStart(':').Replace(':','/')
$xml=Join-Path $PWD "$moduleDir/build/test-results/testDebugUnitTest/TEST-$XmlClass.xml"
$fresh=(Test-Path -LiteralPath $xml) -and ((Get-Item -LiteralPath $xml).LastWriteTimeUtc -ge $started)
$counts=$null
if ($fresh) {
    Write-NewBytes (Join-Path $ref "$prefix.xml") ([IO.File]::ReadAllBytes($xml))
    [xml]$result=[IO.File]::ReadAllText($xml)
    $counts=@{tests=$result.testsuite.tests;failures=$result.testsuite.failures;errors=$result.testsuite.errors;skipped=$result.testsuite.skipped}
}
$metadata=@{exit=$code;class=$Class;module=$Module;started_utc=$started.ToString('o');fresh_xml=$fresh;counts=$counts;runner_log='emitted summaries/excerpts, not complete Gradle stdout/stderr';di_correctness='NOT_RUN under invocation-only compileSafety bypass'}
Write-NewBytes (Join-Path $ref "$prefix-exit.json") $utf8.GetBytes(($metadata|ConvertTo-Json -Depth 5))
$output
$metadata|ConvertTo-Json -Depth 5
exit $code
