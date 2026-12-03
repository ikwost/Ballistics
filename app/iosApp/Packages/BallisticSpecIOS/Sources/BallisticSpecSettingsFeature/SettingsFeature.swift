import BallisticSpecClients
import BallisticSpecDesignSystem
import BallisticSpecLocalization
import ComposableArchitecture
import Foundation

@Reducer
public struct SettingsFeature {
    @ObservableState
    public struct State: Equatable {
        public var settings: UserSettingsSnapshot
        public var hasLoaded: Bool
        public var isLanguagePickerPresented: Bool
        public var languageSearchQuery: String
        public var filteredLanguages: [LanguageOption]
        public var isStartScreenPickerPresented: Bool
        public var isAdvancedUnitsExpanded: Bool
        public var isResetConfirmationPresented: Bool
        public var errorMessageKey: AppStringKey?

        public var nightVisionSpectrumIndex: Int {
            BallisticNightVisionColor.allCases.firstIndex(of: settings.nightVisionColor) ?? 0
        }

        public init(
            settings: UserSettingsSnapshot = .default,
            hasLoaded: Bool = false,
            isLanguagePickerPresented: Bool = false,
            languageSearchQuery: String = "",
            filteredLanguages: [LanguageOption] = [],
            isStartScreenPickerPresented: Bool = false,
            isAdvancedUnitsExpanded: Bool = false,
            isResetConfirmationPresented: Bool = false,
            errorMessageKey: AppStringKey? = nil
        ) {
            self.settings = settings
            self.hasLoaded = hasLoaded
            self.isLanguagePickerPresented = isLanguagePickerPresented
            self.languageSearchQuery = languageSearchQuery
            self.filteredLanguages = filteredLanguages
            self.isStartScreenPickerPresented = isStartScreenPickerPresented
            self.isAdvancedUnitsExpanded = isAdvancedUnitsExpanded
            self.isResetConfirmationPresented = isResetConfirmationPresented
            self.errorMessageKey = errorMessageKey
        }
    }

    public enum Action: Equatable {
        case task
        case settingsLoaded(UserSettingsSnapshot)
        case themeModeSelected(BallisticThemeMode)
        case nightVisionColorSelected(BallisticNightVisionColor)
        case nightVisionSpectrumIndexChanged(Int)
        case openLanguagePicker
        case dismissLanguagePicker
        case languageSearchQueryChanged(String)
        case languageSelected(String)
        case keepScreenOnToggled(Bool)
        case openStartScreenPicker
        case dismissStartScreenPicker
        case startScreenSelected(AppStartRoute)
        case hideInlineMetricButtonsToggled(Bool)
        case unitSystemSelected(BallisticMeasurementUnitSystem)
        case scaleUnitSelected(BallisticScaleUnit)
        case distanceUnitSelected(BallisticDistanceUnit)
        case turretIncrementSelected(BallisticTurretIncrement)
        case velocityUnitSelected(BallisticVelocityUnit)
        case toggleAdvancedUnitsExpanded
        case bulletWeightUnitSelected(BallisticBulletWeightUnit)
        case temperatureUnitSelected(BallisticTemperatureUnit)
        case pressureUnitSelected(BallisticPressureUnit)
        case altitudeUnitSelected(BallisticAltitudeUnit)
        case windSpeedUnitSelected(BallisticWindSpeedUnit)
        case energyUnitSelected(BallisticEnergyUnit)
        case bulletDimensionUnitSelected(BallisticBulletDimensionUnit)
        case showImpactNumbersToggled(Bool)
        case hapticFeedbackToggled(Bool)
        case autoMagnifierToggled(Bool)
        case showResetConfirmation
        case dismissResetConfirmation
        case confirmResetToDefaults
        case resetSucceeded
        case saveFailed
        case dismissError
    }

    private enum CancelID: Hashable, Sendable {
        case settingsObservation
    }

    @Dependency(\.settingsClient) var settingsClient

    public init() {}

