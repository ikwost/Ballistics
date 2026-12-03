import BallisticSpecDesignSystem
import Foundation

public enum BallisticMeasurementUnitSystem: String, Equatable, Hashable, CaseIterable, Sendable {
    case imperial
    case metric

    public var isMetric: Bool { self == .metric }

    public var localizationKey: String {
        switch self {
        case .imperial: "unit_system_imperial"
        case .metric: "unit_system_metric"
        }
    }

    public var settingsFullLocalizationKey: String {
        switch self {
        case .imperial: "unit_system_imperial_full"
        case .metric: "unit_system_metric_full"
        }
    }
}

public enum BallisticScaleUnit: String, Equatable, Hashable, CaseIterable, Sendable {
    case inches
    case centimeters

    public var symbol: String {
        switch self {
        case .inches: "in"
        case .centimeters: "cm"
        }
    }

    public var localizationKey: String {
        switch self {
        case .inches: "unit_inches_with_symbol"
        case .centimeters: "unit_cm_with_symbol"
        }
    }
}

public enum BallisticDistanceUnit: String, Equatable, Hashable, CaseIterable, Sendable {
    case yards
    case meters

    public var symbol: String {
        switch self {
        case .yards: "yd"
        case .meters: "m"
        }
    }

    public var localizationKey: String {
        switch self {
        case .yards: "unit_yards_with_symbol"
        case .meters: "unit_meters_with_symbol"
        }
    }
}

public enum BallisticTurretIncrement: String, Equatable, Hashable, CaseIterable, Sendable {
    case moaQuarter
    case moaHalf
    case moaEighth
    case milTenth
    case milHalfTenth

    public var isMil: Bool {
        switch self {
        case .moaQuarter, .moaHalf, .moaEighth: false
        case .milTenth, .milHalfTenth: true
        }
    }

    public var localizationKey: String {
        switch self {
        case .moaQuarter: "turret_quarter_moa"
        case .moaHalf: "turret_half_moa"
        case .moaEighth: "turret_eighth_moa"
        case .milTenth: "turret_tenth_mil"
        case .milHalfTenth: "turret_half_tenth_mil"
        }
    }
}

public enum BallisticVelocityUnit: String, Equatable, Hashable, CaseIterable, Sendable {
    case feetPerSecond
    case metersPerSecond

    public var symbol: String {
        switch self {
        case .feetPerSecond: "fps"
        case .metersPerSecond: "m/s"
        }
    }

    public var localizationKey: String {
        switch self {
        case .feetPerSecond: "unit_fps_with_symbol"
        case .metersPerSecond: "unit_mps_with_symbol"
        }
    }
}

public enum BallisticBulletWeightUnit: String, Equatable, Hashable, CaseIterable, Sendable {
    case grains
    case grams

    public var symbol: String {
        switch self {
        case .grains: "gr"
        case .grams: "g"
        }
    }
}

public enum BallisticTemperatureUnit: String, Equatable, Hashable, CaseIterable, Sendable {
    case fahrenheit
    case celsius

    public var symbol: String {
        switch self {
        case .fahrenheit: "°F"
        case .celsius: "°C"
        }
    }
}

public enum BallisticPressureUnit: String, Equatable, Hashable, CaseIterable, Sendable {
    case inHg
    case hPa
    case mmHg
    case psi

    public var symbol: String {
        switch self {
        case .inHg: "inHg"
        case .hPa: "hPa"
        case .mmHg: "mmHg"
        case .psi: "psi"
        }
    }
}

public enum BallisticAltitudeUnit: String, Equatable, Hashable, CaseIterable, Sendable {
    case feet
    case meters

    public var symbol: String {
        switch self {
        case .feet: "ft"
        case .meters: "m"
        }
    }
}

public enum BallisticWindSpeedUnit: String, Equatable, Hashable, CaseIterable, Sendable {
    case mph
    case mps
    case knots
    case kmh

    public var symbol: String {
        switch self {
        case .mph: "mph"
        case .mps: "m/s"
        case .knots: "kn"
        case .kmh: "km/h"
        }
    }
}

