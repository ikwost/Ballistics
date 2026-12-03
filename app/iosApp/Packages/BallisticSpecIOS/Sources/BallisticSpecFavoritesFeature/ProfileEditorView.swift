import BallisticSpecClients
import BallisticSpecDesignSystem
import BallisticSpecLocalization
import ComposableArchitecture
import PhotosUI
import SwiftUI
#if canImport(UIKit)
import UIKit
#endif

public struct ProfileEditorView: View {
    @Bindable var store: StoreOf<ProfileEditorFeature>
    @Environment(\.ballisticTheme) private var theme
    @Environment(\.locale) private var locale

    @State private var selectedPhotoItem: PhotosPickerItem?
    @State private var isCameraPresented = false

    public init(store: StoreOf<ProfileEditorFeature>) {
        self.store = store
    }

    public var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    if let errorKey = store.errorLocalizationKey {
                        errorBanner(key: errorKey)
                    }
                    identitySection
                    ballisticSection
                    stabilitySection
                    photoSection
                    notesSection
                    actionButtonsSection
                }
                .padding()
            }
            .background(theme.background.swiftUIColor.ignoresSafeArea())
            .navigationTitle(
                BallisticLocalization.resolve(
                    key: store.isEditing ? "edit_profile_title" : "add_profile_title",
                    locale: locale
                )
            )
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(BallisticLocalization.resolve(key: "btn_cancel", locale: locale)) {
                        store.send(.closeTapped)
                    }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button(BallisticLocalization.resolve(key: "btn_save", locale: locale)) {
                        store.send(.saveTapped)
                    }
                    .disabled(store.isSaving)
                }
            }
            .onAppear {
                store.send(.onAppear)
            }
            .onChange(of: selectedPhotoItem) { _, newItem in
                guard let newItem else { return }
                Task {
                    if let data = try? await newItem.loadTransferable(type: Data.self) {
                        let tempURL = FileManager.default.temporaryDirectory
                            .appendingPathComponent("picker_\(UUID().uuidString).jpg")
                        if (try? data.write(to: tempURL)) != nil {
                            store.send(.photoPicked(tempURL.absoluteString))
                        }
                    }
                    selectedPhotoItem = nil
                }
            }
            #if canImport(UIKit)
            .sheet(isPresented: $isCameraPresented) {
                CameraImagePickerSheet { uri in
                    store.send(.photoPicked(uri))
                }
            }
            #endif
            .alert(
                BallisticLocalization.resolve(key: "discard_changes_title", locale: locale),
                isPresented: Binding(
                    get: { store.isDiscardConfirmationPresented },
                    set: { presented in
                        if !presented {
                            store.send(.dismissDiscardConfirmation)
                        }
                    }
                )
            ) {
                Button(BallisticLocalization.resolve(key: "btn_cancel", locale: locale), role: .cancel) {
                    store.send(.dismissDiscardConfirmation)
                }
                Button(BallisticLocalization.resolve(key: "action_discard", locale: locale), role: .destructive) {
                    store.send(.confirmDiscard)
                }
            } message: {
                Text(BallisticLocalization.resolve(key: "discard_changes_message", locale: locale))
            }
        }
    }

    private func errorBanner(key: String) -> some View {
        HStack(spacing: 10) {
            Image(systemName: "exclamationmark.triangle.fill")
                .foregroundStyle(theme.error.swiftUIColor)
            Text(BallisticLocalization.resolve(key: key, locale: locale))
                .font(.subheadline.weight(.medium))
                .foregroundStyle(theme.onBackground.swiftUIColor)
            Spacer()
            Button {
                store.send(.dismissError)
            } label: {
                Image(systemName: "xmark")
                    .font(.caption.weight(.bold))
            }
        }
        .padding()
        .background(theme.error.swiftUIColor.opacity(0.16))
        .clipShape(RoundedRectangle(cornerRadius: 12))
    }

    private var identitySection: some View {
        sectionCard(titleKey: "section_profile_identity") {
            VStack(alignment: .leading, spacing: 12) {
                textFieldRow(
                    titleKey: "profile_name_label",
                    text: Binding(
                        get: { store.title },
                        set: { store.send(.titleChanged($0)) }
                    )
                )

                textFieldRow(
                    titleKey: "label_rifle_name",
                    text: Binding(
                        get: { store.rifleName },
                        set: { store.send(.rifleNameChanged($0)) }
                    )
                )

                HStack {
                    Text(BallisticLocalization.resolve(key: "label_gun", locale: locale))
                        .font(.subheadline)
                        .foregroundStyle(theme.onBackground.swiftUIColor)
                    Spacer()
                    Picker(
                        BallisticLocalization.resolve(key: "label_gun", locale: locale),
                        selection: Binding(
                            get: { store.gunType },
                            set: { store.send(.gunTypeSelected($0)) }
                        )
                    ) {
                        ForEach(BallisticGunType.allCases) { gunType in
                            Text(BallisticLocalization.resolve(key: gunType.localizationKey, locale: locale))
                                .tag(gunType)
                        }
                    }
                    .labelsHidden()
                }

                HStack {
                    Text(BallisticLocalization.resolve(key: "label_caliber", locale: locale))
                        .font(.subheadline)
                        .foregroundStyle(theme.onBackground.swiftUIColor)
                    Spacer()
                    Picker(
                        BallisticLocalization.resolve(key: "label_caliber", locale: locale),
                        selection: Binding(
                            get: { store.caliber },
                            set: { store.send(.caliberSelected($0)) }
                        )
                    ) {
                        ForEach(BallisticCaliber.allCases) { caliber in
                            Text(caliber.displayName)
                                .tag(caliber)
                        }
                    }
                    .labelsHidden()
                }
            }
        }
    }

    private var ballisticSection: some View {
        sectionCard(titleKey: "ammo_rifle_params") {
            VStack(alignment: .leading, spacing: 12) {
                numericRow(
                    titleKey: "label_bullet_grain",
                    unitLabel: "gr",
                    text: Binding(
                        get: { store.bulletGrain },
                        set: { store.send(.bulletGrainChanged($0)) }
                    )
                )

                HStack(spacing: 8) {
                    numericRow(
                        titleKey: "muzzle_velocity",
                        unitLabel: store.velocityUnit.symbol,
                        text: Binding(
                            get: { store.velocityText },
                            set: { store.send(.velocityTextChanged($0)) }
                        )
                    )
                    Button(store.velocityUnit.symbol) {
                        let next: BallisticVelocityUnit = store.velocityUnit == .feetPerSecond ? .metersPerSecond : .feetPerSecond
                        store.send(.velocityUnitToggled(next))
                    }
                    .buttonStyle(.bordered)
                }

                numericRow(
                    titleKey: "ballistic_coefficient",
                    unitLabel: "G1",
                    text: Binding(
                        get: { store.bcText },
                        set: { store.send(.bcTextChanged($0)) }
                    )
                )

                HStack(spacing: 8) {
                    numericRow(
                        titleKey: "col_distance",
                        unitLabel: store.distanceUnit.symbol,
                        text: Binding(
                            get: { store.distanceText },
                            set: { store.send(.distanceTextChanged($0)) }
                        )
                    )
                    Button(store.distanceUnit.symbol) {
                        let next: BallisticDistanceUnit = store.distanceUnit == .yards ? .meters : .yards
                        store.send(.distanceUnitSelected(next))
                    }
                    .buttonStyle(.bordered)
                }

                numericRow(
                    titleKey: "zero_distance",
                    unitLabel: store.distanceUnit.symbol,
                    text: Binding(
                        get: { store.zeroDistanceText },
                        set: { store.send(.zeroDistanceTextChanged($0)) }
                    )
                )

                numericRow(
                    titleKey: "riser_height",
                    unitLabel: "in",
                    text: Binding(
                        get: { store.riserHeightText },
                        set: { store.send(.riserHeightTextChanged($0)) }
                    )
                )

                HStack {
                    Text(BallisticLocalization.resolve(key: "label_turret_clicks", locale: locale))
                        .font(.subheadline)
                        .foregroundStyle(theme.onBackground.swiftUIColor)
                    Spacer()
                    Picker(
                        BallisticLocalization.resolve(key: "label_turret_clicks", locale: locale),
                        selection: Binding(
                            get: { store.turretIncrement },
                            set: { store.send(.turretIncrementSelected($0)) }
                        )
                    ) {
                        ForEach(BallisticTurretIncrement.allCases, id: \.self) { inc in
                            Text(BallisticLocalization.resolve(key: inc.localizationKey, locale: locale))
                                .tag(inc)
                        }
                    }
                    .labelsHidden()
                }
            }
        }
    }

    private var stabilitySection: some View {
        sectionCard(titleKey: "stability_title") {
            VStack(alignment: .leading, spacing: 12) {
                HStack {
                    Text(BallisticLocalization.resolve(key: "stability_title", locale: locale))
                        .font(.subheadline.weight(.medium))
                        .foregroundStyle(theme.onBackground.swiftUIColor)
                    Spacer()
                    if let sg = store.stability.factor, let level = store.stability.classification {
                        Text(
                            String(format: "%.2f • ", locale: Locale(identifier: "en_US_POSIX"), Double(sg))
                                + BallisticLocalization.resolve(key: level.localizationKey, locale: locale)
                        )
                        .font(.caption.monospacedDigit().weight(.semibold))
                        .foregroundStyle(theme.primary.swiftUIColor)
                    } else {
                        Text("—")
                            .font(.caption.monospacedDigit())
                            .foregroundStyle(theme.onSurfaceVariant.swiftUIColor)
                    }
                }

                numericRow(
                    titleKey: "barrel_twist_label",
                    unitLabel: "in",
                    text: Binding(
                        get: { store.barrelTwistText },
                        set: { store.send(.barrelTwistTextChanged($0)) }
                    )
                )

                numericRow(
                    titleKey: "bullet_length_label",
                    unitLabel: "in",
                    text: Binding(
                        get: { store.bulletLengthText },
                        set: { store.send(.bulletLengthTextChanged($0)) }
                    )
                )

                Picker(
                    BallisticLocalization.resolve(key: "twist_direction_label", locale: locale),
                    selection: Binding(
                        get: { store.twistDirection },
                        set: { store.send(.twistDirectionSelected($0)) }
                    )
                ) {
                    ForEach(BallisticTwistDirection.allCases, id: \.self) { dir in
                        Text(BallisticLocalization.resolve(key: dir.localizationKey, locale: locale))
                            .tag(dir)
                    }
                }
                .pickerStyle(.segmented)
                .labelsHidden()
            }
        }
    }

    private var photoSection: some View {
        sectionCard(titleKey: "target_photo_options") {
            VStack(alignment: .leading, spacing: 10) {
                if let imageUri = store.imageUri {
                    HStack {
                        Image(systemName: "photo.fill")
                            .foregroundStyle(theme.primary.swiftUIColor)
                        Text(URL(string: imageUri)?.lastPathComponent ?? imageUri)
                            .font(.caption.monospaced())
                            .lineLimit(1)
                            .foregroundStyle(theme.onBackground.swiftUIColor)
                        Spacer()
                        Button(BallisticLocalization.resolve(key: "remove_target_photo", locale: locale), role: .destructive) {
                            store.send(.removePhotoTapped)
                        }
                        .buttonStyle(.bordered)
                    }
                }

                HStack(spacing: 12) {
                    PhotosPicker(
                        selection: $selectedPhotoItem,
                        matching: .images,
                        photoLibrary: .shared()
                    ) {
                        Label(
                            BallisticLocalization.resolve(key: "pick_photo_gallery", locale: locale),
                            systemImage: "photo.on.rectangle"
                        )
                    }
                    .buttonStyle(.bordered)

                    #if canImport(UIKit)
                    if UIImagePickerController.isSourceTypeAvailable(.camera) {
                        Button {
                            isCameraPresented = true
                        } label: {
                            Label(
                                BallisticLocalization.resolve(key: "take_photo_camera", locale: locale),
                                systemImage: "camera"
                            )
                        }
                        .buttonStyle(.bordered)
                    }
                    #endif
                }
            }
        }
    }

    private var notesSection: some View {
        sectionCard(titleKey: "section_notes") {
            VStack(alignment: .leading, spacing: 6) {
                TextField(
                    BallisticLocalization.resolve(key: "section_notes", locale: locale),
                    text: Binding(
                        get: { store.notes },
                        set: { store.send(.notesChanged($0)) }
                    ),
                    axis: .vertical
                )
                .lineLimit(3...6)
                .padding(8)
                .background(theme.background.swiftUIColor)
                .clipShape(RoundedRectangle(cornerRadius: 8))
                .overlay(
                    RoundedRectangle(cornerRadius: 8)
                        .stroke(theme.outline.swiftUIColor.opacity(0.45), lineWidth: 1)
                )

                Text(
                    BallisticLocalization.format(
                        key: "notes_counter_format",
                        locale: locale,
                        arguments: [Int64(store.notes.count)]
                    )
                )
                .font(.caption)
                .foregroundStyle(theme.onSurfaceVariant.swiftUIColor)
            }
        }
    }

    private var actionButtonsSection: some View {
        VStack(spacing: 10) {
            Button {
                store.send(.saveTapped)
            } label: {
                Text(
                    BallisticLocalization.resolve(
                        key: store.isEditing ? "btn_save_changes" : "btn_save_profile",
                        locale: locale
                    )
                )
                .frame(maxWidth: .infinity)
            }
            .buttonStyle(.borderedProminent)
            .disabled(store.isSaving)

            if store.isEditing {
                Button {
                    store.send(.saveAsNewTapped)
                } label: {
                    Text(BallisticLocalization.resolve(key: "btn_save_as_new_profile", locale: locale))
                        .frame(maxWidth: .infinity)
                }
                .buttonStyle(.bordered)
                .disabled(store.isSaving)
            }
        }
    }

    private func sectionCard<Content: View>(
        titleKey: String,
        @ViewBuilder content: () -> Content
    ) -> some View {
        VStack(alignment: .leading, spacing: 12) {
            Text(BallisticLocalization.resolve(key: titleKey, locale: locale))
                .font(.headline)
                .foregroundStyle(theme.primary.swiftUIColor)
            content()
        }
        .padding()
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(theme.surfaceContainer.swiftUIColor)
        .clipShape(RoundedRectangle(cornerRadius: 14))
    }

    private func textFieldRow(
        titleKey: String,
        text: Binding<String>
    ) -> some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(BallisticLocalization.resolve(key: titleKey, locale: locale))
                .font(.caption)
                .foregroundStyle(theme.onSurfaceVariant.swiftUIColor)
            TextField("", text: text)
                .padding(.vertical, 8)
                .padding(.horizontal, 10)
                .background(theme.background.swiftUIColor)
                .clipShape(RoundedRectangle(cornerRadius: 8))
                .overlay(
                    RoundedRectangle(cornerRadius: 8)
                        .stroke(theme.outline.swiftUIColor.opacity(0.45), lineWidth: 1)
                )
        }
    }

    private func numericRow(
        titleKey: String,
        unitLabel: String,
        text: Binding<String>
    ) -> some View {
        HStack(spacing: 10) {
            Text(BallisticLocalization.resolve(key: titleKey, locale: locale))
                .font(.subheadline)
                .foregroundStyle(theme.onBackground.swiftUIColor)
            Spacer()
            TextField("", text: text)
                .keyboardType(.decimalPad)
                .multilineTextAlignment(.trailing)
                .font(.system(.body, design: .monospaced))
                .frame(width: 88)
                .padding(.vertical, 6)
                .padding(.horizontal, 8)
                .background(theme.background.swiftUIColor)
                .clipShape(RoundedRectangle(cornerRadius: 8))
                .overlay(
                    RoundedRectangle(cornerRadius: 8)
                        .stroke(theme.outline.swiftUIColor.opacity(0.45), lineWidth: 1)
                )
            Text(unitLabel)
                .font(.caption.monospaced())
                .foregroundStyle(theme.onSurfaceVariant.swiftUIColor)
                .frame(minWidth: 28, alignment: .leading)
        }
    }
}

