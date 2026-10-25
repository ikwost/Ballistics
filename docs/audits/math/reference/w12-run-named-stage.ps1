param([Parameter(Mandatory=$true)][string]$Stage,[Parameter(Mandatory=$true)][string]$Class,[string]$Module)
$ErrorActionPreference='Stop'
$referenceDir=Join-Path $pwd 'docs/audits/math/reference'
$initPath=Join-Path $referenceDir ($Stage+'.init.gradle')
function Write-NewEvidence([string]$Name,[string]$Text) {
    $stream=[IO.File]::Open((Join-Path $referenceDir $Name),[IO.FileMode]::CreateNew)
    $writer=[IO.StreamWriter]::new($stream,[Text.UTF8Encoding]::new($false))
    try { $writer.Write($Text) } finally { $writer.Dispose() }
}
$argsForTest=@{Class=$Class;InitScript=$initPath;NoConfigurationCache=$true;q=$true}
if($Module){$argsForTest.Module=$Module}
$stageStartedUtc=[DateTime]::UtcNow
$output=& ./scripts/agent/run_test.ps1 @argsForTest *>&1
$nativeCode=$LASTEXITCODE
Write-NewEvidence ($Stage+'-helper-output.txt') (($output|ForEach-Object{$_.ToString()}) -join [Environment]::NewLine)
Write-NewEvidence ($Stage+'-exit.json') ((@{native_exit=$nativeCode;class=$Class;module=$Module}|ConvertTo-Json -Compress)+[Environment]::NewLine)
$testModule=if($Class -in @('MovingTargetSpeedDisplayTest','MovingTargetSpeedLargeDisplayTest')){'app'}else{'feature/sniper/impl'}
$package=if($testModule -eq 'app'){'com.eli.ballisticspec.ui.sniper'}else{'com.eli.ballisticspec.feature.sniper.ui'}
$xmlPath=Join-Path $pwd ($testModule+'/build/test-results/testDebugUnitTest/TEST-'+$package+'.'+$Class+'.xml')
if((Test-Path -LiteralPath $xmlPath) -and (Get-Item -LiteralPath $xmlPath).LastWriteTimeUtc -ge $stageStartedUtc) {
    $stream=[IO.File]::Open((Join-Path $referenceDir ($Stage+'.xml')),[IO.FileMode]::CreateNew)
    try {$bytes=[IO.File]::ReadAllBytes($xmlPath);$stream.Write($bytes,0,$bytes.Length)}finally{$stream.Dispose()}
} else { Write-NewEvidence ($Stage+'-xml-unavailable.json') ((@{qualification='No fresh XML from this invocation';started_utc=$stageStartedUtc.ToString('o');path=$xmlPath}|ConvertTo-Json -Compress)+[Environment]::NewLine) }
$output|Select-Object -Last 36
Write-Output "NATIVE_EXIT=$nativeCode"
