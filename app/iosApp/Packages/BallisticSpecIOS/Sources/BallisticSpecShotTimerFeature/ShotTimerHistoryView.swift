import BallisticSpecClients
import BallisticSpecDesignSystem
import BallisticSpecLocalization
import ComposableArchitecture
import SwiftUI

public struct ShotTimerHistoryView: View {
    let sessions: [ShotTimerSessionSnapshot]
    let expandedSessionId: String?
    let onToggleDetails: (String) -> Void
    let onDeleteSession: (String) -> Void
    let onSendToHitFactor: (ShotTimerSessionSnapshot) -> Void

    @Environment(\.ballisticTheme) private var theme
    @Environment(\.locale) private var locale

    public init(
        sessions: [ShotTimerSessionSnapshot],
        expandedSessionId: String?,
        onToggleDetails: @escaping (String) -> Void,
        onDeleteSession: @escaping (String) -> Void,
        onSendToHitFactor: @escaping (ShotTimerSessionSnapshot) -> Void
    ) {
        self.sessions = sessions
        self.expandedSessionId = expandedSessionId
        self.onToggleDetails = onToggleDetails
        self.onDeleteSession = onDeleteSession
        self.onSendToHitFactor = onSendToHitFactor
    }

    public var body: some View {
        if sessions.isEmpty {
            VStack(spacing: 10) {
                Image(systemName: "clock.arrow.circlepath")
                    .font(.largeTitle)
                    .foregroundStyle(theme.onSurfaceVariant.swiftUIColor)
                Text(BallisticLocalization.resolve(key: "shot_timer_no_drills_title", locale: locale))
                    .font(.headline)
                Text(BallisticLocalization.resolve(key: "shot_timer_no_drills_desc", locale: locale))
                    .font(.subheadline)
                    .foregroundStyle(theme.onSurfaceVariant.swiftUIColor)
                    .multilineTextAlignment(.center)
            }
            .padding(24)
            .frame(maxWidth: .infinity)
            .background(theme.surfaceContainer.swiftUIColor)
            .clipShape(RoundedRectangle(cornerRadius: 12))
        } else {
            LazyVStack(spacing: 12) {
                ForEach(sessions) { session in
                    sessionCard(session)
                }
            }
        }
    }

    private func sessionCard(_ session: ShotTimerSessionSnapshot) -> some View {
        let isExpanded = expandedSessionId == session.id
        return VStack(alignment: .leading, spacing: 8) {
            HStack {
                VStack(alignment: .leading, spacing: 2) {
                    Text(BallisticLocalization.resolve(key: session.drillPreset.localizationKey, locale: locale))
                        .font(.headline)
                        .foregroundStyle(theme.onBackground.swiftUIColor)
                    Text("\(formatSec(session.totalTimeMillis)) • \(session.shotCount) shots")
                        .font(.subheadline.monospacedDigit())
                        .foregroundStyle(theme.primary.swiftUIColor)
                }
                Spacer()
                Button(
                    BallisticLocalization.resolve(
                        key: isExpanded ? "btn_collapse_details" : "btn_expand_details",
                        locale: locale
                    )
                ) {
                    onToggleDetails(session.id)
                }
                .buttonStyle(.bordered)

                Button(role: .destructive) {
                    onDeleteSession(session.id)
                } label: {
                    Image(systemName: "trash")
                }
                .buttonStyle(.bordered)
            }

            if isExpanded {
                Divider()
                HStack(spacing: 16) {
                    statItem(key: "shot_timer_first_shot", value: formatSec(session.firstShotMillis))
                    statItem(key: "shot_timer_best_split", value: formatSec(session.bestSplitMillis))
                    statItem(key: "shot_timer_avg_split", value: formatSec(session.averageSplitMillis))
                }
                Button(BallisticLocalization.resolve(key: "shot_timer_hit_factor_btn", locale: locale)) {
                    onSendToHitFactor(session)
                }
                .buttonStyle(.borderedProminent)
            }
        }
        .padding()
        .background(theme.surfaceContainer.swiftUIColor)
        .clipShape(RoundedRectangle(cornerRadius: 12))
    }

    private func statItem(key: String, value: String) -> some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(BallisticLocalization.resolve(key: key, locale: locale))
                .font(.caption2)
                .foregroundStyle(theme.onSurfaceVariant.swiftUIColor)
            Text(value)
                .font(.subheadline.monospacedDigit().weight(.semibold))
        }
    }

    private func formatSec(_ ms: Int64) -> String {
        String(format: "%.2fs", locale: Locale(identifier: "en_US_POSIX"), Double(ms) / 1000.0)
    }
}
