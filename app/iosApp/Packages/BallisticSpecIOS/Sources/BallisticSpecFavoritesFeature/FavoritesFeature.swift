import BallisticSpecClients
import ComposableArchitecture
import Foundation

@Reducer
public struct FavoritesFeature {
    @ObservableState
    public struct State: Equatable {
        public var profiles: [ShootingProfileSnapshot]
        public var activeProfileId: String?
        public var hasLoaded: Bool
        public var deleteCandidate: ShootingProfileSnapshot?
        public var statusMessageKey: String?
        public var isErrorStatus: Bool
        @Presents public var editor: ProfileEditorFeature.State?

        public init(
            profiles: [ShootingProfileSnapshot] = [],
            activeProfileId: String? = nil,
            hasLoaded: Bool = false,
            deleteCandidate: ShootingProfileSnapshot? = nil,
            statusMessageKey: String? = nil,
            isErrorStatus: Bool = false,
            editor: ProfileEditorFeature.State? = nil
        ) {
            self.profiles = profiles
            self.activeProfileId = activeProfileId
            self.hasLoaded = hasLoaded
            self.deleteCandidate = deleteCandidate
            self.statusMessageKey = statusMessageKey
            self.isErrorStatus = isErrorStatus
            self.editor = editor
        }
    }

    public enum Action: Equatable {
        case task
        case favoritesUpdated([ShootingProfileSnapshot])
        case activeProfileUpdated(ShootingProfileSnapshot?)
        case addProfileTapped
        case editProfileTapped(ShootingProfileSnapshot)
        case selectActiveTapped(ShootingProfileSnapshot)
        case activeSelectionSucceeded
        case activeSelectionFailed
        case requestDeleteTapped(ShootingProfileSnapshot)
        case dismissDeleteConfirmation
        case confirmDeleteProfile
        case deleteFinished(Bool)
        case dismissStatusMessage
        case editor(PresentationAction<ProfileEditorFeature.Action>)
    }

    private enum CancelID: Hashable, Sendable {
        case favoritesObservation
        case activeProfileObservation
    }

    @Dependency(\.profileClient) var profileClient

    public init() {}

    public var body: some ReducerOf<Self> {
        Reduce { state, action in
            switch action {
            case .task:
                let client = profileClient
                let observeList = Effect<Action>.run { send in
                    for await list in client.observeFavorites() {
                        await send(.favoritesUpdated(list))
                    }
                }
                .cancellable(id: CancelID.favoritesObservation, cancelInFlight: true)

                let observeActive = Effect<Action>.run { send in
                    for await active in client.observeActiveProfile() {
                        await send(.activeProfileUpdated(active))
                    }
                }
                .cancellable(id: CancelID.activeProfileObservation, cancelInFlight: true)

                return .merge(observeList, observeActive)

            case let .favoritesUpdated(list):
                state.hasLoaded = true
                state.profiles = list
                return .none

            case let .activeProfileUpdated(active):
                state.activeProfileId = active?.id
                return .none

            case .addProfileTapped:
                state.editor = ProfileEditorFeature.State(editingProfile: nil)
                return .none

            case let .editProfileTapped(profile):
                state.editor = ProfileEditorFeature.State(editingProfile: profile)
                return .none

            case let .selectActiveTapped(profile):
                let client = profileClient
                return .run { send in
                    do {
                        try await client.selectActiveProfile(profile.id)
                        await send(.activeSelectionSucceeded)
                    } catch {
                        await send(.activeSelectionFailed)
                    }
                }

            case .activeSelectionSucceeded:
                state.statusMessageKey = nil
                state.isErrorStatus = false
                return .none

            case .activeSelectionFailed:
                state.statusMessageKey = "err_settings_save_failed"
                state.isErrorStatus = true
                return .none

            case let .requestDeleteTapped(profile):
                state.deleteCandidate = profile
                return .none

            case .dismissDeleteConfirmation:
                state.deleteCandidate = nil
                return .none

            case .confirmDeleteProfile:
                guard let candidate = state.deleteCandidate else { return .none }
                state.deleteCandidate = nil
                let client = profileClient
                return .run { send in
                    let ok = (try? await client.deleteProfile(candidate.id)) ?? false
                    await send(.deleteFinished(ok))
                }

            case let .deleteFinished(succeeded):
                if !succeeded {
                    state.statusMessageKey = "err_failed_delete_profile"
                    state.isErrorStatus = true
                }
                return .none

            case .dismissStatusMessage:
                state.statusMessageKey = nil
                state.isErrorStatus = false
                return .none

            case .editor(.presented(.delegate(.saved))):
                state.editor = nil
                state.statusMessageKey = nil
                state.isErrorStatus = false
                return .none

            case .editor(.presented(.delegate(.cancelled))):
                state.editor = nil
                return .none

            case .editor:
                return .none
            }
        }
        .ifLet(\.$editor, action: \.editor) {
            ProfileEditorFeature()
        }
    }
}
