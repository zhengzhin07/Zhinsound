# Nền mã nguồn Zhinsound iOS

Bản iOS cá nhân hóa từ Spotube 6.3.0 ở commit
`4f6b0c433c02f4423675760f90a76acf75ff488b`, sửa ngày 26/12/2026. Mã
có giấy phép GNU AGPL v3 hoặc mới hơn. Giấy phép và ghi công gốc đi kèm
trong `LICENSE`, `iosApp/iosApp/NOTICE.txt` và Cài đặt → Giấy phép mã nguồn mở.

## Tùy chỉnh trên source

- Tên dưới biểu tượng và Bundle ID ở `iosApp/Configuration/Config.xcconfig`.
  Sửa `ZHINSOUND_DISPLAY_NAME` và `ZHINSOUND_BUNDLE_ID`. Build mặc định dùng
  `app.zhinsound.player`. Một Bundle ID mới tạo vùng dữ liệu iOS riêng.
- Tên trong Home và onboarding lấy từ `welcome_app_name` trong
  `composeApp/src/commonMain/composeResources/values*/strings.xml`.
  Logo onboarding dùng `drawable/zhin_mark.png` trong cùng cây tài nguyên.
- Biểu tượng iOS đặt ở `iosApp/iosApp/Assets.xcassets/AppIcon.appiconset/`.
  Các ảnh mặc định, tối và tinted đã có sẵn. Xcode biên dịch chúng vào asset catalog.
- Mặc định app không kiểm tra bản cập nhật của Spotube và không đưa báo cáo lỗi
  lên kho GitHub của Spotube. Lưu và chia sẻ log cục bộ vẫn dùng được. Để
  bật cập nhật app và báo cáo lỗi về repo bạn quản lý, thêm
  `zhinsoundRepository=owner/repository` trong `gradle.properties`.
  Dùng GitHub Releases có tag phiên bản và mẫu `.github/ISSUE_TEMPLATE/bug_report.yml`
  đi kèm để dùng đầy đủ chức năng.
- Tìm nhạc và phát nhạc vẫn thông qua plugin được chọn. Plugin, cập nhật plugin,
  theme và Group Jam vẫn dùng các giao diện tương thích của upstream. Có thể
  nhập máy chủ Jam riêng trong Cài đặt. Các URL scheme, định danh của plugin,
  giao thức và đường dẫn dữ liệu cũ được giữ để tương thích.

- Intro lúc mở app ở `iosApp/iosApp/ZhinIntro.swift`, logo ở `Assets.xcassets/ZhinLogo.imageset`.

## Build iOS trên macOS

Cần Xcode hỗ trợ iOS SDK 26.5 hoặc phiên bản tương thích với Kotlin của
dự án, CocoaPods, JDK 21, Rust qua rustup và các công cụ dòng lệnh của
Xcode. Chạy từ thư mục gốc của source.

```bash
bash zhinsound-build/build_ios.sh
```

Script dùng CocoaPods tạo `iosApp/iosApp.xcworkspace`, build scheme
`iosApp` ở cấu hình Release và xuất IPA chưa ký tại
`build/zhinsound-ios/Zhinsound-unsigned-1.0.1.ipa`. Ký bằng profile phù hợp với
Bundle ID bạn chọn. Bản build từ source có tiến trình Zhinsound. Tài nguyên Compose được Gradle sinh lại từ XML khi
build. Bản vá bỏ khởi tạo cầu ghi log Rust trên iOS vẫn có trong
`MainViewController.kt`.

## Build bằng GitHub Actions

