import Foundation

public struct MatchTargetEntrySnapshot: Equatable, Hashable, Identifiable, Sendable {
    public let id: String
    public let cardId: String
    public let label: String
    public let distanceMeters: Float
    public let inclinationDegrees: Float
    public let azimuthDegrees: Float
    public let windSpeedMps: Float?
    public let windDirectionClock: Float?
    public let targetWidthCm: Float
    public let targetHeightCm: Float
    public let targetShape: String
    public let sortOrder: Int

    public init(
        id: String,
        cardId: String,
        label: String,
        distanceMeters: Float,
        inclinationDegrees: Float = 0,
        azimuthDegrees: Float = 0,
        windSpeedMps: Float? = nil,
        windDirectionClock: Float? = nil,
        targetWidthCm: Float = 30,
        targetHeightCm: Float = 30,
        targetShape: String = "CIRCLE",
        sortOrder: Int = 0
    ) {
        self.id = id
        self.cardId = cardId
        self.label = label
        self.distanceMeters = distanceMeters
        self.inclinationDegrees = inclinationDegrees
        self.azimuthDegrees = azimuthDegrees
        self.windSpeedMps = windSpeedMps
        self.windDirectionClock = windDirectionClock
        self.targetWidthCm = targetWidthCm
        self.targetHeightCm = targetHeightCm
        self.targetShape = targetShape
        self.sortOrder = sortOrder
    }
}

public struct MatchTargetCardSnapshot: Equatable, Hashable, Identifiable, Sendable {
    public let id: String
    public let stageId: String
    public let profileId: String?
    public let cardName: String
    public let entries: [MatchTargetEntrySnapshot]

    public init(
        id: String,
        stageId: String,
        profileId: String? = nil,
        cardName: String = "DOPE Card",
        entries: [MatchTargetEntrySnapshot] = []
    ) {
        self.id = id
        self.stageId = stageId
        self.profileId = profileId
        self.cardName = cardName
        self.entries = entries
    }
}

public struct MatchStageSnapshot: Equatable, Hashable, Identifiable, Sendable {
    public let id: String
    public let sectorId: String
    public let name: String
    public let timeLimitSeconds: Int
    public let description: String
    public let sortOrder: Int
    public let cards: [MatchTargetCardSnapshot]

    public var totalTargetCount: Int {
        cards.reduce(0) { $0 + $1.entries.count }
    }

    public var allEntries: [MatchTargetEntrySnapshot] {
        cards.flatMap(\.entries)
    }

    public init(
        id: String,
        sectorId: String,
        name: String,
        timeLimitSeconds: Int = 90,
        description: String = "",
        sortOrder: Int = 0,
        cards: [MatchTargetCardSnapshot] = []
    ) {
        self.id = id
        self.sectorId = sectorId
        self.name = name
        self.timeLimitSeconds = timeLimitSeconds
        self.description = description
        self.sortOrder = sortOrder
        self.cards = cards
    }
}

public struct MatchSectorSnapshot: Equatable, Hashable, Identifiable, Sendable {
    public let id: String
    public let name: String
    public let sortOrder: Int
    public let stages: [MatchStageSnapshot]

    public init(
        id: String,
        name: String,
        sortOrder: Int = 0,
        stages: [MatchStageSnapshot] = []
    ) {
        self.id = id
        self.name = name
        self.sortOrder = sortOrder
        self.stages = stages
    }
}

public struct MatchWindParseResult: Equatable, Sendable {
    public let isValid: Bool
    public let canonicalMps: Float?
    public let formattedDisplay: String

    public init(isValid: Bool, canonicalMps: Float?, formattedDisplay: String) {
        self.isValid = isValid
        self.canonicalMps = canonicalMps
        self.formattedDisplay = formattedDisplay
    }
}

public struct MatchImportSummary: Equatable, Sendable {
    public let sectorId: String
    public let sectorName: String

    public init(sectorId: String, sectorName: String) {
        self.sectorId = sectorId
        self.sectorName = sectorName
    }
}

public struct MatchStageHandoffPayload: Equatable, Hashable, Sendable {
    public let stageName: String
    public let entries: [MatchTargetEntrySnapshot]

    public init(stageName: String, entries: [MatchTargetEntrySnapshot]) {
        self.stageName = stageName
        self.entries = entries
    }
}

public struct MatchOperationError: LocalizedError, Equatable, Sendable {
    public let message: String
    public var errorDescription: String? { message }

    public init(message: String) {
        self.message = message
    }
}

