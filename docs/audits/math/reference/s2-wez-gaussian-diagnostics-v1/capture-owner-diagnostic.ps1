# Bounded identity query only; never output unrelated command lines or terminate.
$ErrorActionPreference='Stop'
$s2OwnerCandidates=@(Get-CimInstance Win32_Process -Filter "Name='python.exe' OR Name='powershell.exe' OR Name='cmd.exe'")
$s2OwnerPython=@($s2OwnerCandidates | Where-Object { $_.Name -eq 'python.exe' -and $_.CommandLine -match 's2-wez-gaussian-diagnostics-v1[\\/]packet_tools\.py' -and $_.CommandLine -match '\srun(\s|$)' })
$s2OwnerRows=@()
foreach ($s2OwnerProcess in $s2OwnerPython) {
    $s2OwnerRows += [ordered]@{ pid=$s2OwnerProcess.ProcessId; parent_pid=$s2OwnerProcess.ParentProcessId; role='exact S2 packet_tools.py run capture Python'; name=$s2OwnerProcess.Name; created_utc=$s2OwnerProcess.CreationDate.ToUniversalTime().ToString('o'); identity_match=$true }
    foreach ($s2OwnerChild in @($s2OwnerCandidates | Where-Object { $_.ParentProcessId -eq $s2OwnerProcess.ProcessId -and $_.Name -eq 'powershell.exe' -and $_.CommandLine -match 'run_test\.ps1' -and $_.CommandLine -match 'WezGaussianAcceptanceTest' -and $_.CommandLine -match ':core:domain' })) {
        $s2OwnerRows += [ordered]@{ pid=$s2OwnerChild.ProcessId; parent_pid=$s2OwnerChild.ParentProcessId; role='exact named S2 runner PowerShell child'; name=$s2OwnerChild.Name; created_utc=$s2OwnerChild.CreationDate.ToUniversalTime().ToString('o'); identity_match=$true }
        foreach ($s2OwnerBatch in @($s2OwnerCandidates | Where-Object { $_.ParentProcessId -eq $s2OwnerChild.ProcessId -and $_.Name -eq 'cmd.exe' -and $_.CommandLine -match 'gradlew\.bat' -and $_.CommandLine -match 'WezGaussianAcceptanceTest' })) {
            $s2OwnerRows += [ordered]@{ pid=$s2OwnerBatch.ProcessId; parent_pid=$s2OwnerBatch.ParentProcessId; role='exact named S2 Gradle wrapper batch child'; name=$s2OwnerBatch.Name; created_utc=$s2OwnerBatch.CreationDate.ToUniversalTime().ToString('o'); identity_match=$true }
        }
    }
}
$s2OwnerResult=[ordered]@{ checked_utc=[DateTime]::UtcNow.ToString('o'); matched=$s2OwnerRows; scope='Only exact own S2 capture Python and parent-linked named runner children reported; unrelated arguments/env withheld. Read-only identity query; no kill, attach, retry or VM mutation.' }
$s2OwnerJson=($s2OwnerResult|ConvertTo-Json -Depth 6)+"`n"
$s2OwnerEncoding=New-Object System.Text.UTF8Encoding($false)
$s2OwnerFile=Join-Path $PSScriptRoot 'capture-owner-diagnostic.json'
$s2OwnerStream=New-Object System.IO.FileStream($s2OwnerFile,[System.IO.FileMode]::CreateNew,[System.IO.FileAccess]::Write)
try { $s2OwnerBytes=$s2OwnerEncoding.GetBytes($s2OwnerJson);$s2OwnerStream.Write($s2OwnerBytes,0,$s2OwnerBytes.Length) } finally { $s2OwnerStream.Dispose() }
$s2OwnerJson
