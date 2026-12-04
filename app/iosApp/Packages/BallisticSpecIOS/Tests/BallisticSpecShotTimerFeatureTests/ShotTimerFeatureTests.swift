import BallisticSpecClients
@testable import BallisticSpecShotTimerFeature
import ComposableArchitecture
import XCTest

@MainActor
final class ShotTimerFeatureTests: XCTestCase {
    func testStageRecordingSaveAndHitFactorHandoff() async {
        let stageCont = AsyncStream<ShotTimerStageStateSnapshot>.makeStream()
        let rmsCont = AsyncStream<Float>.makeStream()
        let savedSessions = LockIsolated<[ShotTimerSessionSnapshot]>([])

        let shot1 = ShotTimerShotRecordSnapshot(
            id: "s1",
            sessionId: "run-1",
            shotNumber: 1,
            splitTimeMillis: 1200,
            absoluteTimeMillis: 1200
        )
        let shot2 = ShotTimerShotRecordSnapshot(
            id: "s2",
            sessionId: "run-1",
            shotNumber: 2,
            splitTimeMillis: 350,
            absoluteTimeMillis: 1550
        )

        let store = TestStore(initialState: ShotTimerFeature.State()) {
            ShotTimerFeature()
        } withDependencies: {
            $0.uuid = .incrementing
            $0.date = .constant(Date(timeIntervalSince1970: 1_700_000_000))
            $0.shotTimerClient = .previewValue
            $0.shotTimerClient.observeStageState = { stageCont.stream }
            $0.shotTimerClient.observeLiveRms = { rmsCont.stream }
            $0.shotTimerClient.saveSession = { session, isDraft in
                if !isDraft {
                    savedSessions.withValue { $0.append(session) }
                }
            }
        }

        let task = await store.send(.task)

        await store.send(.startTapped)
        stageCont.continuation.yield(.recording(elapsedMillis: 1550, shotCount: 2, currentSplits: [shot1, shot2]))
        await store.receive(\.stageStateUpdated) {
            $0.stageState = .recording(elapsedMillis: 1550, shotCount: 2, currentSplits: [shot1, shot2])
        }

        // Unsaved handoff sends sessionId == nil (APP-11)
        await store.send(.sendToHitFactorTapped)
        await store.receive(
            .delegate(
                .openHitFactor(
                    HitFactorHandoffPayload(
                        initialTimeSeconds: 1.55,
                        initialShotsCount: 2,
                        sessionId: nil
                    )
                )
            )
        )

        // Save drill populates savedSessionId, and subsequent handoff includes it
        await store.send(.saveDrillTapped)
        await store.receive(\.saveDrillSucceeded) {
            $0.savedSessionId = "00000000-0000-0000-0000-000000000000"
            $0.statusMessageKey = "shot_timer_save_success"
        }
        XCTAssertEqual(savedSessions.value.count, 1)

        await store.send(.sendToHitFactorTapped)
        await store.receive(
            .delegate(
                .openHitFactor(
                    HitFactorHandoffPayload(
                        initialTimeSeconds: 1.55,
                        initialShotsCount: 2,
                        sessionId: "00000000-0000-0000-0000-000000000000"
                    )
                )
            )
        )

        stageCont.continuation.finish()
        rmsCont.continuation.finish()
        await task.finish()
    }

    func testCustomTimingConflictDetectionAndOneTapFix() async {
        let store = TestStore(initialState: ShotTimerFeature.State()) {
            ShotTimerFeature()
        } withDependencies: {
            $0.shotTimerClient = .previewValue
            $0.shotTimerClient.normalizeConfig = { cfg in
                var updated = cfg
                if let par = cfg.parTimeMillis, let lim = cfg.stageTimeLimitMillis {
                    updated.hasTimingConflict = lim <= par + 300
                } else {
                    updated.hasTimingConflict = false
                }
                return updated
            }
        }

        await store.send(.setTimingSheetPresented(true)) {
            $0.isTimingSheetPresented = true
        }
        await store.send(.parSecondsInputChanged("3.00")) {
            $0.parSecondsInput = "3.00"
        }
        await store.send(.limitSecondsInputChanged("3.20")) {
            $0.limitSecondsInput = "3.20"
        }
        await store.send(.applyCustomTiming) {
            $0.config.timingMode = .custom
            $0.config.parTimeMillis = 3000
            $0.config.stageTimeLimitMillis = 3200
            $0.config.hasTimingConflict = true
        }

        await store.send(.fixTimingConflictTapped) {
            $0.config.stageTimeLimitMillis = 4000
            $0.config.hasTimingConflict = false
            $0.limitSecondsInput = "4.00"
        }
    }
}