public struct SniperAtmosphereSnapshot: Equatable, Sendable {
    public var stationPressureHpa: Float
    public var temperatureCelsius: Float
    public var relativeHumidityPercent: Float
    public var densityAltitudeMeters: Float
    public var speedOfSoundMps: Float

    public init(
        stationPressureHpa: Float = 1013.25,
        temperatureCelsius: Float = 15.0,
        relativeHumidityPercent: Float = 50.0,
        densityAltitudeMeters: Float = 0.0,
        speedOfSoundMps: Float = 340.3
    ) {
        self.stationPressureHpa = stationPressureHpa
        self.temperatureCelsius = temperatureCelsius
        self.relativeHumidityPercent = relativeHumidityPercent
        self.densityAltitudeMeters = densityAltitudeMeters
        self.speedOfSoundMps = speedOfSoundMps
    }

    public static let seaLevel = SniperAtmosphereSnapshot()
}

public struct SniperWindInput: Equatable, Sendable {
    public var speedAverageMps: Float
    public var speedGustMps: Float
    public var directionClockHour: Float

    public init(
        speedAverageMps: Float = 4.47,
        speedGustMps: Float = 6.70,
        directionClockHour: Float = 3.0
    ) {
        self.speedAverageMps = speedAverageMps
        self.speedGustMps = speedGustMps
        self.directionClockHour = directionClockHour
    }
}

public struct SniperTargetRequest: Equatable, Sendable {
    public var distanceMeters: Float
    public var lookAngleDegrees: Float
    public var cantAngleDegrees: Float
    public var azimuthHeadingDegrees: Float
    public var targetSpeedMps: Float

    public init(
        distanceMeters: Float = 457.2,
        lookAngleDegrees: Float = 0,
        cantAngleDegrees: Float = 0,
        azimuthHeadingDegrees: Float = 90,
        targetSpeedMps: Float = 0
    ) {
        self.distanceMeters = distanceMeters
        self.lookAngleDegrees = lookAngleDegrees
        self.cantAngleDegrees = cantAngleDegrees
        self.azimuthHeadingDegrees = azimuthHeadingDegrees
        self.targetSpeedMps = targetSpeedMps
    }
}

public enum SniperTransonicState: String, Equatable, Hashable, Sendable {
    case supersonic
    case transonic
    case subsonic
}

public enum SniperVerticalDirection: String, Equatable, Hashable, Sendable {
    case up
    case down

    public var symbol: String { self == .up ? "U" : "D" }
}

public enum SniperHorizontalDirection: String, Equatable, Hashable, Sendable {
    case right
    case left

    public var symbol: String { self == .right ? "R" : "L" }
}

public enum SniperIlluminationMode: String, Equatable, Hashable, CaseIterable, Sendable {
    case off
    case red
    case green
}

public struct SniperSolutionSnapshot: Equatable, Sendable {
    public let elevationMil: Float
    public let elevationMoa: Float
    public let dialClicksElevation: Int
    public let linearDropCm: Float
    public let linearDropInches: Float
    public let windageMilAvg: Float
    public let windageMoaAvg: Float
    public let dialClicksWindageAvg: Int
    public let windageMilGust: Float
    public let windageMoaGust: Float
    public let dialClicksWindageGust: Int
    public let flightTimeSeconds: Float
    public let remainingVelocityMps: Float
    public let remainingVelocityFps: Float
    public let remainingVelocityMach: Float
    public let kineticEnergyJoules: Float
    public let kineticEnergyFtLbs: Float
    public let transonicState: SniperTransonicState
    public let spinDriftMil: Float
    public let coriolisHorizontalMil: Float
    public let aerodynamicJumpMil: Float
    public let movingTargetLeadMil: Float
    public let dialDirectionElevation: SniperVerticalDirection
    public let dialDirectionWindage: SniperHorizontalDirection
    public let isMilOptic: Bool
    public let maxOrdinateMeters: Float
    public let maxOrdinateInches: Float
    public let apexDistanceMeters: Float
    public let apexDistanceYards: Float
    public let dangerSpaceMeters: Float
    public let dangerSpaceYards: Float

