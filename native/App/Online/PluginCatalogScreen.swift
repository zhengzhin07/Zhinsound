#if ZHINSOUND_ONLINE
import ComposeApp
import CryptoKit
import SwiftUI
import UIKit
import ZhinsoundCore

struct BundledCatalogPlugin {
    let service: CatalogService
    let resource: String
    let repository: String
    let sha256: String

    init?(service: CatalogService) {
        self.service = service
        switch service {
        case .spotify:
            resource = "Spotify"
            repository = "https://github.com/sonic-liberation/spotube-plugin-spotify"
            sha256 = "5d83f273d425b18288c9d0bad37f1c4b357182a8f8625a71f161942cb211082e"
        case .youTubeMusic:
            resource = "YouTubeMusic"
            repository = "https://github.com/piper-plumber/spotube-plugin-youtube-music"
            sha256 = "8f13d727a048be4fafb350026414a889e70cc7325ff5618d8a5dbd25296faf3"
        case .soundCloud:
            return nil
        }
    }

    func verifiedPackage() throws -> String {
        guard let url = Bundle.main.url(forResource: resource, withExtension: "smplug") else {
            throw CatalogPluginError(message: "Thiếu plugin \(service.name) trong IPA.")
        }
        let data = try Data(contentsOf: url, options: .mappedIfSafe)
        let digest = SHA256.hash(data: data).map { String(format: "%02x", $0) }.joined()
        guard digest == sha256 else {
            throw CatalogPluginError(message: "Plugin \(service.name) khác bản đã xác minh.")
        }
        return data.base64EncodedString()
    }
}

private struct CatalogPluginError: LocalizedError {
    let message: String
    var errorDescription: String? { message }
}

@MainActor
struct PluginCatalogScreen: View {
    let plugin: BundledCatalogPlugin

    @Environment(\.dismiss) private var dismiss
    @Environment(\.musicPalette) private var palette
    @FocusState private var editing: Bool
    @State private var query: String
    @State private var provider: ZhinsoundProviderInfo?
    @State private var review: ZhinsoundProviderPackage?
    @State private var login: LoginPage?
    @State private var task: Task<Void, Never>?
    @State private var bridge = ZhinsoundProviderBridge()
    @State private var results: [ZhinsoundProviderTrack]?
    @State private var error: String?

