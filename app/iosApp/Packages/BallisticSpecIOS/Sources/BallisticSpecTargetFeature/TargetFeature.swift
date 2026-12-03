import BallisticSpecClients
import ComposableArchitecture
import Foundation

@Reducer
public struct TargetFeature {
    @ObservableState
    public struct State: Equatable {
        public var targetImageUri: String?
        public var imageRotationDegrees: Float
        public var imageAspectRatio: Float
        public var bitmapWidth: Int
        public var bitmapHeight: Int
        public var calibration: TargetCalibrationSnapshot
        public var groups: [TargetShotGroupSnapshot]
        public var activeGroupIndex: Int
        public var mode: TargetAnalysisMode
        public var showImpactNumbers: Bool

        // Viewport zoom/pan
        public var zoomScale: Float
        public var panOffsetX: Float
        public var panOffsetY: Float

        // Perspective Crop Overlay
        public var isCropMode: Bool
        public var cropQuad: TargetQuadCoordinates
        public var applyMagicColor: Bool
        public var isCropping: Bool

        // Sheets & Status
        public var isPhotoOptionsPresented: Bool
        public var isCameraPresented: Bool
        public var isDocumentScannerPresented: Bool
        public var isCalibrationSheetPresented: Bool
        public var referenceLengthInput: String
        public var distanceInput: String
        public var zeroDistanceInput: String
        public var isSavingSession: Bool
        public var statusMessageKey: String?
        public var errorMessage: String?

        public var activeGroup: TargetShotGroupSnapshot {
            if groups.indices.contains(activeGroupIndex) {
                return groups[activeGroupIndex]
            }
            return groups.first ?? TargetShotGroupSnapshot()
        }

        public var activeResult: TargetShotGroupResultSnapshot? {
            activeGroup.result
        }

        public var isCalibrated: Bool {
            calibration.isScaleCalibrated
        }

        public var hasAimPoint: Bool {
            activeGroup.aimPoint != nil || calibration.aimPoint != nil
        }

        public init(
            targetImageUri: String? = nil,
            imageRotationDegrees: Float = 0,
            imageAspectRatio: Float = 1.0,
            bitmapWidth: Int = 1000,
            bitmapHeight: Int = 1000,
            calibration: TargetCalibrationSnapshot = .default,
            groups: [TargetShotGroupSnapshot] = [TargetShotGroupSnapshot()],
            activeGroupIndex: Int = 0,
            mode: TargetAnalysisMode = .calibrateScale,
            showImpactNumbers: Bool = true,
            zoomScale: Float = 1.0,
            panOffsetX: Float = 0,
            panOffsetY: Float = 0,
            isCropMode: Bool = false,
            cropQuad: TargetQuadCoordinates = .zero,
            applyMagicColor: Bool = true,
            isCropping: Bool = false,
            isPhotoOptionsPresented: Bool = false,
            isCameraPresented: Bool = false,
            isDocumentScannerPresented: Bool = false,
            isCalibrationSheetPresented: Bool = false,
            referenceLengthInput: String = "1.0",
            distanceInput: String = "100",
            zeroDistanceInput: String = "100",
            isSavingSession: Bool = false,
            statusMessageKey: String? = nil,
            errorMessage: String? = nil
        ) {
            self.targetImageUri = targetImageUri
            self.imageRotationDegrees = imageRotationDegrees
            self.imageAspectRatio = imageAspectRatio
            self.bitmapWidth = bitmapWidth
            self.bitmapHeight = bitmapHeight
            self.calibration = calibration
            self.groups = groups
            self.activeGroupIndex = activeGroupIndex
            self.mode = mode
            self.showImpactNumbers = showImpactNumbers
            self.zoomScale = zoomScale
            self.panOffsetX = panOffsetX
            self.panOffsetY = panOffsetY
            self.isCropMode = isCropMode
            self.cropQuad = cropQuad
            self.applyMagicColor = applyMagicColor
            self.isCropping = isCropping
            self.isPhotoOptionsPresented = isPhotoOptionsPresented
            self.isCameraPresented = isCameraPresented
            self.isDocumentScannerPresented = isDocumentScannerPresented
            self.isCalibrationSheetPresented = isCalibrationSheetPresented
            self.referenceLengthInput = referenceLengthInput
            self.distanceInput = distanceInput
            self.zeroDistanceInput = zeroDistanceInput
            self.isSavingSession = isSavingSession
            self.statusMessageKey = statusMessageKey
            self.errorMessage = errorMessage
        }
    }

