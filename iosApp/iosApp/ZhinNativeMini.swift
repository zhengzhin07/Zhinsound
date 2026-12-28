// Zhinsound • SPDX-License-Identifier: AGPL-3.0-or-later
import SwiftUI
import UIKit
import ComposeApp

struct ZhinMiniInfo: Equatable {
    var title = ""
    var artist = ""
    var playing = false
    var tight = false
    var light = false
    var canSkip = false
    var toggleText = ""
    var nextText = ""
}

final class ZhinMiniModel: ObservableObject {
    let sink: ZhinActionSink
    let ring = ZhinMiniRingState()
    @Published var info = ZhinMiniInfo()
    @Published var artwork: UIImage?
    init(sink: ZhinActionSink) { self.sink = sink }
}

final class ZhinMiniRingState: ObservableObject {
    @Published var progress: (elapsed: CGFloat, buffered: CGFloat) = (0,0)
}

private struct ZhinMiniRing: View {
    @ObservedObject var state: ZhinMiniRingState
    var body: some View {
        ZStack {
            Circle().stroke(.primary.opacity(0.16), lineWidth: 2)
            Circle().trim(from: 0, to: state.progress.buffered).stroke(.primary.opacity(0.30), lineWidth: 2)
            Circle().trim(from: 0, to: state.progress.elapsed)
                .stroke(.primary, style: StrokeStyle(lineWidth: 2, lineCap: .round))
        }.rotationEffect(.degrees(-90)).accessibilityHidden(true)
    }
}

struct ZhinNativeMini: View {
    @ObservedObject var model: ZhinMiniModel
    @Environment(\.accessibilityReduceMotion) private var reduced
    private var info: ZhinMiniInfo { model.info }

    private func action(_ code: Int32) {
        guard code < 2 || info.canSkip else { return }
        UIImpactFeedbackGenerator(style: .light).impactOccurred(intensity: 0.65)
        model.sink.action(code: code)
    }

    private var thumbnail: some View {
        let size: CGFloat = info.tight ? 35 : 42
        return ZStack {
            if let art = model.artwork {
                Image(uiImage: art).resizable().scaledToFill()
            } else {
                Circle().fill(.blue.opacity(0.24))
                Image(systemName: "music.note").font(.headline)
            }
        }.frame(width: size, height: size).clipShape(Circle())
            .overlay(ZhinMiniRing(state: model.ring)).accessibilityHidden(true)
    }

    private var transport: some View {
        HStack(spacing: 0) {
            Button { action(0) } label: {
                HStack(spacing: 9) {
                    thumbnail
                    VStack(alignment: .leading, spacing: 1) {
                        Text(info.title).font(.subheadline.weight(.semibold))
                        if !info.tight {
                            Text(info.artist).font(.footnote).foregroundStyle(.secondary)
                        }
                    }.lineLimit(1).truncationMode(.tail)
                    Spacer(minLength: 0)
                }.frame(maxWidth: .infinity, minHeight: 44).contentShape(Rectangle())
            }.accessibilityLabel(Text([info.title, info.artist].joined(separator: ", ")))
                .accessibilityIdentifier("zhin-mini-open")
            Button { action(1) } label: {
                Image(systemName: info.playing ? "pause.fill" : "play.fill")
                    .frame(width: 44, height: 44).contentShape(Rectangle())
            }.accessibilityLabel(Text(info.toggleText)).accessibilityIdentifier("zhin-mini-play")
            if !info.tight {
                Button { action(2) } label: {
                    Image(systemName: "forward.end.fill")
                        .frame(width: 44, height: 44).contentShape(Rectangle())
                }.disabled(!info.canSkip).accessibilityLabel(Text(info.nextText))
                    .accessibilityIdentifier("zhin-mini-next")
            }
        }.buttonStyle(.plain).font(.system(size: 19, weight: .semibold))
            .padding(.horizontal, 9).frame(maxWidth: .infinity, maxHeight: .infinity)
            .contentShape(Capsule())
    }

    var body: some View {
        transport.modifier(ZhinCapsule())
            .simultaneousGesture(DragGesture(minimumDistance: 12).onEnded { drag in
                let dx = drag.translation.width, dy = drag.translation.height
                if -dy > 24 && -dy > abs(dx) { action(0) }
                else if abs(dx) > 45 && abs(dx) > abs(dy) { action(dx < 0 ? 2 : 3) }
            })
            .environment(\.colorScheme, info.light ? .light : .dark)
            .dynamicTypeSize(...DynamicTypeSize.xxLarge)
            .animation(reduced ? nil : .spring(response: 0.32, dampingFraction: 0.86), value: info.tight)
    }
}
