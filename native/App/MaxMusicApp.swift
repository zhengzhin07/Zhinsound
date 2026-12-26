import SwiftUI

enum AppIdentity {
    static var title: String {
        Bundle.main.object(forInfoDictionaryKey: "CFBundleDisplayName") as? String ?? "MaxMusic"
    }
}

@main
@MainActor
struct MaxMusicApp: App {
    @StateObject private var library: MusicLibrary
    @StateObject private var player: PlaybackEngine

    init() {
        let library = MusicLibrary()
        _library = StateObject(wrappedValue: library)
        _player = StateObject(wrappedValue: PlaybackEngine(library: library))
    }

    var body: some Scene {
        WindowGroup {
            StudioRoot(library: library, player: player)
                .preferredColorScheme(.dark)
        }
    }
}
