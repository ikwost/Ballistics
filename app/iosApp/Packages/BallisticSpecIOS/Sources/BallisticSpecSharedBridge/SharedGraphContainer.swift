import BallisticSpecClients
import BallisticSpecDesignSystem
import BallisticSpecLocalization
import ComposableArchitecture
import Foundation
import Shared
#if canImport(UIKit)
import UIKit
#endif

public final class SharedGraphContainer: @unchecked Sendable {
    public let graph: any IosAppGraph
    public let favoritesBridge: IosFavoritesBridge
    public let matchBridge: IosMatchBridge
    public let settingsBridge: IosSettingsBridge
    public let shotTimerBridge: IosShotTimerBridge
    public let sniperBridge: IosSniperBridge
    public let targetBridge: IosTargetBridge
    public let trajectoryBridge: IosTrajectoryBridge
    public let motionDriver: AppleMotionDriver?
    public let bluetoothDriver: AppleBluetoothDriver?
    public let scannerDriver: AppleDocumentScannerDriver?
    public let audioDriver: AppleAudioShotTimerDriver?

    private init(graph: any IosAppGraph) {
        self.graph = graph
        self.favoritesBridge = IosFavoritesBridge(graph: graph)
        self.matchBridge = IosMatchBridge(graph: graph)
        self.settingsBridge = IosSettingsBridge(graph: graph)
        self.shotTimerBridge = IosShotTimerBridge(graph: graph)
        self.sniperBridge = IosSniperBridge(graph: graph)
        self.targetBridge = IosTargetBridge(graph: graph)
        self.trajectoryBridge = IosTrajectoryBridge(graph: graph)
        self.motionDriver = IosHostBootstrap.shared.asCoreMotionRepository(graph: graph).map {
            AppleMotionDriver(repository: $0)
        }
        self.bluetoothDriver = IosHostBootstrap.shared.asCoreBluetoothRepository(graph: graph).map {
            AppleBluetoothDriver(repository: $0)
        }
        self.scannerDriver = IosHostBootstrap.shared.asVisionKitScannerEngine(graph: graph).map {
            AppleDocumentScannerDriver(engine: $0)
        }
        self.audioDriver = IosHostBootstrap.shared.asAvAudioShotTimerController(graph: graph).map {
            AppleAudioShotTimerDriver(controller: $0)
        }
    }

    public static func makeDefault() -> SharedGraphContainer {
        SharedGraphContainer(graph: IosHostBootstrap.shared.createDefaultGraph())
    }

    public static func makeForPaths(
        databasePath: String,
        userSettingsPath: String
    ) -> SharedGraphContainer {
        SharedGraphContainer(
            graph: IosHostBootstrap.shared.createGraphForPaths(
                databasePath: databasePath,
                userSettingsPath: userSettingsPath
            )
        )
    }

    public func close() async throws {
        motionDriver?.stop()
        sniperBridge.disconnectBle()
        audioDriver?.stopCapture()
        IosHostBootstrap.shared.asAvAudioShotTimerController(graph: graph)?.close()
        try await graph.close()
    }

    public func sampleMappedStringKeys() -> [AppStringKey] {
        settingsBridge.sampleStringKeys().map(Self.mapStringKey)
    }

    public static func mapThemeSettings(_ settings: UserSettings) -> AppThemeSettings {
        AppThemeSettings(
            themeMode: toSwiftThemeMode(settings.themeMode),
            nightVisionColor: toSwiftNightVisionColor(settings.nightVisionColor),
            languageCode: settings.language.code,
            startRoute: toSwiftStartRoute(settings.startScreen),
            keepScreenOn: settings.keepScreenOn
        )
    }

    public static func mapUserSettings(_ settings: UserSettings) -> UserSettingsSnapshot {
        UserSettingsSnapshot(
            themeMode: toSwiftThemeMode(settings.themeMode),
            nightVisionColor: toSwiftNightVisionColor(settings.nightVisionColor),
            languageCode: settings.language.code,
            keepScreenOn: settings.keepScreenOn,
            startRoute: toSwiftStartRoute(settings.startScreen),
            unitSystem: toSwiftMeasurementUnitSystem(settings.unitSystem),
            scaleUnit: toSwiftScaleUnit(settings.scaleUnit),
            distanceUnit: toSwiftDistanceUnit(settings.distanceUnit),
            turretIncrement: toSwiftTurretIncrement(settings.turretIncrement),
            velocityUnit: toSwiftVelocityUnit(settings.velocityUnit),
            bulletWeightUnit: toSwiftBulletWeightUnit(settings.bulletWeightUnit),
            temperatureUnit: toSwiftTemperatureUnit(settings.temperatureUnit),
            pressureUnit: toSwiftPressureUnit(settings.pressureUnit),
            altitudeUnit: toSwiftAltitudeUnit(settings.altitudeUnit),
            windSpeedUnit: toSwiftWindSpeedUnit(settings.windSpeedUnit),
            energyUnit: toSwiftEnergyUnit(settings.energyUnit),
            bulletDimensionUnit: toSwiftBulletDimensionUnit(settings.bulletDimensionUnit),
            hideInlineMetricButtons: settings.hideInlineMetricButtons,
            showImpactNumbersOnCanvas: settings.showImpactNumbersOnCanvas,
            hapticFeedbackEnabled: settings.hapticFeedbackEnabled,
            autoMagnifierEnabled: settings.autoMagnifierEnabled,
            highVisRangeHudEnabled: settings.highVisRangeHudEnabled
        )
    }

    public static func mapLanguageOption(_ option: IosLanguageOption) -> LanguageOption {
        LanguageOption(
            code: option.code,
            displayName: option.displayName,
            nativeName: option.nativeName,
            isSystem: option.isSystem
        )
    }

    public static func makeTrajectoryBuilder(
        _ request: BallisticCalculationRequest
    ) -> IosTrajectoryRequestBuilder {
        let builder = IosTrajectoryRequestBuilder(
            ammoPresetName: request.ammoPreset.kotlinName,
            zeroDistance: request.zeroDistance,
            muzzleVelocityMps: request.muzzleVelocityMps,
            ballisticCoefficientG1: request.ballisticCoefficientG1,
            sightHeightInches: request.sightHeightInches,
            riserHeightInches: request.riserHeightInches,
            bulletWeightGrains: request.bulletWeightGrains,
            unitSystem: toKotlinMeasurementUnitSystem(request.unitSystem)
        )
        for distance in request.customDistances {
            _ = builder.addCustomDistance(distance: distance)
        }
        for item in request.overrides {
            _ = builder.addOverride(profileOverride: toKotlinProfileOverride(item))
        }
        return builder
    }

    public static func mapTrajectoryParamsSnapshot(
        _ snapshot: IosTrajectoryParamsSnapshot,
        overrides: Set<BallisticProfileOverride> = []
    ) -> BallisticCalculationRequest {
        var customDistances: [Float] = []
        let count = Int(snapshot.customDistancesCount)
        customDistances.reserveCapacity(count)
        for index in 0..<count {
            customDistances.append(snapshot.customDistanceAt(index: Int32(index)))
        }
        let preset = BallisticAmmoPreset(rawValue: snapshot.ammoPresetName) ?? .nato556M855
        return BallisticCalculationRequest(
            ammoPreset: preset,
            zeroDistance: snapshot.zeroDistance,
            muzzleVelocityMps: snapshot.muzzleVelocityMps,
            ballisticCoefficientG1: snapshot.ballisticCoefficientG1,
            sightHeightInches: snapshot.sightHeightInches,
            riserHeightInches: snapshot.riserHeightInches,
            bulletWeightGrains: snapshot.bulletWeightGrains,
            unitSystem: toSwiftMeasurementUnitSystem(snapshot.unitSystem),
            customDistances: customDistances,
            overrides: overrides
        )
    }

    public static func mapTrajectoryOutcome(
        _ outcome: IosTrajectoryOutcome,
        overrides: Set<BallisticProfileOverride>
    ) throws -> BallisticTrajectorySnapshot {
        switch onEnum(of: outcome) {
        case let .success(success):
            let points = success.points.map { point in
                TrajectoryPointSnapshot(
                    distance: point.distance,
                    deviationCm: point.deviationCm,
                    deviationInches: point.deviationInches,
                    elevationMOA: point.elevationMOA,
                    elevationMIL: point.elevationMIL,
                    turretClicksQuarterMOA: Int(point.turretClicksQuarterMOA),
                    turretClicksTenthMIL: Int(point.turretClicksTenthMIL),
                    remainingVelocityMps: point.remainingVelocityMps,
                    remainingVelocityFps: point.remainingVelocityFps,
                    energyJoules: point.energyJoules,
                    flightTimeMs: point.flightTimeMs,
                    isZeroDistance: point.isZeroDistance,
                    isCustomDistance: point.isCustomDistance,
                    windageMOA: point.windageMOA,
                    windageMIL: point.windageMIL,
                    windageGustMOA: point.windageGustMOA,
                    windageGustMIL: point.windageGustMIL,
                    leadMOA: point.leadMOA,
                    leadMIL: point.leadMIL,
                    dropInches: point.dropInches,
                    dropCm: point.dropCm,
                    machNumber: point.machNumber,
                    hitProbabilityPercent: point.hitProbabilityPercent,
                    dangerSpaceYards: point.dangerSpaceYards,
                    dangerSpaceMeters: point.dangerSpaceMeters,
                    maxOrdinateInches: point.maxOrdinateInches,
                    maxOrdinateCm: point.maxOrdinateCm
                )
            }
            let dense = success.denseCurvePoints.map { point in
                DenseTrajectoryPointSnapshot(
                    distance: point.distance,
                    deviationCm: point.deviationCm,
                    deviationInches: point.deviationInches,
                    remainingVelocityMps: point.remainingVelocityMps,
                    remainingVelocityFps: point.remainingVelocityFps,
                    flightTimeMs: point.flightTimeMs,
                    elevationMOA: point.elevationMOA,
                    elevationMIL: point.elevationMIL
                )
            }
            return BallisticTrajectorySnapshot(
                effectiveRequest: mapTrajectoryParamsSnapshot(success.effectiveParams, overrides: overrides),
                points: points,
                denseCurvePoints: dense,
                nearZeroDistance: success.hasNearZero ? success.nearZeroDistance : nil,
                farZeroDistance: success.farZeroDistance,
                apexDistance: success.apexDistance,
                apexHeightDeviation: success.apexHeightDeviation,
                defaultCsv: success.defaultCsv
            )
        case let .failure(failure):
            throw toSwiftBallisticError(failure.error)
        }
    }

    public static func mapStringKey(_ key: StringKey) -> AppStringKey {
        switch onEnum(of: key) {
        case .settingsTitle:
            return .settingsTitle
        case .settingsLoadFailed:
            return .settingsLoadFailed
        case .settingsSaveFailed:
            return .settingsSaveFailed
        }
    }

