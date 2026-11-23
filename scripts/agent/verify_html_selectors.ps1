param([string]$Root=[IO.Path]::GetFullPath((Join-Path $PSScriptRoot '../..')),[switch]$PlanSelectors)
$ErrorActionPreference='Stop'
$Root=if([IO.Path]::IsPathRooted($Root)){[IO.Path]::GetFullPath($Root)}else{[IO.Path]::GetFullPath((Join-Path (Get-Location).Path $Root))}
$inventory=Get-Content -LiteralPath (Join-Path $Root 'scripts/agent/html-guide-inventory.json') -Raw -Encoding UTF8 | ConvertFrom-Json
$selectors=@($inventory.pages.PSObject.Properties | ForEach-Object {$_.Value.selectors} | Sort-Object -Unique)
if($PlanSelectors){
    $runner=Join-Path $Root 'scripts/agent/run_test.ps1'
    Push-Location $Root
    try{
        $runnerCmd=Get-Command $runner -ErrorAction SilentlyContinue
        if($selectors.Count -gt 1 -and $null -ne $runnerCmd -and $runnerCmd.Parameters.ContainsKey('Classes')){
            $null=& $runner -Classes $selectors -Plan
            if($LASTEXITCODE -ne 0){Write-Host "FAIL: HTML selector routing ($($selectors.Count) selectors)";exit $LASTEXITCODE}
        }else{
            foreach($selector in $selectors){
                $null=& $runner -Class $selector -Plan
                if($LASTEXITCODE -ne 0){Write-Host "FAIL: HTML selector routing $selector";exit $LASTEXITCODE}
            }
        }
    }finally{Pop-Location}
    Write-Host "PASS: $($selectors.Count) HTML selectors routed with -Plan; tests NOT_RUN"
}else{Write-Host 'Selector routing NOT_RUN; pass -PlanSelectors for bounded discovery without Gradle'}
exit 0
