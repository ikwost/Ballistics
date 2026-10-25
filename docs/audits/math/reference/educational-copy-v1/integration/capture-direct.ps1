param(
    [Parameter(Mandatory=$true)][ValidatePattern('^[a-z0-9-]+$')][string]$Attempt,
    [ValidateSet('ParameterExplanationPhysicalCopyTest','ResourcePresentationSemanticTest','AllLanguagesStringParityTest','ParameterExplanationDistanceWithdrawalTest','ParameterExplanationDistanceCallerTest')][string]$Class = 'ParameterExplanationPhysicalCopyTest'
)
$ErrorActionPreference = 'Stop'
$enc = [Text.UTF8Encoding]::new($false)
$root = (Resolve-Path (Join-Path $PSScriptRoot '../../../../../../')).Path
$classNames = @{
    'ParameterExplanationPhysicalCopyTest' = 'com.eli.ballisticspec.ui.picker.ParameterExplanationPhysicalCopyTest'
    'ResourcePresentationSemanticTest' = 'com.eli.ballisticspec.util.ResourcePresentationSemanticTest'
    'AllLanguagesStringParityTest' = 'com.eli.ballisticspec.util.AllLanguagesStringParityTest'
    'ParameterExplanationDistanceWithdrawalTest' = 'com.eli.ballisticspec.ui.picker.ParameterExplanationDistanceWithdrawalTest'
    'ParameterExplanationDistanceCallerTest' = 'com.eli.ballisticspec.ui.picker.ParameterExplanationDistanceCallerTest'
}
$fullClassName = $classNames[$Class]
$destination = Join-Path $PSScriptRoot $Attempt
if (Test-Path -LiteralPath $destination) { throw 'Attempt evidence already exists; preserve it.' }
[void](New-Item -ItemType Directory -Path $destination)
function Write-Utf8([string]$Name,[string]$Value) {
    [IO.File]::WriteAllText((Join-Path $destination $Name), $Value, $enc)
}
function Capture-Pins([string]$Name) {
    $baseline = Get-Content -LiteralPath (Join-Path $PSScriptRoot 'baseline.json') -Raw | ConvertFrom-Json
    $changed = @(foreach($record in $baseline.files) {
        $path = Join-Path $root $record.path
        if (!(Test-Path -LiteralPath $path -PathType Leaf)) { $record.path + ':MISSING'; continue }
        if ((Get-FileHash -LiteralPath $path -Algorithm SHA256).Hash -cne $record.sha256) { $record.path + ':CHANGED' }
    })
    $sources = Get-Content -LiteralPath (Join-Path $PSScriptRoot 'source-manifest.json') -Raw | ConvertFrom-Json
    $sourcePins = @(foreach($record in $sources.files) {
        $path = Join-Path $root $record.path
        [ordered]@{path=$record.path;sha256=(Get-FileHash -LiteralPath $path -Algorithm SHA256).Hash}
    })
    Write-Utf8 "$Name-status.txt" ((& git -C $root status --porcelain=v1 --untracked-files=all | Out-String))
    $head = & git -C $root rev-parse HEAD
    $index = (Get-FileHash -LiteralPath (Join-Path $root '.git/index') -Algorithm SHA256).Hash
    $shared = @(Get-ChildItem -LiteralPath (Join-Path $root '.git') -Filter 'sharedindex.*' | ForEach-Object {
        [ordered]@{path=$_.Name;sha256=(Get-FileHash -LiteralPath $_.FullName -Algorithm SHA256).Hash}
    })
    Write-Utf8 "$Name-pins.json" ([ordered]@{head=$head;indexSha256=$index;sharedIndexes=$shared;inheritedChanges=$changed;sources=$sourcePins} | ConvertTo-Json -Depth 7)
    if ($changed.Count -gt 0) { throw 'Inherited content changed; inspect preserved pins.' }
    if ($index -cne $baseline.indexSha256) { throw 'Git index changed; inspect preserved pins.' }
    foreach($record in $sources.files) {
        if (($sourcePins | Where-Object path -CEQ $record.path).sha256 -cne $record.sha256) { throw ('Source pin changed: '+$record.path) }
    }
}
Push-Location $root
try {
    Capture-Pins 'pre'
    $start = [DateTime]::UtcNow
    $temporary = Join-Path ([IO.Path]::GetTempPath()) ('ballisticspec-educational-copy-' + [guid]::NewGuid().ToString('N'))
    [void](New-Item -ItemType Directory -Path $temporary)
    $rawPath = Join-Path $temporary 'combined-output.raw'
    $global:LASTEXITCODE = $null
    & ./scripts/agent/run_test.ps1 -Module :app -Class $Class -q *> $rawPath
    $nativeExit = $LASTEXITCODE
    if ($null -eq $nativeExit) { throw 'Named runner returned no exit code.' }
    # Redirection has closed. Preserve raw host encoding and a separate decoded view.
    Add-Type -AssemblyName System.IO.Compression
    Add-Type -AssemblyName System.IO.Compression.FileSystem
    $archive = [IO.Compression.ZipFile]::Open((Join-Path $destination 'native-output-raw.zip'), [IO.Compression.ZipArchiveMode]::Create)
    try {
        [void][IO.Compression.ZipFileExtensions]::CreateEntryFromFile($archive, $rawPath, 'combined-output.raw')
    } finally { $archive.Dispose() }
    $reader = [IO.StreamReader]::new($rawPath, [Text.Encoding]::UTF8, $true)
    try {
        $view = $reader.ReadToEnd()
        $rawEncoding = $reader.CurrentEncoding.WebName
    } finally { $reader.Dispose() }
    Write-Utf8 'native-output-view.txt' $view
    Write-Utf8 'output-encoding.json' ([ordered]@{
        rawEntry='native-output-raw.zip!combined-output.raw'
        rawSha256=(Get-FileHash -LiteralPath $rawPath -Algorithm SHA256).Hash
        detectedEncoding=$rawEncoding;view='native-output-view.txt'
        viewSha256=(Get-FileHash -LiteralPath (Join-Path $destination 'native-output-view.txt') -Algorithm SHA256).Hash
        qualification='Merged PowerShell streams; UTF-8 view is decoded, not raw-byte identical.'
    } | ConvertTo-Json)
    $xml = Join-Path $root ('app/build/test-results/testDebugUnitTest/TEST-' + $fullClassName + '.xml')
    $freshXml = (Test-Path -LiteralPath $xml -PathType Leaf) -and ((Get-Item -LiteralPath $xml).LastWriteTimeUtc -ge $start)
    $xmlHash = $null
    if ($freshXml) {
        Copy-Item -LiteralPath $xml -Destination (Join-Path $destination 'test-result.xml')
        $xmlHash = (Get-FileHash -LiteralPath $xml -Algorithm SHA256).Hash
    }
    Write-Utf8 'native-outcome.json' ([ordered]@{
        command="./scripts/agent/run_test.ps1 -Module :app -Class $Class -q"
        startUtc=$start.ToString('o');endUtc=[DateTime]::UtcNow.ToString('o');nativeExitCode=$nativeExit
        freshTargetXml=$freshXml;xmlSha256=$xmlHash;closedStreamTempDirectory=$temporary
    } | ConvertTo-Json)
    Capture-Pins 'post'
    Write-Output ('Native exit: '+$nativeExit+'; fresh target XML: '+$freshXml+'; evidence: '+$destination)
    exit $nativeExit
} finally { Pop-Location }
