import BallisticSpecClients
import ComposableArchitecture
import Foundation

@Reducer
public struct MatchManagementFeature {
    @ObservableState
    public struct State: Equatable {
        public var sectors: [MatchSectorSnapshot]
        public var selectedSectorId: String?
        public var windSpeedUnit: BallisticWindSpeedUnit
        public var distanceUnit: BallisticDistanceUnit
        public var hasLoaded: Bool

        // Create Match sheet
        public var isCreateMatchPresented: Bool
        public var newMatchName: String
        public var matchErrorKey: String?

        // Create Stage sheet
        public var createStageSectorId: String?
        public var newStageName: String
        public var newStageTimeLimit: String
        public var newStageDescription: String
        public var stageErrorKey: String?

        // Add Target Entry sheet
        public var addTargetCardId: String?
        public var newTargetLabel: String
        public var newTargetDistance: String
        public var newTargetIncline: String
        public var newTargetAzimuth: String
        public var newTargetWindSpeed: String
        public var newTargetWindClock: Float
        public var targetErrorKey: String?

        // QR Share / Import
        public var exportedMatchName: String?
        public var exportedMatchCode: String?
        public var isImportSheetPresented: Bool
        public var importCodeInput: String
        public var importErrorText: String?
        public var statusMessage: String?

        public var isMetricDistance: Bool { distanceUnit == .meters }

        public init(
            sectors: [MatchSectorSnapshot] = [],
            selectedSectorId: String? = nil,
            windSpeedUnit: BallisticWindSpeedUnit = .mps,
            distanceUnit: BallisticDistanceUnit = .meters,
            hasLoaded: Bool = false,
            isCreateMatchPresented: Bool = false,
            newMatchName: String = "",
            matchErrorKey: String? = nil,
            createStageSectorId: String? = nil,
            newStageName: String = "",
            newStageTimeLimit: String = "90",
            newStageDescription: String = "",
            stageErrorKey: String? = nil,
            addTargetCardId: String? = nil,
            newTargetLabel: String = "",
            newTargetDistance: String = "500",
            newTargetIncline: String = "0",
            newTargetAzimuth: String = "90",
            newTargetWindSpeed: String = "",
            newTargetWindClock: Float = 3,
            targetErrorKey: String? = nil,
            exportedMatchName: String? = nil,
            exportedMatchCode: String? = nil,
            isImportSheetPresented: Bool = false,
            importCodeInput: String = "",
            importErrorText: String? = nil,
            statusMessage: String? = nil
        ) {
            self.sectors = sectors
            self.selectedSectorId = selectedSectorId
            self.windSpeedUnit = windSpeedUnit
            self.distanceUnit = distanceUnit
            self.hasLoaded = hasLoaded
            self.isCreateMatchPresented = isCreateMatchPresented
            self.newMatchName = newMatchName
            self.matchErrorKey = matchErrorKey
            self.createStageSectorId = createStageSectorId
            self.newStageName = newStageName
            self.newStageTimeLimit = newStageTimeLimit
            self.newStageDescription = newStageDescription
            self.stageErrorKey = stageErrorKey
            self.addTargetCardId = addTargetCardId
            self.newTargetLabel = newTargetLabel
            self.newTargetDistance = newTargetDistance
            self.newTargetIncline = newTargetIncline
            self.newTargetAzimuth = newTargetAzimuth
            self.newTargetWindSpeed = newTargetWindSpeed
            self.newTargetWindClock = newTargetWindClock
            self.targetErrorKey = targetErrorKey
            self.exportedMatchName = exportedMatchName
            self.exportedMatchCode = exportedMatchCode
            self.isImportSheetPresented = isImportSheetPresented
            self.importCodeInput = importCodeInput
            self.importErrorText = importErrorText
            self.statusMessage = statusMessage
        }
    }

    public enum Action: Equatable {
        case task
        case sectorsUpdated([MatchSectorSnapshot])
        case unitPreferencesUpdated(BallisticDistanceUnit, BallisticWindSpeedUnit)
        case selectSector(String)
        case openCreateMatch
        case dismissCreateMatch
        case newMatchNameChanged(String)
        case confirmCreateMatch
        case deleteSector(String)
        case openCreateStage(sectorId: String)
        case dismissCreateStage
        case newStageNameChanged(String)
        case newStageTimeLimitChanged(String)
        case newStageDescriptionChanged(String)
        case confirmCreateStage
        case deleteStage(String)
        case openAddTarget(cardId: String)
        case dismissAddTarget
        case newTargetLabelChanged(String)
        case newTargetDistanceChanged(String)
        case newTargetInclineChanged(String)
        case newTargetAzimuthChanged(String)
        case newTargetWindSpeedChanged(String)
        case newTargetWindClockChanged(Float)
        case confirmAddTarget
        case deleteTargetEntry(String)
        case exportMatchTapped(MatchSectorSnapshot)
        case exportSucceeded(name: String, code: String)
        case exportFailed(String)
        case dismissExportSheet
        case openImportSheet
        case dismissImportSheet
        case importCodeInputChanged(String)
        case confirmImportMatch
        case importSucceeded(MatchImportSummary)
        case importFailed(String)
        case engageStageTapped(MatchStageSnapshot)
        case dismissStatusMessage
        case delegate(Delegate)

