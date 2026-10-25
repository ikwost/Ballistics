$ErrorActionPreference='Stop'
$dir=Join-Path (Get-Location) 'docs/audits/math/reference'
$prefix='b10-horizon-support-boundary-access-v1'
function Write-New([string]$Path,[string]$Text) {
    $bytes=(New-Object System.Text.UTF8Encoding($false)).GetBytes($Text)
    $stream=[IO.File]::Open($Path,[IO.FileMode]::CreateNew,[IO.FileAccess]::Write)
    try {$stream.Write($bytes,0,$bytes.Length)} finally {$stream.Dispose()}
}
$started=[DateTime]::UtcNow
$result=@(& ./scripts/agent/run_test.ps1 -Class BallisticTrajectoryTableHorizonBoundaryTest -Module :core:domain -InitScript (Join-Path $dir ($prefix+'.init.gradle')) -NoConfigurationCache -q 6>&1 2>&1)
$code=$LASTEXITCODE
Write-New (Join-Path $dir ($prefix+'-stdout.txt')) (($result -join "`n")+"`n")
$summaries=@()
foreach($xml in @(Get-ChildItem core/domain/build/test-results -Recurse -Filter 'TEST-*BallisticTrajectoryTableHorizonBoundaryTest.xml' -ErrorAction SilentlyContinue | Where-Object {$_.LastWriteTimeUtc -ge $started})) {
    $target=Join-Path $dir ($prefix+'-'+$xml.Directory.Name+'.xml')
    $stream=[IO.File]::Open($target,[IO.FileMode]::CreateNew,[IO.FileAccess]::Write)
    try {$bytes=[IO.File]::ReadAllBytes($xml.FullName);$stream.Write($bytes,0,$bytes.Length)} finally {$stream.Dispose()}
    [xml]$report=[IO.File]::ReadAllText($xml.FullName)
    $summaries+=@{file=$target;tests=$report.testsuite.tests;failures=$report.testsuite.failures;errors=$report.testsuite.errors;skipped=$report.testsuite.skipped;timestamp=$report.testsuite.timestamp}
}
$outcome=@{class='BallisticTrajectoryTableHorizonBoundaryTest';module=':core:domain';native_exit=$code;fresh_xml=$summaries;started=$started.ToString('o');completed=[DateTime]::UtcNow.ToString('o');di_correctness='NOT_RUN invocation-only Koin bypass';stdout_scope='runner summaries and emitted excerpts, not complete Gradle stdout/stderr';coverage='FIRST_COVERAGE/compatibility; production unchanged'}
Write-New (Join-Path $dir ($prefix+'-exit.json')) (($outcome | ConvertTo-Json -Depth 8)+"`n")
$outcome | ConvertTo-Json -Depth 8
exit $code
