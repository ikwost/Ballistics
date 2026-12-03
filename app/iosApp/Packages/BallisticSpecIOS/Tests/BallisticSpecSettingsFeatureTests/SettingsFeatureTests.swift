import BallisticSpecClients
import BallisticSpecDesignSystem
import BallisticSpecLocalization
import BallisticSpecSettingsFeature
import ComposableArchitecture
import XCTest

@MainActor
final class SettingsFeatureTests: XCTestCase {
    func testObserveSettingsThemeAndNightVisionSpectrumSlider() async {
        let (stream, continuation) = AsyncStream.makeStream(of: UserSettingsSnapshot.self)
        let recordedThemes = LockIsolated<[(BallisticThemeMode, BallisticNightVisionColor)]>([])

        let store = TestStore(initialState: SettingsFeature.State()) {
            SettingsFeature()
        } withDependencies: {
            $0.settingsClient.observeUserSettings = { stream }
            $0.settingsClient.updateTheme = { mode, color in
                recordedThemes.withValue { $0.append((mode, color)) }
            }
        }

        let task = await store.send(.task)

        let initial = UserSettingsSnapshot(themeMode: .dark, nightVisionColor: .green)
        continuation.yield(initial)
        await store.receive(\.settingsLoaded) {
            $0.hasLoaded = true
            $0.settings = initial
        }

        await store.send(.themeModeSelected(.nightVision)) {
            $0.settings.themeMode = .nightVision
        }

        let targetColor = BallisticNightVisionColor.allCases[5]
        await store.send(.nightVisionSpectrumIndexChanged(5)) {
            $0.settings.nightVisionColor = targetColor
        }

        await store.send(.nightVisionSpectrumIndexChanged(999)) {
            $0.settings.nightVisionColor = BallisticNightVisionColor.allCases.last!
        }

        continuation.finish()
        await task.finish()
        await store.finish()

        XCTAssertEqual(recordedThemes.value.count, 3)
        XCTAssertTrue(recordedThemes.value.contains { $0.0 == .nightVision && $0.1 == .green })
        XCTAssertTrue(recordedThemes.value.contains { $0.0 == .nightVision && $0.1 == targetColor })
        XCTAssertTrue(recordedThemes.value.contains { $0.0 == .nightVision && $0.1 == BallisticNightVisionColor.allCases.last })
    }

    func testLanguagePickerSearchesAndDismissesImmediatelyOnSelection() async {
        let updatedLanguage = LockIsolated<String?>(nil)
        let options = LanguageOption.defaultOptions

        let store = TestStore(initialState: SettingsFeature.State()) {
            SettingsFeature()
        } withDependencies: {
            $0.settingsClient.allLanguages = { options }
            $0.settingsClient.searchLanguages = { query in
                options.filter { $0.displayName.localizedCaseInsensitiveContains(query) }
            }
            $0.settingsClient.updateLanguage = { code in
                updatedLanguage.setValue(code)
            }
        }

        await store.send(.openLanguagePicker) {
            $0.isLanguagePickerPresented = true
            $0.languageSearchQuery = ""
            $0.filteredLanguages = options
        }

        await store.send(.languageSearchQueryChanged("Hebrew")) {
            $0.languageSearchQuery = "Hebrew"
            $0.filteredLanguages = [LanguageOption(code: "he", displayName: "Hebrew", nativeName: "עברית", isSystem: false)]
        }

        await store.send(.languageSelected("he")) {
            $0.settings.languageCode = "he"
            $0.isLanguagePickerPresented = false
        }

        await store.finish()
        XCTAssertEqual(updatedLanguage.value, "he")
    }

    func testSynchronizedUnitsGranularUnitsAndSyncFailure() async {
        struct SyncBoom: Error {}

        let recordedEnergy = LockIsolated<BallisticEnergyUnit?>(nil)
        let store = TestStore(initialState: SettingsFeature.State()) {
            SettingsFeature()
        } withDependencies: {
            $0.settingsClient.applyUnitSystemPreset = { _ in }
            $0.settingsClient.changeScaleUnit = { _ in throw SyncBoom() }
            $0.settingsClient.updateEnergyUnit = { recordedEnergy.setValue($0) }
        }

        await store.send(.unitSystemSelected(.metric)) {
            $0.settings.unitSystem = .metric
        }

        await store.send(.toggleAdvancedUnitsExpanded) {
            $0.isAdvancedUnitsExpanded = true
        }

        await store.send(.energyUnitSelected(.joules)) {
            $0.settings.energyUnit = .joules
        }
        await store.finish()
        XCTAssertEqual(recordedEnergy.value, .joules)

        await store.send(.scaleUnitSelected(.centimeters)) {
            $0.settings.scaleUnit = .centimeters
        }
        await store.receive(\.saveFailed) {
            $0.errorMessageKey = .settingsSaveFailed
        }

        await store.send(.dismissError) {
            $0.errorMessageKey = nil
        }
    }

    func testResetToDefaultsSuccessAndCanvasToggles() async {
        let modified = UserSettingsSnapshot(
            themeMode: .dark,
            nightVisionColor: .cyan,
            keepScreenOn: true,
            startRoute: .sniperMode,
            showImpactNumbersOnCanvas: true,
            hapticFeedbackEnabled: true,
            autoMagnifierEnabled: true
        )

        let store = TestStore(initialState: SettingsFeature.State(settings: modified)) {
            SettingsFeature()
        } withDependencies: {
            $0.settingsClient.updateShowImpactNumbers = { _ in }
            $0.settingsClient.resetSettings = {}
        }

        await store.send(.showImpactNumbersToggled(false)) {
            $0.settings.showImpactNumbersOnCanvas = false
        }

        await store.send(.showResetConfirmation) {
            $0.isResetConfirmationPresented = true
        }

        await store.send(.confirmResetToDefaults)
        await store.receive(\.resetSucceeded) {
            $0.isResetConfirmationPresented = false
            $0.settings = .default
        }
    }
}