    public static func toSwiftBallisticError(_ error: BallisticError) -> BallisticCalculationError {
        switch onEnum(of: error) {
        case .referencePointsMissing: return .referencePointsMissing
        case .invalidPixelsPerInch: return .invalidPixelsPerInch
        case .zeroImpactsProvided: return .zeroImpactsProvided
        case .calculationFailed: return .calculationFailed
        }
    }

    public static func toSwiftUnitSyncError(_ error: UnitSynchronizationError) -> UnitSyncErrorKind {
        switch error {
        case .readFailed: return .readFailed
        case .invalidVelocityConversion: return .invalidVelocityConversion
        case .calibrationUpdateFailed: return .calibrationUpdateFailed
        case .profileWriteFailed: return .profileWriteFailed
        case .settingsWriteFailed: return .settingsWriteFailed
        }
    }

    public static func toSwiftThemeMode(_ mode: ThemeMode) -> BallisticThemeMode {
        switch mode {
        case .system: return .system
        case .light: return .light
        case .dark: return .dark
        case .nightVision: return .nightVision
        }
    }

    public static func toKotlinThemeMode(_ mode: BallisticThemeMode) -> ThemeMode {
        switch mode {
        case .system: return .system
        case .light: return .light
        case .dark: return .dark
        case .nightVision: return .nightVision
        }
    }

    public static func toSwiftNightVisionColor(_ color: NightVisionColor) -> BallisticNightVisionColor {
        switch color {
        case .red: return .red
        case .crimson: return .crimson
        case .coral: return .coral
        case .orange: return .orange
        case .tangerine: return .tangerine
        case .amber: return .amber
        case .gold: return .gold
        case .yellow: return .yellow
        case .chartreuse: return .chartreuse
        case .lime: return .lime
        case .green: return .green
        case .emerald: return .emerald
        case .teal: return .teal
        case .cyan: return .cyan
        case .sky: return .sky
        case .blue: return .blue
        case .indigo: return .indigo
        case .violet: return .violet
        case .magenta: return .magenta
        case .rose: return .rose
        case .warmWhite: return .warmWhite
        case .whitePhosphor: return .whitePhosphor
        }
    }

    public static func toKotlinNightVisionColor(_ color: BallisticNightVisionColor) -> NightVisionColor {
        switch color {
        case .red: return .red
        case .crimson: return .crimson
        case .coral: return .coral
        case .orange: return .orange
        case .tangerine: return .tangerine
        case .amber: return .amber
        case .gold: return .gold
        case .yellow: return .yellow
        case .chartreuse: return .chartreuse
        case .lime: return .lime
        case .green: return .green
        case .emerald: return .emerald
        case .teal: return .teal
        case .cyan: return .cyan
        case .sky: return .sky
        case .blue: return .blue
        case .indigo: return .indigo
        case .violet: return .violet
        case .magenta: return .magenta
        case .rose: return .rose
        case .warmWhite: return .warmWhite
        case .whitePhosphor: return .whitePhosphor
        }
    }

    public static func toSwiftStartRoute(_ screen: AppStartScreen) -> AppStartRoute {
        switch screen {
        case .targetAnalysis: return .targetAnalysis
        case .ballisticTable: return .ballisticTable
        case .shotTimer: return .shotTimer
        case .hitFactor: return .hitFactor
        case .sniperMode: return .sniperMode
        case .matchManagement: return .matchManagement
        case .favorites: return .favorites
        }
    }

    public static func toKotlinStartScreen(_ route: AppStartRoute) -> AppStartScreen {
        switch route {
        case .targetAnalysis: return .targetAnalysis
        case .ballisticTable: return .ballisticTable
        case .shotTimer: return .shotTimer
        case .hitFactor: return .hitFactor
        case .sniperMode: return .sniperMode
        case .matchManagement: return .matchManagement
        case .favorites: return .favorites
        }
    }

    public static func toSwiftMeasurementUnitSystem(_ unit: MeasurementUnitSystem) -> BallisticMeasurementUnitSystem {
        switch unit {
        case .imperial: return .imperial
        case .metric: return .metric
        }
    }

    public static func toKotlinMeasurementUnitSystem(_ unit: BallisticMeasurementUnitSystem) -> MeasurementUnitSystem {
        switch unit {
        case .imperial: return .imperial
        case .metric: return .metric
        }
    }

    public static func toSwiftScaleUnit(_ unit: MeasurementUnit) -> BallisticScaleUnit {
        switch unit {
        case .inches: return .inches
        case .centimeters: return .centimeters
        }
    }

    public static func toKotlinScaleUnit(_ unit: BallisticScaleUnit) -> MeasurementUnit {
        switch unit {
        case .inches: return .inches
        case .centimeters: return .centimeters
        }
    }

    public static func toSwiftDistanceUnit(_ unit: DistanceUnit) -> BallisticDistanceUnit {
        switch unit {
        case .yards: return .yards
        case .meters: return .meters
        }
    }

    public static func toKotlinDistanceUnit(_ unit: BallisticDistanceUnit) -> DistanceUnit {
        switch unit {
        case .yards: return .yards
        case .meters: return .meters
        }
    }

    public static func toSwiftTurretIncrement(_ increment: TurretIncrement) -> BallisticTurretIncrement {
        switch increment {
        case .moaQuarter: return .moaQuarter
        case .moaHalf: return .moaHalf
        case .moaEighth: return .moaEighth
        case .milTenth: return .milTenth
        case .milHalfTenth: return .milHalfTenth
        }
    }

    public static func toKotlinTurretIncrement(_ increment: BallisticTurretIncrement) -> TurretIncrement {
        switch increment {
        case .moaQuarter: return .moaQuarter
        case .moaHalf: return .moaHalf
        case .moaEighth: return .moaEighth
        case .milTenth: return .milTenth
        case .milHalfTenth: return .milHalfTenth
        }
    }

    public static func toSwiftVelocityUnit(_ unit: VelocityUnit) -> BallisticVelocityUnit {
        switch unit {
        case .feetPerSecond: return .feetPerSecond
        case .metersPerSecond: return .metersPerSecond
        }
    }

    public static func toKotlinVelocityUnit(_ unit: BallisticVelocityUnit) -> VelocityUnit {
        switch unit {
        case .feetPerSecond: return .feetPerSecond
        case .metersPerSecond: return .metersPerSecond
        }
    }

    public static func toSwiftBulletWeightUnit(_ unit: BulletWeightUnit) -> BallisticBulletWeightUnit {
        switch unit {
        case .grains: return .grains
        case .grams: return .grams
        }
    }

    public static func toKotlinBulletWeightUnit(_ unit: BallisticBulletWeightUnit) -> BulletWeightUnit {
        switch unit {
        case .grains: return .grains
        case .grams: return .grams
        }
    }

    public static func toSwiftTemperatureUnit(_ unit: TemperatureUnit) -> BallisticTemperatureUnit {
        switch unit {
        case .fahrenheit: return .fahrenheit
        case .celsius: return .celsius
        }
    }

    public static func toKotlinTemperatureUnit(_ unit: BallisticTemperatureUnit) -> TemperatureUnit {
        switch unit {
        case .fahrenheit: return .fahrenheit
        case .celsius: return .celsius
        }
    }

    public static func toSwiftPressureUnit(_ unit: PressureUnit) -> BallisticPressureUnit {
        switch unit {
        case .inchesOfMercury: return .inHg
        case .hectopascals: return .hPa
        case .millimetersOfMercury: return .mmHg
        case .poundsPerSquareInch: return .psi
        }
    }

    public static func toKotlinPressureUnit(_ unit: BallisticPressureUnit) -> PressureUnit {
        switch unit {
        case .inHg: return .inchesOfMercury
        case .hPa: return .hectopascals
        case .mmHg: return .millimetersOfMercury
        case .psi: return .poundsPerSquareInch
        }
    }

    public static func toSwiftAltitudeUnit(_ unit: AltitudeUnit) -> BallisticAltitudeUnit {
        switch unit {
        case .feet: return .feet
        case .meters: return .meters
        }
    }

    public static func toKotlinAltitudeUnit(_ unit: BallisticAltitudeUnit) -> AltitudeUnit {
        switch unit {
        case .feet: return .feet
        case .meters: return .meters
        }
    }

    public static func toSwiftWindSpeedUnit(_ unit: WindSpeedUnit) -> BallisticWindSpeedUnit {
        switch unit {
        case .milesPerHour: return .mph
        case .metersPerSecond: return .mps
        case .knots: return .knots
        case .kilometersPerHour: return .kmh
        }
    }

    public static func toKotlinWindSpeedUnit(_ unit: BallisticWindSpeedUnit) -> WindSpeedUnit {
        switch unit {
        case .mph: return .milesPerHour
        case .mps: return .metersPerSecond
        case .knots: return .knots
        case .kmh: return .kilometersPerHour
        }
    }

    public static func toSwiftEnergyUnit(_ unit: EnergyUnit) -> BallisticEnergyUnit {
        switch unit {
        case .footPounds: return .footPounds
        case .joules: return .joules
        }
    }

    public static func toKotlinEnergyUnit(_ unit: BallisticEnergyUnit) -> EnergyUnit {
        switch unit {
        case .footPounds: return .footPounds
        case .joules: return .joules
        }
    }

    public static func toSwiftBulletDimensionUnit(_ unit: BulletDimensionUnit) -> BallisticBulletDimensionUnit {
        switch unit {
        case .inches: return .inches
        case .millimeters: return .millimeters
        }
    }

    public static func toKotlinBulletDimensionUnit(_ unit: BallisticBulletDimensionUnit) -> BulletDimensionUnit {
        switch unit {
        case .inches: return .inches
        case .millimeters: return .millimeters
        }
    }

    public static func toKotlinProfileOverride(_ item: BallisticProfileOverride) -> ProfileOverride {
        switch item {
        case .ammoPreset: return .ammoPreset
        case .zeroDistance: return .zeroDistance
        case .muzzleVelocity: return .muzzleVelocity
        case .ballisticCoefficient: return .ballisticCoefficient
        case .sightHeight: return .sightHeight
        case .riserHeight: return .riserHeight
        case .unitSystem: return .unitSystem
        }
    }

