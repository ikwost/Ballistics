param(
    [string]$Filter = ""
)

$dumpTarget = "/sdcard/ui_dump.xml"
$tempLocal = "$env:TEMP\agent_ui_dump.xml"

# Capture and pull UI hierarchy silently
adb shell uiautomator dump $dumpTarget > $null 2>&1
if ($LASTEXITCODE -ne 0) {
    Write-Host "ERROR: adb uiautomator dump failed."
    exit 1
}

adb pull $dumpTarget $tempLocal > $null 2>&1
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

        if ($Filter) {
            if ($line -match $Filter) {
                $line
            }
        } else {
            $line
        }
    }
} finally {
    Remove-Item $tempLocal -ErrorAction SilentlyContinue
}
