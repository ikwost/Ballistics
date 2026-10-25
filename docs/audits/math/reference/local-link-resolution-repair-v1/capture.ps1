param([Parameter(Mandatory=$true)][string]$Name,[ValidateSet('targeted','docs','okf')][string]$Kind)
$root=[IO.Path]::GetFullPath((Join-Path $PSScriptRoot '../../../../..'))
$relative=switch($Kind) {'targeted' {'scripts/agent/test_document_targets.ps1'} 'docs' {'scripts/agent/verify_docs.ps1'} 'okf' {'scripts/agent/verify_okf.ps1'}}
$command=Join-Path $root $relative
$started=[DateTime]::UtcNow.ToString('o');$lines=[Collections.Generic.List[string]]::new();$caught=$false;$code=$null
try { & $command *>&1 | ForEach-Object { $lines.Add($_.ToString()) };$code=$LASTEXITCODE }
catch { $caught=$true;$code=1;$lines.Add(($_ | Out-String)) }
$ended=[DateTime]::UtcNow.ToString('o')
[IO.File]::WriteAllText((Join-Path $PSScriptRoot ($Name+'.combined.log')),($lines -join "`n")+"`n",[Text.UTF8Encoding]::new($false))
$receipt=[ordered]@{command=('& ./'+$relative);startedUtc=$started;endedUtc=$ended;exitCode=$code;terminatingException=$caught;streams='All PowerShell streams merged in invocation order; exception formatted if thrown';log=($Name+'.combined.log')}
[IO.File]::WriteAllText((Join-Path $PSScriptRoot ($Name+'.json')),($receipt|ConvertTo-Json)+"`n",[Text.UTF8Encoding]::new($false))
$receipt|ConvertTo-Json
$lines | Select-Object -Last 8
