import BallisticSpecClients
@testable import BallisticSpecTargetFeature
import ComposableArchitecture
import XCTest

@MainActor
final class TargetFeatureTests: XCTestCase {
    func testCalibrationAimImpactWorkflowAndModeGuards() async {
        let computedResult = TargetShotGroupResultSnapshot(
            extremeSpreadInches: 0.85,
            extremeSpreadMOA: 0.81,
            extremeSpreadMIL: 0.24,
            meanPointOfImpactXInches: 0.1,
            meanPointOfImpactYInches: -0.2,
            elevationOffsetMOA: -0.2,
            windageOffsetMOA: 0.1,
            elevationClicks: 1,
            windageClicks: 0,
            turretIncrement: .moaQuarter,
            shotCount: 3,
            meanRadiusInches: 0.41,
            stringing: .uniform
        )
        let savedCalled = LockIsolated(false)

        let store = TestStore(
            initialState: TargetFeature.State(targetImageUri: "file:///tmp/target.jpg")
        ) {
            TargetFeature()
        } withDependencies: {
            $0.uuid = .incrementing
            $0.targetClient = .previewValue
            $0.targetClient.calculateGroup = { _, _, _, _ in computedResult }
            $0.targetClient.saveTargetSession = { _, _, _ in
                savedCalled.withValue { $0 = true }
            }
        }

        // Cannot switch to markImpacts before calibration P1 & P2 exist
        await store.send(.modeSelected(.markImpacts)) {
            $0.statusMessageKey = "msg_calibrate_scale_first"
        }

        // Place P1 & P2
        await store.send(.canvasTapped(NormalizedImagePoint(x: 0.2, y: 0.5))) {
            $0.calibration.referenceP1 = NormalizedImagePoint(x: 0.2, y: 0.5)
        }
        await store.send(.canvasTapped(NormalizedImagePoint(x: 0.4, y: 0.5))) {
            $0.calibration.referenceP2 = NormalizedImagePoint(x: 0.4, y: 0.5)
        }

        // Now markImpacts redirects to setAimPoint until aim point exists
        await store.send(.modeSelected(.markImpacts)) {
            $0.mode = .setAimPoint
            $0.statusMessageKey = "calibrated_success_subtitle"
        }

        // Placing aim point transitions automatically into markImpacts
        let aim = NormalizedImagePoint(x: 0.5, y: 0.5)
        await store.send(.canvasTapped(aim)) {
            $0.groups[0].aimPoint = aim
            $0.calibration.aimPoint = aim
            $0.mode = .markImpacts
        }

        // Tapping an impact triggers async group calculation
        await store.send(.canvasTapped(NormalizedImagePoint(x: 0.55, y: 0.48))) {
            $0.groups[0].impacts = [TargetImpactPoint(id: "00000000-0000-0000-0000-000000000000", x: 0.55, y: 0.48)]
        }
        await store.receive(\.groupCalculated) {
            $0.groups[0].result = computedResult
        }

        // Save session
        await store.send(.saveSessionTapped) {
            $0.isSavingSession = true
        }
        await store.receive(\.saveSessionSucceeded) {
            $0.isSavingSession = false
            $0.statusMessageKey = "msg_session_saved"
        }
        XCTAssertTrue(savedCalled.value)

        // Undo impact back to 0 clears result
        await store.send(.undoLastImpact) {
            $0.groups[0].impacts = []
            $0.groups[0].result = nil
        }
    }

    func testManualPerspectiveCropAndRotation() async {
        let store = TestStore(
            initialState: TargetFeature.State(targetImageUri: "file:///tmp/raw.jpg")
        ) {
            TargetFeature()
        } withDependencies: {
            $0.targetClient = .previewValue
            $0.targetClient.cropTargetDocument = { _, _, _, _, _, _ in "file:///tmp/cropped.jpg" }
        }

        await store.send(.enterCropMode(canvasWidth: 400, canvasHeight: 400)) {
            $0.isCropMode = true
        }
        await store.send(.approveCrop(canvasWidth: 400, canvasHeight: 400)) {
            $0.isCropping = true
        }
        await store.receive(\.cropSucceeded) {
            $0.isCropMode = false
            $0.isCropping = false
            $0.targetImageUri = "file:///tmp/cropped.jpg"
            $0.statusMessageKey = "msg_scanned_cropped"
        }

        await store.send(.rotate90Tapped(canvasWidth: 400, canvasHeight: 400)) {
            $0.imageRotationDegrees = 90
        }
    }
}
