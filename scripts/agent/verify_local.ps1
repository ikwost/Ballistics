param(
    [ValidateSet('fast', 'prepush', 'full')][string]$Mode = 'fast',
    [switch]$ForPush,
    [switch]$SkipChangeSelection,
    [string]$BaseRef = 'origin/master',
    [string]$RemoteName = '',
    [string]$Root = '',
    [string]$Python = '',
    [switch]$Plan
)
$ErrorActionPreference = 'Stop'
. (Join-Path $PSScriptRoot 'common.ps1')

$Root = if ($Root) { [System.IO.Path]::GetFullPath($Root) } else { Get-AgentRoot }
$prevPyUtf8 = [System.Environment]::GetEnvironmentVariable('PYTHONUTF8', 'Process')
try { [Console]::OutputEncoding = [System.Text.UTF8Encoding]::new($false) } catch {}
[System.Environment]::SetEnvironmentVariable('PYTHONUTF8', '1', 'Process')

$gitCmd = Get-Command git -ErrorAction SilentlyContinue
if (-not $gitCmd -and $env:OS -eq 'Windows_NT') {
    $gitCmd = Get-Item -LiteralPath 'C:/Program Files/Git/cmd/git.exe' -ErrorAction SilentlyContinue
}
if (-not $gitCmd) {
    Write-Host 'FAIL: git executable not found'
    exit 1
}
$gitExe = if ($gitCmd.Source) { $gitCmd.Source } else { $gitCmd.FullName }

function Invoke-GitNative([string[]]$GitArgs) {
    $prev = $ErrorActionPreference
    try {
        $ErrorActionPreference = 'Continue'
        $global:LASTEXITCODE = $null
        $raw = & $gitExe -C $Root @GitArgs 2>&1
        return [pscustomobject]@{ ExitCode = $LASTEXITCODE; Output = @($raw | ForEach-Object { $_.ToString() }) }
    } finally {
        $ErrorActionPreference = $prev
    }
}

function Get-GitZText([string[]]$GitArgs) {
    $prev = $ErrorActionPreference
    $prevOut = $OutputEncoding
    try {
        $ErrorActionPreference = 'Continue'
        $OutputEncoding = [System.Text.UTF8Encoding]::new($false)
        $global:LASTEXITCODE = $null
        $raw = (& $gitExe -C $Root @GitArgs 2>$null)
        return [pscustomobject]@{ ExitCode = $LASTEXITCODE; Text = ($raw -join "`n") }
    } finally {
        $OutputEncoding = $prevOut
        $ErrorActionPreference = $prev
    }
}