    public static func mapShootingProfile(_ profile: ShootingProfile) -> ShootingProfileSnapshot {
        ShootingProfileSnapshot(
            id: profile.id,
            title: profile.title,
            rifleName: profile.rifleName,
            gunType: BallisticGunType(rawValue: profile.gunTypeName) ?? .ar15,
            caliber: BallisticCaliber(rawValue: profile.caliberName) ?? .cal223Rem,
            bulletGrain: profile.bulletGrain,
            velocityValue: profile.velocityFps,
            velocityUnit: profile.velocityUnitName == "METERS_PER_SECOND" ? .metersPerSecond : .feetPerSecond,
            ballisticCoefficient: profile.ballisticCoefficient,
            distanceValue: profile.distanceYards,
            zeroDistanceValue: profile.zeroDistanceYards,
            distanceUnit: profile.distanceUnitName == "METERS" ? .meters : .yards,
            scaleUnit: profile.unitSymbol.lowercased() == "cm" ? .centimeters : .inches,
            turretIncrement: toSwiftTurretIncrementName(profile.turretIncrementName),
            riserHeightInches: profile.riserHeightInches,
            barrelTwistInches: profile.barrelTwistInches,
            bulletLengthInches: profile.bulletLengthInches,
            twistDirection: profile.twistDirectionName == "LEFT_HAND" ? .leftHand : .rightHand,
            notes: profile.notes,
            imageUri: profile.imageUri,
            isActive: profile.isActive,
            timestampEpochMillis: profile.timestampEpochMillis
        )
    }

    public static func toSwiftTurretIncrementName(_ name: String) -> BallisticTurretIncrement {
        switch name.uppercased() {
        case "MOA_HALF": return .moaHalf
        case "MOA_EIGHTH": return .moaEighth
        case "MIL_TENTH": return .milTenth
        case "MIL_HALF_TENTH": return .milHalfTenth
        default: return .moaQuarter
        }
    }

    public static func toKotlinTurretIncrementName(_ increment: BallisticTurretIncrement) -> String {
        switch increment {
        case .moaQuarter: return "MOA_QUARTER"
        case .moaHalf: return "MOA_HALF"
        case .moaEighth: return "MOA_EIGHTH"
        case .milTenth: return "MIL_TENTH"
        case .milHalfTenth: return "MIL_HALF_TENTH"
        }
    }

    public static func mapStabilityReadout(_ readout: IosStabilityReadout) -> ProfileStabilityReadout {
        guard readout.hasValue else { return .empty }
        let level: BallisticStabilityLevel?
        switch readout.classification {
        case .optimal: level = .optimal
        case .marginal: level = .marginal
        case .unstable: level = .unstable
        case nil: level = nil
        }
        return ProfileStabilityReadout(factor: readout.factor, classification: level)
    }

    public static func mapPresetDefaults(_ defaults: IosProfilePresetDefaults) -> ProfilePresetDefaultsSnapshot {
        ProfilePresetDefaultsSnapshot(
            caliber: BallisticCaliber(rawValue: defaults.caliberName) ?? .cal223Rem,
            turretIncrement: defaults.turretIncrementName.map(toSwiftTurretIncrementName),
            ammoPreset: defaults.ammoPresetName.flatMap(BallisticAmmoPreset.init(rawValue:)),
            velocityValue: defaults.velocityValue,
            ballisticCoefficient: defaults.ballisticCoefficient,
            bulletGrain: defaults.bulletGrain,
            barrelTwistInches: defaults.barrelTwistInches,
            bulletLengthInches: defaults.bulletLengthInches,
            stability: mapStabilityReadout(defaults.stability)
        )
    }

    public static func toSwiftProfileSaveError(_ error: ProfileSaveError) -> ProfileSaveFailureKind {
        switch onEnum(of: error) {
        case .emptyTitle: return .emptyTitle
        case .duplicateTitle: return .duplicateTitle
        case .invalidVelocity: return .invalidVelocity
        case .invalidBallisticCoefficient: return .invalidBallisticCoefficient
        case .invalidDistance: return .invalidDistance
        case .invalidZeroDistance: return .invalidZeroDistance
        case .invalidGrain: return .invalidGrain
        case .notesTooLong: return .notesTooLong
        case .databaseError: return .databaseError
        }
    }

    public static func makeProfileDraftInput(_ draft: ProfileDraftInput) -> IosProfileDraftInput {
        IosProfileDraftInput(
            id: draft.id,
            title: draft.title,
            rifleName: draft.rifleName,
            gunTypeName: draft.gunType.kotlinName,
            caliberName: draft.caliber.kotlinName,
            bulletGrain: draft.bulletGrain,
            velocityFps: draft.velocityValue,
            velocityUnitName: draft.velocityUnit == .metersPerSecond ? "METERS_PER_SECOND" : "FEET_PER_SECOND",
            ballisticCoefficient: draft.ballisticCoefficient,
            distanceYards: draft.distanceValue,
            zeroDistanceYards: draft.zeroDistanceValue,
            distanceUnitName: draft.distanceUnit == .meters ? "METERS" : "YARDS",
            unitSymbol: draft.scaleUnit.symbol,
            turretIncrementName: toKotlinTurretIncrementName(draft.turretIncrement),
            riserHeightInches: draft.riserHeightInches,
            barrelTwistInches: draft.barrelTwistInches,
            bulletLengthInches: draft.bulletLengthInches,
            twistDirectionName: draft.twistDirection.kotlinName,
            notes: draft.notes,
            imageUri: draft.imageUri
        )
    }

    public static func mapSectorWithStages(
        _ item: SectorWithStages,
        matchBridge: IosMatchBridge
    ) -> MatchSectorSnapshot {
        MatchSectorSnapshot(
            id: item.sector.id,
            name: item.sector.name,
            sortOrder: Int(item.sector.sortOrder),
            stages: item.stages.map { swc in
                MatchStageSnapshot(
                    id: swc.stage.id,
                    sectorId: swc.stage.sectorId,
                    name: swc.stage.name,
                    timeLimitSeconds: Int(swc.stage.timeLimitSeconds),
                    description: matchBridge.stageDescription(stage: swc.stage),
                    sortOrder: Int(swc.stage.sortOrder),
                    cards: swc.cards.map { cwe in
                        MatchTargetCardSnapshot(
                            id: cwe.card.id,
                            stageId: cwe.card.stageId,
                            profileId: cwe.card.profileId,
                            cardName: cwe.card.cardName,
                            entries: cwe.entries.map { entry in
                                MatchTargetEntrySnapshot(
                                    id: entry.id,
                                    cardId: entry.cardId,
                                    label: entry.label,
                                    distanceMeters: entry.distanceMeters,
                                    inclinationDegrees: entry.inclinationDegrees,
                                    azimuthDegrees: entry.azimuthDegrees,
                                    windSpeedMps: entry.windSpeedMps?.floatValue,
                                    windDirectionClock: entry.windDirectionClock?.floatValue,
                                    targetWidthCm: entry.targetWidthCm,
                                    targetHeightCm: entry.targetHeightCm,
                                    targetShape: entry.targetShape,
                                    sortOrder: Int(entry.sortOrder)
                                )
                            }
                        )
                    }
                )
            }
        )
    }

    public static func mapReticleDefinition(_ def: ReticleDefinition) -> ReticleDefinitionSnapshot {
        let isMoa: Bool
        switch def.unit {
        case .moa, .clicksMoa: isMoa = true
        case .mil, .clicksMil: isMoa = false
        }
        let elements: [ReticleElementSnapshot] = def.elements.map { elem in
            switch onEnum(of: elem) {
            case let .line(line):
                return .line(
                    startXMil: line.startXMil,
                    startYMil: line.startYMil,
                    endXMil: line.endXMil,
                    endYMil: line.endYMil,
                    strokeWidth: line.strokeWidthDp
                )
            case let .dot(dot):
                return .dot(
                    xMil: dot.xMil,
                    yMil: dot.yMil,
                    radius: dot.radiusDp
                )
            case let .label(lbl):
                return .label(
                    text: lbl.text,
                    xMil: lbl.xMil,
                    yMil: lbl.yMil,
                    fontSize: lbl.fontSizeSp
                )
            }
        }
        return ReticleDefinitionSnapshot(
            id: def.id,
            name: def.name,
            isMoa: isMoa,
            elements: elements
        )
    }

    public static func mapSniperSolution(_ sol: SniperFiringSolution) -> SniperSolutionSnapshot {
        let transonic: SniperTransonicState
        switch sol.transonicState {
        case .supersonic: transonic = .supersonic
        case .transonic: transonic = .transonic
        case .subsonic: transonic = .subsonic
        }
        let elevDir: SniperVerticalDirection = sol.dialDirectionElevation == .up ? .up : .down
        let windDir: SniperHorizontalDirection = sol.dialDirectionWindage == .right ? .right : .left
        return SniperSolutionSnapshot(
            elevationMil: sol.elevationMil,
            elevationMoa: sol.elevationMoa,
            dialClicksElevation: Int(sol.dialClicksElevation),
            linearDropCm: sol.linearDropCm,
            linearDropInches: sol.linearDropInches,
            windageMilAvg: sol.windageMilAvg,
            windageMoaAvg: sol.windageMoaAvg,
            dialClicksWindageAvg: Int(sol.dialClicksWindageAvg),
            windageMilGust: sol.windageMilGust,
            windageMoaGust: sol.windageMoaGust,
            dialClicksWindageGust: Int(sol.dialClicksWindageGust),
            flightTimeSeconds: sol.flightTimeSeconds,
            remainingVelocityMps: sol.remainingVelocityMps,
            remainingVelocityFps: sol.remainingVelocityFps,
            remainingVelocityMach: sol.remainingVelocityMach,
            kineticEnergyJoules: sol.kineticEnergyJoules,
            kineticEnergyFtLbs: sol.kineticEnergyFtLbs,
            transonicState: transonic,
            spinDriftMil: sol.spinDriftMil,
            coriolisHorizontalMil: sol.coriolisHorizontalMil,
            aerodynamicJumpMil: sol.aerodynamicJumpMil,
            movingTargetLeadMil: sol.movingTargetLeadMil,
            dialDirectionElevation: elevDir,
            dialDirectionWindage: windDir,
            isMilOptic: sol.isMilOptic,
            maxOrdinateMeters: sol.maxOrdinateMeters,
            maxOrdinateInches: sol.maxOrdinateInches,
            apexDistanceMeters: sol.apexDistanceMeters,
            apexDistanceYards: sol.apexDistanceYards,
            dangerSpaceMeters: sol.dangerSpaceMeters,
            dangerSpaceYards: sol.dangerSpaceYards
        )
    }

