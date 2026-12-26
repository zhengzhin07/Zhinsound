import Foundation

public struct Track: Codable, Identifiable, Hashable, Sendable {
    public let id: UUID
    public let fileName: String
    public let title: String
    public let artist: String
    public let album: String
    public let duration: Double
    public let artworkFile: String?
    public let waveform: [Float]
    public let isDemo: Bool

    public init(id: UUID = UUID(), fileName: String, title: String, artist: String, album: String,
                duration: Double, artworkFile: String? = nil, waveform: [Float] = [], isDemo: Bool = false) {
        self.id = id
        self.fileName = fileName
        self.title = title
        self.artist = artist
        self.album = album
        self.duration = duration.isFinite ? max(0, duration) : 0
        self.artworkFile = artworkFile
        self.waveform = waveform
        self.isDemo = isDemo
    }

    public func matches(_ query: String) -> Bool {
        let needle = normalizedSearch(query)
        return needle.isEmpty || [title, artist, album, fileName].contains {
            normalizedSearch($0).contains(needle)
        }
    }
}

public func normalizedSearch(_ input: String) -> String {
    input.trimmingCharacters(in: .whitespacesAndNewlines)
        .folding(options: [.caseInsensitive, .diacriticInsensitive], locale: Locale(identifier: "vi"))
        .lowercased()
        .replacingOccurrences(of: "đ", with: "d")
}

public struct Playlist: Codable, Identifiable, Equatable, Sendable {
    public let id: UUID
    public var name: String
    public var trackIDs: [UUID]

    public init(id: UUID = UUID(), name: String, trackIDs: [UUID] = []) {
        self.id = id
        self.name = name
        var seen = Set<UUID>()
        self.trackIDs = trackIDs.filter { seen.insert($0).inserted }
    }
}

public struct LibrarySnapshot: Codable, Sendable {
    public var tracks: [Track] = []
    public var favorites: Set<UUID> = []
    public var playlists: [Playlist] = []
    public var lyrics: [UUID: String] = [:]
    public var recent: [UUID] = []
    public var demoInstalled = false

    public init() {}

    public mutating func recordPlay(of id: UUID) {
        recent.removeAll { $0 == id }
        recent.insert(id, at: 0)
        if recent.count > 40 { recent.removeLast(recent.count - 40) }
    }

    public mutating func remove(_ id: UUID) {
        tracks.removeAll { $0.id == id }
        favorites.remove(id)
        lyrics.removeValue(forKey: id)
        recent.removeAll { $0 == id }
        for index in playlists.indices { playlists[index].trackIDs.removeAll { $0 == id } }
    }
}

public struct CollectionKey: Hashable, Sendable {
    public let name: String
    public let artist: String?
    public init(name: String, artist: String? = nil) {
        self.name = name
        self.artist = artist
    }
}
