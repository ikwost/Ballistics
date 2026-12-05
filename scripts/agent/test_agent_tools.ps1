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
    & (Join-Path $PSScriptRoot 'test_preview_helpers.ps1')
    Assert-AgentCheck ($LASTEXITCODE -eq 0) 'Observed preview evidence regressions pass'
    & (Join-Path $PSScriptRoot 'test_html_selectors.ps1')
    Assert-AgentCheck ($LASTEXITCODE -eq 0) 'Alternate checkout selector runner/cwd regression passes'
    $node=Get-Command node -ErrorAction SilentlyContinue
    if (-not $node) { throw 'Node required for hermetic actual-HTML exercise regression; no dependencies are installed' }
    Push-Location $root
    $prevEa = $ErrorActionPreference
    try { $ErrorActionPreference = 'Continue'; & $node.Source (Join-Path $PSScriptRoot 'test_html_exercise.cjs') }
    finally { $ErrorActionPreference = $prevEa; Pop-Location }
    Assert-AgentCheck ($LASTEXITCODE -eq 0) 'Actual illustrative HTML exercise regressions pass'
    & (Join-Path $PSScriptRoot 'test_document_targets.ps1')
    Assert-AgentCheck ($LASTEXITCODE -eq 0) 'Independent local-link resolver regressions pass'
    & (Join-Path $PSScriptRoot 'test_module_boundaries.ps1')
    Assert-AgentCheck ($LASTEXITCODE -eq 0) 'Module source boundary fixture regressions pass'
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
    $build=Read-AgentText (Join-Path $root 'app/androidApp/build.gradle.kts')
    $androidManifest=Read-AgentText (Join-Path $root 'app/androidApp/src/main/AndroidManifest.xml')
    $filePaths=Read-AgentText (Join-Path $root 'core/common/src/main/res/xml/file_paths.xml')
    $navigation=Read-AgentText (Join-Path $root 'app/androidApp/src/main/java/com/eli/ballisticspec/ui/navigation/AppScreenNavigation.kt')
    Assert-AgentCheck (@(Test-AgentAppRegistry $registry $build $androidManifest $filePaths $navigation).Count -eq 0) 'Current app registry matches build, manifest, provider paths and resolver'
    $wrongRoute=$registry.Replace('target_route: "AppDestinations.BallisticTable"','target_route: "AppDestinations.Settings"')
    Assert-AgentCheck (@(Test-AgentAppRegistry $wrongRoute $build $androidManifest $filePaths $navigation) -match 'Deep link route mismatch').Count -gt 0 'Wrong documented destination fails even when URI token exists'
    $ballisticsBranch='"app://ballistics", "app://ballistics/" -> BallisticTable'
    Assert-AgentCheck ($navigation.Contains($ballisticsBranch)) 'Resolver mutation fixture matches an actual branch'
    $wrongResolver=$navigation.Replace($ballisticsBranch,'"app://ballistics", "app://ballistics/" -> Settings')
    Assert-AgentCheck (@(Test-AgentAppRegistry $registry $build $androidManifest $filePaths $wrongResolver) -match 'Deep link route mismatch').Count -gt 0 'Changed resolver destination fails documented route mapping'
    $wrongAuthority=$registry.Replace('file_provider_authority: "com.eli.ballisticspec.fileprovider"','file_provider_authority: "com.eli.other.fileprovider"')
    Assert-AgentCheck (@(Test-AgentAppRegistry $wrongAuthority $build $androidManifest $filePaths $navigation) -match 'FileProvider authority').Count -gt 0 'Wrong documented provider authority fails'
    $wrongAlias=$filePaths.Replace('name="cache_images"','name="wrong_cache"')
    Assert-AgentCheck (@(Test-AgentAppRegistry $registry $build $androidManifest $wrongAlias $navigation) -match 'FileProvider alias/root mismatch').Count -gt 0 'Wrong FileProvider alias fails'
    $duplicateAlias=$registry.Replace('path_name: "external_images"','path_name: "cache_images"')
    Assert-AgentCheck (@(Test-AgentAppRegistry $duplicateAlias $build $androidManifest $filePaths $navigation) -match 'Duplicate AGENTS FileProvider alias').Count -gt 0 'Duplicate documented alias cannot replace a missing alias'
    $falseGuard=$navigation.Replace($ballisticsBranch,'"app://ballistics", "app://ballistics/" if false -> BallisticTable')
    Assert-AgentCheck (@(Test-AgentAppRegistry $registry $build $androidManifest $filePaths $falseGuard) -match 'Unsupported deep-link resolver branch').Count -gt 0 'False guard is not interpreted as a literal branch'
    $priorBranch=$navigation.Replace('return when (data) {',"return when (data) {`n            data.startsWith(`"app://`") -> Settings")
    Assert-AgentCheck (@(Test-AgentAppRegistry $registry $build $androidManifest $filePaths $priorBranch) -match 'Unsupported deep-link resolver branch').Count -gt 0 'Unsupported earlier resolver branch is reported'
    $duplicateLiteral=$navigation.Replace($ballisticsBranch,'"app://ballistics", "app://ballistics", "app://ballistics/" -> BallisticTable')
    Assert-AgentCheck (@(Test-AgentAppRegistry $registry $build $androidManifest $filePaths $duplicateLiteral) -match 'Duplicate deep-link resolver literal').Count -gt 0 'Duplicate literal within a branch fails'
    $duplicateBranch=$navigation.Replace($ballisticsBranch,($ballisticsBranch+"`n            "+$ballisticsBranch))
    Assert-AgentCheck (@(Test-AgentAppRegistry $registry $build $androidManifest $filePaths $duplicateBranch) -match 'Duplicate deep-link resolver literal').Count -gt 0 'Duplicate literal across branches fails'
    $missingFallback=$navigation.Replace('else -> null','')
    Assert-AgentCheck (@(Test-AgentAppRegistry $registry $build $androidManifest $filePaths $missingFallback) -match 'Missing deep-link resolver null fallback').Count -gt 0 'Missing null fallback fails'
    $wrongFallback=$navigation.Replace('else -> null','else -> Settings')
    Assert-AgentCheck (@(Test-AgentAppRegistry $registry $build $androidManifest $filePaths $wrongFallback) -match 'Unsupported deep-link resolver branch').Count -gt 0 'Non-null fallback fails'
    $earlyFallback=$navigation.Replace('return when (data) {',"return when (data) {`n            else -> null")
    Assert-AgentCheck (@(Test-AgentAppRegistry $registry $build $androidManifest $filePaths $earlyFallback) -match 'Unsupported deep-link resolver branch').Count -gt 0 'Branches after a fallback fail'
    foreach ($replacement in @('intent?.dataString?.trim()', 'intent?.dataString?.lowercase()')) {
        $normalized=$navigation.Replace('intent?.dataString', $replacement)
        Assert-AgentCheck (@(Test-AgentAppRegistry $registry $build $androidManifest $filePaths $normalized) -match 'Unsupported deep-link resolver function').Count -gt 0 "Transformed raw input fails: $replacement"
    }
    $wrongSubject=$navigation.Replace('when (data)', 'when (data.trim())')
    Assert-AgentCheck (@(Test-AgentAppRegistry $registry $build $androidManifest $filePaths $wrongSubject) -match 'Unsupported deep-link resolver function').Count -gt 0 'Transformed when subject fails'
    $earlyReturn=$navigation.Replace('return when (data)', 'if (true) return Settings; return when (data)')
    Assert-AgentCheck (@(Test-AgentAppRegistry $registry $build $androidManifest $filePaths $earlyReturn) -match 'Unsupported deep-link resolver function').Count -gt 0 'Executable prelude fails'
    $missingAlias=$navigation.Replace(', "app://profiles/"', '')
    Assert-AgentCheck (@(Test-AgentAppRegistry $registry $build $androidManifest $filePaths $missingAlias) -match 'Deep link route mismatch: app://profiles/').Count -gt 0 'Undocumented alias root spelling remains mandatory'
    $unexpectedLiteral=$navigation.Replace($ballisticsBranch,'"app://unknown", "app://ballistics", "app://ballistics/" -> BallisticTable')
    Assert-AgentCheck (@(Test-AgentAppRegistry $registry $build $androidManifest $filePaths $unexpectedLiteral) -match 'Unexpected deep-link resolver literal').Count -gt 0 'Additional accepted spelling fails'
    $wrongAlias=$navigation.Replace('"app://profiles/" -> Favorites', '"app://profiles/" -> Settings')
    Assert-AgentCheck (@(Test-AgentAppRegistry $registry $build $androidManifest $filePaths $wrongAlias) -match 'Deep link route mismatch: app://profiles').Count -gt 0 'Alias mapping checked independently of canonical AGENTS rows'
    $nonDefaultPayload=$navigation.Replace('-> HitFactor()', '-> HitFactor(99.0)')
    Assert-AgentCheck (@(Test-AgentAppRegistry $registry $build $androidManifest $filePaths $nonDefaultPayload) -match 'Unsupported deep-link resolver branch').Count -gt 0 'Nondefault route payload fails'
    $wrongConstructor=$navigation.Replace('-> HitFactor()', '-> HitFactor')
    Assert-AgentCheck (@(Test-AgentAppRegistry $registry $build $androidManifest $filePaths $wrongConstructor) -match 'Deep link route mismatch').Count -gt 0 'Default HitFactor constructor remains mandatory'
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
    # Independent format literals frozen before the production repair.
    foreach ($extension in @('.txt','.rst','.adoc','.json','.ps1','.psd1')) {
        $formatPath=Join-Path $scratch ('trace'+$extension)
        Write-AgentText $formatPath "  ~~~~^^`n"
        Assert-AgentCheck (@(Test-TextHygiene $formatPath) -notcontains 'Unclosed fenced code block') "Non-Markdown fence marker $extension"
    }
    foreach ($extension in @('.md','.MD')) {
        foreach ($literal in @("  ~~~~^^`n",('```'+"`n"))) {
            $formatPath=Join-Path $scratch ('trace'+$extension); Write-AgentText $formatPath $literal
            Assert-AgentCheck (@(Test-TextHygiene $formatPath) -contains 'Unclosed fenced code block') "Markdown unclosed marker $extension"
        }
    }
    $encodingCases=@(
        @{Bytes=[byte[]](239,187,191,65);Diagnostic='Byte order mark is not allowed'},
        @{Bytes=[byte[]](255,254,65,0);Diagnostic='Byte order mark is not allowed'},
        @{Bytes=[byte[]](254,255,0,65);Diagnostic='Byte order mark is not allowed'},
        @{Bytes=[byte[]](195,40);Diagnostic='Invalid UTF-8'},
        @{Bytes=[byte[]](65,0,66);Diagnostic='Unexpected control character'},
        @{Bytes=[byte[]](195,131,194,169);Diagnostic='Possible mojibake'}
    )
    foreach ($extension in @('.txt','.md','.ps1')) {
        foreach ($case in $encodingCases) {
            $formatPath=Join-Path $scratch ('encoding'+$extension); [IO.File]::WriteAllBytes($formatPath,$case.Bytes)
            Assert-AgentCheck (@(Test-TextHygiene $formatPath) -contains $case.Diagnostic) "Original hygiene diagnostic $extension $($case.Diagnostic)"
        }
    }
    $invalidHelper=Join-Path $scratch 'invalid-helper.ps1'; Write-AgentText $invalidHelper 'function Broken {'
    $parserTokens=$null;$parserErrors=$null
    $null=[Management.Automation.Language.Parser]::ParseFile($invalidHelper,[ref]$parserTokens,[ref]$parserErrors)
    Assert-AgentCheck (@($parserErrors).Count -gt 0) 'Independent PowerShell parser still rejects invalid helper'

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
    Assert-AgentCheck ((Get-FormatSignature 'plain text') -ceq '') 'Plain text without percent returns empty format signature'
    $unit=Get-AgentTestPlan $root '' 'AllLanguagesStringParityTest' 'unit'
    Assert-AgentCheck ($unit.Module -eq ':app:androidApp' -and $unit.Task -eq ':app:androidApp:testDebugUnitTest') 'Actual unit test routes to app'
    $instrumentClass = 'com.eli.ballisticspec.ui.settings.components.LanguagePickerBottomSheetTest'
    $instrument=Get-AgentTestPlan $root ':app:androidApp' $instrumentClass 'instrumentation'
    Assert-AgentCheck ($instrument.Arguments -contains "-Pandroid.testInstrumentationRunnerArguments.class=$instrumentClass") 'Instrumentation selects runner class'
    $sameShortName=Get-AgentTestPlan $root '' 'LanguagePickerBottomSheetTest' 'unit'
    Assert-AgentCheck ($sameShortName.Module -eq ':feature:settings:impl') 'Unit discovery excludes the same simple name in instrumentation'
    foreach ($selector in @('*','???','com.eli.*','com.eli.???','*#someMethod','com.eli.*#someMethod','*Test*')) {
        $rejected=$false
        try { $null=Get-AgentTestPlan $root ':app:androidApp' $selector 'unit' } catch { $rejected=$true }
        Assert-AgentCheck $rejected "Untargeted class selector is rejected: $selector"
    }
    foreach ($selector in @('AllLanguagesStringParityTest','com.eli.ballisticspec.util.AllLanguagesStringParityTest','com.eli.ballisticspec.util.AllLanguagesStringParityTest*','com.eli.ballisticspec.util.AllLanguagesStringParityTest.someMethod','com.eli.ballisticspec.util.AllLanguagesStringParityTest.*')) {
        $selected=Get-AgentTestPlan $root ':app:androidApp' $selector 'unit'
        Assert-AgentCheck ($selected.Arguments -contains $selector) "Named class/method selection is preserved: $selector"
    }
    $null=New-Item -ItemType Directory -Path (Join-Path $scratch 'app/src/test/kotlin/a') -Force
    $null=New-Item -ItemType Directory -Path (Join-Path $scratch 'core/demo/src/test/kotlin/b') -Force
    Write-AgentText (Join-Path $scratch 'settings.gradle.kts') 'include(":app", ":core:demo")'
    Write-AgentText (Join-Path $scratch 'app/src/test/kotlin/a/SameTest.kt') ("package a`nclass SameTest")
    Write-AgentText (Join-Path $scratch 'core/demo/src/test/kotlin/b/SameTest.kt') ("package b`nclass SameTest")
    Write-AgentText (Join-Path $scratch 'app/build.gradle.kts') '// hermetic module'
    Write-AgentText (Join-Path $scratch 'core/demo/build.gradle.kts') '// hermetic module'
    $ambiguous=$false
    try { $null=Get-AgentTestPlan $scratch '' 'SameTest' 'unit' } catch { $ambiguous=$true }
    Assert-AgentCheck $ambiguous 'Ambiguous test discovery fails instead of selecting first file'
    $qualified=Get-AgentTestPlan $scratch '' 'a.SameTest' 'unit'
    Assert-AgentCheck ($qualified.Module -eq ':app') 'Exact declared package disambiguates owners'
    $harnessRoot=Join-Path $scratch 'harness workspace'
    $null=New-Item -ItemType Directory -Path (Join-Path $harnessRoot 'app/src/test/kotlin') -Force
    $null=New-Item -ItemType Directory -Path (Join-Path $harnessRoot 'fixtures') -Force
    Write-AgentText (Join-Path $harnessRoot 'settings.gradle.kts') 'include(":app")'
    Write-AgentText (Join-Path $harnessRoot 'app/build.gradle.kts') '// hermetic module'
    Write-AgentText (Join-Path $harnessRoot 'app/src/test/kotlin/ExampleTest.kt') 'class ExampleTest'
    $init=Join-Path $harnessRoot 'fixtures/DI harness.init.gradle'
    Write-AgentText $init '// hermetic existing init script'
    $base=@(':app:testDebugUnitTest','--tests','ExampleTest','--rerun','--no-build-cache','--console=plain')
    $same={ param($actual,$expected) (ConvertTo-Json -Compress -InputObject @($actual)) -ceq (ConvertTo-Json -Compress -InputObject @($expected)) }
    $defaultPlan=Get-AgentTestPlan $harnessRoot ':app' 'ExampleTest' 'unit'
    Assert-AgentCheck (& $same $defaultPlan.Arguments $base) 'Default named-test args require fresh execution and visible output'
    $initPlan=Get-AgentTestPlan $harnessRoot ':app' 'ExampleTest' 'unit' $init
    Assert-AgentCheck (& $same $initPlan.Arguments ($base+@('--init-script',$init))) 'Init script appends exactly two arguments; space remains in one argument'
    $relativePlan=Get-AgentTestPlan $harnessRoot ':app' 'ExampleTest' 'unit' 'fixtures/DI harness.init.gradle'
    Assert-AgentCheck (& $same $relativePlan.Arguments $initPlan.Arguments) 'Relative init path resolves beneath supplied workspace'
    $noCachePlan=Get-AgentTestPlan $harnessRoot ':app' 'ExampleTest' 'unit' '' $true
    Assert-AgentCheck (& $same $noCachePlan.Arguments ($base+@('--no-configuration-cache'))) 'No-cache appends only its documented flag'
    $combinedPlan=Get-AgentTestPlan $harnessRoot ':app' 'ExampleTest' 'unit' $init $true
    Assert-AgentCheck (& $same $combinedPlan.Arguments ($base+@('--init-script',$init,'--no-configuration-cache'))) 'Combined argument order and --tests selection remain exact'
    Assert-AgentCheck ($combinedPlan.Task -eq $defaultPlan.Task -and $combinedPlan.Module -eq $defaultPlan.Module -and $combinedPlan.Kind -eq $defaultPlan.Kind) 'Harness options preserve selected task/module/kind'
    $outside=Join-Path $scratch 'outside.init.gradle'; Write-AgentText $outside '// outside simulated workspace'
    foreach ($badInit in @('fixtures/missing.init.gradle','fixtures','Variable:root',$outside,'../outside.init.gradle','fixtures/*.gradle')) {
        $rejected=$false
        try { $null=Get-AgentTestPlan $harnessRoot ':app' 'ExampleTest' 'unit' $badInit $true } catch { $rejected=$true }
        Assert-AgentCheck $rejected "Init preflight rejects unsupported path before launch: $badInit"
    }
    $rejected=$false
    try { $null=Get-AgentTestPlan $harnessRoot ':app' '*' 'unit' $init $true } catch { $rejected=$true }
    Assert-AgentCheck $rejected 'Harness switches cannot bypass wildcard-only selector rejection'
    $runner=Join-Path $PSScriptRoot 'run_test.ps1'
    $actualBase=@(':app:androidApp:testDebugUnitTest','--tests','AllLanguagesStringParityTest','--rerun','--no-build-cache','--console=plain')
    $actualPlan=@(& $runner -Module ':app:androidApp' -Class 'AllLanguagesStringParityTest' -Plan -q) -join "`n"
    $defaultExit=$LASTEXITCODE; $actualPlan=$actualPlan | ConvertFrom-Json
    Assert-AgentCheck ($defaultExit -eq 0 -and (& $same $actualPlan.Arguments $actualBase)) 'Actual run plan remains bounded and ignores legacy -q'
    $workspaceInit=Join-Path $root 'scripts/agent/common.ps1'
    $actualPlan=@(& $runner -Module ':app:androidApp' -Class 'AllLanguagesStringParityTest' -InitScript $workspaceInit -NoConfigurationCache -Plan) -join "`n"
    $planExit=$LASTEXITCODE; $actualPlan=$actualPlan | ConvertFrom-Json
    Assert-AgentCheck ($planExit -eq 0 -and (& $same $actualPlan.Arguments ($actualBase+@('--init-script',$workspaceInit,'--no-configuration-cache')))) 'Actual runner combined -Plan exposes exact bounded invocation without Gradle'
    Assert-AgentCheck ($actualPlan.Arguments -notcontains 'clean' -and $actualPlan.Arguments -notcontains '--refresh-dependencies') 'Harness introduces no clean or cache mutation arguments'
    $batchPlans=@(& $runner -Classes @('AllLanguagesStringParityTest','AndroidAppMetroGraphTest') -Plan) -join "`n"
    $batchExit=$LASTEXITCODE; $batchPlans=$batchPlans | ConvertFrom-Json
    Assert-AgentCheck ($batchExit -eq 0 -and @($batchPlans).Count -eq 2 -and $batchPlans[0].Module -eq ':app:androidApp' -and $batchPlans[1].Module -eq ':app:androidApp') 'Batch -Classes -Plan resolves multiple selectors in one invocation'
    $commonTest = 'com.eli.ballisticspec.core.model.AppLanguageContractTest'
    $hostPlan=Get-AgentTestPlan $root ':core:preferences-model' $commonTest 'unit'
    Assert-AgentCheck ($hostPlan.Task -eq ':core:preferences-model:testAndroidHostTest') 'Declared common test routes to the opted-in Android host'
    $applePlan=Get-AgentTestPlan $root ':core:preferences-model' $commonTest 'apple' -Device '11111111-2222-3333-4444-555555555555'
    Assert-AgentCheck ($applePlan.Task -eq ':core:preferences-model:iosSimulatorArm64Test' -and $applePlan.Arguments -contains '--device') 'Apple plan names the simulator target and device'
    $fixtureConvention = 'plugins { id("bspec.kmp.library") }'
    Assert-AgentCheck ((Get-AgentAndroidUnitTestTaskName ':fixture' "$fixtureConvention withHostTest {}") -eq 'testAndroidHostTest') 'Convention plugin routes opted-in Android host tests'
    foreach ($buildWithoutConvention in @(
        'plugins { id("bspec.kmp.library.extra") }'
        "// $fixtureConvention"
        "/*`n$fixtureConvention`n*/"
    )) {
        Assert-AgentCheck ((Get-AgentAndroidUnitTestTaskName ':fixture' $buildWithoutConvention) -eq 'testDebugUnitTest') 'Only an active, exact convention plugin ID changes the host task'
    }
    $missingHostOptIn = $false
    try { $null = Get-AgentAndroidUnitTestTaskName ':fixture' $fixtureConvention } catch { $missingHostOptIn = $_.Exception.Message -like 'Android host tests are not enabled:*' }
    Assert-AgentCheck $missingHostOptIn 'Convention plugin does not opt the module into Android host tests'
    $ballisticsTest = 'com.eli.ballisticspec.domain.test.TestResourceReaderContractTest'
    $ballisticsHostPlan=Get-AgentTestPlan $root ':core:ballistics-math' $ballisticsTest 'unit'
    Assert-AgentCheck ($ballisticsHostPlan.Task -eq ':core:ballistics-math:testAndroidHostTest') 'Declared ballistics-math common test routes to the Android host'
    $ballisticsApplePlan=Get-AgentTestPlan $root ':core:ballistics-math' $ballisticsTest 'apple' -Device '11111111-2222-3333-4444-555555555555'
    Assert-AgentCheck ($ballisticsApplePlan.Task -eq ':core:ballistics-math:iosSimulatorArm64Test' -and $ballisticsApplePlan.Arguments -contains '--device') 'Apple plan names the ballistics-math simulator target and device'
    $sharedTest = 'com.eli.ballisticspec.shared.SharedAppearanceEntryPointTest'
    $sharedHostPlan=Get-AgentTestPlan $root ':app:shared' $sharedTest 'unit'
    Assert-AgentCheck ($sharedHostPlan.Task -eq ':app:shared:testAndroidHostTest') 'Declared app:shared common test routes to the Android host'
    $sharedApplePlan=Get-AgentTestPlan $root ':app:shared' $sharedTest 'apple' -Device '11111111-2222-3333-4444-555555555555'
    Assert-AgentCheck ($sharedApplePlan.Task -eq ':app:shared:iosSimulatorArm64Test' -and $sharedApplePlan.Arguments -contains '--device') 'Apple plan names the app:shared simulator target and device'
    $sharedGraphTest = 'com.eli.ballisticspec.shared.SharedAppGraphContractTest'
    $sharedGraphHostPlan=Get-AgentTestPlan $root ':app:shared' $sharedGraphTest 'unit'
    Assert-AgentCheck ($sharedGraphHostPlan.Task -eq ':app:shared:testAndroidHostTest') 'Declared SharedAppGraph contract test routes to the Android host'
    $sharedGraphApplePlan=Get-AgentTestPlan $root ':app:shared' $sharedGraphTest 'apple' -Device '11111111-2222-3333-4444-555555555555'
    Assert-AgentCheck ($sharedGraphApplePlan.Task -eq ':app:shared:iosSimulatorArm64Test' -and $sharedGraphApplePlan.Arguments -contains '--device') 'Apple plan names SharedAppGraph contract test simulator target and device'
    foreach ($suite in @(
        @{Module=':core:database'; Class='com.eli.ballisticspec.core.database.ForeignKeysEnforcingDriverTest'}
        @{Module=':core:database'; Class='com.eli.ballisticspec.core.database.SyntheticSqliteMigrationAndUniquenessTest'}
        @{Module=':core:database'; Class='com.eli.ballisticspec.data.database.TargetDatabaseDriverModeTest'}
        @{Module=':core:database'; Class='com.eli.ballisticspec.data.di.DatabaseBindingsMetroTest'}
        @{Module=':core:network'; Class='com.eli.ballisticspec.core.network.GzipCodecTest'}
        @{Module=':core:network'; Class='com.eli.ballisticspec.core.network.TransportClientTest'}
        @{Module=':core:network'; Class='com.eli.ballisticspec.core.network.WeatherHttpClientMockTest'}
        @{Module=':core:network'; Class='com.eli.ballisticspec.core.network.WeatherHttpClientAndroidErrorTest'}
        @{Module=':core:network'; Class='com.eli.ballisticspec.core.network.CompressedTextEnvelopeTest'}
        @{Module=':core:network'; Class='com.eli.ballisticspec.core.network.CompressedTextEnvelopeJvmParityTest'}
        @{Module=':core:network'; Class='com.eli.ballisticspec.data.weather.OpenMeteoWeatherDataSourceTest'}
        @{Module=':core:network'; Class='com.eli.ballisticspec.data.di.NetworkBindingsMetroTest'}
        @{Module=':core:hardware-ports'; Class='com.eli.ballisticspec.domain.repository.ImageAcquisitionRepositoryTest'}
        @{Module=':core:hardware-ports'; Class='com.eli.ballisticspec.domain.scanner.DocumentScannerContractTest'}
        @{Module=':core:hardware-ports'; Class='com.eli.ballisticspec.domain.repository.ImageFileRepositoryContractTest'}
        @{Module=':core:hardware-ports'; Class='com.eli.ballisticspec.domain.sensor.DeviceSensorRepositoryContractTest'}
        @{Module=':core:domain'; Class='com.eli.ballisticspec.domain.geometry.PerspectiveQuadMathTest'}
        @{Module=':core:domain'; Class='com.eli.ballisticspec.domain.geometry.TargetImageCoordinateMathTest'}
        @{Module=':core:preferences-model'; Class='com.eli.ballisticspec.core.model.UnicodeNfdSearchParityTest'}
    )) {
        $infrastructurePlan = Get-AgentTestPlan $root $suite.Module $suite.Class 'unit'
        Assert-AgentCheck ($infrastructurePlan.Task -eq "$($suite.Module):testAndroidHostTest" -and $infrastructurePlan.Arguments -contains $suite.Class) "Host plan routes $($suite.Class) to its declared module"
    }
    $mappedTestIndex = Get-AgentTestFileIndex $root
    foreach ($suite in @(
        @{Module=':core:model'; Class='com.eli.ballisticspec.core.model.AppLanguageModelTest'}
        @{Module=':core:domain'; Class='com.eli.ballisticspec.domain.util.ImageTransformUtilTest'}
    )) {
        $mappedHostPlan = Get-AgentTestPlan $root $suite.Module $suite.Class 'unit' -TestFileIndex $mappedTestIndex
        Assert-AgentCheck ($mappedHostPlan.Task -eq "$($suite.Module):testAndroidHostTest" -and $mappedHostPlan.Arguments -contains $suite.Class) "Legacy source path routes $($suite.Class) to the Android host"
    }
    foreach ($negative in @(
        @{Module=':core:preferences-model'; Class='com.eli.ballisticspec.core.model.MissingTest'; Kind='unit'}
        @{Module=':core:preferences-model'; Class=$commonTest; Kind='instrumentation'}
        @{Module=':core:preferences-model'; Class='com.elsewhere.AppLanguageContractTest'; Kind='unit'}
    )) {
        $rejected=$false
        try { $null=Get-AgentTestPlan $root $negative.Module $negative.Class $negative.Kind } catch { $rejected=$true }
        Assert-AgentCheck $rejected "Wrong class/package/category rejects before Gradle: $($negative.Class) $($negative.Kind)"
    }
    $junit=Join-Path $harnessRoot 'junit'
    $null=New-Item -ItemType Directory -Path $junit
    $report=Join-Path $junit 'TEST-example.xml'
    $started=[datetime]::UtcNow.AddSeconds(-2)
    $leaf="$commonTest.legacyEnglishReadsAndReencodesCanonicalName"
    $skipXml="<testsuite><testcase classname='$commonTest' name='legacyEnglishReadsAndReencodesCanonicalName'><skipped/></testcase></testsuite>"
    $passXml="<testsuite><testcase classname='$commonTest' name='legacyEnglishReadsAndReencodesCanonicalName'/></testsuite>"
    foreach ($control in @(
        @{Name='stale reports'; Xml=$passXml; Modified=$started.AddSeconds(-2); Expected=$leaf}
        @{Name='all-skipped reports'; Xml=$skipXml; Modified=$started.AddSeconds(1); Expected=$leaf}
        @{Name='missing expected cases'; Xml=$passXml; Modified=$started.AddSeconds(1); Expected="$commonTest.otherCase"}
    )) {
        Write-AgentText $report $control.Xml
        [IO.File]::SetLastWriteTimeUtc($report,$control.Modified)
        $rejected=$false
        try { $null=Get-AgentTestReport $junit $started $hostPlan @($control.Expected) } catch { $rejected=$true }
        Assert-AgentCheck $rejected ("JUnit evidence rejects " + $control.Name)
    }
    $found=Get-AgentTestReport $junit $started $hostPlan @($leaf)
    Assert-AgentCheck ($found.Executed.Count -eq 1 -and $found.Executed[0] -ceq $leaf) 'Fresh matching JUnit leaf is accepted and counted'
    $ciRoot = Join-Path $scratch 'ci-host'
    $ciVerifier = Join-Path $PSScriptRoot 'verify_ci_host_reports.ps1'
    $ciTasks = @(':app:testDebugUnitTest', ':core:example:testAndroidHostTest')
    $ciReports = @()
    foreach ($project in @(
        @{Path='app'; Source='test'; Task='testDebugUnitTest'; Build='plugins { }'},
        @{Path='core/example'; Source='commonTest'; Task='testAndroidHostTest';
            Build='plugins { alias(libs.plugins.kotlin.multiplatform); alias(libs.plugins.android.kotlin.multiplatform.library) }; kotlin { androidLibrary { withHostTest {} } }'}
    )) {
        $directory = Join-Path $ciRoot $project.Path
        $sources = Join-Path $directory "src/$($project.Source)/kotlin"
        $xmlDir = Join-Path $directory "build/test-results/$($project.Task)"
        $null = New-Item -ItemType Directory -Path $sources, $xmlDir
        Write-AgentText (Join-Path $directory 'build.gradle.kts') $project.Build
        Write-AgentText (Join-Path $sources 'ExampleSpec.kt') 'package com.example'
        $xmlFile = Join-Path $xmlDir 'TEST-example.xml'
        Write-AgentText $xmlFile $passXml
        $ciReports += $xmlFile
    }
    Write-AgentText (Join-Path $ciRoot 'settings.gradle.kts') "include(`":app`")`ninclude(`":core:example`")"
    $ciStarted = [datetime]::UtcNow.AddSeconds(-2)
    $explicit = @(& $ciVerifier -Root $ciRoot -Tasks $ciTasks -StartedUtc $ciStarted)
    $discovered = @(& $ciVerifier -Root $ciRoot -Discover -StartedUtc $ciStarted)
    Assert-AgentCheck ($explicit.Count -eq 2 -and ($explicit -join '|') -ceq ($discovered -join '|')) 'CI verifies every explicitly selected or discovered host task'
    foreach ($control in @(
        @{Name='missing'; Xml=$null; Modified=$null},
        @{Name='stale'; Xml=$passXml; Modified=$ciStarted.AddSeconds(-1)},
        @{Name='all-skipped'; Xml=$skipXml; Modified=$ciStarted.AddSeconds(1)}
    )) {
        if ($null -eq $control.Xml) {
            Remove-Item -LiteralPath $ciReports[1]
        } else {
            Write-AgentText $ciReports[1] $control.Xml
            [IO.File]::SetLastWriteTimeUtc($ciReports[1], $control.Modified)
        }
        $rejected = $false
        try { $null = & $ciVerifier -Root $ciRoot -Tasks $ciTasks -StartedUtc $ciStarted } catch { $rejected = $true }
        Assert-AgentCheck $rejected "Passing reports from another CI task cannot hide $($control.Name) evidence"
    }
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
    Invoke-WithScrubbedGitEnv -Action {
        $prevEa = $ErrorActionPreference
        $repo=Join-Path $scratch 'repo'; $null=New-Item -ItemType Directory -Path $repo
        try {
            $ErrorActionPreference = 'Continue'
            & $gitExe -C $repo init -q 2>$null
            if ($LASTEXITCODE -ne 0) { throw 'Fixture git init failed' }
        } finally { $ErrorActionPreference = $prevEa }
        $null=& (Join-Path $PSScriptRoot 'setup_hooks.ps1') -Root $repo 6>$null
        Assert-AgentCheck ($LASTEXITCODE -eq 0 -and (Test-Path (Join-Path $repo '.git/hooks/pre-commit')) -and (Test-Path (Join-Path $repo '.git/hooks/pre-push'))) 'Both pre-commit and pre-push hooks install in normal repo'
        $null=& (Join-Path $PSScriptRoot 'setup_hooks.ps1') -Root $repo 6>$null
        Assert-AgentCheck ($LASTEXITCODE -eq 0) 'Hook installation is idempotent'

        $custom=Join-Path $repo 'custom-hooks'; $null=New-Item -ItemType Directory -Path $custom
        try { $ErrorActionPreference = 'Continue'; & $gitExe -C $repo config core.hooksPath custom-hooks 2>$null } finally { $ErrorActionPreference = $prevEa }
        $null=& (Join-Path $PSScriptRoot 'setup_hooks.ps1') -Root $repo 6>$null
        $hook=Join-Path $custom 'pre-commit'
        $ppHook=Join-Path $custom 'pre-push'
        Assert-AgentCheck ($LASTEXITCODE -eq 0 -and (Test-Path $hook) -and (Test-Path $ppHook)) 'Hooks honor configured path'

        # Verify legacy v2 pre-commit + stock Git LFS v3.7.1 pre-push upgrade cleanly
        Write-AgentText $hook ("#!/bin/sh`n# BallisticSpec documentation gate v2`nif command -v pwsh >/dev/null 2>&1; then`n    exec pwsh -NoProfile -File ./scripts/agent/verify_docs.ps1`nelif command -v powershell.exe >/dev/null 2>&1; then`n    exec powershell.exe -NoProfile -ExecutionPolicy Bypass -File ./scripts/agent/verify_docs.ps1`nelse`n    echo `"PowerShell is required for the documentation hook.`" >&2`n    exit 1`nfi`n")
        Write-AgentText $ppHook ("#!/bin/sh`ncommand -v git-lfs >/dev/null 2>&1 || { printf >&2 `"\n%s\n\n`" `"msg`"; exit 2; }`ngit lfs pre-push `"`$@`"`n")
        $null=& (Join-Path $PSScriptRoot 'setup_hooks.ps1') -Root $repo 6>$null
        Assert-AgentCheck ($LASTEXITCODE -eq 0 -and (Read-AgentText $hook).Contains('verify_local.ps1') -and (Read-AgentText $ppHook).Contains('verify_local.ps1')) 'Legacy pre-commit and stock Git LFS pre-push upgrade cleanly'

        # Atomic preservation: custom pre-commit prevents overwriting pre-push too
        Write-AgentText $hook 'existing-user-hook'
        Write-AgentText $ppHook ("#!/bin/sh`ngit lfs pre-push `"`$@`"`n")
        $null=& (Join-Path $PSScriptRoot 'setup_hooks.ps1') -Root $repo 6>$null
        Assert-AgentCheck ($LASTEXITCODE -ne 0 -and (Read-AgentText $hook) -ceq 'existing-user-hook' -and (Read-AgentText $ppHook).Contains('git lfs pre-push')) 'User hook is never overwritten and partial upgrades are atomic'

        $gitfile=Join-Path $scratch 'gitfile'; $null=New-Item -ItemType Directory -Path $gitfile
        Write-AgentText (Join-Path $gitfile '.git') ('gitdir: '+(Join-Path $repo '.git').Replace('\','/')+"`n")
        try { $ErrorActionPreference = 'Continue'; & $gitExe -C $repo config --unset core.hooksPath 2>$null } finally { $ErrorActionPreference = $prevEa }
        $null=& (Join-Path $PSScriptRoot 'setup_hooks.ps1') -Root $gitfile 6>$null
        Assert-AgentCheck ($LASTEXITCODE -eq 0) 'Git-file checkout resolves existing common hook'
        if ($env:OS -ne 'Windows_NT') {
            & test -x (Join-Path $repo '.git/hooks/pre-commit')
            Assert-AgentCheck ($LASTEXITCODE -eq 0) 'Unix pre-commit hook is executable'
            & test -x (Join-Path $repo '.git/hooks/pre-push')
            Assert-AgentCheck ($LASTEXITCODE -eq 0) 'Unix pre-push hook is executable'
        }

        # Smoke test pre-push shell logic if POSIX sh is available
        $shCmd = Get-Command sh -ErrorAction SilentlyContinue
        if (-not $shCmd -and $env:OS -eq 'Windows_NT' -and (Test-Path 'C:/Program Files/Git/bin/sh.exe')) {
            $shCmd = Get-Item 'C:/Program Files/Git/bin/sh.exe'
        }
        if ($shCmd) {
            $ppBare = Join-Path $scratch 'pp-bare.git'
            $ppRepo = Join-Path $scratch 'pp-smoke'
            $null = New-Item -ItemType Directory -Path (Join-Path $ppRepo 'scripts/agent') -Force
            Write-AgentText (Join-Path $ppRepo 'scripts/agent/verify_docs.ps1') "exit 0`n"
            Write-AgentText (Join-Path $ppRepo 'scripts/agent/verify_local.ps1') "Set-Content -LiteralPath (Join-Path `$PSScriptRoot '../../vl-args.txt') -Value (`$args -join ' '); exit 0`n"
            try {
                $ErrorActionPreference = 'Continue'
                & $gitExe init --bare -q $ppBare 2>$null
                & $gitExe -C $ppRepo init -q 2>$null
                & $gitExe -C $ppRepo config user.email test@example.invalid 2>$null
                & $gitExe -C $ppRepo config user.name Test 2>$null
                & $gitExe -C $ppRepo remote add origin $ppBare 2>$null
                & $gitExe -C $ppRepo add scripts/agent/verify_docs.ps1 scripts/agent/verify_local.ps1 2>$null
                & $gitExe -C $ppRepo commit -q -m init 2>$null
                $headSha = (& $gitExe -C $ppRepo rev-parse HEAD 2>$null | Out-String).Trim()
            } finally { $ErrorActionPreference = $prevEa }
            $null = & (Join-Path $PSScriptRoot 'setup_hooks.ps1') -Root $ppRepo 6>$null
            $ppScript = Join-Path $ppRepo '.git/hooks/pre-push'
            $shExe = if ($shCmd.Source) { $shCmd.Source } else { $shCmd.FullName }
            $prevTerm = [System.Environment]::GetEnvironmentVariable('GIT_TERMINAL_PROMPT', 'Process')
            $prevGcm = [System.Environment]::GetEnvironmentVariable('GCM_INTERACTIVE', 'Process')
            $vlArgsFile = Join-Path $ppRepo 'vl-args.txt'
            Push-Location $ppRepo
            try {
                [System.Environment]::SetEnvironmentVariable('GIT_TERMINAL_PROMPT', '0', 'Process')
                [System.Environment]::SetEnvironmentVariable('GCM_INTERACTIVE', 'never', 'Process')
                $ErrorActionPreference = 'Continue'
                $z40 = '0000000000000000000000000000000000000000'

                "refs/heads/master $headSha refs/heads/master $z40" | & $shExe $ppScript origin $ppBare 2>$null
                Assert-AgentCheck ($LASTEXITCODE -ne 0) 'pre-push shell hook blocks direct push to master'

                Remove-Item -LiteralPath $vlArgsFile -ErrorAction SilentlyContinue
                "refs/tags/v1.0 $headSha refs/tags/v1.0 $z40" | & $shExe $ppScript origin $ppBare 2>$null
                Assert-AgentCheck ($LASTEXITCODE -eq 0 -and -not (Test-Path $vlArgsFile)) 'pre-push shell hook skips verify_local cleanly on pure tag push'

                Remove-Item -LiteralPath $vlArgsFile -ErrorAction SilentlyContinue
                "(delete) $z40 refs/heads/feat/old $headSha" | & $shExe $ppScript origin $ppBare 2>$null
                Assert-AgentCheck ($LASTEXITCODE -eq 0 -and -not (Test-Path $vlArgsFile)) 'pre-push shell hook skips verify_local on branch delete'

                "refs/heads/feat/x 1111111111111111111111111111111111111111 refs/heads/feat/x $z40" | & $shExe $ppScript origin $ppBare 2>$null
                Assert-AgentCheck ($LASTEXITCODE -ne 0) 'pre-push shell hook rejects pushing non-HEAD commit'

                Remove-Item -LiteralPath $vlArgsFile -ErrorAction SilentlyContinue
                "refs/heads/wip/x $headSha refs/heads/wip/x $z40" | & $shExe $ppScript origin $ppBare 2>$null
                $wipArgs = if (Test-Path $vlArgsFile) { (Read-AgentText $vlArgsFile).Trim() } else { '' }
                Assert-AgentCheck ($LASTEXITCODE -eq 0 -and $wipArgs.Contains('-SkipChangeSelection') -and $wipArgs.Contains('-RemoteName origin')) 'pre-push shell hook passes -SkipChangeSelection on wip/* branch'

                Remove-Item -LiteralPath $vlArgsFile -ErrorAction SilentlyContinue
                "refs/heads/feat/x $headSha refs/heads/feat/x $z40" | & $shExe $ppScript origin $ppBare 2>$null
                $featArgs = if (Test-Path $vlArgsFile) { (Read-AgentText $vlArgsFile).Trim() } else { '' }
                Assert-AgentCheck ($LASTEXITCODE -eq 0 -and -not $featArgs.Contains('-SkipChangeSelection') -and $featArgs.Contains('-RemoteName origin')) 'pre-push shell hook runs full prepush on normal feature branch'
            } finally {
                [System.Environment]::SetEnvironmentVariable('GIT_TERMINAL_PROMPT', $prevTerm, 'Process')
                [System.Environment]::SetEnvironmentVariable('GCM_INTERACTIVE', $prevGcm, 'Process')
                $ErrorActionPreference = $prevEa
                Pop-Location
            }
        }

        # Hermetic verify_local.ps1 -Plan routing tests in isolated scratch repo
        $vlRepo = Join-Path $scratch 'vl-plan'
        $null = New-Item -ItemType Directory -Path (Join-Path $vlRepo 'scripts/agent'), (Join-Path $vlRepo 'docs'), (Join-Path $vlRepo 'gradle/wrapper'), (Join-Path $vlRepo 'feature/sniper/impl/src/main/java'), (Join-Path $vlRepo 'feature/sniper/impl/src/test/java'), (Join-Path $vlRepo 'core/model/src/commonMain/kotlin'), (Join-Path $vlRepo 'app/androidApp/src/main/java'), (Join-Path $vlRepo 'app/androidApp/src/androidTest/java'), (Join-Path $vlRepo 'app/iosApp') -Force
        Write-AgentText (Join-Path $vlRepo 'settings.gradle.kts') "include(`":app:androidApp`", `":feature:sniper:impl`", `":core:model`")`n"
        Write-AgentText (Join-Path $vlRepo 'feature/sniper/impl/build.gradle.kts') "plugins { id(`"bspec.android.library`") }`n"
        Write-AgentText (Join-Path $vlRepo 'core/model/build.gradle.kts') "plugins { id(`"bspec.kmp.library`") }`n"
        Write-AgentText (Join-Path $vlRepo 'app/androidApp/build.gradle.kts') "plugins { id(`"bspec.android.application`") }`n"
        Write-AgentText (Join-Path $vlRepo 'README.md') "base`n"
        try {
            $ErrorActionPreference = 'Continue'
            & $gitExe -C $vlRepo init -q 2>$null
            & $gitExe -C $vlRepo config user.email test@example.invalid 2>$null
            & $gitExe -C $vlRepo config user.name Test 2>$null
            & $gitExe -C $vlRepo add -A 2>$null
            & $gitExe -C $vlRepo commit -q -m base 2>$null
            & $gitExe -C $vlRepo branch -f origin-base HEAD 2>$null
            # 1) Fast mode docs + html + strings
            Write-AgentText (Join-Path $vlRepo 'docs/a.md') "doc`n"
            Write-AgentText (Join-Path $vlRepo 'app/iosApp/Foo.swift') "struct Foo {}`n"
            & $gitExe -C $vlRepo add docs/a.md app/iosApp/Foo.swift 2>$null
            $fastJson = (& (Join-Path $PSScriptRoot 'verify_local.ps1') -Mode fast -Root $vlRepo -Plan | Out-String) | ConvertFrom-Json
            Assert-AgentCheck ($fastJson.Checks.VerifyDocs -and $fastJson.Checks.VerifyIosStatic -and -not $fastJson.Checks.VerifyStrings) 'verify_local -Mode fast routes docs and swift without false string runs'
            # 2) Prepush Gradle wrapper escalation & --tests adjacency
            Write-AgentText (Join-Path $vlRepo 'gradle/wrapper/gradle-wrapper.properties') "distributionUrl=x`n"
            & $gitExe -C $vlRepo reset -q 2>$null
            & $gitExe -C $vlRepo add gradle/wrapper/gradle-wrapper.properties 2>$null
            & $gitExe -C $vlRepo commit -q -m gradle 2>$null
            $escJson = (& (Join-Path $PSScriptRoot 'verify_local.ps1') -Mode prepush -BaseRef origin-base -Root $vlRepo -Plan | Out-String) | ConvertFrom-Json
            $gArgs = @($escJson.GradleArgs)
            $dataIdx = [array]::IndexOf($gArgs, ':core:data:testDebugUnitTest')
            $appIdx = [array]::IndexOf($gArgs, ':app:androidApp:testDebugUnitTest')
            Assert-AgentCheck ($dataIdx -ge 0 -and $gArgs[$dataIdx + 1] -eq '--tests' -and $appIdx -ge 0 -and $gArgs[$appIdx + 1] -eq '--tests') 'Escalated prepush keeps --tests contiguous right after test tasks'
            # 3) HTML docs trigger test_agent_tools
            Write-AgentText (Join-Path $vlRepo 'docs/interactive-guide.html') "<html></html>`n"
            & $gitExe -C $vlRepo add docs/interactive-guide.html 2>$null
            $htmlJson = (& (Join-Path $PSScriptRoot 'verify_local.ps1') -Mode prepush -BaseRef origin-base -Root $vlRepo -Plan | Out-String) | ConvertFrom-Json
            Assert-AgentCheck ($htmlJson.Checks.HelperTests -eq $true) 'Prepush routes docs/*.html to test_agent_tools.ps1'
        } finally { $ErrorActionPreference = $prevEa }
    }
    $dossier=Join-Path $scratch 'dossier.md'
    $null=& (Join-Path $PSScriptRoot 'generate_audit_dossier.ps1') -Output $dossier 6>$null
    $dossierBody=Read-AgentText $dossier
    Assert-AgentCheck ($LASTEXITCODE -eq 0 -and $dossierBody.Contains('## .agents/subagents/doc-maintainer.md') -and $dossierBody.Contains('## docs/architecture/unit-system.md')) 'Dossier includes roles and curated unit contract'
    Assert-AgentCheck (@(Get-MarkdownTargets $dossierBody).Count -eq 0 -and @(Test-TextHygiene $dossier).Count -eq 0) 'Dossier has balanced literal sections and no broken copied links'
    Assert-AgentCheck ($dossierBody -match '(?m)^Generated: .*; target SDK: \d+;') 'Dossier reports the effective Android target SDK'
    $dossierFixture=Join-Path $scratch 'dossier-settings'
    $null=New-Item -ItemType Directory -Path (Join-Path $dossierFixture 'app'), (Join-Path $dossierFixture 'gradle')
    Write-AgentText (Join-Path $dossierFixture 'gradle/libs.versions.toml') ('[versions]' + [Environment]::NewLine + 'androidTargetSdk = "38"')
    foreach ($config in @(
        @{Sdk=38; Build="plugins {`n    id(`"bspec.android.application`")`n}"},
        @{Sdk=36; Build='android { defaultConfig { targetSdk = 36 } }'}
    )) {
        Write-AgentText (Join-Path $dossierFixture 'app/build.gradle.kts') $config.Build
        $fixtureOutput=Join-Path $scratch ("dossier-sdk-$($config.Sdk).md")
        $null=& (Join-Path $PSScriptRoot 'generate_audit_dossier.ps1') -Root $dossierFixture -Output $fixtureOutput 6>$null
        Assert-AgentCheck ($LASTEXITCODE -eq 0 -and (Read-AgentText $fixtureOutput).Contains("; target SDK: $($config.Sdk);")) "Dossier preserves target SDK $($config.Sdk) for the selected application build"
    }
    Push-Location $scratch
    try {
        $null=& (Join-Path $PSScriptRoot 'generate_audit_dossier.ps1') -Output 'relative-dossier.md' 6>$null
        Assert-AgentCheck ($LASTEXITCODE -eq 0 -and (Test-Path -LiteralPath (Join-Path $scratch 'relative-dossier.md'))) 'Dossier relative output follows PowerShell location'
    } finally { Pop-Location }
    Assert-AgentCheck (@(Test-AgentSkillRouterBudget 'sniper-mode' "---`nname: sniper-mode`ndescription: Router skill.`n---`nShort body.`n").Count -eq 0) 'Compact SKILL.md passes router budget check'
    $overLines = (@(1..501 | ForEach-Object { "line $_" }) -join "`n")
    Assert-AgentCheck (((@(Test-AgentSkillRouterBudget 'bloated-lines' $overLines) -join ' ') -match 'exceeds router line budget')) 'SKILL.md over 500 lines fails router line budget check'
    $overTokens = ('x' * 20004)
    Assert-AgentCheck (((@(Test-AgentSkillRouterBudget 'bloated-tokens' $overTokens) -join ' ') -match 'exceeds router token budget')) 'SKILL.md over 5,000 estimated tokens fails router token budget check'
    Assert-AgentCheck (@(Test-AgentsMdByteBudget ('a' * 22000) 22000).Count -eq 0) 'AGENTS.md at 22000 UTF-8 bytes passes byte budget'
    # 11001 UTF-16 code units of U+00E9 encode as 22002 UTF-8 bytes (> 22000 limit)
    $multibyteOver = ([string][char]0x00E9) * 11001
    Assert-AgentCheck ($multibyteOver.Length -eq 11001 -and ((@(Test-AgentsMdByteBudget $multibyteOver 22000) -join ' ') -match 'exceeds UTF-8 byte ceiling')) 'Multibyte UTF-8 AGENTS.md checks raw byte count rather than UTF-16 length'
    $validNative = "---`nname: doc-drift-auditor`ndescription: Read-only auditor.`nmodel: inherit`nmainAgent: true`nsubagent: true`ninheritMcp: false`ninheritScopes: none`ncommandExecutionPolicy: off`nexcludeDefaultComponents: true`ntools:`n  - read_file`n  - send_message`n---`n# Auditor`n"
    Assert-AgentCheck (@(Test-AgentNativeDefinition 'doc-drift-auditor' $validNative).Count -eq 0) 'Valid read-only native agent definition passes allowlist check'
    Assert-AgentCheck (((@(Test-AgentNativeDefinition 'doc-drift-auditor' ($validNative -replace 'inheritScopes: none', 'typoInheritScope: none')) -join ' ') -match 'unsupported frontmatter key')) 'Unknown native agent frontmatter key is rejected'
    $dupNative = ($validNative -replace 'mainAgent: true', "mainAgent: true`nmodel: pro")
    Assert-AgentCheck (((@(Test-AgentNativeDefinition 'doc-drift-auditor' $dupNative) -join ' ') -match 'duplicate frontmatter key')) 'Duplicate native agent frontmatter key is rejected'
    Assert-AgentCheck (((@(Test-AgentNativeDefinition 'doc-drift-auditor' ($validNative -replace 'inheritScopes: none', "inheritScopes: none`ninheritCustomizations: true")) -join ' ') -match 'inheritCustomizations')) 'inheritCustomizations conflict is rejected'
    Assert-AgentCheck (((@(Test-AgentNativeDefinition 'doc-drift-auditor' ($validNative -replace 'inheritMcp: false', 'inheritMcp: true')) -join ' ') -match 'inheritMcp must be false')) 'inheritMcp: true is rejected'
    Assert-AgentCheck (((@(Test-AgentNativeDefinition 'doc-drift-auditor' ($validNative -replace 'inheritScopes: none', 'inheritScopes: all')) -join ' ') -match 'inheritScopes must be none')) 'inheritScopes: all is rejected'
    Assert-AgentCheck (((@(Test-AgentNativeDefinition 'doc-drift-auditor' ($validNative -replace 'commandExecutionPolicy: off', 'commandExecutionPolicy: auto')) -join ' ') -match 'commandExecutionPolicy must be off')) 'commandExecutionPolicy: auto is rejected'
    Assert-AgentCheck (((@(Test-AgentNativeDefinition 'doc-drift-auditor' ($validNative -replace 'model: inherit', 'model: gemini-4-hydrogen-high')) -join ' ') -match 'invalid model')) 'Unsupported raw model id is rejected'
    Assert-AgentCheck (((@(Test-AgentNativeDefinition 'doc-drift-auditor' ($validNative -replace "tools:\n  - read_file\n  - send_message", 'tools: read_file')) -join ' ') -match 'YAML list')) 'Scalar tools syntax is rejected'
    Assert-AgentCheck (((@(Test-AgentNativeDefinition 'doc-drift-auditor' ($validNative -replace '  - send_message', '  - edit_file')) -join ' ') -match 'disallowed tool')) 'Write tool in native agent tools list is rejected'
    # verify_strings.ps1 BOM, Vietnamese -cmatch non-FP, and deleted-placeholder checks
    $strRoot = Join-Path $scratch 'res-checks'
    $null = New-Item -ItemType Directory -Path (Join-Path $strRoot 'values'), (Join-Path $strRoot 'values-vi'), (Join-Path $strRoot 'values-he'), (Join-Path $strRoot 'values-iw'), (Join-Path $strRoot 'values-id'), (Join-Path $strRoot 'values-in'), (Join-Path $strRoot 'values-no'), (Join-Path $strRoot 'values-nb'), (Join-Path $strRoot 'values-fil'), (Join-Path $strRoot 'values-tl') -Force
    Write-AgentText (Join-Path $strRoot 'values/strings.xml') "<resources><string name=`"greet`">Hello %1`$s</string></resources>`n"
    foreach ($d in @('values-he','values-iw','values-id','values-in','values-no','values-nb','values-fil','values-tl')) {
        Write-AgentText (Join-Path $strRoot "$d/strings.xml") "<resources><string name=`"greet`">Hi %1`$s</string></resources>`n"
    }
    Write-AgentText (Join-Path $strRoot 'values-vi/strings.xml') "<resources><string name=`"greet`">M\u00E3\u2026 %1`$s</string></resources>`n".Replace('\u00E3', [string][char]0x00E3).Replace('\u2026', [string][char]0x2026)
    $null = & (Join-Path $PSScriptRoot 'verify_strings.ps1') -ResourceRoot $strRoot 6>$null
    Assert-AgentCheck ($LASTEXITCODE -eq 0) 'verify_strings accepts valid Vietnamese accented words without mojibake false positive'
    Write-AgentText (Join-Path $strRoot 'values-vi/strings.xml') "<resources><string name=`"greet`">Dropped placeholder</string></resources>`n"
    $null = & (Join-Path $PSScriptRoot 'verify_strings.ps1') -ResourceRoot $strRoot 6>$null
    Assert-AgentCheck ($LASTEXITCODE -ne 0) 'verify_strings catches translation that drops required placeholder'
    $bomBytes = [byte[]]@(239, 187, 191) + [System.Text.UTF8Encoding]::new($false).GetBytes("<resources><string name=`"greet`">Hi %1`$s</string></resources>`n")
    [System.IO.File]::WriteAllBytes((Join-Path $strRoot 'values-vi/strings.xml'), $bomBytes)
    $null = & (Join-Path $PSScriptRoot 'verify_strings.ps1') -ResourceRoot $strRoot 6>$null
    Assert-AgentCheck ($LASTEXITCODE -ne 0) 'verify_strings catches UTF-8 BOM in strings.xml'

    $pyExe = Resolve-AgentPython -Root $root -MinVersion ([version]'3.10')
    if (-not $pyExe -or -not (Test-Path -LiteralPath $pyExe -PathType Leaf)) { throw 'Python required for sync_ios_strings and verify_ios_static hermetic unit tests' }
    $ErrorActionPreference = 'Continue'
    & $pyExe -B (Join-Path $PSScriptRoot 'test_sync_ios_strings.py') *> $null
    $pyCode = $LASTEXITCODE
    & $pyExe -B -m unittest (Join-Path $PSScriptRoot 'test_verify_ios_static.py') *> $null
    $visPyCode = $LASTEXITCODE
    $ErrorActionPreference = 'Stop'
    Assert-AgentCheck ($pyCode -eq 0) 'Android-to-iOS String Catalog generator unit suite passes'
    Assert-AgentCheck ($visPyCode -eq 0) 'Windows iOS static verifier unit suite passes'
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
