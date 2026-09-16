# Explicitly on demand, including Doctor/UI. Never called by documentation gates.
[CmdletBinding(DefaultParameterSetName='Task')]
param(
    [Parameter(Mandatory=$true,Position=0,ParameterSetName='Task')][string]$Task,
    [Parameter(ParameterSetName='Task')][ValidateSet('flash','pro')][string]$Profile='flash',
    [Parameter(ParameterSetName='Task')][string]$Device,
    [Parameter(Mandatory=$true,ParameterSetName='Doctor')][switch]$Doctor,
    [Parameter(Mandatory=$true,ParameterSetName='UI')][switch]$UI
)
$ErrorActionPreference='Stop'
. (Join-Path $PSScriptRoot 'common.ps1')
$code=1
try {
    $dir=Join-Path (Get-AgentRoot) 'tools/artemis'
    if (-not (Test-Path -LiteralPath $dir)) { throw 'Existing tools/artemis checkout required; see docs/agent-workflows.md' }
    $interpreter=Get-AgentArtemisInterpreter $dir
    if (-not $Doctor -and -not $UI) { $Device=Resolve-AgentDevice $Device }
    $arguments=@(Get-AgentArtemisArguments $PSCmdlet.ParameterSetName $Task $Profile $Device)
    Push-Location $dir
    try {
        $ErrorActionPreference='Continue'
        $global:LASTEXITCODE=$null
        & $interpreter @arguments
        $code=$LASTEXITCODE
    } finally { Pop-Location; $ErrorActionPreference='Stop' }
    if ($null -eq $code) { throw 'ARTEMIS did not return an exit code' }
} catch { Write-Host "FAIL: $_"; $code=1 }
exit $code
