import BallisticSpecClients
import ComposableArchitecture
import Foundation

@Reducer
public struct BallisticsFeature {
    @ObservableState
    public struct State: Equatable {
        public var request: BallisticCalculationRequest
        public var trajectory: BallisticTrajectorySnapshot
        public var energyUnit: BallisticEnergyUnit
        public var angularUnit: BallisticAngularUnit
        public var chartMetric: BallisticChartMetric
        public var visibleColumns: [BallisticTableColumn]
        public var csvExportText: String
        public var isSetupExpanded: Bool
        public var isCalculating: Bool
        public var hasLoaded: Bool
        public var customDistanceInput: String
        public var customDistanceErrorKey: String?
        public var calculationError: BallisticCalculationError?

        public var zeroDistanceText: String
        public var muzzleVelocityText: String
        public var ballisticCoefficientText: String
        public var sightHeightText: String
        public var riserHeightText: String

        public init(
            request: BallisticCalculationRequest = .default,
            trajectory: BallisticTrajectorySnapshot = .empty,
            energyUnit: BallisticEnergyUnit = .footPounds,
            angularUnit: BallisticAngularUnit = .moa,
            chartMetric: BallisticChartMetric = .drop,
            visibleColumns: [BallisticTableColumn] = BallisticTableColumn.allCases.filter(\.defaultVisible),
            csvExportText: String = "",
            isSetupExpanded: Bool = true,
            isCalculating: Bool = false,
            hasLoaded: Bool = false,
            customDistanceInput: String = "",
            customDistanceErrorKey: String? = nil,
            calculationError: BallisticCalculationError? = nil
        ) {
            self.request = request
            self.trajectory = trajectory
            self.energyUnit = energyUnit
            self.angularUnit = angularUnit
            self.chartMetric = chartMetric
            self.visibleColumns = visibleColumns
            self.csvExportText = csvExportText
            self.isSetupExpanded = isSetupExpanded
            self.isCalculating = isCalculating
            self.hasLoaded = hasLoaded
            self.customDistanceInput = customDistanceInput
            self.customDistanceErrorKey = customDistanceErrorKey
            self.calculationError = calculationError
            self.zeroDistanceText = Self.formatWholeOrOneDecimal(request.zeroDistance)
            self.muzzleVelocityText = Self.formatWhole(request.muzzleVelocityDisplay)
            self.ballisticCoefficientText = Self.formatFixed(request.ballisticCoefficientG1, decimals: 3)
            self.sightHeightText = Self.formatFixed(request.sightHeightInches, decimals: 2)
            self.riserHeightText = Self.formatFixed(request.riserHeightInches, decimals: 2)
        }

        mutating func syncParameterTexts() {
            zeroDistanceText = Self.formatWholeOrOneDecimal(request.zeroDistance)
            muzzleVelocityText = Self.formatWhole(request.muzzleVelocityDisplay)
            ballisticCoefficientText = Self.formatFixed(request.ballisticCoefficientG1, decimals: 3)
            sightHeightText = Self.formatFixed(request.sightHeightInches, decimals: 2)
            riserHeightText = Self.formatFixed(request.riserHeightInches, decimals: 2)
        }

        public static func formatWhole(_ value: Float) -> String {
            String(format: "%.0f", locale: Locale(identifier: "en_US_POSIX"), Double(value))
        }

        public static func formatWholeOrOneDecimal(_ value: Float) -> String {
            if abs(value - value.rounded()) < 0.01 {
                return formatWhole(value)
            }
            return formatFixed(value, decimals: 1)
        }

        public static func formatFixed(_ value: Float, decimals: Int) -> String {
            String(format: "%.\(decimals)f", locale: Locale(identifier: "en_US_POSIX"), Double(value))
        }
    }

    public enum Action: Equatable {
        case task
        case initialRequestResolved(BallisticCalculationRequest)
        case energyUnitUpdated(BallisticEnergyUnit)
        case toggleSetupExpanded
        case selectAmmoPreset(BallisticAmmoPreset)
        case selectRiserPreset(BallisticRiserPreset)
        case selectUnitSystem(BallisticMeasurementUnitSystem)
        case selectAngularUnit(BallisticAngularUnit)
        case selectChartMetric(BallisticChartMetric)
        case toggleColumn(BallisticTableColumn)
        case zeroDistanceTextChanged(String)
        case muzzleVelocityTextChanged(String)
        case ballisticCoefficientTextChanged(String)
        case sightHeightTextChanged(String)
        case riserHeightTextChanged(String)
        case customDistanceInputChanged(String)
        case addCustomDistance
        case removeCustomDistance(Float)
        case resetOverrides
        case trajectoryLoaded(BallisticTrajectorySnapshot)
        case calculationFailed(BallisticCalculationError)
        case csvEncoded(String)
    }

