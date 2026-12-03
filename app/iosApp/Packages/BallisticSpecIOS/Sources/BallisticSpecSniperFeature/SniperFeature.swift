import BallisticSpecClients
import ComposableArchitecture
import Foundation

@Reducer
public struct SniperFeature {
    @ObservableState
    public struct State: Equatable {
        public var target: SniperTargetRequest
        public var wind: SniperWindInput
        public var atmosphere: SniperAtmosphereSnapshot
        public var solution: SniperSolutionSnapshot
        public var isCalculatingSolution: Bool
        public var staleSolution: Bool
        public var hasLoaded: Bool

        // Optics & Reticle
        public var reticles: [ReticleDefinitionSnapshot]
        public var selectedReticleId: String
        public var reticleZoom: Float
        public var illumination: SniperIlluminationMode
        public var dialedElevationClicks: Int
        public var dialedWindageClicks: Int

        // Units (observed reactively from global Settings)
        public var distanceUnit: BallisticDistanceUnit
        public var windSpeedUnit: BallisticWindSpeedUnit
        public var temperatureUnit: BallisticTemperatureUnit
        public var pressureUnit: BallisticPressureUnit
        public var energyUnit: BallisticEnergyUnit

        // Match Stage Targets Handoff (APP-12)
        public var activeStageName: String?
        public var stageTargets: [MatchTargetEntrySnapshot]
        public var activeStageTargetId: String?

        // Stage Countdown
        public var countdownSecondsRemaining: Int
        public var isCountdownRunning: Bool

        // Sensors & BLE
        public var sensorsLocked: Bool
        public var latestSensor: DeviceSensorReading?
        public var bleStatus: BleConnectionStatus
        public var bleDevices: [BleDeviceInfo]
        public var bleLiveData: BleReadingSnapshot?
        public var isSensorSheetPresented: Bool
        public var isFetchingWeather: Bool
        public var weatherErrorKey: String?

        // Density Altitude Sheet
        public var isDensityAltitudeSheetPresented: Bool
        public var daMetersInput: String
        public var daTempCInput: String
        public var daHumidityInput: String
        public var daErrorKey: String?

        // WEZ Sheet
        public var isWezSheetPresented: Bool
        public var wezParameters: WezRequestParameters
        public var wezResult: WezSimulationSnapshot?
        public var isRunningWez: Bool

        // Trajectory Truing Sheet
        public var isTruingSheetPresented: Bool
        public var truingDistanceMeters: String
        public var truingObservedMil: String
        public var truingIsVelocityMode: Bool
        public var truingResult: TruingResultSnapshot?
        public var truingErrorMessage: String?
        public var isRunningTruing: Bool

        public var selectedReticle: ReticleDefinitionSnapshot {
            reticles.first(where: { $0.id == selectedReticleId }) ?? reticles.first ?? .defaultMilDot
        }

