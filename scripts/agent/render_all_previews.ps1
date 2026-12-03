<# Screens observed CLI layout bounds; never certifies physical touch regions. #>
param([string]$OutputDir='build/previews',[string]$TargetModule=$null,[switch]$SkipRender,[string]$AndroidCli='')
$ErrorActionPreference='Stop'
$utf8=[System.Text.UTF8Encoding]::new($false)
$root=if([IO.Path]::IsPathRooted($OutputDir)){[IO.Path]::GetFullPath($OutputDir)}else{[IO.Path]::GetFullPath((Join-Path (Get-Location).Path $OutputDir))}
$null=New-Item -ItemType Directory -Path $root -Force
$run=Join-Path $root ('run-'+[guid]::NewGuid().ToString('N'))
$null=New-Item -ItemType Directory -Path $run
$items=[Collections.Generic.List[object]]::new()
$errors=[Collections.Generic.List[string]]::new()
$scope=[Collections.Generic.List[object]]::new()
function Test-Number($v){return ($v -is [ValueType] -and $v -isnot [bool] -and -not [double]::IsNaN([double]$v) -and -not [double]::IsInfinity([double]$v))}
function Test-Node($n,$s,[double]$min){
    if($n -isnot [pscustomobject] -or $n.name -isnot [string] -or -not $n.name){throw 'Unsupported component node'}
    foreach($key in $n.PSObject.Properties.Name){if($key -notin @('name','bounds','sourceLocation','children','semantics','modifiers')){throw "Unsupported component field/traversal $key"}}
    $b=$n.bounds
    foreach($k in @('left','top','right','bottom','width','height')){if(-not (Test-Number $b.$k)){throw "Missing/invalid bounds.$k"}}
    if($b.width -lt 0 -or $b.height -lt 0 -or [Math]::Abs($b.right-$b.left-$b.width) -gt 0.01 -or [Math]::Abs($b.bottom-$b.top-$b.height) -gt 0.01){throw 'Inconsistent bounds'}
    $s.nodes++
    $eligible=$false
    if($null -ne $n.semantics){
        if($n.semantics -isnot [pscustomobject]){throw 'Unsupported semantics'}
        foreach($k in $n.semantics.PSObject.Properties.Name){
            if($k -notin @('role','actions','text')){throw "Unsupported semantics field/representation $k"}
            if($n.semantics.$k -isnot [string]){throw "Unsupported semantics.$k"}
        }
        if($null -ne $n.semantics.role -and $n.semantics.role -notin @('Button','RadioButton','Switch','Checkbox')){throw 'Unsupported semantics.role value'}
        if($null -ne $n.semantics.actions -and $n.semantics.actions.Trim() -notin @('','OnClick')){throw 'Unsupported semantics.actions representation'}
        $eligible=($n.semantics.actions -match '(^|[,\s])OnClick($|[,\s])' -or $n.semantics.role -match '^(Button|RadioButton|Switch|Checkbox)$')
    }
    if($eligible){$s.eligible++;$s.evaluated++;if($b.width -lt $min -or $b.height -lt $min){$s.violations++}}
    if($null -ne $n.children){if($n.children -isnot [array]){throw 'Unsupported children traversal'};foreach($child in $n.children){Test-Node $child $s $min}}
}
function Add-Result($png,[string]$fqn){
    $r=[ordered]@{image=$png.FullName;tree=[IO.Path]::ChangeExtension($png.FullName,'.json');expectedFQN=$fqn;observedFQN='';previewId='';render='NOT_RUN';layout='NOT_RUN';nodes=0;eligible=0;evaluated=0;violations=0;reason='';physicalAccessibility='NOT_RUN'}
    try{
        $bytes=[IO.File]::ReadAllBytes($png.FullName)
        if($bytes.Length -lt 8 -or [BitConverter]::ToString($bytes[0..7]) -ne '89-50-4E-47-0D-0A-1A-0A'){throw 'Missing/invalid PNG signature'}
        $r.render=if($SkipRender){'ARCHIVE_PRESENT'}else{'PASS'}
        $t=([IO.File]::ReadAllText([IO.Path]::ChangeExtension($png.FullName,'.json'),$utf8) | ConvertFrom-Json -ErrorAction Stop)
        if($t -isnot [pscustomobject] -or $t.previewId -isnot [string] -or -not $t.previewId -or $t.methodFQN -isnot [string] -or -not $t.methodFQN -or $t.components -isnot [array] -or -not $t.components.Count){throw 'Unsupported CLI tree schema (observed layout v1)'}
        $r.observedFQN=$t.methodFQN;$r.previewId=$t.previewId
        if($fqn -and $t.methodFQN -cne $fqn){throw 'Unrelated FQN metadata'}
        foreach($k in @('densityDpi','width','height')){if(-not (Test-Number $t.$k) -or $t.$k -le 0){throw "Missing/invalid $k"}}
        $s=@{nodes=0;eligible=0;evaluated=0;violations=0}
        foreach($n in $t.components){Test-Node $n $s (48.0*$t.densityDpi/160.0)}
        foreach($k in @('nodes','eligible','evaluated','violations')){$r[$k]=$s[$k]}
        $r.layout=if($s.violations){'FAIL'}elseif($s.eligible){'PASS'}else{'NOT_APPLICABLE'}
        $r.reason=if($s.eligible){'Observed layout bounds only; metadata density; 48dp screen'}else{'Validated observed tree shape; zero eligible role/action controls'}
    }catch{$r.reason=$_.Exception.Message}
    $items.Add([pscustomobject]$r)
}
function Test-HelperReport($file){
    # Archive scopes can contain earlier helper runs. Recognize their manifests,
    # not arbitrary raw JSON named report.json, without treating them as trees.
    if($file.Name -ne 'report.json' -or $file.Directory.Name -notmatch '^run-[a-f0-9]{32}$'){return $false}
    try{
        $j=([IO.File]::ReadAllText($file.FullName,$utf8) | ConvertFrom-Json -ErrorAction Stop)
        return ($j.mode -in @('ARCHIVE_ONLY','CURRENT_RENDER') -and $j.adapter -eq 'observed-cli-layout-v1' -and
            $null -ne $j.sourceScope -and $null -ne $j.invocations -and $null -ne $j.previews -and $null -eq $j.methodFQN)
    }catch{return $false}
}
function Read-RawScope([string]$directory,[string]$fqn,[bool]$archive){
    $raw=@(Get-ChildItem -LiteralPath $directory -Recurse -File)
    $pngs=@($raw | Where-Object {$_.Extension -eq '.png'})
    $trees=@($raw | Where-Object {$_.Extension -eq '.json' -and (-not $archive -or -not (Test-HelperReport $_))})
    if(-not $pngs.Count){$errors.Add("No image in raw scope $directory for $fqn")}
    foreach($png in $pngs){
        if(-not (Test-Path -LiteralPath ([IO.Path]::ChangeExtension($png.FullName,'.json')) -PathType Leaf)){$errors.Add("Missing component tree for image $($png.FullName)")}
        Add-Result $png $fqn
    }
    foreach($tree in $trees){
        $image=[IO.Path]::ChangeExtension($tree.FullName,'.png')
        if(Test-Path -LiteralPath $image -PathType Leaf){continue}
        $observed='';$preview=''
        try{
            $j=([IO.File]::ReadAllText($tree.FullName,$utf8) | ConvertFrom-Json -ErrorAction Stop)
            if($j.methodFQN -is [string]){$observed=$j.methodFQN};if($j.previewId -is [string]){$preview=$j.previewId}
        }catch{}
        $errors.Add("Missing image for component tree $($tree.FullName)")
        $items.Add([pscustomobject]@{image=$image;tree=$tree.FullName;expectedFQN=$fqn;observedFQN=$observed;previewId=$preview;render='NOT_RUN';layout='NOT_RUN';nodes=0;eligible=0;evaluated=0;violations=0;reason='Orphan component tree: expected image is missing';physicalAccessibility='NOT_RUN'})
    }
}
try{
    if($SkipRender){
        Read-RawScope $root '' $true
    }else{
        $command=Get-Command $(if($AndroidCli){$AndroidCli}else{'android'}) -ErrorAction SilentlyContinue
        $cli=if($command -and $command.Source){$command.Source}elseif($command){$command.Name}elseif($AndroidCli){$AndroidCli}else{'C:\Program Files\Android\Android Studio\plugins\android\resources\android-cli\bin\android.exe'}
        if(-not $command -and -not (Test-Path -LiteralPath $cli)){throw 'Android CLI unavailable; render/layout NOT_RUN'}
        $modules=if($TargetModule){@($TargetModule)}else{@(':core:designsystem',':core:ui',':feature:ballistics:impl',':feature:favorites:impl',':feature:hitfactor:impl',':feature:settings:impl',':feature:shottimer:impl',':feature:sniper:impl',':feature:target:impl',':app:androidApp')}
        $i=0
        foreach($module in $modules){
            $module=$module.Trim()
            if($module -notmatch '^\.\?:'){if(-not $module.StartsWith(':')){$module=':'+$module};$module=".?${module}@debug"}
            $output=@(& $cli preview list $module)
            if($LASTEXITCODE -ne 0){throw "Preview discovery exit $LASTEXITCODE"}
            $fqns=@($output | Where-Object {$_ -cmatch '^[a-zA-Z0-9_]+(\.[a-zA-Z0-9_]+)+$'} | Select-Object -Unique)
            if(-not $fqns.Count){throw "No discovered previews for $module; applicability review required"}
            foreach($fqn in $fqns){
                $leaf=Join-Path $run ('render-'+$i);$i++
                $null=New-Item -ItemType Directory -Path $leaf
                $scope.Add([pscustomobject]@{target=$module;fqn=$fqn;output=$leaf})
                $null=& $cli preview render $module "--fqn=$fqn" "--output=$leaf" --component-tree --daemon
                if($LASTEXITCODE -ne 0){throw "Preview render exit $LASTEXITCODE"}
                Read-RawScope $leaf $fqn $false
            }
        }
    }
}catch{$errors.Add($_.Exception.Message)}
if(-not $items.Count){$errors.Add('No preview evidence; applicability review required')}
$gate=if($errors.Count -or @($items | Where-Object {$_.layout -in @('FAIL','NOT_RUN') -or $_.render -eq 'NOT_RUN'}).Count){'FAIL'}else{'PASS'}
$mode=if($SkipRender){'ARCHIVE_ONLY'}else{'CURRENT_RENDER'}
$report=[ordered]@{mode=$mode;sourceScope=$root;currentSourceRendered=(!$SkipRender -and !$errors.Count -and $items.Count -gt 0 -and !@($items | Where-Object {$_.render -ne 'PASS'}).Count);gate=$gate;adapter='observed-cli-layout-v1';physicalAccessibility='NOT_RUN';invocations=@($scope);errors=@($errors);previews=@($items)}
[IO.File]::WriteAllText((Join-Path $run 'report.json'),($report | ConvertTo-Json -Depth 20),$utf8)
$cards=@($items | ForEach-Object {
    $relative=if($_.image.StartsWith($run+[IO.Path]::DirectorySeparatorChar)){$_.image.Substring($run.Length+1)}else{'..'+[IO.Path]::DirectorySeparatorChar+$_.image.Substring($root.Length+1)}
    $src=($relative -split '[/\\]' | ForEach-Object {[Uri]::EscapeDataString($_)}) -join '/'
    '<li><img style="max-width:100%" src="'+$src+'" alt="Preview; inspect visually"/><br>'+[Net.WebUtility]::HtmlEncode($_.image)+'; Render: '+$_.render+'; Layout: '+$_.layout+'; '+[Net.WebUtility]::HtmlEncode($_.reason)+'</li>'
}) -join "`n"
$html="<!doctype html><meta charset='utf-8'><title>Preview evidence</title><h1>$mode preview evidence</h1><p>Gate: $gate. Layout bounds screen only. Physical accessibility: NOT_RUN. Archive inspection does not certify current sources.</p><ul>$cards</ul><pre>"+[Net.WebUtility]::HtmlEncode(($errors -join "`n"))+'</pre>'
[IO.File]::WriteAllText((Join-Path $run 'index.html'),$html,$utf8)
Write-Host "Preview evidence: $run/report.json; gate $gate; physical accessibility NOT_RUN"
if($gate -eq 'FAIL'){exit 1};exit 0
