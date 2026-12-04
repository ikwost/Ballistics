import BallisticSpecClients
import BallisticSpecDesignSystem
import BallisticSpecLocalization
import ComposableArchitecture
import SwiftUI

public struct ShotTimerView: View {
    @Bindable var store: StoreOf<ShotTimerFeature>
    @Environment(\.ballisticTheme) private var theme
    @Environment(\.locale) private var locale

    public init(store: StoreOf<ShotTimerFeature>) {
        self.store = store
    }

    public var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 14) {
                Picker("", selection: Binding(
                    get: { store.showingHistory },
                    set: { store.send(.toggleHistory($0)) }
                )) {
                    Text(BallisticLocalization.resolve(key: "shot_timer_title", locale: locale)).tag(false)
                    Text(BallisticLocalization.resolve(key: "shot_timer_history_title", locale: locale)).tag(true)
                }
                .pickerStyle(.segmented)

                if let msgKey = store.statusMessageKey {
                    statusBanner(BallisticLocalization.resolve(key: msgKey, locale: locale), isError: false)
                } else if let err = store.errorMessage {
                    statusBanner(err, isError: true)
                }

                if store.showingHistory {
                    ShotTimerHistoryView(
                        sessions: store.sessions,
                        expandedSessionId: store.expandedSessionId,
                        onToggleDetails: { store.send(.toggleSessionDetails($0)) },
                        onDeleteSession: { store.send(.deleteSessionTapped($0)) },
                        onSendToHitFactor: { store.send(.sendHistoryToHitFactor($0)) }
                    )
                } else {
                    liveTimerContent
                }
            }
            .padding()
        }
        .background(theme.background.swiftUIColor.ignoresSafeArea())
        .navigationTitle(BallisticLocalization.resolve(key: "shot_timer_title", locale: locale))
        .task {
            await store.send(.task).finish()
        }
        .sheet(
            isPresented: Binding(
                get: { store.isTimingSheetPresented },
                set: { store.send(.setTimingSheetPresented($0)) }
            )
        ) {
            timingConfigSheet
        }
    }

    private var liveTimerContent: some View {
        VStack(alignment: .leading, spacing: 14) {
            heroClockCard
            setupChipsSection
            controlsBar
            if !store.currentShots.isEmpty {
                splitsSection
                postStageActions
            }
        }
    }

    private var heroClockCard: some View {
        VStack(alignment: .center, spacing: 8) {
            Text(stageBadgeTitle)
                .font(.caption.weight(.bold))
                .foregroundStyle(stageAccentColor)

            Text(clockDisplay)
                .font(.system(size: 52, weight: .bold, design: .monospaced))
                .foregroundStyle(theme.onBackground.swiftUIColor)

            ProgressView(value: Double(store.liveRms), total: 1.0)
                .tint(theme.primary.swiftUIColor)

            HStack {
                Text("\(BallisticLocalization.resolve(key: "shot_timer_shots", locale: locale)): \(store.currentShots.count)")
                Spacer()
                if let first = store.currentShots.first {
                    Text("\(BallisticLocalization.resolve(key: "shot_timer_first_shot", locale: locale)): \(formatSec(first.absoluteTimeMillis))")
                }
            }
            .font(.caption.monospacedDigit())
            .foregroundStyle(theme.onSurfaceVariant.swiftUIColor)
        }
        .padding(18)
        .frame(maxWidth: .infinity)
        .background(theme.surfaceContainer.swiftUIColor)
        .clipShape(RoundedRectangle(cornerRadius: 14))
    }

    private var setupChipsSection: some View {
        VStack(alignment: .leading, spacing: 10) {
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 8) {
                    Menu {
                        ForEach(ShotTimerDrillOption.allCases) { drill in
                            Button(BallisticLocalization.resolve(key: drill.localizationKey, locale: locale)) {
                                store.send(.drillPresetSelected(drill))
                            }
                        }
                    } label: {
                        Label(
                            BallisticLocalization.resolve(key: store.config.drillPreset.localizationKey, locale: locale),
                            systemImage: "list.bullet.rectangle"
                        )
                    }
                    .buttonStyle(.bordered)

                    Menu {
                        ForEach(ShotTimerDelayOption.allCases) { opt in
                            Button(BallisticLocalization.resolve(key: delayChipKey(opt), locale: locale)) {
                                store.send(.delayModeSelected(opt))
                            }
                        }
                    } label: {
                        Text(BallisticLocalization.resolve(key: delayChipKey(store.config.delayMode), locale: locale))
                    }
                    .buttonStyle(.bordered)

                    Menu {
                        ForEach(ShotTimerRangeEnv.allCases) { env in
                            Button(BallisticLocalization.resolve(key: envChipKey(env), locale: locale)) {
                                store.send(.rangeEnvSelected(env))
                            }
                        }
                    } label: {
                        Text(BallisticLocalization.resolve(key: envChipKey(store.config.rangeEnvironment), locale: locale))
                    }
                    .buttonStyle(.bordered)

                    Menu {
                        ForEach(ShotTimerOperatingModeOption.allCases) { mode in
                            Button(BallisticLocalization.resolve(key: modeChipKey(mode), locale: locale)) {
                                store.send(.operatingModeSelected(mode))
                            }
                        }
                    } label: {
                        Text(BallisticLocalization.resolve(key: modeChipKey(store.config.operatingMode), locale: locale))
                    }
                    .buttonStyle(.bordered)

                    Button(BallisticLocalization.resolve(key: "shot_timer_timing_title", locale: locale)) {
                        store.send(.setTimingSheetPresented(true))
                    }
                    .buttonStyle(.bordered)
                }
            }

            HStack(spacing: 12) {
                Text(BallisticLocalization.resolve(key: "shot_timer_sensitivity_label", locale: locale))
                    .font(.caption)
                Slider(
                    value: Binding(
                        get: { Double(store.config.sensitivityThreshold) },
                        set: { store.send(.sensitivityChanged(Float($0))) }
                    ),
                    in: 0.1...1.0,
                    step: 0.05
                )
                Button(store.isMonitoringSensitivity ? "MON ON" : "MON") {
                    store.send(.toggleSensitivityMonitoring)
                }
                .buttonStyle(.bordered)
                .font(.caption2)
            }
        }
    }

    private var controlsBar: some View {
        HStack(spacing: 12) {
            if store.isRunningStage {
                Button(role: .destructive) {
                    store.send(.stopTapped)
                } label: {
                    Text(BallisticLocalization.resolve(key: "shot_timer_stop", locale: locale))
                        .frame(maxWidth: .infinity)
                }
                .buttonStyle(.borderedProminent)
            } else {
                Button {
                    store.send(.startTapped)
                } label: {
                    Text(BallisticLocalization.resolve(key: "shot_timer_start", locale: locale))
                        .frame(maxWidth: .infinity)
                }
                .buttonStyle(.borderedProminent)

                Button {
                    store.send(.resetTapped)
                } label: {
                    Text(BallisticLocalization.resolve(key: "shot_timer_reset", locale: locale))
                }
                .buttonStyle(.bordered)
            }
        }
    }

    private var splitsSection: some View {
        VStack(alignment: .leading, spacing: 8) {
            Text(BallisticLocalization.resolve(key: "shot_timer_split", locale: locale))
                .font(.caption.weight(.bold))
                .foregroundStyle(theme.onSurfaceVariant.swiftUIColor)

            ForEach(store.currentShots) { shot in
                HStack {
                    Text("#\(shot.shotNumber)")
                        .font(.caption.monospacedDigit().weight(.bold))
                    Spacer()
                    Text(shot.shotNumber == 1 ? formatSec(shot.splitTimeMillis) : "+\(formatSec(shot.splitTimeMillis))")
                        .font(.subheadline.monospacedDigit())
                        .foregroundStyle(shot.isLate ? theme.error.swiftUIColor : theme.primary.swiftUIColor)
                    Text(formatSec(shot.absoluteTimeMillis))
                        .font(.subheadline.monospacedDigit())
                        .frame(width: 72, alignment: .trailing)
                }
                .padding(.vertical, 4)
            }
        }
        .padding()
        .background(theme.surfaceContainer.swiftUIColor)
        .clipShape(RoundedRectangle(cornerRadius: 12))
    }

    private var postStageActions: some View {
        VStack(spacing: 10) {
            HStack(spacing: 10) {
                Button {
                    store.send(.saveDrillTapped)
                } label: {
                    Label(BallisticLocalization.resolve(key: "shot_timer_save", locale: locale), systemImage: "square.and.arrow.down")
                        .frame(maxWidth: .infinity)
                }
                .buttonStyle(.bordered)

                Button {
                    store.send(.sendToHitFactorTapped)
                } label: {
                    Label(BallisticLocalization.resolve(key: "shot_timer_hit_factor_btn", locale: locale), systemImage: "chart.bar.xaxis")
                        .frame(maxWidth: .infinity)
                }
                .buttonStyle(.borderedProminent)
            }

            if let report = store.activeReportText {
                ShareLink(
                    item: report,
                    subject: Text(BallisticLocalization.resolve(key: "shot_timer_share_drill_title", locale: locale))
                ) {
                    Label(BallisticLocalization.resolve(key: "shot_timer_share_cd", locale: locale), systemImage: "square.and.arrow.up")
                }
            } else {
                Button {
                    store.send(.shareReportTapped)
                } label: {
                    Label(BallisticLocalization.resolve(key: "shot_timer_share_cd", locale: locale), systemImage: "square.and.arrow.up")
                }
                .buttonStyle(.bordered)
            }
        }
    }

    private var timingConfigSheet: some View {
        NavigationStack {
            Form {
                Section(BallisticLocalization.resolve(key: "shot_timer_timing_title", locale: locale)) {
                    Picker(
                        BallisticLocalization.resolve(key: "shot_timer_timing_title", locale: locale),
                        selection: Binding(
                            get: { store.config.timingMode },
                            set: { store.send(.timingModeChanged($0)) }
                        )
                    ) {
                        Text(BallisticLocalization.resolve(key: "shot_timer_timing_mode_builtin", locale: locale)).tag(ShotTimerTimingModeOption.presetDefault)
                        Text(BallisticLocalization.resolve(key: "shot_timer_timing_mode_custom", locale: locale)).tag(ShotTimerTimingModeOption.custom)
                    }
                    .pickerStyle(.segmented)

                    TextField(
                        BallisticLocalization.resolve(key: "shot_timer_par_label", locale: locale),
                        text: Binding(
                            get: { store.parSecondsInput },
                            set: { store.send(.parSecondsInputChanged($0)) }
                        )
                    )
                    #if os(iOS)
                    .keyboardType(.decimalPad)
                    #endif

                    TextField(
                        BallisticLocalization.resolve(key: "shot_timer_time_limit_label", locale: locale),
                        text: Binding(
                            get: { store.limitSecondsInput },
                            set: { store.send(.limitSecondsInputChanged($0)) }
                        )
                    )
                    #if os(iOS)
                    .keyboardType(.decimalPad)
                    #endif
                }

                if store.config.hasTimingConflict {
                    Section {
                        Text(BallisticLocalization.resolve(key: "shot_timer_timing_conflict_warning", locale: locale))
                            .foregroundStyle(theme.error.swiftUIColor)
                        Button(BallisticLocalization.resolve(key: "shot_timer_timing_conflict_fix", locale: locale)) {
                            store.send(.fixTimingConflictTapped)
                        }
                    }
                }
            }
            .navigationTitle(BallisticLocalization.resolve(key: "shot_timer_timing_title", locale: locale))
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button(BallisticLocalization.resolve(key: "btn_apply", locale: locale)) {
                        store.send(.applyCustomTiming)
                    }
                }
                ToolbarItem(placement: .cancellationAction) {
                    Button(BallisticLocalization.resolve(key: "btn_cancel", locale: locale)) {
                        store.send(.setTimingSheetPresented(false))
                    }
                }
            }
        }
    }

    private var stageBadgeTitle: String {
        switch store.stageState {
        case .idle:
            return BallisticLocalization.resolve(key: "shot_timer_ready", locale: locale)
        case .delay:
            return BallisticLocalization.resolve(key: "shot_timer_standby", locale: locale)
        case .beep:
            return BallisticLocalization.resolve(key: "shot_timer_beep", locale: locale)
        case .recording:
            return BallisticLocalization.resolve(key: "shot_timer_recording", locale: locale)
        case let .stopped(_, _, _, isParExceeded, _, _, _, _, _, _, _):
            return BallisticLocalization.resolve(
                key: isParExceeded ? "shot_timer_par_exceeded" : "shot_timer_stopped",
                locale: locale
            )
        }
    }

    private var stageAccentColor: Color {
        switch store.stageState {
        case .idle: theme.onSurfaceVariant.swiftUIColor
        case .delay: Color.orange
        case .beep, .recording: theme.primary.swiftUIColor
        case let .stopped(_, _, _, isParExceeded, _, _, _, _, _, _, _):
            isParExceeded ? theme.error.swiftUIColor : theme.primary.swiftUIColor
        }
    }

    private var clockDisplay: String {
        switch store.stageState {
        case let .delay(rem, _):
            return formatSec(rem)
        default:
            return formatSec(store.totalTimeMillis)
        }
    }

    private func delayChipKey(_ mode: ShotTimerDelayOption) -> String {
        switch mode {
        case .random1to3s: "shot_timer_delay_random_chip"
        case .random1to4s: "shot_timer_delay_random_1_4s_chip"
        case .fixed2s: "shot_timer_delay_2s_chip"
        case .fixed3s: "shot_timer_delay_3s_chip"
        case .instant: "shot_timer_delay_instant_chip"
        }
    }

    private func envChipKey(_ env: ShotTimerRangeEnv) -> String {
        switch env {
        case .outdoorFast: "shot_timer_env_outdoor_chip"
        case .indoorReverb: "shot_timer_env_indoor_chip"
        case .suppressed22Lr: "shot_timer_env_suppressed_chip"
        }
    }

    private func modeChipKey(_ mode: ShotTimerOperatingModeOption) -> String {
        switch mode {
        case .liveFire: "shot_timer_mode_live_chip"
        case .dryFire: "shot_timer_mode_dry_chip"
        }
    }

    private func formatSec(_ ms: Int64) -> String {
        String(format: "%.2f", locale: Locale(identifier: "en_US_POSIX"), Double(ms) / 1000.0)
    }

    private func statusBanner(_ text: String, isError: Bool) -> some View {
        HStack {
            Text(text)
                .font(.caption.weight(.semibold))
                .foregroundStyle(isError ? theme.error.swiftUIColor : theme.primary.swiftUIColor)
            Spacer()
            Button {
                store.send(.dismissStatusMessage)
            } label: {
                Image(systemName: "xmark.circle")
            }
        }
        .padding(10)
        .background(theme.surfaceContainer.swiftUIColor)
        .clipShape(RoundedRectangle(cornerRadius: 10))
    }
}
