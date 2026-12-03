import BallisticSpecClients
import BallisticSpecDesignSystem
import BallisticSpecLocalization
import SwiftUI

public struct WezSimulationView: View {
    let parameters: WezRequestParameters
    let result: WezSimulationSnapshot?
    let isRunning: Bool
    let onSilhouetteChanged: (WezSilhouetteOption) -> Void
    let onMvSdChanged: (Float) -> Void
    let onRiflePrecisionChanged: (Float) -> Void
    let onWindSdChanged: (Float) -> Void
    let onRunSimulation: () -> Void
    let onDismiss: () -> Void

    @Environment(\.ballisticTheme) private var theme
    @Environment(\.locale) private var locale

    public init(
        parameters: WezRequestParameters,
        result: WezSimulationSnapshot?,
        isRunning: Bool,
        onSilhouetteChanged: @escaping (WezSilhouetteOption) -> Void,
        onMvSdChanged: @escaping (Float) -> Void,
        onRiflePrecisionChanged: @escaping (Float) -> Void,
        onWindSdChanged: @escaping (Float) -> Void,
        onRunSimulation: @escaping () -> Void,
        onDismiss: @escaping () -> Void
    ) {
        self.parameters = parameters
        self.result = result
        self.isRunning = isRunning
        self.onSilhouetteChanged = onSilhouetteChanged
        self.onMvSdChanged = onMvSdChanged
        self.onRiflePrecisionChanged = onRiflePrecisionChanged
        self.onWindSdChanged = onWindSdChanged
        self.onRunSimulation = onRunSimulation
        self.onDismiss = onDismiss
    }

    public var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    if let sim = result {
                        resultHero(sim)
                        scatterPlot(sim)
                    }

                    silhouetteSection
                    uncertaintySection

