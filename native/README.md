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

## IPA SwiftUI có nguồn nhạc

Nhánh `build/night` có workflow **Build Zhinsound SwiftUI with providers**.
Artifact có IPA chưa ký và mã nguồn từ cùng commit. IPA dùng bundle
`app.zhinsound.player` và cần iOS 17 trở lên. IPA SwiftUI cục bộ của workflow
cũ dùng bundle `app.zhinsound.native`.

1. Mở **Cài đặt → Nguồn nhạc → Kết nối Jellyfin**. Zhinsound tải gói từ bản
   phát hành Jellyfin 1.0.0 của tác giả plugin và kiểm tra checksum.
2. Xem quyền rồi chọn **Cài**. Chọn **Đăng nhập**, nhập địa chỉ HTTPS và tài
   khoản máy chủ Jellyfin của bạn, hoặc tài khoản do quản trị viên cấp.
3. Tìm bài trong cùng màn hình và chạm kết quả để phát bằng mini player
   và màn Đang phát của Zhinsound.
4. Có thể chọn một tệp plugin Spotube tương thích từ Files. Plugin cần
   cả MetadataAPI và AudioAPI và cung cấp URL phát HTTPS tương thích
   AVPlayer. Phiên đăng nhập được mở mới trong Zhinsound.

Mã nguồn và giấy phép của [plugin Jellyfin](https://github.com/durkimat/spotube-plugin-jellyfin/tree/v1.0.0)
do durkimat công bố. Ứng dụng kèm thông báo ghi công Spotube và giấy phép
AGPL trong **Cài đặt → Giấy phép**.

Để build target này trên máy macOS có Xcode, XcodeGen, JDK 21 và toolchain
Rust theo repo, chạy `bash native/Scripts/online_ci.sh` từ thư mục gốc.
