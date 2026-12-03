import BallisticSpecClients
import BallisticSpecDesignSystem
import BallisticSpecLocalization
import ComposableArchitecture
import SwiftUI

public struct SettingsView: View {
    @Bindable var store: StoreOf<SettingsFeature>
    @Environment(\.ballisticTheme) private var theme
    @Environment(\.locale) private var locale

    public init(store: StoreOf<SettingsFeature>) {
        self.store = store
    }

    public var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                if let errorKey = store.errorMessageKey {
                    errorBanner(key: errorKey)
                }
                appearanceSection
                navigationSection
                unitsSection
                canvasSection
                systemSection
            }
            .padding()
        }
        .background(theme.background.swiftUIColor.ignoresSafeArea())
        .navigationTitle(BallisticLocalization.resolve(.settingsTitle, locale: locale))
        .task {
            await store.send(.task).finish()
        }
        .sheet(
            isPresented: Binding(
                get: { store.isLanguagePickerPresented },
                set: { presented in
                    if !presented {
                        store.send(.dismissLanguagePicker)
                    }
                }
            )
        ) {
            languagePickerSheet
        }
        .sheet(
            isPresented: Binding(
                get: { store.isStartScreenPickerPresented },
                set: { presented in
                    if !presented {
                        store.send(.dismissStartScreenPicker)
                    }
                }
            )
        ) {
            startScreenPickerSheet
        }
        .alert(
            BallisticLocalization.resolve(key: "reset_defaults_dialog_title", locale: locale),
            isPresented: Binding(
                get: { store.isResetConfirmationPresented },
                set: { presented in
                    if !presented {
                        store.send(.dismissResetConfirmation)
                    }
                }
            )
        ) {
            Button(BallisticLocalization.resolve(key: "cancel", locale: locale), role: .cancel) {
                store.send(.dismissResetConfirmation)
            }
            Button(BallisticLocalization.resolve(key: "btn_reset_defaults", locale: locale), role: .destructive) {
                store.send(.confirmResetToDefaults)
            }
        } message: {
            Text(BallisticLocalization.resolve(key: "reset_defaults_dialog_msg", locale: locale))
        }
    }

    private func errorBanner(key: AppStringKey) -> some View {
        HStack(spacing: 12) {
            Image(systemName: "exclamationmark.triangle.fill")
                .foregroundStyle(theme.error.swiftUIColor)
            Text(BallisticLocalization.resolve(key, locale: locale))
                .font(.subheadline.weight(.medium))
                .foregroundStyle(theme.onBackground.swiftUIColor)
            Spacer()
            Button {
                store.send(.dismissError)
            } label: {
                Image(systemName: "xmark")
                    .font(.caption.weight(.bold))
            }
        }
        .padding()
        .background(theme.error.swiftUIColor.opacity(0.16))
        .clipShape(RoundedRectangle(cornerRadius: 12))
    }

    private var appearanceSection: some View {
        sectionCard(titleKey: "settings_category_appearance") {
            VStack(alignment: .leading, spacing: 12) {
                Text(BallisticLocalization.resolve(key: "theme_mode_label", locale: locale))
                    .font(.subheadline.weight(.medium))
                    .foregroundStyle(theme.onSurfaceVariant.swiftUIColor)

                Picker(
                    BallisticLocalization.resolve(key: "theme_mode_label", locale: locale),
                    selection: Binding(
                        get: { store.settings.themeMode },
                        set: { store.send(.themeModeSelected($0)) }
                    )
                ) {
                    Text(BallisticLocalization.resolve(key: "theme_system", locale: locale))
                        .tag(BallisticThemeMode.system)
                    Text(BallisticLocalization.resolve(key: "theme_light", locale: locale))
                        .tag(BallisticThemeMode.light)
                    Text(BallisticLocalization.resolve(key: "theme_dark", locale: locale))
                        .tag(BallisticThemeMode.dark)
                    Text(BallisticLocalization.resolve(key: "theme_night_vision", locale: locale))
                        .tag(BallisticThemeMode.nightVision)
                }
                .pickerStyle(.segmented)
                .labelsHidden()

                if store.settings.themeMode == .nightVision {
                    nightVisionSpectrumControl
                }

                Divider()

                Button {
                    store.send(.openLanguagePicker)
                } label: {
                    HStack {
                        Text(BallisticLocalization.resolve(key: "language_label", locale: locale))
                            .foregroundStyle(theme.onBackground.swiftUIColor)
                        Spacer()
                        Text(currentLanguageLabel)
                            .foregroundStyle(theme.secondary.swiftUIColor)
                        Image(systemName: "chevron.right")
                            .font(.caption.weight(.semibold))
                            .foregroundStyle(theme.onSurfaceVariant.swiftUIColor)
                    }
                }
                .buttonStyle(.plain)
            }
        }
    }

    private var nightVisionSpectrumControl: some View {
        let colors = BallisticNightVisionColor.allCases
        let count = colors.count
        let sliderBinding = Binding<Double>(
            get: { Double(store.nightVisionSpectrumIndex) },
            set: { store.send(.nightVisionSpectrumIndexChanged(Int($0.rounded()))) }
        )

        return VStack(alignment: .leading, spacing: 8) {
            HStack {
                Text(BallisticLocalization.resolve(key: "night_vision_color_title", locale: locale))
                    .font(.subheadline.weight(.medium))
                    .foregroundStyle(theme.onBackground.swiftUIColor)
                Spacer()
                HStack(spacing: 6) {
                    Circle()
                        .fill(store.settings.nightVisionColor.rgbColor.swiftUIColor)
                        .frame(width: 14, height: 14)
                    Text(store.settings.nightVisionColor.displayTitle)
                        .font(.caption.weight(.semibold))
                        .foregroundStyle(theme.primary.swiftUIColor)
                }
            }

            ZStack {
                LinearGradient(
                    colors: colors.map { $0.rgbColor.swiftUIColor },
                    startPoint: .leading,
                    endPoint: .trailing
                )
                .frame(height: 10)
                .clipShape(Capsule())

                Slider(
                    value: sliderBinding,
                    in: 0...Double(max(0, count - 1)),
                    step: 1
                )
                .tint(.clear)
            }
        }
        .padding(.top, 4)
    }

    private var currentLanguageLabel: String {
        let code = store.settings.languageCode
        let matched = store.filteredLanguages.first { $0.code == code }
            ?? LanguageOption.defaultOptions.first { $0.code == code }
        if code.isEmpty {
            return matched?.displayName ?? "System Default"
        }
        return matched?.nativeName ?? code
    }

    private var navigationSection: some View {
        sectionCard(titleKey: "settings_category_navigation") {
            VStack(alignment: .leading, spacing: 12) {
                Toggle(
                    isOn: Binding(
                        get: { store.settings.keepScreenOn },
                        set: { store.send(.keepScreenOnToggled($0)) }
                    )
                ) {
                    VStack(alignment: .leading, spacing: 2) {
                        Text(BallisticLocalization.resolve(key: "keep_screen_on_label", locale: locale))
                            .foregroundStyle(theme.onBackground.swiftUIColor)
                        Text(BallisticLocalization.resolve(key: "keep_screen_on_desc", locale: locale))
                            .font(.caption)
                            .foregroundStyle(theme.onSurfaceVariant.swiftUIColor)
                    }
                }

                Divider()

                Button {
                    store.send(.openStartScreenPicker)
                } label: {
                    HStack {
                        VStack(alignment: .leading, spacing: 2) {
                            Text(BallisticLocalization.resolve(key: "start_screen_label", locale: locale))
                                .foregroundStyle(theme.onBackground.swiftUIColor)
                            Text(BallisticLocalization.resolve(key: "start_screen_desc", locale: locale))
                                .font(.caption)
                                .foregroundStyle(theme.onSurfaceVariant.swiftUIColor)
                        }
                        Spacer()
                        Text(BallisticLocalization.resolve(key: store.settings.startRoute.destination.localizationKey, locale: locale))
                            .font(.subheadline.weight(.medium))
                            .foregroundStyle(theme.secondary.swiftUIColor)
                        Image(systemName: "chevron.right")
                            .font(.caption.weight(.semibold))
                            .foregroundStyle(theme.onSurfaceVariant.swiftUIColor)
                    }
                }
                .buttonStyle(.plain)

                Divider()

                Toggle(
                    isOn: Binding(
                        get: { store.settings.hideInlineMetricButtons },
                        set: { store.send(.hideInlineMetricButtonsToggled($0)) }
                    )
                ) {
                    VStack(alignment: .leading, spacing: 2) {
                        Text(BallisticLocalization.resolve(key: "hide_inline_metric_buttons_label", locale: locale))
                            .foregroundStyle(theme.onBackground.swiftUIColor)
                        Text(BallisticLocalization.resolve(key: "hide_inline_metric_buttons_desc", locale: locale))
                            .font(.caption)
                            .foregroundStyle(theme.onSurfaceVariant.swiftUIColor)
                    }
                }
            }
        }
    }

    private var unitsSection: some View {
        sectionCard(titleKey: "settings_category_units") {
            VStack(alignment: .leading, spacing: 12) {
                VStack(alignment: .leading, spacing: 6) {
                    Text(BallisticLocalization.resolve(key: "unit_system_global_label", locale: locale))
                        .font(.subheadline.weight(.medium))
                        .foregroundStyle(theme.onBackground.swiftUIColor)
                    Text(BallisticLocalization.resolve(key: "unit_system_global_desc", locale: locale))
                        .font(.caption)
                        .foregroundStyle(theme.onSurfaceVariant.swiftUIColor)

                    Picker(
                        BallisticLocalization.resolve(key: "unit_system_global_label", locale: locale),
                        selection: Binding(
                            get: { store.settings.unitSystem },
                            set: { store.send(.unitSystemSelected($0)) }
                        )
                    ) {
                        ForEach(BallisticMeasurementUnitSystem.allCases, id: \.self) { system in
                            Text(BallisticLocalization.resolve(key: system.settingsFullLocalizationKey, locale: locale))
                                .tag(system)
                        }
                    }
                    .pickerStyle(.segmented)
                    .labelsHidden()
                }

                Divider()

                pickerRow(
                    titleKey: "scale_unit_override_label",
                    selection: Binding(
                        get: { store.settings.scaleUnit },
                        set: { store.send(.scaleUnitSelected($0)) }
                    )
                ) {
                    ForEach(BallisticScaleUnit.allCases, id: \.self) { unit in
                        Text(BallisticLocalization.resolve(key: unit.localizationKey, locale: locale))
                            .tag(unit)
                    }
                }

                pickerRow(
                    titleKey: "distance_unit_override_label",
                    selection: Binding(
                        get: { store.settings.distanceUnit },
                        set: { store.send(.distanceUnitSelected($0)) }
                    )
                ) {
                    ForEach(BallisticDistanceUnit.allCases, id: \.self) { unit in
                        Text(BallisticLocalization.resolve(key: unit.localizationKey, locale: locale))
                            .tag(unit)
                    }
                }

                pickerRow(
                    titleKey: "turret_unit_override_label",
                    selection: Binding(
                        get: { store.settings.turretIncrement },
                        set: { store.send(.turretIncrementSelected($0)) }
                    )
                ) {
                    ForEach(BallisticTurretIncrement.allCases, id: \.self) { increment in
                        Text(BallisticLocalization.resolve(key: increment.localizationKey, locale: locale))
                            .tag(increment)
                    }
                }

                pickerRow(
                    titleKey: "velocity_unit_override_label",
                    selection: Binding(
                        get: { store.settings.velocityUnit },
                        set: { store.send(.velocityUnitSelected($0)) }
                    )
                ) {
                    ForEach(BallisticVelocityUnit.allCases, id: \.self) { unit in
                        Text(BallisticLocalization.resolve(key: unit.localizationKey, locale: locale))
                            .tag(unit)
                    }
                }

                Divider()

                DisclosureGroup(
                    isExpanded: Binding(
                        get: { store.isAdvancedUnitsExpanded },
                        set: { expanded in
                            if expanded != store.isAdvancedUnitsExpanded {
                                store.send(.toggleAdvancedUnitsExpanded)
                            }
                        }
                    )
                ) {
                    VStack(spacing: 10) {
                        symbolPickerRow(
                            titleKey: "unit_bullet_weight",
                            cases: BallisticBulletWeightUnit.allCases,
                            label: { $0.symbol },
                            selection: Binding(
                                get: { store.settings.bulletWeightUnit },
                                set: { store.send(.bulletWeightUnitSelected($0)) }
                            )
                        )
                        symbolPickerRow(
                            titleKey: "unit_temperature",
                            cases: BallisticTemperatureUnit.allCases,
                            label: { $0.symbol },
                            selection: Binding(
                                get: { store.settings.temperatureUnit },
                                set: { store.send(.temperatureUnitSelected($0)) }
                            )
                        )
                        symbolPickerRow(
                            titleKey: "unit_pressure",
                            cases: BallisticPressureUnit.allCases,
                            label: { $0.symbol },
                            selection: Binding(
                                get: { store.settings.pressureUnit },
                                set: { store.send(.pressureUnitSelected($0)) }
                            )
                        )
                        symbolPickerRow(
                            titleKey: "unit_altitude",
                            cases: BallisticAltitudeUnit.allCases,
                            label: { $0.symbol },
                            selection: Binding(
                                get: { store.settings.altitudeUnit },
                                set: { store.send(.altitudeUnitSelected($0)) }
                            )
                        )
                        symbolPickerRow(
                            titleKey: "unit_wind_speed",
                            cases: BallisticWindSpeedUnit.allCases,
                            label: { $0.symbol },
                            selection: Binding(
                                get: { store.settings.windSpeedUnit },
                                set: { store.send(.windSpeedUnitSelected($0)) }
                            )
                        )
                        symbolPickerRow(
                            titleKey: "unit_energy",
                            cases: BallisticEnergyUnit.allCases,
                            label: { $0.symbol },
                            selection: Binding(
                                get: { store.settings.energyUnit },
                                set: { store.send(.energyUnitSelected($0)) }
                            )
                        )
                        symbolPickerRow(
                            titleKey: "unit_bullet_dimension",
                            cases: BallisticBulletDimensionUnit.allCases,
                            label: { $0.symbol },
                            selection: Binding(
                                get: { store.settings.bulletDimensionUnit },
                                set: { store.send(.bulletDimensionUnitSelected($0)) }
                            )
                        )
                    }
                    .padding(.top, 8)
                } label: {
                    VStack(alignment: .leading, spacing: 2) {
                        Text(BallisticLocalization.resolve(key: "settings_units_advanced_label", locale: locale))
                            .font(.subheadline.weight(.medium))
                            .foregroundStyle(theme.onBackground.swiftUIColor)
                        Text(BallisticLocalization.resolve(key: "settings_units_advanced_desc", locale: locale))
                            .font(.caption)
                            .foregroundStyle(theme.onSurfaceVariant.swiftUIColor)
                    }
                }
            }
        }
    }

    private var canvasSection: some View {
        sectionCard(titleKey: "settings_category_canvas") {
            VStack(alignment: .leading, spacing: 12) {
                Toggle(
                    isOn: Binding(
                        get: { store.settings.showImpactNumbersOnCanvas },
                        set: { store.send(.showImpactNumbersToggled($0)) }
                    )
                ) {
                    VStack(alignment: .leading, spacing: 2) {
                        Text(BallisticLocalization.resolve(key: "show_impact_numbers_label", locale: locale))
                            .foregroundStyle(theme.onBackground.swiftUIColor)
                        Text(BallisticLocalization.resolve(key: "show_impact_numbers_desc", locale: locale))
                            .font(.caption)
                            .foregroundStyle(theme.onSurfaceVariant.swiftUIColor)
                    }
                }

                Divider()

                Toggle(
                    isOn: Binding(
                        get: { store.settings.hapticFeedbackEnabled },
                        set: { store.send(.hapticFeedbackToggled($0)) }
                    )
                ) {
                    VStack(alignment: .leading, spacing: 2) {
                        Text(BallisticLocalization.resolve(key: "haptic_feedback_label", locale: locale))
                            .foregroundStyle(theme.onBackground.swiftUIColor)
                        Text(BallisticLocalization.resolve(key: "haptic_feedback_desc", locale: locale))
                            .font(.caption)
                            .foregroundStyle(theme.onSurfaceVariant.swiftUIColor)
                    }
                }

                Divider()

                Toggle(
                    isOn: Binding(
                        get: { store.settings.autoMagnifierEnabled },
                        set: { store.send(.autoMagnifierToggled($0)) }
                    )
                ) {
                    VStack(alignment: .leading, spacing: 2) {
                        Text(BallisticLocalization.resolve(key: "auto_magnifier_label", locale: locale))
                            .foregroundStyle(theme.onBackground.swiftUIColor)
                        Text(BallisticLocalization.resolve(key: "auto_magnifier_desc", locale: locale))
                            .font(.caption)
                            .foregroundStyle(theme.onSurfaceVariant.swiftUIColor)
                    }
                }
            }
        }
    }

    private var systemSection: some View {
        sectionCard(titleKey: "settings_category_system") {
            VStack(alignment: .leading, spacing: 10) {
                Text(BallisticLocalization.resolve(key: "settings_reset_desc", locale: locale))
                    .font(.caption)
                    .foregroundStyle(theme.onSurfaceVariant.swiftUIColor)

                Button(role: .destructive) {
                    store.send(.showResetConfirmation)
                } label: {
                    Text(BallisticLocalization.resolve(key: "btn_reset_defaults", locale: locale))
                        .frame(maxWidth: .infinity)
                }
                .buttonStyle(.bordered)
            }
        }
    }

    private var languagePickerSheet: some View {
        NavigationStack {
            List {
                if store.filteredLanguages.isEmpty {
                    Text(BallisticLocalization.resolve(key: "language_search_empty", locale: locale))
                        .foregroundStyle(theme.onSurfaceVariant.swiftUIColor)
                } else {
                    ForEach(store.filteredLanguages) { option in
                        Button {
                            store.send(.languageSelected(option.code))
                        } label: {
                            HStack {
                                VStack(alignment: .leading, spacing: 2) {
                                    Text(option.nativeName)
                                        .foregroundStyle(theme.onBackground.swiftUIColor)
                                    Text(option.displayName)
                                        .font(.caption)
                                        .foregroundStyle(theme.onSurfaceVariant.swiftUIColor)
                                }
                                Spacer()
                                if option.code == store.settings.languageCode {
                                    Image(systemName: "checkmark")
                                        .foregroundStyle(theme.primary.swiftUIColor)
                                }
                            }
                        }
                    }
                }
            }
            .navigationTitle(BallisticLocalization.resolve(key: "language_picker_sheet_title", locale: locale))
            .searchable(
                text: Binding(
                    get: { store.languageSearchQuery },
                    set: { store.send(.languageSearchQueryChanged($0)) }
                ),
                prompt: BallisticLocalization.resolve(key: "language_search_hint", locale: locale)
            )
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(BallisticLocalization.resolve(key: "cancel", locale: locale)) {
                        store.send(.dismissLanguagePicker)
                    }
                }
            }
        }
    }

    private var startScreenPickerSheet: some View {
        NavigationStack {
            List(AppStartRoute.allCases, id: \.self) { route in
                Button {
                    store.send(.startScreenSelected(route))
                } label: {
                    HStack {
                        Image(systemName: route.destination.systemImage)
                            .foregroundStyle(theme.primary.swiftUIColor)
                        VStack(alignment: .leading, spacing: 2) {
                            Text(BallisticLocalization.resolve(key: route.destination.localizationKey, locale: locale))
                                .foregroundStyle(theme.onBackground.swiftUIColor)
                            Text(BallisticLocalization.resolve(key: route.localizationKey, locale: locale))
                                .font(.caption)
                                .foregroundStyle(theme.onSurfaceVariant.swiftUIColor)
                        }
                        Spacer()
                        if route == store.settings.startRoute {
                            Image(systemName: "checkmark")
                                .foregroundStyle(theme.primary.swiftUIColor)
                        }
                    }
                }
            }
            .navigationTitle(BallisticLocalization.resolve(key: "start_screen_picker_title", locale: locale))
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(BallisticLocalization.resolve(key: "cancel", locale: locale)) {
                        store.send(.dismissStartScreenPicker)
                    }
                }
            }
        }
    }

    private func sectionCard<Content: View>(
        titleKey: String,
        @ViewBuilder content: () -> Content
    ) -> some View {
        VStack(alignment: .leading, spacing: 12) {
            Text(BallisticLocalization.resolve(key: titleKey, locale: locale))
                .font(.headline)
                .foregroundStyle(theme.primary.swiftUIColor)
            content()
        }
        .padding()
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(theme.surfaceContainer.swiftUIColor)
        .clipShape(RoundedRectangle(cornerRadius: 14))
    }

    private func pickerRow<SelectionValue: Hashable, Options: View>(
        titleKey: String,
        selection: Binding<SelectionValue>,
        @ViewBuilder options: () -> Options
    ) -> some View {
        HStack {
            Text(BallisticLocalization.resolve(key: titleKey, locale: locale))
                .foregroundStyle(theme.onBackground.swiftUIColor)
            Spacer()
            Picker(
                BallisticLocalization.resolve(key: titleKey, locale: locale),
                selection: selection
            ) {
                options()
            }
            .labelsHidden()
        }
    }

    private func symbolPickerRow<Value: Hashable>(
        titleKey: String,
        cases: [Value],
        label: @escaping (Value) -> String,
        selection: Binding<Value>
    ) -> some View {
        HStack {
            Text(BallisticLocalization.resolve(key: titleKey, locale: locale))
                .font(.subheadline)
                .foregroundStyle(theme.onBackground.swiftUIColor)
            Spacer()
            Picker(
                BallisticLocalization.resolve(key: titleKey, locale: locale),
                selection: selection
            ) {
                ForEach(cases, id: \.self) { option in
                    Text(label(option)).tag(option)
                }
            }
            .labelsHidden()
        }
    }
}
