param([Parameter(Mandatory=$true)][string]$Stage,[Parameter(Mandatory=$true)][string]$Class,[Parameter(Mandatory=$true)][string]$Module,[Parameter(Mandatory=$true)][string]$XmlClass)
$ErrorActionPreference='Stop'
$root='docs/audits/math/reference'
$utf8=New-Object Text.UTF8Encoding($false)
function Save-NewText([string]$Path,[string]$Value) {
    $stream=[IO.File]::Open([IO.Path]::GetFullPath($Path),[IO.FileMode]::CreateNew)
    try {$bytes=$utf8.GetBytes($Value);$stream.Write($bytes,0,$bytes.Length)} finally {$stream.Dispose()}
}
$prefix="b18-b19-$Stage"
$harness=[IO.File]::ReadAllText([IO.Path]::GetFullPath("$root/b18-b19-red.init.gradle")).Replace('b18-b19-red',$prefix)
Save-NewText "$root/$prefix.init.gradle" $harness
$start=[DateTime]::UtcNow
$output=(& ./scripts/agent/run_test.ps1 -Class $Class -Module $Module -InitScript "$root/$prefix.init.gradle" -NoConfigurationCache -q *>&1 | Out-String)
$code=$LASTEXITCODE
Save-NewText "$root/$prefix-runner.log" $output
$modulePath=$Module.TrimStart(':').Replace(':','/')
$xml="$modulePath/build/test-results/testDebugUnitTest/TEST-$XmlClass.xml"
if ((Get-Item $xml).LastWriteTimeUtc -lt $start) {throw 'XML is stale'}
$bytes=[IO.File]::ReadAllBytes([IO.Path]::GetFullPath($xml))
$stream=[IO.File]::Open([IO.Path]::GetFullPath("$root/$prefix.xml"),[IO.FileMode]::CreateNew)
try {$stream.Write($bytes,0,$bytes.Length)} finally {$stream.Dispose()}
[xml]$result=[Text.Encoding]::UTF8.GetString($bytes)
Save-NewText "$root/$prefix-exit.json" (@{native_exit_code=$code;started_utc=$start.ToString('o');class=$Class;module=$Module;tests=$result.testsuite.tests;failures=$result.testsuite.failures;errors=$result.testsuite.errors;source_sha256=(Get-FileHash core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/CalculateSniperSolutionUseCase.kt).Hash}|ConvertTo-Json)
$output
exit $code
