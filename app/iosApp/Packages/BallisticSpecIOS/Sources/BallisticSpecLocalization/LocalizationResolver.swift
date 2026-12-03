import Foundation

public enum AppStringKey: String, Equatable, Hashable, CaseIterable, Sendable {
    case settingsTitle = "settings_title"
    case settingsLoadFailed = "err_settings_load_failed"
    case settingsSaveFailed = "err_settings_save_failed"
}

public enum BallisticLocalization {
    public static func resource(forKey key: String, locale: Locale? = nil) -> LocalizedStringResource {
        var resource = LocalizedStringResource(
            String.LocalizationValue(key),
            bundle: .atURL(Bundle.module.bundleURL)
        )
        if let locale {
            resource.locale = locale
        }
        return resource
    }

    public static func resource(_ key: AppStringKey, locale: Locale? = nil) -> LocalizedStringResource {
        resource(forKey: key.rawValue, locale: locale)
    }

    public static func resolve(_ key: AppStringKey, locale: Locale? = nil) -> String {
        resolve(key: key.rawValue, locale: locale)
    }

    public static func resolve(key: String, locale: Locale? = nil) -> String {
        String(localized: resource(forKey: key, locale: locale))
    }

    public static func appleLocale(forAndroidCode code: String) -> Locale? {
        let trimmed = code.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty else { return nil }
        switch trimmed {
        case "in": return Locale(identifier: "id")
        case "iw": return Locale(identifier: "he")
        case "no": return Locale(identifier: "nb")
        case "tl": return Locale(identifier: "fil")
        case "zh-CN": return Locale(identifier: "zh-Hans")
        case "zh-TW": return Locale(identifier: "zh-Hant")
        default: return Locale(identifier: trimmed)
        }
    }

    public static func format(
        key: String,
        locale: Locale? = nil,
        arguments: [CVarArg]
    ) -> String {
        let template = resolve(key: key, locale: locale)
        return String(
            format: template,
            locale: locale ?? Locale(identifier: "en_US_POSIX"),
            arguments: arguments
        )
    }
}
