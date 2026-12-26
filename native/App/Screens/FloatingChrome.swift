import SwiftUI
import MaxMusicCore

enum StudioTab: String, CaseIterable, Identifiable {
    case home, library, search, settings

    var id: Self { self }
    var title: String {
        switch self {
        case .home: "Trang chủ"
        case .library: "Thư viện"
        case .search: "Tìm kiếm"
        case .settings: "Cài đặt"
        }
    }
    var symbol: String {
        switch self {
        case .home: "house.fill"
        case .library: "music.note.list"
        case .search: "magnifyingglass"
        case .settings: "gearshape"
        }
    }
}

struct FloatingTabBar: View {
    let tabs: [StudioTab]
    @Binding var selection: StudioTab
    @Environment(\.musicPalette) private var palette
    @Environment(\.dynamicTypeSize) private var dynamicType

    var body: some View {
        HStack(spacing: 3) {
            ForEach(tabs) { tab in
                let selected = tab == selection
                Button {
                    selectionHaptic()
                    selection = tab
                } label: {
                    VStack(spacing: 4) {
                        Image(systemName: tab.symbol)
                            .font(.system(size: 17, weight: .semibold))
                        if !dynamicType.isAccessibilitySize {
                            Text(tab.title)
                                .font(.caption2.weight(selected ? .bold : .medium))
                                .lineLimit(1)
                                .minimumScaleFactor(0.76)
                        }
                    }
                    .padding(.horizontal, 2)
                    .frame(maxWidth: .infinity, minHeight: 48)
                    .foregroundStyle(selected ? .black : palette.muted)
                    .background {
                        if selected { Capsule().fill(palette.tint) }
                    }
                    .contentShape(Capsule())
                }
                .buttonStyle(PressFeedback())
                .accessibilityLabel(tab.title)
                .accessibilityAddTraits(selected ? .isSelected : [])
                .accessibilityIdentifier("tab-\(tab.rawValue)")
            }
        }
        .padding(5)
        .studioGlass(30)
        .accessibilityElement(children: .contain)
    }
}

struct MiniPlayer: View {
    let track: Track
    @ObservedObject var player: PlaybackEngine
    let artwork: UIImage?
    let coverNamespace: Namespace.ID
    let onOpen: () -> Void
    @Environment(\.musicPalette) private var palette

    var body: some View {
        HStack(spacing: 4) {
            Button {
                selectionHaptic()
                onOpen()
            } label: {
                HStack(spacing: 9) {
                    MusicCover(title: track.title, image: artwork, radius: 10)
                        .frame(width: 39)
                        .matchedGeometryEffect(id: "now-cover", in: coverNamespace)
                    VStack(alignment: .leading, spacing: 2) {
                        Text(track.title).font(.subheadline.bold()).lineLimit(1)
                        Text(track.artist).font(.caption).foregroundStyle(palette.muted).lineLimit(1)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                }
                .frame(minHeight: 44)
                .contentShape(Rectangle())
            }
            .buttonStyle(PressFeedback())
            .accessibilityLabel("Mở Đang phát: \(track.title)")
            .accessibilityIdentifier("mini-open")
            SymbolButton(symbol: player.isPlaying ? "pause.fill" : "play.fill",
                         label: player.isPlaying ? "Tạm dừng" : "Phát", action: player.togglePlay)
                .accessibilityIdentifier("mini-play-pause")
            if player.canNext {
                SymbolButton(symbol: "forward.end.fill", label: "Bài tiếp theo", action: player.next)
            }
        }
        .padding(.horizontal, 8)
        .padding(.vertical, 6)
        .studioGlass(21)
        .overlay(alignment: .bottom) {
            GeometryReader { geometry in
                let fraction = player.duration > 0 ? min(max(player.elapsed / player.duration, 0), 1) : 0
                Capsule().fill(palette.tint).frame(width: geometry.size.width * fraction, height: 2)
            }
            .frame(height: 2)
            .padding(.horizontal, 14)
            .allowsHitTesting(false)
            .accessibilityHidden(true)
        }
        .simultaneousGesture(DragGesture(minimumDistance: 18).onEnded { gesture in
            let x = gesture.translation.width
            let y = gesture.translation.height
            guard abs(x) > abs(y) * 1.3, abs(x) > 42 else { return }
            if x < 0 { player.next() } else { player.previous() }
        })
    }
}
