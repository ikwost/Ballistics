param([string]$Class, [string]$Label, [switch]$Plan)
$ErrorActionPreference = 'Stop'
$leaf = Join-Path $PSScriptRoot 'runs'
$capture = Join-Path $leaf ($Label + '.log')
if (Test-Path -LiteralPath $capture) { throw 'Capture already exists' }
$start = [DateTime]::UtcNow
$lines = & ./scripts/agent/run_test.ps1 -Module :app -Class $Class -q -Plan:$Plan 2>&1
$nativeExit = $LASTEXITCODE
[IO.File]::WriteAllText($capture, (($lines | Out-String -Width 4096)), [Text.UTF8Encoding]::new($false))
$record = [ordered]@{class=$Class; label=$Label; plan=[bool]$Plan; startUtc=$start.ToString('o'); endUtc=[DateTime]::UtcNow.ToString('o'); nativeExit=$nativeExit}
if (!$Plan) {
    $xml = Join-Path 'app/build/test-results/testDebugUnitTest' ('TEST-' + $Class + '.xml')
    if (Test-Path -LiteralPath $xml) {
        $doc = [xml][IO.File]::ReadAllText((Resolve-Path $xml))
        $record.tests = $doc.testsuite.tests
        $record.failures = $doc.testsuite.failures
        $record.errors = $doc.testsuite.errors
        $record.suiteTimestamp = $doc.testsuite.timestamp
        $record.xmlWriteUtc = (Get-Item -LiteralPath $xml).LastWriteTimeUtc.ToString('o')
        $record.fresh = ([DateTime]::Parse($doc.testsuite.timestamp).ToUniversalTime() -gt $start)
        if ($record.fresh) { Copy-Item -LiteralPath $xml -Destination (Join-Path $leaf ($Label + '.xml')) }
    }
}
[IO.File]::WriteAllText((Join-Path $leaf ($Label + '.json')), ($record | ConvertTo-Json -Depth 8), [Text.UTF8Encoding]::new($false))
$record | ConvertTo-Json -Depth 8
exit $nativeExit
