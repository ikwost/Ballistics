import BallisticSpecDesignSystem
import Foundation

public struct NormalizedImagePoint: Equatable, Hashable, Sendable {
    public var x: Float
    public var y: Float

    public init(x: Float, y: Float) {
        self.x = x
        self.y = y
    }
}

public struct TargetQuadCoordinates: Equatable, Sendable {
    public var topLeft: NormalizedImagePoint
    public var topRight: NormalizedImagePoint
    public var bottomRight: NormalizedImagePoint
    public var bottomLeft: NormalizedImagePoint

    public init(
        topLeft: NormalizedImagePoint,
        topRight: NormalizedImagePoint,
        bottomRight: NormalizedImagePoint,
        bottomLeft: NormalizedImagePoint
    ) {
        self.topLeft = topLeft
        self.topRight = topRight
        self.bottomRight = bottomRight
        self.bottomLeft = bottomLeft
    }

    public static let zero = TargetQuadCoordinates(
        topLeft: NormalizedImagePoint(x: 0.1, y: 0.1),
        topRight: NormalizedImagePoint(x: 0.9, y: 0.1),
        bottomRight: NormalizedImagePoint(x: 0.9, y: 0.9),
        bottomLeft: NormalizedImagePoint(x: 0.1, y: 0.9)
    )
}

public enum TargetAnalysisMode: String, Equatable, Hashable, CaseIterable, Identifiable, Sendable {
    case calibrateScale
    case setAimPoint
    case markImpacts

    public var id: Self { self }

    public var localizationKey: String {
        switch self {
        case .calibrateScale: "mode_calibrate"
        case .setAimPoint: "mode_aim_point"
        case .markImpacts: "mode_mark_shots"
        }
    }
}

public enum TargetStringingKind: String, Equatable, Hashable, Sendable {
    case none
    case verticalStringing
    case horizontalStringing
    case uniform

    public var coachLocalizationKey: String? {
        switch self {
        case .none: nil
        case .verticalStringing: "coach_vertical_stringing"
        case .horizontalStringing: "coach_horizontal_stringing"
        case .uniform: "coach_uniform_group"
        }
    }
}

public enum TargetComputeErrorKind: String, Equatable, Hashable, Error, Sendable {
    case referencePointsMissing
    case invalidPixelsPerInch
    case zeroImpactsProvided
    case calculationFailed

    public var localizationKey: String {
        switch self {
        case .referencePointsMissing: "msg_calibrate_scale_first"
        case .invalidPixelsPerInch: "err_length_min"
        case .zeroImpactsProvided: "empty_impacts_prompt"
        case .calculationFailed: "err_scanner_crop_failed"
        }
    }
}

public struct TargetOperationError: LocalizedError, Equatable, Sendable {
    public let message: String
    public var errorDescription: String? { message }

    public init(message: String) {
        self.message = message
    }
}

public struct TargetImpactPoint: Equatable, Hashable, Identifiable, Sendable {
    public let id: String
    public var x: Float
    public var y: Float

    public init(id: String = UUID().uuidString, x: Float, y: Float) {
        self.id = id
        self.x = x
        self.y = y
    }
}

public struct TargetCalibrationSnapshot: Equatable, Sendable {
    public var referenceP1: NormalizedImagePoint?
    public var referenceP2: NormalizedImagePoint?
    public var aimPoint: NormalizedImagePoint?
    public var referenceLength: Float
    public var scaleUnit: BallisticScaleUnit
    public var distanceUnit: BallisticDistanceUnit
    public var distanceValue: Float
    public var zeroDistanceValue: Float
    public var gunType: BallisticGunType
    public var riserHeightInches: Float
    public var caliber: BallisticCaliber
    public var turretIncrement: BallisticTurretIncrement
    public var velocityUnit: BallisticVelocityUnit
    public var rifleName: String
    public var bulletGrain: String
    public var velocityValue: String
    public var weatherNotes: String
    public var ballisticCoefficient: Float

