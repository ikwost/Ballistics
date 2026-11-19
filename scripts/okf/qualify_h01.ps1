param(
    [Parameter(Mandatory)][ValidatePattern('\A([0-9a-f]{40}|[0-9a-f]{64})\z')][string]$Revision,
    [ValidateNotNullOrEmpty()][string]$Root
)

$ErrorActionPreference = 'Stop'
if (-not $PSBoundParameters.ContainsKey('Root')) { $Root = Join-Path $PSScriptRoot '../..' }
$Root = [IO.Path]::GetFullPath($Root)

function Invoke-H01Git([string[]]$GitArguments) {
    $result = & git -C $Root --no-replace-objects @GitArguments
    if ($LASTEXITCODE -ne 0) { throw "H01 Git input unavailable with exit $LASTEXITCODE" }
    $result
}

function Resolve-H01Input([string]$Relative) {
    if ($Relative -cnotmatch '\A[A-Za-z0-9._-]+(?:/[A-Za-z0-9._-]+)*\z' -or
        @($Relative.Split('/') | Where-Object { $_ -in @('.','..') }).Count) {
        throw "Invalid H01 input path: $Relative"
    }
    $current = [IO.DirectoryInfo]::new($Root)
    if (-not $current.Exists -or ($current.Attributes -band [IO.FileAttributes]::ReparsePoint)) {
        throw 'H01 root must be an ordinary directory'
    }
    foreach ($part in $Relative.Split('/')) {
        if ($current -isnot [IO.DirectoryInfo]) { throw "H01 input parent is not a directory: $Relative" }
        $match = @($current.GetFileSystemInfos($part) | Where-Object { $_.Name -ceq $part })
        if ($match.Count -ne 1 -or ($match[0].Attributes -band [IO.FileAttributes]::ReparsePoint)) {
            throw "H01 input is unavailable at its exact path: $Relative"
        }
        $current = $match[0]
    }
    if ($current -isnot [IO.FileInfo]) { throw "H01 input is not a file: $Relative" }
    $current
}

function Get-H01CandidateInputs([string[]]$Paths) {
    $inventory = [ordered]@{}
    $lines = @(Invoke-H01Git (@('ls-tree','--full-tree','-r','-l',$Revision,'--') + $Paths))
    foreach ($line in $lines) {
        if ($line -cnotmatch '\A10(?:0644|0755) blob ([0-9a-f]+)\s+(\d+)\t([A-Za-z0-9._/-]+)\z') {
            throw 'Unsupported H01 Git tree member'
        }
        $path = $Matches[3]
        $oid = $Matches[1]
        $gitSize = [long]$Matches[2]
        if ($path -cnotin $Paths -or $inventory.Contains($path)) { throw "Unexpected H01 Git member: $path" }
        $file = Resolve-H01Input $path
        $digest = (Get-FileHash -Algorithm SHA256 -LiteralPath $file.FullName).Hash.ToLowerInvariant()
        $storage = 'git-blob'
        $pointer = @()
        if ($gitSize -le 1024) { $pointer = @(Invoke-H01Git @('cat-file','blob',$oid)) }
        if ($pointer.Count -and $pointer[0] -ceq 'version https://git-lfs.github.com/spec/v1') {
            if ($pointer.Count -ne 3 -or $pointer[1] -cnotmatch '\Aoid sha256:([0-9a-f]{64})\z') {
                throw "Unsupported H01 Git LFS pointer: $path"
            }
            $expectedDigest = $Matches[1]
            if ($pointer[2] -cnotmatch '\Asize (\d+)\z' -or [long]$Matches[1] -ne $file.Length -or
                $expectedDigest -cne $digest) {
                throw "Hydrated H01 bytes differ from the immutable Git LFS pointer: $path"
            }
            $storage = 'git-lfs-payload'
        } else {
            $actual = @(Invoke-H01Git @('hash-object','--no-filters','--',$file.FullName))
            if ($actual.Count -ne 1 -or $actual[0] -cne $oid -or $file.Length -ne $gitSize) {
                throw "H01 worktree bytes differ from the immutable Git blob: $path"
            }
        }
        $inventory[$path] = [ordered]@{ gitPath=$path; blob=$oid; sha256=$digest; bytes=$file.Length; storage=$storage }
    }
    if ($inventory.Count -ne $Paths.Count) { throw 'Incomplete H01 Git input inventory' }
    $inventory
}

