import BallisticSpecClients
import ComposableArchitecture
import Foundation

@Reducer
public struct ShotTimerFeature {
    @ObservableState
    public struct State: Equatable {
        public var config: ShotTimerConfigSnapshot
        public var stageState: ShotTimerStageStateSnapshot
        public var liveRms: Float
        public var isMonitoringSensitivity: Bool
        public var sessions: [ShotTimerSessionSnapshot]
        public var showingHistory: Bool
        public var expandedSessionId: String?
        public var activeReportText: String?
        public var savedSessionId: String?
        public var errorMessage: String?
        public var statusMessageKey: String?

        // Timing Sheet
        public var isTimingSheetPresented: Bool
        public var parSecondsInput: String
        public var limitSecondsInput: String

        // Computed helpers
        public var currentShots: [ShotTimerShotRecordSnapshot] {
            switch stageState {
            case .idle, .delay, .beep:
                return []
            case let .recording(_, _, splits):
                return splits
            case let .stopped(_, _, splits, _, _, _, _, _, _, _, _):
                return splits
            }
        }

        public var totalTimeMillis: Int64 {
            switch stageState {
            case .idle, .delay, .beep:
                return 0
            case let .recording(elapsed, _, _):
                return elapsed
            case let .stopped(total, _, _, _, _, _, _, _, _, _, _):
                return total
            }
        }

        public var isRunningStage: Bool {
            switch stageState {
            case .delay, .beep, .recording: true
            case .idle, .stopped: false
            }
        }

        public init(
            config: ShotTimerConfigSnapshot = .default,
            stageState: ShotTimerStageStateSnapshot = .idle,
            liveRms: Float = 0,
            isMonitoringSensitivity: Bool = false,
            sessions: [ShotTimerSessionSnapshot] = [],
            showingHistory: Bool = false,
            expandedSessionId: String? = nil,
            activeReportText: String? = nil,
            savedSessionId: String? = nil,
            errorMessage: String? = nil,
            statusMessageKey: String? = nil,
            isTimingSheetPresented: Bool = false,
            parSecondsInput: String = "",
            limitSecondsInput: String = ""
        ) {
            self.config = config
            self.stageState = stageState
            self.liveRms = liveRms
            self.isMonitoringSensitivity = isMonitoringSensitivity
            self.sessions = sessions
            self.showingHistory = showingHistory
            self.expandedSessionId = expandedSessionId
            self.activeReportText = activeReportText
            self.savedSessionId = savedSessionId
            self.errorMessage = errorMessage
            self.statusMessageKey = statusMessageKey
            self.isTimingSheetPresented = isTimingSheetPresented
            self.parSecondsInput = parSecondsInput
            self.limitSecondsInput = limitSecondsInput
        }
    }

    public enum Action: Equatable {
        case task
        case stageStateUpdated(ShotTimerStageStateSnapshot)
        case liveRmsUpdated(Float)
        case sessionsUpdated([ShotTimerSessionSnapshot])
        case latestDraftUpdated(ShotTimerSessionSnapshot?)
        case startTapped
        case stopTapped
        case resetTapped
        case delayModeSelected(ShotTimerDelayOption)
        case rangeEnvSelected(ShotTimerRangeEnv)
        case operatingModeSelected(ShotTimerOperatingModeOption)
        case drillPresetSelected(ShotTimerDrillOption)
        case sensitivityChanged(Float)
        case toggleSensitivityMonitoring
        case lockoutChanged(Int)
        case setTimingSheetPresented(Bool)
        case timingModeChanged(ShotTimerTimingModeOption)
        case parSecondsInputChanged(String)
        case limitSecondsInputChanged(String)
        case applyCustomTiming
        case fixTimingConflictTapped
        case saveDrillTapped
        case saveDrillSucceeded(String)
        case saveDrillFailed(String)
        case shareReportTapped
        case dismissReport
        case toggleHistory(Bool)
        case toggleSessionDetails(String)
        case deleteSessionTapped(String)
        case sessionDeleted
        case sendToHitFactorTapped
        case sendHistoryToHitFactor(ShotTimerSessionSnapshot)
        case dismissStatusMessage
        case delegate(Delegate)

        public enum Delegate: Equatable {
            case openHitFactor(HitFactorHandoffPayload)
        }
    }

