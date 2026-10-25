param([Parameter(Mandatory=$true)][ValidateSet('docs','okf','helpers')][string]$Gate,[ValidatePattern('^[a-z-]*$')][string]$Label='')
$ErrorActionPreference='Stop'
$leaf=$PSScriptRoot
$prefix=if($Label){$Label}else{$Gate}
$output=Join-Path $leaf ($prefix+'-direct-exit.json')
if(Test-Path -LiteralPath $output){throw 'Capture already exists'}
$raw=Join-Path ([IO.Path]::GetTempPath()) ('ballistic-final-v2-'+[guid]::NewGuid().ToString('N')+'.raw')
$started=[DateTime]::UtcNow.ToString('o')
$command=switch($Gate){'docs'{'./scripts/agent/verify_docs.ps1'}'okf'{'./scripts/agent/verify_okf.ps1'}'helpers'{'./scripts/agent/test_agent_tools.ps1'}}
& $command *> $raw
$nativeExit=$LASTEXITCODE
$ended=[DateTime]::UtcNow.ToString('o')
# Redirection is closed after the directly invoked script returns. Preserve its
# raw merged PowerShell streams before creating the explicit decoded view.
Add-Type -AssemblyName System.IO.Compression
$archivePath=Join-Path $leaf ($prefix+'-direct-raw.zip')
$archiveStream=[IO.File]::Open($archivePath,[IO.FileMode]::CreateNew)
try {
 $archive=[IO.Compression.ZipArchive]::new($archiveStream,[IO.Compression.ZipArchiveMode]::Create,$true)
 try {$entry=$archive.CreateEntry('merged.raw');$stream=$entry.Open();try{$bytes=[IO.File]::ReadAllBytes($raw);$stream.Write($bytes,0,$bytes.Length)}finally{$stream.Dispose()}}finally{$archive.Dispose()}
}finally{$archiveStream.Dispose()}
$viewPath=Join-Path $leaf ($prefix+'-direct-view.txt')
$reader=[IO.StreamReader]::new($raw,[Text.UTF8Encoding]::new($false,$true),$true)
try{$text=$reader.ReadToEnd();$encoding=$reader.CurrentEncoding.WebName}finally{$reader.Dispose()}
[IO.File]::WriteAllText($viewPath,$text,[Text.UTF8Encoding]::new($false))
$record=[ordered]@{status=$(if($nativeExit -eq 0){'PASS'}else{'FAIL'});native_exit=$nativeExit;started_at=$started;ended_at=$ended;command=('& '+$command);launch_surface='exec_command PowerShell invokes this script, which directly invokes the gate with &, without a child PowerShell process';raw_entry='merged.raw';raw_bytes=$bytes.Length;raw_sha256=(Get-FileHash -LiteralPath $raw -Algorithm SHA256).Hash.ToLowerInvariant();archive_sha256=(Get-FileHash -LiteralPath $archivePath -Algorithm SHA256).Hash.ToLowerInvariant();decoded_encoding=$encoding;view_sha256=(Get-FileHash -LiteralPath $viewPath -Algorithm SHA256).Hash.ToLowerInvariant();qualification='Closed direct PowerShell merged streams; raw ZIP is authority and UTF-8 view is decoded, not raw-byte identical.'}
[IO.File]::WriteAllText($output,($record|ConvertTo-Json -Depth 6)+"`n",[Text.UTF8Encoding]::new($false))
Remove-Item -LiteralPath $raw
Write-Output "$Gate direct $($record.status) $nativeExit"
exit $nativeExit
