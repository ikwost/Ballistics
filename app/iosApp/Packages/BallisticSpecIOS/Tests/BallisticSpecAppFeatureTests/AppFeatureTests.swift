import BallisticSpecAppFeature
import BallisticSpecClients
import BallisticSpecDesignSystem
import BallisticSpecHitFactorFeature
import BallisticSpecMatchFeature
import BallisticSpecShotTimerFeature
import BallisticSpecSniperFeature
import ComposableArchitecture
import XCTest

@MainActor
final class AppFeatureTests: XCTestCase {
    func testDeepLinkParserMatchesExact24SpellingsAndRejectsMalformed() {
        let expectedMatches: [(String, AppDestination)] = [
            ("app://ballistics", .ballisticTable),
            ("app://ballistics/", .ballisticTable),
            ("app://hitfactor", .hitFactor),
            ("app://hitfactor/", .hitFactor),
            ("app://scoring", .hitFactor),
            ("app://scoring/", .hitFactor),
            ("app://shottimer", .shotTimer),
            ("app://shottimer/", .shotTimer),
            ("app://timer", .shotTimer),
            ("app://timer/", .shotTimer),
            ("app://sniper", .sniperMode),
            ("app://sniper/", .sniperMode),
            ("app://matches", .matchManagement),
            ("app://matches/", .matchManagement),
            ("app://match", .matchManagement),
            ("app://match/", .matchManagement),
            ("app://favorites", .favorites),
            ("app://favorites/", .favorites),
            ("app://profiles", .favorites),
            ("app://profiles/", .favorites),
            ("app://settings", .settings),
            ("app://settings/", .settings),
            ("app://target", .targetAnalysis),
            ("app://target/", .targetAnalysis),
        ]

        for (raw, expected) in expectedMatches {
            XCTAssertEqual(DeepLinkParser.parse(raw), expected, "Expected match for \(raw)")
        }

        let rejected = [
            "APP://target",
            "app://target?x=1",
            "app://target#frag",
            "app://target/extra",
            "https://target",
            "app://unknown",
            " app://target",
            "app://target ",
        ]
        for raw in rejected {
            XCTAssertNil(DeepLinkParser.parse(raw), "Expected nil for \(raw)")
        }
    }

    func testColdStartResolvesStartScreenAndLaterSettingsDoNotResetSelection() async {
        let (stream, continuation) = AsyncStream.makeStream(of: AppThemeSettings.self)

        let store = TestStore(initialState: AppFeature.State()) {
            AppFeature()
        } withDependencies: {
            $0.settingsClient.observeThemeSettings = { stream }
            $0.keepScreenOnClient.setEnabled = { _ in }
        }

        let task = await store.send(.task)

        let firstSettings = AppThemeSettings(
            themeMode: .dark,
            nightVisionColor: .amber,
            startRoute: .sniperMode,
            keepScreenOn: true
        )
        continuation.yield(firstSettings)

        await store.receive(\.settingsUpdated) {
            $0.hasResolvedInitialSettings = true
            $0.themeSettings = firstSettings
            $0.configuredRootDestination = .sniperMode
            $0.selectedDestination = .sniperMode
            $0.appliedKeepScreenOn = true
        }

        await store.send(.destinationSelected(.ballisticTable)) {
            $0.selectedDestination = .ballisticTable
        }

        let updatedSettings = AppThemeSettings(
            themeMode: .nightVision,
            nightVisionColor: .green,
            startRoute: .shotTimer,
            keepScreenOn: true
        )
        continuation.yield(updatedSettings)

        await store.receive(\.settingsUpdated) {
            $0.themeSettings = updatedSettings
        }

        continuation.finish()
        await task.finish()
    }

    func testWarmDeepLinkUpdatesDestinationAndIgnoresUnknown() async {
        let store = TestStore(
            initialState: AppFeature.State(
                selectedDestination: .ballisticTable,
                hasResolvedInitialSettings: true
            )
        ) {
            AppFeature()
        }

        await store.send(.deepLinkReceived("app://unknown"))
        await store.send(.deepLinkReceived("app://match/")) {
            $0.selectedDestination = .matchManagement
        }
    }

    func testThemeModeSelectedInvokesSettingsClient() async {
        let updated = expectation(description: "updateTheme called")
        let recorded = LockIsolated<(BallisticThemeMode, BallisticNightVisionColor)?>(nil)

        let store = TestStore(
            initialState: AppFeature.State(
                themeSettings: AppThemeSettings(
                    themeMode: .dark,
                    nightVisionColor: .amber,
                    startRoute: .targetAnalysis,
                    keepScreenOn: false
                )
            )
        ) {
            AppFeature()
        } withDependencies: {
            $0.settingsClient.updateTheme = { mode, color in
                recorded.setValue((mode, color))
                updated.fulfill()
            }
        }

        await store.send(.themeModeSelected(.nightVision)) {
            $0.themeSettings.themeMode = .nightVision
        }

        await fulfillment(of: [updated], timeout: 2.0)
        XCTAssertEqual(recorded.value?.0, .nightVision)
        XCTAssertEqual(recorded.value?.1, .amber)
    }

    func testNightVisionThemePreservesOledBlackAndExactBlend() {
        let tokens = BallisticThemeTokens.nightVision(palette: .red)
        XCTAssertTrue(tokens.isNightVision)
        XCTAssertEqual(tokens.background, BallisticRgbColor(red: 0, green: 0, blue: 0))
        XCTAssertEqual(tokens.primary, BallisticRgbColor(red: 255, green: 23, blue: 68))

        // surfaceContainer blends black (0,0,0) -> red (255,23,68) with fraction 0.12
        XCTAssertEqual(tokens.surfaceContainer, BallisticRgbColor(red: 31, green: 3, blue: 8))
    }

