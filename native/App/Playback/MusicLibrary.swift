import Foundation
import SwiftUI
import UIKit
import ZhinsoundCore

@MainActor
final class MusicLibrary: ObservableObject {
    @Published private(set) var snapshot = LibrarySnapshot()
    #if !ZHINSOUND_ONLINE
    @Published private(set) var isImporting = false

    private static let demoNames = [
        "neon-rain": "Mưa Neon", "first-light": "Vệt Bình Minh", "horizon": "Đường Chân Trời",
    ]
    #endif
    @Published var errorText: String?

    private let folder: URL
    private let manifest: URL
    private let artworkCache = NSCache<NSString, UIImage>()

    init() {
        let fm = FileManager.default
        let root: URL
        if StudioTestFlags.has("-uiTesting") {
            root = fm.temporaryDirectory.appendingPathComponent(UUID().uuidString, isDirectory: true)
        } else {
            root = fm.urls(for: .applicationSupportDirectory, in: .userDomainMask).first ?? fm.temporaryDirectory
        }
        folder = root.appendingPathComponent("ZhinsoundLibrary", isDirectory: true)
        manifest = folder.appendingPathComponent("library.json")
        artworkCache.countLimit = 24
        #if !ZHINSOUND_ONLINE
        do {
            try fm.createDirectory(at: folder, withIntermediateDirectories: true)
            if fm.fileExists(atPath: manifest.path) {
                snapshot = try JSONDecoder().decode(LibrarySnapshot.self, from: Data(contentsOf: manifest))
            }
        } catch {
            errorText = error.localizedDescription
        }
        #endif
    }

    var tracks: [Track] { snapshot.tracks }
    var recent: [Track] { snapshot.recent.compactMap(track(id:)) }
    var favorites: [Track] { tracks.filter { snapshot.favorites.contains($0.id) } }

    func track(id: UUID) -> Track? { tracks.first { $0.id == id } }

    func mediaURL(for track: Track) -> URL { folder.appendingPathComponent(track.fileName) }

    func artwork(for track: Track) -> UIImage? {
        guard let filename = track.artworkFile else { return nil }
        let key = filename as NSString
        if let cached = artworkCache.object(forKey: key) { return cached }
        guard let image = UIImage(contentsOfFile: folder.appendingPathComponent(filename).path) else { return nil }
        artworkCache.setObject(image, forKey: key)
        return image
    }

    func lyricDocument(for track: Track) -> Lyrics? {
        snapshot.lyrics[track.id].map { Lyrics($0) }
    }

    #if !ZHINSOUND_ONLINE
    func setLyrics(_ url: URL, for track: Track) {
        do {
            let lyrics = try MediaReader.readLyrics(url)
            update { $0.lyrics[track.id] = lyrics }
        } catch {
            errorText = error.localizedDescription
        }
    }
    #endif

    func toggleFavorite(_ id: UUID) {
        update { value in
            if value.favorites.remove(id) == nil { value.favorites.insert(id) }
        }
    }

    func recordPlay(_ id: UUID) { update { $0.recordPlay(of: id) } }

    func createPlaylist(_ name: String, track: Track? = nil) {
        let title = name.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !title.isEmpty else { return }
        update { $0.playlists.append(Playlist(name: String(title.prefix(100)), trackIDs: track.map { [$0.id] } ?? [])) }
    }

    func add(_ track: Track, to playlistID: UUID) {
        update { value in
            guard let index = value.playlists.firstIndex(where: { $0.id == playlistID }),
                  !value.playlists[index].trackIDs.contains(track.id)
            else { return }
            value.playlists[index].trackIDs.append(track.id)
        }
    }

    func renamePlaylist(_ id: UUID, to name: String) {
        let title = name.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !title.isEmpty else { return }
        update { value in
            guard let index = value.playlists.firstIndex(where: { $0.id == id }) else { return }
            value.playlists[index].name = String(title.prefix(100))
        }
    }

    func removeFromPlaylist(_ track: Track, playlistID: UUID) {
        update { value in
            guard let index = value.playlists.firstIndex(where: { $0.id == playlistID }) else { return }
            value.playlists[index].trackIDs.removeAll { $0 == track.id }
        }
    }

    func deletePlaylist(_ id: UUID) { update { $0.playlists.removeAll { $0.id == id } } }

    @discardableResult
    func deleteTrack(_ track: Track) -> Bool {
        guard update({ $0.remove(track.id) }) else { return false }
        try? FileManager.default.removeItem(at: mediaURL(for: track))
        if let cover = track.artworkFile {
            artworkCache.removeObject(forKey: cover as NSString)
            try? FileManager.default.removeItem(at: folder.appendingPathComponent(cover))
        }
        return true
    }

    #if !ZHINSOUND_ONLINE
    func importFiles(_ urls: [URL], demo: Bool = false) async {
        guard !isImporting else { return }
        isImporting = true
        defer { isImporting = false }
        var count = 0
        var failed: [String] = []
        for url in urls {
            let id = UUID()
            var destination: URL?
            do {
                let destinationFolder = folder
                let file = try await Task.detached(priority: .userInitiated) {
                    try MediaReader.copyAudio(url, to: destinationFolder, id: id)
                }.value
                destination = file
                let title = url.deletingPathExtension().lastPathComponent
                let track = try await MediaReader.inspect(
                    file, id: id, fallback: title, isDemo: demo,
                    preferredTitle: demo ? Self.demoNames[title] : nil
                )
                let cueFile = demo ? Bundle.main.url(forResource: url.deletingPathExtension().lastPathComponent, withExtension: "lrc") : nil
                let sampleLyrics = cueFile.flatMap { try? MediaReader.readLyrics($0) }
                if update({
                    $0.tracks.append(track)
                    if let sampleLyrics { $0.lyrics[track.id] = sampleLyrics }
                }) {
                    count += 1
                } else {
                    try? FileManager.default.removeItem(at: file)
                    if let artwork = track.artworkFile {
                        try? FileManager.default.removeItem(at: folder.appendingPathComponent(artwork))
                    }
                }
            } catch {
                if let destination { try? FileManager.default.removeItem(at: destination) }
                failed.append("\(url.lastPathComponent): \(error.localizedDescription)")
            }
        }
        if demo && count > 0 {
            update { $0.demoInstalled = $0.tracks.filter(\.isDemo).count >= Self.demoNames.count }
        }
        if !failed.isEmpty { errorText = failed.joined(separator: "\n") }
    }

    func installDemo() async {
        guard !snapshot.demoInstalled else { return }
        let entries = [("neon-rain", "mp3"), ("first-light", "m4a"), ("horizon", "flac")]
        let urls = entries.compactMap { name, ext in Bundle.main.url(forResource: name, withExtension: ext) }
        guard urls.count == entries.count else {
            errorText = "Gói ứng dụng thiếu tệp nghe thử."
            return
        }
        let installed = Set(tracks.filter(\.isDemo).map(\.title))
        let pending = urls.filter { url in
            let name = url.deletingPathExtension().lastPathComponent
            return Self.demoNames[name].map { !installed.contains($0) } ?? true
        }
        await importFiles(pending, demo: true)
    }
    #endif

    @discardableResult
    private func update(_ mutate: (inout LibrarySnapshot) -> Void) -> Bool {
        var next = snapshot
        mutate(&next)
        do {
            try JSONEncoder().encode(next).write(to: manifest, options: .atomic)
            snapshot = next
            return true
        } catch {
            errorText = error.localizedDescription
            return false
        }
    }
}
