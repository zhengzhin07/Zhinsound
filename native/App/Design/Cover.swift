import SwiftUI
import UIKit

struct MusicCover: View {
    let title: String
    var image: UIImage? = nil
    var radius: CGFloat = 20

    var body: some View {
        Color.clear
            .aspectRatio(1, contentMode: .fit)
            .overlay {
                GeometryReader { bounds in
                    if let image {
                        Image(uiImage: image)
                            .resizable()
                            .scaledToFill()
                            .frame(width: bounds.size.width, height: bounds.size.height)
                    } else {
                        OrbitArtwork(title: title)
                    }
                }
            }
            .clipShape(.rect(cornerRadius: radius))
            .accessibilityHidden(true)
    }
}

private struct OrbitArtwork: View {
    let title: String
    private static let sets: [(UInt32, UInt32, UInt32)] = [
        (0x21194B, 0x845FC8, 0xFFB3CA), (0x071C31, 0x267FB0, 0xA9FCFD),
        (0x321B49, 0xBE4563, 0xFFC16E), (0x14332A, 0x42866B, 0xC7E6AC),
        (0x281B2B, 0x7C4355, 0xF3CCA0)
    ]

    var body: some View {
        let palette = Self.sets[title.utf8.reduce(0) { ($0 + Int($1)) % Self.sets.count }]
        Canvas { context, size in
            let side = min(size.width, size.height)
            let frame = CGRect(origin: .zero, size: size)
            let center = CGPoint(x: size.width * 0.58, y: size.height * 0.41)
            context.fill(Path(frame), with: .linearGradient(
                Gradient(colors: [.hex(palette.1), .hex(palette.0), Color.black]),
                startPoint: .zero, endPoint: CGPoint(x: size.width, y: size.height)))
            for index in 0..<13 {
                let factor = CGFloat(index)
                let radius = side * (0.11 + factor * 0.026)
                let ring = CGRect(x: center.x - radius, y: center.y - radius * 0.88,
                                  width: radius * 2, height: radius * 1.76)
                context.stroke(Path(ellipseIn: ring), with: .color(Color.hex(palette.2).opacity(0.24 - Double(index) * 0.012)),
                               lineWidth: max(0.45, side * 0.004))
            }
            let sphere = CGRect(x: center.x - side * 0.10, y: center.y - side * 0.10,
                                width: side * 0.20, height: side * 0.20)
            context.fill(Path(ellipseIn: sphere), with: .radialGradient(
                Gradient(colors: [.hex(palette.2), .hex(palette.1), .hex(palette.0)]),
                center: CGPoint(x: sphere.minX + side * 0.065, y: sphere.minY + side * 0.055),
                startRadius: 0, endRadius: side * 0.19))
            var horizon = Path()
            horizon.move(to: CGPoint(x: 0, y: side * 0.88))
            horizon.addQuadCurve(to: CGPoint(x: size.width, y: side * 0.65),
                                 control: CGPoint(x: side * 0.55, y: side * 0.66))
            context.stroke(horizon, with: .color(Color.hex(palette.2).opacity(0.43)), lineWidth: max(0.5, side / 130))
        }
    }
}
