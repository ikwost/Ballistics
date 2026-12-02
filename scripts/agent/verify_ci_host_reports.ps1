[CmdletBinding(DefaultParameterSetName='Tasks')]
param(
    [Parameter(Mandatory=$true, ParameterSetName='Tasks')][string[]]$Tasks,
    [Parameter(Mandatory=$true, ParameterSetName='Discover')][switch]$Discover,
    [Parameter(Mandatory=$true)][datetime]$StartedUtc,
    [string]$Root = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '../..'))
)
$ErrorActionPreference = 'Stop'
. (Join-Path $PSScriptRoot 'common.ps1')

if ($Discover) {
    $declared = @(Get-AgentGradleModuleNames (Read-AgentText (Join-Path $Root 'settings.gradle.kts')))
    $modules = (Get-AgentTestFileIndex $Root).Values |
        ForEach-Object { $_ } |
        Where-Object { $_.Module -in $declared -and $_.SourceSet -in @('test','commonTest','androidHostTest') } |
        ForEach-Object { $_.Module } |
        Sort-Object -Unique
    $Tasks = @(foreach ($module in $modules) {
        $modulePath = $module.TrimStart(':').Replace(':','/')
        $build = Read-AgentText (Join-Path $Root "$modulePath/build.gradle.kts")
        "${module}:$(Get-AgentAndroidUnitTestTaskName $module $build)"
    })
}
if (-not $Tasks.Count) {
    throw 'CI must identify at least one expected Android host test task'
}

foreach ($task in $Tasks | Sort-Object -Unique) {
    if ($task -cnotmatch '^:(?<module>[a-zA-Z0-9_-]+(?::[a-zA-Z0-9_-]+)*):(?<name>testAndroidHostTest|testDebugUnitTest)$') {
        throw "Unsupported CI Android host test task: $task"
    }
    $modulePath = $Matches.module.Replace(':','/')
    $directory = Join-Path $Root "$modulePath/build/test-results/$($Matches.name)"
    $spec = @{ Task = $task; ClassPattern = '*' }
    $report = Get-AgentTestReport $directory $StartedUtc $spec
    Write-Output "PASS: $task executed $($report.Executed.Count) JUnit cases"
}