    public init(
        referenceP1: NormalizedImagePoint? = nil,
        referenceP2: NormalizedImagePoint? = nil,
        aimPoint: NormalizedImagePoint? = nil,
        referenceLength: Float = 1.0,
        scaleUnit: BallisticScaleUnit = .inches,
        distanceUnit: BallisticDistanceUnit = .yards,
        distanceValue: Float = 100.0,
        zeroDistanceValue: Float = 100.0,
        gunType: BallisticGunType = .ar15,
        riserHeightInches: Float = 0.0,
        caliber: BallisticCaliber = .cal223Rem,
        turretIncrement: BallisticTurretIncrement = .moaQuarter,
        velocityUnit: BallisticVelocityUnit = .feetPerSecond,
        rifleName: String = "",
        bulletGrain: String = "",
        velocityValue: String = "",
        weatherNotes: String = "",
        ballisticCoefficient: Float = 0.243
    ) {
        self.referenceP1 = referenceP1
        self.referenceP2 = referenceP2
        self.aimPoint = aimPoint
        self.referenceLength = referenceLength
        self.scaleUnit = scaleUnit
        self.distanceUnit = distanceUnit
        self.distanceValue = distanceValue
        self.zeroDistanceValue = zeroDistanceValue
        self.gunType = gunType
        self.riserHeightInches = riserHeightInches
        self.caliber = caliber
        self.turretIncrement = turretIncrement
        self.velocityUnit = velocityUnit
        self.rifleName = rifleName
        self.bulletGrain = bulletGrain
        self.velocityValue = velocityValue
        self.weatherNotes = weatherNotes
        self.ballisticCoefficient = ballisticCoefficient
    }

    public static let `default` = TargetCalibrationSnapshot()

    public var isScaleCalibrated: Bool {
        referenceP1 != nil && referenceP2 != nil && referenceLength > 0
    }
}

public struct TargetShotGroupResultSnapshot: Equatable, Sendable {
    public let extremeSpreadInches: Float
    public let extremeSpreadMOA: Float
    public let extremeSpreadMIL: Float
    public let meanPointOfImpactXInches: Float
    public let meanPointOfImpactYInches: Float
    public let elevationOffsetMOA: Float
    public let windageOffsetMOA: Float
    public let elevationClicks: Int
    public let windageClicks: Int
    public let turretIncrement: BallisticTurretIncrement
    public let shotCount: Int
    public let furthestShotIndexA: Int
    public let furthestShotIndexB: Int
    public let meanRadiusInches: Float
    public let horizontalSpreadInches: Float
    public let verticalSpreadInches: Float
    public let stringing: TargetStringingKind

    public var extremeSpreadCm: Float { extremeSpreadInches * 2.54 }
    public var meanRadiusCm: Float { meanRadiusInches * 2.54 }

    public init(
        extremeSpreadInches: Float,
        extremeSpreadMOA: Float,
        extremeSpreadMIL: Float,
        meanPointOfImpactXInches: Float = 0,
        meanPointOfImpactYInches: Float = 0,
        elevationOffsetMOA: Float = 0,
        windageOffsetMOA: Float = 0,
        elevationClicks: Int = 0,
        windageClicks: Int = 0,
        turretIncrement: BallisticTurretIncrement = .moaQuarter,
        shotCount: Int,
        furthestShotIndexA: Int = 0,
        furthestShotIndexB: Int = 1,
        meanRadiusInches: Float = 0,
        horizontalSpreadInches: Float = 0,
        verticalSpreadInches: Float = 0,
        stringing: TargetStringingKind = .none
    ) {
        self.extremeSpreadInches = extremeSpreadInches
        self.extremeSpreadMOA = extremeSpreadMOA
        self.extremeSpreadMIL = extremeSpreadMIL
        self.meanPointOfImpactXInches = meanPointOfImpactXInches
        self.meanPointOfImpactYInches = meanPointOfImpactYInches
        self.elevationOffsetMOA = elevationOffsetMOA
        self.windageOffsetMOA = windageOffsetMOA
        self.elevationClicks = elevationClicks
        self.windageClicks = windageClicks
        self.turretIncrement = turretIncrement
        self.shotCount = shotCount
        self.furthestShotIndexA = furthestShotIndexA
        self.furthestShotIndexB = furthestShotIndexB
        self.meanRadiusInches = meanRadiusInches
        self.horizontalSpreadInches = horizontalSpreadInches
        self.verticalSpreadInches = verticalSpreadInches
        self.stringing = stringing
    }
}

