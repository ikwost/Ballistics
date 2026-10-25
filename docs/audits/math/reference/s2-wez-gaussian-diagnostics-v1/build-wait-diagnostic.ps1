# Explicit bounded read-only diagnostic for the two root-observed Java processes.
$ErrorActionPreference = 'Stop'
$s2WaitRows = @()
foreach ($s2WaitPid in @(33300,15180)) {
    $s2WaitProcess = Get-CimInstance Win32_Process -Filter "ProcessId=$s2WaitPid" -ErrorAction SilentlyContinue
    if ($null -eq $s2WaitProcess) { continue }
    $s2WaitRole = 'unclassified Java; command line withheld'
    foreach ($s2WaitMain in @('GradleWrapperMain','GradleDaemon','GradleWorkerMain','KotlinCompileDaemon')) {
        if ($s2WaitProcess.CommandLine -match [regex]::Escape($s2WaitMain)) { $s2WaitRole = $s2WaitMain; break }
    }
    $s2WaitRows += [ordered]@{ pid=$s2WaitPid; parent_pid=$s2WaitProcess.ParentProcessId; name=$s2WaitProcess.Name; role=$s2WaitRole }
}
$s2WaitGradleRoot = if ($env:GRADLE_USER_HOME) { $env:GRADLE_USER_HOME } else { Join-Path $env:USERPROFILE '.gradle' }
$s2WaitDaemonRoot = Join-Path $s2WaitGradleRoot 'daemon'
$s2WaitLogs = @()
if (Test-Path -LiteralPath $s2WaitDaemonRoot) {
    foreach ($s2WaitVersion in @(Get-ChildItem -LiteralPath $s2WaitDaemonRoot -Directory)) {
        foreach ($s2WaitPid in @(33300,15180)) {
            $s2WaitLog = Join-Path $s2WaitVersion.FullName "daemon-$s2WaitPid.out.log"
            if (-not (Test-Path -LiteralPath $s2WaitLog -PathType Leaf)) { continue }
            $s2WaitTail = @(Get-Content -LiteralPath $s2WaitLog -Tail 60)
            $s2WaitSafe = @()
            foreach ($s2WaitLine in $s2WaitTail) {
                if ($s2WaitLine -match '(?i)password|token|secret|credential|environment|env variables|ConfigureBuildEnvironment|daemon context|DefaultDaemonContext') { continue }
                if ($s2WaitLine -notmatch '(?i)waiting|lock|download|could not|resolv|executing|task|starting|timeout|timed out|repository|build|connect|thread|daemon') { continue }
                $s2WaitRedacted = [regex]::Replace($s2WaitLine, '(https?://)[^/@\s]+@', '$1[redacted]@')
                $s2WaitRedacted = [regex]::Replace($s2WaitRedacted, '(https?://[^\s?]+)\?[^\s]+', '$1?[redacted]')
                $s2WaitSafe += $s2WaitRedacted
            }
            $s2WaitLogs += [ordered]@{ path=$s2WaitLog; last_write_utc=(Get-Item -LiteralPath $s2WaitLog).LastWriteTimeUtc.ToString('o'); filtered_tail=$s2WaitSafe }
        }
    }
}
$s2WaitResult = [ordered]@{
    checked_utc=[DateTime]::UtcNow.ToString('o'); processes=$s2WaitRows; daemon_logs=$s2WaitLogs
    scope='Two root-observed Java PIDs and exact corresponding Gradle daemon log names only. Command lines/env values withheld; filtered/redacted log view, not complete logs or stage proof. No mutations, kills, downloads or parallel Gradle.'
}
$s2WaitUtf8 = New-Object System.Text.UTF8Encoding($false)
$s2WaitJson = ($s2WaitResult | ConvertTo-Json -Depth 8) + "`n"
$s2WaitPath = Join-Path $PSScriptRoot 'build-wait-diagnostic.json'
$s2WaitStream = New-Object System.IO.FileStream($s2WaitPath,[System.IO.FileMode]::CreateNew,[System.IO.FileAccess]::Write)
try { $s2WaitBytes=$s2WaitUtf8.GetBytes($s2WaitJson); $s2WaitStream.Write($s2WaitBytes,0,$s2WaitBytes.Length) } finally { $s2WaitStream.Dispose() }
$s2WaitJson
