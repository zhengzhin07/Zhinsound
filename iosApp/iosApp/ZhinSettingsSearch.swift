// Zhinsound • SPDX-License-Identifier: AGPL-3.0-or-later
import SwiftUI
import ComposeApp

struct ZhinSettingsSearch: View {
    let index: ZhinSettingsIndex
    let sink: ZhinSettingsSink
    let light: Bool
    @State var query: String
    @Environment(\.accessibilityReduceTransparency) private var opaque
    @AppStorage(ZhinGlassKeys.ocean) private var ocean = true
    @AppStorage(ZhinGlassKeys.clear) private var clear = false

    init(index: ZhinSettingsIndex, sink: ZhinSettingsSink, light: Bool, query: String) {
        self.index = index
        self.sink = sink
        self.light = light
        #if DEBUG && targetEnvironment(simulator)
        if UserDefaults.standard.string(forKey: "ZhinReview") == "playback",
           index.groups.indices.contains(3) {
            _query = State(initialValue: index.groups[3])
            return
        }
        #endif
        _query = State(initialValue: query)
    }

    private var search: some View {
        Group {
            if #available(iOS 17.0, *) {
                GlassSearchBar(text: $query, prompt: index.prompt, cancelTitle: index.cancel,
                               clearTitle: index.clear,
                               material: clear ? .clear : (ocean ? .tinted(.blue.opacity(0.55)) : .frosted))
            } else {
                HStack {
                    Image(systemName: "magnifyingglass").accessibilityHidden(true)
                    TextField(index.prompt, text: $query).textFieldStyle(.plain)
                    if !query.isEmpty {
                        Button { query = "" } label: { Image(systemName: "xmark.circle.fill") }
                            .accessibilityLabel(Text(index.clear))
                    }
                }.padding(.horizontal,14).frame(height:44)
                    .background {
                        if opaque { Capsule().fill(Color(uiColor:.secondarySystemBackground)) }
                        else { Capsule().fill(.ultraThinMaterial) }
                    }
            }
        }
    }

    private func chip(_ name: String) -> some View {
        let selected = query == name
        return Button {
            query = selected ? "" : name
        } label: {
            let label = Text(name).font(.subheadline.weight(.semibold)).lineLimit(1)
                .padding(.horizontal, 14).frame(height: 36)
                .foregroundStyle(selected ? Color.white : Color.primary)
            if selected {
                label.background(Color(red:0.02, green:0.36, blue:0.70), in: Capsule())
            } else if #available(iOS 17.0, *) {
                label.glassSurface(clear ? .clear : .frosted, in: .capsule, interactive: true)
            } else {
                label.modifier(ZhinCapsule())
            }
        }.buttonStyle(.plain)
            .accessibilityAddTraits(selected ? .isSelected : [])
    }

    var body: some View {
        VStack(spacing: 4) {
            search
            ScrollView(.horizontal, showsIndicators: false) {
                LazyHStack(spacing: 8) {
                    // The first row already opens Add plugin. Keep it searchable, skip its duplicate chip.
                    ForEach(index.groups.dropFirst(), id: \.self) { name in chip(name) }
                }.padding(.horizontal, 2)
            }.frame(height: 46)
        }
        .padding(.horizontal,2)
        .environment(\.colorScheme, light ? .light : .dark)
        .onAppear { submit(query) }
        .onChange(of: query) { value in submit(value) }
    }

    private func submit(_ value: String) {
        sink.filter(query: value, mask: index.mask(value))
    }
}
