import BallisticSpecClients
import BallisticSpecDesignSystem
import BallisticSpecLocalization
import ComposableArchitecture
import Foundation
import Shared

public final class SharedGraphContainer: @unchecked Sendable {
    public let graph: any IosAppGraph
    public let settingsBridge: IosSettingsBridge
    public let trajectoryBridge: IosTrajectoryBridge

    private init(graph: any IosAppGraph) {
        self.graph = graph
        self.settingsBridge = IosSettingsBridge(graph: graph)
        self.trajectoryBridge = IosTrajectoryBridge(graph: graph)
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
        try await graph.close()
    }

    public func sampleMappedStringKeys() -> [AppStringKey] {
        settingsBridge.sampleStringKeys().map(Self.mapStringKey)
    }

    public static func mapThemeSettings(_ settings: UserSettings) -> AppThemeSettings {
        AppThemeSettings(
            themeMode: toSwiftThemeMode(settings.themeMode),
            nightVisionColor: toSwiftNightVisionColor(settings.nightVisionColor),
            startRoute: toSwiftStartRoute(settings.startScreen),
            keepScreenOn: settings.keepScreenOn
        )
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
            updateTheme: { mode, color in
                try await container.settingsBridge.updateTheme(
                    themeMode: SharedGraphContainer.toKotlinThemeMode(mode),
                    nightVisionColor: SharedGraphContainer.toKotlinNightVisionColor(color)
                )
            },
            updateStartRoute: { route in
                try await container.settingsBridge.updateStartScreen(
                    startScreen: SharedGraphContainer.toKotlinStartScreen(route)
                )
            },
            resetSettings: {
                try await container.settingsBridge.resetUserSettings()
            }
        )

        profileClient = ProfileClient(
            getFavoriteCount: {
                for await profiles in container.graph.getFavoritesUseCase.invoke() {
                    return profiles.count
                }
                return 0
            },
            selectActiveProfile: { id in
                let profile = try await container.graph.getProfileByIdUseCase.invoke(id: id)
                _ = try await container.graph.selectActiveProfileUseCase.invoke(profile: profile)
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
                container.graph.resetActiveCalibrationUseCase.invoke()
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
            }
        )

        shotTimerClient = ShotTimerClient(
            observeSessionCount: {
                AsyncStream { continuation in
                    let task = Task {
                        for await sessions in container.graph.observeShotTimerSessionsUseCase.invoke() {
                            continuation.yield(sessions.count)
                        }
                        continuation.finish()
                    }
                    continuation.onTermination = { _ in
                        task.cancel()
                    }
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
