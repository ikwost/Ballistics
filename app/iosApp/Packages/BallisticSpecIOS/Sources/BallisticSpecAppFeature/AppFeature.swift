import BallisticSpecClients
import BallisticSpecDesignSystem
import BallisticSpecHitFactorFeature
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
        public var hitFactor: HitFactorFeature.State
        public var path: StackState<Path.State>

        public init(
            selectedDestination: AppDestination = .targetAnalysis,
            configuredRootDestination: AppDestination = .targetAnalysis,
            hasResolvedInitialSettings: Bool = false,
            pendingColdStartURL: String? = nil,
            themeSettings: AppThemeSettings = .default,
            hitFactor: HitFactorFeature.State = HitFactorFeature.State(),
            path: StackState<Path.State> = StackState()
        ) {
            self.selectedDestination = selectedDestination
            self.configuredRootDestination = configuredRootDestination
            self.hasResolvedInitialSettings = hasResolvedInitialSettings
            self.pendingColdStartURL = pendingColdStartURL
            self.themeSettings = themeSettings
            self.hitFactor = hitFactor
            self.path = path
        }
    }

    public enum Action: Equatable {
        case task
        case settingsUpdated(AppThemeSettings)
        case destinationSelected(AppDestination)
        case deepLinkReceived(String)
        case themeModeSelected(BallisticThemeMode)
        case nightVisionColorSelected(BallisticNightVisionColor)
        case openHitFactorFromTimer(HitFactorHandoffPayload)
        case hitFactor(HitFactorFeature.Action)
        case path(StackActionOf<Path>)
    }

    private enum CancelID: Hashable, Sendable {
        case settingsObservation
    }

    @Dependency(\.settingsClient) var settingsClient

    public init() {}

    public var body: some ReducerOf<Self> {
        Scope(state: \.hitFactor, action: \.hitFactor) {
            HitFactorFeature()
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
                return .none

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

            case .hitFactor:
                return .none

            case .path:
                return .none
            }
        }
        .forEach(\.path, action: \.path)
    }
}
