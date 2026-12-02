param([string]$ResourceRoot = [System.IO.Path]::GetFullPath((Join-Path $PSScriptRoot '../../core/common/src/main/res')))
$ErrorActionPreference = 'Stop'
. (Join-Path $PSScriptRoot 'common.ps1')
try {
    $base = Get-ResourceMap (Join-Path $ResourceRoot 'values/strings.xml')
    $baseSigs = @{}
    foreach ($key in $base.Keys) { $baseSigs[$key] = Get-FormatSignature $base[$key] }
    $files = @(Get-ChildItem -LiteralPath $ResourceRoot -Directory | Where-Object { $_.Name -like 'values*' } | ForEach-Object { $path = Join-Path $_.FullName 'strings.xml'; if (Test-Path -LiteralPath $path) { Get-Item -LiteralPath $path } })
    $problems = [System.Collections.Generic.List[string]]::new(); $maps = @{}
    foreach ($file in $files) {
        $map = Get-ResourceMap $file.FullName; $maps[$file.Directory.Name] = $map
        $isBaseFile = ($file.Directory.Name -ceq 'values')
        foreach ($key in $base.Keys) {
            if (-not $map.ContainsKey($key)) { $problems.Add("$($file.Directory.Name): missing $key"); continue }
            if (-not $isBaseFile -and ($baseSigs[$key] -cne (Get-FormatSignature $map[$key]))) { $problems.Add("$($file.Directory.Name): argument signature differs for $key") }
        }
        foreach ($key in $map.Keys) { if (-not $base.ContainsKey($key)) { $problems.Add("$($file.Directory.Name): extra $key") } }
    }
    if (-not $PSBoundParameters.ContainsKey('ResourceRoot')) {
        $repoRoot = [System.IO.Path]::GetFullPath((Join-Path $PSScriptRoot '../..'))
        $allowedRoot = [System.IO.Path]::GetFullPath($ResourceRoot).TrimEnd('\','/') + [System.IO.Path]::DirectorySeparatorChar
        $cmp = if ($env:OS -eq 'Windows_NT') { [System.StringComparison]::OrdinalIgnoreCase } else { [System.StringComparison]::Ordinal }
        foreach ($dir in @('app','core','feature','shared')) {
            foreach ($strFile in @(Get-AgentFiles (Join-Path $repoRoot $dir) @('.xml') | Where-Object { $_.Name -ceq 'strings.xml' })) {
                $full = [System.IO.Path]::GetFullPath($strFile.FullName)
                if (-not $full.StartsWith($allowedRoot, $cmp)) {
                    $problems.Add("Rogue strings.xml outside core/common: $(Get-AgentRelativePath $repoRoot $full)")
                }
            }
        }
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
