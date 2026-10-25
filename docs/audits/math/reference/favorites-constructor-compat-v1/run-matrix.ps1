param([int]$StartIndex = 0)
$ErrorActionPreference = 'Stop'
$rows = @(
 @('ProfileInitializationSaveEligibilityTest', ':feature:favorites:impl', 'readiness-1'),
 @('ProfileImageCleanupLivenessTest', ':feature:favorites:impl', 'cleanup-1'),
 @('ProfileAsyncPublicationTest', ':feature:favorites:impl', 'async-1'),
 @('ProfileDraftStabilityCoherenceTest', ':feature:favorites:impl', 'stability-1'),
 @('BallisticAmmunitionTemperaturePresentationTest', ':app', 'presentation-1'),
 @('AddEditProfileViewModelTest', ':feature:favorites:impl', 'viewmodel-1'),
 @('ProfileFormSnapshotMapperTest', ':feature:favorites:impl', 'snapshot-1'),
 @('PrepareProfileDraftUseCaseTest', ':core:domain', 'prepare-1'),
 @('SaveFavoriteProfileUseCaseTest', ':core:domain', 'save-1'),
 @('SelectActiveProfileUseCaseTest', ':core:domain', 'select-1'),
 @('ValidateProfileInputUseCaseTest', ':core:domain', 'validate-1'),
 @('StabilityCalculatorTest', ':core:domain', 'calculator-1'),
 @('MvTemperatureNodeButtonTest', ':app', 'nodebutton-1'),
 @('MvTemperatureDormancyBoundaryTest', ':core:domain', 'dormancy-1'),
 @('VelocityStringBoundaryTest', ':core:model', 'velocity-1'),
 @('UnitSystemInvariantsIntegrationTest', ':app', 'units-1')
)
foreach ($row in $rows | Select-Object -Skip $StartIndex) {
 & "$PSScriptRoot/run-named.ps1" -Class $row[0] -Module $row[1] -Leaf $row[2]
 $nativeCode = $LASTEXITCODE
 & .venv-docs/Scripts/python.exe -B "$PSScriptRoot/capture-result.py" $row[0] ($row[1].Trim(':').Replace(':','/')) $row[2]
 if ($LASTEXITCODE -ne 0) { throw "XML archival failed for $($row[0])" }

}
