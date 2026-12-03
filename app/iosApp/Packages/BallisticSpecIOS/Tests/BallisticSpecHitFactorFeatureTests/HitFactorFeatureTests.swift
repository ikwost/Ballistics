import BallisticSpecClients
import BallisticSpecHitFactorFeature
import ComposableArchitecture
import XCTest

@MainActor
final class HitFactorFeatureTests: XCTestCase {
    func testOnAppearAndMajorMinorSwitching() async {
        let store = TestStore(initialState: HitFactorFeature.State()) {
            HitFactorFeature()
        } withDependencies: {
            $0.hitFactorClient = .previewValue
        }

        await store.send(.onAppear) {
            $0.hasInitialized = true
            $0.evaluation = HitFactorClient.previewValue.evaluate($0.input)
        }

        await store.send(.increment(.alpha)) {
            $0.input.aHits = 1
            $0.evaluation = HitFactorClient.previewValue.evaluate($0.input)
        }

        await store.send(.increment(.charlie)) {
            $0.input.cHits = 1
            $0.evaluation = HitFactorClient.previewValue.evaluate($0.input)
        }
        XCTAssertEqual(store.state.evaluation.rawPoints, 8)
        XCTAssertEqual(store.state.evaluation.hitFactor, 1.6, accuracy: 0.0001)

        await store.send(.powerFactorSelected(.major)) {
            $0.input.powerFactor = .major
            $0.evaluation = HitFactorClient.previewValue.evaluate($0.input)
        }
        XCTAssertEqual(store.state.evaluation.rawPoints, 9)
        XCTAssertEqual(store.state.evaluation.cPoints, 4)
        XCTAssertEqual(store.state.evaluation.hitFactor, 1.8, accuracy: 0.0001)
    }

    func testAllZonesIncrementDecrementFloorSaturationAndReset() async {
        let store = TestStore(initialState: HitFactorFeature.State()) {
            HitFactorFeature()
        } withDependencies: {
            $0.hitFactorClient = .previewValue
        }

        await store.send(.increment(.alpha)) {
            $0.input.aHits = 1
            $0.evaluation = HitFactorClient.previewValue.evaluate($0.input)
        }
        await store.send(.increment(.delta)) {
            $0.input.dHits = 1
            $0.evaluation = HitFactorClient.previewValue.evaluate($0.input)
        }
        await store.send(.increment(.miss)) {
            $0.input.misses = 1
            $0.evaluation = HitFactorClient.previewValue.evaluate($0.input)
        }
        await store.send(.increment(.noShoot)) {
            $0.input.noShoots = 1
            $0.evaluation = HitFactorClient.previewValue.evaluate($0.input)
        }
        await store.send(.increment(.procedural)) {
            $0.input.procedurals = 1
            $0.evaluation = HitFactorClient.previewValue.evaluate($0.input)
        }
        XCTAssertEqual(store.state.evaluation.totalPenalties, 30)
        XCTAssertEqual(store.state.evaluation.rawPoints, 0)

        await store.send(.decrement(.miss)) {
            $0.input.misses = 0
            $0.evaluation = HitFactorClient.previewValue.evaluate($0.input)
        }
        // Decrement at zero is a no-op
        await store.send(.decrement(.miss))

        await store.send(.resetScores) {
            $0.input.aHits = 0
            $0.input.dHits = 0
            $0.input.noShoots = 0
            $0.input.procedurals = 0
            $0.evaluation = HitFactorClient.previewValue.evaluate($0.input)
        }

        // Saturation cap at Int32.max
        let maxStore = TestStore(
            initialState: HitFactorFeature.State(
                input: HitFactorInput(aHits: Int(Int32.max))
            )
        ) {
            HitFactorFeature()
        } withDependencies: {
            $0.hitFactorClient = .previewValue
        }
        await maxStore.send(.increment(.alpha)) {
            $0.evaluation = HitFactorClient.previewValue.evaluate($0.input)
        }
        XCTAssertEqual(maxStore.state.input.aHits, Int(Int32.max))
    }

