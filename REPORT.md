# Báo cáo Zhinsound iOS

## Chặng khởi tạo

- Nhánh triển khai là `build/night`. Dự án SwiftUI đặt trong `native/`.
- Repo [Zhinsound](https://github.com/zhengzhin07/Zhinsound) đã có quyền push. Nhánh dự án là `build/night`.
- Bản nguồn Zhinsound hiện tại có chỗ riêng cho pipeline hiện hữu. Bản SwiftUI sẽ có workflow và báo cáo riêng.

## 1. Hệ thống thiết kế

- Sáu bảng màu, thành phần chung, kính theo iOS và nền thay thế khi giảm độ trong suốt.
- Swift 6.2.3 trên Linux chạy đạt 4 test tìm kiếm tiếng Việt, hàng chờ, lặp và LRC. Các tệp SwiftUI đã qua phân tích cú pháp.
- Build iOS và ảnh simulator cần macOS. Chưa xác nhận tên remote cho Zhinsound.

## 2. Trang chủ và nhập nhạc

Đã thêm kệ bài hát, chip tâm trạng, tải tệp và đọc metadata, ảnh bìa, biên độ dạng sóng. Ba clip nguyên bản từ Sound đã được mã hóa thành MP3, M4A và FLAC. ffprobe và giải mã cục bộ đều đạt. Chưa có ảnh iOS.

## 3. Đang phát

Đã thêm bộ phát AVPlayer, hàng chờ thật, điều khiển nền và màn khóa, xử lý gián đoạn/ngắt tai nghe, màn Đang phát với sóng tua được, thu bìa lúc dừng và hẹn giờ phía bộ phát. Cú pháp Swift đã qua kiểm tra. Điều khiển hệ thống cần chạy trên thiết bị.

## 4. Mini player và tab bar

Mini player đã nối tiến trình thật, phát/dừng, chuyển bài bằng vuốt và chuyển cảnh mở Đang phát. Tab bar viên thuốc có thành phần dùng chung và sẽ hiển thị với các tab đã nối ở các chặng kế tiếp. Đã phân tích cú pháp, còn ảnh từ simulator.

## 5. Thư viện

Đã nối tab Thư viện, danh sách bài, yêu thích, thao tác phát, thêm hàng chờ và xóa bản sao đã nhập. Playlist và các nhóm album/nghệ sĩ được nối hiển thị đầy đủ ở bước kế tiếp. Đã phân tích cú pháp Swift.

## 6. Album, playlist và nghệ sĩ

Đã nối các nhóm album/nghệ sĩ từ metadata, phát nhóm bài và playlist lưu cục bộ có tạo, đổi tên, thêm/bỏ bài, xóa. Cú pháp của các màn chi tiết đã qua kiểm tra.

## 7. Tìm kiếm

Đã nối tìm trong bài hát, album và nghệ sĩ, hỗ trợ tiếng Việt không dấu, lịch sử nghe và trạng thái trống. Kết quả phát bài thật. Đã phân tích cú pháp Swift.

## 8. Lời toàn màn hình

Đã nối nhập lời .lrc cho bài hiện tại, tô dòng theo tiến trình, tự cuộn có hỗ trợ giảm chuyển động và tua khi chạm từng dòng. Kiểm thử parser LRC và phân tích cú pháp đạt.

## 9. Hàng chờ và hẹn giờ

Đã nối sheet hàng chờ có phát mục, kéo đổi thứ tự, vuốt xóa, và menu hẹn giờ 5–60 phút, hết bài hoặc tắt. Hàng chờ đã có test lõi. Cú pháp Swift đạt.

## 10. Cài đặt giao diện

Đã nối cả sáu theme, màu theo ảnh bìa hoặc chọn thủ công, lưu cấu hình, hẹn giờ và giấy phép. Sắc nhấn được điều chỉnh để chữ đen trên nút luôn đủ tương phản. Cú pháp Swift đạt.

## 11. Chào lần đầu và biểu tượng

Đã thêm onboarding có nhập tệp, thêm nhạc mẫu hoặc vào thẳng app. Biểu tượng Zhinsound tự vẽ, đã có asset 1024 px. Một tệp LRC tự viết đi kèm clip không lời để thử đồng bộ. Cú pháp Swift đạt.

## 12. Vòng hoàn thiện

Đã tách cập nhật timeline khỏi các danh sách, chuyển sao chép tệp ra khỏi luồng chính, sửa parser LRC với BOM và giá trị offset bất thường, thêm ảnh bìa tự vẽ vào ba tệp demo và soát chỗ truy cập trên Dynamic Type lớn. 8/8 test Swift lõi đạt. Các bước XcodeGen, test UI, ảnh iPhone SE/Pro Max và xuất IPA có trong workflow, sẽ chạy trên repo Zhinsound.

### Kết quả đã kiểm tra

| Kiểm tra | Kết quả |
| --- | --- |
| Lõi Swift 6.2.3 | 8 test đạt, gồm hàng chờ, trộn/lặp, LRC, lưu thư viện và tìm kiếm tiếng Việt |
| Mã giao diện | Đã phân tích cú pháp Swift, kiểm tra cấu hình dự án và shell |
| Dữ liệu mẫu | MP3 18,024 giây, M4A và FLAC 18 giây. Cả ba giải mã được và có ảnh bìa được nhúng |
| Accessibility | Đã viết nhánh giao diện cho giảm chuyển động, giảm độ trong suốt và test chữ lớn. Chưa có kết quả từ simulator |
| Xcode, ảnh chụp và IPA | Xcode macOS đã build IPA. Hai simulator đều đạt kiểm thử |

### Ảnh và IPA

Workflow **Build Zhinsound SwiftUI** đặt ở `.github/workflows/build-native-ios.yml`.
Nó có logic chọn iPhone SE và Pro Max, chụp các màn ở sáu theme và lưu vào
các artifact **Zhinsound-Simulator-compact** và **Zhinsound-Simulator-large**. Chưa có ảnh simulator để đính kèm.
File IPA chưa ký có trong artifact [Zhinsound-native-unsigned](https://github.com/zhengzhin07/Zhinsound/actions/runs/52043446326/artifacts/17948922846). Cách ký và cấu hình nằm trong `native/README.md`.

Bản native là mục tiêu SwiftUI phát tệp cục bộ trong cùng dự án Zhinsound. Các
plugin phát trực tuyến của bản Compose có entrypoint riêng. Audio nền, điều
khiển khóa màn hình, nhập từ iCloud, màu theo ảnh bìa, bố cục thực tế và tốc
độ cuộn cần xác thực trên iOS.

## 13. Rà lại bố cục compact

Đã cho thanh nổi nhường chỗ khi tìm kiếm đang mở bàn phím để tăng vùng kết quả trên màn nhỏ. Kiểm tra cú pháp và test kịch bản bàn phím đã được cập nhật. Chưa có simulator để đối chiếu ảnh.

## 14. Nhận diện Zhinsound

Target SwiftUI dùng Bundle ID `app.zhinsound.native`. Bản Compose dùng
`app.zhinsound.player`. iOS cấp vùng dữ liệu riêng cho ID mới. Tên sản phẩm,
target Xcode, icon chữ Z, tên nghệ sĩ mẫu, tài liệu và artifact đều dùng
Zhinsound. Thông báo bản quyền và giấy phép của các thành phần mã nguồn
mở được kèm cùng mã.

## 15. Đưa mã lên repo

Mã Zhinsound đã được đẩy lên nhánh `build/night`. GitHub trả 404 khi chạy thủ công workflow chưa đăng ký trên nhánh mặc định. Đã chuẩn bị trigger từ nhánh triển khai và PR nội bộ để chạy trên runner macOS.

Run macOS đầu tiên của Zhinsound: [GitHub Actions #52043446326](https://github.com/zhengzhin07/Zhinsound/actions/runs/52043446326), commit `57ca699`. Đang chạy sau lần push thứ hai.

## 16. IPA đầu tiên

Xcode đã build và GitHub đã lưu IPA ở run [52043446326](https://github.com/zhengzhin07/Zhinsound/actions/runs/52043446326). Đã tải lại và xác minh gói `Zhinsound-native-unsigned.ipa`, 2.815.143 byte, SHA-256 `dc475f2e37f819e1e777ac4bca79fb60204ce692fc6ed442d209dfaf9071aa38`. Bundle ID `app.zhinsound.native`, iOS tối thiểu 17.0. Bước simulator đang chạy.

## 17. Kết quả simulator đầu tiên

Run [52043446326](https://github.com/zhengzhin07/Zhinsound/actions/runs/52043446326)
đạt 8/8 test lõi và 4/4 test UI trên mỗi máy: iPhone SE thế hệ 3 và
iPhone 17 Pro Max, cùng iOS 26.5. Xcode đã xuất ảnh cho sáu theme, nhưng
upload-artifact bỏ qua thư mục ẩn. Workflow đã tách hai máy thành các job
riêng và giới hạn dữ liệu upload vào thư mục ảnh của từng máy.