    init(plugin: BundledCatalogPlugin, query: String) {
        self.plugin = plugin
        _query = State(initialValue: query)
    }

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: MusicLayout.section) {
                    directLink
                    if let provider {
                        if provider.requiresLogin { account(provider) }
                        if !provider.requiresLogin || provider.isSignedIn { search }
                    } else {
                        Text("Bật plugin để xem kết quả tìm bài ngay trong Zhinsound.")
                            .foregroundStyle(palette.muted)
                        Button("Xem quyền plugin", action: reviewPackage)
                            .buttonStyle(.borderedProminent)
                            .accessibilityIdentifier("catalog-plugin-review")
                    }
                    if task != nil {
                        ProgressView()
                            .accessibilityLabel("Đang xử lý danh mục")
                    }
                    if let error {
                        Text(error)
                            .font(.footnote)
                            .foregroundStyle(palette.muted)
                            .accessibilityIdentifier("catalog-plugin-error")
                    }
                }
                .disabled(task != nil)
                .frame(maxWidth: 550)
                .padding(MusicLayout.inset)
                .frame(maxWidth: .infinity)
            }
            .scrollDismissesKeyboard(.interactively)
            .background { StudioBackdrop() }
            .navigationTitle(plugin.service.name)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button("Xong") { dismiss() }.disabled(task != nil)
                }
            }
        }
        .interactiveDismissDisabled(task != nil)
        .sheet(isPresented: showReview) {
            if let review { permissionReview(review) }
        }
        .sheet(item: $login) { page in
            NavigationStack {
                CatalogLoginView(bridge: bridge, session: page.id)
                    .navigationTitle("Đăng nhập \(plugin.service.name)")
                    .navigationBarTitleDisplayMode(.inline)
                    .toolbar {
                        ToolbarItem(placement: .cancellationAction) {
                            Button("Đóng") { bridge.closeLoginPage(session: page.id) }
                        }
                    }
            }
            .interactiveDismissDisabled()
        }
        .task {
            run {
                provider = try await bridge.selectProvider(repository: plugin.repository)
                if let provider, !trimmedQuery.isEmpty, !provider.requiresLogin || provider.isSignedIn {
                    try await loadResults()
                }
            }
            while !Task.isCancelled {
                let id = bridge.activeLoginPage()
                let page = id == 0 ? nil : LoginPage(id: id)
                if login?.id != page?.id { login = page }
                do { try await Task.sleep(for: .milliseconds(200)) }
                catch { break }
            }
        }
        .onDisappear {
            task?.cancel()
            if let login { bridge.closeLoginPage(session: login.id) }
            bridge.cancelInstall()
        }
    }

    @ViewBuilder private var directLink: some View {
        if let url = plugin.service.browseURL(query: query) {
            Link(destination: url) {
                Label("Mở trong \(plugin.service.name)", systemImage: "arrow.up.right.square")
            }
            .buttonStyle(.bordered)
            .accessibilityIdentifier("catalog-plugin-official-link")
        }
    }

    private func account(_ provider: ZhinsoundProviderInfo) -> some View {
        Button(provider.isSignedIn ? "Đăng xuất" : "Đăng nhập để tìm trong danh mục") {
            run {
                if provider.isSignedIn {
                    self.provider = try await bridge.signOut()
                    results = nil
                } else {
                    self.provider = try await bridge.signIn()
                    if !trimmedQuery.isEmpty { try await loadResults() }
                }
            }
        }
        .buttonStyle(.borderedProminent)
        .accessibilityIdentifier("catalog-plugin-account")
    }

    private var search: some View {
        VStack(alignment: .leading, spacing: 12) {
            TextField("Tên bài hát hoặc nghệ sĩ", text: $query)
                .focused($editing)
                .submitLabel(.search)
                .onSubmit(find)
                .padding(13)
                .studioGlass(14)
                .accessibilityIdentifier("catalog-plugin-query")
            Button("Tìm bài", action: find)
                .buttonStyle(.borderedProminent)
                .disabled(trimmedQuery.isEmpty)

            if let results {
                if results.isEmpty {
                    Text("Không tìm thấy bài hát.").foregroundStyle(palette.muted)
                }
                LazyVStack(spacing: 8) {
                    ForEach(results, id: \.id) { item in
                        if let url = plugin.service.trackURL(id: item.id) {
                            Link(destination: url) {
                                CollectionRow(title: item.title, subtitle: item.artist,
                                              symbol: "arrow.up.right.square")
                            }
                            .buttonStyle(PressFeedback())
                        }
                    }
                }
            }
        }
    }

    private var showReview: Binding<Bool> {
        Binding(get: { review != nil }, set: { isPresented in
            if !isPresented, review != nil { cancelReview() }
        })
    }

    private func permissionReview(_ package: ZhinsoundProviderPackage) -> some View {
        NavigationStack {
            List {
                Section("Plugin danh mục") {
                    Text(package.name).font(.headline)
                    Text("\(package.author) · \(package.version)")
                    Text("Phát bài trong ứng dụng chính thức.")
                }
                Section("Quyền truy cập") {
                    ForEach(package.permissions, id: \.self) { Text($0) }
                    if !package.cookieDomains.isEmpty {
                        Text("Plugin có thể đọc cookie trong phiên đăng nhập của các tên miền sau.")
                        ForEach(package.cookieDomains, id: \.self) { Text($0) }
                    }
                }
            }
            .navigationTitle("Quyền plugin")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button("Hủy", action: cancelReview) }
                ToolbarItem(placement: .confirmationAction) {
                    Button("Bật") {
                        review = nil
                        run {
                            provider = try await bridge.install()
                            if let provider, !trimmedQuery.isEmpty, !provider.requiresLogin || provider.isSignedIn {
                                try await loadResults()
                            }
                        }
                    }
                    .accessibilityIdentifier("catalog-plugin-enable")
                }
            }
        }
    }

    private var trimmedQuery: String { query.trimmingCharacters(in: .whitespacesAndNewlines) }

    private func reviewPackage() {
        run {
            let bytes = try plugin.verifiedPackage()
            review = try await bridge.reviewPackage(base64: bytes)
        }
    }

    private func cancelReview() {
        review = nil
        bridge.cancelInstall()
    }

    private func find() {
        editing = false
        run { try await loadResults() }
    }

    private func loadResults() async throws {
        let term = trimmedQuery
        guard !term.isEmpty else { return }
        results = nil
        results = try await bridge.findTracks(query: term).filter { plugin.service.trackURL(id: $0.id) != nil }
    }

    private func run(_ operation: @escaping @MainActor () async throws -> Void) {
        guard task == nil else { return }
        error = nil
        task = Task {
            defer { task = nil }
            do { try await operation() }
            catch is CancellationError {}
            catch { self.error = error.localizedDescription }
        }
    }
}

private struct LoginPage: Identifiable {
    let id: Int32
}

private struct CatalogLoginView: UIViewControllerRepresentable {
    let bridge: ZhinsoundProviderBridge
    let session: Int32

    func makeUIViewController(context: Context) -> UIViewController {
        bridge.loginViewController(session: session)
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}
#endif
