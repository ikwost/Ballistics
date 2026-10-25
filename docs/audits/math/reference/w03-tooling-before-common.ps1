# Shared, side-effect-free helpers. Compatible with Windows PowerShell 5.1 and pwsh.
$script:AgentDocManifest = Import-PowerShellDataFile (Join-Path $PSScriptRoot 'documentation.psd1')
function Get-AgentRoot { [System.IO.Path]::GetFullPath((Join-Path $PSScriptRoot '../..')) }
function Read-AgentText([string]$Path) {
    [System.IO.File]::ReadAllText($Path, [System.Text.UTF8Encoding]::new($false, $true))
}
function Write-AgentText([string]$Path, [string]$Text) {
    [System.IO.File]::WriteAllText($Path, $Text, [System.Text.UTF8Encoding]::new($false))
}
function Get-AgentRelativePath([string]$Root, [string]$Path) {
    $base = [System.IO.Path]::GetFullPath($Root).TrimEnd('/','\') + [System.IO.Path]::DirectorySeparatorChar
    $full = [System.IO.Path]::GetFullPath($Path)
    $comparison = if ($env:OS -eq 'Windows_NT') { [System.StringComparison]::OrdinalIgnoreCase } else { [System.StringComparison]::Ordinal }
    if (-not $full.StartsWith($base, $comparison)) { throw "Path outside root: $Path" }
    $full.Substring($base.Length).Replace('\','/')
}
function Get-AgentFiles([string]$Directory, [string[]]$Extensions) {
    if (-not (Test-Path -LiteralPath $Directory -PathType Container)) { return }
    foreach ($item in Get-ChildItem -LiteralPath $Directory -Force) {
        if ($item.PSIsContainer) {
            if ($item.Name -notin $script:AgentDocManifest.ExcludedDirectories -and
                -not ($item.Attributes -band [System.IO.FileAttributes]::ReparsePoint)) {
                Get-AgentFiles $item.FullName $Extensions
            }
        } elseif ($item.Extension -in $Extensions) { $item }
    }
}
function Get-ProjectDocuments([string]$Root = (Get-AgentRoot)) {
    $manifest = Import-PowerShellDataFile (Join-Path $PSScriptRoot 'documentation.psd1')
    $files = @(Get-ChildItem -LiteralPath $Root -File -Force | Where-Object { $_.Extension -in $manifest.Extensions })
    foreach ($dir in $manifest.Roots) { $files += @(Get-AgentFiles (Join-Path $Root $dir) $manifest.Extensions) }
    $files | Sort-Object FullName -Unique
}
function Test-TextHygiene([string]$Path) {
    $bytes = [System.IO.File]::ReadAllBytes($Path)
    if (($bytes.Length -ge 3 -and $bytes[0] -eq 239 -and $bytes[1] -eq 187 -and $bytes[2] -eq 191) -or
        ($bytes.Length -ge 2 -and (($bytes[0] -eq 255 -and $bytes[1] -eq 254) -or ($bytes[0] -eq 254 -and $bytes[1] -eq 255)))) {
        'Byte order mark is not allowed'
    }
    try { $body = Read-AgentText $Path } catch { 'Invalid UTF-8'; return }
    if ($body -match '[\x00-\x08\x0B\x0C\x0E-\x1F]') { 'Unexpected control character' }
    if ($body -match '\u00C3[\u0080-\u00FF]|\u00C2[\u0080-\u00FF]|\u00E2\u20AC|\u00E2\u201D|\uFFFD') { 'Possible mojibake' }
    $fence = ''; $length = 0
    foreach ($line in ($body -split '\r?\n')) {
        if ($line -match '^\s*(`{3,}|~{3,})(.*)$') {
            $marker = $matches[1]; $tail = $matches[2]
            if (-not $fence) { $fence = $marker.Substring(0,1); $length = $marker.Length }
            elseif ($marker.StartsWith($fence) -and $marker.Length -ge $length -and -not $tail.Trim()) { $fence = '' }
        }
    }
    if ($fence) { 'Unclosed fenced code block' }
}
function Get-MarkdownTargets([string]$Text) {
    # Frontmatter is metadata, not a Markdown link source.
    if ($Text -match '\A---\r?\n') {
        $lines = $Text -split '\r?\n'
        for ($i = 1; $i -lt $lines.Length; $i++) {
            if ($lines[$i] -eq '---') { $Text = ($lines[($i+1)..($lines.Length-1)] -join "`n"); break }
        }
    }
    $Text = Remove-MarkdownFencedContent $Text
    # The closing bracket matcher also sees an outer link around an image badge.
    $pattern = '\]\((?<target><[^>]+>|(?:\\.|[^()\s]|\([^()]*\))+)(?:\s+"[^"]*")?\)'
    foreach ($match in [regex]::Matches($Text, $pattern)) {
        $match.Groups['target'].Value.Trim('<','>')
    }
    foreach ($match in [regex]::Matches($Text, '(?m)^\s*\[(?!\^)[^\]]+\]:\s*<?([^\s>]+)>?')) { $match.Groups[1].Value }
    foreach ($match in [regex]::Matches($Text, '(?<![\w/])@((?:\.agents|docs|scripts|core|feature|app)/[\w./-]+)')) { 'repo:' + $match.Groups[1].Value }
    foreach ($match in [regex]::Matches($Text, '`((?:\.{1,2}/|\.agents/|docs/|scripts/|core/|feature/|app/)[^`\s<>*]+\.(?:md|txt|ps1|kt|xml|toml|kts))`')) {
        $target = $match.Groups[1].Value
        if ($target -match '^\.{1,2}/') { $target } else { 'repo:' + $target }
    }
}
function Remove-MarkdownFencedContent([string]$Text) {
    $lines = [System.Collections.Generic.List[string]]::new()
    $fence = ''; $length = 0
    foreach ($line in ($Text -split '\r?\n')) {
        if ($line -match '^\s*(`{3,}|~{3,})(.*)$') {
            $marker = $matches[1]; $tail = $matches[2]
            if (-not $fence) { $fence = $marker.Substring(0,1); $length = $marker.Length }
            elseif ($marker.StartsWith($fence) -and $marker.Length -ge $length -and -not $tail.Trim()) { $fence = '' }
            continue
        }
        if (-not $fence) { $lines.Add($line) }
    }
    $lines -join [Environment]::NewLine
}
function Get-MarkdownAnchors([string]$Text) {
    $seen = @{}; $fence = ''; $length = 0
    foreach ($line in ($Text -split '\r?\n')) {
        if ($line -match '^\s*(`{3,}|~{3,})(.*)$') {
            $marker = $matches[1]; $tail = $matches[2]
            if (-not $fence) { $fence = $marker.Substring(0,1); $length = $marker.Length }
            elseif ($marker.StartsWith($fence) -and $marker.Length -ge $length -and -not $tail.Trim()) { $fence = '' }
            continue
        }
        if ($fence) { continue }
        if ($line -match '^\s{0,3}#{1,6}\s+(.+?)\s*#*\s*$') {
            $heading = $matches[1] -replace '\[([^\]]+)\]\([^)]+\)', '$1'
            $slug = ($heading.ToLowerInvariant() -replace '<[^>]+>', '' -replace '[^\p{L}\p{N}\p{M}\s_-]', '' -replace '\s', '-')
            if ($seen.ContainsKey($slug)) { $seen[$slug]++; "$slug-$($seen[$slug])" }
            else { $seen[$slug] = 0; $slug }
        }
        foreach ($anchor in [regex]::Matches($line, '(?:id|name)=["'']([^"'']+)["'']')) { $anchor.Groups[1].Value }
    }
}
function Test-DocumentTarget([string]$Document, [string]$Target, [string]$Root) {
    if ($Target -match '^(https?|mailto|app)://|^mailto:') { return }
    if ($Target -match '^file:') { return "Nonportable file URL: $Target" }
    $fromRoot = $Target.StartsWith('repo:')
    if ($fromRoot) { $Target = $Target.Substring(5) }
    $parts = $Target -split '#', 2
    $relative = [uri]::UnescapeDataString($parts[0]).Replace('\','/')
    $base = if ($fromRoot) { $Root } elseif ($relative.StartsWith('/')) { Join-Path $Root $script:AgentDocManifest.OkfBundleRoot } else { Split-Path $Document -Parent }
    if (-not $fromRoot -and $relative.StartsWith('/')) { $relative = $relative.TrimStart('/') }
    $path = if (-not $relative) { $Document } else { [System.IO.Path]::GetFullPath((Join-Path $base $relative)) }
    try { $null = Get-AgentRelativePath $Root $path } catch { return "Reference outside repository: $Target" }
    if (-not (Test-Path -LiteralPath $path)) { return "Missing reference: $Target" }
    if ($parts.Length -eq 2 -and $parts[1]) {
        $anchor = [uri]::UnescapeDataString($parts[1])
        if ($anchor -match '^L(\d+)(?:-L(\d+))?$') {
            $first = [int]$matches[1]; $last = if ($matches[2]) { [int]$matches[2] } else { $first }
            $count = (Read-AgentText $path) -split '\r?\n'
            if ($first -lt 1 -or $last -lt $first -or $last -gt $count.Length) { "Invalid line anchor: $Target" }
        } elseif ([System.IO.Path]::GetExtension($path) -in @('.md','.txt')) {
            if ($anchor -cnotin @(Get-MarkdownAnchors (Read-AgentText $path))) { "Missing heading anchor: $Target" }
        } else { "Unsupported local anchor: $Target" }
    }
}
function Get-FormatSignature([string]$Text) {
    $index = 0; $previous = 0; $signature = @()
    $pattern = '%(?:(\d+)\$)?([-#+ 0,(<]*)(\d*)(?:\.(\d+))?([tT][a-zA-Z]|[a-zA-Z%])'
    foreach ($m in [regex]::Matches($Text, $pattern)) {
        $kind = $m.Groups[5].Value
        if ($kind -in @('%','n')) { continue }
        if ($m.Groups[1].Success) { $argument = [int]$m.Groups[1].Value }
        elseif ($m.Groups[2].Value.Contains('<')) { if ($previous -eq 0) { throw 'Relative format argument has no predecessor' }; $argument = $previous }
        else { $index++; $argument = $index }
        if ($argument -lt 1) { throw 'Format indices start at 1' }
        $previous = $argument
        $signature += "$argument`:$kind"
    }
    ($signature | Sort-Object -CaseSensitive) -join '|'
}
function Get-ResourceMap([string]$Path) {
    [xml]$xml = Read-AgentText $Path
    $map = @{}
    foreach ($node in $xml.resources.string) {
        $key = $node.GetAttribute('name')
        if ($map.ContainsKey($key)) { throw "Duplicate string: $key in $Path" }
        $map[$key] = $node.InnerText
    }
    return ,$map
}
function Test-AgentAppRegistry([string]$Agents, [string]$Build, [string]$Manifest, [string]$Paths, [string]$Navigation) {
    # Narrow check for the documented Android entry points; no Kotlin or YAML execution.
    $issues = [System.Collections.Generic.List[string]]::new()
    $package = [regex]::Match($Agents, '(?m)^package_name:\s*"([^"]+)"').Groups[1].Value
    $activity = [regex]::Match($Agents, '(?m)^main_activity:\s*"([^"]+)"').Groups[1].Value
    $authority = [regex]::Match($Agents, '(?m)^file_provider_authority:\s*"([^"]+)"').Groups[1].Value
    $specAuthority = [regex]::Match($Agents, '(?m)^  authority:\s*"([^"]+)"').Groups[1].Value
    $appId = [regex]::Match($Build, '(?m)^\s*applicationId\s*=\s*"([^"]+)"').Groups[1].Value
    $namespace = [regex]::Match($Build, '(?m)^\s*namespace\s*=\s*"([^"]+)"').Groups[1].Value
    if (-not $package -or $package -cne $appId -or $package -cne $namespace) { $issues.Add('AGENTS package_name differs from app applicationId/namespace') }
    if (-not $activity -or $activity -cne ($package + '.MainActivity')) { $issues.Add('AGENTS main_activity differs from app MainActivity') }
    try { [xml]$manifestXml = $Manifest; [xml]$pathsXml = $Paths }
    catch { $issues.Add("Invalid Android manifest or FileProvider paths XML: $_"); return $issues }
    $androidNs = 'http://schemas.android.com/apk/res/android'
    $main = @($manifestXml.SelectNodes('/manifest/application/activity') | Where-Object { $_.GetAttribute('name', $androidNs) -eq '.MainActivity' })
    if ($main.Count -ne 1 -or $activity -cne ($appId + '.MainActivity')) { $issues.Add('AGENTS main_activity is not the manifest activity') }
    else {
        $mainFilter = @($main[0].SelectNodes('intent-filter') | Where-Object {
            @($_.SelectNodes('action') | ForEach-Object { $_.GetAttribute('name', $androidNs) }) -contains 'android.intent.action.MAIN'
        })
        $viewFilter = @($main[0].SelectNodes('intent-filter') | Where-Object {
            @($_.SelectNodes('action') | ForEach-Object { $_.GetAttribute('name', $androidNs) }) -contains 'android.intent.action.VIEW'
        })
        if ($mainFilter.Count -ne 1 -or @($mainFilter[0].SelectNodes('category') | ForEach-Object { $_.GetAttribute('name', $androidNs) }) -notcontains 'android.intent.category.LAUNCHER') {
            $issues.Add('Manifest MainActivity launcher filter differs from AGENTS launch intent')
        }
        if ($viewFilter.Count -ne 1 -or @($viewFilter[0].SelectNodes('data') | ForEach-Object { $_.GetAttribute('scheme', $androidNs) }) -notcontains 'app' -or
            @($viewFilter[0].SelectNodes('category') | ForEach-Object { $_.GetAttribute('name', $androidNs) }) -notcontains 'android.intent.category.BROWSABLE' -or
            @($viewFilter[0].SelectNodes('category') | ForEach-Object { $_.GetAttribute('name', $androidNs) }) -notcontains 'android.intent.category.DEFAULT') {
            $issues.Add('Manifest MainActivity VIEW filter does not accept app scheme')
        }
    }
    $provider = @($manifestXml.SelectNodes('/manifest/application/provider') | Where-Object { $_.GetAttribute('name', $androidNs) -eq 'androidx.core.content.FileProvider' })
    $manifestAuthority = if ($provider.Count -eq 1) { $provider[0].GetAttribute('authorities', $androidNs).Replace('${applicationId}', $appId) } else { '' }
    if (-not $authority -or $authority -cne $specAuthority -or $authority -cne $manifestAuthority) { $issues.Add('AGENTS FileProvider authority differs from manifest/app ID') }
    if ($provider.Count -ne 1 -or @($provider[0].SelectNodes('meta-data') | Where-Object { $_.GetAttribute('name', $androidNs) -eq 'android.support.FILE_PROVIDER_PATHS' -and $_.GetAttribute('resource', $androidNs) -eq '@xml/file_paths' }).Count -ne 1) {
        $issues.Add('Manifest FileProvider does not reference file_paths XML')
    }
    $pathEntries = @([regex]::Matches($Agents, '(?ms)^    - path_name:\s*"([^"]+)"\r?\n\s*relative_dir:\s*"([^"]+)"'))
    if ($pathEntries.Count -eq 0) { $issues.Add('AGENTS has no FileProvider path entries') }
    $xmlPaths = @($pathsXml.SelectNodes('/paths/*'))
    if ($pathEntries.Count -ne $xmlPaths.Count) {
        $issues.Add('AGENTS FileProvider path count differs from file_paths XML')
    }
    $seenAliases = [System.Collections.Generic.HashSet[string]]::new([System.StringComparer]::Ordinal)
    $xmlAliases = [System.Collections.Generic.HashSet[string]]::new([System.StringComparer]::Ordinal)
    foreach ($xmlPath in $xmlPaths) {
        if (-not $xmlAliases.Add($xmlPath.GetAttribute('name'))) { $issues.Add("Duplicate FileProvider XML alias: $($xmlPath.GetAttribute('name'))") }
    }
    foreach ($entry in $pathEntries) {
        $name = $entry.Groups[1].Value; $dir = $entry.Groups[2].Value.Replace('\\','/')
        if (-not $seenAliases.Add($name)) { $issues.Add("Duplicate AGENTS FileProvider alias: $name") }
        $kind = ''; $expectedPath = ''
        if ($dir.StartsWith('cache/')) { $kind = 'cache-path'; $expectedPath = $dir.Substring(6).Trim('/') }
        elseif ($dir.StartsWith('external-files/')) { $kind = 'external-files-path'; $expectedPath = $dir.Substring(15).Trim('/') }
        else { $issues.Add("Unsupported FileProvider root in AGENTS: $dir"); continue }
        if (-not $expectedPath) { $expectedPath = '.' }
        $matches = @($xmlPaths | Where-Object { $_.LocalName -eq $kind -and $_.GetAttribute('name') -ceq $name -and $_.GetAttribute('path').Trim('/') -ceq $expectedPath })
        if ($matches.Count -ne 1) { $issues.Add("FileProvider alias/root mismatch: $name") }
    }
    foreach ($xmlPath in $xmlPaths) {
        if (-not $seenAliases.Contains($xmlPath.GetAttribute('name'))) { $issues.Add("Undocumented FileProvider XML alias: $($xmlPath.GetAttribute('name'))") }
    }
    $resolver = [regex]::Match($Navigation, '(?s)fun fromIntentOrNull\(.*?return when \{(?<body>.*?)\r?\n\s*else\s*->\s*null\s*\r?\n\s*\}')
    $branches = @()
    if ($resolver.Success) {
        foreach ($line in ($resolver.Groups['body'].Value -split '\r?\n')) {
            $branchText = $line.Trim()
            if (-not $branchText -or $branchText.StartsWith('//')) { continue }
            $branch = [regex]::Match($branchText, '^(?<predicate>.+?)\s*->\s*(?<target>[A-Za-z][A-Za-z0-9]*)(?:\(\))?$')
            if (-not $branch.Success -or $branch.Groups['predicate'].Value -notmatch '^data\.contains\("[^"]+"\)(?:\s*\|\|\s*data\.contains\("[^"]+"\))*$') {
                $issues.Add("Unsupported deep-link resolver branch: $branchText"); continue
            }
            $branches += $branch
        }
    }
    $links = @([regex]::Matches($Agents, '(?ms)^  - id:\s*"intent_deeplink_[^"]+"\r?\n.*?(?=^  - id:|^file_provider_spec:)'))
    if ($links.Count -eq 0 -or $branches.Count -eq 0) { $issues.Add('Missing documented deep links or resolver branches') }
    foreach ($link in $links) {
        $block = $link.Value
        $uri = [regex]::Match($block, '(?m)^    data_uri:\s*"([^"]+)"').Groups[1].Value
        $dest = [regex]::Match($block, '(?m)^    target_route:\s*"AppDestinations\.([^"]+)"').Groups[1].Value
        $component = [regex]::Match($block, '(?m)^    component:\s*"([^"]+)"').Groups[1].Value
        $action = [regex]::Match($block, '(?m)^    action:\s*"([^"]+)"').Groups[1].Value
        if (-not $uri.StartsWith('app://') -or $component -cne ($appId + '/.MainActivity') -or $action -cne 'android.intent.action.VIEW' -or -not $dest) {
            $issues.Add("Malformed documented deep link: $uri"); continue
        }
        $resolved = ''
        foreach ($branch in $branches) {
            $needles = @([regex]::Matches($branch.Groups['predicate'].Value, 'contains\("([^"]+)"\)') | ForEach-Object { $_.Groups[1].Value })
            if (@($needles | Where-Object { $uri.Contains($_) }).Count -gt 0) { $resolved = $branch.Groups['target'].Value; break }
        }
        if ($resolved -cne $dest) { $issues.Add("Deep link route mismatch: $uri expects $dest; resolver returns $resolved") }
    }
    return $issues
}
function Resolve-AgentDevice([string]$Device) {
    if (-not $Device) { $Device = $env:ANDROID_SERIAL }
    $output = & adb devices 2>&1
    if ($LASTEXITCODE -ne 0) { throw "adb devices failed: $output" }
    $connected = @($output | ForEach-Object { if ($_ -match '^([^\s]+)\s+device\s*$') { $matches[1] } })
    if ($Device) { if ($Device -notin $connected) { throw "Device unavailable or unauthorized: $Device" }; return $Device }
    if ($connected.Count -ne 1) { throw 'Specify -Device or ANDROID_SERIAL when device count is not one' }
    $connected[0]
}
function ConvertTo-AgentUiNode($Node, [string]$Engine) {
    if ($Engine -eq 'Adb') {
        return [pscustomobject]@{ text=$Node.GetAttribute('text'); contentDesc=$Node.GetAttribute('content-desc'); resourceId=$Node.GetAttribute('resource-id'); bounds=$Node.GetAttribute('bounds'); enabled=$Node.GetAttribute('enabled'); engine=$Engine }
    }
    $desc = $Node.contentDesc; if (-not $desc) { $desc = $Node.'content-desc' }
    $enabled = 'unknown'; if ($null -ne $Node.enabled) { $enabled = [string]$Node.enabled }
    $bounds = if ($Node.bounds -is [array]) { '[' + ($Node.bounds -join ',') + ']' } else { [string]$Node.bounds }
    [pscustomobject]@{ text=[string]$Node.text; contentDesc=[string]$desc; resourceId=[string]$Node.resourceId; bounds=$bounds; enabled=$enabled; engine=$Engine }
}
function Get-AgentBoundsCenter([string]$Bounds) {
    $coords = @([regex]::Matches($Bounds, '-?\d+') | ForEach-Object { [int]$_.Value })
    if ($coords.Count -ne 4 -or $coords[2] -le $coords[0] -or $coords[3] -le $coords[1]) { throw "Invalid bounds: $Bounds" }
    @([int](($coords[0]+$coords[2])/2), [int](($coords[1]+$coords[3])/2))
}
function Get-AgentTestPlan([string]$Root, [string]$Module, [string]$TestClass, [string]$Kind) {
    if ($TestClass -notmatch '^[\w.$*?#]+$') { throw 'Use a class/method selector without shell characters or whitespace' }
    # A package or method name must not make a wildcard-only class look targeted.
    # Named test classes use the usual capitalized JVM type convention; allow a
    # trailing class wildcard and a method filter, but never an all-class glob.
    $classSelector = ($TestClass -split '#', 2)[0]
    $selectorParts = @($classSelector -split '\.')
    if ($Kind -eq 'unit' -and $selectorParts.Count -gt 1 -and
        $selectorParts[-2] -cmatch '^[A-Z_$][\w$]*[?*\w$]*$' -and
        $selectorParts[-1] -cnotmatch '^[A-Z_$]') {
        $classSelector = $selectorParts[-2]
    } else { $classSelector = $selectorParts[-1] }
    if ($classSelector -cnotmatch '^[A-Z_$][\w$]*[?*\w$]*$') {
        throw 'Select a named, capitalized test class; wildcard-only/all-class selectors are prohibited'
    }
    if ($Kind -eq 'unit' -and $TestClass.Contains('#')) {
        throw 'Unit method selectors use ClassName.method; #method is for instrumentation'
    }
    $sourceSet = if ($Kind -eq 'instrumentation') { 'androidTest' } else { 'test' }
    if (-not $Module) {
        $short = ($TestClass -split '\.')[-1]
        $candidates = @()
        foreach ($dir in @('app','core','feature')) {
            $candidates += @(Get-AgentFiles (Join-Path $Root $dir) @('.kt') | Where-Object { $_.BaseName -eq $short -and $_.FullName -match "[/\\]src[/\\]$sourceSet[/\\]" })
        }
        if ($candidates.Count -ne 1) { throw "Test class discovery found $($candidates.Count) candidates; specify -Module and an exact class" }
        $relative = Get-AgentRelativePath $Root $candidates[0].FullName
        $Module = ':' + (($relative -split '/src/')[0]).Replace('/',':')
    }
    if (-not $Module.StartsWith(':')) { $Module = ':' + $Module }
    if ($Module -notmatch '^:[a-zA-Z0-9_-]+(?::[a-zA-Z0-9_-]+)*$') { throw 'Invalid module path' }
    $modulePath = Join-Path $Root $Module.TrimStart(':').Replace(':','/')
    if (-not (Test-Path -LiteralPath (Join-Path $modulePath 'build.gradle.kts'))) { throw "Module does not exist: $Module" }
    if ($Kind -eq 'instrumentation') {
        if ($TestClass -notmatch '^\w+(?:\.\w+)+(?:#\w+)?$') { throw 'Instrumentation requires a fully qualified test class' }
        $task = "${Module}:connectedDebugAndroidTest"
        $arguments = @($task,"-Pandroid.testInstrumentationRunnerArguments.class=$TestClass",'-q')
    } else { $task = "${Module}:testDebugUnitTest"; $arguments = @($task,'--tests',$TestClass,'-q') }
    [pscustomobject]@{ Module=$Module; Kind=$Kind; Task=$task; Arguments=$arguments }
}
function Get-AgentArtemisArguments([string]$Mode, [string]$Task, [string]$Profile, [string]$Device) {
    $arguments = @('-m','artemis')
    switch ($Mode) {
        'Doctor' { return $arguments + @('doctor') }
        'UI' { return $arguments + @('ui') }
        'Task' {
            if (-not $Task -or -not $Device -or $Profile -notin @('flash','pro')) { throw 'Task, device and a supported ARTEMIS profile are required' }
            return $arguments + @('run',$Task,'--profile',$Profile,'--device-serial',$Device)
        }
        default { throw "Unknown ARTEMIS mode: $Mode" }
    }
}
function Get-AgentGradleInvocation([string]$Root, [string[]]$Arguments, [bool]$WindowsHost = ($env:OS -eq 'Windows_NT')) {
    $wrapper = if ($WindowsHost) { Join-Path $Root 'gradlew.bat' } else { Join-Path $Root 'gradlew' }
    if (-not (Test-Path -LiteralPath $wrapper -PathType Leaf)) { throw "Gradle wrapper missing: $wrapper" }
    # The Unix wrapper is tracked as a regular non-executable file; invoke its shell.
    if ($WindowsHost) { [pscustomobject]@{ Executable=$wrapper; Arguments=$Arguments } }
    else { [pscustomobject]@{ Executable='sh'; Arguments=(@($wrapper)+$Arguments) } }
}
function Get-AgentArtemisInterpreter([string]$Directory) {
    $relative = if ($env:OS -eq 'Windows_NT') { '.venv/Scripts/python.exe' } else { '.venv/bin/python' }
    $interpreter = Join-Path $Directory $relative
    if (-not (Test-Path -LiteralPath $interpreter -PathType Leaf)) {
        throw 'An existing ARTEMIS .venv is required. Provision dependencies separately; this runner never installs or synchronizes them.'
    }
    $interpreter
}
