import BallisticSpecClients
import BallisticSpecDesignSystem
import BallisticSpecLocalization
import BallisticSpecSharedBridge
import ComposableArchitecture
import Foundation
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

        let (settingsClient, hitFactorClient, ballisticsClient) = withDependencies {
            $0.configureLive(with: container)
        } operation: {
            @Dependency(\.settingsClient) var settings
            @Dependency(\.hitFactorClient) var hitFactor
            @Dependency(\.ballisticsClient) var ballistics
            return (settings, hitFactor, ballistics)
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

        // 5. Verify exhaustive SKIE onEnum(of:) mapping over sealed StringKey
        XCTAssertEqual(
            container.sampleMappedStringKeys(),
            [.settingsTitle, .settingsLoadFailed, .settingsSaveFailed]
        )

        try await container.close()
        try? FileManager.default.removeItem(atPath: tempDir)
    }
}
