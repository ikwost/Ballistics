# Hermetic local-link regressions; no production writes or external targets read.
$ErrorActionPreference='Stop'
. (Join-Path $PSScriptRoot 'common.ps1')
$scratch=Join-Path ([IO.Path]::GetTempPath()) ('ballisticspec_links_'+[guid]::NewGuid().ToString('N'))
$null=New-Item -ItemType Directory -Path $scratch
$checks=0; $failures=[Collections.Generic.List[string]]::new()
function Assert-Link([bool]$Pass,[string]$Name) { $script:checks++; if (-not $Pass) { $script:failures.Add($Name) } }
function Check-Link([string]$Target,[bool]$Valid,[string]$Name) {
    try { $problems=@(Test-DocumentTarget $script:doc $Target $script:fixtureRoot); Assert-Link (($problems.Count -eq 0) -eq $Valid) $Name }
    catch { Assert-Link $false ($Name+': threw '+$_.Exception.Message) }
}
try {
    $fixtureRoot=Join-Path $scratch 'workspace'; $bundle=Join-Path $fixtureRoot 'docs'
    $null=New-Item -ItemType Directory -Path $bundle
    $doc=Join-Path $fixtureRoot 'llms.txt'; Write-AgentText $doc "# Exact Heading`nSecond line`n"
    $targetFile=Join-Path $bundle 'target with spaces.md'; Write-AgentText $targetFile "# Target Heading`nSecond line`n"
    $absolute=$targetFile.Replace('\','/')
    Check-Link $absolute $true 'Observed workspace absolute target resolves'
    Check-Link ($absolute+'#L1') $true 'Absolute line anchor resolves'
    Check-Link ($absolute+'#target-heading') $true 'Absolute heading resolves'
    Check-Link ($absolute+'#L999') $false 'Absolute bad line fails'
    Check-Link ($absolute+'#Target-Heading') $false 'Heading case stays exact'
    Check-Link ($absolute+'#absent') $false 'Absolute absent heading fails'
    Check-Link ($absolute+'#L99999999999999999999999999') $false 'Anchor integer overflow is diagnostic'
    Check-Link ($absolute.Replace('target with spaces.md','missing.md')) $false 'Absolute missing file fails'
    Check-Link ($absolute.Replace('/docs/','/docs/../docs/')) $true 'In-root normalization works'
    foreach ($target in @('docs/target with spaces.md','repo:docs/target with spaces.md','/target with spaces.md','#exact-heading','#L1-L2')) { Check-Link $target $true ('Established target '+$target) }
    foreach ($target in @('https://example.invalid','http://example.invalid','mailto:owner@example.invalid','app://target')) { Check-Link $target $true ('Existing URL '+$target) }
    Check-Link 'file:///target.md' $false 'File URL remains nonportable'
    foreach ($target in @('C:relative.md','FileSystem::C:/target.md','Env:PATH','//server/share/a.md','\\?\C:\a.md','\\.\C:\a.md','docs/target.md:stream','docs/bad%00.md','docs/bad%0A.md','docs/bad%1F.md','docs/bad%ZZ.md',('repo:'+$absolute))) {
        Check-Link $target $false ('Unsafe local target '+$target)
    }
    $outside=Join-Path $scratch 'outside.md';Write-AgentText $outside '# outside'
    $sibling=Join-Path $scratch 'workspace-extra';$null=New-Item -ItemType Directory -Path $sibling
    Write-AgentText (Join-Path $sibling 'outside.md') '# outside'
    foreach ($target in @($outside,(Join-Path $sibling 'outside.md'),($fixtureRoot.Replace('\','/')+'/../outside.md'))) {
        $script:outsideAccesses=0
        & {
            function Test-Path { $script:outsideAccesses++; return $false }
            function Get-Item { $script:outsideAccesses++; throw 'External filesystem probe' }
            function Read-AgentText { $script:outsideAccesses++; throw 'External anchor read' }
            Check-Link ($target.Replace('\','/')+'#L1') $false 'Outside target is diagnostic'
        }
        Assert-Link ($outsideAccesses -eq 0) 'Outside containment precedes existence and reads'
    }
    $markup='[bad](docs/bad%00.md) [valid](<docs/target with spaces.md>) [missing](docs/missing.md)'
    foreach ($extension in @('.md','.txt')) {
        $sample=Join-Path $fixtureRoot ('links'+$extension);Write-AgentText $sample $markup
        $targets=@(Get-MarkdownTargets (Read-AgentText $sample));Assert-Link ($targets.Count -eq 3) ('All targets discovered '+$extension)
        $outcomes=@();foreach ($target in $targets) { try { $outcomes+=,@(Test-DocumentTarget $sample $target $fixtureRoot) } catch { $outcomes+=,@('THREW');Assert-Link $false ('Enumeration threw '+$extension) } }
        Assert-Link ($outcomes.Count -eq 3 -and $outcomes[0].Count -gt 0 -and $outcomes[1].Count -eq 0 -and $outcomes[2].Count -gt 0) ('Malformed diagnostic permits later targets '+$extension)
    }
    Assert-Link (@(Get-ProjectDocuments $fixtureRoot | Where-Object Name -eq 'llms.txt').Count -eq 1) 'llms.txt stays discovered'
    $junction=Join-Path $fixtureRoot 'link';$destination=Join-Path $scratch 'junction-destination'
    $null=Get-AgentRelativePath $scratch ([IO.Path]::GetFullPath($junction));$null=Get-AgentRelativePath $scratch ([IO.Path]::GetFullPath($destination))
    $null=New-Item -ItemType Directory -Path $destination;Write-AgentText (Join-Path $destination 'outside.md') '# outside'
    $linkType = if ($env:OS -eq 'Windows_NT') { 'Junction' } else { 'SymbolicLink' }
    $null=New-Item -ItemType $linkType -Path $junction -Target $destination
    try { Check-Link ((Join-Path $junction 'outside.md')+'#outside') $false 'In-root junction cannot read outside-root anchor' }
    finally {
        $null=Get-AgentRelativePath $scratch ([IO.Path]::GetFullPath($junction))
        if (Test-Path -LiteralPath $junction) { (Get-Item -LiteralPath $junction -Force).Delete() }
    }
} catch { $failures.Add('Unexpected fixture setup: '+$_) }
finally {
    $relative=Get-AgentRelativePath ([IO.Path]::GetTempPath()) $scratch
    if ($relative -notmatch '^ballisticspec_links_[a-f0-9]+$') { throw 'Unsafe fixture cleanup' }
    Remove-Item -LiteralPath $scratch -Recurse -Force
}
foreach ($failure in $failures) { Write-Host "FAIL: $failure" }
if ($failures.Count) { Write-Host "$($failures.Count) failures across $checks resolver assertions";exit 1 }
Write-Host "PASS: $checks resolver assertions; hermetic scratch only."
exit 0
