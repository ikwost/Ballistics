import BallisticSpecClients
import BallisticSpecDesignSystem
import BallisticSpecLocalization
import Charts
import ComposableArchitecture
import SwiftUI

public struct BallisticsView: View {
    @Bindable var store: StoreOf<BallisticsFeature>
    @Environment(\.ballisticTheme) private var theme
    @Environment(\.locale) private var locale

    public init(store: StoreOf<BallisticsFeature>) {
        self.store = store
    }

    public var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                if store.calculationError != nil {
                    errorBanner
                }
                summaryCard
                setupCard
                customDistancesCard
                chartCard
                dropTableCard
            }
            .padding()
        }
        .background(theme.background.swiftUIColor.ignoresSafeArea())
        .navigationTitle(BallisticLocalization.resolve(key: "ballistic_table_title", locale: locale))
        .toolbar {
            ToolbarItem(placement: .primaryAction) {
                ShareLink(
                    item: store.csvExportText,
                    subject: Text(BallisticLocalization.resolve(key: "share_csv_title", locale: locale))
                ) {
                    Label(
                        BallisticLocalization.resolve(key: "export_csv_action", locale: locale),
                        systemImage: "square.and.arrow.up"
                    )
                }
                .disabled(store.csvExportText.isEmpty)
            }
        }
        .task {
            await store.send(.task).finish()
        }
    }

    private var distanceSymbol: String {
        let key = store.request.unitSystem.isMetric ? "unit_symbol_m" : "unit_symbol_yds"
        return BallisticLocalization.resolve(key: key, locale: locale)
    }

    private var dropSymbol: String {
        let key = store.request.unitSystem.isMetric ? "unit_cm" : "unit_in"
        return BallisticLocalization.resolve(key: key, locale: locale)
    }

    private var errorBanner: some View {
        HStack(spacing: 10) {
            Image(systemName: "exclamationmark.triangle.fill")
                .foregroundStyle(theme.error.swiftUIColor)
            Text(BallisticLocalization.resolve(key: "err_failed_calculate_trajectory", locale: locale))
                .font(.subheadline.weight(.medium))
                .foregroundStyle(theme.onBackground.swiftUIColor)
            Spacer()
        }
        .padding()
        .background(theme.error.swiftUIColor.opacity(0.16))
        .clipShape(RoundedRectangle(cornerRadius: 12))
    }

    private var summaryCard: some View {
        let snapshot = store.trajectory
        let nearZeroText: String
        if let near = snapshot.nearZeroDistance {
            nearZeroText = "\(formatOneDecimal(near)) \(distanceSymbol)"
        } else {
            nearZeroText = "—"
        }
        let farZeroText = snapshot.farZeroDistance > 0
            ? "\(formatOneDecimal(snapshot.farZeroDistance)) \(distanceSymbol)"
            : "—"
        let apexText = snapshot.apexDistance > 0
            ? "\(formatOneDecimal(snapshot.apexDistance)) \(distanceSymbol) (\(formatOneDecimal(snapshot.apexHeightDeviation)) \(dropSymbol))"
            : "—"

        return HStack(spacing: 12) {
            summaryStat(titleKey: "near_zero", value: nearZeroText)
            summaryStat(titleKey: "far_zero", value: farZeroText)
            summaryStat(titleKey: "peak_apex", value: apexText)
        }
        .padding()
        .frame(maxWidth: .infinity)
        .background(theme.surfaceContainer.swiftUIColor)
        .clipShape(RoundedRectangle(cornerRadius: 14))
    }

    private func summaryStat(titleKey: String, value: String) -> some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(BallisticLocalization.resolve(key: titleKey, locale: locale))
                .font(.caption2.weight(.semibold))
                .foregroundStyle(theme.onSurfaceVariant.swiftUIColor)
                .lineLimit(1)
            Text(value)
                .font(.subheadline.monospacedDigit().weight(.bold))
                .foregroundStyle(theme.primary.swiftUIColor)
                .lineLimit(1)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }

    private var setupCard: some View {
        VStack(alignment: .leading, spacing: 12) {
            Button {
                store.send(.toggleSetupExpanded)
            } label: {
                HStack {
                    Text(BallisticLocalization.resolve(key: "ammo_rifle_params", locale: locale))
                        .font(.headline)
                        .foregroundStyle(theme.primary.swiftUIColor)
                    Spacer()
                    Image(systemName: store.isSetupExpanded ? "chevron.up" : "chevron.down")
                        .foregroundStyle(theme.onSurfaceVariant.swiftUIColor)
                }
            }
            .buttonStyle(.plain)

            if store.isSetupExpanded {
                VStack(alignment: .leading, spacing: 12) {
                    Picker(
                        BallisticLocalization.resolve(key: "unit_system", locale: locale),
                        selection: Binding(
                            get: { store.request.unitSystem },
                            set: { store.send(.selectUnitSystem($0)) }
                        )
                    ) {
                        ForEach(BallisticMeasurementUnitSystem.allCases, id: \.self) { system in
                            Text(BallisticLocalization.resolve(key: system.localizationKey, locale: locale))
                                .tag(system)
                        }
                    }
                    .pickerStyle(.segmented)
                    .labelsHidden()

                    HStack {
                        Text(BallisticLocalization.resolve(key: "ammo_preset", locale: locale))
                            .foregroundStyle(theme.onBackground.swiftUIColor)
                        Spacer()
                        Picker(
                            BallisticLocalization.resolve(key: "ammo_preset", locale: locale),
                            selection: Binding(
                                get: { store.request.ammoPreset },
                                set: { store.send(.selectAmmoPreset($0)) }
                            )
                        ) {
                            ForEach(BallisticAmmoPreset.allCases) { preset in
                                Text(BallisticLocalization.resolve(key: preset.localizationKey, locale: locale))
                                    .tag(preset)
                            }
                        }
                        .labelsHidden()
                    }

                    numericFieldRow(
                        titleKey: "zero_distance",
                        unitLabel: distanceSymbol,
                        text: Binding(
                            get: { store.zeroDistanceText },
                            set: { store.send(.zeroDistanceTextChanged($0)) }
                        )
                    )

                    numericFieldRow(
                        titleKey: "muzzle_velocity",
                        unitLabel: store.request.unitSystem.isMetric ? "m/s" : "fps",
                        text: Binding(
                            get: { store.muzzleVelocityText },
                            set: { store.send(.muzzleVelocityTextChanged($0)) }
                        )
                    )

                    numericFieldRow(
                        titleKey: "ballistic_coefficient",
                        unitLabel: "G1",
                        text: Binding(
                            get: { store.ballisticCoefficientText },
                            set: { store.send(.ballisticCoefficientTextChanged($0)) }
                        )
                    )

                    numericFieldRow(
                        titleKey: "sight_height",
                        unitLabel: "in",
                        text: Binding(
                            get: { store.sightHeightText },
                            set: { store.send(.sightHeightTextChanged($0)) }
                        )
                    )

                    numericFieldRow(
                        titleKey: "riser_height",
                        unitLabel: "in",
                        text: Binding(
                            get: { store.riserHeightText },
                            set: { store.send(.riserHeightTextChanged($0)) }
                        )
                    )

                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack(spacing: 8) {
                            ForEach(BallisticRiserPreset.allCases) { riser in
                                Button(BallisticLocalization.resolve(key: riser.localizationKey, locale: locale)) {
                                    store.send(.selectRiserPreset(riser))
                                }
                                .buttonStyle(.bordered)
                            }
                        }
                    }

                    if !store.request.overrides.isEmpty {
                        Button(BallisticLocalization.resolve(key: "shot_timer_reset", locale: locale)) {
                            store.send(.resetOverrides)
                        }
                        .buttonStyle(.bordered)
                    }
                }
            }
        }
        .padding()
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(theme.surfaceContainer.swiftUIColor)
        .clipShape(RoundedRectangle(cornerRadius: 14))
    }

    private func numericFieldRow(
        titleKey: String,
        unitLabel: String,
        text: Binding<String>
    ) -> some View {
        HStack(spacing: 12) {
            Text(BallisticLocalization.resolve(key: titleKey, locale: locale))
                .font(.subheadline)
                .foregroundStyle(theme.onBackground.swiftUIColor)
            Spacer()
            HStack(spacing: 6) {
                TextField("", text: text)
                    .keyboardType(.decimalPad)
                    .multilineTextAlignment(.trailing)
                    .font(.system(.body, design: .monospaced))
                    .frame(width: 90)
                    .padding(.vertical, 6)
                    .padding(.horizontal, 8)
                    .background(theme.background.swiftUIColor)
                    .clipShape(RoundedRectangle(cornerRadius: 8))
                    .overlay(
                        RoundedRectangle(cornerRadius: 8)
                            .stroke(theme.outline.swiftUIColor.opacity(0.45), lineWidth: 1)
                    )
                Text(unitLabel)
                    .font(.caption.monospaced())
                    .foregroundStyle(theme.onSurfaceVariant.swiftUIColor)
                    .frame(minWidth: 28, alignment: .leading)
            }
        }
    }

    private var customDistancesCard: some View {
        VStack(alignment: .leading, spacing: 10) {
            Text(BallisticLocalization.resolve(key: "custom_distances", locale: locale))
                .font(.headline)
                .foregroundStyle(theme.primary.swiftUIColor)

            HStack(spacing: 8) {
                TextField(
                    BallisticLocalization.resolve(key: "enter_custom_distance", locale: locale),
                    text: Binding(
                        get: { store.customDistanceInput },
                        set: { store.send(.customDistanceInputChanged($0)) }
                    )
                )
                .keyboardType(.decimalPad)
                .padding(.vertical, 8)
                .padding(.horizontal, 10)
                .background(theme.background.swiftUIColor)
                .clipShape(RoundedRectangle(cornerRadius: 8))
                .overlay(
                    RoundedRectangle(cornerRadius: 8)
                        .stroke(theme.outline.swiftUIColor.opacity(0.45), lineWidth: 1)
                )

                Button(BallisticLocalization.resolve(key: "btn_apply", locale: locale)) {
                    store.send(.addCustomDistance)
                }
                .buttonStyle(.borderedProminent)
            }

            if let errorKey = store.customDistanceErrorKey {
                Text(BallisticLocalization.resolve(key: errorKey, locale: locale))
                    .font(.caption)
                    .foregroundStyle(theme.error.swiftUIColor)
            }

            if !store.request.customDistances.isEmpty {
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 8) {
                        ForEach(store.request.customDistances, id: \.bitPattern) { distance in
                            Button {
                                store.send(.removeCustomDistance(distance))
                            } label: {
                                HStack(spacing: 4) {
                                    Text("\(formatOneDecimal(distance)) \(distanceSymbol)")
                                        .font(.caption.monospacedDigit())
                                    Image(systemName: "xmark.circle.fill")
                                        .font(.caption)
                                }
                                .padding(.horizontal, 10)
                                .padding(.vertical, 6)
                                .background(theme.surface.swiftUIColor)
                                .clipShape(Capsule())
                            }
                            .buttonStyle(.plain)
                            .accessibilityLabel(
                                BallisticLocalization.resolve(key: "cd_remove_custom_distance", locale: locale)
                            )
                        }
                    }
                }
            }
        }
        .padding()
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(theme.surfaceContainer.swiftUIColor)
        .clipShape(RoundedRectangle(cornerRadius: 14))
    }

    private var chartCard: some View {
        let isMetric = store.request.unitSystem.isMetric
        let points = store.trajectory.points
        let metric = store.chartMetric
        let energyUnit = store.energyUnit

        return VStack(alignment: .leading, spacing: 10) {
            HStack {
                Text(BallisticLocalization.resolve(key: "chart_title", locale: locale))
                    .font(.headline)
                    .foregroundStyle(theme.primary.swiftUIColor)
                Spacer()
                Picker(
                    BallisticLocalization.resolve(key: "chart_title", locale: locale),
                    selection: Binding(
                        get: { store.chartMetric },
                        set: { store.send(.selectChartMetric($0)) }
                    )
                ) {
                    ForEach(BallisticChartMetric.allCases, id: \.self) { option in
                        Text(BallisticLocalization.resolve(key: option.localizationKey, locale: locale))
                            .tag(option)
                    }
                }
                .pickerStyle(.segmented)
                .labelsHidden()
                .frame(maxWidth: 220)
            }

            if points.isEmpty {
                ProgressView()
                    .frame(maxWidth: .infinity, minHeight: 180)
            } else {
                Chart {
                    if metric == .drop {
                        RuleMark(y: .value("LOS", 0.0))
                            .lineStyle(StrokeStyle(lineWidth: 1, dash: [4, 4]))
                            .foregroundStyle(theme.outline.swiftUIColor)
                    }

                    ForEach(points) { point in
                        let yVal = chartValue(for: point, metric: metric, isMetric: isMetric, energyUnit: energyUnit)
                        LineMark(
                            x: .value("Range", Double(point.distance)),
                            y: .value("Metric", yVal)
                        )
                        .foregroundStyle(theme.primary.swiftUIColor)

                        AreaMark(
                            x: .value("Range", Double(point.distance)),
                            y: .value("Metric", yVal)
                        )
                        .foregroundStyle(theme.primary.swiftUIColor.opacity(0.15))
                    }
                }
                .chartXAxisLabel(distanceSymbol)
                .chartYAxisLabel(chartYAxisUnit(metric: metric, isMetric: isMetric, energyUnit: energyUnit))
                .frame(height: 200)
            }
        }
        .padding()
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(theme.surfaceContainer.swiftUIColor)
        .clipShape(RoundedRectangle(cornerRadius: 14))
    }

    private var dropTableCard: some View {
        let isMetric = store.request.unitSystem.isMetric
        let points = store.trajectory.points

        return VStack(alignment: .leading, spacing: 12) {
            Picker(
                BallisticLocalization.resolve(key: "col_scope", locale: locale),
                selection: Binding(
                    get: { store.angularUnit },
                    set: { store.send(.selectAngularUnit($0)) }
                )
            ) {
                ForEach(BallisticAngularUnit.allCases, id: \.self) { unit in
                    Text(BallisticLocalization.resolve(key: unit.localizationKey, locale: locale))
                        .tag(unit)
                }
            }
            .pickerStyle(.segmented)
            .labelsHidden()

            ScrollView(.horizontal, showsIndicators: true) {
                VStack(alignment: .leading, spacing: 6) {
                    tableHeaderRow
                    Divider()
                    ForEach(points) { point in
                        tableDataRow(point: point, isMetric: isMetric)
                    }
                }
                .font(.caption.monospacedDigit())
            }
        }
        .padding()
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(theme.surfaceContainer.swiftUIColor)
        .clipShape(RoundedRectangle(cornerRadius: 14))
    }

    private var tableHeaderRow: some View {
        HStack(spacing: 12) {
            Text(BallisticLocalization.resolve(key: "col_distance", locale: locale))
                .frame(width: 68, alignment: .leading)
            Text(BallisticLocalization.resolve(key: "col_elevation", locale: locale))
                .frame(width: 72, alignment: .trailing)
            Text(BallisticLocalization.resolve(key: "col_scope", locale: locale))
                .frame(width: 78, alignment: .trailing)
            Text(BallisticLocalization.resolve(key: "col_velocity", locale: locale))
                .frame(width: 72, alignment: .trailing)
            Text(BallisticLocalization.resolve(key: "col_energy", locale: locale))
                .frame(width: 72, alignment: .trailing)
            Text(BallisticLocalization.resolve(key: "col_flight_time", locale: locale))
                .frame(width: 68, alignment: .trailing)
            Text(BallisticLocalization.resolve(key: "col_mach_number", locale: locale))
                .frame(width: 58, alignment: .trailing)
        }
        .font(.caption2.weight(.bold))
        .foregroundStyle(theme.onSurfaceVariant.swiftUIColor)
    }

    private func tableDataRow(point: TrajectoryPointSnapshot, isMetric: Bool) -> some View {
        let dropVal = isMetric ? point.dropCm : point.dropInches
        let velVal = isMetric ? point.remainingVelocityMps : point.remainingVelocityFps
        let energyVal = store.energyUnit.convertFromJoules(point.energyJoules)
        let scopeText = formattedScopeHold(point: point, angularUnit: store.angularUnit)

        return HStack(spacing: 12) {
            Text("\(formatWhole(point.distance)) \(distanceSymbol)")
                .frame(width: 68, alignment: .leading)
                .foregroundStyle(
                    point.isZeroDistance
                        ? theme.primary.swiftUIColor
                        : (point.isCustomDistance ? theme.secondary.swiftUIColor : theme.onBackground.swiftUIColor)
                )
            Text("\(formatOneDecimal(dropVal)) \(dropSymbol)")
                .frame(width: 72, alignment: .trailing)
            Text(scopeText)
                .frame(width: 78, alignment: .trailing)
            Text(formatWhole(velVal))
                .frame(width: 72, alignment: .trailing)
            Text("\(formatWhole(energyVal)) \(store.energyUnit.symbol)")
                .frame(width: 72, alignment: .trailing)
            Text(String(format: "%.2fs", locale: Locale(identifier: "en_US_POSIX"), Double(point.flightTimeMs) / 1000.0))
                .frame(width: 68, alignment: .trailing)
            Text(String(format: "%.2f", locale: Locale(identifier: "en_US_POSIX"), Double(point.machNumber)))
                .frame(width: 58, alignment: .trailing)
        }
        .foregroundStyle(theme.onBackground.swiftUIColor)
        .padding(.vertical, 3)
        .background(
            point.isZeroDistance
                ? theme.primary.swiftUIColor.opacity(0.10)
                : (point.isCustomDistance ? theme.secondary.swiftUIColor.opacity(0.08) : Color.clear)
        )
        .clipShape(RoundedRectangle(cornerRadius: 4))
    }

    private func chartValue(
        for point: TrajectoryPointSnapshot,
        metric: BallisticChartMetric,
        isMetric: Bool,
        energyUnit: BallisticEnergyUnit
    ) -> Double {
        switch metric {
        case .drop:
            return Double(isMetric ? point.deviationCm : point.deviationInches)
        case .energy:
            return Double(energyUnit.convertFromJoules(point.energyJoules))
        case .velocity:
            return Double(isMetric ? point.remainingVelocityMps : point.remainingVelocityFps)
        }
    }

    private func chartYAxisUnit(
        metric: BallisticChartMetric,
        isMetric: Bool,
        energyUnit: BallisticEnergyUnit
    ) -> String {
        switch metric {
        case .drop:
            return dropSymbol
        case .energy:
            return energyUnit.symbol
        case .velocity:
            return isMetric ? "m/s" : "fps"
        }
    }

    private func formattedScopeHold(point: TrajectoryPointSnapshot, angularUnit: BallisticAngularUnit) -> String {
        switch angularUnit {
        case .moa:
            return String(format: "%.2f", locale: Locale(identifier: "en_US_POSIX"), Double(point.elevationMOA))
        case .mil:
            return String(format: "%.2f", locale: Locale(identifier: "en_US_POSIX"), Double(point.elevationMIL))
        case .clicksMoa:
            return "\(point.turretClicksQuarterMOA)"
        case .clicksMil:
            return "\(point.turretClicksTenthMIL)"
        }
    }

    private func formatWhole(_ value: Float) -> String {
        String(format: "%.0f", locale: Locale(identifier: "en_US_POSIX"), Double(value))
    }

    private func formatOneDecimal(_ value: Float) -> String {
        String(format: "%.1f", locale: Locale(identifier: "en_US_POSIX"), Double(value))
    }
}
