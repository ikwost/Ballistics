import BallisticSpecDesignSystem
import ComposableArchitecture
import Foundation

@DependencyClient
public struct SettingsClient: Sendable {
    public var observeThemeSettings: @Sendable () -> AsyncStream<AppThemeSettings> = {
        AsyncStream { $0.finish() }
    }
    public var observeUserSettings: @Sendable () -> AsyncStream<UserSettingsSnapshot> = {
        AsyncStream { $0.finish() }
    }
    public var allLanguages: @Sendable () -> [LanguageOption] = { LanguageOption.defaultOptions }
    public var searchLanguages: @Sendable (_ query: String) -> [LanguageOption] = { query in
        let clean = query.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !clean.isEmpty else { return LanguageOption.defaultOptions }
        return LanguageOption.defaultOptions.filter {
            $0.displayName.localizedCaseInsensitiveContains(clean)
                || $0.nativeName.localizedCaseInsensitiveContains(clean)
                || $0.code.localizedCaseInsensitiveContains(clean)
        }
    }
    public var updateTheme: @Sendable (_ mode: BallisticThemeMode, _ nightVisionColor: BallisticNightVisionColor) async throws -> Void
    public var updateLanguage: @Sendable (_ languageCode: String) async throws -> Void
    public var updateStartRoute: @Sendable (_ route: AppStartRoute) async throws -> Void
    public var updateKeepScreenOn: @Sendable (_ enabled: Bool) async throws -> Void
    public var applyUnitSystemPreset: @Sendable (_ system: BallisticMeasurementUnitSystem) async throws -> Void
    public var changeScaleUnit: @Sendable (_ unit: BallisticScaleUnit) async throws -> Void
    public var changeDistanceUnit: @Sendable (_ unit: BallisticDistanceUnit) async throws -> Void
    public var changeTurretIncrement: @Sendable (_ increment: BallisticTurretIncrement) async throws -> Void
    public var changeVelocityUnit: @Sendable (_ unit: BallisticVelocityUnit) async throws -> Void
    public var updateBulletWeightUnit: @Sendable (_ unit: BallisticBulletWeightUnit) async throws -> Void
    public var updateTemperatureUnit: @Sendable (_ unit: BallisticTemperatureUnit) async throws -> Void
    public var updatePressureUnit: @Sendable (_ unit: BallisticPressureUnit) async throws -> Void
    public var updateAltitudeUnit: @Sendable (_ unit: BallisticAltitudeUnit) async throws -> Void
    public var updateWindSpeedUnit: @Sendable (_ unit: BallisticWindSpeedUnit) async throws -> Void
    public var updateEnergyUnit: @Sendable (_ unit: BallisticEnergyUnit) async throws -> Void
    public var updateBulletDimensionUnit: @Sendable (_ unit: BallisticBulletDimensionUnit) async throws -> Void
    public var updateHideInlineMetricButtons: @Sendable (_ hide: Bool) async throws -> Void
    public var updateShowImpactNumbers: @Sendable (_ show: Bool) async throws -> Void
    public var updateHapticFeedback: @Sendable (_ enabled: Bool) async throws -> Void
    public var updateAutoMagnifier: @Sendable (_ enabled: Bool) async throws -> Void
    public var updateHighVisRangeHud: @Sendable (_ enabled: Bool) async throws -> Void
    public var resetSettings: @Sendable () async throws -> Void
}