public enum BallisticEnergyUnit: String, Equatable, Hashable, CaseIterable, Sendable {
    case footPounds
    case joules

    public var symbol: String {
        switch self {
        case .footPounds: "ft·lb"
        case .joules: "J"
        }
    }

    public func convertFromJoules(_ joules: Float) -> Float {
        switch self {
        case .joules: joules
        case .footPounds: joules * 0.73756215
        }
    }
}

public enum BallisticBulletDimensionUnit: String, Equatable, Hashable, CaseIterable, Sendable {
    case inches
    case millimeters

    public var symbol: String {
        switch self {
        case .inches: "in"
        case .millimeters: "mm"
        }
    }
}

public enum UnitSyncErrorKind: String, Equatable, Hashable, Error, Sendable {
    case readFailed
    case invalidVelocityConversion
    case calibrationUpdateFailed
    case profileWriteFailed
    case settingsWriteFailed
}

public struct LanguageOption: Equatable, Hashable, Identifiable, Sendable {
    public let code: String
    public let displayName: String
    public let nativeName: String
    public let isSystem: Bool

    public var id: String { code }

    public init(code: String, displayName: String, nativeName: String, isSystem: Bool) {
        self.code = code
        self.displayName = displayName
        self.nativeName = nativeName
        self.isSystem = isSystem
    }

    public static let defaultOptions: [LanguageOption] = [
        LanguageOption(code: "", displayName: "System Default", nativeName: "System Default", isSystem: true),
        LanguageOption(code: "en-US", displayName: "English (US)", nativeName: "English (US)", isSystem: false),
        LanguageOption(code: "en-GB", displayName: "English (UK)", nativeName: "English (UK)", isSystem: false),
        LanguageOption(code: "de", displayName: "German", nativeName: "Deutsch", isSystem: false),
        LanguageOption(code: "he", displayName: "Hebrew", nativeName: "עברית", isSystem: false),
    ]
}

public struct UserSettingsSnapshot: Equatable, Sendable {
    public var themeMode: BallisticThemeMode
    public var nightVisionColor: BallisticNightVisionColor
    public var languageCode: String
    public var keepScreenOn: Bool
    public var startRoute: AppStartRoute
    public var unitSystem: BallisticMeasurementUnitSystem
    public var scaleUnit: BallisticScaleUnit
    public var distanceUnit: BallisticDistanceUnit
    public var turretIncrement: BallisticTurretIncrement
    public var velocityUnit: BallisticVelocityUnit
    public var bulletWeightUnit: BallisticBulletWeightUnit
    public var temperatureUnit: BallisticTemperatureUnit
    public var pressureUnit: BallisticPressureUnit
    public var altitudeUnit: BallisticAltitudeUnit
    public var windSpeedUnit: BallisticWindSpeedUnit
    public var energyUnit: BallisticEnergyUnit
    public var bulletDimensionUnit: BallisticBulletDimensionUnit
    public var hideInlineMetricButtons: Bool
    public var showImpactNumbersOnCanvas: Bool
    public var hapticFeedbackEnabled: Bool
    public var autoMagnifierEnabled: Bool
    public var highVisRangeHudEnabled: Bool

    public var themeSettings: AppThemeSettings {
        AppThemeSettings(
            themeMode: themeMode,
            nightVisionColor: nightVisionColor,
            languageCode: languageCode,
            startRoute: startRoute,
            keepScreenOn: keepScreenOn
        )
    }

