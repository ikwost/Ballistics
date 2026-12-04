import BallisticSpecBallisticsFeature
import BallisticSpecClients
import BallisticSpecDesignSystem
import BallisticSpecFavoritesFeature
import BallisticSpecHitFactorFeature
import BallisticSpecLocalization
import BallisticSpecMatchFeature
import BallisticSpecSettingsFeature
import BallisticSpecShotTimerFeature
import BallisticSpecSniperFeature
import BallisticSpecTargetFeature
import ComposableArchitecture
import SwiftUI

public struct AppRootView: View {
    @Bindable var store: StoreOf<AppFeature>
    @Environment(\.ballisticTheme) private var theme
    @Environment(\.scenePhase) private var scenePhase

    public init(store: StoreOf<AppFeature>) {
        self.store = store
    }

    public var body: some View {
        let activeLocale = BallisticLocalization.appleLocale(forAndroidCode: store.themeSettings.languageCode)

        NavigationSplitView {
            List(
                AppDestination.allCases,
                selection: Binding(
                    get: { store.selectedDestination },
                    set: { destination in
                        if let destination {
                            store.send(.destinationSelected(destination))
                        }
                    }
                )
            ) { destination in
                Label(
                    BallisticLocalization.resolve(key: destination.localizationKey, locale: activeLocale),
                    systemImage: destination.systemImage
                )
                .tag(destination)
            }
            .navigationTitle(BallisticLocalization.resolve(key: "app_name", locale: activeLocale))
        } detail: {
            NavigationStack(path: $store.scope(state: \.path, action: \.path)) {
                switch store.selectedDestination {
                case .targetAnalysis:
                    TargetView(store: store.scope(state: \.target, action: \.target))
                case .ballisticTable:
                    BallisticsView(store: store.scope(state: \.ballistics, action: \.ballistics))
                case .shotTimer:
                    ShotTimerView(store: store.scope(state: \.shotTimer, action: \.shotTimer))
                case .favorites:
                    FavoritesView(store: store.scope(state: \.favorites, action: \.favorites))
                case .hitFactor:
                    HitFactorView(store: store.scope(state: \.hitFactor, action: \.hitFactor))
                case .matchManagement:
                    MatchManagementView(store: store.scope(state: \.match, action: \.match))
                case .settings:
                    SettingsView(store: store.scope(state: \.settings, action: \.settings))
                case .sniperMode:
                    SniperView(store: store.scope(state: \.sniper, action: \.sniper))
                }
            } destination: { pathStore in
                switch pathStore.case {
                case let .detail(detailStore):
                    VStack(spacing: 12) {
                        Image(systemName: detailStore.destination.systemImage)
                            .font(.largeTitle)
                        Text(BallisticLocalization.resolve(key: detailStore.destination.localizationKey, locale: activeLocale))
                            .font(.title2.weight(.semibold))
                    }
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
                    .navigationTitle(BallisticLocalization.resolve(key: detailStore.destination.localizationKey, locale: activeLocale))
                }
            }
        }
        .environment(\.locale, activeLocale ?? .autoupdatingCurrent)
        .ballisticTheme(
            mode: store.themeSettings.themeMode,
            nightVisionColor: store.themeSettings.nightVisionColor
        )
        .onChange(of: scenePhase) { _, newPhase in
            store.send(.scenePhaseChanged(newPhase == .active))
        }
        .task {
            await store.send(.task).finish()
        }
    }
}

private struct DestinationShellView: View {
    let store: StoreOf<AppFeature>
    let locale: Locale?
    @Environment(\.ballisticTheme) private var theme

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                HStack(spacing: 12) {
                    Image(systemName: store.selectedDestination.systemImage)
                        .font(.title)
                        .foregroundStyle(theme.primary.swiftUIColor)
                    VStack(alignment: .leading, spacing: 4) {
                        Text(BallisticLocalization.resolve(key: store.selectedDestination.localizationKey, locale: locale))
                            .font(.title2.weight(.bold))
                            .foregroundStyle(theme.onBackground.swiftUIColor)
                        Text("Shared KMP + SKIE + TCA Shell")
                            .font(.subheadline)
                            .foregroundStyle(theme.onSurfaceVariant.swiftUIColor)
                    }
                }
                .padding()
                .frame(maxWidth: .infinity, alignment: .leading)
                .background(theme.surfaceContainer.swiftUIColor)
                .clipShape(RoundedRectangle(cornerRadius: 12))
            }
            .padding()
        }
        .background(theme.background.swiftUIColor.ignoresSafeArea())
        .navigationTitle(BallisticLocalization.resolve(key: store.selectedDestination.localizationKey, locale: locale))
    }
}