extension SettingsClient: TestDependencyKey {
    public static let testValue = Self()
    public static let previewValue = Self(
        observeThemeSettings: {
            AsyncStream { continuation in
                continuation.yield(.default)
                continuation.finish()
            }
        },
        observeUserSettings: {
            AsyncStream { continuation in
                continuation.yield(.default)
                continuation.finish()
            }
        },
        allLanguages: { LanguageOption.defaultOptions },
        searchLanguages: { query in
            let clean = query.trimmingCharacters(in: .whitespacesAndNewlines)
            guard !clean.isEmpty else { return LanguageOption.defaultOptions }
            return LanguageOption.defaultOptions.filter {
                $0.displayName.localizedCaseInsensitiveContains(clean)
                    || $0.nativeName.localizedCaseInsensitiveContains(clean)
                    || $0.code.localizedCaseInsensitiveContains(clean)
            }
        },
        updateTheme: { _, _ in },
        updateLanguage: { _ in },
        updateStartRoute: { _ in },
        updateKeepScreenOn: { _ in },
        applyUnitSystemPreset: { _ in },
        changeScaleUnit: { _ in },
        changeDistanceUnit: { _ in },
        changeTurretIncrement: { _ in },
        changeVelocityUnit: { _ in },
        updateBulletWeightUnit: { _ in },
        updateTemperatureUnit: { _ in },
        updatePressureUnit: { _ in },
        updateAltitudeUnit: { _ in },
        updateWindSpeedUnit: { _ in },
        updateEnergyUnit: { _ in },
        updateBulletDimensionUnit: { _ in },
        updateHideInlineMetricButtons: { _ in },
        updateShowImpactNumbers: { _ in },
        updateHapticFeedback: { _ in },
        updateAutoMagnifier: { _ in },
        updateHighVisRangeHud: { _ in },
        resetSettings: {}
    )
}

@DependencyClient
public struct KeepScreenOnClient: Sendable {
    public var setEnabled: @Sendable (_ enabled: Bool) async -> Void
}

extension KeepScreenOnClient: TestDependencyKey {
    public static let testValue = Self()
    public static let previewValue = Self(
        setEnabled: { _ in }
    )
}

@DependencyClient
public struct ProfileClient: Sendable {
    public var getFavoriteCount: @Sendable () async throws -> Int
    public var observeFavorites: @Sendable () -> AsyncStream<[ShootingProfileSnapshot]> = {
        AsyncStream { $0.finish() }
    }
    public var observeActiveProfile: @Sendable () -> AsyncStream<ShootingProfileSnapshot?> = {
        AsyncStream { $0.finish() }
    }
    public var getProfileById: @Sendable (_ id: String) async throws -> ShootingProfileSnapshot?
    public var saveProfile: @Sendable (_ draft: ProfileDraftInput) async throws -> Void
    public var deleteProfile: @Sendable (_ id: String) async throws -> Bool
    public var selectActiveProfile: @Sendable (_ id: String) async throws -> Void
    public var copyImageToCache: @Sendable (_ sourceUriString: String, _ prefix: String) async throws -> String = { source, _ in source }
    public var calculateStability: @Sendable (
        _ bulletGrain: String,
        _ caliber: BallisticCaliber,
        _ bulletLengthInches: String,
        _ barrelTwistInches: String,
        _ velocityValue: String,
        _ isVelocityMps: Bool
    ) -> ProfileStabilityReadout = { _, _, _, _, _, _ in .empty }
    public var convertVelocityUnit: @Sendable (
        _ rawVelocity: String,
        _ currentIsMps: Bool,
        _ targetIsMps: Bool
    ) -> ProfileVelocityToggleSnapshot = { raw, _, target in
        ProfileVelocityToggleSnapshot(isVelocityMps: target, velocityValue: raw, conversionFailed: false)
    }
    public var defaultsForGunType: @Sendable (
        _ gunType: BallisticGunType,
        _ isVelocityMps: Bool,
        _ currentVelocity: String,
        _ currentBc: String,
        _ currentGrain: String
    ) -> ProfilePresetDefaultsSnapshot = { gunType, _, vel, bc, grain in
        ProfilePresetDefaultsSnapshot(
            caliber: .cal223Rem,
            turretIncrement: .moaQuarter,
            ammoPreset: .nato556M855,
            velocityValue: vel,
            ballisticCoefficient: bc,
            bulletGrain: grain,
            barrelTwistInches: String(gunType.baseSightHeightInches),
            bulletLengthInches: "0.85",
            stability: .empty
        )
    }
    public var defaultsForCaliber: @Sendable (
        _ caliber: BallisticCaliber,
        _ isVelocityMps: Bool,
        _ currentVelocity: String,
        _ currentBc: String,
        _ currentGrain: String
    ) -> ProfilePresetDefaultsSnapshot = { caliber, _, vel, bc, grain in
        ProfilePresetDefaultsSnapshot(
            caliber: caliber,
            turretIncrement: nil,
            ammoPreset: nil,
            velocityValue: vel,
            ballisticCoefficient: bc,
            bulletGrain: grain,
            barrelTwistInches: String(caliber.defaultTwistInches),
            bulletLengthInches: String(caliber.defaultBulletLengthInches),
            stability: .empty
        )
    }
    public var defaultsForAmmoPreset: @Sendable (
        _ preset: BallisticAmmoPreset,
        _ isVelocityMps: Bool
    ) -> ProfilePresetDefaultsSnapshot = { preset, isMps in
        ProfilePresetDefaultsSnapshot(
            caliber: .cal223Rem,
            turretIncrement: nil,
            ammoPreset: preset,
            velocityValue: String(Int((isMps ? preset.defaultMuzzleVelocityMps : (preset.defaultMuzzleVelocityMps / 0.3048)).rounded())),
            ballisticCoefficient: String(preset.defaultBCG1),
            bulletGrain: String(Int(preset.defaultGrain)),
            barrelTwistInches: "8.0",
            bulletLengthInches: "0.85",
            stability: .empty
        )
    }
}

