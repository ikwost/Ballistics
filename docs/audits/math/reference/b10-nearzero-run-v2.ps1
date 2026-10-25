param([Parameter(Mandatory=$true)][string]$Class,[string]$Module=':core:domain',[Parameter(Mandatory=$true)][string]$Label,[string]$CapturePhase,[switch]$Native)
$ErrorActionPreference='Stop'
$utf8=New-Object System.Text.UTF8Encoding($false)
$dir=Join-Path (Get-Location) 'docs/audits/math/reference'
$prefix='b10-nearzero-'+$Label+'-v2'
$template=if ($Native) { 'w20-native-green-v1' } else { 'b13-recovery-viewmodel-green' }
$harness=[IO.File]::ReadAllText((Join-Path $dir ($template+'.init.gradle'))).Replace($template,$prefix)
$harness+="`ngradle.projectsEvaluated { gradle.rootProject.allprojects { p -> p.tasks.withType(org.gradle.api.tasks.testing.Test).configureEach { t -> t.outputs.upToDateWhen { false }"
if ($CapturePhase) { $harness+="; t.systemProperty('b10.capture.phase', '$CapturePhase')" }
$harness+=" } } }`n"
$init=Join-Path $dir ($prefix+'.init.gradle')
if (Test-Path $init) { throw "immutable init exists: $init" }
[IO.File]::WriteAllText($init,$harness,$utf8)
$started=[DateTime]::UtcNow
$result=@(& ./scripts/agent/run_test.ps1 -Class $Class -Module $Module -InitScript $init -NoConfigurationCache -q 6>&1 2>&1)
$code=$LASTEXITCODE
[IO.File]::WriteAllText((Join-Path $dir ($prefix+'-stdout.txt')),($result -join "`n")+"`n",$utf8)
$moduleDir=$Module.Trim(':').Replace(':','/')
$xmls=@(Get-ChildItem -LiteralPath (Join-Path $moduleDir 'build/test-results') -Recurse -Filter ('TEST-*'+$Class+'.xml') -ErrorAction SilentlyContinue | Where-Object { $_.LastWriteTimeUtc -ge $started })
$summaries=@()
foreach ($xml in $xmls) {
    $target=Join-Path $dir ($prefix+'-'+$xml.Directory.Name+'.xml')
    if (Test-Path $target) { throw "immutable XML exists: $target" }
    [IO.File]::WriteAllBytes($target,[IO.File]::ReadAllBytes($xml.FullName))
    [xml]$report=[IO.File]::ReadAllText($xml.FullName)
    $summaries+=@{file=$target; tests=$report.testsuite.tests; failures=$report.testsuite.failures; errors=$report.testsuite.errors; skipped=$report.testsuite.skipped}
}
$outcome=@{class=$Class;module=$Module;native_exit=$code;started_utc=$started.ToString('o');completed_utc=[DateTime]::UtcNow.ToString('o');fresh_xml=$summaries;di_correctness=if($Native){'NOT_RUN temporary Koin bypass'}else{'NOT_RUN no DI validation gate'}}
[IO.File]::WriteAllText((Join-Path $dir ($prefix+'-exit.json')),($outcome | ConvertTo-Json -Depth 8)+"`n",$utf8)
$outcome | ConvertTo-Json -Depth 8
exit $code
