// SPDX-License-Identifier: AGPL-3.0-or-later
import SwiftUI

struct Player: View {
    @EnvironmentObject var deck: Deck
    @Environment(\.accessibilityReduceMotion) private var reduce
    @Environment(\.accessibilityReduceTransparency) private var opaque
    @State private var seek: Double?
    var body: some View {
        GeometryReader { g in
            let side = min(g.size.width - 46, max(165, g.size.height - 380))
            let saved = deck.saved.contains(deck.index)
            ScrollView(showsIndicators:false) {
                VStack(spacing:0) {
                    HStack {
                        IconButton(name:"chevron.down",label:"Thu nhỏ") { deck.presented = false }.lens(deck.clear)
                        Spacer()
                        Text("ĐANG PHÁT").font(.caption2.bold()).tracking(1.6)
                        Spacer()
                        IconButton(name:saved ? "heart.fill":"heart",label:saved ? "Bỏ yêu thích":"Yêu thích") {
                            deck.toggleSave(deck.index)
                        }.foregroundStyle(saved ? deck.accent:.white).lens(deck.clear)
                    }.padding(.top,26)
                    Cover(track:deck.track).frame(width:side,height:side).clipShape(RoundedRectangle(cornerRadius:25))
                        .shadow(color:.black.opacity(0.3),radius:18,y:12)
                        .scaleEffect(deck.playing || reduce ? 1:0.91)
                        .animation(reduce ? nil:.spring(response:0.45,dampingFraction:0.76),value:deck.playing)
                        .id(deck.index).transition(.opacity)
                        .gesture(DragGesture(minimumDistance:24).onEnded { gesture in
                            let d = gesture.translation
                            if abs(d.width) > max(42,abs(d.height)) { deck.step(d.width < 0 ? 1 : -1) }
                            else if d.height > 86 { deck.presented = false }
                        }).padding(.vertical,21)
                    Text(deck.track.title).font(.title.bold()).lineLimit(1).minimumScaleFactor(0.7)
                    Text(deck.track.place).font(.headline).foregroundStyle(.secondary).padding(.top,4)
                    Slider(value:Binding(get:{ seek ?? deck.position },set:{ seek = $0 }),in:0...max(1,deck.duration), onEditingChanged: { active in
                        if !active, let value = seek { deck.seek(value); seek = nil }
                    }).accessibilityLabel("Tua âm thanh").padding(.top,18)
                    HStack {
                        Text(time(seek ?? deck.position))
                        Spacer()
                        Text(time(deck.duration))
                    }.monospacedDigit().font(.caption).foregroundStyle(.secondary)
                    HStack(spacing:1) {
                        IconButton(name:"shuffle",label:"Trộn") { deck.shuffle.toggle() }.foregroundStyle(deck.shuffle ? deck.accent:.secondaryColor)
                        Spacer(minLength:1)
                        IconButton(name:"backward.fill",label:"Trước",size:24) { deck.step(-1) }
                        Spacer(minLength:3)
                        IconButton(name:deck.playing ? "pause.fill":"play.fill",label:deck.playing ? "Tạm dừng":"Phát",size:28) {
                            deck.toggle(deck.index)
                        }.accessibilityIdentifier("player-play").padding(13).lens(deck.clear,deck.tinted ? deck.track.color.opacity(0.6):nil)
                        Spacer(minLength:3)
                        IconButton(name:"forward.fill",label:"Tiếp",size:24) { deck.step(1) }
                        Spacer(minLength:1)
                        IconButton(name:deck.repeatOne ? "repeat.1":"repeat",label:"Lặp bản hiện tại") { deck.repeatOne.toggle() }
                            .foregroundStyle(deck.repeatOne ? deck.accent:.secondaryColor)
                    }.padding(.vertical,20)
                }.padding(.horizontal,22).frame(minHeight:g.size.height,alignment:.top)
            }
        }
        .background {
            ZStack {
                Color.black
                if !opaque {
                    Cover(track:deck.track).scaleEffect(1.25).blur(radius:44).opacity(0.68)
                    LinearGradient(colors:[.black.opacity(0.12),.black.opacity(0.75)],startPoint:.top,endPoint:.bottom)
                }
            }.ignoresSafeArea()
        }
    }
    func time(_ x: Double) -> String { String(format:"%d:%02d", Int(x)/60, Int(x)%60) }
}

private extension Color {
    static let secondaryColor = Color.white.opacity(0.76)
}
