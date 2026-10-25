param([Parameter(Mandatory=$true)][string]$Name,[ValidateSet('helper','strings','docs')][string]$Kind)
$root=[IO.Path]::GetFullPath((Join-Path $PSScriptRoot '../../../../..'))
$relative=switch($Kind){'helper' {'scripts/agent/test_agent_tools.ps1'} 'strings' {'scripts/agent/verify_strings.ps1'} 'docs' {'scripts/agent/verify_docs.ps1'}}
$started=[DateTime]::UtcNow.ToString('o');$lines=[Collections.Generic.List[string]]::new();$caught=$false;$code=$null
try { & (Join-Path $root $relative) *>&1 | ForEach-Object {$line=$_.ToString();$lines.Add($line);Write-Host $line};$code=$LASTEXITCODE }
catch {$caught=$true;$code=1;$lines.Add(($_|Out-String))}
$ended=[DateTime]::UtcNow.ToString('o')
[IO.File]::WriteAllText((Join-Path $PSScriptRoot ($Name+'.combined.log')),($lines -join "`n")+"`n",[Text.UTF8Encoding]::new($false))
$receipt=[ordered]@{command=('& ./'+$relative);startedUtc=$started;endedUtc=$ended;exitCode=$code;terminatingException=$caught;streams='All PowerShell streams merged in order; formatted exception if thrown';log=($Name+'.combined.log')}
[IO.File]::WriteAllText((Join-Path $PSScriptRoot ($Name+'.json')),($receipt|ConvertTo-Json)+"`n",[Text.UTF8Encoding]::new($false));$receipt|ConvertTo-Json
