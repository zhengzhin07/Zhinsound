#if ZHINSOUND_ONLINE
import SwiftUI

struct OnlineStudioRoot: View {
    @AppStorage("music.theme") private var theme = MusicTheme.liquid
    @AppStorage("music.manualAccent") private var manualAccent = -1
    @State private var tab: StudioTab = .home
    @State private var editingSearch = false

    var body: some View {
        ZStack {
            StudioBackdrop()
            screen
                .safeAreaInset(edge: .bottom, spacing: 0) {
                    if tab != .search || !editingSearch {
                        FloatingTabBar(tabs: StudioTab.allCases, selection: $tab)
                            .frame(maxWidth: 550)
                            .padding(.horizontal, 16)
                            .padding(.vertical, 5)
                            .frame(maxWidth: .infinity)
                    }
                }
        }
        .environment(\.musicPalette, effectivePalette)
        .tint(effectivePalette.tint)
    }

    @ViewBuilder private var screen: some View {
        if tab == .settings {
            SettingsScreen(theme: $theme, autoAccent: .constant(false), manualAccent: $manualAccent,
                           sleep: nil, supportsArtworkAccent: false)
        } else {
            CatalogScreen(showsSearch: tab == .search, editing: $editingSearch)
        }
    }

    private var effectivePalette: MusicPalette {
        var palette = theme.palette
        if (0...0xFFFFFF).contains(manualAccent) {
            palette.accent = ArtworkAccent.visible(UInt32(manualAccent))
        }
        return palette
    }
}
#endif
