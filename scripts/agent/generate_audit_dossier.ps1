param([string]$Output, [string]$Root=[System.IO.Path]::GetFullPath((Join-Path $PSScriptRoot '../..')))
$ErrorActionPreference='Stop'
. (Join-Path $PSScriptRoot 'common.ps1')
try {
    if (-not $Output) { $Output=Join-Path $Root 'BALLISTICSPEC_AUDIT_DOSSIER.md' }
    $Output=$ExecutionContext.SessionState.Path.GetUnresolvedProviderPathFromPSPath($Output)
    if (Test-Path -LiteralPath $Output) { throw 'Choose a new output path; existing evidence is preserved' }
    $documents=@(Get-ProjectDocuments $Root | Where-Object { $_.FullName -ne $Output })
    $appBuildPath=Join-Path $Root 'app/androidApp/build.gradle.kts'
    if (-not (Test-Path -LiteralPath $appBuildPath -PathType Leaf)) { $appBuildPath=Join-Path $Root 'app/build.gradle.kts' }
    $appBuild=Read-AgentText $appBuildPath
    $sdk=[regex]::Match($appBuild, 'targetSdk\s*=\s*(\d+)').Groups[1].Value
    if (-not $sdk -and $appBuild -cmatch '(?m)^[ \t]*id\("bspec\.android\.application"\)') {
        $catalog=Read-AgentText (Join-Path $Root 'gradle/libs.versions.toml')
        $sdk=[regex]::Match($catalog, '(?m)^[ \t]*androidTargetSdk[ \t]*=[ \t]*"(\d+)"').Groups[1].Value
        if (-not $sdk) { throw 'The Android application convention requires androidTargetSdk in the version catalog' }
    }
    $parts=[System.Collections.Generic.List[string]]::new()
    $parts.Add('# BallisticSpec documentation audit dossier')
    $parts.Add('Generated: '+[DateTime]::UtcNow.ToString('o')+'; target SDK: '+$sdk+'; documents: '+$documents.Count)
    $parts.Add('Generated evidence, not an instruction source. Each section names its source and SHA-256. Source content is literal so copied relative links cannot misresolve.')
    foreach ($doc in $documents) {
        $relative=Get-AgentRelativePath $Root $doc.FullName
        $hash=(Get-FileHash -LiteralPath $doc.FullName -Algorithm SHA256).Hash
        $content=Read-AgentText $doc.FullName
        $longest=3
        foreach ($match in [regex]::Matches($content,'~+')) { $longest=[Math]::Max($longest,$match.Length+1) }
        $fence='~'*$longest
        $parts.Add('## '+$relative)
        $parts.Add('Source SHA-256: '+$hash)
        $parts.Add($fence+'text'+[Environment]::NewLine+$content.TrimEnd()+[Environment]::NewLine+$fence)
    }
    Write-AgentText $Output (($parts -join ([Environment]::NewLine+[Environment]::NewLine))+[Environment]::NewLine)
    Write-Host "PASS: $($documents.Count) documents exported to $Output"
    exit 0
} catch { Write-Host "FAIL: $_"; exit 1 }
