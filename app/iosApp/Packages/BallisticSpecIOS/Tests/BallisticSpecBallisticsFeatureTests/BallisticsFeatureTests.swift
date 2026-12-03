import BallisticSpecBallisticsFeature
import BallisticSpecClients
import ComposableArchitecture
import XCTest

@MainActor
final class BallisticsFeatureTests: XCTestCase {
    func testTaskResolvesInitialRequestCalculatesTrajectoryAndUpdatesEnergyUnit() async {
        let (settingsStream, continuation) = AsyncStream.makeStream(of: UserSettingsSnapshot.self)
        let resolvedRequest = BallisticCalculationRequest(
            ammoPreset: .win308M118LR,
            zeroDistance: 200,
            muzzleVelocityMps: 790,
            ballisticCoefficientG1: 0.496,
            sightHeightInches: 1.50,
            riserHeightInches: 0,
            bulletWeightGrains: 175,
            unitSystem: .imperial
        )
        let samplePoint = TrajectoryPointSnapshot(
            distance: 200,
            deviationCm: 0,
            deviationInches: 0,
            elevationMOA: 0,
            elevationMIL: 0,
            turretClicksQuarterMOA: 0,
            turretClicksTenthMIL: 0,
            remainingVelocityMps: 700,
            remainingVelocityFps: 2296,
            energyJoules: 2777,
            flightTimeMs: 260,
            isZeroDistance: true
        )
        let expectedSnapshot = BallisticTrajectorySnapshot(
            effectiveRequest: resolvedRequest,
            points: [samplePoint],
            denseCurvePoints: [],
            nearZeroDistance: 35,
            farZeroDistance: 200,
            apexDistance: 112,
            apexHeightDeviation: 2.1,
            defaultCsv: "DISTANCE_YD,ENERGY_J\r\n200,2777\r\n"
        )

        let store = TestStore(initialState: BallisticsFeature.State()) {
            BallisticsFeature()
        } withDependencies: {
            $0.settingsClient.observeUserSettings = { settingsStream }
            $0.ballisticsClient.resolveInitialRequest = { resolvedRequest }
            $0.ballisticsClient.calculate = { _ in expectedSnapshot }
        }

        let task = await store.send(.task)

        await store.receive(\.initialRequestResolved) {
            $0.hasLoaded = true
            $0.request = resolvedRequest
            $0.syncStateTexts(from: resolvedRequest)
            $0.isCalculating = true
        }
        await store.receive(\.trajectoryLoaded) {
            $0.isCalculating = false
            $0.trajectory = expectedSnapshot
            $0.csvExportText = "DISTANCE_YD,ENERGY_J\r\n200,2777\r\n"
        }

        continuation.yield(UserSettingsSnapshot(energyUnit: .joules))
        await store.receive(\.energyUnitUpdated) {
            $0.energyUnit = .joules
        }

        continuation.finish()
        await task.finish()
    }

    func testLocalUnitToggleNeverWritesGlobalSettingsAndConvertsDraft() async {
        let convertedRequest = BallisticCalculationRequest(
            ammoPreset: .nato556M855,
            zeroDistance: 100,
            muzzleVelocityMps: 930,
            ballisticCoefficientG1: 0.304,
            sightHeightInches: 2.60,
            riserHeightInches: 0,
            bulletWeightGrains: 62,
            unitSystem: .metric,
            customDistances: [250],
            overrides: [.unitSystem]
        )
        let metricSnapshot = BallisticTrajectorySnapshot(
            effectiveRequest: convertedRequest,
            points: [],
            denseCurvePoints: [],
            nearZeroDistance: nil,
            farZeroDistance: 100,
            apexDistance: 60,
            apexHeightDeviation: 1.5,
            defaultCsv: "DISTANCE_M\r\n100\r\n"
        )

        let store = TestStore(
            initialState: BallisticsFeature.State(
                request: BallisticCalculationRequest(customDistances: [275]),
                hasLoaded: true
            )
        ) {
            BallisticsFeature()
        } withDependencies: {
            $0.ballisticsClient.convertUnitSystem = { _, target in
                BallisticCalculationRequest(
                    ammoPreset: .nato556M855,
                    zeroDistance: 100,
                    muzzleVelocityMps: 930,
                    ballisticCoefficientG1: 0.304,
                    sightHeightInches: 2.60,
                    riserHeightInches: 0,
                    bulletWeightGrains: 62,
                    unitSystem: target,
                    customDistances: [250],
                    overrides: []
                )
            }
            $0.ballisticsClient.calculate = { _ in metricSnapshot }
        }

        await store.send(.selectUnitSystem(.metric)) {
            $0.request = convertedRequest
            $0.muzzleVelocityText = "930"
            $0.isCalculating = true
        }
        await store.receive(\.trajectoryLoaded) {
            $0.isCalculating = false
            $0.trajectory = metricSnapshot
            $0.csvExportText = "DISTANCE_M\r\n100\r\n"
        }
    }

