package com.eli.ballisticspec.shared

import com.eli.ballisticspec.core.localization.StringKey
import com.eli.ballisticspec.core.model.AppLanguage
import com.eli.ballisticspec.core.model.AppStartScreen
import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.DistanceUnit
import com.eli.ballisticspec.core.model.DrillPreset
import com.eli.ballisticspec.core.model.EnergyUnit
import com.eli.ballisticspec.core.model.MeasurementUnit
import com.eli.ballisticspec.core.model.MeasurementUnitSystem
import com.eli.ballisticspec.core.model.NightVisionColor
import com.eli.ballisticspec.core.model.ProfileOverride
import com.eli.ballisticspec.core.model.ProfileSaveError
import com.eli.ballisticspec.core.model.RangeEnvironment
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.model.ScoringPowerFactor
import com.eli.ballisticspec.core.model.TargetCalibration
import com.eli.ballisticspec.core.model.TemperatureUnit
import com.eli.ballisticspec.core.model.ThemeMode
import com.eli.ballisticspec.core.model.TimerOperatingMode
import com.eli.ballisticspec.core.model.TimerState
import com.eli.ballisticspec.core.model.TurretIncrement
import com.eli.ballisticspec.core.model.VelocityUnit
import com.eli.ballisticspec.core.model.WindSpeedUnit
import com.eli.ballisticspec.domain.ble.BleConnectionState
import com.eli.ballisticspec.domain.ble.BleDeviceScanResult
import com.eli.ballisticspec.domain.ble.BleGattUuids
import com.eli.ballisticspec.domain.ble.BlePeripheralData
import com.eli.ballisticspec.domain.ble.BlePeripheralRepository
import com.eli.ballisticspec.domain.repository.CameraTempImage
import com.eli.ballisticspec.domain.repository.ImageAcquisitionRepository
import com.eli.ballisticspec.domain.repository.ImageFileRepository
import com.eli.ballisticspec.domain.scanner.DocumentScannerEngine
import com.eli.ballisticspec.domain.scanner.PerspectiveQuad
import com.eli.ballisticspec.domain.sensor.DeviceSensorRepository
import com.eli.ballisticspec.domain.sensor.DeviceSensorSnapshot
import com.eli.ballisticspec.shottimer.service.ShotTimerController
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import platform.Foundation.NSFileManager
import platform.Foundation.NSString
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.dataUsingEncoding
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class IosAppGraphContractTest {
    @Test
    fun iosAppGraphFactoryCreatesIsolatedGraphAndResolvesAllContracts() = runTest {
        val tempRoot = NSTemporaryDirectory().trimEnd('/')
        val suffix = Random.nextInt(100_000, 999_999)
        val ble = FakeBlePeripheralRepository()
        val sensor = FakeDeviceSensorRepository()
        val scanner = FakeDocumentScannerEngine()
        val acquisition = FakeImageAcquisitionRepository()
        val fileRepo = FakeImageFileRepository()
        val timer = FakeShotTimerController()

        val graph = IosAppGraphFactory.createForPaths(
            databasePath = "$tempRoot/ios-metro-test-$suffix.db",
            userSettingsPath = "$tempRoot/ios-metro-settings-$suffix.json",
            blePeripheralRepository = ble,
            deviceSensorRepository = sensor,
            documentScannerEngine = scanner,
            imageAcquisitionRepository = acquisition,
            imageFileRepository = fileRepo,
            shotTimerController = timer,
        )

        try {
            assertIs<SharedAppGraph>(graph)
            assertSame(ble, graph.blePeripheralRepository)
            assertSame(sensor, graph.deviceSensorRepository)
            assertSame(scanner, graph.documentScannerEngine)
            assertSame(acquisition, graph.imageAcquisitionRepository)
            assertSame(fileRepo, graph.imageFileRepository)
            assertSame(timer, graph.shotTimerController)

            val calibration = TargetCalibration(referenceLength = 8.0f)
            graph.updateActiveCalibrationUseCase(calibration)
            assertEquals(calibration, graph.observeActiveCalibrationUseCase().first())
            graph.resetActiveCalibrationUseCase()

            val hitFactorScore = graph.calculateHitFactorUseCase(
                powerFactor = ScoringPowerFactor.MAJOR,
                aHits = 8,
                cHits = 2,
                stageTimeSeconds = 4.0,
            )
            assertEquals(12.0, hitFactorScore.hitFactor, 0.0001)

            val repositories: List<Any> = listOf(
                graph.targetRepository,
                graph.shotTimerRepository,
                graph.sectorRepository,
                graph.userSettingsRepository,
                graph.appearancePreferencesRepository,
                graph.weatherRepository,
                graph.activeSessionRepository,
            )
            assertEquals(7, repositories.distinct().size)

            val useCases: List<Any> = listOf(
                graph.setAppearancePreferenceUseCase,
                graph.addTargetGroupUseCase,
                graph.addTargetImpactUseCase,
                graph.applyUnitSystemPresetUseCase,
                graph.calculateBallisticTrajectoryUseCase,
                graph.calculateHitFactorUseCase,
                graph.calculateRiserSightHeightUseCase,
                graph.calculateShotGroupUseCase,
                graph.calculateShotSplitsUseCase,
                graph.calculateSightScaleFactorUseCase,
                graph.calculateSniperSolutionUseCase,
                graph.calculateTacticalBreakEvenUseCase,
                graph.calculateWezDistanceCurveUseCase,
                graph.changeTargetDistanceUnitUseCase,
                graph.changeTargetGunTypeUseCase,
                graph.changeTargetMeasurementUnitUseCase,
                graph.changeTargetTurretIncrementUseCase,
                graph.changeTargetVelocityUnitUseCase,
                graph.cleanUpTempImageUseCase,
                graph.clearShotTimerDraftUseCase,
                graph.clearTargetImpactsUseCase,
                graph.cropTargetDocumentUseCase,
                graph.deleteFavoriteProfileUseCase,
                graph.deleteShotTimerSessionUseCase,
                graph.fetchOnlineAtmosphericDataUseCase,
                graph.formatShotTimerReportUseCase,
                graph.getFavoritesUseCase,
                graph.getProfileByIdUseCase,
                graph.getReticleDefinitionsUseCase,
                graph.getShootingProfilesUseCase,
                graph.getShotTimerSessionByIdUseCase,
                graph.importTargetImageUseCase,
                graph.observeActiveCalibrationUseCase,
                graph.observeActiveProfileUseCase,
                graph.observeLatestShotTimerDraftUseCase,
                graph.observeShotTimerSessionsUseCase,
                graph.observeUserSettingsUseCase,
                graph.placeCalibrationPointUseCase,
                graph.prepareProfileDraftUseCase,
                graph.resetActiveCalibrationUseCase,
                graph.resetUserSettingsUseCase,
                graph.resolveBallisticTrajectoryParamsUseCase,
                graph.rotateTargetImageUseCase,
                graph.saveFavoriteProfileUseCase,
                graph.saveShotTimerDraftUseCase,
                graph.saveShotTimerSessionUseCase,
                graph.saveTargetSessionUseCase,
                graph.selectActiveProfileUseCase,
                graph.setTargetAimPointUseCase,
                graph.simulateWezHitProbabilityUseCase,
                graph.undoTargetImpactUseCase,
                graph.updateActiveCalibrationUseCase,
                graph.updateTargetImpactUseCase,
                graph.updateUnitPreferencesUseCase,
                graph.updateUserSettingsUseCase,
                graph.validateAnalysisModeTransitionUseCase,
                graph.validateProfileInputUseCase,
                graph.validateTrajectoryTruingUseCase,
            )
            assertEquals(58, useCases.distinct().size)
        } finally {
            graph.close()
        }
    }

    @Test
    fun iosAppGraphFactoryExposesPublicCreateEntryPoint() {
        val factoryRef = IosAppGraphFactory::create
        assertNotNull(factoryRef)
    }

    @Test
    fun iosHostBootstrapAndSettingsBridgeRoundTripThemeAndReset() = runTest {
        val tempRoot = NSTemporaryDirectory().trimEnd('/')
        val suffix = Random.nextInt(100_000, 999_999)
        val graph = IosHostBootstrap.createGraphForPaths(
            databasePath = "$tempRoot/ios-bridge-test-$suffix.db",
            userSettingsPath = "$tempRoot/ios-bridge-settings-$suffix.json",
        )
        val bridge = IosSettingsBridge(graph)
        val trajectoryBridge = IosTrajectoryBridge(graph)

        try {
            bridge.updateTheme(ThemeMode.NIGHT_VISION, NightVisionColor.AMBER)
            bridge.updateStartScreen(AppStartScreen.SNIPER_MODE)
            val updated = bridge.observeUserSettings().first()
            assertEquals(ThemeMode.NIGHT_VISION, updated.themeMode)
            assertEquals(NightVisionColor.AMBER, updated.nightVisionColor)
            assertEquals(AppStartScreen.SNIPER_MODE, updated.startScreen)

            bridge.resetUserSettings()
            val reset = bridge.observeUserSettings().first()
            assertEquals(ThemeMode.SYSTEM, reset.themeMode)
            assertEquals(AppStartScreen.TARGET_ANALYSIS, reset.startScreen)

            assertEquals(
                listOf(
                    StringKey.SettingsTitle,
                    StringKey.SettingsLoadFailed,
                    StringKey.SettingsSaveFailed,
                ),
                bridge.sampleStringKeys(),
            )

            val defaultTrajectory = trajectoryBridge.summarizeDefault()
            assertNotNull(defaultTrajectory)
        } finally {
            graph.close()
        }
    }

    @Test
    fun iosSettingsBridgeSupportsAllUnitsLanguageSearchAndCheckedReset() = runTest {
        val tempRoot = NSTemporaryDirectory().trimEnd('/')
        val suffix = Random.nextInt(100_000, 999_999)
        val graph = IosHostBootstrap.createGraphForPaths(
            databasePath = "$tempRoot/ios-settings-bridge-$suffix.db",
            userSettingsPath = "$tempRoot/ios-settings-bridge-$suffix.json",
        )
        val bridge = IosSettingsBridge(graph)

        try {
            assertEquals(AppLanguage.entries.size, bridge.allLanguages().size)
            val germanSearch = bridge.searchLanguages("deutsch")
            assertTrue(germanSearch.isNotEmpty())
            assertEquals("de", germanSearch.first().code)
            val hebrewSearch = bridge.searchLanguages("עברית")
            assertTrue(hebrewSearch.isNotEmpty())
            assertEquals("he", hebrewSearch.first().code)

            assertNull(bridge.applyUnitSystemPreset(MeasurementUnitSystem.METRIC))
            var current = bridge.observeUserSettings().first()
            assertEquals(MeasurementUnitSystem.METRIC, current.unitSystem)
            assertEquals(DistanceUnit.METERS, current.distanceUnit)
            assertEquals(MeasurementUnit.CENTIMETERS, current.scaleUnit)

            assertNull(bridge.changeScaleUnit(MeasurementUnit.INCHES))
            assertNull(bridge.changeDistanceUnit(DistanceUnit.YARDS))
            assertNull(bridge.changeTurretIncrement(TurretIncrement.MOA_EIGHTH))
            assertNull(bridge.changeVelocityUnit(VelocityUnit.FEET_PER_SECOND))
            bridge.updateEnergyUnit(EnergyUnit.JOULES)
            bridge.updateTemperatureUnit(TemperatureUnit.CELSIUS)
            bridge.updateKeepScreenOn(true)
            bridge.updateLanguage("he")

            current = bridge.observeUserSettings().first()
            assertEquals(MeasurementUnit.INCHES, current.scaleUnit)
            assertEquals(DistanceUnit.YARDS, current.distanceUnit)
            assertEquals(TurretIncrement.MOA_EIGHTH, current.turretIncrement)
            assertEquals(VelocityUnit.FEET_PER_SECOND, current.velocityUnit)
            assertEquals(EnergyUnit.JOULES, current.energyUnit)
            assertEquals(TemperatureUnit.CELSIUS, current.temperatureUnit)
            assertTrue(current.keepScreenOn)
            assertEquals(AppLanguage.HEBREW, current.language)

            assertNull(bridge.resetUserSettingsChecked())
            current = bridge.observeUserSettings().first()
            assertEquals(MeasurementUnitSystem.IMPERIAL, current.unitSystem)
            assertFalse(current.keepScreenOn)
            assertEquals(AppLanguage.SYSTEM, current.language)
        } finally {
            graph.close()
        }
    }

    @Test
    fun iosTrajectoryBridgeCalculatesCustomDistancesConvertsLocallyAndEncodesCsv() = runTest {
        val tempRoot = NSTemporaryDirectory().trimEnd('/')
        val suffix = Random.nextInt(100_000, 999_999)
        val graph = IosHostBootstrap.createGraphForPaths(
            databasePath = "$tempRoot/ios-traj-bridge-$suffix.db",
            userSettingsPath = "$tempRoot/ios-traj-bridge-$suffix.json",
        )
        val settingsBridge = IosSettingsBridge(graph)
        val trajectoryBridge = IosTrajectoryBridge(graph)

        try {
            val initial = trajectoryBridge.resolveInitialParams()
            assertEquals(MeasurementUnitSystem.IMPERIAL, initial.unitSystem)

            assertFalse(trajectoryBridge.parseValidCustomDistance("0").isValid)
            assertFalse(trajectoryBridge.parseValidCustomDistance("-10").isValid)
            assertFalse(trajectoryBridge.parseValidCustomDistance("2001").isValid)
            val validDistance = trajectoryBridge.parseValidCustomDistance("350")
            assertTrue(validDistance.isValid)
            assertEquals(350f, validDistance.value)

            val baseRequest = IosTrajectoryRequestBuilder(
                ammoPresetName = initial.ammoPresetName,
                zeroDistance = initial.zeroDistance,
                muzzleVelocityMps = initial.muzzleVelocityMps,
                ballisticCoefficientG1 = initial.ballisticCoefficientG1,
                sightHeightInches = initial.sightHeightInches,
                riserHeightInches = initial.riserHeightInches,
                bulletWeightGrains = initial.bulletWeightGrains,
                unitSystem = initial.unitSystem,
            ).addCustomDistance(350f)

            val convertedMetric = trajectoryBridge.convertUnitSystem(baseRequest, MeasurementUnitSystem.METRIC)
            assertEquals(MeasurementUnitSystem.METRIC, convertedMetric.unitSystem)
            assertEquals(1, convertedMetric.customDistancesCount)
            assertEquals(MeasurementUnitSystem.IMPERIAL, settingsBridge.observeUserSettings().first().unitSystem)

            val metricRequest = IosTrajectoryRequestBuilder(
                ammoPresetName = "CREEDMOOR_65",
                zeroDistance = 100f,
                muzzleVelocityMps = 825f,
                ballisticCoefficientG1 = 0.625f,
                sightHeightInches = 1.50f,
                riserHeightInches = 0f,
                bulletWeightGrains = 140f,
                unitSystem = MeasurementUnitSystem.METRIC,
            )
                .addCustomDistance(350f)
                .addOverride(ProfileOverride.AMMO_PRESET)
                .addOverride(ProfileOverride.UNIT_SYSTEM)

            val outcome = trajectoryBridge.calculate(metricRequest)
            val success = assertIs<IosTrajectoryOutcome.Success>(outcome)
            assertTrue(success.points.any { it.isCustomDistance && kotlin.math.abs(it.distance - 350f) < 0.01f })
            assertTrue(success.denseCurvePoints.isNotEmpty())
            assertTrue(success.defaultCsv.contains("DISTANCE_M"))
            assertTrue(success.defaultCsv.contains("\r\n"))

            val energyCsv = trajectoryBridge.encodeLiveCsv(
                request = metricRequest,
                columnNames = listOf("DISTANCE", "ELEVATION_ANGLE", "ENERGY"),
            )
            assertNotNull(energyCsv)
            assertTrue(energyCsv.contains("DISTANCE_M,ELEVATION_ANGLE_MOA,ENERGY_J"))
        } finally {
            graph.close()
        }
    }

    @OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
    @Test
    fun iosImageAdaptersAndFavoritesBridgeEnforceRetentionSyncAndStability() = runTest {
        val tempRoot = NSTemporaryDirectory().trimEnd('/')
        val suffix = Random.nextInt(100_000, 999_999)
        val cacheDir = "$tempRoot/ios-img-cache-$suffix"
        val externalPath = "$tempRoot/ios-external-$suffix.jpg"
        val sampleData = NSString.create(string = "sample-jpeg-bytes").dataUsingEncoding(NSUTF8StringEncoding)
        assertNotNull(sampleData)
        assertTrue(NSFileManager.defaultManager.createFileAtPath(externalPath, contents = sampleData, attributes = null))

        val imageFileRepo = IosImageFileRepository(cacheDir)
        val imageAcqRepo = IosImageAcquisitionRepository(imageFileRepo)

        val copiedUri = imageAcqRepo.copyUriToCache("file://$externalPath", prefix = "fav_")
        assertTrue(copiedUri.startsWith("file://"))
        assertTrue(copiedUri.contains("fav_"))
        val copiedPath = NSURL.URLWithString(copiedUri)?.path
        assertNotNull(copiedPath)
        assertTrue(copiedPath.startsWith("$cacheDir/"))
        assertTrue(NSFileManager.defaultManager.fileExistsAtPath(copiedPath))

        // Delete strictly confines to cacheDir and leaves external files untouched
        imageFileRepo.deleteTempImage("file://$externalPath")
        assertTrue(NSFileManager.defaultManager.fileExistsAtPath(externalPath))
        imageFileRepo.deleteTempImage(copiedUri)
        assertFalse(NSFileManager.defaultManager.fileExistsAtPath(copiedPath))

        // Missing/unreadable URI preserves original URI unchanged
        val missingUri = "file://$tempRoot/missing-$suffix.jpg"
        assertEquals(missingUri, imageAcqRepo.copyUriToCache(missingUri, prefix = "fav_"))

        val cameraTemp = imageAcqRepo.createCameraTempImage()
        assertNotNull(cameraTemp)
        val camPath = NSURL.URLWithString(cameraTemp.fileUriString)?.path
        assertNotNull(camPath)
        assertTrue(NSFileManager.defaultManager.fileExistsAtPath(camPath))

        val graph = IosHostBootstrap.createGraphForPaths(
            databasePath = "$tempRoot/ios-fav-bridge-$suffix.db",
            userSettingsPath = "$tempRoot/ios-fav-settings-$suffix.json",
        )
        val favoritesBridge = IosFavoritesBridge(graph)
        val settingsBridge = IosSettingsBridge(graph)

        try {
            val stability = favoritesBridge.calculateStability(
                bulletGrain = "140",
                caliberName = "CAL_65_CREEDMOOR",
                bulletLengthInches = "1.35",
                barrelTwistInches = "8.0",
                velocityValue = "2707",
                isVelocityMps = false,
            )
            assertTrue(stability.hasValue)
            assertTrue(stability.factor > 1.5f)

            val savedCopy = favoritesBridge.cacheImageUri("file://$externalPath", "profile_")
            assertTrue(savedCopy.contains("profile_"))

            val draft1 = IosProfileDraftInput(
                id = null,
                title = "Bergara 6.5 CM",
                rifleName = "Bergara HMR",
                gunTypeName = "BOLT_ACTION",
                caliberName = "CAL_65_CREEDMOOR",
                bulletGrain = "140",
                velocityFps = "825",
                velocityUnitName = "METERS_PER_SECOND",
                ballisticCoefficient = 0.625f,
                distanceYards = 100f,
                zeroDistanceYards = 100f,
                distanceUnitName = "METERS",
                unitSymbol = "cm",
                turretIncrementName = "MIL_TENTH",
                riserHeightInches = 0f,
                barrelTwistInches = 8.0f,
                bulletLengthInches = 1.35f,
                twistDirectionName = "RIGHT_HAND",
                notes = "ELD-M match load",
                imageUri = savedCopy,
            )
            assertEquals(IosProfileSaveOutcome.Success, favoritesBridge.saveProfile(draft1))

            // Duplicate title rejected cleanly
            val dupOutcome = favoritesBridge.saveProfile(draft1)
            val dupFailure = assertIs<IosProfileSaveOutcome.Failure>(dupOutcome)
            assertEquals(ProfileSaveError.DuplicateTitle, dupFailure.error)

            val profiles = favoritesBridge.observeFavorites().first()
            assertEquals(1, profiles.size)
            val savedProfile = profiles.first()
            assertEquals("Bergara 6.5 CM", savedProfile.title)
            assertEquals(savedCopy, savedProfile.imageUri)

            // Active profile syncs Settings unit preferences
            assertNull(favoritesBridge.selectActiveProfile(savedProfile.id))
            val syncedSettings = settingsBridge.observeUserSettings().first()
            assertEquals(DistanceUnit.METERS, syncedSettings.distanceUnit)
            assertEquals(VelocityUnit.METERS_PER_SECOND, syncedSettings.velocityUnit)

            // Deleting profile succeeds and removes it from favorites list
            assertTrue(favoritesBridge.deleteProfile(savedProfile.id).succeeded)
            assertTrue(favoritesBridge.observeFavorites().first().isEmpty())
        } finally {
            graph.close()
        }
    }

    @Test
    fun iosSensorsBleMatchExchangeAndSniperSolverContractsWorkEndToEnd() = runTest {
        val tempRoot = NSTemporaryDirectory().trimEnd('/')
        val suffix = Random.nextInt(100_000, 999_999)
        val graph = IosHostBootstrap.createGraphForPaths(
            databasePath = "$tempRoot/ios-sniper-match-$suffix.db",
            userSettingsPath = "$tempRoot/ios-sniper-match-settings-$suffix.json",
        )
        val matchBridge = IosMatchBridge(graph)
        val sniperBridge = IosSniperBridge(graph)
        val motionRepo = IosHostBootstrap.asCoreMotionRepository(graph)
        val bleRepo = IosHostBootstrap.asCoreBluetoothRepository(graph)

        try {
            assertNotNull(motionRepo)
            assertNotNull(bleRepo)

            motionRepo.publishReading(
                hasPressure = true,
                pressureHpa = 1005.5f,
                pitchDegrees = 4.5f,
                rollDegrees = -1.2f,
                azimuthDegrees = 180f,
                isBarometerAvailable = true,
                isOrientationAvailable = true,
            )
            val sensorSnap = sniperBridge.observeDeviceSensors().first()
            assertEquals(1005.5f, sensorSnap.stationPressureHpa)
            assertEquals(4.5f, sensorSnap.pitchInclineDegrees)

            // 1013.250 hPa = 1013250 = 0x000F7602 -> little endian 02760F00
            bleRepo.publishGattPayloadHex(
                deviceName = "Kestrel 5700",
                characteristicUuid = BleGattUuids.PRESSURE_CHARACTERISTIC,
                hexPayload = "02760F00",
            )
            val bleLive = sniperBridge.observeBleLiveData().first()
            assertNotNull(bleLive)
            assertEquals(1013.25f, bleLive.stationPressureHpa ?: 0f, 0.01f)

            // Match CRUD + strict wind validation + BSPEC1 QR export/import
            assertFalse(matchBridge.parseMatchWindInput("60", WindSpeedUnit.METERS_PER_SECOND).isValid)
            val validWind = matchBridge.parseMatchWindInput("10", WindSpeedUnit.MILES_PER_HOUR)
            assertTrue(validWind.isValid)
            assertTrue(validWind.hasCanonicalMps)

            val sectorId = matchBridge.createSector("PRS Finale")
            val stageId = matchBridge.createStageWithDefaultCard(
                sectorId = sectorId,
                name = "Stage 1",
                timeLimitSeconds = 90,
                description = "Rooftop",
                defaultCardName = "DOPE Card",
            )
            val sectors = matchBridge.observeSectorsWithStages().first()
            val cardId = sectors.first().stages.first().cards.first().card.id
            matchBridge.addTargetEntry(
                cardId = cardId,
                label = "T1",
                distanceMeters = 500f,
                inclinationDegrees = 2f,
                azimuthDegrees = 90f,
                hasWind = true,
                windSpeedMps = validWind.canonicalMps,
                hasWindClock = true,
                windDirectionClock = 3f,
            )

            val exportOutcome = assertIs<IosMatchExportOutcome.Success>(matchBridge.exportSectorCode(sectorId))
            assertTrue(exportOutcome.encoded.startsWith("BSPEC1:"))

            matchBridge.deleteSector(sectorId)
            assertTrue(matchBridge.observeSectorsWithStages().first().isEmpty())

            val importOutcome = assertIs<IosMatchImportOutcome.Success>(matchBridge.importSectorCode(exportOutcome.encoded))
            assertEquals("PRS Finale", importOutcome.sectorName)
            assertEquals(1, matchBridge.observeSectorsWithStages().first().size)
            matchBridge.deleteStage(stageId)

            // Sniper solver + WEZ + DA inversion + Truing
            assertEquals(4, sniperBridge.reticleDefinitions().size)
            val solution = sniperBridge.solveFiringSolution(
                distanceMeters = 500f,
                lookAngleDegrees = 0f,
                cantAngleDegrees = 0f,
                azimuthHeadingDegrees = 90f,
                targetSpeedMps = 0f,
                windSpeedAverageMps = 4.47f,
                windSpeedGustMps = 6.70f,
                windDirectionClockHour = 3f,
                stationPressureHpa = 1013.25f,
                temperatureCelsius = 15f,
                relativeHumidityPercent = 50f,
            )
            assertTrue(solution.elevationMil > 0f)
            assertTrue(solution.flightTimeSeconds > 0f)

            val wez = sniperBridge.runWezForScenario(
                distanceMeters = 500f,
                lookAngleDegrees = 0f,
                cantAngleDegrees = 0f,
                azimuthHeadingDegrees = 90f,
                targetSpeedMps = 0f,
                windSpeedAverageMps = 4.47f,
                windSpeedGustMps = 6.70f,
                windDirectionClockHour = 3f,
                stationPressureHpa = 1013.25f,
                temperatureCelsius = 15f,
                relativeHumidityPercent = 50f,
                silhouetteName = "IPSC_A_ZONE",
                aspectAngleDegrees = 0f,
                mvSdFps = 12f,
                rangeErrorSdPercent = 1.5f,
                windSpeedSdMps = 1.0f,
                riflePrecisionMoa = 0.75f,
                cantErrorSdDegrees = 0.5f,
                ballisticCoefficientSdPercent = 1.0f,
                aimingMethodIsDial = true,
            )
            assertEquals(1000, wez.totalRounds)
            assertEquals(1000, wez.impactCount)

            val daSuccess = assertIs<IosDensityAltitudeOutcome.Success>(
                sniperBridge.resolveDensityAltitudeInput(1000f, 20f, 50f),
            )
            assertTrue(daSuccess.atmosphere.stationPressureHpa in 300f..1200f)

            val truingSuccess = assertIs<IosTruingOutcome.Success>(
                sniperBridge.runTrajectoryTruing(
                    targetDistanceMeters = 450f,
                    observedElevationMil = solution.elevationMil,
                    isVelocityMode = true,
                    stationPressureHpa = 1013.25f,
                    temperatureCelsius = 15f,
                    relativeHumidityPercent = 50f,
                ),
            )
            assertTrue(truingSuccess.result.truedVelocityMps > 300f)
        } finally {
            graph.close()
        }
    }

    @Test
    fun iosTargetAnalysisScannerAndShotTimerAudioContractsWorkEndToEnd() = runTest {
        val tempRoot = NSTemporaryDirectory().trimEnd('/')
        val suffix = Random.nextInt(100_000, 999_999)
        val graph = IosHostBootstrap.createGraphForPaths(
            databasePath = "$tempRoot/ios-wave3-$suffix.db",
            userSettingsPath = "$tempRoot/ios-wave3-settings-$suffix.json",
        )
        val targetBridge = IosTargetBridge(graph)
        val timerBridge = IosShotTimerBridge(graph)
        val scanner = IosHostBootstrap.asVisionKitScannerEngine(graph)
        val timerController = IosHostBootstrap.asAvAudioShotTimerController(graph)

        try {
            assertNotNull(scanner)
            assertNotNull(timerController)

            var croppedInputUri: String? = null
            scanner.onCropImage = { sourceUri, _, _, _, _, _, _, _, _, _, _, _, _ ->
                croppedInputUri = sourceUri
                "$tempRoot/cropped-$suffix.jpg"
            }

            // Target calibration + group dispersion calculation + quad crop + session persistence
            val cal0 = targetBridge.observeActiveCalibration().first()
            val cal1 = targetBridge.placeCalibrationPoint(cal0, 0.2f, 0.5f, 1.0f)
            val cal2 = targetBridge.placeCalibrationPoint(cal1, 0.4f, 0.5f, 1.0f)
            assertTrue(cal2.hasP1 && cal2.hasP2)

            val impacts = listOf(
                IosImpactPointInput("i1", 0.50f, 0.50f),
                IosImpactPointInput("i2", 0.56f, 0.51f),
                IosImpactPointInput("i3", 0.53f, 0.55f),
            )
            val groupOutcome = assertIs<IosTargetGroupOutcome.Success>(
                targetBridge.calculateShotGroup(
                    impacts = impacts,
                    calibration = cal2,
                    hasAimPoint = true,
                    aimX = 0.50f,
                    aimY = 0.50f,
                    aspectRatio = 1.0f,
                ),
            )
            assertEquals(3, groupOutcome.result.shotCount)
            assertTrue(groupOutcome.result.extremeSpreadMOA > 0f)

            val defaultQuad = targetBridge.createDefaultCropQuad(800f, 600f, 800, 600)
            assertTrue(targetBridge.isConvexQuad(defaultQuad))
            val cropSuccess = assertIs<IosTargetImageOutcome.Success>(
                targetBridge.cropTargetDocument(
                    sourceUriString = "file://$tempRoot/raw.jpg",
                    quad = defaultQuad,
                    canvasWidth = 800f,
                    canvasHeight = 600f,
                    imageRotationDegrees = 0f,
                    applyMagicColor = true,
                ),
            )
            assertEquals("file://$tempRoot/raw.jpg", croppedInputUri)
            assertTrue(cropSuccess.uriString.contains("cropped-$suffix.jpg"))

            val bowtieQuad = IosTargetQuadSnapshot(0f, 0f, 100f, 100f, 100f, 0f, 0f, 100f)
            assertFalse(targetBridge.isConvexQuad(bowtieQuad))
            assertIs<IosTargetImageOutcome.Failure>(
                targetBridge.cropTargetDocument(
                    sourceUriString = "file://$tempRoot/raw.jpg",
                    quad = bowtieQuad,
                    canvasWidth = 800f,
                    canvasHeight = 600f,
                    imageRotationDegrees = 0f,
                    applyMagicColor = false,
                ),
            )

            val groupPayload = targetBridge.currentDefaultGroup().copy(
                impacts = impacts,
                result = groupOutcome.result,
            )
            val saveTargetOutcome = targetBridge.saveTargetSession(
                calibration = cal2,
                activeResult = groupOutcome.result,
                groups = listOf(groupPayload),
            )
            assertTrue(saveTargetOutcome.succeeded)

            // Shot Timer config normalization + AVAudio controller lifecycle + session persistence
            val normalizedCfg = timerBridge.normalizeConfig(
                delayModeName = com.eli.ballisticspec.core.model.StartDelayMode.INSTANT_0S.name,
                sensitivity = Float.NaN,
                lockoutMs = -25,
                hasParTime = true,
                parTimeMs = 3000L,
                hasStageTimeLimit = true,
                stageTimeLimitMs = 3200L,
                timingModeName = com.eli.ballisticspec.shottimer.domain.DrillTimingMode.CUSTOM.name,
                rangeEnvironmentName = RangeEnvironment.OUTDOOR_FAST.name,
                operatingModeName = TimerOperatingMode.LIVE_FIRE.name,
                drillPresetName = DrillPreset.CUSTOM.name,
                customRifleName = null,
                customCaliberName = null,
            )
            assertEquals(0.80f, normalizedCfg.sensitivityThreshold, 0.001f)
            assertEquals(100, normalizedCfg.echoLockoutMs)
            assertTrue(normalizedCfg.hasTimingConflict)
            assertEquals(4000L, timerBridge.suggestedStageTimeLimitMillis(3000L))

            var clockNs = 0L
            timerController.nowNanosProvider = { clockNs }
            timerBridge.startTimerStage(
                delayMs = 0L,
                sensitivity = 0.80f,
                lockoutMs = 100,
                hasParTime = true,
                parTimeMs = 3000L,
                rangeEnvironmentName = RangeEnvironment.OUTDOOR_FAST.name,
                operatingModeName = TimerOperatingMode.LIVE_FIRE.name,
                hasTargetShots = false,
                targetShots = 0,
                drillPresetName = DrillPreset.FREE_PRACTICE.name,
                hasStageTimeLimit = false,
                stageTimeLimitMs = 0L,
            )
            val recordingState = timerBridge.timerStageState().first { it is IosTimerStageSnapshot.Recording }
            assertIs<IosTimerStageSnapshot.Recording>(recordingState)

            clockNs = 500_000_000L
            val pcm = timerController.allocatePcmBuffer(1024)
            for (i in pcm.indices) {
                pcm[i] = if (i % 2 == 0) 0.5f else -0.5f
            }
            timerController.feedPcmChunk(pcm, pcm.size, 48_000, clockNs)
            val rmsLevel = timerBridge.liveRms().first { it.rms > 0f }
            assertTrue(rmsLevel.rms > 0f)

            timerBridge.stopTimerStage()
            val stopped = timerBridge.timerStageState().first { it is IosTimerStageSnapshot.Stopped }
            assertIs<IosTimerStageSnapshot.Stopped>(stopped)

            val splits = listOf(
                com.eli.ballisticspec.core.model.ShotRecord(
                    id = "s1",
                    sessionId = "sess-1",
                    shotNumber = 1,
                    splitTimeMillis = 1200L,
                    absoluteTimeMillis = 1200L,
                ),
                com.eli.ballisticspec.core.model.ShotRecord(
                    id = "s2",
                    sessionId = "sess-1",
                    shotNumber = 2,
                    splitTimeMillis = 250L,
                    absoluteTimeMillis = 1450L,
                ),
            )
            val splitMetrics = timerBridge.calculateSplits(splits)
            assertEquals(1450L, splitMetrics.totalTimeMs)
            assertEquals(1200L, splitMetrics.firstShotMs)
            assertEquals(250L, splitMetrics.bestSplitMs)

            val report = timerBridge.formatReport(
                drillName = DrillPreset.BILL_DRILL.displayName,
                displayRifleName = "AR-15",
                displayCaliberName = "5.56 NATO",
                totalTimeMs = 1450L,
                shotCount = 2,
                firstShotMs = 1200L,
                bestSplitMs = 250L,
                avgSplitMs = 250L,
                hasParTime = true,
                parTimeMillis = 3000L,
                splits = splits,
                hasStageTimeLimit = false,
                stageTimeLimitMillis = 0L,
            )
            assertTrue(report.contains("1.45s"))

            val savedTimerOutcome = timerBridge.saveSession(
                id = "sess-1",
                title = "Bill Drill Test",
                timestampEpochMillis = 1_700_000_000_000L,
                totalTimeMillis = 1450L,
                shotCount = 2,
                firstShotMillis = 1200L,
                averageSplitMillis = 250L,
                bestSplitMillis = 250L,
                worstSplitMillis = 250L,
                hasParTime = true,
                parTimeMillis = 3000L,
                sensitivityThreshold = 0.80f,
                echoLockoutMs = 100,
                rangeEnvironmentName = RangeEnvironment.OUTDOOR_FAST.name,
                operatingModeName = TimerOperatingMode.LIVE_FIRE.name,
                drillPresetName = DrillPreset.BILL_DRILL.name,
                fkProfileId = null,
                profileName = null,
                notes = "",
                shots = splits,
                hasStageTimeLimit = false,
                stageTimeLimitMillis = 0L,
                isDraft = false,
            )
            assertTrue(savedTimerOutcome.succeeded)
            assertEquals(1, timerBridge.observeSessions().first().size)
            assertTrue(timerBridge.deleteSession("sess-1").succeeded)
        } finally {
            timerController?.close()
            graph.close()
        }
    }

    private class FakeBlePeripheralRepository : BlePeripheralRepository {
        override val connectionState: StateFlow<BleConnectionState> =
            MutableStateFlow(BleConnectionState.DISCONNECTED)
        override val liveData: StateFlow<BlePeripheralData?> = MutableStateFlow(null)
        override fun startScan(): Flow<BleDeviceScanResult> = emptyFlow()
        override fun stopScan() = Unit
        override fun connect(deviceAddress: String) = Unit
        override fun disconnect() = Unit
    }

    private class FakeDeviceSensorRepository : DeviceSensorRepository {
        override fun observeSensors(): Flow<DeviceSensorSnapshot> = emptyFlow()
    }

    private class FakeDocumentScannerEngine : DocumentScannerEngine {
        override suspend fun applyDocumentScan(
            sourceImageUri: String,
            quad: PerspectiveQuad,
            canvasWidth: Float,
            canvasHeight: Float,
            imageRotationDegrees: Float,
            applyMagicColor: Boolean,
        ): String = sourceImageUri
    }

    private class FakeImageAcquisitionRepository : ImageAcquisitionRepository {
        override suspend fun copyUriToCache(sourceUriString: String, prefix: String): String = sourceUriString
        override fun createCameraTempImage(): CameraTempImage? = null
    }

    private class FakeImageFileRepository : ImageFileRepository {
        override suspend fun deleteTempImage(uriString: String?) = Unit
        override suspend fun copyUriToCache(
            sourceUriString: String,
            prefix: String,
        ): Result<String, DataError.LocalDatabase> = Result.Success(sourceUriString)
    }

    private class FakeShotTimerController : ShotTimerController {
        override val timerState: StateFlow<TimerState> = MutableStateFlow(TimerState.Idle)
        override val liveRmsFlow: Flow<Float> = emptyFlow()
        override fun startTimerStage(
            delayMs: Long,
            sensitivity: Float,
            lockoutMs: Int,
            parTimeMs: Long?,
            rangeEnvironment: RangeEnvironment,
            operatingMode: TimerOperatingMode,
            targetShots: Int?,
            drillPreset: DrillPreset,
            stageTimeLimitMs: Long?,
        ) = Unit
        override fun stopTimerStage() = Unit
        override fun resetTimerStage() = Unit
        override fun updateSensitivityThreshold(sensitivity: Float) = Unit
        override fun startSensitivityMonitoring(sensitivity: Float) = Unit
        override fun stopSensitivityMonitoring() = Unit
    }
}