    public init(
        elevationMil: Float = 0,
        elevationMoa: Float = 0,
        dialClicksElevation: Int = 0,
        linearDropCm: Float = 0,
        linearDropInches: Float = 0,
        windageMilAvg: Float = 0,
        windageMoaAvg: Float = 0,
        dialClicksWindageAvg: Int = 0,
        windageMilGust: Float = 0,
        windageMoaGust: Float = 0,
        dialClicksWindageGust: Int = 0,
        flightTimeSeconds: Float = 0,
        remainingVelocityMps: Float = 0,
        remainingVelocityFps: Float = 0,
        remainingVelocityMach: Float = 0,
        kineticEnergyJoules: Float = 0,
        kineticEnergyFtLbs: Float = 0,
        transonicState: SniperTransonicState = .supersonic,
        spinDriftMil: Float = 0,
        coriolisHorizontalMil: Float = 0,
        aerodynamicJumpMil: Float = 0,
        movingTargetLeadMil: Float = 0,
        dialDirectionElevation: SniperVerticalDirection = .up,
        dialDirectionWindage: SniperHorizontalDirection = .right,
        isMilOptic: Bool = true,
        maxOrdinateMeters: Float = 0,
        maxOrdinateInches: Float = 0,
        apexDistanceMeters: Float = 0,
        apexDistanceYards: Float = 0,
        dangerSpaceMeters: Float = 0,
        dangerSpaceYards: Float = 0
    ) {
        self.elevationMil = elevationMil
        self.elevationMoa = elevationMoa
        self.dialClicksElevation = dialClicksElevation
        self.linearDropCm = linearDropCm
        self.linearDropInches = linearDropInches
        self.windageMilAvg = windageMilAvg
        self.windageMoaAvg = windageMoaAvg
        self.dialClicksWindageAvg = dialClicksWindageAvg
        self.windageMilGust = windageMilGust
        self.windageMoaGust = windageMoaGust
        self.dialClicksWindageGust = dialClicksWindageGust
        self.flightTimeSeconds = flightTimeSeconds
        self.remainingVelocityMps = remainingVelocityMps
        self.remainingVelocityFps = remainingVelocityFps
        self.remainingVelocityMach = remainingVelocityMach
        self.kineticEnergyJoules = kineticEnergyJoules
        self.kineticEnergyFtLbs = kineticEnergyFtLbs
        self.transonicState = transonicState
        self.spinDriftMil = spinDriftMil
        self.coriolisHorizontalMil = coriolisHorizontalMil
        self.aerodynamicJumpMil = aerodynamicJumpMil
        self.movingTargetLeadMil = movingTargetLeadMil
        self.dialDirectionElevation = dialDirectionElevation
        self.dialDirectionWindage = dialDirectionWindage
        self.isMilOptic = isMilOptic
        self.maxOrdinateMeters = maxOrdinateMeters
        self.maxOrdinateInches = maxOrdinateInches
        self.apexDistanceMeters = apexDistanceMeters
        self.apexDistanceYards = apexDistanceYards
        self.dangerSpaceMeters = dangerSpaceMeters
        self.dangerSpaceYards = dangerSpaceYards
    }

    public static let empty = SniperSolutionSnapshot()
}

public enum ReticleElementSnapshot: Equatable, Hashable, Sendable {
    case line(startXMil: Float, startYMil: Float, endXMil: Float, endYMil: Float, strokeWidth: Float)
    case dot(xMil: Float, yMil: Float, radius: Float)
    case label(text: String, xMil: Float, yMil: Float, fontSize: Float)
}

public struct ReticleDefinitionSnapshot: Equatable, Identifiable, Sendable {
    public let id: String
    public let name: String
    public let isMoa: Bool
    public let elements: [ReticleElementSnapshot]

    public init(id: String, name: String, isMoa: Bool, elements: [ReticleElementSnapshot]) {
        self.id = id
        self.name = name
        self.isMoa = isMoa
        self.elements = elements
    }

    public static let defaultMilDot = ReticleDefinitionSnapshot(
        id: "mil_dot",
        name: "Standard Mil-Dot",
        isMoa: false,
        elements: [
            .line(startXMil: -10, startYMil: 0, endXMil: 10, endYMil: 0, strokeWidth: 1.2),
            .line(startXMil: 0, startYMil: -10, endXMil: 0, endYMil: 10, strokeWidth: 1.2),
            .dot(xMil: 1, yMil: 0, radius: 2.2),
            .dot(xMil: -1, yMil: 0, radius: 2.2),
            .dot(xMil: 0, yMil: 1, radius: 2.2),
            .dot(xMil: 0, yMil: -1, radius: 2.2),
        ]
    )
}

public enum WezSilhouetteOption: String, Equatable, Hashable, CaseIterable, Identifiable, Sendable {
    case ipscAZone = "IPSC_A_ZONE"
    case ipscFull = "IPSC_FULL"
    case natoEType = "NATO_E_TYPE"
    case gong12Inch = "GONG_12_INCH"
    case whitetailDeer = "WHITETAIL_DEER_VITALS"
    case elk = "ELK_VITALS"
    case coyote = "COYOTE_VITALS"

    public var id: Self { self }

    public var kotlinName: String { rawValue }

