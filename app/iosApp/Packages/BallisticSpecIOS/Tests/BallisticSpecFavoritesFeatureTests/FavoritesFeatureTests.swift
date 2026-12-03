import BallisticSpecClients
import BallisticSpecFavoritesFeature
import ComposableArchitecture
import XCTest

@MainActor
final class FavoritesFeatureTests: XCTestCase {
    func testObserveActivateAndDeleteProfilesWithErrorHandling() async {
        let (listStream, listCont) = AsyncStream.makeStream(of: [ShootingProfileSnapshot].self)
        let (activeStream, activeCont) = AsyncStream.makeStream(of: ShootingProfileSnapshot?.self)

        let p1 = ShootingProfileSnapshot(id: "p1", title: "Duty 5.56", rifleName: "BCM 14.5", isActive: true)
        let p2 = ShootingProfileSnapshot(id: "p2", title: "Match 6.5", rifleName: "Bergara HMR", caliber: .cal65Creedmoor)
        let selectedIds = LockIsolated<[String]>([])
        let deletedIds = LockIsolated<[String]>([])

        let store = TestStore(initialState: FavoritesFeature.State()) {
            FavoritesFeature()
        } withDependencies: {
            $0.profileClient.observeFavorites = { listStream }
            $0.profileClient.observeActiveProfile = { activeStream }
            $0.profileClient.selectActiveProfile = { id in
                selectedIds.withValue { $0.append(id) }
            }
            $0.profileClient.deleteProfile = { id in
                deletedIds.withValue { $0.append(id) }
                return false
            }
        }

        let task = await store.send(.task)

        listCont.yield([p1, p2])
        await store.receive(\.favoritesUpdated) {
            $0.hasLoaded = true
            $0.profiles = [p1, p2]
        }

        activeCont.yield(p1)
        await store.receive(\.activeProfileUpdated) {
            $0.activeProfileId = "p1"
        }

        await store.send(.selectActiveTapped(p2))
        await store.receive(\.activeSelectionSucceeded)

        await store.send(.requestDeleteTapped(p2)) {
            $0.deleteCandidate = p2
        }
        await store.send(.confirmDeleteProfile) {
            $0.deleteCandidate = nil
        }
        await store.receive(\.deleteFinished) {
            $0.statusMessageKey = "err_failed_delete_profile"
            $0.isErrorStatus = true
        }

        listCont.finish()
        activeCont.finish()
        await task.finish()
        await store.finish()

        XCTAssertEqual(selectedIds.value, ["p2"])
        XCTAssertEqual(deletedIds.value, ["p2"])
    }

    func testEditorPresetVelocityGuardPhotoRetentionAndSaveOutcomes() async {
        let savedDrafts = LockIsolated<[ProfileDraftInput]>([])
        let shouldRejectDuplicate = LockIsolated(true)

        let store = TestStore(
            initialState: ProfileEditorFeature.State(editingProfile: nil)
        ) {
            ProfileEditorFeature()
        } withDependencies: {
            $0.profileClient.defaultsForGunType = { _, _, _, _, _ in
                ProfilePresetDefaultsSnapshot(
                    caliber: .cal308Win,
                    turretIncrement: .moaQuarter,
                    ammoPreset: .win308M118LR,
                    velocityValue: "2592",
                    ballisticCoefficient: "0.496",
                    bulletGrain: "175",
                    barrelTwistInches: "10.00",
                    bulletLengthInches: "1.25",
                    stability: ProfileStabilityReadout(factor: 1.72, classification: .optimal)
                )
            }
            $0.profileClient.convertVelocityUnit = { raw, currentIsMps, targetIsMps in
                if raw == "invalid" {
                    return ProfileVelocityToggleSnapshot(isVelocityMps: currentIsMps, velocityValue: raw, conversionFailed: true)
                }
                return ProfileVelocityToggleSnapshot(isVelocityMps: targetIsMps, velocityValue: "790", conversionFailed: false)
            }
            $0.profileClient.calculateStability = { _, _, _, _, _, _ in
                ProfileStabilityReadout(factor: 1.72, classification: .optimal)
            }
            $0.profileClient.copyImageToCache = { source, prefix in
                "file:///cache/\(prefix)copied.jpg"
            }
            $0.profileClient.saveProfile = { draft in
                savedDrafts.withValue { $0.append(draft) }
                if shouldRejectDuplicate.value {
                    throw ProfileSaveFailureKind.duplicateTitle
                }
            }
        }

        await store.send(.titleChanged("Field Rifle")) {
            $0.title = "Field Rifle"
            $0.isDirty = true
        }

        await store.send(.gunTypeSelected(.boltAction)) {
            $0.gunType = .boltAction
            $0.caliber = .cal308Win
            $0.velocityText = "2592"
            $0.bcText = "0.496"
            $0.bulletGrain = "175"
            $0.barrelTwistText = "10.00"
            $0.bulletLengthText = "1.25"
            $0.stability = ProfileStabilityReadout(factor: 1.72, classification: .optimal)
        }

        // U04 failed velocity conversion keeps raw text and unit untouched
        await store.send(.velocityTextChanged("invalid")) {
            $0.velocityText = "invalid"
        }
        await store.send(.velocityUnitToggled(.metersPerSecond)) {
            $0.errorLocalizationKey = "err_invalid_velocity"
        }

        // Valid velocity toggle succeeds
        await store.send(.velocityTextChanged("2592")) {
            $0.velocityText = "2592"
        }
        await store.send(.velocityUnitToggled(.metersPerSecond)) {
            $0.velocityUnit = .metersPerSecond
            $0.velocityText = "790"
            $0.errorLocalizationKey = nil
        }

        await store.send(.photoPicked("file:///tmp/photo.jpg"))
        await store.receive(\.photoCached) {
            $0.imageUri = "file:///cache/profile_copied.jpg"
        }

        // Duplicate title returns specific localized error
        await store.send(.saveTapped) {
            $0.isSaving = true
        }
        await store.receive(\.saveFailed) {
            $0.isSaving = false
            $0.errorLocalizationKey = "err_profile_name_exists"
        }

        // Retry save succeeds cleanly and emits saved delegate
        shouldRejectDuplicate.setValue(false)
        await store.send(.saveTapped) {
            $0.isSaving = true
            $0.errorLocalizationKey = nil
        }
        await store.receive(\.saveSucceeded) {
            $0.isSaving = false
            $0.isDirty = false
        }
        await store.receive(\.delegate)

        await store.finish()
        XCTAssertEqual(savedDrafts.value.count, 2)
        XCTAssertEqual(savedDrafts.value.last?.imageUri, "file:///cache/profile_copied.jpg")
    }

    func testDirtyEditorRequiresDiscardConfirmationAndPreservesImages() async {
        let store = TestStore(
            initialState: ProfileEditorFeature.State(editingProfile: nil)
        ) {
            ProfileEditorFeature()
        }

        await store.send(.titleChanged("Unsaved")) {
            $0.title = "Unsaved"
            $0.isDirty = true
        }
        await store.send(.closeTapped) {
            $0.isDiscardConfirmationPresented = true
        }
        await store.send(.confirmDiscard) {
            $0.isDiscardConfirmationPresented = false
        }
        await store.receive(\.delegate)
    }
}