extension ProfileClient: TestDependencyKey {
    public static let testValue = Self()
    public static let previewValue = Self(
        getFavoriteCount: { 0 },
        observeFavorites: { AsyncStream { $0.finish() } },
        observeActiveProfile: { AsyncStream { $0.finish() } },
        getProfileById: { _ in nil },
        saveProfile: { _ in },
        deleteProfile: { _ in true },
        selectActiveProfile: { _ in },
        copyImageToCache: { source, _ in source },
        calculateStability: { _, _, _, _, _, _ in
            ProfileStabilityReadout(factor: 1.85, classification: .optimal)
        },
        convertVelocityUnit: { raw, _, target in
            ProfileVelocityToggleSnapshot(isVelocityMps: target, velocityValue: raw, conversionFailed: false)
        },
        defaultsForGunType: { _, _, vel, bc, grain in
            ProfilePresetDefaultsSnapshot(
                caliber: .cal223Rem,
                turretIncrement: .moaHalf,
                ammoPreset: .nato556M855,
                velocityValue: vel,
                ballisticCoefficient: bc,
                bulletGrain: grain,
                barrelTwistInches: "8.0",
                bulletLengthInches: "0.85",
                stability: ProfileStabilityReadout(factor: 1.85, classification: .optimal)
            )
        },
        defaultsForCaliber: { caliber, _, vel, bc, grain in
            ProfilePresetDefaultsSnapshot(
                caliber: caliber,
                turretIncrement: nil,
                ammoPreset: nil,
                velocityValue: vel,
                ballisticCoefficient: bc,
                bulletGrain: grain,
                barrelTwistInches: String(caliber.defaultTwistInches),
                bulletLengthInches: String(caliber.defaultBulletLengthInches),
                stability: .empty
            )
        },
        defaultsForAmmoPreset: { preset, isMps in
            ProfilePresetDefaultsSnapshot(
                caliber: .cal223Rem,
                turretIncrement: nil,
                ammoPreset: preset,
                velocityValue: String(Int((isMps ? preset.defaultMuzzleVelocityMps : (preset.defaultMuzzleVelocityMps / 0.3048)).rounded())),
                ballisticCoefficient: String(preset.defaultBCG1),
                bulletGrain: String(Int(preset.defaultGrain)),
                barrelTwistInches: "8.0",
                bulletLengthInches: "0.85",
                stability: .empty
            )
        }
    )
}

@DependencyClient
public struct BallisticsClient: Sendable {
    public var summarizeDefault: @Sendable () async throws -> BallisticSummary
    public var resolveInitialRequest: @Sendable () async throws -> BallisticCalculationRequest = { .default }
    public var calculate: @Sendable (_ request: BallisticCalculationRequest) async throws -> BallisticTrajectorySnapshot
    public var encodeLiveCsv: @Sendable (_ request: BallisticCalculationRequest, _ columns: [BallisticTableColumn]) async throws -> String = { _, _ in "" }
    public var convertUnitSystem: @Sendable (_ request: BallisticCalculationRequest, _ target: BallisticMeasurementUnitSystem) -> BallisticCalculationRequest = { request, target in
        guard request.unitSystem != target else { return request }
        var converted = request
        converted.unitSystem = target
        return converted
    }
    public var parseCustomDistance: @Sendable (_ rawInput: String) -> Float? = { raw in
        guard let value = Float(raw.trimmingCharacters(in: .whitespacesAndNewlines)),
              value.isFinite, value > 0, value <= 2000
        else { return nil }
        return value
    }
}

