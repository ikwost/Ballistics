import SwiftUI

public enum BallisticThemeMode: String, Equatable, Hashable, CaseIterable, Sendable {
    case system
    case light
    case dark
    case nightVision

    public var displayTitle: String {
        switch self {
        case .system: "System"
        case .light: "Light"
        case .dark: "Dark"
        case .nightVision: "Night Vision"
        }
    }
}

public enum BallisticNightVisionColor: String, Equatable, Hashable, CaseIterable, Sendable {
    case red
    case crimson
    case coral
    case orange
    case tangerine
    case amber
    case gold
    case yellow
    case chartreuse
    case lime
    case green
    case emerald
    case teal
    case cyan
    case sky
    case blue
    case indigo
    case violet
    case magenta
    case rose
    case warmWhite
    case whitePhosphor

    public var argbHex: UInt32 {
        switch self {
        case .red: 0xFFFF1744
        case .crimson: 0xFFFF3D57
        case .coral: 0xFFFF5252
        case .orange: 0xFFFF6D00
        case .tangerine: 0xFFFF9100
        case .amber: 0xFFFFB300
        case .gold: 0xFFFFD600
        case .yellow: 0xFFFFEA00
        case .chartreuse: 0xFFC6FF00
        case .lime: 0xFF76FF03
        case .green: 0xFF00E676
        case .emerald: 0xFF1DE9B6
        case .teal: 0xFF00BFA5
        case .cyan: 0xFF00E5FF
        case .sky: 0xFF40C4FF
        case .blue: 0xFF5C9DFF
        case .indigo: 0xFF8C7BFF
        case .violet: 0xFFBA68FF
        case .magenta: 0xFFE040FB
        case .rose: 0xFFFF4081
        case .warmWhite: 0xFFFFF3E0
        case .whitePhosphor: 0xFFE2F1F8
        }
    }

    public var displayTitle: String {
        switch self {
        case .red: "Red"
        case .crimson: "Crimson"
        case .coral: "Coral"
        case .orange: "Orange"
        case .tangerine: "Tangerine"
        case .amber: "Amber"
        case .gold: "Gold"
        case .yellow: "Yellow"
        case .chartreuse: "Chartreuse"
        case .lime: "Lime"
        case .green: "Green"
        case .emerald: "Emerald"
        case .teal: "Teal"
        case .cyan: "Cyan"
        case .sky: "Sky"
        case .blue: "Blue"
        case .indigo: "Indigo"
        case .violet: "Violet"
        case .magenta: "Magenta"
        case .rose: "Rose"
        case .warmWhite: "Warm White"
        case .whitePhosphor: "White Phosphor"
        }
    }

    public var rgbColor: BallisticRgbColor {
        BallisticRgbColor(argbHex: argbHex)
    }
}

public struct BallisticRgbColor: Equatable, Hashable, Sendable {
    public let red: UInt8
    public let green: UInt8
    public let blue: UInt8

    public init(red: UInt8, green: UInt8, blue: UInt8) {
        self.red = red
        self.green = green
        self.blue = blue
    }

    public init(argbHex: UInt32) {
        self.red = UInt8((argbHex >> 16) & 0xFF)
        self.green = UInt8((argbHex >> 8) & 0xFF)
        self.blue = UInt8(argbHex & 0xFF)
    }

    public var swiftUIColor: Color {
        Color(
            .sRGB,
            red: Double(red) / 255.0,
            green: Double(green) / 255.0,
            blue: Double(blue) / 255.0,
            opacity: 1.0
        )
    }
}

/// Exact integer-channel sRGB blend matching `BallisticNightVisionColorScheme.kt`.
public func blendSrgb(_ startArgb: UInt32, _ endArgb: UInt32, fraction: Float) -> BallisticRgbColor {
    let r1 = Float((startArgb >> 16) & 0xFF)
    let g1 = Float((startArgb >> 8) & 0xFF)
    let b1 = Float(startArgb & 0xFF)
    let r2 = Float((endArgb >> 16) & 0xFF)
    let g2 = Float((endArgb >> 8) & 0xFF)
    let b2 = Float(endArgb & 0xFF)

    let r = min(255, max(0, Int((r1 + (r2 - r1) * fraction + 0.5).rounded(.down))))
    let g = min(255, max(0, Int((g1 + (g2 - g1) * fraction + 0.5).rounded(.down))))
    let b = min(255, max(0, Int((b1 + (b2 - b1) * fraction + 0.5).rounded(.down))))
    return BallisticRgbColor(red: UInt8(r), green: UInt8(g), blue: UInt8(b))
}

public struct BallisticThemeTokens: Equatable, Sendable {
    public let background: BallisticRgbColor
    public let surface: BallisticRgbColor
    public let surfaceContainer: BallisticRgbColor
    public let primary: BallisticRgbColor
    public let onPrimary: BallisticRgbColor
    public let secondary: BallisticRgbColor
    public let onBackground: BallisticRgbColor
    public let onSurfaceVariant: BallisticRgbColor
    public let outline: BallisticRgbColor
    public let error: BallisticRgbColor
    public let isNightVision: Bool
    public let preferredColorScheme: ColorScheme?

