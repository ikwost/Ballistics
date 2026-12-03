import BallisticSpecClients
import ComposableArchitecture
import Foundation

@Reducer
public struct ProfileEditorFeature {
    @ObservableState
    public struct State: Equatable {
        public var editingProfileId: String?
        public var title: String
        public var rifleName: String
        public var gunType: BallisticGunType
        public var caliber: BallisticCaliber
        public var turretIncrement: BallisticTurretIncrement
        public var scaleUnit: BallisticScaleUnit
        public var distanceUnit: BallisticDistanceUnit
        public var velocityUnit: BallisticVelocityUnit
        public var bulletGrain: String
        public var velocityText: String
        public var bcText: String
        public var distanceText: String
        public var zeroDistanceText: String
        public var riserHeightText: String
        public var barrelTwistText: String
        public var bulletLengthText: String
        public var twistDirection: BallisticTwistDirection
        public var notes: String
        public var imageUri: String?
        public var stability: ProfileStabilityReadout
        public var isDirty: Bool
        public var isSaving: Bool
        public var isDiscardConfirmationPresented: Bool
        public var errorLocalizationKey: String?

        public var isEditing: Bool { editingProfileId != nil }

        public init(editingProfile: ShootingProfileSnapshot? = nil) {
            if let profile = editingProfile {
                self.editingProfileId = profile.id
                self.title = profile.title
                self.rifleName = profile.rifleName
                self.gunType = profile.gunType
                self.caliber = profile.caliber
                self.turretIncrement = profile.turretIncrement
                self.scaleUnit = profile.scaleUnit
                self.distanceUnit = profile.distanceUnit
                self.velocityUnit = profile.velocityUnit
                self.bulletGrain = profile.bulletGrain
                self.velocityText = profile.velocityValue
                self.bcText = Self.formatFixed(profile.ballisticCoefficient, decimals: 3)
                self.distanceText = Self.formatWholeOrOneDecimal(profile.distanceValue)
                self.zeroDistanceText = Self.formatWholeOrOneDecimal(profile.zeroDistanceValue)
                self.riserHeightText = Self.formatFixed(profile.riserHeightInches, decimals: 2)
                self.barrelTwistText = Self.formatFixed(profile.barrelTwistInches, decimals: 2)
                self.bulletLengthText = Self.formatFixed(profile.bulletLengthInches, decimals: 2)
                self.twistDirection = profile.twistDirection
                self.notes = profile.notes
                self.imageUri = profile.imageUri
                self.stability = .empty
                self.isDirty = false
                self.isSaving = false
                self.isDiscardConfirmationPresented = false
                self.errorLocalizationKey = nil
            } else {
                self.editingProfileId = nil
                self.title = ""
                self.rifleName = ""
                self.gunType = .ar15
                self.caliber = .cal223Rem
                self.turretIncrement = .moaQuarter
                self.scaleUnit = .inches
                self.distanceUnit = .yards
                self.velocityUnit = .feetPerSecond
                self.bulletGrain = "62"
                self.velocityText = "3051"
                self.bcText = "0.304"
                self.distanceText = "100"
                self.zeroDistanceText = "100"
                self.riserHeightText = "0.00"
                self.barrelTwistText = "8.00"
                self.bulletLengthText = "0.85"
                self.twistDirection = .rightHand
                self.notes = ""
                self.imageUri = nil
                self.stability = .empty
                self.isDirty = false
                self.isSaving = false
                self.isDiscardConfirmationPresented = false
                self.errorLocalizationKey = nil
            }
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
        case onAppear
        case titleChanged(String)
        case rifleNameChanged(String)
        case gunTypeSelected(BallisticGunType)
        case caliberSelected(BallisticCaliber)
        case ammoPresetSelected(BallisticAmmoPreset)
        case turretIncrementSelected(BallisticTurretIncrement)
        case scaleUnitSelected(BallisticScaleUnit)
        case distanceUnitSelected(BallisticDistanceUnit)
        case velocityUnitToggled(BallisticVelocityUnit)
        case bulletGrainChanged(String)
        case velocityTextChanged(String)
        case bcTextChanged(String)
        case distanceTextChanged(String)
        case zeroDistanceTextChanged(String)
        case riserHeightTextChanged(String)
        case barrelTwistTextChanged(String)
        case bulletLengthTextChanged(String)
        case twistDirectionSelected(BallisticTwistDirection)
        case notesChanged(String)
        case photoPicked(String)
        case photoCached(String)
        case removePhotoTapped
        case saveTapped
        case saveAsNewTapped
        case saveSucceeded
        case saveFailed(ProfileSaveFailureKind)
        case closeTapped
        case dismissDiscardConfirmation
        case confirmDiscard
        case dismissError
        case delegate(Delegate)

        public enum Delegate: Equatable {
            case saved
            case cancelled
        }
    }

    @Dependency(\.profileClient) var profileClient

    public init() {}