    public static func mapWezOutcome(_ outcome: IosWezOutcome) -> WezSimulationSnapshot {
        let count = max(0, Int(outcome.impactCount))
        var impacts: [WezImpactPoint] = []
        impacts.reserveCapacity(count)
        for index in 0..<count {
            let idx = Int32(index)
            impacts.append(
                WezImpactPoint(
                    index: index,
                    xCm: outcome.impactXCmAt(index: idx),
                    yCm: outcome.impactYCmAt(index: idx)
                )
            )
        }
        return WezSimulationSnapshot(
            totalRounds: Int(outcome.totalRounds),
            hitsCount: Int(outcome.hitsCount),
            hitProbabilityPercent: outcome.hitProbabilityPercent,
            dangerSpaceMeters: outcome.dangerSpaceMeters,
            primaryMissFactor: outcome.primaryMissFactor,
            wilsonDisplayText: outcome.wilsonInterval.displayText,
            ellipse50: WezEllipseSnapshot(
                semiMajorAxisCm: outcome.ellipse50.semiMajorAxisCm,
                semiMinorAxisCm: outcome.ellipse50.semiMinorAxisCm,
                tiltAngleDegrees: outcome.ellipse50.tiltAngleDegrees
            ),
            ellipse90: WezEllipseSnapshot(
                semiMajorAxisCm: outcome.ellipse90.semiMajorAxisCm,
                semiMinorAxisCm: outcome.ellipse90.semiMinorAxisCm,
                tiltAngleDegrees: outcome.ellipse90.tiltAngleDegrees
            ),
            impacts: impacts
        )
    }

    public static func mapAtmosphere(_ atm: AtmosphericConditions) -> SniperAtmosphereSnapshot {
        SniperAtmosphereSnapshot(
            stationPressureHpa: atm.stationPressureHpa,
            temperatureCelsius: atm.temperatureCelsius,
            relativeHumidityPercent: atm.relativeHumidityPercent,
            densityAltitudeMeters: atm.densityAltitudeMeters,
            speedOfSoundMps: atm.speedOfSoundMps
        )
    }

    public static func mapTruingResult(_ res: TruingResult) -> TruingResultSnapshot {
        TruingResultSnapshot(
            originalVelocityFps: res.originalVelocityFps,
            truedVelocityFps: res.truedVelocityFps,
            originalVelocityMps: res.originalVelocityMps,
            truedVelocityMps: res.truedVelocityMps,
            originalBc: res.originalBc,
            truedBc: res.truedBc,
            simulatedElevationMil: res.simulatedElevationMil,
            targetElevationMil: res.targetElevationMil,
            isConverged: res.isConverged
        )
    }

    public static func toSwiftWeatherError(_ error: IosWeatherError) -> SniperWeatherErrorKind {
        switch error {
        case .noInternet: return .noInternet
        case .timeout: return .timeout
        case .serverError: return .serverError
        case .unknown: return .unknown
        }
    }

    public static func toSwiftDensityAltitudeError(_ reason: DensityAltitudeRejection) -> SniperDensityAltitudeErrorKind {
        switch reason {
        case .invalidInput: return .invalidInput
        case .invalidHumidity: return .invalidHumidity
        case .unsupportedCombination: return .unsupportedCombination
        }
    }

    public static func mapSensorSnapshot(_ snap: DeviceSensorSnapshot) -> DeviceSensorReading {
        DeviceSensorReading(
            stationPressureHpa: snap.stationPressureHpa?.floatValue,
            pitchInclineDegrees: snap.pitchInclineDegrees,
            rollCantDegrees: snap.rollCantDegrees,
            azimuthHeadingDegrees: snap.azimuthHeadingDegrees,
            isBarometerAvailable: snap.isBarometerAvailable,
            isOrientationAvailable: snap.isOrientationAvailable
        )
    }

    public static func mapBleConnectionState(_ state: BleConnectionState) -> BleConnectionStatus {
        switch state {
        case .disconnected: return .disconnected
        case .scanning: return .scanning
        case .connecting: return .connecting
        case .connected: return .connected
        case .error: return .error
        }
    }

    public static func mapBleData(_ data: BlePeripheralData) -> BleReadingSnapshot {
        BleReadingSnapshot(
            deviceName: data.deviceName,
            stationPressureHpa: data.stationPressureHpa?.floatValue,
            temperatureCelsius: data.temperatureCelsius?.floatValue,
            humidityPercent: data.humidityPercent?.floatValue,
            windSpeedMps: data.windSpeedMps?.floatValue,
            targetRangeMeters: data.targetRangeMeters?.floatValue
        )
    }

    public static func mapCalibration(_ s: IosCalibrationSnapshot) -> TargetCalibrationSnapshot {
        TargetCalibrationSnapshot(
            referenceP1: s.hasP1 ? NormalizedImagePoint(x: s.p1X, y: s.p1Y) : nil,
            referenceP2: s.hasP2 ? NormalizedImagePoint(x: s.p2X, y: s.p2Y) : nil,
            aimPoint: s.hasAim ? NormalizedImagePoint(x: s.aimX, y: s.aimY) : nil,
            referenceLength: s.referenceLength,
            scaleUnit: toSwiftScaleUnit(s.unit),
            distanceUnit: toSwiftDistanceUnit(s.distanceUnit),
            distanceValue: s.distanceValue,
            zeroDistanceValue: s.zeroDistanceValue,
            gunType: BallisticGunType(rawValue: s.gunTypeName) ?? .ar15,
            riserHeightInches: s.riserHeightInches,
            caliber: BallisticCaliber(rawValue: s.caliberName) ?? .cal223Rem,
            turretIncrement: toSwiftTurretIncrement(s.turretIncrement),
            velocityUnit: toSwiftVelocityUnit(s.velocityUnit),
            rifleName: s.rifleName,
            bulletGrain: s.bulletGrain,
            velocityValue: s.velocityFps,
            weatherNotes: s.weatherNotes,
            ballisticCoefficient: s.ballisticCoefficient
        )
    }

    public static func toKotlinCalibration(_ cal: TargetCalibrationSnapshot) -> IosCalibrationSnapshot {
        IosCalibrationSnapshot(
            hasP1: cal.referenceP1 != nil,
            p1X: cal.referenceP1?.x ?? 0,
            p1Y: cal.referenceP1?.y ?? 0,
            hasP2: cal.referenceP2 != nil,
            p2X: cal.referenceP2?.x ?? 0,
            p2Y: cal.referenceP2?.y ?? 0,
            hasAim: cal.aimPoint != nil,
            aimX: cal.aimPoint?.x ?? 0,
            aimY: cal.aimPoint?.y ?? 0,
            referenceLength: cal.referenceLength,
            unit: toKotlinScaleUnit(cal.scaleUnit),
            distanceUnit: toKotlinDistanceUnit(cal.distanceUnit),
            distanceValue: cal.distanceValue,
            zeroDistanceValue: cal.zeroDistanceValue,
            gunTypeName: cal.gunType.kotlinName,
            riserHeightInches: cal.riserHeightInches,
            caliberName: cal.caliber.kotlinName,
            turretIncrement: toKotlinTurretIncrement(cal.turretIncrement),
            velocityUnit: toKotlinVelocityUnit(cal.velocityUnit),
            rifleName: cal.rifleName,
            bulletGrain: cal.bulletGrain,
            velocityFps: cal.velocityValue,
            weatherNotes: cal.weatherNotes,
            ballisticCoefficient: cal.ballisticCoefficient
        )
    }

    public static func mapShotGroup(_ g: IosShotGroupPayload) -> TargetShotGroupSnapshot {
        TargetShotGroupSnapshot(
            id: g.id,
            name: g.name,
            colorHex: g.colorHex,
            aimPoint: g.hasAimPoint ? NormalizedImagePoint(x: g.aimX, y: g.aimY) : nil,
            impacts: g.impacts.map { TargetImpactPoint(id: $0.id, x: $0.x, y: $0.y) },
            result: g.result.map { mapShotGroupResult($0, stringing: .none) }
        )
    }

    public static func toKotlinShotGroup(_ g: TargetShotGroupSnapshot) -> IosShotGroupPayload {
        IosShotGroupPayload(
            id: g.id,
            name: g.name,
            colorHex: g.colorHex,
            hasAimPoint: g.aimPoint != nil,
            aimX: g.aimPoint?.x ?? 0,
            aimY: g.aimPoint?.y ?? 0,
            impacts: g.impacts.map { IosImpactPointInput(id: $0.id, x: $0.x, y: $0.y) },
            result: g.result.map(toKotlinShotGroupResult)
        )
    }

    public static func mapShotGroupResult(
        _ res: ShotGroupResult,
        stringing: IosStringingDiagnosis
    ) -> TargetShotGroupResultSnapshot {
        let swiftStringing: TargetStringingKind
        switch stringing {
        case .none: swiftStringing = .none
        case .verticalStringing: swiftStringing = .verticalStringing
        case .horizontalStringing: swiftStringing = .horizontalStringing
        case .uniform: swiftStringing = .uniform
        }
        return TargetShotGroupResultSnapshot(
            extremeSpreadInches: res.extremeSpreadInches,
            extremeSpreadMOA: res.extremeSpreadMOA,
            extremeSpreadMIL: res.extremeSpreadMIL,
            meanPointOfImpactXInches: res.meanPointOfImpactXInches,
            meanPointOfImpactYInches: res.meanPointOfImpactYInches,
            elevationOffsetMOA: res.elevationOffsetMOA,
            windageOffsetMOA: res.windageOffsetMOA,
            elevationClicks: Int(res.elevationClicks),
            windageClicks: Int(res.windageClicks),
            turretIncrement: toSwiftTurretIncrement(res.turretIncrement),
            shotCount: Int(res.shotCount),
            furthestShotIndexA: Int(res.furthestShotIndexA),
            furthestShotIndexB: Int(res.furthestShotIndexB),
            meanRadiusInches: res.meanRadiusInches,
            horizontalSpreadInches: res.horizontalSpreadInches,
            verticalSpreadInches: res.verticalSpreadInches,
            stringing: swiftStringing
        )
    }

    public static func toKotlinShotGroupResult(_ res: TargetShotGroupResultSnapshot) -> ShotGroupResult {
        ShotGroupResult(
            extremeSpreadInches: res.extremeSpreadInches,
            extremeSpreadMOA: res.extremeSpreadMOA,
            extremeSpreadMIL: res.extremeSpreadMIL,
            meanPointOfImpactXInches: res.meanPointOfImpactXInches,
            meanPointOfImpactYInches: res.meanPointOfImpactYInches,
            elevationOffsetMOA: res.elevationOffsetMOA,
            windageOffsetMOA: res.windageOffsetMOA,
            elevationClicks: Int32(clamping: res.elevationClicks),
            windageClicks: Int32(clamping: res.windageClicks),
            frontSightElevationClicks: nil,
            turretIncrement: toKotlinTurretIncrement(res.turretIncrement),
            shotCount: Int32(clamping: res.shotCount),
            furthestShotIndexA: Int32(clamping: res.furthestShotIndexA),
            furthestShotIndexB: Int32(clamping: res.furthestShotIndexB),
            expectedTrajectoryOffsetInches: 0,
            meanRadiusInches: res.meanRadiusInches,
            horizontalSpreadInches: res.horizontalSpreadInches,
            verticalSpreadInches: res.verticalSpreadInches
        )
    }

