import SwiftUI
import ZhinsoundCore

enum LibraryRoute: Hashable {
    case album(CollectionKey)
    case artist(String)
    case playlist(UUID)
}

enum LibraryFilter: String, CaseIterable, Identifiable {
    case tracks, favorites, playlists, albums, artists
    var id: Self { self }
    var title: String {
        switch self {
        case .tracks: "Bài hát"
        case .favorites: "Yêu thích"
        case .playlists: "Playlist"
        case .albums: "Album"
        case .artists: "Nghệ sĩ"
        }
    }
}

struct LibraryScreen: View {
    @ObservedObject var library: MusicLibrary
    @ObservedObject var player: PlaybackEngine
    let importMusic: () -> Void
    var showCollections = false
    @State private var filter: LibraryFilter = .tracks
    @State private var newPlaylist = false
    @State private var playlistName = ""
    @State private var trackToRemove: Track?
    @Environment(\.musicPalette) private var palette

    var body: some View {
        ScrollView {
            VStack(spacing: 19) {
                HStack(alignment: .top) {
                    ScreenHeading(title: "Thư viện", subtitle: "\(library.tracks.count) bài hát")
                    SymbolButton(symbol: "plus", label: "Nhập nhạc", action: importMusic)
                        .studioGlass(20)
                }
                filterPicker
                content
            }
            .padding(MusicLayout.inset)
        }
        .scrollIndicators(.hidden)
        .toolbar(.hidden, for: .navigationBar)
        .accessibilityIdentifier("screen-library")
        .alert("Playlist mới", isPresented: $newPlaylist) {
            TextField("Tên playlist", text: $playlistName)
            Button("Tạo") { library.createPlaylist(playlistName) }
                .disabled(playlistName.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty)
            Button("Hủy", role: .cancel) {}
        }
        .confirmationDialog("Xóa tệp đã nhập?", isPresented: Binding(
            get: { trackToRemove != nil }, set: { if !$0 { trackToRemove = nil } }
        ), titleVisibility: .visible) {
            if let trackToRemove {
                Button("Xóa khỏi Zhinsound", role: .destructive) {
                    if library.deleteTrack(trackToRemove) { player.removeTrack(trackToRemove) }
                    self.trackToRemove = nil
                }
            }
            Button("Hủy", role: .cancel) { trackToRemove = nil }
        } message: {
            Text("Tệp nguồn trong ứng dụng Tệp sẽ còn nguyên.")
        }
    }

    private var filterPicker: some View {
        ScrollView(.horizontal) {
            HStack(spacing: 7) {
                ForEach(showCollections ? LibraryFilter.allCases : [.tracks, .favorites]) { item in
                    MusicChip(title: item.title, selected: filter == item) { filter = item }
                        .accessibilityIdentifier("filter-\(item.rawValue)")
                }
            }
        }
        .scrollIndicators(.hidden)
    }

    @ViewBuilder private var content: some View {
        switch filter {
        case .tracks, .favorites:
            let tracks = filter == .favorites ? library.favorites : library.tracks
            if tracks.isEmpty {
                EmptyMusicState(title: filter == .favorites ? "Chưa có bài yêu thích" : "Thư viện đang trống",
                                detail: filter == .favorites ? "Chạm trái tim ở một bài để thêm vào đây." : "Nhập nhạc từ ứng dụng Tệp.",
                                symbol: filter == .favorites ? "heart" : "music.note",
                                actionTitle: filter == .tracks ? "Nhập nhạc" : nil,
                                action: filter == .tracks ? importMusic : nil)
            } else {
                LazyVStack(spacing: 3) {
                    ForEach(tracks) { track in
                        TrackRow(track: track, library: library, player: player, play: { player.play(track, from: tracks) },
                                 additionalActionTitle: filter == .tracks ? "Xóa khỏi thư viện" : nil,
                                 additionalAction: filter == .tracks ? { trackToRemove = track } : nil)
                    }
                }
            }
        case .playlists:
            playlists
        case .albums:
            albums
        case .artists:
            artists
        }
    }

