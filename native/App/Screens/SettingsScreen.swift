import SwiftUI

struct SettingsScreen: View {
    @Binding var theme: MusicTheme
    @Binding var autoAccent: Bool
    @Binding var manualAccent: Int
    let sleep: () -> Void
    var openProvider: (() -> Void)? = nil
    @Environment(\.musicPalette) private var palette

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: MusicLayout.section) {
                ScreenHeading(title: "Cài đặt", subtitle: "Giao diện và phát nhạc")
                themes
                accents
                utilities
            }
            .padding(MusicLayout.inset)
        }
        .scrollIndicators(.hidden)
        .accessibilityIdentifier("screen-settings")
    }

    private var themes: some View {
        VStack(alignment: .leading, spacing: 10) {
            Text("Chủ đề").font(.headline).accessibilityAddTraits(.isHeader)
            LazyVGrid(columns: [GridItem(.adaptive(minimum: 132), spacing: 10)], spacing: 10) {
                ForEach(MusicTheme.allCases) { choice in
                    let selected = choice == theme
                    Button {
                        selectionHaptic()
                        theme = choice
                    } label: {
                        VStack(alignment: .leading, spacing: 8) {
                            ZStack(alignment: .topTrailing) {
                                RoundedRectangle(cornerRadius: 11)
                                    .fill(LinearGradient(colors: [choice.palette.glow, choice.palette.background],
                                                         startPoint: .topLeading, endPoint: .bottomTrailing))
                                Circle().fill(choice.palette.tint).frame(width: 15, height: 15).padding(8)
                            }
                            .frame(height: 43)
                            .accessibilityHidden(true)
                            HStack {
                                Text(choice.name)
                                    .font(.subheadline.weight(.semibold))
                                    .multilineTextAlignment(.leading)
                                    .frame(maxWidth: .infinity, alignment: .leading)
                                if selected {
                                    Image(systemName: "checkmark").foregroundStyle(palette.tint)
                                        .accessibilityHidden(true)
                                }
                            }
                        }
                        .foregroundStyle(.white)
                        .padding(10)
                        .background(palette.panel, in: RoundedRectangle(cornerRadius: 15))
                        .overlay(RoundedRectangle(cornerRadius: 15).strokeBorder(
                            selected ? palette.tint : .white.opacity(0.12), lineWidth: selected ? 1.5 : 1))
                    }
                    .buttonStyle(PressFeedback())
                    .accessibilityAddTraits(selected ? .isSelected : [])
                    .accessibilityIdentifier("theme-\(choice.rawValue)")
                }
            }
        }
    }

    private var accents: some View {
        VStack(alignment: .leading, spacing: 11) {
            Text("Màu nhấn").font(.headline).accessibilityAddTraits(.isHeader)
            Toggle("Lấy màu từ ảnh bìa", isOn: $autoAccent)
                .accessibilityIdentifier("settings-auto-accent")
            Text("Dùng màu của chủ đề khi bài hát không có ảnh bìa.")
                .font(.caption)
                .foregroundStyle(palette.muted)
            Divider()
            ColorPicker("Chọn màu thủ công", selection: Binding(
                get: { manualAccent >= 0 ? Color.hex(UInt32(manualAccent)) : theme.palette.tint },
                set: {
                    guard let hex = ArtworkAccent.value(from: $0) else { return }
                    manualAccent = Int(hex)
                    autoAccent = false
                }), supportsOpacity: false)
            if manualAccent >= 0 || autoAccent {
                Button("Đặt lại theo chủ đề") { manualAccent = -1; autoAccent = false }
                    .foregroundStyle(palette.tint)
                    .frame(minHeight: 44)
            }
        }
        .padding(15)
        .background(palette.panel, in: RoundedRectangle(cornerRadius: 19))
    }

    private var utilities: some View {
        VStack(spacing: 9) {
            Button(action: sleep) {
                CollectionRow(title: "Hẹn giờ ngủ", subtitle: "Tự dừng phát nhạc", symbol: "moon.stars")
            }
            .buttonStyle(PressFeedback())
            .accessibilityIdentifier("settings-sleep")
            if let openProvider {
                Button(action: openProvider) {
                    CollectionRow(title: "Nguồn nhạc", subtitle: "Đăng nhập và kết nối thư viện",
                                  symbol: "person.crop.circle.badge.checkmark")
                }
                .buttonStyle(PressFeedback())
                .accessibilityIdentifier("settings-provider")
            }
            LicenseButton()
        }
    }
}

private struct LicenseButton: View {
    @State private var showLicense = false

    var body: some View {
        Button {
            showLicense = true
        } label: {
            CollectionRow(title: "Giấy phép", subtitle: "Mã nguồn và ghi công", symbol: "info.circle")
        }
        .buttonStyle(PressFeedback())
        .sheet(isPresented: $showLicense) {
            NavigationStack {
                ScrollView {
                    Text(licenseText)
                        .font(.footnote)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .padding()
                        .textSelection(.enabled)
                }
                .navigationTitle("Giấy phép")
                .navigationBarTitleDisplayMode(.inline)
                .toolbar { ToolbarItem(placement: .confirmationAction) { Button("Xong") { showLicense = false } } }
            }
        }
    }

    private var licenseText: String {
        guard let url = Bundle.main.url(forResource: "LICENSE", withExtension: nil),
              let text = try? String(contentsOf: url, encoding: .utf8)
        else { return "Giấy phép GNU AGPL v3 đi kèm mã nguồn dự án Zhinsound." }
        if let noticeURL = Bundle.main.url(forResource: "NOTICE", withExtension: "txt"),
           let notice = try? String(contentsOf: noticeURL, encoding: .utf8) {
            return notice + "\n\n" + text
        }
        return text
    }
}
