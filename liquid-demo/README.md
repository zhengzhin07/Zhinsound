# Zhinsound · Liquid Glass

Bản thử SwiftUI cài song song với Zhinsound, mã ứng dụng `app.zhinsound.liquiddemo`.
Dùng Liquid Glass trên iOS 26+, nền mờ hệ thống từ iOS 17. Không truy cập tài khoản, plugin, thư viện hay dữ liệu của app chính.

- Chạm nút chỉnh ở góc phải. Giọt nước đổi màu, vòng tròn nửa sáng đổi kiểu kính trên iOS 26.
- Vuốt ảnh ngang để xem sáu cảnh. Nhấn phát để nghe 36 giây âm thanh môi trường tổng hợp của mỗi cảnh. Dùng tai nghe với âm lượng thấp khi thử.
- Cuộn xuống để xem thanh tab thu gọn trên iOS 26. Chạm mini player, vuốt ngang trên ảnh để đổi âm thanh, vuốt xuống để trở về.
- Chạm trái tim để lưu trên thiết bị. Tìm kiếm nhận tên cảnh hoặc địa điểm.

Chạy GitHub Actions **Zhinsound Liquid Glass demo** trên `build/night` hoặc dùng Xcode 26+, XcodeGen và `bash liquid-demo/build.sh device` trên macOS. Tệp `liquid-demo/build/ZhinGlass.ipa` cần ký trước khi cài. `bash liquid-demo/build.sh simulator` chạy kiểm tra giao diện. Ảnh bìa tạo riêng cho bản thử. Để tạo lại tiếng môi trường dùng `python3 liquid-demo/ambience.py` với NumPy, SciPy và FFmpeg.

Ví dụ API tham khảo từ [LiquidGlassCheatsheet](https://github.com/GonzaloFuentes28/LiquidGlassCheatsheet/tree/415c5e4b88c52fc49122e0e34fe23f8140ee66ca) của Gonzalo Fuentes (MIT). Mã ứng dụng viết riêng theo giấy phép AGPL-3.0-or-later của dự án.

## Thử bố cục trong trình duyệt

Từ thư mục gốc của dự án, chạy `python3 liquid-demo/web/prepare.py` rồi `python3 -m http.server 8080 --bind 127.0.0.1 --directory liquid-demo/build/web`. Mở http://127.0.0.1:8080/. Bản web dùng CSS để mô phỏng độ mờ và chuyển động, tự lưu mục yêu thích ở trình duyệt. Muốn thử vật liệu và phản hồi chạm do iOS 26 dựng, dùng bản IPA.