        public init(
            target: SniperTargetRequest = SniperTargetRequest(),
            wind: SniperWindInput = SniperWindInput(),
            atmosphere: SniperAtmosphereSnapshot = .seaLevel,
            solution: SniperSolutionSnapshot = .empty,
            isCalculatingSolution: Bool = false,
            staleSolution: Bool = false,
            hasLoaded: Bool = false,
            reticles: [ReticleDefinitionSnapshot] = [.defaultMilDot],
            selectedReticleId: String = "mil_dot",
            reticleZoom: Float = 1.0,
            illumination: SniperIlluminationMode = .off,
            dialedElevationClicks: Int = 0,
            dialedWindageClicks: Int = 0,
            distanceUnit: BallisticDistanceUnit = .meters,
            windSpeedUnit: BallisticWindSpeedUnit = .mps,
            temperatureUnit: BallisticTemperatureUnit = .celsius,
            pressureUnit: BallisticPressureUnit = .hPa,
            energyUnit: BallisticEnergyUnit = .joules,
            activeStageName: String? = nil,
            stageTargets: [MatchTargetEntrySnapshot] = [],
            activeStageTargetId: String? = nil,
            countdownSecondsRemaining: Int = 90,
            isCountdownRunning: Bool = false,
            sensorsLocked: Bool = false,
            latestSensor: DeviceSensorReading? = nil,
            bleStatus: BleConnectionStatus = .disconnected,
            bleDevices: [BleDeviceInfo] = [],
            bleLiveData: BleReadingSnapshot? = nil,
            isSensorSheetPresented: Bool = false,
            isFetchingWeather: Bool = false,
            weatherErrorKey: String? = nil,
            isDensityAltitudeSheetPresented: Bool = false,
            daMetersInput: String = "0",
            daTempCInput: String = "15",
            daHumidityInput: String = "50",
            daErrorKey: String? = nil,
            isWezSheetPresented: Bool = false,
            wezParameters: WezRequestParameters = WezRequestParameters(),
            wezResult: WezSimulationSnapshot? = nil,
            isRunningWez: Bool = false,
            isTruingSheetPresented: Bool = false,
            truingDistanceMeters: String = "500",
            truingObservedMil: String = "3.20",
            truingIsVelocityMode: Bool = true,
            truingResult: TruingResultSnapshot? = nil,
            truingErrorMessage: String? = nil,
            isRunningTruing: Bool = false
        ) {
            self.target = target
            self.wind = wind
            self.atmosphere = atmosphere
            self.solution = solution
            self.isCalculatingSolution = isCalculatingSolution
            self.staleSolution = staleSolution
            self.hasLoaded = hasLoaded
            self.reticles = reticles
            self.selectedReticleId = selectedReticleId
            self.reticleZoom = reticleZoom
            self.illumination = illumination
            self.dialedElevationClicks = dialedElevationClicks
            self.dialedWindageClicks = dialedWindageClicks
            self.distanceUnit = distanceUnit
            self.windSpeedUnit = windSpeedUnit
            self.temperatureUnit = temperatureUnit
            self.pressureUnit = pressureUnit
            self.energyUnit = energyUnit
            self.activeStageName = activeStageName
            self.stageTargets = stageTargets
            self.activeStageTargetId = activeStageTargetId
            self.countdownSecondsRemaining = countdownSecondsRemaining
            self.isCountdownRunning = isCountdownRunning
            self.sensorsLocked = sensorsLocked
            self.latestSensor = latestSensor
            self.bleStatus = bleStatus
            self.bleDevices = bleDevices
            self.bleLiveData = bleLiveData
            self.isSensorSheetPresented = isSensorSheetPresented
            self.isFetchingWeather = isFetchingWeather
            self.weatherErrorKey = weatherErrorKey
            self.isDensityAltitudeSheetPresented = isDensityAltitudeSheetPresented
            self.daMetersInput = daMetersInput
            self.daTempCInput = daTempCInput
            self.daHumidityInput = daHumidityInput
            self.daErrorKey = daErrorKey
            self.isWezSheetPresented = isWezSheetPresented
            self.wezParameters = wezParameters
            self.wezResult = wezResult
            self.isRunningWez = isRunningWez
            self.isTruingSheetPresented = isTruingSheetPresented
            self.truingDistanceMeters = truingDistanceMeters
            self.truingObservedMil = truingObservedMil
            self.truingIsVelocityMode = truingIsVelocityMode
            self.truingResult = truingResult
            self.truingErrorMessage = truingErrorMessage
            self.isRunningTruing = isRunningTruing
        }
    }

    public enum Action: Equatable {
        case task
        case settingsUpdated(BallisticDistanceUnit, BallisticWindSpeedUnit, BallisticTemperatureUnit, BallisticPressureUnit, BallisticEnergyUnit)
        case setTargetDistanceMeters(Float)
        case setLookAngleDegrees(Float)
        case setWindSpeedAverageMps(Float)
        case setWindClockHour(Float)
        case flipWind180
        case selectReticle(String)
        case setReticleZoom(Float)
        case cycleIllumination
        case adjustDialElevationClicks(Int)
        case adjustDialWindageClicks(Int)
        case resetTurrets
        case loadMatchStageTargets(MatchStageHandoffPayload)
        case selectStageTarget(MatchTargetEntrySnapshot)
        case solutionComputed(SniperSolutionSnapshot)

