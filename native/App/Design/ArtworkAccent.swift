import SwiftUI
import UIKit

@MainActor
enum ArtworkAccent {
    static func visible(_ hex: UInt32) -> UInt32 {
        var red = Double((hex >> 16) & 255) / 255
        var green = Double((hex >> 8) & 255) / 255
        var blue = Double(hex & 255) / 255
        for _ in 0..<12 {
            let luminance = 0.2126 * linear(red) + 0.7152 * linear(green) + 0.0722 * linear(blue)
            if luminance >= 0.32 { break }
            red += (1 - red) * 0.13
            green += (1 - green) * 0.13
            blue += (1 - blue) * 0.13
        }
        return (UInt32(red * 255) << 16) | (UInt32(green * 255) << 8) | UInt32(blue * 255)
    }

    static func value(from color: Color) -> UInt32? {
        var red: CGFloat = 0
        var green: CGFloat = 0
        var blue: CGFloat = 0
        guard UIColor(color).getRed(&red, green: &green, blue: &blue, alpha: nil) else { return nil }
        func byte(_ value: CGFloat) -> UInt32 { UInt32(max(0, min(255, value * 255)).rounded()) }
        return (byte(red) << 16) | (byte(green) << 8) | byte(blue)
    }

    static func extract(from cover: UIImage) -> UInt32? {
        guard let image = cover.cgImage else { return nil }
        let size = 32
        var pixels = [UInt8](repeating: 0, count: size * size * 4)
        return pixels.withUnsafeMutableBytes { buffer in
            guard let context = CGContext(data: buffer.baseAddress, width: size, height: size,
                                          bitsPerComponent: 8, bytesPerRow: size * 4,
                                          space: CGColorSpace(name: CGColorSpace.sRGB) ?? CGColorSpaceCreateDeviceRGB(),
                                          bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue)
            else { return nil }
            context.draw(image, in: CGRect(x: 0, y: 0, width: size, height: size))
            var buckets: [UInt32: (Int, Double)] = [:]
            for index in stride(from: 0, to: buffer.count, by: 4) {
                let r = Int(buffer[index]), g = Int(buffer[index + 1]), b = Int(buffer[index + 2])
                guard buffer[index + 3] > 200 else { continue }
                let high = max(r, max(g, b)), low = min(r, min(g, b))
                guard high > 48, high - low > 28 else { continue }
                let key = UInt32((r / 32 * 32 + 16) << 16 | (g / 32 * 32 + 16) << 8 | (b / 32 * 32 + 16))
                let prior = buckets[key] ?? (0, 0)
                buckets[key] = (prior.0 + 1, prior.1 + Double(high - low) / 255)
            }
            let selected = buckets.max { left, right in
                let a = Double(left.value.0) + left.value.1 * 2
                let b = Double(right.value.0) + right.value.1 * 2
                return a == b ? left.key < right.key : a < b
            }
            return selected.map { visible($0.key) }
        }
    }

    private static func linear(_ component: Double) -> Double {
        component <= 0.04045 ? component / 12.92 : pow((component + 0.055) / 1.055, 2.4)
    }
}
