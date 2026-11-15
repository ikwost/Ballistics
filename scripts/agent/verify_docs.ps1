param([string]$Root = [System.IO.Path]::GetFullPath((Join-Path $PSScriptRoot '../..')))
$ErrorActionPreference = 'Stop'
. (Join-Path $PSScriptRoot 'common.ps1')
$errors = [System.Collections.Generic.List[string]]::new()
$manifest = $script:AgentDocManifest
$gaussianMetadataResult=Test-GaussianMetadataRegistrations $Root $manifest.GaussianMetadataViews
foreach ($problem in $gaussianMetadataResult.Problems) { $errors.Add($problem) }
$rawDiffResult=Test-WindRawDiffRegistrations $Root $manifest.WindRawDiffViews
foreach ($problem in $rawDiffResult.Problems) { $errors.Add($problem) }
$sourceContextResult=Test-DocumentSourceContexts $Root $manifest.DocumentSourceContexts
foreach ($problem in $sourceContextResult.Problems) { $errors.Add($problem) }
$frozenIndexResult=Test-FrozenDiscoveryIndexRegistrations $Root $manifest.FrozenDiscoveryIndexViews
foreach ($problem in $frozenIndexResult.Problems) { $errors.Add($problem) }
$h04MetadataResult=Test-H04MetadataRegistrations $Root $manifest.H04MetadataViews
foreach ($problem in $h04MetadataResult.Problems) { $errors.Add($problem) }
$favoritesMetadataResult=Test-FavoritesMetadataRegistrations $Root $manifest.FavoritesMetadataViews
foreach ($problem in $favoritesMetadataResult.Problems) { $errors.Add($problem) }
$metadataResult=Test-NativeMetadataRegistrations $Root $manifest.NativeMetadataViews $manifest.NativeLogResolutions
foreach ($problem in $metadataResult.Problems) { $errors.Add($problem) }
$metadataQualification=$metadataResult.Qualification
foreach ($registration in $manifest.NativeLogResolutions) {
    foreach ($problem in @(Test-NativeLogResolution $Root $registration $metadataQualification)) { $errors.Add($problem) }
}
$documents = @(Get-ProjectDocuments $Root)
$helperFiles = @(Get-ChildItem -LiteralPath (Join-Path $Root 'scripts/agent') -File | Where-Object { $_.Extension -in @('.ps1','.psd1') })
foreach ($helper in $helperFiles) {
    foreach ($problem in @(Test-TextHygiene $helper.FullName)) { $errors.Add("$($helper.Name) : $problem") }
    $tokens=$null; $parseErrors=$null
    $null=[System.Management.Automation.Language.Parser]::ParseFile($helper.FullName,[ref]$tokens,[ref]$parseErrors)
    foreach ($problem in @($parseErrors)) { $errors.Add("$($helper.Name) : PowerShell syntax: $($problem.Message)") }
}
$sourceFiles = @()
foreach ($dir in @('app','core','feature')) { $sourceFiles += @(Get-AgentFiles (Join-Path $Root $dir) @('.kt')) }
$resourceMap = Get-ResourceMap (Join-Path $Root 'core/common/src/main/res/values/strings.xml')
$linkCount = 0; $resourceCount = 0; $testCount = 0
foreach ($doc in $documents) {
    $relative = Get-AgentRelativePath $Root $doc.FullName
    $body = $null
    foreach ($problem in @(Test-TextHygiene $doc.FullName ([ref]$body))) { $errors.Add("$relative : $problem") }
    if ($null -eq $body) { continue }
    $activeBody = Remove-MarkdownFencedContent $body
    foreach ($target in @(Get-MarkdownTargets $body | Sort-Object -Unique)) {
        foreach ($problem in @(Test-DocumentTarget $doc.FullName $target $Root $sourceContextResult.Qualification)) { $errors.Add("$relative : $problem") }
        $linkCount++
    }
    # Explicit resource references are checked in every document, not only err_*.
    foreach ($match in [regex]::Matches($activeBody, '(?:R\.string\.|resource_ref:\s*["\x27]?)([a-z][a-z0-9_]*)')) {
        $key = $match.Groups[1].Value
        if (-not $resourceMap.ContainsKey($key)) { $errors.Add("$relative : missing resource $key") }
        $resourceCount++
    }
    foreach ($match in [regex]::Matches(($activeBody -replace '\\+','/'), 'scripts/agent/[a-zA-Z0-9_-]+\.ps1')) {
        if (-not (Test-Path -LiteralPath (Join-Path $Root $match.Value))) { $errors.Add("$relative : missing helper $($match.Value)") }
    }
    if ($relative -match '^docs/architecture/ADR-') {
        foreach ($match in [regex]::Matches($body, '-Class\s+["\x27]([\w.]+)["\x27]')) {
            $class = $match.Groups[1].Value; $short = ($class -split '\.')[-1]
            if (-not @($sourceFiles | Where-Object { $_.BaseName -eq $short -and $_.FullName -match '[/\\]src[/\\](test|androidTest)[/\\]' }).Count) {
                $errors.Add("$relative : missing test class $class")
            }
            $testCount++
        }
    }
}
$actualSkills = @(Get-ChildItem (Join-Path $Root '.agents/skills') -Directory | Where-Object { Test-Path (Join-Path $_.FullName 'SKILL.md') } | ForEach-Object Name)
$actualRoles = @(Get-ChildItem (Join-Path $Root '.agents/subagents') -Filter '*.md' | ForEach-Object BaseName)
foreach ($difference in @(Compare-Object @($manifest.Skills | Sort-Object) @($actualSkills | Sort-Object))) { $errors.Add("Skill registry mismatch: $($difference.InputObject) $($difference.SideIndicator)") }
foreach ($difference in @(Compare-Object @($manifest.Roles | Sort-Object) @($actualRoles | Sort-Object))) { $errors.Add("Role registry mismatch: $($difference.InputObject) $($difference.SideIndicator)") }
foreach ($role in $actualRoles) {
    $body = Read-AgentText (Join-Path $Root ".agents/subagents/$role.md")
    if ($body -notmatch "(?m)^role_id: $([regex]::Escape($role))\s*$") { $errors.Add("$role : role_id does not match filename") }
    $skillLine = [regex]::Match($body, '(?m)^project_skills:\s*(.+)$')
    if (-not $skillLine.Success) { $errors.Add("$role : missing project_skills") }
    else {
        foreach ($skill in ($skillLine.Groups[1].Value -split ',')) {
            if ($skill.Trim() -notin $manifest.Skills) { $errors.Add("$role : unknown project skill $skill") }
        }
    }
}
foreach ($adapter in @('AGENTS.md','GEMINI.md','CLAUDE.md','.github/copilot-instructions.md')) {
    $body = Read-AgentText (Join-Path $Root $adapter)
    $listed = @([regex]::Matches($body, '\.agents/subagents/([\w-]+)\.md') | ForEach-Object { $_.Groups[1].Value } | Sort-Object -Unique)
    foreach ($difference in @(Compare-Object @($manifest.Roles | Sort-Object) $listed)) { $errors.Add("$adapter : role registry mismatch $($difference.InputObject)") }
}
foreach ($skill in $manifest.Skills) {
    $path = Join-Path $Root ".agents/skills/$skill/SKILL.md"; $body = Read-AgentText $path
    if ($body -notmatch '(?s)^---\r?\n.*?\r?\n---') { $errors.Add("$skill : missing frontmatter") }
    if ($body -notmatch "(?m)^name: $([regex]::Escape($skill))\s*$" -or $body -notmatch '(?m)^description:\s*\S+') { $errors.Add("$skill : invalid name/description") }
    foreach ($problem in @(Test-AgentSkillRouterBudget $skill $body)) { $errors.Add($problem) }
}
$settings = Read-AgentText (Join-Path $Root 'settings.gradle.kts')
$llms = Read-AgentText (Join-Path $Root 'llms.txt')
$modules = @([regex]::Matches($settings, 'include\("(:[^"]+)"\)') | ForEach-Object { $_.Groups[1].Value } | Sort-Object -Unique)
$documented = @([regex]::Matches($llms, ':app\b|:core:[a-z]+\b|:feature:[a-z]+:(?:api|impl)\b') | ForEach-Object Value | Sort-Object -Unique)
foreach ($difference in @(Compare-Object $modules $documented)) { $errors.Add("Module registry mismatch: $($difference.InputObject)") }
$agents = Read-AgentText (Join-Path $Root 'AGENTS.md')
$build = Read-AgentText (Join-Path $Root 'app/build.gradle.kts')
$androidManifest = Read-AgentText (Join-Path $Root 'app/src/main/AndroidManifest.xml')
$filePaths = Read-AgentText (Join-Path $Root 'core/common/src/main/res/xml/file_paths.xml')
$nav = Read-AgentText (Join-Path $Root 'app/src/main/java/com/eli/ballisticspec/ui/navigation/AppScreenNavigation.kt')
foreach ($problem in @(Test-AgentAppRegistry $agents $build $androidManifest $filePaths $nav)) { $errors.Add($problem) }
Write-Host "Docs: $($documents.Count); references: $linkCount; explicit resources: $resourceCount; referenced test files: $testCount; modules: $($modules.Count); roles: $($actualRoles.Count)"
foreach ($problem in $errors) { Write-Host "FAIL: $problem" }
if ($errors.Count) { Write-Host "Documentation checks failed: $($errors.Count)"; exit 1 }
& (Join-Path $PSScriptRoot 'verify_okf.ps1') -Root $Root
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
& (Join-Path $PSScriptRoot 'verify_html_selectors.ps1') -Root $Root -PlanSelectors
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
Write-Host 'PASS: local documentation structure and references. Application tests, remote links and numerical behavior were not executed.'
exit 0
