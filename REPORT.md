# Báo cáo Zhinsound iOS

### 62. Phát hành riêng Zhinsound 1.0.1 · Build 28

- [GitHub Actions](https://github.com/zhengzhin07/Zhinsound/actions/runs/52486936115) đã hoàn thành cả hai tác vụ. [Gói arm64 cơ sở](https://github.com/zhengzhin07/Zhinsound/actions/runs/52486936115/artifacts/18135306527) không chứa video riêng. [Mã nguồn build](https://github.com/zhengzhin07/Zhinsound/actions/runs/52486936115/artifacts/18134692481) và [kết quả trên giả lập](https://github.com/zhengzhin07/Zhinsound/actions/runs/52486936115/artifacts/18133770685) được lưu kèm.
- Chủ dự án tải `Zhinsound-unsigned-1.0.1.ipa` qua liên kết Cloud riêng của bản 28 đã gửi. Phiên bản ký là 1.0.1, số bản dựng 28, bundle `app.zhinsound.player`, iOS 15.0 trở lên. Đã kiểm tra 90 tệp gốc và bản sao video riêng chính xác từng byte. Máy chủ trả đúng tệp qua HTTP 200 và 206. Liên kết 27 vẫn hoạt động.
- Dung lượng 67.030.218 byte. SHA-256 `95a5b9909d861b4978f4a87b1f6d02a2b5b8c32dec12b75c62f46a47d991b1d0`. Kết quả và giới hạn kiểm thử ở mục 61.

### 61. Kiểm tra Build 28 trên giả lập

- Mã [436d1cb](https://github.com/zhengzhin07/Zhinsound/tree/436d1cb72421a7e80369b2db370cad47485c9dae) đạt 317 kiểm thử JVM, không có lỗi hoặc bỏ qua, cùng 7 kịch bản kiểm tra nguồn ngoại tuyến. Qua proxy thật với máy chủ thử nghiệm, hai lần đã chuẩn bị nhận byte đầu sau 122 và 113 ms. Hai lần chưa chuẩn bị mất 574 và 542 ms. Kết quả này không đo tốc độ dịch vụ nhạc bên ngoài.
- [Kiểm tra iOS](https://github.com/zhengzhin07/Zhinsound/actions/runs/52486936115/job/162375183400) thành công. Trên iPhone 17 Pro Max giả lập, từ chạm nút ở Trang chủ đến trạng thái PLAYING với WAV đã lưu mất 191 ms trong lượt này. Tua đến 12.000 ms rồi lùi về 2.000 ms đúng vị trí. Ở phép đo khác, từ khi nạp URL WAV chưa lưu trên máy chủ nội bộ có độ trễ 150 ms tới thông báo vị trí phát dương đầu tiên mất 1.041 ms. Không bao gồm tìm nguồn, không đo âm thanh ra loa. Hai phép đo có mốc bắt đầu và kết thúc khác nhau.
- [26 ảnh và tệp kết quả](https://github.com/zhengzhin07/Zhinsound/actions/runs/52486936115/artifacts/18133770685) của iPhone SE và 17 Pro Max. Cả hai tự chuyển bài 01 sang 02, tải 94 mục Zing từ bản lưu. Kiểm tra xem hết và chạm bỏ qua intro bằng video mẫu thành công. Chưa chạy trên iPhone thật.

### 60. Zhinsound 1.0.1 · Build 28, giảm thời gian chờ khi chọn nhạc

- Trên iOS, dùng những trang đã tải của album, playlist, bài đã thích và danh sách nghệ sĩ. Giữ vị trí, thứ tự và con trỏ phân trang. Trang chủ dùng thông tin đã có, không cần đợi tìm lại tên bài. Hủy lựa chọn cũ khi chạm liên tiếp trong danh sách.
- Khi bật bộ nhớ đệm và không ở Jam, ứng dụng có thể hỏi nguồn âm thanh tích hợp đang chọn về tối đa ba bài hiện rõ sau 300 ms. Chỉ chuẩn bị đường dẫn, không lấy nội dung âm thanh trong bước này. Giới hạn 12 mục trong bộ nhớ, dùng tối đa một phút. Không ghi lịch sử từ lượt chuẩn bị. Xem [quyền riêng tư](PRIVACY_POLICY.md).
- Bài chưa chuẩn bị cũng lấy nguồn dự phòng sau 75 ms nếu nguồn chính còn chậm. Giới hạn hai nguồn đồng thời cho một bản thu. Hủy tra cứu thừa khi có kết quả. Trong năm phút, ưu tiên thử lại nguồn dự phòng đã phát có tiến độ, giữ nguyên nguồn chính. Giảm bộ đệm VLC cho phát tuần tự qua proxy và tệp máy, giữ nguyên cho HLS và DASH.
- Lần đo đầu trên Linux chạy qua proxy thật với dữ liệu mô phỏng. Máy chủ thử đợi 100 ms trước khi gửi, nguồn dự phòng đợi 350 ms sau khi được gọi. Hai lượt đã chuẩn bị mất 116 và 125 ms đến byte đầu, hai lượt tìm lại mất 552 và 541 ms. Đây là đo HTTP nội bộ. Cần đo riêng trên thiết bị và đường truyền thực.
- Kiểm tra tổng hợp `:composeApp:check` dừng khi Gobley cấu hình Rust cho Android vì không có NDK. Bộ kiểm thử JVM riêng chạy trong bản sao đã cấu hình cho Linux. Hai bài thử iOS dùng WAV im lặng có sẵn và WAV từ máy chủ cục bộ trễ 150 ms.

### 59. Đã xuất Zhinsound 1.0.1 · Build 27

- [GitHub Actions](https://github.com/zhengzhin07/Zhinsound/actions/runs/52465806858) thành công cả gói arm64 và kiểm thử giả lập từ [mã nguồn f0b4bc7](https://github.com/zhengzhin07/Zhinsound/tree/f0b4bc781b6ea5a0f61d111273b51fb315fabb5f). Xem 26 ảnh trong [Zhinsound-screens](https://github.com/zhengzhin07/Zhinsound/actions/runs/52465806858/artifacts/18124260904), nhất là `compact-home.png` và `large-home.png`.
- iPhone SE thế hệ 3 và iPhone 17 Pro Max giả lập chạy iOS 26.5 đều vào mục Zing MP3 và hiển thị 94 mục. Cả hai dùng bản lưu. Chưa xác nhận làm mới trực tuyến trên iPhone. Chỉ dùng dữ liệu danh mục Zing, không có dịch vụ phát trực tiếp của Zing. Những bản thu không khớp nguồn phát hoặc nguồn lời vẫn có thể thiếu.
- Kiểm tra nút Phát trên Pro Max bằng WAV im lặng trong bộ nhớ đệm đo được 261 ms đến trạng thái PLAYING. Tua đến 12.000 ms rồi lùi về 2.000 ms đều khớp. Kiểm tra chuyển bài tự động, xem hết intro và chạm bỏ qua video mẫu đã đạt. Chưa đo thời gian phát nhạc mạng hay đồng bộ từng bài trên thiết bị thật.
- [Gói gốc trên GitHub](https://github.com/zhengzhin07/Zhinsound/actions/runs/52465806858/artifacts/18124758810) không chứa video riêng. Tải `Zhinsound-unsigned-1.0.1.ipa` từ liên kết Cloud chủ dự án đã nhận để có intro. Tệp chưa ký, bundle `app.zhinsound.player`, iOS 15 trở lên. Đã kiểm tra 90 tệp gốc không thay đổi và chỉ bổ sung video. Đã thử tải trọn tệp và tải theo khoảng byte, các liên kết 24 và 26 vẫn hoạt động.
- Dung lượng 66.986.869 byte. SHA-256 `53543d594f95f990bd96fb8ba4403834b5c471fcd6af17d8714cfc8eebf47e59`.

### 58. Zhinsound 1.0.1 · Build 27, hiển thị Zing khi mạng lỗi

- Trong [lượt chạy bản 26](https://github.com/zhengzhin07/Zhinsound/actions/runs/52453357053), bài mẫu vào trạng thái phát sau 363 ms và hai mốc tua đều đúng. Kiểm thử iOS đạt nhưng ảnh Pro Max không có bộ lọc Zing.
- Thêm danh sách dự phòng chỉ gồm tên, mã, hạng, nghệ sĩ, thời lượng và địa chỉ ảnh, trang nguồn. Khi bảng xếp hạng trực tuyến không tải được, app ghi rõ “Bảng xếp hạng lưu sẵn” và có thể kéo xuống để thử lại. Không đóng gói nhạc, ảnh, lời hoặc tài khoản trong danh sách.
- Giả lập phải chọn được bộ lọc Zing, xác nhận danh sách có dữ liệu, ghi chế độ trực tuyến hoặc lưu sẵn và chụp lại màn hình. Xác minh IPA phải tìm thấy tệp dự phòng và bản dịch.
- 307/307 ca JVM đạt, bao gồm đối chiếu 94 mục sau lọc với dữ liệu công khai vừa thu thập. Cả 7 kịch bản plugin ngoại tuyến đạt.

### 57. Kiểm tra biên dịch Kotlin/Native

- Lượt đầu bản 26 phát hiện lệnh đóng luồng gzip dùng hàm mở rộng JVM. Đã nhập rõ `okio.use` như các luồng âm thanh hiện có để hỗ trợ cả iOS. Giữ nguyên bộ kiểm thử và số phiên bản.

### 56. Kiểm tra iOS bản 25 và chuyển sang bản 26

- [GitHub Actions bản 25](https://github.com/zhengzhin07/Zhinsound/actions/runs/52440859839) đạt các kiểm thử giả lập và iosSimulatorArm64Test. Trong lần chạy với WAV im lặng đã lưu cục bộ, từ lúc chạm đến trạng thái PLAYING là 316 ms, tua tới 12.000 ms rồi lùi 2.000 ms được xác nhận. Cả hai kích thước đều chuyển bài tự động. Cả bỏ qua và xem hết intro đều đạt với video mẫu.
- Đã kiểm tra gói arm64 bản 25 trên macOS. Bước tạo artifact báo ENOTFOUND, không có bản tải IPA 25. Bản 26 bao gồm toàn bộ thay đổi và thử lại tối đa hai lần khi tải đầu ra lên GitHub. Lỗi ở lần cuối vẫn làm tác vụ thất bại.

### 55. Zhinsound 1.0.1 · Build 26, kiểm tra nguồn Zing

- 306/306 ca JVM đạt trên Linux gồm 305 ca kiểm thử trong kho và một lần đọc dữ liệu công khai vừa lưu cục bộ. Bảy kịch bản plugin ngoại tuyến đều đạt.
- 94/100 mục qua bộ lọc tiêu đề tiếng Việt trong lần đọc này, cả 94 có ảnh và thời lượng. Đã thử cả phản hồi nén gzip lẫn văn bản. Danh mục sẽ thay đổi theo nguồn. Không tải nhạc hay lời bài hát trong kiểm thử.

### 54. Thêm nguồn danh mục Zing MP3 cho bản tiếp theo

- Máy chủ mặc định của [le-dat/zingmp3](https://github.com/le-dat/zingmp3) trả 503 Service Suspended và bản demo trả 404. Ứng dụng không gửi yêu cầu phát, lời hay thông tin đăng nhập tới máy chủ này.
- Đọc dữ liệu MusicPlaylist công khai của [#zingchart](https://zingmp3.vn/zing-chart), lọc tiêu đề tiếng Việt, giữ hạng nguồn, ảnh và thời lượng. Bộ lọc Zing MP3 hiện khi có dữ liệu. Hai nguồn bảng xếp hạng tải độc lập, có bộ nhớ đệm riêng.
- Chọn một bài dùng quy trình khớp bản thu và phát hiện có của Zhinsound. Chưa có nguồn phát âm thanh trực tiếp từ Zing. Giữ nguyên phần plugin ẩn.

### 53. Zhinsound 1.0.1 · Build 25, kết quả cục bộ

- 303/303 kiểm thử JVM trong 38 lớp đạt trên bản sao Linux ngoại tuyến, không bỏ qua ca nào. Lần đầu phát hiện lỗi sao chép đoạn dữ liệu qua ranh giới khối khi nguồn bỏ qua Range. Đã sửa và chạy lại cả nhóm, thêm kiểm tra thanh tua.
- Kiểm tra cú pháp Swift, tập lệnh và khóa tài nguyên tiếng Việt đạt. Lệnh Gradle toàn dự án trên Linux bị chặn khi Gobley tìm Android NDK. Tiếp tục build iOS và kiểm tra riêng trên macOS.
- Dữ liệu thử là dữ liệu tổng hợp. Không dùng các số đo này để khẳng định tốc độ của nguồn nhạc trực tuyến.

### 52. Zhinsound 1.0.1 · Build 25, thay đổi đang kiểm tra

- Chạm bất kỳ đâu trên intro để vào app, kể cả khi bật VoiceOver qua thao tác kích hoạt. Nếu không chạm, giữ chuyển cảnh cuối video. Video riêng vẫn nằm ngoài Git.
- Trang chủ dùng dữ liệu bảng xếp hạng nếu chưa khớp danh mục sau 180 ms. Trang chủ và Tìm kiếm bắt đầu tìm URL khi chọn bài. Sau 250 ms có thể chạy thêm một nguồn âm thanh dự phòng. Mỗi bài có tối đa hai lượt tra đồng thời, chỉ ghi kết quả thắng.
- Thanh tua giữ vị trí người dùng chọn trong lúc chờ VLC. Hủy thao tác kéo không gửi lệnh tua. Sửa đọc đoạn cuối tệp và nguồn trả cả tệp dù đã yêu cầu một đoạn. Nguồn trực tiếp hoặc không hỗ trợ tua vẫn có giới hạn.
- Lời bám mốc VLC và dừng khi âm thanh chưa tiến. LRCLIB tra thêm bản khớp tên, nghệ sĩ và thời lượng. Thêm Lyrics.ovh cho lời văn bản khi các nguồn trước không có kết quả. Trong bánh răng của màn Lời bài hát, nhấn + để hiện lời muộn hơn 100 ms riêng từng bài hoặc thử nguồn khác.
- Đã bổ sung kiểm thử mẫu cho tua, đổi nguồn và thời gian hiển thị lời. Chưa xác nhận trên iPhone thật.

### 51. Đã xuất Zhinsound 1.0.1 · Build 24

- [GitHub Actions](https://github.com/zhengzhin07/Zhinsound/actions/runs/52416271665) đã hoàn tất cả [đóng gói iPhone](https://github.com/zhengzhin07/Zhinsound/actions/runs/52416271665/job/162140704385) và [mô phỏng](https://github.com/zhengzhin07/Zhinsound/actions/runs/52416271665/job/162140704715). Trong Artifacts có `Zhinsound-source`, `Zhinsound-screens` với 26 ảnh, và `Zhinsound-unsigned-1.0.1-base`. Giải nén gói base một lần để lấy IPA công khai không có video riêng.
- Bản Cloud riêng giữ nguyên nội dung 89 mục của bản nền và thêm duy nhất video intro của chủ ứng dụng. Đã tải thử đầy đủ và theo đoạn, đối chiếu với bản đóng gói. Tệp `Zhinsound-unsigned-1.0.1.ipa` có 66.965.920 byte, SHA-256 `828829b90188d0f99c85693710da7ecb04d1b8badb0d689c26b67bca9bc20f95`. iOS 15+, arm64, phiên bản 1.0.1, số build 24, Bundle ID `app.zhinsound.player`, có chế độ âm thanh nền. Khi cập nhật bằng LCSign cần dùng cùng định danh và chữ ký phù hợp với bản đang cài. [Hướng dẫn](zhinsound-build/README.md).
- Đã chạy lại trên mã phát hành 291 kiểm thử JVM, 7 kịch bản Zipline, kiểm thử iOS và thao tác chạm nút Phát trên mô phỏng. Bộ kiểm tra toàn dự án trên Linux bị chặn do thiếu Android NDK. Chưa thử ký LCSign và phát bài thương mại từ các dịch vụ bên ngoài trên thiết bị thật. Phạm vi và kết quả chi tiết ở mục 48–50.

### 50. Kết quả kiểm tra nút Phát trên iOS 26.5

- [XCUITest và kiểm thử Kotlin iOS](https://github.com/zhengzhin07/Zhinsound/actions/runs/52416271665/job/162140704715) đã qua trên mã [511595c](https://github.com/zhengzhin07/Zhinsound/commit/511595cbaaea5646b03a6d19375925870c682c30). XCUITest trên iPhone 17 Pro Max mô phỏng đã chạm trực tiếp `zhin-play-button`, tìm thấy điều khiển lời của trình phát mở rộng và ghi nhận `tap=played` khi VLC phát qua cổng 14769 vượt 200 ms. Mẫu tắt tra cứu danh mục để thử đúng nhánh thiếu kết quả, dùng tệp im lặng từ bộ nhớ đệm.
- Với kịch bản tự chuyển bài riêng, iPhone SE 3 dùng cổng 14769. Máy 17 Pro Max bị giữ cổng 14769 nên dùng 57476. Cả hai đều phát 01 qua máy chủ HTTP của ứng dụng rồi chuyển sang 02. Ảnh `compact-player.png` và `large-player.png` trong gói `Zhinsound-screens` đều hiện bài 02 ở giây 12. Phân vị 95 của 150 khoảng khung hình là 16,67 ms trên cả hai máy, số khoảng trên 33 ms là 0 và 1. Không thể suy ra độ phủ nhạc hay kết quả ký LCSign từ các bài thử này.

### 49. Nhấn Phát nhưng trình phát không hiện · Build 24

- Trước đây trang chủ bỏ thao tác nếu hai danh mục không trả bản khớp. Chế độ tự mở trình phát toàn màn hình chỉ có trong bài thử. Đã gắn nút Phát riêng, báo trạng thái tải và kết nối thao tác chọn bài với màn Đang phát. Khôi phục hàng chờ tạm dừng, thêm cuối hàng hoặc tự chuyển bài không yêu cầu mở toàn màn hình.
- Giữ kết quả danh mục khi khớp. Nếu thiếu hoặc chậm hơn 3,5 giây, chuyển thông tin thật từ bảng xếp hạng Việt Nam vào bộ tìm âm thanh. Mã bài có tiền tố riêng để tránh nhầm với ID video. Địa chỉ trang thông tin không được phát như âm thanh. Nếu nguồn thiếu bản ghi, bài có thể không phát được.
- Đã qua 291 kiểm thử JVM trong 34 lớp và bảy lượt kiểm tra Zipline. Bỏ mã tự mở màn hình dành riêng cho phép thử. Thêm kịch bản XCUITest chạm Phát trên thẻ đầu Trang chủ với tệp WAV im lặng, kiểm tra giao diện mở và vị trí phát vượt 200 ms. Đang chờ kết quả trên iOS.

### 48. Sửa đường phát của Zhinsound 1.0.1 · Build 24

- Tái hiện trên mã bản 23 khi cổng mặc định bận. Máy chủ thực sự nghe ở 45505 nhưng hàng chờ trỏ tới 37645. Hàng chờ nay đợi cổng thực, sửa liên kết cũ khi khôi phục và lấy bài hiện hành trực tiếp nếu yêu cầu HTTP đến trước cập nhật danh sách. Chưa có log trên máy người dùng để khẳng định đây là nguyên nhân duy nhất.
- Khi nhận HTML, JSON, tệp rỗng hoặc lỗi HTTP, luồng GET có thể đổi nguồn và chuyển giữa tệp thường và HLS/DASH. Kết quả lỗi cũ không loại nhầm nguồn vừa đổi. Ghép tên Việt có hoặc không dấu, giữ kiểm tra phiên bản và ưu tiên ID video trùng khớp. Không thay cài đặt nguồn toàn app. Xử lý trường hợp VLC kết thúc khi chưa tiến được giây nào. Giữ 15 gói cùng hai nguồn tích hợp và tiếp tục ẩn mục thêm plugin.
- Lượt đầu qua 289 kiểm thử trong 34 lớp JVM gồm hồi quy cổng, khôi phục hàng chờ, trả dữ liệu sai và thay đổi giao thức. Dùng máy chủ loopback và dữ liệu thử tự tạo. Đã bổ sung phép thử chờ cổng khi máy chủ chưa sẵn sàng. Bộ kiểm tra toàn dự án tại Linux dừng khi Gobley tìm thư viện Android NDK. Chạy lại trên bản sao JVM ngoại tuyến, tách khỏi cấu hình Android. Mô phỏng iOS sẽ dùng VLC đọc WAV im lặng qua máy chủ thực của app và chuyển sang tệp 02. Chưa xác minh nguồn phát trực tuyến trên iPhone.

### 47. Đã xuất Zhinsound 1.0.1 · Build 23

- [Mã ứng dụng 9d58a90](https://github.com/zhengzhin07/Zhinsound/tree/9d58a90bac20579ec74f318786c38b2a1aa4be39) trên nhánh `build/night`. [Tác vụ đóng gói iPhone](https://github.com/zhengzhin07/Zhinsound/actions/runs/52346108671/job/161901849339) thành công. Mở [Artifacts](https://github.com/zhengzhin07/Zhinsound/actions/runs/52346108671) rồi tải `Zhinsound-unsigned-1.0.1-base` và giải nén một lần. Mã nguồn đi kèm là `Zhinsound-source`. Gói nền công khai không chứa video riêng.
- Bản riêng của chủ ứng dụng là `Zhinsound-unsigned-1.0.1.ipa` có intro, 66.946.478 byte, SHA-256 `96225048a5391029a143795b34bee87de8cc749064453bec93d64dec00ea19c6`. Giữ đủ 89 mục trong bản nền, chỉ thêm video. Đã đối chiếu tệp tải xuống đầy đủ và theo đoạn. Bản arm64 dành cho iOS 15 trở lên, Bundle ID `app.zhinsound.player`, phiên bản 1.0.1, số build 23. Cần ký trước khi cài. [Hướng dẫn đóng gói và ký](zhinsound-build/README.md).
- Lượt mô phỏng chung bị hủy khi xếp hàng. [Kiểm thử riêng cùng mã](https://github.com/zhengzhin07/Zhinsound/actions/runs/52349137637) đã qua bộ kiểm thử Kotlin iOS và chụp 26 ảnh trong gói `Zhinsound-screens`. Ảnh `compact-plugins.png` và `large-plugins.png` cho thấy đường dẫn cũ mở Cài đặt. Trang chào chỉ còn Chào mừng và Giao diện. Đã kiểm tra nhóm Phát lại, hai bản dịch và sự vắng mặt của năm nhãn trình cài trong tài nguyên IPA.
- iPhone SE 3 và 17 Pro Max mô phỏng iOS 26.5 đều nạp 15 gói, giải mã ảnh, chạy intro kiểm thử và tự chuyển từ tệp im lặng 01 sang 02. Phân vị 95 là 16,67 ms, không có khoảng trên 33 ms trong 150 khoảng khung hình mỗi máy khi kiểm tra màn Đang phát.
- Có 17 plugin tính cả hai nguồn tích hợp. Khi cài mới, năm dịch vụ âm thanh có thể được thử theo lượt. Hai máy chủ riêng chỉ được dùng khi có cấu hình. Plugin ghi lịch sử không tự bật. Xem [quyền riêng tư](PRIVACY_POLICY.md) và [ghi công](iosApp/iosApp/NOTICE.txt). Chưa xác minh ký LCSign, thiết bị thật, phát trực tuyến và lời của từng bài. Không thể suy ra mức phủ nhạc từ kết quả thử ngoại tuyến.

### 46. Zhinsound v1.0.1 · Build 23 · Gỡ trình cài plugin trên iOS

- Thay bản 22 đang chạy bằng lượt build mới trên `build/night`. Giữ 15 gói, hai nguồn tích hợp, cơ chế đổi nguồn riêng cho từng vai trò và dữ liệu cũ.
- Xóa màn nhập URL GitHub, chọn tệp và mục Thêm plugin khỏi giao diện iOS. Đường dẫn cũ mở Cài đặt. Bỏ bước cài nguồn khi chào lần đầu và lời mời cài khi thiếu nguồn. Sửa chỉ mục tìm kiếm, nhóm cài đặt và lời nhắc khi lỗi phát.
- Đạt 230 kiểm thử JVM thuộc 27 lớp và bảy lượt kiểm tra ngoại tuyến với Zipline. Đã soát cú pháp Swift, tài nguyên tiếng Việt và tiếng Anh. Tác vụ đóng gói kiểm tra lại các khóa giao diện trên IPA và tất cả gói nguồn. Chờ kết quả Xcode, mô phỏng và tệp phát hành.

### 45. Zhinsound v1.0.1 · Build 22 · Mở rộng nguồn

- Thêm SoundCloud, QQ Music Metadata, CN Metadata, Jellyfin, ListenBrainz, LastFM và TwinScrobble. Tổng cộng 15 gói đã xác minh cùng NewPipe và LRCLIB có sẵn. Đối chiếu được 15 trong 18 mục của danh sách tham chiếu. Hai nguồn bổ sung là YouTube Audio và Piped. Loại hai gói Montanha thiếu quyền WebView hợp lệ và gói Lossless Sources phụ thuộc tài khoản chia sẻ.
- Ẩn plugin kèm sẵn trong trình quản lý và danh sách lựa chọn. Giữ chức năng thêm bằng tệp và URL GitHub. Phát trực tuyến tự chuyển nguồn theo từng bài. Năm nguồn âm thanh khả dụng để thử khi mới cài, hai nguồn Piped và Jellyfin cần cấu hình từ trước. Không tự bật gửi lịch sử nghe. Xem [quy tắc và giới hạn](zhinsound-build/README.md) và [quyền riêng tư](PRIVACY_POLICY.md).
- Cập nhật phần đối chiếu bản thu, chuyển nguồn lời, hủy yêu cầu khi đổi bài và tránh hiển thị lời của bài trước. Sửa trường hợp Piped ghi thiết lập mặc định khiến lần mở thứ hai bị nhận nhầm là đã có máy chủ.
- Sửa thứ tự đóng các dịch vụ tạm trước khi dừng Zipline. Chạy lại cùng bộ kiểm thử, số cảnh báo đóng dịch vụ giảm từ 412 xuống 0.
- 229 kiểm thử JVM đạt, không bỏ qua kiểm thử nào trong 27 lớp đã chọn. Bảy lượt chạy Zipline ngoại tuyến đạt, gồm cài mới, đổi nguồn, gỡ, mở lại và nâng từ tám lên 15 gói với lựa chọn Spotify được giữ nguyên. Môi trường Linux dùng cấu hình JVM riêng vì thiếu Android NDK cho tác vụ đa nền tảng. Chưa kiểm tra phát trực tuyến hoặc ký trên iPhone thật.

### 44. Zhinsound v1.0.1 · Build 21 · Đã xuất IPA

- [Tác vụ iPhone](https://github.com/zhengzhin07/Zhinsound/actions/runs/52327396516/job/161837338077) thành công với mã [c5778a8](https://github.com/zhengzhin07/Zhinsound/tree/c5778a8612fd1d63cf362fd1f95cbacfb2638fd7). Đối chiếu 82 mục trong bản nền, chỉ bổ sung video riêng. SHA-256 của bản có intro là `8b4d945dce782a90b74f36c6877b5046e089d423981456cf467df0be1127f125`.
- Tác vụ mô phỏng chung bị hủy trong hàng chờ. [Tác vụ mô phỏng riêng cùng mã](https://github.com/zhengzhin07/Zhinsound/actions/runs/52330322807) đã đạt trên iPhone SE 3 và iPhone 17 Pro Max chạy iOS 26.5. Đã kiểm tra cài plugin, giao diện, intro thay thế và tự chuyển bài 01 → 02 bằng tệp im lặng. Phân vị 95 khoảng khung hình là 16,67 ms trên hai máy.

### 43. Zhinsound 1.0.1 · Build 21 · Tích hợp

- Bổ sung YouTube Audio 0.1.2, Piped 0.0.12, Bilibili Audio 0.10.4 và JioSaavn 0.2.0. Tám gói được kiểm tra mã băm và ẩn khỏi trình quản lý. Giữ nút thêm tệp và URL GitHub.
- Thử nguồn âm thanh theo bài, tách lựa chọn của người dùng và hàng chờ. Piped cần máy chủ đã cấu hình. Không tự gán máy chủ bên ngoài.
- Thanh tua và ba nút trên màn Lời bài hát dùng SwiftUI Liquid Glass trên iOS 26, vật liệu dự phòng và VoiceOver. Thêm cảnh lyrics vào phép thử mô phỏng.
- Đã nạp đủ tám gói qua bốn lần chạy JVM ngoại tuyến. Bản kiểm thử đầu thiếu danh sách hậu tố công cộng cho Bilibili. Đã kèm bản chính thức trong tài nguyên và giữ kiểm tra quyền. Chưa xác minh nghe trực tuyến hoặc ký LCSign.
- Đạt 221 kiểm thử JVM có mục tiêu trong cấu hình Linux tách Android. Tác vụ toàn nền tảng :composeApp:check dừng ở cấu hình RustAndroidTarget vì máy này thiếu Android NDK. Swift đã qua kiểm tra cú pháp, chờ Xcode và mô phỏng iOS.

### 42. Zhinsound v1.0.1 · Đã xuất IPA build 20

- Mã ứng dụng ở [ffe4800](https://github.com/zhengzhin07/Zhinsound/tree/ffe48003279544e7bb7a2e223825b4e64dd018ba). [Tác vụ iPhone](https://github.com/zhengzhin07/Zhinsound/actions/runs/52305170239/job/161762000069) đã thành công. Trong Artifacts, tải Zhinsound-unsigned-1.0.1-base và giải nén một lần. Bản nền công khai không có video riêng. Hướng dẫn thêm intro nằm trong [zhinsound-build/README.md](zhinsound-build/README.md).
- Tệp Cloud riêng `Zhinsound-unsigned-1.0.1.ipa` có 61.500.680 byte. Đã đối chiếu nguyên vẹn 76 mục trong gói nền, chỉ thêm video của chủ ứng dụng. Phiên bản ký 1.0.1, số build 20, mã ứng dụng `app.zhinsound.player`, arm64 iOS 15 trở lên. SHA-256 bản có intro là `9130ec4c5638824c93fd989d7ca56547f9d1dc44c9513e793113ecddea1e3d0a`. Tải đầy đủ và theo đoạn đã qua kiểm tra.
- 208 kiểm thử JVM đạt. Tác vụ mô phỏng chung bị hủy khi xếp hàng. [Kiểm thử riêng và ảnh trên hai cỡ iPhone](https://github.com/zhengzhin07/Zhinsound/actions/runs/52313456511) cùng mã ứng dụng đã thành công, gồm bộ Kotlin iOS và kiểm thử chuyển bài từng lỗi. Xem gói Zhinsound-screens.
- iPhone SE 3 và iPhone 17 Pro Max mô phỏng iOS 26.5 đều nạp bốn gói, giải mã bìa, phát hết video thử, hoàn tất chuyển cảnh và chuyển tự nhiên 01 sang 02 bằng VLC. Trên 150 khoảng khung hình của màn Đang phát mỗi máy, phân vị 95 là 16,67 ms. SE có một khoảng trên 33 ms, Pro Max có 0.
- Chưa chạy trên iPhone thật hoặc ký bằng LCSign. Máy mô phỏng dùng clip kiểm thử và âm thanh im lặng. Chưa xác nhận phát trực tuyến, lời đồng bộ, video do nguồn cấp, đổi nguồn trực tuyến hoặc hiển thị thực tế trên màn hình khóa. Tác vụ riêng của ứng dụng SwiftUI cũ nêu tại mục 40 vẫn chưa đạt.

### 41. Kiểm tra iOS với máy Mac ARM

Ba tác vụ mô phỏng macOS 15 của build 20 bị hủy khi chưa được cấp máy. Chuyển riêng quy trình kiểm thử sang macOS 26 và kiểm tra số build. Vẫn dùng nguyên mã ứng dụng `ffe4800`. Lượt xuất IPA riêng trên macOS Intel đang chạy.

### 40. Zhinsound v1.0.1 · Build 20

Lượt mô phỏng 52296768507 của bản 19 đã chạy trên iPhone SE 3 và iPhone 16 Pro Max, iOS 26.2. Đã kiểm tra intro, hiệu ứng kết thúc, giải mã ảnh bìa, chuyển bài và bốn gói dịch vụ. Phát hiện 1 lỗi trong 481 kiểm thử Kotlin iOS. Lọc tất cả đề xuất theo tên tiếng Việt đã làm hỏng chuyển tiếp sau bài do người dùng tự chọn ở danh mục quốc tế. Bản 20 chỉ áp dụng quy tắc lọc tiếp nối cho hàng chờ tiếng Việt. Trang chủ vẫn chọn nhạc Việt.

Bổ sung kiểm thử chọn lọc theo bài đang phát. Giữ nguyên kiểm thử phát hiện lỗi. Cả 208 kiểm thử JVM mục tiêu qua. Đã bỏ chip Thêm plugin bị trùng, giữ một mục cài đặt và Việt hóa dấu phân cách. Tên IPA và phiên bản 1.0.1 được giữ nguyên. Bài UI của dự án SwiftUI cũ ZhinsoundOnline chạy riêng ở 52292545704 không tìm được nút bật plugin. Tệp IPA dùng iosApp của dự án Kotlin.

### 39. Kiểm tra bản ký 1.0.1

Commit `ca7fabb` đã qua 207 kiểm thử JVM, không bỏ qua ca nào. Lần chạy GitHub Actions `52293189324` đang đóng gói bản iPhone. Tác vụ mô phỏng bị hủy trước khi nhận máy Mac nên dùng quy trình riêng để chạy lại cùng mã và xác nhận trường phiên bản trong gói mô phỏng.

### 38. Phiên bản hiển thị khi ký

Đồng bộ tên tệp `Zhinsound-unsigned-1.0.1.ipa` và CFBundleShortVersionString 1.0.1. Mục thông tin dự án đọc phiên bản từ chính gói iOS. Mã bản dựng 19 tách riêng. Dữ liệu 100 bài đã đối chiếu trả về 73 bài sau lọc, giữ nguyên thứ hạng. 207 kiểm thử JVM của lần sửa trước khi đổi tên đã qua.

### 37. Zhinsound v1.0.1 · Build 19 đang kiểm tra

- Cài đặt → Thêm plugin cho phép chọn tệp .smplug hoặc dán URL kho GitHub, thẻ phát hành hay gói .smplug trên GitHub Releases. Khi dán kho, ứng dụng tìm bản ổn định có gói cài đặt trong 30 bản phát hành gần đây. Vẫn phải xác nhận các quyền cho gói tự thêm. Liên kết mã nguồn Zhinsound nằm trong thông tin dự án.
- Ẩn các gói có sẵn khỏi danh sách quản lý trên iOS. Kiểm tra SHA-256 của bốn gói khi thiết lập. Cài mới chọn YouTube Music cho danh mục, SoundCloud Audio 0.1.0 cho âm thanh và Spicy Lyrics 0.1.2 cho lời. Giữ lựa chọn plugin tự thêm. Khi tra cứu từ Trang chủ không có kết quả hoặc SoundCloud gặp lỗi, app có thể thử danh mục còn lại (Spotify hoặc YouTube Music). Nếu không phát được, app chuyển tiếp khi còn bài trong hàng chờ. Hai danh mục dùng chung nguồn phát. Không bảo đảm có bản khớp hoặc lời cho mọi bài.
- Ảnh bìa trong MPNowPlayingInfoCenter. Có thể bật video tắt tiếng nếu nhà cung cấp đưa URL video trực tiếp hoặc có video cùng tên bên cạnh bài cục bộ. Mặc định hiển thị bìa. Các trang web chia sẻ nhạc không được coi là tệp video.
- Hàng điều khiển sử dụng SwiftUI Glass trên iOS 26. Các nút Compose trong danh sách, menu và hộp thoại dùng chất liệu trong mờ có viền, tôn trọng Giảm độ trong suốt. Giữ ảnh cuối trong lúc chuyển từ intro về Trang chủ. Chỉ cho thao tác sau khi cả clip và chuyển cảnh kết thúc.
- Bảng xếp hạng giữ hạng gốc của Top 100 Apple Music Việt Nam nên có khoảng cách giữa các số sau khi lọc. Lọc theo tên và thể loại, có thể bỏ sót bài Việt có tên tiếng Anh. Không hiện thời gian cập nhật. Tìm kiếm chủ động vẫn dùng toàn bộ danh mục.
- Tải gói nền chưa ký trong GitHub Actions → Build Zhinsound iOS → Artifacts → Zhinsound-unsigned-1.0.1-base khi đóng gói thành công. Video riêng chỉ được ghép cục bộ theo mục 33. Bốn ca khởi động và nạp dịch vụ ngoại tuyến đã qua. Chưa xác nhận phát trực tuyến hay màn hình khóa trên iPhone thật.

### 36. Zhinsound 6.3.0 · Build 18 đã xuất và kiểm tra

Mã nguồn ứng dụng ở commit `5a7b7e2`. Trong GitHub Actions, mở lượt `52272968303` để tải mã nguồn và tệp nền. Lượt `52275647259` chứa 24 ảnh cùng kết quả kiểm tra độc lập trong `Zhinsound-screens`.

- Bản iPhone đã qua kiểm tra arm64, iOS 15+, `app.zhinsound.player`, âm thanh nền, MobileVLCKit, hai gói nguồn nhạc, giấy phép và ghi công. SHA-256 bản nền trước khi thêm video là `9158b8d9cbd239f1d42c6847c60da0ecfaa397428399401c4b12e049aa95997b`. Lượt mô phỏng chung bị hủy khi xếp hàng. Lượt độc lập dùng cùng mã ứng dụng và đã thành công.
- Để tự đóng gói, giải nén tệp nền một lần, làm theo mục 33 để thêm video riêng và ký trước khi cài. Xác minh việc thêm video giữ nguyên 74 mục ban đầu. Đã thử tải đầy đủ và tải theo khoảng.
- 193 kiểm thử JVM qua, không bỏ qua ca nào. Bộ kiểm thử Kotlin trên iOS đã qua. iPhone SE thế hệ 3 và iPhone 16 Pro Max mô phỏng iOS 26.2 đều hiển thị và phát hết clip kiểm thử, tự chuyển bài 01 sang 02 bằng VLC, vượt kiểm tra nền trắng. Ảnh mini player, nhóm Phát lại và thanh AirPlay đã được xem lại.
- Mỗi máy đo 150 khoảng giữa các khung hình Compose ở màn Đang phát. Phân vị 95 là 16,67 ms trên cả hai máy. Có 1 khoảng trên 33 ms ở SE và 0 ở Pro Max. Chưa kiểm tra trên máy thật, phát trực tuyến dài, định tuyến AirPlay tới loa hoặc tua nền. Video riêng đã được giải mã cục bộ. Máy mô phỏng dùng thẻ thử H.264, không nhận video riêng.

### 35. Kiểm tra mô phỏng độc lập

GitHub hủy lượt mô phỏng chung khi chờ máy. Chạy riêng quy trình kiểm tra hai cỡ iPhone với bước kiểm tra Swift sớm cho intro và hai thư viện. Mã ứng dụng trùng với [bản xuất IPA](https://github.com/zhengzhin07/Zhinsound/tree/5a7b7e2).

### 34. Thu gọn Cài đặt theo ảnh của chủ dự án

- Trên iOS, bỏ hai dòng điều khiển từ xa, cổng proxy, Danh sách chặn, Máy chủ phòng, Logs và Report a problem khỏi Cài đặt. Ẩn tiêu đề Jam nhóm, Developers và đường vào cài đặt máy chủ từ màn Jam. Không thay giá trị cổng đang dùng, không xóa dữ liệu bài và nghệ sĩ đã chặn.
- Chỉ mục tìm kiếm có 8 nhóm. Thứ tự nhóm lọc và nội dung dùng chung một danh sách. Đã kiểm tra bố cục có thanh bên và danh sách từ khóa, gồm các nhóm còn lại sau Phát lại. Nhóm kiểm thử JVM đã qua 193/193, không bỏ qua ca nào. Đã bổ sung cảnh chụp riêng nhóm Phát lại trên hai máy mô phỏng.

### 33. Video mở đầu Zhinsound Snow v2

- Đưa nguyên tệp MP4 do chủ dự án cung cấp vào ứng dụng. Giữ khung hình 2560 × 1440 trên nền đen và giữ tiếng gốc ở 35% khi hệ thống cho phép. Tôn trọng chế độ im lặng và âm thanh khác. Dời việc đặt chế độ phát nhạc đến lúc phát nhạc.
- Chỉ phát khi mở mới. Không có nút hoặc cử chỉ bỏ qua, không dùng hẹn giờ để kết thúc. Khóa thao tác ở màn hình chính cho tới khi AVPlayer báo hết tệp. Tạm dừng lúc app mất trạng thái hoạt động và tiếp tục khi quay lại. Nếu tệp bị thiếu hoặc giải mã thất bại, vẫn cho phép vào app. Giảm chuyển động chỉ bỏ hiệu ứng chuyển màn.
- Tệp riêng không được đưa lên kho công khai. GitHub xuất bản nền chưa ký, không kèm video. Mô phỏng tạo thẻ thử H.264 chạy 187 khung, kiểm tra hiển thị ở giây thứ 4 và nhận sự kiện kết thúc. Để tự đóng gói, đặt MP4 tại `iosApp/iosApp/ZhinsoundSnow.mp4` trên máy riêng, rồi chạy `python3 zhinsound-build/package_intro.py base.ipa final.ipa` trước khi ký. Công cụ kiểm tra từng byte của video trong bản cuối.
- Lần đóng gói trước khi thêm intro bị lỗi tải chỉ mục CocoaPods. Cả hai đường build dùng chung bước cài có tối đa ba lần thử. Đang chờ kết quả của bản có video.

### 32. Kiểm tra và sửa lần hai vùng điều khiển Đang phát

[Kiểm thử iOS lần đầu](https://github.com/zhengzhin07/Zhinsound/actions/runs/52263013807/job/161621263199) đã qua trên iPhone SE thế hệ 3 và iPhone 17 Pro Max mô phỏng iOS 26.5. Ảnh Cài đặt có mini player cho thấy hiệu ứng kính phía trên tab. Cả hai máy tự chuyển 01 → 02 bằng VLC. Trong 150 khoảng khung hình khi Đang phát, p95 là 16,67 ms, số khoảng trên 33 ms lần lượt là 1 và 2. Đây là số đo nhịp khung Compose trên mô phỏng, không phản ánh toàn bộ thao tác cuộn hay máy thật.

Ảnh đầu cho thấy một ô trắng 44 pt ở nút AirPlay. Đưa bộ chọn AirPlay của Apple vào cùng lớp kính SwiftUI với Lời bài hát và Danh sách chờ, dùng cùng chất liệu cho nút phát. Khi kéo hoặc mở bảng khác, lớp nút iOS sẽ nhường thao tác cho bảng đang hiện. Thêm kiểm tra điểm ảnh đúng vùng trắng trên cả hai kích thước. Bản cài đặt cần được xuất lại sau sửa đổi này.

### 31. Zhinsound 18 · Làm mới, phát tiếp và kính iOS

- Giữ bundle `app.zhinsound.player`. Mini player và tab dùng chung `ZhinCapsule` đặt trên trang Compose, kính gốc iOS 26 và vật liệu mờ ở bản cũ. Giữ thao tác vuốt, ảnh bìa, vòng tiến độ và điều khiển. Nút trong trình phát mở rộng chỉ dùng nền của trình phát. Kéo làm mới Trang chủ hiển thị vòng xoay.
- SettingsKit lập chỉ mục 10 nhóm cài đặt, hỗ trợ tiếng Việt không dấu. LiquidGlassKit cung cấp ô tìm kiếm và nút lọc nhóm trên iOS 17 trở lên. Danh sách giữ các điều khiển gốc. Xem phiên bản nguồn và hai giấy phép MIT trong `iosApp/iosApp/NOTICE.txt`.
- Bài trên Trang chủ dùng hàng chờ nạp dần. Khi hết hàng chờ, Phát liên tục có thể phát đề xuất tiếp theo nếu nguồn trả về bài hợp lệ. Xử lý tín hiệu kết thúc VLC một lần. Tách đồng hồ tiến độ khỏi cập nhật toàn trang, giảm số điểm ảnh nền chuyển động và ngừng vẽ nền khi bị che.
- Đã chạy 7 trường hợp tìm Cài đặt bằng Swift. Workflow kiểm tra bản thật và hai kích cỡ iPhone mô phỏng, gồm màn Cài đặt có mini player và phép thử chuyển giữa hai tệp im lặng chỉ tạo ở trình mô phỏng. Chờ kết quả trước khi kết luận về iOS. Chưa đo máy thật.

### 30. Đã xuất Zhinsound 6.3.0 build 17 cho iPhone

[IPA chưa ký](https://github.com/zhengzhin07/Zhinsound/actions/runs/52239469884/artifacts/18032010488) · [Mã nguồn cùng phiên bản](https://github.com/zhengzhin07/Zhinsound/actions/runs/52239469884/artifacts/18032270149) · [16 ảnh iPhone](https://github.com/zhengzhin07/Zhinsound/actions/runs/52241811444/artifacts/18028644645) · [Commit](https://github.com/zhengzhin07/Zhinsound/tree/4a3a101)

[Job thiết bị](https://github.com/zhengzhin07/Zhinsound/actions/runs/52239469884/job/161545636816) thành công. Máy mô phỏng ở lượt chung bị hủy khi xếp hàng, lượt độc lập ở mục 29 đã qua. Tải artifact về, giải nén một lần lấy `Zhinsound-unsigned-1.1.ipa`. Tệp Cloud có tên `Zhinsound-17.ipa` với cùng nội dung. Ký bằng hồ sơ hợp lệ trong LCSign. Khi cập nhật, giữ bundle đã dùng và cùng danh tính ký nếu hồ sơ cho phép.

- Đã xác minh arm64 iOS 15 trở lên, bundle gốc `app.zhinsound.player`, chế độ audio nền, MobileVLCKit, AGPL và ghi công. Gói YouTube Music 0.2.1 có 10 mô-đun, Spotify 1.1.0 có 12 mô-đun. Không kèm âm thanh demo.
- Đã đối chiếu bản Xcode và bản tải từ máy chủ Cloud. Tệp có 57.077.043 byte, SHA-256 `ccf498dcdcbbfc4db75735627885edf4fc5c5ef1d51e6a8cddd75928df7f8aa4`. Tải đầy đủ và tải từng phần thành công.
- Chạm thanh chỉnh góc trên bên phải Trang chủ để đổi kính. Chạm logo Zhinsound vào Cài đặt. Khi có bài đang phát, vuốt ngang mini player đổi bài trong hàng chờ, chạm hoặc vuốt lên mở trình phát.
- Cần kiểm chứng thực tế trên iPhone đã ký, gồm phát nhạc trực tuyến, điều khiển khóa màn hình và giao diện dự phòng iOS 15–18.

### 29. Kiểm tra lại sau khi sửa nền trắng

[Lượt kiểm tra độc lập](https://github.com/zhengzhin07/Zhinsound/actions/runs/52241811444) đã thành công với Xcode 26.3 và iOS 26.2. Mã ứng dụng khớp với `4a3a101`. Đã xem [bộ ảnh chụp](https://github.com/zhengzhin07/Zhinsound/actions/runs/52241811444/artifacts/18028644645) trên iPhone SE 3 và 16 Pro Max. Nút chỉnh kính đã mở qua đường gọi SwiftUI → Compose trên cả hai máy. Tỷ lệ điểm gần trắng trong các vùng kiểm tra hiện là 3,1–6,9%. Cả 16 lần mở đều có kết quả `ready generation=2` và bước kiểm thử Kotlin/iOS đã qua.

Phần mô phỏng kiểm tra dịch vụ danh mục, tìm kiếm, âm thanh và lời khởi tạo được. Chưa kiểm chứng phát trực tuyến, điều khiển khi khóa màn hình hoặc ký bằng LCSign trên iPhone thật.

### 28. Kiểm tra giao diện độc lập

Bản sửa ở `4a3a101` đã qua 179 kiểm thử JVM. Máy mô phỏng của lượt chạy chung bị hủy do hàng chờ macOS trong lúc máy xuất IPA vẫn hoạt động. Đã bổ sung workflow `Zhinsound glass review` để chạy lại cùng kịch bản mô phỏng và kiểm thử iOS trên máy macOS 15 với Xcode 26.3. Mã ứng dụng giữ nguyên.

### 27. Sửa khung trắng quanh các nút kính trên iOS 26

Mô phỏng ở lượt 52235046489 qua các kiểm tra khởi động, phản hồi nút và kiểm thử Kotlin. Khi xem ảnh đã phát hiện SwiftUI nằm trong phần bị khoét khỏi lớp Metal nên kính nhận nền trắng. Đưa riêng các nút SwiftUI lên trên lớp vẽ, đồng bộ giao diện tối và gỡ nút khỏi vùng tương tác khi mở trình phát, hàng chờ hoặc lời bài hát.

Đã thêm kiểm tra ảnh vùng thanh chỉnh trên Trang chủ và vùng thanh tab trong Thư viện. Cả bốn vùng ở ảnh lỗi trên SE và 17 Pro Max có 50–77% điểm sáng gần trắng, vượt ngưỡng 40%. Chờ lượt chạy xác nhận bản sửa.

### 26. Tách máy build IPA và máy kiểm tra giao diện

GitHub đã hủy hai lượt xếp hàng của bản 17 do thiếu máy macOS arm64. Chuyển riêng việc xuất IPA sang máy macOS 26 Intel tiêu chuẩn. Xcode vẫn biên dịch cho iPhone arm64, có bước kiểm tra kiến trúc tệp thực thi. Phần mô phỏng tiếp tục dùng máy Apple silicon.

### 25. Kiểm tra điều khiển và bố cục của build 17

Đã qua 179 kiểm thử JVM, không bỏ qua bài nào. Bản Linux dùng cùng mã nguồn ứng dụng, cấu hình Gradle riêng để không cần bộ công cụ Android. Đã kiểm tra điều khiển trình phát ở [320](zhinsound-build/qa/17/transport-320.png), [375](zhinsound-build/qa/17/transport-375.png) và [440](zhinsound-build/qa/17/transport-440.png) điểm, cùng mini player [thu gọn](zhinsound-build/qa/17/controls-175.png) và [đầy đủ](zhinsound-build/qa/17/controls-351.png). Đây là ảnh thành phần Compose với nền dự phòng trên JVM.

Đã tách kiểm tra cuộn và nút hàng chờ vì gọi ScrollToIndex trực tiếp từ ImageComposeScene làm kẹt trình tải chuỗi. Kiểm tra kích thước thật để xác nhận có thể cuộn, rồi dựng cùng chiều rộng với khung cao hơn để gọi cả nút phát và thêm vào hàng chờ. Dữ liệu thử là danh sách 66 mục từ mẫu bảng xếp hạng Việt Nam. Trạng thái của bản iOS theo [lượt chạy trên macOS](https://github.com/zhengzhin07/Zhinsound/actions/runs/52230865235).

### 24. Liquid Glass trên ứng dụng chính Zhinsound 6.3.0, build 17

Đã đối chiếu [ảnh bản thử](https://github.com/zhengzhin07/Zhinsound/actions/runs/52226575599/artifacts/18023747946) trên iPhone SE và 17 Pro Max. Thanh tab và cụm tùy chỉnh dùng SwiftUI qua UIKit. Chạm biểu tượng thanh chỉnh ở Trang chủ để đổi màu và độ trong. Chạm logo mở Cài đặt. Trên iOS 26 dùng Liquid Glass, các bản cũ dùng vật liệu mờ. Có chế độ nền đặc khi bật Giảm độ trong suốt.

Trang chủ lấy nhạc từ bảng xếp hạng Việt Nam hiện có, hỗ trợ phát và tạm dừng bài hiện tại. Mini player có tiến độ tròn và vuốt ngang. Trình phát giữ menu, lời, thiết bị, âm lượng và hàng chờ. Giữ bundle `app.zhinsound.player` và hai gói danh mục của ứng dụng. Bổ sung bước kiểm tra phản hồi khi mở bảng tùy chỉnh trên máy mô phỏng. Swift đã qua kiểm tra cú pháp. Đang chờ Xcode và kiểm thử.

### 23. Kiểm tra tệp xuất của demo

Xcode 26.6 đã biên dịch bản Release. Đã sửa lỗi trong bước kiểm tra arm64 bằng `lipo -archs` và sửa đường dẫn ZIP về `liquid-demo/build/ZhinGlass.ipa`. Đã kiểm tra cấu trúc đóng gói trên Linux, đang chạy lại trên máy Mac.

### 22. Demo cảm ứng trong trình duyệt

Đã thêm bản mô phỏng trong `liquid-demo/web` và hướng dẫn chạy riêng. Kiểm tra phát, tua, chuyển cảnh, màu kính, lưu và tìm kiếm trên Chromium ở 320, 390, 440 và 1366 px, WebKit Linux ở 320 và 390 px. Đã thử thêm thao tác vuốt ngang, mở và thu nhỏ trình phát trên hai trình duyệt. Bản web dùng CSS, vật liệu của Apple phải thử trên iOS 26. Máy chủ đã phản hồi đủ tài nguyên, hỗ trợ HTTP Range cho sáu đoạn âm thanh mẫu.

### 21. Bản thử riêng Zhin Glass

Thư mục `liquid-demo` chứa bản thử SwiftUI, tám thao tác chính gồm mở cụm nút, đổi kiểu kính, đổi màu, thu gọn tab, mở trình phát, tua, chuyển cảnh và lưu yêu thích. Âm thanh môi trường tổng hợp ngoại tuyến. Bundle riêng `app.zhinsound.liquiddemo` dành cho iOS 17+, kính hệ thống từ iOS 26. Không sửa trình phát hay IPA chính. Đã kiểm tra cú pháp Swift, chờ kết quả build và mô phỏng.

### 20. Đổi tên lại thành Zhinsound

Đã xuất IPA ở commit `7284c95`, [lượt chạy](https://github.com/zhengzhin07/Zhinsound/actions/runs/52205269106): [Zhinsound-unsigned-1.0](https://github.com/zhengzhin07/Zhinsound/actions/runs/52205269106/artifacts/18015994230), qua `verify_ipa.py`. SHA-256 `118f74449c8933b2843128e44229b0c7d831cc203fb2ff389c893fd28dc383f6`. Job simulator bị hủy trong lượt đầu, chưa có ảnh giao diện.

Theo yêu cầu, tên app, tệp `Zhinsound-unsigned-1.0.ipa`, workflow và artifact trên GitHub dùng tên Zhinsound. Bundle ID giữ nguyên. Các mục cũ giữ tên tại thời điểm ghi.

### 19. Giao diện mới: nền bìa chuyển động, thanh tua dày, lời lớn 

Nền bìa chuyển động lấy từ Sweet Lyrics (AGPL-3.0). Phong cách tham khảo YesPlayMusic: nền đen, lời chào theo giờ, nút viên thuốc trắng, thanh tua chứa thời gian. Lời cuộn theo lò xo, nhấn giữ để chép dòng. Cơ chế phát nhạc và hai plugin không đổi. Đổi icon theo ảnh người dùng gửi, thêm intro khi mở app, IPA tên `Zhinsound-unsigned-1.0.ipa`. Máy Linux chỉ kiểm tra được cú pháp SkSL, không tải được thư viện Gradle nên chưa biên dịch Kotlin tại chỗ.

### 18. Đã qua kiểm thử iOS và mở ứng dụng trên hai máy mô phỏng

Đã hoàn tất [lượt chạy macOS](https://github.com/zhengzhin07/Zhinsound/actions/runs/52154272339), cả device và simulator đều thành công sau khi GitHub cấp máy. GitHub đã chạy `:composeApp:iosSimulatorArm64Test`. Đã xác nhận 14 lần khởi chạy (7 cảnh trên mỗi thiết bị) và tín hiệu sẵn sàng của dịch vụ danh mục, âm thanh và lời. [Ảnh kiểm tra iOS và tệp devices.txt](https://github.com/zhengzhin07/Zhinsound/actions/runs/52154272339/artifacts/17998539460) có trong tệp ZIP. Thử nghiệm mô phỏng không đăng nhập và không phát nhạc. Chưa xác minh chất lượng ảnh từng bài, đồng bộ thực tế, phát nền và ký cài trên iPhone. Kết nối tới máy Cloud báo lỗi 502 sau khi xác minh IPA. Dùng liên kết GitHub ở phần 17 nếu máy chủ Cloud chưa sẵn sàng.


### 17. Đã xuất và kiểm tra IPA 16

Bản Release arm64 dùng commit [8fb1357](https://github.com/zhengzhin07/Zhinsound/commit/8fb1357085f8c8383e70985173b26ad043e3dfdd). Tải [IPA chưa ký trong ZIP](https://github.com/zhengzhin07/Zhinsound/actions/runs/52154272339/artifacts/17996713573) và [mã nguồn tương ứng](https://github.com/zhengzhin07/Zhinsound/actions/runs/52154272339/artifacts/17997635882). Giải nén ZIP rồi ký tệp .ipa bằng LCSign với profile phù hợp. Giữ Bundle ID và cấu hình ký lần trước để cập nhật. Mặc định là `app.zhinsound.player`, iOS 15 trở lên.

Đã đối chiếu mã băm hai gói, toàn bộ 1.174 tệp nguồn, tệp thực thi arm64, khai báo audio nền, MobileVLCKit, bản quyền, 2 plugin và 22 mô-đun. Tệp IPA tải lại qua máy chủ cá nhân dài 50.534.510 byte. SHA-256 `583616189ae3612da58ace888e866b52c13bc00b5d6dc68f69863632bb9886a0`. Hai lượt mô phỏng chưa lấy được máy Mac. Đã gửi lại tác vụ mô phỏng riêng. Cần iPhone thật để xác nhận ký cài, độ nét từng bìa, phát nhạc, thao tác chạm tua và điều khiển trên màn khóa.

### 16. Kiểm tra bố cục và thao tác bản 16

Đã qua 178 kiểm thử JVM trọng tâm với dữ liệu từ bảng xếp hạng lấy ngày 27/12/2026. Trong 100 mục có 66 tên vượt bộ lọc. Kiểm thử xác nhận hành động phát và thêm vào hàng chờ riêng biệt, chạm dòng đang hát và dòng kế đưa đúng mốc tới hàm tua và gọi phản hồi. Bốn lần chạy thử ngoại tuyến xác nhận cài mới, đổi danh mục, gỡ một plugin và mở lại. Các lượt thử dùng bản sao Linux bỏ cấu hình build Android. Chưa xác minh nhạc, độ rung thực tế hoặc ảnh do từng nhà cung cấp trả về trên iPhone.

Ảnh dưới đây là phần giao diện Compose được dựng cục bộ. Khi kiểm thử đã tắt tải ảnh bìa và dùng văn bản thử cho lời. [Lần build iOS](https://github.com/zhengzhin07/Zhinsound/actions/runs/52154272339) dùng mã ứng dụng ở `8fb1357`.

| Chiều rộng | Bảng xếp hạng | Dòng lời đồng bộ |
| --- | --- | --- |
| 320 | [Trang chủ](zhinsound-build/qa/16/chart-320.png) | [Lời](zhinsound-build/qa/16/lyrics-320.png) |
| 375 | [Trang chủ](zhinsound-build/qa/16/chart-375.png) | [Lời](zhinsound-build/qa/16/lyrics-375.png) |
| 440 | [Trang chủ](zhinsound-build/qa/16/chart-440.png) | [Lời](zhinsound-build/qa/16/lyrics-440.png) |

### 15. Bản 16 với Trang chủ Việt Nam và trình phát mới

Đã sửa giao diện kính, thanh thu gọn, Tìm kiếm, Thư viện, ảnh bìa đúng tỷ lệ, vuốt chuyển bài và màn lời. Trang chủ lọc tên tiếng Việt trong top 100 của Việt Nam, tra bài qua plugin đang dùng khi phát hoặc thêm vào hàng chờ. Không dùng đề xuất quốc tế dự phòng. Bộ lọc chỉ dựa trên siêu dữ liệu và độ nét phụ thuộc vào ảnh có sẵn. Đã qua 176 kiểm thử JVM trọng tâm trên bản sao Linux trước lần chỉnh cuối ở Tìm kiếm và Thư viện. Đang kiểm tra bố cục ba kích thước và build macOS. Ghi công và tài liệu kỹ thuật nằm trong `iosApp/iosApp/NOTICE.txt` và `zhinsound-build/README.md`.

### 14. Giới hạn xác minh trên iOS

Job **device** cho bản 15 thành công. GitHub đã hủy job **simulator** cả trong lượt chạy riêng do không cấp được máy Mac arm64. Chưa có kết quả iOS Simulator cho bản 15, gồm việc hiển thị vùng máy và tìm kiếm sau khi khởi động. [Ảnh kiểm tra bản 14](https://github.com/zhengzhin07/Zhinsound/actions/runs/52128129302/artifacts/17986573836) ở `compact-first.png` và `large-first.png` cho thấy có danh mục trực tuyến ở lần mở đầu trên SE 3 và 17 Pro Max. Chưa xác nhận đăng nhập, phát bài cụ thể, tua, tải, lời đồng bộ và phát nền trên máy thật. Ảnh danh mục không chứng minh khả năng phát của từng mục.

### 13. Bản 15 đã xuất tệp IPA

Đã build ở `1797264` trên nhánh `build/night`. [IPA chưa ký](https://github.com/zhengzhin07/Zhinsound/actions/runs/52138999863/artifacts/17991896173) nằm trong ZIP. [Mã nguồn tương ứng](https://github.com/zhengzhin07/Zhinsound/actions/runs/52138999863/artifacts/17990579831). Dùng LCSign với profile phù hợp. Bundle mặc định `app.zhinsound.player`, arm64, iOS 15 trở lên. SHA-256 của IPA `be65ae3bd48579d597b1f9e15257442cd51bed5c4b5696ea0340d239fc291bc4`, 50.303.336 byte. Đã kiểm tra toàn bộ bản tải về, có hai plugin và 22 mô-đun trùng mã băm. 169 kiểm thử JVM và 4 lần khởi động kiểm tra đạt trên bản sao Linux. Dữ liệu cài mới lấy vùng iOS, khi thiếu mã vùng thì dùng Việt Nam. Lựa chọn đã lưu được giữ nguyên. Từng dịch vụ quyết định danh mục và quyền phát. Cần kiểm tra thêm trên iPhone thật.

### 12. Dữ liệu thật khi mở ứng dụng và bản 15

Ảnh [bản 14](https://github.com/zhengzhin07/Zhinsound/actions/runs/52128129302/artifacts/17986573836) cho thấy có danh mục ở lần mở đầu trên iPhone SE 3 và 17 Pro Max, iOS 26.5. Tác vụ mô phỏng không đạt vì thiếu tệp xác nhận lần đầu của Pro Max. Máy nhỏ báo sai vùng mặc định, cả hai máy có thể báo thiếu kiểu tìm kiếm khi vào thẳng Tìm kiếm. Bản 15 lấy vùng từ iOS, bỏ giá trị en-US cố định trong giao diện plugin, theo dõi lại nhà cung cấp và đợi tín hiệu sẵn sàng lúc chụp. Giữ lựa chọn vùng đã lưu. Chưa xác nhận phát nhạc trên thiết bị thật.

### 11. Đã xuất IPA bản 14

GitHub Actions đã build thành công bản Release arm64 ở commit `28e6861` trên macOS. [IPA chưa ký trong tệp ZIP](https://github.com/zhengzhin07/Zhinsound/actions/runs/52128129302/artifacts/17986177049) và [mã nguồn tương ứng](https://github.com/zhengzhin07/Zhinsound/actions/runs/52128129302/artifacts/17986375396). Giải nén ZIP trước khi ký bằng LCSign. Bundle mặc định `app.zhinsound.player`, iOS 15 trở lên. SHA-256 tệp IPA `153a1f83749f34f24075dd06328697cb83f537ac2ebb8b3d84d9b6d26fc8421b`, 50.301.357 byte. Đã đọc lại đủ số byte qua HTTP và kiểm tra hai gói trong bản phát hành. Tác vụ mô phỏng đã khởi động lại sau khi GitHub hủy lượt đầu lúc xếp hàng.

### 10. Xác minh nguồn ở bản 14

168 kiểm thử đã đạt, không bỏ qua trường hợp nào. Đã chạy thêm bốn tiến trình JVM với bộ quản lý plugin, Zipline và hai gói thật. Cài mới khởi tạo cả hai gói đúng một lần, chọn YouTube Music và giữ các nguồn âm thanh, lời gốc. Mở lại và đổi sang Spotify thành công, giữ nguyên sau khi khởi động lại. Gỡ YouTube Music và mở lại không tự cài lại. Mã kiểm tra nằm ở `zhinsound-build/qa/` và `composeApp/src/jvmTest/kotlin/org/spotube/spotube/catalogtest/`. Thử nghiệm dùng bản sao Linux đã bỏ cấu hình build Android do thiếu SDK, không đăng nhập hoặc phát bài. Trạng thái iOS ở [lần dựng bản 14](https://github.com/zhengzhin07/Zhinsound/actions/runs/52128129302).

### 9. Bản 14 tích hợp sẵn nguồn nhạc

Đã thêm hai gói do người dùng cung cấp vào tài nguyên của target iOS, xác minh SHA-256 của cả 22 mô-đun. Lần cài mới chọn danh mục YouTube Music, giữ Spotify để chuyển nguồn và giữ bộ phát gốc. Đã sửa việc đổi nhà cung cấp mà vẫn thấy dữ liệu Trang chủ cũ. Script mô phỏng kiểm tra các dịch vụ sau lần mở đầu và lần mở lại. Chờ xác nhận macOS và thiết bị. Bản 13 được thay thế bởi bản 14.

### 8. Kiểm tra bản 12 và chuẩn bị bản 13

Bản 12 (cc52c00) đã qua [GitHub Actions](https://github.com/zhengzhin07/Zhinsound/actions/runs/52099298165), gồm kiểm thử iOS Simulator, ảnh chụp 5 màn trên iPhone SE 3 và iPhone 17 Pro Max với iOS 26.5, và kiểm tra tệp IPA. SHA-256 của IPA chưa ký là `fc0dafaa8cc8c532226d9759ba5e5093bf50fb801539116e74c08e114083f673`. Bản 13 tăng tương phản kính, giữ hướng dẫn chọn nguồn phía trên tab, thêm hình nốt nhạc khi thiếu bìa và lấy vùng máy cho lần cài mới. 57 kiểm thử JVM đạt trên bản sao kiểm thử riêng trước khi tinh chỉnh độ tương phản. Chưa kiểm tra đăng nhập hoặc phát nhạc với nhà cung cấp thực tế.

### 7. Rà soát bản dịch và đóng gói

Đã thêm 28 chuỗi còn thiếu. 140 khóa được gọi trực tiếp trong các tệp Kotlin đã sửa đều có bản tiếng Việt. Kiểm tra 55 chuỗi tiếng Việt mới hoặc thay đổi không thấy sai biến định dạng. Mã phát âm thanh iOS, giao diện plugin và tải xuống không thay đổi so với 8cc3191. Kiểm tra tệp bằng zhinsound-build/verify_ipa.py từ chối đúng gói Zhinsound cũ. Máy Linux đã biên dịch thư viện Rust của bản sao kiểm thử tạm. Các kiểm tra này chưa chứng minh việc phát nhạc trên máy thật.

### 6. Kiểm tra tích hợp bản 12

Hai test JUnit/Kotlin đã đạt và 36 tệp Kotlin qua kiểm tra cú pháp. Lượt macOS đầu phát hiện Koin không chọn được giữa Paths() và Paths(namespace). Đã chỉ định Paths() cho ứng dụng, giữ nguyên thư mục riêng của cầu nối cũ. Bổ sung nhãn VoiceOver cho thao tác mở trình phát và tôn trọng quyền đổi bài trong Jam. Bản 12 cần chạy lại CI.

### 5. Cài đặt, chào mừng và kiểm thử

Nhóm cài đặt bo tròn, công tắc có vai trò VoiceOver, chọn mục bằng cả hàng. Dùng biểu tượng chữ Z của dự án ở màn chào và giữ ghi công. Đã thêm hai bài kiểm thử trạng thái cuộn và sắp xếp. Hướng dẫn xuất IPA nằm trong zhinsound-build/README.md. Đang chờ kết quả GitHub Actions.

### 4. Trang chủ, Tìm kiếm, Thư viện

Bổ sung tiêu đề, bộ lọc, thẻ nội dung từ plugin, ô tìm dạng viên thuốc, lưới danh mục dùng ảnh do nguồn cung cấp. Thư viện có ba cách sắp xếp, lưới, danh sách, bài đã thích ghim đầu và các lệnh tải, nhập, xuất. Không tạo bảng xếp hạng giả khi nguồn không có dữ liệu. Đã kiểm tra git diff, chưa xác nhận biên dịch iOS.

### 3. Đang phát và Lời bài hát

Dùng ảnh bìa tràn màn hình và lớp tối dưới chữ. Điều khiển dùng lại hàm phát, tua, âm lượng, chọn thiết bị, lời, hàng chờ, đổi nguồn và tải của Spotube. Lời giữ đồng bộ, tôn trọng Giảm chuyển động và Giảm độ trong suốt. Chưa có nguồn video trong giao diện trình phát iOS gốc. Chờ kiểm tra trên macOS.

### 2. Thanh điều hướng và trình phát nhỏ

Ba tab trên iPhone, avatar mở Cài đặt, thu gọn theo cuộn và mở trình phát bằng thao tác vuốt. Tiến độ và điều khiển lấy từ hàng chờ gốc. Ẩn thanh phát khi chưa chọn bài. Đang chờ máy macOS để kiểm tra.

### 1. Theme, kính và bản dựng iOS

Nhánh build/night dùng target iosApp của Spotube 6.3.0. Tên hiển thị Zhinmusic, bundle app.zhinsound.player. Thêm lớp kính UIKit, tùy chọn trợ năng, nền navy và màu tím. GitHub Actions build workspace với CocoaPods và chụp màn hình. Kiểm tra Gradle tại Linux bị chặn ở Foojay. Các bản SwiftUI trước đã dừng.

## Lịch sử dự án Zhinsound

# Báo cáo Zhinsound iOS

## Build 9 tích hợp hai plugin danh mục

Zhinsound kèm hai tệp gốc đã đối chiếu SHA-256 với GitHub Releases.
Người dùng xem quyền trước khi bật. Phiên plugin dùng thư mục riêng
khi nâng cấp từ các bản trước. Kết quả tìm bài mở URL của dịch vụ
chính thức. SoundCloud tiếp tục có trình phát nhúng trong Zhinsound.

XCTest kiểm tra bật từng plugin trên simulator. Đăng nhập, tìm bài
trong danh mục trực tuyến và phát nền cần thử bằng tài khoản iPhone.

## Build 8 chỉ dùng nguồn trực tuyến

- Đã gỡ Jellyfin, bộ nạp plugin, thư viện cục bộ, nhập file và tệp nhạc mẫu
  khỏi target iOS Online. Target SwiftUI chỉ cần Xcode và XcodeGen.
- SoundCloud nhận liên kết bài hát hoặc playlist công khai và dùng player
  chính thức. Tua bằng thanh sóng với bài hỗ trợ. Nút mở trong SoundCloud
  chuyển bài sang app chính thức để nghe nền.
- Spotify và YouTube Music mở tìm kiếm trong dịch vụ tương ứng. Phát nền,
  tua và quảng cáo theo từng dịch vụ, gói tài khoản và bài hát.
- GitHub Actions đã dừng hai lượt build 8 khi chờ runner macOS quá
  15 phút. Build 9 thay thế bản này.

### Đối chiếu nguồn của Spotube

Plugin Spotify công bố chức năng danh mục và tìm bài. Plugin YouTube Music
công bố chức năng nhập thư viện và dùng nguồn âm thanh riêng. Hai plugin
này chưa cung cấp cho Zhinsound quyền phát trực tiếp danh mục tương ứng.
[Plugin Spotify](https://github.com/sonic-liberation/spotube-plugin-spotify) ·
[Plugin YouTube Music](https://github.com/piper-plumber/spotube-plugin-youtube-music).

Đã tìm trên GitHub theo nhạc Việt, Creative Commons và phạm vi công cộng.
Các kết quả phù hợp nhất là dữ liệu nghiên cứu hoặc mã nguồn giao diện.
Chưa tìm thấy danh mục nhạc Việt rộng có quyền phát miễn phí trong ứng
dụng bên thứ ba.

Manifest trong tệp `plugin.smplug` người dùng gửi xác định đây là plugin
Spotify 1.1.0 của Sonic Liberation, giấy phép AGPL-3.0-or-later. Plugin
khai báo `metadata` và `authentication` với API 2.0.0. Tệp này chỉ nối
danh mục và đăng nhập. Tệp thứ hai là plugin YouTube Music 0.2.1 của
piper-plumber, cùng giấy phép, chỉ khai báo `metadata`. Quá trình kiểm
tra chỉ đọc cấu trúc và manifest.

## Build 6 đã qua kiểm thử Jellyfin

Commit `9fc4cd0` đã qua XCTest trên iPhone SE, iOS 26.5. Test cài plugin,
đăng nhập, tìm bài, phát MP3 mẫu với thời gian phát tăng và đăng xuất.
Máy chủ Jellyfin mô phỏng trả HTTP 200 khi đăng nhập, HTTP 206 cho luồng
MP3 và HTTP 204 lúc đăng xuất. [Ảnh, nhật ký và kết quả XCTest](https://github.com/zhengzhin07/Zhinsound/actions/runs/52082482507/artifacts/17966908417).

[Tải IPA build 6 và mã nguồn cùng commit](https://github.com/zhengzhin07/Zhinsound/actions/runs/52082482521/artifacts/17966973656).
Gói có `Zhinsound-SwiftUI-provider-unsigned.ipa` và `Zhinsound-source.zip`.
IPA dùng iOS 17 trở lên, bundle `app.zhinsound.player`, build 6. Ký bằng
LCsign sau khi giải nén gói GitHub. SHA-256 của IPA
`99c4f9b47324b3d141c786e24999ff223bea9a2cd69ccae2eb55afe3f87a82d7`.

Trong ứng dụng, mở **Cài đặt → Nguồn nhạc → Kết nối Jellyfin** và đăng nhập
vào máy chủ HTTPS được cấp quyền. Kiểm thử dùng thư viện mẫu của dự án.
Spotify và YouTube Music chưa có luồng phát được tích hợp trong build 6.

## Bản 5 dùng để đối chiếu lỗi

[Tải IPA build 5 và mã nguồn khớp bản build](https://github.com/zhengzhin07/Zhinsound/actions/runs/52071481892/artifacts/17962434038).
Giải nén gói GitHub để lấy `Zhinsound-SwiftUI-provider-unsigned.ipa` và
`Zhinsound-source.zip`. Commit `14d150d`, bundle `app.zhinsound.player`,
iOS 17 trở lên. Ký IPA bằng LCsign trước khi cài.

SHA-256 của IPA:
`a5a5ac8f4871feb8c071d1a72a7ead80ce2b20bf2a62ec5a2609a3a3a2519155`.

Bản 5 mở và đóng **Nguồn nhạc** được trên iPhone SE. Bài test toàn luồng
phát hiện lỗi thoát riêng trong form đăng nhập Jellyfin. [Ảnh và kết quả simulator](https://github.com/zhengzhin07/Zhinsound/actions/runs/52069825369/artifacts/17961328442).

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
các artifact **Zhinsound-Simulator-compact** và **Zhinsound-Simulator-large**. Ảnh simulator có trong mục kết quả ở cuối báo cáo.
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

Lượt xuất ảnh [52046546643](https://github.com/zhengzhin07/Zhinsound/actions/runs/52046546643) đã build lại và xác minh IPA ở artifact [17950143727](https://github.com/zhengzhin07/Zhinsound/actions/runs/52046546643/artifacts/17950143727). SHA-256 IPA `6b36b267ac85d3537733f317fe290ac269d28d53ea19b27576b3777a1b6d0e5d`. Hai job simulator đang chạy hoặc chờ runner.

Job iPhone SE của lượt xuất ảnh #52046546643 bị GitHub hủy sau 15 phút chờ vì không được cấp runner. Chưa chạy test trong job này. Lượt trước đã đạt 4/4 trên SE.

Pro Max đã tải lên [artifact ảnh 17950863696](https://github.com/zhengzhin07/Zhinsound/actions/runs/52046546643/artifacts/17950863696), 4/4 test UI đạt trên iOS 26.5. Đã yêu cầu GitHub chạy lại đúng job iPhone SE.

## 18. Kết quả cuối của GitHub Actions

[Run 52046546643](https://github.com/zhengzhin07/Zhinsound/actions/runs/52046546643)
đã hoàn tất thành công sau khi GitHub cấp runner cho job SE ở lượt thử lại.

- [IPA Zhinsound chưa ký](https://github.com/zhengzhin07/Zhinsound/actions/runs/52046546643/artifacts/17950143727). Tên Zhinsound, Bundle ID `app.zhinsound.native`, iOS 17 trở lên. SHA-256 của IPA là `6b36b267ac85d3537733f317fe290ac269d28d53ea19b27576b3777a1b6d0e5d`.
- [75 ảnh iPhone SE thế hệ 3](https://github.com/zhengzhin07/Zhinsound/actions/runs/52046546643/artifacts/17951792754). Đã tải lại và kiểm tra archive, manifest, số ảnh và báo cáo 4/4 test UI đạt.
- [Ảnh iPhone 17 Pro Max](https://github.com/zhengzhin07/Zhinsound/actions/runs/52046546643/artifacts/17950863696). Nhật ký xác nhận 4/4 test UI đạt và artifact đã upload.
- GitHub Actions đã chạy 8/8 test lõi Swift. Cả hai simulator chạy iOS 26.5.
- Rà mẫu ảnh SE thấy chữ Việt ở màn chào, thư viện, lời, tìm kiếm và cài đặt hiển thị đủ. Một số ảnh Đang phát được lấy ngay trong lúc mở mini player, còn thấy nền Trang chủ trong khung chuyển động. Các ảnh đó minh họa chuyển cảnh. Bố cục chữ lớn trong Settings cuộn theo chiều dọc. Giảm chuyển động và độ trong suốt được thử qua cấu hình UI test.
- Cài và ký bằng LCSign, điều khiển trên màn hình khóa và phát nền cần xác nhận trên iPhone thật.

## Giao diện Zhinsound với nguồn nhạc Spotube

IPA rebrand trước đây giữ chương trình Spotube đã biên dịch. Target
`native/project-online.yml` dùng entrypoint SwiftUI của Zhinsound và liên
kết runtime plugin của Spotube từ cùng checkout. Vào **Cài đặt → Nguồn
nhạc** hoặc **Tìm kiếm → Tìm trong nguồn nhạc** để chọn plugin Spotube do
thư viện được cấp quyền cung cấp, xem quyền, đăng nhập trong phiên của
Zhinsound, tìm và phát. Nguồn cần hỗ trợ cả MetadataAPI và AudioAPI cùng
luồng HTTPS phù hợp với AVPlayer. Mục **Giấy phép** kèm thông báo nguồn
Spotube và toàn văn AGPL.

- GitHub Actions `Build Zhinsound SwiftUI with providers` đóng gói IPA và
  mã nguồn từ cùng commit.
- Bản này dùng iOS 17 trở lên, bundle `app.zhinsound.player`.
- Chưa xác thực dịch vụ nhạc ngoài bằng tài khoản thật. Cần provider tương
  thích, được cấp quyền và tự cài trong Zhinsound. Khi cài mới, đăng nhập trực tiếp
  trong Zhinsound.

Đã thêm **Kết nối Jellyfin** để tải đúng gói Jellyfin 1.0.0 và xác minh
SHA-256 trước khi hỏi quyền cài. Tích hợp này cần máy chủ Jellyfin HTTPS
và tài khoản đã được cấp. Plugin Spotify quan sát được chỉ trả về danh
mục. Đăng nhập ở đó không cấp luồng Spotify cho player này.

- [SwiftUI cục bộ #52052385890](https://github.com/zhengzhin07/Zhinsound/actions/runs/52052385890)
  đóng gói thành công và qua bài test trên hai nhóm simulator iPhone.
- [Bản tích hợp nguồn nhạc #52053302106](https://github.com/zhengzhin07/Zhinsound/actions/runs/52053302106)
  build từ `435fa07`. IPA và mã nguồn tương ứng được xuất cùng artifact
  `Zhinsound-SwiftUI-provider-unsigned` khi bước đóng gói hoàn tất.

Framework Spotube của lượt #52053302106 đã được Xcode import. Bước biên
dịch Swift dừng ở lỗi `onSubmit` và lượt này chưa xuất IPA. Lệnh gọi đã
được sửa, sau đó sẽ chạy lại quy trình đóng gói và test simulator.

- [Lượt build #52058582639](https://github.com/zhengzhin07/Zhinsound/actions/runs/52058582639)
  dùng commit `a162e8c`, đã sửa lỗi Swift ở ô tìm nhạc. GitHub hủy lần đầu
  khi chưa cấp runner macOS ARM. Đã yêu cầu chạy lại.
- [Mã nguồn theo commit a162e8c](https://github.com/zhengzhin07/Zhinsound/archive/a162e8cd65de45a8078e34111ea6d732ba8cf370.zip).
  Có thể mở target SwiftUI kèm nguồn nhạc từ `native/project-online.yml`.

### IPA tích hợp đã xuất

[Tải IPA và mã nguồn a162e8c](https://github.com/zhengzhin07/Zhinsound/actions/runs/52058582639/artifacts/17958815058).
Giải nén gói GitHub để lấy `Zhinsound-SwiftUI-provider-unsigned.ipa` và
`Zhinsound-source.zip`. IPA chưa ký, dùng iOS 17 trở lên, bundle
`app.zhinsound.player`. Lần chạy lại đã biên dịch và kiểm tra gói thành công.
Bước kiểm thử màn Nguồn nhạc trên simulator đang chạy.

### Sửa lỗi mở Nguồn nhạc

IPA `a162e8c` đã biên dịch, nhưng simulator ghi nhận tiến trình thoát khi
mở **Nguồn nhạc**. Khởi tạo Koin trước đó kéo theo player MobileVLCKit
dành cho host Compose. Host SwiftUI đã được đổi sang khởi tạo riêng các
dịch vụ plugin, mạng, kho cấu hình và phiên web. Player SwiftUI tiếp tục
dùng AVPlayer. Bản sửa tăng build lên 5 và cần qua kiểm thử simulator
trước khi dùng để xác nhận lỗi đã hết.

### Đã kiểm chứng bản sửa mở màn

- iPhone SE trên iOS 26.5 đã mở được **Nguồn nhạc** từ tab Tìm kiếm,
  hiện nút **Kết nối Jellyfin** và đóng màn hình bình thường. XCTest đạt
  1/1. [Ảnh và kết quả simulator](https://github.com/zhengzhin07/Zhinsound/actions/runs/52069825369/artifacts/17961328442).
- [Lượt đóng gói build 5](https://github.com/zhengzhin07/Zhinsound/actions/runs/52071481892)
  dùng commit `14d150d`. Mã SwiftUI, cấu hình target và phần Kotlin iOS
  trùng với commit `c00f064` đã kiểm thử.
- Đã xác minh máy chủ mẫu qua HTTPS, kiểm tra thông tin đăng nhập, tìm
  bài, trả byte range của MP3 mẫu và đăng xuất. [Lượt test iOS toàn luồng](https://github.com/zhengzhin07/Zhinsound/actions/runs/52072651559)
  dùng cùng mã ứng dụng. Lần đầu chưa được cấp runner và đang chạy lại.

### Kiểm thử Jellyfin toàn luồng

Bài test trên iPhone SE cài được plugin Jellyfin và mở được form đăng nhập.
Build 5 thoát khi nhập thông tin máy chủ. Crash log xác định kiểm tra
Info.plist của Compose UIKit thất bại. Đã thêm khóa bắt buộc và tăng lên
build 6. Đăng nhập, tìm bài, phát và đăng xuất cần kiểm thử lại trên
build mới. [Kết quả và crash log](https://github.com/zhengzhin07/Zhinsound/actions/runs/52075877214/artifacts/17965165774).