$oldLazyFetch = $env:GIT_NO_LAZY_FETCH
try {
    $env:GIT_NO_LAZY_FETCH = '1'
    $canonicalRoot = [IO.Path]::GetFullPath((Invoke-H01Git @('rev-parse','--show-toplevel')))
    if ($canonicalRoot -cne $Root) { throw 'H01 root must be the Git checkout root' }
    if ((Invoke-H01Git @('rev-parse','--verify',"$Revision^{commit}")) -cne $Revision) {
        throw 'H01 requires the exact immutable Git commit ID'
    }
    $tree = Invoke-H01Git @('rev-parse','--verify',"$Revision^{tree}")
    $helpers = @('scripts/agent/common.ps1','scripts/agent/documentation.psd1')
    $verifiedHelpers = Get-H01CandidateInputs $helpers
    . (Resolve-H01Input $helpers[0]).FullName
    $configuration = $script:AgentDocManifest
    $native = @($configuration.NativeLogResolutions | Where-Object {
        $_.Manifest -ceq 'docs/audits/math/reference/native-log-resolution-v1/resolution-manifest.json'
    })
    if ($native.Count -ne 1) { throw 'Expected exactly one H01 native log registration' }
    $supplement = @($configuration.NativeMetadataViews | Where-Object { $_.ParentManifest -ceq $native[0].Manifest })
    if ($supplement.Count -ne 1) { throw 'Expected exactly one H01 metadata supplement' }
    $manifests = @($native[0].Manifest,$supplement[0].Manifest)
    $registered = Get-H01CandidateInputs $manifests
    foreach ($row in @($native[0],$supplement[0])) {
        if ($registered[$row.Manifest].sha256.ToUpperInvariant() -cne $row.Sha256) {
            throw "H01 manifest differs from its registered SHA-256: $($row.Manifest)"
        }
    }

    $parent = Read-AgentText (Resolve-H01Input $manifests[0]).FullName | ConvertFrom-Json
    $metadata = Read-AgentText (Resolve-H01Input $manifests[1]).FullName | ConvertFrom-Json
    $livePaths = @($parent.artifacts | ForEach-Object { $parent.originalRoot + '/' + $_.path })
    $prefixes = @($metadata.views | ForEach-Object { $_.prefixPath })
    $paths = @($helpers + $manifests + @($parent.archivePath) + $livePaths + $prefixes | Sort-Object -Unique)
    $before = Get-H01CandidateInputs $paths
    foreach ($path in $helpers + $manifests) {
        $previous = if ($path -cin $helpers) { $verifiedHelpers[$path] } else { $registered[$path] }
        if ($before[$path].sha256 -cne $previous.sha256) { throw "H01 qualifying input changed: $path" }
    }

    $qualified = Test-NativeMetadataRegistrations $Root $supplement $native
    if (@($qualified.Problems).Count -or -not $qualified.Qualification.Count) {
        throw ("H01 metadata qualification failed: " + ($qualified.Problems -join ' | '))
    }
    $problems = @(Test-NativeLogResolution $Root $native[0] $qualified.Qualification)
    if ($problems.Count) { throw ("H01 native log qualification failed: " + ($problems -join ' | ')) }

    $after = Get-H01CandidateInputs $paths
    if (($before | ConvertTo-Json -Depth 10 -Compress) -cne ($after | ConvertTo-Json -Depth 10 -Compress)) {
        throw 'H01 inputs changed during validation'
    }
    $records = foreach ($artifact in $parent.artifacts) {
        $logical = $parent.originalRoot + '/' + $artifact.path
        $view = if ($artifact.path -ceq $qualified.Qualification.ArchiveEntry) {
            'registered-metadata-view'
        } elseif ($artifact.path -cin @($parent.views.archiveEntry)) {
            'strict-utf8-conversion'
        } else { 'byte-exact-live' }
        [ordered]@{
            member=$artifact.path; sha256=$artifact.sha256.ToLowerInvariant(); bytes=[long]$artifact.bytes
            logicalGitPath=$logical; liveView=$view; live=$after[$logical]
        }
    }
    [ordered]@{
        schema=1; family='H01'; verdict='PASS'; revision=$Revision; tree=$tree
        validators=@('Test-NativeMetadataRegistrations','Test-NativeLogResolution')
        registration=[ordered]@{
            parentManifest=$after[$manifests[0]]; metadataManifest=$after[$manifests[1]]
            sourceManifestMember=$parent.sourceManifestEntry
            sourceManifestSha256=$parent.sourceManifestSha256.ToLowerInvariant()
        }
        archive=$after[$parent.archivePath]; inputs=@($after.Values); records=@($records)
    } | ConvertTo-Json -Depth 12
} finally {
    $env:GIT_NO_LAZY_FETCH = $oldLazyFetch
}