    public init(
        background: BallisticRgbColor,
        surface: BallisticRgbColor,
        surfaceContainer: BallisticRgbColor,
        primary: BallisticRgbColor,
        onPrimary: BallisticRgbColor,
        secondary: BallisticRgbColor,
        onBackground: BallisticRgbColor,
        onSurfaceVariant: BallisticRgbColor,
        outline: BallisticRgbColor,
        error: BallisticRgbColor,
        isNightVision: Bool,
        preferredColorScheme: ColorScheme?
    ) {
        self.background = background
        self.surface = surface
        self.surfaceContainer = surfaceContainer
        self.primary = primary
        self.onPrimary = onPrimary
        self.secondary = secondary
        self.onBackground = onBackground
        self.onSurfaceVariant = onSurfaceVariant
        self.outline = outline
        self.error = error
        self.isNightVision = isNightVision
        self.preferredColorScheme = preferredColorScheme
    }

    public static let light = BallisticThemeTokens(
        background: BallisticRgbColor(argbHex: 0xFFF6FBF3),
        surface: BallisticRgbColor(argbHex: 0xFFF6FBF3),
        surfaceContainer: BallisticRgbColor(argbHex: 0xFFEAEFE7),
        primary: BallisticRgbColor(argbHex: 0xFF006C38),
        onPrimary: BallisticRgbColor(argbHex: 0xFFFFFFFF),
        secondary: BallisticRgbColor(argbHex: 0xFF29B6F6),
        onBackground: BallisticRgbColor(argbHex: 0xFF181D18),
        onSurfaceVariant: BallisticRgbColor(argbHex: 0xFF414941),
        outline: BallisticRgbColor(argbHex: 0xFF727970),
        error: BallisticRgbColor(argbHex: 0xFFBA1A1A),
        isNightVision: false,
        preferredColorScheme: .light
    )

    public static let dark = BallisticThemeTokens(
        background: BallisticRgbColor(argbHex: 0xFF121212),
        surface: BallisticRgbColor(argbHex: 0xFF121212),
        surfaceContainer: BallisticRgbColor(argbHex: 0xFF1E1E1E),
        primary: BallisticRgbColor(argbHex: 0xFF00E676),
        onPrimary: BallisticRgbColor(argbHex: 0xFF000000),
        secondary: BallisticRgbColor(argbHex: 0xFF29B6F6),
        onBackground: BallisticRgbColor(argbHex: 0xFFE6E6E6),
        onSurfaceVariant: BallisticRgbColor(argbHex: 0xFFA0A0A0),
        outline: BallisticRgbColor(argbHex: 0xFF424242),
        error: BallisticRgbColor(argbHex: 0xFFFF3D00),
        isNightVision: false,
        preferredColorScheme: .dark
    )

    public static func nightVision(palette: BallisticNightVisionColor = .red) -> BallisticThemeTokens {
        let primaryArgb = palette.argbHex
        let blackArgb: UInt32 = 0xFF000000
        let whiteArgb: UInt32 = 0xFFFFFFFF

        return BallisticThemeTokens(
            background: BallisticRgbColor(argbHex: blackArgb),
            surface: blendSrgb(blackArgb, primaryArgb, fraction: 0.075),
            surfaceContainer: blendSrgb(blackArgb, primaryArgb, fraction: 0.12),
            primary: palette.rgbColor,
            onPrimary: BallisticRgbColor(argbHex: blackArgb),
            secondary: blendSrgb(primaryArgb, whiteArgb, fraction: 0.25),
            onBackground: blendSrgb(primaryArgb, whiteArgb, fraction: 0.48),
            onSurfaceVariant: blendSrgb(primaryArgb, whiteArgb, fraction: 0.62),
            outline: blendSrgb(blackArgb, primaryArgb, fraction: 0.62),
            error: palette.rgbColor,
            isNightVision: true,
            preferredColorScheme: .dark
        )
    }

    public static func resolve(
        mode: BallisticThemeMode,
        nightVisionColor: BallisticNightVisionColor,
        systemColorScheme: ColorScheme
    ) -> BallisticThemeTokens {
        switch mode {
        case .system:
            let base = systemColorScheme == .dark ? dark : light
            return BallisticThemeTokens(
                background: base.background,
                surface: base.surface,
                surfaceContainer: base.surfaceContainer,
                primary: base.primary,
                onPrimary: base.onPrimary,
                secondary: base.secondary,
                onBackground: base.onBackground,
                onSurfaceVariant: base.onSurfaceVariant,
                outline: base.outline,
                error: base.error,
                isNightVision: false,
                preferredColorScheme: nil
            )
        case .light:
            return .light
        case .dark:
            return .dark
        case .nightVision:
            return .nightVision(palette: nightVisionColor)
        }
    }
}

private struct BallisticThemeEnvironmentKey: EnvironmentKey {
    static let defaultValue: BallisticThemeTokens = .dark
}

public extension EnvironmentValues {
    var ballisticTheme: BallisticThemeTokens {
        get { self[BallisticThemeEnvironmentKey.self] }
        set { self[BallisticThemeEnvironmentKey.self] = newValue }
    }
}

private struct BallisticThemeModifier: ViewModifier {
    let mode: BallisticThemeMode
    let nightVisionColor: BallisticNightVisionColor
    @Environment(\.colorScheme) private var systemColorScheme

    func body(content: Content) -> some View {
        let resolved = BallisticThemeTokens.resolve(
            mode: mode,
            nightVisionColor: nightVisionColor,
            systemColorScheme: systemColorScheme
        )
        content
            .environment(\.ballisticTheme, resolved)
            .preferredColorScheme(resolved.preferredColorScheme)
            .tint(resolved.primary.swiftUIColor)
    }
}

public extension View {
    func ballisticTheme(
        mode: BallisticThemeMode,
        nightVisionColor: BallisticNightVisionColor
    ) -> some View {
        modifier(BallisticThemeModifier(mode: mode, nightVisionColor: nightVisionColor))
    }
}