    private enum CancelID: Hashable, Sendable {
        case settingsObservation
        case calculation
        case csvExport
    }

    @Dependency(\.ballisticsClient) var ballisticsClient
    @Dependency(\.settingsClient) var settingsClient

    public init() {}

    public var body: some ReducerOf<Self> {
        Reduce { state, action in
            switch action {
            case .task:
                let ballistics = ballisticsClient
                let settings = settingsClient
                let observeSettings = Effect<Action>.run { send in
                    for await snapshot in settings.observeUserSettings() {
                        await send(.energyUnitUpdated(snapshot.energyUnit))
                    }
                }
                .cancellable(id: CancelID.settingsObservation, cancelInFlight: true)

                if state.hasLoaded {
                    return observeSettings
                }

                let resolveInitial = Effect<Action>.run { send in
                    let initial = try await ballistics.resolveInitialRequest()
                    await send(.initialRequestResolved(initial))
                }
                return .merge(observeSettings, resolveInitial)

            case let .initialRequestResolved(resolved):
                state.hasLoaded = true
                state.request = resolved
                state.syncParameterTexts()
                return calculateEffect(state: &state)

            case let .energyUnitUpdated(unit):
                state.energyUnit = unit
                return .none

            case .toggleSetupExpanded:
                state.isSetupExpanded.toggle()
                return .none

            case let .selectAmmoPreset(preset):
                state.request.ammoPreset = preset
                state.request.muzzleVelocityMps = preset.defaultMuzzleVelocityMps
                state.request.ballisticCoefficientG1 = preset.defaultBCG1
                state.request.sightHeightInches = preset.defaultSightHeightInches
                state.request.bulletWeightGrains = preset.defaultGrain
                state.request.overrides.formUnion([
                    .ammoPreset,
                    .muzzleVelocity,
                    .ballisticCoefficient,
                    .sightHeight,
                ])
                state.syncParameterTexts()
                return calculateEffect(state: &state)

            case let .selectRiserPreset(preset):
                state.request.riserHeightInches = preset.heightInches
                state.request.overrides.insert(.riserHeight)
                state.riserHeightText = State.formatFixed(preset.heightInches, decimals: 2)
                return calculateEffect(state: &state)

            case let .selectUnitSystem(target):
                guard state.request.unitSystem != target else { return .none }
                state.request = ballisticsClient.convertUnitSystem(state.request, target)
                state.request.overrides.insert(.unitSystem)
                state.syncParameterTexts()
                return calculateEffect(state: &state)

            case let .selectAngularUnit(unit):
                state.angularUnit = unit
                return .none

            case let .selectChartMetric(metric):
                state.chartMetric = metric
                return .none

            case let .toggleColumn(column):
                guard column.isRemovable else { return .none }
                if let index = state.visibleColumns.firstIndex(of: column) {
                    state.visibleColumns.remove(at: index)
                } else {
                    let updated = Set(state.visibleColumns).union([column])
                    state.visibleColumns = BallisticTableColumn.allCases.filter { updated.contains($0) }
                }
                return encodeCsvEffect(request: state.request, columns: state.visibleColumns)

            case let .zeroDistanceTextChanged(raw):
                state.zeroDistanceText = raw
                guard let parsed = Self.parseLocaleUsFloat(raw), parsed >= 1 else {
                    return .none
                }
                state.request.zeroDistance = parsed
                state.request.overrides.insert(.zeroDistance)
                return calculateEffect(state: &state)

            case let .muzzleVelocityTextChanged(raw):
                state.muzzleVelocityText = raw
                guard let parsed = Self.parseLocaleUsFloat(raw) else {
                    return .none
                }
                let mps = state.request.unitSystem.isMetric ? parsed : (parsed * 0.3048)
                guard mps >= 30, mps <= 1524 else {
                    return .none
                }
                state.request.muzzleVelocityMps = mps
                state.request.overrides.insert(.muzzleVelocity)
                return calculateEffect(state: &state)

            case let .ballisticCoefficientTextChanged(raw):
                state.ballisticCoefficientText = raw
                guard let parsed = Self.parseLocaleUsFloat(raw), parsed > 0.01, parsed <= 1.5 else {
                    return .none
                }
                state.request.ballisticCoefficientG1 = parsed
                state.request.overrides.insert(.ballisticCoefficient)
                return calculateEffect(state: &state)

            case let .sightHeightTextChanged(raw):
                state.sightHeightText = raw
                guard let parsed = Self.parseLocaleUsFloat(raw), parsed >= 0, parsed <= 10 else {
                    return .none
                }
                state.request.sightHeightInches = parsed
                state.request.overrides.insert(.sightHeight)
                return calculateEffect(state: &state)

            case let .riserHeightTextChanged(raw):
                state.riserHeightText = raw
                guard let parsed = Self.parseLocaleUsFloat(raw), parsed >= 0, parsed <= 5 else {
                    return .none
                }
                state.request.riserHeightInches = parsed
                state.request.overrides.insert(.riserHeight)
                return calculateEffect(state: &state)

            case let .customDistanceInputChanged(raw):
                state.customDistanceInput = raw
                state.customDistanceErrorKey = nil
                return .none

            case .addCustomDistance:
                let normalized = state.customDistanceInput
                    .trimmingCharacters(in: .whitespacesAndNewlines)
                    .replacingOccurrences(of: ",", with: ".")
                guard let distance = ballisticsClient.parseCustomDistance(normalized) else {
                    state.customDistanceErrorKey = "err_invalid_custom_distance"
                    return .none
                }
                var updated = state.request.customDistances
                if !updated.contains(where: { $0.bitPattern == distance.bitPattern }) {
                    updated.append(distance)
                    updated.sort()
                }
                state.request.customDistances = updated
                state.customDistanceInput = ""
                state.customDistanceErrorKey = nil
                return calculateEffect(state: &state)

            case let .removeCustomDistance(distance):
                guard !state.isCalculating else { return .none }
                guard state.trajectory.points.isEmpty
                    || state.trajectory.effectiveRequest.unitSystem == state.request.unitSystem
                else {
                    return .none
                }
                state.request.customDistances.removeAll { $0.bitPattern == distance.bitPattern }
                return calculateEffect(state: &state)

            case .resetOverrides:
                let ballistics = ballisticsClient
                state.request.overrides = []
                state.isCalculating = true
                return .run { send in
                    let resolved = try await ballistics.resolveInitialRequest()
                    await send(.initialRequestResolved(resolved))
                }
                .cancellable(id: CancelID.calculation, cancelInFlight: true)

            case let .trajectoryLoaded(snapshot):
                state.isCalculating = false
                state.calculationError = nil
                state.trajectory = snapshot
                state.request = snapshot.effectiveRequest
                state.syncParameterTexts()
                if state.visibleColumns == BallisticTableColumn.allCases.filter(\.defaultVisible) {
                    state.csvExportText = snapshot.defaultCsv
                    return .none
                }
                return encodeCsvEffect(request: snapshot.effectiveRequest, columns: state.visibleColumns)

            case let .calculationFailed(error):
                state.isCalculating = false
                state.calculationError = error
                return .none

            case let .csvEncoded(csv):
                state.csvExportText = csv
                return .none
            }
        }
    }

    private func calculateEffect(state: inout State) -> Effect<Action> {
        state.isCalculating = true
        state.calculationError = nil
        let request = state.request
        let client = ballisticsClient
        return .run { send in
            do {
                let snapshot = try await client.calculate(request)
                await send(.trajectoryLoaded(snapshot))
            } catch let error as BallisticCalculationError {
                await send(.calculationFailed(error))
            } catch {
                await send(.calculationFailed(.calculationFailed))
            }
        }
        .cancellable(id: CancelID.calculation, cancelInFlight: true)
    }

    private func encodeCsvEffect(
        request: BallisticCalculationRequest,
        columns: [BallisticTableColumn]
    ) -> Effect<Action> {
        let client = ballisticsClient
        return .run { send in
            if let csv = try? await client.encodeLiveCsv(request, columns) {
                await send(.csvEncoded(csv))
            }
        }
        .cancellable(id: CancelID.csvExport, cancelInFlight: true)
    }

    public static func parseLocaleUsFloat(_ raw: String) -> Float? {
        let normalized = raw.trimmingCharacters(in: .whitespacesAndNewlines)
            .replacingOccurrences(of: ",", with: ".")
        guard let value = Float(normalized), value.isFinite else { return nil }
        return value
    }
}
