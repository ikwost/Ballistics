import BallisticSpecClients
import BallisticSpecDesignSystem
import BallisticSpecLocalization
import ComposableArchitecture
import PhotosUI
import SwiftUI
#if canImport(UIKit)
import UIKit
#endif
#if canImport(VisionKit) && os(iOS)
import VisionKit
#endif

public struct TargetView: View {
    @Bindable var store: StoreOf<TargetFeature>
    @Environment(\.ballisticTheme) private var theme
    @Environment(\.locale) private var locale
    @State private var selectedPhotoItem: PhotosPickerItem?
    @State private var canvasSize: CGSize = CGSize(width: 360, height: 320)

    public init(store: StoreOf<TargetFeature>) {
        self.store = store
    }

    public var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 14) {
                if let err = store.errorMessage {
                    statusBanner(err, isError: true)
                } else if let msgKey = store.statusMessageKey {
                    statusBanner(BallisticLocalization.resolve(key: msgKey, locale: locale), isError: false)
                }

                if store.targetImageUri == nil {
                    emptyPhotoCard
                } else {
                    workflowModeBar
                    groupTabsBar
                    TargetCanvasView(
                        imageUri: store.targetImageUri,
                        rotationDegrees: store.imageRotationDegrees,
                        calibration: store.calibration,
                        groups: store.groups,
                        activeGroupIndex: store.activeGroupIndex,
                        showImpactNumbers: store.showImpactNumbers,
                        zoomScale: store.zoomScale,
                        panOffsetX: store.panOffsetX,
                        panOffsetY: store.panOffsetY,
                        isCropMode: store.isCropMode,
                        cropQuad: store.cropQuad,
                        onCanvasTapped: { store.send(.canvasTapped($0)) },
                        onCropQuadChanged: { store.send(.updateCropQuad($0)) },
                        onImageLoaded: { w, h in store.send(.imageDimensionsLoaded(width: w, height: h)) },
                        onCanvasSizeChanged: { canvasSize = $0 }
                    )
                    .frame(height: 340)

                    canvasToolbar
                    if store.isCropMode {
                        cropActionBar
                    }
                    if let result = store.activeResult {
                        statsCard(result)
                    } else {
                        Text(BallisticLocalization.resolve(key: "empty_impacts_prompt", locale: locale))
                            .font(.caption)
                            .foregroundStyle(theme.onSurfaceVariant.swiftUIColor)
                            .padding(.horizontal, 4)
                    }
                }
            }
            .padding()
        }
        .background(theme.background.swiftUIColor.ignoresSafeArea())
        .navigationTitle(BallisticLocalization.resolve(key: "menu_target_analysis", locale: locale))
        .toolbar {
            ToolbarItemGroup(placement: .primaryAction) {
                Button {
                    store.send(.setCalibrationSheetPresented(true))
                } label: {
                    Image(systemName: "slider.horizontal.3")
                }
                .accessibilityLabel(BallisticLocalization.resolve(key: "target_scale_unit_label", locale: locale))

                Button {
                    store.send(.setPhotoOptionsPresented(true))
                } label: {
                    Image(systemName: "camera")
                }
                .accessibilityLabel(BallisticLocalization.resolve(key: "target_photo_options", locale: locale))

                Button {
                    store.send(.saveSessionTapped)
                } label: {
                    Image(systemName: "square.and.arrow.down")
                }
                .disabled(store.isSavingSession || store.activeResult == nil)
                .accessibilityLabel(BallisticLocalization.resolve(key: "save_target_session", locale: locale))
            }
        }
        .task {
            await store.send(.task).finish()
        }
        .confirmationDialog(
            BallisticLocalization.resolve(key: "target_photo_options", locale: locale),
            isPresented: Binding(
                get: { store.isPhotoOptionsPresented },
                set: { store.send(.setPhotoOptionsPresented($0)) }
            )
        ) {
            #if canImport(UIKit)
            if UIImagePickerController.isSourceTypeAvailable(.camera) {
                Button(BallisticLocalization.resolve(key: "btn_target_camera", locale: locale)) {
                    store.send(.setCameraPresented(true))
                }
            }
            #endif
            #if canImport(VisionKit) && os(iOS)
            if VNDocumentCameraViewController.isSupported {
                Button(BallisticLocalization.resolve(key: "scan_target_mlkit", locale: locale)) {
                    store.send(.setDocumentScannerPresented(true))
                }
            }
            #endif
            if store.targetImageUri != nil {
                Button(BallisticLocalization.resolve(key: "remove_target_photo", locale: locale), role: .destructive) {
                    store.send(.clearTargetPhoto)
                }
            }
        }
        .sheet(
            isPresented: Binding(
                get: { store.isCalibrationSheetPresented },
                set: { store.send(.setCalibrationSheetPresented($0)) }
            )
        ) {
            calibrationSettingsSheet
        }
        #if canImport(UIKit)
        .sheet(
            isPresented: Binding(
                get: { store.isCameraPresented },
                set: { store.send(.setCameraPresented($0)) }
            )
        ) {
            TargetCameraPicker { pickedURL in
                store.send(.setCameraPresented(false))
                if let pickedURL {
                    store.send(.importImageURI(pickedURL.absoluteString))
                }
            }
        }
        #endif
        #if canImport(VisionKit) && os(iOS)
        .sheet(
            isPresented: Binding(
                get: { store.isDocumentScannerPresented },
                set: { store.send(.setDocumentScannerPresented($0)) }
            )
        ) {
            TargetDocumentScannerSheet { scannedURL in
                store.send(.setDocumentScannerPresented(false))
                if let scannedURL {
                    store.send(.importImageURI(scannedURL.absoluteString))
                }
            }
        }
        #endif
        .onChange(of: selectedPhotoItem) { _, newItem in
            guard let newItem else { return }
            Task {
                if let data = try? await newItem.loadTransferable(type: Data.self) {
                    let tempURL = FileManager.default.temporaryDirectory.appendingPathComponent("gallery_\(UUID().uuidString).jpg")
                    try? data.write(to: tempURL, options: .atomic)
                    await MainActor.run {
                        store.send(.importImageURI(tempURL.absoluteString))
                    }
                }
            }
        }
    }

    private var emptyPhotoCard: some View {
        VStack(spacing: 14) {
            Image(systemName: "photo.badge.plus")
                .font(.largeTitle)
                .foregroundStyle(theme.primary.swiftUIColor)
            Text(BallisticLocalization.resolve(key: "target_no_photo_selected", locale: locale))
                .font(.headline)
            Text(BallisticLocalization.resolve(key: "target_add_photo_instruction", locale: locale))
                .font(.subheadline)
                .foregroundStyle(theme.onSurfaceVariant.swiftUIColor)
                .multilineTextAlignment(.center)

            HStack(spacing: 12) {
                PhotosPicker(selection: $selectedPhotoItem, matching: .images) {
                    Label(BallisticLocalization.resolve(key: "btn_target_gallery", locale: locale), systemImage: "photo")
                }
                .buttonStyle(.borderedProminent)

                #if canImport(VisionKit) && os(iOS)
                if VNDocumentCameraViewController.isSupported {
                    Button {
                        store.send(.setDocumentScannerPresented(true))
                    } label: {
                        Label(BallisticLocalization.resolve(key: "cd_target_manual_crop", locale: locale), systemImage: "doc.viewfinder")
                    }
                    .buttonStyle(.bordered)
                }
                #endif
            }
        }
        .padding(24)
        .frame(maxWidth: .infinity)
        .background(theme.surfaceContainer.swiftUIColor)
        .clipShape(RoundedRectangle(cornerRadius: 12))
    }

    private var workflowModeBar: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 8) {
                ForEach(TargetAnalysisMode.allCases) { mode in
                    Button(BallisticLocalization.resolve(key: mode.localizationKey, locale: locale)) {
                        store.send(.modeSelected(mode))
                    }
                    .buttonStyle(.borderedProminent)
                    .tint(store.mode == mode ? theme.primary.swiftUIColor : theme.surfaceVariant.swiftUIColor)
                }
            }
        }
    }

    private var groupTabsBar: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 8) {
                ForEach(Array(store.groups.enumerated()), id: \.element.id) { idx, group in
                    Button(group.name) {
                        store.send(.selectGroup(idx))
                    }
                    .buttonStyle(.bordered)
                    .tint(idx == store.activeGroupIndex ? theme.primary.swiftUIColor : theme.onSurfaceVariant.swiftUIColor)
                }
                if store.groups.count < 5 {
                    Button {
                        store.send(.addGroupTapped)
                    } label: {
                        Image(systemName: "plus")
                    }
                    .buttonStyle(.bordered)
                    .accessibilityLabel(BallisticLocalization.resolve(key: "cd_target_add_group", locale: locale))
                }
            }
        }
    }

    private var canvasToolbar: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 10) {
                Button {
                    store.send(.undoLastImpact)
                } label: {
                    Image(systemName: "arrow.uturn.backward")
                }
                .accessibilityLabel(BallisticLocalization.resolve(key: "undo_impact_cd", locale: locale))

                Button {
                    store.send(.clearImpacts)
                } label: {
                    Image(systemName: "trash")
                }
                .accessibilityLabel(BallisticLocalization.resolve(key: "clear_impacts_cd", locale: locale))

                Button {
                    store.send(.zoomIn)
                } label: {
                    Image(systemName: "plus.magnifyingglass")
                }
                .accessibilityLabel(BallisticLocalization.resolve(key: "cd_target_zoom_in", locale: locale))

                Button {
                    store.send(.zoomOut)
                } label: {
                    Image(systemName: "minus.magnifyingglass")
                }
                .accessibilityLabel(BallisticLocalization.resolve(key: "cd_target_zoom_out", locale: locale))

                Button {
                    store.send(.resetZoom)
                } label: {
                    Image(systemName: "arrow.up.left.and.arrow.down.right")
                }
                .accessibilityLabel(BallisticLocalization.resolve(key: "cd_target_reset_zoom", locale: locale))

                Button {
                    store.send(.rotate90Tapped(canvasWidth: Float(canvasSize.width), canvasHeight: Float(canvasSize.height)))
                } label: {
                    Image(systemName: "rotate.right")
                }
                .accessibilityLabel(BallisticLocalization.resolve(key: "cd_target_rotate_90", locale: locale))

                Button {
                    store.send(.enterCropMode(canvasWidth: Float(canvasSize.width), canvasHeight: Float(canvasSize.height)))
                } label: {
                    Image(systemName: "crop")
                }
                .accessibilityLabel(BallisticLocalization.resolve(key: "cd_target_manual_crop", locale: locale))
            }
            .buttonStyle(.bordered)
        }
    }

    private var cropActionBar: some View {
        HStack {
            Button(role: .cancel) {
                store.send(.discardCrop)
            } label: {
                Label(BallisticLocalization.resolve(key: "cd_target_discard_scan", locale: locale), systemImage: "xmark")
            }
            .buttonStyle(.bordered)

            Spacer()

            Button {
                store.send(.approveCrop(canvasWidth: Float(canvasSize.width), canvasHeight: Float(canvasSize.height)))
            } label: {
                if store.isCropping {
                    ProgressView()
                } else {
                    Label(BallisticLocalization.resolve(key: "cd_target_approve_scan", locale: locale), systemImage: "checkmark")
                }
            }
            .buttonStyle(.borderedProminent)
            .disabled(store.isCropping)
        }
        .padding()
        .background(theme.surfaceContainer.swiftUIColor)
        .clipShape(RoundedRectangle(cornerRadius: 10))
    }

    private func statsCard(_ res: TargetShotGroupResultSnapshot) -> some View {
        VStack(alignment: .leading, spacing: 10) {
            Text(BallisticLocalization.resolve(key: "label_group_size", locale: locale))
                .font(.caption.weight(.bold))
                .foregroundStyle(theme.onSurfaceVariant.swiftUIColor)

            HStack(spacing: 16) {
                metricBlock(label: "MOA", value: formatDouble(Double(res.extremeSpreadMOA)))
                metricBlock(label: "MIL", value: formatDouble(Double(res.extremeSpreadMIL)))
                metricBlock(
                    label: store.calibration.scaleUnit.symbol.uppercased(),
                    value: formatDouble(Double(store.calibration.scaleUnit == .centimeters ? res.extremeSpreadCm : res.extremeSpreadInches))
                )
                metricBlock(label: "CLICKS", value: "E:\(res.elevationClicks) W:\(res.windageClicks)")
            }

            if let coachKey = res.stringing.coachLocalizationKey {
                let isMetric = store.calibration.scaleUnit == .centimeters
                let hVal = isMetric ? res.horizontalSpreadInches * 2.54 : res.horizontalSpreadInches
                let vVal = isMetric ? res.verticalSpreadInches * 2.54 : res.verticalSpreadInches
                let suffix = store.calibration.scaleUnit.symbol
                let hStr = "\(formatDouble(Double(hVal))) \(suffix)"
                let vStr = "\(formatDouble(Double(vVal))) \(suffix)"
                let coachText: String
                switch res.stringing {
                case .verticalStringing:
                    coachText = BallisticLocalization.format(key: coachKey, locale: locale, arguments: [vStr as NSString, hStr as NSString])
                case .horizontalStringing:
                    coachText = BallisticLocalization.format(key: coachKey, locale: locale, arguments: [hStr as NSString, vStr as NSString])
                case .uniform:
                    coachText = BallisticLocalization.resolve(key: coachKey, locale: locale)
                case .none:
                    coachText = ""
                }
                if !coachText.isEmpty {
                    Text(coachText)
                        .font(.caption)
                        .foregroundStyle(theme.primary.swiftUIColor)
                }
            }
        }
        .padding()
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(theme.surfaceContainer.swiftUIColor)
        .clipShape(RoundedRectangle(cornerRadius: 12))
    }

    private func metricBlock(label: String, value: String) -> some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(label)
                .font(.caption2.weight(.semibold))
                .foregroundStyle(theme.onSurfaceVariant.swiftUIColor)
            Text(value)
                .font(.headline.monospacedDigit())
                .foregroundStyle(theme.primary.swiftUIColor)
        }
    }

    private var calibrationSettingsSheet: some View {
        NavigationStack {
            Form {
                Section(BallisticLocalization.resolve(key: "target_scale_unit_label", locale: locale)) {
                    TextField(
                        BallisticLocalization.resolve(key: "target_scale_unit_label", locale: locale),
                        text: Binding(
                            get: { store.referenceLengthInput },
                            set: { store.send(.referenceLengthChanged($0)) }
                        )
                    )
                    #if os(iOS)
                    .keyboardType(.decimalPad)
                    #endif
                }

                Section(BallisticLocalization.resolve(key: "label_target_distance", locale: locale)) {
                    TextField(
                        BallisticLocalization.resolve(key: "label_target_distance", locale: locale),
                        text: Binding(
                            get: { store.distanceInput },
                            set: { store.send(.distanceValueChanged($0)) }
                        )
                    )
                    #if os(iOS)
                    .keyboardType(.decimalPad)
                    #endif

                    Picker(
                        BallisticLocalization.resolve(key: "label_gun", locale: locale),
                        selection: Binding(
                            get: { store.calibration.gunType },
                            set: { store.send(.gunTypeSelected($0)) }
                        )
                    ) {
                        ForEach(BallisticGunType.allCases) { gun in
                            Text(BallisticLocalization.resolve(key: gun.localizationKey, locale: locale)).tag(gun)
                        }
                    }

                    Picker(
                        BallisticLocalization.resolve(key: "label_turret_clicks", locale: locale),
                        selection: Binding(
                            get: { store.calibration.turretIncrement },
                            set: { store.send(.turretIncrementSelected($0)) }
                        )
                    ) {
                        ForEach(BallisticTurretIncrement.allCases, id: \.self) { inc in
                            Text(BallisticLocalization.resolve(key: inc.localizationKey, locale: locale)).tag(inc)
                        }
                    }
                }
            }
            .navigationTitle(BallisticLocalization.resolve(key: "mode_calibrate", locale: locale))
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button(BallisticLocalization.resolve(key: "btn_done", locale: locale)) {
                        store.send(.setCalibrationSheetPresented(false))
                    }
                }
            }
        }
    }

    private func statusBanner(_ message: String, isError: Bool) -> some View {
        HStack {
            Text(message)
                .font(.caption.weight(.semibold))
                .foregroundStyle(isError ? theme.error.swiftUIColor : theme.primary.swiftUIColor)
            Spacer()
            Button {
                store.send(.dismissStatusMessage)
            } label: {
                Image(systemName: "xmark.circle")
            }
        }
        .padding(10)
        .background(theme.surfaceContainer.swiftUIColor)
        .clipShape(RoundedRectangle(cornerRadius: 10))
    }

    private func formatDouble(_ v: Double) -> String {
        String(format: "%.2f", locale: Locale(identifier: "en_US_POSIX"), v)
    }
}

