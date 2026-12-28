// Zhinsound • SPDX-License-Identifier: AGPL-3.0-or-later
// Simulator only. The production MP4 is private. Exercise the same H.264 launch
// path with a generated test card and an advancing blue band, never in Release.
import Foundation
import AVFoundation
import CoreVideo

let destination = URL(fileURLWithPath: CommandLine.arguments[1])
let writer = try AVAssetWriter(outputURL: destination, fileType: .mp4)
let width = 640, height = 360
let input = AVAssetWriterInput(mediaType: .video, outputSettings: [
    AVVideoCodecKey: AVVideoCodecType.h264,
    AVVideoWidthKey: width, AVVideoHeightKey: height
])
let adaptor = AVAssetWriterInputPixelBufferAdaptor(assetWriterInput: input, sourcePixelBufferAttributes: [
    kCVPixelBufferPixelFormatTypeKey as String: kCVPixelFormatType_32BGRA,
    kCVPixelBufferWidthKey as String: width, kCVPixelBufferHeightKey as String: height
])
writer.add(input)
precondition(writer.startWriting())
writer.startSession(atSourceTime: .zero)
let deadline = Date().addingTimeInterval(40)
for frame in 0..<187 {
    while !input.isReadyForMoreMediaData {
        precondition(writer.status == .writing && Date() < deadline)
        Thread.sleep(forTimeInterval: 0.005)
    }
    autoreleasepool {
        var output: CVPixelBuffer?
        let result = CVPixelBufferPoolCreatePixelBuffer(nil, adaptor.pixelBufferPool!, &output)
        precondition(result == kCVReturnSuccess)
        let buffer = output!
        CVPixelBufferLockBaseAddress(buffer, [])
        let base = CVPixelBufferGetBaseAddress(buffer)!
        let stride = CVPixelBufferGetBytesPerRow(buffer)
        for y in 0..<height {
            let row = base.advanced(by: stride * y).assumingMemoryBound(to: UInt32.self)
            row.update(repeating: 0xff071222, count: width)
            if (155..<205).contains(y) {
                row.update(repeating: 0xff298bff, count: (frame + 1) * width / 187)
            }
        }
        CVPixelBufferUnlockBaseAddress(buffer, [])
        precondition(adaptor.append(buffer, withPresentationTime: CMTime(value: Int64(frame), timescale: 30)))
    }
}
input.markAsFinished()
let ended = DispatchSemaphore(value: 0)
writer.finishWriting { ended.signal() }
precondition(ended.wait(timeout: .now() + 40) == .success && writer.status == .completed)