                    Button {
                        onRunSimulation()
                    } label: {
                        HStack {
                            if isRunning {
                                ProgressView()
                            }
                            Text(BallisticLocalization.resolve(key: "wez_run_simulation", locale: locale))
                        }
                        .frame(maxWidth: .infinity)
                    }
                    .buttonStyle(.borderedProminent)
                    .disabled(isRunning)
                }
                .padding()
            }
            .background(theme.background.swiftUIColor.ignoresSafeArea())
            .navigationTitle(BallisticLocalization.resolve(key: "wez_sheet_title", locale: locale))
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button(BallisticLocalization.resolve(key: "btn_done", locale: locale)) {
                        onDismiss()
                    }
                }
            }
        }
    }

    private func resultHero(_ sim: WezSimulationSnapshot) -> some View {
        let hitPct = String(format: "%.1f%%", locale: Locale(identifier: "en_US_POSIX"), Double(sim.hitProbabilityPercent))
        return VStack(alignment: .leading, spacing: 6) {
            Text(
                BallisticLocalization.format(
                    key: "wez_hit_probability_format",
                    locale: locale,
                    arguments: [hitPct as NSString]
                )
            )
            .font(.title3.weight(.bold))
            .foregroundStyle(theme.primary.swiftUIColor)

            Text("\(sim.hitsCount) / \(sim.totalRounds) • CI \(sim.wilsonDisplayText)")
                .font(.caption.monospacedDigit())
                .foregroundStyle(theme.onSurfaceVariant.swiftUIColor)

            Text(
                "\(BallisticLocalization.resolve(key: "wez_variance_primary_caption", locale: locale)): \(sim.primaryMissFactor)"
            )
            .font(.subheadline)
            .foregroundStyle(theme.onBackground.swiftUIColor)
        }
        .padding()
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(theme.surfaceContainer.swiftUIColor)
        .clipShape(RoundedRectangle(cornerRadius: 12))
    }

    private func scatterPlot(_ sim: WezSimulationSnapshot) -> some View {
        let viewportHalfCm: CGFloat = max(40.0, CGFloat(max(parameters.silhouette.widthCm, parameters.silhouette.heightCm)) * 0.9)

        return Canvas { context, size in
            let center = CGPoint(x: size.width * 0.5, y: size.height * 0.5)
            let scale = min(size.width, size.height) / (viewportHalfCm * 2)

            // Draw target silhouette outline
            let wPx = CGFloat(parameters.silhouette.widthCm) * cos(CGFloat(parameters.aspectAngleDegrees) * .pi / 180.0) * scale
            let hPx = CGFloat(parameters.silhouette.heightCm) * scale
            let targetRect = CGRect(x: center.x - wPx * 0.5, y: center.y - hPx * 0.5, width: max(4, wPx), height: max(4, hPx))
            let silhouettePath = parameters.silhouette.isCircular
                ? Path(ellipseIn: targetRect)
                : Path(roundedRect: targetRect, cornerRadius: 4)
            context.stroke(silhouettePath, with: .color(theme.onBackground.swiftUIColor), lineWidth: 2)

            // Draw 1,000 simulated impacts
            for impact in sim.impacts {
                let pt = CGPoint(
                    x: center.x + CGFloat(impact.xCm) * scale,
                    y: center.y - CGFloat(impact.yCm) * scale
                )
                let rect = CGRect(x: pt.x - 1.5, y: pt.y - 1.5, width: 3, height: 3)
                context.fill(Path(ellipseIn: rect), with: .color(theme.secondary.swiftUIColor.opacity(0.45)))
            }

            // Draw 50% and 90% dispersion ellipses
            drawEllipse(context: &context, center: center, scale: scale, ellipse: sim.ellipse50, color: theme.primary.swiftUIColor)
            drawEllipse(context: &context, center: center, scale: scale, ellipse: sim.ellipse90, color: theme.error.swiftUIColor)
        }
        .environment(\.layoutDirection, .leftToRight)
        .frame(height: 240)
        .background(Color.black.opacity(0.88))
        .clipShape(RoundedRectangle(cornerRadius: 12))
    }

    private func drawEllipse(
        context: inout GraphicsContext,
        center: CGPoint,
        scale: CGFloat,
        ellipse: WezEllipseSnapshot,
        color: Color
    ) {
        let rx = CGFloat(ellipse.semiMajorAxisCm) * scale
        let ry = CGFloat(ellipse.semiMinorAxisCm) * scale
        guard rx > 1, ry > 1 else { return }
        var ctx = context
        ctx.translateBy(x: center.x, y: center.y)
        ctx.rotate(by: .degrees(Double(-ellipse.tiltAngleDegrees)))
        let rect = CGRect(x: -rx, y: -ry, width: rx * 2, height: ry * 2)
        ctx.stroke(Path(ellipseIn: rect), with: .color(color), lineWidth: 1.8)
    }

    private var silhouetteSection: some View {
        VStack(alignment: .leading, spacing: 8) {
            Text(BallisticLocalization.resolve(key: "wez_silhouette_title", locale: locale))
                .font(.caption.weight(.bold))
                .foregroundStyle(theme.primary.swiftUIColor)

            Picker(
                BallisticLocalization.resolve(key: "wez_silhouette_title", locale: locale),
                selection: Binding(
                    get: { parameters.silhouette },
                    set: { onSilhouetteChanged($0) }
                )
            ) {
                ForEach(WezSilhouetteOption.allCases) { option in
                    Text(BallisticLocalization.resolve(key: option.localizationKey, locale: locale))
                        .tag(option)
                }
            }
            .labelsHidden()
        }
        .padding()
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(theme.surfaceContainer.swiftUIColor)
        .clipShape(RoundedRectangle(cornerRadius: 12))
    }

    private var uncertaintySection: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text(BallisticLocalization.resolve(key: "wez_uncertainty_title", locale: locale))
                .font(.caption.weight(.bold))
                .foregroundStyle(theme.primary.swiftUIColor)

            sliderRow(
                titleKey: "wez_muzzle_velocity_sd",
                valueText: "\(Int(parameters.mvSdFps)) fps",
                value: Binding(get: { Double(parameters.mvSdFps) }, set: { onMvSdChanged(Float($0)) }),
                range: 0...40
            )
            sliderRow(
                titleKey: "wez_rifle_precision",
                valueText: String(format: "%.2f MOA", locale: Locale(identifier: "en_US_POSIX"), Double(parameters.riflePrecisionMoa)),
                value: Binding(get: { Double(parameters.riflePrecisionMoa) }, set: { onRiflePrecisionChanged(Float($0)) }),
                range: 0.25...2.5
            )
            sliderRow(
                titleKey: "wez_wind_speed_uncertainty",
                valueText: String(format: "%.1f m/s", locale: Locale(identifier: "en_US_POSIX"), Double(parameters.windSpeedSdMps)),
                value: Binding(get: { Double(parameters.windSpeedSdMps) }, set: { onWindSdChanged(Float($0)) }),
                range: 0...4.0
            )
        }
        .padding()
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(theme.surfaceContainer.swiftUIColor)
        .clipShape(RoundedRectangle(cornerRadius: 12))
    }

    private func sliderRow(
        titleKey: String,
        valueText: String,
        value: Binding<Double>,
        range: ClosedRange<Double>
    ) -> some View {
        VStack(alignment: .leading, spacing: 4) {
            HStack {
                Text(BallisticLocalization.resolve(key: titleKey, locale: locale))
                    .font(.subheadline)
                Spacer()
                Text(valueText)
                    .font(.caption.monospacedDigit())
                    .foregroundStyle(theme.secondary.swiftUIColor)
            }
            Slider(value: value, in: range)
        }
    }
}
