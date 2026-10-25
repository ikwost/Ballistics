param(
    [string]$Filter='',
    [Alias('Serial')][string]$Device,
    [ValidateSet('Auto','Android','Adb')][string]$Engine='Auto',
    [ValidateSet('Text','Json')][string]$Format='Text'
)
$ErrorActionPreference='Stop'
$PSNativeCommandUseErrorActionPreference = $false
. (Join-Path $PSScriptRoot 'common.ps1')
try {
    $Device=Resolve-AgentDevice $Device
    $nodes=@()
    if ($Engine -ne 'Adb' -and (Get-Command android -ErrorAction SilentlyContinue)) {
        try {
            $raw=& android layout "--device=$Device" --flat --no-idle 2>$null
            if ($LASTEXITCODE -ne 0) { throw 'Android CLI failed' }
            $elements=($raw -join [Environment]::NewLine) | ConvertFrom-Json
            $rawElements = foreach ($el in $elements) { if ($el.content) { $el.content } else { $el } }
            $nodes=@($rawElements | ForEach-Object { ConvertTo-AgentUiNode $_ 'Android' })
            if ($Filter) { $nodes=@($nodes | Where-Object { "$($_.text) $($_.contentDesc) $($_.resourceId)" -match $Filter }) }
        } catch { if ($Engine -eq 'Android') { throw }; $nodes=@() }
    }
    if (-not $nodes.Count -and $Engine -ne 'Android') {
        $token=[guid]::NewGuid().ToString('N')
        $remote="/sdcard/agent_ui_$token.xml"
        $local=Join-Path ([System.IO.Path]::GetTempPath()) "agent_ui_$token.xml"
        try {
            & adb -s $Device shell uiautomator dump $remote *>$null
            if ($LASTEXITCODE -ne 0) { throw 'UI dump failed' }
            $prevEap = $ErrorActionPreference; $ErrorActionPreference = 'Continue'
            & adb -s $Device pull $remote $local 2>$null *>$null
            $ErrorActionPreference = $prevEap
            if ($LASTEXITCODE -ne 0 -or -not (Test-Path -LiteralPath $local)) { throw 'Fresh UI dump pull failed' }
            [xml]$xml=Read-AgentText $local
            $nodes=@($xml.SelectNodes('//node') | ForEach-Object { ConvertTo-AgentUiNode $_ 'Adb' })
            if ($Filter) { $nodes=@($nodes | Where-Object { "$($_.text) $($_.contentDesc) $($_.resourceId)" -match $Filter }) }
        } finally {
            Remove-Item -LiteralPath $local -ErrorAction SilentlyContinue
            & adb -s $Device shell rm -f $remote *>$null
        }
    }
    if (-not $nodes.Count) { throw "No UI elements match: $Filter" }
    if ($Format -eq 'Json') { ConvertTo-Json -InputObject @($nodes) -Depth 5 -Compress }
    else { $nodes | ForEach-Object { "$($_.text) | $($_.contentDesc) | id=$($_.resourceId) | enabled=$($_.enabled) -> $($_.bounds)" } }
    exit 0
} catch { Write-Host "FAIL: $_"; exit 1 }
