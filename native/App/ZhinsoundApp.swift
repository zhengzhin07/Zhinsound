import SwiftUI

enum StudioTestFlags {
    static var reduceEffects: Bool { has("-uiReduceEffects") }
    static var largeType: Bool { has("-uiLargeType") }
    static func has(_ flag: String) -> Bool {
        #if DEBUG
        ProcessInfo.processInfo.arguments.contains(flag)
        #else
        false
        #endif
    }
}

enum AppIdentity {
    static var title: String {
        Bundle.main.object(forInfoDictionaryKey: "CFBundleDisplayName") as? String ?? "Zhinsound"
    }
}

@main
@MainActor
struct ZhinsoundApp: App {
    #if !ZHINSOUND_ONLINE
    @StateObject private var library: MusicLibrary
    @StateObject private var player: PlaybackEngine
    #endif

    init() {
        if StudioTestFlags.has("-uiTesting") {
            for key in ["music.theme", "music.autoAccent", "music.manualAccent", "music.onboardingDone"] {
                UserDefaults.standard.removeObject(forKey: key)
            }
        }
        #if !ZHINSOUND_ONLINE
        let library = MusicLibrary()
        _library = StateObject(wrappedValue: library)
        _player = StateObject(wrappedValue: PlaybackEngine(library: library))
        #endif
    }

    var body: some Scene {
        WindowGroup {
            if StudioTestFlags.largeType {
                root
                    .preferredColorScheme(.dark)
                    .dynamicTypeSize(.accessibility2)
            } else {
                root
                    .preferredColorScheme(.dark)
            }
        }
    }

    private var root: some View {
        #if ZHINSOUND_ONLINE
        OnlineStudioRoot()
        #else
        StudioRoot(library: library, player: player)
        #endif
    }
}
