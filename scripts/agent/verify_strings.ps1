param([string]$ResourceRoot = [System.IO.Path]::GetFullPath((Join-Path $PSScriptRoot '../../core/common/src/main/res')))
$ErrorActionPreference = 'Stop'
. (Join-Path $PSScriptRoot 'common.ps1')
try {
    $base = Get-ResourceMap (Join-Path $ResourceRoot 'values/strings.xml')
    $files = @(Get-ChildItem -LiteralPath $ResourceRoot -Directory | Where-Object { $_.Name -like 'values*' } | ForEach-Object { $path = Join-Path $_.FullName 'strings.xml'; if (Test-Path -LiteralPath $path) { Get-Item -LiteralPath $path } })
    $problems = [System.Collections.Generic.List[string]]::new(); $maps = @{}
    foreach ($file in $files) {
        $map = Get-ResourceMap $file.FullName; $maps[$file.Directory.Name] = $map
        foreach ($key in $base.Keys) {
            if (-not $map.ContainsKey($key)) { $problems.Add("$($file.Directory.Name): missing $key"); continue }
            if ((Get-FormatSignature $base[$key]) -cne (Get-FormatSignature $map[$key])) { $problems.Add("$($file.Directory.Name): argument signature differs for $key") }
        }
        foreach ($key in $map.Keys) { if (-not $base.ContainsKey($key)) { $problems.Add("$($file.Directory.Name): extra $key") } }
    }
    foreach ($pair in @(@('he','iw'),@('id','in'),@('no','nb'),@('fil','tl'))) {
        $left = $maps["values-$($pair[0])"]; $right = $maps["values-$($pair[1])"]
        if (-not $left -or -not $right) { $problems.Add("Required locale pair missing: $($pair -join '/')"); continue }
        foreach ($key in $base.Keys) { if ($left[$key] -cne $right[$key]) { $problems.Add("Alias $($pair -join '/') differs: $key") } }
    }
    foreach ($problem in $problems | Select-Object -First 30) { Write-Host "FAIL: $problem" }
    if ($problems.Count) { Write-Host "String parity failed: $($problems.Count) issues"; exit 1 }
    Write-Host "PASS: $($files.Count) resource files, $($base.Count) keys; argument signatures and required aliases."
    exit 0
} catch { Write-Host "FAIL: $_"; exit 1 }
