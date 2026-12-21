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
  kênh tự thêm, tự phát; JSON), Queue (⏮ ⏭ vòng tròn), RadioBrowser (URL tìm, đọc JSON, đổi sang Station), Vn,
  AppSettings (màn tối, thời tiết, bản tin), News (nguồn RSS theo chủ đề, đọc RSS, gộp + bỏ trùng, câu đọc),
  Weather (Open-Meteo, mã WMO → biểu tượng), Market (giá vàng SJC / vnappmob, tỷ giá VCB), Lunar (âm lịch).
- app/player/: RadioEngine (ExoPlayer, thử lần lượt link, canh treo 15 s, tra Radio Browser, SessionPlayer bọc
  ⏮ ⏭ = đổi kênh, tạm dừng = ngắt luồng), PlaybackService (MediaSessionService), BootReceiver (tự phát), Artwork.
- app/data/: Store (thư viện, cài đặt, link đã tra), Net (HTTP GET/POST, cookie), InfoRepo (thời tiết, vàng, USD; 20 phút).
- app/news/: NewsReader (tải RSS, TextToSpeech tiếng Việt, giành loa tạm thời; phím media điều khiển khi đang đọc).
- app/ui/: MainActivity (nối MediaController để tạo phiên), RadioScreen (TopBar Radio/Tin tức, Đang phát + danh sách,
  hỏi cài bản mới), NewsUi (NewsNow, NewsList), Ambient (màn tối), UiBus (màn tối, lần chạm cuối), Clock, SearchPanel,
  SettingsDialog, Visuals (nền động, ảnh kênh, sóng nhạc), Theme (màu, biểu tượng tự vẽ).
- app/update/: Updater (version.json + RadioViet.apk ở release latest; mở app là kiểm, tự tải, hỏi Cài ngay).

## Lệnh
- Test logic: ./gradlew :core:test
- Build: ./gradlew assembleRelease (ký bằng app/radio.keystore, không phải bí mật)
- CI: .github/workflows/build.yml build và đăng release "latest" mỗi lần push main.