public struct TargetShotGroupSnapshot: Equatable, Identifiable, Sendable {
    public let id: String
    public var name: String
    public var colorHex: Int64
    public var aimPoint: NormalizedImagePoint?
    public var impacts: [TargetImpactPoint]
    public var result: TargetShotGroupResultSnapshot?

    public init(
        id: String = "group-a",
        name: String = "Group A",
        colorHex: Int64 = 0xFFFF5252,
        aimPoint: NormalizedImagePoint? = nil,
        impacts: [TargetImpactPoint] = [],
        result: TargetShotGroupResultSnapshot? = nil
    ) {
        self.id = id
        self.name = name
        self.colorHex = colorHex
        self.aimPoint = aimPoint
        self.impacts = impacts
        self.result = result
    }
}

public struct TargetRotationResultSnapshot: Equatable, Sendable {
    public let newRotationDegrees: Float
    public let calibration: TargetCalibrationSnapshot
    public let groups: [TargetShotGroupSnapshot]

    public init(
        newRotationDegrees: Float,
        calibration: TargetCalibrationSnapshot,
        groups: [TargetShotGroupSnapshot]
    ) {
        self.newRotationDegrees = newRotationDegrees
        self.calibration = calibration
        self.groups = groups
    }
}

public enum ShotTimerDelayOption: String, Equatable, Hashable, CaseIterable, Identifiable, Sendable {
    case random1to3s = "RANDOM_1_3S"
    case random1to4s = "RANDOM_1_4S"
    case fixed2s = "FIXED_2S"
    case fixed3s = "FIXED_3S"
    case instant = "INSTANT_0S"

    public var id: Self { self }

    public var displayName: String {
        switch self {
        case .random1to3s: "Random (1-3s)"
        case .random1to4s: "Random (1-4s)"
        case .fixed2s: "Fixed (2s)"
        case .fixed3s: "Fixed (3s)"
        case .instant: "Instant (0s)"
        }
    }

    public func nextDelayMillis() -> Int64 {
        switch self {
        case .random1to3s: Int64.random(in: 1000...3000)
        case .random1to4s: Int64.random(in: 1000...4000)
        case .fixed2s: 2000
        case .fixed3s: 3000
        case .instant: 0
        }
    }
}

public enum ShotTimerRangeEnv: String, Equatable, Hashable, CaseIterable, Identifiable, Sendable {
    case outdoorFast = "OUTDOOR_FAST"
    case indoorReverb = "INDOOR_REVERB"
    case suppressed22Lr = "SUPPRESSED_22LR"

    public var id: Self { self }

    public var shortLabel: String {
        switch self {
        case .outdoorFast: "Outdoor"
        case .indoorReverb: "Indoor"
        case .suppressed22Lr: "Suppressed .22"
        }
    }
}

public enum ShotTimerOperatingModeOption: String, Equatable, Hashable, CaseIterable, Identifiable, Sendable {
    case liveFire = "LIVE_FIRE"
    case dryFire = "DRY_FIRE"

    public var id: Self { self }

    public var shortLabel: String {
        switch self {
        case .liveFire: "Live Fire"
        case .dryFire: "Dry Fire"
        }
    }
}

public enum ShotTimerTimingModeOption: String, Equatable, Hashable, CaseIterable, Identifiable, Sendable {
    case presetDefault = "PRESET_DEFAULT"
    case custom = "CUSTOM"

    public var id: Self { self }
}

public enum ShotTimerDrillOption: String, Equatable, Hashable, CaseIterable, Identifiable, Sendable {
    case freePractice = "FREE_PRACTICE"
    case billDrill = "BILL_DRILL"
    case elPresidente = "EL_PRESIDENTE"
    case mozambique = "MOZAMBIQUE"
    case fastDrill = "FAST_DRILL"
    case steelChallenge = "STEEL_CHALLENGE"
    case drawFirstShot = "DRAW_FIRST_SHOT"
    case custom = "CUSTOM"

    public var id: Self { self }

    public var localizationKey: String {
        switch self {
        case .freePractice: "drill_free_practice_name"
        case .billDrill: "drill_bill_drill_name"
        case .elPresidente: "drill_el_presidente_name"
        case .mozambique: "drill_mozambique_drill_name"
        case .fastDrill: "drill_fast_drill_name"
        case .steelChallenge: "drill_steel_challenge_name"
        case .drawFirstShot: "drill_draw_first_shot_name"
        case .custom: "drill_custom_drill_name"
        }
    }

