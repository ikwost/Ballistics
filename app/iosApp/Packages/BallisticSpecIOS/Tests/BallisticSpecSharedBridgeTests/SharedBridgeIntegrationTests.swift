import BallisticSpecClients
import BallisticSpecDesignSystem
import BallisticSpecLocalization
import BallisticSpecSharedBridge
import ComposableArchitecture
import Foundation
import Shared
import XCTest

final class SharedBridgeIntegrationTests: XCTestCase {
    func testSharedGraphSettingsRoundTripHitFactorAndStringKeyEnumMapping() async throws {
        let tempDir = (NSTemporaryDirectory() as NSString).appendingPathComponent("bspec-\(UUID().uuidString)")
        try FileManager.default.createDirectory(atPath: tempDir, withIntermediateDirectories: true)
        let dbPath = (tempDir as NSString).appendingPathComponent("target.db")
        let settingsPath = (tempDir as NSString).appendingPathComponent("user_settings.json")

        let container = SharedGraphContainer.makeForPaths(
            databasePath: dbPath,
            userSettingsPath: settingsPath
        )

        let (settingsClient, hitFactorClient, ballisticsClient, profileClient, sectorClient, sniperClient) = withDependencies {
            $0.configureLive(with: container)
        } operation: {
            @Dependency(\.settingsClient) var settings
            @Dependency(\.hitFactorClient) var hitFactor
            @Dependency(\.ballisticsClient) var ballistics
            @Dependency(\.profileClient) var profile
            @Dependency(\.sectorClient) var sector
            @Dependency(\.sniperClient) var sniper
            return (settings, hitFactor, ballistics, profile, sector, sniper)
        }

        // 1. Observe initial settings stream, update theme, confirm roundtrip emission, reset.
        var iterator = settingsClient.observeThemeSettings().makeAsyncIterator()
        let initial = await iterator.next()
        XCTAssertNotNil(initial)

        try await settingsClient.updateTheme(.nightVision, .amber)
        let updated = await iterator.next()
        XCTAssertEqual(updated?.themeMode, .nightVision)
        XCTAssertEqual(updated?.nightVisionColor, .amber)

        try await settingsClient.resetSettings()
        let reset = await iterator.next()
        XCTAssertEqual(reset?.themeMode, .system)
        XCTAssertEqual(reset?.nightVisionColor, .red)

        // 2. Verify live HitFactorClient against Shared CalculateHitFactorUseCase + CalculateTacticalBreakEvenUseCase
        let score = hitFactorClient.calculateHitFactor(
            true,
            8,
            2,
            0,
            0,
            0,
            0,
            4.0
        )
        XCTAssertEqual(score.hitFactor, 12.0, accuracy: 0.0001)
        XCTAssertEqual(score.rawPoints, 48)
        XCTAssertEqual(score.totalHits, 10)

        let fullEval = hitFactorClient.evaluate(
            HitFactorInput(
                powerFactor: .major,
                aHits: 8,
                cHits: 2,
                stageTimeSeconds: 4.0
            )
        )
        XCTAssertEqual(fullEval.hitFactor, 12.0, accuracy: 0.0001)
        XCTAssertEqual(fullEval.rawPoints, 48)
        XCTAssertEqual(fullEval.maxPossiblePoints, 50)
        XCTAssertEqual(fullEval.totalHits, 10)
        XCTAssertEqual(fullEval.totalShots, 10)
        XCTAssertEqual(fullEval.cToABreakEvenSeconds, 1.0 / 12.0, accuracy: 0.0001)
        XCTAssertEqual(fullEval.missMakeupBreakEvenSeconds, 15.0 / 12.0, accuracy: 0.0001)
        XCTAssertEqual(fullEval.majorVsMinorDeltaPoints, 2)
        XCTAssertEqual(fullEval.majorVsMinorDeltaHitFactor, 0.5, accuracy: 0.0001)

        let zeroTimeEval = hitFactorClient.evaluate(
            HitFactorInput(powerFactor: .minor, aHits: 4, stageTimeSeconds: 0.0)
        )
        XCTAssertEqual(zeroTimeEval.hitFactor, 0.0, accuracy: 0.0001)
        XCTAssertEqual(zeroTimeEval.cToABreakEvenSeconds, 0.0, accuracy: 0.0001)

        let penaltyFloorEval = hitFactorClient.evaluate(
            HitFactorInput(powerFactor: .minor, aHits: 1, misses: 2, stageTimeSeconds: 5.0)
        )
        XCTAssertEqual(penaltyFloorEval.rawPoints, 0)
        XCTAssertEqual(penaltyFloorEval.hitFactor, 0.0, accuracy: 0.0001)

        // 3. Verify live SettingsClient full unit synchronization, language NFD search, and reset
        XCTAssertEqual(settingsClient.allLanguages().count, 71)
        XCTAssertEqual(settingsClient.searchLanguages("deutsch").first?.code, "de")
        XCTAssertEqual(settingsClient.searchLanguages("עברית").first?.code, "he")

        try await settingsClient.applyUnitSystemPreset(.metric)
        var metricSettings: UserSettingsSnapshot?
        for await snapshot in settingsClient.observeUserSettings() {
            if snapshot.unitSystem == .metric, snapshot.distanceUnit == .meters {
                metricSettings = snapshot
                break
            }
        }
        XCTAssertEqual(metricSettings?.unitSystem, .metric)
        XCTAssertEqual(metricSettings?.distanceUnit, .meters)

        try await settingsClient.changeScaleUnit(.inches)
        try await settingsClient.updateEnergyUnit(.joules)
        try await settingsClient.updateKeepScreenOn(true)
        try await settingsClient.updateLanguage("he")
        var customizedSettings: UserSettingsSnapshot?
        for await snapshot in settingsClient.observeUserSettings() {
            if snapshot.scaleUnit == .inches,
               snapshot.energyUnit == .joules,
               snapshot.keepScreenOn,
               snapshot.languageCode == "he" {
                customizedSettings = snapshot
                break
            }
        }
        XCTAssertEqual(customizedSettings?.scaleUnit, .inches)
        XCTAssertEqual(customizedSettings?.energyUnit, .joules)
        XCTAssertEqual(customizedSettings?.keepScreenOn, true)
        XCTAssertEqual(customizedSettings?.languageCode, "he")

        try await settingsClient.resetSettings()
        var postResetSettings: UserSettingsSnapshot?
        for await snapshot in settingsClient.observeUserSettings() {
            if snapshot.unitSystem == .imperial,
               snapshot.keepScreenOn == false,
               snapshot.languageCode == "" {
                postResetSettings = snapshot
                break
            }
        }
        XCTAssertEqual(postResetSettings?.unitSystem, .imperial)
        XCTAssertEqual(postResetSettings?.keepScreenOn, false)
        XCTAssertEqual(postResetSettings?.languageCode, "")

        // 4. Verify live BallisticsClient resolution, calculation, unit conversion, and CSV export
        let trajectory = try await ballisticsClient.summarizeDefault()
        XCTAssertGreaterThan(trajectory.pointCount, 0)

        let initialRequest = try await ballisticsClient.resolveInitialRequest()
        XCTAssertEqual(initialRequest.unitSystem, .imperial)

        XCTAssertNil(ballisticsClient.parseCustomDistance("0"))
        XCTAssertNil(ballisticsClient.parseCustomDistance("2001"))
        XCTAssertEqual(ballisticsClient.parseCustomDistance("350"), 350)

        var metricRequest = ballisticsClient.convertUnitSystem(initialRequest, .metric)
        metricRequest.ammoPreset = .creedmoor65
        metricRequest.customDistances = [350]
        metricRequest.overrides.formUnion([.ammoPreset, .unitSystem])

        let calcSnapshot = try await ballisticsClient.calculate(metricRequest)
        XCTAssertTrue(calcSnapshot.points.contains(where: { $0.isCustomDistance && abs($0.distance - 350) < 0.01 }))
        XCTAssertTrue(calcSnapshot.defaultCsv.contains("DISTANCE_M"))
        XCTAssertEqual(postResetSettings?.unitSystem, .imperial)

        let energyCsv = try await ballisticsClient.encodeLiveCsv(
            metricRequest,
            [.distance, .elevationAngle, .energy]
        )
        XCTAssertTrue(energyCsv.contains("DISTANCE_M,ELEVATION_ANGLE_MOA,ENERGY_J"))

        // 5. Verify live ProfileClient + iOS Foundation ImageAcquisition/ImageFile adapters
        let sourceImgPath = (tempDir as NSString).appendingPathComponent("external_profile.jpg")
        try Data("test-jpeg".utf8).write(to: URL(fileURLWithPath: sourceImgPath))
        let cachedImgUri = try await profileClient.copyImageToCache("file://\(sourceImgPath)", "fav_")
        XCTAssertTrue(cachedImgUri.contains("fav_"))
        let missingImgUri = "file://\(tempDir)/nonexistent.jpg"
        let preservedUri = try await profileClient.copyImageToCache(missingImgUri, "fav_")
        XCTAssertEqual(preservedUri, missingImgUri)

        let stability = profileClient.calculateStability("140", .cal65Creedmoor, "1.35", "8.0", "2707", false)
        XCTAssertNotNil(stability.factor)
        XCTAssertEqual(stability.classification, .optimal)

        let draft = ProfileDraftInput(
            title: "Precision 6.5",
            rifleName: "Bergara HMR",
            gunType: .boltAction,
            caliber: .cal65Creedmoor,
            bulletGrain: "140",
            velocityValue: "825",
            velocityUnit: .metersPerSecond,
            ballisticCoefficient: 0.625,
            distanceValue: 100,
            zeroDistanceValue: 100,
            distanceUnit: .meters,
            scaleUnit: .centimeters,
            turretIncrement: .milTenth,
            barrelTwistInches: 8.0,
            bulletLengthInches: 1.35,
            notes: "Match load",
            imageUri: cachedImgUri
        )
        try await profileClient.saveProfile(draft)

        do {
            try await profileClient.saveProfile(draft)
            XCTFail("Expected duplicate title failure")
        } catch let failure as ProfileSaveFailureKind {
            XCTAssertEqual(failure, .duplicateTitle)
        }

        var savedList: [ShootingProfileSnapshot] = []
        for await profiles in profileClient.observeFavorites() {
            if !profiles.isEmpty {
                savedList = profiles
                break
            }
        }
        XCTAssertEqual(savedList.count, 1)
        let savedId = savedList[0].id
        XCTAssertEqual(savedList[0].imageUri, cachedImgUri)

        try await profileClient.selectActiveProfile(savedId)
        for await snapshot in settingsClient.observeUserSettings() {
            if snapshot.distanceUnit == .meters, snapshot.velocityUnit == .metersPerSecond {
                break
            }
        }

        let deleted = try await profileClient.deleteProfile(savedId)
        XCTAssertTrue(deleted)

        // 6. Verify live SectorClient (Room CRUD, MatchWindDraftState bounds, BSPEC1 export/import)
        XCTAssertFalse(sectorClient.parseWindSpeed("-1", .mps).isValid)
        XCTAssertFalse(sectorClient.parseWindSpeed("999", .mps).isValid)
        let validWind = sectorClient.parseWindSpeed("4.5", .mps)
        XCTAssertTrue(validWind.isValid)
        XCTAssertEqual(validWind.canonicalMps ?? 0, 4.5, accuracy: 0.01)

        let sectorId = try await sectorClient.createSector("Alpha Match")
        _ = try await sectorClient.createStage(sectorId, "Stage 1", 90, "Prone steel", "Main Card")
        var createdCardId: String?
        for await list in sectorClient.observeSectorsWithStages() {
            if let card = list.first(where: { $0.id == sectorId })?.stages.first?.cards.first {
                createdCardId = card.id
                break
            }
        }
        let cardId = try XCTUnwrap(createdCardId)
        let entryId = try await sectorClient.addTargetEntry(cardId, "T1", 600, -2, 45, 4.5, 3)
        XCTAssertFalse(entryId.isEmpty)

        let encodedMatch = try await sectorClient.exportSectorCode(sectorId)
        XCTAssertTrue(encodedMatch.hasPrefix("BSPEC1:"))
        try await sectorClient.deleteSector(sectorId)

        let importedMatch = try await sectorClient.importSectorCode(encodedMatch)
        XCTAssertEqual(importedMatch.sectorName, "Alpha Match")
        try await sectorClient.deleteSector(importedMatch.sectorId)

        // 7. Verify live SniperClient (3DOF solver, WEZ Monte Carlo, Truing, Density Altitude, Sensors, BLE)
        XCTAssertFalse(sniperClient.reticleDefinitions().isEmpty)
        let targetReq = SniperTargetRequest(distanceMeters: 600, lookAngleDegrees: 0, cantAngleDegrees: 0, azimuthHeadingDegrees: 90, targetSpeedMps: 0)
        let windInput = SniperWindInput(speedAverageMps: 4.5, speedGustMps: 6.3, directionClockHour: 3)
        let solution = try await sniperClient.solveSolution(targetReq, windInput, .seaLevel)
        XCTAssertGreaterThan(solution.elevationMil, 0)
        XCTAssertGreaterThan(solution.flightTimeSeconds, 0)

        let wez = try await sniperClient.runWez(targetReq, windInput, .seaLevel, WezRequestParameters())
        XCTAssertGreaterThan(wez.totalRounds, 0)
        XCTAssertFalse(wez.impacts.isEmpty)

        let sol450 = try await sniperClient.solveSolution(
            SniperTargetRequest(distanceMeters: 450, lookAngleDegrees: 0, cantAngleDegrees: 0, azimuthHeadingDegrees: 90, targetSpeedMps: 0),
            windInput,
            .seaLevel
        )
        let trued = try await sniperClient.runTruing(450, sol450.elevationMil, true, .seaLevel)
        XCTAssertTrue(trued.truedVelocityFps.isFinite)

        let daAtmo = try sniperClient.resolveDensityAltitude(1500, 20, 50)
        XCTAssertLessThan(daAtmo.stationPressureHpa, 1013.25)
        XCTAssertThrowsError(try sniperClient.resolveDensityAltitude(1500, 20, 120))

        let motionRepo = try XCTUnwrap(IosHostBootstrap.shared.asCoreMotionRepository(graph: container.graph))
        var sensorIter = sniperClient.observeSensors().makeAsyncIterator()
        motionRepo.publishReading(
            hasPressure: true,
            pressureHpa: 985.5,
            pitchDegrees: -4.0,
            rollDegrees: 1.5,
            azimuthDegrees: 120.0,
            isBarometerAvailable: true,
            isOrientationAvailable: true
        )
        var observedSensor: DeviceSensorReading?
        while let reading = await sensorIter.next() {
            if reading.isBarometerAvailable {
                observedSensor = reading
                break
            }
        }
        XCTAssertEqual(observedSensor?.stationPressureHpa ?? 0, 985.5, accuracy: 0.1)

        let bleRepo = try XCTUnwrap(IosHostBootstrap.shared.asCoreBluetoothRepository(graph: container.graph))
        var bleDataIter = sniperClient.observeBleLiveData().makeAsyncIterator()
        // GATT 0x2A6D little-endian uint32 0x000F4240 = 1,000,000 -> 1000.0 hPa
        bleRepo.publishGattPayloadHex(
            deviceName: "Kestrel 5700",
            characteristicUuid: "2A6D",
            hexPayload: "40420F00"
        )
        var observedBle: BleReadingSnapshot?
        while let ble = await bleDataIter.next() {
            if let ble {
                observedBle = ble
                break
            }
        }
        XCTAssertEqual(observedBle?.stationPressureHpa ?? 0, 1000.0, accuracy: 0.1)

        // 8. Verify exhaustive SKIE onEnum(of:) mapping over sealed StringKey
        XCTAssertEqual(
            container.sampleMappedStringKeys(),
            [.settingsTitle, .settingsLoadFailed, .settingsSaveFailed]
        )

        try await container.close()
        try? FileManager.default.removeItem(atPath: tempDir)
    }
}