        // Stage countdown
        case toggleCountdown
        case countdownTick
        case resetCountdown

        // Sensors & BLE & Weather
        case sensorReadingUpdated(DeviceSensorReading)
        case bleConnectionUpdated(BleConnectionStatus)
        case bleDeviceDiscovered(BleDeviceInfo)
        case bleLiveDataUpdated(BleReadingSnapshot?)
        case toggleSensorsLocked
        case setSensorSheetPresented(Bool)
        case startBleScan
        case stopBleScan
        case connectBle(String)
        case disconnectBle
        case fetchOnlineWeather
        case onlineWeatherLoaded(SniperAtmosphereSnapshot)
        case onlineWeatherFailed(SniperWeatherErrorKind)

        // Density Altitude Tool
        case setDensityAltitudeSheetPresented(Bool)
        case daMetersInputChanged(String)
        case daTempCInputChanged(String)
        case daHumidityInputChanged(String)
        case applyDensityAltitude

        // WEZ Simulation
        case setWezSheetPresented(Bool)
        case wezSilhouetteChanged(WezSilhouetteOption)
        case wezMvSdChanged(Float)
        case wezRiflePrecisionChanged(Float)
        case wezWindSdChanged(Float)
        case runWezSimulation
        case wezCompleted(WezSimulationSnapshot)

        // Trajectory Truing
        case setTruingSheetPresented(Bool)
        case truingDistanceChanged(String)
        case truingObservedMilChanged(String)
        case truingModeChanged(Bool)
        case runTruing
        case truingCompleted(TruingResultSnapshot)
        case truingFailed(String)
    }

    private enum CancelID: Hashable, Sendable {
        case settingsObservation
        case sensorObservation
        case bleConnectionObservation
        case bleDataObservation
        case bleScan
        case solve
        case countdown
        case wez
    }

    @Dependency(\.sniperClient) var sniperClient
    @Dependency(\.settingsClient) var settingsClient
    @Dependency(\.continuousClock) var clock

    public init() {}

