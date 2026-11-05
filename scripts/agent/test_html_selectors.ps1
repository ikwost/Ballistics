# Hermetic alternate-checkout routing regression; no Gradle or repository writes.
$ErrorActionPreference='Stop'
$checker=Join-Path $PSScriptRoot 'verify_html_selectors.ps1'
$scratch=Join-Path ([IO.Path]::GetTempPath()) ('ballisticspec_html_root_'+[guid]::NewGuid().ToString('N'))
$agent=Join-Path $scratch 'scripts/agent'
$null=New-Item -ItemType Directory -Path $agent -Force
$utf8=[Text.UTF8Encoding]::new($false)
try{
    [IO.File]::WriteAllText((Join-Path $agent 'html-guide-inventory.json'),' {"schema":1,"pages":{"fixture":{"selectors":["AllLanguagesStringParityTest"]}}}',$utf8)
    $runner=@'
param([string]$Class,[switch]$Plan)
if($Class -ne 'AllLanguagesStringParityTest' -or -not $Plan){exit 43}
$expected=[IO.Path]::GetFullPath((Join-Path $PSScriptRoot '../..'))
if((Get-Location).Path -ne $expected){exit 44}
[IO.File]::WriteAllText((Join-Path $PSScriptRoot 'called.txt'),$expected,[Text.UTF8Encoding]::new($false))
exit 42
'@
    [IO.File]::WriteAllText((Join-Path $agent 'run_test.ps1'),$runner,$utf8)
    $before=(Get-Location).Path
    & $checker -Root $scratch -PlanSelectors 6>$null
    $code=$LASTEXITCODE
    if($code -ne 42 -or -not (Test-Path -LiteralPath (Join-Path $agent 'called.txt'))){throw 'Alternate root runner was not invoked with native exit 42'}
    if((Get-Location).Path -ne $before){throw 'Selector checker did not restore caller location'}
    Push-Location ([IO.Path]::GetDirectoryName($scratch))
    try{
        & $checker -Root ([IO.Path]::GetFileName($scratch)) -PlanSelectors 6>$null
        if($LASTEXITCODE -ne 42){throw 'Relative alternate root did not resolve against caller PowerShell location'}
    }finally{Pop-Location}
    Write-Host 'PASS: alternate-root inventory invokes its own runner in its own cwd; native exit 42 retained; caller cwd restored'
}finally{
    $resolved=[IO.Path]::GetFullPath($scratch)
    $temp=[IO.Path]::GetFullPath([IO.Path]::GetTempPath()).TrimEnd('\','/')+[IO.Path]::DirectorySeparatorChar
    if(-not $resolved.StartsWith($temp,[StringComparison]::OrdinalIgnoreCase) -or [IO.Path]::GetFileName($resolved) -notmatch '^ballisticspec_html_root_[a-f0-9]{32}$'){throw 'Unsafe selector fixture cleanup'}
    Remove-Item -LiteralPath $resolved -Recurse -Force
}
exit 0
