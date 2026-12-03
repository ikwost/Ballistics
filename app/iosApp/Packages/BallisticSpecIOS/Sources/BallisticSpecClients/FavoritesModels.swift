import BallisticSpecDesignSystem
import Foundation

public enum BallisticGunType: String, Equatable, Hashable, CaseIterable, Identifiable, Sendable {
    case ar15 = "AR15"
    case ar10 = "AR10"
    case boltAction = "BOLT_ACTION"
    case ak47 = "AK47"
    case handgun = "HANDGUN"
    case handgunRmr = "HANDGUN_RMR"
    case pcc = "PCC"
    case rimfire = "RIMFIRE"
    case shotgunSlug = "SHOTGUN_SLUG"

    public var id: Self { self }

    public var kotlinName: String { rawValue }

    public var baseSightHeightInches: Float {
        switch self {
        case .ar15: 2.60
        case .ar10: 2.65
        case .boltAction: 1.50
        case .ak47: 1.90
        case .handgun: 0.80
        case .handgunRmr: 1.10
        case .pcc: 2.60
        case .rimfire: 1.50
        case .shotgunSlug: 1.40
        }
    }

    public var localizationKey: String {
        switch self {
        case .ar15: "gun_type_ar15"
        case .ar10: "gun_type_ar10"
        case .boltAction: "gun_type_bolt_action"
        case .ak47: "gun_type_ak47"
        case .handgun: "gun_type_handgun"
        case .handgunRmr: "gun_type_handgun_rmr"
        case .pcc: "gun_type_pcc"
        case .rimfire: "gun_type_rimfire"
        case .shotgunSlug: "gun_type_shotgun_slug"
        }
    }
}

public enum BallisticCaliber: String, Equatable, Hashable, CaseIterable, Identifiable, Sendable {
    case cal22Lr = "CAL_22LR"
    case cal223Rem = "CAL_223_REM"
    case cal300Blk = "CAL_300_BLK"
    case cal65Grendel = "CAL_65_GRENDEL"
    case cal65Creedmoor = "CAL_65_CREEDMOOR"
    case cal68Spc = "CAL_68_SPC"
    case cal762x39 = "CAL_762_39"
    case cal308Win = "CAL_308_WIN"
    case cal300WinMag = "CAL_300_WINMAG"
    case cal338Lapua = "CAL_338_LAPUA"
    case cal9mm = "CAL_9MM"
    case cal40Sw = "CAL_40_SW"
    case cal45Acp = "CAL_45ACP"
    case cal12GaSlug = "CAL_12GA_SLUG"

    public var id: Self { self }

    public var kotlinName: String { rawValue }

    public var displayName: String {
        switch self {
        case .cal22Lr: ".22 LR"
        case .cal223Rem: ".223 Rem / 5.56mm"
        case .cal300Blk: ".300 AAC Blackout"
        case .cal65Grendel: "6.5mm Grendel"
        case .cal65Creedmoor: "6.5mm Creedmoor"
        case .cal68Spc: "6.8mm SPC"
        case .cal762x39: "7.62x39mm"
        case .cal308Win: ".308 Win / 7.62mm NATO"
        case .cal300WinMag: ".300 Win Mag"
        case .cal338Lapua: ".338 Lapua Mag"
        case .cal9mm: "9mm Luger"
        case .cal40Sw: ".40 S&W"
        case .cal45Acp: ".45 ACP"
        case .cal12GaSlug: "12 Gauge Slug"
        }
    }

    public var defaultTwistInches: Float {
        switch self {
        case .cal22Lr: 16.0
        case .cal223Rem, .cal300Blk, .cal65Grendel, .cal65Creedmoor: 8.0
        case .cal68Spc, .cal308Win, .cal300WinMag, .cal338Lapua, .cal9mm: 10.0
        case .cal762x39: 9.45
        case .cal40Sw, .cal45Acp: 16.0
        case .cal12GaSlug: 28.0
        }
    }

    public var defaultBulletLengthInches: Float {
        switch self {
        case .cal22Lr: 0.48
        case .cal223Rem, .cal762x39: 0.85
        case .cal300Blk, .cal68Spc: 1.05
        case .cal65Grendel: 1.20
        case .cal65Creedmoor, .cal300WinMag: 1.35
        case .cal308Win: 1.25
        case .cal338Lapua: 1.65
        case .cal9mm: 0.55
        case .cal40Sw: 0.60
        case .cal45Acp: 0.65
        case .cal12GaSlug: 1.00
        }
    }
}

