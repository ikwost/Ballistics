import BallisticSpecDesignSystem
import ComposableArchitecture
import Foundation

@DependencyClient
public struct SettingsClient: Sendable {
    public var observeThemeSettings: @Sendable () -> AsyncStream<AppThemeSettings> = {
        AsyncStream { $0.finish() }
    }
    public var updateTheme: @Sendable (_ mode: BallisticThemeMode, _ nightVisionColor: BallisticNightVisionColor) async throws -> Void
    public var updateStartRoute: @Sendable (_ route: AppStartRoute) async throws -> Void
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
        updateTheme: { _, _ in },
        updateStartRoute: { _ in },
        resetSettings: {}
    )
}

@DependencyClient
public struct ProfileClient: Sendable {
    public var getFavoriteCount: @Sendable () async throws -> Int
    public var selectActiveProfile: @Sendable (_ id: String) async throws -> Void
}

extension ProfileClient: TestDependencyKey {
    public static let testValue = Self()
    public static let previewValue = Self(
        getFavoriteCount: { 0 },
        selectActiveProfile: { _ in }
    )
}

@DependencyClient
public struct BallisticsClient: Sendable {
    public var summarizeDefault: @Sendable () async throws -> BallisticSummary
}

extension BallisticsClient: TestDependencyKey {
    public static let testValue = Self()
    public static let previewValue = Self(
        summarizeDefault: { .empty }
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
