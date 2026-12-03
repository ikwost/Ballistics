import BallisticSpecClients
import BallisticSpecDesignSystem
import BallisticSpecLocalization
import ComposableArchitecture
import SwiftUI

public struct SniperView: View {
    @Bindable var store: StoreOf<SniperFeature>
    @Environment(\.ballisticTheme) private var theme
    @Environment(\.locale) private var locale

    public init(store: StoreOf<SniperFeature>) {
        self.store = store
    }

    public var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 14) {
                if !store.stageTargets.isEmpty {
                    stageTargetsStrip
                }
                heroSolutionCard
                reticleSection
                rangeAndWindDeck
                countdownAndToolsBar
            }
            .padding()
        }
        .background(theme.background.swiftUIColor.ignoresSafeArea())
        .navigationTitle(BallisticLocalization.resolve(key: "sniper_hud_title", locale: locale))
        .toolbar {
            ToolbarItemGroup(placement: .primaryAction) {
                Button {
                    store.send(.setSensorSheetPresented(true))
                } label: {
                    Image(systemName: "sensor.tag.radiowaves.forward")
                }
                .accessibilityLabel(BallisticLocalization.resolve(key: "sniper_sensors_weather_cd", locale: locale))
            }
        }
        .task {
            await store.send(.task).finish()
        }
        .sheet(
            isPresented: Binding(
                get: { store.isWezSheetPresented },
                set: { store.send(.setWezSheetPresented($0)) }
            )
        ) {
            WezSimulationView(
                parameters: store.wezParameters,
                result: store.wezResult,
                isRunning: store.isRunningWez,
                onSilhouetteChanged: { store.send(.wezSilhouetteChanged($0)) },
                onMvSdChanged: { store.send(.wezMvSdChanged($0)) },
                onRiflePrecisionChanged: { store.send(.wezRiflePrecisionChanged($0)) },
                onWindSdChanged: { store.send(.wezWindSdChanged($0)) },
                onRunSimulation: { store.send(.runWezSimulation) },
                onDismiss: { store.send(.setWezSheetPresented(false)) }
            )
        }
        .sheet(
            isPresented: Binding(
                get: { store.isSensorSheetPresented },
                set: { store.send(.setSensorSheetPresented($0)) }
            )
        ) {
            sensorWeatherSheet
        }
        .sheet(
            isPresented: Binding(
                get: { store.isDensityAltitudeSheetPresented },
                set: { store.send(.setDensityAltitudeSheetPresented($0)) }
            )
        ) {
            densityAltitudeSheet
        }
        .sheet(
            isPresented: Binding(
                get: { store.isTruingSheetPresented },
                set: { store.send(.setTruingSheetPresented($0)) }
            )
        ) {
            truingSheet
        }
    }

    private var stageTargetsStrip: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 8) {
                ForEach(store.stageTargets) { entry in
                    let selected = entry.id == store.activeStageTargetId
                    Button("\(entry.label) (\(Int(entry.distanceMeters))m)") {
                        store.send(.selectStageTarget(entry))
                    }
                    .buttonStyle(.borderedProminent)
                    .tint(selected ? theme.primary.swiftUIColor : theme.surfaceContainer.swiftUIColor)
                    .foregroundStyle(selected ? theme.onPrimary.swiftUIColor : theme.onBackground.swiftUIColor)
                }
            }
        }
    }

    private var heroSolutionCard: some View {
        let sol = store.solution
        let isMil = sol.isMilOptic
        let unitLabel = isMil ? "MIL" : "MOA"
        let elevVal = isMil ? sol.elevationMil : sol.elevationMoa
        let windVal = isMil ? sol.windageMilAvg : sol.windageMoaAvg
        let elevText = String(format: "%.2f", locale: Locale(identifier: "en_US_POSIX"), Double(elevVal))
        let windText = String(format: "%.2f", locale: Locale(identifier: "en_US_POSIX"), Double(abs(windVal)))
        let tofText = String(format: "%.2fs", locale: Locale(identifier: "en_US_POSIX"), Double(sol.flightTimeSeconds))
        let velText = store.distanceUnit == .meters
            ? "\(Int(sol.remainingVelocityMps)) m/s"
            : "\(Int(sol.remainingVelocityFps)) fps"
        let engVal = store.energyUnit == .joules ? sol.kineticEnergyJoules : sol.kineticEnergyFtLbs
        let engText = "\(Int(engVal)) \(store.energyUnit.symbol)"

        return VStack(alignment: .leading, spacing: 10) {
            HStack {
                VStack(alignment: .leading, spacing: 2) {
                    Text(BallisticLocalization.resolve(key: "turret_elevation_title", locale: locale))
                        .font(.caption2.weight(.bold))
                        .foregroundStyle(theme.onSurfaceVariant.swiftUIColor)
                    Text("\(sol.dialDirectionElevation.symbol) \(elevText) \(unitLabel)")
                        .font(.system(.title2, design: .monospaced).weight(.bold))
                        .foregroundStyle(theme.primary.swiftUIColor)
                    Text("\(sol.dialClicksElevation) \(BallisticLocalization.resolve(key: "sniper_turret_clicks_short", locale: locale))")
                        .font(.caption.monospacedDigit())
                        .foregroundStyle(theme.secondary.swiftUIColor)
                }

                Spacer()

                VStack(alignment: .trailing, spacing: 2) {
                    Text(BallisticLocalization.resolve(key: "turret_windage_title", locale: locale))
                        .font(.caption2.weight(.bold))
                        .foregroundStyle(theme.onSurfaceVariant.swiftUIColor)
                    Text("\(sol.dialDirectionWindage.symbol) \(windText) \(unitLabel)")
                        .font(.system(.title2, design: .monospaced).weight(.bold))
                        .foregroundStyle(theme.onBackground.swiftUIColor)
                    Text("\(sol.dialClicksWindageAvg) \(BallisticLocalization.resolve(key: "sniper_turret_clicks_short", locale: locale))")
                        .font(.caption.monospacedDigit())
                        .foregroundStyle(theme.secondary.swiftUIColor)
                }
            }

            HStack(spacing: 12) {
                Text(BallisticLocalization.format(key: "sniper_flight_time_format", locale: locale, arguments: [tofText as NSString]))
                Text(BallisticLocalization.format(key: "sniper_velocity_format", locale: locale, arguments: [velText as NSString]))
                Text(BallisticLocalization.format(key: "sniper_energy_format", locale: locale, arguments: [engText as NSString]))
            }
            .font(.caption.monospacedDigit())
            .foregroundStyle(theme.onSurfaceVariant.swiftUIColor)

            if sol.transonicState != .supersonic {
                let machStr = String(format: "%.2f", locale: Locale(identifier: "en_US_POSIX"), Double(sol.remainingVelocityMach))
                let key = sol.transonicState == .transonic ? "sniper_transonic_title_format" : "sniper_subsonic_title_format"
                Text(BallisticLocalization.format(key: key, locale: locale, arguments: [machStr as NSString]))
                    .font(.caption.weight(.bold))
                    .foregroundStyle(theme.error.swiftUIColor)
            }
        }
        .padding()
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(theme.surfaceContainer.swiftUIColor)
        .clipShape(RoundedRectangle(cornerRadius: 14))
    }

    private var reticleSection: some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack {
                Picker(
                    BallisticLocalization.resolve(key: "reticle_chooser_title", locale: locale),
                    selection: Binding(
                        get: { store.selectedReticleId },
                        set: { store.send(.selectReticle($0)) }
                    )
                ) {
                    ForEach(store.reticles) { reticle in
                        Text(reticle.name).tag(reticle.id)
                    }
                }
                .labelsHidden()

                Spacer()

                Button {
                    store.send(.cycleIllumination)
                } label: {
                    Image(systemName: "sun.max.fill")
                }
                .buttonStyle(.bordered)
            }

            ReticleCanvasView(
                reticle: store.selectedReticle,
                solution: store.solution,
                zoom: store.reticleZoom,
                illumination: store.illumination,
                dialedElevationClicks: store.dialedElevationClicks,
                dialedWindageClicks: store.dialedWindageClicks
            )

            HStack(spacing: 12) {
                Text(String(format: "%.1fx", locale: Locale(identifier: "en_US_POSIX"), Double(store.reticleZoom)))
                    .font(.caption.monospacedDigit())
                    .frame(width: 44)
                Slider(
                    value: Binding(
                        get: { Double(store.reticleZoom) },
                        set: { store.send(.setReticleZoom(Float($0))) }
                    ),
                    in: 0.5...3.0
                )
            }
        }
    }

    private var rangeAndWindDeck: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack {
                Text(BallisticLocalization.resolve(key: "sniper_target_range_tab", locale: locale))
                    .font(.caption.weight(.bold))
                    .foregroundStyle(theme.primary.swiftUIColor)
                Spacer()
                Text("\(Int(store.target.distanceMeters)) m")
                    .font(.subheadline.monospacedDigit().weight(.bold))
                    .foregroundStyle(theme.onBackground.swiftUIColor)
            }
            Slider(
                value: Binding(
                    get: { Double(store.target.distanceMeters) },
                    set: { store.send(.setTargetDistanceMeters(Float($0))) }
                ),
                in: 50...1800,
                step: 10
            )

            HStack {
                Text(BallisticLocalization.resolve(key: "sniper_wind_title", locale: locale))
                    .font(.caption.weight(.bold))
                    .foregroundStyle(theme.primary.swiftUIColor)
                Spacer()
                Text(
                    String(
                        format: "%.1f m/s @ %.0f:00",
                        locale: Locale(identifier: "en_US_POSIX"),
                        Double(store.wind.speedAverageMps),
                        Double(store.wind.directionClockHour)
                    )
                )
                .font(.caption.monospacedDigit())
                .foregroundStyle(theme.secondary.swiftUIColor)
                Button {
                    store.send(.flipWind180)
                } label: {
                    Image(systemName: "arrow.triangle.2.circlepath")
                }
                .buttonStyle(.bordered)
                .accessibilityLabel(BallisticLocalization.resolve(key: "sniper_wind_flip_180_cd", locale: locale))
            }
            Slider(
                value: Binding(
                    get: { Double(store.wind.speedAverageMps) },
                    set: { store.send(.setWindSpeedAverageMps(Float($0))) }
                ),
                in: 0...25,
                step: 0.5
            )
        }
        .padding()
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(theme.surfaceContainer.swiftUIColor)
        .clipShape(RoundedRectangle(cornerRadius: 14))
    }

    private var countdownAndToolsBar: some View {
        VStack(spacing: 10) {
            HStack {
                Text(String(format: "0:%02d", store.countdownSecondsRemaining))
                    .font(.system(.title3, design: .monospaced).weight(.bold))
                    .foregroundStyle(store.countdownSecondsRemaining <= 15 ? theme.error.swiftUIColor : theme.primary.swiftUIColor)
                Spacer()
                Button(store.isCountdownRunning ? "Pause" : "Start") {
                    store.send(.toggleCountdown)
                }
                .buttonStyle(.borderedProminent)
                Button(BallisticLocalization.resolve(key: "shot_timer_reset", locale: locale)) {
                    store.send(.resetCountdown)
                }
                .buttonStyle(.bordered)
            }
            .padding()
            .background(theme.surfaceContainer.swiftUIColor)
            .clipShape(RoundedRectangle(cornerRadius: 12))

            HStack(spacing: 10) {
                Button("WEZ") {
                    store.send(.setWezSheetPresented(true))
                }
                .buttonStyle(.borderedProminent)
                .frame(maxWidth: .infinity)

                Button(BallisticLocalization.resolve(key: "sniper_da_tool_button", locale: locale)) {
                    store.send(.setDensityAltitudeSheetPresented(true))
                }
                .buttonStyle(.bordered)
                .frame(maxWidth: .infinity)

                Button(BallisticLocalization.resolve(key: "truing_calculate", locale: locale)) {
                    store.send(.setTruingSheetPresented(true))
                }
                .buttonStyle(.bordered)
                .frame(maxWidth: .infinity)
            }
        }
    }

    private var sensorWeatherSheet: some View {
        NavigationStack {
            List {
                Section(BallisticLocalization.resolve(key: "sniper_atmosphere_section", locale: locale)) {
                    Text(
                        String(
                            format: "%.1f hPa • %.1f °C • %.0f%% RH",
                            locale: Locale(identifier: "en_US_POSIX"),
                            Double(store.atmosphere.stationPressureHpa),
                            Double(store.atmosphere.temperatureCelsius),
                            Double(store.atmosphere.relativeHumidityPercent)
                        )
                    )
                    Button {
                        store.send(.fetchOnlineWeather)
                    } label: {
                        HStack {
                            if store.isFetchingWeather { ProgressView() }
                            Text(BallisticLocalization.resolve(key: "sniper_weather_sync", locale: locale))
                        }
                    }
                    .disabled(store.isFetchingWeather)

                    if let errKey = store.weatherErrorKey {
                        Text(BallisticLocalization.resolve(key: errKey, locale: locale))
                            .foregroundStyle(theme.error.swiftUIColor)
                    }

                    Button(
                        BallisticLocalization.resolve(
                            key: store.sensorsLocked ? "sniper_sensor_unlock" : "sniper_sensor_lock",
                            locale: locale
                        )
                    ) {
                        store.send(.toggleSensorsLocked)
                    }
                }

                Section("BLE") {
                    Text("Status: \(store.bleStatus.rawValue)")
                    Button("Scan") { store.send(.startBleScan) }
                    ForEach(store.bleDevices) { dev in
                        Button("\(dev.name) (\(dev.rssi) dBm)") {
                            store.send(.connectBle(dev.address))
                        }
                    }
                }
            }
            .navigationTitle(BallisticLocalization.resolve(key: "sniper_atmosphere_sensor_title", locale: locale))
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button(BallisticLocalization.resolve(key: "btn_done", locale: locale)) {
                        store.send(.setSensorSheetPresented(false))
                    }
                }
            }
        }
    }

    private var densityAltitudeSheet: some View {
        NavigationStack {
            Form {
                TextField(
                    BallisticLocalization.resolve(key: "sniper_da_density_altitude_label", locale: locale),
                    text: Binding(get: { store.daMetersInput }, set: { store.send(.daMetersInputChanged($0)) })
                )
                .keyboardType(.numbersAndPunctuation)
                TextField(
                    BallisticLocalization.resolve(key: "sniper_da_ambient_temperature_label", locale: locale),
                    text: Binding(get: { store.daTempCInput }, set: { store.send(.daTempCInputChanged($0)) })
                )
                .keyboardType(.numbersAndPunctuation)
                TextField(
                    "RH (%)",
                    text: Binding(get: { store.daHumidityInput }, set: { store.send(.daHumidityInputChanged($0)) })
                )
                .keyboardType(.decimalPad)

                if let errKey = store.daErrorKey {
                    Text(BallisticLocalization.resolve(key: errKey, locale: locale))
                        .foregroundStyle(theme.error.swiftUIColor)
                }
            }
            .navigationTitle(BallisticLocalization.resolve(key: "sniper_da_tool_title", locale: locale))
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(BallisticLocalization.resolve(key: "btn_cancel", locale: locale)) {
                        store.send(.setDensityAltitudeSheetPresented(false))
                    }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button(BallisticLocalization.resolve(key: "sniper_da_apply_to_environment", locale: locale)) {
                        store.send(.applyDensityAltitude)
                    }
                }
            }
        }
    }

    private var truingSheet: some View {
        NavigationStack {
            Form {
                Picker(
                    BallisticLocalization.resolve(key: "truing_calculate", locale: locale),
                    selection: Binding(get: { store.truingIsVelocityMode }, set: { store.send(.truingModeChanged($0)) })
                ) {
                    Text(BallisticLocalization.resolve(key: "truing_velocity_mode", locale: locale)).tag(true)
                    Text(BallisticLocalization.resolve(key: "truing_bc_mode", locale: locale)).tag(false)
                }
                .pickerStyle(.segmented)

                TextField(
                    BallisticLocalization.resolve(key: "truing_target_distance", locale: locale),
                    text: Binding(get: { store.truingDistanceMeters }, set: { store.send(.truingDistanceChanged($0)) })
                )
                .keyboardType(.decimalPad)

                TextField(
                    BallisticLocalization.resolve(key: "truing_actual_elevation", locale: locale),
                    text: Binding(get: { store.truingObservedMil }, set: { store.send(.truingObservedMilChanged($0)) })
                )
                .keyboardType(.decimalPad)

                Button {
                    store.send(.runTruing)
                } label: {
                    if store.isRunningTruing {
                        ProgressView()
                    } else {
                        Text(BallisticLocalization.resolve(key: "truing_calculate", locale: locale))
                    }
                }
                .disabled(store.isRunningTruing)

                if let result = store.truingResult {
                    Text(
                        String(
                            format: "V0: %.0f fps • BC: %.3f • Converged: %@",
                            locale: Locale(identifier: "en_US_POSIX"),
                            Double(result.truedVelocityFps),
                            Double(result.truedBc),
                            result.isConverged ? "YES" : "NO"
                        )
                    )
                    .font(.subheadline.monospacedDigit())
                }

                if let err = store.truingErrorMessage {
                    Text(err == "err_invalid_number" ? BallisticLocalization.resolve(key: err, locale: locale) : err)
                        .foregroundStyle(theme.error.swiftUIColor)
                }
            }
            .navigationTitle(BallisticLocalization.resolve(key: "truing_calculate", locale: locale))
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button(BallisticLocalization.resolve(key: "btn_done", locale: locale)) {
                        store.send(.setTruingSheetPresented(false))
                    }
                }
            }
        }
    }
}
