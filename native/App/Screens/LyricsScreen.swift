import SwiftUI
import ZhinsoundCore

struct LyricsScreen: View {
    @ObservedObject var library: MusicLibrary
    @ObservedObject var player: PlaybackEngine
    @State private var importer = false
    @State private var fileError: String?
    @State private var attachedTrack: Track?
    @Environment(\.dismiss) private var dismiss
    @Environment(\.musicPalette) private var palette

    var body: some View {
        VStack(spacing: 10) {
            HStack {
                SymbolButton(symbol: "chevron.down", label: "Đóng lời bài hát") { dismiss() }
                Spacer()
                Text("Lời bài hát")
                    .font(.headline)
                    .accessibilityAddTraits(.isHeader)
                Spacer()
                SymbolButton(symbol: "doc.badge.plus", label: "Nhập tệp .lrc") { chooseFile() }
                    .disabled(player.track == nil)
                    .accessibilityIdentifier("lyrics-import")
            }
            .padding(.horizontal, 10)
            if let track = player.track {
                VStack(spacing: 4) {
                    Text(track.title).font(.title3.bold()).lineLimit(2)
                    Text(track.artist).font(.subheadline).foregroundStyle(palette.muted).lineLimit(2)
                }
                .padding(.horizontal, MusicLayout.inset)
                .multilineTextAlignment(.center)
                if let lyrics = library.lyricDocument(for: track) {
                    TimedLyricLines(lyrics: lyrics, timeline: player.timeline, seek: player.seek(to:))
                } else {
                    EmptyMusicState(title: "Chưa có lời đồng bộ", detail: "Nhập tệp .lrc có mốc thời gian của bài hát.",
                                    symbol: "quote.bubble", actionTitle: "Nhập .lrc", action: chooseFile)
                        .padding(.horizontal, MusicLayout.inset)
                    Spacer()
                }
            } else {
                EmptyMusicState(title: "Chưa có bài đang phát", detail: "Chọn bài hát để mở lời.", symbol: "music.note")
                    .padding(.horizontal, MusicLayout.inset)
                Spacer()
            }
        }
        .padding(.top, 4)
        .background { StudioBackdrop(artworkAccent: palette.accent) }
        .fileImporter(isPresented: $importer, allowedContentTypes: [MediaReader.lyricType, .plainText]) { result in
            switch result {
            case .success(let url):
                guard let attachedTrack else { return }
                library.setLyrics(url, for: attachedTrack)
                if let error = library.errorText {
                    library.errorText = nil
                    fileError = error
                }
            case .failure(let error): fileError = error.localizedDescription
            }
        }
        .alert("Không nhập được lời", isPresented: Binding(
            get: { fileError != nil }, set: { if !$0 { fileError = nil } }
        )) { Button("Đóng", role: .cancel) { fileError = nil } }
        message: { Text(fileError ?? "") }
        .accessibilityIdentifier("screen-lyrics")
    }

    private func chooseFile() {
        attachedTrack = player.track
        importer = attachedTrack != nil
    }

}

private struct TimedLyricLines: View {
    let lyrics: Lyrics
    @ObservedObject var timeline: PlaybackTimeline
    let seek: (Double) -> Void
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @Environment(\.musicPalette) private var palette

    var body: some View {
        let active = lyrics.activeLine(at: timeline.elapsed)?.id
        ScrollViewReader { scroll in
            ScrollView {
                LazyVStack(alignment: .leading, spacing: 20) {
                    ForEach(lyrics.lines) { line in
                        Button {
                            selectionHaptic()
                            seek(line.time)
                        } label: {
                            Text(line.text.isEmpty ? "♪" : line.text)
                                .font(.title2.weight(line.id == active ? .bold : .semibold))
                                .foregroundStyle(line.id == active ? .white : palette.muted)
                                .frame(maxWidth: .infinity, minHeight: 44, alignment: .leading)
                                .multilineTextAlignment(.leading)
                        }
                        .buttonStyle(PressFeedback())
                        .id(line.id)
                        .accessibilityAddTraits(line.id == active ? .isSelected : [])
                        .accessibilityHint("Tua tới \(musicTime(line.time))")
                        .accessibilityIdentifier("lyrics-line-\(line.id)")
                    }
                }
                .frame(maxWidth: 590, alignment: .leading)
                .padding(MusicLayout.inset)
                .padding(.bottom, 85)
                .frame(maxWidth: .infinity)
            }
            .onChange(of: active, initial: true) { _, new in
                guard let new else { return }
                if reduceMotion || StudioTestFlags.reduceEffects { scroll.scrollTo(new, anchor: .center) }
                else { withAnimation(.easeInOut(duration: 0.28)) { scroll.scrollTo(new, anchor: .center) } }
            }
        }
    }
}