    public static func toSwiftTargetComputeError(_ err: IosTargetComputeError) -> TargetComputeErrorKind {
        switch err {
        case .referencePointsMissing: return .referencePointsMissing
        case .invalidPixelsPerInch: return .invalidPixelsPerInch
        case .zeroImpactsProvided: return .zeroImpactsProvided
        case .calculationFailed: return .calculationFailed
        }
    }

    public static func mapShotRecord(_ r: ShotRecord) -> ShotTimerShotRecordSnapshot {
        ShotTimerShotRecordSnapshot(
            id: r.id,
            sessionId: r.sessionId,
            shotNumber: Int(r.shotNumber),
            splitTimeMillis: r.splitTimeMillis,
            absoluteTimeMillis: r.absoluteTimeMillis,
            peakRms: r.peakRms,
            isLate: r.isLate,
            deltaToParMillis: r.deltaToParMillis?.int64Value
        )
    }

    public static func toKotlinShotRecord(_ r: ShotTimerShotRecordSnapshot) -> ShotRecord {
        ShotRecord(
            id: r.id,
            sessionId: r.sessionId,
            shotNumber: Int32(clamping: r.shotNumber),
            splitTimeMillis: r.splitTimeMillis,
            absoluteTimeMillis: r.absoluteTimeMillis,
            peakRms: r.peakRms,
            isLate: r.isLate,
            deltaToParMillis: r.deltaToParMillis.map { KotlinLong(longLong: $0) }
        )
    }

    public static func mapTimerStage(_ stage: IosTimerStageSnapshot) -> ShotTimerStageStateSnapshot {
        switch onEnum(of: stage) {
        case .idle:
            return .idle
        case let .delay(d):
            return .delay(remainingMs: d.remainingMs, totalDelayMs: d.totalDelayMs)
        case .beep:
            return .beep
        case let .recording(rec):
            return .recording(
                elapsedMillis: rec.elapsedMillis,
                shotCount: Int(rec.shotCount),
                currentSplits: rec.currentSplits.map(mapShotRecord)
            )
        case let .stopped(s):
            return .stopped(
                totalTimeMillis: s.totalTimeMillis,
                shotCount: Int(s.shotCount),
                splits: s.splits.map(mapShotRecord),
                isParExceeded: s.isParExceeded,
                parTimeMillis: s.hasParTime ? s.parTimeMillis : nil,
                stageTimeLimitMillis: s.hasStageTimeLimit ? s.stageTimeLimitMillis : nil,
                drillPreset: ShotTimerDrillOption(rawValue: s.drillPresetName) ?? .freePractice,
                operatingMode: ShotTimerOperatingModeOption(rawValue: s.operatingModeName) ?? .liveFire,
                rangeEnvironment: ShotTimerRangeEnv(rawValue: s.rangeEnvironmentName) ?? .outdoorFast,
                sensitivityThreshold: s.sensitivityThreshold,
                echoLockoutMs: Int(s.echoLockoutMs)
            )
        }
    }

    public static func mapShotTimerSession(_ s: IosShotTimerSessionSnapshot) -> ShotTimerSessionSnapshot {
        ShotTimerSessionSnapshot(
            id: s.id,
            title: s.title,
            timestampEpochMillis: s.timestampEpochMillis,
            totalTimeMillis: s.totalTimeMillis,
            shotCount: Int(s.shotCount),
            firstShotMillis: s.firstShotMillis,
            averageSplitMillis: s.averageSplitMillis,
            bestSplitMillis: s.bestSplitMillis,
            worstSplitMillis: s.worstSplitMillis,
            parTimeMillis: s.hasParTime ? s.parTimeMillis : nil,
            sensitivityThreshold: s.sensitivityThreshold,
            echoLockoutMs: Int(s.echoLockoutMs),
            rangeEnvironment: ShotTimerRangeEnv(rawValue: s.rangeEnvironmentName) ?? .outdoorFast,
            operatingMode: ShotTimerOperatingModeOption(rawValue: s.operatingModeName) ?? .liveFire,
            drillPreset: ShotTimerDrillOption(rawValue: s.drillPresetName) ?? .freePractice,
            profileId: s.fkProfileId,
            profileName: s.profileName,
            notes: s.notes,
            shots: s.shots.map(mapShotRecord),
            stageTimeLimitMillis: s.hasStageTimeLimit ? s.stageTimeLimitMillis : nil
        )
    }

    public static func mapShotTimerConfig(_ cfg: IosShotTimerConfigSnapshot) -> ShotTimerConfigSnapshot {
        ShotTimerConfigSnapshot(
            delayMode: ShotTimerDelayOption(rawValue: cfg.delayModeName) ?? .random1to3s,
            sensitivityThreshold: cfg.sensitivityThreshold,
            echoLockoutMs: Int(cfg.echoLockoutMs),
            parTimeMillis: cfg.hasParTime ? cfg.parTimeMillis : nil,
            stageTimeLimitMillis: cfg.hasStageTimeLimit ? cfg.stageTimeLimitMillis : nil,
            timingMode: ShotTimerTimingModeOption(rawValue: cfg.timingModeName) ?? .presetDefault,
            rangeEnvironment: ShotTimerRangeEnv(rawValue: cfg.rangeEnvironmentName) ?? .outdoorFast,
            operatingMode: ShotTimerOperatingModeOption(rawValue: cfg.operatingModeName) ?? .liveFire,
            drillPreset: ShotTimerDrillOption(rawValue: cfg.drillPresetName) ?? .freePractice,
            hasTimingConflict: cfg.hasTimingConflict,
            customRifleName: cfg.customRifleName,
            customCaliberName: cfg.customCaliberName
        )
    }
}