function Parse-NameStatusZ([string]$Text) {
    $items = [System.Collections.Generic.List[object]]::new()
    if ([string]::IsNullOrEmpty($Text)) { return $items }
    $tokens = $Text.Split([char]0)
    $i = 0
    while ($i -lt $tokens.Count) {
        $st = $tokens[$i]
        if ([string]::IsNullOrEmpty($st)) { $i++; continue }
        $i++
        if ($i -ge $tokens.Count) { break }
        $p = $tokens[$i].Replace('\', '/')
        $i++
        $items.Add([pscustomobject]@{ Status = $st; Path = $p })
    }
    return $items
}

function Get-KotlinFqcn([string]$FilePath) {
    $text = Read-AgentText $FilePath
    $pkg = [regex]::Match($text, '(?m)^\s*package\s+([\w.]+)\s*;?')
    $base = [System.IO.Path]::GetFileNameWithoutExtension($FilePath)
    if ($pkg.Success) { "$($pkg.Groups[1].Value).$base" } else { $base }
}

$evidenceDir = $null
function Ensure-EvidenceDir {
    if ($script:evidenceDir) { return $script:evidenceDir }
    $baseEv = Join-Path $Root 'build/agent-evidence/local-verify'
    $null = New-Item -ItemType Directory -Path $baseEv -Force
    $stamp = (Get-Date).ToString('yyyyMMdd-HHmmss') + '-' + ([guid]::NewGuid().ToString('n').Substring(0, 8))
    $dir = Join-Path $baseEv "run-$stamp"
    $null = New-Item -ItemType Directory -Path $dir -Force
    # Prune older run-* dirs best-effort keeping newest 10
    try {
        $dirs = @(Get-ChildItem -LiteralPath $baseEv -Directory -Filter 'run-*' -ErrorAction SilentlyContinue | Sort-Object Name -Descending)
        if ($dirs.Count -gt 10) {
            foreach ($old in $dirs[10..($dirs.Count - 1)]) {
                if ($old.FullName -ne $dir) {
                    try { Remove-Item -LiteralPath $old.FullName -Recurse -Force -ErrorAction SilentlyContinue } catch {}
                }
            }
        }
    } catch {}
    $script:evidenceDir = $dir
    return $dir
}

function Invoke-LoggedPsScript([string]$Name, [string]$ScriptPath, [hashtable]$ScriptParams = @{}, [switch]$ScrubGit) {
    $ev = Ensure-EvidenceDir
    $logPath = Join-Path $ev "$Name.log"
    $runner = {
        $prev = $ErrorActionPreference
        $out = @()
        try {
            $ErrorActionPreference = 'Continue'
            $global:LASTEXITCODE = $null
            $out = @(& $ScriptPath @ScriptParams *>&1 | ForEach-Object { $_.ToString() })
            $rc = if ($null -eq $LASTEXITCODE) { 0 } else { [int]$LASTEXITCODE }
        } catch {
            $out += "FAIL: $_"
            $rc = 1
        } finally {
            $ErrorActionPreference = $prev
        }
        return [pscustomobject]@{ ExitCode = $rc; Lines = $out }
    }
    $res = if ($ScrubGit) {
        Invoke-WithScrubbedGitEnv -Action $runner
    } else {
        & $runner
    }
    Write-AgentText $logPath ($res.Lines -join [Environment]::NewLine)
    if ($res.ExitCode -ne 0) {
        $res.Lines | Select-Object -Last 25 | ForEach-Object { Write-Host $_ }
        throw "$Name failed with exit code $($res.ExitCode) (log: $logPath)"
    }
    Write-Host "PASS: $Name"
}

function Invoke-LoggedPython([string]$Name, [string]$PyExe, [string[]]$PyArgs, [switch]$ScrubGit) {
    $ev = Ensure-EvidenceDir
    $logPath = Join-Path $ev "$Name.log"
    $runner = {
        $prev = $ErrorActionPreference
        $out = @()
        try {
            $ErrorActionPreference = 'Continue'
            $global:LASTEXITCODE = $null
            $out = @(& $PyExe -B @PyArgs 2>&1 | ForEach-Object { $_.ToString() })
            $rc = if ($null -eq $LASTEXITCODE) { 0 } else { [int]$LASTEXITCODE }
        } catch {
            $out += "FAIL: $_"
            $rc = 1
        } finally {
            $ErrorActionPreference = $prev
        }
        return [pscustomobject]@{ ExitCode = $rc; Lines = $out }
    }
    $res = if ($ScrubGit) {
        Invoke-WithScrubbedGitEnv -Action $runner
    } else {
        & $runner
    }
    Write-AgentText $logPath ($res.Lines -join [Environment]::NewLine)
    if ($res.ExitCode -ne 0) {
        $res.Lines | Select-Object -Last 25 | ForEach-Object { Write-Host $_ }
        throw "$Name failed with exit code $($res.ExitCode) (log: $logPath)"
    }
    Write-Host "PASS: $Name"
}

try {
    # Collect changed paths and statuses
    $changedEntries = [System.Collections.Generic.List[object]]::new()
    if ($Mode -eq 'fast') {
        $zres = Get-GitZText @('-c', 'core.quotepath=false', 'diff', '--cached', '--name-status', '--no-renames', '-z')
        if ($zres.ExitCode -ne 0) { throw "git diff --cached failed (exit $($zres.ExitCode))" }
        foreach ($item in (Parse-NameStatusZ $zres.Text)) { $changedEntries.Add($item) }
        if ($changedEntries.Count -eq 0 -and -not $Plan) {
            Write-Host 'PASS: no staged changes to verify (-Mode fast)'
            exit 0
        }
    } else {
        $mb = Invoke-GitNative @('merge-base', $BaseRef, 'HEAD')
        $mergeBase = ($mb.Output -join '').Trim()
        if ($mb.ExitCode -ne 0 -or -not $mergeBase) {
            throw "Cannot compute git merge-base against '$BaseRef'. Fetch or check base ref."
        }
        $seenMap = [System.Collections.Generic.Dictionary[string,string]]::new([System.StringComparer]::Ordinal)
        $zres = Get-GitZText @('-c', 'core.quotepath=false', 'diff', '--name-status', '--no-renames', '-z', $mergeBase, 'HEAD')
        if ($zres.ExitCode -ne 0) { throw "git diff $mergeBase..HEAD failed (exit $($zres.ExitCode))" }
        foreach ($item in (Parse-NameStatusZ $zres.Text)) { $seenMap[$item.Path] = $item.Status }
        if (-not $ForPush) {
            $wt = Get-GitZText @('-c', 'core.quotepath=false', 'diff', '--name-status', '--no-renames', '-z', 'HEAD')
            if ($wt.ExitCode -eq 0) {
                foreach ($item in (Parse-NameStatusZ $wt.Text)) { $seenMap[$item.Path] = $item.Status }
            }
            $st = Get-GitZText @('-c', 'core.quotepath=false', 'diff', '--cached', '--name-status', '--no-renames', '-z')
            if ($st.ExitCode -eq 0) {
                foreach ($item in (Parse-NameStatusZ $st.Text)) { $seenMap[$item.Path] = $item.Status }
            }
        }
        foreach ($kv in $seenMap.GetEnumerator()) {
            $changedEntries.Add([pscustomobject]@{ Status = $kv.Value; Path = $kv.Key })
        }
    }

    $changedPaths = @($changedEntries | ForEach-Object { $_.Path } | Sort-Object -Unique)

    # -ForPush worktree & remote checks (live only)
    $checkChangeSelection = $false
    $runDocDriftPrefilter = $false
    if ($ForPush) {
        if (-not $Plan) {
            $stRes = Get-GitZText @('-c', 'core.quotepath=false', 'status', '--porcelain', '-uall', '-z')
            if ($stRes.ExitCode -ne 0) { throw 'git status failed during -ForPush preflight' }
            $dirtyPaths = [System.Collections.Generic.List[string]]::new()
            $untrackedRootRegex = '^(?:app/|core/|feature/|shared/|docs/|\.agents/|\.github/|\.codex/|\.claude/|scripts/|build-logic/|gradle/|[^/]+\.(?:md|txt|rst|adoc|kts|properties)$)'
            $tokens = $stRes.Text.Split([char]0)
            $ti = 0
            while ($ti -lt $tokens.Count) {
                $entry = $tokens[$ti]; $ti++
                if ([string]::IsNullOrEmpty($entry) -or $entry.Length -lt 4) { continue }
                $code = $entry.Substring(0, 2)
                $p = $entry.Substring(3).Replace('\', '/')
                if ($code.StartsWith('R') -or $code.StartsWith('C')) { $ti++ } # skip orig path in status -z
                if ($code -eq '??') {
                    if ($p -match $untrackedRootRegex) { $dirtyPaths.Add("?? $p") }
                } else {
                    $dirtyPaths.Add("$code $p")
                }
            }
            if ($dirtyPaths.Count -gt 0) {
                $dirtyPaths | Select-Object -First 20 | ForEach-Object { Write-Host "FAIL: dirty/untracked path blocks push: $_" }
                throw "Refusing push with dirty/untracked tracked files ($($dirtyPaths.Count) items)"
            }

            if (-not $RemoteName -or $RemoteName -ceq 'origin') {
                $prevTerm = [System.Environment]::GetEnvironmentVariable('GIT_TERMINAL_PROMPT', 'Process')
                $prevGcm = [System.Environment]::GetEnvironmentVariable('GCM_INTERACTIVE', 'Process')
                try {
                    [System.Environment]::SetEnvironmentVariable('GIT_TERMINAL_PROMPT', '0', 'Process')
                    [System.Environment]::SetEnvironmentVariable('GCM_INTERACTIVE', 'never', 'Process')
                    $lsRes = Invoke-GitNative @('ls-remote', 'origin', 'refs/heads/master')
                    if ($lsRes.ExitCode -eq 0 -and $lsRes.Output.Count -gt 0) {
                        $remoteSha = ($lsRes.Output[0] -split '\s+')[0].Trim()
                        $locRes = Invoke-GitNative @('rev-parse', $BaseRef)
                        $localSha = ($locRes.Output -join '').Trim()
                        if ($remoteSha -and $localSha -and ($remoteSha -cne $localSha)) {
                            throw "Local $BaseRef ($localSha) is stale vs origin/master ($remoteSha). Run 'git fetch origin' and rebase/update first."
                        }
                    } elseif ($lsRes.ExitCode -ne 0) {
                        Write-Host "WARN: skipping origin/master freshness check (ls-remote failed offline or awaiting auth)"
                    }
                } finally {
                    [System.Environment]::SetEnvironmentVariable('GIT_TERMINAL_PROMPT', $prevTerm, 'Process')
                    [System.Environment]::SetEnvironmentVariable('GCM_INTERACTIVE', $prevGcm, 'Process')
                }
            }
        }
        if ($changedPaths.Count -gt 0 -and -not $SkipChangeSelection) {
            $checkChangeSelection = $true
            $runDocDriftPrefilter = $true
        }
    }

    # Gate classification
    $runDocs = $false
    $runStrings = $false
    $runIosStatic = $false
    $runHelperTests = $false
    $runOkfTests = $false
    $runGeminiHookTests = $false
    $boundariesMode = 'none' # none | source | full
    $runToastScan = $false
    $schemaImmutabilityViolations = [System.Collections.Generic.List[string]]::new()
    $androidProdKotlinPaths = [System.Collections.Generic.List[string]]::new()
    $notices = [System.Collections.Generic.List[string]]::new()

    foreach ($entry in $changedEntries) {
        $p = $entry.Path
        $st = $entry.Status
        if ($st -in @('D', 'R')) { $runDocs = $true }
        if ($p -match '^(?:docs/|\.agents/|\.codex/|\.claude/|scripts/(?:agent|okf)/|\.github/workflows/)' -or
            $p -match '^\.github/.*\.(?:md|txt|rst|adoc)$' -or
            $p -match '^(?:AGENTS\.md|GEMINI\.md|CLAUDE\.md|llms\.txt|README\.md)$' -or
            $p -match '^(?:app/androidApp/src/main/AndroidManifest\.xml|app/androidApp/build\.gradle\.kts|app/androidApp/src/main/java/com/eli/ballisticspec/ui/navigation/AppScreenNavigation\.kt|core/common/src/main/res/xml/file_paths\.xml|core/common/src/main/res/values/strings\.xml)$') {
            $runDocs = $true
        }
        if ($p -match 'strings\.xml$' -or
            $p -match 'StringKey\.kt$' -or
            $p -match 'AppModels\.swift$' -or
            $p -match 'BallisticSpecLocalization/' -or
            $p -match '^scripts/agent/(?:verify_strings|verify_ios_strings|sync_ios_strings|common)\.(?:ps1|py)$') {
            $runStrings = $true
        }
        if ($p -match '^(?:app/iosApp/|app/shared/src/iosMain/)' -or
            $p -match '^app/androidApp/src/main/java/com/eli/ballisticspec/ui/navigation/AppScreenNavigation\.kt$' -or
            $p -match '^core/common/src/main/res/values/strings\.xml$' -or
            $p -eq 'scripts/agent/verify_ios_static.py') {
            $runIosStatic = $true
        }
        if ($p -match '^(?:app/androidApp|core|feature)/.*/src/main/.*\.kt$') {
            $runToastScan = $true
            if ($st -ne 'D') { $androidProdKotlinPaths.Add($p) }
            if ($boundariesMode -eq 'none') { $boundariesMode = 'source' }
        }
        if ($p -match '^core/database/schemas/' -and $st -in @('M', 'D', 'T')) {
            $schemaImmutabilityViolations.Add("$st $p")
        }
        if ($Mode -ne 'fast') {
            if ($p -match '^scripts/agent/' -or $p -match '^docs/.*\.html$') { $runHelperTests = $true }
            if ($p -match '^scripts/okf/') { $runOkfTests = $true }
            if ($p -match '^\.gemini/hooks/.*\.py$') { $runGeminiHookTests = $true }
            if ($p -match '(?:^|/)build\.gradle\.kts$|^settings\.gradle\.kts$|^build-logic/|^scripts/agent/(?:verify_module_boundaries\.ps1|module_boundaries\.init\.gradle)$') {
                $boundariesMode = 'full'
            } elseif ($p -match 'src/(?:main|commonMain|androidMain|iosMain)/.*\.(?:kt|java)$' -and $boundariesMode -eq 'none') {
                $boundariesMode = 'source'
            }
        }
    }

    if ($Mode -eq 'full') {
        $runDocs = $true; $runStrings = $true; $runIosStatic = $true; $runHelperTests = $true; $runOkfTests = $true
        if ($boundariesMode -eq 'none') { $boundariesMode = 'full' }
    }

    if ($schemaImmutabilityViolations.Count -gt 0) {
        throw "Exported Room schemas under core/database/schemas/ are immutable (only 'A' new schema versions allowed): $($schemaImmutabilityViolations -join ', ')"
    }

    # Gradle task planning (only for prepush / full)
    $bareGradleTasks = [System.Collections.Generic.HashSet[string]]::new([System.StringComparer]::Ordinal)
    $gradleTestGroups = [System.Collections.Generic.List[string[]]]::new()
    $appGuardrails = @(
        'com.eli.ballisticspec.di.AppModuleRuntimeGraphTest',
        'com.eli.ballisticspec.di.AndroidAppMetroGraphTest',
        'com.eli.ballisticspec.SettingsMetroWiringTest',
        'com.eli.ballisticspec.util.AllLanguagesStringParityTest',
        'com.eli.ballisticspec.ui.sniper.WezTranslatedSummaryRenderingTest'
    )
    $dataGuardrails = @(
        'com.eli.ballisticspec.data.repository.AndroidImageFileRepositoryTest',
        'com.eli.ballisticspec.data.di.AndroidDataMetroGraphTest'
    )

    if ($Mode -ne 'fast') {
        $escalateAll = ($Mode -eq 'full') -or (@($changedPaths | Where-Object {
            $_ -match '^(?:build-logic/|gradle/|gradlew(?:\.bat)?$|build\.gradle\.kts$|settings\.gradle\.kts$|gradle\.properties$)'
        }).Count -gt 0)

        if ($escalateAll) {
            foreach ($t in @(
                'compileDebugKotlin', 'compileDebugUnitTestKotlin', 'compileCommonMainKotlinMetadata',
                'compileAndroidMain', 'compileAndroidHostTest', 'compileKotlinIosArm64',
                'compileKotlinIosSimulatorArm64', 'compileTestKotlinIosSimulatorArm64',
                'checkDebugMetroHiddenDependencies', 'checkDebugUnitTestMetroHiddenDependencies',
                'checkAndroidMainMetroHiddenDependencies', 'checkAndroidHostTestMetroHiddenDependencies',
                'testAndroidHostTest'
            )) { $null = $bareGradleTasks.Add($t) }

            if ($Mode -eq 'full') {
                $null = $bareGradleTasks.Add('checkReleaseMetroHiddenDependencies')
                $null = $bareGradleTasks.Add('testDebugUnitTest')
                $null = $bareGradleTasks.Add(':app:androidApp:lintDebug')
                $null = $bareGradleTasks.Add(':app:androidApp:assembleRelease')
            } else {
                $null = $bareGradleTasks.Add(':core:ui:testDebugUnitTest')
                $null = $bareGradleTasks.Add(':feature:hitfactor:impl:testDebugUnitTest')
                $gradleTestGroups.Add((@(':core:data:testDebugUnitTest') + ($dataGuardrails | ForEach-Object { '--tests'; $_ })))
                $gradleTestGroups.Add((@(':app:androidApp:testDebugUnitTest') + ($appGuardrails | ForEach-Object { '--tests'; $_ })))
            }
        } else {
            $settingsPath = Join-Path $Root 'settings.gradle.kts'
            $declaredModules = if (Test-Path -LiteralPath $settingsPath -PathType Leaf) {
                @(Get-AgentGradleModuleNames (Read-AgentText $settingsPath))
            } else { @() }
            $moduleMap = @{}
            foreach ($m in $declaredModules) {
                $relDir = $m.TrimStart(':').Replace(':', '/')
                $moduleMap[$relDir] = $m
            }
            $testIndex = Get-AgentTestFileIndex $Root
            $modulesWithUnitTests = [System.Collections.Generic.HashSet[string]]::new([System.StringComparer]::Ordinal)
            foreach ($vals in $testIndex.Values) {
                foreach ($v in $vals) {
                    if ($v.SourceSet -in @('test', 'commonTest', 'androidHostTest')) { $null = $modulesWithUnitTests.Add($v.Module) }
                }
            }

            $touchedModules = [System.Collections.Generic.HashSet[string]]::new([System.StringComparer]::Ordinal)
            $appMainTouched = $false
            $appAndroidTestTouched = $false
            $appR8OrLintTouched = $false
            $appTestFqns = [System.Collections.Generic.List[string]]::new()
            $kmpModuleTouched = $false

            foreach ($p in $changedPaths) {
                if ($p -match '^app/iosApp/') { continue } # pure Swift changes do not trigger Gradle compiles
                foreach ($relDir in $moduleMap.Keys) {
                    if ($p.StartsWith("$relDir/", [System.StringComparison]::Ordinal)) {
                        $mod = $moduleMap[$relDir]
                        $null = $touchedModules.Add($mod)
                        if ($mod -eq ':app:androidApp') {
                            if ($p -match '^app/androidApp/src/androidTest/') { $appAndroidTestTouched = $true }
                            elseif ($p -match '^app/androidApp/(?:proguard-rules\.pro|src/main/keepRules/rules\.keep|lint-baseline\.xml)$') { $appR8OrLintTouched = $true }
                            elseif ($p -match '^app/androidApp/src/test/.*\.(?:kt|java)$') {
                                $fullTest = Join-Path $Root $p
                                if (Test-Path -LiteralPath $fullTest -PathType Leaf) {
                                    $appTestFqns.Add((Get-KotlinFqcn $fullTest))
                                }
                            } else {
                                $appMainTouched = $true
                            }
                        }
                        break
                    }
                }
            }

            foreach ($mod in $touchedModules) {
                if ($mod -eq ':app:androidApp') { continue }
                $modDir = Join-Path $Root $mod.TrimStart(':').Replace(':', '/')
                $buildPath = Join-Path $modDir 'build.gradle.kts'
                if (-not (Test-Path -LiteralPath $buildPath -PathType Leaf)) { continue }
                $buildBody = Read-AgentText $buildPath
                $strippedBuild = [regex]::Replace([regex]::Replace($buildBody, '(?s)/\*.*?\*/', ''), '(?m)//.*$', '')
                $isKmp = (Test-AgentKmpLibraryConvention $strippedBuild) -or ($strippedBuild -match 'libs\.plugins\.kotlin\.multiplatform|org\.jetbrains\.kotlin\.multiplatform')
                $metro = Get-AgentMetroTaskInfo $modDir

                if ($isKmp) {
                    $kmpModuleTouched = $true
                    foreach ($ct in @('compileCommonMainKotlinMetadata', 'compileAndroidMain', 'compileKotlinIosArm64', 'compileKotlinIosSimulatorArm64')) {
                        $null = $bareGradleTasks.Add("${mod}:$ct")
                    }
                    try {
                        $utTask = Get-AgentAndroidUnitTestTaskName $mod $buildBody
                        if ($modulesWithUnitTests.Contains($mod)) { $null = $bareGradleTasks.Add("${mod}:$utTask") }
                    } catch {}
                } else {
                    $null = $bareGradleTasks.Add("${mod}:compileDebugKotlin")
                    $null = $bareGradleTasks.Add("${mod}:compileDebugUnitTestKotlin")
                    if ($modulesWithUnitTests.Contains($mod)) { $null = $bareGradleTasks.Add("${mod}:testDebugUnitTest") }
                }
                if ($metro) {
                    foreach ($mt in $metro.Tasks) { $null = $bareGradleTasks.Add("${mod}:$mt") }
                }
            }

            if ($kmpModuleTouched) {
                $null = $bareGradleTasks.Add(':app:shared:compileKotlinIosArm64')
                $null = $bareGradleTasks.Add(':app:shared:compileKotlinIosSimulatorArm64')
            }

            if ($touchedModules.Contains(':app:androidApp')) {
                if ($appAndroidTestTouched) { $null = $bareGradleTasks.Add(':app:androidApp:compileDebugAndroidTestKotlin') }
                if ($appR8OrLintTouched) {
                    $null = $bareGradleTasks.Add(':app:androidApp:compileDebugKotlin')
                    $notices.Add('NOT_RUN: lintDebug/assembleRelease require -Mode full for proguard-rules.pro / keepRules / lint-baseline.xml edits')
                }
                if ($appMainTouched) {
                    $null = $bareGradleTasks.Add(':app:androidApp:compileDebugKotlin')
                    $null = $bareGradleTasks.Add(':app:androidApp:compileDebugUnitTestKotlin')
                    $null = $bareGradleTasks.Add(':app:androidApp:checkDebugMetroHiddenDependencies')
                    $null = $bareGradleTasks.Add(':app:androidApp:checkDebugUnitTestMetroHiddenDependencies')
                } elseif ($appTestFqns.Count -gt 0) {
                    $null = $bareGradleTasks.Add(':app:androidApp:compileDebugUnitTestKotlin')
                }
                if ($appMainTouched -or $appTestFqns.Count -gt 0) {
                    $allAppTests = @($appTestFqns + $appGuardrails | Sort-Object -Unique)
                    $gradleTestGroups.Add((@(':app:androidApp:testDebugUnitTest') + ($allAppTests | ForEach-Object { '--tests'; $_ })))
                }
            }
        }
    }

    $sortedBareTasks = @($bareGradleTasks | Sort-Object -Unique)
    $finalGradleArgs = [System.Collections.Generic.List[string]]::new()
    foreach ($t in $sortedBareTasks) { $finalGradleArgs.Add($t) }
    foreach ($grp in $gradleTestGroups) {
        foreach ($tok in $grp) { $finalGradleArgs.Add($tok) }
    }
    if ($finalGradleArgs.Count -gt 0) {
        $finalGradleArgs.Add('-PciExcludeQuarantined=true')
        $finalGradleArgs.Add('--console=plain')
    }

    if ($Plan) {
        $planObj = [pscustomobject]@{
            Mode = $Mode
            ForPush = [bool]$ForPush
            ChangedPaths = $changedPaths
            Checks = [pscustomobject]@{
                VerifyDocs = $runDocs
                VerifyStrings = $runStrings
                VerifyIosStrings = $runStrings
                VerifyIosStatic = $runIosStatic
                ToastScan = $runToastScan
                ModuleBoundaries = $boundariesMode
                HelperTests = $runHelperTests
                OkfTests = $runOkfTests
                GeminiHookTests = $runGeminiHookTests
                ChangeSelection = $checkChangeSelection
                DocDriftPrefilter = $runDocDriftPrefilter
            }
            GradleArgs = @($finalGradleArgs)
            Notices = @($notices)
        }
        ConvertTo-Json -InputObject $planObj -Depth 6
        exit 0
    }

    # Resolve Python only if a Python-backed gate will run
    $pyExe = $null
    if ($runIosStatic -or $runOkfTests -or $runGeminiHookTests -or $checkChangeSelection -or $runDocDriftPrefilter) {
        $minPy = if ($checkChangeSelection -or $runDocDriftPrefilter -or $runOkfTests) { [version]'3.13' } else { [version]'3.10' }
        $pyExe = Resolve-AgentPython -Root $Root -Python $Python -MinVersion $minPy
        if (-not $pyExe) {
            throw "Python $($minPy)+ required (prepare .venv-docs or pass -Python)"
        }
    }

    foreach ($notice in $notices) { Write-Host $notice }

    if ($runToastScan -and $androidProdKotlinPaths.Count -gt 0) {
        foreach ($rel in $androidProdKotlinPaths) {
            $full = Join-Path $Root $rel
            if (-not (Test-Path -LiteralPath $full -PathType Leaf)) { continue }
            $txt = Read-AgentText $full
            if ($txt -match '\bToast\.makeText\b') {
                throw "Disallowed Toast.makeText in Android production source: $rel (use AppSnackbarManager)"
            }
        }
        Write-Host "PASS: Toast.makeText scan ($($androidProdKotlinPaths.Count) files)"
    }

    if ($runDocs) {
        Invoke-LoggedPsScript -Name 'verify_docs' -ScriptPath (Join-Path $PSScriptRoot 'verify_docs.ps1') -ScriptParams @{ Root = $Root }
    }
    if ($runStrings) {
        $defRoot = [System.IO.Path]::GetFullPath((Join-Path $PSScriptRoot '../..'))
        $strParams = if ($Root -ne $defRoot) { @{ ResourceRoot = (Join-Path $Root 'core/common/src/main/res') } } else { @{} }
        Invoke-LoggedPsScript -Name 'verify_strings' -ScriptPath (Join-Path $PSScriptRoot 'verify_strings.ps1') -ScriptParams $strParams
        $iosStrParams = @{ Root = $Root }
        if ($Python) { $iosStrParams['Python'] = $Python }
        Invoke-LoggedPsScript -Name 'verify_ios_strings' -ScriptPath (Join-Path $PSScriptRoot 'verify_ios_strings.ps1') -ScriptParams $iosStrParams
    }
    if ($runIosStatic) {
        Invoke-LoggedPython -Name 'verify_ios_static' -PyExe $pyExe -PyArgs @((Join-Path $PSScriptRoot 'verify_ios_static.py'), '--repo-root', $Root)
    }
    if ($boundariesMode -eq 'source') {
        Invoke-LoggedPsScript -Name 'module_boundaries_source' -ScriptPath (Join-Path $PSScriptRoot 'verify_module_boundaries.ps1') -ScriptParams @{ Root = $Root; SourceOnly = $true }
    } elseif ($boundariesMode -eq 'full') {
        Invoke-LoggedPsScript -Name 'module_boundaries_full' -ScriptPath (Join-Path $PSScriptRoot 'verify_module_boundaries.ps1') -ScriptParams @{ Root = $Root }
    }
    if ($runHelperTests) {
        Invoke-LoggedPsScript -Name 'test_agent_tools' -ScriptPath (Join-Path $PSScriptRoot 'test_agent_tools.ps1') -ScriptParams @{} -ScrubGit
    }
    if ($runOkfTests) {
        Invoke-LoggedPython -Name 'okf_unittests' -PyExe $pyExe -PyArgs @('-m', 'unittest', 'discover', '-s', (Join-Path $Root 'scripts/okf'), '-p', 'test_*.py') -ScrubGit
    }
    if ($runGeminiHookTests) {
        Invoke-LoggedPython -Name 'gemini_hook_unittests' -PyExe $pyExe -PyArgs @('-m', 'unittest', 'discover', '-s', (Join-Path $Root '.gemini/hooks'), '-p', 'test_*.py') -ScrubGit
    }
    if ($checkChangeSelection) {
        $csArgs = @((Join-Path $Root 'scripts/okf/check_change_selection.py'), '--repo-root', $Root, '--base', $BaseRef, '--candidate', 'HEAD')
        Invoke-LoggedPython -Name 'check_change_selection' -PyExe $pyExe -PyArgs $csArgs
    }
    if ($runDocDriftPrefilter) {
        $ev = Ensure-EvidenceDir
        $prev = $ErrorActionPreference
        try {
            $ErrorActionPreference = 'Continue'
            $driftOut = @(& $pyExe -B (Join-Path $Root 'scripts/okf/doc_drift_prefilter.py') --repo-root $Root --base $BaseRef --candidate HEAD --output (Join-Path $ev 'doc-drift.json') 2>&1 | ForEach-Object { $_.ToString() })
            Write-AgentText (Join-Path $ev 'doc-drift.log') ($driftOut -join [Environment]::NewLine)
            if ($LASTEXITCODE -eq 2) {
                throw "doc_drift_prefilter.py exited 2 (unavailable Git or OKF index state)"
            }
            Write-Host "PASS: doc_drift_prefilter (advisory, exit $LASTEXITCODE)"
        } finally { $ErrorActionPreference = $prev }
    }

    if ($finalGradleArgs.Count -gt 0) {
        # Ensure JAVA_HOME fallback to Android Studio JBR on Windows GUI launches if unset and java missing
        if ($env:OS -eq 'Windows_NT' -and -not $env:JAVA_HOME -and -not (Get-Command java -ErrorAction SilentlyContinue)) {
            $jbr = 'C:\Program Files\Android\Android Studio\jbr'
            if (Test-Path -LiteralPath (Join-Path $jbr 'bin/java.exe') -PathType Leaf) { $env:JAVA_HOME = $jbr }
        }
        $launch = Get-AgentGradleInvocation $Root @($finalGradleArgs)
        $ev = Ensure-EvidenceDir
        $gradleLog = Join-Path $ev 'gradle.log'
        Push-Location $Root
        $prev = $ErrorActionPreference
        $out = @()
        try {
            $ErrorActionPreference = 'Continue'
            $global:LASTEXITCODE = $null
            $out = @(& $launch.Executable @($launch.Arguments) 2>&1 | ForEach-Object { $_.ToString() })
            $code = $LASTEXITCODE
        } finally {
            $ErrorActionPreference = $prev
            Pop-Location
        }
        Write-AgentText $gradleLog ($out -join [Environment]::NewLine)
        if ($null -eq $code -or $code -ne 0) {
            $out | Where-Object { $_ -match '(?i)\b(?:FAIL|FAILURE|ERROR|Exception)\b|^e:\s|^\*\s+What went wrong:' } | Select-Object -First 30 | ForEach-Object { Write-Host $_ }
            $out | Select-Object -Last 25 | ForEach-Object { Write-Host $_ }
            throw "Gradle verification failed (exit $code; log: $gradleLog)"
        }
        Write-Host "PASS: Gradle batch ($($sortedBareTasks.Count) bare tasks, $($gradleTestGroups.Count) filtered test groups)"
    }

    Write-Host "PASS: verify_local -Mode $Mode complete"
    exit 0
} catch {
    Write-Host "FAIL: $_"
    exit 1
} finally {
    [System.Environment]::SetEnvironmentVariable('PYTHONUTF8', $prevPyUtf8, 'Process')
}
