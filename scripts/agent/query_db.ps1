param(
    [string]$Table = "target_analyses",
    [int]$Limit = 5,
    [string]$Query = ""
)

$pkg = "com.eli.ballisticspec"
$dbName = "target_analysis_database"
$tempDb = "$env:TEMP\agent_target_db.db"

try {
    # Extract binary stream safely bypassing PowerShell string redirection
    $psi = New-Object System.Diagnostics.ProcessStartInfo
    $psi.FileName = "adb"
    $psi.Arguments = "exec-out run-as $pkg cat databases/$dbName"
    $psi.UseShellExecute = $false
    $psi.RedirectStandardOutput = $true
    $p = [System.Diagnostics.Process]::Start($psi)
    $fs = [System.IO.File]::Create($tempDb)
    $p.StandardOutput.BaseStream.CopyTo($fs)
    $fs.Close()
    $p.WaitForExit()

    if (-not (Test-Path $tempDb) -or (Get-Item $tempDb).Length -eq 0) {
        Write-Host "ERROR: Database not accessible or empty. Ensure app has run once."
        exit 1
    }

    $sqlitePath = (Get-Command sqlite3.exe -ErrorAction SilentlyContinue).Source
    if (-not $sqlitePath) {
        $sqlitePath = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\sqlite3.exe"
    }

    $sql = if ($Query) { $Query } else { "SELECT * FROM $Table LIMIT $Limit;" }
    & $sqlitePath -header -column $tempDb $sql
} finally {
    Remove-Item $tempDb -ErrorAction SilentlyContinue
}
