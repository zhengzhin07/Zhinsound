#if ZHINSOUND_ONLINE
import SwiftUI
import UIKit
import WebKit
import ZhinsoundCore

struct CatalogScreen: View {
    let showsSearch: Bool
    @Binding var editing: Bool
    let openJellyfin: () -> Void
    let preparePlayback: () -> Void

    @Environment(\.openURL) private var openURL
    @Environment(\.musicPalette) private var palette
    @FocusState private var searching: Bool
    @State private var query = ""
    @State private var showSoundCloud = false

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: MusicLayout.section) {
                ScreenHeading(title: showsSearch ? "Tìm bài hát" : "Nguồn nhạc",
                              subtitle: showsSearch ? "Chọn dịch vụ bạn muốn tìm" : "Chọn nguồn để nghe trực tuyến")

                if showsSearch {
                    TextField("Tên bài hát hoặc nghệ sĩ", text: $query)
                        .focused($searching)
                        .submitLabel(.done)
                        .onSubmit { searching = false }
                        .padding(13)
                        .studioGlass(14)
                        .accessibilityIdentifier("search-query")
                }

                VStack(spacing: 8) {
                    ForEach(CatalogService.allCases) { source in
                        Button {
                            choose(source)
                        } label: {
                            CollectionRow(title: source.name, subtitle: subtitle(for: source), symbol: icon(for: source))
                        }
                        .buttonStyle(PressFeedback())
                        .accessibilityIdentifier("catalog-\(source.rawValue)")
                    }
                    Button {
                        searching = false
                        openJellyfin()
                    } label: {
                        CollectionRow(title: "Jellyfin", subtitle: "Nghe từ thư viện trên máy chủ của bạn",
                                      symbol: "dot.radiowaves.left.and.right")
                    }
                    .buttonStyle(PressFeedback())
                    .accessibilityIdentifier(showsSearch ? "search-provider" : "home-provider")
                }
                .padding(14)
                .studioGlass(18)
            }
            .frame(maxWidth: 550)
            .padding(MusicLayout.inset)
            .frame(maxWidth: .infinity)
        }
        .scrollDismissesKeyboard(.interactively)
        .onChange(of: searching) { _, value in editing = value }
        .onDisappear { editing = false }
        .sheet(isPresented: $showSoundCloud) {
            SoundCloudScreen(search: query, preparePlayback: preparePlayback)
                .environment(\.musicPalette, palette)
                .tint(palette.tint)
        }
    }

    private func choose(_ source: CatalogService) {
        searching = false
        if source == .soundCloud {
            showSoundCloud = true
        } else if let url = source.browseURL(query: query) {
            openURL(url)
        }
    }

    private func subtitle(for source: CatalogService) -> String {
        switch source {
        case .soundCloud: "Phát liên kết bài hát công khai"
        case .spotify: "Mở Spotify để nghe"
        case .youTubeMusic: "Mở YouTube Music để nghe"
        }
    }

    private func icon(for source: CatalogService) -> String {
        switch source {
        case .soundCloud: "cloud"
        case .spotify: "waveform"
        case .youTubeMusic: "play.rectangle"
        }
    }
}

private struct SoundCloudScreen: View {
    let search: String
    let preparePlayback: () -> Void

    @Environment(\.dismiss) private var dismiss
    @Environment(\.openURL) private var openURL
    @Environment(\.musicPalette) private var palette
    @FocusState private var editing: Bool
    @State private var trackLink = ""
    @State private var playbackURL: URL?
    @State private var invalidLink = false

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    if let searchURL = CatalogService.soundCloud.browseURL(query: search) {
                        Button {
                            openURL(searchURL)
                        } label: {
                            CollectionRow(title: "Tìm trên SoundCloud", subtitle: "Mở trang chính thức",
                                          symbol: "magnifyingglass")
                        }
                        .buttonStyle(PressFeedback())
                    }
                    TextField("Dán liên kết bài hát hoặc playlist", text: $trackLink)
                        .focused($editing)
                        .textContentType(.URL)
                        .keyboardType(.URL)
                        .textInputAutocapitalization(.never)
                        .autocorrectionDisabled()
                        .padding(13)
                        .studioGlass(14)
                        .accessibilityIdentifier("soundcloud-link")
                    Button("Mở trình phát", action: loadTrack)
                        .buttonStyle(.borderedProminent)
                        .disabled(trackLink.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty)
                        .accessibilityIdentifier("soundcloud-play")

                    if let playbackURL {
                        SoundCloudWidget(url: playbackURL)
                            .id(playbackURL)
                            .frame(height: 330)
                            .clipShape(RoundedRectangle(cornerRadius: 16))
                            .accessibilityIdentifier("soundcloud-widget")
                        Text("Giữ màn hình này mở trong khi nghe trên SoundCloud.")
                            .font(.caption)
                            .foregroundStyle(palette.muted)
                    }
                }
                .padding(MusicLayout.inset)
            }
            .scrollDismissesKeyboard(.interactively)
            .background { StudioBackdrop() }
            .navigationTitle("SoundCloud")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) { Button("Xong") { dismiss() } }
            }
            .alert("Liên kết SoundCloud", isPresented: $invalidLink) {
                Button("Đóng", role: .cancel) {}
            } message: {
                Text("Dán liên kết công khai dạng soundcloud.com/nghe-si/bai-hat hoặc soundcloud.com/nghe-si/sets/playlist.")
            }
        }
    }

    private func loadTrack() {
        guard let url = CatalogService.soundCloudPlayerURL(trackLink: trackLink) else {
            invalidLink = true
            return
        }
        editing = false
        preparePlayback()
        playbackURL = url
    }
}

private struct SoundCloudWidget: UIViewRepresentable {
    let url: URL

    func makeCoordinator() -> Coordinator { Coordinator() }

    func makeUIView(context: Context) -> WKWebView {
        let config = WKWebViewConfiguration()
        config.allowsInlineMediaPlayback = true
        config.mediaTypesRequiringUserActionForPlayback = .all
        let view = WKWebView(frame: .zero, configuration: config)
        view.navigationDelegate = context.coordinator
        view.load(URLRequest(url: url))
        return view
    }

    func updateUIView(_ view: WKWebView, context: Context) {}

    static func dismantleUIView(_ view: WKWebView, coordinator: Coordinator) {
        view.navigationDelegate = nil
        view.stopLoading()
        view.loadHTMLString("", baseURL: nil)
    }

    final class Coordinator: NSObject, WKNavigationDelegate {
        func webView(_ webView: WKWebView, decidePolicyFor action: WKNavigationAction,
                     decisionHandler: @escaping (WKNavigationActionPolicy) -> Void) {
            if action.targetFrame?.isMainFrame == false {
                decisionHandler(.allow)
                return
            }
            guard let target = action.request.url, target.scheme == "https" else {
                decisionHandler(.cancel)
                return
            }
            if action.targetFrame != nil && target.host == "w.soundcloud.com" {
                decisionHandler(.allow)
                return
            }
            if action.navigationType == .linkActivated,
               let host = target.host,
               ["soundcloud.com", "www.soundcloud.com", "m.soundcloud.com", "on.soundcloud.com"].contains(host) {
                UIApplication.shared.open(target)
            }
            decisionHandler(.cancel)
        }
    }
}
#endif
