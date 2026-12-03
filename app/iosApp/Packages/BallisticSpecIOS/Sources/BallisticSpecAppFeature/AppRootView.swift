import BallisticSpecClients
import BallisticSpecDesignSystem
import BallisticSpecHitFactorFeature
import BallisticSpecLocalization
import ComposableArchitecture
import SwiftUI

public struct AppRootView: View {
    @Bindable var store: StoreOf<AppFeature>
    @Environment(\.ballisticTheme) private var theme

    public init(store: StoreOf<AppFeature>) {
        self.store = store
    }

    public var body: some View {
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
                    BallisticLocalization.resolve(key: destination.localizationKey),
                    systemImage: destination.systemImage
                )
                .tag(destination)
            }
            .navigationTitle(BallisticLocalization.resolve(key: "app_name"))
        } detail: {
            NavigationStack(path: $store.scope(state: \.path, action: \.path)) {
                if store.selectedDestination == .hitFactor {
                    HitFactorView(store: store.scope(state: \.hitFactor, action: \.hitFactor))
                } else {
                    DestinationShellView(store: store)
                }
            } destination: { pathStore in
                switch pathStore.case {
                case let .detail(detailStore):
                    VStack(spacing: 12) {
                        Image(systemName: detailStore.destination.systemImage)
                            .font(.largeTitle)
                        Text(BallisticLocalization.resolve(key: detailStore.destination.localizationKey))
                            .font(.title2.weight(.semibold))
                    }
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
                    .navigationTitle(BallisticLocalization.resolve(key: detailStore.destination.localizationKey))
                }
            }
        }
        .ballisticTheme(
            mode: store.themeSettings.themeMode,
            nightVisionColor: store.themeSettings.nightVisionColor
        )
        .task {
            await store.send(.task).finish()
        }
    }
}

private struct DestinationShellView: View {
    let store: StoreOf<AppFeature>
    @Environment(\.ballisticTheme) private var theme

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                HStack(spacing: 12) {
                    Image(systemName: store.selectedDestination.systemImage)
                        .font(.title)
                        .foregroundStyle(theme.primary.swiftUIColor)
                    VStack(alignment: .leading, spacing: 4) {
                        Text(BallisticLocalization.resolve(key: store.selectedDestination.localizationKey))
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

                if store.selectedDestination == .settings {
                    SettingsShellControls(store: store)
                }
            }
            .padding()
        }
        .background(theme.background.swiftUIColor.ignoresSafeArea())
        .navigationTitle(
            store.selectedDestination == .settings
                ? BallisticLocalization.resolve(.settingsTitle)
                : BallisticLocalization.resolve(key: store.selectedDestination.localizationKey)
        )
    }
}

private struct SettingsShellControls: View {
    let store: StoreOf<AppFeature>
    @Environment(\.ballisticTheme) private var theme

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text("Appearance")
                .font(.headline)
                .foregroundStyle(theme.onBackground.swiftUIColor)

            Picker(
                "Theme Mode",
                selection: Binding(
                    get: { store.themeSettings.themeMode },
                    set: { store.send(.themeModeSelected($0)) }
                )
            ) {
                ForEach(BallisticThemeMode.allCases, id: \.self) { mode in
                    Text(mode.displayTitle).tag(mode)
                }
            }
            .pickerStyle(.segmented)

            if store.themeSettings.themeMode == .nightVision {
                Picker(
                    "Night Vision Color",
                    selection: Binding(
                        get: { store.themeSettings.nightVisionColor },
                        set: { store.send(.nightVisionColorSelected($0)) }
                    )
                ) {
                    ForEach(BallisticNightVisionColor.allCases, id: \.self) { palette in
                        Text(palette.displayTitle).tag(palette)
                    }
                }
            }
        }
        .padding()
        .background(theme.surface.swiftUIColor)
        .clipShape(RoundedRectangle(cornerRadius: 12))
        .overlay(
            RoundedRectangle(cornerRadius: 12)
                .stroke(theme.outline.swiftUIColor.opacity(0.4), lineWidth: 1)
        )
    }
}
