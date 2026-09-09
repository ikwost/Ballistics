$hookPath = ".git\hooks\pre-commit"

$hookContent = @"
#!/bin/bash
# Pre-commit hook to run documentation verification
echo "Running documentation verification..."

# Detect if pwsh is available, otherwise fallback to powershell
if command -v pwsh &> /dev/null
then
    pwsh -ExecutionPolicy Bypass -File "./scripts/agent/verify_docs.ps1"
else
    powershell.exe -ExecutionPolicy Bypass -File "./scripts/agent/verify_docs.ps1"
fi

if [ `$? -ne 0 ]; then
    echo "ERROR: Documentation verification failed. Commit aborted."
    exit 1
fi
"@

# Create .git/hooks directory if it doesn't exist
if (-not (Test-Path ".git\hooks")) {
    New-Item -ItemType Directory -Path ".git\hooks" -Force | Out-Null
}

[System.IO.File]::WriteAllText($hookPath, $hookContent)

Write-Host "Pre-commit hook installed at $hookPath"
