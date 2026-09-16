param([string]$Root=[System.IO.Path]::GetFullPath((Join-Path $PSScriptRoot '../..')))
$ErrorActionPreference='Stop'
. (Join-Path $PSScriptRoot 'common.ps1')
try {
    $git=Get-Command git -ErrorAction SilentlyContinue
    if (-not $git -and $env:OS -eq 'Windows_NT') {
        $git=Get-Item -LiteralPath 'C:/Program Files/Git/cmd/git.exe' -ErrorAction Stop
    }
    $exe=if ($git.Source) { $git.Source } else { $git.FullName }
    $raw=& $exe -C $Root rev-parse --git-path hooks/pre-commit
    if ($LASTEXITCODE -ne 0) { throw 'Cannot resolve Git hook path' }
    $hook=if ([System.IO.Path]::IsPathRooted($raw)) { $raw } else { Join-Path $Root $raw }
    $hook=[System.IO.Path]::GetFullPath($hook)
    $body=@'
#!/bin/sh
# BallisticSpec documentation gate v2
if command -v pwsh >/dev/null 2>&1; then
    exec pwsh -NoProfile -File ./scripts/agent/verify_docs.ps1
elif command -v powershell.exe >/dev/null 2>&1; then
    exec powershell.exe -NoProfile -ExecutionPolicy Bypass -File ./scripts/agent/verify_docs.ps1
else
    echo "PowerShell is required for the documentation hook." >&2
    exit 1
fi
'@
    $body=$body.Replace([string][char]13,'').TrimEnd()+[char]10
    if (Test-Path -LiteralPath $hook) {
        if ((Read-AgentText $hook) -ceq $body) {
            if ($env:OS -ne 'Windows_NT') {
                & chmod +x $hook
                if ($LASTEXITCODE -ne 0) { throw "Hook executable permission failed: $hook" }
            }
            Write-Host 'PASS: documentation hook already installed'; exit 0
        }
        throw "Existing hook preserved at $hook. Integrate the docs gate into that hook manually."
    }
    $directory=Split-Path $hook -Parent
    if (-not (Test-Path -LiteralPath $directory)) { $null=New-Item -ItemType Directory -Path $directory }
    # CreateNew prevents overwriting a hook created between inspection and writing.
    $stream=[System.IO.File]::Open($hook,[System.IO.FileMode]::CreateNew)
    try { $bytes=[System.Text.UTF8Encoding]::new($false).GetBytes($body); $stream.Write($bytes,0,$bytes.Length) } finally { $stream.Dispose() }
    if ($env:OS -ne 'Windows_NT') {
        & chmod +x $hook
        if ($LASTEXITCODE -ne 0) { throw "Hook written but executable permission failed: $hook" }
    }
    Write-Host "PASS: installed $hook"
    exit 0
} catch { Write-Host "FAIL: $_"; exit 1 }
