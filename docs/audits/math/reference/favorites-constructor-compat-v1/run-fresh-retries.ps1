$ErrorActionPreference = 'Stop'
 & "$PSScriptRoot/run-named.ps1" -Class 'com.eli.ballisticspec.domain.util.StabilityCalculatorTest.*' -Module ':core:domain' -Leaf 'calculator-2'
 & .venv-docs/Scripts/python.exe -B "$PSScriptRoot/capture-result.py" 'StabilityCalculatorTest' 'core/domain' 'calculator-2'
 if ($LASTEXITCODE -ne 0) { throw 'Archival failed calculator-2' }
 & "$PSScriptRoot/run-named.ps1" -Class 'com.eli.ballisticspec.domain.usecase.MvTemperatureDormancyBoundaryTest.*' -Module ':core:domain' -Leaf 'dormancy-2'
 & .venv-docs/Scripts/python.exe -B "$PSScriptRoot/capture-result.py" 'MvTemperatureDormancyBoundaryTest' 'core/domain' 'dormancy-2'
 if ($LASTEXITCODE -ne 0) { throw 'Archival failed dormancy-2' }
 & "$PSScriptRoot/run-named.ps1" -Class 'com.eli.ballisticspec.domain.usecase.PrepareProfileDraftUseCaseTest.*' -Module ':core:domain' -Leaf 'prepare-2'
 & .venv-docs/Scripts/python.exe -B "$PSScriptRoot/capture-result.py" 'PrepareProfileDraftUseCaseTest' 'core/domain' 'prepare-2'
 if ($LASTEXITCODE -ne 0) { throw 'Archival failed prepare-2' }
 & "$PSScriptRoot/run-named.ps1" -Class 'com.eli.ballisticspec.domain.usecase.SaveFavoriteProfileUseCaseTest.*' -Module ':core:domain' -Leaf 'save-2'
 & .venv-docs/Scripts/python.exe -B "$PSScriptRoot/capture-result.py" 'SaveFavoriteProfileUseCaseTest' 'core/domain' 'save-2'
 if ($LASTEXITCODE -ne 0) { throw 'Archival failed save-2' }
 & "$PSScriptRoot/run-named.ps1" -Class 'com.eli.ballisticspec.domain.usecase.SelectActiveProfileUseCaseTest.*' -Module ':core:domain' -Leaf 'select-2'
 & .venv-docs/Scripts/python.exe -B "$PSScriptRoot/capture-result.py" 'SelectActiveProfileUseCaseTest' 'core/domain' 'select-2'
 if ($LASTEXITCODE -ne 0) { throw 'Archival failed select-2' }
 & "$PSScriptRoot/run-named.ps1" -Class 'com.eli.ballisticspec.domain.usecase.validation.ValidateProfileInputUseCaseTest.*' -Module ':core:domain' -Leaf 'validate-2'
 & .venv-docs/Scripts/python.exe -B "$PSScriptRoot/capture-result.py" 'ValidateProfileInputUseCaseTest' 'core/domain' 'validate-2'
 if ($LASTEXITCODE -ne 0) { throw 'Archival failed validate-2' }
 & "$PSScriptRoot/run-named.ps1" -Class 'com.eli.ballisticspec.core.model.VelocityStringBoundaryTest.*' -Module ':core:model' -Leaf 'velocity-2'
 & .venv-docs/Scripts/python.exe -B "$PSScriptRoot/capture-result.py" 'VelocityStringBoundaryTest' 'core/model' 'velocity-2'
 if ($LASTEXITCODE -ne 0) { throw 'Archival failed velocity-2' }
