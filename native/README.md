# Zhinsound SwiftUI

App nghe nhạc cục bộ cho iOS 17 trở lên. Xcode 26 trở lên cho phép dùng
Liquid Glass trên iOS 26. Thiết bị cũ dùng vật liệu SwiftUI và tùy chọn giảm
độ trong suốt dùng nền đặc.

- Tên hiển thị và Bundle ID trong `project.yml`.
- Luồng nhạc sử dụng tệp cục bộ MP3, M4A, FLAC. Nhạc mẫu do Sound tạo,
  được mã hóa vào ba định dạng để kiểm thử. Tệp lời đi kèm là nội dung
  minh họa do Zhinsound soạn cho bản không lời.
- Trên macOS, cài XcodeGen rồi chạy `Scripts/check.sh` cho test lõi và
  `Scripts/ios_ci.sh` cho hai simulator, ảnh và IPA. Có thể mở
  `ZhinsoundNative.xcodeproj` sau khi chạy `xcodegen generate`.
- Trên GitHub, workflow **Build Zhinsound SwiftUI** chạy khi đẩy thay đổi
  của bản native lên nhánh `build/night`. Khi thành công, tải artifact
  **Zhinsound-native-unsigned**, giải nén rồi ký IPA bằng LCSign với
  Bundle ID `app.zhinsound.native` nếu profile hỗ trợ.
- Các artifact **Zhinsound-Simulator-compact** và **Zhinsound-Simulator-large** chứa ảnh, tên mẫu iPhone và
  kết quả kiểm thử. Test độ tương phản và thao tác màn khóa trên thiết bị
  thật cần được ghi riêng.

## Zhinsound Online

Workflow **Build Zhinsound Online** ở nhánh `build/night` xuất IPA chưa ký
và mã nguồn cùng commit. IPA dùng bundle `app.zhinsound.player` và cần
iOS 17 trở lên. Bản SwiftUI cục bộ dùng bundle `app.zhinsound.native`.

- **SoundCloud** dùng trình phát chính thức cho liên kết công khai dạng
  `soundcloud.com/nghe-si/bai-hat` hoặc `soundcloud.com/nghe-si/sets/playlist`.
  Thanh sóng của trình phát dùng để tua. Nút **Mở trong SoundCloud** đưa
  bài đang chọn sang dịch vụ để nghe khi khóa màn hình.
- **Spotify** và **YouTube Music** kèm hai plugin danh mục đã xác minh.
  Chọn nguồn, chọn **Xem quyền plugin → Bật**, đăng nhập nếu plugin yêu cầu,
  rồi chọn bài để mở trong dịch vụ chính thức. Khả năng phát nền, tua
  và quảng cáo theo tài khoản, khu vực và bài hát. Có thể mở dịch vụ
  trực tiếp từ màn nguồn trước khi bật plugin.

Trên macOS có Xcode, XcodeGen, JDK 21 và Rust, chạy
`bash native/Scripts/online_ci.sh` để xuất IPA hoặc
`bash native/Scripts/online_review.sh` để chạy XCTest. Hai gói trong
`Plugins/` là bản phát hành gốc. Nguồn tương ứng và giấy phép có trong
`OnlineNotice/NOTICE.txt` và màn **Cài đặt → Giấy phép**.