    private enum CancelID: Hashable, Sendable {
        case stageObservation
        case rmsObservation
        case sessionsObservation
        case draftObservation
    }

    @Dependency(\.shotTimerClient) var shotTimerClient
    @Dependency(\.uuid) var uuid
    @Dependency(\.date.now) var now

    public init() {}

    public var body: some ReducerOf<Self> {
        Reduce { state, action in
            switch action {
            case .task:
                let client = shotTimerClient
                let stageObs = Effect<Action>.run { send in
                    for await st in client.observeStageState() {
                        await send(.stageStateUpdated(st))
                    }
                }
                .cancellable(id: CancelID.stageObservation, cancelInFlight: true)

                let rmsObs = Effect<Action>.run { send in
                    for await rms in client.observeLiveRms() {
                        await send(.liveRmsUpdated(rms))
                    }
                }
                .cancellable(id: CancelID.rmsObservation, cancelInFlight: true)

                let sessionsObs = Effect<Action>.run { send in
                    for await list in client.observeSessions() {
                        await send(.sessionsUpdated(list))
                    }
                }
                .cancellable(id: CancelID.sessionsObservation, cancelInFlight: true)

                let draftObs = Effect<Action>.run { send in
                    for await draft in client.observeLatestDraft() {
                        await send(.latestDraftUpdated(draft))
                    }
                }
                .cancellable(id: CancelID.draftObservation, cancelInFlight: true)

                return .merge(stageObs, rmsObs, sessionsObs, draftObs)

            case let .stageStateUpdated(st):
                state.stageState = st
                if case .stopped = st, state.currentShots.isEmpty == false {
                    let shots = state.currentShots
                    let summary = shotTimerClient.calculateSplits(shots)
                    let cfg = state.config
                    let sid = uuid().uuidString
                    let ts = Int64(now.timeIntervalSince1970 * 1000.0)
                    let client = shotTimerClient
                    return .run { _ in
                        let draft = ShotTimerSessionSnapshot(
                            id: sid,
                            title: cfg.drillPreset.rawValue,
                            timestampEpochMillis: ts,
                            totalTimeMillis: summary.totalTimeMs,
                            shotCount: shots.count,
                            firstShotMillis: summary.firstShotMs,
                            averageSplitMillis: summary.avgSplitMs,
                            bestSplitMillis: summary.bestSplitMs,
                            worstSplitMillis: summary.worstSplitMs,
                            parTimeMillis: cfg.parTimeMillis,
                            sensitivityThreshold: cfg.sensitivityThreshold,
                            echoLockoutMs: cfg.echoLockoutMs,
                            rangeEnvironment: cfg.rangeEnvironment,
                            operatingMode: cfg.operatingMode,
                            drillPreset: cfg.drillPreset,
                            shots: shots,
                            stageTimeLimitMillis: cfg.stageTimeLimitMillis
                        )
                        try? await client.saveSession(draft, true)
                    }
                }
                return .none

            case let .liveRmsUpdated(rms):
                state.liveRms = min(1, max(0, rms))
                return .none

            case let .sessionsUpdated(list):
                state.sessions = list
                return .none

            case let .latestDraftUpdated(draft):
                if case .idle = state.stageState, let draft, !draft.shots.isEmpty {
                    state.stageState = .stopped(
                        totalTimeMillis: draft.totalTimeMillis,
                        shotCount: draft.shotCount,
                        splits: draft.shots,
                        isParExceeded: draft.parTimeMillis.map { draft.totalTimeMillis > $0 + 300 } ?? false,
                        parTimeMillis: draft.parTimeMillis,
                        stageTimeLimitMillis: draft.stageTimeLimitMillis,
                        drillPreset: draft.drillPreset,
                        operatingMode: draft.operatingMode,
                        rangeEnvironment: draft.rangeEnvironment,
                        sensitivityThreshold: draft.sensitivityThreshold,
                        echoLockoutMs: draft.echoLockoutMs
                    )
                }
                return .none

            case .startTapped:
                if state.isMonitoringSensitivity {
                    state.isMonitoringSensitivity = false
                    shotTimerClient.stopSensitivityMonitoring()
                }
                state.savedSessionId = nil
                state.activeReportText = nil
                state.statusMessageKey = nil
                shotTimerClient.startStage(nil, state.config)
                return .none

            case .stopTapped:
                shotTimerClient.stopStage()
                return .none

            case .resetTapped:
                state.savedSessionId = nil
                state.activeReportText = nil
                state.statusMessageKey = nil
                shotTimerClient.resetStage()
                let client = shotTimerClient
                return .run { _ in
                    try? await client.clearDraft()
                }

            case let .delayModeSelected(mode):
                state.config.delayMode = mode
                return .none

            case let .rangeEnvSelected(env):
                state.config.rangeEnvironment = env
                return .none

            case let .operatingModeSelected(mode):
                state.config.operatingMode = mode
                return .none

            case let .drillPresetSelected(preset):
                state.config.drillPreset = preset
                if preset == .custom {
                    state.config.timingMode = .custom
                } else {
                    state.config.timingMode = .presetDefault
                    state.config.parTimeMillis = preset.defaultParMs
                    state.config.stageTimeLimitMillis = preset.defaultStageTimeLimitMs
                }
                state.config = shotTimerClient.normalizeConfig(state.config)
                return .none

            case let .sensitivityChanged(val):
                state.config.sensitivityThreshold = min(1.0, max(0.05, val))
                state.config = shotTimerClient.normalizeConfig(state.config)
                shotTimerClient.updateSensitivity(state.config.sensitivityThreshold)
                return .none

            case .toggleSensitivityMonitoring:
                guard !state.isRunningStage else { return .none }
                state.isMonitoringSensitivity.toggle()
                if state.isMonitoringSensitivity {
                    shotTimerClient.startSensitivityMonitoring(state.config.sensitivityThreshold)
                } else {
                    shotTimerClient.stopSensitivityMonitoring()
                }
                return .none

            case let .lockoutChanged(ms):
                state.config.echoLockoutMs = max(0, ms)
                state.config = shotTimerClient.normalizeConfig(state.config)
                return .none

            case let .setTimingSheetPresented(presented):
                state.isTimingSheetPresented = presented
                if presented {
                    state.parSecondsInput = state.config.parTimeMillis.map {
                        String(format: "%.2f", locale: Locale(identifier: "en_US_POSIX"), Double($0) / 1000.0)
                    } ?? ""
                    state.limitSecondsInput = state.config.stageTimeLimitMillis.map {
                        String(format: "%.2f", locale: Locale(identifier: "en_US_POSIX"), Double($0) / 1000.0)
                    } ?? ""
                }
                return .none

            case let .timingModeChanged(mode):
                state.config.timingMode = mode
                if mode == .presetDefault {
                    state.config.parTimeMillis = state.config.drillPreset.defaultParMs
                    state.config.stageTimeLimitMillis = state.config.drillPreset.defaultStageTimeLimitMs
                }
                state.config = shotTimerClient.normalizeConfig(state.config)
                return .none

            case let .parSecondsInputChanged(text):
                state.parSecondsInput = text
                return .none

            case let .limitSecondsInputChanged(text):
                state.limitSecondsInput = text
                return .none

            case .applyCustomTiming:
                state.config.timingMode = .custom
                if let parSec = Double(state.parSecondsInput.trimmingCharacters(in: .whitespacesAndNewlines)),
                   parSec.isFinite, parSec > 0 {
                    state.config.parTimeMillis = Int64((parSec * 1000.0).rounded())
                } else {
                    state.config.parTimeMillis = nil
                }
                if let limSec = Double(state.limitSecondsInput.trimmingCharacters(in: .whitespacesAndNewlines)),
                   limSec.isFinite, limSec > 0 {
                    state.config.stageTimeLimitMillis = Int64((limSec * 1000.0).rounded())
                } else {
                    state.config.stageTimeLimitMillis = nil
                }
                state.config = shotTimerClient.normalizeConfig(state.config)
                if !state.config.hasTimingConflict {
                    state.isTimingSheetPresented = false
                }
                return .none

            case .fixTimingConflictTapped:
                guard let parMs = state.config.parTimeMillis else { return .none }
                state.config.timingMode = .custom
                let suggested = shotTimerClient.suggestedStageLimitMs(parMs)
                state.config.stageTimeLimitMillis = suggested
                state.config = shotTimerClient.normalizeConfig(state.config)
                state.limitSecondsInput = String(
                    format: "%.2f",
                    locale: Locale(identifier: "en_US_POSIX"),
                    Double(suggested) / 1000.0
                )
                return .none

            case .saveDrillTapped:
                let shots = state.currentShots
                let summary = shotTimerClient.calculateSplits(shots)
                let totalMs = max(state.totalTimeMillis, summary.totalTimeMs)
                let sessionId = state.savedSessionId ?? uuid().uuidString
                let session = ShotTimerSessionSnapshot(
                    id: sessionId,
                    title: state.config.drillPreset.rawValue,
                    timestampEpochMillis: Int64(now.timeIntervalSince1970 * 1000.0),
                    totalTimeMillis: totalMs,
                    shotCount: shots.count,
                    firstShotMillis: summary.firstShotMs,
                    averageSplitMillis: summary.avgSplitMs,
                    bestSplitMillis: summary.bestSplitMs,
                    worstSplitMillis: summary.worstSplitMs,
                    parTimeMillis: state.config.parTimeMillis,
                    sensitivityThreshold: state.config.sensitivityThreshold,
                    echoLockoutMs: state.config.echoLockoutMs,
                    rangeEnvironment: state.config.rangeEnvironment,
                    operatingMode: state.config.operatingMode,
                    drillPreset: state.config.drillPreset,
                    profileName: state.config.customRifleName,
                    shots: shots,
                    stageTimeLimitMillis: state.config.stageTimeLimitMillis
                )
                let client = shotTimerClient
                return .run { send in
                    do {
                        try await client.saveSession(session, false)
                        await send(.saveDrillSucceeded(sessionId))
                    } catch {
                        await send(.saveDrillFailed(error.localizedDescription))
                    }
                }

            case let .saveDrillSucceeded(id):
                state.savedSessionId = id
                state.statusMessageKey = "shot_timer_save_success"
                return .none

            case let .saveDrillFailed(msg):
                state.errorMessage = msg
                return .none

            case .shareReportTapped:
                let shots = state.currentShots
                let summary = shotTimerClient.calculateSplits(shots)
                let effectiveSummary = ShotTimerSplitSummary(
                    totalTimeMs: max(state.totalTimeMillis, summary.totalTimeMs),
                    firstShotMs: summary.firstShotMs,
                    avgSplitMs: summary.avgSplitMs,
                    bestSplitMs: summary.bestSplitMs,
                    worstSplitMs: summary.worstSplitMs
                )
                state.activeReportText = shotTimerClient.formatReport(
                    state.config.drillPreset.rawValue,
                    state.config.customRifleName,
                    state.config.customCaliberName,
                    effectiveSummary,
                    state.config.parTimeMillis,
                    state.config.stageTimeLimitMillis,
                    shots
                )
                return .none

            case .dismissReport:
                state.activeReportText = nil
                return .none

            case let .toggleHistory(show):
                state.showingHistory = show
                return .none

            case let .toggleSessionDetails(id):
                state.expandedSessionId = state.expandedSessionId == id ? nil : id
                return .none

            case let .deleteSessionTapped(id):
                let client = shotTimerClient
                return .run { send in
                    try? await client.deleteSession(id)
                    await send(.sessionDeleted)
                }

            case .sessionDeleted:
                state.statusMessageKey = "shot_timer_delete_success"
                return .none

            case .sendToHitFactorTapped:
                let payload = HitFactorHandoffPayload(
                    initialTimeSeconds: Double(state.totalTimeMillis) / 1000.0,
                    initialShotsCount: state.currentShots.count,
                    sessionId: state.savedSessionId
                )
                return .send(.delegate(.openHitFactor(payload)))

            case let .sendHistoryToHitFactor(session):
                let payload = HitFactorHandoffPayload(
                    initialTimeSeconds: Double(session.totalTimeMillis) / 1000.0,
                    initialShotsCount: session.shotCount,
                    sessionId: session.id
                )
                return .send(.delegate(.openHitFactor(payload)))

            case .dismissStatusMessage:
                state.statusMessageKey = nil
                state.errorMessage = nil
                return .none

            case .delegate:
                return .none
            }
        }
    }
}
