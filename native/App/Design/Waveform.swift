import SwiftUI
import Foundation

func musicTime(_ seconds: Double) -> String {
    guard seconds.isFinite, seconds >= 0 else { return "0:00" }
    let ticks = Int(min(seconds, 359_999).rounded(.down))
    return "\(ticks / 60):" + String(format: "%02d", ticks % 60)
}

struct WaveformScrubber: View {
    let samples: [Float]
    let elapsed: Double
    let duration: Double
    let onSeek: (Double) -> Void
    @State private var drag: Double?
    @Environment(\.musicPalette) private var palette

    var body: some View {
        VStack(spacing: 5) {
            GeometryReader { size in
                Canvas { context, area in
                    let heights = samples.isEmpty ? Array(repeating: Float(0.20), count: 52) : samples
                    let spacing = area.width / CGFloat(heights.count)
                    let progress = duration > 0 ? min(max((drag ?? elapsed) / duration, 0), 1) : 0
                    for (index, sample) in heights.enumerated() {
                        let level = CGFloat(max(min(sample, 1), 0.04))
                        let height = 4 + level * max(0, area.height - 9)
                        let rect = CGRect(x: CGFloat(index) * spacing + spacing * 0.17,
                                          y: (area.height - height) / 2,
                                          width: max(1, spacing * 0.62), height: height)
                        let played = Double(index) / Double(heights.count) < progress
                        context.fill(Path(roundedRect: rect, cornerRadius: 2),
                                     with: .color(played ? palette.tint : Color.white.opacity(0.27)))
                    }
                }
                .contentShape(Rectangle())
                .gesture(DragGesture(minimumDistance: 0)
                    .onChanged { drag = position($0.location.x, width: size.size.width) }
                    .onEnded { value in
                        let target = position(value.location.x, width: size.size.width)
                        drag = nil
                        onSeek(target)
                    })
            }
            .frame(height: 44)
            .accessibilityLabel("Tua bài hát")
            .accessibilityValue("\(musicTime(drag ?? elapsed)) trên \(musicTime(duration))")
            .accessibilityAdjustableAction { direction in
                switch direction {
                case .increment: onSeek(min(duration, elapsed + 5))
                case .decrement: onSeek(max(0, elapsed - 5))
                @unknown default: break
                }
            }
            HStack {
                Text(musicTime(drag ?? elapsed))
                Spacer()
                Text(musicTime(duration))
            }
            .font(.caption.monospacedDigit())
            .foregroundStyle(palette.muted)
            .accessibilityHidden(true)
        }
    }

    private func position(_ x: CGFloat, width: CGFloat) -> Double {
        guard width > 0 else { return 0 }
        return min(max(Double(x / width), 0), 1) * duration
    }
}

struct PlayingBars: View {
    let isPlaying: Bool
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @Environment(\.musicPalette) private var palette

    var body: some View {
        TimelineView(.animation(minimumInterval: 1.0 / 12, paused: reduceMotion || StudioTestFlags.reduceEffects || !isPlaying)) { timeline in
            HStack(alignment: .center, spacing: 2) {
                ForEach(0..<4) { index in
                    let time = timeline.date.timeIntervalSinceReferenceDate
                    let scale = reduceMotion || StudioTestFlags.reduceEffects || !isPlaying ? 0.35 : (sin(time * 8 + Double(index) * 1.8) + 1) / 2
                    Capsule().fill(palette.tint).frame(width: 2.7, height: 4 + CGFloat(scale) * 11)
                }
            }
            .frame(height: 16)
        }
        .accessibilityHidden(true)
    }
}

struct PlayerWaveform: View {
    @ObservedObject var timeline: PlaybackTimeline
    let samples: [Float]
    let duration: Double
    let onSeek: (Double) -> Void

    var body: some View {
        WaveformScrubber(samples: samples, elapsed: timeline.elapsed, duration: duration, onSeek: onSeek)
    }
}

struct MiniProgress: View {
    @ObservedObject var timeline: PlaybackTimeline
    let duration: Double
    @Environment(\.musicPalette) private var palette

    var body: some View {
        GeometryReader { geometry in
            let fraction = duration > 0 ? min(max(timeline.elapsed / duration, 0), 1) : 0
            Capsule().fill(palette.tint).frame(width: geometry.size.width * fraction, height: 2)
        }
        .frame(height: 2)
        .padding(.horizontal, 14)
        .allowsHitTesting(false)
        .accessibilityHidden(true)
    }
}