    public var descLocalizationKey: String {
        switch self {
        case .freePractice: "drill_free_practice_desc"
        case .billDrill: "drill_bill_drill_desc"
        case .elPresidente: "drill_el_presidente_desc"
        case .mozambique: "drill_mozambique_drill_desc"
        case .fastDrill: "drill_fast_drill_desc"
        case .steelChallenge: "drill_steel_challenge_desc"
        case .drawFirstShot: "drill_draw_first_shot_desc"
        case .custom: "drill_custom_drill_desc"
        }
    }

    public var targetShots: Int? {
        switch self {
        case .freePractice, .steelChallenge, .custom: nil
        case .billDrill: 6
        case .elPresidente: 12
        case .mozambique: 3
        case .fastDrill: 6
        case .drawFirstShot: 1
        }
    }

    public var defaultParMs: Int64? {
        switch self {
        case .freePractice, .custom: nil
        case .billDrill: 3000
        case .elPresidente: 10000
        case .mozambique: 2500
        case .fastDrill: 5000
        case .steelChallenge: 3500
        case .drawFirstShot: 1500
        }
    }

    public var defaultStageTimeLimitMs: Int64? {
        self == .steelChallenge ? 30_000 : nil
    }
}

public struct ShotTimerShotRecordSnapshot: Equatable, Hashable, Identifiable, Sendable {
    public let id: String
    public let sessionId: String
    public let shotNumber: Int
    public let splitTimeMillis: Int64
    public let absoluteTimeMillis: Int64
    public let peakRms: Float
    public let isLate: Bool
    public let deltaToParMillis: Int64?

    public init(
        id: String = UUID().uuidString,
        sessionId: String = "",
        shotNumber: Int,
        splitTimeMillis: Int64,
        absoluteTimeMillis: Int64,
        peakRms: Float = 1.0,
        isLate: Bool = false,
        deltaToParMillis: Int64? = nil
    ) {
        self.id = id
        self.sessionId = sessionId
        self.shotNumber = shotNumber
        self.splitTimeMillis = splitTimeMillis
        self.absoluteTimeMillis = absoluteTimeMillis
        self.peakRms = peakRms
        self.isLate = isLate
        self.deltaToParMillis = deltaToParMillis
    }
}

public enum ShotTimerStageStateSnapshot: Equatable, Sendable {
    case idle
    case delay(remainingMs: Int64, totalDelayMs: Int64)
    case beep
    case recording(elapsedMillis: Int64, shotCount: Int, currentSplits: [ShotTimerShotRecordSnapshot])
    case stopped(
        totalTimeMillis: Int64,
        shotCount: Int,
        splits: [ShotTimerShotRecordSnapshot],
        isParExceeded: Bool,
        parTimeMillis: Int64?,
        stageTimeLimitMillis: Int64?,
        drillPreset: ShotTimerDrillOption,
        operatingMode: ShotTimerOperatingModeOption,
        rangeEnvironment: ShotTimerRangeEnv,
        sensitivityThreshold: Float,
        echoLockoutMs: Int
    )
}

public struct ShotTimerConfigSnapshot: Equatable, Sendable {
    public var delayMode: ShotTimerDelayOption
    public var sensitivityThreshold: Float
    public var echoLockoutMs: Int
    public var parTimeMillis: Int64?
    public var stageTimeLimitMillis: Int64?
    public var timingMode: ShotTimerTimingModeOption
    public var rangeEnvironment: ShotTimerRangeEnv
    public var operatingMode: ShotTimerOperatingModeOption
    public var drillPreset: ShotTimerDrillOption
    public var hasTimingConflict: Bool
    public var customRifleName: String?
    public var customCaliberName: String?

