param(
    [string]$Root = [System.IO.Path]::GetFullPath((Join-Path $PSScriptRoot '../..')),
    [string]$Python = '',
    [switch]$Write,
    [string]$Output = ''
)
$ErrorActionPreference = 'Stop'
$candidate = $Python
if (-not $candidate) {
    $relative = if ($env:OS -eq 'Windows_NT') { '.venv-docs/Scripts/python.exe' } else { '.venv-docs/bin/python' }
    $prepared = Join-Path $Root $relative
    if (Test-Path -LiteralPath $prepared -PathType Leaf) { $candidate = $prepared }
    else {
        $names = if ($env:OS -eq 'Windows_NT') { @('python','python3') } else { @('python3','python') }
        foreach ($name in $names) {
            $command = Get-Command $name -ErrorAction SilentlyContinue
            if ($command) { $candidate = $command.Source; break }
        }
    }
}
if (-not $candidate -or -not (Test-Path -LiteralPath $candidate -PathType Leaf)) {
    Write-Host 'Python required: prepare .venv-docs with scripts/okf/requirements.txt, or pass -Python.'
    exit 2
}
$pyArgs = @('-B', (Join-Path $PSScriptRoot 'sync_ios_strings.py'), '--repo-root', $Root)
if ($Write) { $pyArgs += '--write' } else { $pyArgs += '--verify' }
if ($Output) { $pyArgs += @('--output', $Output) }
& $candidate @pyArgs
exit $LASTEXITCODE
