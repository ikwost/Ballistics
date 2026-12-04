import BallisticSpecBallisticsFeature
import BallisticSpecClients
import BallisticSpecDesignSystem
import BallisticSpecFavoritesFeature
import BallisticSpecHitFactorFeature
import BallisticSpecMatchFeature
import BallisticSpecSettingsFeature
import BallisticSpecShotTimerFeature
import BallisticSpecSniperFeature
import BallisticSpecTargetFeature
import ComposableArchitecture
import Foundation

@Reducer
public struct DestinationPlaceholderFeature {
    @ObservableState
    public struct State: Equatable {
        public let destination: AppDestination

        public init(destination: AppDestination) {
            self.destination = destination
        }
    }

    public enum Action: Equatable {}

    public init() {}

    public var body: some ReducerOf<Self> {
        EmptyReducer()
    }
}

@Reducer
public struct AppFeature {
    @Reducer(state: .equatable, action: .equatable)
    public enum Path {
        case detail(DestinationPlaceholderFeature)
    }

    @ObservableState
    public struct State: Equatable {
        public var selectedDestination: AppDestination
        public var configuredRootDestination: AppDestination
        public var hasResolvedInitialSettings: Bool
        public var pendingColdStartURL: String?
        public var themeSettings: AppThemeSettings
        public var isSceneActive: Bool
        public var appliedKeepScreenOn: Bool
        public var ballistics: BallisticsFeature.State
        public var favorites: FavoritesFeature.State
        public var hitFactor: HitFactorFeature.State
        public var match: MatchManagementFeature.State
        public var settings: SettingsFeature.State
        public var shotTimer: ShotTimerFeature.State
        public var sniper: SniperFeature.State
        public var target: TargetFeature.State
        public var path: StackState<Path.State>

        public init(
            selectedDestination: AppDestination = .targetAnalysis,
            configuredRootDestination: AppDestination = .targetAnalysis,
            hasResolvedInitialSettings: Bool = false,
            pendingColdStartURL: String? = nil,
            themeSettings: AppThemeSettings = .default,
            isSceneActive: Bool = true,
            appliedKeepScreenOn: Bool = false,
            ballistics: BallisticsFeature.State = BallisticsFeature.State(),
            favorites: FavoritesFeature.State = FavoritesFeature.State(),
            hitFactor: HitFactorFeature.State = HitFactorFeature.State(),
            match: MatchManagementFeature.State = MatchManagementFeature.State(),
            settings: SettingsFeature.State = SettingsFeature.State(),
            shotTimer: ShotTimerFeature.State = ShotTimerFeature.State(),
            sniper: SniperFeature.State = SniperFeature.State(),
            target: TargetFeature.State = TargetFeature.State(),
            path: StackState<Path.State> = StackState()
        ) {
            self.selectedDestination = selectedDestination
            self.configuredRootDestination = configuredRootDestination
            self.hasResolvedInitialSettings = hasResolvedInitialSettings
            self.pendingColdStartURL = pendingColdStartURL
            self.themeSettings = themeSettings
            self.isSceneActive = isSceneActive
            self.appliedKeepScreenOn = appliedKeepScreenOn
            self.ballistics = ballistics
            self.favorites = favorites
            self.hitFactor = hitFactor
            self.match = match
            self.settings = settings
            self.shotTimer = shotTimer
            self.sniper = sniper
            self.target = target
            self.path = path
        }
    }

    public enum Action: Equatable {
        case task
        case settingsUpdated(AppThemeSettings)
        case scenePhaseChanged(Bool)
        case destinationSelected(AppDestination)
        case deepLinkReceived(String)
        case themeModeSelected(BallisticThemeMode)
        case nightVisionColorSelected(BallisticNightVisionColor)
        case openHitFactorFromTimer(HitFactorHandoffPayload)
        case ballistics(BallisticsFeature.Action)
        case favorites(FavoritesFeature.Action)
        case hitFactor(HitFactorFeature.Action)
        case match(MatchManagementFeature.Action)
        case settings(SettingsFeature.Action)
        case shotTimer(ShotTimerFeature.Action)
        case sniper(SniperFeature.Action)
        case target(TargetFeature.Action)
        case path(StackActionOf<Path>)
    }