public extension DependencyValues {
    mutating func configureLive(with container: SharedGraphContainer) {
        settingsClient = SettingsClient(
            observeThemeSettings: {
                AsyncStream { continuation in
                    let task = Task {
                        for await settings in container.settingsBridge.observeUserSettings() {
                            continuation.yield(SharedGraphContainer.mapThemeSettings(settings))
                        }
                        continuation.finish()
                    }
                    continuation.onTermination = { _ in
                        task.cancel()
                    }
                }
            },
            observeUserSettings: {
                AsyncStream { continuation in
                    let task = Task {
                        for await settings in container.settingsBridge.observeUserSettings() {
                            continuation.yield(SharedGraphContainer.mapUserSettings(settings))
                        }
                        continuation.finish()
                    }
                    continuation.onTermination = { _ in
                        task.cancel()
                    }
                }
            },
            allLanguages: {
                container.settingsBridge.allLanguages().map(SharedGraphContainer.mapLanguageOption)
            },
            searchLanguages: { query in
                container.settingsBridge.searchLanguages(query: query).map(SharedGraphContainer.mapLanguageOption)
            },
            updateTheme: { mode, color in
                try await container.settingsBridge.updateTheme(
                    themeMode: SharedGraphContainer.toKotlinThemeMode(mode),
                    nightVisionColor: SharedGraphContainer.toKotlinNightVisionColor(color)
                )
            },
            updateLanguage: { languageCode in
                try await container.settingsBridge.updateLanguage(languageCode: languageCode)
            },
            updateStartRoute: { route in
                try await container.settingsBridge.updateStartScreen(
                    startScreen: SharedGraphContainer.toKotlinStartScreen(route)
                )
            },
            updateKeepScreenOn: { enabled in
                try await container.settingsBridge.updateKeepScreenOn(enabled: enabled)
            },
            applyUnitSystemPreset: { system in
                if let error = try await container.settingsBridge.applyUnitSystemPreset(
                    preset: SharedGraphContainer.toKotlinMeasurementUnitSystem(system)
                ) {
                    throw SharedGraphContainer.toSwiftUnitSyncError(error)
                }
            },
            changeScaleUnit: { unit in
                if let error = try await container.settingsBridge.changeScaleUnit(
                    unit: SharedGraphContainer.toKotlinScaleUnit(unit)
                ) {
                    throw SharedGraphContainer.toSwiftUnitSyncError(error)
                }
            },
            changeDistanceUnit: { unit in
                if let error = try await container.settingsBridge.changeDistanceUnit(
                    unit: SharedGraphContainer.toKotlinDistanceUnit(unit)
                ) {
                    throw SharedGraphContainer.toSwiftUnitSyncError(error)
                }
            },
            changeTurretIncrement: { increment in
                if let error = try await container.settingsBridge.changeTurretIncrement(
                    increment: SharedGraphContainer.toKotlinTurretIncrement(increment)
                ) {
                    throw SharedGraphContainer.toSwiftUnitSyncError(error)
                }
            },
            changeVelocityUnit: { unit in
                if let error = try await container.settingsBridge.changeVelocityUnit(
                    unit: SharedGraphContainer.toKotlinVelocityUnit(unit)
                ) {
                    throw SharedGraphContainer.toSwiftUnitSyncError(error)
                }
            },
            updateBulletWeightUnit: { unit in
                try await container.settingsBridge.updateBulletWeightUnit(
                    unit: SharedGraphContainer.toKotlinBulletWeightUnit(unit)
                )
            },
            updateTemperatureUnit: { unit in
                try await container.settingsBridge.updateTemperatureUnit(
                    unit: SharedGraphContainer.toKotlinTemperatureUnit(unit)
                )
            },
            updatePressureUnit: { unit in
                try await container.settingsBridge.updatePressureUnit(
                    unit: SharedGraphContainer.toKotlinPressureUnit(unit)
                )
            },
            updateAltitudeUnit: { unit in
                try await container.settingsBridge.updateAltitudeUnit(
                    unit: SharedGraphContainer.toKotlinAltitudeUnit(unit)
                )
            },
            updateWindSpeedUnit: { unit in
                try await container.settingsBridge.updateWindSpeedUnit(
                    unit: SharedGraphContainer.toKotlinWindSpeedUnit(unit)
                )
            },
            updateEnergyUnit: { unit in
                try await container.settingsBridge.updateEnergyUnit(
                    unit: SharedGraphContainer.toKotlinEnergyUnit(unit)
                )
            },
            updateBulletDimensionUnit: { unit in
                try await container.settingsBridge.updateBulletDimensionUnit(
                    unit: SharedGraphContainer.toKotlinBulletDimensionUnit(unit)
                )
            },
            updateHideInlineMetricButtons: { hide in
                try await container.settingsBridge.updateHideInlineMetricButtons(hide: hide)
            },
            updateShowImpactNumbers: { show in
                try await container.settingsBridge.updateShowImpactNumbers(show: show)
            },
            updateHapticFeedback: { enabled in
                try await container.settingsBridge.updateHapticFeedback(enabled: enabled)
            },
            updateAutoMagnifier: { enabled in
                try await container.settingsBridge.updateAutoMagnifier(enabled: enabled)
            },
            updateHighVisRangeHud: { enabled in
                try await container.settingsBridge.updateHighVisRangeHud(enabled: enabled)
            },
            resetSettings: {
                if let error = try await container.settingsBridge.resetUserSettingsChecked() {
                    throw SharedGraphContainer.toSwiftUnitSyncError(error)
                }
            }
        )

        keepScreenOnClient = KeepScreenOnClient(
            setEnabled: { enabled in
                #if canImport(UIKit)
                await MainActor.run {
                    UIApplication.shared.isIdleTimerDisabled = enabled
                }
                #endif
            }
        )

        profileClient = ProfileClient(
            getFavoriteCount: {
                for await profiles in container.favoritesBridge.observeFavorites() {
                    return profiles.count
                }
                return 0
            },
            observeFavorites: {
                AsyncStream { continuation in
                    let task = Task {
                        for await list in container.favoritesBridge.observeFavorites() {
                            continuation.yield(list.map(SharedGraphContainer.mapShootingProfile))
                        }
                        continuation.finish()
                    }
                    continuation.onTermination = { _ in
                        task.cancel()
                    }
                }
            },
            observeActiveProfile: {
                AsyncStream { continuation in
                    let task = Task {
                        for await active in container.favoritesBridge.observeActiveProfile() {
                            continuation.yield(active.map(SharedGraphContainer.mapShootingProfile))
                        }
                        continuation.finish()
                    }
                    continuation.onTermination = { _ in
                        task.cancel()
                    }
                }
            },
            getProfileById: { id in
                try await container.favoritesBridge.getProfileById(id: id).map(SharedGraphContainer.mapShootingProfile)
            },
            saveProfile: { draft in
                let kotlinDraft = SharedGraphContainer.makeProfileDraftInput(draft)
                let outcome = try await container.favoritesBridge.saveProfile(draft: kotlinDraft)
                switch onEnum(of: outcome) {
                case .success:
                    return
                case let .failure(failure):
                    throw SharedGraphContainer.toSwiftProfileSaveError(failure.error)
                }
            },
            deleteProfile: { id in
                let outcome = try await container.favoritesBridge.deleteProfile(id: id)
                return outcome.succeeded
            },
            selectActiveProfile: { id in
                if let error = try await container.favoritesBridge.selectActiveProfile(id: id) {
                    throw SharedGraphContainer.toSwiftUnitSyncError(error)
                }
            },
            copyImageToCache: { sourceUri, prefix in
                try await container.favoritesBridge.cacheImageUri(sourceUriString: sourceUri, prefix: prefix)
            },
            calculateStability: { grain, caliber, length, twist, velocity, isMps in
                let readout = container.favoritesBridge.calculateStability(
                    bulletGrain: grain,
                    caliberName: caliber.kotlinName,
                    bulletLengthInches: length,
                    barrelTwistInches: twist,
                    velocityValue: velocity,
                    isVelocityMps: isMps
                )
                return SharedGraphContainer.mapStabilityReadout(readout)
            },
            convertVelocityUnit: { raw, currentIsMps, targetIsMps in
                let converted = container.favoritesBridge.convertVelocityUnit(
                    rawVelocity: raw,
                    currentIsMps: currentIsMps,
                    targetIsMps: targetIsMps
                )
                return ProfileVelocityToggleSnapshot(
                    isVelocityMps: converted.isVelocityMps,
                    velocityValue: converted.velocityValue,
                    conversionFailed: converted.conversionFailed
                )
            },
            defaultsForGunType: { gunType, isMps, vel, bc, grain in
                let defaults = container.favoritesBridge.defaultsForGunType(
                    gunTypeName: gunType.kotlinName,
                    isVelocityMps: isMps,
                    currentVelocity: vel,
                    currentBc: bc,
                    currentGrain: grain
                )
                return SharedGraphContainer.mapPresetDefaults(defaults)
            },
            defaultsForCaliber: { caliber, isMps, vel, bc, grain in
                let defaults = container.favoritesBridge.defaultsForCaliber(
                    caliberName: caliber.kotlinName,
                    isVelocityMps: isMps,
                    currentVelocity: vel,
                    currentBc: bc,
                    currentGrain: grain
                )
                return SharedGraphContainer.mapPresetDefaults(defaults)
            },
            defaultsForAmmoPreset: { preset, isMps in
                let defaults = container.favoritesBridge.defaultsForAmmoPreset(
                    ammoPresetName: preset.kotlinName,
                    isVelocityMps: isMps
                )
                return SharedGraphContainer.mapPresetDefaults(defaults)
            }
        )

        ballisticsClient = BallisticsClient(
            summarizeDefault: {
                guard let result = try await container.trajectoryBridge.summarizeDefault() else {
                    return .empty
                }
                return BallisticSummary(
                    pointCount: result.points.count,
                    farZeroDistance: result.farZeroDistance,
                    apexDistance: result.apexDistance
                )
            },
            resolveInitialRequest: {
                let snapshot = try await container.trajectoryBridge.resolveInitialParams()
                return SharedGraphContainer.mapTrajectoryParamsSnapshot(snapshot)
            },
            calculate: { request in
                let builder = SharedGraphContainer.makeTrajectoryBuilder(request)
                let outcome = try await container.trajectoryBridge.calculate(request: builder)
                return try SharedGraphContainer.mapTrajectoryOutcome(outcome, overrides: request.overrides)
            },
            encodeLiveCsv: { request, columns in
                let builder = SharedGraphContainer.makeTrajectoryBuilder(request)
                let csv = try await container.trajectoryBridge.encodeLiveCsv(
                    request: builder,
                    columnNames: columns.map(\.kotlinName)
                )
                return csv ?? ""
            },
            convertUnitSystem: { request, target in
                let builder = SharedGraphContainer.makeTrajectoryBuilder(request)
                let converted = container.trajectoryBridge.convertUnitSystem(
                    request: builder,
                    targetSystem: SharedGraphContainer.toKotlinMeasurementUnitSystem(target)
                )
                var overrides = request.overrides
                overrides.insert(.unitSystem)
                return SharedGraphContainer.mapTrajectoryParamsSnapshot(converted, overrides: overrides)
            },
            parseCustomDistance: { rawInput in
                let parsed = container.trajectoryBridge.parseValidCustomDistance(rawInput: rawInput)
                return parsed.isValid ? parsed.value : nil
            }
        )

        targetClient = TargetClient(
            observeActiveCalibration: {
                AsyncStream { continuation in
                    let task = Task {
                        for await calibration in container.graph.observeActiveCalibrationUseCase.invoke() {
                            continuation.yield(
                                ActiveCalibrationSnapshot(
                                    referenceLength: calibration.referenceLength,
                                    distanceValue: calibration.distanceValue
                                )
                            )
                        }
                        continuation.finish()
                    }
                    continuation.onTermination = { _ in
                        task.cancel()
                    }
                }
            },
            resetActiveCalibration: {
                container.targetBridge.resetActiveCalibration()
            },
            observeCalibration: {
                AsyncStream { continuation in
                    let task = Task {
                        for await cal in container.targetBridge.observeActiveCalibration() {
                            continuation.yield(SharedGraphContainer.mapCalibration(cal))
                        }
                        continuation.finish()
                    }
                    continuation.onTermination = { _ in
                        task.cancel()
                    }
                }
            },
            updateCalibration: { snapshot in
                container.targetBridge.updateActiveCalibration(
                    snapshot: SharedGraphContainer.toKotlinCalibration(snapshot)
                )
            },
            placeCalibrationPoint: { calibration, x, y, aspectRatio in
                let updated = container.targetBridge.placeCalibrationPoint(
                    snapshot: SharedGraphContainer.toKotlinCalibration(calibration),
                    x: x,
                    y: y,
                    aspectRatio: aspectRatio
                )
                return SharedGraphContainer.mapCalibration(updated)
            },
            initialGroup: {
                SharedGraphContainer.mapShotGroup(container.targetBridge.currentDefaultGroup())
            },
            nextGroup: { existingCount in
                container.targetBridge.nextShotGroup(existingCount: Int32(clamping: existingCount))
                    .map(SharedGraphContainer.mapShotGroup)
            },
            calculateGroup: { impacts, calibration, aimPoint, aspectRatio in
                let outcome = try await container.targetBridge.calculateShotGroup(
                    impacts: impacts.map { IosImpactPointInput(id: $0.id, x: $0.x, y: $0.y) },
                    calibration: SharedGraphContainer.toKotlinCalibration(calibration),
                    hasAimPoint: aimPoint != nil,
                    aimX: aimPoint?.x ?? 0,
                    aimY: aimPoint?.y ?? 0,
                    aspectRatio: aspectRatio
                )
                switch onEnum(of: outcome) {
                case let .success(success):
                    return SharedGraphContainer.mapShotGroupResult(success.result, stringing: success.stringing)
                case let .failure(failure):
                    throw SharedGraphContainer.toSwiftTargetComputeError(failure.error)
                }
            },
            rotateTarget: { currentRotationDegrees, calibration, groups, canvasWidth, canvasHeight in
                let rotated = container.targetBridge.rotateTarget(
                    currentRotationDegrees: currentRotationDegrees,
                    calibration: SharedGraphContainer.toKotlinCalibration(calibration),
                    groups: groups.map(SharedGraphContainer.toKotlinShotGroup),
                    canvasWidth: canvasWidth,
                    canvasHeight: canvasHeight
                )
                return TargetRotationResultSnapshot(
                    newRotationDegrees: rotated.newRotationDegrees,
                    calibration: SharedGraphContainer.mapCalibration(rotated.calibration),
                    groups: rotated.groups.map(SharedGraphContainer.mapShotGroup)
                )
            },
            importTargetImage: { sourceUri in
                let outcome = try await container.targetBridge.importTargetImage(sourceUriString: sourceUri)
                switch onEnum(of: outcome) {
                case let .success(success):
                    return success.uriString
                case let .failure(failure):
                    throw TargetOperationError(message: failure.message)
                }
            },
            cropTargetDocument: { sourceUri, quad, canvasWidth, canvasHeight, rotationDegrees, applyMagicColor in
                let kQuad = IosTargetQuadSnapshot(
                    tlX: quad.topLeft.x,
                    tlY: quad.topLeft.y,
                    trX: quad.topRight.x,
                    trY: quad.topRight.y,
                    brX: quad.bottomRight.x,
                    brY: quad.bottomRight.y,
                    blX: quad.bottomLeft.x,
                    blY: quad.bottomLeft.y
                )
                let outcome = try await container.targetBridge.cropTargetDocument(
                    sourceUriString: sourceUri,
                    quad: kQuad,
                    canvasWidth: canvasWidth,
                    canvasHeight: canvasHeight,
                    imageRotationDegrees: rotationDegrees,
                    applyMagicColor: applyMagicColor
                )
                switch onEnum(of: outcome) {
                case let .success(success):
                    return success.uriString
                case let .failure(failure):
                    throw TargetOperationError(message: failure.message)
                }
            },
            createDefaultCropQuad: { canvasWidth, canvasHeight, bitmapWidth, bitmapHeight in
                let q = container.targetBridge.createDefaultCropQuad(
                    canvasWidth: canvasWidth,
                    canvasHeight: canvasHeight,
                    bitmapWidth: Int32(clamping: bitmapWidth),
                    bitmapHeight: Int32(clamping: bitmapHeight)
                )
                return TargetQuadCoordinates(
                    topLeft: NormalizedImagePoint(x: q.tlX, y: q.tlY),
                    topRight: NormalizedImagePoint(x: q.trX, y: q.trY),
                    bottomRight: NormalizedImagePoint(x: q.brX, y: q.brY),
                    bottomLeft: NormalizedImagePoint(x: q.blX, y: q.blY)
                )
            },
            isConvexQuad: { quad in
                container.targetBridge.isConvexQuad(
                    quad: IosTargetQuadSnapshot(
                        tlX: quad.topLeft.x,
                        tlY: quad.topLeft.y,
                        trX: quad.topRight.x,
                        trY: quad.topRight.y,
                        brX: quad.bottomRight.x,
                        brY: quad.bottomRight.y,
                        blX: quad.bottomLeft.x,
                        blY: quad.bottomLeft.y
                    )
                )
            },
            saveTargetSession: { calibration, activeResult, groups in
                let outcome = try await container.targetBridge.saveTargetSession(
                    calibration: SharedGraphContainer.toKotlinCalibration(calibration),
                    activeResult: activeResult.map(SharedGraphContainer.toKotlinShotGroupResult),
                    groups: groups.map(SharedGraphContainer.toKotlinShotGroup)
                )
                if !outcome.succeeded {
                    throw TargetOperationError(message: outcome.message)
                }
            }
        )

        sectorClient = SectorClient(
            observeSectorCount: {
                AsyncStream { continuation in
                    let task = Task {
                        for await sectors in container.graph.sectorRepository.getSectors() {
                            continuation.yield(sectors.count)
                        }
                        continuation.finish()
                    }
                    continuation.onTermination = { _ in
                        task.cancel()
                    }
                }
            },
            observeSectorsWithStages: {
                AsyncStream { continuation in
                    let task = Task {
                        for await items in container.matchBridge.observeSectorsWithStages() {
                            continuation.yield(
                                items.map { SharedGraphContainer.mapSectorWithStages($0, matchBridge: container.matchBridge) }
                            )
                        }
                        continuation.finish()
                    }
                    continuation.onTermination = { _ in
                        task.cancel()
                    }
                }
            },
            createSector: { name in
                try await container.matchBridge.createSector(name: name)
            },
            deleteSector: { sectorId in
                try await container.matchBridge.deleteSector(sectorId: sectorId)
            },
            createStage: { sectorId, name, timeLimitSeconds, description, defaultCardName in
                try await container.matchBridge.createStageWithDefaultCard(
                    sectorId: sectorId,
                    name: name,
                    timeLimitSeconds: Int32(clamping: timeLimitSeconds),
                    description: description,
                    defaultCardName: defaultCardName
                )
            },
            deleteStage: { stageId in
                try await container.matchBridge.deleteStage(stageId: stageId)
            },
            addTargetEntry: { cardId, label, distanceMeters, inclinationDegrees, azimuthDegrees, windSpeedMps, windDirectionClock in
                try await container.matchBridge.addTargetEntry(
                    cardId: cardId,
                    label: label,
                    distanceMeters: distanceMeters,
                    inclinationDegrees: inclinationDegrees,
                    azimuthDegrees: azimuthDegrees,
                    hasWind: windSpeedMps != nil,
                    windSpeedMps: windSpeedMps ?? 0,
                    hasWindClock: windDirectionClock != nil,
                    windDirectionClock: windDirectionClock ?? 3
                )
            },
            deleteTargetEntry: { entryId in
                try await container.matchBridge.deleteTargetEntry(entryId: entryId)
            },
            parseWindSpeed: { rawText, unit in
                let outcome = container.matchBridge.parseMatchWindInput(
                    rawText: rawText,
                    unit: SharedGraphContainer.toKotlinWindSpeedUnit(unit)
                )
                return MatchWindParseResult(
                    isValid: outcome.isValid,
                    canonicalMps: outcome.hasCanonicalMps ? outcome.canonicalMps : nil,
                    formattedDisplay: outcome.formattedDisplay
                )
            },
            exportSectorCode: { sectorId in
                let outcome = try await container.matchBridge.exportSectorCode(sectorId: sectorId)
                switch onEnum(of: outcome) {
                case let .success(success):
                    return success.encoded
                case let .failure(failure):
                    throw MatchOperationError(message: failure.message)
                }
            },
            importSectorCode: { encoded in
                let outcome = try await container.matchBridge.importSectorCode(encoded: encoded)
                switch onEnum(of: outcome) {
                case let .success(success):
                    return MatchImportSummary(sectorId: success.sectorId, sectorName: success.sectorName)
                case let .failure(failure):
                    throw MatchOperationError(message: failure.message)
                }
            }
        )

        sniperClient = SniperClient(
            reticleDefinitions: {
                container.sniperBridge.reticleDefinitions().map(SharedGraphContainer.mapReticleDefinition)
            },
            solveSolution: { target, wind, atmosphere in
                let sol = try await container.sniperBridge.solveFiringSolution(
                    distanceMeters: target.distanceMeters,
                    lookAngleDegrees: target.lookAngleDegrees,
                    cantAngleDegrees: target.cantAngleDegrees,
                    azimuthHeadingDegrees: target.azimuthHeadingDegrees,
                    targetSpeedMps: target.targetSpeedMps,
                    windSpeedAverageMps: wind.speedAverageMps,
                    windSpeedGustMps: wind.speedGustMps,
                    windDirectionClockHour: wind.directionClockHour,
                    stationPressureHpa: atmosphere.stationPressureHpa,
                    temperatureCelsius: atmosphere.temperatureCelsius,
                    relativeHumidityPercent: atmosphere.relativeHumidityPercent
                )
                return SharedGraphContainer.mapSniperSolution(sol)
            },
            runWez: { target, wind, atmosphere, parameters in
                let outcome = try await container.sniperBridge.runWezForScenario(
                    distanceMeters: target.distanceMeters,
                    lookAngleDegrees: target.lookAngleDegrees,
                    cantAngleDegrees: target.cantAngleDegrees,
                    azimuthHeadingDegrees: target.azimuthHeadingDegrees,
                    targetSpeedMps: target.targetSpeedMps,
                    windSpeedAverageMps: wind.speedAverageMps,
                    windSpeedGustMps: wind.speedGustMps,
                    windDirectionClockHour: wind.directionClockHour,
                    stationPressureHpa: atmosphere.stationPressureHpa,
                    temperatureCelsius: atmosphere.temperatureCelsius,
                    relativeHumidityPercent: atmosphere.relativeHumidityPercent,
                    silhouetteName: parameters.silhouette.kotlinName,
                    aspectAngleDegrees: parameters.aspectAngleDegrees,
                    mvSdFps: parameters.mvSdFps,
                    rangeErrorSdPercent: parameters.rangeErrorSdPercent,
                    windSpeedSdMps: parameters.windSpeedSdMps,
                    riflePrecisionMoa: parameters.riflePrecisionMoa,
                    cantErrorSdDegrees: parameters.cantErrorSdDegrees,
                    ballisticCoefficientSdPercent: parameters.bcSdPercent,
                    aimingMethodIsDial: parameters.aimingMethodIsDial
                )
                return SharedGraphContainer.mapWezOutcome(outcome)
            },
            runTruing: { targetDistanceMeters, observedElevationMil, isVelocityMode, atmosphere in
                let outcome = try await container.sniperBridge.runTrajectoryTruing(
                    targetDistanceMeters: targetDistanceMeters,
                    observedElevationMil: observedElevationMil,
                    isVelocityMode: isVelocityMode,
                    stationPressureHpa: atmosphere.stationPressureHpa,
                    temperatureCelsius: atmosphere.temperatureCelsius,
                    relativeHumidityPercent: atmosphere.relativeHumidityPercent
                )
                switch onEnum(of: outcome) {
                case let .success(success):
                    return SharedGraphContainer.mapTruingResult(success.result)
                case let .failure(failure):
                    throw MatchOperationError(message: failure.message)
                }
            },
            fetchOnlineWeather: { latitude, longitude in
                let outcome = try await container.sniperBridge.fetchOnlineWeather(
                    latitude: latitude,
                    longitude: longitude
                )
                switch onEnum(of: outcome) {
                case let .success(success):
                    return SharedGraphContainer.mapAtmosphere(success.atmosphere)
                case let .failure(failure):
                    throw SharedGraphContainer.toSwiftWeatherError(failure.error)
                }
            },
            resolveDensityAltitude: { densityAltitudeMeters, temperatureCelsius, humidityPercent in
                let outcome = container.sniperBridge.resolveDensityAltitudeInput(
                    densityAltitudeMeters: densityAltitudeMeters,
                    temperatureCelsius: temperatureCelsius,
                    humidityPercent: humidityPercent
                )
                switch onEnum(of: outcome) {
                case let .success(success):
                    return SharedGraphContainer.mapAtmosphere(success.atmosphere)
                case let .rejected(rejected):
                    throw SharedGraphContainer.toSwiftDensityAltitudeError(rejected.reason)
                }
            },
            observeSensors: {
                AsyncStream { continuation in
                    container.motionDriver?.start()
                    let task = Task {
                        for await snapshot in container.sniperBridge.observeDeviceSensors() {
                            continuation.yield(SharedGraphContainer.mapSensorSnapshot(snapshot))
                        }
                        continuation.finish()
                    }
                    continuation.onTermination = { _ in
                        task.cancel()
                        container.motionDriver?.stop()
                    }
                }
            },
            observeBleConnectionState: {
                AsyncStream { continuation in
                    let task = Task {
                        for await state in container.sniperBridge.observeBleConnectionState() {
                            continuation.yield(SharedGraphContainer.mapBleConnectionState(state))
                        }
                        continuation.finish()
                    }
                    continuation.onTermination = { _ in
                        task.cancel()
                    }
                }
            },
            observeBleLiveData: {
                AsyncStream { continuation in
                    let task = Task {
                        for await data in container.sniperBridge.observeBleLiveData() {
                            continuation.yield(data.map(SharedGraphContainer.mapBleData))
                        }
                        continuation.finish()
                    }
                    continuation.onTermination = { _ in
                        task.cancel()
                    }
                }
            },
            startBleScan: {
                AsyncStream { continuation in
                    let task = Task {
                        for await device in container.sniperBridge.startBleScan() {
                            continuation.yield(
                                BleDeviceInfo(
                                    name: device.name,
                                    address: device.address,
                                    rssi: Int(device.rssi)
                                )
                            )
                        }
                        continuation.finish()
                    }
                    continuation.onTermination = { _ in
                        task.cancel()
                        container.sniperBridge.stopBleScan()
                    }
                }
            },
            stopBleScan: {
                container.sniperBridge.stopBleScan()
            },
            connectBle: { deviceAddress in
                container.sniperBridge.connectBle(deviceAddress: deviceAddress)
            },
            disconnectBle: {
                container.sniperBridge.disconnectBle()
            }
        )

        shotTimerClient = ShotTimerClient(
            observeSessionCount: {
                AsyncStream { continuation in
                    let task = Task {
                        for await sessions in container.shotTimerBridge.observeSessions() {
                            continuation.yield(sessions.count)
                        }
                        continuation.finish()
                    }
                    continuation.onTermination = { _ in
                        task.cancel()
                    }
                }
            },
            observeStageState: {
                AsyncStream { continuation in
                    let task = Task {
                        for await st in container.shotTimerBridge.timerStageState() {
                            continuation.yield(SharedGraphContainer.mapTimerStage(st))
                        }
                        continuation.finish()
                    }
                    continuation.onTermination = { _ in
                        task.cancel()
                    }
                }
            },
            observeLiveRms: {
                AsyncStream { continuation in
                    let task = Task {
                        for await level in container.shotTimerBridge.liveRms() {
                            continuation.yield(level.rms)
                        }
                        continuation.finish()
                    }
                    continuation.onTermination = { _ in
                        task.cancel()
                    }
                }
            },
            observeSessions: {
                AsyncStream { continuation in
                    let task = Task {
                        for await list in container.shotTimerBridge.observeSessions() {
                            continuation.yield(list.map(SharedGraphContainer.mapShotTimerSession))
                        }
                        continuation.finish()
                    }
                    continuation.onTermination = { _ in
                        task.cancel()
                    }
                }
            },
            observeLatestDraft: {
                AsyncStream { continuation in
                    let task = Task {
                        for await draft in container.shotTimerBridge.observeLatestDraft() {
                            continuation.yield(draft.map(SharedGraphContainer.mapShotTimerSession))
                        }
                        continuation.finish()
                    }
                    continuation.onTermination = { _ in
                        task.cancel()
                    }
                }
            },
            startStage: { delayMs, config in
                let effectiveDelay = delayMs ?? config.delayMode.nextDelayMillis()
                container.shotTimerBridge.startTimerStage(
                    delayMs: effectiveDelay,
                    sensitivity: config.sensitivityThreshold,
                    lockoutMs: Int32(clamping: config.echoLockoutMs),
                    hasParTime: config.parTimeMillis != nil,
                    parTimeMs: config.parTimeMillis ?? 0,
                    rangeEnvironmentName: config.rangeEnvironment.rawValue,
                    operatingModeName: config.operatingMode.rawValue,
                    hasTargetShots: config.drillPreset.targetShots != nil,
                    targetShots: Int32(clamping: config.drillPreset.targetShots ?? 0),
                    drillPresetName: config.drillPreset.rawValue,
                    hasStageTimeLimit: config.stageTimeLimitMillis != nil,
                    stageTimeLimitMs: config.stageTimeLimitMillis ?? 0
                )
            },
            stopStage: {
                container.shotTimerBridge.stopTimerStage()
            },
            resetStage: {
                container.shotTimerBridge.resetTimerStage()
            },
            updateSensitivity: { sensitivity in
                container.shotTimerBridge.updateSensitivityThreshold(sensitivity: sensitivity)
            },
            startSensitivityMonitoring: { sensitivity in
                container.shotTimerBridge.startSensitivityMonitoring(sensitivity: sensitivity)
            },
            stopSensitivityMonitoring: {
                container.shotTimerBridge.stopSensitivityMonitoring()
            },
            normalizeConfig: { config in
                let normalized = container.shotTimerBridge.normalizeConfig(
                    delayModeName: config.delayMode.rawValue,
                    sensitivity: config.sensitivityThreshold,
                    lockoutMs: Int32(clamping: config.echoLockoutMs),
                    hasParTime: config.parTimeMillis != nil,
                    parTimeMs: config.parTimeMillis ?? 0,
                    hasStageTimeLimit: config.stageTimeLimitMillis != nil,
                    stageTimeLimitMs: config.stageTimeLimitMillis ?? 0,
                    timingModeName: config.timingMode.rawValue,
                    rangeEnvironmentName: config.rangeEnvironment.rawValue,
                    operatingModeName: config.operatingMode.rawValue,
                    drillPresetName: config.drillPreset.rawValue,
                    customRifleName: config.customRifleName,
                    customCaliberName: config.customCaliberName
                )
                return SharedGraphContainer.mapShotTimerConfig(normalized)
            },
            suggestedStageLimitMs: { parMs in
                container.shotTimerBridge.suggestedStageTimeLimitMillis(parTimeMs: parMs)
            },
            calculateSplits: { shots in
                let metrics = container.shotTimerBridge.calculateSplits(
                    shots: shots.map(SharedGraphContainer.toKotlinShotRecord)
                )
                return ShotTimerSplitSummary(
                    totalTimeMs: metrics.totalTimeMs,
                    firstShotMs: metrics.firstShotMs,
                    avgSplitMs: metrics.avgSplitMs,
                    bestSplitMs: metrics.bestSplitMs,
                    worstSplitMs: metrics.worstSplitMs
                )
            },
            formatReport: { drillName, rifleName, caliberName, summary, parMs, limitMs, shots in
                container.shotTimerBridge.formatReport(
                    drillName: drillName,
                    displayRifleName: rifleName,
                    displayCaliberName: caliberName,
                    totalTimeMs: summary.totalTimeMs,
                    shotCount: Int32(shots.count),
                    firstShotMs: summary.firstShotMs,
                    bestSplitMs: summary.bestSplitMs,
                    avgSplitMs: summary.avgSplitMs,
                    hasParTime: parMs != nil,
                    parTimeMillis: parMs ?? 0,
                    splits: shots.map(SharedGraphContainer.toKotlinShotRecord),
                    hasStageTimeLimit: limitMs != nil,
                    stageTimeLimitMillis: limitMs ?? 0
                )
            },
            saveSession: { session, isDraft in
                let outcome = try await container.shotTimerBridge.saveSession(
                    id: session.id,
                    title: session.title,
                    timestampEpochMillis: session.timestampEpochMillis,
                    totalTimeMillis: session.totalTimeMillis,
                    shotCount: Int32(clamping: session.shotCount),
                    firstShotMillis: session.firstShotMillis,
                    averageSplitMillis: session.averageSplitMillis,
                    bestSplitMillis: session.bestSplitMillis,
                    worstSplitMillis: session.worstSplitMillis,
                    hasParTime: session.parTimeMillis != nil,
                    parTimeMillis: session.parTimeMillis ?? 0,
                    sensitivityThreshold: session.sensitivityThreshold,
                    echoLockoutMs: Int32(clamping: session.echoLockoutMs),
                    rangeEnvironmentName: session.rangeEnvironment.rawValue,
                    operatingModeName: session.operatingMode.rawValue,
                    drillPresetName: session.drillPreset.rawValue,
                    fkProfileId: session.profileId,
                    profileName: session.profileName,
                    notes: session.notes,
                    shots: session.shots.map(SharedGraphContainer.toKotlinShotRecord),
                    hasStageTimeLimit: session.stageTimeLimitMillis != nil,
                    stageTimeLimitMillis: session.stageTimeLimitMillis ?? 0,
                    isDraft: isDraft
                )
                if !outcome.succeeded {
                    throw TargetOperationError(message: outcome.message)
                }
            },
            clearDraft: {
                let outcome = try await container.shotTimerBridge.clearDraft()
                if !outcome.succeeded {
                    throw TargetOperationError(message: outcome.message)
                }
            },
            deleteSession: { sessionId in
                let outcome = try await container.shotTimerBridge.deleteSession(sessionId: sessionId)
                if !outcome.succeeded {
                    throw TargetOperationError(message: outcome.message)
                }
            }
        )

        hitFactorClient = HitFactorClient(
            calculateHitFactor: { isMajor, aHits, cHits, dHits, misses, noShoots, procedurals, stageTimeSeconds in
                let score = container.graph.calculateHitFactorUseCase.invoke(
                    powerFactor: isMajor ? .major : .minor,
                    aHits: Int32(clamping: max(0, aHits)),
                    cHits: Int32(clamping: max(0, cHits)),
                    dHits: Int32(clamping: max(0, dHits)),
                    misses: Int32(clamping: max(0, misses)),
                    noShoots: Int32(clamping: max(0, noShoots)),
                    procedurals: Int32(clamping: max(0, procedurals)),
                    stageTimeSeconds: stageTimeSeconds
                )
                return HitFactorResultSnapshot(
                    hitFactor: score.hitFactor,
                    rawPoints: Int64(score.rawPoints),
                    totalHits: Int(score.totalHits)
                )
            },
            evaluate: { input in
                let score = container.graph.calculateHitFactorUseCase.invoke(
                    powerFactor: input.powerFactor == .major ? .major : .minor,
                    aHits: Int32(clamping: max(0, input.aHits)),
                    cHits: Int32(clamping: max(0, input.cHits)),
                    dHits: Int32(clamping: max(0, input.dHits)),
                    misses: Int32(clamping: max(0, input.misses)),
                    noShoots: Int32(clamping: max(0, input.noShoots)),
                    procedurals: Int32(clamping: max(0, input.procedurals)),
                    stageTimeSeconds: input.stageTimeSeconds
                )
                let tactical = container.graph.calculateTacticalBreakEvenUseCase.invoke(score: score)
                return HitFactorEvaluation(
                    hitFactor: score.hitFactor,
                    rawPoints: Int64(score.rawPoints),
                    maxPossiblePoints: Int64(score.maxPossiblePoints),
                    grossPoints: Int64(score.grossPoints),
                    totalPenalties: Int64(score.totalPenalties),
                    totalHits: Int(score.totalHits),
                    totalShots: Int(score.totalShots),
                    accuracyPercentage: score.accuracyPercentage,
                    pointsPercentage: score.pointsPercentage,
                    aPoints: score.aPointsLong,
                    cPoints: score.cPointsLong,
                    dPoints: score.dPointsLong,
                    missPenalties: score.missPenaltiesLong,
                    noShootPenalties: score.noShootPenaltiesLong,
                    proceduralPenalties: score.proceduralPenaltiesLong,
                    cToABreakEvenSeconds: tactical.cToABreakEvenSeconds,
                    missMakeupBreakEvenSeconds: tactical.missMakeupBreakEvenSeconds,
                    majorVsMinorDeltaPoints: Int(tactical.majorVsMinorDeltaPoints),
                    majorVsMinorDeltaHitFactor: tactical.majorVsMinorDeltaHitFactor
                )
            }
        )
    }
}