    func testCustomDistancesPreserveExactFloatIdentityAndValidateBounds() async {
        let initial = BallisticCalculationRequest(customDistances: [100.0, 100.02])
        let store = TestStore(
            initialState: BallisticsFeature.State(request: initial, hasLoaded: true)
        ) {
            BallisticsFeature()
        } withDependencies: {
            $0.ballisticsClient.parseCustomDistance = { raw in
                guard let value = Float(raw), value > 0, value <= 2000 else { return nil }
                return value
            }
            $0.ballisticsClient.calculate = { req in
                BallisticTrajectorySnapshot(
                    effectiveRequest: req,
                    points: [],
                    denseCurvePoints: [],
                    nearZeroDistance: nil,
                    farZeroDistance: req.zeroDistance,
                    apexDistance: 50,
                    apexHeightDeviation: 1,
                    defaultCsv: ""
                )
            }
        }

        await store.send(.customDistanceInputChanged("2500")) {
            $0.customDistanceInput = "2500"
        }
        await store.send(.addCustomDistance) {
            $0.customDistanceErrorKey = "err_invalid_custom_distance"
        }

        await store.send(.removeCustomDistance(100.0)) {
            $0.request.customDistances = [100.02]
            $0.isCalculating = true
        }
        await store.receive(\.trajectoryLoaded) {
            $0.isCalculating = false
            $0.trajectory = BallisticTrajectorySnapshot(
                effectiveRequest: BallisticCalculationRequest(customDistances: [100.02]),
                points: [],
                denseCurvePoints: [],
                nearZeroDistance: nil,
                farZeroDistance: 100,
                apexDistance: 50,
                apexHeightDeviation: 1,
                defaultCsv: ""
            )
        }
    }

    func testColumnToggleCalculationFailureAndResetOverrides() async {
        struct CalcBoom: Error {}

        let customSnapshotRequest = BallisticCalculationRequest(
            ammoPreset: .creedmoor65,
            zeroDistance: 100,
            muzzleVelocityMps: 825,
            ballisticCoefficientG1: 0.625,
            sightHeightInches: 1.50,
            riserHeightInches: 0,
            bulletWeightGrains: 140,
            unitSystem: .imperial,
            overrides: [
                .ammoPreset,
                .muzzleVelocity,
                .ballisticCoefficient,
                .sightHeight,
            ]
        )

        let store = TestStore(initialState: BallisticsFeature.State(hasLoaded: true)) {
            BallisticsFeature()
        } withDependencies: {
            $0.ballisticsClient.calculate = { _ in throw CalcBoom() }
            $0.ballisticsClient.encodeLiveCsv = { _, columns in
                columns.map(\.kotlinName).joined(separator: ",")
            }
        }

        await store.send(.toggleColumn(.energy)) {
            $0.visibleColumns = BallisticTableColumn.allCases.filter {
                $0.defaultVisible || $0 == .energy
            }
        }
        await store.receive(\.csvEncoded) {
            $0.csvExportText = BallisticTableColumn.allCases
                .filter { $0.defaultVisible || $0 == .energy }
                .map(\.kotlinName)
                .joined(separator: ",")
        }

        await store.send(.selectAmmoPreset(.creedmoor65)) {
            $0.request = customSnapshotRequest
            $0.zeroDistanceText = "100"
            $0.muzzleVelocityText = "2707"
            $0.ballisticCoefficientText = "0.625"
            $0.sightHeightText = "1.50"
            $0.riserHeightText = "0.00"
            $0.isCalculating = true
        }
        await store.receive(\.calculationFailed) {
            $0.isCalculating = false
            $0.calculationError = .calculationFailed
        }
    }
}

private extension BallisticsFeature.State {
    mutating func syncStateTexts(from req: BallisticCalculationRequest) {
        zeroDistanceText = Self.formatWholeOrOneDecimal(req.zeroDistance)
        muzzleVelocityText = Self.formatWhole(req.muzzleVelocityDisplay)
        ballisticCoefficientText = Self.formatFixed(req.ballisticCoefficientG1, decimals: 3)
        sightHeightText = Self.formatFixed(req.sightHeightInches, decimals: 2)
        riserHeightText = Self.formatFixed(req.riserHeightInches, decimals: 2)
    }
}
