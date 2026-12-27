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
