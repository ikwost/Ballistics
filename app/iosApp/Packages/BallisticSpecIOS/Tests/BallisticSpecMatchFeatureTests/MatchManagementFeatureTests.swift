import BallisticSpecClients
import BallisticSpecMatchFeature
import ComposableArchitecture
import XCTest

@MainActor
final class MatchManagementFeatureTests: XCTestCase {
    func testSectorStageTargetCrudAndStrictWindValidation() async {
        let (stream, continuation) = AsyncStream.makeStream(of: [MatchSectorSnapshot].self)
        let createdSectors = LockIsolated<[String]>([])
        let addedEntries = LockIsolated<[(String, Float, Float?)]>([])

        let sampleEntry = MatchTargetEntrySnapshot(
            id: "e1",
            cardId: "c1",
            label: "T1",
            distanceMeters: 500,
            windSpeedMps: 4.5,
            windDirectionClock: 3
        )
        let sampleStage = MatchStageSnapshot(
            id: "st1",
            sectorId: "s1",
            name: "Rooftop",
            timeLimitSeconds: 90,
            cards: [MatchTargetCardSnapshot(id: "c1", stageId: "st1", entries: [sampleEntry])]
        )
        let sampleSector = MatchSectorSnapshot(id: "s1", name: "PRS Finale", stages: [sampleStage])

        let store = TestStore(initialState: MatchManagementFeature.State()) {
            MatchManagementFeature()
        } withDependencies: {
            $0.settingsClient.observeUserSettings = { AsyncStream { $0.finish() } }
            $0.sectorClient.observeSectorsWithStages = { stream }
            $0.sectorClient.createSector = { name in
                createdSectors.withValue { $0.append(name) }
                return "s1"
            }
            $0.sectorClient.parseWindSpeed = { raw, _ in
                if raw == "75" {
                    return MatchWindParseResult(isValid: false, canonicalMps: nil, formattedDisplay: raw)
                }
                return MatchWindParseResult(isValid: true, canonicalMps: Float(raw), formattedDisplay: raw)
            }
            $0.sectorClient.addTargetEntry = { _, label, dist, _, _, wind, _ in
                addedEntries.withValue { $0.append((label, dist, wind)) }
                return "e1"
            }
        }

        let task = await store.send(.task)
        continuation.yield([sampleSector])
        await store.receive(\.sectorsUpdated) {
            $0.hasLoaded = true
            $0.sectors = [sampleSector]
            $0.selectedSectorId = "s1"
        }

        await store.send(.openCreateMatch) {
            $0.isCreateMatchPresented = true
        }
        await store.send(.newMatchNameChanged("   ")) {
            $0.newMatchName = "   "
        }
        await store.send(.confirmCreateMatch) {
            $0.matchErrorKey = "match_name_empty_error"
        }
        await store.send(.newMatchNameChanged("NRL Hunter")) {
            $0.newMatchName = "NRL Hunter"
            $0.matchErrorKey = nil
        }
        await store.send(.confirmCreateMatch) {
            $0.isCreateMatchPresented = false
        }
        await store.receive(\.selectSector)

        await store.send(.openAddTarget(cardId: "c1")) {
            $0.addTargetCardId = "c1"
        }
        await store.send(.newTargetLabelChanged("T2")) {
            $0.newTargetLabel = "T2"
        }
        await store.send(.newTargetWindSpeedChanged("75")) {
            $0.newTargetWindSpeed = "75"
        }
        await store.send(.confirmAddTarget) {
            $0.targetErrorKey = "match_wind_range_error"
        }
        await store.send(.newTargetWindSpeedChanged("8.5")) {
            $0.newTargetWindSpeed = "8.5"
            $0.targetErrorKey = nil
        }
        await store.send(.confirmAddTarget) {
            $0.addTargetCardId = nil
        }

        await store.send(.engageStageTapped(sampleStage))
        await store.receive(\.delegate)

        continuation.finish()
        await task.finish()
        await store.finish()

        XCTAssertEqual(createdSectors.value, ["NRL Hunter"])
        XCTAssertEqual(addedEntries.value.count, 1)
        XCTAssertEqual(addedEntries.value.first?.0, "T2")
        XCTAssertEqual(addedEntries.value.first?.2, 8.5)
    }

    func testQrExportAndImportValidateBspecPrefix() async {
        let sector = MatchSectorSnapshot(id: "s1", name: "Match 1")
        let store = TestStore(
            initialState: MatchManagementFeature.State(sectors: [sector], selectedSectorId: "s1")
        ) {
            MatchManagementFeature()
        } withDependencies: {
            $0.sectorClient.exportSectorCode = { _ in "BSPEC1:encodedPayload" }
            $0.sectorClient.importSectorCode = { _ in MatchImportSummary(sectorId: "s2", sectorName: "Imported Match") }
        }

        await store.send(.exportMatchTapped(sector))
        await store.receive(\.exportSucceeded) {
            $0.exportedMatchName = "Match 1"
            $0.exportedMatchCode = "BSPEC1:encodedPayload"
        }
        await store.send(.dismissExportSheet) {
            $0.exportedMatchName = nil
            $0.exportedMatchCode = nil
        }

        await store.send(.openImportSheet) {
            $0.isImportSheetPresented = true
        }
        await store.send(.importCodeInputChanged("INVALID")) {
            $0.importCodeInput = "INVALID"
        }
        await store.send(.confirmImportMatch) {
            $0.importErrorText = "match_import_prefix_error"
        }
        await store.send(.importCodeInputChanged("BSPEC1:encodedPayload")) {
            $0.importCodeInput = "BSPEC1:encodedPayload"
            $0.importErrorText = nil
        }
        await store.send(.confirmImportMatch)
        await store.receive(\.importSucceeded) {
            $0.isImportSheetPresented = false
            $0.selectedSectorId = "s2"
            $0.statusMessage = "Imported Match"
        }
    }
}
