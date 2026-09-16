param(
    [ValidatePattern('^[A-Za-z_][A-Za-z0-9_]*$')][string]$Table='target_analyses',
    [ValidateRange(1,1000)][int]$Limit=5, [string]$Query='',
    [string]$Snapshot, [Alias('Serial')][string]$Device,
    [string]$Sqlite='sqlite3'
)
$ErrorActionPreference='Stop'
. (Join-Path $PSScriptRoot 'common.ps1')
$temp=$null; $remote=$null; $code=1
try {
    $sqliteCommand=Get-Command $Sqlite -ErrorAction Stop
    if (-not $Snapshot) {
        $Device=Resolve-AgentDevice $Device
        $token=[guid]::NewGuid().ToString('N')
        $remote="cache/agent_db_$token.db"
        # SQLite's online backup reads a consistent committed view, including WAL.
        & adb -s $Device shell "run-as com.eli.ballisticspec sqlite3 -readonly databases/target_analysis_database '.backup $remote'" > $null 2>&1
        if ($LASTEXITCODE -ne 0) { throw 'On-device sqlite3 backup unavailable. Supply -Snapshot from a consistent SQLite backup; a live main-file copy is unsupported.' }
        $temp=Join-Path ([System.IO.Path]::GetTempPath()) "agent_db_$token.db"
        $psi=[System.Diagnostics.ProcessStartInfo]::new()
        $psi.FileName=(Get-Command adb).Source
        if ($Device -notmatch '^[A-Za-z0-9_.:-]+$') { throw 'Unsupported device serial characters' }
        $psi.Arguments="-s $Device exec-out run-as com.eli.ballisticspec cat $remote"
        $psi.UseShellExecute=$false; $psi.RedirectStandardOutput=$true
        $process=[System.Diagnostics.Process]::Start($psi)
        try {
            $stream=[System.IO.File]::Create($temp)
            try { $process.StandardOutput.BaseStream.CopyTo($stream) } finally { $stream.Dispose() }
            $process.WaitForExit()
            if ($process.ExitCode -ne 0) { throw 'Database backup extraction failed' }
        } finally { $process.Dispose() }
        $Snapshot=$temp
    }
    if (-not (Test-Path -LiteralPath $Snapshot -PathType Leaf) -or (Get-Item -LiteralPath $Snapshot).Length -lt 100) { throw 'Snapshot missing or invalid' }
    $sql=if ($Query) { $Query } else { "SELECT * FROM $Table LIMIT $Limit;" }
    & $sqliteCommand.Source -readonly -header -column $Snapshot $sql
    $code=$LASTEXITCODE
} catch { Write-Host "FAIL: $_"; $code=1 }
finally {
    if ($temp) { Remove-Item -LiteralPath $temp -ErrorAction SilentlyContinue }
    if ($remote) { & adb -s $Device shell run-as com.eli.ballisticspec rm -f $remote > $null 2>&1 }
}
exit $code
