# Hermetic regressions for observed layout adapter; synthetic metadata is not live schema proof.
$ErrorActionPreference='Stop'
$render=Join-Path $PSScriptRoot 'render_all_previews.ps1'
$coverage=Join-Path $PSScriptRoot 'verify_preview_coverage.ps1'
$scratch=Join-Path ([IO.Path]::GetTempPath()) ('ballisticspec_preview_tests_'+[guid]::NewGuid().ToString('N'))
$null=New-Item -ItemType Directory -Path $scratch
$utf8=[Text.UTF8Encoding]::new($false)
$global:PreviewCase='good';$global:PreviewCalls=[Collections.Generic.List[object]]::new()
$checks=0
function Assert-Preview($ok,$name){$script:checks++;if(-not $ok){throw "FAIL: $name"}}
function Write-Fixture($dir,$case){
    $null=New-Item -ItemType Directory -Path $dir -Force
    $png=Join-Path $dir ('caf'+[char]0xE9+'.png')
    # Real 48x48 RGBA PNG (transparent fixture), not just a PNG-signature mock.
    [IO.File]::WriteAllBytes($png,[Convert]::FromBase64String('iVBORw0KGgoAAAANSUhEUgAAADAAAAAwCAYAAABXAvmHAAAAH0lEQVR4nO3BAQEAAACCIP+vbkhAAQAAAAAAAAAAnRgkMAABbT6bwQAAAABJRU5ErkJggg=='))
    if($case -eq 'missing'){return}
    $node=@{name='Button';bounds=@{left=0;top=0;right=48;bottom=48;width=48;height=48};semantics=@{actions='OnClick';role='Button'}}
    $t=@{previewId='CoveredPreview';methodFQN='fixture.CoveredPreview';densityDpi=160;width=48;height=48;components=@($node)}
    switch($case){
        'small' {$node.bounds.right=47;$node.bounds.width=47}
        'nested-small' {$node.bounds.right=47;$node.bounds.width=47;$t.components=@(@{name='Wrap';bounds=@{left=0;top=0;right=48;bottom=48;width=48;height=48};children=@($node)})}
        'nested' {$t.components=@(@{name='Wrap';bounds=@{left=0;top=0;right=48;bottom=48;width=48;height=48};children=@($node)})}
        'density' {$t.Remove('densityDpi')}
        'bounds' {$node.Remove('bounds')}
        'invalid-bounds' {$node.bounds.width='48'}
        'static' {$node.Remove('semantics')}
        'static-text' {$node.semantics=@{text='Caption'}}
        'semantics-nested' {$node.semantics=@{properties=@{actions='OnClick'}}}
        'semantics-action' {$node.semantics=@{actions='UnknownClickRepresentation'}}
        'semantics-text' {$node.semantics=@{text=@('Caption')}}
        'unsupported' {$t=@{components=@(@{differentChildren=@($node)})}}
        'traversal' {$node.descendants=@($node.Clone())}
        'children' {$node.children=@{child=$node.Clone()}}
        'foreign' {$t.methodFQN='foreign.OtherPreview'}
        'empty' {$t=@{}}
    }
    $json=if($case -eq 'malformed'){'{broken'}else{$t | ConvertTo-Json -Depth 16}
    [IO.File]::WriteAllText([IO.Path]::ChangeExtension($png,'.json'),$json,$utf8)
    if($case -eq 'mixed'){
        $t.previewId='CoveredPreviewSecond'
        [IO.File]::WriteAllText((Join-Path $dir 'missing-image.json'),($t | ConvertTo-Json -Depth 16),$utf8)
    }
}
function android {
    $a=@($args);$global:PreviewCalls.Add($a);$global:LASTEXITCODE=0
    if($global:PreviewCase -eq ('fail-'+$a[1])){$global:LASTEXITCODE=7;return}
    if($a[1] -eq 'list'){if($global:PreviewCase -ne 'no-list'){'fixture.CoveredPreview'};return}
    if($a[1] -eq 'render' -and $global:PreviewCase -ne 'no-image'){
        $dir=($a | Where-Object {$_ -like '--output=*'}).Substring(9)
        Write-Fixture $dir $global:PreviewCase
    }
}
try{
    foreach($case in @('good','nested','static','static-text','small','nested-small','missing','mixed','semantics-nested','semantics-action','semantics-text','malformed','empty','unsupported','traversal','density','bounds','invalid-bounds','children','foreign','no-image','no-list','fail-list','fail-render')){
        $global:PreviewCase=$case
        $out=Join-Path $scratch $case
        # Old/foreign artifacts cannot rescue a fresh empty render.
        Write-Fixture (Join-Path $out 'stale') 'good'
        & $render -TargetModule ':feature:shottimer:impl' -OutputDir $out 6>$null
        $code=$LASTEXITCODE
        $report=Get-ChildItem $out -Recurse -Filter report.json | Get-Content -Raw | ConvertFrom-Json
        $good=$case -in @('good','nested','static','static-text')
        Assert-Preview (($code -eq 0) -eq $good) "$case native gate"
        Assert-Preview (($report.gate -eq 'PASS') -eq $good) "$case report gate"
        Assert-Preview ($report.physicalAccessibility -eq 'NOT_RUN') "$case physical claim"
        if($good){Assert-Preview ($report.previews.Count -eq 1) 'Fresh run excludes old PNG';Assert-Preview ($report.previews[0].nodes -gt 0) 'Validated traversal'}
        if($case -in @('static','static-text')){Assert-Preview ($report.previews[0].layout -eq 'NOT_APPLICABLE' -and $report.previews[0].eligible -eq 0) 'Static applicability distinct from unknown'}
        if($case -like 'semantics-*'){Assert-Preview ($report.previews[0].layout -eq 'NOT_RUN') 'Unsupported semantic representation cannot be static'}
        if($case -eq 'mixed'){
            $orphan=@($report.previews | Where-Object {$_.previewId -eq 'CoveredPreviewSecond'})
            Assert-Preview (-not $report.currentSourceRendered -and $report.previews.Count -eq 2) 'Partial multi-preview render is incomplete'
            Assert-Preview ($orphan.Count -eq 1 -and $orphan[0].render -eq 'NOT_RUN' -and $orphan[0].observedFQN -eq 'fixture.CoveredPreview' -and $orphan[0].expectedFQN -eq 'fixture.CoveredPreview') 'Orphan expected/observed identity retained'
            Assert-Preview (($report.errors -join ' ') -match 'Missing image for component tree') 'Missing second image is explicit'
        }
        if($case -in @('small','nested-small')){Assert-Preview ($report.previews[0].layout -eq 'FAIL' -and $report.previews[0].violations -eq 1) 'Measured violation'}
        if($case -eq 'missing'){Assert-Preview ($report.previews[0].render -eq 'PASS' -and $report.previews[0].layout -eq 'NOT_RUN') 'Rendering survives missing layout evidence'}
        if($case -in @('fail-list','fail-render')){Assert-Preview (($report.errors -join ' ') -match 'exit 7') 'Original native failure remains in report'}
    }
    $global:PreviewCase='good';$global:PreviewCalls.Clear()
    $archive=Join-Path $scratch 'archive';Write-Fixture $archive 'static'
    & $render -SkipRender -OutputDir $archive 6>$null
    $r=Get-ChildItem $archive -Recurse -Filter report.json | Get-Content -Raw | ConvertFrom-Json
    Assert-Preview ($LASTEXITCODE -eq 0 -and $r.mode -eq 'ARCHIVE_ONLY' -and -not $r.currentSourceRendered -and $global:PreviewCalls.Count -eq 0) 'Archive cannot claim fresh rendering'
    $html=Get-ChildItem $archive -Recurse -Filter index.html | Get-Content -Raw -Encoding UTF8
    Assert-Preview ([Net.WebUtility]::HtmlDecode($html).Contains(('caf'+[char]0xE9+'.png'))) 'Unicode report'
    $previous=@(Get-ChildItem $archive -Recurse -Filter report.json | ForEach-Object FullName)
    & $render -SkipRender -OutputDir $archive 6>$null
    $rerun=Get-ChildItem $archive -Recurse -Filter report.json | Where-Object {$_.FullName -notin $previous} | Get-Content -Raw | ConvertFrom-Json
    Assert-Preview ($LASTEXITCODE -eq 0 -and $rerun.previews.Count -eq 1) 'Archive helper manifests are not component trees'
    & $render -SkipRender -OutputDir (Join-Path $scratch 'empty-archive') 6>$null
    Assert-Preview ($LASTEXITCODE -eq 1) 'Empty archive cannot pass'
    & $render -OutputDir (Join-Path $scratch 'absent') -AndroidCli (Join-Path $scratch 'missing-cli') 6>$null
    Assert-Preview ($LASTEXITCODE -eq 1) 'Absent CLI gate fails'
    $global:PreviewCalls.Clear()
    & $render -TargetModule '.?:feature:shottimer:impl@debug' -OutputDir (Join-Path $scratch 'normalized') 6>$null
    Assert-Preview ($global:PreviewCalls[0][2] -ceq '.?:feature:shottimer:impl@debug') 'Normalized build reference'
    $coverageRoot=Join-Path $scratch 'coverage'
    foreach ($sourceRoot in 'core/designsystem/src/main','core/ui/src/main','feature/example/impl/src/main','app/androidApp/src/main') {
        $null=New-Item -ItemType Directory -Force -Path (Join-Path $coverageRoot $sourceRoot)
    }
    $appSource=Join-Path $coverageRoot 'app/androidApp/src/main/Covered.kt'
    [IO.File]::WriteAllText($appSource,"@Composable`nfun Covered() { }`n",$utf8)
    Push-Location $coverageRoot
    try {
        $coverageOutput=@(& $coverage 6>&1) -join "`n"
        Assert-Preview ($LASTEXITCODE -eq 0 -and $coverageOutput -match 'Discovered 1 visual UI composables\.') 'Coverage finds the relocated app in a clean checkout'
    } finally { Pop-Location }
    Write-Host "PASS: $checks preview assertions; hermetic observed-schema fixtures"
}finally{
    Remove-Item Function:android
    Remove-Variable PreviewCase,PreviewCalls -Scope Global
    $resolved=[IO.Path]::GetFullPath($scratch)
    $temp=[IO.Path]::GetFullPath([IO.Path]::GetTempPath()).TrimEnd('\','/')+[IO.Path]::DirectorySeparatorChar
    if(-not $resolved.StartsWith($temp,[StringComparison]::OrdinalIgnoreCase) -or [IO.Path]::GetFileName($resolved) -notmatch '^ballisticspec_preview_tests_[a-f0-9]{32}$'){throw 'Unsafe fixture cleanup'}
    Remove-Item -LiteralPath $resolved -Recurse -Force
}