    public enum Action: Equatable {
        case task
        case calibrationObserved(TargetCalibrationSnapshot)
        case settingsObserved(showImpactNumbers: Bool, scaleUnit: BallisticScaleUnit, distanceUnit: BallisticDistanceUnit)
        case modeSelected(TargetAnalysisMode)
        case canvasTapped(NormalizedImagePoint)
        case undoLastImpact
        case clearImpacts
        case resetCalibration
        case addGroupTapped
        case selectGroup(Int)
        case zoomIn
        case zoomOut
        case resetZoom
        case updateZoomPan(scale: Float, offsetX: Float, offsetY: Float)
        case imageDimensionsLoaded(width: Int, height: Int)
        case rotate90Tapped(canvasWidth: Float, canvasHeight: Float)
        case importImageURI(String)
        case importImageSucceeded(String)
        case importImageFailed(String)
        case clearTargetPhoto
        case enterCropMode(canvasWidth: Float, canvasHeight: Float)
        case updateCropQuad(TargetQuadCoordinates)
        case toggleMagicColor
        case approveCrop(canvasWidth: Float, canvasHeight: Float)
        case discardCrop
        case cropSucceeded(String)
        case cropFailed(String)
        case referenceLengthChanged(String)
        case distanceValueChanged(String)
        case zeroDistanceValueChanged(String)
        case gunTypeSelected(BallisticGunType)
        case caliberSelected(BallisticCaliber)
        case turretIncrementSelected(BallisticTurretIncrement)
        case recalculateActiveGroup
        case groupCalculated(groupIndex: Int, TargetShotGroupResultSnapshot)
        case groupCalculationFailed(TargetComputeErrorKind)
        case saveSessionTapped
        case saveSessionSucceeded
        case saveSessionFailed(String)
        case setPhotoOptionsPresented(Bool)
        case setCameraPresented(Bool)
        case setDocumentScannerPresented(Bool)
        case setCalibrationSheetPresented(Bool)
        case dismissStatusMessage
    }

    private enum CancelID: Hashable, Sendable {
        case calibrationObservation
        case settingsObservation
        case calculate
    }

    @Dependency(\.targetClient) var targetClient
    @Dependency(\.settingsClient) var settingsClient
    @Dependency(\.uuid) var uuid

    public init() {}