    public init(
        themeMode: BallisticThemeMode = .system,
        nightVisionColor: BallisticNightVisionColor = .red,
        languageCode: String = "",
        keepScreenOn: Bool = false,
        startRoute: AppStartRoute = .targetAnalysis,
        unitSystem: BallisticMeasurementUnitSystem = .imperial,
        scaleUnit: BallisticScaleUnit = .inches,
        distanceUnit: BallisticDistanceUnit = .yards,
        turretIncrement: BallisticTurretIncrement = .moaQuarter,
        velocityUnit: BallisticVelocityUnit = .feetPerSecond,
        bulletWeightUnit: BallisticBulletWeightUnit = .grains,
        temperatureUnit: BallisticTemperatureUnit = .fahrenheit,
        pressureUnit: BallisticPressureUnit = .inHg,
        altitudeUnit: BallisticAltitudeUnit = .feet,
        windSpeedUnit: BallisticWindSpeedUnit = .mph,
        energyUnit: BallisticEnergyUnit = .footPounds,
        bulletDimensionUnit: BallisticBulletDimensionUnit = .inches,
        hideInlineMetricButtons: Bool = true,
        showImpactNumbersOnCanvas: Bool = true,
        hapticFeedbackEnabled: Bool = true,
        autoMagnifierEnabled: Bool = true,
        highVisRangeHudEnabled: Bool = false
    ) {
        self.themeMode = themeMode
        self.nightVisionColor = nightVisionColor
        self.languageCode = languageCode
        self.keepScreenOn = keepScreenOn
        self.startRoute = startRoute
        self.unitSystem = unitSystem
        self.scaleUnit = scaleUnit
        self.distanceUnit = distanceUnit
        self.turretIncrement = turretIncrement
        self.velocityUnit = velocityUnit
        self.bulletWeightUnit = bulletWeightUnit
        self.temperatureUnit = temperatureUnit
        self.pressureUnit = pressureUnit
        self.altitudeUnit = altitudeUnit
        self.windSpeedUnit = windSpeedUnit
        self.energyUnit = energyUnit
        self.bulletDimensionUnit = bulletDimensionUnit
        self.hideInlineMetricButtons = hideInlineMetricButtons
        self.showImpactNumbersOnCanvas = showImpactNumbersOnCanvas
        self.hapticFeedbackEnabled = hapticFeedbackEnabled
        self.autoMagnifierEnabled = autoMagnifierEnabled
        self.highVisRangeHudEnabled = highVisRangeHudEnabled
    }

    public static let `default` = UserSettingsSnapshot()
}

public enum BallisticAmmoPreset: String, Equatable, Hashable, CaseIterable, Identifiable, Sendable {
    case nato556M855 = "NATO_556_M855"
    case nato556M193 = "NATO_556_M193"
    case win308M118LR = "WIN_308_M118LR"
    case ak762x39 = "AK_762_39"
    case blk300Super = "BLK_300_SUPER"
    case blk300Sub = "BLK_300_SUB"
    case creedmoor65 = "CREEDMOOR_65"
    case luger9mm = "LUGER_9MM"
    case rimfire22Lr = "RIMFIRE_22LR"

    public var id: Self { self }

    public var kotlinName: String { rawValue }

    public var localizationKey: String {
        switch self {
        case .nato556M855: "ammo_preset_nato_556_m855"
        case .nato556M193: "ammo_preset_nato_556_m193"
        case .win308M118LR: "ammo_preset_win_308_m118lr"
        case .ak762x39: "ammo_preset_ak_762_39"
        case .blk300Super: "ammo_preset_blk_300_super"
        case .blk300Sub: "ammo_preset_blk_300_sub"
        case .creedmoor65: "ammo_preset_creedmoor_65"
        case .luger9mm: "ammo_preset_luger_9mm"
        case .rimfire22Lr: "ammo_preset_rimfire_22lr"
        }
    }

    public var defaultMuzzleVelocityMps: Float {
        switch self {
        case .nato556M855: 930
        case .nato556M193: 975
        case .win308M118LR: 790
        case .ak762x39: 710
        case .blk300Super: 675
        case .blk300Sub: 315
        case .creedmoor65: 825
        case .luger9mm: 360
        case .rimfire22Lr: 330
        }
    }

    public var defaultBCG1: Float {
        switch self {
        case .nato556M855: 0.304
        case .nato556M193: 0.243
        case .win308M118LR: 0.496
        case .ak762x39: 0.294
        case .blk300Super: 0.320
        case .blk300Sub: 0.450
        case .creedmoor65: 0.625
        case .luger9mm: 0.145
        case .rimfire22Lr: 0.125
        }
    }

