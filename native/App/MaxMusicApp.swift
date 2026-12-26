import SwiftUI

enum AppIdentity {
    static var title: String {
        Bundle.main.object(forInfoDictionaryKey: "CFBundleDisplayName") as? String ?? "MaxMusic"
    }
}

@main
struct MaxMusicApp: App {
    var body: some Scene {
        WindowGroup {
            ZStack {
                StudioBackdrop()
                ScreenHeading(title: AppIdentity.title, subtitle: "Nhạc trong máy của bạn")
                    .padding(MusicLayout.inset)
            }
            .preferredColorScheme(.dark)
        }
    }
}
