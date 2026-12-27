#if ZHINSOUND_ONLINE
import ComposeApp
import CryptoKit
import SwiftUI
import UniformTypeIdentifiers
import UIKit
import ZhinsoundCore

@MainActor
struct ProviderScreen: View {
    let play: (Track, URL) -> Void
    let invalidateStream: () -> Void

    private static let packageTypes: [UTType] = [.zip] + (UTType(filenameExtension: "smplug").map { [$0] } ?? [])

    @Environment(\.dismiss) private var dismiss
    @Environment(\.musicPalette) private var palette
    @State private var bridge: ZhinsoundProviderBridge?
    @State private var provider: ZhinsoundProviderInfo?
    @State private var reviewing: ZhinsoundProviderPackage?
    @State private var loginPage: LoginPage?
    @State private var isImporting = false
    @State private var busy = false
    @State private var active = false
    @State private var query = ""
    @State private var found: [ZhinsoundProviderTrack] = []
    @State private var searched = false
    @State private var errorText: String?

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: MusicLayout.section) {
                    account
                    if provider.map({ !$0.requiresLogin || $0.isSignedIn }) == true { search }
                }
                .frame(maxWidth: 550)
                .padding(MusicLayout.inset)
                .frame(maxWidth: .infinity)
            }
            .scrollDismissesKeyboard(.interactively)
            .background { StudioBackdrop() }
            .navigationTitle("Nguồn nhạc")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button("Xong") { dismiss() }.disabled(busy)
                }
            }
            .accessibilityIdentifier("screen-provider")
        }
        .interactiveDismissDisabled(busy)
        .fileImporter(isPresented: $isImporting, allowedContentTypes: Self.packageTypes) { result in
            switch result {
            case .failure(let error): errorText = error.localizedDescription
            case .success(let url): review(url)
            }
        }
        .sheet(isPresented: reviewPresented) {
            if let reviewing { permissionReview(reviewing) }
        }
        .sheet(item: $loginPage) { page in
            if let bridge {
                NavigationStack {
                    ProviderLoginContent(bridge: bridge, session: page.id)
                        .navigationTitle("Đăng nhập nguồn nhạc")
                        .navigationBarTitleDisplayMode(.inline)
                        .toolbar {
                            ToolbarItem(placement: .cancellationAction) {
                                Button("Đóng") {
                                    bridge.closeLoginPage(session: page.id)
                                    loginPage = nil
                                }
                            }
                        }
                }
                .interactiveDismissDisabled()
            }
        }
        .alert("Nguồn nhạc", isPresented: Binding(
            get: { errorText != nil }, set: { if !$0 { errorText = nil } }
        )) { Button("Đóng", role: .cancel) { errorText = nil } }
        message: { Text(errorText ?? "") }
        .task {
            if bridge == nil { bridge = ZhinsoundProviderBridge() }
            guard let bridge else { return }
            active = true
            busy = true
            do { provider = try await bridge.selectedProvider() }
            catch { errorText = error.localizedDescription }
            busy = false
            // Only while the source sheet is visible. Never read or transfer web cookies in Swift.
            while !Task.isCancelled {
                let session = bridge.activeLoginPage()
                let page = session == 0 ? nil : LoginPage(id: session)
                if loginPage != page { loginPage = page }
                do { try await Task.sleep(for: .milliseconds(200)) }
                catch { return }
            }
        }
        .onDisappear {
            active = false
            if let loginPage { bridge?.closeLoginPage(session: loginPage.id) }
        }
    }

    private var account: some View {
        VStack(alignment: .leading, spacing: 12) {
            if let provider {
                Text(provider.name).font(.headline)
                if provider.requiresLogin {
                    Text(provider.isSignedIn ? "Đã đăng nhập" : "Cần đăng nhập")
                        .foregroundStyle(palette.muted)
                        .font(.subheadline)
                    Button(provider.isSignedIn ? "Đăng xuất" : "Đăng nhập") {
                        changeAccount(logOut: provider.isSignedIn)
                    }
                    .buttonStyle(.borderedProminent)
                    .accessibilityIdentifier("provider-account-action")
                } else {
                    Text("Nguồn không yêu cầu tài khoản")
                        .foregroundStyle(palette.muted)
                        .font(.subheadline)
                }
            } else {
                Text("Kết nối thư viện của bạn").font(.headline)
                Text("Dùng địa chỉ máy chủ HTTPS và tài khoản Jellyfin của bạn để tìm và nghe nhạc.")
                    .font(.subheadline)
                    .foregroundStyle(palette.muted)
            }
            if provider == nil {
                Button("Kết nối Jellyfin", action: reviewJellyfin)
                    .buttonStyle(.borderedProminent)
                    .accessibilityIdentifier("provider-jellyfin")
            }
            Button(provider == nil ? "Thêm plugin nguồn nhạc" : "Đổi plugin nguồn nhạc") {
                isImporting = true
            }
            .buttonStyle(.bordered)
            .accessibilityIdentifier("provider-import")
            if busy { ProgressView().accessibilityLabel("Đang xử lý nguồn nhạc") }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(16)
        .studioGlass(18)
        .disabled(busy)
    }

    private var search: some View {
        VStack(alignment: .leading, spacing: 10) {
            TextField("Tìm bài trong nguồn nhạc", text: $query)
                .submitLabel(.search)
                .onSubmit { find() }
                .padding(13)
                .studioGlass(14)
                .accessibilityIdentifier("provider-search-query")
            Button("Tìm bài", action: find)
                .buttonStyle(.borderedProminent)
                .disabled(busy || trimmedQuery.isEmpty)
            if searched && found.isEmpty {
                EmptyMusicState(title: "Không tìm thấy bài", detail: "Thử tên bài hoặc tên nghệ sĩ khác.",
                                symbol: "magnifyingglass")
            }
            LazyVStack(spacing: 8) {
                ForEach(found, id: \.id) { result in
                    Button { resolve(result) } label: {
                        CollectionRow(title: result.title, subtitle: result.artist, symbol: "play.circle")
                    }
                    .buttonStyle(PressFeedback())
                }
            }
            .disabled(busy)
        }
    }

    private var reviewPresented: Binding<Bool> {
        Binding(get: { reviewing != nil }, set: {
            if !$0 && reviewing != nil {
                reviewing = nil
                bridge?.cancelInstall()
            }
        })
    }

    private func permissionReview(_ package: ZhinsoundProviderPackage) -> some View {
        NavigationStack {
            List {
                Section("Plugin") {
                    Text(package.name).font(.headline)
                    Text("\(package.author) · \(package.version)").foregroundStyle(.secondary)
                }
                Section("Quyền được yêu cầu") {
                    if package.permissions.isEmpty { Text("Không yêu cầu quyền bổ sung") }
                    ForEach(package.permissions, id: \.self) { Text($0) }
                }
                if !package.cookieDomains.isEmpty {
                    Section("Tên miền mà plugin được đọc cookie đăng nhập") {
                        ForEach(package.cookieDomains, id: \.self) { Text($0) }
                    }
                }
            }
            .navigationTitle("Cài nguồn nhạc")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Hủy") {
                        reviewing = nil
                        bridge?.cancelInstall()
                    }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button("Cài") {
                        reviewing = nil
                        install()
                    }
                }
            }
        }
    }

    private var trimmedQuery: String { query.trimmingCharacters(in: .whitespacesAndNewlines) }

    private func review(_ url: URL) {
        run { bridge in
            let encoded = try await Task.detached(priority: .userInitiated) {
                let started = url.startAccessingSecurityScopedResource()
                defer { if started { url.stopAccessingSecurityScopedResource() } }
                let handle = try FileHandle(forReadingFrom: url)
                defer { try? handle.close() }
                let limit = 24 * 1024 * 1024
                guard let bytes = try handle.read(upToCount: limit + 1), !bytes.isEmpty,
                      bytes.count <= limit else {
                    throw ProviderScreenError(text: "Chọn tệp plugin ZIP tối đa 24 MB.")
                }
                return bytes.base64EncodedString()
            }.value
            reviewing = try await bridge.reviewPackage(base64: encoded)
        }
    }

    private func reviewJellyfin() {
        run { bridge in
            let address = "https://github.com/durkimat/spotube-plugin-jellyfin/releases/download/v1.0.0/jellyfin.smplug"
            let checksum = "1f3ae2d5c2b869f509779f5383ca6f6ded1fa27fa9c1447b3124512e71860b09"
            guard let url = URL(string: address) else { return }
            let (file, response) = try await URLSession.shared.download(from: url)
            defer { try? FileManager.default.removeItem(at: file) }
            guard let http = response as? HTTPURLResponse, http.statusCode == 200,
                  http.url?.scheme == "https" else {
                throw ProviderScreenError(text: "Không tải được gói Jellyfin. Hãy thử lại.")
            }
            let handle = try FileHandle(forReadingFrom: file)
            defer { try? handle.close() }
            let limit = 24 * 1024 * 1024
            guard let bytes = try handle.read(upToCount: limit + 1), !bytes.isEmpty,
                  bytes.count <= limit else {
                throw ProviderScreenError(text: "Kích thước gói Jellyfin không hợp lệ.")
            }
            let digest = SHA256.hash(data: bytes).map { String(format: "%02x", $0) }.joined()
            guard digest == checksum else {
                throw ProviderScreenError(text: "Tệp Jellyfin tải về khác bản phát hành đã xác minh.")
            }
            reviewing = try await bridge.reviewPackage(base64: bytes.base64EncodedString())
        }
    }

    private func install() {
        run { bridge in
            provider = try await bridge.install()
            invalidateStream()
            found = []
            searched = false
        }
    }

    private func changeAccount(logOut: Bool) {
        run { bridge in
            defer {
                let session = bridge.activeLoginPage()
                if session != 0 { bridge.closeLoginPage(session: session) }
            }
            if logOut {
                provider = try await bridge.signOut()
                invalidateStream()
                found = []
                searched = false
            } else {
                provider = try await bridge.signIn()
            }
        }
    }

    private func find() {
        let term = trimmedQuery
        guard !term.isEmpty else { return }
        run { bridge in
            found = try await bridge.findTracks(query: term)
            searched = true
        }
    }

    private func resolve(_ result: ZhinsoundProviderTrack) {
        run { bridge in
            let address = try await bridge.resolveStream(id: result.id)
            guard let url = URL(string: address), url.scheme?.lowercased() == "https",
                  url.host != nil, url.user == nil, url.password == nil else {
                throw ProviderScreenError(text: "Nguồn trả về địa chỉ phát không hợp lệ.")
            }
            guard active else { return }
            let track = Track(fileName: "", title: result.title, artist: result.artist,
                              album: result.album, duration: result.duration)
            play(track, url)
        }
    }

    private func run(_ operation: @escaping @MainActor (ZhinsoundProviderBridge) async throws -> Void) {
        guard let bridge, !busy else { return }
        busy = true
        Task { @MainActor in
            defer { busy = false }
            do { try await operation(bridge) }
            catch { errorText = error.localizedDescription }
        }
    }
}

private struct ProviderScreenError: LocalizedError {
    let text: String
    var errorDescription: String? { text }
}

private struct LoginPage: Identifiable, Equatable {
    let id: Int32
}

private struct ProviderLoginContent: UIViewControllerRepresentable {
    let bridge: ZhinsoundProviderBridge
    let session: Int32

    func makeUIViewController(context: Context) -> UIViewController {
        bridge.loginViewController(session: session)
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}
#endif