    public var defaultSightHeightInches: Float {
        switch self {
        case .nato556M855, .nato556M193, .blk300Super, .blk300Sub: 2.60
        case .win308M118LR, .creedmoor65, .rimfire22Lr: 1.50
        case .ak762x39: 1.90
        case .luger9mm: 1.10
        }
    }

    public var defaultGrain: Float {
        switch self {
        case .nato556M855: 62
        case .nato556M193: 55
        case .win308M118LR: 175
        case .ak762x39: 123
        case .blk300Super: 125
        case .blk300Sub: 220
        case .creedmoor65: 140
        case .luger9mm: 115
        case .rimfire22Lr: 40
        }
    }
}

public enum BallisticRiserPreset: String, Equatable, Hashable, CaseIterable, Identifiable, Sendable {
    case absent
    case absoluteCowitness
    case lowerThird
    case badgerC1
    case tall193
    case unityFast

    public var id: Self { self }

    public var heightInches: Float {
        switch self {
        case .absent: 0.00
        case .absoluteCowitness: 0.20
        case .lowerThird: 0.36
        case .badgerC1: 0.49
        case .tall193: 0.72
        case .unityFast: 1.05
        }
    }

    public var localizationKey: String {
        switch self {
        case .absent: "riser_preset_absent"
        case .absoluteCowitness: "riser_preset_absolute_cowitness"
        case .lowerThird: "riser_preset_lower_third"
        case .badgerC1: "riser_preset_badger_c1"
        case .tall193: "riser_preset_tall_193"
        case .unityFast: "riser_preset_unity_fast"
        }
    }
}

public enum BallisticProfileOverride: String, Equatable, Hashable, CaseIterable, Sendable {
    case ammoPreset
    case zeroDistance
    case muzzleVelocity
    case ballisticCoefficient
    case sightHeight
    case riserHeight
    case unitSystem
}

public enum BallisticTableColumn: String, Equatable, Hashable, CaseIterable, Identifiable, Sendable {
    case distance = "DISTANCE"
    case elevationAngle = "ELEVATION_ANGLE"
    case turretClicks = "TURRET_CLICKS"
    case windageAvg = "WINDAGE_AVG"
    case windageGust = "WINDAGE_GUST"
    case movingLead = "MOVING_LEAD"
    case dropOffset = "DROP_OFFSET"
    case remainingVelocity = "REMAINING_VELOCITY"
    case machNumber = "MACH_NUMBER"
    case flightTime = "FLIGHT_TIME"
    case energy = "ENERGY"
    case hitProbability = "HIT_PROBABILITY"
    case dangerSpace = "DANGER_SPACE"
    case maxOrdinate = "MAX_ORDINATE"

    public var id: Self { self }

    public var kotlinName: String { rawValue }

    public var defaultVisible: Bool {
        switch self {
        case .distance,
             .elevationAngle,
             .turretClicks,
             .windageAvg,
             .dropOffset,
             .remainingVelocity,
             .machNumber,
             .flightTime:
            return true
        case .windageGust,
             .movingLead,
             .energy,
             .hitProbability,
             .dangerSpace,
             .maxOrdinate:
            return false
        }
    }

    public var isRemovable: Bool {
        self != .distance
    }
}

public enum BallisticAngularUnit: String, Equatable, Hashable, CaseIterable, Sendable {
    case moa
    case mil
    case clicksMoa
    case clicksMil

    public var localizationKey: String {
        switch self {
        case .moa: "unit_moa"
        case .mil: "unit_mil"
        case .clicksMoa: "unit_clicks_moa"
        case .clicksMil: "unit_clicks_mil"
        }
    }

    public var shortLabel: String {
        switch self {
        case .moa: "MOA"
        case .mil: "MIL"
        case .clicksMoa: "1/4"
        case .clicksMil: "0.1"
        }
    }
}

public enum BallisticChartMetric: String, Equatable, Hashable, CaseIterable, Sendable {
    case drop
    case energy
    case velocity

