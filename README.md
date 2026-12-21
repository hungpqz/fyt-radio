# Radio Việt

App nghe radio trực tuyến cho màn hình Android trên ô tô (FYT UIS7862 và các màn Android 8 trở lên).
Giao diện ngang, nút lớn, nền động theo màu kênh.

## Tính năng

- **Kênh có sẵn:** VOV1, VOV2, VOV3, VOV5, VOV English 24/7, VOV Giao thông Hà Nội / TP.HCM, VOV Mekong FM,
  VOH FM 99.9 / 95.6 / 87.7, VOH AM 610, Hà Nội FM 90.
- **Nhiều link cho mỗi kênh:** VOV dùng link của VOV Media (`stream.vovmedia.vn`), dự phòng bằng luồng HLS của đài.
  Link lỗi hoặc treo quá 15 giây thì tự đổi link. Kênh chưa có link cố định được tra qua
  [Radio Browser](https://www.radio-browser.info) rồi nhớ lại.
- **Tìm kênh:** tìm mọi kênh trên Radio Browser (Việt Nam hoặc toàn thế giới), nghe thử, thêm vào Yêu thích.
- **Yêu thích, Gần đây, lọc theo thể loại.**
- **Phím ⏮ ⏭** trên màn, trên thông báo và phím vô lăng chuyển kênh trong danh sách đang xem.
- **Chạy nền** với thông báo; launcher thấy kênh đang nghe và ảnh bìa (tự vẽ, không dùng logo đài).
- Hiện tên bài hát nếu luồng có gửi.
- Nhường loa cho chỉ đường / trợ lý giọng nói, xong tự phát tiếp.
- Tạm dừng rồi phát lại luôn nối về thời điểm trực tiếp.
- Tùy chọn **tự phát kênh cuối** khi màn hình khởi động.
- **Tự cập nhật** từ trang phát hành của repo này.

## Cài đặt

Tải `RadioViet.apk` ở [trang phát hành "latest"](https://github.com/hungpqz/fyt-radio/releases/tag/latest),
chép vào màn hình (USB hoặc tải bằng trình duyệt) rồi mở để cài. Lần sau app tự báo khi có bản mới.

## Phát triển

- `core/`: logic thuần Kotlin (danh sách kênh, tìm kênh, thư viện, Radio Browser), test bằng `./gradlew :core:test`.
- `app/`: Android, Jetpack Compose + Media3 (ExoPlayer, MediaSessionService).
- Mỗi lần đẩy lên `main`, GitHub Actions build `RadioViet.apk` và đăng ở release `latest`.
