import AVFoundation
import Foundation
import ImageIO
import UniformTypeIdentifiers
import ZhinsoundCore

enum MusicFileError: LocalizedError {
    case unsupported, couldNotRead, emptyLyrics, tooLarge

    var errorDescription: String? {
        switch self {
        case .unsupported: "Chọn tệp MP3, M4A hoặc FLAC."
        case .couldNotRead: "Không đọc được âm thanh trong tệp này."
        case .emptyLyrics: "Tệp .lrc cần ít nhất một dòng có mốc thời gian."
        case .tooLarge: "Tệp lời vượt quá giới hạn 2 MB."
        }
    }
}

enum MediaReader {
    static let allowedExtensions: Set<String> = ["mp3", "m4a", "flac"]
    static let allowedTypes = ["mp3", "m4a", "flac"].compactMap { UTType(filenameExtension: $0) }
    static let lyricType = UTType(filenameExtension: "lrc") ?? UTType.plainText

    static func copyAudio(_ source: URL, to folder: URL, id: UUID) throws -> URL {
        let ext = source.pathExtension.lowercased()
        guard allowedExtensions.contains(ext) else { throw MusicFileError.unsupported }
        let accessed = source.startAccessingSecurityScopedResource()
        defer { if accessed { source.stopAccessingSecurityScopedResource() } }
        let target = folder.appendingPathComponent(id.uuidString).appendingPathExtension(ext)
        try FileManager.default.copyItem(at: source, to: target)
        return target
    }

    static func inspect(_ url: URL, id: UUID, fallback: String, isDemo: Bool,
                        preferredTitle: String? = nil) async throws -> Track {
        let asset = AVURLAsset(url: url)
        let seconds = try await asset.load(.duration).seconds
        guard seconds.isFinite, seconds > 0, try await asset.load(.isPlayable)
        else { throw MusicFileError.couldNotRead }
        let tags = (try? await asset.load(.commonMetadata)) ?? []
        let taggedTitle = await text(for: .commonKeyTitle, in: tags)
        let title = preferredTitle ?? taggedTitle ?? fallback
        let artist = await text(for: .commonKeyArtist, in: tags) ?? (isDemo ? "Zhinsound Studio" : "Chưa rõ nghệ sĩ")
        let album = await text(for: .commonKeyAlbumName, in: tags) ?? (isDemo ? "Quỹ đạo" : "Tệp đã nhập")
        var cover: String?
        if let item = tags.first(where: { $0.commonKey == .commonKeyArtwork }),
           let data = try? await item.load(.dataValue),
           let thumbnail = thumbnail(from: data) {
            let name = id.uuidString + ".jpg"
            try thumbnail.write(to: url.deletingLastPathComponent().appendingPathComponent(name), options: .atomic)
            cover = name
        }
        let waveform = await Task.detached(priority: .utility) { peaks(for: url) }.value
        return Track(id: id, fileName: url.lastPathComponent, title: title, artist: artist, album: album,
                     duration: seconds, artworkFile: cover, waveform: waveform, isDemo: isDemo)
    }

    private static func text(for key: AVMetadataKey, in items: [AVMetadataItem]) async -> String? {
        guard let item = items.first(where: { $0.commonKey == key }),
              let raw = try? await item.load(.stringValue) else { return nil }
        let value = raw.trimmingCharacters(in: .whitespacesAndNewlines)
        return value.isEmpty ? nil : value
    }

    private static func thumbnail(from data: Data) -> Data? {
        guard data.count <= 24_000_000,
              let input = CGImageSourceCreateWithData(data as CFData, nil),
              let image = CGImageSourceCreateThumbnailAtIndex(input, 0, [
                kCGImageSourceCreateThumbnailFromImageAlways: true,
                kCGImageSourceCreateThumbnailWithTransform: true,
                kCGImageSourceThumbnailMaxPixelSize: 768,
              ] as CFDictionary) else { return nil }
        let bytes = NSMutableData()
        guard let output = CGImageDestinationCreateWithData(bytes, UTType.jpeg.identifier as CFString, 1, nil)
        else { return nil }
        CGImageDestinationAddImage(output, image, [kCGImageDestinationLossyCompressionQuality: 0.84] as CFDictionary)
        return CGImageDestinationFinalize(output) ? bytes as Data : nil
    }

    private static func peaks(for url: URL) -> [Float] {
        guard let file = try? AVAudioFile(forReading: url), file.length > 0,
              let buffer = AVAudioPCMBuffer(pcmFormat: file.processingFormat, frameCapacity: 1024)
        else { return [] }
        let count = 92
        let step = max(1, file.length / Int64(count))
        let frames = AVAudioFrameCount(min(step, 1024))
        var peaks: [Float] = []
        for index in 0..<count {
            let frame = Int64(index) * step
            guard frame < file.length else { break }
            file.framePosition = frame
            guard (try? file.read(into: buffer, frameCount: frames)) != nil,
                  let samples = buffer.floatChannelData else { break }
            var total: Float = 0
            for i in 0..<Int(buffer.frameLength) { total += samples[0][i] * samples[0][i] }
            let rms = (total / Float(max(1, buffer.frameLength))).squareRoot()
            peaks.append(rms)
        }
        let ceiling = max(0.001, peaks.max() ?? 0.001)
        return peaks.map { min(1, max(0.07, $0 / ceiling)) }
    }

    static func readLyrics(_ url: URL) throws -> String {
        let accessed = url.startAccessingSecurityScopedResource()
        defer { if accessed { url.stopAccessingSecurityScopedResource() } }
        let handle = try FileHandle(forReadingFrom: url)
        defer { try? handle.close() }
        let maximum = 2_000_000
        let data = try handle.read(upToCount: maximum + 1) ?? Data()
        guard data.count <= maximum else { throw MusicFileError.tooLarge }
        guard let string = String(data: data, encoding: .utf8) ?? String(data: data, encoding: .utf16),
              !Lyrics(string).lines.isEmpty else { throw MusicFileError.emptyLyrics }
        return string
    }
}
