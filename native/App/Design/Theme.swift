import SwiftUI
import UIKit

enum MusicTheme: String, CaseIterable, Identifiable {
    case liquid, neon, cyber, sakura, gold, amoled

    var id: Self { self }
    var name: String {
        switch self {
        case .liquid: "Liquid Glass"
        case .neon: "Neon VIP"
        case .cyber: "Cyber xanh"
        case .sakura: "Sakura anime"
        case .gold: "Hoàng kim"
        case .amoled: "AMOLED đen"
        }
    }

    var palette: MusicPalette {
        switch self {
        case .liquid: .init(base: 0x10111B, surface: 0x212333, accent: 0xBEAFFE, atmosphere: 0x363761)
        case .neon: .init(base: 0x150E1A, surface: 0x26182F, accent: 0xFC9AF0, atmosphere: 0x58275D)
        case .cyber: .init(base: 0x051415, surface: 0x122725, accent: 0x72FCE5, atmosphere: 0x104739)
        case .sakura: .init(base: 0x1B101A, surface: 0x321E2B, accent: 0xFFBADA, atmosphere: 0x683653)
        case .gold: .init(base: 0x18120A, surface: 0x312819, accent: 0xFFDB95, atmosphere: 0x573B22)
        case .amoled: .init(base: 0x000000, surface: 0x171717, accent: 0xD7CEFD, atmosphere: 0x15131B)
        }
    }
}

struct MusicPalette {
    var base: UInt32
    var surface: UInt32
    var accent: UInt32
    var atmosphere: UInt32

    var background: Color { .hex(base) }
    var panel: Color { .hex(surface) }
    var tint: Color { .hex(accent) }
    var glow: Color { .hex(atmosphere) }
    var muted: Color { Color(white: 0.78) }
}

extension Color {
    static func hex(_ value: UInt32) -> Color {
        Color(red: Double((value >> 16) & 255) / 255,
              green: Double((value >> 8) & 255) / 255,
              blue: Double(value & 255) / 255)
    }
}

private struct MusicPaletteKey: EnvironmentKey {
    static let defaultValue = MusicTheme.liquid.palette
}

extension EnvironmentValues {
    var musicPalette: MusicPalette {
        get { self[MusicPaletteKey.self] }
        set { self[MusicPaletteKey.self] = newValue }
    }
}

enum MusicLayout {
    static let inset: CGFloat = 20
    static let gap: CGFloat = 12
    static let section: CGFloat = 25
    static let corner: CGFloat = 20
    static let touch: CGFloat = 44
}

struct StudioBackdrop: View {
    var artworkAccent: UInt32? = nil
    @Environment(\.musicPalette) private var palette

    var body: some View {
        ZStack {
            palette.background
            if palette.base != 0 {
                RadialGradient(colors: [artworkAccent.map { Color.hex($0).opacity(0.28) } ?? palette.glow,
                                    palette.background.opacity(0)],
                           center: .topTrailing, startRadius: 12, endRadius: 480)
            }
            LinearGradient(colors: [.clear, palette.background],
                           startPoint: .center, endPoint: .bottom)
        }
        .ignoresSafeArea()
        .accessibilityHidden(true)
    }
}

struct GlassSurface: ViewModifier {
    var radius: CGFloat
    @Environment(\.musicPalette) private var palette
    @Environment(\.accessibilityReduceTransparency) private var reduceTransparency

    func body(content: Content) -> some View {
        let shape = RoundedRectangle(cornerRadius: radius, style: .continuous)
        if reduceTransparency || StudioTestFlags.reduceEffects {
            content
                .background(palette.panel, in: shape)
                .overlay(shape.strokeBorder(.white.opacity(0.18), lineWidth: 1))
        } else {
            #if compiler(>=6.2)
            if #available(iOS 26.0, *) {
                content
                    .background(palette.background.opacity(0.34), in: shape)
                    .glassEffect(.regular, in: shape)
            } else {
                legacy(content, shape: shape)
            }
            #else
            legacy(content, shape: shape)
            #endif
        }
    }

    private func legacy(_ content: Content, shape: RoundedRectangle) -> some View {
        content
            .background(palette.background.opacity(0.48), in: shape)
            .background(.ultraThinMaterial, in: shape)
            .overlay(shape.strokeBorder(.white.opacity(0.15), lineWidth: 0.8))
    }
}

extension View {
    func studioGlass(_ radius: CGFloat = MusicLayout.corner) -> some View {
        modifier(GlassSurface(radius: radius))
    }
}
