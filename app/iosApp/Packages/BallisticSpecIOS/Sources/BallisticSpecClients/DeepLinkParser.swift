import Foundation

/// Exact `APP-20` deep-link grammar matching `AppDestinations.fromIntentOrNull`.
public enum DeepLinkParser {
    public static func parse(_ rawURL: String?) -> AppDestination? {
        guard let rawURL else { return nil }
        switch rawURL {
        case "app://ballistics", "app://ballistics/":
            return .ballisticTable
        case "app://hitfactor", "app://hitfactor/", "app://scoring", "app://scoring/":
            return .hitFactor
        case "app://shottimer", "app://shottimer/", "app://timer", "app://timer/":
            return .shotTimer
        case "app://sniper", "app://sniper/":
            return .sniperMode
        case "app://matches", "app://matches/", "app://match", "app://match/":
            return .matchManagement
        case "app://favorites", "app://favorites/", "app://profiles", "app://profiles/":
            return .favorites
        case "app://settings", "app://settings/":
            return .settings
        case "app://target", "app://target/":
            return .targetAnalysis
        default:
            return nil
        }
    }

    public static func resolveColdStart(rawURL: String?, startRoute: AppStartRoute) -> AppDestination {
        parse(rawURL) ?? startRoute.destination
    }
}