    public var body: some ReducerOf<Self> {
        Reduce { state, action in
            switch action {
            case .task:
                let sniper = sniperClient
                let settings = settingsClient
                if !state.hasLoaded {
                    state.hasLoaded = true
                    state.reticles = sniper.reticleDefinitions()
                }

                let observeSettings = Effect<Action>.run { send in
                    for await snap in settings.observeUserSettings() {
                        await send(.settingsUpdated(
                            snap.distanceUnit,
                            snap.windSpeedUnit,
                            snap.temperatureUnit,
                            snap.pressureUnit,
                            snap.energyUnit
                        ))
                    }
                }
                .cancellable(id: CancelID.settingsObservation, cancelInFlight: true)

                let observeSensors = Effect<Action>.run { send in
                    for await reading in sniper.observeSensors() {
                        await send(.sensorReadingUpdated(reading))
                    }
                }
                .cancellable(id: CancelID.sensorObservation, cancelInFlight: true)

                let observeBleConn = Effect<Action>.run { send in
                    for await status in sniper.observeBleConnectionState() {
                        await send(.bleConnectionUpdated(status))
                    }
                }
                .cancellable(id: CancelID.bleConnectionObservation, cancelInFlight: true)

                let observeBleData = Effect<Action>.run { send in
                    for await data in sniper.observeBleLiveData() {
                        await send(.bleLiveDataUpdated(data))
                    }
                }
                .cancellable(id: CancelID.bleDataObservation, cancelInFlight: true)

                return .merge(
                    observeSettings,
                    observeSensors,
                    observeBleConn,
                    observeBleData,
                    solveEffect(state: &state)
                )

            case let .settingsUpdated(dist, wind, temp, pressure, energy):
                state.distanceUnit = dist
                state.windSpeedUnit = wind
                state.temperatureUnit = temp
                state.pressureUnit = pressure
                state.energyUnit = energy
                return .none

            case let .setTargetDistanceMeters(meters):
                state.target.distanceMeters = min(2500, max(10, meters))
                return solveEffect(state: &state)

            case let .setLookAngleDegrees(angle):
                state.target.lookAngleDegrees = min(85, max(-85, angle))
                return solveEffect(state: &state)

            case let .setWindSpeedAverageMps(mps):
                let clamped = min(45, max(0, mps))
                state.wind.speedAverageMps = clamped
                // Standardized 1.4x gust factor per sniper-mode.md contract
                state.wind.speedGustMps = clamped * 1.4
                return solveEffect(state: &state)

            case let .setWindClockHour(hour):
                state.wind.directionClockHour = hour
                return solveEffect(state: &state)

            case .flipWind180:
                let flipped = state.wind.directionClockHour + 6.0
                state.wind.directionClockHour = flipped > 12.0 ? (flipped - 12.0) : flipped
                return solveEffect(state: &state)

            case let .selectReticle(id):
                state.selectedReticleId = id
                return .none

            case let .setReticleZoom(zoom):
                state.reticleZoom = min(4.0, max(0.5, zoom))
                return .none

            case .cycleIllumination:
                switch state.illumination {
                case .off: state.illumination = .red
                case .red: state.illumination = .green
                case .green: state.illumination = .off
                }
                return .none

            case let .adjustDialElevationClicks(delta):
                state.dialedElevationClicks += delta
                return .none

            case let .adjustDialWindageClicks(delta):
                state.dialedWindageClicks += delta
                return .none

            case .resetTurrets:
                state.dialedElevationClicks = 0
                state.dialedWindageClicks = 0
                return .none

            case let .loadMatchStageTargets(payload):
                state.activeStageName = payload.stageName
                state.stageTargets = payload.entries
                guard let first = payload.entries.first else { return .none }
                return applyStageTarget(first, state: &state)

            case let .selectStageTarget(entry):
                return applyStageTarget(entry, state: &state)

            case let .solutionComputed(solution):
                state.isCalculatingSolution = false
                state.staleSolution = false
                state.solution = solution
                return .none

            case .toggleCountdown:
                if state.isCountdownRunning {
                    state.isCountdownRunning = false
                    return .cancel(id: CancelID.countdown)
                }
                if state.countdownSecondsRemaining <= 0 {
                    state.countdownSecondsRemaining = 90
                }
                state.isCountdownRunning = true
                let clock = clock
                return .run { send in
                    while !Task.isCancelled {
                        try await clock.sleep(for: .seconds(1))
                        await send(.countdownTick)
                    }
                }
                .cancellable(id: CancelID.countdown, cancelInFlight: true)

            case .countdownTick:
                guard state.isCountdownRunning else { return .none }
                if state.countdownSecondsRemaining > 1 {
                    state.countdownSecondsRemaining -= 1
                    return .none
                }
                state.countdownSecondsRemaining = 0
                state.isCountdownRunning = false
                return .cancel(id: CancelID.countdown)

            case .resetCountdown:
                state.isCountdownRunning = false
                state.countdownSecondsRemaining = 90
                return .cancel(id: CancelID.countdown)

            case let .sensorReadingUpdated(reading):
                state.latestSensor = reading
                guard !state.sensorsLocked else { return .none }
                var changed = false
                if reading.isOrientationAvailable {
                    state.target.lookAngleDegrees = reading.pitchInclineDegrees
                    state.target.cantAngleDegrees = reading.rollCantDegrees
                    state.target.azimuthHeadingDegrees = reading.azimuthHeadingDegrees
                    changed = true
                }
                if let p = reading.stationPressureHpa, p.isFinite, p > 0 {
                    state.atmosphere.stationPressureHpa = p
                    changed = true
                }
                if changed {
                    state.staleSolution = true
                    return solveEffect(state: &state)
                }
                return .none

            case let .bleConnectionUpdated(status):
                state.bleStatus = status
                return .none

            case let .bleDeviceDiscovered(device):
                if !state.bleDevices.contains(where: { $0.address == device.address }) {
                    state.bleDevices.append(device)
                }
                return .none

            case let .bleLiveDataUpdated(data):
                state.bleLiveData = data
                guard let data, !state.sensorsLocked else { return .none }
                var changed = false
                if let p = data.stationPressureHpa, p.isFinite, p > 0 {
                    state.atmosphere.stationPressureHpa = p
                    changed = true
                }
                if let t = data.temperatureCelsius, t.isFinite {
                    state.atmosphere.temperatureCelsius = t
                    changed = true
                }
                if let h = data.humidityPercent, h.isFinite, h >= 0, h <= 100 {
                    state.atmosphere.relativeHumidityPercent = h
                    changed = true
                }
                if let w = data.windSpeedMps, w.isFinite, w >= 0 {
                    state.wind.speedAverageMps = w
                    state.wind.speedGustMps = w * 1.4
                    changed = true
                }
                if let r = data.targetRangeMeters, r.isFinite, r >= 10 {
                    state.target.distanceMeters = r
                    changed = true
                }
                return changed ? solveEffect(state: &state) : .none

            case .toggleSensorsLocked:
                state.sensorsLocked.toggle()
                return .none

            case let .setSensorSheetPresented(presented):
                state.isSensorSheetPresented = presented
                return .none

            case .startBleScan:
                state.bleDevices = []
                state.bleStatus = .scanning
                let sniper = sniperClient
                return .run { send in
                    for await device in sniper.startBleScan() {
                        await send(.bleDeviceDiscovered(device))
                    }
                }
                .cancellable(id: CancelID.bleScan, cancelInFlight: true)

            case .stopBleScan:
                sniperClient.stopBleScan()
                if state.bleStatus == .scanning {
                    state.bleStatus = .disconnected
                }
                return .cancel(id: CancelID.bleScan)

            case let .connectBle(address):
                sniperClient.stopBleScan()
                state.bleStatus = .connecting
                sniperClient.connectBle(address)
                return .cancel(id: CancelID.bleScan)

            case .disconnectBle:
                sniperClient.disconnectBle()
                state.bleStatus = .disconnected
                return .none

            case .fetchOnlineWeather:
                state.isFetchingWeather = true
                state.weatherErrorKey = nil
                let sniper = sniperClient
                return .run { send in
                    do {
                        // Fixed Jerusalem reference coordinates per sniper-mode.md APP-15 contract
                        let atmosphere = try await sniper.fetchOnlineWeather(31.7683, 35.2137)
                        await send(.onlineWeatherLoaded(atmosphere))
                    } catch let err as SniperWeatherErrorKind {
                        await send(.onlineWeatherFailed(err))
                    } catch {
                        await send(.onlineWeatherFailed(.unknown))
                    }
                }

            case let .onlineWeatherLoaded(atmosphere):
                state.isFetchingWeather = false
                state.atmosphere = atmosphere
                return solveEffect(state: &state)

            case let .onlineWeatherFailed(err):
                state.isFetchingWeather = false
                state.weatherErrorKey = err.localizationKey
                return .none

            case let .setDensityAltitudeSheetPresented(presented):
                state.isDensityAltitudeSheetPresented = presented
                state.daErrorKey = nil
                return .none

            case let .daMetersInputChanged(raw):
                state.daMetersInput = raw
                state.daErrorKey = nil
                return .none

            case let .daTempCInputChanged(raw):
                state.daTempCInput = raw
                state.daErrorKey = nil
                return .none

            case let .daHumidityInputChanged(raw):
                state.daHumidityInput = raw
                state.daErrorKey = nil
                return .none

            case .applyDensityAltitude:
                guard let da = Self.parseLocaleUsFloat(state.daMetersInput),
                      let temp = Self.parseLocaleUsFloat(state.daTempCInput),
                      let hum = Self.parseLocaleUsFloat(state.daHumidityInput)
                else {
                    state.daErrorKey = "sniper_da_error_invalid_input"
                    return .none
                }
                do {
                    let resolved = try sniperClient.resolveDensityAltitude(da, temp, hum)
                    state.atmosphere = resolved
                    state.isDensityAltitudeSheetPresented = false
                    state.daErrorKey = nil
                    return solveEffect(state: &state)
                } catch let err as SniperDensityAltitudeErrorKind {
                    state.daErrorKey = err.localizationKey
                    return .none
                } catch {
                    state.daErrorKey = "sniper_da_error_unsupported_combination"
                    return .none
                }

            case let .setWezSheetPresented(presented):
                state.isWezSheetPresented = presented
                if presented && state.wezResult == nil {
                    return runWezEffect(state: &state)
                }
                return .none

            case let .wezSilhouetteChanged(silhouette):
                state.wezParameters.silhouette = silhouette
                return .none

            case let .wezMvSdChanged(mvSd):
                state.wezParameters.mvSdFps = mvSd
                return .none

            case let .wezRiflePrecisionChanged(moa):
                state.wezParameters.riflePrecisionMoa = moa
                return .none

            case let .wezWindSdChanged(windSd):
                state.wezParameters.windSpeedSdMps = windSd
                return .none

            case .runWezSimulation:
                return runWezEffect(state: &state)

            case let .wezCompleted(snapshot):
                state.isRunningWez = false
                state.wezResult = snapshot
                return .none

            case let .setTruingSheetPresented(presented):
                state.isTruingSheetPresented = presented
                state.truingErrorMessage = nil
                return .none

            case let .truingDistanceChanged(raw):
                state.truingDistanceMeters = raw
                state.truingErrorMessage = nil
                return .none

            case let .truingObservedMilChanged(raw):
                state.truingObservedMil = raw
                state.truingErrorMessage = nil
                return .none

            case let .truingModeChanged(isVelocity):
                state.truingIsVelocityMode = isVelocity
                return .none

            case .runTruing:
                guard let dist = Self.parseLocaleUsFloat(state.truingDistanceMeters),
                      let elev = Self.parseLocaleUsFloat(state.truingObservedMil)
                else {
                    state.truingErrorMessage = "err_invalid_number"
                    return .none
                }
                state.isRunningTruing = true
                state.truingErrorMessage = nil
                let isVel = state.truingIsVelocityMode
                let atmo = state.atmosphere
                let sniper = sniperClient
                return .run { send in
                    do {
                        let result = try await sniper.runTruing(dist, elev, isVel, atmo)
                        await send(.truingCompleted(result))
                    } catch {
                        await send(.truingFailed(error.localizedDescription))
                    }
                }

            case let .truingCompleted(result):
                state.isRunningTruing = false
                state.truingResult = result
                return .none

            case let .truingFailed(msg):
                state.isRunningTruing = false
                state.truingErrorMessage = msg
                return .none
            }
        }
    }

