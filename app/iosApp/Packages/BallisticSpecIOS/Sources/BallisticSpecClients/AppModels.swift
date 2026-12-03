import BallisticSpecDesignSystem
import Foundation

public enum AppDestination: String, Equatable, Hashable, CaseIterable, Identifiable, Sendable {
    case targetAnalysis
    case ballisticTable
    case shotTimer
    case hitFactor
    case sniperMode
    case matchManagement
    case favorites
    case settings

    public var id: Self { self }

    public var title: String {
        switch self {
        case .targetAnalysis: "Target Analysis"
        case .ballisticTable: "Ballistic Table"
        case .shotTimer: "Shot Timer"
        case .hitFactor: "Hit Factor"
        case .sniperMode: "Sniper Mode"
        case .matchManagement: "Match Management"
        case .favorites: "Favorites"
        case .settings: "Settings"
        }
    }

    public var systemImage: String {
        switch self {
        case .targetAnalysis: "scope"
        case .ballisticTable: "tablecells"
        case .shotTimer: "timer"
        case .hitFactor: "chart.bar.xaxis"
        case .sniperMode: "viewfinder"
        case .matchManagement: "flag.2.crossed"
        case .favorites: "star"
        case .settings: "gearshape"
        }
    }

    public var localizationKey: String {
        switch self {
        case .targetAnalysis: "menu_target_analysis"
        case .ballisticTable: "ballistic_table_title"
        case .shotTimer: "menu_shot_timer"
        case .hitFactor: "menu_hit_factor"
        case .sniperMode: "menu_sniper_mode"
        case .matchManagement: "menu_match_management"
        case .favorites: "favorites_title"
        case .settings: "settings_title"
        }
    }
}

public enum AppStartRoute: String, Equatable, Hashable, CaseIterable, Sendable {
    case targetAnalysis
    case ballisticTable
    case shotTimer
    case hitFactor
    case sniperMode
    case matchManagement
    case favorites

    public var destination: AppDestination {
        switch self {
        case .targetAnalysis: .targetAnalysis
        case .ballisticTable: .ballisticTable
        case .shotTimer: .shotTimer
        case .hitFactor: .hitFactor
        case .sniperMode: .sniperMode
        case .matchManagement: .matchManagement
        case .favorites: .favorites
        }
    }
}

public struct AppThemeSettings: Equatable, Sendable {
    public var themeMode: BallisticThemeMode
    public var nightVisionColor: BallisticNightVisionColor
    public var startRoute: AppStartRoute
    public var keepScreenOn: Bool

    public init(
        themeMode: BallisticThemeMode,
        nightVisionColor: BallisticNightVisionColor,
        startRoute: AppStartRoute,
        keepScreenOn: Bool
    ) {
        self.themeMode = themeMode
        self.nightVisionColor = nightVisionColor
        self.startRoute = startRoute
        self.keepScreenOn = keepScreenOn
    }

    public static let `default` = AppThemeSettings(
        themeMode: .system,
        nightVisionColor: .red,
        startRoute: .targetAnalysis,
        keepScreenOn: false
    )
}

public struct HitFactorResultSnapshot: Equatable, Sendable {
    public let hitFactor: Double
    public let rawPoints: Int64
    public let totalHits: Int

    public init(hitFactor: Double, rawPoints: Int64, totalHits: Int) {
        self.hitFactor = hitFactor
        self.rawPoints = rawPoints
        self.totalHits = totalHits
    }

    public static let zero = HitFactorResultSnapshot(hitFactor: 0, rawPoints: 0, totalHits: 0)
}

public struct ActiveCalibrationSnapshot: Equatable, Sendable {
    public let referenceLength: Float
    public let distanceValue: Float

    public init(referenceLength: Float, distanceValue: Float) {
        self.referenceLength = referenceLength
        self.distanceValue = distanceValue
    }
}

public struct BallisticSummary: Equatable, Sendable {
    public let pointCount: Int
    public let farZeroDistance: Float
    public let apexDistance: Float

    public init(pointCount: Int, farZeroDistance: Float, apexDistance: Float) {
        self.pointCount = pointCount
        self.farZeroDistance = farZeroDistance
        self.apexDistance = apexDistance
    }

    public static let empty = BallisticSummary(pointCount: 0, farZeroDistance: 0, apexDistance: 0)
}
