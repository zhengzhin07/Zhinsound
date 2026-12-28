// Zhinsound • SPDX-License-Identifier: AGPL-3.0-or-later
// Run on the dark, first-install simulator only. A Metal cutout behind a transparent
// SwiftUI host shows up as a large white rectangle in these two normally dark regions.
import CoreGraphics
import Foundation
import ImageIO

enum Failure: Error { case unreadable, whiteBackdrop }

func check(_ path: String, x: Range<Double>, y: Range<Double>) throws {
    let url = URL(fileURLWithPath: path)
    guard let src = CGImageSourceCreateWithURL(url as CFURL, nil),
          let image = CGImageSourceCreateImageAtIndex(src, 0, nil) else { throw Failure.unreadable }
    let w = image.width, h = image.height
    guard let context = CGContext(data:nil, width:w, height:h, bitsPerComponent:8, bytesPerRow:4*w,
                                  space:CGColorSpaceCreateDeviceRGB(), bitmapInfo:CGImageAlphaInfo.premultipliedLast.rawValue),
          let data = context.data else { throw Failure.unreadable }
    context.draw(image, in:CGRect(x:0, y:0, width:w, height:h))
    let pixels = data.assumingMemoryBound(to:UInt8.self)
    var count = 0, bright = 0
    for row in Int(y.lowerBound * Double(h))..<Int(y.upperBound * Double(h)) {
        for col in Int(x.lowerBound * Double(w))..<Int(x.upperBound * Double(w)) {
            let i = (row*w+col)*4
            if min(pixels[i], min(pixels[i+1], pixels[i+2])) > 200 { bright += 1 }
            count += 1
        }
    }
    let fraction = Double(bright) / Double(count)
    print(url.lastPathComponent, "light pixel fraction", fraction)
    guard fraction < 0.40 else { throw Failure.whiteBackdrop }
}

let folder = CommandLine.arguments[1]
for family in ["compact", "large"] {
    let path = folder + "/" + family
    try check(path+"-glass.png", x:0.61..<0.935, y:family == "compact" ? 0.050..<0.112 : 0.079..<0.123)
    // A transparent AVRoutePickerView in its own underlay used to expose an opaque
    // white 44pt square on the player. Sample within that button on both fixtures.
    try check(path+"-player.png", x:0.46..<0.54, y:family == "compact" ? 0.923..<0.971 : 0.904..<0.942)
    try check(path+"-library.png", x:0.14..<0.87, y:0.917..<0.963)
}
