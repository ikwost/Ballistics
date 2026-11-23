[CmdletBinding(DefaultParameterSetName='Single')]
param(
    [string]$Module,
    [Parameter(Mandatory=$true,Position=0,ParameterSetName='Single')][Alias('Class')][string]$TestClass,
    [Parameter(Mandatory=$true,ParameterSetName='BatchPlan')][string[]]$Classes,
    [ValidateSet('unit','instrumentation')][string]$Kind='unit',
    [string]$InitScript, [switch]$NoConfigurationCache,
    [switch]$Plan, [switch]$q
)
$ErrorActionPreference='Stop'
. (Join-Path $PSScriptRoot 'common.ps1')
try {
    $root=Get-AgentRoot
    if ($PSCmdlet.ParameterSetName -eq 'BatchPlan') {
        if (-not $Plan) { throw '-Classes requires -Plan' }
        $index=Get-AgentTestFileIndex $root
        $specs=@(foreach ($selector in $Classes) { Get-AgentTestPlan $root $Module $selector $Kind $InitScript ([bool]$NoConfigurationCache) $index })
        ConvertTo-Json -InputObject @($specs) -Depth 4
        exit 0
    }
    $spec=Get-AgentTestPlan $root $Module $TestClass $Kind $InitScript ([bool]$NoConfigurationCache)
    if ($Plan) { $spec | ConvertTo-Json -Depth 4; exit 0 }
    $launch=Get-AgentGradleInvocation $root @($spec.Arguments)
    $arguments=@($launch.Arguments)
    Push-Location $root
    try {
        $ErrorActionPreference='Continue'
        $global:LASTEXITCODE=$null
        $output=& $launch.Executable @arguments 2>&1
        $code=$LASTEXITCODE
    } finally { Pop-Location; $ErrorActionPreference='Stop' }
    if ($null -eq $code) { throw 'Gradle did not return an exit code' }
    if ($code -ne 0) { $output | Select-Object -Last 35; Write-Host "FAIL: $TestClass ($Kind)"; exit $code }
    Write-Host "PASS: $TestClass ($Kind, $($spec.Module))"
    exit 0
} catch { Write-Host "FAIL: $_"; exit 1 }