    func testStageTimeClampingNonFiniteCommaAndInvalidDraft() async {
        let store = TestStore(initialState: HitFactorFeature.State()) {
            HitFactorFeature()
        } withDependencies: {
            $0.hitFactorClient = .previewValue
        }

        await store.send(.increment(.alpha)) {
            $0.input.aHits = 1
            $0.evaluation = HitFactorClient.previewValue.evaluate($0.input)
        }

        // Non-finite inputs are ignored
        await store.send(.setStageTime(.nan))
        await store.send(.setStageTime(.infinity))

        // Clamp lower and upper bounds
        await store.send(.setStageTime(0.001)) {
            $0.input.stageTimeSeconds = 0.01
            $0.rawTimeString = "0.01"
            $0.evaluation = HitFactorClient.previewValue.evaluate($0.input)
        }
        await store.send(.setStageTime(1500.0)) {
            $0.input.stageTimeSeconds = 999.99
            $0.rawTimeString = "999.99"
            $0.evaluation = HitFactorClient.previewValue.evaluate($0.input)
        }

        // Comma decimal input
        await store.send(.rawTimeStringChanged("4,25")) {
            $0.rawTimeString = "4,25"
            $0.input.stageTimeSeconds = 4.25
            $0.evaluation = HitFactorClient.previewValue.evaluate($0.input)
        }

        // Invalid text keeps last valid stageTimeSeconds while preserving typed raw draft
        await store.send(.rawTimeStringChanged("abc")) {
            $0.rawTimeString = "abc"
        }
        XCTAssertEqual(store.state.input.stageTimeSeconds, 4.25, accuracy: 0.0001)

        // Zero string sets stageTimeSeconds to 0 and hitFactor to 0
        await store.send(.rawTimeStringChanged("0")) {
            $0.rawTimeString = "0"
            $0.input.stageTimeSeconds = 0.0
            $0.evaluation = HitFactorClient.previewValue.evaluate($0.input)
        }
        XCTAssertEqual(store.state.evaluation.hitFactor, 0.0, accuracy: 0.0001)
    }

    func testTimerHandoffIdempotencyDistinctPayloadAndResetToTimer() async {
        let store = TestStore(initialState: HitFactorFeature.State()) {
            HitFactorFeature()
        } withDependencies: {
            $0.hitFactorClient = .previewValue
        }

        let payloadA = HitFactorHandoffPayload(
            initialTimeSeconds: 3.456,
            initialShotsCount: 6,
            sessionId: nil
        )
        await store.send(.initialize(payloadA)) {
            $0.hasInitialized = true
            $0.initialTimerSeconds = 3.46
            $0.initialShotsCount = 6
            $0.sessionId = nil
            $0.input = HitFactorInput(powerFactor: .minor, aHits: 6, stageTimeSeconds: 3.46)
            $0.rawTimeString = "3.46"
            $0.evaluation = HitFactorClient.previewValue.evaluate($0.input)
        }

        // User modifies state
        await store.send(.adjustStageTime(1.0)) {
            $0.input.stageTimeSeconds = 4.46
            $0.rawTimeString = "4.46"
            $0.evaluation = HitFactorClient.previewValue.evaluate($0.input)
        }

        // Same payload must NOT overwrite user edits (APP-11 idempotency)
        await store.send(.initialize(payloadA))
        XCTAssertEqual(store.state.input.stageTimeSeconds, 4.46, accuracy: 0.0001)

        // Reset back to captured timer value
        await store.send(.resetToInitialTimer) {
            $0.input.stageTimeSeconds = 3.46
            $0.rawTimeString = "3.46"
            $0.evaluation = HitFactorClient.previewValue.evaluate($0.input)
        }

        // Distinct payload with non-positive time falls back to 5.00 with initialTimerSeconds = nil
        let payloadB = HitFactorHandoffPayload(
            initialTimeSeconds: -1.0,
            initialShotsCount: 4,
            sessionId: "sess-2"
        )
        await store.send(.initialize(payloadB)) {
            $0.initialTimerSeconds = nil
            $0.initialShotsCount = 4
            $0.sessionId = "sess-2"
            $0.input = HitFactorInput(powerFactor: .minor, aHits: 4, stageTimeSeconds: 5.0)
            $0.rawTimeString = "5.00"
            $0.evaluation = HitFactorClient.previewValue.evaluate($0.input)
        }

        await store.send(.toggleTacticalExpanded) {
            $0.isTacticalExpanded = true
        }
    }

    func testShareFormatterIncludesBreakEvenOnlyWhenHitFactorPositive() {
        let input = HitFactorInput(powerFactor: .major, aHits: 8, cHits: 2, stageTimeSeconds: 4.0)
        let eval = HitFactorClient.previewValue.evaluate(input)
        let report = HitFactorShareFormatter.generateReport(
            input: input,
            evaluation: eval,
            locale: Locale(identifier: "en")
        )
        XCTAssertTrue(report.contains("12.0000"))
        XCTAssertTrue(report.contains("Major Power Factor"))
        XCTAssertTrue(report.contains("⚡"))

        let zeroEval = HitFactorEvaluation.zero
        let zeroReport = HitFactorShareFormatter.generateReport(
            input: HitFactorInput(stageTimeSeconds: 0.0),
            evaluation: zeroEval,
            locale: Locale(identifier: "en")
        )
        XCTAssertTrue(zeroReport.contains("0.0000"))
        XCTAssertFalse(zeroReport.contains("⚡"))
    }
}