    public init(
        delayMode: ShotTimerDelayOption = .random1to3s,
        sensitivityThreshold: Float = 0.80,
        echoLockoutMs: Int = 100,
        parTimeMillis: Int64? = nil,
        stageTimeLimitMillis: Int64? = nil,
        timingMode: ShotTimerTimingModeOption = .presetDefault,
        rangeEnvironment: ShotTimerRangeEnv = .outdoorFast,
        operatingMode: ShotTimerOperatingModeOption = .liveFire,
        drillPreset: ShotTimerDrillOption = .freePractice,
        hasTimingConflict: Bool = false,
        customRifleName: String? = nil,
        customCaliberName: String? = nil
    ) {
        self.delayMode = delayMode
        self.sensitivityThreshold = sensitivityThreshold
        self.echoLockoutMs = echoLockoutMs
        self.parTimeMillis = parTimeMillis
        self.stageTimeLimitMillis = stageTimeLimitMillis
        self.timingMode = timingMode
        self.rangeEnvironment = rangeEnvironment
        self.operatingMode = operatingMode
        self.drillPreset = drillPreset
        self.hasTimingConflict = hasTimingConflict
        self.customRifleName = customRifleName
        self.customCaliberName = customCaliberName
    }

    public static let `default` = ShotTimerConfigSnapshot()
}

public struct ShotTimerSplitSummary: Equatable, Sendable {
    public let totalTimeMs: Int64
    public let firstShotMs: Int64
    public let avgSplitMs: Int64
    public let bestSplitMs: Int64
    public let worstSplitMs: Int64

    public init(
        totalTimeMs: Int64 = 0,
        firstShotMs: Int64 = 0,
        avgSplitMs: Int64 = 0,
        bestSplitMs: Int64 = 0,
        worstSplitMs: Int64 = 0
    ) {
        self.totalTimeMs = totalTimeMs
        self.firstShotMs = firstShotMs
        self.avgSplitMs = avgSplitMs
        self.bestSplitMs = bestSplitMs
        self.worstSplitMs = worstSplitMs
    }

    public static let zero = ShotTimerSplitSummary()
}

public struct ShotTimerSessionSnapshot: Equatable, Identifiable, Sendable {
    public let id: String
    public let title: String
    public let timestampEpochMillis: Int64
    public let totalTimeMillis: Int64
    public let shotCount: Int
    public let firstShotMillis: Int64
    public let averageSplitMillis: Int64
    public let bestSplitMillis: Int64
    public let worstSplitMillis: Int64
    public let parTimeMillis: Int64?
    public let sensitivityThreshold: Float
    public let echoLockoutMs: Int
    public let rangeEnvironment: ShotTimerRangeEnv
    public let operatingMode: ShotTimerOperatingModeOption
    public let drillPreset: ShotTimerDrillOption
    public let profileId: String?
    public let profileName: String?
    public let notes: String
    public let shots: [ShotTimerShotRecordSnapshot]
    public let stageTimeLimitMillis: Int64?

    public init(
        id: String,
        title: String,
        timestampEpochMillis: Int64,
        totalTimeMillis: Int64,
        shotCount: Int,
        firstShotMillis: Int64,
        averageSplitMillis: Int64,
        bestSplitMillis: Int64,
        worstSplitMillis: Int64,
        parTimeMillis: Int64? = nil,
        sensitivityThreshold: Float = 0.80,
        echoLockoutMs: Int = 100,
        rangeEnvironment: ShotTimerRangeEnv = .outdoorFast,
        operatingMode: ShotTimerOperatingModeOption = .liveFire,
        drillPreset: ShotTimerDrillOption = .freePractice,
        profileId: String? = nil,
        profileName: String? = nil,
        notes: String = "",
        shots: [ShotTimerShotRecordSnapshot] = [],
        stageTimeLimitMillis: Int64? = nil
    ) {
        self.id = id
        self.title = title
        self.timestampEpochMillis = timestampEpochMillis
        self.totalTimeMillis = totalTimeMillis
        self.shotCount = shotCount
        self.firstShotMillis = firstShotMillis
        self.averageSplitMillis = averageSplitMillis
        self.bestSplitMillis = bestSplitMillis
        self.worstSplitMillis = worstSplitMillis
        self.parTimeMillis = parTimeMillis
        self.sensitivityThreshold = sensitivityThreshold
        self.echoLockoutMs = echoLockoutMs
        self.rangeEnvironment = rangeEnvironment
        self.operatingMode = operatingMode
        self.drillPreset = drillPreset
        self.profileId = profileId
        self.profileName = profileName
        self.notes = notes
        self.shots = shots
        self.stageTimeLimitMillis = stageTimeLimitMillis
    }
}