    public var localizationKey: String {
        switch self {
        case .drop: "col_elevation"
        case .energy: "col_energy"
        case .velocity: "col_velocity"
        }
    }
}

public struct BallisticCalculationRequest: Equatable, Sendable {
    public var ammoPreset: BallisticAmmoPreset
    public var zeroDistance: Float
    public var muzzleVelocityMps: Float
    public var ballisticCoefficientG1: Float
    public var sightHeightInches: Float
    public var riserHeightInches: Float
    public var bulletWeightGrains: Float
    public var unitSystem: BallisticMeasurementUnitSystem
    public var customDistances: [Float]
    public var overrides: Set<BallisticProfileOverride>

    public init(
        ammoPreset: BallisticAmmoPreset = .nato556M855,
        zeroDistance: Float = 100,
        muzzleVelocityMps: Float = 930,
        ballisticCoefficientG1: Float = 0.304,
        sightHeightInches: Float = 2.60,
        riserHeightInches: Float = 0.0,
        bulletWeightGrains: Float = 62,
        unitSystem: BallisticMeasurementUnitSystem = .imperial,
        customDistances: [Float] = [],
        overrides: Set<BallisticProfileOverride> = []
    ) {
        self.ammoPreset = ammoPreset
        self.zeroDistance = zeroDistance
        self.muzzleVelocityMps = muzzleVelocityMps
        self.ballisticCoefficientG1 = ballisticCoefficientG1
        self.sightHeightInches = sightHeightInches
        self.riserHeightInches = riserHeightInches
        self.bulletWeightGrains = bulletWeightGrains
        self.unitSystem = unitSystem
        self.customDistances = customDistances
        self.overrides = overrides
    }

    public var totalSightHeightInches: Float {
        sightHeightInches + riserHeightInches
    }

    public var muzzleVelocityDisplay: Float {
        unitSystem.isMetric ? muzzleVelocityMps : muzzleVelocityMps / 0.3048
    }

    public static let `default` = BallisticCalculationRequest()
}

public struct TrajectoryPointSnapshot: Equatable, Identifiable, Sendable {
    public let distance: Float
    public let deviationCm: Float
    public let deviationInches: Float
    public let elevationMOA: Float
    public let elevationMIL: Float
    public let turretClicksQuarterMOA: Int
    public let turretClicksTenthMIL: Int
    public let remainingVelocityMps: Float
    public let remainingVelocityFps: Float
    public let energyJoules: Float
    public let flightTimeMs: Float
    public let isZeroDistance: Bool
    public let isCustomDistance: Bool
    public let windageMOA: Float
    public let windageMIL: Float
    public let windageGustMOA: Float
    public let windageGustMIL: Float
    public let leadMOA: Float
    public let leadMIL: Float
    public let dropInches: Float
    public let dropCm: Float
    public let machNumber: Float
    public let hitProbabilityPercent: Float
    public let dangerSpaceYards: Float
    public let dangerSpaceMeters: Float
    public let maxOrdinateInches: Float
    public let maxOrdinateCm: Float

    public var id: UInt32 { distance.bitPattern }

