param(
    [string]$Filter = "",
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

$AndroidCmd = Get-Command android -ErrorAction SilentlyContinue
$AndroidExe = if ($AndroidCmd) { $AndroidCmd.Source } else { "$env:LOCALAPPDATA\Android\Sdk\cmdline-tools\latest\bin\android.exe" }

# Tier 1: Try structured JSON extraction via Google android CLI
if (Test-Path $AndroidExe) {
    try {
        $deviceArg = if ($env:ANDROID_SERIAL) { "--device=$env:ANDROID_SERIAL" } else { "" }
        $jsonOutput = if ($deviceArg) { & $AndroidExe layout $deviceArg --flat --no-idle 2>$null } else { & $AndroidExe layout --flat --no-idle 2>$null }
        if ($jsonOutput -and $jsonOutput -notmatch "Error:" -and $jsonOutput -notmatch "Unrecognized response") {
            $elements = $jsonOutput | ConvertFrom-Json -ErrorAction SilentlyContinue
            if ($elements) {
                foreach ($el in $elements) {
                    $text = $el.text
                    $desc = $el.'content-desc'
                    $bounds = if ($el.bounds) { "[$($el.bounds -join ',')]" } else { "" }

                    if (-not $text -and -not $desc) { continue }

                    $line = if ($text -and $desc) {
                        "$text | $desc -> $bounds"
                    } elseif ($text) {
                        "$text -> $bounds"
                    } else {
                        "[$desc] -> $bounds"
                    }

                    if (-not $Filter -or $line -match $Filter) {
                        $line
                    }
                }
                exit 0
            }
        }
    } catch {
        # Fall through to Tier 2 on any failure
    }
}

# Tier 2: Resilient ADB XML fallback
$dumpTarget = "/sdcard/ui_dump.xml"
$tempLocal = "$env:TEMP\agent_ui_dump.xml"
$adbArgs = if ($env:ANDROID_SERIAL) { @("-s", $env:ANDROID_SERIAL) } else { @() }

& adb @adbArgs shell uiautomator dump $dumpTarget > $null 2>&1
if ($LASTEXITCODE -ne 0) {
    # If stalled instrumentation locked accessibility, release it and retry once
    & adb @adbArgs shell am force-stop com.android.cli.interact.instrumentation > $null 2>&1
    Start-Sleep -Milliseconds 300
    & adb @adbArgs shell uiautomator dump $dumpTarget > $null 2>&1
}

if ($LASTEXITCODE -ne 0) {
    Write-Host "ERROR: adb uiautomator dump failed or no device connected."
    exit 1
}

& adb @adbArgs pull $dumpTarget $tempLocal > $null 2>&1
if (-not (Test-Path $tempLocal)) {
    Write-Host "ERROR: Failed to pull UI dump from device."
    exit 1
}

try {
    [xml]$xml = Get-Content $tempLocal -Encoding UTF8
    $nodes = $xml.SelectNodes("//node[@text!='' or @content-desc!='']")

    foreach ($node in $nodes) {
        $text = $node.text
        $desc = $node.GetAttribute("content-desc")
        $bounds = $node.bounds

        $line = if ($text -and $desc) {
            "$text | $desc -> $bounds"
        } elseif ($text) {
            "$text -> $bounds"
        } else {
            "[$desc] -> $bounds"
        }

        if (-not $Filter -or $line -match $Filter) {
            $line
        }
    }
} finally {
    Remove-Item $tempLocal -ErrorAction SilentlyContinue
}
