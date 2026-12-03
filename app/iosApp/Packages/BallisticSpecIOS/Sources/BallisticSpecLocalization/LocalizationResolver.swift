import Foundation

public enum AppStringKey: String, Equatable, Hashable, CaseIterable, Sendable {
    case settingsTitle = "settings_title"
    case settingsLoadFailed = "err_settings_load_failed"
    case settingsSaveFailed = "err_settings_save_failed"
}

public enum BallisticLocalization {
    public static func resolve(_ key: AppStringKey) -> String {
        switch key {
        case .settingsTitle:
            return "Settings"
        case .settingsLoadFailed:
            return "Failed to load settings"
        case .settingsSaveFailed:
            return "Failed to save settings"
        }
    }
}
