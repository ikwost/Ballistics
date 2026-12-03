import BallisticSpecClients
import BallisticSpecDesignSystem
import BallisticSpecLocalization
import ComposableArchitecture
import SwiftUI

public struct HitFactorView: View {
    @Bindable var store: StoreOf<HitFactorFeature>
    @Environment(\.ballisticTheme) private var theme

    public init(store: StoreOf<HitFactorFeature>) {
        self.store = store
    }

    public var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                heroCard
                divisionPicker
                stageTimeCard
                scoringSection
                penaltiesSection
                tacticalInsightsCard
                actionButtons
            }
            .padding()
        }
        .background(theme.background.swiftUIColor.ignoresSafeArea())
        .navigationTitle(BallisticLocalization.resolve(key: "hit_factor_title"))
        .onAppear {
            store.send(.onAppear)
        }
    }

    private var heroCard: some View {
        let evaluation = store.evaluation
        return VStack(alignment: .leading, spacing: 10) {
            HStack {
                Text(BallisticLocalization.resolve(key: "shot_timer_hf_hero_label"))
                    .font(.caption.weight(.bold))
                    .foregroundStyle(theme.onSurfaceVariant.swiftUIColor)
                Spacer()
                shotAccountingPill
            }

            Text(
                String(
                    format: "%.4f",
                    locale: Locale(identifier: "en_US_POSIX"),
                    evaluation.hitFactor
                )
            )
            .font(.system(size: 42, weight: .bold, design: .monospaced))
            .foregroundStyle(theme.primary.swiftUIColor)

            VStack(alignment: .leading, spacing: 4) {
                Text(
                    BallisticLocalization.format(
                        key: "shot_timer_hf_points_summary",
                        arguments: [
                            evaluation.rawPoints,
                            evaluation.maxPossiblePoints,
                            evaluation.pointsPercentage,
                        ]
                    )
                )
                HStack(spacing: 16) {
                    Text(
                        BallisticLocalization.format(
                            key: "shot_timer_hf_time_summary",
                            arguments: [store.input.stageTimeSeconds]
                        )
                    )
                    Text(
                        BallisticLocalization.format(
                            key: "shot_timer_hf_accuracy_summary",
                            arguments: [evaluation.accuracyPercentage]
                        )
                    )
                }
            }
            .font(.subheadline)
            .foregroundStyle(theme.onBackground.swiftUIColor)
        }
        .padding()
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(theme.surfaceContainer.swiftUIColor)
        .clipShape(RoundedRectangle(cornerRadius: 14))
    }

    private var shotAccountingPill: some View {
        let text: String
        let tracked = store.initialShotsCount
        let totalShots = store.evaluation.totalShots
        if tracked > 0 {
            let diff = totalShots - tracked
            if diff == 0 {
                text = BallisticLocalization.format(
                    key: "shot_timer_hf_shots_accounted_format",
                    arguments: [Int64(totalShots), Int64(tracked)]
                )
            } else if diff < 0 {
                text = BallisticLocalization.format(
                    key: "shot_timer_hf_shots_uncounted",
                    arguments: [Int64(totalShots), Int64(tracked), Int64(-diff)]
                )
            } else {
                text = BallisticLocalization.format(
                    key: "shot_timer_hf_shots_extra",
                    arguments: [Int64(totalShots), Int64(tracked), Int64(diff)]
                )
            }
        } else {
            text = BallisticLocalization.format(
                key: "shot_timer_hf_shots_total_format",
                arguments: [Int64(store.evaluation.totalHits)]
            )
        }

        return Text(text)
            .font(.caption.weight(.semibold))
            .foregroundStyle(theme.secondary.swiftUIColor)
    }

    private var divisionPicker: some View {
        Picker(
            BallisticLocalization.resolve(key: "shot_timer_hit_factor_title"),
            selection: Binding(
                get: { store.input.powerFactor },
                set: { store.send(.powerFactorSelected($0)) }
            )
        ) {
            Text(BallisticLocalization.resolve(key: "shot_timer_hf_minor_short"))
                .tag(BallisticPowerFactor.minor)
            Text(BallisticLocalization.resolve(key: "shot_timer_hf_major_short"))
                .tag(BallisticPowerFactor.major)
        }
        .pickerStyle(.segmented)
        .labelsHidden()
    }

    private var stageTimeCard: some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack {
                Text(BallisticLocalization.resolve(key: "shot_timer_hf_stage_time_label"))
                    .font(.headline)
                    .foregroundStyle(theme.onBackground.swiftUIColor)
                Spacer()
                if let initialTime = store.initialTimerSeconds {
                    Button(
                        BallisticLocalization.format(
                            key: "shot_timer_hf_reset_to_timer",
                            arguments: [initialTime]
                        )
                    ) {
                        store.send(.resetToInitialTimer)
                    }
                    .buttonStyle(.bordered)
                }
            }

            HStack(spacing: 8) {
                timeDeltaButton(delta: -1.0, label: "-1.0s", key: "shot_timer_hf_sub_time_cd", absText: "1.0")
                timeDeltaButton(delta: -0.1, label: "-0.1s", key: "shot_timer_hf_sub_time_cd", absText: "0.1")

                TextField(
                    "5.00",
                    text: Binding(
                        get: { store.rawTimeString },
                        set: { store.send(.rawTimeStringChanged($0)) }
                    )
                )
                .keyboardType(.decimalPad)
                .multilineTextAlignment(.center)
                .font(.system(.title3, design: .monospaced).weight(.semibold))
                .padding(.vertical, 6)
                .background(theme.background.swiftUIColor)
                .clipShape(RoundedRectangle(cornerRadius: 8))
                .overlay(
                    RoundedRectangle(cornerRadius: 8)
                        .stroke(theme.outline.swiftUIColor.opacity(0.5), lineWidth: 1)
                )

                timeDeltaButton(delta: 0.1, label: "+0.1s", key: "shot_timer_hf_add_time_cd", absText: "0.1")
                timeDeltaButton(delta: 1.0, label: "+1.0s", key: "shot_timer_hf_add_time_cd", absText: "1.0")
            }
        }
        .padding()
        .background(theme.surface.swiftUIColor)
        .clipShape(RoundedRectangle(cornerRadius: 12))
    }

    private func timeDeltaButton(delta: Double, label: String, key: String, absText: String) -> some View {
        Button(label) {
            store.send(.adjustStageTime(delta))
        }
        .buttonStyle(.bordered)
        .accessibilityLabel(BallisticLocalization.format(key: key, arguments: [absText as NSString]))
    }

    private var scoringSection: some View {
        let isMajor = store.input.powerFactor == .major
        return VStack(alignment: .leading, spacing: 10) {
            Text(BallisticLocalization.resolve(key: "shot_timer_hf_scoring_section"))
                .font(.headline)
                .foregroundStyle(theme.onBackground.swiftUIColor)

            counterRow(
                label: BallisticLocalization.format(key: "shot_timer_hf_a_hits", arguments: [Int64(5)]),
                count: store.input.aHits,
                pointsText: "+\(store.evaluation.aPoints)",
                zone: .alpha
            )
            counterRow(
                label: BallisticLocalization.format(key: "shot_timer_hf_c_hits", arguments: [Int64(isMajor ? 4 : 3)]),
                count: store.input.cHits,
                pointsText: "+\(store.evaluation.cPoints)",
                zone: .charlie
            )
            counterRow(
                label: BallisticLocalization.format(key: "shot_timer_hf_d_hits", arguments: [Int64(isMajor ? 2 : 1)]),
                count: store.input.dHits,
                pointsText: "+\(store.evaluation.dPoints)",
                zone: .delta
            )
        }
        .padding()
        .background(theme.surface.swiftUIColor)
        .clipShape(RoundedRectangle(cornerRadius: 12))
    }

    private var penaltiesSection: some View {
        VStack(alignment: .leading, spacing: 10) {
            Text(BallisticLocalization.resolve(key: "shot_timer_hf_penalties_section"))
                .font(.headline)
                .foregroundStyle(theme.onBackground.swiftUIColor)

            counterRow(
                label: BallisticLocalization.resolve(key: "shot_timer_hf_misses"),
                count: store.input.misses,
                pointsText: "-\(store.evaluation.missPenalties)",
                zone: .miss,
                isPenalty: true
            )
            counterRow(
                label: BallisticLocalization.resolve(key: "shot_timer_hf_no_shoots"),
                count: store.input.noShoots,
                pointsText: "-\(store.evaluation.noShootPenalties)",
                zone: .noShoot,
                isPenalty: true
            )
            counterRow(
                label: BallisticLocalization.resolve(key: "shot_timer_hf_procedurals"),
                count: store.input.procedurals,
                pointsText: "-\(store.evaluation.proceduralPenalties)",
                zone: .procedural,
                isPenalty: true
            )
        }
        .padding()
        .background(theme.surface.swiftUIColor)
        .clipShape(RoundedRectangle(cornerRadius: 12))
    }

    private func counterRow(
        label: String,
        count: Int,
        pointsText: String,
        zone: HitFactorZone,
        isPenalty: Bool = false
    ) -> some View {
        HStack {
            VStack(alignment: .leading, spacing: 2) {
                Text(label)
                    .font(.body.weight(.medium))
                    .foregroundStyle(theme.onBackground.swiftUIColor)
                Text(pointsText)
                    .font(.caption.monospacedDigit())
                    .foregroundStyle(isPenalty ? theme.error.swiftUIColor : theme.secondary.swiftUIColor)
            }
            Spacer()
            HStack(spacing: 12) {
                Button {
                    store.send(.decrement(zone))
                } label: {
                    Image(systemName: "minus.circle")
                        .font(.title3)
                }
                .disabled(count == 0)
                .accessibilityLabel(BallisticLocalization.format(key: "shot_timer_hf_dec_cd", arguments: [label as NSString]))

                Text("\(count)")
                    .font(.system(.title3, design: .monospaced).weight(.semibold))
                    .frame(minWidth: 32)
                    .foregroundStyle(theme.onBackground.swiftUIColor)

                Button {
                    store.send(.increment(zone))
                } label: {
                    Image(systemName: "plus.circle.fill")
                        .font(.title3)
                }
                .accessibilityLabel(BallisticLocalization.format(key: "shot_timer_hf_inc_cd", arguments: [label as NSString]))
            }
        }
        .padding(.vertical, 4)
    }

    private var tacticalInsightsCard: some View {
        VStack(alignment: .leading, spacing: 10) {
            Button {
                store.send(.toggleTacticalExpanded)
            } label: {
                HStack {
                    Text(BallisticLocalization.resolve(key: "shot_timer_hf_tactical_section"))
                        .font(.headline)
                        .foregroundStyle(theme.onBackground.swiftUIColor)
                    Spacer()
                    Image(systemName: store.isTacticalExpanded ? "chevron.up" : "chevron.down")
                        .foregroundStyle(theme.onSurfaceVariant.swiftUIColor)
                }
            }
            .buttonStyle(.plain)

            if store.isTacticalExpanded {
                VStack(alignment: .leading, spacing: 6) {
                    Text(
                        BallisticLocalization.format(
                            key: "shot_timer_hf_break_even_ca",
                            arguments: [store.evaluation.cToABreakEvenSeconds]
                        )
                    )
                    Text(
                        BallisticLocalization.format(
                            key: "shot_timer_hf_break_even_miss",
                            arguments: [store.evaluation.missMakeupBreakEvenSeconds]
                        )
                    )
                    if store.evaluation.majorVsMinorDeltaPoints > 0 {
                        let deltaHfText = String(
                            format: "%.4f",
                            locale: Locale(identifier: "en_US_POSIX"),
                            store.evaluation.majorVsMinorDeltaHitFactor
                        )
                        Text(
                            "\(BallisticLocalization.resolve(key: "shot_timer_hf_major_short")) Δ: +\(store.evaluation.majorVsMinorDeltaPoints) pts (+\(deltaHfText) HF)"
                        )
                    }
                }
                .font(.subheadline)
                .foregroundStyle(theme.onSurfaceVariant.swiftUIColor)
            }
        }
        .padding()
        .background(theme.surface.swiftUIColor)
        .clipShape(RoundedRectangle(cornerRadius: 12))
    }

    private var actionButtons: some View {
        let reportText = HitFactorShareFormatter.generateReport(
            input: store.input,
            evaluation: store.evaluation
        )
        return HStack(spacing: 12) {
            Button(BallisticLocalization.resolve(key: "shot_timer_hf_reset_btn"), role: .destructive) {
                store.send(.resetScores)
            }
            .buttonStyle(.bordered)
            .frame(maxWidth: .infinity)

            ShareLink(item: reportText) {
                Label(
                    BallisticLocalization.resolve(key: "shot_timer_hf_share_btn"),
                    systemImage: "square.and.arrow.up"
                )
                .frame(maxWidth: .infinity)
            }
            .buttonStyle(.borderedProminent)
            .frame(maxWidth: .infinity)
        }
    }
}