    public var body: some ReducerOf<Self> {
        Reduce { state, action in
            switch action {
            case .task:
                let target = targetClient
                let settings = settingsClient
                let observeCal = Effect<Action>.run { send in
                    for await snapshot in target.observeCalibration() {
                        await send(.calibrationObserved(snapshot))
                    }
                }
                .cancellable(id: CancelID.calibrationObservation, cancelInFlight: true)

                let observeSettings = Effect<Action>.run { send in
                    for await user in settings.observeUserSettings() {
                        await send(
                            .settingsObserved(
                                showImpactNumbers: user.showImpactNumbersOnCanvas,
                                scaleUnit: user.scaleUnit,
                                distanceUnit: user.distanceUnit
                            )
                        )
                    }
                }
                .cancellable(id: CancelID.settingsObservation, cancelInFlight: true)

                return .merge(observeCal, observeSettings)

            case let .calibrationObserved(snapshot):
                state.calibration = snapshot
                state.referenceLengthInput = formatFloat(snapshot.referenceLength)
                state.distanceInput = formatFloat(snapshot.distanceValue)
                state.zeroDistanceInput = formatFloat(snapshot.zeroDistanceValue)
                return .none

            case let .settingsObserved(showNumbers, scaleUnit, distanceUnit):
                state.showImpactNumbers = showNumbers
                if state.calibration.scaleUnit != scaleUnit || state.calibration.distanceUnit != distanceUnit {
                    state.calibration.scaleUnit = scaleUnit
                    state.calibration.distanceUnit = distanceUnit
                    targetClient.updateCalibration(state.calibration)
                    if !state.activeGroup.impacts.isEmpty, state.isCalibrated {
                        return recalculateEffect(state: &state)
                    }
                }
                return .none

            case let .modeSelected(requested):
                switch requested {
                case .calibrateScale:
                    state.mode = .calibrateScale
                    state.statusMessageKey = nil
                    return .none
                case .setAimPoint:
                    guard state.isCalibrated else {
                        state.statusMessageKey = "msg_calibrate_scale_first"
                        return .none
                    }
                    state.mode = .setAimPoint
                    state.statusMessageKey = nil
                    return .none
                case .markImpacts:
                    guard state.isCalibrated else {
                        state.statusMessageKey = "msg_calibrate_scale_first"
                        return .none
                    }
                    guard state.hasAimPoint else {
                        state.mode = .setAimPoint
                        state.statusMessageKey = "calibrated_success_subtitle"
                        return .none
                    }
                    state.mode = .markImpacts
                    state.statusMessageKey = nil
                    return .none
                }

            case let .canvasTapped(point):
                guard !state.isCropMode else { return .none }
                let clamped = NormalizedImagePoint(
                    x: min(1, max(0, point.x)),
                    y: min(1, max(0, point.y))
                )
                switch state.mode {
                case .calibrateScale:
                    state.calibration = targetClient.placeCalibrationPoint(
                        state.calibration,
                        clamped.x,
                        clamped.y,
                        state.imageAspectRatio
                    )
                    if state.isCalibrated, !state.activeGroup.impacts.isEmpty {
                        return recalculateEffect(state: &state)
                    }
                    return .none

                case .setAimPoint:
                    guard state.groups.indices.contains(state.activeGroupIndex) else { return .none }
                    state.groups[state.activeGroupIndex].aimPoint = clamped
                    state.calibration.aimPoint = clamped
                    targetClient.updateCalibration(state.calibration)
                    state.mode = .markImpacts
                    if !state.activeGroup.impacts.isEmpty, state.isCalibrated {
                        return recalculateEffect(state: &state)
                    }
                    return .none

                case .markImpacts:
                    guard state.isCalibrated else {
                        state.statusMessageKey = "msg_calibrate_scale_first"
                        return .none
                    }
                    guard state.groups.indices.contains(state.activeGroupIndex) else { return .none }
                    state.groups[state.activeGroupIndex].impacts.append(
                        TargetImpactPoint(id: uuid().uuidString, x: clamped.x, y: clamped.y)
                    )
                    return recalculateEffect(state: &state)
                }

            case .undoLastImpact:
                guard state.groups.indices.contains(state.activeGroupIndex),
                      !state.groups[state.activeGroupIndex].impacts.isEmpty
                else { return .none }
                state.groups[state.activeGroupIndex].impacts.removeLast()
                if state.groups[state.activeGroupIndex].impacts.isEmpty {
                    state.groups[state.activeGroupIndex].result = nil
                    return .none
                }
                return state.isCalibrated ? recalculateEffect(state: &state) : .none

            case .clearImpacts:
                guard state.groups.indices.contains(state.activeGroupIndex) else { return .none }
                state.groups[state.activeGroupIndex].impacts.removeAll()
                state.groups[state.activeGroupIndex].result = nil
                return .cancel(id: CancelID.calculate)

            case .resetCalibration:
                state.calibration.referenceP1 = nil
                state.calibration.referenceP2 = nil
                state.calibration.aimPoint = nil
                state.groups = [targetClient.initialGroup()]
                state.activeGroupIndex = 0
                state.mode = .calibrateScale
                let target = targetClient
                return .run { _ in
                    try? await target.resetActiveCalibration()
                }

            case .addGroupTapped:
                guard let added = targetClient.nextGroup(state.groups.count) else { return .none }
                state.groups.append(added)
                state.activeGroupIndex = state.groups.count - 1
                state.mode = state.isCalibrated ? .setAimPoint : .calibrateScale
                return .none

            case let .selectGroup(idx):
                guard state.groups.indices.contains(idx) else { return .none }
                state.activeGroupIndex = idx
                return .none

            case .zoomIn:
                state.zoomScale = min(6.0, state.zoomScale * 1.35)
                return .none

            case .zoomOut:
                state.zoomScale = max(1.0, state.zoomScale / 1.35)
                if state.zoomScale <= 1.01 {
                    state.zoomScale = 1.0
                    state.panOffsetX = 0
                    state.panOffsetY = 0
                }
                return .none

            case .resetZoom:
                state.zoomScale = 1.0
                state.panOffsetX = 0
                state.panOffsetY = 0
                return .none

            case let .updateZoomPan(scale, offsetX, offsetY):
                let clampedScale = min(6.0, max(1.0, scale))
                state.zoomScale = clampedScale
                if clampedScale <= 1.01 {
                    state.panOffsetX = 0
                    state.panOffsetY = 0
                } else {
                    state.panOffsetX = offsetX
                    state.panOffsetY = offsetY
                }
                return .none

            case let .imageDimensionsLoaded(width, height):
                guard width > 0, height > 0 else { return .none }
                state.bitmapWidth = width
                state.bitmapHeight = height
                state.imageAspectRatio = Float(width) / Float(height)
                return .none

            case let .rotate90Tapped(canvasW, canvasH):
                let rotated = targetClient.rotateTarget(
                    state.imageRotationDegrees,
                    state.calibration,
                    state.groups,
                    max(1, canvasW),
                    max(1, canvasH)
                )
                state.imageRotationDegrees = rotated.newRotationDegrees
                state.calibration = rotated.calibration
                state.groups = rotated.groups
                if !state.activeGroup.impacts.isEmpty, state.isCalibrated {
                    return recalculateEffect(state: &state)
                }
                return .none

            case let .importImageURI(uri):
                let target = targetClient
                return .run { send in
                    do {
                        let cached = try await target.importTargetImage(uri)
                        await send(.importImageSucceeded(cached))
                    } catch {
                        await send(.importImageFailed(error.localizedDescription))
                    }
                }

            case let .importImageSucceeded(uri):
                state.targetImageUri = uri
                state.imageRotationDegrees = 0
                state.zoomScale = 1.0
                state.panOffsetX = 0
                state.panOffsetY = 0
                state.isCropMode = false
                state.calibration.referenceP1 = nil
                state.calibration.referenceP2 = nil
                state.calibration.aimPoint = nil
                state.groups = [targetClient.initialGroup()]
                state.activeGroupIndex = 0
                state.mode = .calibrateScale
                state.errorMessage = nil
                targetClient.updateCalibration(state.calibration)
                return .none

            case let .importImageFailed(msg):
                state.errorMessage = msg
                return .none

            case .clearTargetPhoto:
                state.targetImageUri = nil
                state.imageRotationDegrees = 0
                state.imageAspectRatio = 1.0
                state.isCropMode = false
                state.zoomScale = 1.0
                state.panOffsetX = 0
                state.panOffsetY = 0
                state.calibration.referenceP1 = nil
                state.calibration.referenceP2 = nil
                state.calibration.aimPoint = nil
                state.groups = [targetClient.initialGroup()]
                state.activeGroupIndex = 0
                state.mode = .calibrateScale
                targetClient.updateCalibration(state.calibration)
                return .none

            case let .enterCropMode(canvasW, canvasH):
                guard state.targetImageUri != nil else { return .none }
                state.cropQuad = targetClient.createDefaultCropQuad(
                    max(1, canvasW),
                    max(1, canvasH),
                    max(1, state.bitmapWidth),
                    max(1, state.bitmapHeight)
                )
                state.isCropMode = true
                return .none

            case let .updateCropQuad(quad):
                if targetClient.isConvexQuad(quad) {
                    state.cropQuad = quad
                }
                return .none

            case .toggleMagicColor:
                state.applyMagicColor.toggle()
                return .none

            case let .approveCrop(canvasW, canvasH):
                guard let source = state.targetImageUri else { return .none }
                state.isCropping = true
                let quad = state.cropQuad
                let rotation = state.imageRotationDegrees
                let magic = state.applyMagicColor
                let target = targetClient
                return .run { send in
                    do {
                        let cropped = try await target.cropTargetDocument(
                            source,
                            quad,
                            max(1, canvasW),
                            max(1, canvasH),
                            rotation,
                            magic
                        )
                        await send(.cropSucceeded(cropped))
                    } catch {
                        await send(.cropFailed(error.localizedDescription))
                    }
                }

            case .discardCrop:
                state.isCropMode = false
                state.isCropping = false
                return .none

            case let .cropSucceeded(croppedUri):
                state.isCropMode = false
                state.isCropping = false
                state.targetImageUri = croppedUri
                state.imageRotationDegrees = 0
                state.calibration.referenceP1 = nil
                state.calibration.referenceP2 = nil
                state.calibration.aimPoint = nil
                state.groups = [targetClient.initialGroup()]
                state.activeGroupIndex = 0
                state.mode = .calibrateScale
                state.statusMessageKey = "msg_scanned_cropped"
                targetClient.updateCalibration(state.calibration)
                return .none

            case let .cropFailed(msg):
                state.isCropping = false
                state.errorMessage = msg
                return .none

            case let .referenceLengthChanged(raw):
                state.referenceLengthInput = raw
                if let parsed = Float(raw.trimmingCharacters(in: .whitespacesAndNewlines)),
                   parsed.isFinite, parsed > 0 {
                    state.calibration.referenceLength = parsed
                    targetClient.updateCalibration(state.calibration)
                    if state.isCalibrated, !state.activeGroup.impacts.isEmpty {
                        return recalculateEffect(state: &state)
                    }
                }
                return .none

            case let .distanceValueChanged(raw):
                state.distanceInput = raw
                if let parsed = Float(raw.trimmingCharacters(in: .whitespacesAndNewlines)),
                   parsed.isFinite, parsed > 0 {
                    state.calibration.distanceValue = parsed
                    targetClient.updateCalibration(state.calibration)
                    if state.isCalibrated, !state.activeGroup.impacts.isEmpty {
                        return recalculateEffect(state: &state)
                    }
                }
                return .none

            case let .zeroDistanceValueChanged(raw):
                state.zeroDistanceInput = raw
                if let parsed = Float(raw.trimmingCharacters(in: .whitespacesAndNewlines)),
                   parsed.isFinite, parsed > 0 {
                    state.calibration.zeroDistanceValue = parsed
                    targetClient.updateCalibration(state.calibration)
                    if state.isCalibrated, !state.activeGroup.impacts.isEmpty {
                        return recalculateEffect(state: &state)
                    }
                }
                return .none

            case let .gunTypeSelected(gun):
                state.calibration.gunType = gun
                targetClient.updateCalibration(state.calibration)
                return state.isCalibrated && !state.activeGroup.impacts.isEmpty ? recalculateEffect(state: &state) : .none

            case let .caliberSelected(caliber):
                state.calibration.caliber = caliber
                targetClient.updateCalibration(state.calibration)
                return .none

            case let .turretIncrementSelected(inc):
                state.calibration.turretIncrement = inc
                targetClient.updateCalibration(state.calibration)
                return state.isCalibrated && !state.activeGroup.impacts.isEmpty ? recalculateEffect(state: &state) : .none

            case .recalculateActiveGroup:
                return recalculateEffect(state: &state)

            case let .groupCalculated(idx, result):
                if state.groups.indices.contains(idx) {
                    state.groups[idx].result = result
                }
                state.errorMessage = nil
                return .none

            case let .groupCalculationFailed(kind):
                state.statusMessageKey = kind.localizationKey
                return .none

            case .saveSessionTapped:
                state.isSavingSession = true
                let cal = state.calibration
                let activeRes = state.activeResult
                let groups = state.groups
                let target = targetClient
                return .run { send in
                    do {
                        try await target.saveTargetSession(cal, activeRes, groups)
                        await send(.saveSessionSucceeded)
                    } catch {
                        await send(.saveSessionFailed(error.localizedDescription))
                    }
                }

            case .saveSessionSucceeded:
                state.isSavingSession = false
                state.statusMessageKey = "msg_session_saved"
                return .none

            case let .saveSessionFailed(msg):
                state.isSavingSession = false
                state.errorMessage = msg
                return .none

            case let .setPhotoOptionsPresented(presented):
                state.isPhotoOptionsPresented = presented
                return .none

            case let .setCameraPresented(presented):
                state.isCameraPresented = presented
                return .none

            case let .setDocumentScannerPresented(presented):
                state.isDocumentScannerPresented = presented
                return .none

            case let .setCalibrationSheetPresented(presented):
                state.isCalibrationSheetPresented = presented
                return .none

            case .dismissStatusMessage:
                state.statusMessageKey = nil
                state.errorMessage = nil
                return .none
            }
        }
    }

    private func recalculateEffect(state: inout State) -> Effect<Action> {
        let groupIndex = state.activeGroupIndex
        guard state.groups.indices.contains(groupIndex) else { return .none }
        let group = state.groups[groupIndex]
        guard !group.impacts.isEmpty, state.isCalibrated else { return .none }
        let cal = state.calibration
        let aspect = state.imageAspectRatio
        let target = targetClient
        return .run { send in
            do {
                let res = try await target.calculateGroup(
                    group.impacts,
                    cal,
                    group.aimPoint ?? cal.aimPoint,
                    aspect
                )
                await send(.groupCalculated(groupIndex: groupIndex, res))
            } catch let err as TargetComputeErrorKind {
                await send(.groupCalculationFailed(err))
            } catch {
                await send(.groupCalculationFailed(.calculationFailed))
            }
        }
        .cancellable(id: CancelID.calculate, cancelInFlight: true)
    }

    private func formatFloat(_ value: Float) -> String {
        if abs(value.rounded() - value) < 0.001 {
            return String(Int(value.rounded()))
        }
        return String(format: "%.2f", locale: Locale(identifier: "en_US_POSIX"), Double(value))
    }
}