public enum BallisticTwistDirection: String, Equatable, Hashable, CaseIterable, Sendable {
    case rightHand = "RIGHT_HAND"
    case leftHand = "LEFT_HAND"

    public var kotlinName: String { rawValue }

    public var localizationKey: String {
        switch self {
        case .rightHand: "twist_right_hand"
        case .leftHand: "twist_left_hand"
        }
    }
}

public enum BallisticStabilityLevel: String, Equatable, Hashable, CaseIterable, Sendable {
    case optimal
    case marginal
    case unstable

    public var localizationKey: String {
        switch self {
        case .optimal: "stability_optimal"
        case .marginal: "stability_marginal"
        case .unstable: "stability_unstable"
        }
    }
}

public struct ProfileStabilityReadout: Equatable, Sendable {
    public let factor: Float?
    public let classification: BallisticStabilityLevel?

    public init(factor: Float?, classification: BallisticStabilityLevel?) {
        self.factor = factor
        self.classification = classification
    }

    public static let empty = ProfileStabilityReadout(factor: nil, classification: nil)
}

public struct ProfileVelocityToggleSnapshot: Equatable, Sendable {
    public let isVelocityMps: Bool
    public let velocityValue: String
    public let conversionFailed: Bool

    public init(isVelocityMps: Bool, velocityValue: String, conversionFailed: Bool) {
        self.isVelocityMps = isVelocityMps
        self.velocityValue = velocityValue
        self.conversionFailed = conversionFailed
    }
}

public struct ProfilePresetDefaultsSnapshot: Equatable, Sendable {
    public let caliber: BallisticCaliber
    public let turretIncrement: BallisticTurretIncrement?
    public let ammoPreset: BallisticAmmoPreset?
    public let velocityValue: String
    public let ballisticCoefficient: String
    public let bulletGrain: String
    public let barrelTwistInches: String
    public let bulletLengthInches: String
    public let stability: ProfileStabilityReadout

    public init(
        caliber: BallisticCaliber,
        turretIncrement: BallisticTurretIncrement?,
        ammoPreset: BallisticAmmoPreset?,
        velocityValue: String,
        ballisticCoefficient: String,
        bulletGrain: String,
        barrelTwistInches: String,
        bulletLengthInches: String,
        stability: ProfileStabilityReadout
    ) {
        self.caliber = caliber
        self.turretIncrement = turretIncrement
        self.ammoPreset = ammoPreset
        self.velocityValue = velocityValue
        self.ballisticCoefficient = ballisticCoefficient
        self.bulletGrain = bulletGrain
        self.barrelTwistInches = barrelTwistInches
        self.bulletLengthInches = bulletLengthInches
        self.stability = stability
    }
}

public enum ProfileSaveFailureKind: String, Equatable, Hashable, Error, Sendable {
    case emptyTitle
    case duplicateTitle
    case invalidVelocity
    case invalidBallisticCoefficient
    case invalidDistance
    case invalidZeroDistance
    case invalidGrain
    case notesTooLong
    case databaseError

    public func localizationKey(isMetricDistance: Bool, isMpsVelocity: Bool) -> String {
        switch self {
        case .emptyTitle: return "err_profile_name_empty"
        case .duplicateTitle: return "err_profile_name_exists"
        case .invalidVelocity: return isMpsVelocity ? "err_invalid_velocity_mps" : "err_invalid_velocity"
        case .invalidBallisticCoefficient: return "err_invalid_bc"
        case .invalidDistance: return isMetricDistance ? "err_invalid_distance_meters" : "err_invalid_distance"
        case .invalidZeroDistance: return isMetricDistance ? "err_invalid_zero_distance_meters" : "err_invalid_zero_distance_yards"
        case .invalidGrain: return "err_invalid_grain"
        case .notesTooLong: return "err_notes_too_long"
        case .databaseError: return "err_profile_save_failed"
        }
    }
}

public struct ShootingProfileSnapshot: Equatable, Identifiable, Sendable {
    public let id: String
    public let title: String
    public let rifleName: String
    public let gunType: BallisticGunType
    public let caliber: BallisticCaliber
    public let bulletGrain: String
    public let velocityValue: String
    public let velocityUnit: BallisticVelocityUnit
    public let ballisticCoefficient: Float
    public let distanceValue: Float
    public let zeroDistanceValue: Float
    public let distanceUnit: BallisticDistanceUnit
    public let scaleUnit: BallisticScaleUnit
    public let turretIncrement: BallisticTurretIncrement
    public let riserHeightInches: Float
    public let barrelTwistInches: Float
    public let bulletLengthInches: Float
    public let twistDirection: BallisticTwistDirection
    public let notes: String
    public let imageUri: String?
    public let isActive: Bool
    public let timestampEpochMillis: Int64

