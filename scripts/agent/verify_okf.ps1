param(
    [string]$Root = [System.IO.Path]::GetFullPath((Join-Path $PSScriptRoot '../..')),
    [string]$Python = ''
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
    Write-Host 'OKF setup required: prepare .venv-docs with Python 3.13+ and scripts/okf/requirements.txt, or pass -Python.'
    exit 2
}
& $candidate -B (Join-Path $Root 'scripts/okf/okf.py') check --bundle (Join-Path $Root 'docs') --repo-root $Root --profile project
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
& $candidate -B (Join-Path $Root 'scripts/okf/okf.py') upstream-check --bundle (Join-Path $Root 'docs') --strict
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
& $candidate -B (Join-Path $Root 'scripts/okf/okf.py') indexes --bundle (Join-Path $Root 'docs') --check
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
& $candidate -B (Join-Path $Root 'scripts/okf/check_html_guides.py') --repo-root $Root
exit $LASTEXITCODE