    public var localizationKey: String {
        switch self {
        case .ipscAZone: "wez_silhouette_ipsc_a"
        case .ipscFull: "wez_silhouette_ipsc_full"
        case .natoEType: "wez_silhouette_nato_e"
        case .gong12Inch: "wez_silhouette_gong_12"
        case .whitetailDeer: "wez_silhouette_whitetail"
        case .elk: "wez_silhouette_elk"
        case .coyote: "wez_silhouette_coyote"
        }
    }

    public var widthCm: Float {
        switch self {
        case .ipscAZone: 15.0
        case .ipscFull: 45.0
        case .natoEType: 50.0
        case .gong12Inch: 30.48
        case .whitetailDeer: 25.4
        case .elk: 38.1
        case .coyote: 15.24
        }
    }

    public var heightCm: Float {
        switch self {
        case .ipscAZone: 28.0
        case .ipscFull: 75.0
        case .natoEType: 100.0
        case .gong12Inch: 30.48
        case .whitetailDeer: 25.4
        case .elk: 38.1
        case .coyote: 15.24
        }
    }

    public var isCircular: Bool {
        switch self {
        case .ipscAZone, .ipscFull, .natoEType: false
        case .gong12Inch, .whitetailDeer, .elk, .coyote: true
        }
    }
}

public struct WezRequestParameters: Equatable, Sendable {
    public var silhouette: WezSilhouetteOption
    public var aspectAngleDegrees: Float
    public var mvSdFps: Float
    public var rangeErrorSdPercent: Float
    public var windSpeedSdMps: Float
    public var riflePrecisionMoa: Float
    public var cantErrorSdDegrees: Float
    public var bcSdPercent: Float
    public var aimingMethodIsDial: Bool

    public init(
        silhouette: WezSilhouetteOption = .ipscAZone,
        aspectAngleDegrees: Float = 0,
        mvSdFps: Float = 12,
        rangeErrorSdPercent: Float = 1.5,
        windSpeedSdMps: Float = 1.0,
        riflePrecisionMoa: Float = 0.75,
        cantErrorSdDegrees: Float = 0.5,
        bcSdPercent: Float = 1.0,
        aimingMethodIsDial: Bool = true
    ) {
        self.silhouette = silhouette
        self.aspectAngleDegrees = aspectAngleDegrees
        self.mvSdFps = mvSdFps
        self.rangeErrorSdPercent = rangeErrorSdPercent
        self.windSpeedSdMps = windSpeedSdMps
        self.riflePrecisionMoa = riflePrecisionMoa
        self.cantErrorSdDegrees = cantErrorSdDegrees
        self.bcSdPercent = bcSdPercent
        self.aimingMethodIsDial = aimingMethodIsDial
    }
}

public struct WezImpactPoint: Equatable, Identifiable, Sendable {
    public let index: Int
    public let xCm: Float
    public let yCm: Float
    public var id: Int { index }

    public init(index: Int, xCm: Float, yCm: Float) {
        self.index = index
        self.xCm = xCm
        self.yCm = yCm
    }
}

public struct WezEllipseSnapshot: Equatable, Sendable {
    public let semiMajorAxisCm: Float
    public let semiMinorAxisCm: Float
    public let tiltAngleDegrees: Float

    public init(semiMajorAxisCm: Float = 0, semiMinorAxisCm: Float = 0, tiltAngleDegrees: Float = 0) {
        self.semiMajorAxisCm = semiMajorAxisCm
        self.semiMinorAxisCm = semiMinorAxisCm
        self.tiltAngleDegrees = tiltAngleDegrees
    }
}

public struct WezSimulationSnapshot: Equatable, Sendable {
    public let totalRounds: Int
    public let hitsCount: Int
    public let hitProbabilityPercent: Float
    public let dangerSpaceMeters: Float
    public let primaryMissFactor: String
    public let wilsonDisplayText: String
    public let ellipse50: WezEllipseSnapshot
    public let ellipse90: WezEllipseSnapshot
    public let impacts: [WezImpactPoint]

    public init(
        totalRounds: Int = 1000,
        hitsCount: Int = 0,
        hitProbabilityPercent: Float = 0,
        dangerSpaceMeters: Float = 0,
        primaryMissFactor: String = "WIND",
        wilsonDisplayText: String = "0.0%",
        ellipse50: WezEllipseSnapshot = WezEllipseSnapshot(),
        ellipse90: WezEllipseSnapshot = WezEllipseSnapshot(),
        impacts: [WezImpactPoint] = []
    ) {
        self.totalRounds = totalRounds
        self.hitsCount = hitsCount
        self.hitProbabilityPercent = hitProbabilityPercent
        self.dangerSpaceMeters = dangerSpaceMeters
        self.primaryMissFactor = primaryMissFactor
        self.wilsonDisplayText = wilsonDisplayText
        self.ellipse50 = ellipse50
        self.ellipse90 = ellipse90
        self.impacts = impacts
    }
}