#if canImport(UIKit)
private struct CameraImagePickerSheet: UIViewControllerRepresentable {
    let onPickedUri: (String) -> Void
    @Environment(\.dismiss) private var dismiss

    func makeCoordinator() -> Coordinator {
        Coordinator(onPickedUri: onPickedUri, dismiss: dismiss)
    }

    func makeUIViewController(context: Context) -> UIImagePickerController {
        let picker = UIImagePickerController()
        picker.sourceType = .camera
        picker.delegate = context.coordinator
        return picker
    }

    func updateUIViewController(_ uiViewController: UIImagePickerController, context: Context) {}

    final class Coordinator: NSObject, UINavigationControllerDelegate, UIImagePickerControllerDelegate {
        let onPickedUri: (String) -> Void
        let dismiss: DismissAction

        init(onPickedUri: @escaping (String) -> Void, dismiss: DismissAction) {
            self.onPickedUri = onPickedUri
            self.dismiss = dismiss
        }

        func imagePickerController(
            _ picker: UIImagePickerController,
            didFinishPickingMediaWithInfo info: [UIImagePickerController.InfoKey: Any]
        ) {
            if let image = info[.originalImage] as? UIImage,
               let data = image.jpegData(compressionQuality: 0.9)
            {
                let url = FileManager.default.temporaryDirectory
                    .appendingPathComponent("camera_\(UUID().uuidString).jpg")
                if (try? data.write(to: url)) != nil {
                    onPickedUri(url.absoluteString)
                }
            }
            dismiss()
        }

        func imagePickerControllerDidCancel(_ picker: UIImagePickerController) {
            dismiss()
        }
    }
}
#endif
