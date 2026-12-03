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

        // 3. Verify default trajectory calculation via Shared IosTrajectoryBridge
        let trajectory = try await ballisticsClient.summarizeDefault()
        XCTAssertGreaterThan(trajectory.pointCount, 0)

        // 4. Verify exhaustive SKIE onEnum(of:) mapping over sealed StringKey
        XCTAssertEqual(
            container.sampleMappedStringKeys(),
            [.settingsTitle, .settingsLoadFailed, .settingsSaveFailed]
        )

        try await container.close()
        try? FileManager.default.removeItem(atPath: tempDir)
    }
}
