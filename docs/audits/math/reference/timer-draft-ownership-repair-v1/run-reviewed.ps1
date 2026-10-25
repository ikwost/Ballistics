param([Parameter(Mandatory=$true)][string]$Class,[Parameter(Mandatory=$true)][string]$Label,[string]$Module)
$ErrorActionPreference='Stop'
$root=(Get-Location).Path
$packet=$PSScriptRoot
$utf8=New-Object System.Text.UTF8Encoding($false)
if (Test-Path -LiteralPath (Join-Path $packet "$Label-exit.json")) { throw 'Evidence label already exists' }
$checkpoint=Get-Content (Join-Path $packet 'writer-checkpoint.json') -Raw | ConvertFrom-Json
$protocol=Get-Content (Join-Path $packet 'protocol-manifest.json') -Raw | ConvertFrom-Json
$paths=@($checkpoint.sources.path)+@($protocol.sources.path | Where-Object { $_ -match '/src/test/' })+@(
 'feature/shottimer/impl/src/test/java/com/eli/ballisticspec/shottimer/service/ShotTimerSaveSnapshotTest.kt',
 'feature/shottimer/impl/src/test/java/com/eli/ballisticspec/shottimer/service/ShotTimerDraftPublicationTest.kt')
$paths+=@(& rg --files -g "$Class.kt" core feature app)
$pins=@(foreach($path in ($paths | Sort-Object -Unique)) {
 $name=([System.BitConverter]::ToString([System.Security.Cryptography.SHA256]::Create().ComputeHash([System.Text.Encoding]::UTF8.GetBytes($path)))).Replace('-','').Substring(0,16).ToLowerInvariant()
 $target=Join-Path $packet "$Label-sources/$name.snapshot"
 [System.IO.Directory]::CreateDirectory((Split-Path $target)) | Out-Null
 [System.IO.File]::Copy((Join-Path $root $path),$target,$false)
 @{path=$path;snapshot="$Label-sources/$name.snapshot";sha256=(Get-FileHash -LiteralPath (Join-Path $root $path) -Algorithm SHA256).Hash.ToLowerInvariant()}
})
[System.IO.File]::WriteAllText((Join-Path $packet "$Label-pins.json"),(@{utc=[DateTime]::UtcNow.ToString('o');sources=$pins}|ConvertTo-Json -Depth 6)+"`n",$utf8)
$arguments=@('-NoProfile','-ExecutionPolicy','Bypass','-File','./scripts/agent/run_test.ps1','-Class',$Class,'-q')
if($Module) { $arguments+=@('-Module',$Module) }
$start=[DateTime]::UtcNow
$shellExecutable=(Get-Process -Id $PID).Path
$ErrorActionPreference='Continue'
$output=& $shellExecutable @arguments 2>&1
$code=$LASTEXITCODE
$ErrorActionPreference='Stop'
$end=[DateTime]::UtcNow
[System.IO.File]::WriteAllText((Join-Path $packet "$Label.log"),(($output|Out-String)+"`n"),$utf8)
$modulePath=if($Module){$Module.Trim(':').Replace(':','/')}elseif($Class -like 'OfflineFirst*'){'core/data'}elseif($Class -eq 'CalculateShotSplitsUseCaseTest'){'core/domain'}else{'feature/shottimer/impl'}
$xml=@(Get-ChildItem -LiteralPath (Join-Path $root "$modulePath/build/test-results/testDebugUnitTest") -Filter "TEST-*.$Class.xml" -ErrorAction SilentlyContinue)
$fresh=@($xml | Where-Object { $_.LastWriteTimeUtc -ge $start })
foreach($file in $fresh) { [System.IO.File]::Copy($file.FullName,(Join-Path $packet "$Label.tests.xml"),$false) }
$record=@{command=($shellExecutable+' '+($arguments -join ' '));startUtc=$start.ToString('o');endUtc=$end.ToString('o');nativeExit=$code;freshXmlCount=$fresh.Count;capture='PowerShell rendered harness summary/excerpts, not complete Gradle stdout/stderr'}
if($fresh.Count -eq 1) { $record.xmlSha256=(Get-FileHash -LiteralPath (Join-Path $packet "$Label.tests.xml")).Hash.ToLowerInvariant() }
[System.IO.File]::WriteAllText((Join-Path $packet "$Label-exit.json"),($record|ConvertTo-Json -Depth 5)+"`n",$utf8)
$output
$record|ConvertTo-Json -Depth 5
exit $code
