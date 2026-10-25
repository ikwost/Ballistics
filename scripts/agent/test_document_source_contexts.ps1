# Hermetic source-context contract/link regressions; no application execution.
$ErrorActionPreference='Stop'
. (Join-Path $PSScriptRoot 'common.ps1')
$root=Get-AgentRoot
$scratch=Join-Path ([IO.Path]::GetTempPath()) ('ballisticspec_contexts_'+[guid]::NewGuid().ToString('N'))
$null=New-Item -ItemType Directory -Path $scratch
$checks=0;$failures=[Collections.Generic.List[string]]::new()
function Assert-Context([bool]$Condition,[string]$Name) {
    $script:checks++;if(-not $Condition){$script:failures.Add($Name)}
}
function Get-ContextPin([string]$FixtureRoot,[string]$Relative) {
    $b=[IO.File]::ReadAllBytes((Join-Path $FixtureRoot $Relative))
    @{path=$Relative;bytes=$b.Length;sha256=(Get-NativeResolutionSha $b)}
}
function Publish-Context($F) {
    Write-AgentText (Join-Path $F.Root $F.Registration.Manifest) ($F.Manifest|ConvertTo-Json -Depth 30)
    $F.Registration.Sha256=(Get-ContextPin $F.Root $F.Registration.Manifest).sha256
}
function Update-ContextContainer($F) {
    Write-AgentText (Join-Path $F.Root $F.Manifest.sourceContainer.path) ($F.Container|ConvertTo-Json -Depth 30)
    $F.Manifest.sourceContainer=Get-ContextPin $F.Root $F.Manifest.sourceContainer.path
    Write-AgentText (Join-Path $F.Root $F.Manifest.sourceSidecar.path) ($F.Manifest.sourceContainer.sha256+"  packet-manifest.json`n")
    $F.Manifest.sourceSidecar=Get-ContextPin $F.Root $F.Manifest.sourceSidecar.path
    Publish-Context $F
}
function New-ContextFixture {
    $fixtureRoot=Join-Path $scratch ([guid]::NewGuid().ToString('N'))
    $supp='docs/audits/math/reference/source-context-resolution-v1'
    $source='docs/audits/math/reference/u06-saved-image-discard-reg-v1'
    $null=New-Item -ItemType Directory -Path (Join-Path $fixtureRoot $supp),(Join-Path $fixtureRoot $source)
    $m=ConvertFrom-FrozenIndexJson ([IO.File]::ReadAllBytes((Join-Path $root ($supp+'/source-context-manifest.json'))))
    $c=ConvertFrom-FrozenIndexJson ([IO.File]::ReadAllBytes((Join-Path $root $m.sourceContainer.path)))
    Write-AgentText (Join-Path $fixtureRoot $m.snapshot.path) "# Snapshot Only`n[link](target.md#target-anchor)`n[missing](missing.md)`n"
    Write-AgentText (Join-Path $fixtureRoot $m.originalLogicalPath) "# Logical Only`n"
    Write-AgentText (Join-Path $fixtureRoot 'docs/audits/math/reference/target.md') "# Target Anchor`n"
    Write-AgentText (Join-Path $fixtureRoot 'docs/bundle.md') "# Bundle`n"
    Write-AgentText (Join-Path $fixtureRoot 'README.md') "# Repo`n"
    $m.snapshot=Get-ContextPin $fixtureRoot $m.snapshot.path
    $m.sourceRecord=$m.snapshot
    $record=@($c.files|Where-Object {$_.path -ceq $m.snapshot.path})[0]
    $record.bytes=$m.snapshot.bytes;$record.sha256=$m.snapshot.sha256
    $f=@{Root=$fixtureRoot;Manifest=$m;Container=$c;Registration=@{Manifest=($supp+'/source-context-manifest.json');Sha256=('0'*64)}}
    Update-ContextContainer $f
    $f
}
function Assert-ContextRejected($F,[string]$Name,$Registrations=$null) {
    if($null -eq $Registrations){$Registrations=@($F.Registration)}
    $r=Test-DocumentSourceContexts $F.Root $Registrations
    Assert-Context ($r.Problems.Count -gt 0 -and $r.Qualification.Count -eq 0) $Name
}
try {
    $f=New-ContextFixture
    $r=Test-DocumentSourceContexts $f.Root @($f.Registration)
    Assert-Context ($r.Problems.Count -eq 0 -and $r.Qualification.Count -eq 1) 'Valid exactly-one registration; other old entries need not exist live'
    $doc=Join-Path $f.Root $f.Manifest.snapshot.path
    $absoluteTarget=(Join-Path $f.Root 'README.md')+'#repo'
    foreach($case in @(
        @('target.md#target-anchor',$true),@('target.md#snapshot-only',$false),@('missing.md',$false),
        @('#snapshot-only',$true),@('#logical-only',$false),@('#L2',$true),@('#L999',$false),
        @('repo:README.md#repo',$true),@('/bundle.md#bundle',$true),@('https://example.invalid',$true),
        @('mailto:owner@example.invalid',$true),@('app://target',$true),@('file:///target.md',$false),
        @($absoluteTarget,$true))) {
        $p=@(Test-DocumentTarget $doc $case[0] $f.Root $r.Qualification)
        Assert-Context (($p.Count -eq 0) -eq $case[1]) ('Qualified link '+$case[0])
    }
    foreach($name in @('unregistered.txt','unregistered.md','llms.txt')) {
        $p=Join-Path $f.Root ('docs/audits/math/reference/u06-saved-image-discard-reg-v1/'+$name)
        Write-AgentText $p '[link](target.md)'
        Assert-Context (@(Test-DocumentTarget $p 'target.md' $f.Root $r.Qualification).Count -gt 0) ('No inferred context '+$name)
    }
    Assert-Context (@(Test-DocumentTarget $doc 'target.md' $f.Root).Count -gt 0) 'Unqualified historical TXT keeps its physical base'
    $markup=Read-AgentText $doc;$targets=@(Get-MarkdownTargets $markup)
    Assert-Context ($targets.Count -eq 2) 'Snapshot links remain enumerated including missing target'
    foreach($case in @('none','duplicate','extra-field','registration-type','registration-hash','registration-case','registration-traversal','registration-absolute','registration-provider')) {
        $f=New-ContextFixture;$regs=@($f.Registration)
        switch($case) {
            'none' {$regs=@()}
            'duplicate' {$regs=@($f.Registration,$f.Registration)}
            'extra-field' {$f.Registration.Extra=1}
            'registration-type' {$f.Registration.Sha256=1}
            'registration-hash' {$f.Registration.Sha256=('0'*64)}
            'registration-case' {$f.Registration.Manifest=$f.Registration.Manifest.ToUpperInvariant()}
            'registration-traversal' {$f.Registration.Manifest='../source-context-manifest.json'}
            'registration-absolute' {$f.Registration.Manifest=(Join-Path $f.Root $f.Registration.Manifest)}
            'registration-provider' {$f.Registration.Manifest='Env:PATH'}
        }
        Assert-ContextRejected $f $case $regs
    }
    foreach($case in @('schema','schema-type','unknown-field','logical-path','logical-case','contract','snapshot-type','snapshot-hash','snapshot-size','snapshot-path','snapshot-case','snapshot-traversal','container-path','container-hash','container-size','sidecar-hash','sidecar-size','record-hash','record-size','record-extra','provenance-type')) {
        $f=New-ContextFixture;$m=$f.Manifest
        switch($case) {
            'schema' {$m.schemaVersion=2}
            'schema-type' {$m.schemaVersion='1'}
            'unknown-field' {$m|Add-Member NoteProperty extra 1}
            'logical-path' {$m.originalLogicalPath='docs/README.md'}
            'logical-case' {$m.originalLogicalPath=$m.originalLogicalPath.ToUpperInvariant()}
            'contract' {$m.sourceContract='other-contract'}
            'snapshot-type' {$m.snapshot.bytes='4686'}
            'snapshot-hash' {$m.snapshot.sha256=('0'*64)}
            'snapshot-size' {$m.snapshot.bytes++}
            'snapshot-path' {$m.snapshot.path='docs/other.txt'}
            'snapshot-case' {$m.snapshot.path=$m.snapshot.path.ToUpperInvariant()}
            'snapshot-traversal' {$m.snapshot.path='../snapshot.txt'}
            'container-path' {$m.sourceContainer.path='docs/other.json'}
            'container-hash' {$m.sourceContainer.sha256=('0'*64)}
            'container-size' {$m.sourceContainer.bytes++}
            'sidecar-hash' {$m.sourceSidecar.sha256=('0'*64)}
            'sidecar-size' {$m.sourceSidecar.bytes++}
            'record-hash' {$m.sourceRecord=@{path=$m.snapshot.path;bytes=$m.snapshot.bytes;sha256=('0'*64)}}
            'record-size' {$m.sourceRecord=@{path=$m.snapshot.path;bytes=1;sha256=$m.snapshot.sha256}}
            'record-extra' {$m.sourceRecord=@{path=$m.snapshot.path;bytes=$m.snapshot.bytes;sha256=$m.snapshot.sha256;extra=1}}
            'provenance-type' {$m.provenance=1}
        }
        Publish-Context $f;Assert-ContextRejected $f $case
    }
    foreach($case in @('container-contract','container-extra','container-count','entry-missing','entry-duplicate','entry-case','entry-size','entry-type','entry-hash','entry-extra','entry-traversal','external-duplicate','external-unsafe','exclusions')) {
        $f=New-ContextFixture;$c=$f.Container;$i=0
        for($j=0;$j -lt $c.files.Count;$j++){if($c.files[$j].path -ceq $f.Manifest.snapshot.path){$i=$j}}
        switch($case) {
            'container-contract' {$c.contract='other-contract'}
            'container-extra' {$c|Add-Member NoteProperty extra 1}
            'container-count' {$c.files=@($c.files[0])}
            'entry-missing' {$c.files[$i].path=$c.files[$i].path.Replace('historical-reference-index.md.txt','different.txt')}
            'entry-duplicate' {$c.files[0]=$c.files[$i]}
            'entry-case' {$c.files[$i].path=$c.files[$i].path.ToUpperInvariant()}
            'entry-size' {$c.files[$i].bytes++}
            'entry-type' {$c.files[$i].bytes='1'}
            'entry-hash' {$c.files[$i].sha256=('0'*64)}
            'entry-extra' {$c.files[$i]|Add-Member NoteProperty extra 1}
            'entry-traversal' {$c.files[0].path='docs/../bad.txt'}
            'external-duplicate' {$c.external_at_freeze[1]=$c.external_at_freeze[0]}
            'external-unsafe' {$c.external_at_freeze[0].path='Env:PATH'}
            'exclusions' {$c.exclusions=@('unexpected','packet-sha256.txt')}
        }
        Update-ContextContainer $f;Assert-ContextRejected $f $case
    }
    foreach($case in @('snapshot-tamper','snapshot-missing','container-tamper','container-missing','sidecar-tamper','sidecar-repinned-wrong','duplicate-json')) {
        $f=New-ContextFixture
        switch($case) {
            'snapshot-tamper' {Write-AgentText (Join-Path $f.Root $f.Manifest.snapshot.path) 'changed'}
            'snapshot-missing' {Remove-Item -LiteralPath (Join-Path $f.Root $f.Manifest.snapshot.path)}
            'container-tamper' {Write-AgentText (Join-Path $f.Root $f.Manifest.sourceContainer.path) '{}'}
            'container-missing' {Remove-Item -LiteralPath (Join-Path $f.Root $f.Manifest.sourceContainer.path)}
            'sidecar-tamper' {Write-AgentText (Join-Path $f.Root $f.Manifest.sourceSidecar.path) 'changed'}
            'sidecar-repinned-wrong' {Write-AgentText (Join-Path $f.Root $f.Manifest.sourceSidecar.path) 'changed';$f.Manifest.sourceSidecar=Get-ContextPin $f.Root $f.Manifest.sourceSidecar.path;Publish-Context $f}
            'duplicate-json' {$p=Join-Path $f.Root $f.Registration.Manifest;$s=Read-AgentText $p;Write-AgentText $p ($s -replace '"schemaVersion":\s*1','"schemaVersion":1,"schemaVersion":1');$f.Registration.Sha256=(Get-ContextPin $f.Root $f.Registration.Manifest).sha256}
        }
        Assert-ContextRejected $f $case
    }
    # Hygiene remains an independent gate even when a deliberately repinned fixture
    # qualifies; source context is not a waiver for BOM/UTF8/control diagnostics.
    $f=New-ContextFixture;$p=Join-Path $f.Root $f.Manifest.snapshot.path
    Write-AgentText $p ("# Snapshot Only`n"+[char]1)
    $f.Manifest.snapshot=Get-ContextPin $f.Root $f.Manifest.snapshot.path;$f.Manifest.sourceRecord=$f.Manifest.snapshot
    foreach($row in $f.Container.files){if($row.path -ceq $f.Manifest.snapshot.path){$row.bytes=$f.Manifest.snapshot.bytes;$row.sha256=$f.Manifest.snapshot.sha256}}
    Update-ContextContainer $f;$r=Test-DocumentSourceContexts $f.Root @($f.Registration)
    Assert-Context ($r.Qualification.Count -eq 1 -and @(Test-TextHygiene $p).Count -gt 0) 'Qualification cannot suppress snapshot control-character hygiene'
    foreach($case in @('BOM','invalid-UTF8')) {
        $f=New-ContextFixture;$p=Join-Path $f.Root $f.Manifest.snapshot.path
        $bytes=if($case -eq 'BOM'){[byte[]](239,187,191,35,32,65)}else{[byte[]](195,40)}
        [IO.File]::WriteAllBytes($p,$bytes)
        $f.Manifest.snapshot=Get-ContextPin $f.Root $f.Manifest.snapshot.path;$f.Manifest.sourceRecord=$f.Manifest.snapshot
        foreach($row in $f.Container.files){if($row.path -ceq $f.Manifest.snapshot.path){$row.bytes=$f.Manifest.snapshot.bytes;$row.sha256=$f.Manifest.snapshot.sha256}}
        Update-ContextContainer $f
        Assert-ContextRejected $f ('Repinned snapshot '+$case)
        Assert-Context (@(Test-TextHygiene $p).Count -gt 0) ('Ordinary snapshot hygiene '+$case)
    }
    foreach($case in @('root','manifest','snapshot','container','logical')) {
        $f=New-ContextFixture
        $relative=switch($case){'root'{''};'manifest'{$f.Registration.Manifest};'snapshot'{$f.Manifest.snapshot.path};'container'{$f.Manifest.sourceContainer.path};'logical'{$f.Manifest.originalLogicalPath}}
        $link=if($relative){Join-Path $f.Root (Split-Path $relative -Parent)}else{$f.Root}
        $destination=$link+'_original'
        $null=Get-AgentRelativePath $scratch ([IO.Path]::GetFullPath($link))
        $null=Get-AgentRelativePath $scratch ([IO.Path]::GetFullPath($destination))
        Move-Item -LiteralPath $link -Destination $destination
        $null=New-Item -ItemType Junction -Path $link -Target $destination
        try{Assert-ContextRejected $f ('reparse-'+$case)}finally{(Get-Item -LiteralPath $link).Delete()}
    }
    # The live repaired gate must still call the ordinary resolver for all38 targets.
    $registrations=(Import-PowerShellDataFile (Join-Path $PSScriptRoot 'documentation.psd1')).DocumentSourceContexts
    $r=Test-DocumentSourceContexts $root $registrations
    Assert-Context ($r.Problems.Count -eq 0 -and $r.Qualification.Count -eq 1) 'Live source context validates'
    $live=Join-Path $root 'docs/audits/math/reference/u06-saved-image-discard-reg-v1/historical-reference-index.md.txt'
    $targets=@(Get-MarkdownTargets (Read-AgentText $live)|Sort-Object -Unique)
    $bad=0;foreach($t in $targets){$bad+=@(Test-DocumentTarget $live $t $root $r.Qualification).Count}
    Assert-Context ($targets.Count -eq 38 -and $bad -eq 0) 'All38 live snapshot links checked at qualified original parent'
} catch {$failures.Add('Unexpected fixture error: '+$_)}
finally {
    $relative=Get-AgentRelativePath ([IO.Path]::GetTempPath()) $scratch
    if($relative -notmatch '^ballisticspec_contexts_[a-f0-9]+$'){throw 'Unsafe context fixture cleanup'}
    Remove-Item -LiteralPath $scratch -Recurse -Force
}
foreach($failure in $failures){Write-Host "FAIL: $failure"}
if($failures.Count){Write-Host "$($failures.Count) failures across $checks source-context assertions";exit 1}
Write-Host "PASS: $checks source-context assertions; hermetic scratch plus read-only38 live links."
exit 0