    private func applyStageTarget(_ entry: MatchTargetEntrySnapshot, state: inout State) -> Effect<Action> {
        state.activeStageTargetId = entry.id
        state.target.distanceMeters = entry.distanceMeters
        state.target.lookAngleDegrees = entry.inclinationDegrees
        state.target.azimuthHeadingDegrees = entry.azimuthDegrees
        if let w = entry.windSpeedMps {
            state.wind.speedAverageMps = w
            state.wind.speedGustMps = w * 1.4
        }
        if let clock = entry.windDirectionClock {
            state.wind.directionClockHour = clock
        }
        return solveEffect(state: &state)
    }

    private func solveEffect(state: inout State) -> Effect<Action> {
        state.isCalculatingSolution = true
        let target = state.target
        let wind = state.wind
        let atmo = state.atmosphere
        let sniper = sniperClient
        return .run { send in
            if let solution = try? await sniper.solveSolution(target, wind, atmo) {
                await send(.solutionComputed(solution))
            }
        }
        .cancellable(id: CancelID.solve, cancelInFlight: true)
    }

    private func runWezEffect(state: inout State) -> Effect<Action> {
        state.isRunningWez = true
        let target = state.target
        let wind = state.wind
        let atmo = state.atmosphere
        let params = state.wezParameters
        let sniper = sniperClient
        return .run { send in
            if let sim = try? await sniper.runWez(target, wind, atmo, params) {
                await send(.wezCompleted(sim))
            }
        }
        .cancellable(id: CancelID.wez, cancelInFlight: true)
    }

    public static func parseLocaleUsFloat(_ raw: String) -> Float? {
        let normalized = raw.trimmingCharacters(in: .whitespacesAndNewlines)
            .replacingOccurrences(of: ",", with: ".")
        guard let value = Float(normalized), value.isFinite else { return nil }
        return value
    }
}