    public var body: some ReducerOf<Self> {
        Reduce { state, action in
            switch action {
            case .onAppear:
                recomputeStability(&state)
                return .none

            case let .titleChanged(value):
                state.title = value
                state.isDirty = true
                state.errorLocalizationKey = nil
                return .none

            case let .rifleNameChanged(value):
                state.rifleName = value
                state.isDirty = true
                return .none

            case let .gunTypeSelected(gunType):
                state.gunType = gunType
                let defaults = profileClient.defaultsForGunType(
                    gunType,
                    state.velocityUnit == .metersPerSecond,
                    state.velocityText,
                    state.bcText,
                    state.bulletGrain
                )
                applyPresetDefaults(defaults, resetRiser: true, state: &state)
                state.isDirty = true
                state.errorLocalizationKey = nil
                return .none

            case let .caliberSelected(caliber):
                let defaults = profileClient.defaultsForCaliber(
                    caliber,
                    state.velocityUnit == .metersPerSecond,
                    state.velocityText,
                    state.bcText,
                    state.bulletGrain
                )
                applyPresetDefaults(defaults, resetRiser: false, state: &state)
                state.isDirty = true
                state.errorLocalizationKey = nil
                return .none

            case let .ammoPresetSelected(preset):
                let defaults = profileClient.defaultsForAmmoPreset(
                    preset,
                    state.velocityUnit == .metersPerSecond
                )
                applyPresetDefaults(defaults, resetRiser: false, state: &state)
                state.isDirty = true
                state.errorLocalizationKey = nil
                return .none

            case let .turretIncrementSelected(increment):
                state.turretIncrement = increment
                state.isDirty = true
                return .none

            case let .scaleUnitSelected(unit):
                state.scaleUnit = unit
                state.isDirty = true
                return .none

            case let .distanceUnitSelected(unit):
                state.distanceUnit = unit
                state.isDirty = true
                return .none

            case let .velocityUnitToggled(targetUnit):
                let currentIsMps = state.velocityUnit == .metersPerSecond
                let targetIsMps = targetUnit == .metersPerSecond
                let conversion = profileClient.convertVelocityUnit(
                    state.velocityText,
                    currentIsMps,
                    targetIsMps
                )
                if conversion.conversionFailed {
                    state.errorLocalizationKey = currentIsMps
                        ? "err_invalid_velocity_mps"
                        : "err_invalid_velocity"
                    return .none
                }
                state.velocityUnit = targetUnit
                state.velocityText = conversion.velocityValue
                state.isDirty = true
                state.errorLocalizationKey = nil
                recomputeStability(&state)
                return .none

            case let .bulletGrainChanged(value):
                state.bulletGrain = value
                state.isDirty = true
                recomputeStability(&state)
                return .none

            case let .velocityTextChanged(value):
                state.velocityText = value
                state.isDirty = true
                recomputeStability(&state)
                return .none

            case let .bcTextChanged(value):
                state.bcText = value
                state.isDirty = true
                return .none

            case let .distanceTextChanged(value):
                state.distanceText = value
                state.isDirty = true
                return .none

            case let .zeroDistanceTextChanged(value):
                state.zeroDistanceText = value
                state.isDirty = true
                return .none

            case let .riserHeightTextChanged(value):
                state.riserHeightText = value
                state.isDirty = true
                return .none

            case let .barrelTwistTextChanged(value):
                state.barrelTwistText = value
                state.isDirty = true
                recomputeStability(&state)
                return .none

            case let .bulletLengthTextChanged(value):
                state.bulletLengthText = value
                state.isDirty = true
                recomputeStability(&state)
                return .none

            case let .twistDirectionSelected(direction):
                state.twistDirection = direction
                state.isDirty = true
                return .none

            case let .notesChanged(value):
                state.notes = String(value.prefix(300))
                state.isDirty = true
                return .none

            case let .photoPicked(sourceUri):
                let client = profileClient
                return .run { send in
                    if let cached = try? await client.copyImageToCache(sourceUri, "profile_") {
                        await send(.photoCached(cached))
                    } else {
                        await send(.photoCached(sourceUri))
                    }
                }

            case let .photoCached(uri):
                state.imageUri = uri
                state.isDirty = true
                return .none

            case .removePhotoTapped:
                // Retain underlying file URI without deleting files per Favorites image retention contract.
                state.imageUri = nil
                state.isDirty = true
                return .none

            case .saveTapped:
                return performSave(asNew: false, state: &state)

            case .saveAsNewTapped:
                return performSave(asNew: true, state: &state)

            case .saveSucceeded:
                state.isSaving = false
                state.isDirty = false
                return .send(.delegate(.saved))

            case let .saveFailed(failure):
                state.isSaving = false
                state.errorLocalizationKey = failure.localizationKey(
                    isMetricDistance: state.distanceUnit == .meters,
                    isMpsVelocity: state.velocityUnit == .metersPerSecond
                )
                return .none

            case .closeTapped:
                if state.isDirty {
                    state.isDiscardConfirmationPresented = true
                    return .none
                }
                return .send(.delegate(.cancelled))

            case .dismissDiscardConfirmation:
                state.isDiscardConfirmationPresented = false
                return .none

            case .confirmDiscard:
                // Discard never deletes retained image cache files.
                state.isDiscardConfirmationPresented = false
                return .send(.delegate(.cancelled))

            case .dismissError:
                state.errorLocalizationKey = nil
                return .none

            case .delegate:
                return .none
            }
        }
    }

