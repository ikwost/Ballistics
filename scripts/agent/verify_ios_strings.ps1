param(
    [string]$Root = [System.IO.Path]::GetFullPath((Join-Path $PSScriptRoot '../..')),
    [string]$Python = '',
    [switch]$Write,
    [string]$Output = ''
)
$ErrorActionPreference = 'Stop'
. (Join-Path $PSScriptRoot 'common.ps1')
$candidate = Resolve-AgentPython -Root $Root -Python $Python -MinVersion ([version]'3.10')
if (-not $candidate -or -not (Test-Path -LiteralPath $candidate -PathType Leaf)) {
    Write-Host 'Python required: prepare .venv-docs with scripts/okf/requirements.txt, or pass -Python.'
    exit 2
}
$pyArgs = @('-B', (Join-Path $PSScriptRoot 'sync_ios_strings.py'), '--repo-root', $Root)
if ($Write) { $pyArgs += '--write' } else { $pyArgs += '--verify' }
if ($Output) { $pyArgs += @('--output', $Output) }
$prevErrorAction = $ErrorActionPreference
try {
    $ErrorActionPreference = 'Continue'
    & $candidate @pyArgs
    exit $LASTEXITCODE
} finally {
    $ErrorActionPreference = $prevErrorAction
}