    public init(
        id: String,
        title: String,
        rifleName: String,
        gunType: BallisticGunType = .ar15,
        caliber: BallisticCaliber = .cal223Rem,
        bulletGrain: String = "62",
        velocityValue: String = "3051",
        velocityUnit: BallisticVelocityUnit = .feetPerSecond,
        ballisticCoefficient: Float = 0.304,
        distanceValue: Float = 100,
        zeroDistanceValue: Float = 100,
        distanceUnit: BallisticDistanceUnit = .yards,
        scaleUnit: BallisticScaleUnit = .inches,
        turretIncrement: BallisticTurretIncrement = .moaQuarter,
        riserHeightInches: Float = 0,
        barrelTwistInches: Float = 8.0,
        bulletLengthInches: Float = 0.85,
        twistDirection: BallisticTwistDirection = .rightHand,
        notes: String = "",
        imageUri: String? = nil,
        isActive: Bool = false,
        timestampEpochMillis: Int64 = 0
    ) {
        self.id = id
        self.title = title
        self.rifleName = rifleName
        self.gunType = gunType
        self.caliber = caliber
        self.bulletGrain = bulletGrain
        self.velocityValue = velocityValue
        self.velocityUnit = velocityUnit
        self.ballisticCoefficient = ballisticCoefficient
        self.distanceValue = distanceValue
        self.zeroDistanceValue = zeroDistanceValue
        self.distanceUnit = distanceUnit
        self.scaleUnit = scaleUnit
        self.turretIncrement = turretIncrement
        self.riserHeightInches = riserHeightInches
        self.barrelTwistInches = barrelTwistInches
        self.bulletLengthInches = bulletLengthInches
        self.twistDirection = twistDirection
        self.notes = notes
        self.imageUri = imageUri
        self.isActive = isActive
        self.timestampEpochMillis = timestampEpochMillis
    }
}

public struct ProfileDraftInput: Equatable, Sendable {
    public var id: String?
    public var title: String
    public var rifleName: String
    public var gunType: BallisticGunType
    public var caliber: BallisticCaliber
    public var bulletGrain: String
    public var velocityValue: String
    public var velocityUnit: BallisticVelocityUnit
    public var ballisticCoefficient: Float
    public var distanceValue: Float
    public var zeroDistanceValue: Float
    public var distanceUnit: BallisticDistanceUnit
    public var scaleUnit: BallisticScaleUnit
    public var turretIncrement: BallisticTurretIncrement
    public var riserHeightInches: Float
    public var barrelTwistInches: Float
    public var bulletLengthInches: Float
    public var twistDirection: BallisticTwistDirection
    public var notes: String
    public var imageUri: String?

    public init(
        id: String? = nil,
        title: String = "",
        rifleName: String = "",
        gunType: BallisticGunType = .ar15,
        caliber: BallisticCaliber = .cal223Rem,
        bulletGrain: String = "62",
        velocityValue: String = "3051",
        velocityUnit: BallisticVelocityUnit = .feetPerSecond,
        ballisticCoefficient: Float = 0.304,
        distanceValue: Float = 100,
        zeroDistanceValue: Float = 100,
        distanceUnit: BallisticDistanceUnit = .yards,
        scaleUnit: BallisticScaleUnit = .inches,
        turretIncrement: BallisticTurretIncrement = .moaQuarter,
        riserHeightInches: Float = 0,
        barrelTwistInches: Float = 8.0,
        bulletLengthInches: Float = 0.85,
        twistDirection: BallisticTwistDirection = .rightHand,
        notes: String = "",
        imageUri: String? = nil
    ) {
        self.id = id
        self.title = title
        self.rifleName = rifleName
        self.gunType = gunType
        self.caliber = caliber
        self.bulletGrain = bulletGrain
        self.velocityValue = velocityValue
        self.velocityUnit = velocityUnit
        self.ballisticCoefficient = ballisticCoefficient
        self.distanceValue = distanceValue
        self.zeroDistanceValue = zeroDistanceValue
        self.distanceUnit = distanceUnit
        self.scaleUnit = scaleUnit
        self.turretIncrement = turretIncrement
        self.riserHeightInches = riserHeightInches
        self.barrelTwistInches = barrelTwistInches
        self.bulletLengthInches = bulletLengthInches
        self.twistDirection = twistDirection
        self.notes = notes
        self.imageUri = imageUri
    }
}
