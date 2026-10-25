param([ValidateSet('docs','okf')][string]$Gate)
$ErrorActionPreference='Stop'
$started=[DateTime]::UtcNow
if($Gate -eq 'docs') {$result=@(& ./scripts/agent/verify_docs.ps1 6>&1 2>&1)}
else {$result=@(& ./scripts/agent/verify_okf.ps1 -Python ./.venv-docs/Scripts/python.exe 6>&1 2>&1)}
$code=$LASTEXITCODE
function Write-New([string]$Name,[string]$Text) {
    $bytes=(New-Object System.Text.UTF8Encoding($false)).GetBytes($Text)
    $stream=[IO.File]::Open((Join-Path 'docs/audits/math/reference' $Name),[IO.FileMode]::CreateNew,[IO.FileAccess]::Write)
    try {$stream.Write($bytes,0,$bytes.Length)} finally {$stream.Dispose()}
}
Write-New ('b10-apex-recovery-'+$Gate+'-gate-v1.snapshot') (($result -join "`n")+"`n")
$outcome=@{gate=$Gate;native_exit=$code;started=$started.ToString('o');completed=[DateTime]::UtcNow.ToString('o');prepared_python='.venv-docs/Scripts/python.exe';status=$(if($code -eq 0){'PASS'}else{'FAIL'})}
Write-New ('b10-apex-recovery-'+$Gate+'-gate-exit-v1.json') (($outcome|ConvertTo-Json)+"`n")
$outcome|ConvertTo-Json
exit $code
