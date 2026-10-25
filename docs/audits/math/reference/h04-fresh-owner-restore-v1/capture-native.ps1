param([Parameter(Mandatory=$true)][ValidatePattern('^[a-z0-9-]+$')][string]$Attempt)
$ErrorActionPreference = 'Stop'
$enc = [Text.UTF8Encoding]::new($false)
$root = (Resolve-Path (Join-Path $PSScriptRoot '../../../../../')).Path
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
    foreach($record in $sources.files) {
        if (($sourcePins | Where-Object path -CEQ $record.path).sha256 -cne $record.sha256) { throw ('Source pin changed: '+$record.path) }
    }
}
Push-Location $root
try {
    Capture-Pins 'pre'
    $start = [DateTime]::UtcNow
    $temporary = Join-Path ([IO.Path]::GetTempPath()) ('ballisticspec-h04-' + [guid]::NewGuid().ToString('N'))
    [void](New-Item -ItemType Directory -Path $temporary)
    $stdoutPath = Join-Path $temporary 'stdout.txt'
    $stderrPath = Join-Path $temporary 'stderr.txt'
    $command = '[Console]::OutputEncoding=[Text.UTF8Encoding]::new($false); & ./scripts/agent/run_test.ps1 -Module :app -Class HitFactorLifetimeBoundaryTest -q; exit $LASTEXITCODE'
    $encoded = [Convert]::ToBase64String([Text.Encoding]::Unicode.GetBytes($command))
    $info = [Diagnostics.ProcessStartInfo]::new()
    $info.FileName = 'powershell.exe'
    $info.Arguments = '-NoProfile -ExecutionPolicy Bypass -EncodedCommand ' + $encoded
    $info.WorkingDirectory = $root
    $info.UseShellExecute = $false
    $info.CreateNoWindow = $true
    $info.RedirectStandardOutput = $true
    $info.RedirectStandardError = $true
    $info.StandardOutputEncoding = $enc
    $info.StandardErrorEncoding = $enc
    $process = [Diagnostics.Process]::new()
    $process.StartInfo = $info
    $outFile = [IO.File]::Open($stdoutPath,[IO.FileMode]::CreateNew)
    $errFile = [IO.File]::Open($stderrPath,[IO.FileMode]::CreateNew)
    try {
        [void]$process.Start()
        $outCopy = $process.StandardOutput.BaseStream.CopyToAsync($outFile)
        $errCopy = $process.StandardError.BaseStream.CopyToAsync($errFile)
        $process.WaitForExit()
        $outCopy.GetAwaiter().GetResult()
        $errCopy.GetAwaiter().GetResult()
        $nativeExit = $process.ExitCode
    } finally {
        $outFile.Dispose()
        $errFile.Dispose()
        $process.Dispose()
    }
    # Copy only after process/streams are closed; preserve TEMP originals for diagnostics.
    Copy-Item -LiteralPath $stdoutPath -Destination (Join-Path $destination 'native-stdout.txt')
    Copy-Item -LiteralPath $stderrPath -Destination (Join-Path $destination 'native-stderr.txt')
    $xml = Join-Path $root 'app/build/test-results/testDebugUnitTest/TEST-com.eli.ballisticspec.ui.navigation.HitFactorLifetimeBoundaryTest.xml'
    $freshXml = (Test-Path -LiteralPath $xml -PathType Leaf) -and ((Get-Item -LiteralPath $xml).LastWriteTimeUtc -ge $start)
    $xmlHash = $null
    if ($freshXml) {
        Copy-Item -LiteralPath $xml -Destination (Join-Path $destination 'test-result.xml')
        $xmlHash = (Get-FileHash -LiteralPath $xml -Algorithm SHA256).Hash
    }
    Write-Utf8 'native-outcome.json' ([ordered]@{
        command='./scripts/agent/run_test.ps1 -Module :app -Class HitFactorLifetimeBoundaryTest -q'
        startUtc=$start.ToString('o');endUtc=[DateTime]::UtcNow.ToString('o');nativeExitCode=$nativeExit
        freshTargetXml=$freshXml;xmlSha256=$xmlHash;closedStreamTempDirectory=$temporary
    } | ConvertTo-Json)
    Capture-Pins 'post'
    Write-Output ('Native exit: '+$nativeExit+'; fresh target XML: '+$freshXml+'; evidence: '+$destination)
    exit $nativeExit
} finally { Pop-Location }