#if canImport(UIKit)
private struct TargetCameraPicker: UIViewControllerRepresentable {
    let onPicked: (URL?) -> Void

    func makeCoordinator() -> Coordinator { Coordinator(onPicked: onPicked) }

    func makeUIViewController(context: Context) -> UIImagePickerController {
        let picker = UIImagePickerController()
        picker.sourceType = .camera
        picker.delegate = context.coordinator
        return picker
    }

    func updateUIViewController(_ uiViewController: UIImagePickerController, context: Context) {}

    final class Coordinator: NSObject, UIImagePickerControllerDelegate, UINavigationControllerDelegate {
        let onPicked: (URL?) -> Void
        init(onPicked: @escaping (URL?) -> Void) { self.onPicked = onPicked }

        func imagePickerControllerDidCancel(_ picker: UIImagePickerController) { onPicked(nil) }

        func imagePickerController(_ picker: UIImagePickerController, didFinishPickingMediaWithInfo info: [UIImagePickerController.InfoKey: Any]) {
            if let image = info[.originalImage] as? UIImage, let data = image.jpegData(compressionQuality: 0.9) {
                let url = FileManager.default.temporaryDirectory.appendingPathComponent("cam_target_\(UUID().uuidString).jpg")
                try? data.write(to: url, options: .atomic)
                onPicked(url)
                return
            }
            onPicked(nil)
        }
    }
}
#endif

