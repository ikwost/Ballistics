import BallisticSpecClients
import BallisticSpecDesignSystem
import BallisticSpecLocalization
import SwiftUI

public struct ReticleCanvasView: View {
    let reticle: ReticleDefinitionSnapshot
    let solution: SniperSolutionSnapshot
    let zoom: Float
    let illumination: SniperIlluminationMode
    let dialedElevationClicks: Int
    let dialedWindageClicks: Int
    @Environment(\.ballisticTheme) private var theme
    @Environment(\.locale) private var locale

    public init(
        reticle: ReticleDefinitionSnapshot,
        solution: SniperSolutionSnapshot,
        zoom: Float,
        illumination: SniperIlluminationMode,
        dialedElevationClicks: Int,
        dialedWindageClicks: Int
    ) {
        self.reticle = reticle
        self.solution = solution
        self.zoom = zoom
        self.illumination = illumination
        self.dialedElevationClicks = dialedElevationClicks
        self.dialedWindageClicks = dialedWindageClicks
    }

    public var body: some View {
        ZStack(alignment: .bottomLeading) {
            Canvas { context, size in
                let center = CGPoint(x: size.width * 0.5, y: size.height * 0.5)
                let minDim = min(size.width, size.height)
                let baseUnits: CGFloat = reticle.isMoa ? 60.0 : 20.0
                let pxPerUnit = (minDim / baseUnits) * CGFloat(max(0.5, zoom))

                let reticleColor: Color
                switch illumination {
                case .off:
                    reticleColor = theme.onBackground.swiftUIColor.opacity(0.85)
                case .red:
                    reticleColor = Color.red
                case .green:
                    reticleColor = Color.green
                }

                for element in reticle.elements {
                    switch element {
                    case let .line(sx, sy, ex, ey, strokeWidth):
                        var path = Path()
                        path.move(to: CGPoint(x: center.x + CGFloat(sx) * pxPerUnit, y: center.y + CGFloat(sy) * pxPerUnit))
                        path.addLine(to: CGPoint(x: center.x + CGFloat(ex) * pxPerUnit, y: center.y + CGFloat(ey) * pxPerUnit))
                        context.stroke(path, with: .color(reticleColor), lineWidth: max(0.8, CGFloat(strokeWidth)))

                    case let .dot(xMil, yMil, radius):
                        let pt = CGPoint(x: center.x + CGFloat(xMil) * pxPerUnit, y: center.y + CGFloat(yMil) * pxPerUnit)
                        let r = max(1.5, CGFloat(radius))
                        let rect = CGRect(x: pt.x - r, y: pt.y - r, width: r * 2, height: r * 2)
                        context.fill(Path(ellipseIn: rect), with: .color(reticleColor))

                    case let .label(text, xMil, yMil, fontSize):
                        let pt = CGPoint(x: center.x + CGFloat(xMil) * pxPerUnit, y: center.y + CGFloat(yMil) * pxPerUnit)
                        context.draw(
                            Text(text).font(.system(size: max(8, CGFloat(fontSize)))).foregroundStyle(reticleColor),
                            at: pt
                        )
                    }
                }

                // Subtract dialed turret clicks from total hold to render remaining reticle holdover.
                let clickScale: Float = reticle.isMoa ? 0.25 : 0.1
                let dialElevOffset = Float(dialedElevationClicks) * clickScale
                let dialWindOffset = Float(dialedWindageClicks) * clickScale
                let holdY = (reticle.isMoa ? solution.elevationMoa : solution.elevationMil) - dialElevOffset
                let holdX = -(reticle.isMoa ? solution.windageMoaAvg : solution.windageMilAvg) + dialWindOffset

                let impactPoint = CGPoint(
                    x: center.x + CGFloat(holdX) * pxPerUnit,
                    y: center.y + CGFloat(holdY) * pxPerUnit
                )

                var marker = Path()
                marker.move(to: CGPoint(x: impactPoint.x - 8, y: impactPoint.y))
                marker.addLine(to: CGPoint(x: impactPoint.x + 8, y: impactPoint.y))
                marker.move(to: CGPoint(x: impactPoint.x, y: impactPoint.y - 8))
                marker.addLine(to: CGPoint(x: impactPoint.x, y: impactPoint.y + 8))
                context.stroke(marker, with: .color(theme.primary.swiftUIColor), lineWidth: 2)

                let circleRect = CGRect(x: impactPoint.x - 6, y: impactPoint.y - 6, width: 12, height: 12)
                context.stroke(Path(ellipseIn: circleRect), with: .color(theme.primary.swiftUIColor), lineWidth: 1.5)
            }
            .environment(\.layoutDirection, .leftToRight)
            .frame(height: 240)
            .background(Color.black.opacity(0.88))
            .clipShape(RoundedRectangle(cornerRadius: 12))
            .overlay(
                RoundedRectangle(cornerRadius: 12)
                    .stroke(theme.outline.swiftUIColor.opacity(0.45), lineWidth: 1)
            )

            Text(reticle.name)
                .font(.caption2.monospaced())
                .foregroundStyle(theme.onSurfaceVariant.swiftUIColor)
                .padding(.horizontal, 8)
                .padding(.vertical, 4)
                .background(Color.black.opacity(0.65))
                .clipShape(Capsule())
                .padding(8)
        }
        .accessibilityLabel(BallisticLocalization.resolve(key: "sniper_reticle_impact", locale: locale))
    }
}
