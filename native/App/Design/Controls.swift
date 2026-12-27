import SwiftUI
import UIKit

@MainActor
func selectionHaptic() {
    UISelectionFeedbackGenerator().selectionChanged()
}

struct PressFeedback: ButtonStyle {
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .scaleEffect(configuration.isPressed && !reduceMotion && !StudioTestFlags.reduceEffects ? 0.96 : 1)
            .opacity(configuration.isPressed ? 0.77 : 1)
            .animation((reduceMotion || StudioTestFlags.reduceEffects) ? nil : .easeOut(duration: 0.16), value: configuration.isPressed)
    }
}

struct SymbolButton: View {
    let symbol: String
    let label: String
    var tint: Color = .white
    var action: () -> Void

    var body: some View {
        Button {
            selectionHaptic()
            action()
        } label: {
            Image(systemName: symbol)
                .font(.system(size: 18, weight: .semibold))
                .symbolRenderingMode(.monochrome)
                .foregroundStyle(tint)
                .frame(minWidth: MusicLayout.touch, minHeight: MusicLayout.touch)
                .contentShape(Rectangle())
        }
        .buttonStyle(PressFeedback())
        .accessibilityLabel(label)
    }
}

struct MusicChip: View {
    let title: String
    var symbol: String? = nil
    var selected = false
    var action: () -> Void
    @Environment(\.musicPalette) private var palette

    var body: some View {
        Button {
            selectionHaptic()
            action()
        } label: {
            HStack(spacing: 6) {
                if let symbol { Image(systemName: symbol).accessibilityHidden(true) }
                Text(title)
                    .fixedSize(horizontal: true, vertical: false)
            }
            .font(.subheadline.weight(.semibold))
            .foregroundStyle(selected ? Color.black : .white)
            .padding(.horizontal, 15)
            .frame(minHeight: MusicLayout.touch)
            .background {
                if selected {
                    Capsule().fill(palette.tint)
                } else {
                    Capsule().fill(palette.panel)
                        .overlay(Capsule().strokeBorder(.white.opacity(0.12)))
                }
            }
        }
        .buttonStyle(PressFeedback())
        .accessibilityAddTraits(selected ? .isSelected : [])
    }
}

struct PrimaryMusicButton: View {
    let title: String
    let symbol: String
    var action: () -> Void
    @Environment(\.musicPalette) private var palette

    var body: some View {
        Button {
            selectionHaptic()
            action()
        } label: {
            Label(title, systemImage: symbol)
                .font(.body.weight(.bold))
                .padding(.horizontal, 17)
                .frame(minHeight: 48)
                .frame(maxWidth: .infinity)
                .foregroundStyle(.black)
                .background(palette.tint, in: Capsule())
        }
        .buttonStyle(PressFeedback())
    }
}

struct ScreenHeading: View {
    let title: String
    var subtitle: String? = nil
    @Environment(\.musicPalette) private var palette

    var body: some View {
        VStack(alignment: .leading, spacing: 5) {
            Text(title)
                .font(.largeTitle.weight(.bold))
                .accessibilityAddTraits(.isHeader)
            if let subtitle {
                Text(subtitle)
                    .font(.subheadline)
                    .foregroundStyle(palette.muted)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}

struct EmptyMusicState: View {
    let title: String
    let detail: String
    let symbol: String
    var actionTitle: String? = nil
    var action: (() -> Void)? = nil
    @Environment(\.musicPalette) private var palette

    var body: some View {
        VStack(spacing: 12) {
            Image(systemName: symbol)
                .font(.system(size: 31, weight: .light))
                .foregroundStyle(palette.tint)
                .accessibilityHidden(true)
            Text(title).font(.headline)
            Text(detail)
                .font(.subheadline)
                .foregroundStyle(palette.muted)
                .fixedSize(horizontal: false, vertical: true)
            if let actionTitle, let action {
                PrimaryMusicButton(title: actionTitle, symbol: "plus", action: action)
                    .frame(maxWidth: 250)
            }
        }
        .multilineTextAlignment(.center)
        .padding(22)
        .frame(maxWidth: .infinity)
        .background(palette.panel, in: RoundedRectangle(cornerRadius: 24))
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
