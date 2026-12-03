import BallisticSpecClients
import BallisticSpecSniperFeature
import ComposableArchitecture
import XCTest

@MainActor
final class SniperFeatureTests: XCTestCase {
    func testTaskSensorsBleWeatherWezAndMatchHandoff() async {
        let (sensorStream, sensorCont) = AsyncStream.makeStream(of: DeviceSensorReading.self)
        let (bleConnStream, bleConnCont) = AsyncStream.makeStream(of: BleConnectionStatus.self)
        let (bleDataStream, bleDataCont) = AsyncStream.makeStream(of: BleReadingSnapshot?.self)

        let solved = SniperSolutionSnapshot(
            elevationMil: 3.4,
            elevationMoa: 11.7,
            dialClicksElevation: 34,
            flightTimeSeconds: 0.68,
            remainingVelocityMps: 615,
            remainingVelocityFps: 2018,
            remainingVelocityMach: 1.81
        )
        let wezOut = WezSimulationSnapshot(hitsCount: 860, hitProbabilityPercent: 86.0)

        let store = TestStore(initialState: SniperFeature.State()) {
            SniperFeature()
        } withDependencies: {
            $0.settingsClient.observeUserSettings = { AsyncStream { $0.finish() } }
            $0.sniperClient.reticleDefinitions = { [.defaultMilDot] }
            $0.sniperClient.observeSensors = { sensorStream }
            $0.sniperClient.observeBleConnectionState = { bleConnStream }
            $0.sniperClient.observeBleLiveData = { bleDataStream }
            $0.sniperClient.solveSolution = { _, _, _ in solved }
            $0.sniperClient.runWez = { _, _, _, _ in wezOut }
            $0.sniperClient.fetchOnlineWeather = { _, _ in
                SniperAtmosphereSnapshot(stationPressureHpa: 930, temperatureCelsius: 22, relativeHumidityPercent: 40)
            }
        }

        let task = await store.send(.task) {
            $0.hasLoaded = true
            $0.isCalculatingSolution = true
        }
        await store.receive(\.solutionComputed) {
            $0.isCalculatingSolution = false
            $0.solution = solved
        }

        sensorCont.yield(
            DeviceSensorReading(stationPressureHpa: 998.5, pitchInclineDegrees: 5.0, rollCantDegrees: 1.0, azimuthHeadingDegrees: 120, isBarometerAvailable: true, isOrientationAvailable: true)
        )
        await store.receive(\.sensorReadingUpdated) {
            $0.latestSensor = DeviceSensorReading(stationPressureHpa: 998.5, pitchInclineDegrees: 5.0, rollCantDegrees: 1.0, azimuthHeadingDegrees: 120, isBarometerAvailable: true, isOrientationAvailable: true)
            $0.target.lookAngleDegrees = 5.0
            $0.target.cantAngleDegrees = 1.0
            $0.target.azimuthHeadingDegrees = 120
            $0.atmosphere.stationPressureHpa = 998.5
            $0.staleSolution = true
            $0.isCalculatingSolution = true
        }
        await store.receive(\.solutionComputed) {
            $0.isCalculatingSolution = false
            $0.staleSolution = false
        }

        // BLE live range and wind auto-populate unlocked HUD
        bleConnCont.yield(.connected)
        await store.receive(\.bleConnectionUpdated) {
            $0.bleStatus = .connected
        }
        bleDataCont.yield(BleReadingSnapshot(deviceName: "Kestrel", windSpeedMps: 5.0, targetRangeMeters: 600))
        await store.receive(\.bleLiveDataUpdated) {
            $0.bleLiveData = BleReadingSnapshot(deviceName: "Kestrel", windSpeedMps: 5.0, targetRangeMeters: 600)
            $0.wind.speedAverageMps = 5.0
            $0.wind.speedGustMps = 7.0
            $0.target.distanceMeters = 600
            $0.isCalculatingSolution = true
        }
        await store.receive(\.solutionComputed) {
            $0.isCalculatingSolution = false
        }

        // APP-12 Match stage handoff populates target strip and recalculates
        let entry = MatchTargetEntrySnapshot(id: "e1", cardId: "c1", label: "T1", distanceMeters: 720, inclinationDegrees: -3, azimuthDegrees: 45, windSpeedMps: 6.0, windDirectionClock: 9)
        await store.send(.loadMatchStageTargets(MatchStageHandoffPayload(stageName: "Stage 1", entries: [entry]))) {
            $0.activeStageName = "Stage 1"
            $0.stageTargets = [entry]
            $0.activeStageTargetId = "e1"
            $0.target.distanceMeters = 720
            $0.target.lookAngleDegrees = -3
            $0.target.azimuthHeadingDegrees = 45
            $0.wind.speedAverageMps = 6.0
            $0.wind.speedGustMps = 6.0 * 1.4
            $0.wind.directionClockHour = 9
            $0.isCalculatingSolution = true
        }
        await store.receive(\.solutionComputed) {
            $0.isCalculatingSolution = false
        }

        await store.send(.setWezSheetPresented(true)) {
            $0.isWezSheetPresented = true
            $0.isRunningWez = true
        }
        await store.receive(\.wezCompleted) {
            $0.isRunningWez = false
            $0.wezResult = wezOut
        }

        sensorCont.finish()
        bleConnCont.finish()
        bleDataCont.finish()
        await task.finish()
    }

    func testCountdownDensityAltitudeAndTruingValidation() async {
        let clock = TestClock()
        let truingOut = TruingResultSnapshot(
            originalVelocityFps: 2600,
            truedVelocityFps: 2650,
            originalVelocityMps: 792.48,
            truedVelocityMps: 807.72,
            originalBc: 0.496,
            truedBc: 0.496,
            simulatedElevationMil: 3.1,
            targetElevationMil: 3.1,
            isConverged: true
        )

        let store = TestStore(initialState: SniperFeature.State()) {
            SniperFeature()
        } withDependencies: {
            $0.continuousClock = clock
            $0.sniperClient.resolveDensityAltitude = { _, _, hum in
                if hum > 100 { throw SniperDensityAltitudeErrorKind.invalidHumidity }
                return SniperAtmosphereSnapshot(stationPressureHpa: 900, temperatureCelsius: 25, relativeHumidityPercent: hum)
            }
            $0.sniperClient.solveSolution = { _, _, _ in .empty }
            $0.sniperClient.runTruing = { _, _, _, _ in truingOut }
        }

        await store.send(.toggleCountdown) {
            $0.isCountdownRunning = true
        }
        await clock.advance(by: .seconds(2))
        await store.receive(\.countdownTick) {
            $0.countdownSecondsRemaining = 89
        }
        await store.receive(\.countdownTick) {
            $0.countdownSecondsRemaining = 88
        }
        await store.send(.resetCountdown) {
            $0.isCountdownRunning = false
            $0.countdownSecondsRemaining = 90
        }

        await store.send(.setDensityAltitudeSheetPresented(true)) {
            $0.isDensityAltitudeSheetPresented = true
        }
        await store.send(.daHumidityInputChanged("150")) {
            $0.daHumidityInput = "150"
        }
        await store.send(.applyDensityAltitude) {
            $0.daErrorKey = "sniper_da_error_invalid_humidity"
        }

        await store.send(.setTruingSheetPresented(true)) {
            $0.isTruingSheetPresented = true
        }
        await store.send(.runTruing) {
            $0.isRunningTruing = true
        }
        await store.receive(\.truingCompleted) {
            $0.isRunningTruing = false
            $0.truingResult = truingOut
        }
    }
}
