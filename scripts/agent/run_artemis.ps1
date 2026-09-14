<#
.SYNOPSIS
    On-demand launcher for Google ARTEMIS autonomous mobile testing framework.

.DESCRIPTION
    STRICT OPERATIONAL DIRECTIVE:
    NEVER invoke this script automatically during regular workflows or audits.
    ARTEMIS on-device testing is strictly ON-DEMAND and must only be executed when
    explicitly requested by the user.

.PARAMETER Task
    The natural-language mobile automation task description to execute on device.

.PARAMETER Profile
    Execution profile: 'flash' (fast reactive, 3-5s/step, default) or 'pro' (deep multi-agent graph).

.PARAMETER Device
    Optional target device serial or emulator name (e.g., 'emulator-5554').

.PARAMETER Doctor
    Run ARTEMIS system prerequisites and device diagnostics.

.PARAMETER UI
    Launch the ARTEMIS Showcase Web UI and Admin Console in the default browser.

.EXAMPLE
    .\scripts\agent\run_artemis.ps1 -Doctor
    .\scripts\agent\run_artemis.ps1 -Task "Open BallisticSpec, enter ballistic table, verify near zero distance"
    .\scripts\agent\run_artemis.ps1 -Task "Explore target canvas scale calibration" -Profile pro
    .\scripts\agent\run_artemis.ps1 -UI
#>

[CmdletBinding()]
param (
    [Parameter(Position = 0)]
    [string]$Task,

    [ValidateSet("flash", "pro")]
    [string]$Profile = "flash",

    [string]$Device,

    [switch]$Doctor,

    [switch]$UI
)

$ErrorActionPreference = "Stop"

$ProjectRoot = Resolve-Path (Join-Path $PSScriptRoot "..\..")
$ArtemisDir = Join-Path $ProjectRoot "tools\artemis"
$UvExe = Join-Path $HOME ".local\bin\uv.exe"

if (-not (Test-Path $ArtemisDir)) {
    Write-Error "ARTEMIS directory not found at $ArtemisDir. Please clone https://github.com/google/artemis into tools/artemis."
}

if (-not (Test-Path $UvExe)) {
    $UvCmd = Get-Command uv -ErrorAction SilentlyContinue
    if ($UvCmd) {
        $UvExe = $UvCmd.Source
    } else {
        Write-Error "uv executable not found at $UvExe or in PATH. Install uv via: powershell -ExecutionPolicy ByPass -c `"irm https://astral.sh/uv/install.ps1 | iex`""
    }
}

Push-Location $ArtemisDir
try {
    if ($Doctor) {
        Write-Host "Running ARTEMIS Environment Doctor..." -ForegroundColor Cyan
        & $UvExe run python -m artemis doctor
        return
    }

    if ($UI) {
        Write-Host "Launching ARTEMIS Showcase UI & Console..." -ForegroundColor Green
        & $UvExe run python -m artemis ui
        return
    }

    if (-not $Task) {
        Write-Host "ARTEMIS Mobile Agent Launcher" -ForegroundColor Cyan
        Write-Host "Usage:"
        Write-Host "  .\scripts\agent\run_artemis.ps1 -Doctor"
        Write-Host "  .\scripts\agent\run_artemis.ps1 -Task `"<instruction>`" [-Profile flash|pro] [-Device <serial>]"
        Write-Host "  .\scripts\agent\run_artemis.ps1 -UI"
        return
    }

    Write-Host "Executing on-demand ARTEMIS task (Profile: $Profile)..." -ForegroundColor Cyan
    $argsList = @("run", "python", "-m", "artemis", "run", $Task, "--profile", $Profile)
    if ($Device) {
        $argsList += @("--device", $Device)
    }

    & $UvExe $argsList
} finally {
    Pop-Location
}
