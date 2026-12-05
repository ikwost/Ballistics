param([string]$Root = [System.IO.Path]::GetFullPath((Join-Path $PSScriptRoot '../..')))
$ErrorActionPreference = 'Stop'
. (Join-Path $PSScriptRoot 'common.ps1')

function Resolve-HookPath([string]$GitExe, [string]$RepoRoot, [string]$HookName) {
    $prev = $ErrorActionPreference
    try {
        $ErrorActionPreference = 'Continue'
        $global:LASTEXITCODE = $null
        $raw = (& $GitExe -C $RepoRoot rev-parse --git-path "hooks/$HookName" 2>$null | Out-String).Trim()
        if ($LASTEXITCODE -ne 0 -or -not $raw) { throw "Cannot resolve Git hook path for $HookName" }
    } finally { $ErrorActionPreference = $prev }
    if ($env:OS -eq 'Windows_NT' -and $raw -match '^/([a-zA-Z])/(.*)$') {
        $raw = "$($Matches[1]):/$($Matches[2])"
    }
    $resolved = if ([System.IO.Path]::IsPathRooted($raw)) { $raw } else { Join-Path $RepoRoot $raw }
    [System.IO.Path]::GetFullPath($resolved)
}

function Write-HookFileLf([string]$Path, [string]$Body) {
    $directory = Split-Path $Path -Parent
    if (-not (Test-Path -LiteralPath $directory)) { $null = New-Item -ItemType Directory -Path $directory -Force }
    if (Test-Path -LiteralPath $Path) {
        # Create-or-replace preserving UTF-8 no-BOM LF
        Write-AgentText $Path $Body
    } else {
        # CreateNew prevents overwriting a hook created concurrently between check and write.
        $stream = [System.IO.File]::Open($Path, [System.IO.FileMode]::CreateNew)
        try {
            $bytes = [System.Text.UTF8Encoding]::new($false).GetBytes($Body)
            $stream.Write($bytes, 0, $bytes.Length)
        } finally { $stream.Dispose() }
    }
    if ($env:OS -ne 'Windows_NT') {
        $prev = $ErrorActionPreference
        try {
            $ErrorActionPreference = 'Continue'
            & chmod +x $Path
            if ($LASTEXITCODE -ne 0) { throw "Hook executable permission failed: $Path" }
        } finally { $ErrorActionPreference = $prev }
    }
}

function Test-StockGitLfsPrePush([string]$Body) {
    $norm = $Body.Replace("`r`n", "`n").TrimEnd("`n")
    $stockRegex = '(?s)\A#!/bin/sh\n(?:command -v git-lfs >/dev/null 2>&1 \|\| \{\s*(?:echo|printf)\s+>&2\s+[^\n;]+?(?:;|\n)\s*exit 2;?\s*\}\n)?(?:git lfs pre-push "\$@"|git lfs push --stdin (?:"\$@"|\$\*))\z'
    return $norm -cmatch $stockRegex
}

