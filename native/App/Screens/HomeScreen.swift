import SwiftUI
import ZhinsoundCore

private enum HomeMood: String, CaseIterable, Identifiable {
    case all, focus, chill, night
    var id: Self { self }
    var title: String {
        switch self {
        case .all: "Tất cả"
        case .focus: "Tập trung"
        case .chill: "Thư giãn"
        case .night: "Đêm"
        }
    }
    var symbol: String? {
        switch self {
        case .all: nil
        case .focus: "scope"
        case .chill: "sun.horizon"
        case .night: "moon.stars"
        }
    }

    func includes(_ track: Track) -> Bool {
        switch self {
        case .all: true
        case .focus: ["chan troi", "focus", "study", "ambient"].contains(where: track.matches)
        case .chill: ["binh minh", "chill", "acoustic", "relax"].contains(where: track.matches)
        case .night: ["mua neon", "night", "midnight", "synthwave"].contains(where: track.matches)
        }
    }
}

struct HomeScreen: View {
    @ObservedObject var library: MusicLibrary
    let play: (Track, [Track]) -> Void
    let onImport: () -> Void
    @State private var mood: HomeMood = .all
    @Environment(\.musicPalette) private var palette

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: MusicLayout.section) {
                HStack(alignment: .top) {
                    ScreenHeading(title: AppIdentity.title, subtitle: "Nhạc trong máy của bạn")
                    SymbolButton(symbol: "plus", label: "Nhập nhạc", action: onImport)
                        .studioGlass(20)
                        .accessibilityIdentifier("home-import")
                }
                moodChips
                if library.tracks.isEmpty {
                    EmptyMusicState(title: "Bắt đầu bằng một bài hát", detail: "Chọn tệp MP3, M4A hoặc FLAC từ Tệp.",
                                    symbol: "music.note", actionTitle: "Nhập nhạc", action: onImport)
                    if !library.snapshot.demoInstalled {
                        Button {
                            Task { await library.installDemo() }
                        } label: {
                            Label("Thêm nhạc nghe thử", systemImage: "headphones")
                                .frame(maxWidth: .infinity, minHeight: 44)
                        }
                        .buttonStyle(PressFeedback())
                        .foregroundStyle(palette.tint)
                        .disabled(library.isImporting)
                        .accessibilityIdentifier("home-demo")
                    }
                } else if displayed.isEmpty {
                    EmptyMusicState(title: "Chưa có nhạc cho tâm trạng này", detail: "Chọn Tất cả để xem thư viện.",
                                    symbol: "waveform")
                } else {
                    if let feature = displayed.first { featured(feature) }
                    shelf(title: "Trong thư viện", tracks: displayed)
                    if !library.recent.isEmpty && mood == .all {
                        shelf(title: "Nghe gần đây", tracks: library.recent)
                    }
                }
            }
            .padding(.horizontal, MusicLayout.inset)
            .padding(.top, 16)
            .padding(.bottom, 16)
        }
        .scrollIndicators(.hidden)
        .accessibilityIdentifier("screen-home")
    }

    private var displayed: [Track] { library.tracks.filter(mood.includes) }

    private var moodChips: some View {
        ScrollView(.horizontal) {
            HStack(spacing: 7) {
                ForEach(HomeMood.allCases) { choice in
                    MusicChip(title: choice.title, symbol: choice.symbol, selected: mood == choice) {
                        mood = choice
                    }
                }
            }
        }
        .scrollIndicators(.hidden)
    }

    private func featured(_ track: Track) -> some View {
        Button {
            selectionHaptic()
            play(track, displayed)
        } label: {
            HStack(alignment: .center, spacing: 14) {
                MusicCover(title: track.title, image: library.artwork(for: track), radius: 15)
                    .frame(width: 94)
                VStack(alignment: .leading, spacing: 5) {
                    Text(track.title).font(.title3.bold()).foregroundStyle(.white).lineLimit(2)
                    Text(track.artist).font(.subheadline).foregroundStyle(palette.muted).lineLimit(2)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                Image(systemName: "play.fill")
                    .font(.system(size: 17, weight: .semibold))
                    .foregroundStyle(.black)
                    .frame(width: 44, height: 44)
                    .background(palette.tint, in: Circle())
            }
            .padding(12)
            .studioGlass(24)
        }
        .buttonStyle(PressFeedback())
        .accessibilityLabel("Phát \(track.title)")
        .accessibilityIdentifier("home-featured")
    }

    private func shelf(title: String, tracks: [Track]) -> some View {
        VStack(alignment: .leading, spacing: 11) {
            Text(title).font(.title3.bold()).accessibilityAddTraits(.isHeader)
            ScrollView(.horizontal) {
                LazyHStack(alignment: .top, spacing: 12) {
                    ForEach(tracks) { track in
                        Button {
                            selectionHaptic()
                            play(track, tracks)
                        } label: {
                            VStack(alignment: .leading, spacing: 4) {
                                MusicCover(title: track.title, image: library.artwork(for: track), radius: 16)
                                Text(track.title).font(.subheadline.bold()).foregroundStyle(.white).lineLimit(2)
                                Text(track.artist).font(.caption).foregroundStyle(palette.muted).lineLimit(2)
                            }
                            .frame(width: 132, alignment: .leading)
                        }
                        .buttonStyle(PressFeedback())
                        .accessibilityLabel("Phát \(track.title)")
                    }
                }
            }
            .scrollIndicators(.hidden)
        }
    }
}
