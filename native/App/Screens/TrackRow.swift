import SwiftUI
import ZhinsoundCore

struct TrackRow: View {
    let track: Track
    @ObservedObject var library: MusicLibrary
    @ObservedObject var player: PlaybackEngine
    let play: () -> Void
    var additionalActionTitle: String? = nil
    var additionalAction: (() -> Void)? = nil
    @Environment(\.musicPalette) private var palette
    @State private var newPlaylist = false
    @State private var playlistName = ""

    var body: some View {
        HStack(spacing: 5) {
            Button {
                selectionHaptic()
                play()
            } label: {
                HStack(spacing: 10) {
                    MusicCover(title: track.title, image: library.artwork(for: track), radius: 10)
                        .frame(width: 46)
                    VStack(alignment: .leading, spacing: 2) {
                        Text(track.title).font(.subheadline.weight(.semibold)).lineLimit(2)
                        Text("\(track.artist) · \(musicTime(track.duration))")
                            .font(.caption).foregroundStyle(palette.muted).lineLimit(2)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                    if player.track?.id == track.id { PlayingBars(isPlaying: player.isPlaying) }
                }
                .frame(minHeight: 48)
                .contentShape(Rectangle())
            }
            .buttonStyle(PressFeedback())
            .accessibilityLabel("Phát \(track.title), \(track.artist)")
            Menu {
                let saved = library.snapshot.favorites.contains(track.id)
                Button(saved ? "Bỏ yêu thích" : "Yêu thích", systemImage: saved ? "heart.slash" : "heart") {
                    library.toggleFavorite(track.id)
                }
                Button("Thêm vào hàng chờ", systemImage: "text.append") { player.enqueue(track) }
                Menu("Thêm vào playlist", systemImage: "music.note.list") {
                    Button("Playlist mới", systemImage: "plus") {
                        playlistName = ""
                        newPlaylist = true
                    }
                    ForEach(library.snapshot.playlists) { playlist in
                        Button(playlist.name) { library.add(track, to: playlist.id) }
                            .disabled(playlist.trackIDs.contains(track.id))
                    }
                }
                if let additionalActionTitle, let additionalAction {
                    Button(additionalActionTitle, role: .destructive, action: additionalAction)
                }
            } label: {
                Image(systemName: "ellipsis")
                    .font(.body.weight(.semibold))
                    .foregroundStyle(palette.muted)
                    .frame(width: 44, height: 44)
                    .contentShape(Rectangle())
            }
            .accessibilityLabel("Tác vụ cho \(track.title)")
        }
        .padding(.vertical, 3)
        .alert("Playlist mới", isPresented: $newPlaylist) {
            TextField("Tên playlist", text: $playlistName)
            Button("Tạo") { library.createPlaylist(playlistName, track: track) }
                .disabled(playlistName.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty)
            Button("Hủy", role: .cancel) {}
        }
    }
}
