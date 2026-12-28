// Zhinsound • SPDX-License-Identifier: AGPL-3.0-or-later
import SwiftUI
import UIKit
import ComposeApp
import AVKit

enum ZhinGlassKeys {
    static let ocean = "zhin.glass.tinted"
    static let clear = "zhin.glass.clear"
}

final class ZhinIslandState: ObservableObject {
    enum PlayerSurface { case toggle, shortcuts, transport }
    let surface: PlayerSurface?
    let toolbar: Bool
    let sink: ZhinActionSink
    @Published var light = false
    @Published var selected = -1
    @Published var labels = ["", "", ""]

    init(toolbar: Bool, sink: ZhinActionSink, surface: PlayerSurface? = nil) {
        self.surface = surface
        self.toolbar = toolbar
        self.sink = sink
    }
}

/// Each instance occupies only its own Compose layout slot. Compose owns the navigation stack.
struct ZhinIslandView: View {
    @ObservedObject var model: ZhinIslandState
    @Namespace private var glass
    @AppStorage(ZhinGlassKeys.ocean) private var ocean = true
    @AppStorage(ZhinGlassKeys.clear) private var clear = false
    @Environment(\.accessibilityReduceMotion) private var reduce
    @Environment(\.accessibilityReduceTransparency) private var opaque
    private var accent: Color {
        guard ocean else { return .primary }
        return model.light ? Color(red:0,green:0.35,blue:0.68) : Color(red:0.38,green:0.83,blue:1)
    }
    private var expanded: Bool { model.selected == 1 }

    private func signal(_ code: Int32) {
        UISelectionFeedbackGenerator().selectionChanged()
        model.sink.action(code: code)
    }

