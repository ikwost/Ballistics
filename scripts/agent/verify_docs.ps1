param([string]$Root = [System.IO.Path]::GetFullPath((Join-Path $PSScriptRoot '../..')))
$ErrorActionPreference = 'Stop'
. (Join-Path $PSScriptRoot 'common.ps1')
$errors = [System.Collections.Generic.List[string]]::new()
$manifest = $script:AgentDocManifest
$documents = @(Get-ProjectDocuments $Root)
$helperFiles = @(Get-ChildItem -LiteralPath (Join-Path $Root 'scripts/agent') -File | Where-Object { $_.Extension -in @('.ps1','.psd1') })
foreach ($helper in $helperFiles) {
    foreach ($problem in @(Test-TextHygiene $helper.FullName)) { $errors.Add("$($helper.Name) : $problem") }
    $tokens=$null; $parseErrors=$null
    $null=[System.Management.Automation.Language.Parser]::ParseFile($helper.FullName,[ref]$tokens,[ref]$parseErrors)
    foreach ($problem in @($parseErrors)) { $errors.Add("$($helper.Name) : PowerShell syntax: $($problem.Message)") }
}
$testFiles = Get-AgentTestFileIndex $Root
$resourceMap = Get-ResourceMap (Join-Path $Root 'core/common/src/main/res/values/strings.xml')
$linkCount = 0; $resourceCount = 0; $testCount = 0
foreach ($doc in $documents) {
    $relative = Get-AgentRelativePath $Root $doc.FullName
    $body = $null
    foreach ($problem in @(Test-TextHygiene $doc.FullName ([ref]$body))) { $errors.Add("$relative : $problem") }
    if ($null -eq $body) { continue }
    $activeBody = Remove-MarkdownFencedContent $body
    foreach ($target in @(Get-MarkdownTargets $body | Sort-Object -Unique)) {
        foreach ($problem in @(Test-DocumentTarget $doc.FullName $target $Root)) { $errors.Add("$relative : $problem") }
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
            $matchesClass = @($testFiles[$short] | Where-Object {
                if ($null -eq $_) { return $false }
                $package = [regex]::Match((Read-AgentText $_.File.FullName), '(?m)^\s*package\s+([\w.]+)')
                $class -eq $short -or ($package.Success -and "$($package.Groups[1].Value).$short" -eq $class)
            })
            if (-not $matchesClass.Count) {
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
$actualNativeAgentsDir = Join-Path $Root '.agents/agents'
$actualNativeAgents = if (Test-Path -LiteralPath $actualNativeAgentsDir -PathType Container) { @(Get-ChildItem -LiteralPath $actualNativeAgentsDir -Filter '*.md' -File | ForEach-Object BaseName | Sort-Object) } else { @() }
$expectedNativeAgents = @($manifest.NativeAgents | Where-Object { $_ } | Sort-Object)
if ($expectedNativeAgents.Count -eq 0 -and $actualNativeAgents.Count -gt 0) {
    foreach ($extra in $actualNativeAgents) { $errors.Add("Native agent registry mismatch: $extra =>") }
} elseif ($actualNativeAgents.Count -eq 0 -and $expectedNativeAgents.Count -gt 0) {
    foreach ($missing in $expectedNativeAgents) { $errors.Add("Native agent registry mismatch: $missing <=") }
} elseif ($expectedNativeAgents.Count -gt 0 -or $actualNativeAgents.Count -gt 0) {
    foreach ($difference in @(Compare-Object $expectedNativeAgents $actualNativeAgents)) { $errors.Add("Native agent registry mismatch: $($difference.InputObject) $($difference.SideIndicator)") }
}
foreach ($nativeAgent in $actualNativeAgents) {
    $nativePath = Join-Path $actualNativeAgentsDir "$nativeAgent.md"
    if (Test-Path -LiteralPath $nativePath -PathType Leaf) {
        foreach ($problem in @(Test-AgentNativeDefinition $nativeAgent (Read-AgentText $nativePath))) { $errors.Add($problem) }
    }
}
foreach ($skill in $manifest.Skills) {
    $path = Join-Path $Root ".agents/skills/$skill/SKILL.md"; $body = Read-AgentText $path
    if ($body -notmatch '(?s)^---\r?\n.*?\r?\n---') { $errors.Add("$skill : missing frontmatter") }
    if ($body -notmatch "(?m)^name: $([regex]::Escape($skill))\s*$" -or $body -notmatch '(?m)^description:\s*\S+') { $errors.Add("$skill : invalid name/description") }
    foreach ($problem in @(Test-AgentSkillRouterBudget $skill $body)) { $errors.Add($problem) }
}
$settings = Read-AgentText (Join-Path $Root 'settings.gradle.kts')
$llms = Read-AgentText (Join-Path $Root 'llms.txt')
$modules = @(Get-AgentGradleModuleNames $settings | Sort-Object -Unique)
$documented = @([regex]::Matches($llms, '\x60(:(?:app(?::[\w-]+)*|shared|(?:core|feature)(?::[\w-]+)+))\x60') | ForEach-Object { $_.Groups[1].Value } | Sort-Object -Unique)
foreach ($difference in @(Compare-Object $modules $documented)) { $errors.Add("Module registry mismatch: $($difference.InputObject)") }
$agents = Read-AgentText (Join-Path $Root 'AGENTS.md')
$agentsMaxBytes = if ($manifest.ContainsKey('AgentsMdMaxBytes')) { [int]$manifest.AgentsMdMaxBytes } else { 22000 }
foreach ($problem in @(Test-AgentsMdByteBudget $agents $agentsMaxBytes)) { $errors.Add($problem) }
$build = Read-AgentText (Join-Path $Root 'app/androidApp/build.gradle.kts')
$androidManifest = Read-AgentText (Join-Path $Root 'app/androidApp/src/main/AndroidManifest.xml')
$filePaths = Read-AgentText (Join-Path $Root 'core/common/src/main/res/xml/file_paths.xml')
$nav = Read-AgentText (Join-Path $Root 'app/androidApp/src/main/java/com/eli/ballisticspec/ui/navigation/AppScreenNavigation.kt')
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
