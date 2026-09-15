param(
    [string]$Filter = "",
    [int]$X = -1,
    [int]$Y = -1,
    [int]$SleepMs = 800,
    [string]$Output = "screen.png",
    [string]$Serial = ""
)

# Auto-resolve target device serial if multiple devices are attached
if ($Serial) {
    $env:ANDROID_SERIAL = $Serial
} elseif (-not $env:ANDROID_SERIAL) {
    $rawDevices = adb devices 2>$null
    $attached = @($rawDevices | Where-Object { $_ -match '\tdevice$' } | ForEach-Object { ($_ -split '\t')[0] })
    if ($attached.Count -gt 1) {
        if ($attached -contains "emulator-5554") {
            $env:ANDROID_SERIAL = "emulator-5554"
        } else {
            $env:ANDROID_SERIAL = $attached[0]
        }
    }
}

$targetX = $X
$targetY = $Y

if ($Filter -and ($X -lt 0 -or $Y -lt 0)) {
    $scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
    $dumpScript = Join-Path $scriptDir "dump_ui.ps1"
    
    if (-not (Test-Path $dumpScript)) {
        Write-Host "ERROR: dump_ui.ps1 not found at $dumpScript"
        exit 1
    }

    $dumpOutput = & $dumpScript -Filter $Filter
    if (-not $dumpOutput) {
        Write-Host "ERROR: No UI element matched filter '$Filter'"
        exit 1
    }

    # Match either format: [[x1,y1][x2,y2]] or [x1,y1,x2,y2]
    $found = $false
    foreach ($line in $dumpOutput) {
        if ($line -match '\[(\d+),(\d+)\]\[(\d+),(\d+)\]') {
            $x1 = [int]$matches[1]
            $y1 = [int]$matches[2]
            $x2 = [int]$matches[3]
            $y2 = [int]$matches[4]
            $targetX = [int](($x1 + $x2) / 2)
            $targetY = [int](($y1 + $y2) / 2)
            $found = $true
            break
        } elseif ($line -match '\[(\d+),(\d+),(\d+),(\d+)\]') {
            $x1 = [int]$matches[1]
            $y1 = [int]$matches[2]
            $x2 = [int]$matches[3]
            $y2 = [int]$matches[4]
            $targetX = [int](($x1 + $x2) / 2)
            $targetY = [int](($y1 + $y2) / 2)
            $found = $true
            break
        }
    }

    if (-not $found) {
        Write-Host "ERROR: Could not parse bounding box from dump output: $dumpOutput"
        exit 1
    }

    Write-Host "Resolved '$Filter' -> ($targetX, $targetY)"
}

if ($targetX -ge 0 -and $targetY -ge 0) {
    adb shell input tap $targetX $targetY
    if ($LASTEXITCODE -ne 0) {
        Write-Host "ERROR: Failed to dispatch adb input tap"
        exit 1
    }
}

if ($SleepMs -gt 0) {
    Start-Sleep -Milliseconds $SleepMs
}

$tempSdcard = "/sdcard/agent_snap.png"
adb shell screencap -p $tempSdcard
if ($LASTEXITCODE -ne 0) {
    Write-Host "ERROR: adb screencap failed."
    exit 1
}

adb pull $tempSdcard $Output > $null 2>&1
adb shell rm -f $tempSdcard > $null 2>&1

if (Test-Path $Output) {
    Write-Host "Captured binary-clean screenshot to $Output"
    exit 0
} else {
    Write-Host "ERROR: Failed to retrieve screenshot to $Output"
    exit 1
}
