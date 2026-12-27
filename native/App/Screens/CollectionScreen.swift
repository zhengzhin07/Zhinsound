import SwiftUI
import ZhinsoundCore

struct CollectionScreen: View {
    @ObservedObject var library: MusicLibrary
    @ObservedObject var player: PlaybackEngine
    let route: LibraryRoute
    @State private var showPicker = false
    @State private var editingName = false
    @State private var deleting = false
    @State private var rename = ""
    @Environment(\.dismiss) private var dismiss
    @Environment(\.musicPalette) private var palette

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 17) {
                hero
                if let first = tracks.first {
                    PrimaryMusicButton(title: "Phát", symbol: "play.fill") { player.play(first, from: tracks) }
                }
                if let playlist {
                    Button {
                        showPicker = true
                    } label: {
                        Label("Thêm bài hát", systemImage: "plus")
                            .foregroundStyle(palette.tint)
                            .frame(maxWidth: .infinity, minHeight: 44)
                    }
                    .buttonStyle(PressFeedback())
                    .disabled(library.tracks.isEmpty)
                    playlistTracks(playlist.id)
                } else {
                    artistAlbums
                    trackList
                }
            }
            .padding(MusicLayout.inset)
        }
        .navigationBarTitleDisplayMode(.inline)
        .toolbar(.visible, for: .navigationBar)
        .navigationTitle(headingKind)
        .toolbar {
            if playlist != nil {
                ToolbarItem(placement: .topBarTrailing) {
                    Menu {
                        Button("Đổi tên", systemImage: "pencil") {
                            rename = playlist?.name ?? ""
                            editingName = true
                        }
                        Button("Xóa playlist", systemImage: "trash", role: .destructive) { deleting = true }
                    } label: {
                        Image(systemName: "ellipsis.circle")
                            .accessibilityLabel("Tùy chọn playlist")
                    }
                }
            }
        }
        .alert("Đổi tên playlist", isPresented: $editingName) {
            TextField("Tên playlist", text: $rename)
            Button("Lưu") { if let playlist { library.renamePlaylist(playlist.id, to: rename) } }
                .disabled(rename.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty)
            Button("Hủy", role: .cancel) {}
        }
        .confirmationDialog("Xóa playlist?", isPresented: $deleting, titleVisibility: .visible) {
            Button("Xóa playlist", role: .destructive) {
                if let playlist { library.deletePlaylist(playlist.id) }
                dismiss()
            }
            Button("Hủy", role: .cancel) {}
        } message: {
            Text("Các bài hát vẫn có trong thư viện.")
        }
        .sheet(isPresented: $showPicker) {
            if let playlist {
                PlaylistTrackPicker(library: library, playlistID: playlist.id)
                    .preferredColorScheme(.dark)
            }
        }
    }

    private var playlist: Playlist? {
        if case .playlist(let id) = route { return library.snapshot.playlists.first { $0.id == id } }
        return nil
    }

    private var tracks: [Track] {
        switch route {
        case .album(let key): library.tracks.filter { $0.album == key.name && $0.artist == key.artist }
        case .artist(let name): library.tracks.filter { $0.artist == name }
        case .playlist: playlist?.trackIDs.compactMap(library.track(id:)) ?? []
        }
    }

    private var heading: String {
        switch route {
        case .album(let key): key.name
        case .artist(let name): name
        case .playlist: playlist?.name ?? "Playlist đã xóa"
        }
    }

    private var headingKind: String {
        switch route {
        case .album: "Album"
        case .artist: "Nghệ sĩ"
        case .playlist: "Playlist"
        }
    }

    private var hero: some View {
        VStack(spacing: 10) {
            MusicCover(title: heading, image: tracks.first.flatMap(library.artwork(for:)), radius: 23)
                .frame(maxWidth: 215)
            Text(heading).font(.title.bold()).multilineTextAlignment(.center).accessibilityAddTraits(.isHeader)
            Text("\(tracks.count) bài hát")
                .font(.subheadline)
                .foregroundStyle(palette.muted)
        }
        .frame(maxWidth: .infinity)
        .padding(.vertical, 4)
    }

    @ViewBuilder private var artistAlbums: some View {
        if case .artist(let name) = route {
            let albums = Set(tracks.map(\.album)).sorted { $0.localizedStandardCompare($1) == .orderedAscending }
            if !albums.isEmpty {
                Text("Album").font(.headline).accessibilityAddTraits(.isHeader)
                ScrollView(.horizontal) {
                    HStack(spacing: 8) {
                        ForEach(albums, id: \.self) { album in
                            NavigationLink(value: LibraryRoute.album(CollectionKey(name: album, artist: name))) {
                                Label(album, systemImage: "square.stack")
                                    .font(.subheadline)
                                    .foregroundStyle(palette.tint)
                                    .padding(.horizontal, 13)
                                    .frame(minHeight: 44)
                                    .background(palette.panel, in: Capsule())
                            }
                            .buttonStyle(PressFeedback())
                        }
                    }
                }
                .scrollIndicators(.hidden)
            }
        }
    }

    private var trackList: some View {
        LazyVStack(spacing: 4) {
            ForEach(tracks) { track in
                TrackRow(track: track, library: library, player: player, play: { player.play(track, from: tracks) })
            }
        }
    }

    private func playlistTracks(_ id: UUID) -> some View {
        Group {
            if tracks.isEmpty {
                EmptyMusicState(title: "Playlist đang trống", detail: "Thêm bài bằng nút ở trên.", symbol: "music.note.list")
            } else {
                LazyVStack(spacing: 4) {
                    ForEach(tracks) { track in
                        TrackRow(track: track, library: library, player: player, play: { player.play(track, from: tracks) },
                                 additionalActionTitle: "Xóa khỏi playlist", additionalAction: {
                            library.removeFromPlaylist(track, playlistID: id)
                        })
                    }
                }
            }
        }
    }
}

private struct PlaylistTrackPicker: View {
    @ObservedObject var library: MusicLibrary
    let playlistID: UUID
    @Environment(\.dismiss) private var dismiss
    @State private var query = ""

    var body: some View {
        NavigationStack {
            List {
                ForEach(library.tracks.filter { $0.matches(query) }) { track in
                    let exists = library.snapshot.playlists.first { $0.id == playlistID }?.trackIDs.contains(track.id) == true
                    Button {
                        if exists { library.removeFromPlaylist(track, playlistID: playlistID) }
                        else { library.add(track, to: playlistID) }
                    } label: {
                        HStack {
                            VStack(alignment: .leading) {
                                Text(track.title).foregroundStyle(.white)
                                Text(track.artist).font(.caption).foregroundStyle(.secondary)
                            }
                            Spacer()
                            Image(systemName: exists ? "checkmark.circle.fill" : "plus.circle")
                        }
                    }
                    .accessibilityLabel(track.title)
                    .accessibilityAddTraits(exists ? .isSelected : [])
                }
            }
            .navigationTitle("Thêm bài hát")
            .navigationBarTitleDisplayMode(.inline)
            .searchable(text: $query, prompt: "Tên bài, album, nghệ sĩ")
            .toolbar { ToolbarItem(placement: .confirmationAction) { Button("Xong") { dismiss() } } }
        }
    }
}
