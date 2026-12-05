param(
    [string]$Root = [System.IO.Path]::GetFullPath((Join-Path $PSScriptRoot '../..')),
    [string]$Python = ''
)
$ErrorActionPreference = 'Stop'
. (Join-Path $PSScriptRoot 'common.ps1')
$candidate = Resolve-AgentPython -Root $Root -Python $Python -MinVersion ([version]'3.13')
if (-not $candidate -or -not (Test-Path -LiteralPath $candidate -PathType Leaf)) {
    Write-Host 'OKF setup required: prepare .venv-docs with Python 3.13+ and scripts/okf/requirements.txt, or pass -Python.'
    exit 2
}
$prevErrorAction = $ErrorActionPreference
try {
    $ErrorActionPreference = 'Continue'
    & $candidate -B (Join-Path $Root 'scripts/okf/okf.py') check --bundle (Join-Path $Root 'docs') --repo-root $Root --profile project
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
    & $candidate -B (Join-Path $Root 'scripts/okf/okf.py') upstream-check --bundle (Join-Path $Root 'docs') --strict
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
    & $candidate -B (Join-Path $Root 'scripts/okf/okf.py') indexes --bundle (Join-Path $Root 'docs') --check
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
    & $candidate -B (Join-Path $Root 'scripts/okf/check_html_guides.py') --repo-root $Root
    exit $LASTEXITCODE
} finally {
    $ErrorActionPreference = $prevErrorAction
}