#if canImport(VisionKit) && os(iOS)
private struct TargetDocumentScannerSheet: UIViewControllerRepresentable {
    let onScanned: (URL?) -> Void

    func makeCoordinator() -> Coordinator { Coordinator(onScanned: onScanned) }

    func makeUIViewController(context: Context) -> VNDocumentCameraViewController {
        let controller = VNDocumentCameraViewController()
        controller.delegate = context.coordinator
        return controller
    }

    func updateUIViewController(_ uiViewController: VNDocumentCameraViewController, context: Context) {}

    final class Coordinator: NSObject, VNDocumentCameraViewControllerDelegate {
        let onScanned: (URL?) -> Void
        init(onScanned: @escaping (URL?) -> Void) { self.onScanned = onScanned }

        func documentCameraViewControllerDidCancel(_ controller: VNDocumentCameraViewController) {
            onScanned(nil)
        }

        func documentCameraViewController(_ controller: VNDocumentCameraViewController, didFailWithError error: Error) {
            onScanned(nil)
        }

        func documentCameraViewController(_ controller: VNDocumentCameraViewController, didFinishWith scan: VNDocumentCameraScan) {
            guard scan.pageCount > 0 else {
                onScanned(nil)
                return
            }
            let image = scan.imageOfPage(at: 0)
            if let data = image.jpegData(compressionQuality: 0.92) {
                let url = FileManager.default.temporaryDirectory.appendingPathComponent("visionkit_\(UUID().uuidString).jpg")
                try? data.write(to: url, options: .atomic)
                onScanned(url)
                return
            }
            onScanned(nil)
        }
    }
}
#endif
