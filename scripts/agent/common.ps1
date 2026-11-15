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
    $manifest = $script:AgentDocManifest
    $files = @(Get-ChildItem -LiteralPath $Root -File -Force | Where-Object { $_.Extension -in $manifest.Extensions })
    foreach ($dir in $manifest.Roots) { $files += @(Get-AgentFiles (Join-Path $Root $dir) $manifest.Extensions) }
    $files | Sort-Object FullName -Unique
}
function Test-TextHygiene([string]$Path, $DecodedBody = $null) {
    $bytes = [System.IO.File]::ReadAllBytes($Path)
    $hasUtf8Bom = ($bytes.Length -ge 3 -and $bytes[0] -eq 239 -and $bytes[1] -eq 187 -and $bytes[2] -eq 191)
    if ($hasUtf8Bom -or
        ($bytes.Length -ge 2 -and (($bytes[0] -eq 255 -and $bytes[1] -eq 254) -or ($bytes[0] -eq 254 -and $bytes[1] -eq 255)))) {
        'Byte order mark is not allowed'
    }
    $offset = if ($hasUtf8Bom) { 3 } else { 0 }
    try { $body = ([System.Text.UTF8Encoding]::new($false, $true)).GetString($bytes, $offset, $bytes.Length - $offset) } catch { 'Invalid UTF-8'; return }
    if ($DecodedBody -is [ref]) { $DecodedBody.Value = $body }
    if ($body -match '[\x00-\x08\x0B\x0C\x0E-\x1F]') { 'Unexpected control character' }
    if ($body -match '\u00C3[\u0080-\u00FF]|\u00C2[\u0080-\u00FF]|\u00E2\u20AC|\u00E2\u201D|\uFFFD') { 'Possible mojibake' }
    if ([IO.Path]::GetExtension($Path) -ine '.md') { return }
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
function Test-DocumentTarget([string]$Document, [string]$Target, [string]$Root, [hashtable]$SourceContexts = @{}) {
    if ($Target -match '^(https?|mailto|app)://|^mailto:') { return }
    if ($Target -match '^file:') { return "Nonportable file URL: $Target" }
    $label = if ($Target.Length -gt 256) { $Target.Substring(0,256) + '...' } else { $Target }
    try {
        if ($Target -match '%(?![0-9a-fA-F]{2})') { return "Invalid local reference encoding: $label" }
        $fromRoot = $Target.StartsWith('repo:')
        $local = if ($fromRoot) { $Target.Substring(5) } else { $Target }
        $parts = $local -split '#', 2
        $relative = [uri]::UnescapeDataString($parts[0]).Replace('\','/')
        $anchor = if ($parts.Length -eq 2) { [uri]::UnescapeDataString($parts[1]) } else { '' }
        if (($relative + $anchor) -match '[\x00-\x1F\x7F]' -or $relative -match '[<>"|?*]') { return "Invalid local reference characters: $label" }
        if ($relative.StartsWith('//')) { return "Unsupported UNC/device reference: $label" }
        $driveAbsolute = $relative -match '^[a-zA-Z]:/'
        if ($relative -match ':' -and (-not $driveAbsolute -or $relative.Substring(2).Contains(':'))) { return "Unsupported local path syntax: $label" }
        if ($fromRoot -and ($driveAbsolute -or $relative.StartsWith('/'))) { return "repo reference must be workspace-relative: $label" }
        $rootPath = [IO.Path]::GetFullPath($Root).TrimEnd('/','\')
        $nativeAbsolute = $driveAbsolute
        if ([IO.Path]::DirectorySeparatorChar -eq '/') {
            if ($driveAbsolute) { return "Unsupported nonnative drive reference: $label" }
            # Otherwise a leading slash retains OKF bundle-root semantics.
            $nativeAbsolute = $relative.StartsWith($rootPath + '/', [StringComparison]::Ordinal)
        }
        # Context changes only a relative link's parent. Empty/self-anchor links
        # still read the physical snapshot, never the current logical index.
        $documentParent = Split-Path $Document -Parent
        $documentRelative = Get-AgentRelativePath $Root $Document
        if ($documentRelative -cin @($SourceContexts.Keys)) {
            $documentParent = Split-Path (Join-Path $Root $SourceContexts[$documentRelative]) -Parent
        }
        $base = if ($fromRoot) { $Root } elseif ($relative.StartsWith('/') -and -not $nativeAbsolute) { Join-Path $Root $script:AgentDocManifest.OkfBundleRoot } else { $documentParent }
        if (-not $nativeAbsolute -and $relative.StartsWith('/')) { $relative = $relative.TrimStart('/') }
        $path = if (-not $relative) { [IO.Path]::GetFullPath($Document) } elseif ($nativeAbsolute) { [IO.Path]::GetFullPath($relative) } else { [IO.Path]::GetFullPath((Join-Path $base $relative)) }
        try { $contained = Get-AgentRelativePath $Root $path } catch { return "Reference outside repository: $label" }
        # Check ancestry only after lexical containment, before existence or anchor reads.
        $cursor = $rootPath
        foreach ($segment in @('') + @($contained -split '/')) {
            if ($segment) { $cursor = Join-Path $cursor $segment }
            $item = Get-Item -LiteralPath $cursor -Force -ErrorAction SilentlyContinue
            if ($null -ne $item -and ($item.Attributes -band [IO.FileAttributes]::ReparsePoint)) { return "Reparse reference refused: $label" }
        }
        if (-not (Test-Path -LiteralPath $path)) { return "Missing reference: $label" }
        if ($anchor) {
            if ($anchor -match '^L(\d+)(?:-L(\d+))?$') {
                $first = [int]$matches[1]; $last = if ($matches[2]) { [int]$matches[2] } else { $first }
                $count = (Read-AgentText $path) -split '\r?\n'
                if ($first -lt 1 -or $last -lt $first -or $last -gt $count.Length) { "Invalid line anchor: $label" }
            } elseif ([IO.Path]::GetExtension($path) -in @('.md','.txt')) {
                if ($anchor -cnotin @(Get-MarkdownAnchors (Read-AgentText $path))) { "Missing heading anchor: $label" }
            } else { "Unsupported local anchor: $label" }
        }
    } catch { "Invalid local reference: $label" }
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
    # Deliberately recognize only this raw-string function envelope and one-line
    # literal branches. Do not interpret executable Kotlin predicates or normalize URIs.
    $functions = @([regex]::Matches($Navigation, '(?m)^    fun fromIntentOrNull\b[^\r\n]*\r?\n(?:[^\r\n]*\r?\n)*?    \}\r?$'))
    $resolver = if ($functions.Count -eq 1) {
        [regex]::Match($functions[0].Value, '\A    fun fromIntentOrNull\(intent: Intent\?\): NavKey\? \{\s+val data = intent\?\.dataString \?: return null\s+return when \(data\) \{(?<body>[^{}]*)\}\s+\}\z')
    } else { $null }
    $routes = [System.Collections.Generic.Dictionary[string,string]]::new([System.StringComparer]::Ordinal)
    $expectedTokens = [ordered]@{
        ballistics = 'BallisticTable'; target = 'TargetAnalysis'; timer = 'ShotTimer'; shottimer = 'ShotTimer'
        hitfactor = 'HitFactor()'; scoring = 'HitFactor()'; sniper = 'SniperMode'; favorites = 'Favorites'
        profiles = 'Favorites'; settings = 'Settings'; match = 'MatchManagement'; matches = 'MatchManagement'
    }
    $expectedRoutes = [System.Collections.Generic.Dictionary[string,string]]::new([System.StringComparer]::Ordinal)
    foreach ($token in $expectedTokens.Keys) {
        foreach ($suffix in @('', '/')) { $expectedRoutes.Add("app://$token$suffix", $expectedTokens[$token]) }
    }
    if ($null -eq $resolver -or -not $resolver.Success) {
        $issues.Add('Unsupported deep-link resolver function: expected raw dataString and complete-string when (data)')
    } else {
        $fallbackSeen = $false
        foreach ($line in ($resolver.Groups['body'].Value -split '\r?\n')) {
            $branchText = $line.Trim()
            if (-not $branchText) { continue }
            if ($branchText -ceq 'else -> null' -and -not $fallbackSeen) { $fallbackSeen = $true; continue }
            $branch = [regex]::Match($branchText, '^(?<literals>"app://[a-z]+/?"(?:\s*,\s*"app://[a-z]+/?")*)\s*->\s*(?<target>[A-Za-z][A-Za-z0-9]*(?:\(\))?)$')
            if ($fallbackSeen -or -not $branch.Success) {
                $issues.Add("Unsupported deep-link resolver branch: $branchText"); continue
            }
            foreach ($literal in [regex]::Matches($branch.Groups['literals'].Value, '"([^"]+)"')) {
                $uri = $literal.Groups[1].Value
                if ($routes.ContainsKey($uri)) { $issues.Add("Duplicate deep-link resolver literal: $uri"); continue }
                $routes.Add($uri, $branch.Groups['target'].Value)
            }
        }
        if (-not $fallbackSeen) { $issues.Add('Missing deep-link resolver null fallback') }
    }
    foreach ($uri in $expectedRoutes.Keys) {
        if (-not $routes.ContainsKey($uri) -or $routes[$uri] -cne $expectedRoutes[$uri]) {
            $issues.Add("Deep link route mismatch: $uri expects $($expectedRoutes[$uri]); resolver returns $($routes[$uri])")
        }
    }
    foreach ($uri in $routes.Keys) {
        if (-not $expectedRoutes.ContainsKey($uri)) { $issues.Add("Unexpected deep-link resolver literal: $uri") }
    }
    $links = @([regex]::Matches($Agents, '(?ms)^  - id:\s*"intent_deeplink_[^"]+"\r?\n.*?(?=^  - id:|^file_provider_spec:)'))
    if ($links.Count -eq 0 -or $routes.Count -eq 0) { $issues.Add('Missing documented deep links or resolver branches') }
    foreach ($link in $links) {
        $block = $link.Value
        $uri = [regex]::Match($block, '(?m)^    data_uri:\s*"([^"]+)"').Groups[1].Value
        $dest = [regex]::Match($block, '(?m)^    target_route:\s*"AppDestinations\.([^"]+)"').Groups[1].Value
        $component = [regex]::Match($block, '(?m)^    component:\s*"([^"]+)"').Groups[1].Value
        $action = [regex]::Match($block, '(?m)^    action:\s*"([^"]+)"').Groups[1].Value
        if (-not $uri.StartsWith('app://') -or $component -cne ($appId + '/.MainActivity') -or $action -cne 'android.intent.action.VIEW' -or -not $dest) {
            $issues.Add("Malformed documented deep link: $uri"); continue
        }
        $resolved = if ($routes.ContainsKey($uri)) { $routes[$uri] -replace '\(\)$', '' } else { '' }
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
function Resolve-AgentTestInitScript([string]$Root, [string]$InitScript) {
    $workspace = Resolve-Path -LiteralPath $Root -ErrorAction Stop
    if ($workspace.Provider.Name -ne 'FileSystem') { throw 'Workspace must use FileSystem' }
    $candidate = if ([System.IO.Path]::IsPathRooted($InitScript) -or $InitScript -match '^[^\\/]+:') {
        $InitScript
    } else { Join-Path $workspace.ProviderPath $InitScript }
    $resolved = Resolve-Path -LiteralPath $candidate -ErrorAction Stop
    if ($resolved.Provider.Name -ne 'FileSystem') { throw 'InitScript must use FileSystem' }
    $item = Get-Item -LiteralPath $resolved.ProviderPath -ErrorAction Stop
    if ($item.PSIsContainer) { throw 'InitScript must be an existing file' }
    $workspacePath = [System.IO.Path]::GetFullPath($workspace.ProviderPath).TrimEnd('\','/')
    $absolute = [System.IO.Path]::GetFullPath($item.FullName)
    $comparison = if ($env:OS -eq 'Windows_NT') { [System.StringComparison]::OrdinalIgnoreCase } else { [System.StringComparison]::Ordinal }
    if (-not $absolute.StartsWith($workspacePath + [System.IO.Path]::DirectorySeparatorChar, $comparison)) {
        throw 'InitScript must remain inside the workspace'
    }
    # Reject links/junctions, including ancestors, rather than accepting an escape
    # through a lexically workspace-contained path.
    $cursor = $item
    while ($null -ne $cursor) {
        if (($cursor.Attributes -band [System.IO.FileAttributes]::ReparsePoint) -ne 0) {
            throw 'InitScript path must not traverse links or junctions'
        }
        if ($cursor.FullName.Equals($workspacePath, $comparison)) { break }
        $cursor = if ($cursor -is [System.IO.FileInfo]) { $cursor.Directory } else { $cursor.Parent }
    }
    $absolute
}
function Get-AgentTestPlan([string]$Root, [string]$Module, [string]$TestClass, [string]$Kind,
    [string]$InitScript = '', [bool]$NoConfigurationCache = $false) {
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
    if ($InitScript) { $arguments += @('--init-script', (Resolve-AgentTestInitScript $Root $InitScript)) }
    if ($NoConfigurationCache) { $arguments += '--no-configuration-cache' }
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

# Internal registered evidence resolver. It grants no text-hygiene exception.
function Resolve-SafeAgentFilePath([string]$Root,[string]$Relative,[switch]$ExactCase) {
    if ($Relative -notmatch '^[A-Za-z0-9_.-]+(?:/[A-Za-z0-9_.-]+)*$' -or @($Relative.Split('/') | Where-Object { $_ -in @('.','..') }).Count) { throw "Unsafe resolution path: $Relative" }
    $full=[IO.Path]::GetFullPath((Join-Path $Root $Relative))
    $null=Get-AgentRelativePath $Root $full
    $cursor=[IO.DirectoryInfo]::new($Root)
    if (-not $cursor.Exists) { throw "Resolution root missing: $Root" }
    if ($cursor.Attributes -band [IO.FileAttributes]::ReparsePoint) { throw 'Resolution root is a reparse point' }
    $caseDrift=$false
    foreach ($part in $Relative.Split('/')) {
        if ($cursor -isnot [IO.DirectoryInfo]) { throw "Resolution path is not a directory: $Relative" }
        $entries=$cursor.GetFileSystemInfos($part)
        if ($entries.Count -ne 1) { throw "Resolution path not found: $Relative" }
        $cursor=$entries[0]
        if ($cursor.Attributes -band [IO.FileAttributes]::ReparsePoint) { throw "Resolution reparse point: $Relative" }
        if ($ExactCase -and $cursor.Name -cne $part) { $caseDrift=$true }
    }
    if ($cursor -is [IO.DirectoryInfo]) { throw "Resolution expected a file: $Relative" }
    if ($caseDrift) { throw "Favorites metadata path case drift: $Relative" }
    $full
}
function Get-NativeResolutionPath([string]$Root,[string]$Relative) {
    Resolve-SafeAgentFilePath $Root $Relative
}
function Get-NativeResolutionSha([byte[]]$Bytes) {
    $sha=[Security.Cryptography.SHA256]::Create()
    try { ([BitConverter]::ToString($sha.ComputeHash($Bytes))).Replace('-','') } finally { $sha.Dispose() }
}
function Test-NativeLogResolution([string]$Root,[hashtable]$Registration,[hashtable]$MetadataView = @{}) {
    $zip=$null; $file=$null
    try {
        $manifestPath=Get-NativeResolutionPath $Root $Registration.Manifest
        $manifestBytes=[IO.File]::ReadAllBytes($manifestPath)
        if ((Get-NativeResolutionSha $manifestBytes) -cne $Registration.Sha256) { throw 'Resolution manifest hash mismatch' }
        if ($manifestBytes.Length -ge 3 -and $manifestBytes[0] -eq 239 -and $manifestBytes[1] -eq 187 -and $manifestBytes[2] -eq 191) { throw 'Resolution manifest BOM is forbidden' }
        $utf8=[Text.UTF8Encoding]::new($false,$true)
        $m=$utf8.GetString($manifestBytes) | ConvertFrom-Json
        $conversion='strict UTF-16LE after exactly two BOM bytes -> UTF-8 without BOM; preserve every character'
        if ($m.schemaVersion -ne 1 -or $m.conversion -cne $conversion -or -not $m.provenance) { throw 'Unsupported resolution contract' }
        if ($m.sourceManifestSha256 -cne $Registration.SourceManifestSha256) { throw 'Registered source manifest pin mismatch' }
        if (@($m.artifacts).Count -ne $Registration.ArtifactCount -or @($m.views).Count -ne $Registration.ViewCount) { throw 'Registered resolution count mismatch' }
        $archivePath=Get-NativeResolutionPath $Root $m.archivePath
        if ((Get-NativeResolutionSha ([IO.File]::ReadAllBytes($archivePath))) -cne $m.archiveSha256) { throw 'Archive hash mismatch' }
        Add-Type -AssemblyName System.IO.Compression
        $file=[IO.File]::OpenRead($archivePath)
        $zip=[IO.Compression.ZipArchive]::new($file,[IO.Compression.ZipArchiveMode]::Read)
        $entries=@{}; $raw=@{}; $artifacts=@{}; $views=@{}; $aliases=@{}
        foreach ($e in $zip.Entries) {
            if ($e.FullName -notmatch '^[A-Za-z0-9_-][A-Za-z0-9_.-]*$' -or $e.FullName -in @('.','..')) { throw 'Unsafe archive entry' }
            if (($e.ExternalAttributes -shr 16 -band 61440) -eq 40960) { throw 'Archive symlink entry is forbidden' }
            if ($entries.ContainsKey($e.FullName)) { throw 'Duplicate archive entry' }
            $entries[$e.FullName]=$e
        }
        if ($entries.Count -ne $Registration.ArtifactCount) { throw 'Unexpected archive inventory count' }
        foreach ($a in $m.artifacts) {
            if ($artifacts.ContainsKey($a.path) -or -not $entries.ContainsKey($a.path)) { throw 'Duplicate or missing artifact entry' }
            if ($entries[$a.path].FullName -cne $a.path) { throw 'Archive entry case differs from exact inventory' }
            if ($a.sha256 -cnotmatch '^[A-F0-9]{64}$' -or $a.bytes -lt 0 -or $entries[$a.path].Length -ne $a.bytes) { throw 'Invalid artifact size or pin' }
            $stream=$entries[$a.path].Open(); $memory=[IO.MemoryStream]::new()
            try { $stream.CopyTo($memory); $bytes=$memory.ToArray() } finally { $stream.Dispose(); $memory.Dispose() }
            if ((Get-NativeResolutionSha $bytes) -cne $a.sha256) { throw 'Raw artifact hash mismatch' }
            $artifacts[$a.path]=$a; $raw[$a.path]=$bytes
        }
        if ($artifacts.Count -ne $entries.Count -or -not $raw.ContainsKey($m.sourceManifestEntry)) { throw 'Incomplete archive inventory' }
        if ($artifacts[$m.sourceManifestEntry].sha256 -cne $m.sourceManifestSha256) { throw 'Archived source manifest hash mismatch' }
        $source=$utf8.GetString($raw[$m.sourceManifestEntry]) | ConvertFrom-Json
        if (@($source).Count -ne ($artifacts.Count-1)) { throw 'Source manifest inventory count mismatch' }
        $sourceNames=@{}
        foreach ($a in $source) {
            if ($sourceNames.ContainsKey($a.path) -or $a.path -eq $m.sourceManifestEntry -or -not $artifacts.ContainsKey($a.path)) { throw 'Source manifest duplicate or unexpected entry' }
            $pin=$artifacts[$a.path]
            if ($pin.bytes -ne $a.bytes -or $pin.sha256 -cne $a.sha256) { throw 'Source manifest raw pin mismatch' }
            $sourceNames[$a.path]=$true
        }
        $utf16=[Text.UnicodeEncoding]::new($false,$false,$true)
        foreach ($v in $m.views) {
            if ($views.ContainsKey($v.archiveEntry) -or $aliases.ContainsKey($v.livePath) -or -not $raw.ContainsKey($v.archiveEntry) -or $v.archiveEntry -eq $m.sourceManifestEntry) { throw 'Duplicate or invalid view alias' }
            $expectedLogical=$m.originalRoot+'/'+$v.archiveEntry
            if ($v.originalLogicalPath -cne $expectedLogical -or $v.livePath -cne $expectedLogical -or $v.originalEncoding -cne 'UTF-16LE with FFFE BOM') { throw 'View logical path or encoding mismatch' }
            $bytes=$raw[$v.archiveEntry]; $pin=$artifacts[$v.archiveEntry]
            if ($v.originalBytes -ne $pin.bytes -or $v.originalSha256 -cne $pin.sha256) { throw 'View original pin mismatch' }
            if ($bytes.Length -lt 2 -or $bytes[0] -ne 255 -or $bytes[1] -ne 254 -or ($bytes.Length % 2)) { throw 'View requires complete UTF-16LE BOM capture' }
            $expected=$utf8.GetBytes($utf16.GetString($bytes,2,$bytes.Length-2))
            $livePath=Get-NativeResolutionPath $Root $v.livePath
            $actual=[IO.File]::ReadAllBytes($livePath)
            if ($actual.Length -ne $v.liveBytes -or (Get-NativeResolutionSha $actual) -cne $v.liveSha256) { throw 'Live view pin mismatch' }
            if ([Convert]::ToBase64String($expected) -cne [Convert]::ToBase64String($actual)) { throw 'Live view is not exact strict reconstruction' }
            $views[$v.archiveEntry]=$true; $aliases[$v.livePath]=$true
        }
        # All original entries outside the registered views, including the manifest, remain byte-identical.
        foreach ($a in $m.artifacts) {
            if ($views.ContainsKey($a.path)) { continue }
            # Only a successfully reconstructed, separately registered report may qualify.
            if ($MetadataView.Count -and $MetadataView.ParentManifest -ceq $Registration.Manifest -and
                $MetadataView.ParentSha256 -ceq $Registration.Sha256 -and
                $MetadataView.ArchiveEntry -ceq $a.path -and $a.path -ceq 'execution-report.md' -and
                $MetadataView.LivePath -ceq ($m.originalRoot+'/'+$a.path) -and
                $MetadataView.RawSha256 -ceq $a.sha256 -and $MetadataView.RawBytes -eq $a.bytes) { continue }
            $livePath=Get-NativeResolutionPath $Root ($m.originalRoot+'/'+$a.path)
            $actual=[IO.File]::ReadAllBytes($livePath)
            if ($actual.Length -ne $a.bytes -or (Get-NativeResolutionSha $actual) -cne $a.sha256) { throw 'Unconverted original artifact changed' }
        }
    } catch { "Native log resolution: $($_.Exception.Message)" }
    finally { if ($zip) { $zip.Dispose() }; if ($file) { $file.Dispose() } }
}

# Returns qualification only after exact registered parent binding and independent reconstruction.
function Test-NativeMetadataView([string]$Root,[hashtable]$Registration,[hashtable[]]$Parents) {
    $zip=$null; $file=$null; $qualified=@{}; $problems=@()
    try {
        $utf8=[Text.UTF8Encoding]::new($false,$true)
        $manifestPath=Get-NativeResolutionPath $Root $Registration.Manifest
        $manifestBytes=[IO.File]::ReadAllBytes($manifestPath)
        if ((Get-NativeResolutionSha $manifestBytes) -cne $Registration.Sha256) { throw 'Metadata manifest hash mismatch' }
        if (@(Test-TextHygiene $manifestPath).Count) { throw 'Metadata manifest encoding or hygiene failure' }
        $m=$utf8.GetString($manifestBytes) | ConvertFrom-Json
        if ($m.schemaVersion -ne 1 -or $m.transform -cne 'UTF-8 prefix bytes + byte-exact archived body' -or -not $m.provenance -or @($m.views).Count -ne 1) { throw 'Unsupported metadata-view contract or count' }
        $parentsMatched=@($Parents | Where-Object { $_.Manifest -ceq $Registration.ParentManifest -and $_.Sha256 -ceq $Registration.ParentSha256 })
        if ($parentsMatched.Count -ne 1 -or $m.parentManifest -cne $Registration.ParentManifest -or $m.parentManifestSha256 -cne $Registration.ParentSha256) { throw 'Metadata view is not bound to exactly one registered parent' }
        $parentBytes=[IO.File]::ReadAllBytes((Get-NativeResolutionPath $Root $m.parentManifest))
        if ((Get-NativeResolutionSha $parentBytes) -cne $m.parentManifestSha256) { throw 'Parent manifest hash mismatch' }
        $p=$utf8.GetString($parentBytes) | ConvertFrom-Json
        if ($m.archivePath -cne $Registration.ArchivePath -or $m.archiveSha256 -cne $Registration.ArchiveSha256 -or
            $m.archivePath -cne $p.archivePath -or $m.archiveSha256 -cne $p.archiveSha256 -or
            $m.sourceManifestSha256 -cne $Registration.SourceManifestSha256 -or $m.sourceManifestSha256 -cne $p.sourceManifestSha256 -or
            $m.sourceManifestSha256 -cne $parentsMatched[0].SourceManifestSha256) { throw 'Archive or source-manifest binding mismatch' }
        $v=@($m.views)[0]
        if ($v.archiveEntry -cne 'execution-report.md' -or $v.archiveEntry -cne $Registration.ArchiveEntry -or
            $v.livePath -cne $Registration.LivePath -or $v.livePath -cne ($p.originalRoot+'/'+$v.archiveEntry) -or
            $v.prefixPath -cne $Registration.PrefixPath -or $v.archiveEntry -ceq $p.sourceManifestEntry -or
            @($p.views | Where-Object { $_.archiveEntry -ceq $v.archiveEntry }).Count) { throw 'Invalid metadata report alias or prefix path' }
        $records=@($p.artifacts | Where-Object { $_.path -ceq $v.archiveEntry })
        if ($records.Count -ne 1 -or $v.rawBytes -ne $Registration.RawBytes -or $v.rawSha256 -cne $Registration.RawSha256 -or
            $v.rawBytes -ne $records[0].bytes -or $v.rawSha256 -cne $records[0].sha256) { throw 'Metadata raw report record mismatch' }
        foreach ($pin in @($v.rawSha256,$v.prefixSha256,$v.liveSha256)) { if ($pin -cnotmatch '^[A-F0-9]{64}$') { throw 'Invalid metadata byte pin' } }
        $archivePath=Get-NativeResolutionPath $Root $m.archivePath
        if ((Get-NativeResolutionSha ([IO.File]::ReadAllBytes($archivePath))) -cne $m.archiveSha256) { throw 'Metadata archive hash mismatch' }
        Add-Type -AssemblyName System.IO.Compression
        $file=[IO.File]::OpenRead($archivePath); $zip=[IO.Compression.ZipArchive]::new($file,[IO.Compression.ZipArchiveMode]::Read)
        $entries=@($zip.Entries | Where-Object { $_.FullName -ceq $v.archiveEntry })
        if ($entries.Count -ne 1) { throw 'Metadata archive report entry missing or duplicated' }
        $stream=$entries[0].Open(); $memory=[IO.MemoryStream]::new()
        try { $stream.CopyTo($memory); $raw=$memory.ToArray() } finally { $stream.Dispose(); $memory.Dispose() }
        if ($raw.Length -ne $v.rawBytes -or (Get-NativeResolutionSha $raw) -cne $v.rawSha256) { throw 'Metadata archived body pin mismatch' }
        $prefixPath=Get-NativeResolutionPath $Root $v.prefixPath
        $livePath=Get-NativeResolutionPath $Root $v.livePath
        foreach ($path in @($prefixPath,$livePath)) { if (@(Test-TextHygiene $path).Count) { throw 'Metadata prefix or live UTF-8/BOM/hygiene failure' } }
        $prefix=[IO.File]::ReadAllBytes($prefixPath); $live=[IO.File]::ReadAllBytes($livePath)
        $null=$utf8.GetString($prefix); $null=$utf8.GetString($raw); $null=$utf8.GetString($live)
        if ($prefix.Length -ne $v.prefixBytes -or (Get-NativeResolutionSha $prefix) -cne $v.prefixSha256 -or
            $live.Length -ne $v.liveBytes -or (Get-NativeResolutionSha $live) -cne $v.liveSha256) { throw 'Metadata prefix or live pin mismatch' }
        $expected=[byte[]]($prefix+$raw)
        if ([Convert]::ToBase64String($expected) -cne [Convert]::ToBase64String($live)) { throw 'Metadata view is not byte-exact prefix plus archived body' }
        $qualified=@{ParentManifest=$Registration.ParentManifest;ParentSha256=$Registration.ParentSha256;ArchiveEntry=$v.archiveEntry;LivePath=$v.livePath;RawSha256=$v.rawSha256;RawBytes=$v.rawBytes}
    } catch { $problems=@("Native metadata view: $($_.Exception.Message)") }
    finally { if ($zip) { $zip.Dispose() }; if ($file) { $file.Dispose() } }
    [pscustomobject]@{ Problems=$problems; Qualification=$qualified }
}
function Test-NativeMetadataRegistrations([string]$Root,[hashtable[]]$Registrations,[hashtable[]]$Parents) {
    if (@($Registrations).Count -ne 1) {
        return [pscustomobject]@{Problems=@('Native metadata view: exactly one separate registration is required');Qualification=@{}}
    }
    Test-NativeMetadataView $Root $Registrations[0] $Parents
}

# Standalone Favorites GREEN historical view; never shares H01 qualification.
function Get-FavoritesMetadataPath([string]$Root,[string]$Relative) {
    Resolve-SafeAgentFilePath $Root $Relative -ExactCase
}
function Assert-FavoritesMetadataFields($Object,[string[]]$Names) {
    $actual=@($Object.PSObject.Properties.Name)
    if ($actual.Count -ne $Names.Count -or @($actual | Where-Object { $_ -cnotin $Names }).Count) { throw 'Unexpected Favorites metadata contract fields' }
}
function Read-FavoritesMetadataBytes([string]$Root,[string]$Relative) {
    $path=Get-FavoritesMetadataPath $Root $Relative
    if (@(Test-TextHygiene $path).Count) { throw "Favorites metadata UTF-8/BOM/hygiene failure: $Relative" }
    [byte[]]$bytes=[IO.File]::ReadAllBytes($path)
    $null=([Text.UTF8Encoding]::new($false,$true)).GetString($bytes)
    ,$bytes
}
function Test-FavoritesMetadataRegistrations([string]$Root,[hashtable[]]$Registrations) {
    $qualified=@{}; $problems=@()
    try {
        if (@($Registrations).Count -ne 1) { throw 'Exactly one separate Favorites metadata registration is required' }
        $r=$Registrations[0]; $utf8=[Text.UTF8Encoding]::new($false,$true)
        foreach ($pin in @($r.Sha256,$r.SourceManifestSha256,$r.RawSha256)) { if ($pin -cnotmatch '^[A-F0-9]{64}$') { throw 'Invalid registered Favorites pin' } }
        $manifestBytes=Read-FavoritesMetadataBytes $Root $r.Manifest
        if ((Get-NativeResolutionSha $manifestBytes) -cne $r.Sha256) { throw 'Favorites metadata manifest hash mismatch' }
        $m=$utf8.GetString($manifestBytes) | ConvertFrom-Json
        Assert-FavoritesMetadataFields $m @('schemaVersion','transform','provenance','sourceManifest','sourceManifestSha256','sourceArtifactCount','sourceReportRecord','views')
        if ($m.schemaVersion -ne 1 -or $m.transform -cne 'UTF-8 prefix bytes + byte-exact original snapshot body' -or
            $m.provenance -isnot [string] -or -not $m.provenance.Trim() -or @($m.views).Count -ne 1) { throw 'Unsupported Favorites metadata contract or view count' }
        if ($r.SourceArtifactCount -ne 95 -or $m.sourceArtifactCount -ne 95 -or
            $m.sourceManifest -cne $r.SourceManifest -or $m.sourceManifestSha256 -cne $r.SourceManifestSha256 -or
            $r.SourceManifest -cne ($r.SourceRoot+'/green-review-packet.json')) { throw 'Favorites source binding or count mismatch' }
        $sourceBytes=Read-FavoritesMetadataBytes $Root $r.SourceManifest
        if ((Get-NativeResolutionSha $sourceBytes) -cne $r.SourceManifestSha256) { throw 'Favorites original source manifest hash mismatch' }
        $source=$utf8.GetString($sourceBytes) | ConvertFrom-Json
        if (@($source.artifacts).Count -ne 95) { throw 'Favorites source artifact count mismatch' }
        $seen=@{}; $report=@()
        foreach ($record in $source.artifacts) {
            Assert-FavoritesMetadataFields $record @('path','sha256')
            if ($record.path -isnot [string] -or $record.path -cnotmatch ('^'+[regex]::Escape($r.SourceRoot)+'/[A-Za-z0-9_-][A-Za-z0-9_.-]*$') -or
                $record.path -ceq $r.SourceManifest -or $seen.ContainsKey($record.path) -or $record.sha256 -cnotmatch '^[a-f0-9]{64}$') { throw 'Duplicate, unsafe or unbound Favorites source record' }
            $seen[$record.path]=$true
            if ($record.path -ceq $r.LivePath) { $report+= $record }
        }
        $v=@($m.views)[0]
        Assert-FavoritesMetadataFields $v @('rawSnapshotPath','rawBytes','rawSha256','prefixPath','prefixBytes','prefixSha256','livePath','liveBytes','liveSha256')
        Assert-FavoritesMetadataFields $m.sourceReportRecord @('path','sha256')
        if ($r.LivePath -cne ($r.SourceRoot+'/repair-report.md') -or $v.livePath -cne $r.LivePath -or
            $v.rawSnapshotPath -cne $r.RawSnapshotPath -or $v.prefixPath -cne $r.PrefixPath -or
            $report.Count -ne 1 -or $m.sourceReportRecord.path -cne $report[0].path -or
            $m.sourceReportRecord.sha256 -cne $report[0].sha256 -or $report[0].sha256.ToUpperInvariant() -cne $r.RawSha256 -or
            $v.rawBytes -ne $r.RawBytes -or $v.rawSha256 -cne $r.RawSha256 -or $r.RawBytes -lt 1) { throw 'Favorites exact original report record or alias mismatch' }
        $paths=@($r.Manifest,$r.SourceManifest,$v.rawSnapshotPath,$v.prefixPath,$v.livePath)
        if (@($paths | Sort-Object -Unique).Count -ne 5) { throw 'Favorites paths must be distinct' }
        foreach ($pin in @($v.rawSha256,$v.prefixSha256,$v.liveSha256)) { if ($pin -cnotmatch '^[A-F0-9]{64}$') { throw 'Invalid Favorites view pin' } }
        $raw=Read-FavoritesMetadataBytes $Root $v.rawSnapshotPath
        $prefix=Read-FavoritesMetadataBytes $Root $v.prefixPath
        $live=Read-FavoritesMetadataBytes $Root $v.livePath
        if ($raw.Length -ne $v.rawBytes -or (Get-NativeResolutionSha $raw) -cne $v.rawSha256 -or
            $prefix.Length -ne $v.prefixBytes -or $v.prefixBytes -lt 1 -or (Get-NativeResolutionSha $prefix) -cne $v.prefixSha256 -or
            $live.Length -ne $v.liveBytes -or (Get-NativeResolutionSha $live) -cne $v.liveSha256) { throw 'Favorites snapshot, prefix or live byte pin mismatch' }
        $expected=[byte[]]($prefix+$raw)
        if ([Convert]::ToBase64String($expected) -cne [Convert]::ToBase64String($live)) { throw 'Favorites view is not byte-exact prefix plus original snapshot' }
        foreach ($record in $source.artifacts) {
            if ($record.path -ceq $r.LivePath) { continue }
            $other=[IO.File]::ReadAllBytes((Get-FavoritesMetadataPath $Root $record.path))
            if ((Get-NativeResolutionSha $other).ToLowerInvariant() -cne $record.sha256) { throw 'Favorites unchanged original artifact changed' }
        }
        $qualified=@{SourceManifest=$r.SourceManifest;SourceManifestSha256=$r.SourceManifestSha256;LivePath=$r.LivePath;RawSnapshotPath=$v.rawSnapshotPath;RawBytes=$v.rawBytes;RawSha256=$v.rawSha256}
    } catch { $problems=@("Favorites metadata view: $($_.Exception.Message)") }
    [pscustomobject]@{Problems=$problems;Qualification=$qualified}
}

# Independent historical discovery-index identity. No hygiene or freshness exemption.
function Assert-FrozenIndexFields($Object,[string[]]$Names) {
    if ($Object -is [hashtable]) { $actual=@($Object.Keys) }
    elseif ($Object -is [pscustomobject]) { $actual=@($Object.PSObject.Properties.Name) }
    else { throw 'Frozen index contract requires an object' }
    if ($actual.Count -ne $Names.Count -or @($actual | Where-Object { $_ -cnotin $Names }).Count) { throw 'Unexpected frozen index contract fields' }
}
function Assert-FrozenIndexInteger($Value) {
    if (($Value -isnot [int] -and $Value -isnot [long]) -or $Value -lt 0) { throw 'Frozen index requires a nonnegative integer' }
}
function Assert-FrozenIndexString($Value) {
    if ($Value -isnot [string] -or -not $Value.Trim()) { throw 'Frozen index requires a nonblank string' }
}
function Read-FrozenIndexBytes([string]$Root,[string]$Relative) {
    # The exact-case safe resolver checks the root and each referenced component.
    $path=Get-FavoritesMetadataPath $Root $Relative
    [byte[]]$bytes=[IO.File]::ReadAllBytes($path)
    if (($bytes.Length -ge 3 -and $bytes[0] -eq 239 -and $bytes[1] -eq 187 -and $bytes[2] -eq 191) -or
        ($bytes.Length -ge 2 -and (($bytes[0] -eq 255 -and $bytes[1] -eq 254) -or ($bytes[0] -eq 254 -and $bytes[1] -eq 255)))) { throw 'Frozen index BOM is forbidden' }
    $null=([Text.UTF8Encoding]::new($false,$true)).GetString($bytes)
    ,$bytes
}
function ConvertFrom-FrozenIndexJson([byte[]]$Bytes) {
    $text=([Text.UTF8Encoding]::new($false,$true)).GetString($Bytes)
    # ConvertFrom-Json on older hosts may overwrite repeated keys. Reject them first,
    # including case collisions and escaped spellings, in every object scope.
    $stack=[Collections.Generic.List[object]]::new()
    $tokens=[regex]::Matches($text,'"(?:\\.|[^"\\])*"|[{}\[\]:,]|[^\s{}\[\]:,]+')
    for ($i=0;$i -lt $tokens.Count;$i++) {
        $token=$tokens[$i].Value
        if ($token -eq '{') { $stack.Add(@{}) }
        elseif ($token -eq '[') { $stack.Add($null) }
        elseif ($token -in @('}',']')) { if ($stack.Count) { $stack.RemoveAt($stack.Count-1) } }
        elseif ($token.StartsWith('"') -and $i+1 -lt $tokens.Count -and $tokens[$i+1].Value -eq ':') {
            if (-not $stack.Count -or $null -eq $stack[$stack.Count-1]) { throw 'Invalid frozen index JSON key scope' }
            $key=if ($token.Contains('\')) { @(('['+$token+']' | ConvertFrom-Json))[0] } else { $token.Substring(1,$token.Length-2) }
            $scope=$stack[$stack.Count-1]
            if ($scope.ContainsKey($key)) { throw 'Duplicate frozen index JSON key' }
            $scope[$key]=$true
        }
    }
    $text | ConvertFrom-Json
}
function Test-TargetFrozenDiscoveryIndexRegistration([string]$Root,[hashtable[]]$Registrations) {
    $qualified=@{};$problems=@()
    try {
        if (@($Registrations).Count -ne 1) { throw 'Exactly one frozen discovery index registration is required' }
        $r=$Registrations[0]
        Assert-FrozenIndexFields $r @('Manifest','Sha256','SourceManifest','SourceManifestSha256','SourceManifestBytes','SourceSidecar','SourceSidecarSha256','SourceSidecarBytes','SourceRoot','SourceArtifactCount','RawSnapshotPath','RawBytes','RawSha256','LivePath','LiveBytes','LiveSha256')
        foreach ($key in @('SourceManifestBytes','SourceSidecarBytes','SourceArtifactCount','RawBytes','LiveBytes')) { Assert-FrozenIndexInteger $r[$key] }
        foreach ($key in @('Manifest','SourceManifest','SourceSidecar','SourceRoot','RawSnapshotPath','LivePath')) { Assert-FrozenIndexString $r[$key] }
        foreach ($key in @('Sha256','SourceManifestSha256','SourceSidecarSha256','RawSha256','LiveSha256')) {
            Assert-FrozenIndexString $r[$key]
            if ($r[$key] -cnotmatch '^[A-F0-9]{64}$') { throw 'Invalid registered frozen index pin' }
        }
        if ($r.SourceArtifactCount -ne 24 -or $r.SourceRoot -cnotmatch '^[A-Za-z0-9_.-]+(?:/[A-Za-z0-9_.-]+)*$' -or
            @($r.SourceRoot.Split('/') | Where-Object { $_ -in @('.','..') }).Count -or
            $r.SourceManifest -cne ($r.SourceRoot+'/review-packet.json') -or
            $r.SourceSidecar -cne ($r.SourceRoot+'/packet-sha256.txt') -or $r.LivePath -cne ($r.SourceRoot+'/index.md')) { throw 'Frozen index source root, logical index or count mismatch' }
        $paths=@($r.Manifest,$r.SourceManifest,$r.SourceSidecar,$r.RawSnapshotPath,$r.LivePath)
        if (@($paths | Sort-Object -Unique).Count -ne 5 -or $r.RawSnapshotPath.StartsWith($r.SourceRoot+'/',[StringComparison]::OrdinalIgnoreCase)) { throw 'Frozen index paths must be distinct and snapshot outside source root' }
        $manifestBytes=Read-FrozenIndexBytes $Root $r.Manifest
        if ((Get-NativeResolutionSha $manifestBytes) -cne $r.Sha256) { throw 'Frozen index manifest hash mismatch' }
        $m=ConvertFrom-FrozenIndexJson $manifestBytes
        Assert-FrozenIndexFields $m @('schemaVersion','transform','provenance','sourceManifest','sourceManifestSha256','sourceManifestBytes','sourceSidecar','sourceSidecarSha256','sourceSidecarBytes','sourceRoot','sourceArtifactCount','sourceIndexRecord','views')
        Assert-FrozenIndexInteger $m.schemaVersion
        Assert-FrozenIndexString $m.provenance
        if ($m.schemaVersion -ne 1 -or $m.transform -isnot [string] -or $m.transform -cne 'archived original index + current deterministic discovery view' -or $m.views -isnot [array] -or $m.views.Count -ne 1) { throw 'Unsupported frozen index transform or view count' }
        foreach ($key in @('sourceManifestBytes','sourceSidecarBytes','sourceArtifactCount')) { Assert-FrozenIndexInteger $m.$key }
        foreach ($pair in @(@('sourceManifest','SourceManifest'),@('sourceManifestSha256','SourceManifestSha256'),@('sourceSidecar','SourceSidecar'),@('sourceSidecarSha256','SourceSidecarSha256'),@('sourceRoot','SourceRoot'))) {
            Assert-FrozenIndexString $m.($pair[0])
            if ($m.($pair[0]) -cne $r[$pair[1]]) { throw 'Frozen index registered source binding mismatch' }
        }
        if ($m.sourceManifestBytes -ne $r.SourceManifestBytes -or $m.sourceSidecarBytes -ne $r.SourceSidecarBytes -or $m.sourceArtifactCount -ne 24) { throw 'Frozen index registered source size or count mismatch' }
        $sourceBytes=Read-FrozenIndexBytes $Root $r.SourceManifest
        $sidecarBytes=Read-FrozenIndexBytes $Root $r.SourceSidecar
        if ($sourceBytes.Length -ne $r.SourceManifestBytes -or (Get-NativeResolutionSha $sourceBytes) -cne $r.SourceManifestSha256 -or
            $sidecarBytes.Length -ne $r.SourceSidecarBytes -or (Get-NativeResolutionSha $sidecarBytes) -cne $r.SourceSidecarSha256 -or
            ([Text.Encoding]::UTF8.GetString($sidecarBytes)) -cne ($r.SourceManifestSha256+"`n")) { throw 'Frozen index original manifest or digest sidecar changed' }
        $source=ConvertFrom-FrozenIndexJson $sourceBytes
        Assert-FrozenIndexFields $source @('kind','created_utc','status','writer','reports','exclusions','exclusion_reason','artifacts')
        foreach ($key in @('kind','created_utc','status','writer','exclusion_reason')) { Assert-FrozenIndexString $source.$key }
        if ($source.status -cne 'INCOMPLETE' -or $source.writer -cne 'RELEASED' -or $source.artifacts -isnot [array] -or $source.artifacts.Count -ne 24 -or
            $source.reports -isnot [array] -or $source.exclusions -isnot [array] -or $source.exclusions.Count -ne 2 -or
            @($source.exclusions | Where-Object { $_ -isnot [string] -or $_ -cnotin @($r.SourceManifest,$r.SourceSidecar) }).Count -or
            @($source.exclusions | Sort-Object -Unique).Count -ne 2) { throw 'Frozen index original source contract or count mismatch' }
        $seen=@{};$index=@()
        foreach ($record in $source.artifacts) {
            Assert-FrozenIndexFields $record @('path','size','sha256')
            Assert-FrozenIndexString $record.path;Assert-FrozenIndexString $record.sha256;Assert-FrozenIndexInteger $record.size
            if (-not $record.path.StartsWith($r.SourceRoot+'/',[StringComparison]::Ordinal) -or $record.path -cin @($r.SourceManifest,$r.SourceSidecar) -or
                $record.sha256 -cnotmatch '^[A-F0-9]{64}$' -or $seen.ContainsKey($record.path)) { throw 'Duplicate, unsafe or unbound frozen index inventory path' }
            # Resolve even the aliased logical index to validate exact case and no reparses.
            $null=Get-FavoritesMetadataPath $Root $record.path
            $seen[$record.path]=$true
            if ($record.path -ceq $r.LivePath) { $index+= $record }
        }
        foreach ($report in $source.reports) { if ($report -isnot [string] -or -not $seen.ContainsKey($report) -or @($source.artifacts | Where-Object { $_.path -ceq $report }).Count -ne 1) { throw 'Frozen index original report not in exact inventory' } }
        Assert-FrozenIndexFields $m.sourceIndexRecord @('path','size','sha256')
        Assert-FrozenIndexString $m.sourceIndexRecord.path;Assert-FrozenIndexString $m.sourceIndexRecord.sha256;Assert-FrozenIndexInteger $m.sourceIndexRecord.size
        if ($index.Count -ne 1 -or $m.sourceIndexRecord.path -cne $r.LivePath -or $m.sourceIndexRecord.size -ne $index[0].size -or
            $m.sourceIndexRecord.sha256 -cne $index[0].sha256 -or $index[0].size -ne $r.RawBytes -or $index[0].sha256 -cne $r.RawSha256) { throw 'Frozen index original logical record mismatch' }
        $v=$m.views[0]
        Assert-FrozenIndexFields $v @('rawSnapshotPath','rawBytes','rawSha256','livePath','liveBytes','liveSha256')
        foreach ($key in @('rawBytes','liveBytes')) { Assert-FrozenIndexInteger $v.$key }
        foreach ($key in @('rawSnapshotPath','rawSha256','livePath','liveSha256')) { Assert-FrozenIndexString $v.$key }
        if ($v.rawSnapshotPath -cne $r.RawSnapshotPath -or $v.rawBytes -ne $r.RawBytes -or $v.rawSha256 -cne $r.RawSha256 -or
            $v.livePath -cne $r.LivePath -or $v.liveBytes -ne $r.LiveBytes -or $v.liveSha256 -cne $r.LiveSha256) { throw 'Frozen index exact snapshot or current-view binding mismatch' }
        $raw=Read-FrozenIndexBytes $Root $v.rawSnapshotPath;$live=Read-FrozenIndexBytes $Root $v.livePath
        if ($raw.Length -ne $v.rawBytes -or (Get-NativeResolutionSha $raw) -cne $v.rawSha256 -or
            $live.Length -ne $v.liveBytes -or (Get-NativeResolutionSha $live) -cne $v.liveSha256) { throw 'Frozen index snapshot or current-view byte pin mismatch' }
        foreach ($record in $source.artifacts) {
            if ($record.path -ceq $r.LivePath) { continue }
            $bytes=[IO.File]::ReadAllBytes((Get-FavoritesMetadataPath $Root $record.path))
            if ($bytes.Length -ne $record.size -or (Get-NativeResolutionSha $bytes) -cne $record.sha256) { throw 'Frozen index retained original artifact changed' }
        }
        # Qualification is assigned once, after every check (including the final retained artifact).
        $qualified=@{SourceManifest=$r.SourceManifest;SourceManifestSha256=$r.SourceManifestSha256;LivePath=$r.LivePath;RawSnapshotPath=$r.RawSnapshotPath;RawBytes=$r.RawBytes;RawSha256=$r.RawSha256}
    } catch { $qualified=@{};$problems=@("Frozen discovery index: $($_.Exception.Message)") }
    [pscustomobject]@{Problems=$problems;Qualification=$qualified}
}

# Separate collection and H04 contracts. These helpers never waive ordinary live gates.
function Assert-ArchivalPin($Pin) {
    Assert-FrozenIndexFields $Pin @('path','bytes','sha256')
    Assert-FrozenIndexString $Pin.path;Assert-FrozenIndexInteger $Pin.bytes;Assert-FrozenIndexString $Pin.sha256
    if($Pin.sha256 -cnotmatch '^[A-F0-9]{64}$'){throw 'Invalid archival pin'}
}
function Read-ArchivalPinnedBytes([string]$Root,$Pin,[switch]$Text) {
    Assert-ArchivalPin $Pin
    $path=Get-FavoritesMetadataPath $Root $Pin.path
    [byte[]]$bytes=[IO.File]::ReadAllBytes($path)
    if($Text){$null=Read-FrozenIndexBytes $Root $Pin.path}
    if($bytes.Length -ne $Pin.bytes -or (Get-NativeResolutionSha $bytes) -cne $Pin.sha256){throw "Archival bytes changed: $($Pin.path)"}
    ,$bytes
}
function Assert-ArchivalSamePin($A,$B) {
    Assert-ArchivalPin $A;Assert-ArchivalPin $B
    if($A.path -cne $B.path -or $A.bytes -ne $B.bytes -or $A.sha256 -cne $B.sha256){throw 'Archival container binding differs'}
}
# Separate exactly-one link-parent contract. It grants no historical byte alias,
# discovery-index exemption, text-hygiene exemption or target-file qualification.
function Test-DocumentSourceContexts([string]$Root,[hashtable[]]$Registrations) {
    $qualification=@{};$problems=@()
    try {
        if (@($Registrations).Count -ne 1) { throw 'Exactly one document source-context registration is required' }
        $r=$Registrations[0]
        Assert-FrozenIndexFields $r @('Manifest','Sha256')
        Assert-FrozenIndexString $r.Manifest;Assert-FrozenIndexString $r.Sha256
        if ($r.Sha256 -cnotmatch '^[A-F0-9]{64}$') { throw 'Invalid source-context registration hash' }
        $mb=Read-FrozenIndexBytes $Root $r.Manifest
        if ((Get-NativeResolutionSha $mb) -cne $r.Sha256) { throw 'Source-context manifest hash mismatch' }
        $m=ConvertFrom-FrozenIndexJson $mb
        Assert-FrozenIndexFields $m @('schemaVersion','transform','provenance','snapshot','originalLogicalPath','sourceContainer','sourceSidecar','sourceContract','sourceRecord')
        Assert-FrozenIndexInteger $m.schemaVersion
        Assert-FrozenIndexString $m.provenance
        $sourceRoot='docs/audits/math/reference/u06-saved-image-discard-reg-v1'
        if ($m.schemaVersion -ne 1 -or $m.transform -isnot [string] -or
            $m.transform -cne 'original relative link parent only; physical snapshot retained' -or
            $m.originalLogicalPath -isnot [string] -or $m.originalLogicalPath -cne 'docs/audits/math/reference/index.md' -or
            $m.sourceContract -isnot [string] -or $m.sourceContract -cne 'u06-saved-image-discard-reg-v1') { throw 'Unsupported source-context contract or logical path' }
        foreach ($pin in @($m.snapshot,$m.sourceContainer,$m.sourceSidecar,$m.sourceRecord)) { Assert-ArchivalPin $pin }
        if ($m.snapshot.path -cne ($sourceRoot+'/historical-reference-index.md.txt') -or
            $m.sourceContainer.path -cne ($sourceRoot+'/packet-manifest.json') -or
            $m.sourceSidecar.path -cne ($sourceRoot+'/packet-sha256.txt')) { throw 'Wrong source-context snapshot or container path' }
        Assert-ArchivalSamePin $m.snapshot $m.sourceRecord
        $null=Get-FavoritesMetadataPath $Root $m.originalLogicalPath
        $null=Read-ArchivalPinnedBytes $Root $m.snapshot -Text
        $cb=Read-ArchivalPinnedBytes $Root $m.sourceContainer -Text
        $sb=Read-ArchivalPinnedBytes $Root $m.sourceSidecar -Text
        if (([Text.Encoding]::UTF8.GetString($sb)) -cne ($m.sourceContainer.sha256+"  packet-manifest.json`n")) { throw 'Source-context digest sidecar binding mismatch' }
        $c=ConvertFrom-FrozenIndexJson $cb
        Assert-FrozenIndexFields $c @('contract','frozen_utc','native_exit','tests','passed','failed','product','files','external_at_freeze','exclusions')
        foreach ($key in @('contract','frozen_utc','product')) { Assert-FrozenIndexString $c.$key }
        foreach ($key in @('native_exit','tests','passed','failed')) { Assert-FrozenIndexInteger $c.$key }
        if ($c.contract -cne $m.sourceContract -or $c.files -isnot [array] -or $c.files.Count -ne 36 -or
            $c.external_at_freeze -isnot [array] -or $c.external_at_freeze.Count -ne 6 -or
            $c.exclusions -isnot [array] -or $c.exclusions.Count -ne 2 -or
            $c.exclusions[0] -cne 'packet-manifest.json' -or $c.exclusions[1] -cne 'packet-sha256.txt') { throw 'Source-context original container contract mismatch' }
        $seen=@{};$matching=@()
        foreach ($record in $c.files) {
            Assert-ArchivalPin $record
            if ($record.path -cnotmatch ('^'+[regex]::Escape($sourceRoot)+'/[A-Za-z0-9_-][A-Za-z0-9_.-]*$') -or
                $seen.ContainsKey($record.path)) { throw 'Unsafe, duplicate or case-drift source-context entry' }
            $seen[$record.path]=$true
            if ($record.path -ceq $m.snapshot.path) { $matching+=,$record }
        }
        foreach ($record in $c.external_at_freeze) {
            Assert-FrozenIndexFields $record @('path','sha256')
            Assert-FrozenIndexString $record.path;Assert-FrozenIndexString $record.sha256
            if ($record.path -cnotmatch '^[A-Za-z0-9_.-]+(?:/[A-Za-z0-9_.-]+)*$' -or
                @($record.path.Split('/') | Where-Object { $_ -in @('.','..') }).Count -or
                $record.sha256 -cnotmatch '^[A-F0-9]{64}$' -or $seen.ContainsKey($record.path)) { throw 'Invalid source-context external record' }
            $seen[$record.path]=$true
        }
        if ($matching.Count -ne 1) { throw 'Source-context snapshot entry missing or duplicate' }
        Assert-ArchivalSamePin $matching[0] $m.sourceRecord
        # Other historical entries are schema-checked, NOT asserted current-live.
        # Legitimate later test fixes and archived navigation remain independent.
        $qualification=@{};$qualification[$m.snapshot.path]=$m.originalLogicalPath
    } catch { $qualification=@{};$problems=@("Document source context: $($_.Exception.Message)") }
    [pscustomobject]@{Problems=$problems;Qualification=$qualification}
}
function Assert-ArchivalRecord($Record,[string]$SizeField='',[switch]$Lowercase) {
    $names=@('path','sha256');if($SizeField){$names+=,$SizeField}
    Assert-FrozenIndexFields $Record $names
    Assert-FrozenIndexString $Record.path;Assert-FrozenIndexString $Record.sha256
    $pattern=if($Lowercase){'^[a-f0-9]{64}$'}else{'^[A-F0-9]{64}$'}
    if($Record.sha256 -cnotmatch $pattern){throw 'Invalid historical record hash'}
    if($SizeField){Assert-FrozenIndexInteger $Record.$SizeField}
}
function Assert-ArchivalSameRecord($A,$B,[string]$SizeField='',[switch]$Lowercase) {
    Assert-ArchivalRecord $A $SizeField -Lowercase:$Lowercase;Assert-ArchivalRecord $B $SizeField -Lowercase:$Lowercase
    if($A.path -cne $B.path -or $A.sha256 -cne $B.sha256 -or ($SizeField -and $A.$SizeField -ne $B.$SizeField)){throw 'Historical record binding differs'}
}
function Test-TimerFrozenDiscoveryIndexes([string]$Root,[hashtable[]]$Registrations) {
    $base='docs/audits/math/reference';$v1=$base+'/timer-draft-wait-aware-reg-v1';$v2=$base+'/timer-draft-wait-aware-reg-v2';$supp=$base+'/timer-wait-aware-index-resolution-v1'
    $expected=@{
        'v1-root'=@(($v1+'/index.md'),($v1+'/review-manifest.json'),($supp+'/v1-index.original.snapshot'))
        'v1-protocol'=@(($v1+'/frozen-protocol/index.md'),($v1+'/review-manifest.json'),($supp+'/v1-protocol-index.original.snapshot'))
        'v2-root'=@(($v2+'/index.md'),($v2+'/review-manifest.json'),($supp+'/v2-index.original.snapshot'))
    }
    if(@($Registrations).Count -ne 3){throw 'Exactly three Timer registrations required'}
    $seen=@{};$manifestPin=''
    foreach($r in $Registrations){
        Assert-FrozenIndexFields $r @('Manifest','Sha256','ViewID','LivePath')
        foreach($key in @('Manifest','Sha256','ViewID','LivePath')){Assert-FrozenIndexString $r[$key]}
        if($r.Manifest -cne ($supp+'/resolution-manifest.json') -or $r.Sha256 -cnotmatch '^[A-F0-9]{64}$' -or $r.ViewID -cnotin @($expected.Keys) -or $seen.ContainsKey($r.ViewID) -or $r.LivePath -cne $expected[$r.ViewID][0]){throw 'Unknown, duplicate or case-drift Timer registration'}
        if($manifestPin -and $manifestPin -cne $r.Sha256){throw 'Timer registrations disagree on source supplement'}
        $manifestPin=$r.Sha256;$seen[$r.ViewID]=$true
    }
    $bytes=Read-FrozenIndexBytes $Root ($supp+'/resolution-manifest.json')
    if((Get-NativeResolutionSha $bytes) -cne $manifestPin){throw 'Timer supplement pin mismatch'}
    $m=ConvertFrom-FrozenIndexJson $bytes
    Assert-FrozenIndexFields $m @('schemaVersion','transform','provenance','sources','views','historicalBindings','retainedContainers')
    Assert-FrozenIndexInteger $m.schemaVersion;Assert-FrozenIndexString $m.provenance
    if($m.schemaVersion -ne 2 -or $m.transform -isnot [string] -or $m.transform -cne 'archived original index + current deterministic discovery view' -or $m.sources -isnot [array] -or $m.sources.Count -ne 2 -or $m.views -isnot [array] -or $m.views.Count -ne 3 -or $m.historicalBindings -isnot [array] -or $m.historicalBindings.Count -ne 9 -or $m.retainedContainers -isnot [array] -or $m.retainedContainers.Count -ne 1){throw 'Unsupported Timer supplement contract'}
    $sources=@{};$inventories=@{};$containers=@{};$views=@{}
    foreach($s in $m.sources){
        Assert-FrozenIndexFields $s @('path','bytes','sha256','root','count');Assert-FrozenIndexString $s.root;Assert-FrozenIndexInteger $s.count
        $count=if($s.root -ceq $v1){123}elseif($s.root -ceq $v2){126}else{throw 'Unapproved Timer source root'}
        if($s.path -cne ($s.root+'/review-manifest.json') -or $s.count -ne $count -or $sources.ContainsKey($s.path)){throw 'Timer source identity/count mismatch'}
        $pin=@{path=$s.path;bytes=$s.bytes;sha256=$s.sha256};$raw=Read-ArchivalPinnedBytes $Root $pin -Text;$source=ConvertFrom-FrozenIndexJson $raw
        if($source -isnot [array] -or $source.Count -ne $count){throw 'Timer review source must be exact array inventory'}
        $records=@{}
        foreach($record in $source){
            Assert-ArchivalRecord $record
            if(-not $record.path.StartsWith($s.root+'/',[StringComparison]::Ordinal) -or $record.path -ceq $s.path -or $records.ContainsKey($record.path)){throw 'Timer unsafe, duplicate or unbound inventory path'}
            $null=Get-FavoritesMetadataPath $Root $record.path;$records[$record.path]=$record
        }
        $sources[$s.path]=$pin;$containers[$s.path]=$source;$inventories[$s.path]=$records
    }
    foreach($v in $m.views){
        Assert-FrozenIndexFields $v @('viewID','sourceManifest','sourceIndexRecord','rawSnapshot','current')
        Assert-FrozenIndexString $v.viewID;Assert-FrozenIndexString $v.sourceManifest
        if($v.viewID -cnotin @($expected.Keys) -or $views.ContainsKey($v.viewID)){throw 'Timer view identity duplicate/unknown'}
        $e=$expected[$v.viewID]
        if($v.current.path -cne $e[0] -or $v.sourceManifest -cne $e[1] -or $v.rawSnapshot.path -cne $e[2]){throw 'Timer exact view binding mismatch'}
        $null=Read-ArchivalPinnedBytes $Root $v.rawSnapshot -Text;$null=Read-ArchivalPinnedBytes $Root $v.current -Text
        $record=$inventories[$v.sourceManifest][$e[0]]
        if($null -eq $record){throw 'Timer original index record missing'}
        Assert-ArchivalSameRecord $record $v.sourceIndexRecord
        if($record.sha256 -cne $v.rawSnapshot.sha256){throw 'Timer raw snapshot does not reconstruct original record'}
        $views[$v.viewID]=$v
    }
    # Historical path alone is insufficient. These exact nine context identities are exhaustive.
    $contexts=@(
        @(($v1+'/review-manifest.json'),'$',($v1+'/index.md'),'v1-root'),
        @(($v1+'/review-manifest.json'),'$',($v1+'/frozen-protocol/index.md'),'v1-protocol'),
        @(($v2+'/review-manifest.json'),'$',($v2+'/index.md'),'v2-root'),
        @(($v1+'/protocol-manifest.json'),'protocol',($v1+'/index.md'),'v1-protocol'),
        @(($v2+'/protocol-manifest.json'),'protocol',($v2+'/index.md'),'v2-root'),
        @(($v2+'/protocol-manifest.json'),'protectedOriginals',($v1+'/index.md'),'v1-root'),
        @(($v2+'/protocol-manifest.json'),'protectedOriginals',($v1+'/frozen-protocol/index.md'),'v1-protocol'),
        @(($v2+'/preservation.json'),'$',($v1+'/index.md'),'v1-root'),
        @(($v2+'/preservation.json'),'$',($v1+'/frozen-protocol/index.md'),'v1-protocol')
    )
    $bound=@{};$containerPins=@{};foreach($p in $sources.Keys){$containerPins[$p]=$sources[$p]}
    foreach($binding in $m.historicalBindings){
        Assert-FrozenIndexFields $binding @('container','section','record','viewID');Assert-ArchivalPin $binding.container;Assert-FrozenIndexString $binding.section;Assert-FrozenIndexString $binding.viewID
        $match=@($contexts | Where-Object {$_[0] -ceq $binding.container.path -and $_[1] -ceq $binding.section -and $_[2] -ceq $binding.record.path -and $_[3] -ceq $binding.viewID})
        if($match.Count -ne 1){throw 'Unknown historical Timer context'}
        $key=$binding.container.path+'|'+$binding.section+'|'+$binding.record.path
        if($bound.ContainsKey($key)){throw 'Duplicate historical Timer context'};$bound[$key]=$true
        if($containerPins.ContainsKey($binding.container.path)){Assert-ArchivalSamePin $containerPins[$binding.container.path] $binding.container}
        else{$containerPins[$binding.container.path]=$binding.container}
        $raw=Read-ArchivalPinnedBytes $Root $binding.container -Text
        if(-not $containers.ContainsKey($binding.container.path)){$containers[$binding.container.path]=ConvertFrom-FrozenIndexJson $raw}
        $container=$containers[$binding.container.path];$rows=$container
        if($binding.section -cne '$'){$rows=$container.($binding.section)}
        if($rows -isnot [array]){throw 'Historical Timer section is not an array'}
        $records=@($rows | Where-Object {$_.path -ceq $binding.record.path})
        if($records.Count -ne 1){throw 'Historical Timer record missing/duplicate'}
        $record=$records[0];$review=$binding.container.path.EndsWith('/review-manifest.json',[StringComparison]::Ordinal)
        $preservation=$binding.container.path -ceq ($v2+'/preservation.json')
        if($preservation){
            foreach($row in @($record,$binding.record)){Assert-FrozenIndexFields $row @('path','sha256','currentSha256','unchanged');Assert-FrozenIndexString $row.path;if($row.sha256 -isnot [string] -or $row.sha256 -cnotmatch '^[a-f0-9]{64}$' -or $row.currentSha256 -isnot [string] -or $row.currentSha256 -cne $row.sha256 -or $row.unchanged -isnot [bool] -or -not $row.unchanged){throw 'Historical unchanged Timer row differs'}}
            if($record.path -cne $binding.record.path -or $record.sha256 -cne $binding.record.sha256 -or $record.currentSha256 -cne $binding.record.currentSha256){throw 'Historical preservation binding differs'}
        }else{Assert-ArchivalSameRecord $record $binding.record -Lowercase:(-not $review)}
        if($record.sha256.ToUpperInvariant() -cne $views[$binding.viewID].rawSnapshot.sha256){throw 'Historical Timer context resolves to wrong raw identity'}
    }
    foreach($pin in $m.retainedContainers){
        if($pin.path -cne ($v1+'/preservation.json')){throw 'Unexpected retained Timer container'}
        $retainedBytes=Read-ArchivalPinnedBytes $Root $pin -Text
        $null=ConvertFrom-FrozenIndexJson $retainedBytes
        if(-not ([Text.Encoding]::UTF8.GetString($retainedBytes)).TrimStart().StartsWith('[')){throw 'Retained Timer preservation container must be an array'}
    }
    foreach($s in $m.sources){
        foreach($record in $inventories[$s.path].Values){
            $aliases=@($m.views | Where-Object {$_.sourceManifest -ceq $s.path -and $_.current.path -ceq $record.path})
            if($aliases.Count -eq 1){continue}
            if($aliases.Count -ne 0){throw 'Duplicate Timer inventory alias'}
            $raw=[IO.File]::ReadAllBytes((Get-FavoritesMetadataPath $Root $record.path))
            if((Get-NativeResolutionSha $raw) -cne $record.sha256){throw "Timer retained original changed: $($record.path)"}
        }
    }
    # Return only after all siblings, historical contexts and retained artifacts pass.
    @($m.views | ForEach-Object {[pscustomobject]@{SourceManifest=$_.sourceManifest;LivePath=$_.current.path;RawSnapshotPath=$_.rawSnapshot.path;RawBytes=$_.rawSnapshot.bytes;RawSha256=$_.rawSnapshot.sha256}})
}
function Test-FrozenDiscoveryIndexRegistrations([string]$Root,[hashtable[]]$Registrations) {
    $qualified=@{};$problems=@()
    try{
        if(@($Registrations).Count -ne 4){throw 'Exactly four frozen discovery registrations required'}
        $targetPath='docs/audits/math/reference/target-async-repair-v1/index.md'
        $target=@($Registrations | Where-Object {$_.LivePath -ceq $targetPath})
        if($target.Count -ne 1){throw 'Exactly one exact Target registration required'}
        if($target[0].Manifest -cne 'docs/audits/math/reference/target-stopped-index-resolution-v1/resolution-manifest.json'){throw 'Target registration identity differs'}
        $targetResult=Test-TargetFrozenDiscoveryIndexRegistration $Root $target
        if($targetResult.Problems.Count -or $targetResult.Qualification.Count -eq 0){throw ($targetResult.Problems -join '; ')}
        $timer=@($Registrations | Where-Object {$_.LivePath -cne $targetPath})
        $timerViews=@(Test-TimerFrozenDiscoveryIndexes $Root $timer)
        if($timerViews.Count -ne 3){throw 'Timer qualification incomplete'}
        $qualified[$targetPath]=$targetResult.Qualification
        foreach($v in $timerViews){if($qualified.ContainsKey($v.LivePath)){throw 'Duplicate logical archival alias'};$qualified[$v.LivePath]=$v}
    }catch{$qualified=@{};$problems=@("Frozen discovery collection: $($_.Exception.Message)")}
    [pscustomobject]@{Problems=$problems;Qualification=$qualified}
}
function Test-H04MetadataRegistrations([string]$Root,[hashtable[]]$Registrations) {
    $qualified=@{};$problems=@()
    try{
        $base='docs/audits/math/reference';$sourceRoot=$base+'/h04-route-reentry-reg-v1';$supp=$base+'/h04-route-reentry-metadata-v1';$live=$sourceRoot+'/result-report.md';$sourcePath=$sourceRoot+'/manifest.json'
        if(@($Registrations).Count -ne 1){throw 'Exactly one H04 metadata registration required'}
        $r=$Registrations[0];Assert-FrozenIndexFields $r @('Manifest','Sha256');Assert-FrozenIndexString $r.Manifest
        if($r.Manifest -cne ($supp+'/metadata-view-manifest.json') -or $r.Sha256 -isnot [string] -or $r.Sha256 -cnotmatch '^[A-F0-9]{64}$'){throw 'H04 registration identity/pin differs'}
        $raw=Read-FrozenIndexBytes $Root $r.Manifest;if((Get-NativeResolutionSha $raw) -cne $r.Sha256){throw 'H04 metadata manifest hash mismatch'}
        $m=ConvertFrom-FrozenIndexJson $raw
        Assert-FrozenIndexFields $m @('schemaVersion','transform','provenance','sourceContainer','sourceArtifactCount','sourceReportRecord','rawSnapshot','prefix','current','historicalTestAliases')
        Assert-FrozenIndexInteger $m.schemaVersion;Assert-FrozenIndexInteger $m.sourceArtifactCount;Assert-FrozenIndexString $m.provenance
        if($m.schemaVersion -ne 1 -or $m.sourceArtifactCount -ne 22 -or $m.transform -isnot [string] -or $m.transform -cne 'strict UTF-8 metadata prefix + entire original report bytes' -or $m.historicalTestAliases -isnot [array] -or $m.historicalTestAliases.Count -ne 2){throw 'Unsupported H04 metadata contract'}
        if($m.sourceContainer.path -cne $sourcePath -or $m.rawSnapshot.path -cne ($supp+'/result-report.original.snapshot') -or $m.prefix.path -cne ($supp+'/metadata-prefix.txt') -or $m.current.path -cne $live){throw 'H04 exact report/container binding differs'}
        $source=ConvertFrom-FrozenIndexJson (Read-ArchivalPinnedBytes $Root $m.sourceContainer -Text)
        Assert-FrozenIndexFields $source @('contract','phase','result','files')
        if($source.contract -isnot [string] -or $source.contract -cne 'H04_REENTRY_HIGH_REG_HANDOFF_V2' -or $source.phase -isnot [string] -or $source.phase -cne 'REG_ONLY' -or $source.result -isnot [string] -or $source.result -cne 'ACTUAL_ASSERTION_RED_REQUIRES_HIGH_REVIEW' -or $source.files -isnot [array] -or $source.files.Count -ne 22){throw 'H04 original source contract/count differs'}
        $allowed=@('HitFactorRouteReentryFixture.kt','HitFactorRouteReentryTest.kt');$records=@{}
        foreach($record in $source.files){
            Assert-ArchivalRecord $record 'bytes' -Lowercase
            $external=@($allowed | ForEach-Object {'app/src/test/java/com/eli/ballisticspec/ui/navigation/'+$_})
            if(($record.path -cnotin $external -and -not $record.path.StartsWith($sourceRoot+'/',[StringComparison]::Ordinal)) -or $record.path -ceq $sourcePath -or $records.ContainsKey($record.path)){throw 'H04 duplicate/unbound original path'}
            $null=Get-FavoritesMetadataPath $Root $record.path;$records[$record.path]=$record
        }
        if(-not $records.ContainsKey($live)){throw 'H04 original report missing'}
        Assert-ArchivalSameRecord $records[$live] $m.sourceReportRecord 'bytes' -Lowercase
        $original=Read-ArchivalPinnedBytes $Root $m.rawSnapshot -Text;$prefix=Read-ArchivalPinnedBytes $Root $m.prefix -Text;$current=Read-ArchivalPinnedBytes $Root $m.current -Text
        if($m.rawSnapshot.bytes -ne $m.sourceReportRecord.bytes -or $m.rawSnapshot.sha256 -cne $m.sourceReportRecord.sha256.ToUpperInvariant() -or $current.Length -ne ($prefix.Length+$original.Length)){throw 'H04 original report or reconstruction length differs'}
        $expected=[byte[]]::new($prefix.Length+$original.Length);[Array]::Copy($prefix,0,$expected,0,$prefix.Length);[Array]::Copy($original,0,$expected,$prefix.Length,$original.Length)
        if((Get-NativeResolutionSha $expected) -cne $m.current.sha256){throw 'H04 current report is not byte-exact prefix plus entire original'}
        $aliases=@{}
        foreach($a in $m.historicalTestAliases){
            Assert-FrozenIndexFields $a @('sourceContainer','originalRecord','frozenDestinationRecord');Assert-ArchivalSamePin $a.sourceContainer $m.sourceContainer
            Assert-ArchivalRecord $a.originalRecord 'bytes' -Lowercase;Assert-ArchivalRecord $a.frozenDestinationRecord 'bytes' -Lowercase
            $names=@($allowed | Where-Object {$a.originalRecord.path -ceq ('app/src/test/java/com/eli/ballisticspec/ui/navigation/'+$_) -and $a.frozenDestinationRecord.path -ceq ($sourceRoot+'/frozen-'+$_)})
            if($names.Count -ne 1 -or $aliases.ContainsKey($a.originalRecord.path)){throw 'H04 historical test alias is not exact/unique'}
            if(-not $records.ContainsKey($a.originalRecord.path) -or -not $records.ContainsKey($a.frozenDestinationRecord.path)){throw 'H04 historical original/frozen record missing'}
            Assert-ArchivalSameRecord $a.originalRecord $records[$a.originalRecord.path] 'bytes' -Lowercase
            Assert-ArchivalSameRecord $a.frozenDestinationRecord $records[$a.frozenDestinationRecord.path] 'bytes' -Lowercase
            if($a.originalRecord.bytes -ne $a.frozenDestinationRecord.bytes -or $a.originalRecord.sha256 -cne $a.frozenDestinationRecord.sha256){throw 'H04 frozen copy diverges from original record'}
            $null=Read-ArchivalPinnedBytes $Root @{path=$a.frozenDestinationRecord.path;bytes=$a.frozenDestinationRecord.bytes;sha256=$a.frozenDestinationRecord.sha256.ToUpperInvariant()}
            $aliases[$a.originalRecord.path]=$a.frozenDestinationRecord.path
        }
        $retained=0
        foreach($record in $source.files){
            if($record.path -ceq $live -or $aliases.ContainsKey($record.path)){continue}
            $null=Read-ArchivalPinnedBytes $Root @{path=$record.path;bytes=$record.bytes;sha256=$record.sha256.ToUpperInvariant()};$retained++
        }
        if($retained -ne 19 -or $aliases.Count -ne 2){throw 'H04 retained reconstruction incomplete'}
        $qualified=@{SourceManifest=$sourcePath;LivePath=$live;RawSnapshotPath=$m.rawSnapshot.path;HistoricalTestAliases=$aliases;RetainedArtifactCount=$retained}
    }catch{$qualified=@{};$problems=@("H04 metadata view: $($_.Exception.Message)")}
    [pscustomobject]@{Problems=$problems;Qualification=$qualified}
}

# Separate raw-diff archival contract. No link context or hygiene exemption is granted.
function Get-WindRawDiffPointerText($Raw,$Archive,[string]$Entry,$Container) {
    "DERIVED ARCHIVAL POINTER v1`nOriginal logical path: $($Raw.path)`nOriginal raw bytes: $($Raw.bytes)`nOriginal raw SHA256: $($Raw.sha256)`nArchive path: $($Archive.path)`nArchive entry: $Entry`nSource container: $($Container.path)`nSource container bytes: $($Container.bytes)`nSource container SHA256: $($Container.sha256)`nRaw identity is verified exclusively from the ZIP payload. This pointer is not the raw diff.`n"
}
function Test-WindRawDiffRegistrations([string]$Root,[hashtable[]]$Registrations) {
    $qualification=@{};$problems=@()
    try {
        if (@($Registrations).Count -ne 1) { throw 'Exactly one raw-diff supplement registration is required' }
        $r=$Registrations[0];Assert-FrozenIndexFields $r @('Manifest','Sha256')
        Assert-FrozenIndexString $r.Manifest;Assert-FrozenIndexString $r.Sha256
        if($r.Sha256 -cnotmatch '^[A-F0-9]{64}$'){throw 'Invalid raw-diff registration hash'}
        $mb=Read-FrozenIndexBytes $Root $r.Manifest
        if((Get-NativeResolutionSha $mb) -cne $r.Sha256){throw 'Raw-diff manifest hash mismatch'}
        $m=ConvertFrom-FrozenIndexJson $mb
        Assert-FrozenIndexFields $m @('schemaVersion','transform','provenance','sourceContainer','sourceSidecar','archive','views')
        Assert-FrozenIndexInteger $m.schemaVersion;Assert-FrozenIndexString $m.provenance
        if($m.schemaVersion -ne 1 -or $m.transform -isnot [string] -or $m.transform -cne 'exact raw ZIP payloads + fixed ASCII pointers' -or $m.views -isnot [array] -or $m.views.Count -ne 2){throw 'Unsupported raw-diff contract or view count'}
        foreach($pin in @($m.sourceContainer,$m.sourceSidecar,$m.archive)){Assert-ArchivalPin $pin}
        $sourceRoot='docs/audits/math/reference/s2-wind-execution-v1'
        $suppRoot='docs/audits/math/reference/wind-raw-diff-archival-v1'
        if($r.Manifest -cne ($suppRoot+'/raw-diff-manifest.json') -or $m.sourceContainer.path -cne ($sourceRoot+'/review-manifest.json') -or $m.sourceSidecar.path -cne ($sourceRoot+'/review-manifest.sha256') -or $m.archive.path -cne ($suppRoot+'/raw-diffs.zip')){throw 'Wrong raw-diff container, supplement or archive path'}
        $cb=Read-ArchivalPinnedBytes $Root $m.sourceContainer -Text
        $sb=Read-ArchivalPinnedBytes $Root $m.sourceSidecar -Text
        if($cb.Length -ne 9868 -or (Get-NativeResolutionSha $cb) -cne 'B865F7CF1B813905294565B312ED9A08974D43C306D92D346308DAEAE764D429' -or $sb.Length -ne 87 -or ([Text.Encoding]::UTF8.GetString($sb)) -cne ($m.sourceContainer.sha256+"  review-manifest.json`n")){throw 'Original wind container or sidecar identity mismatch'}
        $c=ConvertFrom-FrozenIndexJson $cb
        Assert-FrozenIndexFields $c @('schema','native','scope','records')
        foreach($key in @('schema','native','scope')){Assert-FrozenIndexString $c.$key}
        if($c.schema -cne 'ballisticspec.s2.wind-execution.v1' -or $c.records -isnot [array] -or $c.records.Count -ne 46){throw 'Wrong wind schema or record count'}
        $records=@{}
        foreach($record in $c.records){
            Assert-ArchivalPin $record
            if($records.ContainsKey($record.path)){throw 'Duplicate wind source record'}
            $null=Get-FavoritesMetadataPath $Root $record.path
            $records[$record.path]=$record
        }
        $expected=@(($sourceRoot+'/attempt2-baseline-worktree.diff.txt'),($sourceRoot+'/baseline-worktree.diff.txt'))
        $views=@{}
        foreach($v in $m.views){
            Assert-FrozenIndexFields $v @('raw','entry','view');Assert-ArchivalPin $v.raw;Assert-ArchivalPin $v.view;Assert-FrozenIndexString $v.entry
            if($v.raw.path -cnotin $expected -or $views.ContainsKey($v.raw.path) -or $v.entry -cne $v.raw.path -or $v.view.path -cne $v.raw.path){throw 'Wrong, duplicate or unsafe raw-diff view/entry identity'}
            Assert-ArchivalSamePin $v.raw $records[$v.raw.path]
            $live=Read-ArchivalPinnedBytes $Root $v.view -Text
            $template=Get-WindRawDiffPointerText $v.raw $m.archive $v.entry $m.sourceContainer
            if(@($live|Where-Object {$_ -gt 127}).Count -or ([Text.Encoding]::ASCII.GetString($live)) -cne $template){throw 'Raw-diff pointer differs from fixed ASCII template'}
            $views[$v.raw.path]=$v
        }
        # Pin the complete ZIP first, then inspect every entry without extraction.
        $null=Read-ArchivalPinnedBytes $Root $m.archive
        Add-Type -AssemblyName System.IO.Compression
        $file=[IO.File]::OpenRead((Get-FavoritesMetadataPath $Root $m.archive.path));$zip=$null
        try {
            $zip=[IO.Compression.ZipArchive]::new($file,[IO.Compression.ZipArchiveMode]::Read)
            if($zip.Entries.Count -ne 2){throw 'Raw-diff archive requires exactly two entries'}
            $seen=@{}
            foreach($e in $zip.Entries){
                $mode=($e.ExternalAttributes -shr 16 -band 61440)
                if($e.FullName -cnotin $expected -or $seen.ContainsKey($e.FullName) -or $e.Name -eq '' -or ($e.ExternalAttributes -band (16 -bor 1024)) -or $mode -notin @(0,32768)){throw 'Unsafe, nonregular, duplicate or unexpected raw-diff ZIP entry'}
                $seen[$e.FullName]=$true;$v=$views[$e.FullName]
                if($e.Length -ne $v.raw.bytes){throw 'Raw-diff ZIP length mismatch'}
                $stream=$e.Open();$memory=[IO.MemoryStream]::new()
                try{$stream.CopyTo($memory);$raw=$memory.ToArray()}finally{$stream.Dispose();$memory.Dispose()}
                if($raw.Length -ne $v.raw.bytes -or (Get-NativeResolutionSha $raw) -cne $v.raw.sha256){throw 'Raw-diff ZIP payload hash mismatch'}
            }
        } finally {if($null -ne $zip){$zip.Dispose()};$file.Dispose()}
        # Publish both aliases only after the complete collection succeeds.
        foreach($path in $expected){$qualification[$path]=[pscustomobject]@{SourceContainer=$m.sourceContainer;Raw=$views[$path].raw;Archive=$m.archive;Entry=$views[$path].entry}}
    } catch {$qualification=@{};$problems=@("Wind raw-diff archival: $($_.Exception.Message)")}
    [pscustomobject]@{Problems=$problems;Qualification=$qualification}
}

# Separate two-document metadata view. Original frontmatter and bodies remain archived.
function Get-GaussianMetadataSources([string]$Name) {
    switch -CaseSensitive ($Name) {
        'capture-recovery-protocol.md' { "sources:`n  - resource: capture_recovery.py`n  - resource: native-attempt1-prelaunch.json`n" }
        'report.md' { "sources:`n  - resource: protocol.md`n  - resource: preexecution-pins.json`n  - resource: native-attempt1-native.xml`n  - resource: native-attempt2-execution.json`n" }
        default { throw 'Unsupported Gaussian metadata document' }
    }
}
function Test-GaussianMetadataRegistrations([string]$Root,[hashtable[]]$Registrations) {
    $qualification=@{};$problems=@()
    try {
        $sourceRoot='docs/audits/math/reference/s2-wez-gaussian-diagnostics-v1'
        $suppRoot='docs/audits/math/reference/gaussian-sources-metadata-v1'
        if(@($Registrations).Count -ne 1){throw 'Exactly one Gaussian metadata registration required'}
        $r=$Registrations[0];Assert-FrozenIndexFields $r @('Manifest','Sha256')
        Assert-FrozenIndexString $r.Manifest;Assert-FrozenIndexString $r.Sha256
        if($r.Manifest -cne ($suppRoot+'/metadata-view-manifest.json') -or $r.Sha256 -cnotmatch '^[A-F0-9]{64}$'){throw 'Gaussian registration identity/pin differs'}
        $mb=Read-FrozenIndexBytes $Root $r.Manifest
        if((Get-NativeResolutionSha $mb) -cne $r.Sha256){throw 'Gaussian metadata manifest hash mismatch'}
        $m=ConvertFrom-FrozenIndexJson $mb
        Assert-FrozenIndexFields $m @('schemaVersion','transform','provenance','sourceContainer','sourceSidecar','archive','views')
        Assert-FrozenIndexInteger $m.schemaVersion;Assert-FrozenIndexString $m.provenance
        if($m.schemaVersion -ne 1 -or $m.transform -isnot [string] -or $m.transform -cne 'insert fixed sources block into original first frontmatter' -or $m.views -isnot [array] -or $m.views.Count -ne 2){throw 'Unsupported Gaussian metadata contract or count'}
        foreach($pin in @($m.sourceContainer,$m.sourceSidecar,$m.archive)){Assert-ArchivalPin $pin}
        if($m.sourceContainer.path -cne ($sourceRoot+'/review-manifest.json') -or $m.sourceSidecar.path -cne ($sourceRoot+'/review-manifest.sha256') -or $m.archive.path -cne ($suppRoot+'/original-documents.zip')){throw 'Wrong Gaussian source/supplement path'}
        $cb=Read-ArchivalPinnedBytes $Root $m.sourceContainer -Text
        $sb=Read-ArchivalPinnedBytes $Root $m.sourceSidecar -Text
        if($cb.Length -ne 13024 -or (Get-NativeResolutionSha $cb) -cne 'DE66F88D36D300721D346C6FBBDE7373744B04DA5E3A8C1C5DD29F5F7C38B0E7' -or $sb.Length -ne 87 -or (Get-NativeResolutionSha $sb) -cne '1F26AB7D2A06AE4E0C023AB578963224649C6E3B8C1E541C1572511518F5B648' -or ([Text.Encoding]::UTF8.GetString($sb)) -cne ($m.sourceContainer.sha256+"  review-manifest.json`n")){throw 'Original Gaussian container/sidecar identity differs'}
        $c=ConvertFrom-FrozenIndexJson $cb
        Assert-FrozenIndexFields $c @('schema','frozen_utc','status','records','current_owned_source_records','self_hash_policy','limits')
        foreach($key in @('schema','frozen_utc','status','self_hash_policy','limits')){Assert-FrozenIndexString $c.$key}
        if($c.schema -cne 'ballisticspec.s2.gaussian-diagnostics.v1' -or $c.records -isnot [array] -or $c.records.Count -ne 55){throw 'Wrong Gaussian source schema/count'}
        if($c.current_owned_source_records -isnot [array] -or $c.current_owned_source_records.Count -ne 2){throw 'Wrong Gaussian historical owned-source records'}
        foreach($record in $c.current_owned_source_records){Assert-ArchivalPin $record}
        $records=@{}
        foreach($record in $c.records){
            Assert-ArchivalPin $record
            if(-not $record.path.StartsWith($sourceRoot+'/',[StringComparison]::Ordinal) -or $records.ContainsKey($record.path) -or $record.path -ceq $m.sourceContainer.path -or $record.path -ceq $m.sourceSidecar.path){throw 'Duplicate/unbound Gaussian source record'}
            $null=Get-FavoritesMetadataPath $Root $record.path;$records[$record.path]=$record
        }
        $expected=@(($sourceRoot+'/capture-recovery-protocol.md'),($sourceRoot+'/report.md'))
        $views=@{}
        foreach($v in $m.views){
            Assert-FrozenIndexFields $v @('original','entry','offset','current')
            Assert-ArchivalPin $v.original;Assert-ArchivalPin $v.current
            Assert-FrozenIndexString $v.entry;Assert-FrozenIndexInteger $v.offset
            if($v.original.path -cnotin $expected -or $views.ContainsKey($v.original.path) -or $v.entry -cne $v.original.path -or $v.current.path -cne $v.original.path){throw 'Wrong/duplicate Gaussian document alias'}
            Assert-ArchivalSamePin $v.original $records[$v.original.path]
            $null=Read-ArchivalPinnedBytes $Root $v.current -Text
            $views[$v.original.path]=$v
        }
        $null=Read-ArchivalPinnedBytes $Root $m.archive
        Add-Type -AssemblyName System.IO.Compression
        $file=[IO.File]::OpenRead((Get-FavoritesMetadataPath $Root $m.archive.path));$zip=$null
        try {
            $zip=[IO.Compression.ZipArchive]::new($file,[IO.Compression.ZipArchiveMode]::Read)
            if($zip.Entries.Count -ne 2){throw 'Gaussian original archive requires exactly two entries'}
            $seen=@{};$utf8=[Text.UTF8Encoding]::new($false,$true)
            foreach($e in $zip.Entries){
                $mode=($e.ExternalAttributes -shr 16 -band 61440)
                if($e.FullName -cnotin $expected -or $seen.ContainsKey($e.FullName) -or $e.Name -eq '' -or ($e.ExternalAttributes -band (16 -bor 1024)) -or $mode -notin @(0,32768)){throw 'Unsafe/nonregular/duplicate Gaussian ZIP entry'}
                $seen[$e.FullName]=$true;$v=$views[$e.FullName]
                if($e.Length -ne $v.original.bytes){throw 'Gaussian original ZIP length differs'}
                $stream=$e.Open();$memory=[IO.MemoryStream]::new()
                try{$stream.CopyTo($memory);$original=$memory.ToArray()}finally{$stream.Dispose();$memory.Dispose()}
                if($original.Length -ne $v.original.bytes -or (Get-NativeResolutionSha $original) -cne $v.original.sha256){throw 'Gaussian original payload pin differs'}
                if($original.Length -ge 3 -and $original[0] -eq 239 -and $original[1] -eq 187 -and $original[2] -eq 191){throw 'Gaussian original BOM forbidden'}
                $text=$utf8.GetString($original);$marker="status: draft`n---`n";$offset=$text.IndexOf($marker,[StringComparison]::Ordinal)
                if(-not $text.StartsWith("---`n",[StringComparison]::Ordinal) -or $offset -lt 4 -or [regex]::Matches($text,[regex]::Escape($marker)).Count -ne 1 -or $text.IndexOf("`n---`n",4,[StringComparison]::Ordinal) -ne ($offset+'status: draft'.Length) -or $text.Substring(0,$offset) -match '(?m)^sources:'){throw 'Gaussian original first-frontmatter marker differs'}
                if($v.offset -ne $utf8.GetByteCount($text.Substring(0,$offset))){throw 'Gaussian insertion offset differs'}
                $block=$utf8.GetBytes((Get-GaussianMetadataSources $e.Name))
                $derived=[byte[]]::new($original.Length+$block.Length)
                [Array]::Copy($original,0,$derived,0,$v.offset)
                [Array]::Copy($block,0,$derived,$v.offset,$block.Length)
                [Array]::Copy($original,$v.offset,$derived,$v.offset+$block.Length,$original.Length-$v.offset)
                if($derived.Length -ne $v.current.bytes -or (Get-NativeResolutionSha $derived) -cne $v.current.sha256){throw 'Gaussian current document is not exact fixed sources insertion'}
            }
        } finally {if($null -ne $zip){$zip.Dispose()};$file.Dispose()}
        $retained=0
        foreach($record in $c.records){
            if($record.path -cin $expected){continue}
            $null=Read-ArchivalPinnedBytes $Root $record;$retained++
        }
        if($retained -ne 53){throw 'Gaussian retained original count differs'}
        foreach($path in $expected){$qualification[$path]=[pscustomobject]@{SourceContainer=$m.sourceContainer;Raw=$views[$path].original;Archive=$m.archive;Entry=$views[$path].entry}}
    } catch {$qualification=@{};$problems=@("Gaussian metadata view: $($_.Exception.Message)")}
    [pscustomobject]@{Problems=$problems;Qualification=$qualification}
}

function Test-AgentSkillRouterBudget([string]$SkillName,[string]$Body,[int]$MaxLines=500,[int]$MaxEstimatedTokens=5000) {
    $problems=[System.Collections.Generic.List[string]]::new()
    $lineCount=if([string]::IsNullOrEmpty($Body)){0}else{[regex]::Split($Body,"\r?\n").Count}
    $estimatedTokens=[int][Math]::Ceiling($Body.Length / 4.0)
    if($lineCount -gt $MaxLines){
        $problems.Add("$SkillName : SKILL.md exceeds router line budget ($lineCount > $MaxLines lines); move detailed reference content to docs/ or references/")
    }
    if($estimatedTokens -gt $MaxEstimatedTokens){
        $problems.Add("$SkillName : SKILL.md exceeds router token budget (~$estimatedTokens > $MaxEstimatedTokens tokens); move detailed reference content to docs/ or references/")
    }
    $problems
}