    func testOpenHitFactorFromTimerRoutesAndInitializesHitFactorPayload() async {
        let store = TestStore(initialState: AppFeature.State()) {
            AppFeature()
        } withDependencies: {
            $0.hitFactorClient = .previewValue
        }

        let payload = HitFactorHandoffPayload(
            initialTimeSeconds: 4.0,
            initialShotsCount: 10,
            sessionId: "timer-run-1"
        )
        await store.send(.openHitFactorFromTimer(payload)) {
            $0.selectedDestination = .hitFactor
        }
        await store.receive(\.hitFactor.initialize) {
            $0.hitFactor.hasInitialized = true
            $0.hitFactor.initialTimerSeconds = 4.0
            $0.hitFactor.initialShotsCount = 10
            $0.hitFactor.sessionId = "timer-run-1"
            $0.hitFactor.input = HitFactorInput(powerFactor: .minor, aHits: 10, stageTimeSeconds: 4.0)
            $0.hitFactor.rawTimeString = "4.00"
            $0.hitFactor.evaluation = HitFactorClient.previewValue.evaluate($0.hitFactor.input)
        }
        XCTAssertEqual(store.state.hitFactor.evaluation.hitFactor, 12.5, accuracy: 0.0001)
    }

    func testScenePhaseSynchronizesForegroundKeepScreenOnPreference() async {
        let recordedStates = LockIsolated<[Bool]>([])

        let store = TestStore(
            initialState: AppFeature.State(
                themeSettings: AppThemeSettings(
                    themeMode: .dark,
                    nightVisionColor: .red,
                    startRoute: .targetAnalysis,
                    keepScreenOn: true
                ),
                isSceneActive: true,
                appliedKeepScreenOn: false
            )
        ) {
            AppFeature()
        } withDependencies: {
            $0.keepScreenOnClient.setEnabled = { enabled in
                recordedStates.withValue { $0.append(enabled) }
            }
        }

        await store.send(.settingsUpdated(store.state.themeSettings)) {
            $0.hasResolvedInitialSettings = true
            $0.appliedKeepScreenOn = true
        }
        await store.send(.scenePhaseChanged(false)) {
            $0.isSceneActive = false
            $0.appliedKeepScreenOn = false
        }
        await store.send(.scenePhaseChanged(true)) {
            $0.isSceneActive = true
            $0.appliedKeepScreenOn = true
        }

        await store.finish()
        XCTAssertEqual(recordedStates.value, [true, false, true])
    }

    func testMatchStageDelegateSwitchesToSniperModeAndLoadsTargets() async {
        let solved = SniperSolutionSnapshot(
            elevationMil: 4.5,
            elevationMoa: 15.47,
            dialClicksElevation: 45,
            flightTimeSeconds: 0.92,
            remainingVelocityMps: 560,
            remainingVelocityFps: 1837,
            remainingVelocityMach: 1.65
        )
        let entry = MatchTargetEntrySnapshot(
            id: "entry-1",
            cardId: "card-1",
            label: "T1 Steel",
            distanceMeters: 720,
            inclinationDegrees: -3,
            azimuthDegrees: 45,
            windSpeedMps: 6.0,
            windDirectionClock: 9
        )
        let payload = MatchStageHandoffPayload(stageName: "Stage 1", entries: [entry])

        let store = TestStore(
            initialState: AppFeature.State(selectedDestination: .matchManagement)
        ) {
            AppFeature()
        } withDependencies: {
            $0.sniperClient.solveSolution = { _, _, _ in solved }
        }

        await store.send(.match(.delegate(.loadStageIntoSniper(payload)))) {
            $0.selectedDestination = .sniperMode
        }
        await store.receive(\.sniper.loadMatchStageTargets) {
            $0.sniper.activeStageName = "Stage 1"
            $0.sniper.stageTargets = [entry]
            $0.sniper.activeStageTargetId = "entry-1"
            $0.sniper.target.distanceMeters = 720
            $0.sniper.target.lookAngleDegrees = -3
            $0.sniper.target.azimuthHeadingDegrees = 45
            $0.sniper.wind.speedAverageMps = 6.0
            $0.sniper.wind.speedGustMps = 6.0 * 1.4
            $0.sniper.wind.directionClockHour = 9
            $0.sniper.isCalculatingSolution = true
        }
        await store.receive(\.sniper.solutionComputed) {
            $0.sniper.isCalculatingSolution = false
            $0.sniper.staleSolution = false
            $0.sniper.solution = solved
        }
    }

    func testShotTimerDelegateRoutesToHitFactorCalculator() async {
        let store = TestStore(
            initialState: AppFeature.State(selectedDestination: .shotTimer)
        ) {
            AppFeature()
        } withDependencies: {
            $0.hitFactorClient = .previewValue
        }

        let payload = HitFactorHandoffPayload(
            initialTimeSeconds: 3.45,
            initialShotsCount: 6,
            sessionId: "drill-123"
        )
        await store.send(.shotTimer(.delegate(.openHitFactor(payload))))
        await store.receive(\.openHitFactorFromTimer) {
            $0.selectedDestination = .hitFactor
        }
        await store.receive(\.hitFactor.initialize) {
            $0.hitFactor.hasInitialized = true
            $0.hitFactor.initialTimerSeconds = 3.45
            $0.hitFactor.initialShotsCount = 6
            $0.hitFactor.sessionId = "drill-123"
            $0.hitFactor.input = HitFactorInput(powerFactor: .minor, aHits: 6, stageTimeSeconds: 3.45)
            $0.hitFactor.rawTimeString = "3.45"
            $0.hitFactor.evaluation = HitFactorClient.previewValue.evaluate($0.hitFactor.input)
        }
    }
}
