# Hermetic helper regressions. No Gradle, Android device or real ARTEMIS execution.
$ErrorActionPreference='Stop'
. (Join-Path $PSScriptRoot 'common.ps1')
$root=Get-AgentRoot
$scratch=Join-Path ([System.IO.Path]::GetTempPath()) ('ballisticspec_agent_tests_'+[guid]::NewGuid().ToString('N'))
$null=New-Item -ItemType Directory -Path $scratch
$failures=[System.Collections.Generic.List[string]]::new(); $checks=0
function Assert-AgentCheck([bool]$Condition,[string]$Name) {
    $script:checks++
    if (-not $Condition) { $script:failures.Add($Name) }
}
try {
    $doc=Join-Path $scratch 'README.md'
    Write-AgentText $doc '[![License](https://example.invalid/badge.svg)](LICENSE)'
    $targets=@(Get-MarkdownTargets (Read-AgentText $doc))
    Assert-AgentCheck ($targets -contains 'LICENSE') 'Nested badge outer target is visible'
    Assert-AgentCheck (@(Test-DocumentTarget $doc 'LICENSE' $scratch).Count -eq 1) 'Missing badge destination fails'
    Write-AgentText (Join-Path $scratch 'LICENSE') 'fixture'
    Assert-AgentCheck (@(Test-DocumentTarget $doc 'LICENSE' $scratch).Count -eq 0) 'Existing destination passes'
    Write-AgentText $doc "# Heading`n`n## Repeated`n`n## Repeated`n"
    Assert-AgentCheck (@(Test-DocumentTarget $doc '#repeated-1' $scratch).Count -eq 0) 'Duplicate heading suffix resolves'
    Assert-AgentCheck (@(Test-DocumentTarget $doc '#absent' $scratch).Count -eq 1) 'Missing heading fails'
    Assert-AgentCheck (@(Test-DocumentTarget $doc '#L999' $scratch).Count -eq 1) 'Out of range source line fails'
    $bundle=Join-Path $scratch 'docs'; $null=New-Item -ItemType Directory -Path $bundle
    Write-AgentText (Join-Path $bundle 'target.md') "# Exact Heading`n"
    $concept=Join-Path $bundle 'concept.md'
    Write-AgentText $concept "---`ntype: Reference`nsources:`n  - resource: ../README.md`n---`n`n[ok](/target.md#exact-heading)`n[^evidence]: prose`n[label]: target.md`n"
    $targets=@(Get-MarkdownTargets (Read-AgentText $concept))
    Assert-AgentCheck ($targets -contains '/target.md#exact-heading' -and $targets -contains 'target.md' -and $targets -notcontains 'prose') 'Frontmatter and footnotes are not normal link definitions'
    Assert-AgentCheck (@(Test-DocumentTarget $concept '/target.md#exact-heading' $scratch).Count -eq 0) 'Bundle absolute link resolves beneath docs'
    Assert-AgentCheck (@(Test-DocumentTarget $concept '/target.md#Exact-Heading' $scratch).Count -eq 1) 'Bundle heading anchor keeps exact case'
    Assert-AgentCheck (@(Test-DocumentTarget $concept '../README.md' $scratch).Count -eq 0) 'Repository source path may leave bundle'
    $registry=Read-AgentText (Join-Path $root 'AGENTS.md')
    $build=Read-AgentText (Join-Path $root 'app/build.gradle.kts')
    $androidManifest=Read-AgentText (Join-Path $root 'app/src/main/AndroidManifest.xml')
    $filePaths=Read-AgentText (Join-Path $root 'core/common/src/main/res/xml/file_paths.xml')
    $navigation=Read-AgentText (Join-Path $root 'app/src/main/java/com/eli/ballisticspec/ui/navigation/AppScreenNavigation.kt')
    Assert-AgentCheck (@(Test-AgentAppRegistry $registry $build $androidManifest $filePaths $navigation).Count -eq 0) 'Current app registry matches build, manifest, provider paths and resolver'
    $wrongRoute=$registry.Replace('target_route: "AppDestinations.BallisticTable"','target_route: "AppDestinations.Settings"')
    Assert-AgentCheck (@(Test-AgentAppRegistry $wrongRoute $build $androidManifest $filePaths $navigation) -match 'Deep link route mismatch').Count -gt 0 'Wrong documented destination fails even when URI token exists'
    $wrongResolver=$navigation.Replace('data.contains("ballistics") -> BallisticTable','data.contains("ballistics") -> Settings')
    Assert-AgentCheck (@(Test-AgentAppRegistry $registry $build $androidManifest $filePaths $wrongResolver) -match 'Deep link route mismatch').Count -gt 0 'Changed resolver destination fails documented route mapping'
    $wrongAuthority=$registry.Replace('file_provider_authority: "com.eli.ballisticspec.fileprovider"','file_provider_authority: "com.eli.other.fileprovider"')
    Assert-AgentCheck (@(Test-AgentAppRegistry $wrongAuthority $build $androidManifest $filePaths $navigation) -match 'FileProvider authority').Count -gt 0 'Wrong documented provider authority fails'
    $wrongAlias=$filePaths.Replace('name="cache_images"','name="wrong_cache"')
    Assert-AgentCheck (@(Test-AgentAppRegistry $registry $build $androidManifest $wrongAlias $navigation) -match 'FileProvider alias/root mismatch').Count -gt 0 'Wrong FileProvider alias fails'
    $duplicateAlias=$registry.Replace('path_name: "external_images"','path_name: "cache_images"')
    Assert-AgentCheck (@(Test-AgentAppRegistry $duplicateAlias $build $androidManifest $filePaths $navigation) -match 'Duplicate AGENTS FileProvider alias').Count -gt 0 'Duplicate documented alias cannot replace a missing alias'
    $falseGuard=$navigation.Replace('data.contains("ballistics") -> BallisticTable','data.contains("ballistics") && false -> BallisticTable')
    Assert-AgentCheck (@(Test-AgentAppRegistry $registry $build $androidManifest $filePaths $falseGuard) -match 'Unsupported deep-link resolver branch').Count -gt 0 'False guard is not interpreted as a supported substring predicate'
    $priorBranch=$navigation.Replace('return when {',"return when {`n            data.startsWith(`"app://`") -> Settings")
    Assert-AgentCheck (@(Test-AgentAppRegistry $registry $build $androidManifest $filePaths $priorBranch) -match 'Unsupported deep-link resolver branch').Count -gt 0 'Unsupported earlier resolver branch is reported'
    $missingProvider=[regex]::Replace($androidManifest,'(?s)\s*<provider\b.*?</provider>','')
    Assert-AgentCheck (@(Test-AgentAppRegistry $registry $build $missingProvider $filePaths $navigation) -match 'FileProvider').Count -gt 0 'Missing manifest provider returns diagnostics'
    $missingActivity=[regex]::Replace($androidManifest,'(?s)\s*<activity\b.*?</activity>','')
    Assert-AgentCheck (@(Test-AgentAppRegistry $registry $build $missingActivity $filePaths $navigation) -match 'manifest activity').Count -gt 0 'Missing manifest activity returns diagnostics'
    $fakePython=Join-Path $scratch 'failing-python.ps1'; Write-AgentText $fakePython 'exit 19'
    $null=& (Join-Path $PSScriptRoot 'verify_okf.ps1') -Root $scratch -Python $fakePython 6>$null
    Assert-AgentCheck ($LASTEXITCODE -eq 19) 'OKF wrapper propagates validation process failure'
    Write-AgentText $doc ('````text'+"`n"+'[old](missing.md)'+"`n"+'```'+"`n"+'````'+"`n")
    Assert-AgentCheck (@(Test-TextHygiene $doc).Count -eq 0) 'Long enclosing fence supports embedded shorter fence'
    Assert-AgentCheck (@(Get-MarkdownTargets (Read-AgentText $doc)).Count -eq 0) 'Literal dossier links are not active links'
    Write-AgentText $doc ('```'+"`n"+'unfinished')
    Assert-AgentCheck (@(Test-TextHygiene $doc) -contains 'Unclosed fenced code block') 'Unclosed fence fails'
    [System.IO.File]::WriteAllBytes($doc,([byte[]]@(239,187,191,65)))
    Assert-AgentCheck (@(Test-TextHygiene $doc) -contains 'Byte order mark is not allowed') 'UTF8 BOM fails'
    [System.IO.File]::WriteAllBytes($doc,([byte[]]@(255,254,65,0)))
    Assert-AgentCheck (@(Test-TextHygiene $doc) -contains 'Byte order mark is not allowed') 'UTF16 BOM fails'
    Write-AgentText $doc '# Fixture'
    Write-AgentText (Join-Path $scratch 'refs_dump.txt') 'snapshot'
    $null=New-Item -ItemType Directory -Path (Join-Path $scratch '.agents/subagents') -Force
    Write-AgentText (Join-Path $scratch '.agents/subagents/sample.md') 'role'
    $inventory=@(Get-ProjectDocuments $scratch | ForEach-Object Name)
    Assert-AgentCheck ($inventory -contains 'refs_dump.txt' -and $inventory -contains 'sample.md') 'Inventory includes snapshots and hidden role files'
    Assert-AgentCheck ((Get-FormatSignature '%1$s') -cne (Get-FormatSignature '%1$d')) 'Equal-count wrong argument type fails'
    Assert-AgentCheck ((Get-FormatSignature '%1$s %2$d') -ceq (Get-FormatSignature '%2$d %1$s')) 'Positional reordering passes'
    Assert-AgentCheck ((Get-FormatSignature '%% %n %1$.2f') -ceq '1:f') 'Percent/newline do not consume arguments'
    Assert-AgentCheck ((Get-FormatSignature '%s %<s') -ceq '1:s|1:s') 'Relative format argument is retained'
    $unit=Get-AgentTestPlan $root '' 'AllLanguagesStringParityTest' 'unit'
    Assert-AgentCheck ($unit.Module -eq ':app' -and $unit.Task -eq ':app:testDebugUnitTest') 'Actual unit test routes to app'
    $instrument=Get-AgentTestPlan $root ':app' 'com.example.ScreenTest' 'instrumentation'
    Assert-AgentCheck ($instrument.Arguments -contains '-Pandroid.testInstrumentationRunnerArguments.class=com.example.ScreenTest') 'Instrumentation selects runner class'
    foreach ($selector in @('*','???','com.eli.*','com.eli.???','*#someMethod','com.eli.*#someMethod','*Test*')) {
        $rejected=$false
        try { $null=Get-AgentTestPlan $root ':app' $selector 'unit' } catch { $rejected=$true }
        Assert-AgentCheck $rejected "Untargeted class selector is rejected: $selector"
    }
    foreach ($selector in @('ExampleTest','com.example.ExampleTest','com.example.ExampleTest*','com.example.ExampleTest.someMethod','com.example.ExampleTest.*')) {
        $selected=Get-AgentTestPlan $root ':app' $selector 'unit'
        Assert-AgentCheck ($selected.Arguments -contains $selector) "Named class/method selection is preserved: $selector"
    }
    $null=New-Item -ItemType Directory -Path (Join-Path $scratch 'app/src/test/a') -Force
    $null=New-Item -ItemType Directory -Path (Join-Path $scratch 'core/demo/src/test/b') -Force
    Write-AgentText (Join-Path $scratch 'app/src/test/a/SameTest.kt') 'class SameTest'
    Write-AgentText (Join-Path $scratch 'core/demo/src/test/b/SameTest.kt') 'class SameTest'
    $ambiguous=$false
    try { $null=Get-AgentTestPlan $scratch '' 'SameTest' 'unit' } catch { $ambiguous=$true }
    Assert-AgentCheck $ambiguous 'Ambiguous test discovery fails instead of selecting first file'
    $artemis=@(Get-AgentArtemisArguments 'Task' 'Inspect target' 'flash' 'fixture-device')
    Assert-AgentCheck ($artemis[-2] -eq '--device-serial' -and $artemis[-1] -eq 'fixture-device' -and $artemis[3] -eq 'Inspect target') 'ARTEMIS device flag and task argument match CLI contract'
    Assert-AgentCheck ((@(Get-AgentArtemisArguments 'Doctor' '' '' '') -join ' ') -eq '-m artemis doctor') 'ARTEMIS doctor arguments invoke existing interpreter directly'
    $missingEnvironment=$false
    try { $null=Get-AgentArtemisInterpreter $scratch } catch { $missingEnvironment=$true }
    Assert-AgentCheck $missingEnvironment 'Missing ARTEMIS environment fails without installation'
    Write-AgentText (Join-Path $scratch 'gradlew') '#!/bin/sh'
    $unixLaunch=Get-AgentGradleInvocation $scratch @('task') $false
    Assert-AgentCheck ($unixLaunch.Executable -eq 'sh' -and $unixLaunch.Arguments[0] -eq (Join-Path $scratch 'gradlew')) 'Unix wrapper does not require executable mode'
    $missingWrapper=$false
    try { $null=Get-AgentGradleInvocation (Join-Path $scratch 'absent') @('task') } catch { $missingWrapper=$true }
    Assert-AgentCheck $missingWrapper 'Missing Gradle wrapper fails preflight'

    $node=ConvertTo-AgentUiNode ([pscustomobject]@{contentDesc='Only description';bounds=@(0,0,20,40)}) 'Android'
    Assert-AgentCheck ($node.contentDesc -eq 'Only description' -and $node.enabled -eq 'unknown') 'Android JSON description and unknown state preserved'
    [xml]$xml='<node text="" content-desc="Disabled" resource-id="test:id/control" bounds="[0,0][20,40]" enabled="false" />'
    $node=ConvertTo-AgentUiNode $xml.node 'Adb'
    Assert-AgentCheck ($node.enabled -eq 'false' -and $node.resourceId -eq 'test:id/control') 'ADB enabled state and ID preserved'
    $center=Get-AgentBoundsCenter '[0,0][20,40]'
    Assert-AgentCheck ($center[0] -eq 10 -and $center[1] -eq 20) 'Bounds resolve correct center'

    # Fake adb never talks to a device; native failures are explicit fixture outcomes.
    $global:BallisticSpecFixturePullFails=$true
    $global:BallisticSpecFixtureTapCount=0
    function adb {
        $global:LASTEXITCODE=0
        if ($args -contains 'tap') { $global:BallisticSpecFixtureTapCount++ }
        if ($args[0] -eq 'devices') { "fixture-device`tdevice"; return }
        if ($args -contains 'pull') {
            if ($global:BallisticSpecFixturePullFails) { $global:LASTEXITCODE=17; return }
            $destination=$args[-1]
            if ($destination.EndsWith('.xml')) { Write-AgentText $destination '<hierarchy><node text="Present" content-desc="" resource-id="" bounds="[0,0][20,40]" enabled="true" /></hierarchy>' }
            else { [System.IO.File]::WriteAllBytes($destination,([byte[]]@(137,80,78,71,13,10,26,10,0))) }
        }
    }
    $null=& (Join-Path $PSScriptRoot 'dump_ui.ps1') -Device fixture-device -Engine Adb -Filter Present 6>$null
    Assert-AgentCheck ($LASTEXITCODE -ne 0) 'Failed UI pull cannot report success'
    $global:BallisticSpecFixturePullFails=$false
    $null=& (Join-Path $PSScriptRoot 'dump_ui.ps1') -Device fixture-device -Engine Adb -Filter Missing 6>$null
    Assert-AgentCheck ($LASTEXITCODE -ne 0) 'Missing UI selector fails'
    $json=& (Join-Path $PSScriptRoot 'dump_ui.ps1') -Device fixture-device -Engine Adb -Filter Present -Format Json 6>$null
    Assert-AgentCheck ($LASTEXITCODE -eq 0 -and (@($json | ConvertFrom-Json)[0].text -eq 'Present')) 'Fresh matching UI evidence succeeds'
    $existing=Join-Path $scratch 'existing.png'; Write-AgentText $existing 'preserve'
    $null=& (Join-Path $PSScriptRoot 'tap_and_capture.ps1') -Output $existing -Device fixture-device -SleepMs 0 6>$null
    Assert-AgentCheck ($LASTEXITCODE -ne 0 -and (Read-AgentText $existing) -ceq 'preserve') 'Existing screenshot is preserved'
    $global:BallisticSpecFixturePullFails=$true
    $newImage=Join-Path $scratch 'failed.png'
    $null=& (Join-Path $PSScriptRoot 'tap_and_capture.ps1') -Output $newImage -Device fixture-device -SleepMs 0 6>$null
    Assert-AgentCheck ($LASTEXITCODE -ne 0 -and -not (Test-Path $newImage)) 'Failed screenshot pull leaves no success artifact'
    function android {
        $global:LASTEXITCODE=0
        '[{"text":"Present","contentDesc":"","bounds":"[0,0][20,40]"}]'
    }
    $null=& (Join-Path $PSScriptRoot 'tap_and_capture.ps1') -Filter Present -Output $newImage -Device fixture-device -SleepMs 0 6>$null
    Assert-AgentCheck ($LASTEXITCODE -ne 0 -and $global:BallisticSpecFixtureTapCount -eq 0) 'Unknown enabled state never causes tap when ADB confirmation fails'
    $global:BallisticSpecFixturePullFails=$false
    Push-Location $scratch
    try {
        $null=& (Join-Path $PSScriptRoot 'tap_and_capture.ps1') -Filter Present -Output 'relative.png' -Device fixture-device -SleepMs 0 6>$null
        Assert-AgentCheck ($LASTEXITCODE -eq 0 -and (Test-Path -LiteralPath (Join-Path $scratch 'relative.png')) -and $global:BallisticSpecFixtureTapCount -eq 1) 'ADB-confirmed tap writes relative output in PowerShell directory'
    } finally { Pop-Location }
    $sqlite=Join-Path $scratch 'fake-sqlite.ps1'; Write-AgentText $sqlite 'exit 23'
    $snapshot=Join-Path $scratch 'snapshot.db'; [System.IO.File]::WriteAllBytes($snapshot,([byte[]]::new(100)))
    $null=& (Join-Path $PSScriptRoot 'query_db.ps1') -Snapshot $snapshot -Sqlite $sqlite 6>$null
    Assert-AgentCheck ($LASTEXITCODE -eq 23 -and (Test-Path $snapshot)) 'Query failure code propagates and caller snapshot remains'

    $git=Get-Command git -ErrorAction SilentlyContinue
    $gitExe=if ($git) { $git.Source } elseif ($env:OS -eq 'Windows_NT') { 'C:/Program Files/Git/cmd/git.exe' } else { '' }
    if (-not $gitExe -or -not (Test-Path $gitExe)) { throw 'Git required for isolated hook tests' }
    $repo=Join-Path $scratch 'repo'; $null=New-Item -ItemType Directory -Path $repo
    & $gitExe -C $repo init -q
    if ($LASTEXITCODE -ne 0) { throw 'Fixture git init failed' }
    $null=& (Join-Path $PSScriptRoot 'setup_hooks.ps1') -Root $repo 6>$null
    Assert-AgentCheck ($LASTEXITCODE -eq 0 -and (Test-Path (Join-Path $repo '.git/hooks/pre-commit'))) 'Hook installs in normal repo'
    $custom=Join-Path $repo 'custom-hooks'; $null=New-Item -ItemType Directory -Path $custom
    & $gitExe -C $repo config core.hooksPath custom-hooks
    $null=& (Join-Path $PSScriptRoot 'setup_hooks.ps1') -Root $repo 6>$null
    $hook=Join-Path $custom 'pre-commit'
    Assert-AgentCheck ($LASTEXITCODE -eq 0 -and (Test-Path $hook)) 'Hook honors configured path'
    Write-AgentText $hook 'existing-user-hook'
    $null=& (Join-Path $PSScriptRoot 'setup_hooks.ps1') -Root $repo 6>$null
    Assert-AgentCheck ($LASTEXITCODE -ne 0 -and (Read-AgentText $hook) -ceq 'existing-user-hook') 'User hook is never overwritten'
    $gitfile=Join-Path $scratch 'gitfile'; $null=New-Item -ItemType Directory -Path $gitfile
    Write-AgentText (Join-Path $gitfile '.git') ('gitdir: '+(Join-Path $repo '.git').Replace('\','/')+"`n")
    & $gitExe -C $repo config --unset core.hooksPath
    $null=& (Join-Path $PSScriptRoot 'setup_hooks.ps1') -Root $gitfile 6>$null
    Assert-AgentCheck ($LASTEXITCODE -eq 0) 'Git-file checkout resolves existing common hook'
    if ($env:OS -ne 'Windows_NT') {
        & test -x (Join-Path $repo '.git/hooks/pre-commit')
        Assert-AgentCheck ($LASTEXITCODE -eq 0) 'Unix hook is executable'
    }
    $dossier=Join-Path $scratch 'dossier.md'
    $null=& (Join-Path $PSScriptRoot 'generate_audit_dossier.ps1') -Output $dossier 6>$null
    $dossierBody=Read-AgentText $dossier
    Assert-AgentCheck ($LASTEXITCODE -eq 0 -and $dossierBody.Contains('## .agents/subagents/doc-maintainer.md') -and $dossierBody.Contains('## docs/architecture/unit-system.md')) 'Dossier includes roles and curated unit contract'
    Assert-AgentCheck (@(Get-MarkdownTargets $dossierBody).Count -eq 0 -and @(Test-TextHygiene $dossier).Count -eq 0) 'Dossier has balanced literal sections and no broken copied links'
    Push-Location $scratch
    try {
        $null=& (Join-Path $PSScriptRoot 'generate_audit_dossier.ps1') -Output 'relative-dossier.md' 6>$null
        Assert-AgentCheck ($LASTEXITCODE -eq 0 -and (Test-Path -LiteralPath (Join-Path $scratch 'relative-dossier.md'))) 'Dossier relative output follows PowerShell location'
    } finally { Pop-Location }
} catch { $failures.Add("Unexpected fixture error: $_") }
finally {
    # Remove only the uniquely created fixture tree, after containment validation.
    $relative=Get-AgentRelativePath ([System.IO.Path]::GetTempPath()) $scratch
    if ($relative -notmatch '^ballisticspec_agent_tests_[a-f0-9]+$') { throw 'Unsafe fixture cleanup path' }
    Remove-Item -LiteralPath $scratch -Recurse -Force
}
foreach ($failure in $failures) { Write-Host "FAIL: $failure" }
if ($failures.Count) { Write-Host "$($failures.Count) failures across $checks assertions"; exit 1 }
Write-Host "PASS: $checks helper regression assertions; fake device commands, isolated Git repos, no commits."
exit 0