    public init(
        distance: Float,
        deviationCm: Float,
        deviationInches: Float,
        elevationMOA: Float,
        elevationMIL: Float,
        turretClicksQuarterMOA: Int,
        turretClicksTenthMIL: Int,
        remainingVelocityMps: Float,
        remainingVelocityFps: Float,
        energyJoules: Float,
        flightTimeMs: Float,
        isZeroDistance: Bool = false,
        isCustomDistance: Bool = false,
        windageMOA: Float = 0,
        windageMIL: Float = 0,
        windageGustMOA: Float = 0,
        windageGustMIL: Float = 0,
        leadMOA: Float = 0,
        leadMIL: Float = 0,
        dropInches: Float = 0,
        dropCm: Float = 0,
        machNumber: Float = 0,
        hitProbabilityPercent: Float = 0,
        dangerSpaceYards: Float = 0,
        dangerSpaceMeters: Float = 0,
        maxOrdinateInches: Float = 0,
        maxOrdinateCm: Float = 0
    ) {
        self.distance = distance
        self.deviationCm = deviationCm
        self.deviationInches = deviationInches
        self.elevationMOA = elevationMOA
        self.elevationMIL = elevationMIL
        self.turretClicksQuarterMOA = turretClicksQuarterMOA
        self.turretClicksTenthMIL = turretClicksTenthMIL
        self.remainingVelocityMps = remainingVelocityMps
        self.remainingVelocityFps = remainingVelocityFps
        self.energyJoules = energyJoules
        self.flightTimeMs = flightTimeMs
        self.isZeroDistance = isZeroDistance
        self.isCustomDistance = isCustomDistance
        self.windageMOA = windageMOA
        self.windageMIL = windageMIL
        self.windageGustMOA = windageGustMOA
        self.windageGustMIL = windageGustMIL
        self.leadMOA = leadMOA
        self.leadMIL = leadMIL
        self.dropInches = dropInches
        self.dropCm = dropCm
        self.machNumber = machNumber
        self.hitProbabilityPercent = hitProbabilityPercent
        self.dangerSpaceYards = dangerSpaceYards
        self.dangerSpaceMeters = dangerSpaceMeters
        self.maxOrdinateInches = maxOrdinateInches
        self.maxOrdinateCm = maxOrdinateCm
    }
}

public struct DenseTrajectoryPointSnapshot: Equatable, Identifiable, Sendable {
    public let distance: Float
    public let deviationCm: Float
    public let deviationInches: Float
    public let remainingVelocityMps: Float
    public let remainingVelocityFps: Float
    public let flightTimeMs: Float
    public let elevationMOA: Float
    public let elevationMIL: Float

    public var id: UInt32 { distance.bitPattern }

    public init(
        distance: Float,
        deviationCm: Float,
        deviationInches: Float,
        remainingVelocityMps: Float,
        remainingVelocityFps: Float,
        flightTimeMs: Float,
        elevationMOA: Float,
        elevationMIL: Float
    ) {
        self.distance = distance
        self.deviationCm = deviationCm
        self.deviationInches = deviationInches
        self.remainingVelocityMps = remainingVelocityMps
        self.remainingVelocityFps = remainingVelocityFps
        self.flightTimeMs = flightTimeMs
        self.elevationMOA = elevationMOA
        self.elevationMIL = elevationMIL
    }
}

public struct BallisticTrajectorySnapshot: Equatable, Sendable {
    public let effectiveRequest: BallisticCalculationRequest
    public let points: [TrajectoryPointSnapshot]
    public let denseCurvePoints: [DenseTrajectoryPointSnapshot]
    public let nearZeroDistance: Float?
    public let farZeroDistance: Float
    public let apexDistance: Float
    public let apexHeightDeviation: Float
    public let defaultCsv: String

    public init(
        effectiveRequest: BallisticCalculationRequest,
        points: [TrajectoryPointSnapshot],
        denseCurvePoints: [DenseTrajectoryPointSnapshot],
        nearZeroDistance: Float?,
        farZeroDistance: Float,
        apexDistance: Float,
        apexHeightDeviation: Float,
        defaultCsv: String
    ) {
        self.effectiveRequest = effectiveRequest
        self.points = points
        self.denseCurvePoints = denseCurvePoints
        self.nearZeroDistance = nearZeroDistance
        self.farZeroDistance = farZeroDistance
        self.apexDistance = apexDistance
        self.apexHeightDeviation = apexHeightDeviation
        self.defaultCsv = defaultCsv
    }

    public static let empty = BallisticTrajectorySnapshot(
        effectiveRequest: .default,
        points: [],
        denseCurvePoints: [],
        nearZeroDistance: nil,
        farZeroDistance: 0,
        apexDistance: 0,
        apexHeightDeviation: 0,
        defaultCsv: ""
    )
}

public enum BallisticCalculationError: String, Equatable, Hashable, Error, Sendable {
    case referencePointsMissing
    case invalidPixelsPerInch
    case zeroImpactsProvided
    case calculationFailed
}
