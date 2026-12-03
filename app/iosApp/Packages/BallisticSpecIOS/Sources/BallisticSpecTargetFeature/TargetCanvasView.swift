import BallisticSpecClients
import BallisticSpecDesignSystem
import BallisticSpecLocalization
import SwiftUI
#if canImport(UIKit)
import UIKit
#endif

public struct TargetCanvasView: View {
    let imageUri: String?
    let rotationDegrees: Float
    let calibration: TargetCalibrationSnapshot
    let groups: [TargetShotGroupSnapshot]
    let activeGroupIndex: Int
    let showImpactNumbers: Bool
    let zoomScale: Float
    let panOffsetX: Float
    let panOffsetY: Float
    let isCropMode: Bool
    let cropQuad: TargetQuadCoordinates
    let onCanvasTapped: (NormalizedImagePoint) -> Void
    let onCropQuadChanged: (TargetQuadCoordinates) -> Void
    let onImageLoaded: (Int, Int) -> Void
    let onCanvasSizeChanged: (CGSize) -> Void

    @Environment(\.ballisticTheme) private var theme
    @State private var loadedImageData: (uri: String, width: Int, height: Int)?

    public init(
        imageUri: String?,
        rotationDegrees: Float,
        calibration: TargetCalibrationSnapshot,
        groups: [TargetShotGroupSnapshot],
        activeGroupIndex: Int,
        showImpactNumbers: Bool,
        zoomScale: Float,
        panOffsetX: Float,
        panOffsetY: Float,
        isCropMode: Bool,
        cropQuad: TargetQuadCoordinates,
        onCanvasTapped: @escaping (NormalizedImagePoint) -> Void,
        onCropQuadChanged: @escaping (TargetQuadCoordinates) -> Void,
        onImageLoaded: @escaping (Int, Int) -> Void,
        onCanvasSizeChanged: @escaping (CGSize) -> Void
    ) {
        self.imageUri = imageUri
        self.rotationDegrees = rotationDegrees
        self.calibration = calibration
        self.groups = groups
        self.activeGroupIndex = activeGroupIndex
        self.showImpactNumbers = showImpactNumbers
        self.zoomScale = zoomScale
        self.panOffsetX = panOffsetX
        self.panOffsetY = panOffsetY
        self.isCropMode = isCropMode
        self.cropQuad = cropQuad
        self.onCanvasTapped = onCanvasTapped
        self.onCropQuadChanged = onCropQuadChanged
        self.onImageLoaded = onImageLoaded
        self.onCanvasSizeChanged = onCanvasSizeChanged
    }

