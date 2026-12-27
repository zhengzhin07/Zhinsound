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
  Logo onboarding dùng `drawable/spotube_logo.png` trong cùng cây tài nguyên.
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

## Build iOS trên macOS

Cần Xcode hỗ trợ iOS SDK 26.5 hoặc phiên bản tương thích với Kotlin của
dự án, CocoaPods, JDK 21, Rust qua rustup và các công cụ dòng lệnh của
Xcode. Chạy từ thư mục gốc của source:

```bash
bash zhinsound-build/build_ios.sh
```

Script dùng CocoaPods tạo `iosApp/iosApp.xcworkspace`, build scheme
`iosApp` ở cấu hình Release và xuất IPA chưa ký tại
`build/zhinsound-ios/Zhinsound-from-source.ipa`. Ký bằng profile phù hợp với
Bundle ID bạn chọn. Bản build từ source có tiến trình Zhinsound. Tài nguyên Compose được Gradle sinh lại từ XML khi
build. Bản vá bỏ khởi tạo cầu ghi log Rust trên iOS vẫn có trong
`MainViewController.kt`.

## Build bằng GitHub Actions

Trong repo, mở **Actions → Build Zhinsound iOS → Run workflow**. Khi run
thành công, tải **Zhinsound-iOS-unsigned** trong phần **Artifacts**, giải nén
và ký file IPA với profile của bạn. Workflow cần quyền đọc repo và chạy trên
runner macOS của GitHub. Các workflow upstream được lưu trong
`zhinsound-build/upstream-workflows/` để tra cứu.
