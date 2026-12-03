import BallisticSpecClients
import BallisticSpecDesignSystem
import BallisticSpecLocalization
import ComposableArchitecture
import SwiftUI
#if canImport(CoreImage) && canImport(UIKit)
import CoreImage.CIFilterBuiltins
import UIKit
#endif

public struct MatchManagementView: View {
    @Bindable var store: StoreOf<MatchManagementFeature>
    @Environment(\.ballisticTheme) private var theme
    @Environment(\.locale) private var locale

    public init(store: StoreOf<MatchManagementFeature>) {
        self.store = store
    }

    public var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                if let msg = store.statusMessage {
                    statusBanner(msg)
                }

                if store.sectors.isEmpty {
                    emptyStateCard
                } else {
                    sectorPickerStrip
                    if let activeSector = selectedSector {
                        sectorContent(activeSector)
                    }
                }
            }
            .padding()
        }
        .background(theme.background.swiftUIColor.ignoresSafeArea())
        .navigationTitle(BallisticLocalization.resolve(key: "match_management_title", locale: locale))
        .toolbar {
            ToolbarItemGroup(placement: .primaryAction) {
                Button {
                    store.send(.openImportSheet)
                } label: {
                    Image(systemName: "qrcode.viewfinder")
                }
                .accessibilityLabel(BallisticLocalization.resolve(key: "match_import_qr_cd", locale: locale))

                Button {
                    store.send(.openCreateMatch)
                } label: {
                    Image(systemName: "plus")
                }
                .accessibilityLabel(BallisticLocalization.resolve(key: "match_new_match_cd", locale: locale))
            }
        }
        .task {
            await store.send(.task).finish()
        }
        .sheet(
            isPresented: Binding(
                get: { store.isCreateMatchPresented },
                set: { if !$0 { store.send(.dismissCreateMatch) } }
            )
        ) {
            createMatchSheet
        }
        .sheet(
            isPresented: Binding(
                get: { store.createStageSectorId != nil },
                set: { if !$0 { store.send(.dismissCreateStage) } }
            )
        ) {
            createStageSheet
        }
        .sheet(
            isPresented: Binding(
                get: { store.addTargetCardId != nil },
                set: { if !$0 { store.send(.dismissAddTarget) } }
            )
        ) {
            addTargetSheet
        }
        .sheet(
            isPresented: Binding(
                get: { store.exportedMatchCode != nil },
                set: { if !$0 { store.send(.dismissExportSheet) } }
            )
        ) {
            qrShareSheet
        }
        .sheet(
            isPresented: Binding(
                get: { store.isImportSheetPresented },
                set: { if !$0 { store.send(.dismissImportSheet) } }
            )
        ) {
            importMatchSheet
        }
    }

    private var selectedSector: MatchSectorSnapshot? {
        if let id = store.selectedSectorId,
           let matched = store.sectors.first(where: { $0.id == id }) {
            return matched
        }
        return store.sectors.first
    }

    private func statusBanner(_ message: String) -> some View {
        HStack(spacing: 10) {
            Image(systemName: "checkmark.circle.fill")
                .foregroundStyle(theme.primary.swiftUIColor)
            Text(message)
                .font(.subheadline.weight(.medium))
                .foregroundStyle(theme.onBackground.swiftUIColor)
            Spacer()
            Button {
                store.send(.dismissStatusMessage)
            } label: {
                Image(systemName: "xmark")
                    .font(.caption.weight(.bold))
            }
        }
        .padding()
        .background(theme.surfaceContainer.swiftUIColor)
        .clipShape(RoundedRectangle(cornerRadius: 12))
    }

    private var emptyStateCard: some View {
        VStack(spacing: 14) {
            Image(systemName: "flag.2.crossed")
                .font(.largeTitle)
                .foregroundStyle(theme.primary.swiftUIColor)
            Text(BallisticLocalization.resolve(key: "match_empty_title", locale: locale))
                .font(.headline)
                .foregroundStyle(theme.onBackground.swiftUIColor)
            Text(BallisticLocalization.resolve(key: "match_empty_description", locale: locale))
                .font(.subheadline)
                .multilineTextAlignment(.center)
                .foregroundStyle(theme.onSurfaceVariant.swiftUIColor)
            HStack(spacing: 12) {
                Button(BallisticLocalization.resolve(key: "match_create_first_button", locale: locale)) {
                    store.send(.openCreateMatch)
                }
                .buttonStyle(.borderedProminent)

                Button(BallisticLocalization.resolve(key: "match_import_button", locale: locale)) {
                    store.send(.openImportSheet)
                }
                .buttonStyle(.bordered)
            }
        }
        .padding(24)
        .frame(maxWidth: .infinity)
        .background(theme.surfaceContainer.swiftUIColor)
        .clipShape(RoundedRectangle(cornerRadius: 14))
    }

    private var sectorPickerStrip: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 8) {
                ForEach(store.sectors) { sector in
                    let isSelected = sector.id == selectedSector?.id
                    Button(sector.name) {
                        store.send(.selectSector(sector.id))
                    }
                    .buttonStyle(.borderedProminent)
                    .tint(isSelected ? theme.primary.swiftUIColor : theme.surfaceContainer.swiftUIColor)
                    .foregroundStyle(isSelected ? theme.onPrimary.swiftUIColor : theme.onBackground.swiftUIColor)
                }
            }
        }
    }

    private func sectorContent(_ sector: MatchSectorSnapshot) -> some View {
        VStack(alignment: .leading, spacing: 14) {
            HStack {
                VStack(alignment: .leading, spacing: 2) {
                    Text(sector.name)
                        .font(.title3.weight(.bold))
                        .foregroundStyle(theme.onBackground.swiftUIColor)
                    Text(
                        BallisticLocalization.format(
                            key: "match_stages_programmed_format",
                            locale: locale,
                            arguments: [Int64(sector.stages.count)]
                        )
                    )
                    .font(.caption)
                    .foregroundStyle(theme.onSurfaceVariant.swiftUIColor)
                }
                Spacer()
                Button {
                    store.send(.exportMatchTapped(sector))
                } label: {
                    Label(BallisticLocalization.resolve(key: "match_export_qr_button", locale: locale), systemImage: "qrcode")
                }
                .buttonStyle(.bordered)

                Button {
                    store.send(.openCreateStage(sectorId: sector.id))
                } label: {
                    Label(BallisticLocalization.resolve(key: "match_add_stage_button", locale: locale), systemImage: "plus")
                }
                .buttonStyle(.borderedProminent)

                Button(role: .destructive) {
                    store.send(.deleteSector(sector.id))
                } label: {
                    Image(systemName: "trash")
                }
                .buttonStyle(.bordered)
                .accessibilityLabel(BallisticLocalization.resolve(key: "match_delete_match_cd", locale: locale))
            }

            ForEach(sector.stages) { stage in
                stageCard(stage)
            }
        }
    }

    private func stageCard(_ stage: MatchStageSnapshot) -> some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack {
                VStack(alignment: .leading, spacing: 2) {
                    Text(stage.name)
                        .font(.headline)
                        .foregroundStyle(theme.primary.swiftUIColor)
                    Text(
                        BallisticLocalization.format(
                            key: "match_stage_time_targets_format",
                            locale: locale,
                            arguments: [Int64(stage.timeLimitSeconds), Int64(stage.totalTargetCount)]
                        )
                    )
                    .font(.caption.monospacedDigit())
                    .foregroundStyle(theme.onSurfaceVariant.swiftUIColor)
                }

                Spacer()

                Button(BallisticLocalization.resolve(key: "match_stage_engage_button", locale: locale)) {
                    store.send(.engageStageTapped(stage))
                }
                .buttonStyle(.borderedProminent)
                .disabled(stage.allEntries.isEmpty)

                Button(role: .destructive) {
                    store.send(.deleteStage(stage.id))
                } label: {
                    Image(systemName: "trash")
                }
                .buttonStyle(.bordered)
                .accessibilityLabel(BallisticLocalization.resolve(key: "match_delete_stage_cd", locale: locale))
            }

            if !stage.description.isEmpty {
                Text(stage.description)
                    .font(.caption)
                    .foregroundStyle(theme.onSurfaceVariant.swiftUIColor)
            }

            ForEach(stage.cards) { card in
                VStack(alignment: .leading, spacing: 8) {
                    HStack {
                        Text(card.cardName)
                            .font(.subheadline.weight(.semibold))
                            .foregroundStyle(theme.onBackground.swiftUIColor)
                        Spacer()
                        Button {
                            store.send(.openAddTarget(cardId: card.id))
                        } label: {
                            Label(
                                BallisticLocalization.resolve(key: "match_add_target_button", locale: locale),
                                systemImage: "plus.circle"
                            )
                            .font(.caption.weight(.semibold))
                        }
                        .buttonStyle(.bordered)
                    }

                    if card.entries.isEmpty {
                        Text(BallisticLocalization.resolve(key: "match_no_targets_in_card", locale: locale))
                            .font(.caption)
                            .foregroundStyle(theme.onSurfaceVariant.swiftUIColor)
                    } else {
                        ForEach(card.entries) { entry in
                            targetEntryRow(entry)
                        }
                    }
                }
                .padding(10)
                .background(theme.background.swiftUIColor.opacity(0.6))
                .clipShape(RoundedRectangle(cornerRadius: 10))
            }
        }
        .padding()
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(theme.surfaceContainer.swiftUIColor)
        .clipShape(RoundedRectangle(cornerRadius: 14))
    }

    private func targetEntryRow(_ entry: MatchTargetEntrySnapshot) -> some View {
        let displayDistance = store.isMetricDistance ? entry.distanceMeters : (entry.distanceMeters / 0.9144)
        let unitLabel = store.isMetricDistance ? "m" : "yd"
        return HStack {
            VStack(alignment: .leading, spacing: 2) {
                Text(entry.label)
                    .font(.subheadline.weight(.medium))
                    .foregroundStyle(theme.onBackground.swiftUIColor)
                Text(
                    String(
                        format: "%.0f %@ • %.0f° inc • %.0f° az",
                        locale: Locale(identifier: "en_US_POSIX"),
                        Double(displayDistance),
                        unitLabel,
                        Double(entry.inclinationDegrees),
                        Double(entry.azimuthDegrees)
                    )
                )
                .font(.caption.monospacedDigit())
                .foregroundStyle(theme.secondary.swiftUIColor)
            }
            Spacer()
            Button(role: .destructive) {
                store.send(.deleteTargetEntry(entry.id))
            } label: {
                Image(systemName: "xmark.circle")
                    .font(.caption)
            }
            .buttonStyle(.plain)
            .accessibilityLabel(BallisticLocalization.resolve(key: "match_delete_target_cd", locale: locale))
        }
        .padding(.vertical, 2)
    }

    private var createMatchSheet: some View {
        NavigationStack {
            Form {
                TextField(
                    BallisticLocalization.resolve(key: "match_name_placeholder", locale: locale),
                    text: Binding(
                        get: { store.newMatchName },
                        set: { store.send(.newMatchNameChanged($0)) }
                    )
                )
                if let errorKey = store.matchErrorKey {
                    Text(BallisticLocalization.resolve(key: errorKey, locale: locale))
                        .foregroundStyle(theme.error.swiftUIColor)
                }
            }
            .navigationTitle(BallisticLocalization.resolve(key: "match_create_match_title", locale: locale))
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(BallisticLocalization.resolve(key: "btn_cancel", locale: locale)) {
                        store.send(.dismissCreateMatch)
                    }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button(BallisticLocalization.resolve(key: "match_create_button", locale: locale)) {
                        store.send(.confirmCreateMatch)
                    }
                }
            }
        }
    }

    private var createStageSheet: some View {
        NavigationStack {
            Form {
                TextField(
                    BallisticLocalization.resolve(key: "match_stage_name_placeholder", locale: locale),
                    text: Binding(
                        get: { store.newStageName },
                        set: { store.send(.newStageNameChanged($0)) }
                    )
                )
                TextField(
                    BallisticLocalization.resolve(key: "match_time_limit_label", locale: locale),
                    text: Binding(
                        get: { store.newStageTimeLimit },
                        set: { store.send(.newStageTimeLimitChanged($0)) }
                    )
                )
                .keyboardType(.numberPad)
                TextField(
                    BallisticLocalization.resolve(key: "match_stage_description_placeholder", locale: locale),
                    text: Binding(
                        get: { store.newStageDescription },
                        set: { store.send(.newStageDescriptionChanged($0)) }
                    )
                )
                if let errorKey = store.stageErrorKey {
                    Text(BallisticLocalization.resolve(key: errorKey, locale: locale))
                        .foregroundStyle(theme.error.swiftUIColor)
                }
            }
            .navigationTitle(BallisticLocalization.resolve(key: "match_add_stage_title", locale: locale))
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(BallisticLocalization.resolve(key: "btn_cancel", locale: locale)) {
                        store.send(.dismissCreateStage)
                    }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button(BallisticLocalization.resolve(key: "match_add_button", locale: locale)) {
                        store.send(.confirmCreateStage)
                    }
                }
            }
        }
    }

    private var addTargetSheet: some View {
        NavigationStack {
            Form {
                TextField(
                    BallisticLocalization.resolve(key: "match_target_placeholder", locale: locale),
                    text: Binding(
                        get: { store.newTargetLabel },
                        set: { store.send(.newTargetLabelChanged($0)) }
                    )
                )
                TextField(
                    BallisticLocalization.resolve(
                        key: store.isMetricDistance ? "match_distance_meters_label" : "match_distance_yards_label",
                        locale: locale
                    ),
                    text: Binding(
                        get: { store.newTargetDistance },
                        set: { store.send(.newTargetDistanceChanged($0)) }
                    )
                )
                .keyboardType(.decimalPad)
                TextField(
                    BallisticLocalization.resolve(key: "match_incline_label", locale: locale),
                    text: Binding(
                        get: { store.newTargetIncline },
                        set: { store.send(.newTargetInclineChanged($0)) }
                    )
                )
                .keyboardType(.numbersAndPunctuation)
                TextField(
                    BallisticLocalization.resolve(key: "match_azimuth_label", locale: locale),
                    text: Binding(
                        get: { store.newTargetAzimuth },
                        set: { store.send(.newTargetAzimuthChanged($0)) }
                    )
                )
                .keyboardType(.decimalPad)
                TextField(
                    "\(BallisticLocalization.resolve(key: "unit_wind_speed", locale: locale)) (\(store.windSpeedUnit.symbol))",
                    text: Binding(
                        get: { store.newTargetWindSpeed },
                        set: { store.send(.newTargetWindSpeedChanged($0)) }
                    )
                )
                .keyboardType(.decimalPad)

                if let errorKey = store.targetErrorKey {
                    Text(BallisticLocalization.resolve(key: errorKey, locale: locale))
                        .foregroundStyle(theme.error.swiftUIColor)
                }
            }
            .navigationTitle(BallisticLocalization.resolve(key: "match_add_target_title", locale: locale))
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(BallisticLocalization.resolve(key: "btn_cancel", locale: locale)) {
                        store.send(.dismissAddTarget)
                    }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button(BallisticLocalization.resolve(key: "match_add_button", locale: locale)) {
                        store.send(.confirmAddTarget)
                    }
                }
            }
        }
    }

    private var qrShareSheet: some View {
        NavigationStack {
            VStack(spacing: 16) {
                Text(store.exportedMatchName ?? "")
                    .font(.headline)

                if let code = store.exportedMatchCode {
                    #if canImport(CoreImage) && canImport(UIKit)
                    if let qrImage = generateQrImage(from: code) {
                        Image(uiImage: qrImage)
                            .interpolation(.none)
                            .resizable()
                            .scaledToFit()
                            .frame(width: 220, height: 220)
                            .padding(8)
                            .background(Color.white)
                            .clipShape(RoundedRectangle(cornerRadius: 12))
                    }
                    #endif

                    Text(BallisticLocalization.resolve(key: "match_qr_instructions", locale: locale))
                        .font(.caption)
                        .multilineTextAlignment(.center)
                        .foregroundStyle(theme.onSurfaceVariant.swiftUIColor)

                    ShareLink(item: code) {
                        Label(BallisticLocalization.resolve(key: "match_qr_copy_button", locale: locale), systemImage: "square.and.arrow.up")
                    }
                    .buttonStyle(.borderedProminent)
                }
            }
            .padding()
            .navigationTitle(BallisticLocalization.resolve(key: "match_qr_dialog_title", locale: locale))
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button(BallisticLocalization.resolve(key: "btn_done", locale: locale)) {
                        store.send(.dismissExportSheet)
                    }
                }
            }
        }
    }

    private var importMatchSheet: some View {
        NavigationStack {
            Form {
                Section {
                    Text(BallisticLocalization.resolve(key: "match_import_instructions", locale: locale))
                        .font(.caption)
                        .foregroundStyle(theme.onSurfaceVariant.swiftUIColor)
                    TextField(
                        "BSPEC1:...",
                        text: Binding(
                            get: { store.importCodeInput },
                            set: { store.send(.importCodeInputChanged($0)) }
                        ),
                        axis: .vertical
                    )
                    .lineLimit(3...6)
                    if let error = store.importErrorText {
                        Text(error.hasPrefix("match_") ? BallisticLocalization.resolve(key: error, locale: locale) : error)
                            .foregroundStyle(theme.error.swiftUIColor)
                    }
                }
            }
            .navigationTitle(BallisticLocalization.resolve(key: "match_import_dialog_title", locale: locale))
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(BallisticLocalization.resolve(key: "btn_cancel", locale: locale)) {
                        store.send(.dismissImportSheet)
                    }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button(BallisticLocalization.resolve(key: "match_import_button", locale: locale)) {
                        store.send(.confirmImportMatch)
                    }
                }
            }
        }
    }

    #if canImport(CoreImage) && canImport(UIKit)
    private func generateQrImage(from string: String) -> UIImage? {
        let context = CIContext()
        let filter = CIFilter.qrCodeGenerator()
        filter.message = Data(string.utf8)
        filter.correctionLevel = "M"
        guard let outputImage = filter.outputImage else { return nil }
        let scaled = outputImage.transformed(by: CGAffineTransform(scaleX: 8, y: 8))
        guard let cgImage = context.createCGImage(scaled, from: scaled.extent) else { return nil }
        return UIImage(cgImage: cgImage)
    }
    #endif
}