    private func applyPresetDefaults(
        _ defaults: ProfilePresetDefaultsSnapshot,
        resetRiser: Bool,
        state: inout State
    ) {
        state.caliber = defaults.caliber
        if let turret = defaults.turretIncrement {
            state.turretIncrement = turret
        }
        state.velocityText = defaults.velocityValue
        state.bcText = defaults.ballisticCoefficient
        state.bulletGrain = defaults.bulletGrain
        state.barrelTwistText = defaults.barrelTwistInches
        state.bulletLengthText = defaults.bulletLengthInches
        if resetRiser {
            state.riserHeightText = "0.00"
        }
        state.stability = defaults.stability
    }

    private func recomputeStability(_ state: inout State) {
        state.stability = profileClient.calculateStability(
            state.bulletGrain,
            state.caliber,
            state.bulletLengthText,
            state.barrelTwistText,
            state.velocityText,
            state.velocityUnit == .metersPerSecond
        )
    }

    private func performSave(asNew: Bool, state: inout State) -> Effect<Action> {
        let trimmedTitle = state.title.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmedTitle.isEmpty else {
            state.errorLocalizationKey = "err_profile_name_empty"
            return .none
        }

        let isMetricDistance = state.distanceUnit == .meters
        let isMpsVelocity = state.velocityUnit == .metersPerSecond

        guard let bc = Self.parseLocaleUsFloat(state.bcText), bc >= 0.001, bc <= 1.500 else {
            state.errorLocalizationKey = "err_invalid_bc"
            return .none
        }

        guard let dist = Self.parseLocaleUsFloat(state.distanceText), dist > 0 else {
            state.errorLocalizationKey = ProfileSaveFailureKind.invalidDistance.localizationKey(
                isMetricDistance: isMetricDistance,
                isMpsVelocity: isMpsVelocity
            )
            return .none
        }

        guard let zeroDist = Self.parseLocaleUsFloat(state.zeroDistanceText), zeroDist > 0 else {
            state.errorLocalizationKey = ProfileSaveFailureKind.invalidZeroDistance.localizationKey(
                isMetricDistance: isMetricDistance,
                isMpsVelocity: isMpsVelocity
            )
            return .none
        }

        guard let twist = Self.parseLocaleUsFloat(state.barrelTwistText), twist >= 5.0, twist <= 35.0 else {
            state.errorLocalizationKey = "err_invalid_barrel_twist"
            return .none
        }

        guard let length = Self.parseLocaleUsFloat(state.bulletLengthText), length >= 0.20, length <= 3.00 else {
            state.errorLocalizationKey = "err_invalid_bullet_length"
            return .none
        }

        guard let riser = Self.parseLocaleUsFloat(state.riserHeightText), riser >= 0 else {
            state.errorLocalizationKey = "err_riser_min"
            return .none
        }

        let normalizedVel = state.velocityText
            .trimmingCharacters(in: .whitespacesAndNewlines)
            .replacingOccurrences(of: ",", with: ".")
        let normalizedGrain = state.bulletGrain
            .trimmingCharacters(in: .whitespacesAndNewlines)
            .replacingOccurrences(of: ",", with: ".")

        let draft = ProfileDraftInput(
            id: asNew ? nil : state.editingProfileId,
            title: trimmedTitle,
            rifleName: state.rifleName.trimmingCharacters(in: .whitespacesAndNewlines),
            gunType: state.gunType,
            caliber: state.caliber,
            bulletGrain: normalizedGrain,
            velocityValue: normalizedVel,
            velocityUnit: state.velocityUnit,
            ballisticCoefficient: bc,
            distanceValue: dist,
            zeroDistanceValue: zeroDist,
            distanceUnit: state.distanceUnit,
            scaleUnit: state.scaleUnit,
            turretIncrement: state.turretIncrement,
            riserHeightInches: riser,
            barrelTwistInches: twist,
            bulletLengthInches: length,
            twistDirection: state.twistDirection,
            notes: state.notes,
            imageUri: state.imageUri
        )

        state.isSaving = true
        state.errorLocalizationKey = nil
        let client = profileClient
        return .run { send in
            do {
                try await client.saveProfile(draft)
                await send(.saveSucceeded)
            } catch let failure as ProfileSaveFailureKind {
                await send(.saveFailed(failure))
            } catch {
                await send(.saveFailed(.databaseError))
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
