import BallisticSpecClients
import BallisticSpecDesignSystem
import BallisticSpecLocalization
import ComposableArchitecture
import SwiftUI

public struct FavoritesView: View {
    @Bindable var store: StoreOf<FavoritesFeature>
    @Environment(\.ballisticTheme) private var theme
    @Environment(\.locale) private var locale

    public init(store: StoreOf<FavoritesFeature>) {
        self.store = store
    }

    public var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 14) {
                if let statusKey = store.statusMessageKey {
                    statusBanner(key: statusKey)
                }

                if store.profiles.isEmpty {
                    emptyStateCard
                } else {
                    ForEach(store.profiles) { profile in
                        profileRowCard(profile: profile)
                    }
                }
            }
            .padding()
        }
        .background(theme.background.swiftUIColor.ignoresSafeArea())
        .navigationTitle(BallisticLocalization.resolve(key: "favorites_title", locale: locale))
        .toolbar {
            ToolbarItem(placement: .primaryAction) {
                Button {
                    store.send(.addProfileTapped)
                } label: {
                    Image(systemName: "plus")
                }
                .accessibilityLabel(BallisticLocalization.resolve(key: "add_profile_title", locale: locale))
            }
        }
        .task {
            await store.send(.task).finish()
        }
        .sheet(
            item: $store.scope(state: \.editor, action: \.editor)
        ) { editorStore in
            ProfileEditorView(store: editorStore)
        }
        .alert(
            BallisticLocalization.resolve(key: "delete_profile_title", locale: locale),
            isPresented: Binding(
                get: { store.deleteCandidate != nil },
                set: { presented in
                    if !presented {
                        store.send(.dismissDeleteConfirmation)
                    }
                }
            ),
            presenting: store.deleteCandidate
        ) { _ in
            Button(BallisticLocalization.resolve(key: "btn_cancel", locale: locale), role: .cancel) {
                store.send(.dismissDeleteConfirmation)
            }
            Button(BallisticLocalization.resolve(key: "btn_remove", locale: locale), role: .destructive) {
                store.send(.confirmDeleteProfile)
            }
        } message: { candidate in
            Text(
                BallisticLocalization.format(
                    key: "delete_profile_confirm_msg",
                    locale: locale,
                    arguments: [candidate.title as NSString]
                )
            )
        }
    }

    private func statusBanner(key: String) -> some View {
        HStack(spacing: 10) {
            Image(systemName: "exclamationmark.triangle.fill")
                .foregroundStyle(theme.error.swiftUIColor)
            Text(BallisticLocalization.resolve(key: key, locale: locale))
                .font(.subheadline.weight(.medium))
                .foregroundStyle(theme.onBackground.swiftUIColor)
            Spacer()
            Button {
                store.send(.dismissStatusMessage)
            } label: {
                Image(systemName: "xmark")
                    .font(.caption.weight(.bold))
            }
        }
        .padding()
        .background(theme.error.swiftUIColor.opacity(0.16))
        .clipShape(RoundedRectangle(cornerRadius: 12))
    }

    private var emptyStateCard: some View {
        VStack(spacing: 12) {
            Image(systemName: "star.slash")
                .font(.largeTitle)
                .foregroundStyle(theme.onSurfaceVariant.swiftUIColor)
            Text(BallisticLocalization.resolve(key: "empty_favorites_title", locale: locale))
                .font(.headline)
                .foregroundStyle(theme.onBackground.swiftUIColor)
            Text(BallisticLocalization.resolve(key: "empty_favorites_subtitle", locale: locale))
                .font(.subheadline)
                .multilineTextAlignment(.center)
                .foregroundStyle(theme.onSurfaceVariant.swiftUIColor)
            Button(BallisticLocalization.resolve(key: "add_profile_title", locale: locale)) {
                store.send(.addProfileTapped)
            }
            .buttonStyle(.borderedProminent)
        }
        .padding(24)
        .frame(maxWidth: .infinity)
        .background(theme.surfaceContainer.swiftUIColor)
        .clipShape(RoundedRectangle(cornerRadius: 14))
    }

    private func profileRowCard(profile: ShootingProfileSnapshot) -> some View {
        let isActive = profile.id == store.activeProfileId || profile.isActive
        return VStack(alignment: .leading, spacing: 10) {
            HStack(alignment: .top) {
                VStack(alignment: .leading, spacing: 4) {
                    Text(profile.title)
                        .font(.headline)
                        .foregroundStyle(theme.onBackground.swiftUIColor)
                    Text("\(profile.caliber.displayName) • \(profile.rifleName)")
                        .font(.subheadline)
                        .foregroundStyle(theme.onSurfaceVariant.swiftUIColor)
                    Text(
                        BallisticLocalization.format(
                            key: "badge_grain_bc_format",
                            locale: locale,
                            arguments: [profile.bulletGrain as NSString, Double(profile.ballisticCoefficient)]
                        ) + " • \(profile.velocityValue) \(profile.velocityUnit.symbol)"
                    )
                    .font(.caption.monospacedDigit())
                    .foregroundStyle(theme.secondary.swiftUIColor)
                }

                Spacer()

                if isActive {
                    Text(BallisticLocalization.resolve(key: "active_profile_badge", locale: locale))
                        .font(.caption2.weight(.bold))
                        .padding(.horizontal, 8)
                        .padding(.vertical, 4)
                        .background(theme.primary.swiftUIColor.opacity(0.2))
                        .foregroundStyle(theme.primary.swiftUIColor)
                        .clipShape(Capsule())
                }
            }

            if !profile.notes.isEmpty {
                Text(profile.notes)
                    .font(.caption)
                    .foregroundStyle(theme.onSurfaceVariant.swiftUIColor)
                    .lineLimit(2)
            }

            HStack(spacing: 10) {
                if !isActive {
                    Button(BallisticLocalization.resolve(key: "btn_select", locale: locale)) {
                        store.send(.selectActiveTapped(profile))
                    }
                    .buttonStyle(.borderedProminent)
                }

                Button(BallisticLocalization.resolve(key: "edit_profile_title", locale: locale)) {
                    store.send(.editProfileTapped(profile))
                }
                .buttonStyle(.bordered)

                Spacer()

                Button(role: .destructive) {
                    store.send(.requestDeleteTapped(profile))
                } label: {
                    Image(systemName: "trash")
                }
                .buttonStyle(.bordered)
                .accessibilityLabel(BallisticLocalization.resolve(key: "btn_remove", locale: locale))
            }
        }
        .padding()
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(theme.surfaceContainer.swiftUIColor)
        .clipShape(RoundedRectangle(cornerRadius: 14))
        .overlay(
            RoundedRectangle(cornerRadius: 14)
                .stroke(isActive ? theme.primary.swiftUIColor : theme.outline.swiftUIColor.opacity(0.25), lineWidth: isActive ? 2 : 1)
        )
    }
}
