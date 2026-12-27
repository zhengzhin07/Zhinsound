import SwiftUI
import ZhinsoundCore

struct NowPlayingScreen: View {
    @ObservedObject var library: MusicLibrary
    @ObservedObject var player: PlaybackEngine
    let close: () -> Void
    var onLyrics: (() -> Void)? = nil
    var onQueue: (() -> Void)? = nil
    var onSleep: (() -> Void)? = nil
    var coverNamespace: Namespace.ID? = nil
    @Environment(\.musicPalette) private var palette
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    var body: some View {
        GeometryReader { metrics in
            let spacing: CGFloat = metrics.size.height < 650 ? 12 : 20
            let artWidth = min(380, max(148, metrics.size.height * 0.45))
            ScrollView {
                VStack(spacing: spacing) {
                    header
                    if let track = player.track {
                        artwork(track, width: artWidth)
                        trackInfo(track)
                        PlayerWaveform(timeline: player.timeline, samples: track.waveform,
                                         duration: player.duration, onSeek: player.seek(to:))
                        transport
                        extraControls
                    }
                }
                .frame(maxWidth: 540)
                .padding(.horizontal, MusicLayout.inset)
                .padding(.bottom, 20)
                .frame(maxWidth: .infinity)
            }
            .scrollIndicators(.hidden)
        }
        .background { StudioBackdrop(artworkAccent: palette.accent) }
        .accessibilityIdentifier("screen-player")
    }

    private var header: some View {
        HStack {
            SymbolButton(symbol: "chevron.down", label: "Đóng Đang phát", action: close)
                .accessibilityIdentifier("player-close")
            Spacer()
            Text("Đang phát")
                .font(.subheadline.weight(.semibold))
                .accessibilityAddTraits(.isHeader)
            Spacer()
            if let onSleep {
                SymbolButton(symbol: player.sleepChoice == nil ? "moon" : "moon.fill",
                             label: "Hẹn giờ ngủ", action: onSleep)
                    .accessibilityIdentifier("player-sleep")
            } else {
                Color.clear.frame(width: 44, height: 44).accessibilityHidden(true)
            }
        }
        .contentShape(Rectangle())
        .simultaneousGesture(DragGesture(minimumDistance: 26).onEnded {
            if $0.translation.height > 64, abs($0.translation.width) < 38 { close() }
        })
    }

    private func artwork(_ track: Track, width: CGFloat) -> some View {
        let cover = MusicCover(title: track.title, image: library.artwork(for: track), radius: 26)
            .frame(maxWidth: width)
            .scaleEffect(player.isPlaying || reduceMotion || StudioTestFlags.reduceEffects ? 1 : 0.91)
            .shadow(color: .black.opacity(0.42), radius: 22, y: 14)
            .animation((reduceMotion || StudioTestFlags.reduceEffects) ? nil : .spring(response: 0.38, dampingFraction: 0.82), value: player.isPlaying)
        return Group {
            if let coverNamespace {
                cover.matchedGeometryEffect(id: "now-cover", in: coverNamespace)
            } else { cover }
        }
        .gesture(DragGesture(minimumDistance: 24).onEnded { gesture in
            let offset = gesture.translation
            if abs(offset.width) > 50 && abs(offset.width) > abs(offset.height) * 1.4 {
                if offset.width < 0 { player.next() } else { player.previous() }
            }
        })
    }

    private func trackInfo(_ track: Track) -> some View {
        HStack(spacing: 12) {
            VStack(alignment: .leading, spacing: 4) {
                HStack {
                    Text(track.title).font(.title2.weight(.bold)).lineLimit(2)
                    PlayingBars(isPlaying: player.isPlaying)
                }
                Text(track.artist)
                    .font(.subheadline)
                    .foregroundStyle(palette.muted)
                    .lineLimit(2)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            #if !ZHINSOUND_ONLINE
            if !player.isStreaming {
                let saved = library.snapshot.favorites.contains(track.id)
                SymbolButton(symbol: saved ? "heart.fill" : "heart", label: saved ? "Bỏ yêu thích" : "Yêu thích",
                             tint: saved ? palette.tint : .white) { library.toggleFavorite(track.id) }
            }
            #endif
        }
    }

    private var transport: some View {
        HStack(spacing: 3) {
            SymbolButton(symbol: "shuffle", label: player.queue.isShuffled ? "Tắt trộn" : "Bật trộn",
                         tint: player.queue.isShuffled ? palette.tint : .white, action: player.toggleShuffle)
            Spacer(minLength: 0)
            SymbolButton(symbol: "backward.end.fill", label: "Bài trước", action: player.previous)
            Button {
                selectionHaptic()
                player.togglePlay()
            } label: {
                Image(systemName: player.isPlaying ? "pause.fill" : "play.fill")
                    .font(.title2.bold())
                    .foregroundStyle(.black)
                    .frame(width: 62, height: 54)
                    .background(palette.tint, in: Capsule())
            }
            .buttonStyle(PressFeedback())
            .accessibilityLabel(player.isPlaying ? "Tạm dừng" : "Phát")
            .accessibilityIdentifier("player-play-pause")
            SymbolButton(symbol: "forward.end.fill", label: "Bài tiếp theo", action: player.next)
                .disabled(!player.canNext)
                .opacity(player.canNext ? 1 : 0.42)
            Spacer(minLength: 0)
            SymbolButton(symbol: player.queue.repeatMode == .one ? "repeat.1" : "repeat", label: repeatLabel,
                         tint: player.queue.repeatMode != .off ? palette.tint : .white, action: player.cycleRepeat)
        }
        .padding(.horizontal, 5)
        .padding(.vertical, 5)
        .studioGlass(30)
    }

    private var repeatLabel: String {
        switch player.queue.repeatMode {
        case .off: "Lặp đang tắt"
        case .all: "Đang lặp tất cả"
        case .one: "Đang lặp một bài"
        }
    }

    @ViewBuilder
    private var extraControls: some View {
        if onLyrics != nil || onQueue != nil {
            HStack {
                if let onLyrics {
                    MusicChip(title: "Lời bài hát", symbol: "quote.bubble", action: onLyrics)
                        .accessibilityIdentifier("player-lyrics")
                }
                if let onQueue {
                    MusicChip(title: "Hàng chờ", symbol: "list.number", action: onQueue)
                        .accessibilityIdentifier("player-queue")
                }
            }
        }
    }
}
