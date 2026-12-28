// SPDX-License-Identifier: AGPL-3.0-or-later
import SwiftUI

struct Feed: View {
    @EnvironmentObject var deck: Deck
    @State private var page = 0
    @Environment(\.accessibilityReduceMotion) var reduce
    var body: some View {
        ScrollView {
            VStack(alignment:.leading,spacing:0) {
                HStack(spacing:9) {
                    Image(uiImage:UIImage(named:"zhin-logo") ?? UIImage()).resizable().frame(width:37,height:37).clipShape(RoundedRectangle(cornerRadius:11))
                    Text("Zhinsound").font(.system(size:25,weight:.bold)).tracking(-0.9).minimumScaleFactor(0.72).lineLimit(1)
                    Spacer(minLength:0)
                    Tools()
                }.padding(.horizontal,16).padding(.top,8).padding(.bottom,18)
                TabView(selection:$page) {
                    ForEach(deck.tracks) { song in
                        ZStack(alignment:.bottomLeading) {
                            Cover(track:song).onTapGesture { deck.switchTo(song.id, start:false); deck.presented = true }
                            LinearGradient(colors:[.clear,.black.opacity(0.07),.black.opacity(0.94)],
                                           startPoint:.top,endPoint:.bottom).allowsHitTesting(false)
                            HStack(alignment:.bottom) {
                                VStack(alignment:.leading,spacing:5) {
                                    Label("TIÊU ĐIỂM", systemImage:"waveform").font(.caption2.bold()).tracking(1.5)
                                    Text(song.title).font(.system(size:34,weight:.bold)).lineLimit(1).minimumScaleFactor(0.57)
                                    Text(song.place).foregroundStyle(.white.opacity(0.82)).font(.subheadline)
                                }
                                Spacer(minLength:4)
                                let playing = deck.index == song.id && deck.playing
                                IconButton(name:playing ? "pause.fill":"play.fill", label:playing ? "Tạm dừng":"Phát " + song.title, size:22) {
                                    deck.toggle(song.id)
                                }.accessibilityIdentifier("hero-\(song.id)").padding(6).lens(deck.clear,deck.tinted ? song.color.opacity(0.6):nil)
                            }.padding(20)
                        }
                        .clipShape(RoundedRectangle(cornerRadius:29))
                        .overlay(RoundedRectangle(cornerRadius:29).stroke(.white.opacity(0.22)).allowsHitTesting(false))
                        .padding(.horizontal,16).tag(song.id)
                    }
                }.tabViewStyle(.page(indexDisplayMode:.never)).frame(height:min(335,UIScreen.main.bounds.width * 0.75))
                HStack(spacing:5) {
                    ForEach(deck.tracks) { t in
                        Capsule().fill(page == t.id ? Color.white : .white.opacity(0.28))
                            .frame(width:page == t.id ? 19:5,height:5)
                    }
                }.frame(maxWidth:.infinity).padding(.top,13).animation(reduce ? nil:.spring(),value:page)
                heading("Đổi không gian")
                ScrollView(.horizontal, showsIndicators:false) {
                    HStack(spacing:14) {
                        ForEach(deck.tracks.filter { $0.id != page }) { song in
                            Button { deck.toggle(song.id) } label: {
                                VStack(alignment:.leading,spacing:5) {
                                    Cover(track:song).frame(width:146,height:146).clipShape(RoundedRectangle(cornerRadius:17))
                                        .padding(.bottom,4)
                                    Text(song.title).font(.subheadline.bold()).lineLimit(1)
                                    Text(song.place).font(.caption).foregroundStyle(.secondary)
                                }.frame(width:146,alignment:.leading)
                            }.buttonStyle(.plain)
                        }
                    }.padding(.horizontal,16)
                }
                heading("Tất cả âm thanh")
                TrackList(songs:deck.tracks)
            }.padding(.bottom,28)
        }
        .background {
            ZStack {
                Color.black
                if deck.tinted {
                    LinearGradient(colors:[deck.tracks[page].color.opacity(0.47), Color(red:0.03,green:0.06,blue:0.11),.black],startPoint:.top,endPoint:.bottom)
                }
            }.ignoresSafeArea().animation(reduce ? nil:.easeInOut(duration:0.45),value:page)
        }
    }
    func heading(_ title:String) -> some View {
        Text(title).font(.title2.bold()).padding(.horizontal,16).padding(.top,23).padding(.bottom,13).accessibilityAddTraits(.isHeader)
    }
}

struct TrackList: View {
    @EnvironmentObject var deck: Deck
    let songs: [SceneSound]
    var body: some View {
        ForEach(songs) { song in
            HStack(spacing:4) {
                Button { deck.toggle(song.id) } label: {
                    HStack(spacing:13) {
                        Cover(track:song).frame(width:56,height:56).clipShape(RoundedRectangle(cornerRadius:12))
                        VStack(alignment:.leading,spacing:5) {
                            Text(song.title).font(.body.weight(.semibold)).lineLimit(1)
                                .foregroundStyle(deck.index == song.id ? deck.accent:.white)
                            Text(song.place).font(.subheadline).foregroundStyle(.secondary)
                        }
                        Spacer()
                        if deck.index == song.id { Image(systemName:deck.playing ? "waveform":"play.fill").foregroundStyle(deck.accent) }
                    }.contentShape(Rectangle())
                }.buttonStyle(.plain)
                let saved = deck.saved.contains(song.id)
                IconButton(name:saved ? "heart.fill":"heart",label:saved ? "Bỏ yêu thích":"Yêu thích") { deck.toggleSave(song.id) }
                    .foregroundStyle(saved ? deck.accent:.white.opacity(0.6))
            }.padding(.horizontal,16).padding(.vertical,7)
        }
    }
}

struct CollectionPage: View {
    @EnvironmentObject var deck: Deck
    var query: String? = nil
    var hits: [SceneSound] {
        if let query {
            return deck.tracks.filter { query.isEmpty || ($0.title + " " + $0.place).range(of:query,options:[.diacriticInsensitive,.caseInsensitive]) != nil }
        }
        return deck.tracks.filter { deck.saved.contains($0.id) }
    }
    var body: some View {
        ScrollView {
            VStack(alignment:.leading,spacing:0) {
                if query == nil {
                    Text("Thư viện").font(.largeTitle.bold()).padding()
                    Label("Đã yêu thích",systemImage:"heart.fill").foregroundStyle(deck.accent).padding()
                }
                TrackList(songs:hits)
                if hits.isEmpty {
                    ContentUnavailableView(query == nil ? "Chạm trái tim để lưu":"Không tìm thấy",systemImage:query == nil ? "heart":"magnifyingglass")
                }
            }.padding(.bottom,32)
        }.frame(maxWidth:.infinity).background(LinearGradient(colors:[.blue.opacity(0.2),.black],startPoint:.top,endPoint:.bottom).ignoresSafeArea())
    }
}
