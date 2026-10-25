param(
    [string]$Filter='', [int]$X=-1, [int]$Y=-1,
    [ValidateRange(0,60000)][int]$SleepMs=800,
    [string]$Output='screen.png', [Alias('Serial')][string]$Device
)
$ErrorActionPreference='Stop'
$PSNativeCommandUseErrorActionPreference = $false
. (Join-Path $PSScriptRoot 'common.ps1')
try {
    $Output=$ExecutionContext.SessionState.Path.GetUnresolvedProviderPathFromPSPath($Output)
    if (Test-Path -LiteralPath $Output) { throw "Output already exists; choose a new evidence path: $Output" }
    if ($Filter -and ($X -ge 0 -or $Y -ge 0)) { throw 'Choose Filter or X/Y, not both' }
    if (($X -ge 0) -xor ($Y -ge 0)) { throw 'Supply both X and Y' }
    $Device=Resolve-AgentDevice $Device
    if ($Filter) {
        $json=& (Join-Path $PSScriptRoot 'dump_ui.ps1') -Device $Device -Filter $Filter -Format Json
        if ($LASTEXITCODE -ne 0) { throw 'UI inspection failed' }
        $nodes=@(($json -join [Environment]::NewLine) | ConvertFrom-Json)
        if ($nodes.Count -ne 1) { throw "Expected exactly one control, found $($nodes.Count)" }
        if ($nodes[0].enabled -eq 'unknown') {
            $json=& (Join-Path $PSScriptRoot 'dump_ui.ps1') -Device $Device -Filter $Filter -Format Json -Engine Adb
            if ($LASTEXITCODE -ne 0) { throw 'Enabled-state inspection failed' }
            $nodes=@(($json -join [Environment]::NewLine) | ConvertFrom-Json)
        }
        if ($nodes.Count -ne 1 -or $nodes[0].enabled -ne 'true') { throw 'Exactly one confirmed enabled control is required' }
        $center=Get-AgentBoundsCenter $nodes[0].bounds
        $X=$center[0]; $Y=$center[1]
    }
    if ($X -ge 0) {
        & adb -s $Device shell input tap $X $Y
        if ($LASTEXITCODE -ne 0) { throw 'Tap failed' }
    }
    if ($SleepMs) { Start-Sleep -Milliseconds $SleepMs }
    $token=[guid]::NewGuid().ToString('N')
    $remote="/sdcard/agent_snap_$token.png"
    $local=Join-Path ([System.IO.Path]::GetTempPath()) "agent_snap_$token.png"
    try {
        & adb -s $Device shell screencap -p $remote
        if ($LASTEXITCODE -ne 0) { throw 'Screenshot failed' }
        $prevEap = $ErrorActionPreference; $ErrorActionPreference = 'Continue'
        & adb -s $Device pull $remote $local 2>$null *>$null
        $ErrorActionPreference = $prevEap
        if ($LASTEXITCODE -ne 0 -or -not (Test-Path -LiteralPath $local)) { throw 'Screenshot pull failed' }
        $bytes=[System.IO.File]::ReadAllBytes($local)
        if ($bytes.Length -lt 8 -or [BitConverter]::ToString($bytes[0..7]) -ne '89-50-4E-47-0D-0A-1A-0A') { throw 'Invalid PNG evidence' }
        [System.IO.File]::Move($local,$Output)
    } finally {
        Remove-Item -LiteralPath $local -ErrorAction SilentlyContinue
        & adb -s $Device shell rm -f $remote *>$null
    }
    Write-Host "PASS: fresh screenshot $Output (device $Device)"
    exit 0
} catch { Write-Host "FAIL: $_"; exit 1 }
