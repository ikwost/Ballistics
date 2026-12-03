import BallisticSpecClients
import ComposableArchitecture
import Foundation

public enum HitFactorZone: String, Equatable, Hashable, CaseIterable, Sendable {
    case alpha
    case charlie
    case delta
    case miss
    case noShoot
    case procedural
}

@Reducer
public struct HitFactorFeature {
    @ObservableState
    public struct State: Equatable {
        public var input: HitFactorInput
        public var evaluation: HitFactorEvaluation
        public var rawTimeString: String
        public var initialShotsCount: Int
        public var initialTimerSeconds: Double?
        public var sessionId: String?
        public var isTacticalExpanded: Bool
        public var hasInitialized: Bool

        public init(
            input: HitFactorInput = HitFactorInput(),
            evaluation: HitFactorEvaluation = .zero,
            rawTimeString: String = "5.00",
            initialShotsCount: Int = 0,
            initialTimerSeconds: Double? = nil,
            sessionId: String? = nil,
            isTacticalExpanded: Bool = false,
            hasInitialized: Bool = false
        ) {
            self.input = input
            self.evaluation = evaluation
            self.rawTimeString = rawTimeString
            self.initialShotsCount = initialShotsCount
            self.initialTimerSeconds = initialTimerSeconds
            self.sessionId = sessionId
            self.isTacticalExpanded = isTacticalExpanded
            self.hasInitialized = hasInitialized
        }
    }

    public enum Action: Equatable {
        case onAppear
        case initialize(HitFactorHandoffPayload)
        case powerFactorSelected(BallisticPowerFactor)
        case setStageTime(Double)
        case adjustStageTime(Double)
        case rawTimeStringChanged(String)
        case increment(HitFactorZone)
        case decrement(HitFactorZone)
        case resetScores
        case resetToInitialTimer
        case toggleTacticalExpanded
    }

    @Dependency(\.hitFactorClient) var hitFactorClient

    public init() {}

    public var body: some ReducerOf<Self> {
        Reduce { state, action in
            switch action {
            case .onAppear:
                guard !state.hasInitialized else { return .none }
                state.hasInitialized = true
                state.evaluation = hitFactorClient.evaluate(state.input)
                return .none

            case let .initialize(payload):
                let sanitizedShots = max(0, payload.initialShotsCount)
                let timerTime: Double? = (payload.initialTimeSeconds.isFinite && payload.initialTimeSeconds > 0.0)
                    ? Self.clampAndRoundStageTime(payload.initialTimeSeconds)
                    : nil
                let normalizedTime = timerTime ?? 5.00

                if state.hasInitialized,
                   state.initialTimerSeconds == timerTime,
                   state.initialShotsCount == sanitizedShots,
                   state.sessionId == payload.sessionId
                {
                    return .none
                }

                state.hasInitialized = true
                state.initialTimerSeconds = timerTime
                state.initialShotsCount = sanitizedShots
                state.sessionId = payload.sessionId
                state.isTacticalExpanded = false
                state.input = HitFactorInput(
                    powerFactor: .minor,
                    aHits: sanitizedShots,
                    stageTimeSeconds: normalizedTime
                )
                state.rawTimeString = Self.formatStageTime(normalizedTime)
                state.evaluation = hitFactorClient.evaluate(state.input)
                return .none

            case let .powerFactorSelected(powerFactor):
                state.input.powerFactor = powerFactor
                state.evaluation = hitFactorClient.evaluate(state.input)
                return .none

            case let .setStageTime(timeSeconds):
                guard timeSeconds.isFinite else { return .none }
                let clamped = Self.clampAndRoundStageTime(timeSeconds)
                state.input.stageTimeSeconds = clamped
                state.rawTimeString = Self.formatStageTime(clamped)
                state.evaluation = hitFactorClient.evaluate(state.input)
                return .none

            case let .adjustStageTime(delta):
                return Self.applyStageTime(
                    state: &state,
                    timeSeconds: state.input.stageTimeSeconds + delta,
                    hitFactorClient: hitFactorClient
                )

            case let .rawTimeStringChanged(raw):
                state.rawTimeString = raw
                let normalized = raw.replacingOccurrences(of: ",", with: ".")
                if let parsed = Double(normalized), parsed.isFinite, parsed >= 0.0 {
                    let updatedTime = parsed > 0.0 ? Self.clampAndRoundStageTime(parsed) : 0.0
                    state.input.stageTimeSeconds = updatedTime
                }
                state.evaluation = hitFactorClient.evaluate(state.input)
                return .none

            case let .increment(zone):
                let cap = Int(Int32.max)
                switch zone {
                case .alpha:
                    if state.input.aHits < cap { state.input.aHits += 1 }
                case .charlie:
                    if state.input.cHits < cap { state.input.cHits += 1 }
                case .delta:
                    if state.input.dHits < cap { state.input.dHits += 1 }
                case .miss:
                    if state.input.misses < cap { state.input.misses += 1 }
                case .noShoot:
                    if state.input.noShoots < cap { state.input.noShoots += 1 }
                case .procedural:
                    if state.input.procedurals < cap { state.input.procedurals += 1 }
                }
                state.evaluation = hitFactorClient.evaluate(state.input)
                return .none

            case let .decrement(zone):
                switch zone {
                case .alpha:
                    if state.input.aHits > 0 { state.input.aHits -= 1 }
                case .charlie:
                    if state.input.cHits > 0 { state.input.cHits -= 1 }
                case .delta:
                    if state.input.dHits > 0 { state.input.dHits -= 1 }
                case .miss:
                    if state.input.misses > 0 { state.input.misses -= 1 }
                case .noShoot:
                    if state.input.noShoots > 0 { state.input.noShoots -= 1 }
                case .procedural:
                    if state.input.procedurals > 0 { state.input.procedurals -= 1 }
                }
                state.evaluation = hitFactorClient.evaluate(state.input)
                return .none

            case .resetScores:
                state.input.aHits = 0
                state.input.cHits = 0
                state.input.dHits = 0
                state.input.misses = 0
                state.input.noShoots = 0
                state.input.procedurals = 0
                state.evaluation = hitFactorClient.evaluate(state.input)
                return .none

            case .resetToInitialTimer:
                guard let initialTime = state.initialTimerSeconds else { return .none }
                return Self.applyStageTime(
                    state: &state,
                    timeSeconds: initialTime,
                    hitFactorClient: hitFactorClient
                )

            case .toggleTacticalExpanded:
                state.isTacticalExpanded.toggle()
                return .none
            }
        }
    }

    private static func applyStageTime(
        state: inout State,
        timeSeconds: Double,
        hitFactorClient: HitFactorClient
    ) -> Effect<Action> {
        guard timeSeconds.isFinite else { return .none }
        let clamped = clampAndRoundStageTime(timeSeconds)
        state.input.stageTimeSeconds = clamped
        state.rawTimeString = formatStageTime(clamped)
        state.evaluation = hitFactorClient.evaluate(state.input)
        return .none
    }

    public static func clampAndRoundStageTime(_ value: Double) -> Double {
        let clamped = min(999.99, max(0.01, value))
        return (clamped * 100.0).rounded() / 100.0
    }

    public static func formatStageTime(_ seconds: Double) -> String {
        String(format: "%.2f", locale: Locale(identifier: "en_US_POSIX"), seconds)
    }
}