1. Trên nhánh `build/night`, đẩy commit có thay đổi trong `composeApp/src/commonMain`, `commonTest`, `mobileMain`, `iosMain`, `iosApp`, script build hoặc workflow. GitHub sẽ chạy [Build Zhinsound iOS](https://github.com/zhengzhin07/Zhinsound/actions/workflows/build-ios.yml?query=branch%3Abuild%2Fnight). Nếu workflow đã có trên nhánh mặc định thì cũng có thể chọn **Run workflow** và chọn nhánh này.
2. Mở lần chạy có mã commit tương ứng. Job **device** dùng macOS và Xcode để biên dịch ứng dụng Kotlin của Spotube. Sau khi thành công, tải **Zhinsound-unsigned-1.0.1-base** trong **Artifacts**. Giải nén một lần để nhận `Zhinsound-unsigned-1.0.1.ipa`. Tệp này chưa ký. Với LCSign, nhập IPA, chọn chứng chỉ và provisioning profile tương thích, ký rồi cài.
3. **Zhinsound-source** chứa mã nguồn ứng với IPA. Giữ mã nguồn, LICENSE và NOTICE khi chia sẻ bản sửa đổi theo AGPL. **Zhinsound-screens** chứa ảnh chụp từ job **simulator** nếu job đã chạy được đến bước chụp. Kiểm tra riêng trạng thái của cả hai job và bộ test.
4. Phiên bản ký là 1.0.1, số build riêng từ 19. Tên IPA là `Zhinsound-unsigned-1.0.1.ipa`. Giữ phiên bản khi ký. Tệp nền công khai không chứa intro riêng. Để đóng gói thêm video trước khi ký, đặt tệp của bạn tại `iosApp/iosApp/ZhinsoundSnow.mp4` rồi chạy lệnh dưới đây với hai thư mục khác nhau.

```bash
mkdir -p delivery
python3 zhinsound-build/package_intro.py build/zhinsound-ios/Zhinsound-unsigned-1.0.1.ipa delivery/Zhinsound-unsigned-1.0.1.ipa
```

## Nguồn phát tự động trên iOS từ bản 22

App xác minh 15 gói trong `native/Plugins/` và `iosApp/Plugins/` bằng SHA-256. Cộng NewPipe và LRCLIB có sẵn trong Spotube, ứng dụng có 17 plugin. Một plugin có thể thực hiện nhiều việc.

| Vai trò | Thứ tự và điều kiện |
| --- | --- |
| Phát trực tuyến | SoundCloud Audio → YouTube Audio → NewPipe YouTube → Bilibili Audio → JioSaavn. Tiếp đến là Piped và Jellyfin nếu máy có cấu hình từ trước. |
| Thông tin bài | YouTube Music và Spotify. Khi hết nguồn phát với SoundCloud Audio mặc định, thử tìm cùng bản thu trong danh mục còn lại, SoundCloud, JioSaavn, QQ Music Metadata, CN Metadata và các máy chủ đã cấu hình. Giới hạn tổng thời gian tra cứu lại là 9,5 giây. |
| Lời bài hát | Spicy Lyrics → LRCLIB → Jellyfin nếu đã cấu hình. Dừng ở kết quả có lời, giữ nguyên mốc thời gian và ghi công của nguồn trả kết quả. |
| Lịch sử nghe | Đóng gói ListenBrainz, LastFM và TwinScrobble. Không tự bật gửi lịch sử. |

Khi nâng cấp, app ưu tiên nguồn đang chọn. Nguồn lỗi, hết thời gian, không khớp hoặc không có luồng hợp lệ được bỏ qua. App tiếp tục dùng nguồn vừa tìm được cho cùng bài, kể cả khi tua. Nếu bộ giải mã báo lỗi, app thử nguồn khác cho bài đó và giữ vị trí khi có thể. Sau khi hết nguồn, app chuyển tiếp nếu còn bài theo quy tắc phục hồi của trình phát. Không tự gán máy chủ ngoài. Tệp cục bộ, tải xuống và plugin do người dùng chọn riêng giữ cơ chế cũ.

Các gói kèm sẵn được ẩn khỏi danh sách quản lý. Vẫn có thể thêm plugin riêng từ tệp hoặc URL GitHub trong **Cài đặt → Thêm plugin**. Danh sách tác giả, mã nguồn và giấy phép nằm trong [NOTICE](../iosApp/iosApp/NOTICE.txt). Hai gói Montanha cũ thiếu khai báo miền WebView và một gói sử dụng tài khoản chia sẻ qua máy chủ bên thứ ba được loại khỏi bản phân phối.

Khi chuyển nguồn, mỗi dịch vụ được thử có thể nhận truy vấn về bài hát, tên nghệ sĩ, mã bản ghi và địa chỉ IP. Khả năng phát phụ thuộc quyền của từng dịch vụ, tài khoản, vùng và tình trạng kết nối. Máy mô phỏng kiểm tra gói, API và giao diện bằng dữ liệu cục bộ. Bộ kiểm thử không tải nhạc từ dịch vụ. Dùng `bash zhinsound-build/qa/catalogs.sh` trên Linux có môi trường Gradle của dự án để kiểm tra cài mới, đổi nguồn, gỡ và nâng cấp.

## Kiểm tra sau khi đóng gói

Trước khi ký, có thể chạy `python3 zhinsound-build/verify_ipa.py --base-only build/zhinsound-ios/Zhinsound-unsigned-1.0.1.ipa` trong cây mã nguồn cùng phiên bản. Công cụ kiểm tra CRC, kiểu tệp thực thi arm64, tên, hỗ trợ phát nền, thư viện MobileVLCKit, mã băm 15 gói và mô-đun Zipline, tài nguyên dùng chung và tệp ghi công. Kiểm tra này không xác nhận quyền của chứng chỉ hoặc khả năng kết nối một dịch vụ cụ thể.

Với các plugin riêng trong **Cài đặt → Thêm plugin**, nhà cung cấp **Siêu dữ liệu** phụ trách danh mục, **Âm thanh** phụ trách luồng phát và **Lời bài hát** cấp lời. Các khả năng này có thể đến từ những plugin khác nhau. Một bài hiện trong kết quả tìm kiếm vẫn cần nguồn âm thanh tương thích để phát. Sau khi cài đặt, hãy đối chiếu trên cùng nguồn, tài khoản và vùng với bản Spotube đang dùng.

## Đường dẫn giao diện

Các tệp Kotlin dùng chung nằm dưới `composeApp/src/commonMain/kotlin/org/spotube/spotube/`.

| Phần | Tệp |
| --- | --- |
| Kính, tiêu đề, haptic | `core/ui/component/ZhinGlass.kt`, `core/ui/theming/AppTheme.kt` |
| Thanh nổi | `modules/shell/AppShell.kt`, `ZhinDock.kt`, `DockTravel.kt`, `AppFloatingPlayer.kt`, `AppBottombar.kt` |
| Phát, lời | `modules/shell/ZhinPlayer.kt`, `modules/shell/AppExpandedPlayer.kt`, `modules/lyrics/LyricsView.kt`, `modules/lyrics/LyricsScreen.kt` |
| Khám phá | `modules/home/HomeScreen.kt`, `modules/search/SearchScreen.kt`, `modules/search/ZhinDiscovery.kt` |
| Thư viện | `modules/library/LibraryScreen.kt`, `modules/library/LibraryOrder.kt` và các màn con |
| Cài đặt | `modules/settings/SettingsScreen.kt`, `modules/settings/components/ZhinSettings.kt`, `modules/settings/sections/utils.kt` |
| Mở đầu | `modules/welcome/pages/BrandingPage.kt`, `modules/welcome/WelcomeVisuals.kt` |

Cầu nối iOS đặt ở `composeApp/src/iosMain/kotlin/org/spotube/spotube/ZhinAppearance.kt`, `MainViewController.kt` cùng thư mục và `iosApp/iosApp/ContentView.swift`. Luồng này không biên dịch ứng dụng SwiftUI độc lập trong thư mục `native`. Script chụp ảnh chỉ dùng bộ chọn simulator Python ở đó.

## Kiểm tra gói trên Linux

Trên máy Linux có môi trường build JVM của Spotube, chạy `bash zhinsound-build/qa/catalogs.sh`. Khi các dependency đã có trong cache, có thể thêm `--offline` cho Gradle. Script tạo một thư mục dữ liệu mới trong `build/tmp/` và chạy bốn tiến trình JVM độc lập. Cả bốn dùng lại cùng thư mục tạm, tách biệt thư viện cá nhân. Các bước bao gồm khởi tạo tám plugin và kiểm tra các API âm thanh, đổi sang Spotify, mở lại rồi gỡ YouTube Music, sau đó xác nhận gói đã gỡ không bị cài lại. Không đăng nhập hoặc bắt đầu phát nhạc. Kiểm tra thành công khi có đủ bốn dòng `PROBE PASS`. Bài kiểm tra này xác nhận API nội bộ đã khởi tạo, chưa kiểm tra nội dung từ dịch vụ bên ngoài.

## Giao diện và đề xuất iOS từ bản 16

Các thay đổi được viết riêng cho Compose Multiplatform. Tệp UIKit
`iosApp/iosApp/ContentView.swift` cung cấp kính hệ thống từ iOS 26 và nền mờ
trên iOS cũ. Giữ bộ máy phát, danh mục plugin và đồng bộ lời của Spotube.

- Melotune iOS 1.0.22 do người dùng cung cấp, tác giả Harsh S Shah. Tham khảo
  Theme.swift, MiniPlayerView và NowPlayingView cho chuyển động bìa và thanh nổi.
  Thông báo MIT đi kèm trong NOTICE.txt.
- [Liquid Glass iOS System](https://github.com/sanjaynela/liquid-glass-ios-system/tree/b099778738860674a688766c59acb203ae61e104)
  gợi ý độ nổi của viền và phản hồi lúc nhấn trong ZhinGlass.
- [Sur Music iOS](https://github.com/aneesh-1999/sur-music-ios/tree/aeefc0449145745a35b2c5de03e2d8f9ab77416d)
  gợi ý bố cục tiêu điểm, bộ lọc và hàng điều khiển thu gọn.
- [SimpMusic iOS](https://github.com/ItzNikk/SimpMusic-iOS/tree/e0bd11f617ab68ddb803ecc0a563985fcb62520e)
  gợi ý cách tách lớp nền từ ảnh với bìa rõ nét bên trên và cử chỉ chuyển bài.
- [Sweet Lyrics iOS](https://github.com/Sppqq/sweet-lyrics-ios/tree/a8cc8d34bd50ec893723b91ae03ad44614f0bf43)
  gợi ý bố cục trang lời và chuyển đổi độ nổi của dòng. ZhinLyricsPanel dùng
  dữ liệu lời, tùy chỉnh, bộ định thời và bộ vẽ dòng/từ có sẵn của Spotube.
  Mức đồng bộ tùy thuộc vào dữ liệu lời từng bài.

Đây là các tài liệu tham khảo về thiết kế. Không phân phối mã Swift hay tài sản
của các dự án trên trong ứng dụng. Xem mã ở
`composeApp/src/commonMain/kotlin/org/spotube/spotube/`, các thư mục
`core/ui`, `modules/home`, `modules/shell`, `modules/lyrics`, `modules/search` và `modules/library`.

### Bản 19 (28/12/2026)

Theo yêu cầu áp dụng mã nguồn mở, mục này thay đổi so với bản 16:

- Nền bìa chuyển động ở màn Đang phát và Lời được chuyển sang SkSL từ Sweet Lyrics
  iOS (AGPL-3.0), tại `core/ui/component/ZhinFlow.kt` và `src/skikoShared/`.
  Android dùng nền mờ tĩnh.
- Màu đen, lời chào theo giờ, nút viên thuốc trắng và thanh tua dày tham khảo ảnh
  của YesPlayMusic (GPL-3.0). Không chép mã.
- Sur Music không có tệp giấy phép và Liquid Glass iOS System giới hạn cá nhân, học
  tập, nên chỉ tham khảo thiết kế.

Trang chủ lấy tên, ảnh và thứ tự từ [Top Songs Việt Nam](https://rss.marketingtools.apple.com/api/v2/vn/music/most-played/100/songs.json)
của Apple Music. Chỉ giữ những tên có dấu hiệu tiếng Việt, bỏ phần ghi công khi
nhận diện và đánh số lại trong danh sách đã lọc. Có thể bỏ sót bài có tên nước ngoài
hoặc nhận nhầm ngôn ngữ. Làm mới bằng cách kéo xuống. Dữ liệu tạm lưu trong bộ nhớ
30 phút. Nếu mất kết nối, ứng dụng giữ danh sách đã tải hoặc cho phép thử lại.
Khi chọn bài, ứng dụng tra tên và nghệ sĩ trong nguồn đang chọn. Nếu không khớp,
ứng dụng báo lỗi. Tìm kiếm thủ công vẫn hỗ trợ mọi ngôn ngữ.

Chạm bìa để đổi giữa khung đúng tỷ lệ và phủ màn hình, vuốt ngang để chuyển bài.
ZhinArtwork so sánh ảnh bài và album, thử bản lớn trên một số máy chủ ảnh,
giữ URL có chữ ký và thử lại ảnh gốc khi cần. Không thể phục hồi chi tiết mà
nguồn ảnh không có.
