[CmdletBinding(DefaultParameterSetName='Batch')]
param(
    [Parameter(ParameterSetName='Single', Mandatory=$true)]
    [string]$Key,

    [Parameter(ParameterSetName='Single', Mandatory=$true)]
    [string]$Value,

    [Parameter(ParameterSetName='Batch', Mandatory=$true, Position=0)]
    [System.Collections.IDictionary]$Strings,

    [Parameter(ParameterSetName='Json', Mandatory=$true)]
    [string]$JsonPath,

    [string]$ResourceRoot = [System.IO.Path]::GetFullPath((Join-Path $PSScriptRoot '../../core/common/src/main/res')),

    [switch]$Verify
)

$ErrorActionPreference = 'Stop'
. (Join-Path $PSScriptRoot 'common.ps1')

function ConvertTo-AndroidXmlString([string]$val) {
    if ([string]::IsNullOrEmpty($val)) { return $val }
    # 1. Escape unescaped ampersands: & not followed by amp;, lt;, gt;, quot;, apos;
    $val = [regex]::Replace($val, '&(?!(amp|lt|gt|quot|apos);)', '&amp;')
    # 2. Escape unescaped single quotes/apostrophes
    $val = [regex]::Replace($val, "(?<!\\)'", "\'")
    # 3. Escape unescaped double quotes
    $val = [regex]::Replace($val, '(?<!\\)"', '\"')
    return $val
}

# Resolve input map into an ordered hashtable
$inputMap = [ordered]@{}
if ($PSCmdlet.ParameterSetName -eq 'Single') {
    $inputMap[$Key] = $Value
} elseif ($PSCmdlet.ParameterSetName -eq 'Json') {
    $json = Read-AgentText $JsonPath | ConvertFrom-Json
    foreach ($prop in $json.PSObject.Properties) {
        $inputMap[$prop.Name] = $prop.Value
    }
} else {
    foreach ($k in $Strings.Keys) {
        $inputMap[$k] = $Strings[$k]
    }
}

if ($inputMap.Count -eq 0) {
    Write-Warning "No strings to add."
    return
}

# Find all 75 values directories
$dirs = @(Get-ChildItem -LiteralPath $ResourceRoot -Directory | Where-Object { $_.Name -like 'values*' })
$baseDir = $dirs | Where-Object { $_.Name -eq 'values' }
if (-not $baseDir) { throw "Base 'values' directory not found in $ResourceRoot" }

$files = @($dirs | ForEach-Object {
    $filePath = Join-Path $_.FullName 'strings.xml'
    if (Test-Path -LiteralPath $filePath) { Get-Item -LiteralPath $filePath }
})

Write-Host "Targeting $($files.Count) strings.xml files across $ResourceRoot"
Write-Host "Injecting $($inputMap.Count) string keys..."

foreach ($file in $files) {
    $content = Read-AgentText $file.FullName
    $content = $content -replace "\r\n", "`n"

    $linesToAppend = [System.Collections.Generic.List[string]]::new()

    foreach ($k in $inputMap.Keys) {
        $rawVal = [string]$inputMap[$k]
        $escapedVal = ConvertTo-AndroidXmlString $rawVal
        $newLine = "    <string name=""$k"">$escapedVal</string>"

        $pattern = "(?m)^\s*<string name=""$([regex]::Escape($k))"">.*?</string>`n?"
        if ($content -match $pattern) {
            $content = [regex]::Replace($content, $pattern, [System.Text.RegularExpressions.MatchEvaluator]{
                param($m) "$newLine`n"
            })
        } else {
            $linesToAppend.Add($newLine)
        }
    }

    if ($linesToAppend.Count -gt 0) {
        $appendBlock = ($linesToAppend -join "`n") + "`n"
        $idx = $content.LastIndexOf("</resources>")
        if ($idx -lt 0) { throw "Missing </resources> in $($file.FullName)" }
        $prefix = $content.Substring(0, $idx)
        if (-not $prefix.EndsWith("`n")) {
            $appendBlock = "`n" + $appendBlock
        }
        $content = $prefix + $appendBlock + $content.Substring($idx)
    }

    Write-AgentText $file.FullName $content
}

# Synchronize alias pairs
$aliasPairs = @(@('he','iw'), @('id','in'), @('no','nb'), @('fil','tl'))
foreach ($pair in $aliasPairs) {
    $src = Join-Path $ResourceRoot "values-$($pair[0])/strings.xml"
    $dst = Join-Path $ResourceRoot "values-$($pair[1])/strings.xml"
    if ((Test-Path -LiteralPath $src) -and (Test-Path -LiteralPath $dst)) {
        Copy-Item -LiteralPath $src -Destination $dst -Force
    }
}

Write-Host "Successfully injected $($inputMap.Count) strings into $($files.Count) resource files."

if ($Verify) {
    & (Join-Path $PSScriptRoot 'verify_strings.ps1') -ResourceRoot $ResourceRoot
}
