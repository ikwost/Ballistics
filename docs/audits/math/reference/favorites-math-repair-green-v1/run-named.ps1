param([string]$Class, [string]$Module, [string]$Leaf)
$ErrorActionPreference = 'Stop'
$out = $PSScriptRoot
$log = Join-Path $out "$Leaf-native.txt"
$exitRecord = Join-Path $out "$Leaf-exit.json"
if ((Test-Path -LiteralPath $log) -or (Test-Path -LiteralPath $exitRecord)) { throw 'Evidence leaf already exists' }
$started = [DateTime]::UtcNow.ToString('o')
$captured = & ./scripts/agent/run_test.ps1 -Class $Class -Module $Module -q *>&1
$nativeCode = $LASTEXITCODE
$ended = [DateTime]::UtcNow.ToString('o')
[IO.File]::WriteAllLines($log, [string[]]$captured, [Text.UTF8Encoding]::new($false))
$record = [ordered]@{class=$Class; module=$Module; command="& ./scripts/agent/run_test.ps1 -Class $Class -Module $Module -q"; native_exit=$nativeCode; started_utc=$started; ended_utc=$ended; init_script=$false; di_bypass=$false}
[IO.File]::WriteAllText($exitRecord, ($record | ConvertTo-Json) + "`n", [Text.UTF8Encoding]::new($false))
$captured | Select-Object -Last 36
Write-Output ($record | ConvertTo-Json -Compress)
exit $nativeCode
