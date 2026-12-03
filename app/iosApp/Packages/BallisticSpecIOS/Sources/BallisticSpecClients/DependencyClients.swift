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
}

extension HitFactorClient: TestDependencyKey {
    public static let testValue = Self()
    public static let previewValue = Self()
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
