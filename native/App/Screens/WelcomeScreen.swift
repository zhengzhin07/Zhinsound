import SwiftUI

struct WelcomeScreen: View {
    @ObservedObject var library: MusicLibrary
    var onFinish: () -> Void
    var onImport: () -> Void
    @State private var feedback: String?
    @Environment(\.musicPalette) private var palette

    var body: some View {
        ScrollView {
            VStack(spacing: 20) {
                MusicCover(title: "Quỹ đạo Zhinsound", radius: 32)
                    .frame(maxWidth: 232)
                    .shadow(color: palette.tint.opacity(0.20), radius: 31)
                    .padding(.top, 17)
                VStack(spacing: 8) {
                    Text(AppIdentity.title)
                        .font(.largeTitle.weight(.heavy))
                        .accessibilityAddTraits(.isHeader)
                    Text("Mang nhạc trong máy vào thư viện, nghe ngoại tuyến và điều khiển từ màn hình khóa.")
                        .font(.body)
                        .foregroundStyle(palette.muted)
                }
                .multilineTextAlignment(.center)
                if library.isImporting {
                    ProgressView("Đang thêm nhạc thử")
                        .frame(minHeight: 48)
                } else {
                    PrimaryMusicButton(title: "Thêm nhạc nghe thử", symbol: "headphones") {
                        Task {
                            await library.installDemo()
                            if !library.tracks.isEmpty { onFinish() }
                            else {
                                feedback = library.errorText ?? "Chưa thêm được nhạc thử."
                                library.errorText = nil
                            }
                        }
                    }
                    .accessibilityIdentifier("welcome-demo")
                }
                Button(action: onImport) {
                    Label("Nhập nhạc từ Tệp", systemImage: "folder")
                        .frame(maxWidth: .infinity, minHeight: 48)
                        .studioGlass(24)
                }
                .buttonStyle(PressFeedback())
                .disabled(library.isImporting)
                .accessibilityIdentifier("welcome-import")
                Button("Vào ứng dụng", action: onFinish)
                    .font(.subheadline.weight(.semibold))
                    .foregroundStyle(palette.muted)
                    .frame(minHeight: 44)
                    .disabled(library.isImporting)
                    .accessibilityIdentifier("welcome-skip")
                if let feedback {
                    Text(feedback).font(.subheadline).foregroundStyle(.pink).multilineTextAlignment(.center)
                }
            }
            .frame(maxWidth: 405)
            .padding(.horizontal, MusicLayout.inset + 5)
            .padding(.vertical, 14)
            .frame(maxWidth: .infinity)
        }
        .scrollIndicators(.hidden)
        .background { StudioBackdrop() }
        .accessibilityIdentifier("screen-welcome")
    }
}