extension BallisticsClient: TestDependencyKey {
    public static let testValue = Self()
    public static let previewValue = Self(
        summarizeDefault: { .empty },
        resolveInitialRequest: { .default },
        calculate: { request in
            BallisticTrajectorySnapshot(
                effectiveRequest: request,
                points: [],
                denseCurvePoints: [],
                nearZeroDistance: nil,
                farZeroDistance: request.zeroDistance,
                apexDistance: request.zeroDistance * 0.6,
                apexHeightDeviation: 0.4,
                defaultCsv: ""
            )
        },
        encodeLiveCsv: { _, _ in "DISTANCE_YD\r\n100\r\n" },
        convertUnitSystem: { request, target in
            guard request.unitSystem != target else { return request }
            var converted = request
            let factor: Float = target.isMetric ? 0.9144 : (1.0 / 0.9144)
            converted.zeroDistance = (request.zeroDistance * factor).rounded()
            converted.customDistances = request.customDistances.map { $0 * factor }
            converted.unitSystem = target
            return converted
        },
        parseCustomDistance: { raw in
            guard let value = Float(raw.trimmingCharacters(in: .whitespacesAndNewlines)),
                  value.isFinite, value > 0, value <= 2000
            else { return nil }
            return value
        }
    )
}

@DependencyClient
public struct TargetClient: Sendable {
    public var observeActiveCalibration: @Sendable () -> AsyncStream<ActiveCalibrationSnapshot?> = {
        AsyncStream { $0.finish() }
    }
    public var resetActiveCalibration: @Sendable () async throws -> Void
}

extension TargetClient: TestDependencyKey {
    public static let testValue = Self()
    public static let previewValue = Self(
        observeActiveCalibration: { AsyncStream { $0.finish() } },
        resetActiveCalibration: {}
    )
}

@DependencyClient
public struct SectorClient: Sendable {
    public var observeSectorCount: @Sendable () -> AsyncStream<Int> = {
        AsyncStream { $0.finish() }
    }
}

extension SectorClient: TestDependencyKey {
    public static let testValue = Self()
    public static let previewValue = Self(
        observeSectorCount: { AsyncStream { $0.finish() } }
    )
}

@DependencyClient
public struct ShotTimerClient: Sendable {
    public var observeSessionCount: @Sendable () -> AsyncStream<Int> = {
        AsyncStream { $0.finish() }
    }
}

extension ShotTimerClient: TestDependencyKey {
    public static let testValue = Self()
    public static let previewValue = Self(
        observeSessionCount: { AsyncStream { $0.finish() } }
    )
}

@DependencyClient
public struct HitFactorClient: Sendable {
    public var calculateHitFactor: @Sendable (
        _ isMajor: Bool,
        _ aHits: Int,
        _ cHits: Int,
        _ dHits: Int,
        _ misses: Int,
        _ noShoots: Int,
        _ procedurals: Int,
        _ stageTimeSeconds: Double
    ) -> HitFactorResultSnapshot = { _, _, _, _, _, _, _, _ in .zero }

    public var evaluate: @Sendable (_ input: HitFactorInput) -> HitFactorEvaluation = { _ in .zero }
}

extension HitFactorClient: TestDependencyKey {
    public static let testValue = Self()

