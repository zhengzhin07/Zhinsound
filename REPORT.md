# Báo cáo MaxMusic iOS

## Chặng khởi tạo

- Nhánh triển khai là `build/night`. Dự án SwiftUI đặt trong `native/`.
- GitHub chưa có remote MaxMusic truy cập được. Chưa có run macOS, ảnh simulator hoặc IPA SwiftUI.
- Bản nguồn MaxMusic hiện tại có chỗ riêng cho pipeline hiện hữu. Bản SwiftUI sẽ có workflow và báo cáo riêng.

## 1. Hệ thống thiết kế

- Sáu bảng màu, thành phần chung, kính theo iOS và nền thay thế khi giảm độ trong suốt.
- Swift 6.2.3 trên Linux chạy đạt 4 test tìm kiếm tiếng Việt, hàng chờ, lặp và LRC. Các tệp SwiftUI đã qua phân tích cú pháp.
- Build iOS và ảnh simulator cần macOS. Chưa xác nhận tên remote cho MaxMusic.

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

Đã thêm onboarding có nhập tệp, thêm nhạc mẫu hoặc vào thẳng app. Biểu tượng MaxMusic tự vẽ, đã có asset 1024 px. Một tệp LRC tự viết đi kèm clip không lời để thử đồng bộ. Cú pháp Swift đạt.
