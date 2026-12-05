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
    if ($body -cmatch '\u00C3[\u0080-\u00FF]|\u00C2[\u0080-\u00FF]|\u00E2\u20AC|\u00E2\u201D|\uFFFD') { 'Possible mojibake' }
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
    foreach ($match in [regex]::Matches($Text, '(?<![\w/])@((?:\.agents|docs|scripts|core|feature|app|shared|iosApp)/[\w./-]+)')) { 'repo:' + $match.Groups[1].Value }
    foreach ($match in [regex]::Matches($Text, '`((?:\.{1,2}/|\.agents/|docs/|scripts/|core/|feature/|app/|shared/|iosApp/)[^`\s<>*]+\.(?:md|txt|ps1|kt|xml|toml|kts|swift|xcstrings))`')) {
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
            # Otherwise a leading slash retains OKF bundle-root semantics unless it is an OS absolute path.
            $rootParent = ([IO.Path]::GetDirectoryName($rootPath) + '').Replace('\','/').TrimEnd('/')
            $nativeAbsolute = ($relative -ceq $rootPath) -or
                $relative.StartsWith($rootPath + '/', [StringComparison]::Ordinal) -or
                ($rootParent -and $relative.StartsWith($rootParent + '/', [StringComparison]::Ordinal)) -or
                ($relative -cmatch '^/(?:tmp|var|etc|home|Users|opt|usr|bin|sbin|lib|root|proc|sys|dev|run|mnt|media|srv|private)/')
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
            if ($null -ne $item -and ((($item.Attributes -band [IO.FileAttributes]::ReparsePoint) -ne 0) -or $item.LinkTarget)) { return "Reparse reference refused: $label" }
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
    if ([string]::IsNullOrEmpty($Text) -or -not $Text.Contains('%')) { return '' }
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
    $map = [System.Collections.Generic.Dictionary[string,string]]::new([System.StringComparer]::Ordinal)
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
function Get-AgentGradleModuleNames([string]$Settings) {
    $includePattern = '(?m)^\s*include\s*\(\s*(?<modules>"[\w:-]+"(?:\s*,\s*"[\w:-]+")*)\s*,?\s*\)'
    foreach ($include in [regex]::Matches($Settings, $includePattern)) {
        foreach ($module in [regex]::Matches($include.Groups['modules'].Value, '"(:[\w-]+(?::[\w-]+)*)"')) {
            $module.Groups[1].Value
        }
    }
}
function Get-AgentTestFileIndex([string]$Root) {
    $index = @{}
    foreach ($dir in @('app','core','feature','shared')) {
        foreach ($file in @(Get-AgentFiles (Join-Path $Root $dir) @('.kt','.java'))) {
            $relative = Get-AgentRelativePath $Root $file.FullName
            if ($relative -notmatch '^(?<module>.+?)/src/(?<set>test|androidTest|commonTest|androidHostTest|androidDeviceTest|iosTest|iosSimulatorArm64Test)/(?:kotlin|java)/') { continue }
            $module = ':' + $Matches.module.Replace('/',':')
            $sourceSet = $Matches.set
            $key = $file.BaseName
            if (-not $index.ContainsKey($key)) { $index[$key] = [System.Collections.Generic.List[object]]::new() }
            $index[$key].Add([pscustomobject]@{ File=$file; Module=$module; SourceSet=$sourceSet })
        }
    }
    return $index
}
function Test-AgentKmpLibraryConvention([string]$Build) {
    $declarations = [regex]::Replace($Build, '(?s)/\*.*?\*/', '')
    $declarations = [regex]::Replace($declarations, '(?m)//.*$', '')
    return $declarations -cmatch '(?m)^[ \t]*(?:plugins[ \t]*\{[ \t]*)?id\s*\(\s*"bspec\.kmp\.library"\s*\)'
}
function Get-AgentAndroidUnitTestTaskName([string]$Module, [string]$Build) {
    $stripped = [regex]::Replace($Build, '(?s)/\*.*?\*/', '')
    $stripped = [regex]::Replace($stripped, '(?m)//.*$', '')
    $convention = Test-AgentKmpLibraryConvention $stripped
    if (-not $convention -and $stripped -notmatch 'libs\.plugins\.kotlin\.multiplatform|org\.jetbrains\.kotlin\.multiplatform') {
        return 'testDebugUnitTest'
    }
    if ((-not $convention -and $stripped -notmatch 'libs\.plugins\.android\.kotlin\.multiplatform\.library|com\.android\.kotlin\.multiplatform\.library') -or
        $stripped -notmatch '\bwithHostTest\s*[\{\(]') {
        throw "Android host tests are not enabled: $Module"
    }
    return 'testAndroidHostTest'
}
function Invoke-WithScrubbedGitEnv([scriptblock]$Action, [switch]$KeepIndexFile) {
    $exactVars = @(
        'GIT_ALTERNATE_OBJECT_DIRECTORIES', 'GIT_CONFIG', 'GIT_CONFIG_PARAMETERS',
        'GIT_CONFIG_COUNT', 'GIT_OBJECT_DIRECTORY', 'GIT_DIR', 'GIT_WORK_TREE',
        'GIT_IMPLICIT_WORK_TREE', 'GIT_GRAFT_FILE', 'GIT_NO_REPLACE_OBJECTS',
        'GIT_REPLACE_REF_BASE', 'GIT_PREFIX', 'GIT_SHALLOW_FILE', 'GIT_COMMON_DIR'
    )
    if (-not $KeepIndexFile) { $exactVars += 'GIT_INDEX_FILE' }
    $saved = [System.Collections.Generic.Dictionary[string,object]]::new([System.StringComparer]::Ordinal)
    foreach ($k in $exactVars) {
        $v = [System.Environment]::GetEnvironmentVariable($k, 'Process')
        if ($null -ne $v) { $saved[$k] = $v; [System.Environment]::SetEnvironmentVariable($k, $null, 'Process') }
    }
    foreach ($entry in [System.Environment]::GetEnvironmentVariables('Process').GetEnumerator()) {
        $k = [string]$entry.Key
        if ($k -cmatch '^GIT_CONFIG_(?:KEY|VALUE)_\d+$' -and -not $saved.ContainsKey($k)) {
            $saved[$k] = [string]$entry.Value
            [System.Environment]::SetEnvironmentVariable($k, $null, 'Process')
        }
    }
    try { & $Action }
    finally {
        foreach ($kv in $saved.GetEnumerator()) {
            [System.Environment]::SetEnvironmentVariable($kv.Key, $kv.Value, 'Process')
        }
    }
}
function Test-PythonInterpreterVersion([string]$Exe, [version]$MinVersion) {
    if (-not $Exe -or -not (Test-Path -LiteralPath $Exe -PathType Leaf)) { return $false }
    if ($env:OS -eq 'Windows_NT') {
        if ($Exe -match '[\\/]WindowsApps[\\/]') { return $false }
        try { if ((Get-Item -LiteralPath $Exe -ErrorAction Stop).Length -eq 0) { return $false } }
        catch { return $false }
    }
    $prev = $ErrorActionPreference
    try {
        $ErrorActionPreference = 'Continue'
        $global:LASTEXITCODE = $null
        $verText = (& $Exe -c "import sys; print('{}.{}'.format(sys.version_info[0], sys.version_info[1]))" 2>$null | Out-String).Trim()
        if ($LASTEXITCODE -ne 0 -or -not $verText) { return $false }
        $parsed = $null
        if (-not [version]::TryParse($verText, [ref]$parsed)) { return $false }
        return ($parsed -ge $MinVersion)
    } catch {
        return $false
    } finally {
        $ErrorActionPreference = $prev
    }
}
function Resolve-AgentPython([string]$Root, [string]$Python = '', [version]$MinVersion = ([version]'3.10')) {
    if ($Python) {
        if (Test-Path -LiteralPath $Python -PathType Leaf) { return $Python }
        return $null
    }
    $rel = if ($env:OS -eq 'Windows_NT') { '.venv-docs/Scripts/python.exe' } else { '.venv-docs/bin/python' }
    $localVenv = Join-Path $Root $rel
    if (Test-PythonInterpreterVersion $localVenv $MinVersion) { return $localVenv }
    $gitCmd = Get-Command git -ErrorAction SilentlyContinue
    if (-not $gitCmd -and $env:OS -eq 'Windows_NT') {
        $gitCmd = Get-Item -LiteralPath 'C:/Program Files/Git/cmd/git.exe' -ErrorAction SilentlyContinue
    }
    if ($gitCmd) {
        $gitExe = if ($gitCmd.Source) { $gitCmd.Source } else { $gitCmd.FullName }
        $prev = $ErrorActionPreference
        try {
            $ErrorActionPreference = 'Continue'
            $commonDir = (& $gitExe -C $Root rev-parse --git-common-dir 2>$null | Out-String).Trim()
            if ($LASTEXITCODE -eq 0 -and $commonDir) {
                $commonAbs = if ([System.IO.Path]::IsPathRooted($commonDir)) { $commonDir } else { Join-Path $Root $commonDir }
                $commonParent = Split-Path ([System.IO.Path]::GetFullPath($commonAbs)) -Parent
                if ($commonParent) {
                    $worktreeVenv = Join-Path $commonParent $rel
                    if ($worktreeVenv -ne $localVenv -and (Test-PythonInterpreterVersion $worktreeVenv $MinVersion)) {
                        return $worktreeVenv
                    }
                }
            }
        } catch {} finally { $ErrorActionPreference = $prev }
    }
    $names = if ($env:OS -eq 'Windows_NT') { @('python','python3') } else { @('python3','python') }
    foreach ($name in $names) {
        foreach ($cmd in @(Get-Command $name -CommandType Application -All -ErrorAction SilentlyContinue)) {
            $src = if ($cmd.Source) { $cmd.Source } else { $cmd.Path }
            if (Test-PythonInterpreterVersion $src $MinVersion) { return $src }
        }
    }
    if ($env:OS -eq 'Windows_NT') {
        $pyLauncher = Get-Command py -CommandType Application -ErrorAction SilentlyContinue | Select-Object -First 1
        if ($pyLauncher) {
            $prev = $ErrorActionPreference
            try {
                $ErrorActionPreference = 'Continue'
                $resolvedExe = (& $pyLauncher.Source -3 -c "import sys; print(sys.executable)" 2>$null | Out-String).Trim()
                if ($LASTEXITCODE -eq 0 -and (Test-PythonInterpreterVersion $resolvedExe $MinVersion)) {
                    return $resolvedExe
                }
            } catch {} finally { $ErrorActionPreference = $prev }
        }
    }
    return $null
}
function Get-AgentMetroTaskInfo([string]$ModuleDir) {
    $buildPath = Join-Path $ModuleDir 'build.gradle.kts'
    if (-not (Test-Path -LiteralPath $buildPath -PathType Leaf)) { return $null }
    $stripped = [regex]::Replace((Read-AgentText $buildPath), '(?s)/\*.*?\*/', '')
    $stripped = [regex]::Replace($stripped, '(?m)//.*$', '')
    if ($stripped -notmatch 'bspec\.metro|dev\.zacsweers\.metro|bspec\.android\.feature\.impl') { return $null }
    $isKmp = Test-Path -LiteralPath (Join-Path $ModuleDir 'src/commonMain') -PathType Container
    if ($isKmp) {
        return [pscustomobject]@{
            IsKmp = $true
            Tasks = @('checkAndroidMainMetroHiddenDependencies', 'checkAndroidHostTestMetroHiddenDependencies')
        }
    }
    return [pscustomobject]@{
        IsKmp = $false
        Tasks = @('checkDebugMetroHiddenDependencies', 'checkDebugUnitTestMetroHiddenDependencies')
    }
}
function Get-AgentTestPlan([string]$Root, [string]$Module, [string]$TestClass, [string]$Kind,
    [string]$InitScript = '', [bool]$NoConfigurationCache = $false, [hashtable]$TestFileIndex = $null,
    [string]$Device = '') {
    if ($TestClass -notmatch '^[\w.$*?#]+$') { throw 'Use a class/method selector without shell characters or whitespace' }
    $className, $method = $TestClass -split '#', 2
    $selectorParts = @($className -split '\.')
    if ($Kind -ne 'instrumentation' -and $selectorParts.Count -gt 1 -and
        $selectorParts[-2] -cmatch '^[A-Z_$][\w$]*[?*\w$]*$' -and
        $selectorParts[-1] -cnotmatch '^[A-Z_$]') {
        $method = $selectorParts[-1]
        $selectorParts = @($selectorParts[0..($selectorParts.Count - 2)])
    }
    $shortName = $selectorParts[-1]
    $className = $selectorParts -join '.'
    if ($shortName -cnotmatch '^[A-Z_$][\w$]*[?*\w$]*$') {
        throw 'Select a named, capitalized test class; wildcard-only/all-class selectors are prohibited'
    }
    if ($Kind -ne 'instrumentation' -and $TestClass.Contains('#')) {
        throw 'JVM and Apple method selectors use ClassName.method; #method is for instrumentation'
    }
    if ($Kind -eq 'instrumentation' -and $TestClass -notmatch '^\w+(?:\.\w+)+(?:#\w+)?$') {
        throw 'Instrumentation requires a fully qualified test class'
    }
    if ($Module -and -not $Module.StartsWith(':')) { $Module = ':' + $Module }
    if ($Module -and $Module -notmatch '^:[a-zA-Z0-9_-]+(?::[a-zA-Z0-9_-]+)*$') { throw 'Invalid module path' }
    $settingsPath = Join-Path $Root 'settings.gradle.kts'
    $declared = if (Test-Path -LiteralPath $settingsPath -PathType Leaf) {
        @(Get-AgentGradleModuleNames (Read-AgentText $settingsPath))
    } else { @() }
    if ($Module -and $Module -notin $declared) { throw "Module is not declared: $Module" }

    $sourceSets = switch ($Kind) {
        'unit' { 'test'; 'commonTest'; 'androidHostTest' }
        'instrumentation' { 'androidTest'; 'androidDeviceTest' }
        'apple' { 'commonTest'; 'iosTest'; 'iosSimulatorArm64Test' }
        default { throw "Unsupported test kind: $Kind" }
    }
    if ($null -eq $TestFileIndex) { $TestFileIndex = Get-AgentTestFileIndex $Root }
    $candidates = @(foreach ($name in $TestFileIndex.Keys) {
        if ($name -cnotlike $shortName) { continue }
        foreach ($entry in $TestFileIndex[$name]) {
            if ($entry.Module -notin $declared -or ($Module -and $entry.Module -ne $Module) -or
                $entry.SourceSet -notin $sourceSets) { continue }
            $package = [regex]::Match((Read-AgentText $entry.File.FullName), '(?m)^\s*package\s+([\w.]+)\s*;?')
            $fqcn = if ($package.Success) { $package.Groups[1].Value + '.' + $name } else { $name }
            if ($className -ne $shortName -and $fqcn -cnotlike $className) { continue }
            $entry
        }
    })
    $owners = @($candidates | ForEach-Object Module | Sort-Object -Unique)
    if ($owners.Count -ne 1 -or ($candidates.Count -gt 1 -and $shortName -notmatch '[?*]')) {
        throw "Test class discovery found $($candidates.Count) matching files for '$TestClass' ($Kind); specify an exact module and fully qualified class"
    }
    $Module = $owners[0]
    $modulePath = Join-Path $Root $Module.TrimStart(':').Replace(':','/')
    $build = Read-AgentText (Join-Path $modulePath 'build.gradle.kts')
    $convention = Test-AgentKmpLibraryConvention $build
    $kmp = $convention -or $build -match 'libs\.plugins\.kotlin\.multiplatform|org\.jetbrains\.kotlin\.multiplatform'
    $androidKmp = $convention -or $build -match 'libs\.plugins\.android\.kotlin\.multiplatform\.library|com\.android\.kotlin\.multiplatform\.library'
    if (($candidates | Where-Object { $_.SourceSet -notin @('test','androidTest') }) -and -not $kmp) {
        throw "Multiplatform test roots require the Kotlin Multiplatform plugin: $Module"
    }

    switch ($Kind) {
        'unit' {
            $taskName = Get-AgentAndroidUnitTestTaskName $Module $build
            $selector = @('--tests',$TestClass)
            $reportFolder = "build/test-results/$taskName"
        }
        'instrumentation' {
            if ($kmp -and (-not $androidKmp -or $build -notmatch '\bwithDeviceTest\s*[\{\(]')) {
                throw "Android device tests are not enabled: $Module"
            }
            $taskName = if ($kmp) { 'connectedAndroidDeviceTest' } else { 'connectedDebugAndroidTest' }
            $selector = @("-Pandroid.testInstrumentationRunnerArguments.class=$TestClass")
            $variant = if ($kmp) { 'androidDeviceTest' } else { 'debug' }
            $reportFolder = "build/outputs/androidTest-results/connected/$variant"
        }
        'apple' {
            if (-not $kmp -or (-not $convention -and $build -notmatch '\biosSimulatorArm64\s*\(')) {
                throw "Apple simulator tests are not configured: $Module"
            }
            if ($Device -notmatch '^[a-fA-F0-9]{8}(?:-[a-fA-F0-9]{4}){3}-[a-fA-F0-9]{12}$') {
                throw 'Apple tests require -Device with the simulator UDID'
            }
            $taskName = 'iosSimulatorArm64Test'
            $selector = @('--tests',$TestClass,'--device',$Device)
            $reportFolder = "build/test-results/$taskName"
        }
    }
    $task = "${Module}:$taskName"
    $arguments = @($task) + $selector
    if ($Kind -eq 'unit') { $arguments += '--rerun' } else { $arguments += '--rerun-tasks' }
    $arguments += @('--no-build-cache','--console=plain')
    if ($InitScript) { $arguments += @('--init-script', (Resolve-AgentTestInitScript $Root $InitScript)) }
    if ($NoConfigurationCache) { $arguments += '--no-configuration-cache' }
    [pscustomobject]@{
        Module=$Module; Kind=$Kind; Task=$task; Arguments=$arguments
        ReportPath=(Join-Path $modulePath $reportFolder)
        ClassPattern=$className; MethodPattern=$method
    }
}
function Get-AgentTestReport([string]$Directory, [datetime]$StartedUtc, $Spec, [string[]]$ExpectedCases = @()) {
    if (-not (Test-Path -LiteralPath $Directory -PathType Container)) {
        throw "No JUnit XML reports in $Directory"
    }
    $files = @(Get-ChildItem -LiteralPath $Directory -Recurse -File -Filter 'TEST-*.xml' |
        Where-Object { $_.LastWriteTimeUtc -ge $StartedUtc })
    $executed = @(foreach ($file in $files) {
        [xml]$report = Read-AgentText $file.FullName
        foreach ($leaf in $report.SelectNodes('//testcase')) {
            $class = $leaf.GetAttribute('classname')
            $name = $leaf.GetAttribute('name')
            $simpleName = ($class -split '\.')[-1]
            if ($class -cnotlike $Spec.ClassPattern -and $simpleName -cnotlike $Spec.ClassPattern) { continue }
            if ($Spec.MethodPattern -and $name -cnotlike $Spec.MethodPattern -and
                -not $name.StartsWith($Spec.MethodPattern + '[', [StringComparison]::Ordinal)) { continue }
            if ($leaf.SelectSingleNode('failure|error')) { throw "Failed JUnit test: $class.$name" }
            if (-not $leaf.SelectSingleNode('skipped')) { "$class.$name" }
        }
    })
    if (-not $executed.Count) { throw "Zero fresh executed JUnit cases for $($Spec.Task)" }
    foreach ($expected in $ExpectedCases) {
        if ($expected -cnotin $executed) { throw "Expected JUnit test did not execute: $expected" }
    }
    [pscustomobject]@{ Files=$files; Executed=$executed }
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

function Test-AgentsMdByteBudget([string]$Body,[int]$MaxBytes=22000) {
    $problems=[System.Collections.Generic.List[string]]::new()
    $byteCount=if([string]::IsNullOrEmpty($Body)){0}else{[System.Text.Encoding]::UTF8.GetByteCount($Body)}
    if($byteCount -gt $MaxBytes){
        $problems.Add("AGENTS.md exceeds UTF-8 byte ceiling ($byteCount > $MaxBytes bytes; Antigravity truncates files at 24000 bytes)")
    }
    $problems
}

function Test-AgentNativeDefinition([string]$AgentName,[string]$Body) {
    $problems=[System.Collections.Generic.List[string]]::new()
    if([string]::IsNullOrEmpty($Body) -or $Body -notmatch '\A---\r?\n(?<fm>[\s\S]*?)\r?\n---(?:\r?\n|\z)'){
        $problems.Add("$AgentName : missing or malformed YAML frontmatter")
        return $problems
    }
    $allowedKeys=@('name','description','model','mainAgent','subagent','inheritMcp','inheritScopes','commandExecutionPolicy','excludeDefaultComponents','tools')
    $requiredKeys=@('name','description','model','subagent','inheritMcp','inheritScopes','commandExecutionPolicy','excludeDefaultComponents','tools')
    $allowedModels=@('inherit','flash_lite','flash','pro')
    $allowedTools=@('read_file','send_message')
    $parsed=@{}
    $toolList=[System.Collections.Generic.List[string]]::new()
    $inTools=$false
    $toolSyntaxError=$false
    foreach($rawLine in ($matches['fm'] -split '\r?\n')){
        if(-not $rawLine.Trim() -or $rawLine.TrimStart().StartsWith('#')){ continue }
        if($inTools -and $rawLine -match '^\s+-\s*(.+?)\s*$'){
            $toolItem=$matches[1].Trim().Trim('"').Trim("'")
            if($toolItem){ $toolList.Add($toolItem) }
            continue
        }
        $inTools=$false
        if($rawLine -match '^([A-Za-z_][A-Za-z0-9_]*):\s*(.*)$'){
            $key=$matches[1]; $val=$matches[2].Trim()
            if($key -ceq 'inheritCustomizations'){
                $problems.Add("$AgentName : inheritCustomizations conflicts with inheritScopes and is prohibited")
                continue
            }
            if($key -cnotin $allowedKeys){
                $problems.Add("$AgentName : unsupported frontmatter key '$key'")
                continue
            }
            if($parsed.ContainsKey($key)){
                $problems.Add("$AgentName : duplicate frontmatter key '$key'")
                continue
            }
            $parsed[$key]=$val.Trim('"').Trim("'")
            if($key -ceq 'tools'){
                if($val){
                    $problems.Add("$AgentName : tools must be a YAML list of allowed read-only tools")
                    $toolSyntaxError=$true
                } else {
                    $inTools=$true
                }
            }
        } else {
            $problems.Add("$AgentName : unsupported frontmatter line '$rawLine'")
        }
    }
    foreach($req in $requiredKeys){
        if(-not $parsed.ContainsKey($req)){
            $problems.Add("$AgentName : missing required frontmatter key '$req'")
        }
    }
    if($parsed.ContainsKey('name') -and $parsed['name'] -cne $AgentName){
        $problems.Add("$AgentName : frontmatter name '$($parsed['name'])' does not match filename")
    }
    if($parsed.ContainsKey('description') -and -not $parsed['description']){
        $problems.Add("$AgentName : description must be non-empty")
    }
    if($parsed.ContainsKey('model') -and $parsed['model'] -cnotin $allowedModels){
        $problems.Add("$AgentName : invalid model '$($parsed['model'])' (expected inherit|flash_lite|flash|pro)")
    }
    if($parsed.ContainsKey('mainAgent') -and $parsed['mainAgent'] -cnotin @('true','false')){
        $problems.Add("$AgentName : mainAgent must be true or false")
    }
    if($parsed.ContainsKey('subagent') -and $parsed['subagent'] -cne 'true'){
        $problems.Add("$AgentName : subagent must be true")
    }
    if($parsed.ContainsKey('inheritMcp') -and $parsed['inheritMcp'] -cne 'false'){
        $problems.Add("$AgentName : inheritMcp must be false for read-only isolation")
    }
    if($parsed.ContainsKey('inheritScopes') -and $parsed['inheritScopes'] -cne 'none'){
        $problems.Add("$AgentName : inheritScopes must be none for hook isolation")
    }
    if($parsed.ContainsKey('commandExecutionPolicy') -and $parsed['commandExecutionPolicy'] -cne 'off'){
        $problems.Add("$AgentName : commandExecutionPolicy must be off")
    }
    if($parsed.ContainsKey('excludeDefaultComponents') -and $parsed['excludeDefaultComponents'] -cne 'true'){
        $problems.Add("$AgentName : excludeDefaultComponents must be true")
    }
    if($parsed.ContainsKey('tools') -and -not $toolSyntaxError){
        if($toolList.Count -eq 0){
            $problems.Add("$AgentName : tools list must include read_file/send_message")
        }
        foreach($toolName in $toolList){
            if($toolName -cnotin $allowedTools){
                $problems.Add("$AgentName : disallowed tool '$toolName'")
            }
        }
    }
    $problems
}
