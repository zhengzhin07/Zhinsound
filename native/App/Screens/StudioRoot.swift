import SwiftUI
#if !ZHINSOUND_ONLINE
import UniformTypeIdentifiers
#endif
import ZhinsoundCore

private enum StudioSheet: String, Identifiable {
    case queue, sleep
    #if ZHINSOUND_ONLINE
    case provider
    #endif
    var id: Self { self }
}

struct StudioRoot: View {
    @ObservedObject var library: MusicLibrary
    @ObservedObject var player: PlaybackEngine
    @AppStorage("music.theme") private var theme = MusicTheme.liquid
    @AppStorage("music.autoAccent") private var autoAccent = true
    @AppStorage("music.manualAccent") private var manualAccent = -1
    @State private var trackAccent: UInt32?
    #if !ZHINSOUND_ONLINE
    @AppStorage("music.onboardingDone") private var onboardingDone = false
    @State private var showWelcome = false
    @State private var didEvaluateWelcome = false
    @State private var importAfterWelcome = false
    @State private var importer = false
    @State private var showLyrics = false
    #endif
    @State private var tab: StudioTab = .home
    @State private var editingSearch = false
    @State private var isPlayerOpen = false
    @State private var sheet: StudioSheet?
    @Namespace private var covers
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @Environment(\.scenePhase) private var scene

    var body: some View {
        #if ZHINSOUND_ONLINE
        studio
        #else
        studio
            .fileImporter(isPresented: $importer, allowedContentTypes: MediaReader.allowedTypes,
                          allowsMultipleSelection: true) { result in
                switch result {
                case .success(let files): Task { await library.importFiles(files) }
                case .failure(let error): library.errorText = error.localizedDescription
                }
            }
            .fullScreenCover(isPresented: $showWelcome, onDismiss: {
                if importAfterWelcome {
                    importAfterWelcome = false
                    openImporter()
                }
            }) {
                WelcomeScreen(library: library, onFinish: finishWelcome, onImport: {
                    importAfterWelcome = true
                    finishWelcome()
                })
                .environment(\.musicPalette, effectivePalette)
                .preferredColorScheme(.dark)
                .interactiveDismissDisabled()
            }
            .fullScreenCover(isPresented: $showLyrics) {
                LyricsScreen(library: library, player: player)
                    .environment(\.musicPalette, effectivePalette)
                    .preferredColorScheme(.dark)
            }
            .onAppear {
                guard !didEvaluateWelcome else { return }
                didEvaluateWelcome = true
                if StudioTestFlags.has("-uiForceOnboarding") ||
                    (!onboardingDone && !StudioTestFlags.has("-uiSkipOnboarding")) {
                    showWelcome = true
                }
            }
        #endif
    }

    private var studio: some View {
        ZStack {
            StudioBackdrop()
            screen
                .safeAreaInset(edge: .bottom, spacing: 0) {
                    if !isPlayerOpen && !(tab == .search && editingSearch) { chrome }
                }
                .accessibilityHidden(isPlayerOpen)
            if isPlayerOpen {
                NowPlayingScreen(library: library, player: player, close: closePlayer,
                                 onLyrics: lyricsAction, onQueue: { sheet = .queue },
                                 onSleep: { sheet = .sleep }, coverNamespace: covers)
                    .transition((reduceMotion || StudioTestFlags.reduceEffects) ? .opacity : .move(edge: .bottom).combined(with: .opacity))
                    .zIndex(1)
            }
        }
        .environment(\.musicPalette, effectivePalette)
        .tint(effectivePalette.tint)
        .sheet(item: $sheet) { choice in
            Group {
                switch choice {
                case .queue: QueueScreen(library: library, player: player)
                case .sleep: SleepScreen(player: player)
                #if ZHINSOUND_ONLINE
                case .provider:
                    ProviderScreen(play: { track, url in
                        sheet = nil
                        player.playStream(track, url: url)
                    }, invalidateStream: player.stopStream)
                #endif
                }
            }
            .environment(\.musicPalette, effectivePalette)
            .preferredColorScheme(.dark)
        }
        .alert("Zhinsound", isPresented: errorPresented) {
            Button("Đóng", role: .cancel) { clearError() }
        } message: {
            Text(library.errorText ?? player.errorText ?? "")
        }
        .onChange(of: player.track?.id, initial: true) { _, _ in
            trackAccent = player.track.flatMap(library.artwork(for:)).flatMap(ArtworkAccent.extract(from:))
        }
        .onChange(of: scene) { _, phase in
            if phase == .active { player.refreshSleep() }
        }
    }

