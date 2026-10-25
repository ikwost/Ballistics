# Hermetic Gaussian metadata identity/reconstruction regressions; no native app execution.
$ErrorActionPreference='Stop'
. (Join-Path $PSScriptRoot 'common.ps1')
Add-Type -AssemblyName System.IO.Compression
$root=Get-AgentRoot;$checks=0;$failures=[Collections.Generic.List[string]]::new()
$scratch=Join-Path ([IO.Path]::GetTempPath()) ('ballisticspec_gaussian_metadata_'+[guid]::NewGuid().ToString('N'))
$null=New-Item -ItemType Directory -Path $scratch
$supp='docs/audits/math/reference/gaussian-sources-metadata-v1'
function Assert-Gaussian([bool]$Condition,[string]$Name){$script:checks++;if(-not $Condition){$script:failures.Add($Name)}}
function Gaussian-Pin($F,[string]$Path){$b=[IO.File]::ReadAllBytes((Join-Path $F.Root $Path));@{path=$Path;bytes=$b.Length;sha256=(Get-NativeResolutionSha $b)}}
function Publish-Gaussian($F){Write-AgentText (Join-Path $F.Root $F.Reg.Manifest) ($F.M|ConvertTo-Json -Depth 30);$F.Reg.Sha256=(Gaussian-Pin $F $F.Reg.Manifest).sha256}
function New-GaussianFixture {
    $f=@{Root=(Join-Path $scratch ([guid]::NewGuid().ToString('N')));Reg=@{Manifest=($supp+'/metadata-view-manifest.json');Sha256=('0'*64)}}
    $f.M=ConvertFrom-FrozenIndexJson ([IO.File]::ReadAllBytes((Join-Path $root $f.Reg.Manifest)))
    $source=ConvertFrom-FrozenIndexJson ([IO.File]::ReadAllBytes((Join-Path $root $f.M.sourceContainer.path)))
    foreach($path in @($source.records.path)+@($f.M.sourceContainer.path,$f.M.sourceSidecar.path,$f.M.archive.path)){
        $p=Join-Path $f.Root $path;$null=New-Item -ItemType Directory -Path (Split-Path $p) -Force
        [IO.File]::Copy((Join-Path $root $path),$p,$true)
    }
    Publish-Gaussian $f;$f
}
function Reject-Gaussian($F,[string]$Name,$Regs=$null){
    if($null -eq $Regs){$Regs=@($F.Reg)}
    $r=Test-GaussianMetadataRegistrations $F.Root $Regs
    Assert-Gaussian ($r.Problems.Count -gt 0 -and $r.Qualification.Count -eq 0) $Name
}
function Rewrite-GaussianZip($F,[string]$Case){
    $path=Join-Path $F.Root $F.M.archive.path
    $stream=[IO.File]::OpenRead($path);$z=[IO.Compression.ZipArchive]::new($stream,[IO.Compression.ZipArchiveMode]::Read);$payloads=@()
    try{foreach($e in $z.Entries){$s=$e.Open();$mem=[IO.MemoryStream]::new();try{$s.CopyTo($mem);$payloads+=,@{name=$e.FullName;data=$mem.ToArray();attrs=$e.ExternalAttributes}}finally{$s.Dispose();$mem.Dispose()}}}finally{$z.Dispose();$stream.Dispose()}
    switch($Case){
        'missing'{$payloads=@($payloads[0])}
        'extra'{$payloads+=,@{name='extra.md';data=[byte[]]@(1);attrs=0}}
        'duplicate'{$payloads[1].name=$payloads[0].name}
        'case'{$payloads[1].name=$payloads[1].name.ToUpperInvariant()}
        'swapped'{$name=$payloads[0].name;$payloads[0].name=$payloads[1].name;$payloads[1].name=$name}
        'traversal'{$payloads[1].name='../outside.md'}
        'absolute'{$payloads[1].name='/outside.md'}
        'provider'{$payloads[1].name='FileSystem::outside.md'}
        'symlink'{$payloads[1].attrs=([int]40960 -shl 16)}
        'directory'{$payloads[1].attrs=16}
        'reparse'{$payloads[1].attrs=1024}
        'fifo'{$payloads[1].attrs=([int]4096 -shl 16)}
        'bytes'{$payloads[1].data[100]=$payloads[1].data[100] -bxor 1}
        'final'{$payloads[1].data=$payloads[1].data[0..($payloads[1].data.Length-2)]}
        'trailing'{$payloads[1].data+=[byte]32}
        'crlf'{$idx=[Array]::IndexOf($payloads[1].data,[byte]10);$payloads[1].data[$idx]=13}
    }
    $stream=[IO.File]::Open($path,[IO.FileMode]::Create);$z=[IO.Compression.ZipArchive]::new($stream,[IO.Compression.ZipArchiveMode]::Create)
    try{foreach($payload in $payloads){$e=$z.CreateEntry($payload.name);$e.ExternalAttributes=$payload.attrs;$s=$e.Open();try{$s.Write($payload.data,0,$payload.data.Length)}finally{$s.Dispose()}}}finally{$z.Dispose();$stream.Dispose()}
    $F.M.archive=Gaussian-Pin $F $F.M.archive.path;Publish-Gaussian $F
}
try {
    $registry=Import-PowerShellDataFile (Join-Path $PSScriptRoot 'documentation.psd1')
    $r=Test-GaussianMetadataRegistrations $root $registry.GaussianMetadataViews
    Assert-Gaussian ($r.Problems.Count -eq 0 -and $r.Qualification.Count -eq 2) ('Live two-document reconstruction: '+($r.Problems -join ', '))
    $f=New-GaussianFixture;$r=Test-GaussianMetadataRegistrations $f.Root @($f.Reg)
    Assert-Gaussian ($r.Problems.Count -eq 0 -and $r.Qualification.Count -eq 2) 'Complete isolated reconstruction and 53 retained originals'
    foreach($case in @('none','duplicate','field','hash','type','case','traversal','provider','absolute')){
        $f=New-GaussianFixture;$regs=@($f.Reg)
        switch($case){'none'{$regs=@()}'duplicate'{$regs=@($f.Reg,$f.Reg)}'field'{$f.Reg.Extra=1}'hash'{$f.Reg.Sha256='0'*64}'type'{$f.Reg.Sha256=7}'case'{$f.Reg.Manifest=$f.Reg.Manifest.ToUpperInvariant()}'traversal'{$f.Reg.Manifest='../x'}'provider'{$f.Reg.Manifest='FileSystem::x'}'absolute'{$f.Reg.Manifest='C:/x'}}
        Reject-Gaussian $f ('Registration '+$case) $regs
    }
    foreach($case in @('schema','schema-type','transform','provenance','fields','missing','extra','duplicate','rowfields','offset','offset-type','entry','entrycase','originalpath','currentpath','rawhash','rawsize','currenthash','currentsize','archivehash','archivesize','archivepath','sourcehash','sourcesize','sourcepath','sidecarhash','sidecarsize','sidecarpath')){
        $f=New-GaussianFixture
        switch($case){
            'schema'{$f.M.schemaVersion=2}'schema-type'{$f.M.schemaVersion='1'}'transform'{$f.M.transform='prefix'}'provenance'{$f.M.provenance=' '}'fields'{$f.M|Add-Member Extra 1}
            'missing'{$f.M.views=@($f.M.views[0])}'extra'{$f.M.views+=,$f.M.views[0]}'duplicate'{$f.M.views[1]=$f.M.views[0]}'rowfields'{$f.M.views[1]|Add-Member Extra 1}
            'offset'{$f.M.views[1].offset++}'offset-type'{$f.M.views[1].offset='272'}'entry'{$f.M.views[1].entry=$f.M.views[0].entry}'entrycase'{$f.M.views[1].entry=$f.M.views[1].entry.ToUpperInvariant()}
            'originalpath'{$f.M.views[1].original.path='../x'}'currentpath'{$f.M.views[1].current.path=$f.M.views[0].current.path}
            'rawhash'{$f.M.views[1].original.sha256='0'*64}'rawsize'{$f.M.views[1].original.bytes++}'currenthash'{$f.M.views[1].current.sha256='0'*64}'currentsize'{$f.M.views[1].current.bytes++}
            'archivehash'{$f.M.archive.sha256='0'*64}'archivesize'{$f.M.archive.bytes++}'archivepath'{$f.M.archive.path='../bad.zip'}
            'sourcehash'{$f.M.sourceContainer.sha256='0'*64}'sourcesize'{$f.M.sourceContainer.bytes++}'sourcepath'{$f.M.sourceContainer.path='../source.json'}
            'sidecarhash'{$f.M.sourceSidecar.sha256='0'*64}'sidecarsize'{$f.M.sourceSidecar.bytes++}'sidecarpath'{$f.M.sourceSidecar.path='../sidecar'}
        }
        Publish-Gaussian $f;Reject-Gaussian $f ('Manifest '+$case)
    }
    foreach($case in @('missing-sources','altered-sources','duplicate-sources','second-frontmatter','body','crlf','trailing','final','bom','invalid-utf8','control','link')){
        $f=New-GaussianFixture;$v=$f.M.views[1];$path=Join-Path $f.Root $v.current.path;$b=[IO.File]::ReadAllBytes($path)
        $text=[Text.Encoding]::UTF8.GetString($b);$block=Get-GaussianMetadataSources 'report.md'
        switch($case){
            'missing-sources'{$b=[Text.Encoding]::UTF8.GetBytes($text.Replace($block,''))}
            'altered-sources'{$b=[Text.Encoding]::UTF8.GetBytes($text.Replace('resource: protocol.md','resource: report.md'))}
            'duplicate-sources'{$b=[Text.Encoding]::UTF8.GetBytes($text.Replace($block,$block+$block))}
            'second-frontmatter'{$b=[Text.Encoding]::UTF8.GetBytes("---`nsources: []`n---`n"+$text)}
            'body'{$b[$b.Length-10]=$b[$b.Length-10] -bxor 1}
            'crlf'{$b=[Text.Encoding]::UTF8.GetBytes($text.Replace("`n","`r`n"))}
            'trailing'{$b+=[byte]32}'final'{$b=$b[0..($b.Length-2)]}
            'bom'{$b=[byte[]]@(239,187,191)+$b}'invalid-utf8'{$b+=[byte]255}'control'{$b+=[byte]1}
            'link'{$b+=[Text.Encoding]::ASCII.GetBytes('[bad](absent.md)')}
        }
        [IO.File]::WriteAllBytes($path,$b);$v.current=Gaussian-Pin $f $v.current.path;Publish-Gaussian $f
        Reject-Gaussian $f ('Repinned second live row '+$case+' yields no first-row alias')
        if($case -in @('bom','invalid-utf8','control')){Assert-Gaussian (@(Test-TextHygiene $path).Count -gt 0) ('Ordinary live hygiene '+$case)}
        if($case -eq 'link'){Assert-Gaussian (@(Test-DocumentTarget $path 'absent.md' $f.Root).Count -gt 0) 'Ordinary live links remain checked'}
    }
    foreach($case in @('missing','extra','duplicate','case','swapped','traversal','absolute','provider','symlink','directory','reparse','fifo','bytes','final','trailing','crlf')){
        $f=New-GaussianFixture;Rewrite-GaussianZip $f $case;Reject-Gaussian $f ('Repinned original ZIP '+$case)
    }
    foreach($case in @('schema','fields','count','duplicate-record','recordtype','sourceentry','sidecar','duplicate-json')){
        $f=New-GaussianFixture;$path=Join-Path $f.Root $f.M.sourceContainer.path;$c=ConvertFrom-FrozenIndexJson ([IO.File]::ReadAllBytes($path))
        switch($case){'schema'{$c.schema='bad'}'fields'{$c|Add-Member Extra 1}'count'{$c.records=@($c.records[0])}'duplicate-record'{$c.records[1]=$c.records[0]}'recordtype'{$c.records[0].bytes='0'}'sourceentry'{$c.records[0].path='../bad'}}
        Write-AgentText $path ($c|ConvertTo-Json -Depth 20)
        if($case -eq 'duplicate-json'){Write-AgentText $path '{"schema":1,"schema":2}'}
        $f.M.sourceContainer=Gaussian-Pin $f $f.M.sourceContainer.path
        Write-AgentText (Join-Path $f.Root $f.M.sourceSidecar.path) ($f.M.sourceContainer.sha256+"  review-manifest.json`n")
        if($case -eq 'sidecar'){Write-AgentText (Join-Path $f.Root $f.M.sourceSidecar.path) ('0'*87)}
        $f.M.sourceSidecar=Gaussian-Pin $f $f.M.sourceSidecar.path;Publish-Gaussian $f;Reject-Gaussian $f ('Original container '+$case)
    }
    foreach($which in @('first','last','index')){
        $f=New-GaussianFixture;$c=ConvertFrom-FrozenIndexJson ([IO.File]::ReadAllBytes((Join-Path $f.Root $f.M.sourceContainer.path)))
        $retained=@($c.records|Where-Object {$_.path -cnotin $f.M.views.original.path})
        $record=switch($which){'first'{$retained[0]}'last'{$retained[-1]}'index'{$retained|Where-Object {$_.path.EndsWith('/index.md')}}}
        [IO.File]::AppendAllText((Join-Path $f.Root $record.path),'changed',[Text.UTF8Encoding]::new($false))
        Reject-Gaussian $f ('Changed retained '+$which)
    }
    foreach($body in @('{"schemaVersion":1,"schemaVersion":1}','{"schemaVersion":1,"SCHEMAVERSION":1}','{"schemaVersion":1,"schema\u0056ersion":1}')){
        $f=New-GaussianFixture;$path=Join-Path $f.Root $f.Reg.Manifest
        Write-AgentText $path $body;$f.Reg.Sha256=(Gaussian-Pin $f $f.Reg.Manifest).sha256;Reject-Gaussian $f 'Supplement duplicate JSON key rejected'
    }
    $f=New-GaussianFixture;$path=Split-Path (Join-Path $f.Root $f.M.archive.path);$original=Join-Path $scratch 'reparse-supplement'
    foreach($candidate in @($path,$original)){if(-not ([IO.Path]::GetFullPath($candidate)).StartsWith(([IO.Path]::GetFullPath($scratch)+'\'),[StringComparison]::OrdinalIgnoreCase)){throw 'Unsafe fixture move'}}
    [IO.Directory]::Move($path,$original);$junction=$path
    $null=New-Item -ItemType Junction -Path $junction -Target $original
    try{Reject-Gaussian $f 'Reparse supplement ancestor rejected'}finally{[IO.Directory]::Delete($junction);$junction=$null}
    $ordinary=Join-Path $scratch 'ordinary.md';Write-AgentText $ordinary ('[bad](missing.md)'+[char]1)
    Assert-Gaussian (@(Test-TextHygiene $ordinary).Count -gt 0 -and @(Test-DocumentTarget $ordinary 'missing.md' $scratch).Count -gt 0) 'Ordinary unregistered document checks remain active'
    if($failures.Count){$failures|ForEach-Object {Write-Output ('FAIL: '+$_)};Write-Output "$($failures.Count) failures across $checks Gaussian metadata checks";exit 1}
    Write-Output "PASS: $checks Gaussian metadata checks";exit 0
} catch {
    Write-Output ('Fixture exception: '+($_|Out-String));throw
} finally {
    $resolved=[IO.Path]::GetFullPath($scratch);$allowed=[IO.Path]::GetFullPath([IO.Path]::GetTempPath()).TrimEnd('\')+'\ballisticspec_gaussian_metadata_'
    if(-not $resolved.StartsWith($allowed,[StringComparison]::OrdinalIgnoreCase)){throw 'Unsafe test cleanup target'}
    if(Test-Path -LiteralPath $resolved){Remove-Item -LiteralPath $resolved -Recurse -Force}
}