    private var playlists: some View {
        VStack(spacing: 14) {
            PrimaryMusicButton(title: "Tạo playlist", symbol: "plus") { playlistName = ""; newPlaylist = true }
                .accessibilityIdentifier("library-create-playlist")
            if library.snapshot.playlists.isEmpty {
                EmptyMusicState(title: "Chưa có playlist", detail: "Tạo một danh sách để gom những bài bạn hay nghe.",
                                symbol: "music.note.list")
            } else {
                LazyVStack(spacing: 8) {
                    ForEach(library.snapshot.playlists) { list in
                        NavigationLink(value: LibraryRoute.playlist(list.id)) {
                            CollectionRow(title: list.name, subtitle: "\(list.trackIDs.count) bài hát", symbol: "music.note.list")
                        }
                        .buttonStyle(PressFeedback())
                        .accessibilityIdentifier("playlist-cell")
                    }
                }
            }
        }
    }

    private var albums: some View {
        let groups = Dictionary(grouping: library.tracks) { CollectionKey(name: $0.album, artist: $0.artist) }
        let keys = groups.keys.sorted {
            ($0.name + ($0.artist ?? "")).localizedStandardCompare($1.name + ($1.artist ?? "")) == .orderedAscending
        }
        return Group {
            if keys.isEmpty {
                EmptyMusicState(title: "Chưa có album", detail: "Album lấy từ thông tin của tệp nhạc.", symbol: "square.stack")
            } else {
                LazyVGrid(columns: [GridItem(.adaptive(minimum: 132), spacing: 13)], spacing: 16) {
                    ForEach(keys, id: \.self) { key in
                        NavigationLink(value: LibraryRoute.album(key)) {
                            VStack(alignment: .leading, spacing: 4) {
                                let cover = groups[key]?.first.flatMap(library.artwork(for:))
                                MusicCover(title: key.name, image: cover, radius: 16)
                                Text(key.name).font(.subheadline.bold()).foregroundStyle(.white).lineLimit(2)
                                Text(key.artist ?? "").font(.caption).foregroundStyle(palette.muted).lineLimit(2)
                            }
                            .frame(maxWidth: .infinity, alignment: .leading)
                        }
                        .buttonStyle(PressFeedback())
                        .accessibilityIdentifier("album-cell")
                    }
                }
            }
        }
    }

    private var artists: some View {
        let groups = Dictionary(grouping: library.tracks, by: \.artist)
        let keys = groups.keys.sorted { $0.localizedStandardCompare($1) == .orderedAscending }
        return Group {
            if keys.isEmpty {
                EmptyMusicState(title: "Chưa có nghệ sĩ", detail: "Nghệ sĩ lấy từ thông tin của tệp nhạc.", symbol: "person.crop.circle")
            } else {
                ForEach(keys, id: \.self) { artist in
                    NavigationLink(value: LibraryRoute.artist(artist)) {
                        CollectionRow(title: artist, subtitle: "\(groups[artist]?.count ?? 0) bài hát", symbol: "person.crop.circle")
                    }
                    .buttonStyle(PressFeedback())
                    .accessibilityIdentifier("artist-cell")
                }
            }
        }
    }
}

struct CollectionRow: View {
    let title: String
    let subtitle: String
    let symbol: String
    @Environment(\.musicPalette) private var palette

    var body: some View {
        HStack(spacing: 12) {
            Image(systemName: symbol)
                .font(.system(size: 20))
                .frame(width: 43, height: 43)
                .foregroundStyle(palette.tint)
                .background(palette.panel, in: RoundedRectangle(cornerRadius: 11))
                .accessibilityHidden(true)
            VStack(alignment: .leading, spacing: 3) {
                Text(title).font(.headline).foregroundStyle(.white).lineLimit(2)
                Text(subtitle).font(.caption).foregroundStyle(palette.muted)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            Image(systemName: "chevron.right").font(.caption).foregroundStyle(palette.muted)
                .accessibilityHidden(true)
        }
        .frame(minHeight: 48)
        .padding(.vertical, 4)
        .contentShape(Rectangle())
    }
}
