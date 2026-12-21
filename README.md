# Radio Việt

App nghe radio và bản tin cho màn hình Android trên ô tô (FYT UIS7862 và các màn Android 8 trở lên):
nghe đài hoặc nghe đọc tin mà không cần nhìn nhiều. Giao diện ngang, nút lớn, nền động theo màu kênh.

## Tính năng

- **Kênh có sẵn:** VOV1, VOV2, VOV3, VOV5, VOV English 24/7, VOV FM89, VOV Giao thông Hà Nội / TP.HCM, VOV Mekong FM,
  VOV4 (Tây Nguyên, Miền Trung, ĐBSCL), VOH FM 99.9 / 95.6 / 87.7, VOH AM 610, Hà Nội FM 90 / 96,
  Cần Thơ, Huế, Đà Nẵng, Đồng Tháp.
- **Nhiều link cho mỗi kênh:** VOV dùng VOV Media (`stream.vovmedia.vn`), dự phòng bằng HLS của đài
  (`str.vov.gov.vn`, `audio-lss.vov.vn`) và máy chủ kỹ thuật VOV; VOH dùng `strm.voh.com.vn`, dự phòng `strmx.voh.com.vn`.
  Link lỗi hoặc treo quá 15 giây thì tự đổi link. Hết link thì tra qua [Radio Browser](https://www.radio-browser.info).
- **Bản tin đọc thành tiếng:** lấy RSS của VnExpress, Tuổi Trẻ, Thanh Niên, Dân trí theo chủ đề (Mới nhất, Thời sự,
  Thế giới, Kinh doanh, Thể thao, Giải trí, Công nghệ, Xe), gộp và bỏ tin trùng, đọc tiêu đề + vài câu tóm tắt
  bằng giọng tiếng Việt của máy. Radio tự im khi đọc và phát tiếp khi đọc xong. Phím vô lăng chuyển tin.
- **Màn tối:** đồng hồ lớn, ngày dương và âm lịch, thời tiết (Open-Meteo), giá vàng SJC, tỷ giá USD Vietcombank;
  bật/tắt từng mục; tự vào sau vài phút không chạm (tùy chọn).
- **Tìm kênh:** tìm mọi kênh trên Radio Browser (Việt Nam hoặc toàn thế giới), nghe thử, thêm vào Yêu thích.
- **Yêu thích, Gần đây, lọc theo thể loại.**
- **Phím ⏮ ⏭** trên màn, trên thông báo và phím vô lăng chuyển kênh trong danh sách đang xem.
- **Chạy nền** với thông báo; launcher thấy kênh đang nghe và ảnh bìa (tự vẽ, không dùng logo đài).
- Hiện tên bài hát nếu luồng có gửi.
- Nhường loa cho chỉ đường / trợ lý giọng nói, xong tự phát tiếp.
- Tạm dừng rồi phát lại luôn nối về thời điểm trực tiếp.
- Tùy chọn **tự phát kênh cuối** khi màn hình khởi động.
- **Tự cập nhật:** mở app là kiểm; có bản mới thì tự tải về và hỏi "Cài ngay".

## Cài đặt

Tải `RadioViet.apk` ở [trang phát hành "latest"](https://github.com/hungpqz/fyt-radio/releases/tag/latest),
chép vào màn hình (USB hoặc tải bằng trình duyệt) rồi mở để cài. Lần sau app tự báo khi có bản mới.

## Phát triển

- `core/`: logic thuần Kotlin (danh sách kênh, tìm kênh, thư viện, Radio Browser), test bằng `./gradlew :core:test`.
- `app/`: Android, Jetpack Compose + Media3 (ExoPlayer, MediaSessionService).
- Mỗi lần đẩy lên `main`, GitHub Actions build `RadioViet.apk` và đăng ở release `latest`.