    @ViewBuilder private func tool(_ index: Int, _ name: String, _ active: Bool, action: @escaping () -> Void) -> some View {
        let control = Button(action: action) {
            Image(systemName: name).font(.system(size:18, weight:.semibold))
                .frame(width:44, height:44).contentShape(Circle())
        }.buttonStyle(.plain)
            .accessibilityLabel(Text(model.labels[index]))
            .accessibilityIdentifier("zhin-tool-\(index)")
            .accessibilityAddTraits(active ? .isSelected : [])
        let tint: Color? = active ? accent.opacity(0.44) : nil
        if opaque {
            control.background(Color(uiColor: .secondarySystemBackground), in: Circle())
                .overlay(Circle().fill(tint ?? .clear).allowsHitTesting(false))
        } else if #available(iOS 26.0, *) {
            control.glassEffect((clear ? Glass.clear : Glass.regular).tint(tint).interactive(), in: .circle)
                .glassEffectID(index, in: glass)
        } else {
            control.background(.ultraThinMaterial, in: Circle())
                .background(tint ?? .clear, in: Circle()).overlay(Circle().stroke(.white.opacity(0.21)).allowsHitTesting(false))
        }
    }

    private var tools: some View {
        HStack(spacing:8) {
            if expanded {
                tool(0, "drop.fill", ocean) { ocean.toggle(); signal(-1) }
                tool(1, "circle.lefthalf.filled", clear) { clear.toggle(); signal(-1) }
            }
            tool(2, expanded ? "xmark" : "slider.horizontal.3", false) { signal(0) }
        }.frame(maxWidth:.infinity, alignment:.trailing)
    }

    private func tab(_ index: Int) -> some View {
        let current = index == model.selected
        return Button { signal(Int32(index)) } label: {
            VStack(spacing:2) {
                Image(systemName: ["house.fill","square.stack.fill","magnifyingglass"][index])
                    .font(.system(size:20, weight:.semibold)).frame(height:23)
                if index != 2 {
                    Text(model.labels[index]).font(.caption2.weight(.semibold)).lineLimit(1).minimumScaleFactor(0.72)
                }
            }
            .foregroundStyle(current ? accent : Color.primary)
            .frame(maxWidth:.infinity, maxHeight:.infinity)
            .background {
                if current {
                    Capsule().fill(accent.opacity(0.19)).matchedGeometryEffect(id:"selection", in: glass)
                }
            }.contentShape(Capsule())
        }.buttonStyle(.plain)
            .accessibilityLabel(Text(model.labels[index]))
            .accessibilityIdentifier("zhin-tab-\(index)")
            .accessibilityAddTraits(current ? .isSelected : [])
    }

    @ViewBuilder private func surface<Content: View>(@ViewBuilder _ content: () -> Content) -> some View {
        content().padding(4).modifier(ZhinCapsule())
    }

    private var dock: some View {
        HStack(spacing:9) {
            surface { HStack(spacing:0) { tab(0); tab(1) } }
            surface { tab(2) }.frame(width:60)
        }
    }

    private func shortcut(_ index: Int, symbol: String) -> some View {
        Button { signal(Int32(index)) } label: {
            HStack(spacing: 6) {
                Image(systemName: symbol).accessibilityHidden(true)
                Text(model.labels[index]).lineLimit(1).minimumScaleFactor(0.72)
            }
            .font(.subheadline.weight(.semibold))
            .frame(maxWidth: .infinity, minHeight: 44)
            .contentShape(Capsule())
        }.buttonStyle(.plain)
    }

    private var transport: some View {
        let flags = model.selected
        let guest = flags & 16 != 0
        return HStack(spacing: 0) {
            tool(0, "shuffle", flags & 2 != 0) { signal(0) }.disabled(guest)
            Spacer(minLength: 2)
            tool(1, "backward.end.fill", false) { signal(1) }.disabled(guest)
            Spacer(minLength: 2)
            Button { signal(2) } label: {
                Image(systemName: flags & 1 != 0 ? "pause.fill" : "play.fill")
                    .font(.system(size: 27, weight: .semibold))
                    .frame(maxWidth: .infinity, maxHeight: .infinity).contentShape(Circle())
            }.buttonStyle(.plain).accessibilityLabel(Text(model.labels[2]))
                .aspectRatio(1, contentMode: .fit).modifier(ZhinCapsule())
            Spacer(minLength: 2)
            tool(3, "forward.end.fill", false) { signal(3) }.disabled(guest)
            Spacer(minLength: 2)
            tool(4, flags & 4 != 0 ? "repeat.1" : "repeat", flags & 12 != 0) { signal(4) }.disabled(guest)
        }
    }

    @ViewBuilder
    private func player(_ surface: ZhinIslandState.PlayerSurface) -> some View {
        switch surface {
        case .transport:
            if #available(iOS 26.0, *), !opaque {
                GlassEffectContainer(spacing: 3) { transport }
            } else { transport }
        case .toggle:
            Button { signal(0) } label: {
                Image(systemName: model.selected == 1 ? "pause.fill" : "play.fill")
                    .font(.system(size: 27, weight: .semibold))
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
                    .contentShape(Circle())
            }.buttonStyle(.plain).accessibilityLabel(Text(model.labels[0]))
                .modifier(ZhinCapsule())
        case .shortcuts:
            HStack(spacing: 0) {
                shortcut(0, symbol: "music.note")
                ZhinRoutePicker(label: model.labels[1]).frame(width: 44, height: 44)
                shortcut(2, symbol: "list.bullet")
            }
            .padding(.horizontal, 7)
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .modifier(ZhinCapsule())
        }
    }

    var body: some View {
        Group {
            if let surface = model.surface {
                player(surface)
            } else if model.toolbar {
                if #available(iOS 26.0, *), !opaque {
                    GlassEffectContainer(spacing:18) { tools }
                } else { tools }
            } else {
                dock.frame(height:60)
            }
        }.padding(.horizontal, model.surface == nil ? 2 : 0)
            .environment(\.colorScheme, model.light ? .light : .dark)
            .animation(reduce ? nil : .spring(response:0.42, dampingFraction:0.79), value:model.selected)
    }
}

/// Put the native route picker in the same host as its glass. A separate Metal
/// cutout at this position exposed a square of UIWindow behind the transport.
private struct ZhinRoutePicker: UIViewRepresentable {
    let label: String

    func makeUIView(context: Context) -> AVRoutePickerView {
        let view = AVRoutePickerView()
        view.backgroundColor = .clear
        view.isOpaque = false
        view.prioritizesVideoDevices = false
        view.tintColor = .white
        view.activeTintColor = .systemCyan
        return view
    }

    func updateUIView(_ view: AVRoutePickerView, context: Context) {
        view.accessibilityLabel = label
    }
}

/// One material for tabs, mini player and transport. Render on top of the Metal page.
struct ZhinCapsule: ViewModifier {
    @AppStorage(ZhinGlassKeys.ocean) private var ocean = true
    @AppStorage(ZhinGlassKeys.clear) private var clear = false
    @Environment(\.accessibilityReduceTransparency) private var opaque

    @ViewBuilder func body(content: Content) -> some View {
        if opaque {
            content.background(Color(uiColor: .secondarySystemBackground), in: Capsule())
        } else if #available(iOS 26.0, *) {
            content.glassEffect((clear ? Glass.clear : Glass.regular).tint(ocean ? Color.blue.opacity(0.13) : nil), in: .capsule)
        } else {
            content.background(.ultraThinMaterial, in: Capsule())
                .overlay(Capsule().stroke(.white.opacity(0.23)).allowsHitTesting(false))
        }
    }
}
