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
    public var localizationKey: String {
        switch self {
        case .targetAnalysis: "start_screen_target_desc"
        case .ballisticTable: "start_screen_ballistics_desc"
        case .shotTimer: "start_screen_timer_desc"
        case .hitFactor: "start_screen_hit_factor_desc"
        case .sniperMode: "start_screen_sniper_desc"
        case .matchManagement: "start_screen_match_desc"
        case .favorites: "start_screen_favorites_desc"
        }
    }
}

public struct AppThemeSettings: Equatable, Sendable {
    public var themeMode: BallisticThemeMode
    public var nightVisionColor: BallisticNightVisionColor
    public var languageCode: String
    public var startRoute: AppStartRoute
    public var keepScreenOn: Bool

    public init(
        themeMode: BallisticThemeMode,
        nightVisionColor: BallisticNightVisionColor,
        languageCode: String = "",
        startRoute: AppStartRoute,
        keepScreenOn: Bool
    ) {
        self.themeMode = themeMode
        self.nightVisionColor = nightVisionColor
        self.languageCode = languageCode
        self.startRoute = startRoute
        self.keepScreenOn = keepScreenOn
    }

    public static let `default` = AppThemeSettings(
        themeMode: .system,
        nightVisionColor: .red,
        languageCode: "",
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

public enum BallisticPowerFactor: String, Equatable, Hashable, CaseIterable, Sendable {
    case major
    case minor
}

public struct HitFactorHandoffPayload: Equatable, Hashable, Sendable {
    public let initialTimeSeconds: Double
    public let initialShotsCount: Int
    public let sessionId: String?

    public init(
        initialTimeSeconds: Double = 0.0,
        initialShotsCount: Int = 0,
        sessionId: String? = nil
    ) {
        self.initialTimeSeconds = initialTimeSeconds
        self.initialShotsCount = initialShotsCount
        self.sessionId = sessionId
    }
}

public struct HitFactorInput: Equatable, Hashable, Sendable {
    public var powerFactor: BallisticPowerFactor
    public var aHits: Int
    public var cHits: Int
    public var dHits: Int
    public var misses: Int
    public var noShoots: Int
    public var procedurals: Int
    public var stageTimeSeconds: Double

    public init(
        powerFactor: BallisticPowerFactor = .minor,
        aHits: Int = 0,
        cHits: Int = 0,
        dHits: Int = 0,
        misses: Int = 0,
        noShoots: Int = 0,
        procedurals: Int = 0,
        stageTimeSeconds: Double = 5.0
    ) {
        self.powerFactor = powerFactor
        self.aHits = aHits
        self.cHits = cHits
        self.dHits = dHits
        self.misses = misses
        self.noShoots = noShoots
        self.procedurals = procedurals
        self.stageTimeSeconds = stageTimeSeconds
    }
}

public struct HitFactorEvaluation: Equatable, Sendable {
    public let hitFactor: Double
    public let rawPoints: Int64
    public let maxPossiblePoints: Int64
    public let grossPoints: Int64
    public let totalPenalties: Int64
    public let totalHits: Int
    public let totalShots: Int
    public let accuracyPercentage: Double
    public let pointsPercentage: Double
    public let aPoints: Int64
    public let cPoints: Int64
    public let dPoints: Int64
    public let missPenalties: Int64
    public let noShootPenalties: Int64
    public let proceduralPenalties: Int64
    public let cToABreakEvenSeconds: Double
    public let missMakeupBreakEvenSeconds: Double
    public let majorVsMinorDeltaPoints: Int
    public let majorVsMinorDeltaHitFactor: Double

    public init(
        hitFactor: Double,
        rawPoints: Int64,
        maxPossiblePoints: Int64,
        grossPoints: Int64,
        totalPenalties: Int64,
        totalHits: Int,
        totalShots: Int,
        accuracyPercentage: Double,
        pointsPercentage: Double,
        aPoints: Int64,
        cPoints: Int64,
        dPoints: Int64,
        missPenalties: Int64,
        noShootPenalties: Int64,
        proceduralPenalties: Int64,
        cToABreakEvenSeconds: Double,
        missMakeupBreakEvenSeconds: Double,
        majorVsMinorDeltaPoints: Int,
        majorVsMinorDeltaHitFactor: Double
    ) {
        self.hitFactor = hitFactor
        self.rawPoints = rawPoints
        self.maxPossiblePoints = maxPossiblePoints
        self.grossPoints = grossPoints
        self.totalPenalties = totalPenalties
        self.totalHits = totalHits
        self.totalShots = totalShots
        self.accuracyPercentage = accuracyPercentage
        self.pointsPercentage = pointsPercentage
        self.aPoints = aPoints
        self.cPoints = cPoints
        self.dPoints = dPoints
        self.missPenalties = missPenalties
        self.noShootPenalties = noShootPenalties
        self.proceduralPenalties = proceduralPenalties
        self.cToABreakEvenSeconds = cToABreakEvenSeconds
        self.missMakeupBreakEvenSeconds = missMakeupBreakEvenSeconds
        self.majorVsMinorDeltaPoints = majorVsMinorDeltaPoints
        self.majorVsMinorDeltaHitFactor = majorVsMinorDeltaHitFactor
    }

    public static let zero = HitFactorEvaluation(
        hitFactor: 0,
        rawPoints: 0,
        maxPossiblePoints: 0,
        grossPoints: 0,
        totalPenalties: 0,
        totalHits: 0,
        totalShots: 0,
        accuracyPercentage: 0,
        pointsPercentage: 0,
        aPoints: 0,
        cPoints: 0,
        dPoints: 0,
        missPenalties: 0,
        noShootPenalties: 0,
        proceduralPenalties: 0,
        cToABreakEvenSeconds: 0,
        missMakeupBreakEvenSeconds: 0,
        majorVsMinorDeltaPoints: 0,
        majorVsMinorDeltaHitFactor: 0
    )
}