    public var body: some View {
        GeometryReader { proxy in
            let canvasSize = proxy.size
            ZStack {
                #if canImport(UIKit)
                if let uiImage = loadUIImage(from: imageUri) {
                    Image(uiImage: uiImage)
                        .resizable()
                        .aspectRatio(contentMode: .fit)
                        .rotationEffect(.degrees(Double(rotationDegrees)))
                        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
                }
                #endif

                Canvas { context, size in
                    let bounds = calculateDrawBounds(canvasSize: size)

                    // 1. Calibration line P1 -> P2
                    if let p1 = calibration.referenceP1 {
                        let cp1 = normalizedToCanvas(p1, bounds: bounds)
                        drawPin(context: &context, center: cp1, label: "P1", color: theme.primary.swiftUIColor)
                        if let p2 = calibration.referenceP2 {
                            let cp2 = normalizedToCanvas(p2, bounds: bounds)
                            var refLine = Path()
                            refLine.move(to: cp1)
                            refLine.addLine(to: cp2)
                            context.stroke(refLine, with: .color(theme.primary.swiftUIColor), lineWidth: 2)
                            drawPin(context: &context, center: cp2, label: "P2", color: theme.primary.swiftUIColor)
                        }
                    }

                    // 2. Shot Groups (Aim Point + Impacts)
                    for (groupIdx, group) in groups.enumerated() {
                        let groupColor = Color(
                            red: Double((group.colorHex >> 16) & 0xff) / 255.0,
                            green: Double((group.colorHex >> 8) & 0xff) / 255.0,
                            blue: Double(group.colorHex & 0xff) / 255.0
                        )
                        let alpha: Double = groupIdx == activeGroupIndex ? 1.0 : 0.45

                        if let aim = group.aimPoint ?? calibration.aimPoint {
                            let cAim = normalizedToCanvas(aim, bounds: bounds)
                            var cross = Path()
                            cross.move(to: CGPoint(x: cAim.x - 10, y: cAim.y))
                            cross.addLine(to: CGPoint(x: cAim.x + 10, y: cAim.y))
                            cross.move(to: CGPoint(x: cAim.x, y: cAim.y - 10))
                            cross.addLine(to: CGPoint(x: cAim.x, y: cAim.y + 10))
                            context.stroke(cross, with: .color(Color.yellow.opacity(alpha)), lineWidth: 2)
                        }

                        for (shotIdx, impact) in group.impacts.enumerated() {
                            let pt = normalizedToCanvas(NormalizedImagePoint(x: impact.x, y: impact.y), bounds: bounds)
                            let r: CGFloat = groupIdx == activeGroupIndex ? 8 : 6
                            let circle = CGRect(x: pt.x - r, y: pt.y - r, width: r * 2, height: r * 2)
                            context.fill(Path(ellipseIn: circle), with: .color(groupColor.opacity(alpha * 0.35)))
                            context.stroke(Path(ellipseIn: circle), with: .color(groupColor.opacity(alpha)), lineWidth: 2)
                            if showImpactNumbers {
                                context.draw(
                                    Text("\(shotIdx + 1)")
                                        .font(.caption2.weight(.bold))
                                        .foregroundStyle(Color.white.opacity(alpha)),
                                    at: CGPoint(x: pt.x, y: pt.y - r - 8)
                                )
                            }
                        }
                    }

                    // 3. Manual Perspective Crop Quad Overlay
                    if isCropMode {
                        let tl = CGPoint(x: CGFloat(cropQuad.topLeft.x), y: CGFloat(cropQuad.topLeft.y))
                        let tr = CGPoint(x: CGFloat(cropQuad.topRight.x), y: CGFloat(cropQuad.topRight.y))
                        let br = CGPoint(x: CGFloat(cropQuad.bottomRight.x), y: CGFloat(cropQuad.bottomRight.y))
                        let bl = CGPoint(x: CGFloat(cropQuad.bottomLeft.x), y: CGFloat(cropQuad.bottomLeft.y))
                        var quadPath = Path()
                        quadPath.move(to: tl)
                        quadPath.addLine(to: tr)
                        quadPath.addLine(to: br)
                        quadPath.addLine(to: bl)
                        quadPath.closeSubpath()
                        context.stroke(quadPath, with: .color(Color.cyan), lineWidth: 2.5)
                        for pt in [tl, tr, br, bl] {
                            let handle = CGRect(x: pt.x - 10, y: pt.y - 10, width: 20, height: 20)
                            context.fill(Path(ellipseIn: handle), with: .color(Color.cyan.opacity(0.8)))
                        }
                    }
                }
            }
            .environment(\.layoutDirection, .leftToRight)
            .scaleEffect(CGFloat(zoomScale))
            .offset(x: CGFloat(panOffsetX), y: CGFloat(panOffsetY))
            .contentShape(Rectangle())
            .gesture(
                SpatialTapGesture()
                    .onEnded { value in
                        guard !isCropMode else { return }
                        let bounds = calculateDrawBounds(canvasSize: canvasSize)
                        let norm = canvasToNormalized(value.location, bounds: bounds)
                        onCanvasTapped(norm)
                    }
            )
            .onAppear {
                onCanvasSizeChanged(canvasSize)
            }
            .onChange(of: canvasSize) { _, newSize in
                onCanvasSizeChanged(newSize)
            }
        }
        .background(Color.black.opacity(0.9))
        .clipShape(RoundedRectangle(cornerRadius: 12))
    }

    private func drawPin(context: inout GraphicsContext, center: CGPoint, label: String, color: Color) {
        let rect = CGRect(x: center.x - 7, y: center.y - 7, width: 14, height: 14)
        context.fill(Path(ellipseIn: rect), with: .color(color))
        context.draw(
            Text(label).font(.caption2.weight(.bold)).foregroundStyle(Color.white),
            at: CGPoint(x: center.x, y: center.y - 14)
        )
    }

    private func calculateDrawBounds(canvasSize: CGSize) -> CGRect {
        let bw = CGFloat(max(1, loadedImageData?.width ?? 1000))
        let bh = CGFloat(max(1, loadedImageData?.height ?? 1000))
        let cw = max(1, canvasSize.width)
        let ch = max(1, canvasSize.height)
        let scale = min(cw / bw, ch / bh)
        let drawW = bw * scale
        let drawH = bh * scale
        return CGRect(x: (cw - drawW) / 2, y: 0, width: drawW, height: drawH)
    }

    private func normalizedToCanvas(_ pt: NormalizedImagePoint, bounds: CGRect) -> CGPoint {
        CGPoint(
            x: bounds.minX + CGFloat(pt.x) * bounds.width,
            y: bounds.minY + CGFloat(pt.y) * bounds.height
        )
    }

    private func canvasToNormalized(_ pt: CGPoint, bounds: CGRect) -> NormalizedImagePoint {
        let nx = Float(min(1, max(0, (pt.x - bounds.minX) / max(1, bounds.width))))
        let ny = Float(min(1, max(0, (pt.y - bounds.minY) / max(1, bounds.height))))
        return NormalizedImagePoint(x: nx, y: ny)
    }

    #if canImport(UIKit)
    private func loadUIImage(from uri: String?) -> UIImage? {
        guard let uri, !uri.isEmpty else { return nil }
        let path: String
        if uri.hasPrefix("file://"), let url = URL(string: uri) {
            path = url.path
        } else {
            path = uri
        }
        guard let img = UIImage(contentsOfFile: path) else { return nil }
        let w = Int(img.size.width)
        let h = Int(img.size.height)
        if loadedImageData?.uri != uri || loadedImageData?.width != w || loadedImageData?.height != h {
            Task { @MainActor in
                loadedImageData = (uri, w, h)
                onImageLoaded(w, h)
            }
        }
        return img
    }
    #endif
}
