[CmdletBinding(DefaultParameterSetName='Single')]
param(
    [string]$Module,
    [Parameter(Mandatory=$true,Position=0,ParameterSetName='Single')][Alias('Class')][string]$TestClass,
    [Parameter(Mandatory=$true,ParameterSetName='BatchPlan')][string[]]$Classes,
    [ValidateSet('unit','instrumentation','apple')][string]$Kind='unit',
    [string]$InitScript, [switch]$NoConfigurationCache,
    [string]$Device, [string]$EvidenceDirectory, [string[]]$ExpectedCase = @(),
    [switch]$Plan, [switch]$q, [switch]$SummaryOnly
)
$ErrorActionPreference='Stop'
. (Join-Path $PSScriptRoot 'common.ps1')
function Write-SummaryFailureDiagnostics([string[]]$Lines) {
    if (-not $Lines -or $Lines.Count -eq 0) { return }
    $matched = @($Lines | Where-Object { $_ -match '(?i)\b(?:FAIL|FAILURE|ERROR|Exception|AssertionError)\b|^e:\s|^\*\s+What went wrong:' } | Select-Object -First 40)
    if ($matched.Count -gt 0) {
        Write-Host '--- Diagnostic summary ---'
        $matched | ForEach-Object { Write-Host $_ }
    }
    Write-Host '--- Log tail ---'
    $Lines | Select-Object -Last 25 | ForEach-Object { Write-Host $_ }
}
$output = @()
try {
    $root=Get-AgentRoot
    if ($PSCmdlet.ParameterSetName -eq 'BatchPlan') {
        if (-not $Plan) { throw '-Classes requires -Plan' }
        $index=Get-AgentTestFileIndex $root
        $specs=@(foreach ($selector in $Classes) { Get-AgentTestPlan $root $Module $selector $Kind $InitScript ([bool]$NoConfigurationCache) $index $Device })
        ConvertTo-Json -InputObject @($specs) -Depth 4
        exit 0
    }
    $spec=Get-AgentTestPlan $root $Module $TestClass $Kind $InitScript ([bool]$NoConfigurationCache) -Device $Device
    if ($Plan) { $spec | ConvertTo-Json -Depth 4; exit 0 }
    if ($Kind -eq 'apple' -and -not (Get-Variable -Name IsMacOS -ValueOnly -ErrorAction SilentlyContinue)) {
        throw 'Apple simulator test NOT_RUN: a macOS worker is required'
    }
    $evidenceRoot = if ($EvidenceDirectory) {
        if ([IO.Path]::IsPathRooted($EvidenceDirectory)) { $EvidenceDirectory }
        else { Join-Path $root $EvidenceDirectory }
    } else { Join-Path $root 'build/agent-evidence/test-runs' }
    $evidenceRoot = [IO.Path]::GetFullPath($evidenceRoot)
    $null = Get-AgentRelativePath $root $evidenceRoot
    $attempt = Join-Path $evidenceRoot ('test-' + [guid]::NewGuid().ToString('n'))
    $null = New-Item -ItemType Directory -Path $attempt -Force
    $junit = Join-Path $attempt 'junit'
    $arguments = @($spec.Arguments)
    $reportPath = $spec.ReportPath
    if ($Kind -eq 'unit') {
        # A unique XML destination prevents another Test invocation from replacing this report.
        $arguments += @('--init-script',(Join-Path $PSScriptRoot 'test_reports.init.gradle'),
            "-PagentTestTask=$($spec.Task)", "-PagentTestXmlDirectory=$junit")
        if ($arguments -notcontains '--no-configuration-cache') { $arguments += '--no-configuration-cache' }
        $reportPath = $junit
    }
    $launch=Get-AgentGradleInvocation $root $arguments
    $arguments=@($launch.Arguments)
    $serialBefore = $env:ANDROID_SERIAL
    $serial = if ($Kind -eq 'instrumentation') { Resolve-AgentDevice $Device } else { $null }
    $invocation = [pscustomobject]@{
        Executable=$launch.Executable; Arguments=$arguments; Device=$serial; ReportPath=$reportPath
    }
    Write-AgentText (Join-Path $attempt 'invocation.json') ($invocation | ConvertTo-Json -Depth 4)
    Push-Location $root
    try {
        if ($serial) { $env:ANDROID_SERIAL = $serial }
        $ErrorActionPreference='Continue'
        $global:LASTEXITCODE=$null
        $started = [datetime]::UtcNow
        $output=@(& $launch.Executable @arguments 2>&1 | ForEach-Object { $_.ToString() })
        $code=$LASTEXITCODE
    } finally {
        $env:ANDROID_SERIAL = $serialBefore
        Pop-Location
        $ErrorActionPreference='Stop'
    }
    Write-AgentText (Join-Path $attempt 'gradle.log') ($output -join [Environment]::NewLine)
    Write-AgentText (Join-Path $attempt 'exit.txt') ([string]$code)
    if (-not $SummaryOnly) { $output | Write-Host }
    Write-Host "Evidence: $attempt"
    if ($null -eq $code) { throw 'Gradle did not return an exit code' }
    if ($code -ne 0) {
        if ($SummaryOnly) { Write-SummaryFailureDiagnostics $output }
        Write-Host "FAIL: $TestClass ($Kind)"
        exit $code
    }
    $taskPattern = '(?m)^> Task ' + [regex]::Escape($spec.Task) + '\s*$'
    if (($output -join [Environment]::NewLine) -notmatch $taskPattern) { throw "Fresh Gradle task execution not observed: $($spec.Task)" }
    if ($ExpectedCase.Count -eq 0 -and -not $spec.MethodPattern) {
        $contracts = @{
            ':core:data' = @{
                Class = 'com.eli.ballisticspec.data.repository.AndroidImageFileRepositoryTest'
                Methods = @('copyKeepsBytesAndRequestedPrefix', 'cleanupDeletesOnlyOwnedCacheNames')
            }
            ':core:database' = @(
                @{
                    Class = 'com.eli.ballisticspec.core.database.ForeignKeysEnforcingDriverTest'
                    Methods = @('forwardsDelegateConnectionPoolCapability', 'cascadeDeleteWorksAcrossIndependentConnections', 'closesConnectionAndPreservesInitializationFailure')
                }
                @{
                    Class = 'com.eli.ballisticspec.core.database.SyntheticSqliteMigrationAndUniquenessTest'
                    Methods = @(
                        'migratesSyntheticSchemaBackfillsNormalizedKeysAndSurvivesCloseAndReopen',
                        'rejectsDuplicateUnicodeEquivalentBlankAndOverlongLabelsWithoutCorruptingDatabase',
                        'preservesChildReferencesAcrossUpdatesAndEnforcesNormalizedUniquenessOnReopen'
                    )
                }
                @{
                    Class = 'com.eli.ballisticspec.data.database.TargetDatabaseDriverModeTest'
                    Methods = @(
                        'migratesSchema12To14OverSQLiteConnectionDriverAndReopens',
                        'enforcesForeignKeysCascadeAndSetNullAcrossReopenInDriverMode'
                    )
                }
            )
            ':core:network' = @(
                @{
                    Class = 'com.eli.ballisticspec.core.network.GzipCodecTest'
                    Methods = @('roundTripsEmptyAndMultiChunkDataAtTheExactLimit', 'rejectsTruncatedDataAndEnforcesTheLimit')
                }
                @{
                    Class = 'com.eli.ballisticspec.core.network.TransportClientTest'
                    Methods = @('propagatesCallerCancellationToTheMockRequest', 'boundsMockRequestsWithTheSharedRequestTimeoutPlugin')
                }
                @{
                    Class = 'com.eli.ballisticspec.core.network.WeatherHttpClientMockTest'
                    Methods = @(
                        'decodesSyntheticWeatherJsonAndIgnoresUnknownFields',
                        'mapsInvalidCoordinatesHttpErrorsMalformedJsonMissingCurrentAndTimeouts',
                        'rethrowsCallerCancellationWithoutMappingToNetworkError'
                    )
                }
                @{
                    Class = 'com.eli.ballisticspec.core.network.WeatherHttpClientAndroidErrorTest'
                    Methods = @('mapsAndroidSocketTimeoutAndUnknownHostExceptions')
                }
                @{
                    Class = 'com.eli.ballisticspec.core.network.CompressedTextEnvelopeTest'
                    Methods = @(
                        'roundTripsNeutralAsciiUnicodeAndEmptyTextWithPrefix',
                        'enforcesMaxDecompressedByteLimitAndRejectsCorruptEnvelopes',
                        'decodesLiteralJvmReferenceFixtureByteForByte'
                    )
                }
                @{
                    Class = 'com.eli.ballisticspec.core.network.CompressedTextEnvelopeJvmParityTest'
                    Methods = @('interoperatesBidirectionallyWithJvmBase64AndGzipStreams')
                }
                @{
                    Class = 'com.eli.ballisticspec.data.weather.OpenMeteoWeatherDataSourceTest'
                    Methods = @(
                        'deserializesOpenMeteoJsonPayloadAccurately',
                        'fetchCurrentAtmosphericDataRejectsInvalidCoordinatesWithoutTouchingNetwork',
                        'fetchCurrentAtmosphericDataComputesAtmosphereAndFallsBackToIsaDefaults',
                        'fetchCurrentAtmosphericDataMapsServerErrorsMalformedJsonAndTimeouts',
                        'fetchCurrentAtmosphericDataRethrowsCallerCancellation'
                    )
                }
            )
            ':core:hardware-ports' = @(
                @{
                    Class = 'com.eli.ballisticspec.domain.repository.ImageAcquisitionRepositoryTest'
                    Methods = @('cameraTempImageKeepsFileAndCaptureIdentitiesSeparate', 'portAllowsUnavailableCameraCapture')
                }
                @{
                    Class = 'com.eli.ballisticspec.domain.scanner.DocumentScannerContractTest'
                    Methods = @('passesDocumentCornersInOrderWithTheDefaultRotation')
                }
                @{
                    Class = 'com.eli.ballisticspec.domain.repository.ImageFileRepositoryContractTest'
                    Methods = @('preservesDefaultPrefixTypedResultAndNullableCleanup')
                }
                @{
                    Class = 'com.eli.ballisticspec.domain.sensor.DeviceSensorRepositoryContractTest'
                    Methods = @('emitsSensorSnapshotsWithDefaultsAndMeasurements')
                }
            )
            ':core:units' = @{
                Class = 'com.eli.ballisticspec.core.model.BallisticFormatterCommonTest'
                Methods = @(
                    'formatsElevationAndWindageAcrossAllStylesAndPrecisions',
                    'roundedPrecisionDerivesDecimalPlacesFromStepIncludingScientificNotation',
                    'preservesHalfUpDisplayRoundingAndFloatQuantizationTies',
                    'handlesSignedZeroTinyNegativeAndLargeFiniteHolds',
                    'rejectsNonFiniteHoldsInvalidStepsAndQuantizationOverflow',
                    'holdEnumsRoundTripJsonAndParseCaseInsensitively'
                )
            }
            ':core:ballistics-math' = @{
                Class = 'com.eli.ballisticspec.domain.test.TestResourceReaderContractTest'
                Methods = @('readsUtf8JsonFixtureWithOrWithoutLeadingSlash',
                    'failsWhenResourceIsMissing', 'rejectsInvalidOrTraversalResourcePaths')
            }
            ':core:domain' = @(
                @{
                    Class = 'com.eli.ballisticspec.domain.geometry.PerspectiveQuadMathTest'
                    Methods = @('cropCornersFollowHorizontallyCenteredTopAlignedPhoto',
                        'handlesBothWindingsAndRejectsClippingThatCollapsesTheQuad',
                        'warpValidationKeepsDoublePrecisionForPositiveSubpixelCorners')
                }
                @{
                    Class = 'com.eli.ballisticspec.domain.geometry.TargetImageCoordinateMathTest'
                    Methods = @('roundTripsTopAlignedPhotoPointsAndClampsCanvasInputOnly',
                        'retainsUnitScaleFallbackWhenDimensionsAreNonpositive')
                }
            )
            ':core:preferences-model' = @(
                @{
                    Class = 'com.eli.ballisticspec.core.model.AppLanguageContractTest'
                    Methods = @('legacyEnglishReadsAndReencodesCanonicalName',
                        'defaultsAndAllSupportedLanguagesRoundTrip', 'regionScriptAndFormerPlatformAliasesRemainDistinct')
                }
                @{
                    Class = 'com.eli.ballisticspec.core.model.UnicodeNfdSearchParityTest'
                    Methods = @('stripsCombiningMarksAndPreservesSupplementaryLettersAndSymbols',
                        'preservesLanguageCodeNameAndKeywordRanking')
                }
            )
            ':core:localization' = @{
                Class = 'com.eli.ballisticspec.core.localization.StringKeyContractTest'
                Methods = @('stableCodesAreUnique', 'keyedTextRetainsTheUnresolvedKey')
            }
            ':core:preferences-domain' = @{
                Class = 'com.eli.ballisticspec.core.preferences.domain.SetAppearancePreferenceUseCaseTest'
                Methods = @('languageChangeIsDispatchedOnceAndPreservesPlatformTheme',
                    'independentFieldChangesSurviveBothTransactions', 'failedMutationKeepsCommittedStateAndAllowsRetry',
                    'cancellationEscapesWithoutASecondDispatch', 'cancellationWhileSuspendedBeforeCommitLeavesStoredValueUntouched',
                    'equalChoiceCompletesWithoutAnotherEmission', 'observerFailureDoesNotParticipateInMutation',
                    'fatalErrorEscapesWithoutChangingTheRecord')
            }
            ':core:preferences-data' = @{
                Class = 'com.eli.ballisticspec.core.preferences.data.AppearancePreferencesPersistenceTest'
                Methods = @(
                    'missingFileDefaultsAndIndependentUpdatesSurviveReopen',
                    'successfulV1MutationPreservesAdditiveMembersAfterReopen',
                    'futureVersionRejectsWriteAndPreservesBytes',
                    'malformedFilesRejectReadsAndWritesWithoutReplacingBytes',
                    'readFailureIsRetryableWithoutChangingOriginalBytes',
                    'serializerPropagatesCancellationFromReading')
            }
            ':feature:settings:presentation' = @{
                Class = 'com.eli.ballisticspec.feature.settings.presentation.AppearanceSettingsPresenterTest'
                Methods = @('writeFailureKeepsCommittedSelection', 'retryReadDoesNotRepeatWrite',
                    'staleAcknowledgementKeepsNextMessage', 'equalAndRapidSelectionsRunInAcceptedOrderWithoutOptimisticState',
                    'closeCancelsInFlightAndQueuedWritesAndReopenReadsTheStore',
                    'cancellationBeforeCommitDoesNotQueueAnErrorOrBlockTheNextWrite')
            }
        }
        foreach ($contract in $contracts[$spec.Module]) {
            if ($spec.ClassPattern -in @($contract.Class, ($contract.Class.Split('.')[-1]))) {
                $ExpectedCase = @($contract.Methods | ForEach-Object { "$($contract.Class).$_" })
                break
            }
        }
    }
    $report = Get-AgentTestReport $reportPath $started $spec $ExpectedCase
    if ($Kind -ne 'unit') {
        foreach ($file in $report.Files) {
            $destination = Join-Path $junit (Get-AgentRelativePath $reportPath $file.FullName)
            $null = New-Item -ItemType Directory -Path (Split-Path -Parent $destination) -Force
            Copy-Item -LiteralPath $file.FullName -Destination $destination
        }
    }
    Write-AgentText (Join-Path $attempt 'executed-cases.txt') ($report.Executed -join [Environment]::NewLine)
    Write-Host "PASS: $TestClass ($Kind, $($spec.Module), $($report.Executed.Count) executed cases)"
    exit 0
} catch {
    if ($SummaryOnly) { Write-SummaryFailureDiagnostics $output }
    Write-Host "FAIL: $_"
    exit 1
}
