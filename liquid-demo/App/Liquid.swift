// SPDX-License-Identifier: AGPL-3.0-or-later
import SwiftUI
import AVFoundation

@main
struct LiquidApp: App {
    @StateObject private var deck = Deck()
    var body: some Scene {
        WindowGroup {
            Root().environmentObject(deck).preferredColorScheme(.dark)
        }
    }
}

struct Root: View {
    @EnvironmentObject private var deck: Deck
    @State private var selection = 0
    @State private var query = ""
    private let beat = Timer.publish(every: 0.15, on: .main, in: .common).autoconnect()
    var body: some View {
        Group {
            if #available(iOS 26.0, *) {
                TabView(selection: $selection) {
                    Tab("Trang chủ", systemImage:"house.fill", value: 0) { Feed() }
                    Tab("Thư viện", systemImage:"square.stack.fill", value: 1) { CollectionPage() }
                    Tab("Tìm kiếm", systemImage:"magnifyingglass", value: 2, role: .search) { search }
                }
                .tabViewBottomAccessory { Accessory() }
                .tabBarMinimizeBehavior(.onScrollDown)
            } else {
                TabView(selection: $selection) {
                    Feed().safeAreaInset(edge:.bottom) { oldMini }.tabItem { Label("Trang chủ",systemImage:"house.fill") }.tag(0)
                    CollectionPage().safeAreaInset(edge:.bottom) { oldMini }.tabItem { Label("Thư viện",systemImage:"square.stack.fill") }.tag(1)
                    search.safeAreaInset(edge:.bottom) { oldMini }.tabItem { Label("Tìm kiếm",systemImage:"magnifyingglass") }.tag(2)
                }
            }
        }
        .tint(deck.accent)
        .sheet(isPresented:$deck.presented) {
            Player().presentationDragIndicator(.visible)
        }
        .sensoryFeedback(.selection, trigger: selection)
        .sensoryFeedback(.selection, trigger: deck.index)
        .sensoryFeedback(.selection, trigger: deck.saved)
        .onReceive(beat) { _ in deck.tick() }
        .onReceive(NotificationCenter.default.publisher(for: AVAudioSession.interruptionNotification)) { _ in deck.interrupt() }
        .onAppear {
            #if DEBUG
            let flags = ProcessInfo.processInfo.arguments
            if flags.contains("-ReviewPlayer") { deck.presented = true }
            if flags.contains("-ReviewSaved") { selection = 1 }
            if flags.contains("-ReviewSearch") { selection = 2; query = "Mưa" }
            #endif
        }
        .alert("Âm thanh", isPresented: Binding(get: { deck.problem != nil }, set: { if !$0 { deck.problem = nil } })) {
            Button("Đóng") { deck.problem = nil }
        } message: { Text(deck.problem ?? "") }
    }
    var search: some View {
        NavigationStack {
            CollectionPage(query: query).navigationTitle("Tìm kiếm").searchable(text:$query, prompt:"Tên âm thanh hoặc địa điểm")
        }
    }
    var oldMini: some View {
        Mini(compact:false).padding(6).background(.ultraThinMaterial,in:Capsule()).padding(8)
    }
}

@available(iOS 26.0, *)
struct Accessory: View {
    @Environment(\.tabViewBottomAccessoryPlacement) private var placement
    var body: some View { Mini(compact: placement == .inline) }
}

struct Mini: View {
    @EnvironmentObject var deck: Deck
    let compact: Bool
    var body: some View {
        HStack(spacing:0) {
            Button { deck.presented = true } label: {
                HStack(spacing:10) {
                    Cover(track:deck.track).frame(width:35,height:35).clipShape(Circle())
                        .overlay(Circle().trim(from:0,to:deck.position/deck.duration)
                            .stroke(deck.accent, lineWidth:2).rotationEffect(.degrees(-90)))
                    VStack(alignment:.leading,spacing:1) {
                        Text(deck.track.title).font(.subheadline.bold())
                        if !compact { Text(deck.track.place).font(.caption).foregroundStyle(.secondary) }
                    }.lineLimit(1)
                    Spacer(minLength:0)
                }.frame(maxWidth:.infinity,minHeight:44).contentShape(Rectangle())
            }.accessibilityHint("Mở trình phát").accessibilityIdentifier("mini-song")
            IconButton(name:deck.playing ? "pause.fill":"play.fill", label:deck.playing ? "Tạm dừng":"Phát") { deck.toggle(deck.index) }
            if !compact { IconButton(name:"forward.fill",label:"Bài tiếp") { deck.step(1) } }
        }
        .buttonStyle(.plain).foregroundStyle(.white).padding(.horizontal,compact ? 5:12)
        .simultaneousGesture(DragGesture(minimumDistance:18).onEnded { g in
            if g.translation.height < -24 { deck.presented = true }
            else if abs(g.translation.width) > 45 { deck.step(g.translation.width < 0 ? 1 : -1) }
        })
    }
}

struct IconButton: View {
    let name: String
    let label: String
    var size: CGFloat = 18
    let action: () -> Void
    var body: some View {
        Button(action:action) {
            Image(systemName:name).font(.system(size:size,weight:.semibold))
                .frame(minWidth:44,minHeight:44).contentShape(Rectangle())
        }.buttonStyle(.plain).accessibilityLabel(Text(label))
    }
}

struct Cover: View {
    let track: SceneSound
    var body: some View {
        GeometryReader { g in
            Image(uiImage:track.cover).resizable().scaledToFill()
                .frame(width:g.size.width,height:g.size.height).clipped()
        }
    }
}

extension View {
    @ViewBuilder func lens(_ clear: Bool, _ tint: Color? = nil) -> some View {
        if #available(iOS 26.0, *) {
            self.glassEffect((clear ? Glass.clear : Glass.regular).tint(tint).interactive(), in: .circle)
        } else {
            self.background(.ultraThinMaterial,in:Circle())
                .background(tint ?? .clear, in:Circle()).overlay(Circle().stroke(.white.opacity(0.25)))
        }
    }
}

struct Tools: View {
    @EnvironmentObject var deck: Deck
    @Environment(\.accessibilityReduceMotion) var reduce
    @Namespace private var ns
    @State var expanded = ProcessInfo.processInfo.arguments.contains("-ReviewTools")
    @ViewBuilder func item(_ symbol:String, _ title:String, _ key:String, _ highlight:Bool, _ action:@escaping () -> Void) -> some View {
        let view = IconButton(name:symbol, label:title, action:action)
            .lens(deck.clear, highlight ? deck.accent.opacity(0.5) : nil)
        if #available(iOS 26.0, *) { view.glassEffectID(key, in:ns) } else { view }
    }
    var group: some View {
        HStack(spacing:8) {
            if expanded {
                item("drop.fill","Đổi màu kính","color",deck.tinted) { deck.tinted.toggle() }
                item("circle.lefthalf.filled","Đổi độ trong của kính","clarity",deck.clear) { deck.clear.toggle() }
            }
            item(expanded ? "xmark":"slider.horizontal.3",expanded ? "Đóng tùy chỉnh":"Tùy chỉnh kính","more",false) {
                withAnimation(reduce ? nil:.spring(response:0.42, dampingFraction:0.77)) { expanded.toggle() }
            }
        }
    }
    var body: some View {
        Group {
            if #available(iOS 26.0, *) { GlassEffectContainer(spacing:18) { group } }
            else { group }
        }
        .sensoryFeedback(.selection,trigger:expanded)
        .sensoryFeedback(.selection,trigger:deck.clear)
        .sensoryFeedback(.selection,trigger:deck.tinted)
    }
}