        public enum Delegate: Equatable {
            case loadStageIntoSniper(MatchStageHandoffPayload)
        }
    }

    private enum CancelID: Hashable, Sendable {
        case sectorsObservation
        case settingsObservation
    }

    @Dependency(\.sectorClient) var sectorClient
    @Dependency(\.settingsClient) var settingsClient

    public init() {}

    public var body: some ReducerOf<Self> {
        Reduce { state, action in
            switch action {
            case .task:
                let sector = sectorClient
                let settings = settingsClient
                let observeSectors = Effect<Action>.run { send in
                    for await list in sector.observeSectorsWithStages() {
                        await send(.sectorsUpdated(list))
                    }
                }
                .cancellable(id: CancelID.sectorsObservation, cancelInFlight: true)

                let observeSettings = Effect<Action>.run { send in
                    for await snapshot in settings.observeUserSettings() {
                        await send(.unitPreferencesUpdated(snapshot.distanceUnit, snapshot.windSpeedUnit))
                    }
                }
                .cancellable(id: CancelID.settingsObservation, cancelInFlight: true)

                return .merge(observeSectors, observeSettings)

            case let .sectorsUpdated(list):
                state.hasLoaded = true
                state.sectors = list
                if let currentId = state.selectedSectorId,
                   list.contains(where: { $0.id == currentId }) {
                    return .none
                }
                state.selectedSectorId = list.first?.id
                return .none

            case let .unitPreferencesUpdated(dist, wind):
                state.distanceUnit = dist
                state.windSpeedUnit = wind
                return .none

            case let .selectSector(id):
                state.selectedSectorId = id
                return .none

            case .openCreateMatch:
                state.newMatchName = ""
                state.matchErrorKey = nil
                state.isCreateMatchPresented = true
                return .none

            case .dismissCreateMatch:
                state.isCreateMatchPresented = false
                return .none

            case let .newMatchNameChanged(name):
                state.newMatchName = name
                state.matchErrorKey = nil
                return .none

            case .confirmCreateMatch:
                let trimmed = state.newMatchName.trimmingCharacters(in: .whitespacesAndNewlines)
                guard !trimmed.isEmpty else {
                    state.matchErrorKey = "match_name_empty_error"
                    return .none
                }
                state.isCreateMatchPresented = false
                let client = sectorClient
                return .run { send in
                    if let createdId = try? await client.createSector(trimmed) {
                        await send(.selectSector(createdId))
                    }
                }

            case let .deleteSector(sectorId):
                let client = sectorClient
                return .run { _ in
                    try? await client.deleteSector(sectorId)
                }

            case let .openCreateStage(sectorId):
                state.createStageSectorId = sectorId
                state.newStageName = ""
                state.newStageTimeLimit = "90"
                state.newStageDescription = ""
                state.stageErrorKey = nil
                return .none

            case .dismissCreateStage:
                state.createStageSectorId = nil
                return .none

            case let .newStageNameChanged(name):
                state.newStageName = name
                state.stageErrorKey = nil
                return .none

            case let .newStageTimeLimitChanged(limit):
                state.newStageTimeLimit = limit
                state.stageErrorKey = nil
                return .none

            case let .newStageDescriptionChanged(desc):
                state.newStageDescription = desc
                return .none

            case .confirmCreateStage:
                guard let sectorId = state.createStageSectorId else { return .none }
                let trimmedName = state.newStageName.trimmingCharacters(in: .whitespacesAndNewlines)
                guard !trimmedName.isEmpty else {
                    state.stageErrorKey = "match_stage_name_empty_error"
                    return .none
                }
                guard let seconds = Int(state.newStageTimeLimit.trimmingCharacters(in: .whitespacesAndNewlines)),
                      seconds >= 1, seconds <= 3600 else {
                    state.stageErrorKey = "match_time_limit_range_error"
                    return .none
                }
                let description = state.newStageDescription
                state.createStageSectorId = nil
                let client = sectorClient
                return .run { _ in
                    _ = try? await client.createStage(sectorId, trimmedName, seconds, description, "DOPE Card")
                }

            case let .deleteStage(stageId):
                let client = sectorClient
                return .run { _ in
                    try? await client.deleteStage(stageId)
                }

            case let .openAddTarget(cardId):
                state.addTargetCardId = cardId
                state.newTargetLabel = ""
                state.newTargetDistance = "500"
                state.newTargetIncline = "0"
                state.newTargetAzimuth = "90"
                state.newTargetWindSpeed = ""
                state.newTargetWindClock = 3
                state.targetErrorKey = nil
                return .none

            case .dismissAddTarget:
                state.addTargetCardId = nil
                return .none

            case let .newTargetLabelChanged(label):
                state.newTargetLabel = label
                state.targetErrorKey = nil
                return .none

            case let .newTargetDistanceChanged(dist):
                state.newTargetDistance = dist
                state.targetErrorKey = nil
                return .none

            case let .newTargetInclineChanged(incline):
                state.newTargetIncline = incline
                state.targetErrorKey = nil
                return .none

            case let .newTargetAzimuthChanged(azimuth):
                state.newTargetAzimuth = azimuth
                state.targetErrorKey = nil
                return .none

            case let .newTargetWindSpeedChanged(speed):
                state.newTargetWindSpeed = speed
                state.targetErrorKey = nil
                return .none

            case let .newTargetWindClockChanged(clock):
                state.newTargetWindClock = clock
                return .none

            case .confirmAddTarget:
                guard let cardId = state.addTargetCardId else { return .none }
                let trimmedLabel = state.newTargetLabel.trimmingCharacters(in: .whitespacesAndNewlines)
                guard !trimmedLabel.isEmpty else {
                    state.targetErrorKey = "match_target_empty_error"
                    return .none
                }
                guard let distInput = Self.parseLocaleUsFloat(state.newTargetDistance), distInput >= 1, distInput <= 5000 else {
                    state.targetErrorKey = "match_invalid_number_error"
                    return .none
                }
                let distanceMeters = state.isMetricDistance ? distInput : (distInput * 0.9144)

                guard let incline = Self.parseLocaleUsFloat(state.newTargetIncline), incline >= -89, incline <= 89 else {
                    state.targetErrorKey = "match_incline_range_error"
                    return .none
                }
                guard let azimuth = Self.parseLocaleUsFloat(state.newTargetAzimuth), azimuth >= 0, azimuth <= 360 else {
                    state.targetErrorKey = "match_azimuth_range_error"
                    return .none
                }

                let normalizedWind = state.newTargetWindSpeed
                    .trimmingCharacters(in: .whitespacesAndNewlines)
                    .replacingOccurrences(of: ",", with: ".")
                let parsedWind = sectorClient.parseWindSpeed(normalizedWind, state.windSpeedUnit)
                guard parsedWind.isValid else {
                    state.targetErrorKey = "match_wind_range_error"
                    return .none
                }

                let windClock: Float? = parsedWind.canonicalMps != nil ? state.newTargetWindClock : nil
                state.addTargetCardId = nil
                let client = sectorClient
                return .run { _ in
                    _ = try? await client.addTargetEntry(
                        cardId,
                        trimmedLabel,
                        distanceMeters,
                        incline,
                        azimuth,
                        parsedWind.canonicalMps,
                        windClock
                    )
                }

            case let .deleteTargetEntry(entryId):
                let client = sectorClient
                return .run { _ in
                    try? await client.deleteTargetEntry(entryId)
                }

            case let .exportMatchTapped(sector):
                let client = sectorClient
                let sectorName = sector.name
                let sectorId = sector.id
                return .run { send in
                    do {
                        let code = try await client.exportSectorCode(sectorId)
                        await send(.exportSucceeded(name: sectorName, code: code))
                    } catch {
                        await send(.exportFailed(error.localizedDescription))
                    }
                }

            case let .exportSucceeded(name, code):
                state.exportedMatchName = name
                state.exportedMatchCode = code
                return .none

            case let .exportFailed(msg):
                state.statusMessage = msg
                return .none

            case .dismissExportSheet:
                state.exportedMatchName = nil
                state.exportedMatchCode = nil
                return .none

            case .openImportSheet:
                state.importCodeInput = ""
                state.importErrorText = nil
                state.isImportSheetPresented = true
                return .none

            case .dismissImportSheet:
                state.isImportSheetPresented = false
                return .none

            case let .importCodeInputChanged(raw):
                state.importCodeInput = raw
                state.importErrorText = nil
                return .none

            case .confirmImportMatch:
                let trimmed = state.importCodeInput.trimmingCharacters(in: .whitespacesAndNewlines)
                guard trimmed.hasPrefix("BSPEC1:") else {
                    state.importErrorText = "match_import_prefix_error"
                    return .none
                }
                let client = sectorClient
                return .run { send in
                    do {
                        let summary = try await client.importSectorCode(trimmed)
                        await send(.importSucceeded(summary))
                    } catch {
                        await send(.importFailed(error.localizedDescription))
                    }
                }

            case let .importSucceeded(summary):
                state.isImportSheetPresented = false
                state.selectedSectorId = summary.sectorId
                state.statusMessage = summary.sectorName
                return .none

            case let .importFailed(msg):
                state.importErrorText = msg
                return .none

            case let .engageStageTapped(stage):
                let payload = MatchStageHandoffPayload(
                    stageName: stage.name,
                    entries: stage.allEntries
                )
                return .send(.delegate(.loadStageIntoSniper(payload)))

            case .dismissStatusMessage:
                state.statusMessage = nil
                return .none

            case .delegate:
                return .none
            }
        }
    }

    public static func parseLocaleUsFloat(_ raw: String) -> Float? {
        let normalized = raw.trimmingCharacters(in: .whitespacesAndNewlines)
            .replacingOccurrences(of: ",", with: ".")
        guard let value = Float(normalized), value.isFinite else { return nil }
        return value
    }
}
