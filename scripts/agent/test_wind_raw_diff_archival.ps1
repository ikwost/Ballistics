# Hermetic raw-diff archive regressions. No extraction or native execution.
$ErrorActionPreference='Stop'
. (Join-Path $PSScriptRoot 'common.ps1')
$root=Get-AgentRoot;$checks=0;$failures=[Collections.Generic.List[string]]::new()
$scratch=Join-Path ([IO.Path]::GetTempPath()) ('ballisticspec_rawdiff_'+[guid]::NewGuid().ToString('N'))
$null=New-Item -ItemType Directory -Path $scratch
$supp='docs/audits/math/reference/wind-raw-diff-archival-v1'
function Assert-Raw([bool]$Condition,[string]$Name){$script:checks++;if(-not $Condition){$script:failures.Add($Name)}}
function Raw-Pin($F,[string]$Path){$b=[IO.File]::ReadAllBytes((Join-Path $F.Root $Path));@{path=$Path;bytes=$b.Length;sha256=(Get-NativeResolutionSha $b)}}
function Publish-Raw($F){Write-AgentText (Join-Path $F.Root $F.Reg.Manifest) ($F.M|ConvertTo-Json -Depth 30);$F.Reg.Sha256=(Raw-Pin $F $F.Reg.Manifest).sha256}
function New-RawFixture {
 $f=@{Root=(Join-Path $scratch ([guid]::NewGuid().ToString('N')));Reg=@{Manifest=($supp+'/raw-diff-manifest.json');Sha256=('0'*64)}}
 $f.M=ConvertFrom-FrozenIndexJson ([IO.File]::ReadAllBytes((Join-Path $root $f.Reg.Manifest)))
 $source=ConvertFrom-FrozenIndexJson ([IO.File]::ReadAllBytes((Join-Path $root $f.M.sourceContainer.path)))
 foreach($record in $source.records){$p=Join-Path $f.Root $record.path;$null=New-Item -ItemType Directory -Path (Split-Path $p) -Force;[IO.File]::WriteAllBytes($p,[byte[]]@())}
 foreach($pin in @($f.M.sourceContainer,$f.M.sourceSidecar,$f.M.archive)+@($f.M.views|ForEach-Object {$_.view})){
  $p=Join-Path $f.Root $pin.path;$null=New-Item -ItemType Directory -Path (Split-Path $p) -Force;[IO.File]::Copy((Join-Path $root $pin.path),$p,$true)
 }
 Publish-Raw $f;$f
}
function Reject-Raw($F,[string]$Name,$Regs=$null){if($null -eq $Regs){$Regs=@($F.Reg)};$r=Test-WindRawDiffRegistrations $F.Root $Regs;Assert-Raw ($r.Problems.Count -gt 0 -and $r.Qualification.Count -eq 0) $Name}
function Rewrite-RawZip($F,[string]$Case){
 $path=Join-Path $F.Root $F.M.archive.path
 $stream=[IO.File]::OpenRead($path);$z=[IO.Compression.ZipArchive]::new($stream,[IO.Compression.ZipArchiveMode]::Read);$payloads=@()
 try{foreach($e in $z.Entries){$s=$e.Open();$mem=[IO.MemoryStream]::new();try{$s.CopyTo($mem);$payloads+=,@{name=$e.FullName;data=$mem.ToArray();attrs=$e.ExternalAttributes}}finally{$s.Dispose();$mem.Dispose()}}}finally{$z.Dispose();$stream.Dispose()}
 switch($Case){
  'missing'{$payloads=@($payloads[0])}
  'extra'{$payloads+=,@{name='extra.diff';data=[byte[]]@(1);attrs=0}}
  'duplicate'{$payloads[1].name=$payloads[0].name}
  'case'{$payloads[1].name=$payloads[1].name.ToUpperInvariant()}
  'wrong'{$payloads[1].name='other.diff'}
  'traversal'{$payloads[1].name='../outside.diff'}
  'absolute'{$payloads[1].name='/outside.diff'}
  'provider'{$payloads[1].name='FileSystem::outside.diff'}
  'symlink'{$payloads[1].attrs=([int]40960 -shl 16)}
  'directory'{$payloads[1].attrs=16}
  'reparse'{$payloads[1].attrs=1024}
  'fifo'{$payloads[1].attrs=([int]4096 -shl 16)}
  'bytes'{$payloads[1].data[100]=$payloads[1].data[100] -bxor 1}
  'final'{$payloads[1].data=$payloads[1].data[0..($payloads[1].data.Length-2)]}
  'trailing'{$payloads[1].data+=[byte]32}
  'crlf'{$idx=[Array]::IndexOf($payloads[1].data,[byte]10);if($idx -lt 0){throw 'Expected LF in frozen diff'};$payloads[1].data[$idx]=13}
 }
 $stream=[IO.File]::Open($path,[IO.FileMode]::Create);$z=[IO.Compression.ZipArchive]::new($stream,[IO.Compression.ZipArchiveMode]::Create)
 try{foreach($payload in $payloads){$e=$z.CreateEntry($payload.name);$e.ExternalAttributes=$payload.attrs;$s=$e.Open();try{$s.Write($payload.data,0,$payload.data.Length)}finally{$s.Dispose()}}}finally{$z.Dispose();$stream.Dispose()}
 $F.M.archive=Raw-Pin $F $F.M.archive.path
 # Archive hash is separately pinned; repin only the archive to reach inventory/payload checks.
 Publish-Raw $F
}
try {
 $registry=Import-PowerShellDataFile (Join-Path $PSScriptRoot 'documentation.psd1')
 $r=Test-WindRawDiffRegistrations $root $registry.WindRawDiffViews
 Assert-Raw ($r.Problems.Count -eq 0 -and $r.Qualification.Count -eq 2) 'Live exact collection has two raw ZIP aliases'
 $f=New-RawFixture;$r=Test-WindRawDiffRegistrations $f.Root @($f.Reg)
 Assert-Raw ($r.Problems.Count -eq 0 -and $r.Qualification.Count -eq 2) 'Fixture retains no assumption about other live source bytes'
 foreach($case in @('none','duplicate','field','hash','type','case','traversal','provider','absolute')){
  $f=New-RawFixture;$regs=@($f.Reg)
  switch($case){'none'{$regs=@()}'duplicate'{$regs=@($f.Reg,$f.Reg)}'field'{$f.Reg.Extra=1}'hash'{$f.Reg.Sha256='0'*64}'type'{$f.Reg.Sha256=7}'case'{$f.Reg.Manifest=$f.Reg.Manifest.ToUpperInvariant()}'traversal'{$f.Reg.Manifest='../x'}'provider'{$f.Reg.Manifest='FileSystem::x'}'absolute'{$f.Reg.Manifest='C:/x'}}
  Reject-Raw $f ('Registration '+$case) $regs
 }
 foreach($case in @('schema','transform','extra','missing','duplicate','viewfield','viewtype','rawtype','entry','entrycase','rawpath','viewpath','rawhash','rawsize','archivehash','archivesize','sourcehash','sourcesize','sidecarhash','sidecarsize','viewhash','viewsize')){
  $f=New-RawFixture
  switch($case){
   'schema'{$f.M.schemaVersion=2}'transform'{$f.M.transform='other'}'extra'{$f.M.views+=,$f.M.views[0]}'missing'{$f.M.views=@($f.M.views[0])}'duplicate'{$f.M.views[1]=$f.M.views[0]}
   'viewfield'{$f.M.views[1]|Add-Member Extra 1}'viewtype'{$f.M.views[1].view.bytes='1'}'rawtype'{$f.M.views[1].raw.sha256=7}
   'entry'{$f.M.views[1].entry=$f.M.views[0].entry}'entrycase'{$f.M.views[1].entry=$f.M.views[1].entry.ToUpperInvariant()}
   'rawpath'{$f.M.views[1].raw.path='../x'}'viewpath'{$f.M.views[1].view.path=$f.M.views[0].view.path}
   'rawhash'{$f.M.views[1].raw.sha256='0'*64}'rawsize'{$f.M.views[1].raw.bytes++}
   'archivehash'{$f.M.archive.sha256='0'*64}'archivesize'{$f.M.archive.bytes++}
   'sourcehash'{$f.M.sourceContainer.sha256='0'*64}'sourcesize'{$f.M.sourceContainer.bytes++}
   'sidecarhash'{$f.M.sourceSidecar.sha256='0'*64}'sidecarsize'{$f.M.sourceSidecar.bytes++}
   'viewhash'{$f.M.views[1].view.sha256='0'*64}'viewsize'{$f.M.views[1].view.bytes++}
  };Publish-Raw $f;Reject-Raw $f ('Manifest '+$case)
 }
 foreach($case in @('wrong-template','nonascii','bom','invalid-utf8','control','link')){
  $f=New-RawFixture;$v=$f.M.views[1];$path=Join-Path $f.Root $v.view.path;$b=[IO.File]::ReadAllBytes($path)
  switch($case){'wrong-template'{$b[0]=88}'nonascii'{$b+=[byte[]]@(194,169)}'bom'{$b=[byte[]]@(239,187,191)+$b}'invalid-utf8'{$b+=[byte]255}'control'{$b+=[byte]1}'link'{$b+=[Text.Encoding]::ASCII.GetBytes('[bad](absent.md)')}}
  [IO.File]::WriteAllBytes($path,$b);$v.view=Raw-Pin $f $v.view.path;Publish-Raw $f;Reject-Raw $f ('Repinned view '+$case)
  if($case -in @('bom','invalid-utf8','control')){Assert-Raw (@(Test-TextHygiene $path).Count -gt 0) ('Ordinary hygiene active '+$case)}
  if($case -eq 'link'){Assert-Raw (@(Get-MarkdownTargets (Read-AgentText $path)).Count -eq 1 -and @(Test-DocumentTarget $path 'absent.md' $f.Root).Count -gt 0) 'Ordinary pointer links remain active'}
 }
 foreach($case in @('missing','extra','duplicate','case','wrong','traversal','absolute','provider','symlink','directory','reparse','fifo','bytes','final','trailing','crlf')){
  $f=New-RawFixture;Rewrite-RawZip $f $case;Reject-Raw $f ('Repinned ZIP '+$case)
 }
 foreach($case in @('schema','fields','count','duplicate-record','recordtype','sourceentry','sidecar','duplicate-json')){
  $f=New-RawFixture;$path=Join-Path $f.Root $f.M.sourceContainer.path;$c=ConvertFrom-FrozenIndexJson ([IO.File]::ReadAllBytes($path))
  switch($case){'schema'{$c.schema='bad'}'fields'{$c|Add-Member extra 1}'count'{$c.records=@($c.records[0])}'duplicate-record'{$c.records[1]=$c.records[0]}'recordtype'{$c.records[0].bytes='0'}'sourceentry'{$c.records[0].path='../bad'}}
  Write-AgentText $path ($c|ConvertTo-Json -Depth 20)
  if($case -eq 'duplicate-json'){Write-AgentText $path '{"schema":1,"schema":2}'}
  $f.M.sourceContainer=Raw-Pin $f $f.M.sourceContainer.path
  Write-AgentText (Join-Path $f.Root $f.M.sourceSidecar.path) ($f.M.sourceContainer.sha256+"  review-manifest.json`n")
  if($case -eq 'sidecar'){Write-AgentText (Join-Path $f.Root $f.M.sourceSidecar.path) ('0'*87)}
  $f.M.sourceSidecar=Raw-Pin $f $f.M.sourceSidecar.path;Publish-Raw $f;Reject-Raw $f ('Original source '+$case)
 }
 $f=New-RawFixture;$path=Join-Path $f.Root $f.Reg.Manifest
 Write-AgentText $path ((Read-AgentText $path).Replace('"schemaVersion":  1','"schemaVersion": 1, "schemaVersion": 1'))
 # Host-independent duplicate key fixture.
 Write-AgentText $path '{"schemaVersion":1,"schemaVersion":1}';$f.Reg.Sha256=(Raw-Pin $f $f.Reg.Manifest).sha256;Reject-Raw $f 'Supplement duplicate JSON key'
 $f=New-RawFixture;$path=Split-Path (Join-Path $f.Root $f.M.archive.path);$original=Join-Path $scratch 'reparse-supplement'
 foreach($candidate in @($path,$original)){if(-not ([IO.Path]::GetFullPath($candidate)).StartsWith(([IO.Path]::GetFullPath($scratch)+'\'),[StringComparison]::OrdinalIgnoreCase)){throw 'Unsafe fixture move'}}
 [IO.Directory]::Move($path,$original)
 $junction=$path;$null=New-Item -ItemType Junction -Path $junction -Target $original
 try{Reject-Raw $f 'Reparse ancestor rejected'}finally{[IO.Directory]::Delete($junction);$junction=$null}
 $outside=Join-Path $scratch 'ordinary.txt';Write-AgentText $outside ('[bad](missing.md)'+[char]1)
 Assert-Raw (@(Test-TextHygiene $outside).Count -gt 0 -and @(Test-DocumentTarget $outside 'missing.md' $scratch).Count -gt 0) 'Ordinary text outside pointers keeps hygiene and references'
 if($failures.Count){$failures|ForEach-Object {Write-Output ('FAIL: '+$_)};Write-Output "$($failures.Count) failures across $checks raw-diff checks";exit 1}
 Write-Output "PASS: $checks raw-diff archival checks";exit 0
} finally {
 $resolved=[IO.Path]::GetFullPath($scratch);$allowed=[IO.Path]::GetFullPath([IO.Path]::GetTempPath()).TrimEnd('\')+'\ballisticspec_rawdiff_'
 if(-not $resolved.StartsWith($allowed,[StringComparison]::OrdinalIgnoreCase)){throw 'Unsafe test cleanup target'}
 if(Test-Path -LiteralPath $resolved){Remove-Item -LiteralPath $resolved -Recurse -Force}
}
