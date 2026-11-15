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
    try { & $node.Source (Join-Path $PSScriptRoot 'test_html_exercise.cjs') } finally { Pop-Location }
    Assert-AgentCheck ($LASTEXITCODE -eq 0) 'Actual illustrative HTML exercise regressions pass'
    & (Join-Path $PSScriptRoot 'test_document_targets.ps1')
    Assert-AgentCheck ($LASTEXITCODE -eq 0) 'Independent local-link resolver regressions pass'
    & (Join-Path $PSScriptRoot 'test_document_source_contexts.ps1')
    Assert-AgentCheck ($LASTEXITCODE -eq 0) 'Separate source-context registration and link regressions pass'
    & (Join-Path $PSScriptRoot 'test_wind_raw_diff_archival.ps1')
    Assert-AgentCheck ($LASTEXITCODE -eq 0) 'Separate raw-diff archival regressions pass'
    & (Join-Path $PSScriptRoot 'test_gaussian_metadata.ps1')
    Assert-AgentCheck ($LASTEXITCODE -eq 0) 'Separate Gaussian metadata regressions pass'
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

    # Extension oracle was frozen before either new validator; availability is a real RED assertion.
    Assert-AgentCheck ([bool](Get-Command Test-FrozenDiscoveryIndexRegistrations -ErrorAction SilentlyContinue)) 'Four-registration collection validator is implemented'
    Assert-AgentCheck ([bool](Get-Command Test-H04MetadataRegistrations -ErrorAction SilentlyContinue)) 'Separate H04 metadata validator is implemented'
    function ConvertTo-ExtensionTable($Value) {
        if ($Value -is [array]) { return ,@($Value | ForEach-Object {ConvertTo-ExtensionTable $_}) }
        if ($Value -is [pscustomobject]) { $o=@{};foreach($p in $Value.PSObject.Properties){$o[$p.Name]=ConvertTo-ExtensionTable $p.Value};return $o }
        $Value
    }
    function New-ExtensionFixture {
        $oracle=ConvertTo-ExtensionTable (Read-AgentText (Join-Path $root 'docs/audits/math/reference/timer-wait-aware-index-resolution-v1/independent-fixture-oracle-v3.json') | ConvertFrom-Json)
        $fr=Join-Path $scratch ('e'+[guid]::NewGuid().ToString('N').Substring(0,6))
        foreach($path in $oracle.files.Keys){$full=Join-Path $fr $path;$null=[IO.Directory]::CreateDirectory([IO.Path]::GetDirectoryName($full));[IO.File]::WriteAllBytes($full,[Convert]::FromBase64String($oracle.files[$path]))}
        @{Root=$fr;Index=$oracle.indexRegistrations;H04=$oracle.h04Registrations;Timer=(ConvertTo-ExtensionTable (Read-AgentText (Join-Path $fr $oracle.indexRegistrations[1].Manifest) | ConvertFrom-Json));Metadata=(ConvertTo-ExtensionTable (Read-AgentText (Join-Path $fr $oracle.h04Registrations[0].Manifest) | ConvertFrom-Json))}
    }
    function Save-ExtensionManifest($f,[string]$Kind) {
        $registrations=@()
        if($Kind -eq 'timer'){$registrations=@($f.Index | Select-Object -Skip 1)}else{$registrations=@($f.H04)}
        $m=if($Kind -eq 'timer'){$f.Timer}else{$f.Metadata}
        $path=Join-Path $f.Root $registrations[0].Manifest
        Write-AgentText $path ($m | ConvertTo-Json -Depth 30)
        $pin=Get-NativeResolutionSha ([IO.File]::ReadAllBytes($path));foreach($r in $registrations){$r.Sha256=$pin}
    }
    if ((Get-Command Test-FrozenDiscoveryIndexRegistrations -ErrorAction SilentlyContinue) -and (Get-Command Test-H04MetadataRegistrations -ErrorAction SilentlyContinue)) {
        $f=New-ExtensionFixture
        $result=Test-FrozenDiscoveryIndexRegistrations $f.Root $f.Index
        Assert-AgentCheck ($result.Problems.Count -eq 0 -and $result.Qualification.Count -eq 4) 'Collection accepts exact Target plus three Timer aliases with literal 123/126 arrays'
        $result=Test-H04MetadataRegistrations $f.Root $f.H04
        Assert-AgentCheck ($result.Problems.Count -eq 0 -and $result.Qualification.Count -gt 0) 'H04 reconstructs all 22 records while current tests differ'
        foreach($which in 0..3){$f=New-ExtensionFixture;$regs=@();for($i=0;$i -lt 4;$i++){if($i -ne $which){$regs+=,$f.Index[$i]}};$result=Test-FrozenDiscoveryIndexRegistrations $f.Root $regs;Assert-AgentCheck ($result.Problems.Count -gt 0 -and $result.Qualification.Count -eq 0) "Collection requires registration $which"}
        foreach($case in @('duplicate-registration','case-registration','unknown-registration','wrong-manifest-pin','source-count','source-fields','source-type','view-count','view-duplicate','view-crosspacket','view-raw-path','view-current-path','unsupported-transform','blank-provenance','binding-missing','binding-duplicate','binding-section','binding-container','binding-path','binding-hash','binding-view','review-protocol-confusion','container-pin','container-bytes','retained-container','snapshot-pin','current-pin','source-record-fields','source-record-duplicate','source-record-case','source-not-array','source-json-duplicate','source-invalid-utf8','source-bom','manifest-json-duplicate','manifest-invalid-utf8','manifest-bom','path-traversal','path-absolute','path-provider','path-case')) {
            $f=New-ExtensionFixture;$m=$f.Timer;$regs=$f.Index;$save=$true
            switch($case){
                'duplicate-registration' {$regs[3]=$regs[1]}
                'case-registration' {$regs[1].LivePath=$regs[1].LivePath.ToUpperInvariant()}
                'unknown-registration' {$regs[1].ViewID='unknown'}
                'wrong-manifest-pin' {$regs[1].Sha256=('0'*64);$save=$false}
                'source-count' {$m.sources[0].count=122}
                'source-fields' {$m.sources[0].unexpected=1}
                'source-type' {$m.sources[0].count='123'}
                'view-count' {$m.views=@($m.views[0],$m.views[2])}
                'view-duplicate' {$m.views[1]=$m.views[0]}
                'view-crosspacket' {$m.views[0].sourceManifest=$m.sources[1].path}
                'view-raw-path' {$m.views[0].rawSnapshot.path=$m.views[1].rawSnapshot.path}
                'view-current-path' {$m.views[0].current.path=$m.views[1].current.path}
                'unsupported-transform' {$m.transform='other'}
                'blank-provenance' {$m.provenance=' '}
                'binding-missing' {$m.historicalBindings=@($m.historicalBindings | Select-Object -Skip 1)}
                'binding-duplicate' {$m.historicalBindings[8]=$m.historicalBindings[7]}
                'binding-section' {$m.historicalBindings[3].section='sources'}
                'binding-container' {$m.historicalBindings[3].container=$m.historicalBindings[4].container}
                'binding-path' {$m.historicalBindings[3].record.path=$m.views[1].current.path}
                'binding-hash' {$m.historicalBindings[3].record.sha256=('0'*64)}
                'binding-view' {$m.historicalBindings[3].viewID='v1-root'}
                'review-protocol-confusion' {$m.historicalBindings[3].record.sha256=$m.views[0].rawSnapshot.sha256.ToLowerInvariant()}
                'container-pin' {$m.historicalBindings[3].container.sha256=('0'*64)}
                'container-bytes' {$m.historicalBindings[3].container.bytes++}
                'retained-container' {$m.retainedContainers[0].sha256=('0'*64)}
                'snapshot-pin' {$m.views[0].rawSnapshot.sha256=('0'*64)}
                'current-pin' {$m.views[0].current.sha256=('0'*64)}
                'path-traversal' {$m.views[0].rawSnapshot.path='../outside'}
                'path-absolute' {$m.views[0].rawSnapshot.path='C:/outside'}
                'path-provider' {$m.views[0].rawSnapshot.path='Env:PATH'}
                'path-case' {$m.views[0].rawSnapshot.path=$m.views[0].rawSnapshot.path.ToUpperInvariant()}
                default {
                    $manifestCase=$case.StartsWith('manifest-');$p=if($manifestCase){$regs[1].Manifest}else{$m.sources[0].path};$full=Join-Path $f.Root $p
                    if($case -in @('source-record-fields','source-record-duplicate','source-record-case')){$a=ConvertTo-ExtensionTable (Read-AgentText $full | ConvertFrom-Json);if($case -eq 'source-record-fields'){$a[0].size=1};if($case -eq 'source-record-duplicate'){$a[1]=$a[0]};if($case -eq 'source-record-case'){$a[1].path=$a[0].path.ToUpperInvariant()};Write-AgentText $full ($a|ConvertTo-Json -Depth 20)}
                    elseif($case -eq 'source-not-array'){Write-AgentText $full '{"path":"fake","sha256":"fake"}'}
                    elseif($case.EndsWith('json-duplicate')){Write-AgentText $full '{"key":1,"key":2}'}
                    elseif($case.EndsWith('invalid-utf8')){[IO.File]::WriteAllBytes($full,[byte[]](255,255))}
                    elseif($case.EndsWith('bom')){[IO.File]::WriteAllBytes($full,([byte[]](239,187,191)+[IO.File]::ReadAllBytes($full)))}
                    $bytes=[IO.File]::ReadAllBytes($full);if($manifestCase){foreach($r in @($regs|Select-Object -Skip 1)){$r.Sha256=Get-NativeResolutionSha $bytes};$save=$false}else{$m.sources[0].bytes=$bytes.Length;$m.sources[0].sha256=Get-NativeResolutionSha $bytes}
                }
            }
            if($save){Save-ExtensionManifest $f 'timer'}
            $result=Test-FrozenDiscoveryIndexRegistrations $f.Root $regs
            Assert-AgentCheck ($result.Problems.Count -gt 0 -and $result.Qualification.Count -eq 0) "Collection rejects $case without partial qualification"
        }
        # Every snapshot/current index, source container and the retained V2 snapshot is independently changed.
        $f=New-ExtensionFixture;$paths=@($f.Timer.views | ForEach-Object {$_.rawSnapshot.path;$_.current.path})+@($f.Timer.sources|ForEach-Object {$_.path})+@($f.Timer.historicalBindings|ForEach-Object {$_.container.path})+@($f.Timer.retainedContainers|ForEach-Object {$_.path})+@('docs/audits/math/reference/timer-draft-wait-aware-reg-v2/frozen-protocol/index.md.snapshot')
        foreach($p in @($paths|Sort-Object -Unique)){$f=New-ExtensionFixture;Write-AgentText (Join-Path $f.Root $p) 'changed';$result=Test-FrozenDiscoveryIndexRegistrations $f.Root $f.Index;Assert-AgentCheck ($result.Problems.Count -gt 0 -and $result.Qualification.Count -eq 0) "Collection rejects changed $p"}
        foreach($case in @('missing-registration','duplicate-registration','manifest-pin','count','source-pin','source-size','raw-pin','raw-size','prefix-pin','current-pin','current-size','report-record','missing-alias','duplicate-alias','third-alias','swapped-frozen','original-path','external-path','source-container','fields','type','transform','provenance','traversal','absolute','provider','case','duplicate-json','invalid-utf8','bom','body','line-endings','trailing','unicode','final-blanks','frozen-repin','original-record-missing','frozen-record-missing','source-record-duplicate','source-record-fields')) {
            $f=New-ExtensionFixture;$m=$f.Metadata;$regs=$f.H04;$save=$true
            switch($case){
                'missing-registration' {$regs=@()}
                'duplicate-registration' {$regs=@($regs[0],$regs[0])}
                'manifest-pin' {$regs[0].Sha256=('0'*64);$save=$false}
                'count' {$m.sourceArtifactCount=21}
                'source-pin' {$m.sourceContainer.sha256=('0'*64)}
                'source-size' {$m.sourceContainer.bytes++}
                'raw-pin' {$m.rawSnapshot.sha256=('0'*64)}
                'raw-size' {$m.rawSnapshot.bytes++}
                'prefix-pin' {$m.prefix.sha256=('0'*64)}
                'current-pin' {$m.current.sha256=('0'*64)}
                'current-size' {$m.current.bytes++}
                'report-record' {$m.sourceReportRecord.path=$m.historicalTestAliases[0].originalRecord.path}
                'missing-alias' {$m.historicalTestAliases=@($m.historicalTestAliases[0])}
                'duplicate-alias' {$m.historicalTestAliases[1]=$m.historicalTestAliases[0]}
                'third-alias' {$m.historicalTestAliases+=,$m.historicalTestAliases[0]}
                'swapped-frozen' {$m.historicalTestAliases[0].frozenDestinationRecord=$m.historicalTestAliases[1].frozenDestinationRecord}
                'original-path' {$m.historicalTestAliases[0].originalRecord.path='app/src/Other.kt'}
                'external-path' {$m.historicalTestAliases[0].originalRecord.path='other/external.kt'}
                'source-container' {$m.historicalTestAliases[0].sourceContainer.path='other/manifest.json'}
                'fields' {$m.unexpected=1}
                'type' {$m.sourceArtifactCount='22'}
                'transform' {$m.transform='other'}
                'provenance' {$m.provenance=' '}
                'traversal' {$m.rawSnapshot.path='../outside'}
                'absolute' {$m.rawSnapshot.path='C:/outside'}
                'provider' {$m.rawSnapshot.path='Env:PATH'}
                'case' {$m.rawSnapshot.path=$m.rawSnapshot.path.ToUpperInvariant()}
                {$_ -in @('duplicate-json','invalid-utf8','bom')} {$p=Join-Path $f.Root $regs[0].Manifest;if($case -eq 'duplicate-json'){Write-AgentText $p '{"key":1,"key":2}'}elseif($case -eq 'invalid-utf8'){[IO.File]::WriteAllBytes($p,[byte[]](255,255))}else{[IO.File]::WriteAllBytes($p,([byte[]](239,187,191)+[IO.File]::ReadAllBytes($p)))};$regs[0].Sha256=Get-NativeResolutionSha ([IO.File]::ReadAllBytes($p));$save=$false}
                {$_ -in @('body','line-endings','trailing','unicode','final-blanks')} {$p=Join-Path $f.Root $m.current.path;$s=Read-AgentText $p;$s=switch($case){'body' {$s.Replace('Historical','Altered')};'line-endings' {$s.Replace("`r`n","`n").Replace("`n","`r`n")};'trailing' {$s+" `n"};'unicode' {$s+[char]0x03A9};'final-blanks' {$s.TrimEnd()}};Write-AgentText $p $s;$bytes=[IO.File]::ReadAllBytes($p);$m.current.bytes=$bytes.Length;$m.current.sha256=Get-NativeResolutionSha $bytes}
                default {$a=$m.historicalTestAliases[0];$p=Join-Path $f.Root $m.sourceContainer.path;$source=ConvertTo-ExtensionTable (Read-AgentText $p|ConvertFrom-Json);switch($case){'frozen-repin' {$a.frozenDestinationRecord.sha256=('0'*64)};'original-record-missing' {$source.files=@($source.files|Where-Object {$_.path -cne $a.originalRecord.path})};'frozen-record-missing' {$source.files=@($source.files|Where-Object {$_.path -cne $a.frozenDestinationRecord.path})};'source-record-duplicate' {$source.files[2]=$source.files[3]};'source-record-fields' {$source.files[2].extra=1}};Write-AgentText $p ($source|ConvertTo-Json -Depth 20);$bytes=[IO.File]::ReadAllBytes($p);$m.sourceContainer.bytes=$bytes.Length;$m.sourceContainer.sha256=Get-NativeResolutionSha $bytes;foreach($alias in $m.historicalTestAliases){$alias.sourceContainer=$m.sourceContainer}}
            }
            if($save){Save-ExtensionManifest $f 'h04'}
            $result=Test-H04MetadataRegistrations $f.Root $regs
            Assert-AgentCheck ($result.Problems.Count -gt 0 -and $result.Qualification.Count -eq 0) "H04 rejects $case without partial qualification"
        }
        $f=New-ExtensionFixture;$source=Read-AgentText (Join-Path $f.Root $f.Metadata.sourceContainer.path)|ConvertFrom-Json
        foreach($p in @($source.files|Where-Object {$_.path -notlike 'app/*'}|ForEach-Object {$_.path})+@($f.Metadata.sourceContainer.path,$f.Metadata.rawSnapshot.path,$f.Metadata.prefix.path)){$f=New-ExtensionFixture;Write-AgentText (Join-Path $f.Root $p) 'changed';$result=Test-H04MetadataRegistrations $f.Root $f.H04;Assert-AgentCheck ($result.Problems.Count -gt 0 -and $result.Qualification.Count -eq 0) "H04 rejects changed $p"}
    }

    if ((Get-Command Test-FrozenDiscoveryIndexRegistrations -ErrorAction SilentlyContinue) -and (Get-Command Test-H04MetadataRegistrations -ErrorAction SilentlyContinue)) {
        foreach($component in @('root','docs','docs/audits','docs/audits/math','docs/audits/math/reference','docs/audits/math/reference/timer-wait-aware-index-resolution-v1','docs/audits/math/reference/timer-draft-wait-aware-reg-v1','docs/audits/math/reference/timer-draft-wait-aware-reg-v1/frozen-protocol','docs/audits/math/reference/timer-draft-wait-aware-reg-v1/retained','docs/audits/math/reference/h04-route-reentry-metadata-v1','docs/audits/math/reference/h04-route-reentry-reg-v1','app/src/test/java/com/eli/ballisticspec/ui/navigation')) {
            $f=New-ExtensionFixture;$destination=if($component -eq 'root'){$f.Root}else{Join-Path $f.Root $component}
            $destination=[IO.Path]::GetFullPath($destination);$moved=[IO.Path]::GetFullPath($destination+'-original')
            $null=Get-AgentRelativePath $scratch $destination;$null=Get-AgentRelativePath $scratch $moved
            Move-Item -LiteralPath $destination -Destination $moved
            try {
                $linkType=if($env:OS -eq 'Windows_NT'){'Junction'}else{'SymbolicLink'}
                $null=New-Item -ItemType $linkType -Path $destination -Target $moved
                if($component -notmatch 'h04|^app/'){$result=Test-FrozenDiscoveryIndexRegistrations $f.Root $f.Index;Assert-AgentCheck ($result.Problems.Count -gt 0 -and $result.Qualification.Count -eq 0) "Collection rejects reparse $component"}
                if($component -notmatch 'timer-'){$result=Test-H04MetadataRegistrations $f.Root $f.H04;Assert-AgentCheck ($result.Problems.Count -gt 0 -and $result.Qualification.Count -eq 0) "H04 rejects reparse $component"}
            } finally {if(Test-Path -LiteralPath $destination){(Get-Item -LiteralPath $destination -Force).Delete()};Move-Item -LiteralPath $moved -Destination $destination}
        }
        # Archival pinning and ordinary live validation are independent, even after a deliberate rebind.
        $f=New-ExtensionFixture;$v=$f.Timer.views[1];$leaf=Join-Path $f.Root $v.current.path
        $fixedLeaf="# Frozen Protocol`n`n## Reference`n`n* [Timer V1 frozen protocol archival view](archival-view.md) - Preserves the archived protocol index while providing current navigation.`n"
        Assert-AgentCheck ((Read-AgentText $leaf) -ceq $fixedLeaf -and [IO.File]::ReadAllBytes($leaf).Length -eq 170) 'Timer corrected leaf has independent 170-byte linked-entry oracle'
        Write-AgentText $leaf "# Frozen Protocol`n";$bytes=[IO.File]::ReadAllBytes($leaf);$v.current.bytes=$bytes.Length;$v.current.sha256=Get-NativeResolutionSha $bytes;Save-ExtensionManifest $f 'timer'
        $result=Test-FrozenDiscoveryIndexRegistrations $f.Root $f.Index
        Assert-AgentCheck ($result.Problems.Count -eq 0) 'Rebound stale Timer view can retain archival qualification'
        Assert-AgentCheck (@(Test-DocumentTarget $leaf 'missing.md' $f.Root).Count -gt 0) 'Archival qualification does not waive ordinary missing links'
        $py=Join-Path $root '.venv-docs/Scripts/python.exe'
        if(Test-Path -LiteralPath $py){
            $ordinary=Join-Path $scratch ('ordinary-'+[guid]::NewGuid().ToString('N').Substring(0,6));$null=New-Item -ItemType Directory -Path (Join-Path $ordinary 'frozen-protocol') -Force
            $concept="---`ntype: Reference`ntitle: Timer V1 frozen protocol archival view`ndescription: Preserves the archived protocol index while providing current navigation.`ntags: [audit]`nsources:`n  - resource: ../source.json`nstatus: stable`n---`n`nValid concept.`n"
            Write-AgentText (Join-Path $ordinary 'source.json') '{}';Write-AgentText (Join-Path $ordinary 'frozen-protocol/archival-view.md') $concept
            $null=& $py -B (Join-Path $root 'scripts/okf/okf.py') indexes --bundle $ordinary
            Assert-AgentCheck ((Read-AgentText (Join-Path $ordinary 'frozen-protocol/index.md')) -ceq $fixedLeaf) 'Unchanged actual renderer equals independent corrected leaf oracle'
            Write-AgentText (Join-Path $ordinary 'frozen-protocol/index.md') "# Frozen Protocol`n"
            $null=& $py -B (Join-Path $root 'scripts/okf/okf.py') indexes --bundle $ordinary --check
            Assert-AgentCheck ($LASTEXITCODE -ne 0) 'Rebound archival view still fails unchanged current index freshness'
            $f=New-ExtensionFixture;$m=$f.Metadata;$prefixPath=Join-Path $f.Root $m.prefix.path;$bad=(Read-AgentText $prefixPath).Replace('status: draft','status: wrong');Write-AgentText $prefixPath $bad
            $bytes=[IO.File]::ReadAllBytes($prefixPath);$m.prefix.bytes=$bytes.Length;$m.prefix.sha256=Get-NativeResolutionSha $bytes
            $livePath=Join-Path $f.Root $m.current.path;[IO.File]::WriteAllBytes($livePath,($bytes+[IO.File]::ReadAllBytes((Join-Path $f.Root $m.rawSnapshot.path))));$bytes=[IO.File]::ReadAllBytes($livePath);$m.current.bytes=$bytes.Length;$m.current.sha256=Get-NativeResolutionSha $bytes;Save-ExtensionManifest $f 'h04'
            $result=Test-H04MetadataRegistrations $f.Root $f.H04
            Assert-AgentCheck ($result.Problems.Count -eq 0) 'Rebound H04 prefix can qualify archival reconstruction independently of lifecycle metadata'
            $mdRoot=Join-Path $scratch ('md-'+[guid]::NewGuid().ToString('N').Substring(0,6));$null=New-Item -ItemType Directory -Path $mdRoot
            Write-AgentText (Join-Path $mdRoot 'report.md') (Read-AgentText $livePath);foreach($name in @('protocol-frozen.json','native-results.json')){Write-AgentText (Join-Path $mdRoot $name) '{}'}
            $null=& $py -B (Join-Path $root 'scripts/okf/okf.py') check --bundle $mdRoot --repo-root $scratch --profile project
            Assert-AgentCheck ($LASTEXITCODE -ne 0) 'Valid H04 archival binding does not waive ordinary invalid current metadata'
            Write-AgentText (Join-Path $mdRoot 'report.md') "# Report`n~~~`n"
            Assert-AgentCheck (@(Test-TextHygiene (Join-Path $mdRoot 'report.md')).Count -gt 0) 'H04 archival qualification does not waive live Markdown fences'
        }
    }

    # Literal 24-record inventory: 23 fixed byte artifacts and one old index.
    function New-FrozenIndexFixture {
        $fixtureRoot=Join-Path $scratch ('frozen-index-'+[guid]::NewGuid().ToString('N'))
        $null=New-Item -ItemType Directory -Path (Join-Path $fixtureRoot 'live/nested') -Force
        $null=New-Item -ItemType Directory -Path (Join-Path $fixtureRoot 'supplement')
        $records=@()
        foreach ($i in 1..23) {
            $name=('live/nested/item{0:d2}.snapshot' -f $i)
            [IO.File]::WriteAllBytes((Join-Path $fixtureRoot $name),[byte[]](65,10))
            $records+=@{path=$name;size=2;sha256='06F961B802BC46EE168555F066D28F4F0E9AFDF3F88174C1EE6F9DE004FC30A0'}
        }
        # Pins for literals are fixed independently, not reconstructed by production code.
        $old=[Text.Encoding]::UTF8.GetBytes("# Old`n")
        $current=[Text.Encoding]::UTF8.GetBytes("# Current`n")
        [IO.File]::WriteAllBytes((Join-Path $fixtureRoot 'supplement/index.original.snapshot'),$old)
        [IO.File]::WriteAllBytes((Join-Path $fixtureRoot 'live/index.md'),$current)
        $oldRecord=@{path='live/index.md';size=6;sha256='CCD2955CFC4A825D2F7A5462AF7450E9FFA3206A551CE903071776FA6BB78590'}
        $records+=$oldRecord
        $source=@{kind='Stopped fixture';created_utc='2026-10-15T00:00:00Z';status='INCOMPLETE';writer='RELEASED';reports=@('live/nested/item01.snapshot');exclusions=@('live/review-packet.json','live/packet-sha256.txt');exclusion_reason='Manifest and sidecar excluded.';artifacts=$records}
        $sourcePath=Join-Path $fixtureRoot 'live/review-packet.json'
        Write-AgentText $sourcePath ($source | ConvertTo-Json -Depth 12)
        $sourceBytes=[IO.File]::ReadAllBytes($sourcePath);$sourcePin=Get-NativeResolutionSha $sourceBytes
        Write-AgentText (Join-Path $fixtureRoot 'live/packet-sha256.txt') ($sourcePin+"`n")
        $sidecar=[IO.File]::ReadAllBytes((Join-Path $fixtureRoot 'live/packet-sha256.txt'))
        $view=@{rawSnapshotPath='supplement/index.original.snapshot';rawBytes=6;rawSha256=$oldRecord.sha256;livePath='live/index.md';liveBytes=10;liveSha256='9ABB07C02BFFADA490AC742B0822D8C3865F018FB0630D07E9C346995666D8D1'}
        $m=@{schemaVersion=1;transform='archived original index + current deterministic discovery view';provenance='Independent fixed regression inventory; no native result';sourceManifest='live/review-packet.json';sourceManifestSha256=$sourcePin;sourceManifestBytes=$sourceBytes.Length;sourceSidecar='live/packet-sha256.txt';sourceSidecarSha256=(Get-NativeResolutionSha $sidecar);sourceSidecarBytes=$sidecar.Length;sourceRoot='live';sourceArtifactCount=24;sourceIndexRecord=$oldRecord;views=@($view)}
        $r=@{Manifest='supplement/resolution-manifest.json';Sha256='';SourceManifest=$m.sourceManifest;SourceManifestSha256=$sourcePin;SourceManifestBytes=$sourceBytes.Length;SourceSidecar=$m.sourceSidecar;SourceSidecarSha256=$m.sourceSidecarSha256;SourceSidecarBytes=$sidecar.Length;SourceRoot='live';SourceArtifactCount=24;RawSnapshotPath=$view.rawSnapshotPath;RawBytes=6;RawSha256=$view.rawSha256;LivePath=$view.livePath;LiveBytes=10;LiveSha256=$view.liveSha256}
        $f=@{Root=$fixtureRoot;Manifest=$m;Registration=$r;Source=$source}
        Save-FrozenIndexFixture $f
        $f
    }
    function Save-FrozenIndexFixture($Fixture,[bool]$SourceChanged=$false) {
        $f=$Fixture;$r=$f.Registration;$m=$f.Manifest
        if ($SourceChanged) {
            Write-AgentText (Join-Path $f.Root 'live/review-packet.json') ($f.Source | ConvertTo-Json -Depth 12)
            $b=[IO.File]::ReadAllBytes((Join-Path $f.Root 'live/review-packet.json'));$pin=Get-NativeResolutionSha $b
            $m.sourceManifestSha256=$pin;$r.SourceManifestSha256=$pin;$m.sourceManifestBytes=$b.Length;$r.SourceManifestBytes=$b.Length
            Write-AgentText (Join-Path $f.Root 'live/packet-sha256.txt') ($pin+"`n")
            $sidecar=[IO.File]::ReadAllBytes((Join-Path $f.Root 'live/packet-sha256.txt'))
            $m.sourceSidecarSha256=Get-NativeResolutionSha $sidecar;$r.SourceSidecarSha256=$m.sourceSidecarSha256
        }
        Write-AgentText (Join-Path $f.Root 'supplement/resolution-manifest.json') ($m | ConvertTo-Json -Depth 12)
        $r.Sha256=Get-NativeResolutionSha ([IO.File]::ReadAllBytes((Join-Path $f.Root 'supplement/resolution-manifest.json')))
    }
    $f=New-FrozenIndexFixture
    $result=Test-TargetFrozenDiscoveryIndexRegistration $f.Root @($f.Registration)
    Assert-AgentCheck ($result.Problems.Count -eq 0 -and $result.Qualification.Count -gt 0) 'Frozen-index valid literal 23 plus one archive fixture'
    Assert-AgentCheck ($result.Qualification.RawSnapshotPath -ceq 'supplement/index.original.snapshot') 'Frozen-index old logical identity resolves only to snapshot'
    $mutations=@('absent','duplicateRegistration','duplicateView','missingView','manifestPin','sourcePin','sourceBytes','sidecarPin','sidecarBytes','sourceCount','manifestCount','duplicateRecord','caseRecord','missingIndex','duplicateIndex','indexRecord','aliasNonIndex','rawChanged','rawSize','rawPin','liveChanged','liveSize','livePin','retainedChanged','sourceChanged','sidecarChanged','manifestTraversal','manifestAbsolute','manifestProvider','manifestBackslash','manifestCase','sourceTraversal','sourceCase','rawTraversal','rawCase','liveTraversal','liveCase','rootCase','transform','blankProvenance','extraField','wrongType','viewExtra','recordExtra','malformed','bom','invalidUtf8','duplicateJsonKey','registrationExtra','registrationType')
    foreach ($mutation in $mutations) {
        $f=New-FrozenIndexFixture;$r=$f.Registration;$m=$f.Manifest;$registrations=@($r)
        switch ($mutation) {
            'absent' {$registrations=@()}
            'duplicateRegistration' {$registrations=@($r,$r)}
            'duplicateView' {$m.views=@($m.views[0],$m.views[0]);Save-FrozenIndexFixture $f}
            'missingView' {$m.views=@();Save-FrozenIndexFixture $f}
            'manifestPin' {$r.Sha256='0'*64}
            'sourcePin' {$r.SourceManifestSha256='0'*64}
            'sourceBytes' {$r.SourceManifestBytes++}
            'sidecarPin' {$r.SourceSidecarSha256='0'*64}
            'sidecarBytes' {$r.SourceSidecarBytes++}
            'sourceCount' {$r.SourceArtifactCount=23}
            'manifestCount' {$m.sourceArtifactCount=23;Save-FrozenIndexFixture $f}
            'duplicateRecord' {$f.Source.artifacts[1]=$f.Source.artifacts[0];Save-FrozenIndexFixture $f $true}
            'caseRecord' {$f.Source.artifacts[1]=$f.Source.artifacts[0].Clone();$f.Source.artifacts[1].path=$f.Source.artifacts[0].path.ToUpperInvariant();Save-FrozenIndexFixture $f $true}
            'missingIndex' {$f.Source.artifacts[23].path='live/missing.snapshot';Save-FrozenIndexFixture $f $true}
            'duplicateIndex' {$f.Source.artifacts[22]=$f.Source.artifacts[23];Save-FrozenIndexFixture $f $true}
            'indexRecord' {$m.sourceIndexRecord=$m.sourceIndexRecord.Clone();$m.sourceIndexRecord.size++;Save-FrozenIndexFixture $f}
            'aliasNonIndex' {$r.LivePath='live/nested/item01.snapshot';$m.views[0].livePath=$r.LivePath;Save-FrozenIndexFixture $f}
            'rawChanged' {Write-AgentText (Join-Path $f.Root $r.RawSnapshotPath) 'changed'}
            'rawSize' {$m.views[0].rawBytes++;$r.RawBytes++;Save-FrozenIndexFixture $f}
            'rawPin' {$m.views[0].rawSha256='0'*64;$r.RawSha256='0'*64;Save-FrozenIndexFixture $f}
            'liveChanged' {Write-AgentText (Join-Path $f.Root $r.LivePath) 'changed'}
            'liveSize' {$m.views[0].liveBytes++;$r.LiveBytes++;Save-FrozenIndexFixture $f}
            'livePin' {$m.views[0].liveSha256='0'*64;$r.LiveSha256='0'*64;Save-FrozenIndexFixture $f}
            'retainedChanged' {Write-AgentText (Join-Path $f.Root 'live/nested/item23.snapshot') 'changed late record'}
            'sourceChanged' {Write-AgentText (Join-Path $f.Root 'live/review-packet.json') '{}'}
            'sidecarChanged' {Write-AgentText (Join-Path $f.Root 'live/packet-sha256.txt') 'changed'}
            'manifestTraversal' {$r.Manifest='../manifest.json'}
            'manifestAbsolute' {$r.Manifest='/manifest.json'}
            'manifestProvider' {$r.Manifest='FileSystem::manifest.json'}
            'manifestBackslash' {$r.Manifest='supplement\resolution-manifest.json'}
            'manifestCase' {$r.Manifest='Supplement/resolution-manifest.json'}
            'sourceTraversal' {$r.SourceManifest='live/../review-packet.json';$m.sourceManifest=$r.SourceManifest;Save-FrozenIndexFixture $f}
            'sourceCase' {$r.SourceManifest='Live/review-packet.json';$m.sourceManifest=$r.SourceManifest;Save-FrozenIndexFixture $f}
            'rawTraversal' {$r.RawSnapshotPath='supplement/../index.original.snapshot';$m.views[0].rawSnapshotPath=$r.RawSnapshotPath;Save-FrozenIndexFixture $f}
            'rawCase' {$r.RawSnapshotPath='Supplement/index.original.snapshot';$m.views[0].rawSnapshotPath=$r.RawSnapshotPath;Save-FrozenIndexFixture $f}
            'liveTraversal' {$r.LivePath='live/../index.md';$m.views[0].livePath=$r.LivePath;Save-FrozenIndexFixture $f}
            'liveCase' {$r.LivePath='live/Index.md';$m.views[0].livePath=$r.LivePath;Save-FrozenIndexFixture $f}
            'rootCase' {$r.SourceRoot='Live';$m.sourceRoot='Live';Save-FrozenIndexFixture $f}
            'transform' {$m.transform='copy';Save-FrozenIndexFixture $f}
            'blankProvenance' {$m.provenance='  ';Save-FrozenIndexFixture $f}
            'extraField' {$m.extra='unexpected';Save-FrozenIndexFixture $f}
            'wrongType' {$m.sourceArtifactCount='24';Save-FrozenIndexFixture $f}
            'viewExtra' {$m.views[0].extra=$true;Save-FrozenIndexFixture $f}
            'recordExtra' {$f.Source.artifacts[0].extra=$true;Save-FrozenIndexFixture $f $true}
            'registrationExtra' {$r.Extra=$true}
            'registrationType' {$r.RawBytes='6'}
        }
        if ($mutation -in @('malformed','bom','invalidUtf8','duplicateJsonKey')) {
            $mp=Join-Path $f.Root $r.Manifest
            switch ($mutation) {
                'malformed' {Write-AgentText $mp '{'}
                'bom' {[IO.File]::WriteAllBytes($mp,([byte[]](239,187,191)+[IO.File]::ReadAllBytes($mp)))}
                'invalidUtf8' {[IO.File]::WriteAllBytes($mp,[byte[]](195,40))}
                'duplicateJsonKey' {Write-AgentText $mp ((Read-AgentText $mp) -replace '^\{','{"schemaVersion":1,')}
            }
            $r.Sha256=Get-NativeResolutionSha ([IO.File]::ReadAllBytes($mp))
        }
        $result=Test-TargetFrozenDiscoveryIndexRegistration $f.Root $registrations
        Assert-AgentCheck ($result.Problems.Count -gt 0 -and $result.Qualification.Count -eq 0) "Frozen-index fail closed $mutation"
    }
    foreach ($component in @('root','sourceRoot','rawParent','retainedParent')) {
        $f=New-FrozenIndexFixture;$link=Join-Path $scratch ('index-link-'+[guid]::NewGuid().ToString('N'))
        $destination=switch ($component) {'root' {$f.Root} 'sourceRoot' {Join-Path $f.Root 'live'} 'rawParent' {Join-Path $f.Root 'supplement'} 'retainedParent' {Join-Path $f.Root 'live/nested'}}
        $destination=[IO.Path]::GetFullPath($destination)
        $moved=[IO.Path]::GetFullPath($destination+'-original')
        $null=Get-AgentRelativePath $scratch $destination
        $null=Get-AgentRelativePath $scratch $moved
        Move-Item -LiteralPath $destination -Destination $moved
        try {
            $linkType=if ($env:OS -eq 'Windows_NT') {'Junction'} else {'SymbolicLink'}
            $null=New-Item -ItemType $linkType -Path $destination -Target $moved
            $result=Test-TargetFrozenDiscoveryIndexRegistration $f.Root @($f.Registration)
            Assert-AgentCheck ($result.Problems.Count -gt 0 -and $result.Qualification.Count -eq 0) "Frozen-index rejects reparse $component"
        } finally {
            if (Test-Path -LiteralPath $destination) { (Get-Item -LiteralPath $destination -Force).Delete() }
            Move-Item -LiteralPath $moved -Destination $destination
        }
    }

    # Independent fixed current discovery text; no resolver/renderer computes the oracle.
    $f=New-FrozenIndexFixture
    $bundleRoot=$f.Root
    $okfPython=Join-Path $root '.venv-docs/Scripts/python.exe'
    if (-not (Test-Path -LiteralPath $okfPython)) { throw 'Prepared docs Python required for frozen-index gate independence' }
    $okfScript=Join-Path $root 'scripts/okf/okf.py'
    Write-AgentText (Join-Path $bundleRoot 'live/concept.md') "---`ntype: Reference`ntitle: Current concept`ndescription: Fixed current fixture.`ntags: [fixture]`nsources:`n  - resource: nested/item01.snapshot`nstatus: draft`n---`n`n# Current concept`n"
    Write-AgentText (Join-Path $bundleRoot 'index.md') "---`nokf_version: '0.2'`n---`n`n# Knowledge bundle`n`n## Directories`n`n* [Live](live/index.md) - Browse live concepts.`n"
    $canonicalIndex="# Live`n`n## Reference`n`n* [Current concept](concept.md) - Fixed current fixture.`n"
    function Set-FrozenFixtureCurrent($Fixture,[string]$Text) {
        Write-AgentText (Join-Path $Fixture.Root 'live/index.md') $Text
        $b=[IO.File]::ReadAllBytes((Join-Path $Fixture.Root 'live/index.md'));$pin=Get-NativeResolutionSha $b
        $Fixture.Manifest.views[0].liveBytes=$b.Length;$Fixture.Manifest.views[0].liveSha256=$pin
        $Fixture.Registration.LiveBytes=$b.Length;$Fixture.Registration.LiveSha256=$pin
        Save-FrozenIndexFixture $Fixture
    }
    # An unregistered historical-looking index receives no exemption in the unchanged checker.
    $out=@(& $okfPython -B $okfScript indexes --bundle $bundleRoot --check *>&1);$exit=$LASTEXITCODE
    Assert-AgentCheck ($exit -eq 1 -and ($out -join "`n") -match 'Stale indexes:.*live') 'Unregistered stale index fails ordinary freshness'
    Set-FrozenFixtureCurrent $f "# Stale but separately pinned`n"
    $result=Test-TargetFrozenDiscoveryIndexRegistration $f.Root @($f.Registration)
    Assert-AgentCheck ($result.Problems.Count -eq 0 -and $result.Qualification.Count -gt 0) 'Rebound stale live pins satisfy archival identity only'
    $out=@(& $okfPython -B $okfScript indexes --bundle $bundleRoot --check *>&1);$exit=$LASTEXITCODE
    Assert-AgentCheck ($exit -eq 1 -and ($out -join "`n") -match 'Stale indexes:.*live') 'Valid archival registration cannot suppress freshness failure'
    Set-FrozenFixtureCurrent $f $canonicalIndex
    $result=Test-TargetFrozenDiscoveryIndexRegistration $f.Root @($f.Registration)
    $out=@(& $okfPython -B $okfScript indexes --bundle $bundleRoot --check *>&1);$exit=$LASTEXITCODE
    Assert-AgentCheck ($result.Problems.Count -eq 0 -and $exit -eq 0) 'Independent canonical current index passes archival binding and unchanged freshness'
    Set-FrozenFixtureCurrent $f ('```'+"`n")
    $result=Test-TargetFrozenDiscoveryIndexRegistration $f.Root @($f.Registration)
    Assert-AgentCheck ($result.Problems.Count -eq 0 -and @(Test-TextHygiene (Join-Path $f.Root 'live/index.md')) -contains 'Unclosed fenced code block') 'Rebound Markdown syntax remains subject to ordinary hygiene'
    Set-FrozenFixtureCurrent $f $canonicalIndex
    Write-AgentText (Join-Path $bundleRoot 'live/concept.md') "---`ntype: Reference`n---`n`n# Missing project metadata`n"
    $result=Test-TargetFrozenDiscoveryIndexRegistration $f.Root @($f.Registration)
    $out=@(& $okfPython -B $okfScript check --bundle $bundleRoot --repo-root $bundleRoot --profile project *>&1);$exit=$LASTEXITCODE
    Assert-AgentCheck ($result.Problems.Count -eq 0 -and $exit -eq 1 -and ($out -join "`n") -match 'project requires') 'Valid archival registration cannot suppress project metadata failure'

    # Native log contract fixtures: original byte evidence is distinct from its UTF-8 view.
    Add-Type -AssemblyName System.IO.Compression
    Add-Type -AssemblyName System.IO.Compression.FileSystem
    $logRoot=Join-Path $scratch 'native-log'; $null=New-Item -ItemType Directory $logRoot
    function Get-FixtureSha([byte[]]$Bytes) {
        $sha=[System.Security.Cryptography.SHA256]::Create()
        try { ([BitConverter]::ToString($sha.ComputeHash($Bytes))).Replace('-','') } finally { $sha.Dispose() }
    }
    function New-LogFixture([string]$Mutation) {
        $raw=[byte[]](255,254,65,0,32,0,13,0,10,0)
        $live=[byte[]](65,32,13,10)
        $rawPin=Get-FixtureSha $raw
        $unchanged=[byte[]](48,10); $unchangedPin=Get-FixtureSha $unchanged
        $sourceText=@(@{path='runner.txt';bytes=10;sha256=$rawPin},@{path='exit.txt';bytes=2;sha256=$unchangedPin}) | ConvertTo-Json -Depth 6 -Compress
        # Force the source inventory to remain a JSON array even in PS 5.1.
        if (-not $sourceText.StartsWith('[')) { $sourceText='['+$sourceText+']' }
        $source=[Text.Encoding]::UTF8.GetBytes($sourceText)
        $sourcePin=Get-FixtureSha $source
        $items=@(@{path='runner.txt';bytes=10;sha256=$rawPin},@{path='packet-manifest.json';bytes=$source.Length;sha256=$sourcePin},@{path='exit.txt';bytes=2;sha256=$unchangedPin})
        $view=@{originalLogicalPath='live/runner.txt';archiveEntry='runner.txt';originalEncoding='UTF-16LE with FFFE BOM';originalBytes=10;originalSha256=$rawPin;livePath='live/runner.txt';liveBytes=4;liveSha256=(Get-FixtureSha $live)}
        $resolution=@{schemaVersion=1;archivePath='original.zip';archiveSha256='';sourceManifestEntry='packet-manifest.json';sourceManifestSha256=$sourcePin;originalRoot='live';conversion='strict UTF-16LE after exactly two BOM bytes -> UTF-8 without BOM; preserve every character';provenance='Frozen fixture; no rerun';artifacts=$items;views=@($view)}
        $archiveItems=@(@{name='runner.txt';data=$raw},@{name='packet-manifest.json';data=$source},@{name='exit.txt';data=$unchanged})
        switch ($Mutation) {
            'wrong-raw' { $archiveItems[0].data=[byte[]](255,254,66,0,32,0,13,0,10,0) }
            'entry-case' { $archiveItems[0].name='Runner.txt' }
            'wrong-source' { $archiveItems[1].data=[Text.Encoding]::UTF8.GetBytes('[]') }
            'malformed-utf16' {
                $archiveItems[0].data=[byte[]](255,254,0,216); $items[0].bytes=4; $items[0].sha256=Get-FixtureSha $archiveItems[0].data; $view.originalBytes=4; $view.originalSha256=$items[0].sha256
                $source=[Text.Encoding]::UTF8.GetBytes((@($items[0],$items[2]) | ConvertTo-Json -Depth 6 -Compress))
                $archiveItems[1].data=$source; $items[1].bytes=$source.Length; $items[1].sha256=Get-FixtureSha $source; $resolution.sourceManifestSha256=$items[1].sha256
            }
            'missing-entry' { $archiveItems=@($archiveItems[1]) }
            'duplicate-entry' { $archiveItems+=@{name='runner.txt';data=$raw} }
            'extra-entry' { $archiveItems+=@{name='extra.txt';data=$live} }
            'traversal-entry' { $archiveItems+=@{name='../escape.txt';data=$live} }
            'duplicate-alias' { $resolution.views+= $view.Clone() }
            'path-escape' { $view.livePath='../escape.txt' }
            'altered-lineends' { $live=[byte[]](65,32,10); $view.liveBytes=3; $view.liveSha256=Get-FixtureSha $live }
            'wrong-live' { $live=[byte[]](66,32,13,10) }
        }
        $zipPath=Join-Path $logRoot 'original.zip'
        $file=[IO.File]::Open($zipPath,[IO.FileMode]::Create)
        $zip=[IO.Compression.ZipArchive]::new($file,[IO.Compression.ZipArchiveMode]::Create)
        try {
            foreach ($item in $archiveItems) { $entry=$zip.CreateEntry($item.name); $stream=$entry.Open(); try { $stream.Write($item.data,0,$item.data.Length) } finally { $stream.Dispose() } }
        } finally { $zip.Dispose(); $file.Dispose() }
        $resolution.archiveSha256=Get-FixtureSha ([IO.File]::ReadAllBytes($zipPath))
        if ($Mutation -eq 'archive-path-escape') { Copy-Item -LiteralPath $zipPath -Destination (Join-Path $scratch 'outside.zip') -Force; $resolution.archivePath='../outside.zip' }
        if ($Mutation -eq 'wrong-archive') { $resolution.archiveSha256=('0'*64) }
        $liveDir=Join-Path $logRoot 'live'; $null=New-Item -ItemType Directory $liveDir -Force
        [IO.File]::WriteAllBytes((Join-Path $liveDir 'runner.txt'),$live)
        # Historical source manifest remains unchanged in live tree.
        [IO.File]::WriteAllBytes((Join-Path $liveDir 'packet-manifest.json'),$source)
        [IO.File]::WriteAllBytes((Join-Path $liveDir 'exit.txt'),$unchanged)
        if ($Mutation -eq 'wrong-unconverted') { [IO.File]::WriteAllBytes((Join-Path $liveDir 'exit.txt'),[byte[]](49,10)) }
        Write-AgentText (Join-Path $logRoot 'resolution.json') ($resolution | ConvertTo-Json -Depth 10)
        $registration=@{Manifest='resolution.json';Sha256=(Get-FixtureSha ([IO.File]::ReadAllBytes((Join-Path $logRoot 'resolution.json'))));SourceManifestSha256=$sourcePin;ArtifactCount=3;ViewCount=1}
        if ($Mutation -eq 'duplicate-alias') { $registration.ViewCount=2 }
        if ($Mutation -eq 'malformed-utf16') { $registration.SourceManifestSha256=$resolution.sourceManifestSha256 }
        if ($Mutation -eq 'manifest-path-escape') { Copy-Item -LiteralPath (Join-Path $logRoot 'resolution.json') -Destination (Join-Path $scratch 'outside-resolution.json') -Force; $registration.Manifest='../outside-resolution.json' }
        if ($Mutation -eq 'wrong-manifest') { $registration.Sha256=('0'*64) }
        $registration
    }
    foreach ($mutation in @('valid','wrong-archive','wrong-raw','wrong-live','wrong-source','wrong-manifest','altered-lineends','malformed-utf16','missing-entry','duplicate-entry','extra-entry','traversal-entry','duplicate-alias','path-escape','entry-case','wrong-unconverted','archive-path-escape','manifest-path-escape')) {
        $registration=New-LogFixture $mutation
        $issues=@(Test-NativeLogResolution $logRoot $registration)
        Write-Host ("Native log fixture $mutation -> "+($issues -join '; '))
        Assert-AgentCheck (($issues.Count -eq 0) -eq ($mutation -eq 'valid')) "Native log resolution contract: $mutation"
    }
    $registration=New-LogFixture 'valid'
    $junction=Join-Path $scratch 'native-log-link'
    if ($env:OS -eq 'Windows_NT') {
        $null=New-Item -ItemType Junction -Path $junction -Target $logRoot
        Assert-AgentCheck (@(Test-NativeLogResolution $junction $registration).Count -gt 0) 'Native log resolution rejects reparse root'
    }
    $unregistered=Join-Path $logRoot 'unregistered.txt'
    [IO.File]::WriteAllBytes($unregistered,[byte[]](255,254,65,0))
    Assert-AgentCheck (@(Test-TextHygiene $unregistered) -contains 'Byte order mark is not allowed') 'Unregistered native-looking BOM text still fails ordinary hygiene'
    # Frozen independent literals; no production conversion builds expected fixture bytes.
    $metadataRoot=Join-Path $scratch 'metadata-view'; $null=New-Item -ItemType Directory -Path $metadataRoot
    function New-MetadataFixture([string]$Mutation) {
        $raw=[byte[]](65,32,13,10,206,169,32,13,10,13,10)
        $prefix=[byte[]](80,10)
        $live=[byte[]](80,10,65,32,13,10,206,169,32,13,10,13,10)
        $rawPin=Get-FixtureSha $raw
        $other=[byte[]](48,10)
        $source=[Text.Encoding]::UTF8.GetBytes((@(@{path='execution-report.md';bytes=11;sha256=$rawPin},@{path='exit.txt';bytes=2;sha256=(Get-FixtureSha $other)}) | ConvertTo-Json -Compress))
        $sourcePin=Get-FixtureSha $source
        $archive=Join-Path $metadataRoot 'original.zip'
        $items=@(@{name='execution-report.md';data=$raw},@{name='packet-manifest.json';data=$source},@{name='exit.txt';data=$other})
        if ($Mutation -eq 'archive-body') { $items[0].data=[byte[]](66,32,13,10,206,169,32,13,10,13,10) }
        if ($Mutation -eq 'archive-case') { $items[0].name='Execution-report.md' }
        if ($Mutation -eq 'archive-extra') { $items+=@{name='extra.txt';data=$other} }
        if ($Mutation -eq 'archive-source') { $items[1].data=[byte[]](91,93) }
        $file=[IO.File]::Open($archive,[IO.FileMode]::Create); $zip=[IO.Compression.ZipArchive]::new($file,[IO.Compression.ZipArchiveMode]::Create)
        try { foreach ($item in $items) { $entry=$zip.CreateEntry($item.name); $s=$entry.Open(); try {$s.Write($item.data,0,$item.data.Length)} finally {$s.Dispose()} } } finally {$zip.Dispose();$file.Dispose()}
        $null=New-Item -ItemType Directory -Path (Join-Path $metadataRoot 'live') -Force
        $parent=@{schemaVersion=1;conversion='strict UTF-16LE after exactly two BOM bytes -> UTF-8 without BOM; preserve every character';provenance='Frozen independent fixture';archivePath='original.zip';archiveSha256=(Get-FixtureSha ([IO.File]::ReadAllBytes($archive)));sourceManifestEntry='packet-manifest.json';sourceManifestSha256=$sourcePin;originalRoot='live';artifacts=@(@{path='execution-report.md';bytes=11;sha256=$rawPin},@{path='packet-manifest.json';bytes=$source.Length;sha256=$sourcePin},@{path='exit.txt';bytes=2;sha256=(Get-FixtureSha $other)});views=@()}
        Write-AgentText (Join-Path $metadataRoot 'parent.json') ($parent | ConvertTo-Json -Depth 10)
        $parentPin=Get-FixtureSha ([IO.File]::ReadAllBytes((Join-Path $metadataRoot 'parent.json')))
        $parents=@{Manifest='parent.json';Sha256=$parentPin;SourceManifestSha256=$sourcePin;ArtifactCount=3;ViewCount=0}
        $v=@{archiveEntry='execution-report.md';rawBytes=11;rawSha256=$rawPin;prefixPath='prefix.txt';prefixBytes=2;prefixSha256=(Get-FixtureSha $prefix);livePath='live/execution-report.md';liveBytes=13;liveSha256=(Get-FixtureSha $live)}
        $m=@{schemaVersion=1;transform='UTF-8 prefix bytes + byte-exact archived body';provenance='Frozen independent historical fixture';parentManifest='parent.json';parentManifestSha256=$parentPin;archivePath='original.zip';archiveSha256=$parent.archiveSha256;sourceManifestSha256=$sourcePin;views=@($v)}
        $registration=@{Manifest='metadata.json';Sha256='';ParentManifest='parent.json';ParentSha256=$parentPin;ArchivePath='original.zip';ArchiveSha256=$parent.archiveSha256;SourceManifestSha256=$sourcePin;ArchiveEntry='execution-report.md';RawBytes=11;RawSha256=$rawPin;PrefixPath='prefix.txt';LivePath='live/execution-report.md'}
        switch ($Mutation) {
            'wrong-manifest-pin' {$registration.Sha256='0'*64}
            'wrong-parent-pin' {$m.parentManifestSha256='0'*64}
            'wrong-source-pin' {$m.sourceManifestSha256='0'*64}
            'wrong-archive-pin' {$m.archiveSha256='0'*64}
            'wrong-raw-pin' {$v.rawSha256='0'*64}
            'wrong-raw-size' {$v.rawBytes=12}
            'wrong-prefix-pin' {$v.prefixSha256='0'*64}
            'wrong-live-pin' {$v.liveSha256='0'*64}
            'wrong-prefix-size' {$v.prefixBytes=3}
            'wrong-live-size' {$v.liveBytes=14}
            'changed-prefix' {$prefix=[byte[]](81,10)}
            'changed-body-repin' {$live=[byte[]](80,10,66,32,13,10,206,169,32,13,10,13,10)}
            'changed-crlf-repin' {$live=[byte[]](80,10,65,32,10,206,169,32,13,10,13,10)}
            'changed-trailing-repin' {$live=[byte[]](80,10,65,13,10,206,169,32,13,10,13,10)}
            'changed-unicode-repin' {$live=[byte[]](80,10,65,32,13,10,206,168,32,13,10,13,10)}
            'truncated-final-repin' {$live=[byte[]](80,10,65,32,13,10,206,169,32,13,10)}
            'prefix-bom' {$prefix=[byte[]](239,187,191,80,10);$live=[byte[]]($prefix+$raw)}
            'prefix-malformed' {$prefix=[byte[]](255,10);$live=[byte[]]($prefix+$raw)}
            'live-bom' {$live=[byte[]](239,187,191)+$live}
            'live-malformed' {$live=[byte[]](255,10)+$raw}
            'wrong-entry' {$v.archiveEntry='exit.txt'}
            'source-entry' {$v.archiveEntry='packet-manifest.json'}
            'entry-case' {$v.archiveEntry='Execution-report.md'}
            'live-case' {$v.livePath='live/Execution-report.md'}
            'cross-packet' {$v.livePath='other/execution-report.md'}
            'duplicate-views' {$m.views+= $v.Clone()}
            'zero-views' {$m.views=@()}
            'unsupported-transform' {$m.transform='normalize whitespace'}
            'manifest-traversal' {$registration.Manifest='../metadata.json'}
            'prefix-traversal' {$v.prefixPath='../prefix.txt';$registration.PrefixPath=$v.prefixPath}
            'live-traversal' {$v.livePath='../execution-report.md';$registration.LivePath=$v.livePath}
            'unbound-parent' {$parents.Sha256='0'*64}
            'changed-other' {$other=[byte[]](49,10)}
        }
        if ($Mutation -match 'repin|bom|malformed') {$v.liveBytes=$live.Length;$v.liveSha256=Get-FixtureSha $live}
        if ($Mutation -match '^prefix-(bom|malformed)$') {$v.prefixBytes=$prefix.Length;$v.prefixSha256=Get-FixtureSha $prefix}
        [IO.File]::WriteAllBytes((Join-Path $metadataRoot 'prefix.txt'),$prefix)
        [IO.File]::WriteAllBytes((Join-Path $metadataRoot 'live/execution-report.md'),$live)
        [IO.File]::WriteAllBytes((Join-Path $metadataRoot 'live/packet-manifest.json'),$source)
        [IO.File]::WriteAllBytes((Join-Path $metadataRoot 'live/exit.txt'),$other)
        Write-AgentText (Join-Path $metadataRoot 'metadata.json') ($m | ConvertTo-Json -Depth 10)
        if ($Mutation -eq 'manifest-bom') {$b=[IO.File]::ReadAllBytes((Join-Path $metadataRoot 'metadata.json'));[IO.File]::WriteAllBytes((Join-Path $metadataRoot 'metadata.json'),([byte[]](239,187,191)+$b))}
        if ($Mutation -eq 'manifest-malformed') {[IO.File]::WriteAllBytes((Join-Path $metadataRoot 'metadata.json'),[byte[]](255,10))}
        if ($Mutation -eq 'parent-changed') {[IO.File]::AppendAllText((Join-Path $metadataRoot 'parent.json'),' ')}
        if ($Mutation -ne 'wrong-manifest-pin') {$registration.Sha256=Get-FixtureSha ([IO.File]::ReadAllBytes((Join-Path $metadataRoot 'metadata.json')))}
        [pscustomobject]@{Registration=$registration;Parent=$parents}
    }
    foreach ($mutation in @('valid','wrong-manifest-pin','wrong-parent-pin','wrong-source-pin','wrong-archive-pin','wrong-raw-pin','wrong-raw-size','wrong-prefix-pin','wrong-live-pin','wrong-prefix-size','wrong-live-size','changed-prefix','changed-body-repin','changed-crlf-repin','changed-trailing-repin','changed-unicode-repin','truncated-final-repin','prefix-bom','prefix-malformed','live-bom','live-malformed','wrong-entry','source-entry','entry-case','live-case','cross-packet','duplicate-views','zero-views','unsupported-transform','manifest-traversal','prefix-traversal','live-traversal','unbound-parent','archive-body','archive-case','archive-extra','archive-source','changed-other','manifest-bom','manifest-malformed','parent-changed')) {
        $fixture=New-MetadataFixture $mutation
        $result=Test-NativeMetadataRegistrations $metadataRoot @($fixture.Registration) @($fixture.Parent)
        $issues=@($result.Problems)+@(Test-NativeLogResolution $metadataRoot $fixture.Parent $result.Qualification)
        Write-Host ("Metadata fixture $mutation -> "+($issues -join '; '))
        Assert-AgentCheck (($issues.Count -eq 0) -eq ($mutation -eq 'valid')) "Native metadata contract: $mutation"
        if ($result.Problems.Count) {Assert-AgentCheck ($result.Qualification.Count -eq 0) "Invalid metadata has no qualification: $mutation"}
    }
    $fixture=New-MetadataFixture 'valid'
    foreach ($registrations in @(@{items=@()},@{items=@($fixture.Registration,$fixture.Registration)})) {
        $result=Test-NativeMetadataRegistrations $metadataRoot $registrations.items @($fixture.Parent)
        Assert-AgentCheck ($result.Problems.Count -gt 0 -and $result.Qualification.Count -eq 0) 'Missing/duplicate metadata registration fails closed'
        Assert-AgentCheck (@(Test-NativeLogResolution $metadataRoot $fixture.Parent $result.Qualification) -match 'Unconverted original artifact changed').Count -gt 0 'Missing/duplicate registration retains original report failure'
    }
    if ($env:OS -eq 'Windows_NT') {
        $link=Join-Path $scratch 'metadata-root-link'; $null=New-Item -ItemType Junction -Path $link -Target $metadataRoot
        $result=Test-NativeMetadataRegistrations $link @($fixture.Registration) @($fixture.Parent)
        Assert-AgentCheck ($result.Problems.Count -gt 0 -and $result.Qualification.Count -eq 0) 'Metadata rejects reparse root without qualification'
        foreach ($field in @('Manifest','PrefixPath')) {
            $fixture=New-MetadataFixture 'valid'; $f=$fixture.Registration.Clone(); $f[$field]='linked/'+$f[$field]
            $junction=Join-Path $metadataRoot 'linked'; if (-not (Test-Path -LiteralPath $junction)) {$null=New-Item -ItemType Junction -Path $junction -Target $metadataRoot}
            # Bind both contract and registration to the unsafe path so the path guard is exercised.
            $m=Read-AgentText (Join-Path $metadataRoot 'metadata.json') | ConvertFrom-Json
            if ($field -ne 'Manifest') {$m.views[0].($field.Substring(0,1).ToLower()+$field.Substring(1))=$f[$field];Write-AgentText (Join-Path $metadataRoot 'metadata.json') ($m | ConvertTo-Json -Depth 10);$f.Sha256=Get-FixtureSha ([IO.File]::ReadAllBytes((Join-Path $metadataRoot 'metadata.json')))}
            $result=Test-NativeMetadataRegistrations $metadataRoot @($f) @($fixture.Parent)
            Assert-AgentCheck ($result.Problems.Count -gt 0 -and $result.Qualification.Count -eq 0) "Metadata rejects reparse path: $field"
        }
    }
    if ($env:OS -eq 'Windows_NT') {
        $fixture=New-MetadataFixture 'valid'
        $liveDirectory=Join-Path $metadataRoot 'live'; $liveTarget=Join-Path $scratch 'metadata-live-target'
        # Verify both resolved targets remain under this invocation's scratch before moving.
        $null=Get-AgentRelativePath $scratch ([IO.Path]::GetFullPath($liveDirectory))
        $null=Get-AgentRelativePath $scratch ([IO.Path]::GetFullPath($liveTarget))
        Move-Item -LiteralPath $liveDirectory -Destination $liveTarget
        $null=New-Item -ItemType Junction -Path $liveDirectory -Target $liveTarget
        $result=Test-NativeMetadataRegistrations $metadataRoot @($fixture.Registration) @($fixture.Parent)
        Assert-AgentCheck ($result.Problems -match 'Resolution reparse point' -and $result.Qualification.Count -eq 0) 'Metadata rejects reparse live path after exact alias binding'
    }
    # Reconstruction never exempts unregistered Markdown from ordinary OKF contracts.
    $okfPython=Join-Path $root '.venv-docs/Scripts/python.exe'
    if (Test-Path -LiteralPath $okfPython) {
        $okfFixture=Join-Path $scratch 'ordinary-okf';$null=New-Item -ItemType Directory -Path $okfFixture
        foreach ($text in @('# Unregistered historical report',"---`ntitle: Missing type`n---`n", "---`ntype: Reference`n---`n")) {
            Write-AgentText (Join-Path $okfFixture 'unregistered.md') $text
            $null=& $okfPython -B (Join-Path $root 'scripts/okf/okf.py') check --bundle $okfFixture --repo-root $scratch --profile project
            Assert-AgentCheck ($LASTEXITCODE -eq 1) 'Ordinary unregistered Markdown still fails missing OKF metadata'
        }
    }
    # Favorites independent literals: expected bytes never use the production reconstruction.
    function New-FavoritesFixture([string]$Mutation) {
        $fr=Join-Path $scratch ('favorites-'+[guid]::NewGuid().ToString('N'))
        $null=New-Item -ItemType Directory -Path (Join-Path $fr 'live') -Force
        $raw=[byte[]](65,32,13,10,206,169,32,13,10,13,10);$prefix=[byte[]](80,10)
        $live=[byte[]](80,10,65,32,13,10,206,169,32,13,10,13,10);$other=[byte[]](48,10)
        $rawPin=Get-FixtureSha $raw
        $names=@('a01','a02','a03','a04','a05','a06','a07','a08','a09','a10','a11','a12','a13','a14','a15','a16','a17','a18','a19','a20','a21','a22','a23','a24','a25','a26','a27','a28','a29','a30','a31','a32','a33','a34','a35','a36','a37','a38','a39','a40','a41','a42','a43','a44','a45','a46','a47','a48','a49','a50','a51','a52','a53','a54','a55','a56','a57','a58','a59','a60','a61','a62','a63','a64','a65','a66','a67','a68','a69','a70','a71','a72','a73','a74','a75','a76','a77','a78','a79','a80','a81','a82','a83','a84','a85','a86','a87','a88','a89','a90','a91','a92','a93','a94')
        $records=@(@{path='live/repair-report.md';sha256=$rawPin.ToLowerInvariant()})
        foreach ($name in $names) {$records+=@{path="live/$name.txt";sha256=(Get-FixtureSha $other).ToLowerInvariant()};[IO.File]::WriteAllBytes((Join-Path $fr "live/$name.txt"),$other)}
        $source=@{artifacts=$records}
        $v=@{rawSnapshotPath='raw.snapshot';rawBytes=11;rawSha256=$rawPin;prefixPath='prefix.txt';prefixBytes=2;prefixSha256=(Get-FixtureSha $prefix);livePath='live/repair-report.md';liveBytes=13;liveSha256=(Get-FixtureSha $live)}
        $m=@{schemaVersion=1;transform='UTF-8 prefix bytes + byte-exact original snapshot body';provenance='Frozen independent Favorites fixture';sourceManifest='live/green-review-packet.json';sourceManifestSha256='';sourceArtifactCount=95;sourceReportRecord=$records[0].Clone();views=@($v)}
        $reg=@{Manifest='metadata.json';Sha256='';SourceManifest='live/green-review-packet.json';SourceManifestSha256='';SourceRoot='live';SourceArtifactCount=95;RawSnapshotPath='raw.snapshot';RawBytes=11;RawSha256=$rawPin;PrefixPath='prefix.txt';LivePath='live/repair-report.md'}
        switch ($Mutation) {
            'extra-source' {$source.artifacts+=@{path='live/extra.txt';sha256=(Get-FixtureSha $other).ToLowerInvariant()}}
            'missing-source' {$source.artifacts=$source.artifacts[0..93]}
            'duplicate-source' {$source.artifacts[94]=$source.artifacts[1].Clone()}
            'duplicate-case-source' {$source.artifacts[94]=@{path='live/A01.txt';sha256=(Get-FixtureSha $other).ToLowerInvariant()}}
            'source-report-pin' {$source.artifacts[0].sha256='0'*64}
            'source-report-case' {$source.artifacts[0].path='live/Repair-report.md'}
            'source-unbound' {$source.artifacts[1].path='other/a01.txt'}
            'source-traversal' {$source.artifacts[1].path='live/../a01.txt'}
            'source-self' {$source.artifacts[1].path='live/green-review-packet.json'}
            'record-extra' {$m.sourceReportRecord.extra='x'}
            'source-extra-field' {$source.artifacts[1].extra='x'}
            'other-case' {$source.artifacts[1].path='live/A01.txt'}
            'wrong-record' {$m.sourceReportRecord.sha256='0'*64}
            'source-count' {$m.sourceArtifactCount=96}
            'registered-count' {$reg.SourceArtifactCount=96}
            'wrong-source-path' {$m.sourceManifest='other/green-review-packet.json'}
            'unsupported' {$m.transform='normalize whitespace'}
            'schema' {$m.schemaVersion=2}
            'empty-provenance' {$m.provenance=' '}
            'manifest-extra-field' {$m.extra='x'}
            'view-extra-field' {$v.extra='x'}
            'zero-views' {$m.views=@()}
            'duplicate-views' {$m.views+= $v.Clone()}
            'changed-snapshot' {$raw=[byte[]](66,32,13,10,206,169,32,13,10,13,10)}
            'changed-prefix' {$prefix=[byte[]](81,10)}
            'changed-live' {$live=[byte[]](81,10,65,32,13,10,206,169,32,13,10,13,10)}
            'body-repin' {$live=[byte[]](80,10,66,32,13,10,206,169,32,13,10,13,10)}
            'crlf-repin' {$live=[byte[]](80,10,65,32,10,206,169,32,13,10,13,10)}
            'trailing-repin' {$live=[byte[]](80,10,65,13,10,206,169,32,13,10,13,10)}
            'unicode-repin' {$live=[byte[]](80,10,65,32,13,10,206,168,32,13,10,13,10)}
            'final-blank-repin' {$live=[byte[]](80,10,65,32,13,10,206,169,32,13,10)}
            'snapshot-bom' {$raw=[byte[]](239,187,191)+$raw}
            'snapshot-utf8' {$raw=[byte[]](255,10)}
            'prefix-bom' {$prefix=[byte[]](239,187,191)+$prefix}
            'prefix-utf8' {$prefix=[byte[]](255,10)}
            'live-bom' {$live=[byte[]](239,187,191)+$live}
            'live-utf8' {$live=[byte[]](255,10)}
            'wrong-raw-pin' {$v.rawSha256='0'*64}
            'wrong-raw-size' {$v.rawBytes=12}
            'wrong-prefix-size' {$v.prefixBytes=3}
            'wrong-live-size' {$v.liveBytes=14}
            'wrong-prefix-pin' {$v.prefixSha256='0'*64}
            'wrong-live-pin' {$v.liveSha256='0'*64}
            'live-case' {$v.livePath='live/Repair-report.md'}
            'live-unbound' {$v.livePath='other/repair-report.md'}
            'prefix-case' {$v.prefixPath='Prefix.txt';$reg.PrefixPath=$v.prefixPath}
            'snapshot-case' {$v.rawSnapshotPath='Raw.snapshot';$reg.RawSnapshotPath=$v.rawSnapshotPath}
            'manifest-case' {$reg.Manifest='Metadata.json'}
            'manifest-traversal' {$reg.Manifest='../metadata.json'}
            'snapshot-traversal' {$v.rawSnapshotPath='../raw.snapshot';$reg.RawSnapshotPath=$v.rawSnapshotPath}
            'prefix-traversal' {$v.prefixPath='../prefix.txt';$reg.PrefixPath=$v.prefixPath}
            'live-traversal' {$v.livePath='../repair-report.md';$reg.LivePath=$v.livePath}
            'source-traversal-path' {$reg.SourceRoot='../live';$reg.SourceManifest='../live/green-review-packet.json';$m.sourceManifest=$reg.SourceManifest}
            'manifest-absolute' {$reg.Manifest='C:/metadata.json'}
            'prefix-backslash' {$v.prefixPath='other\prefix.txt';$reg.PrefixPath=$v.prefixPath}
            'same-paths' {$v.prefixPath='raw.snapshot';$reg.PrefixPath=$v.prefixPath}
            'changed-other' {[IO.File]::WriteAllBytes((Join-Path $fr 'live/a01.txt'),[byte[]](49,10))}
        }
        if ($Mutation -match 'repin|bom|utf8') {$v.liveBytes=$live.Length;$v.liveSha256=Get-FixtureSha $live}
        if ($Mutation -match '^snapshot-(bom|utf8)$') {$v.rawBytes=$raw.Length;$v.rawSha256=Get-FixtureSha $raw}
        if ($Mutation -match '^prefix-(bom|utf8)$') {$v.prefixBytes=$prefix.Length;$v.prefixSha256=Get-FixtureSha $prefix}
        [IO.File]::WriteAllBytes((Join-Path $fr 'raw.snapshot'),$raw);[IO.File]::WriteAllBytes((Join-Path $fr 'prefix.txt'),$prefix);[IO.File]::WriteAllBytes((Join-Path $fr 'live/repair-report.md'),$live)
        Write-AgentText (Join-Path $fr 'live/green-review-packet.json') ($source | ConvertTo-Json -Depth 10)
        if ($Mutation -eq 'source-bom') {$bytes=[IO.File]::ReadAllBytes((Join-Path $fr 'live/green-review-packet.json'));[IO.File]::WriteAllBytes((Join-Path $fr 'live/green-review-packet.json'),([byte[]](239,187,191)+$bytes))}
        if ($Mutation -eq 'source-utf8') {[IO.File]::WriteAllBytes((Join-Path $fr 'live/green-review-packet.json'),[byte[]](255,10))}
        $reg.SourceManifestSha256=Get-FixtureSha ([IO.File]::ReadAllBytes((Join-Path $fr 'live/green-review-packet.json')));$m.sourceManifestSha256=$reg.SourceManifestSha256
        if ($Mutation -eq 'wrong-source-pin') {$m.sourceManifestSha256='0'*64}
        if ($Mutation -eq 'wrong-registered-source-pin') {$reg.SourceManifestSha256='0'*64;$m.sourceManifestSha256=$reg.SourceManifestSha256}
        Write-AgentText (Join-Path $fr 'metadata.json') ($m | ConvertTo-Json -Depth 10)
        if ($Mutation -eq 'manifest-bom') {$bytes=[IO.File]::ReadAllBytes((Join-Path $fr 'metadata.json'));[IO.File]::WriteAllBytes((Join-Path $fr 'metadata.json'),([byte[]](239,187,191)+$bytes))}
        if ($Mutation -eq 'manifest-utf8') {[IO.File]::WriteAllBytes((Join-Path $fr 'metadata.json'),[byte[]](255,10))}
        $reg.Sha256=Get-FixtureSha ([IO.File]::ReadAllBytes((Join-Path $fr 'metadata.json')))
        if ($Mutation -eq 'wrong-manifest-pin') {$reg.Sha256='0'*64}
        [pscustomobject]@{Root=$fr;Registration=$reg}
    }
    foreach ($mutation in @('valid','extra-source','missing-source','duplicate-source','duplicate-case-source','source-report-pin','source-report-case','source-unbound','source-traversal','source-self','record-extra','source-extra-field','other-case','wrong-record','source-count','registered-count','wrong-source-path','unsupported','schema','empty-provenance','manifest-extra-field','view-extra-field','zero-views','duplicate-views','changed-snapshot','changed-prefix','changed-live','body-repin','crlf-repin','trailing-repin','unicode-repin','final-blank-repin','snapshot-bom','snapshot-utf8','prefix-bom','prefix-utf8','live-bom','live-utf8','wrong-raw-pin','wrong-raw-size','wrong-prefix-size','wrong-live-size','wrong-prefix-pin','wrong-live-pin','live-case','live-unbound','prefix-case','snapshot-case','manifest-case','manifest-traversal','snapshot-traversal','prefix-traversal','live-traversal','source-traversal-path','manifest-absolute','prefix-backslash','same-paths','changed-other','source-bom','source-utf8','wrong-source-pin','wrong-registered-source-pin','manifest-bom','manifest-utf8','wrong-manifest-pin')) {
        $fixture=New-FavoritesFixture $mutation;$result=Test-FavoritesMetadataRegistrations $fixture.Root @($fixture.Registration)
        Write-Host ("Favorites fixture $mutation -> "+($result.Problems -join '; '))
        Assert-AgentCheck (($result.Problems.Count -eq 0) -eq ($mutation -eq 'valid')) "Favorites metadata contract: $mutation"
        Assert-AgentCheck (($result.Qualification.Count -gt 0) -eq ($mutation -eq 'valid')) "Favorites qualification only on valid contract: $mutation"
    }
    $fixture=New-FavoritesFixture 'valid'
    foreach ($registrations in @(@{items=@()},@{items=@($fixture.Registration,$fixture.Registration)})) {
        $result=Test-FavoritesMetadataRegistrations $fixture.Root $registrations.items
        Assert-AgentCheck ($result.Problems.Count -gt 0 -and $result.Qualification.Count -eq 0) 'Absent/duplicate Favorites registration fails closed'
    }
    if ($env:OS -eq 'Windows_NT') {
        $fixture=New-FavoritesFixture 'valid';$link=Join-Path $scratch ('favorites-link-'+[guid]::NewGuid().ToString('N'));$null=New-Item -ItemType Junction -Path $link -Target $fixture.Root
        $result=Test-FavoritesMetadataRegistrations $link @($fixture.Registration)
        Assert-AgentCheck ($result.Problems -match 'Resolution root is a reparse point' -and $result.Qualification.Count -eq 0) 'Favorites rejects reparse root'
        foreach ($field in @('Manifest','SourceManifest','RawSnapshotPath','PrefixPath','LivePath')) {
            $fixture=New-FavoritesFixture 'valid';$reg=$fixture.Registration
            $junction=Join-Path $fixture.Root 'linked';$null=New-Item -ItemType Junction -Path $junction -Target $fixture.Root
            $m=Read-AgentText (Join-Path $fixture.Root 'metadata.json') | ConvertFrom-Json
            if ($field -in @('SourceManifest','LivePath')) {
                $reg.SourceRoot='linked/live';$reg.SourceManifest='linked/live/green-review-packet.json';$reg.LivePath='linked/live/repair-report.md'
                $source=Read-AgentText (Join-Path $fixture.Root 'live/green-review-packet.json') | ConvertFrom-Json
                foreach ($record in $source.artifacts) {$record.path='linked/'+$record.path}
                Write-AgentText (Join-Path $fixture.Root 'live/green-review-packet.json') ($source | ConvertTo-Json -Depth 10)
                $reg.SourceManifestSha256=Get-FixtureSha ([IO.File]::ReadAllBytes((Join-Path $fixture.Root 'live/green-review-packet.json')))
                $m.sourceManifest=$reg.SourceManifest;$m.sourceManifestSha256=$reg.SourceManifestSha256;$m.sourceReportRecord.path=$reg.LivePath;$m.views[0].livePath=$reg.LivePath
            } else {$reg[$field]='linked/'+$reg[$field];if ($field -ne 'Manifest') {$m.views[0].($field.Substring(0,1).ToLower()+$field.Substring(1))=$reg[$field]}}
            Write-AgentText (Join-Path $fixture.Root 'metadata.json') ($m | ConvertTo-Json -Depth 10);$reg.Sha256=Get-FixtureSha ([IO.File]::ReadAllBytes((Join-Path $fixture.Root 'metadata.json')))
            $result=Test-FavoritesMetadataRegistrations $fixture.Root @($reg)
            Assert-AgentCheck ($result.Problems -match 'Resolution reparse point' -and $result.Qualification.Count -eq 0) "Favorites rejects reparse field: $field"
        }
    }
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
    $harnessRoot=Join-Path $scratch 'harness workspace'
    $null=New-Item -ItemType Directory -Path (Join-Path $harnessRoot 'app') -Force
    $null=New-Item -ItemType Directory -Path (Join-Path $harnessRoot 'fixtures') -Force
    Write-AgentText (Join-Path $harnessRoot 'app/build.gradle.kts') '// hermetic module'
    $init=Join-Path $harnessRoot 'fixtures/DI harness.init.gradle'
    Write-AgentText $init '// hermetic existing init script'
    $base=@(':app:testDebugUnitTest','--tests','ExampleTest','-q')
    $same={ param($actual,$expected) (ConvertTo-Json -Compress -InputObject @($actual)) -ceq (ConvertTo-Json -Compress -InputObject @($expected)) }
    $defaultPlan=Get-AgentTestPlan $harnessRoot ':app' 'ExampleTest' 'unit'
    Assert-AgentCheck (& $same $defaultPlan.Arguments $base) 'Default named-test argument array is unchanged'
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
    $actualPlan=@(& $runner -Module ':app' -Class 'ExampleTest' -Plan) -join "`n"
    $defaultExit=$LASTEXITCODE; $actualPlan=$actualPlan | ConvertFrom-Json
    Assert-AgentCheck ($defaultExit -eq 0 -and (& $same $actualPlan.Arguments $base)) 'Actual runner default -Plan uses unchanged builder without Gradle'
    $workspaceInit=Join-Path $root 'scripts/agent/common.ps1'
    $actualPlan=@(& $runner -Module ':app' -Class 'ExampleTest' -InitScript $workspaceInit -NoConfigurationCache -Plan) -join "`n"
    $planExit=$LASTEXITCODE; $actualPlan=$actualPlan | ConvertFrom-Json
    Assert-AgentCheck ($planExit -eq 0 -and (& $same $actualPlan.Arguments ($base+@('--init-script',$workspaceInit,'--no-configuration-cache')))) 'Actual runner combined -Plan exposes exact bounded invocation without Gradle'
    Assert-AgentCheck ($actualPlan.Arguments -notcontains 'clean' -and $actualPlan.Arguments -notcontains '--refresh-dependencies') 'Harness introduces no clean or cache mutation arguments'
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
    Assert-AgentCheck (@(Test-AgentSkillRouterBudget 'sniper-mode' "---`nname: sniper-mode`ndescription: Router skill.`n---`nShort body.`n").Count -eq 0) 'Compact SKILL.md passes router budget check'
    $overLines = (@(1..501 | ForEach-Object { "line $_" }) -join "`n")
    Assert-AgentCheck (((@(Test-AgentSkillRouterBudget 'bloated-lines' $overLines) -join ' ') -match 'exceeds router line budget')) 'SKILL.md over 500 lines fails router line budget check'
    $overTokens = ('x' * 20004)
    Assert-AgentCheck (((@(Test-AgentSkillRouterBudget 'bloated-tokens' $overTokens) -join ' ') -match 'exceeds router token budget')) 'SKILL.md over 5,000 estimated tokens fails router token budget check'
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
