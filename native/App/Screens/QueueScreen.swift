import SwiftUI
import ZhinsoundCore

struct QueueScreen: View {
    @ObservedObject var library: MusicLibrary
    @ObservedObject var player: PlaybackEngine
    @Environment(\.dismiss) private var dismiss
    @Environment(\.musicPalette) private var palette

    var body: some View {
        NavigationStack {
            List {
                if let current = player.track {
                    Section("Đang phát") {
                        labels(current)
                            .listRowBackground(palette.panel)
                    }
                }
                Section("Tiếp theo") {
                    if player.queue.upcoming.isEmpty {
                        EmptyMusicState(title: "Hàng chờ trống",
                                        detail: "Mở menu của một bài trong thư viện để thêm vào hàng chờ.",
                                        symbol: "list.number")
                            .listRowBackground(Color.clear)
                    } else {
                        ForEach(Array(player.queue.upcoming.enumerated()), id: \.offset) { index, id in
                            if let track = player.queuedTrack(id: id) {
                                Button {
                                    selectionHaptic()
                                    player.playUpcoming(at: index)
                                } label: {
                                    labels(track)
                                }
                                .buttonStyle(.plain)
                                .listRowBackground(palette.panel)
                            }
                        }
                        .onMove(perform: player.moveUpcoming(from:to:))
                        .onDelete(perform: player.removeUpcoming(at:))
                    }
                }
            }
            .listStyle(.insetGrouped)
            .scrollContentBackground(.hidden)
            .background { StudioBackdrop() }
            .navigationTitle("Hàng chờ")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                if !player.queue.upcoming.isEmpty {
                    ToolbarItem(placement: .topBarLeading) { EditButton() }
                }
                ToolbarItem(placement: .confirmationAction) { Button("Xong") { dismiss() } }
            }
            .accessibilityIdentifier("screen-queue")
        }
        .presentationDetents([.medium, .large])
        .presentationDragIndicator(.visible)
    }

    private func labels(_ track: Track) -> some View {
        HStack(spacing: 10) {
            MusicCover(title: track.title, image: library.artwork(for: track), radius: 8)
                .frame(width: 40)
            VStack(alignment: .leading) {
                Text(track.title).font(.subheadline.weight(.semibold))
                Text(track.artist).font(.caption).foregroundStyle(palette.muted)
            }
            Spacer()
            Text(musicTime(track.duration)).font(.caption.monospacedDigit()).foregroundStyle(palette.muted)
        }
        .contentShape(Rectangle())
    }
}

struct SleepScreen: View {
    @ObservedObject var player: PlaybackEngine
    @Environment(\.dismiss) private var dismiss
    @Environment(\.musicPalette) private var palette

    var body: some View {
        NavigationStack {
            List {
                if let deadline = player.sleepDeadline {
                    TimelineView(.periodic(from: .now, by: 1)) { point in
                        Label("Còn \(musicTime(max(0, deadline.timeIntervalSince(point.date))))", systemImage: "timer")
                    }
                    .listRowBackground(palette.panel)
                }
                Section("Dừng nhạc sau") {
                    ForEach([5, 15, 30, 45, 60], id: \.self) { minutes in
                        option("\(minutes) phút", choice: .minutes(minutes))
                    }
                    option("Khi hết bài này", choice: .endOfTrack)
                        .disabled(player.track == nil)
                    option("Tắt hẹn giờ", choice: nil)
                }
            }
            .scrollContentBackground(.hidden)
            .background { StudioBackdrop() }
            .navigationTitle("Hẹn giờ ngủ")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar { ToolbarItem(placement: .confirmationAction) { Button("Xong") { dismiss() } } }
            .accessibilityIdentifier("screen-sleep")
        }
        .presentationDetents([.medium, .large])
        .presentationDragIndicator(.visible)
    }

    private func option(_ title: String, choice: SleepChoice?) -> some View {
        let selected = player.sleepChoice == choice
        return Button {
            selectionHaptic()
            player.scheduleSleep(choice)
        } label: {
            HStack {
                Text(title).foregroundStyle(.white)
                Spacer()
                if selected { Image(systemName: "checkmark").foregroundStyle(palette.tint) }
            }
            .frame(minHeight: 35)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .listRowBackground(palette.panel)
        .accessibilityAddTraits(selected ? .isSelected : [])
    }
}
