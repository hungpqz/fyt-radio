# Radio Việt (fyt-radio)

App radio trực tuyến cho màn Android ô tô (FYT UIS7862, Android 10). Tách từ phần radio của DoorAlert
(hungpqz/fyt-door-alert). Người dùng viết tiếng Việt: trả lời và viết chú thích bằng tiếng Việt.

## Luật
- Logic thuần (không cần Android) đặt trong `:core` và có unit test.
- Không dùng logo / hình của đài: ảnh kênh tự vẽ (Artwork, StationArt).
- Link phát chỉ lấy từ nhà đài hoặc Radio Browser. Kênh mới có sẵn: thêm vào `core/Catalog.kt`.
- Mọi thay đổi trạng thái phát đi qua `player/RadioEngine` (luồng chính).

## Cấu trúc
- core/: Station + Genre + Monogram, Catalog (kênh có sẵn, lọc không dấu), Library (yêu thích, gần đây,
  kênh tự thêm, tự phát; JSON), Queue (⏮ ⏭ vòng tròn), RadioBrowser (URL tìm, đọc JSON, đổi sang Station), Vn.
- app/player/: RadioEngine (ExoPlayer, thử lần lượt link, canh treo 15 s, tra Radio Browser, SessionPlayer bọc
  ⏮ ⏭ = đổi kênh, tạm dừng = ngắt luồng), PlaybackService (MediaSessionService), BootReceiver (tự phát), Artwork.
- app/data/: Store (SharedPreferences: thư viện + link đã tra), Net (HTTP GET).
- app/ui/: MainActivity (nối MediaController để tạo phiên), RadioScreen (Đang phát + danh sách), SearchPanel,
  SettingsDialog, Visuals (nền động, ảnh kênh, sóng nhạc), Theme (màu, biểu tượng tự vẽ).
- app/update/: Updater (version.json + RadioViet.apk ở release latest của repo này).

## Lệnh
- Test logic: ./gradlew :core:test
- Build: ./gradlew assembleRelease (ký bằng app/radio.keystore, không phải bí mật)
- CI: .github/workflows/build.yml build và đăng release "latest" mỗi lần push main.