    private enum CancelID: Hashable, Sendable {
        case settingsObservation
    }

    @Dependency(\.settingsClient) var settingsClient
    @Dependency(\.keepScreenOnClient) var keepScreenOnClient

    public init() {}

    public var body: some ReducerOf<Self> {
        Scope(state: \.ballistics, action: \.ballistics) {
            BallisticsFeature()
        }
        Scope(state: \.favorites, action: \.favorites) {
            FavoritesFeature()
        }
        Scope(state: \.hitFactor, action: \.hitFactor) {
            HitFactorFeature()
        }
        Scope(state: \.match, action: \.match) {
            MatchManagementFeature()
        }
        Scope(state: \.settings, action: \.settings) {
            SettingsFeature()
        }
        Scope(state: \.shotTimer, action: \.shotTimer) {
            ShotTimerFeature()
        }
        Scope(state: \.sniper, action: \.sniper) {
            SniperFeature()
        }
        Scope(state: \.target, action: \.target) {
            TargetFeature()
        }

        Reduce { state, action in
            switch action {
            case .task:
                let client = settingsClient
                return .run { send in
                    for await settings in client.observeThemeSettings() {
                        await send(.settingsUpdated(settings))
                    }
                }
                .cancellable(id: CancelID.settingsObservation, cancelInFlight: true)

            case let .settingsUpdated(settings):
                state.themeSettings = settings
                if !state.hasResolvedInitialSettings {
                    state.hasResolvedInitialSettings = true
                    state.configuredRootDestination = settings.startRoute.destination
                    state.selectedDestination = DeepLinkParser.resolveColdStart(
                        rawURL: state.pendingColdStartURL,
                        startRoute: settings.startRoute
                    )
                    state.pendingColdStartURL = nil
                }
                return syncKeepScreenOnEffect(state: &state)

            case let .scenePhaseChanged(isActive):
                state.isSceneActive = isActive
                return syncKeepScreenOnEffect(state: &state)

            case let .destinationSelected(destination):
                state.selectedDestination = destination
                state.path.removeAll()
                return .none

            case let .deepLinkReceived(rawURL):
                guard let parsed = DeepLinkParser.parse(rawURL) else {
                    return .none
                }
                state.selectedDestination = parsed
                state.pendingColdStartURL = nil
                state.path.removeAll()
                return .none

            case let .themeModeSelected(mode):
                state.themeSettings.themeMode = mode
                let color = state.themeSettings.nightVisionColor
                let client = settingsClient
                return .run { _ in
                    try? await client.updateTheme(mode, color)
                }

            case let .nightVisionColorSelected(color):
                state.themeSettings.nightVisionColor = color
                let mode = state.themeSettings.themeMode
                let client = settingsClient
                return .run { _ in
                    try? await client.updateTheme(mode, color)
                }

            case let .openHitFactorFromTimer(payload):
                state.selectedDestination = .hitFactor
                state.pendingColdStartURL = nil
                state.path.removeAll()
                return .send(.hitFactor(.initialize(payload)))

            case let .match(.delegate(.loadStageIntoSniper(payload))):
                state.selectedDestination = .sniperMode
                state.pendingColdStartURL = nil
                state.path.removeAll()
                return .send(.sniper(.loadMatchStageTargets(payload)))

            case let .shotTimer(.delegate(.openHitFactor(payload))):
                return .send(.openHitFactorFromTimer(payload))

            case .ballistics, .favorites, .hitFactor, .match, .settings, .shotTimer, .sniper, .target, .path:
                return .none
            }
        }
        .forEach(\.path, action: \.path)
    }

    private func syncKeepScreenOnEffect(state: inout State) -> Effect<Action> {
        let shouldEnable = state.isSceneActive && state.themeSettings.keepScreenOn
        guard shouldEnable != state.appliedKeepScreenOn else {
            return .none
        }
        state.appliedKeepScreenOn = shouldEnable
        let client = keepScreenOnClient
        return .run { _ in
            await client.setEnabled(shouldEnable)
        }
    }
}
