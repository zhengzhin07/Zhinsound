import SwiftUI
import ZhinsoundCore

struct SearchScreen: View {
    @ObservedObject var library: MusicLibrary
    @ObservedObject var player: PlaybackEngine
    @Binding var editing: Bool
    var openProvider: (() -> Void)? = nil
    @State private var query = ""
    @FocusState private var focused: Bool
    @Environment(\.musicPalette) private var palette

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 17) {
                ScreenHeading(title: "Tìm kiếm", subtitle: "Tìm trong nhạc lưu trên máy")
                if let openProvider {
                    Button(action: openProvider) {
                        CollectionRow(title: "Tìm trong nguồn nhạc", subtitle: "Đăng nhập và tìm trực tuyến",
                                      symbol: "dot.radiowaves.left.and.right")
                    }
                    .buttonStyle(PressFeedback())
                    .accessibilityIdentifier("search-provider")
                }
                field
                results
            }
            .padding(MusicLayout.inset)
        }
        .scrollDismissesKeyboard(.interactively)
        .onChange(of: focused) { _, focused in editing = focused }
        .onDisappear { editing = false }
        .accessibilityIdentifier("screen-search")
    }

    private var field: some View {
        HStack(spacing: 9) {
            Image(systemName: "magnifyingglass")
                .foregroundStyle(palette.muted)
                .accessibilityHidden(true)
            TextField("Tên bài, nghệ sĩ, album", text: $query)
                .textInputAutocapitalization(.never)
                .autocorrectionDisabled()
                .focused($focused)
                .submitLabel(.search)
                .onSubmit { focused = false }
                .accessibilityIdentifier("search-query")
            if !query.isEmpty {
                SymbolButton(symbol: "xmark.circle.fill", label: "Xóa từ khóa") { query = "" }
            }
        }
        .padding(.horizontal, 12)
        .frame(minHeight: 50)
        .studioGlass(18)
    }

    @ViewBuilder private var results: some View {
        let recent = library.recent
        let hasQuery = !normalizedSearch(query).isEmpty
        let tracks = hasQuery ? library.tracks.filter { $0.matches(query) } : recent
        if tracks.isEmpty {
            EmptyMusicState(title: hasQuery ? "Không tìm thấy bài hát" : "Tìm bản nhạc của bạn",
                            detail: hasQuery ? "Thử tên ngắn hơn, tên nghệ sĩ hoặc album." : "Bạn có thể gõ tiếng Việt có dấu hoặc không dấu.",
                            symbol: "magnifyingglass")
        } else {
            Text(hasQuery ? "\(tracks.count) kết quả" : "Nghe gần đây")
                .font(.headline)
                .accessibilityAddTraits(.isHeader)
            LazyVStack(spacing: 4) {
                ForEach(tracks) { track in
                    TrackRow(track: track, library: library, player: player, play: {
                        focused = false
                        player.play(track, from: tracks)
                    })
                }
            }
        }
    }
}