try {
    $Root = [System.IO.Path]::GetFullPath($Root)
    $defaultRoot = [System.IO.Path]::GetFullPath((Join-Path $PSScriptRoot '../..'))
    $scrub = ($Root -ne $defaultRoot)

    $git = Get-Command git -ErrorAction SilentlyContinue
    if (-not $git -and $env:OS -eq 'Windows_NT') {
        $git = Get-Item -LiteralPath 'C:/Program Files/Git/cmd/git.exe' -ErrorAction Stop
    }
    $exe = if ($git.Source) { $git.Source } else { $git.FullName }

    $hookInfo = $null
    $resolveAction = {
        $prev = $ErrorActionPreference
        try {
            $ErrorActionPreference = 'Continue'
            $global:LASTEXITCODE = $null
            $scopeOut = (& $exe -C $Root config --show-scope --get core.hooksPath 2>$null | Out-String).Trim()
            if ($LASTEXITCODE -eq 0 -and $scopeOut -match '^(global|system)\s+') {
                throw "Refusing to modify hooks when core.hooksPath is configured at $($Matches[1]) scope ($scopeOut)"
            }
        } finally { $ErrorActionPreference = $prev }

        $pc = Resolve-HookPath $exe $Root 'pre-commit'
        $pp = Resolve-HookPath $exe $Root 'pre-push'
        return [pscustomobject]@{ PreCommit = $pc; PrePush = $pp }
    }
    $hookInfo = if ($scrub) { Invoke-WithScrubbedGitEnv -Action $resolveAction } else { & $resolveAction }

    $legacyPreCommitV2 = @'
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
    $legacyPreCommitV2 = $legacyPreCommitV2.Replace([string][char]13, '').TrimEnd() + [char]10

    $preCommitBody = @'
#!/bin/sh
# BallisticSpec local-verify pre-commit v3
repo_top="$(git rev-parse --show-toplevel 2>/dev/null)" || exit 0
cd "$repo_top" || exit 1

resolve_pwsh() {
    if command -v pwsh >/dev/null 2>&1; then
        printf '%s' "pwsh"
    elif command -v powershell.exe >/dev/null 2>&1; then
        printf '%s' "powershell.exe"
    elif [ -n "${SYSTEMROOT:-}" ] && [ -x "$SYSTEMROOT/System32/WindowsPowerShell/v1.0/powershell.exe" ]; then
        printf '%s' "$SYSTEMROOT/System32/WindowsPowerShell/v1.0/powershell.exe"
    elif [ -n "${SystemRoot:-}" ] && [ -x "$SystemRoot/System32/WindowsPowerShell/v1.0/powershell.exe" ]; then
        printf '%s' "$SystemRoot/System32/WindowsPowerShell/v1.0/powershell.exe"
    elif [ -x "/c/Windows/System32/WindowsPowerShell/v1.0/powershell.exe" ]; then
        printf '%s' "/c/Windows/System32/WindowsPowerShell/v1.0/powershell.exe"
    fi
}

ps_bin="$(resolve_pwsh)"
if [ -z "$ps_bin" ]; then
    echo "PowerShell is required for the local verification hook." >&2
    exit 1
fi

if [ -f ./scripts/agent/verify_local.ps1 ]; then
    exec "$ps_bin" -NoProfile -ExecutionPolicy Bypass -File ./scripts/agent/verify_local.ps1 -Mode fast
elif [ -f ./scripts/agent/verify_docs.ps1 ]; then
    exec "$ps_bin" -NoProfile -ExecutionPolicy Bypass -File ./scripts/agent/verify_docs.ps1
fi
exit 0
'@
    $preCommitBody = $preCommitBody.Replace([string][char]13, '').TrimEnd() + [char]10

    $prePushBody = @'
#!/bin/sh
# BallisticSpec local-verify pre-push v1
remote_name="$1"
repo_top="$(git rev-parse --show-toplevel 2>/dev/null)" || repo_top="."
cd "$repo_top" || exit 1

in_bspec_repo=0
if [ -f ./scripts/agent/verify_local.ps1 ] || [ -f ./scripts/agent/verify_docs.ps1 ]; then
    in_bspec_repo=1
fi

nl="$(printf '\n_')"
nl="${nl%_}"
lfs_stdin=""
need_verify=0
all_wip=1
head_sha=""
zero40="0000000000000000000000000000000000000000"
zero64="0000000000000000000000000000000000000000000000000000000000000000"

while IFS= read -r raw_line || [ -n "$raw_line" ]; do
    lfs_stdin="${lfs_stdin}${raw_line}${nl}"
    clean_line="${raw_line%$(printf '\r')}"
    [ -z "$clean_line" ] && continue

    local_ref="${clean_line%% *}"
    rest="${clean_line#* }"
    local_sha="${rest%% *}"
    rest="${rest#* }"
    remote_ref="${rest%% *}"

    if [ "$in_bspec_repo" = "1" ] && [ "$remote_ref" = "refs/heads/master" ]; then
        echo "FAIL: Direct pushes to or deletes of 'master' are blocked. Use a feature/chore branch and PR." >&2
        exit 1
    fi

    if [ "$local_sha" = "$zero40" ] || [ "$local_sha" = "$zero64" ]; then
        continue
    fi

    case "$remote_ref" in
        refs/tags/*)
            continue
            ;;
    esac

    if [ -z "$head_sha" ]; then
        head_sha="$(git rev-parse HEAD 2>/dev/null)" || {
            echo "FAIL: Cannot resolve HEAD during pre-push verification." >&2
            exit 1
        }
    fi
    if [ "$local_sha" != "$head_sha" ]; then
        echo "FAIL: Refusing to push $local_ref ($local_sha) != checked-out HEAD ($head_sha)." >&2
        exit 1
    fi

    need_verify=1
    case "$remote_ref" in
        refs/heads/wip/*|refs/heads/backup/*) ;;
        *) all_wip=0 ;;
    esac
done

if [ "$need_verify" = "1" ] && [ -f ./scripts/agent/verify_local.ps1 ]; then
    resolve_pwsh() {
        if command -v pwsh >/dev/null 2>&1; then
            printf '%s' "pwsh"
        elif command -v powershell.exe >/dev/null 2>&1; then
            printf '%s' "powershell.exe"
        elif [ -n "${SYSTEMROOT:-}" ] && [ -x "$SYSTEMROOT/System32/WindowsPowerShell/v1.0/powershell.exe" ]; then
            printf '%s' "$SYSTEMROOT/System32/WindowsPowerShell/v1.0/powershell.exe"
        elif [ -n "${SystemRoot:-}" ] && [ -x "$SystemRoot/System32/WindowsPowerShell/v1.0/powershell.exe" ]; then
            printf '%s' "$SystemRoot/System32/WindowsPowerShell/v1.0/powershell.exe"
        elif [ -x "/c/Windows/System32/WindowsPowerShell/v1.0/powershell.exe" ]; then
            printf '%s' "/c/Windows/System32/WindowsPowerShell/v1.0/powershell.exe"
        fi
    }
    ps_bin="$(resolve_pwsh)"
    if [ -z "$ps_bin" ]; then
        echo "PowerShell is required for the pre-push verification hook." >&2
        exit 1
    fi
    if [ "$all_wip" = "1" ]; then
        "$ps_bin" -NoProfile -ExecutionPolicy Bypass -File ./scripts/agent/verify_local.ps1 -Mode prepush -ForPush -SkipChangeSelection -RemoteName "$remote_name" </dev/null
    else
        "$ps_bin" -NoProfile -ExecutionPolicy Bypass -File ./scripts/agent/verify_local.ps1 -Mode prepush -ForPush -RemoteName "$remote_name" </dev/null
    fi
    rc=$?
    if [ "$rc" -ne 0 ]; then
        exit "$rc"
    fi
fi

if command -v git-lfs >/dev/null 2>&1; then
    printf '%s' "$lfs_stdin" | git lfs pre-push "$@"
    exit $?
fi
exit 0
'@
    $prePushBody = $prePushBody.Replace([string][char]13, '').TrimEnd() + [char]10

    # Atomic 2-hook check: inspect BOTH hooks BEFORE modifying either!
    $pcState = 'install'
    if (Test-Path -LiteralPath $hookInfo.PreCommit) {
        $existingPc = Read-AgentText $hookInfo.PreCommit
        if ($existingPc -ceq $preCommitBody) { $pcState = 'unchanged' }
        elseif ($existingPc -ceq $legacyPreCommitV2) { $pcState = 'upgrade' }
        else { throw "Existing hook preserved at $($hookInfo.PreCommit). Integrate the pre-commit gate into that hook manually." }
    }

    $ppState = 'install'
    if (Test-Path -LiteralPath $hookInfo.PrePush) {
        $existingPp = Read-AgentText $hookInfo.PrePush
        if ($existingPp -ceq $prePushBody) { $ppState = 'unchanged' }
        elseif (Test-StockGitLfsPrePush $existingPp) { $ppState = 'upgrade' }
        else { throw "Existing hook preserved at $($hookInfo.PrePush). Integrate the pre-push gate into that hook manually." }
    }

    if ($pcState -eq 'unchanged' -and $ppState -eq 'unchanged') {
        if ($env:OS -ne 'Windows_NT') {
            $prev = $ErrorActionPreference
            try {
                $ErrorActionPreference = 'Continue'
                & chmod +x $hookInfo.PreCommit
                if ($LASTEXITCODE -ne 0) { throw "Hook executable permission failed: $($hookInfo.PreCommit)" }
                & chmod +x $hookInfo.PrePush
                if ($LASTEXITCODE -ne 0) { throw "Hook executable permission failed: $($hookInfo.PrePush)" }
            } finally { $ErrorActionPreference = $prev }
        }
        Write-Host 'PASS: local-verify pre-commit and pre-push hooks already installed'
        exit 0
    }

    if ($pcState -ne 'unchanged') { Write-HookFileLf $hookInfo.PreCommit $preCommitBody }
    if ($ppState -ne 'unchanged') { Write-HookFileLf $hookInfo.PrePush $prePushBody }

    Write-Host "PASS: hooks ready (pre-commit: $pcState -> $($hookInfo.PreCommit); pre-push: $ppState -> $($hookInfo.PrePush))"
    exit 0
} catch {
    Write-Host "FAIL: $_"
    exit 1
}
