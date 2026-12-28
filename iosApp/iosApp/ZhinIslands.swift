// Zhinsound • SPDX-License-Identifier: AGPL-3.0-or-later
import SwiftUI
import UIKit
import ComposeApp

enum ZhinGlassKeys {
    static let ocean = "zhin.glass.tinted"
    static let clear = "zhin.glass.clear"
}

final class ZhinIslandState: ObservableObject {
    let toolbar: Bool
    let sink: ZhinActionSink
    @Published var light = false
    @Published var selected = -1
    @Published var labels = ["", "", ""]

    init(toolbar: Bool, sink: ZhinActionSink) {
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

    var body: some View {
        Group {
            if model.toolbar {
                if #available(iOS 26.0, *), !opaque {
                    GlassEffectContainer(spacing:18) { tools }
                } else { tools }
            } else {
                dock.frame(height:60)
            }
        }.padding(.horizontal,2)
            .environment(\.colorScheme, model.light ? .light : .dark)
            .animation(reduce ? nil : .spring(response:0.42, dampingFraction:0.79), value:model.selected)
    }
}

/// One material for both the tab bar and mini player. Render on top of the Metal page.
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
