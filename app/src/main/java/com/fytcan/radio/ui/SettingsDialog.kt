@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.fytcan.radio.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fytcan.radio.core.AppSettings
import com.fytcan.radio.core.Library
import com.fytcan.radio.core.Weather
import com.fytcan.radio.data.InfoRepo
import com.fytcan.radio.data.Store
import com.fytcan.radio.update.Updater

@Composable
fun SettingsDialog(lib: Library, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val up by Updater.state.collectAsStateWithLifecycle()
    val set by Store.settings.collectAsStateWithLifecycle()
    var cleared by remember { mutableStateOf(false) }
    val hue = 215f
    val askLocation = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        Store.settings { s -> s.copy(cityId = "gps") }
        InfoRepo.refreshNow(ctx)
    }
    AlertDialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier.fillMaxWidth(0.82f),
        confirmButton = { TextButton(onClick = onClose) { Text("Xong", fontSize = 18.sp) } },
        title = { Text("Cài đặt", fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Section("Phát")
                Toggle("Tự phát kênh cuối khi khởi động máy", "Khi màn hình khởi động lại, phát tiếp kênh nghe gần nhất.", lib.autoplay) { v ->
                    Store.update { it.copy(autoplay = v) }
                }

                HorizontalDivider()
                Section("Màn tối")
                Hint("Đồng hồ lớn trên nền đen; bấm biểu tượng mặt trăng ở góc trên để mở, chạm để thoát.")
                Text("Tự vào màn tối khi không chạm", fontSize = 15.sp)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppSettings.AMBIENT_CHOICES.forEach { m ->
                        Pill(if (m == 0) "Không" else "$m phút", set.ambientMinutes == m, hue) { Store.settings { it.copy(ambientMinutes = m) } }
                    }
                }
                Text("Hiện trên màn tối", fontSize = 15.sp)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill("Thời tiết", set.showWeather, hue) { Store.settings { it.copy(showWeather = !it.showWeather) }; InfoRepo.refreshNow(ctx) }
                    Pill("Giá vàng SJC", set.showGold, hue) { Store.settings { it.copy(showGold = !it.showGold) }; InfoRepo.refreshNow(ctx) }
                    Pill("Tỷ giá USD", set.showUsd, hue) { Store.settings { it.copy(showUsd = !it.showUsd) }; InfoRepo.refreshNow(ctx) }
                    Pill("Âm lịch", set.showLunar, hue) { Store.settings { it.copy(showLunar = !it.showLunar) } }
                }
                Text("Thời tiết ở", fontSize = 15.sp)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill("Vị trí của xe (GPS)", set.cityId == "gps", hue) { askLocation.launch(Manifest.permission.ACCESS_COARSE_LOCATION) }
                    Weather.CITIES.forEach { c ->
                        Pill(c.name, set.cityId == c.id, hue) { Store.settings { it.copy(cityId = c.id) }; InfoRepo.refreshNow(ctx) }
                    }
                }

                HorizontalDivider()
                Section("Bản tin")
                Hint("Lấy tin từ RSS của các báo, đọc tiêu đề và vài câu tóm tắt bằng giọng tiếng Việt của máy. Chọn báo ở màn Tin tức.")
                Text("Số tin mỗi bản tin", fontSize = 15.sp)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppSettings.COUNT_CHOICES.forEach { n -> Pill("$n tin", set.newsCount == n, hue) { Store.settings { it.copy(newsCount = n) } } }
                }
                Text("Tốc độ đọc", fontSize = 15.sp)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0.85f to "Chậm", 1.0f to "Vừa", 1.15f to "Nhanh", 1.3f to "Rất nhanh").forEach { (r, l) ->
                        Pill(l, set.speechRate == r, hue) { Store.settings { it.copy(speechRate = r) } }
                    }
                }

                HorizontalDivider()
                Section("Cập nhật · phiên bản ${Updater.currentName(ctx)}")
                Hint(
                    when (val s = up) {
                        Updater.State.Idle -> "Mở app là tự kiểm; có bản mới thì tự tải và hỏi cài."
                        Updater.State.Checking -> "Đang kiểm tra…"
                        is Updater.State.UpToDate -> "Đang dùng bản mới nhất."
                        is Updater.State.Available -> "Có bản mới ${s.info.versionName}: ${s.info.notes}"
                        is Updater.State.Downloading -> "Đang tải bản mới ${s.percent}%…"
                        is Updater.State.Ready -> "Đã tải xong bản ${s.info.versionName}, bấm Cài ngay."
                        Updater.State.WaitingUser -> "Bấm \"Cập nhật\" trên bảng của Android để cài."
                        is Updater.State.Error -> s.message
                    },
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = { Updater.check(ctx) }) { Text("Kiểm tra") }
                    val info = (up as? Updater.State.Available)?.info ?: (up as? Updater.State.Ready)?.info
                    info?.let { i -> OutlinedButton(onClick = { Updater.install(ctx, i) }) { Text("Cài ngay") } }
                }

                HorizontalDivider()
                Section("Link phát")
                Hint("Mỗi kênh có nhiều link của nhà đài (VOV Media, máy chủ VOV, VOH, đài tỉnh); lỗi hoặc treo 15 giây thì tự đổi link. " +
                    "Kênh chưa có link được tra qua Radio Browser rồi nhớ lại. Kênh nào không phát được thì xóa link đã nhớ để tra lại.")
                OutlinedButton(onClick = { Store.clearUrlCache(); cleared = true }) {
                    Text(if (cleared) "Đã xóa link đã nhớ" else "Xóa link đã nhớ")
                }
                HorizontalDivider()
                Hint("Phím ⏮ ⏭ ⏯ trên vô lăng: đổi kênh trong danh sách đang xem; khi đang đọc bản tin thì chuyển tin. Giữ lâu ô kênh tự thêm để xóa.")
                Spacer(Modifier.height(2.dp))
                Text("Mã nguồn: github.com/hungpqz/fyt-radio", color = Muted, fontSize = 12.sp, modifier = Modifier.fillMaxWidth().padding(top = 2.dp))
            }
        },
    )
}

@Composable
private fun Section(t: String) = Text(t, fontSize = 18.sp, fontWeight = FontWeight.Bold)

@Composable
private fun Hint(t: String) = Text(t, color = Muted, fontSize = 13.sp)

@Composable
private fun Toggle(title: String, hint: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(hint, color = Muted, fontSize = 13.sp)
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = value, onCheckedChange = onChange)
    }
}