    private var effectivePalette: MusicPalette {
        var palette = theme.palette
        if autoAccent, let trackAccent { palette.accent = trackAccent }
        else if !autoAccent && (0...0xFFFFFF).contains(manualAccent) {
            palette.accent = ArtworkAccent.visible(UInt32(manualAccent))
        }
        return palette
    }

    private var lyricsAction: (() -> Void)? {
        #if ZHINSOUND_ONLINE
        nil
        #else
        player.isStreaming ? nil : { showLyrics = true }
        #endif
    }

    @ViewBuilder private var screen: some View {
        #if ZHINSOUND_ONLINE
        if tab == .settings {
            SettingsScreen(theme: $theme, autoAccent: $autoAccent, manualAccent: $manualAccent,
                           sleep: { sheet = .sleep }, openProvider: { sheet = .provider })
        } else {
            CatalogScreen(showsSearch: tab == .search, editing: $editingSearch,
                          openJellyfin: { sheet = .provider }, preparePlayback: {
                if player.isPlaying { player.pause(restoreOtherAudio: true) }
            })
        }
        #else
        Group {
            if tab == .library {
                NavigationStack {
                    LibraryScreen(library: library, player: player, importMusic: openImporter, showCollections: true)
                        .navigationDestination(for: LibraryRoute.self) { route in
                            CollectionScreen(library: library, player: player, route: route)
                                .background { StudioBackdrop() }
                        }
                }
            } else if tab == .search {
                SearchScreen(library: library, player: player, editing: $editingSearch)
            } else if tab == .settings {
                SettingsScreen(theme: $theme, autoAccent: $autoAccent, manualAccent: $manualAccent,
                               sleep: { sheet = .sleep })
            } else {
                HomeScreen(library: library, play: play, onImport: openImporter)
            }
        }
        #endif
    }

    private var chrome: some View {
        VStack(spacing: 8) {
            if let track = player.track {
                MiniPlayer(track: track, player: player, artwork: library.artwork(for: track),
                           coverNamespace: covers, onOpen: openPlayer)
            }
            FloatingTabBar(tabs: StudioTab.allCases, selection: $tab)
        }
        .frame(maxWidth: 550)
        .padding(.horizontal, 16)
        .padding(.vertical, 5)
        .frame(maxWidth: .infinity)
    }

    private var errorPresented: Binding<Bool> {
        Binding(get: { library.errorText != nil || player.errorText != nil },
                set: { if !$0 { clearError() } })
    }

    private func clearError() {
        library.errorText = nil
        player.errorText = nil
    }

    #if !ZHINSOUND_ONLINE
    private func finishWelcome() {
        onboardingDone = true
        showWelcome = false
    }

    private func openImporter() {
        guard !library.isImporting else { return }
        importer = true
    }

    private func play(_ track: Track, _ tracks: [Track]) { player.play(track, from: tracks) }
    #endif

    private func openPlayer() {
        withAnimation((reduceMotion || StudioTestFlags.reduceEffects) ? .easeInOut(duration: 0.15) : .spring(response: 0.40, dampingFraction: 0.87)) {
            isPlayerOpen = true
        }
    }

    private func closePlayer() {
        withAnimation((reduceMotion || StudioTestFlags.reduceEffects) ? .easeInOut(duration: 0.15) : .spring(response: 0.40, dampingFraction: 0.87)) {
            isPlayerOpen = false
        }
    }
}