    public var body: some ReducerOf<Self> {
        Reduce { state, action in
            switch action {
            case .task:
                let client = settingsClient
                return .run { send in
                    for await snapshot in client.observeUserSettings() {
                        await send(.settingsLoaded(snapshot))
                    }
                }
                .cancellable(id: CancelID.settingsObservation, cancelInFlight: true)

            case let .settingsLoaded(snapshot):
                state.settings = snapshot
                state.hasLoaded = true
                return .none

            case let .themeModeSelected(mode):
                state.settings.themeMode = mode
                let color = state.settings.nightVisionColor
                return persist { try await $0.updateTheme(mode, color) }

            case let .nightVisionColorSelected(color):
                state.settings.nightVisionColor = color
                let mode = state.settings.themeMode
                return persist { try await $0.updateTheme(mode, color) }

            case let .nightVisionSpectrumIndexChanged(index):
                let all = BallisticNightVisionColor.allCases
                guard !all.isEmpty else { return .none }
                let clamped = min(max(0, index), all.count - 1)
                let color = all[clamped]
                state.settings.nightVisionColor = color
                let mode = state.settings.themeMode
                return persist { try await $0.updateTheme(mode, color) }

            case .openLanguagePicker:
                state.languageSearchQuery = ""
                state.filteredLanguages = settingsClient.allLanguages()
                state.isLanguagePickerPresented = true
                return .none

            case .dismissLanguagePicker:
                state.isLanguagePickerPresented = false
                return .none

            case let .languageSearchQueryChanged(query):
                state.languageSearchQuery = query
                state.filteredLanguages = settingsClient.searchLanguages(query)
                return .none

            case let .languageSelected(code):
                state.settings.languageCode = code
                state.isLanguagePickerPresented = false
                return persist { try await $0.updateLanguage(code) }

            case let .keepScreenOnToggled(enabled):
                state.settings.keepScreenOn = enabled
                return persist { try await $0.updateKeepScreenOn(enabled) }

            case .openStartScreenPicker:
                state.isStartScreenPickerPresented = true
                return .none

            case .dismissStartScreenPicker:
                state.isStartScreenPickerPresented = false
                return .none

            case let .startScreenSelected(route):
                state.settings.startRoute = route
                state.isStartScreenPickerPresented = false
                return persist { try await $0.updateStartRoute(route) }

            case let .hideInlineMetricButtonsToggled(hide):
                state.settings.hideInlineMetricButtons = hide
                return persist { try await $0.updateHideInlineMetricButtons(hide) }

            case let .unitSystemSelected(system):
                state.settings.unitSystem = system
                return persist { try await $0.applyUnitSystemPreset(system) }

            case let .scaleUnitSelected(unit):
                state.settings.scaleUnit = unit
                return persist { try await $0.changeScaleUnit(unit) }

            case let .distanceUnitSelected(unit):
                state.settings.distanceUnit = unit
                return persist { try await $0.changeDistanceUnit(unit) }

            case let .turretIncrementSelected(increment):
                state.settings.turretIncrement = increment
                return persist { try await $0.changeTurretIncrement(increment) }

            case let .velocityUnitSelected(unit):
                state.settings.velocityUnit = unit
                return persist { try await $0.changeVelocityUnit(unit) }

            case .toggleAdvancedUnitsExpanded:
                state.isAdvancedUnitsExpanded.toggle()
                return .none

            case let .bulletWeightUnitSelected(unit):
                state.settings.bulletWeightUnit = unit
                return persist { try await $0.updateBulletWeightUnit(unit) }

            case let .temperatureUnitSelected(unit):
                state.settings.temperatureUnit = unit
                return persist { try await $0.updateTemperatureUnit(unit) }

            case let .pressureUnitSelected(unit):
                state.settings.pressureUnit = unit
                return persist { try await $0.updatePressureUnit(unit) }

            case let .altitudeUnitSelected(unit):
                state.settings.altitudeUnit = unit
                return persist { try await $0.updateAltitudeUnit(unit) }

            case let .windSpeedUnitSelected(unit):
                state.settings.windSpeedUnit = unit
                return persist { try await $0.updateWindSpeedUnit(unit) }

            case let .energyUnitSelected(unit):
                state.settings.energyUnit = unit
                return persist { try await $0.updateEnergyUnit(unit) }

            case let .bulletDimensionUnitSelected(unit):
                state.settings.bulletDimensionUnit = unit
                return persist { try await $0.updateBulletDimensionUnit(unit) }

            case let .showImpactNumbersToggled(show):
                state.settings.showImpactNumbersOnCanvas = show
                return persist { try await $0.updateShowImpactNumbers(show) }

            case let .hapticFeedbackToggled(enabled):
                state.settings.hapticFeedbackEnabled = enabled
                return persist { try await $0.updateHapticFeedback(enabled) }

            case let .autoMagnifierToggled(enabled):
                state.settings.autoMagnifierEnabled = enabled
                return persist { try await $0.updateAutoMagnifier(enabled) }

            case .showResetConfirmation:
                state.isResetConfirmationPresented = true
                return .none

            case .dismissResetConfirmation:
                state.isResetConfirmationPresented = false
                return .none

            case .confirmResetToDefaults:
                let client = settingsClient
                return .run { send in
                    do {
                        try await client.resetSettings()
                        await send(.resetSucceeded)
                    } catch {
                        await send(.saveFailed)
                    }
                }

            case .resetSucceeded:
                state.isResetConfirmationPresented = false
                state.settings = .default
                return .none

            case .saveFailed:
                state.isResetConfirmationPresented = false
                state.errorMessageKey = .settingsSaveFailed
                return .none

            case .dismissError:
                state.errorMessageKey = nil
                return .none
            }
        }
    }

    private func persist(
        _ operation: @escaping @Sendable (SettingsClient) async throws -> Void
    ) -> Effect<Action> {
        let client = settingsClient
        return .run { send in
            do {
                try await operation(client)
            } catch {
                await send(.saveFailed)
            }
        }
    }
}