public struct TruingResultSnapshot: Equatable, Sendable {
    public let originalVelocityFps: Float
    public let truedVelocityFps: Float
    public let originalVelocityMps: Float
    public let truedVelocityMps: Float
    public let originalBc: Float
    public let truedBc: Float
    public let simulatedElevationMil: Float
    public let targetElevationMil: Float
    public let isConverged: Bool

    public init(
        originalVelocityFps: Float,
        truedVelocityFps: Float,
        originalVelocityMps: Float,
        truedVelocityMps: Float,
        originalBc: Float,
        truedBc: Float,
        simulatedElevationMil: Float,
        targetElevationMil: Float,
        isConverged: Bool
    ) {
        self.originalVelocityFps = originalVelocityFps
        self.truedVelocityFps = truedVelocityFps
        self.originalVelocityMps = originalVelocityMps
        self.truedVelocityMps = truedVelocityMps
        self.originalBc = originalBc
        self.truedBc = truedBc
        self.simulatedElevationMil = simulatedElevationMil
        self.targetElevationMil = targetElevationMil
        self.isConverged = isConverged
    }
}

public enum SniperWeatherErrorKind: String, Equatable, Hashable, Error, Sendable {
    case noInternet
    case timeout
    case serverError
    case unknown

    public var localizationKey: String {
        switch self {
        case .noInternet: "sniper_weather_error_no_connection"
        case .timeout: "sniper_weather_error_timeout"
        case .serverError, .unknown: "sniper_weather_error_generic"
        }
    }
}

public enum SniperDensityAltitudeErrorKind: String, Equatable, Hashable, Error, Sendable {
    case invalidInput
    case invalidHumidity
    case unsupportedCombination

    public var localizationKey: String {
        switch self {
        case .invalidInput: "sniper_da_error_invalid_input"
        case .invalidHumidity: "sniper_da_error_invalid_humidity"
        case .unsupportedCombination: "sniper_da_error_unsupported_combination"
        }
    }
}

public struct DeviceSensorReading: Equatable, Sendable {
    public let stationPressureHpa: Float?
    public let pitchInclineDegrees: Float
    public let rollCantDegrees: Float
    public let azimuthHeadingDegrees: Float
    public let isBarometerAvailable: Bool
    public let isOrientationAvailable: Bool

    public init(
        stationPressureHpa: Float? = nil,
        pitchInclineDegrees: Float = 0,
        rollCantDegrees: Float = 0,
        azimuthHeadingDegrees: Float = 0,
        isBarometerAvailable: Bool = false,
        isOrientationAvailable: Bool = false
    ) {
        self.stationPressureHpa = stationPressureHpa
        self.pitchInclineDegrees = pitchInclineDegrees
        self.rollCantDegrees = rollCantDegrees
        self.azimuthHeadingDegrees = azimuthHeadingDegrees
        self.isBarometerAvailable = isBarometerAvailable
        self.isOrientationAvailable = isOrientationAvailable
    }
}

public enum BleConnectionStatus: String, Equatable, Hashable, Sendable {
    case disconnected
    case scanning
    case connecting
    case connected
    case error
}

public struct BleDeviceInfo: Equatable, Hashable, Identifiable, Sendable {
    public let name: String
    public let address: String
    public let rssi: Int
    public var id: String { address }

    public init(name: String, address: String, rssi: Int) {
        self.name = name
        self.address = address
        self.rssi = rssi
    }
}

public struct BleReadingSnapshot: Equatable, Sendable {
    public let deviceName: String
    public let stationPressureHpa: Float?
    public let temperatureCelsius: Float?
    public let humidityPercent: Float?
    public let windSpeedMps: Float?
    public let targetRangeMeters: Float?

    public init(
        deviceName: String,
        stationPressureHpa: Float? = nil,
        temperatureCelsius: Float? = nil,
        humidityPercent: Float? = nil,
        windSpeedMps: Float? = nil,
        targetRangeMeters: Float? = nil
    ) {
        self.deviceName = deviceName
        self.stationPressureHpa = stationPressureHpa
        self.temperatureCelsius = temperatureCelsius
        self.humidityPercent = humidityPercent
        self.windSpeedMps = windSpeedMps
        self.targetRangeMeters = targetRangeMeters
    }
}
