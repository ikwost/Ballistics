param([Parameter(Mandatory=$true)][string]$Class,[Parameter(Mandatory=$true)][string]$Module,[Parameter(Mandatory=$true)][string]$Attempt)
$ErrorActionPreference='Stop'
$packet=Join-Path (Get-Location) 'docs/audits/math/reference/sniper-range-wind-repair-v1'
$utf8=New-Object System.Text.UTF8Encoding($false)
$start=[DateTime]::UtcNow
$records=@()
$paths=@(Get-ChildItem feature/sniper/impl/src/main -File -Recurse; Get-ChildItem feature/sniper/impl/src/test -File -Recurse; Get-ChildItem app/src/test/java/com/eli/ballisticspec/ui/sniper -File; Get-ChildItem core/model/src/main -File -Recurse; Get-ChildItem core/domain/src/main/java/com/eli/ballisticspec/domain/usecase -File; Get-ChildItem core/domain/src/main/java/com/eli/ballisticspec/domain/ble -File; Get-ChildItem core/domain/src/main/java/com/eli/ballisticspec/domain/sensor -File)
foreach($p in $paths){$records+=@{path=$p.FullName.Substring((Get-Location).Path.Length+1).Replace('\','/');sha256=(Get-FileHash -LiteralPath $p.FullName -Algorithm SHA256).Hash;bytes=$p.Length}}
[IO.File]::WriteAllText((Join-Path $packet "$Attempt-pins.json"),(@{utc=$start.ToString('o');class=$Class;module=$Module;oracleSha256=(Get-FileHash (Join-Path $packet 'oracle.md')).Hash;files=$records}|ConvertTo-Json -Depth 8)+"`n",$utf8)
[IO.File]::WriteAllText((Join-Path $packet "$Attempt-plan.json"),((& ./scripts/agent/run_test.ps1 -Class $Class -Module $Module -Plan | Out-String)), $utf8)
& ./.venv-docs/Scripts/python.exe -B (Join-Path $packet 'archive-sources.py') $Attempt
$output=& ./scripts/agent/run_test.ps1 -Class $Class -Module $Module -q *>&1
$native=$LASTEXITCODE
[IO.File]::WriteAllText((Join-Path $packet "$Attempt-runner.snapshot"),(($output|ForEach-Object{[string]$_}) -join "`n")+"`n",$utf8)
$modulePath=$Module.Trim(':').Replace(':','/')
$suiteClass=[regex]::Replace($Class,'(?<=Test)\..*$','')
$resultRoot=Join-Path (Get-Location) "$modulePath/build/test-results/testDebugUnitTest"
$xmlRecords=@()
if(Test-Path $resultRoot){
 foreach($file in Get-ChildItem $resultRoot -Filter 'TEST-*.xml' -File){
  [xml]$xml=Get-Content -LiteralPath $file.FullName -Raw
  $suite=$xml.testsuite
  if($suite.name -ne $suiteClass -and -not $suite.name.StartsWith($suiteClass+'[')){continue}
  $stamp=[DateTime]::Parse($suite.timestamp,[Globalization.CultureInfo]::InvariantCulture,[Globalization.DateTimeStyles]::AssumeUniversal).ToUniversalTime()
  $fresh=($stamp -ge $start -and $file.LastWriteTimeUtc -ge $start)
  $archive="$Attempt-$($file.Name)"
  if($fresh){[IO.File]::WriteAllBytes((Join-Path $packet $archive),[IO.File]::ReadAllBytes($file.FullName))}
  $xmlRecords+=@{suite=[string]$suite.name;suiteTimestampUtc=$stamp.ToString('o');mtimeUtc=$file.LastWriteTimeUtc.ToString('o');fresh=$fresh;tests=[int]$suite.tests;failures=[int]$suite.failures;errors=[int]$suite.errors;archive=if($fresh){$archive}else{$null};sha256=(Get-FileHash $file.FullName).Hash}
 }
}
[IO.File]::WriteAllText((Join-Path $packet "$Attempt-exit.json"),(@{startUtc=$start.ToString('o');endUtc=[DateTime]::UtcNow.ToString('o');nativeExit=$native;class=$Class;module=$Module;xml=$xmlRecords}|ConvertTo-Json -Depth 8)+"`n",$utf8)
Write-Output "ATTEMPT=$Attempt NATIVE_EXIT=$native XML=$($xmlRecords|ConvertTo-Json -Compress -Depth 5)"
$output|Select-Object -Last 15
exit $native
