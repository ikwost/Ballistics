param([string]$ResourceRoot = [System.IO.Path]::GetFullPath((Join-Path $PSScriptRoot '../../core/common/src/main/res')))
$ErrorActionPreference = 'Stop'
. (Join-Path $PSScriptRoot 'common.ps1')
try {
    $base = Get-ResourceMap (Join-Path $ResourceRoot 'values/strings.xml')
    $baseSigs = [System.Collections.Generic.Dictionary[string,string]]::new([System.StringComparer]::Ordinal)
    foreach ($key in $base.Keys) {
        $val = $base[$key]
        $baseSigs[$key] = if ($val -and $val.IndexOf('%') -ge 0) { Get-FormatSignature $val } else { '' }
    }
    $files = @(Get-ChildItem -LiteralPath $ResourceRoot -Directory | Where-Object { $_.Name -like 'values*' } | ForEach-Object { $path = Join-Path $_.FullName 'strings.xml'; if (Test-Path -LiteralPath $path) { Get-Item -LiteralPath $path } })
    $problems = [System.Collections.Generic.List[string]]::new(); $maps = @{}
    $mojibakePattern = '[\u00C3\u00C2\u00E2][\u0080-\u00BF\u2018-\u203A\u0152\u0153\u0160\u0161\u0178\u017D\u017E\u0192\u02C6\u02DC\u20AC\u2122]|\u00E2\u20AC[\u2122\u0153\u201C\u201D\u02DC\u2014\u2013\u00A6\u2022\u2026]|\u00E2\u2030[\u00A1\u00A5\u00A4]|\u00E2\u2013[\u00BC\u00B2\u00BA\u00B6]|\u00EF\u00BB\u00BF|\uFFFD'
    foreach ($file in $files) {
        $rawBytes = [System.IO.File]::ReadAllBytes($file.FullName)
        $hasUtf8Bom = ($rawBytes.Length -ge 3 -and $rawBytes[0] -eq 239 -and $rawBytes[1] -eq 187 -and $rawBytes[2] -eq 191)
        if ($hasUtf8Bom -or ($rawBytes.Length -ge 2 -and (($rawBytes[0] -eq 255 -and $rawBytes[1] -eq 254) -or ($rawBytes[0] -eq 254 -and $rawBytes[1] -eq 255)))) {
            $problems.Add("$($file.Directory.Name): byte order mark is not allowed")
        }
        $offset = if ($hasUtf8Bom) { 3 } else { 0 }
        $rawText = [System.Text.UTF8Encoding]::new($false, $true).GetString($rawBytes, $offset, $rawBytes.Length - $offset)
        if ($rawText -cmatch $mojibakePattern) { $problems.Add("$($file.Directory.Name): possible mojibake detected") }
        $map = Get-ResourceMap $file.FullName; $maps[$file.Directory.Name] = $map
        $isBaseFile = ($file.Directory.Name -ceq 'values')
        foreach ($key in $base.Keys) {
            if (-not $map.ContainsKey($key)) { $problems.Add("$($file.Directory.Name): missing $key"); continue }
            $val = $map[$key]
            $sig = if ($val -and $val.IndexOf('%') -ge 0) { Get-FormatSignature $val } else { '' }
            if (-not $isBaseFile -and ($baseSigs[$key] -cne $sig)) { $problems.Add("$($file.Directory.Name): argument signature differs for $key") }
        }
        foreach ($key in $map.Keys) { if (-not $base.ContainsKey($key)) { $problems.Add("$($file.Directory.Name): extra $key") } }
    }
    if (-not $PSBoundParameters.ContainsKey('ResourceRoot')) {
        $repoRoot = [System.IO.Path]::GetFullPath((Join-Path $PSScriptRoot '../..'))
        $allowedRoot = [System.IO.Path]::GetFullPath($ResourceRoot).TrimEnd('\','/') + [System.IO.Path]::DirectorySeparatorChar
        $cmp = if ($env:OS -eq 'Windows_NT') { [System.StringComparison]::OrdinalIgnoreCase } else { [System.StringComparison]::Ordinal }
        $excludedDirs = [System.Collections.Generic.HashSet[string]]::new([System.StringComparer]::OrdinalIgnoreCase)
        foreach ($ex in @($script:AgentDocManifest.ExcludedDirectories + @('.build','.swiftpm','DerivedData'))) { $null = $excludedDirs.Add([string]$ex) }
        $stack = [System.Collections.Generic.Stack[string]]::new()
        foreach ($dir in @('app','core','feature','shared')) {
            $rootDir = Join-Path $repoRoot $dir
            if (Test-Path -LiteralPath $rootDir -PathType Container) { $stack.Push($rootDir) }
        }
        while ($stack.Count -gt 0) {
            $cur = $stack.Pop()
            foreach ($strPath in [System.IO.Directory]::EnumerateFiles($cur, 'strings.xml')) {
                if ([System.IO.Path]::GetFileName($strPath) -cne 'strings.xml') { continue }
                $full = [System.IO.Path]::GetFullPath($strPath)
                if (-not $full.StartsWith($allowedRoot, $cmp)) {
                    $problems.Add("Rogue strings.xml outside core/common: $(Get-AgentRelativePath $repoRoot $full)")
                }
            }
            foreach ($sub in [System.IO.Directory]::EnumerateDirectories($cur)) {
                $name = [System.IO.Path]::GetFileName($sub)
                if ($excludedDirs.Contains($name)) { continue }
                if (([System.IO.File]::GetAttributes($sub) -band [System.IO.FileAttributes]::ReparsePoint) -ne 0) { continue }
                $stack.Push($sub)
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