    public static let previewValue: Self = {
        let previewEvaluate: @Sendable (HitFactorInput) -> HitFactorEvaluation = { input in
            let a = Int64(max(0, input.aHits))
            let c = Int64(max(0, input.cHits))
            let d = Int64(max(0, input.dHits))
            let m = Int64(max(0, input.misses))
            let ns = Int64(max(0, input.noShoots))
            let p = Int64(max(0, input.procedurals))
            let aPts = a * 5
            let cPts = c * (input.powerFactor == .major ? 4 : 3)
            let dPts = d * (input.powerFactor == .major ? 2 : 1)
            let mPen = m * 10
            let nsPen = ns * 10
            let pPen = p * 10
            let gross = aPts + cPts + dPts
            let penalties = mPen + nsPen + pPen
            let raw = max(0, gross - penalties)
            let hits = a + c + d
            let shots = hits + m
            let maxPts = shots * 5
            let validTime = input.stageTimeSeconds.isFinite && input.stageTimeSeconds >= 0.01
            let hf = validTime ? Double(raw) / input.stageTimeSeconds : 0.0
            let acc = shots > 0 ? (Double(hits) / Double(shots)) * 100.0 : 0.0
            let pct = maxPts > 0 ? (Double(raw) / Double(maxPts)) * 100.0 : 0.0
            let cToA = hf > 0.0 ? (input.powerFactor == .major ? 1.0 : 2.0) / hf : 0.0
            let missMakeup = hf > 0.0 ? 15.0 / hf : 0.0
            let minorNet = max(0, a * 5 + c * 3 + d - penalties)
            let majorNet = max(0, a * 5 + c * 4 + d * 2 - penalties)
            let deltaPts = Int(min(Int64(Int32.max), max(0, majorNet - minorNet)))
            let deltaHf = (input.stageTimeSeconds.isFinite && input.stageTimeSeconds > 0.0)
                ? Double(deltaPts) / input.stageTimeSeconds
                : 0.0

            return HitFactorEvaluation(
                hitFactor: hf,
                rawPoints: raw,
                maxPossiblePoints: maxPts,
                grossPoints: gross,
                totalPenalties: penalties,
                totalHits: Int(hits),
                totalShots: Int(shots),
                accuracyPercentage: acc,
                pointsPercentage: pct,
                aPoints: aPts,
                cPoints: cPts,
                dPoints: dPts,
                missPenalties: mPen,
                noShootPenalties: nsPen,
                proceduralPenalties: pPen,
                cToABreakEvenSeconds: cToA,
                missMakeupBreakEvenSeconds: missMakeup,
                majorVsMinorDeltaPoints: deltaPts,
                majorVsMinorDeltaHitFactor: deltaHf
            )
        }

        return Self(
            calculateHitFactor: { isMajor, aHits, cHits, dHits, misses, noShoots, procedurals, stageTimeSeconds in
                let result = previewEvaluate(
                    HitFactorInput(
                        powerFactor: isMajor ? .major : .minor,
                        aHits: aHits,
                        cHits: cHits,
                        dHits: dHits,
                        misses: misses,
                        noShoots: noShoots,
                        procedurals: procedurals,
                        stageTimeSeconds: stageTimeSeconds
                    )
                )
                return HitFactorResultSnapshot(
                    hitFactor: result.hitFactor,
                    rawPoints: result.rawPoints,
                    totalHits: result.totalHits
                )
            },
            evaluate: previewEvaluate
        )
    }()
}

public extension DependencyValues {
    var settingsClient: SettingsClient {
        get { self[SettingsClient.self] }
        set { self[SettingsClient.self] = newValue }
    }

    var keepScreenOnClient: KeepScreenOnClient {
        get { self[KeepScreenOnClient.self] }
        set { self[KeepScreenOnClient.self] = newValue }
    }

    var profileClient: ProfileClient {
        get { self[ProfileClient.self] }
        set { self[ProfileClient.self] = newValue }
    }

    var ballisticsClient: BallisticsClient {
        get { self[BallisticsClient.self] }
        set { self[BallisticsClient.self] = newValue }
    }

    var targetClient: TargetClient {
        get { self[TargetClient.self] }
        set { self[TargetClient.self] = newValue }
    }

    var sectorClient: SectorClient {
        get { self[SectorClient.self] }
        set { self[SectorClient.self] = newValue }
    }

    var shotTimerClient: ShotTimerClient {
        get { self[ShotTimerClient.self] }
        set { self[ShotTimerClient.self] = newValue }
    }

    var hitFactorClient: HitFactorClient {
        get { self[HitFactorClient.self] }
        set { self[HitFactorClient.self] = newValue }
    }
}
